package com.kodraliu.localrock.ui.vacuum

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Route
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import com.kodraliu.localrock.ui.LandscapeImmersive
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kodraliu.localrock.shared.vacuum.camera.CameraLiveSession
import com.kodraliu.localrock.shared.webrtc.RtcVideoView
import com.kodraliu.localrock.shared.webrtc.liveViewSupported
import com.kodraliu.localrock.ui.AppColors
import com.kodraliu.localrock.ui.LocalAppContainer
import com.kodraliu.localrock.ui.rememberMicrophonePermissionRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The tabs under the live video, as the official remote view has them. */
enum class RemoteTab(val label: String) { DRIVE("Remote control"), PET("Search for pet") }

private val PanelColor = Color(0xFF16191D)

/**
 * Remote view: the robot's live camera on top, and underneath it the controls that are used while
 * watching: hold-to-drive arrows, or the pet search. Driving works without video too, so the screen
 * is useful while the camera can't stream.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraLiveViewScreen(
    viewModel: VacuumViewModel,
    onBack: () -> Unit,
    onPinGo: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") initialTab: RemoteTab = RemoteTab.DRIVE,
) {
    val container = LocalAppContainer.current
    val duid = viewModel.repository.duid
    val repository = viewModel.repository
    val scope = rememberCoroutineScope()
    val liveSession = remember { CameraLiveSession(viewModel.repository.session) }
    val state by liveSession.state.collectAsState()
    val peer by liveSession.peer.collectAsState()
    val micOn by liveSession.micOn.collectAsState()
    val status by repository.status.collectAsState()
    // A call pauses the robot; if it was cleaning, the clean carries on once the call ends.
    val resumeAfterCall = remember { mutableStateOf(false) }
    val endCall: suspend () -> Unit = {
        liveSession.setCall(false)
        if (resumeAfterCall.value) {
            resumeAfterCall.value = false
            runCatching { repository.resumeCleaning() }
        }
    }
    val askMic = rememberMicrophonePermissionRequest { granted ->
        if (granted) {
            resumeAfterCall.value = status.state in CALL_RESUMABLE_STATES
            scope.launch { liveSession.setCall(true) }
        } else container.messages.error("Allow the microphone to talk through the robot")
    }
    val parsedMap by repository.parsedMap.collectAsState()
    var settingsOpen by remember { mutableStateOf(false) }
    // The official remote view is a landscape, full-screen video with the controls laid over it.
    LandscapeImmersive()
    var pin by remember { mutableStateOf(container.appSettings.cameraPin(duid) ?: "") }

    // Manual control (app_rc_start) pauses whatever the robot is doing, so it is taken only when an
    // arrow is first held. Just watching leaves a clean running.
    val rcStarted = remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            val resume = resumeAfterCall.value && liveSession.micOn.value
            liveSession.dispose()
            // The screen's own scope ends with it, so these go through the view model, which outlives it.
            if (rcStarted.value) viewModel.run(onError = {}) { it.stopRemoteControl() }
            else if (resume) viewModel.run(onError = {}) { it.resumeCleaning() }
        }
    }
    LaunchedEffect(Unit) {
        // With a saved PIN the video starts straight away, as the official app's does.
        if (liveViewSupported && pin.isNotBlank()) liveSession.start(pin)
    }

    val drive: suspend (Double, Double) -> Unit = { v, o ->
        if (!rcStarted.value) {
            rcStarted.value = true
            runCatching { repository.startRemoteControl() }
        }
        runCatching { repository.moveRemote(v, o, 700) }
    }
    val streaming = state is CameraLiveSession.State.Streaming

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VideoArea(
                state = state,
                peer = peer,
                pin = pin,
                onPinChange = { pin = it },
                onConnect = {
                    container.appSettings.setCameraPin(duid, pin)
                    liveSession.start(pin)
                },
                onSetPinOnRobot = {
                    container.appSettings.setCameraPin(duid, pin)
                    liveSession.setPinAndStart(pin)
                },
                onRetry = { liveSession.start(pin) },
                onEnable = { liveSession.enableAndStart(pin) },
                onChangePin = {
                    container.appSettings.setCameraPin(duid, null)
                    pin = ""
                    liveSession.stop()
                },
            )
        }

        // Top left: back, settings, and the call button that talks through the robot.
        Row(
            Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OverlayCircle(Icons.AutoMirrored.Filled.ArrowBack, "Go back", onClick = onBack)
            OverlayCircle(Icons.Default.Settings, "Video settings", onClick = { settingsOpen = true })
            OverlayCircle(
                icon = if (micOn) Icons.Default.CallEnd else Icons.Default.Call,
                label = if (micOn) "Stop talking through the robot" else "Talk through the robot",
                color = if (micOn) Color(0xFFE53935) else Color(0xFF2DBE60),
                enabled = streaming,
                onClick = { if (micOn) scope.launch { endCall() } else askMic() },
            )
        }

        // Right: the map, and the robot's camera tasks.
        Surface(
            modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(top = 12.dp, end = 12.dp).width(190.dp),
            shape = RoundedCornerShape(24.dp),
            color = OverlayColor,
            contentColor = Color.White,
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                parsedMap?.let { map ->
                    SavedMapImage(map, Modifier.fillMaxWidth().height(140.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelButton(Icons.Default.LocationOn, "Pin n Go", Modifier.weight(1f), onClick = onPinGo)
                    PanelButton(Icons.Default.Route, "Cruise", Modifier.weight(1f)) {
                        viewModel.run("Cruising") { it.startCruise() }
                    }
                }
                PanelButton(Icons.Default.Pets, "Search for the Pet", Modifier.fillMaxWidth(), horizontal = true) {
                    viewModel.run("Looking for your pet") { it.startPetSearch() }
                }
            }
        }

        // Bottom left: forward and back. Bottom right: turning on the spot.
        Row(
            Modifier.align(Alignment.BottomStart).safeDrawingPadding().padding(start = 40.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            HoldButton(Icons.Default.KeyboardArrowUp, "Forward", onHold = { drive(0.3, 0.0) }, onRelease = {})
            HoldButton(Icons.Default.KeyboardArrowDown, "Backward", onHold = { drive(-0.2, 0.0) }, onRelease = {})
        }
        Row(
            Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(end = 40.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            HoldButton(Icons.AutoMirrored.Filled.RotateLeft, "Turn left", onHold = { drive(0.0, 0.6) }, onRelease = {})
            HoldButton(Icons.AutoMirrored.Filled.RotateRight, "Turn right", onHold = { drive(0.0, -0.6) }, onRelease = {})
        }
    }

    if (settingsOpen) {
        RemoteSettingsDialog(
            onQuality = { hd -> viewModel.run(if (hd) "HD video" else "SD video") { it.setVideoQuality(hd) } },
            onChangePin = {
                settingsOpen = false
                container.appSettings.setCameraPin(duid, null)
                pin = ""
                liveSession.stop()
            },
            onDismiss = { settingsOpen = false },
        )
    }
}

/** Cleaning states a call interrupts; the clean is resumed when the call ends. */
private val CALL_RESUMABLE_STATES = setOf(
    com.kodraliu.localrock.shared.vacuum.VacuumStateCodes.CLEANING,
    com.kodraliu.localrock.shared.vacuum.VacuumStateCodes.SEGMENT_CLEANING,
    com.kodraliu.localrock.shared.vacuum.VacuumStateCodes.ZONED_CLEANING,
    com.kodraliu.localrock.shared.vacuum.VacuumStateCodes.SPOT_CLEANING,
)

