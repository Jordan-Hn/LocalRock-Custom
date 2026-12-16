package com.kodraliu.localrock.shared.device

import com.kodraliu.localrock.shared.http.ProdJson
import com.kodraliu.localrock.shared.auth.AuthRepository
import com.kodraliu.localrock.shared.demo.DemoData
import com.kodraliu.localrock.shared.model.Device
import com.kodraliu.localrock.shared.model.FirmwareStartResult
import com.kodraliu.localrock.shared.model.FirmwareUpdateInfo
import com.kodraliu.localrock.shared.model.Home
import com.kodraliu.localrock.shared.model.LastKnown
import com.kodraliu.localrock.shared.model.Product
import com.kodraliu.localrock.shared.model.Room
import com.kodraliu.localrock.shared.model.Scene
import com.kodraliu.localrock.shared.model.SceneRunResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

class DeviceRepository(
    private val deviceApi: DeviceApi,
    private val authRepository: AuthRepository,
    private val isDemo: () -> Boolean = { false },
    /** Asks one robot whether it is there: true on a reply, false on silence, throws if it could not ask. */
    private val probe: suspend (Device) -> Boolean = { it.online },
    private val cache: com.kodraliu.localrock.shared.OfflineCache = com.kodraliu.localrock.shared.OfflineCache(),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _home = MutableStateFlow<Home?>(null)
    val home: StateFlow<Home?> = _home.asStateFlow()

    /**
     * True while the server can't be reached and the screens show what was saved on the phone
     * (away from home). Commands fail until it is back.
     */
    private val _offline = MutableStateFlow(false)
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    private fun applyHome(home: Home) {
        _home.value = home
        _devicesFlow.value = home.devices.sortedForList()
        val productsByDeviceId = home.products.associateBy { it.id }
        _products.value = home.devices.mapNotNull { d -> productsByDeviceId[d.productId]?.let { d.duid to it } }.toMap()
    }

    val devices: StateFlow<List<Device>> get() = _devicesFlow

    private val _devicesFlow = MutableStateFlow<List<Device>>(emptyList())

    private val _products = MutableStateFlow<Map<String, Product>>(emptyMap())
    val productsByDuid: StateFlow<Map<String, Product>> = _products.asStateFlow()

    /** Per duid; a robot with no entry has not been asked, so its server `online` flag is all there is. */
    private val _reachability = MutableStateFlow<Map<String, Reachability>>(emptyMap())
    val reachability: StateFlow<Map<String, Reachability>> = _reachability.asStateFlow()

    /** Robots the server knows from the cloud import but has never paired; they open Add vacuum when tapped. */
    private val neverHeard = NeverHeard(scope) { duid -> deviceApi.lastKnown(duid, false).known }

    /** Never heard from, and (for a robot we can probe) the probe has said offline; see [unpairedDuids]. */
    val unpaired: StateFlow<Set<String>> = combine(neverHeard.duids, _reachability, _devicesFlow) { never, reach, devices ->
        unpairedDuids(never, reach, devices)
    }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    private var probeJob: Job? = null

    /**
     * Ask every paired robot directly whether it is reachable. Returns at once; verdicts land in
     * [reachability] as they come in. A robot keeps its previous verdict while it is re-checked,
     * so a refresh does not flicker every card through "Checking".
     */
    fun probeReachability() {
        if (isDemo()) return
        val targets = _devicesFlow.value.filter { it.localKey != null }
        probeJob?.cancel()
        _reachability.update { previous ->
            targets.associate { device ->
                val known = previous[device.duid]?.takeIf { it != Reachability.CHECKING }
                device.duid to (known ?: Reachability.CHECKING)
            }
        }
        probeJob = scope.launch {
            for (device in targets) launch {
                val verdict = try {
                    if (probe(device)) Reachability.ONLINE else Reachability.OFFLINE
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Could not ask at all (no MQTT link), which says nothing about the robot.
                    println("[VacLocal] reachability probe for ${device.duid} could not run: ${e.message}")
                    null
                }
                _reachability.update { if (verdict == null) it - device.duid else it + (device.duid to verdict) }
            }
        }
    }

    suspend fun refresh() {
        if (isDemo()) {
            val home = DemoData.home
            _home.value = home
            _devicesFlow.value = home.devices.sortedForList()
            val productsByDeviceId = home.products.associateBy { it.id }
            _products.value = home.devices.associate { it.duid to productsByDeviceId[it.productId]!! }
            return
        }
        try {
            refreshFromServer()
            _offline.value = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Away from home the server's name doesn't resolve: show the saved list instead of an error.
            val saved = cache.readText(HOME_CACHE)?.let { runCatching { ProdJson.decodeFromString(Home.serializer(), it) }.getOrNull() }
                ?: throw e
            if (_home.value == null) applyHome(saved)
            // An error the server itself sent (an expired session, say) means it was reached.
            _offline.value = e !is DeviceApiException
            if (e is DeviceApiException) throw e
        }
    }

    /**
     * Never returns: while [offline], keeps asking for the server so the away-from-home state ends
     * by itself once it is reachable again. [active] says when asking is worth the battery.
     */
    suspend fun watchForReturn(active: Flow<Boolean>) {
        combine(_offline, active) { away, ask -> away && ask }.distinctUntilChanged().collectLatest { ask ->
            while (ask) {
                try {
                    refresh()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    println("[VacLocal] still can't load the home: ${e.message}")
                }
                delay(RETURN_CHECK_MS)
            }
        }
    }

    private suspend fun refreshFromServer() {
        val token = authRepository.token() ?: error("Not logged in")
        // NOTE: do NOT call /nc/prepare here. It's an onboarding-only ("network config prepare")
        // endpoint; calling it on every refresh made local_roborock_server fabricate a phantom
        // "rr_<id>" runtime-credential device (local_key_source=onboarding_nc) that then showed up
        // as a ghost vacuum in the device list. The result was discarded anyway.
        val detail = deviceApi.getHomeDetail(token)
        val homeId = detail.resolvedHomeId ?: error("Server did not return a home id")
        val home = deviceApi.getHome(homeId)
        applyHome(home)
        cache.writeText(HOME_CACHE, ProdJson.encodeToString(Home.serializer(), home))
        neverHeard.refresh(home.devices)
    }

    /** Create (or look up by name) a cloud room in the current home. */
    suspend fun createRoom(name: String): Room {
        if (isDemo()) error("Rooms can't be renamed in demo mode")
        val homeId = _home.value?.id ?: error("Home not loaded")
        return deviceApi.createRoom(homeId, name)
    }

    suspend fun voicePackages(model: String): JsonElement {
        if (isDemo()) error("Voice packs are not available in demo mode")
        return deviceApi.voicePackages(model)
    }

    /** Routines saved for [duid] (made in the official app; local_roborock_server keeps them). */
    suspend fun scenes(duid: String): List<Scene> {
        if (isDemo()) return emptyList()
        val key = "$duid/scenes.json"
        val serializer = kotlinx.serialization.builtins.ListSerializer(Scene.serializer())
        return try {
            deviceApi.getScenes(duid).also { cache.writeText(key, ProdJson.encodeToString(serializer, it)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            cache.readText(key)?.let { runCatching { ProdJson.decodeFromString(serializer, it) }.getOrNull() } ?: throw e
        }
    }

    suspend fun createScene(duid: String, name: String, param: kotlinx.serialization.json.JsonObject): Scene {
        if (isDemo()) error("Routines can't be saved in demo mode")
        return deviceApi.createScene(name, duid, home.value?.id, param)
    }

    suspend fun updateSceneParam(sceneId: Long, param: kotlinx.serialization.json.JsonObject) {
        if (isDemo()) error("Routines can't be saved in demo mode")
        deviceApi.updateSceneParam(sceneId, param)
    }

    /** Renames the robot on the server, then reloads the home so every screen shows the new name. */
    suspend fun renameDevice(duid: String, name: String) {
        if (isDemo()) error("The robot can't be renamed in demo mode")
        deviceApi.renameDevice(duid, name)
        refresh()
        if (devices.value.find { it.duid == duid }?.name != name) error("The server didn't keep the new name")
    }

    suspend fun renameScene(sceneId: Long, name: String) {
        if (isDemo()) error("Routines can't be renamed in demo mode")
        deviceApi.renameScene(sceneId, name)
    }

    suspend fun deleteScene(sceneId: Long) {
        if (isDemo()) error("Routines can't be deleted in demo mode")
        deviceApi.deleteScene(sceneId)
    }

    suspend fun runScene(sceneId: Long): SceneRunResult {
        if (isDemo()) error("Routines can't be run in demo mode")
        return deviceApi.executeScene(sceneId)
    }

    /** What the server last heard from [duid], or null in demo mode or when it has heard nothing. */
    suspend fun lastKnown(duid: String, includeMap: Boolean = true): LastKnown? {
        if (isDemo()) return null
        // The list cards' copy (no map) is saved, so the cards still show the robot's last state away from home.
        val key = "$duid/last-known.json"
        return try {
            deviceApi.lastKnown(duid, includeMap).takeIf { it.known }
                ?.also { if (!includeMap) cache.writeText(key, ProdJson.encodeToString(LastKnown.serializer(), it)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (includeMap) throw e
            cache.readText(key)?.let { runCatching { ProdJson.decodeFromString(LastKnown.serializer(), it) }.getOrNull() } ?: throw e
        }
    }

    suspend fun startFirmwareUpdate(duid: String): FirmwareStartResult {
        if (isDemo()) return FirmwareStartResult(false, null, "Updates are not available in demo mode")
        return deviceApi.startFirmwareUpdate(duid)
    }

    suspend fun checkFirmwareUpdate(duid: String): FirmwareUpdateInfo? {
        if (isDemo()) {
            val fv = _devicesFlow.value.find { it.duid == duid }?.fv
            return FirmwareUpdateInfo(currentVersion = fv, version = fv, updatable = false)
        }
        return deviceApi.checkFirmwareUpdate(duid)
    }

    private companion object {
        const val HOME_CACHE = "home.json"

        /** How often the server is looked for while away from home. */
        const val RETURN_CHECK_MS = 5_000L
    }
}
