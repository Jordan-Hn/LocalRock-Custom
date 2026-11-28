package com.kodraliu.localrock.shared.vacuum.camera

import com.kodraliu.localrock.shared.vacuum.VacuumSession
import com.kodraliu.localrock.shared.vacuum.checkHomesecPassword
import com.kodraliu.localrock.shared.vacuum.getCameraStatus
import com.kodraliu.localrock.shared.vacuum.getDeviceIce
import com.kodraliu.localrock.shared.vacuum.getDeviceSdp
import com.kodraliu.localrock.shared.vacuum.getHomesecConnectStatus
import com.kodraliu.localrock.shared.vacuum.getTurnServer
import com.kodraliu.localrock.shared.vacuum.resetHomesecPassword
import com.kodraliu.localrock.shared.vacuum.sendIceToRobot
import com.kodraliu.localrock.shared.vacuum.setCameraStatus
import com.kodraliu.localrock.shared.vacuum.setVoiceChatVolume
import com.kodraliu.localrock.shared.vacuum.startVoiceChat
import com.kodraliu.localrock.shared.vacuum.stopVoiceChat
import com.kodraliu.localrock.shared.vacuum.setHomesecPassword
import com.kodraliu.localrock.shared.vacuum.sendSdpToRobot
import com.kodraliu.localrock.shared.vacuum.startCameraPreview
import com.kodraliu.localrock.shared.vacuum.stopCameraPreview
import com.kodraliu.localrock.shared.webrtc.RtcConnectionState
import com.kodraliu.localrock.shared.webrtc.RtcIceCandidate
import com.kodraliu.localrock.shared.webrtc.RtcIceServer
import com.kodraliu.localrock.shared.webrtc.RtcPeer
import com.kodraliu.localrock.shared.webrtc.createRtcPeer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.kotlincrypto.hash.md.MD5
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi


@OptIn(ExperimentalEncodingApi::class)
class CameraLiveSession(private val session: VacuumSession) {

    sealed interface State {
        data object Idle : State
        data class Connecting(val stage: String) : State
        data object Streaming : State
        /** [canEnable]: the robot refused because remote viewing is off, which an activation may fix. */
        data class Failed(val message: String, val canEnable: Boolean = false) : State
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var connectJob: Job? = null

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state

    private val _peer = MutableStateFlow<RtcPeer?>(null)
    val peer: StateFlow<RtcPeer?> = _peer

    private val _micOn = MutableStateFlow(false)
    val micOn: StateFlow<Boolean> = _micOn

    /**
     * Starts or ends a call through the robot. start_voice_chat makes the robot say "starting video
     * call" and pause what it is doing, so it is sent only when a call is asked for, never just to watch.
     */
    suspend fun setCall(on: Boolean) {
        val p = _peer.value ?: return
        if (on) {
            runCatching { session.startVoiceChat(record = true, play = true) }
            runCatching { session.setVoiceChatVolume(80) }
            p.setMicrophoneEnabled(true)
            _micOn.value = true
        } else {
            p.setMicrophoneEnabled(false)
            _micOn.value = false
            runCatching { session.stopVoiceChat() }
        }
    }

    fun start(pin: String) {
        if (connectJob?.isActive == true) return
        _state.value = State.Connecting("Preparing…")
        connectJob = scope.launch {
            try {
                connect(pin)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = failure(e)
                closePeer()
            }
        }
    }

    /**
     * Turns remote viewing on the way the official app did for an a226 (local_roborock_server #223):
     * from 257 it wrote 385, then 417, then 4513. Those are flags added to whatever the robot already
     * has (0x80, 0x20, 0x1000), not values to write outright: the other bits hold settings such as
     * obstacle photos, and overwriting them on 2026-11-25 turned the photos off ("not support").
     * Bit 2, the authorization bit, is never written; the robot sets it itself once Power is pressed.
     */
    fun enableAndStart(pin: String) {
        if (connectJob?.isActive == true) return
        _state.value = State.Connecting("Enabling remote viewing…")
        connectJob = scope.launch {
            try {
                val current = runCatching { firstInt(session.getCameraStatus().result) }.getOrNull() ?: BASE_CAMERA_STATUS
                // A robot that was confirmed before carries bit 13; it refuses a new request (bit 12)
                // alongside it with "Invalid parameters", so both robot-owned bits are cleared first.
                val base = current and (CAMERA_AUTH_BIT or CAMERA_ACTIVATED_BIT).inv()
                for (flags in ACTIVATION_FLAGS) {
                    runCatching { session.setCameraStatus(base or flags) }
                    delay(800)
                }
                // The robot now asks for its Power button to be pressed. Until it is, the preview is
                // refused, so keep asking instead of failing on the first refusal.
                connect(pin, buttonWaitMs = BUTTON_WAIT_MS)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = failure(e)
                closePeer()
            }
        }
    }