/** Grey see-through background of the buttons and panel laid over the video, as in the official view. */
private val OverlayColor = Color(0xFF8A8F96).copy(alpha = 0.55f)

@Composable
private fun OverlayCircle(icon: ImageVector, label: String, color: Color = OverlayColor, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) color else color.copy(alpha = 0.3f),
        contentColor = Color.White,
        modifier = Modifier.size(42.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) }
    }
}

@Composable
private fun PanelButton(icon: ImageVector, label: String, modifier: Modifier, horizontal: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        if (horizontal) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        } else {
            Column(Modifier.padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, Modifier.size(18.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** The gear: video quality, and changing the camera pattern this phone uses. */
@Composable
private fun RemoteSettingsDialog(onQuality: (Boolean) -> Unit, onChangePin: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = PanelColor, contentColor = Color.White) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Video", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onQuality(true) }) { Text("HD", color = Color.White) }
                    OutlinedButton(onClick = { onQuality(false) }) { Text("SD", color = Color.White) }
                }
                TextButton(onClick = onChangePin) { Text("Change camera pattern", color = Color.White) }
            }
        }
    }
}

@Composable
private fun VideoArea(
    state: CameraLiveSession.State,
    peer: com.kodraliu.localrock.shared.webrtc.RtcPeer?,
    pin: String,
    onPinChange: (String) -> Unit,
    onConnect: () -> Unit,
    onSetPinOnRobot: () -> Unit,
    onRetry: () -> Unit,
    onEnable: () -> Unit,
    onChangePin: () -> Unit,
) {
    if (!liveViewSupported) {
        CameraMessage("Live video isn't available on this platform yet. You can still drive below.")
        return
    }
    when (state) {
        is CameraLiveSession.State.Idle -> {
            // The pattern pad needs more room than the video frame, so it opens over the screen.
            var unlocking by remember { mutableStateOf(false) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Default.Lock, null, Modifier.size(36.dp), tint = Color.White)
                Spacer(Modifier.height(8.dp))
                Text("The live video is locked with the camera pattern.", color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { unlocking = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Brand, contentColor = Color.White),
                ) { Text("Unlock live video") }
            }
            if (unlocking) {
                Dialog(onDismissRequest = { unlocking = false }) {
                    Surface(shape = RoundedCornerShape(28.dp), color = PanelColor) {
                        PinEntry(
                            pin = pin,
                            onPinChange = onPinChange,
                            onConnect = { unlocking = false; onConnect() },
                            onSetPinOnRobot = { unlocking = false; onSetPinOnRobot() },
                        )
                    }
                }
            }
        }
        is CameraLiveSession.State.Connecting -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color.White)
            Spacer(Modifier.height(12.dp))
            Text(state.stage, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
        is CameraLiveSession.State.Streaming -> Box(Modifier.fillMaxSize()) {
            peer?.let { RtcVideoView(it, Modifier.fillMaxSize()) }
        }
        is CameraLiveSession.State.Failed -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        ) {
            Icon(Icons.Default.VideocamOff, null, Modifier.size(36.dp), tint = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(state.message, color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            if (state.canEnable) {
                Button(
                    onClick = onEnable,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Brand, contentColor = Color.White),
                ) { Text("Try to enable remote viewing") }
            } else {
                Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = AppColors.Brand, contentColor = Color.White)) { Text("Retry") }
            }
            TextButton(onClick = onChangePin) { Text("Change PIN", color = Color.White) }
        }
    }
}