    private fun failure(e: Throwable) = State.Failed(
        e.message ?: e::class.simpleName ?: "Unknown error",
        canEnable = e is PreviewDeniedException,
    )

    fun setPinAndStart(pin: String) {
        if (connectJob?.isActive == true) return
        _state.value = State.Connecting("Setting PIN on robot…")
        connectJob = scope.launch {
            try {
                val passwordMd5 = md5Hex(pin)
                val first = runCatching { session.setHomesecPassword(passwordMd5) }
                if (first.isFailure || first.getOrNull()?.error != null) {
                    runCatching { session.resetHomesecPassword() }
                    val retry = session.setHomesecPassword(passwordMd5)
                    if (retry.error != null) {
                        if (errorCode(retry.error) in PASSWORD_DISABLED_CODES) {
                            throw IllegalStateException(PASSWORD_DISABLED_HINT)
                        }
                        throw IllegalStateException("Robot refused to set the PIN: ${retry.error}")
                    }
                }
                connect(pin)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = failure(e)
                closePeer()
            }
        }
    }

    fun stop() {
        connectJob?.cancel()
        connectJob = null
        closePeer()
        scope.launch { runCatching { session.stopCameraPreview(CLIENT_ID) } }
        _state.value = State.Idle
    }

    fun dispose() {
        connectJob?.cancel()
        val inCall = _micOn.value
        closePeer()
        val s = session
        scope.launch(NonCancellable) {
            if (inCall) runCatching { s.stopVoiceChat() }
            runCatching { s.stopCameraPreview(CLIENT_ID) }
        }
            .invokeOnCompletion { scope.cancel() }
    }

    private fun closePeer() {
        _micOn.value = false
        _peer.value?.close()
        _peer.value = null
    }