@Composable
private fun HoldButton(icon: ImageVector, label: String, onHold: suspend () -> Unit, onRelease: suspend () -> Unit) {
    val scope = rememberCoroutineScope()
    val hold by rememberUpdatedState(onHold)
    val release by rememberUpdatedState(onRelease)
    var pressed by remember { mutableIntStateOf(0) }
    Surface(
        shape = CircleShape,
        color = if (pressed > 0) AppColors.Brand else OverlayColor,
        contentColor = Color.White,
        modifier = Modifier.size(64.dp).pointerInput(Unit) {
            detectTapGestures(onPress = {
                pressed++
                val job = scope.launch {
                    while (isActive) {
                        hold()
                        delay(450)
                    }
                }
                tryAwaitRelease()
                job.cancel()
                pressed--
                scope.launch { release() }
            })
        },
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, modifier = Modifier.size(30.dp)) }
    }
}

@Composable
private fun PinEntry(
    pin: String,
    onPinChange: (String) -> Unit,
    onConnect: () -> Unit,
    onSetPinOnRobot: () -> Unit,
) {
    // Newer models draw the camera PIN as a pattern; older ones type it.
    var typed by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
    ) {
        Text(
            if (typed) "Enter the camera PIN, or pick a new one and set it on the robot."
            else "Draw the camera pattern, or draw a new one and set it on the robot.",
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
        if (typed) {
            OutlinedTextField(
                value = pin,
                onValueChange = onPinChange,
                label = { Text("Camera PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
        } else {
            PatternPinInput(onPattern = onPinChange)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onConnect,
                enabled = pin.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Brand, contentColor = Color.White),
            ) { Text("Start video") }
            TextButton(onClick = onSetPinOnRobot, enabled = pin.isNotBlank()) { Text("Set on robot", color = Color.White) }
        }
        TextButton(onClick = { typed = !typed; onPinChange("") }) {
            Text(if (typed) "Draw a pattern instead" else "Type a PIN instead", color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun CameraMessage(text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
        Icon(Icons.Default.VideocamOff, null, Modifier.size(36.dp), tint = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(text, color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
    }
}