    private suspend fun connect(pin: String, buttonWaitMs: Long = 0) {
        val passwordMd5 = md5Hex(pin)

        _state.value = State.Connecting("Checking PIN…")
        val check = session.checkHomesecPassword(passwordMd5)
        if (check.error != null) {
            if (errorCode(check.error) in PASSWORD_DISABLED_CODES) {
                throw IllegalStateException(PASSWORD_DISABLED_HINT)
            }
            throw IllegalStateException("PIN check failed: ${check.error}")
        }
        val ok = firstInt(check.result)
        if (ok != null && ok != 1) throw IllegalStateException("Wrong camera PIN")

        // If another client (e.g. the official app) holds the camera, ask it to let go.
        _state.value = State.Connecting("Claiming camera…")
        var kicks = 0
        while (kicks < 5) {
            val status = runCatching { session.getHomesecConnectStatus() }.getOrNull()
            val other = firstObject(status?.result)?.get("client_id")?.jsonPrimitive?.contentOrNull
            // The robot reports the literal "none" when no client holds the camera. Treating that
            // as a rival made us fire stop_camera_preview five times before every start.
            if (other.isNullOrBlank() || other == NO_CLIENT || other == CLIENT_ID) break
            runCatching { session.stopCameraPreview(other) }
            delay(1_000)
            kicks++
        }

        _state.value = State.Connecting("Starting camera…")
        var startResp = session.startCameraPreview(CLIENT_ID, passwordMd5)
        var waited = 0L
        while (startResp.error != null && errorCode(startResp.error) == ERR_CAMERA_PREVIEW_DENIED && waited < buttonWaitMs) {
            val left = (buttonWaitMs - waited) / 1_000
            _state.value = State.Connecting("Press the power button on the robot now (${left}s)")
            delay(2_000)
            waited += 2_000
            startResp = session.startCameraPreview(CLIENT_ID, passwordMd5)
        }
        if (startResp.error != null) {
            if (errorCode(startResp.error) == ERR_CAMERA_PREVIEW_DENIED) {
                val status = runCatching { firstInt(session.getCameraStatus().result) }.getOrNull()
                throw PreviewDeniedException(
                    "Remote viewing is switched off on this robot (camera status ${status ?: "unknown"}). " +
                        "Try enabling it below. If the robot still refuses, it has to be switched on once " +
                        "from the official app while the robot is on Roborock's cloud."
                )
            }
            if (errorCode(startResp.error) == ERR_TURN_SERVER_FAILED) throw IllegalStateException(TURN_SERVER_HINT)
            throw IllegalStateException("Robot refused camera preview: ${startResp.error}")
        }

        _state.value = State.Connecting("Negotiating…")
        val iceServers = mutableListOf<RtcIceServer>()
        runCatching {
            val turn = firstObject(session.getTurnServer().result) ?: return@runCatching
            val url = turn["url"]?.jsonPrimitive?.contentOrNull ?: return@runCatching
            iceServers += RtcIceServer(
                url = url,
                username = turn["user"]?.jsonPrimitive?.contentOrNull ?: "",
                password = turn["pwd"]?.jsonPrimitive?.contentOrNull ?: "",
            )
        }

        val peer = createRtcPeer(iceServers)
        _peer.value = peer

        coroutineScope {
            val offerSdp = peer.createOffer()
            val offerJson = buildJsonObject {
                put("type", "offer")
                put("sdp", offerSdp)
            }
            // The offer goes first and the candidates after it, the order that worked on the a226 and
            // Curv 2 Flow; the peer replays candidates gathered meanwhile.
            session.sendSdpToRobot(b64(offerJson))

            val localIceJob = launch {
                peer.localCandidates.collect { c ->
                    // go2rtc sends only RTP (component 1) candidates, each labelled mid "0" / index 0;
                    // the robot pairs them with the first media section whatever their own labels.
                    if (c.candidate.split(" ").getOrNull(1) == "2") return@collect
                    val json = buildJsonObject {
                        put("candidate", c.candidate)
                        put("sdpMLineIndex", 0)
                        put("sdpMid", "0")
                    }
                    runCatching { session.sendIceToRobot(b64(json)) }
                }
            }

            var answerSdp: String? = null
            var tries = 0
            while (answerSdp == null && tries < 30) {
                val devSdp = firstObject(runCatching { session.getDeviceSdp() }.getOrNull()?.result)
                    ?.get("dev_sdp")?.jsonPrimitive?.contentOrNull
                if (!devSdp.isNullOrBlank() && devSdp != "retry") {
                    val decoded = runCatching { Base64.decode(devSdp).decodeToString() }.getOrDefault(devSdp)
                    answerSdp = runCatching {
                        SignalingJson.parseToJsonElement(decoded).jsonObject["sdp"]?.jsonPrimitive?.contentOrNull
                    }.getOrNull()
                }
                if (answerSdp == null) {
                    delay(1_000)
                    tries++
                }
            }
            if (answerSdp == null) {
                localIceJob.cancel()
                throw IllegalStateException("Robot did not answer — does this model have a camera?")
            }
            peer.setRemoteAnswer(answerSdp)

            val remoteIceJob = launch {
                val seen = mutableSetOf<String>()
                repeat(30) {
                    val result = runCatching { session.getDeviceIce() }.getOrNull()?.result
                    val entries = firstObject(result)?.get("dev_ice") as? JsonArray
                    entries?.forEach { entry ->
                        val raw = (entry as? JsonPrimitive)?.contentOrNull ?: return@forEach
                        if (!seen.add(raw)) return@forEach
                        val decoded = runCatching { Base64.decode(raw).decodeToString() }.getOrNull() ?: return@forEach
                        runCatching {
                            val o = SignalingJson.parseToJsonElement(decoded).jsonObject
                            peer.addRemoteCandidate(
                                RtcIceCandidate(
                                    sdpMid = o["sdpMid"]?.jsonPrimitive?.contentOrNull,
                                    sdpMLineIndex = o["sdpMLineIndex"]?.jsonPrimitive?.intOrNull ?: 0,
                                    candidate = o["candidate"]?.jsonPrimitive?.contentOrNull ?: return@runCatching,
                                )
                            )
                        }
                    }
                    if (peer.connectionState.value == RtcConnectionState.CONNECTED) return@launch
                    delay(1_000)
                }
            }

            peer.connectionState.collect { st ->
                when (st) {
                    RtcConnectionState.CONNECTED -> {
                        _state.value = State.Streaming
                        localIceJob.cancel()
                        remoteIceJob.cancel()
                    }
                    RtcConnectionState.FAILED ->
                        throw IllegalStateException("Video connection failed")
                    RtcConnectionState.DISCONNECTED ->
                        if (_state.value is State.Streaming) throw IllegalStateException("Video connection lost")
                    else -> Unit
                }
            }
        }
    }

    private fun b64(json: JsonElement): String =
        Base64.encode(SignalingJson.encodeToString(JsonElement.serializer(), json).encodeToByteArray())

    private class PreviewDeniedException(message: String) : IllegalStateException(message)

    private companion object {
        /** Flags the official app added, step by step, to switch remote viewing on (#223: 257 -> 385 -> 417 -> 4513). */
        val ACTIVATION_FLAGS = listOf(0x80, 0xA0, 0x10A0)

        /** The a226's camera_status with nothing switched on, used if the robot can't be asked. */
        const val BASE_CAMERA_STATUS = 257

        /** Set by the robot once activation is confirmed with its Power button; writes containing it are refused. */
        const val CAMERA_AUTH_BIT = 0x4

        /** Set by the robot with [CAMERA_AUTH_BIT] once activated (4513 became 8613 on the a226). */
        const val CAMERA_ACTIVATED_BIT = 0x2000

        /** How long to keep retrying the preview while the robot waits for its Power button. */
        const val BUTTON_WAIT_MS = 90_000L

        const val CLIENT_ID = "7661636c6f63616c"
        val SignalingJson = Json { ignoreUnknownKeys = true; explicitNulls = false }

        /** Robot error for "password is disable": remote viewing is off on the device. A226 firmware says -10007. */
        val PASSWORD_DISABLED_CODES = setOf(-1007, -10007)

        /** Robot error for "camera status denied preview": the camera flag forbids streaming. */
        const val ERR_CAMERA_PREVIEW_DENIED = -10012

        /**
         * `camera_status` findings for a Qrevo Curv 2 Flow (2026-09-21), kept because they are not
         * documented anywhere: 259 (0x103) with remote viewing off, 8615 (0x21A7) when Roborock's
         * cloud enables it. **Bit 2 (0x4) is the authorization and is write-protected** —
         * `set_camera_status` rejects any value containing it with -10005, while bits 5, 7 and 13
         * write fine and do not unblock the preview. No RPC on this firmware sets `home_sec_status`.
         *
         * Tried 2026-10-10 after a Saros 10R owner described a "two-key" activation
         * (local_roborock_server issue #18, no bit values given): from 385, writing 8609 (bits 5
         * and 13 added) was accepted and kept, but pressing Power on the robot within 80 s set
         * neither bit 2 nor `home_sec_status` / `monitor_status`. The value was put back to 385.
         */
        const val CAMERA_STATUS_OFF = 259

        /**
         * Robot error for "request turnserver failed": before streaming the robot asks its server
         * for a relay and got no answer (seen on an S7 MaxV, local_roborock_server discussion #140).
         */
        const val ERR_TURN_SERVER_FAILED = -10014

        const val TURN_SERVER_HINT =
            "The robot couldn't get a video relay from the server (-10014). The camera needs a local " +
                "server with camera (TURN) support set up, and the robot paired so that it can find it. " +
                "See the server's camera documentation."

        /** `client_id` the robot returns when the camera is free. */
        const val NO_CLIENT = "none"

        const val PASSWORD_DISABLED_HINT =
            "Live video isn't switched on for this robot yet, so there is no camera pattern to check. " +
                "It needs the camera set up on your server first. Driving and pet search below still work."

        private fun errorCode(error: JsonObject?): Int? =
            error?.get("code")?.jsonPrimitive?.intOrNull

        fun md5Hex(input: String): String {
            val digest = MD5().digest(input.encodeToByteArray())
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) {
                val v = b.toInt() and 0xff
                sb.append("0123456789abcdef"[v ushr 4])
                sb.append("0123456789abcdef"[v and 0x0f])
            }
            return sb.toString()
        }

        fun firstObject(result: JsonElement?): JsonObject? = when (result) {
            is JsonObject -> result
            is JsonArray -> result.firstOrNull() as? JsonObject
            else -> null
        }

        fun firstInt(result: JsonElement?): Int? = when (result) {
            is JsonPrimitive -> result.intOrNull
            is JsonArray -> (result.firstOrNull() as? JsonPrimitive)?.intOrNull
            else -> null
        }
    }
}
