package com.eljedai.linkdroid

import android.app.Application
import android.content.Context
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class AdbViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdbRepository(app)
    private val mutex = Mutex()
    private val prefs = app.getSharedPreferences("linkdroid-settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var slowHintJob: Job? = null
    private var recordJob: Job? = null
    private val models = mutableMapOf<String, String>()
    private val enriching = mutableSetOf<String>()
    private var savedDevices: Map<String, SavedDevice> = emptyMap()

    init {
        _state.update { it.copy(manualHistory = storedManualHistory()) }
        repo.startDiscovery()
        startScan()
        viewModelScope.launch {
            savedDevices = repo.savedDevices()
            _state.update { it.copy(candidates = candidatesFor(repo.state())) }
        }
        viewModelScope.launch {
            repo.mdns.state.collect { discovery -> onDiscovery(discovery) }
        }
    }

    /** Starts (or restarts) the automatic scan. The Scan screen is always the home screen. */
    fun startScan(forceRestart: Boolean = false) {
        if (_state.value.connected) return
        slowHintJob?.cancel()

        _state.update {
            it.copy(
                screen = Screen.SCAN,
                phase = Phase.SEARCHING,
                busy = false,
                pairPrompt = null,
                candidates = candidatesFor(repo.state()),
                message = "Buscando dispositivos por WiFi…",
            )
        }

        val status = repo.state().status
        if (forceRestart || status == "STOPPED" || status == "FAILED") {
            repo.restartDiscovery()
        }

        slowHintJob = viewModelScope.launch {
            delay(8_000)
            val live = _state.value
            if (live.connected || live.busy || live.pairPrompt != null || live.candidates.isNotEmpty()) {
                return@launch
            }
            _state.update {
                it.copy(
                    message = "Aún no veo dispositivos. Activa la depuración inalámbrica y mantén la pantalla encendida.",
                )
            }
        }
    }

    fun rescan() {
        startScan(forceRestart = true)
    }

    fun restartDiscovery() {
        startScan(forceRestart = true)
    }

    fun onAppForeground() {
        val live = _state.value
        if (live.connected || live.busy || live.pairPrompt != null) return
        val status = repo.state().status
        startScan(forceRestart = status == "STOPPED" || status == "FAILED")
    }

    fun goToScan() {
        if (_state.value.connected) {
            _state.update { it.copy(screen = Screen.SCAN) }
        } else {
            startScan()
        }
    }

    fun openScreen(screen: Screen) {
        if (screen == Screen.SCAN) {
            goToScan()
            return
        }
        if (!_state.value.connected) {
            goToScan()
            return
        }
        _state.update { it.copy(screen = screen) }
        when (screen) {
            Screen.DEVICE -> loadDeviceStatus()
            Screen.APPS -> if (_state.value.packages.isEmpty() && !_state.value.busy) refreshPackages()
            Screen.SCREEN -> {
                loadDpi()
                checkScreenrecord()
            }
            Screen.SOUNDS -> loadSounds()
            Screen.FILES -> refreshFiles()
            Screen.SCAN -> Unit
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun selectCandidate(candidate: DeviceCandidate) {
        if (_state.value.busy) return
        slowHintJob?.cancel()
        viewModelScope.launch {
            mutex.withLock {
                _state.update {
                    it.copy(
                        phase = Phase.CONNECTING,
                        busy = true,
                        pairPrompt = null,
                        message = "Conectando a ${candidate.displayName}…",
                    )
                }
                val endpoint = AdbEndpoint(candidate.name, candidate.host, candidate.port)
                if (tryConnect(endpoint)) return@withLock

                val discovery = repo.state()
                val pairs = discovery.pair.filter { sameDevice(it, endpoint) }
                if (pairs.isNotEmpty()) {
                    val target = discovery.connect.firstOrNull { sameDevice(it, endpoint) } ?: endpoint
                    openPairingFor(target, pairs, discovery.connect, candidate.displayName)
                } else {
                    _state.update {
                        it.copy(
                            phase = Phase.ERROR,
                            busy = false,
                            message = "No pude conectar a ${candidate.displayName}. Puede necesitar emparejamiento: ábrelo en el dispositivo y vuelve a intentarlo.",
                        )
                    }
                }
            }
        }
    }

    fun submitPair(code: String) {
        val prompt = _state.value.pairPrompt ?: return
        if (code.isBlank() || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update {
                    it.copy(
                        phase = Phase.PAIRING,
                        busy = true,
                        message = "Emparejando con ${prompt.name}…",
                    )
                }
                try {
                    repo.pair(prompt.host, prompt.port, code)
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(
                            phase = Phase.ERROR,
                            busy = false,
                            message = "No se pudo emparejar: ${error.friendly()}",
                        )
                    }
                    return@withLock
                }

                _state.update { it.copy(message = "Emparejado. Esperando la conexión…") }
                val deadline = System.currentTimeMillis() + 14_000
                var discovery = repo.state()
                while (System.currentTimeMillis() < deadline && discovery.connect.isEmpty()) {
                    delay(400)
                    discovery = repo.state()
                }

                val fresh = discovery.connect.firstOrNull { endpoint ->
                    prompt.connectEndpoint?.let { sameDevice(it, endpoint) } ?: true
                } ?: discovery.connect.firstOrNull()
                val fallback = prompt.connectEndpoint
                val target = fresh ?: fallback
                if (target != null && tryConnect(target)) return@withLock

                _state.update {
                    it.copy(
                        phase = Phase.ERROR,
                        busy = false,
                        pairPrompt = null,
                        message = "Emparejado, pero aún no anuncia conexión. Mantén la depuración inalámbrica activa y toca el dispositivo.",
                    )
                }
            }
        }
    }

    fun dismissPair() {
        _state.update { it.copy(pairPrompt = null, busy = false) }
        if (!_state.value.connected) startScan()
    }

    fun disconnect() {
        viewModelScope.launch {
            mutex.withLock {
                slowHintJob?.cancel()
                recordJob?.cancel()
                if (_state.value.recording) runCatching { repo.stopScreenrecord() }
                repo.close()
                _state.value = UiState(
                    message = "Desconectado. Volviendo a buscar dispositivos…",
                    manualHistory = storedManualHistory(),
                )
                startScan(forceRestart = true)
            }
        }
    }

    /** Closes every ADB connection and stops discovery. Used when leaving the app. */
    fun shutdown() {
        recordJob?.cancel()
        runCatching { repo.close() }
        runCatching { repo.stopDiscovery() }
        _state.value = UiState()
    }

    fun renameDevice(alias: String) {
        val device = _state.value.device ?: return
        val cleaned = alias.trim()
        viewModelScope.launch {
            repo.setAlias(device.serial, cleaned)
            val previous = savedDevices[device.serial]
            savedDevices = savedDevices + (
                device.serial to SavedDevice(
                    serial = device.serial,
                    model = previous?.model ?: device.model,
                    manufacturer = previous?.manufacturer ?: device.manufacturer,
                    alias = cleaned,
                )
                )
            _state.update {
                it.copy(
                    deviceAlias = cleaned.takeIf { value -> value.isNotBlank() },
                    device = it.device?.copy(alias = cleaned.takeIf { value -> value.isNotBlank() }),
                    candidates = it.candidates.map { candidate ->
                        if (candidate.serial == device.serial) {
                            candidate.copy(alias = cleaned.takeIf { value -> value.isNotBlank() })
                        } else {
                            candidate
                        }
                    },
                )
            }
        }
    }

    fun installApk(uri: Uri) {
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Copiando APK…") }
                var file: File? = null
                try {
                    file = withContext(Dispatchers.IO) { copyToCache(uri, "linkdroid-install.apk") }
                    _state.update { it.copy(message = "Instalando ${file.name}…") }
                    repo.install(file)
                    val packages = repo.packages()
                    _state.update {
                        it.copy(
                            busy = false,
                            packages = packages,
                            message = "APK instalado correctamente.",
                        )
                    }
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "No se pudo instalar: ${error.friendly()}",
                        )
                    }
                } finally {
                    file?.let { runCatching { it.delete() } }
                }
            }
        }
    }

    fun uninstall(packageName: String) {
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Desinstalando $packageName…") }
                try {
                    repo.uninstall(packageName)
                    val packages = repo.packages()
                    _state.update {
                        it.copy(
                            busy = false,
                            packages = packages,
                            message = "$packageName desinstalado.",
                        )
                    }
                } catch (error: Throwable) {
                    val systemApp = runCatching { repo.isSystemPackage(packageName) }.getOrDefault(false)
                    _state.update {
                        it.copy(
                            busy = false,
                            hidePrompt = if (systemApp) packageName else null,
                            message = if (systemApp) "" else "No se pudo desinstalar: ${error.friendly()}",
                        )
                    }
                }
            }
        }
    }

    fun hideApp(packageName: String) {
        val device = _state.value.device ?: return
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update {
                    it.copy(
                        hidePrompt = null,
                        busy = true,
                        message = "Ocultando $packageName…",
                    )
                }
                try {
                    val cleared = runCatching { repo.clearAppData(packageName) }.getOrDefault(false)
                    repo.disablePackage(packageName)
                    val hidden = _state.value.hiddenPackages + packageName
                    repo.saveHiddenApps(device.serial, hidden)
                    _state.update {
                        it.copy(
                            busy = false,
                            hiddenPackages = hidden,
                            showHidden = false,
                            query = "",
                            message = if (cleared) {
                                "$packageName ocultada: datos y caché borrados y app desactivada."
                            } else {
                                "$packageName desactivada, pero no se pudieron borrar sus datos."
                            },
                        )
                    }
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "No se pudo ocultar $packageName: ${error.friendly()}",
                        )
                    }
                }
            }
        }
    }

    fun reEnableApp(packageName: String) {
        val device = _state.value.device ?: return
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update {
                    it.copy(busy = true, message = "Reactivando $packageName…")
                }
                try {
                    repo.enablePackage(packageName)
                    val hidden = _state.value.hiddenPackages - packageName
                    repo.saveHiddenApps(device.serial, hidden)
                    _state.update {
                        it.copy(
                            busy = false,
                            hiddenPackages = hidden,
                            showHidden = false,
                            query = "",
                            message = "$packageName reactivada.",
                        )
                    }
                    refreshPackages()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "No se pudo reactivar $packageName: ${error.friendly()}",
                        )
                    }
                }
            }
        }
    }

    fun toggleHidden() {
        if (_state.value.busy) return
        _state.update { it.copy(showHidden = !it.showHidden, query = "") }
    }

    fun dismissHidePrompt() {
        _state.update { it.copy(hidePrompt = null, message = "") }
    }

    fun refreshPackages() {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Cargando aplicaciones…") }
                try {
                    val packages = repo.packages()
                    _state.update {
                        it.copy(busy = false, packages = packages, message = "${packages.size} aplicaciones.")
                    }
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo leer la lista: ${error.friendly()}")
                    }
                }
            }
        }
    }

    // ----- DPI -------------------------------------------------------------------------------

    fun loadDpi() {
        if (!_state.value.connected) return
        viewModelScope.launch {
            _state.update { it.copy(dpiLoading = true) }
            try {
                val output = repo.run("wm density")
                val physical = parseDensity(output, "Physical")
                val current = parseDensity(output, "Override") ?: physical ?: 300
                _state.update {
                    it.copy(
                        dpiCurrent = current,
                        dpiPhysical = physical ?: current,
                        dpiLoading = false,
                    )
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        dpiLoading = false,
                        message = "No se pudo leer el DPI: ${error.friendly()}",
                    )
                }
            }
        }
    }

    fun applyDpi(dpi: Int) {
        if (!_state.value.connected || _state.value.busy) return
        if (dpi !in 160..340) {
            _state.update { it.copy(message = "El DPI debe estar entre 160 y 340.") }
            return
        }
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Aplicando DPI $dpi…") }
                try {
                    repo.run("wm density $dpi")
                    _state.update {
                        it.copy(
                            busy = false,
                            dpiCurrent = dpi,
                            message = "DPI cambiado a $dpi. Si algo no se ve bien, restaura el original.",
                        )
                    }
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo cambiar el DPI: ${error.friendly()}")
                    }
                }
            }
        }
    }

    fun restoreDpi() {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Restaurando el DPI original…") }
                try {
                    repo.run("wm density reset")
                    _state.update { it.copy(busy = false, message = "DPI restaurado.") }
                    loadDpi()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo restaurar el DPI: ${error.friendly()}")
                    }
                }
            }
        }
    }

    // ----- Estado del dispositivo ------------------------------------------------------------

    fun loadDeviceStatus(silent: Boolean = false) {
        val live = _state.value
        if (!live.connected || live.statsLoading) return
        viewModelScope.launch {
            _state.update { it.copy(statsLoading = true) }
            try {
                val (battery, stats) = repo.deviceStatus()
                _state.update {
                    it.copy(battery = battery, stats = stats, statsLoading = false)
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        statsLoading = false,
                        message = if (silent) it.message else "No se pudo leer el estado: ${error.friendly()}",
                    )
                }
            }
        }
    }

    // ----- Pantalla: captura y grabación ------------------------------------------------------

    fun checkScreenrecord() {
        if (!_state.value.connected || _state.value.recordAvailable != null) return
        viewModelScope.launch {
            val available = runCatching { repo.hasScreenrecord() }.getOrDefault(false)
            _state.update { it.copy(recordAvailable = available) }
        }
    }

    fun captureScreen() {
        val live = _state.value
        if (!live.connected || live.captureBusy) return
        viewModelScope.launch {
            _state.update { it.copy(captureBusy = true) }
            try {
                val file = repo.captureScreenshot()
                _state.update {
                    it.copy(
                        captureBusy = false,
                        capturePath = file.absolutePath,
                        captureFresh = true,
                        message = "Captura lista.",
                    )
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(captureBusy = false, message = "No se pudo capturar: ${error.friendly()}")
                }
            }
        }
    }

    fun consumeCapture() {
        if (_state.value.captureFresh) {
            _state.update { it.copy(captureFresh = false) }
        }
    }

    fun startRecording(seconds: Int) {
        val live = _state.value
        if (!live.connected || live.recording || live.recordBusy) return
        if (seconds !in 5..180) {
            _state.update { it.copy(message = "La grabación debe durar entre 5 y 180 segundos.") }
            return
        }
        if (live.recordAvailable == false) {
            _state.update { it.copy(message = "Este dispositivo no admite grabación de pantalla.") }
            return
        }

        recordJob?.cancel()
        recordJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    recordBusy = true,
                    recording = false,
                    recordSeconds = seconds,
                    recordElapsed = 0,
                    recordPath = null,
                )
            }
            try {
                repo.startScreenrecord(seconds)
                delay(1_200)
                if (!repo.screenrecordRunning()) {
                    _state.update {
                        it.copy(
                            recordBusy = false,
                            recording = false,
                            message = "No se pudo iniciar la grabación en el dispositivo.",
                        )
                    }
                    return@launch
                }

                val startedAt = SystemClock.elapsedRealtime()
                _state.update {
                    it.copy(recording = true, recordBusy = false, message = "Grabando pantalla…")
                }
                while (true) {
                    delay(500)
                    val elapsed = ((SystemClock.elapsedRealtime() - startedAt) / 1000).toInt()
                    _state.update { it.copy(recordElapsed = elapsed.coerceAtMost(seconds)) }
                    val running = runCatching { repo.screenrecordRunning() }.getOrDefault(false)
                    if (!running || elapsed >= seconds + 2) break
                }

                delay(400)
                val file = runCatching { repo.collectRecording() }.getOrNull()
                _state.update {
                    it.copy(
                        recording = false,
                        recordBusy = false,
                        recordPath = file?.absolutePath ?: it.recordPath,
                        message = if (file != null) {
                            "Grabación lista."
                        } else {
                            "No se pudo recuperar la grabación."
                        },
                    )
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        recording = false,
                        recordBusy = false,
                        message = "No se pudo grabar: ${error.friendly()}",
                    )
                }
            }
        }
    }

    fun stopRecording() {
        if (!_state.value.recording) return
        viewModelScope.launch {
            runCatching { repo.stopScreenrecord() }
        }
    }

    fun saveMedia(path: String, video: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = File(path)
                require(file.exists()) { "el archivo ya no existe" }
                val resolver = getApplication<Application>().contentResolver
                val mime = if (video) "video/mp4" else "image/png"
                val relative = if (video) "Movies/LinkDroid" else "Pictures/LinkDroid"
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    } else {
                        val dir = File(
                            Environment.getExternalStoragePublicDirectory(
                                if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES,
                            ),
                            "LinkDroid",
                        )
                        dir.mkdirs()
                        put(MediaStore.MediaColumns.DATA, File(dir, file.name).absolutePath)
                    }
                }

                val collection = if (video) {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
                val uri = resolver.insert(collection, values) ?: error("no se pudo crear el archivo")
                resolver.openOutputStream(uri).use { output ->
                    requireNotNull(output) { "no se pudo escribir el archivo" }
                    file.inputStream().use { it.copyTo(output) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                _state.update { it.copy(message = "Guardado en la galería.") }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(message = "No se pudo guardar: ${error.friendly()}")
                }
            }
        }
    }

    // ----- Código manual ----------------------------------------------------------------------

    fun runManual(raw: String) {
        val command = raw.trim()
        val live = _state.value
        if (command.isEmpty() || live.manualRunning) return
        if (!live.connected) {
            _state.update { it.copy(manualOutput = "No hay dispositivo conectado.") }
            return
        }

        viewModelScope.launch {
            val history = (listOf(command) + live.manualHistory.filter { it != command })
                .take(MANUAL_HISTORY_LIMIT)
            saveManualHistory(history)
            _state.update { it.copy(manualRunning = true, manualHistory = history) }

            val started = SystemClock.elapsedRealtime()
            val rawOutput = try {
                repo.manualShell(command)
            } catch (failure: Throwable) {
                "Error: ${failure.friendly()}"
            }
            val elapsed = SystemClock.elapsedRealtime() - started
            val body = rawOutput.trimEnd().ifBlank { "(sin salida)" }
            val truncated = if (rawOutput.length >= 65_000) "\n[Salida truncada a 64 KB]" else ""

            _state.update {
                it.copy(
                    manualRunning = false,
                    manualOutput = buildString {
                        append("$ ").append(command).append('\n')
                        append(body).append(truncated)
                        append("\n\n(").append(elapsed).append(" ms)")
                    },
                )
            }
        }
    }

    fun clearManualOutput() {
        _state.update { it.copy(manualOutput = "") }
    }

    fun clearManualHistory() {
        saveManualHistory(emptyList())
        _state.update { it.copy(manualHistory = emptyList()) }
    }

    private fun saveManualHistory(history: List<String>) {
        prefs.edit()
            .putString(KEY_MANUAL_HISTORY, history.joinToString(SEPARATOR))
            .apply()
    }

    private fun storedManualHistory(): List<String> =
        prefs.getString(KEY_MANUAL_HISTORY, "").orEmpty()
            .split(SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MANUAL_HISTORY_LIMIT)

    // ----- Sonidos ---------------------------------------------------------------------------

    fun loadSounds() {
        if (!_state.value.connected) return
        viewModelScope.launch {
            _state.update { it.copy(soundsLoading = true) }
            try {
                refreshSoundsBlocking()
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        soundsLoading = false,
                        message = "No se pudieron leer los sonidos: ${error.friendly()}",
                    )
                }
            }
        }
    }

    fun setRingtone(uri: Uri) {
        applySound(uri, ringtone = true)
    }

    fun setNotificationSound(uri: Uri) {
        applySound(uri, ringtone = false)
    }

    private fun applySound(uri: Uri, ringtone: Boolean) {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                val label = if (ringtone) "tono de llamada" else "sonido de notificación"
                val directory = if (ringtone) "/sdcard/Ringtones" else "/sdcard/Notifications"
                _state.update { it.copy(busy = true, message = "Enviando $label…") }
                var file: File? = null
                try {
                    val name = displayName(uri)
                        ?: if (ringtone) "linkdroid-ringtone.mp3" else "linkdroid-notification.mp3"
                    file = withContext(Dispatchers.IO) { copyToCache(uri, name) }
                    val remote = "$directory/$name"
                    repo.createDirectory(directory)
                    repo.pushFile(file, remote)
                    repo.scanMedia(remote)
                    delay(1_500)
                    val contentUri = repo.mediaContentUri(name)
                        ?: error("el sistema no indexó el archivo de audio")
                    repo.run(
                        "settings put system ${if (ringtone) "ringtone" else "notification_sound"} $contentUri",
                    )
                    _state.update {
                        it.copy(
                            busy = false,
                            message = if (ringtone) {
                                "Tono de llamada establecido."
                            } else {
                                "Sonido de notificación establecido."
                            },
                        )
                    }
                    refreshSoundsBlocking()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo aplicar el $label: ${error.friendly()}")
                    }
                } finally {
                    file?.let { runCatching { it.delete() } }
                }
            }
        }
    }

    fun resetSounds() {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Restaurando sonidos del sistema…") }
                try {
                    repo.run("settings delete system ringtone")
                    repo.run("settings delete system notification_sound")
                    _state.update {
                        it.copy(busy = false, message = "Sonidos restaurados a los valores por defecto.")
                    }
                    refreshSoundsBlocking()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudieron restaurar: ${error.friendly()}")
                    }
                }
            }
        }
    }

    fun deleteSound(path: String) {
        if (!_state.value.connected || _state.value.busy) return
        val name = path.substringAfterLast('/')
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Eliminando $name…") }
                try {
                    repo.removePath(path, directory = false)
                    repo.scanMedia(path)
                    _state.update { it.copy(busy = false, message = "$name eliminado.") }
                    refreshSoundsBlocking()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo eliminar $name: ${error.friendly()}")
                    }
                }
            }
        }
    }

    private suspend fun refreshSoundsBlocking() {
        val notifications = repo.findSounds("/sdcard/Notifications")
        val ringtones = repo.findSounds("/sdcard/Ringtones")
        _state.update {
            it.copy(
                notificationSounds = notifications,
                ringtoneSounds = ringtones,
                soundsLoading = false,
            )
        }
    }

    // ----- Archivos --------------------------------------------------------------------------

    fun refreshFiles() {
        if (!_state.value.connected) return
        val path = _state.value.filePath
        viewModelScope.launch {
            _state.update { it.copy(filesLoading = true) }
            try {
                val files = repo.listFiles(path)
                _state.update {
                    if (it.filePath == path) {
                        it.copy(files = files, filesLoading = false)
                    } else {
                        it.copy(filesLoading = false)
                    }
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        filesLoading = false,
                        message = "No se pudo listar $path: ${error.friendly()}",
                    )
                }
            }
        }
    }

    fun openDirectory(name: String) {
        val base = _state.value.filePath
        val next = if (base.endsWith("/")) "$base$name/" else "$base/$name/"
        _state.update { it.copy(filePath = next) }
        refreshFiles()
    }

    fun filesGoUp() {
        val current = _state.value.filePath.trimEnd('/')
        if (current == "/sdcard" || current.isBlank() || current == "/") return
        val parent = current.substringBeforeLast('/').ifBlank { "/sdcard" }
        _state.update { it.copy(filePath = if (parent == "/") "/sdcard/" else "$parent/") }
        refreshFiles()
    }

    fun createFolder(name: String) {
        val clean = name.trim()
        if (clean.isEmpty() || !_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Creando carpeta $clean…") }
                try {
                    repo.createDirectory(joinDevicePath(clean))
                    _state.update { it.copy(busy = false, message = "Carpeta $clean creada.") }
                    refreshFiles()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo crear la carpeta: ${error.friendly()}")
                    }
                }
            }
        }
    }

    fun renameFile(name: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty() || clean == name || !_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Renombrando $name…") }
                try {
                    repo.movePath(joinDevicePath(name), joinDevicePath(clean))
                    _state.update { it.copy(busy = false, message = "$name ahora se llama $clean.") }
                    refreshFiles()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo renombrar: ${error.friendly()}")
                    }
                }
            }
        }
    }

    fun deleteFile(name: String, directory: Boolean) {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Eliminando $name…") }
                try {
                    repo.removePath(joinDevicePath(name), directory)
                    _state.update { it.copy(busy = false, message = "$name eliminado.") }
                    refreshFiles()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo eliminar $name: ${error.friendly()}")
                    }
                }
            }
        }
    }

    fun uploadFile(uri: Uri) {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Subiendo archivo…") }
                var file: File? = null
                try {
                    val name = displayName(uri) ?: "archivo-${System.currentTimeMillis()}"
                    file = withContext(Dispatchers.IO) { copyToCache(uri, name) }
                    repo.pushFile(file, joinDevicePath(name))
                    _state.update { it.copy(busy = false, message = "$name subido.") }
                    refreshFiles()
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo subir: ${error.friendly()}")
                    }
                } finally {
                    file?.let { runCatching { it.delete() } }
                }
            }
        }
    }

    fun downloadFile(name: String, target: Uri) {
        if (!_state.value.connected || _state.value.busy) return
        viewModelScope.launch {
            mutex.withLock {
                _state.update { it.copy(busy = true, message = "Descargando $name…") }
                try {
                    val resolver = getApplication<Application>().contentResolver
                    val output = resolver.openOutputStream(target)
                        ?: error("no se pudo abrir el destino")
                    output.use { repo.pullFile(joinDevicePath(name), it) }
                    _state.update { it.copy(busy = false, message = "$name descargado.") }
                } catch (error: Throwable) {
                    _state.update {
                        it.copy(busy = false, message = "No se pudo descargar: ${error.friendly()}")
                    }
                }
            }
        }
    }

    private fun joinDevicePath(name: String): String {
        val base = _state.value.filePath
        return if (base.endsWith("/")) "$base$name" else "$base/$name"
    }

    // ----- Descubrimiento --------------------------------------------------------------------

    private fun onDiscovery(discovery: MdnsState) {
        val current = _state.value
        val candidates = candidatesFor(discovery)
        val scanning = !current.connected &&
            current.phase != Phase.CONNECTING &&
            current.phase != Phase.PAIRING &&
            current.phase != Phase.ERROR

        _state.update {
            it.copy(
                nearby = candidates.size,
                mdnsReady = discovery.status == "STARTED",
                candidates = candidates,
                phase = if (scanning) Phase.SEARCHING else it.phase,
                message = if (scanning) discoveryMessage(discovery, candidates) else it.message,
            )
        }

        if (!current.connected && candidates.size > 1) {
            enrich(discovery.connect)
        }
    }

    private fun discoveryMessage(discovery: MdnsState, candidates: List<DeviceCandidate>): String = when {
        discovery.status == "FAILED" && candidates.isEmpty() ->
            "No se pudo iniciar la búsqueda automática. Revisa el WiFi y los permisos."
        candidates.isEmpty() -> "Buscando dispositivos por WiFi…"
        candidates.size == 1 -> "Toca ${candidates.first().displayName} para conectar."
        else -> "Encontré ${candidates.size} dispositivos. Toca el que quieras conectar."
    }

    private fun candidatesFor(discovery: MdnsState): List<DeviceCandidate> {
        val connects = discovery.connect.distinctBy { it.addressKey() }
        val pairingOnly = discovery.pair
            .distinctBy { it.addressKey() }
            .filter { pair -> connects.none { sameDevice(it, pair) } }
        return (connects + pairingOnly).map { endpoint ->
            val serial = serialFromMdnsName(endpoint.name)
            val saved = savedDevices[serial]
            DeviceCandidate(
                name = endpoint.name,
                host = endpoint.host,
                port = endpoint.port,
                pairing = endpoint.pairing || discovery.pair.any { sameDevice(it, endpoint) },
                model = models[endpoint.addressKey()] ?: saved?.model?.takeIf { it.isNotBlank() },
                alias = saved?.alias?.takeIf { it.isNotBlank() },
            )
        }.sortedWith(
            compareBy<DeviceCandidate>(
                { it.alias.isNullOrBlank() && it.model.isNullOrBlank() },
                { it.pairing },
                { it.displayName.lowercase() },
            ),
        )
    }

    private fun openPairingFor(
        connect: AdbEndpoint?,
        pairs: List<AdbEndpoint>,
        connects: List<AdbEndpoint>,
        knownName: String? = null,
    ) {
        val pair = connect?.let { target -> pairs.firstOrNull { sameDevice(it, target) } }
            ?: pairs.firstOrNull()
            ?: return
        val matchingConnect = connect ?: connects.firstOrNull { sameDevice(pair, it) }
        val serial = matchingConnect?.let { serialFromMdnsName(it.name) }
            ?: serialFromMdnsName(pair.name)
        val saved = savedDevices[serial]
        val name = knownName
            ?: saved?.alias?.takeIf { it.isNotBlank() }
            ?: matchingConnect?.let { models[it.addressKey()] }
            ?: saved?.model?.takeIf { it.isNotBlank() }
            ?: serial
        _state.update {
            it.copy(
                screen = Screen.SCAN,
                phase = Phase.PAIRING,
                busy = false,
                pairPrompt = PairPrompt(
                    name = name,
                    host = pair.host,
                    port = pair.port,
                    connectEndpoint = matchingConnect,
                ),
                message = "Escribe el código que muestra $name.",
            )
        }
    }

    private fun enrich(endpoints: List<AdbEndpoint>) {
        val pending = endpoints
            .distinctBy { it.addressKey() }
            .filter { it.addressKey() !in models && it.addressKey() !in enriching }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            coroutineScope {
                pending.forEach { endpoint ->
                    launch {
                        val key = endpoint.addressKey()
                        if (!enriching.add(key)) return@launch
                        try {
                            val profile = repo.probe(endpoint) ?: return@launch
                            models[key] = profile.model
                            repo.saveProfile(profile)
                            val previous = savedDevices[profile.serial]
                            savedDevices = savedDevices + (
                                profile.serial to SavedDevice(
                                    serial = profile.serial,
                                    model = profile.model.ifBlank { previous?.model.orEmpty() },
                                    manufacturer = profile.manufacturer.ifBlank { previous?.manufacturer.orEmpty() },
                                    alias = previous?.alias.orEmpty(),
                                )
                                )
                            _state.update { current ->
                                current.copy(
                                    candidates = current.candidates
                                        .map { candidate ->
                                            if (candidate.address == key) {
                                                candidate.copy(
                                                    model = profile.model,
                                                    alias = savedDevices[profile.serial]?.alias?.takeIf { it.isNotBlank() },
                                                )
                                            } else {
                                                candidate
                                            }
                                        }
                                        .ordered(),
                                )
                            }
                        } finally {
                            enriching.remove(key)
                        }
                    }
                }
            }
        }
    }

    private suspend fun tryConnect(endpoint: AdbEndpoint): Boolean {
        _state.update {
            it.copy(
                phase = Phase.CONNECTING,
                busy = true,
                message = "Conectando a ${endpoint.host}:${endpoint.port}…",
            )
        }
        return try {
            val profile = repo.connect(endpoint)
            runCatching { repo.saveProfile(profile) }
            val previous = savedDevices[profile.serial]
            savedDevices = savedDevices + (
                profile.serial to SavedDevice(
                    serial = profile.serial,
                    model = profile.model.ifBlank { previous?.model.orEmpty() },
                    manufacturer = profile.manufacturer.ifBlank { previous?.manufacturer.orEmpty() },
                    alias = previous?.alias.orEmpty(),
                )
                )
            val alias = savedDevices[profile.serial]?.alias?.takeIf { it.isNotBlank() }
            val packages = runCatching { repo.packages() }.getOrElse { emptyList() }
            val storedHidden = repo.hiddenApps(profile.serial)
            val disabled = runCatching { repo.disabledPackages() }.getOrNull()
            val hidden = if (disabled != null) storedHidden intersect disabled else storedHidden
            if (hidden != storedHidden) {
                runCatching { repo.saveHiddenApps(profile.serial, hidden) }
            }
            _state.update {
                it.copy(
                    screen = Screen.DEVICE,
                    phase = Phase.CONNECTED,
                    busy = false,
                    device = profile.copy(alias = alias),
                    deviceAlias = alias,
                    packages = packages,
                    hiddenPackages = hidden,
                    showHidden = false,
                    hidePrompt = null,
                    pairPrompt = null,
                    query = "",
                    message = "Conectado por WiFi.",
                )
            }
            loadDeviceStatus()
            checkScreenrecord()
            true
        } catch (error: Throwable) {
            _state.update {
                it.copy(
                    phase = Phase.ERROR,
                    busy = false,
                    device = null,
                    deviceAlias = null,
                    packages = emptyList(),
                    message = "No se pudo conectar: ${error.friendly()}",
                )
            }
            false
        }
    }

    private fun copyToCache(uri: Uri, displayName: String): File {
        val resolver = getApplication<Application>().contentResolver
        val safe = displayName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .ifBlank { "archivo" }
        val target = File(getApplication<Application>().cacheDir, "linkdroid-$safe")
        resolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "No se pudo abrir el archivo" }
            target.outputStream().use { output -> input.copyTo(output) }
        }
        require(target.length() > 0) { "El archivo está vacío" }
        return target
    }

    private fun displayName(uri: Uri): String? =
        getApplication<Application>().contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }

    private fun Throwable.friendly(): String {
        val raw = message.orEmpty()
        return when {
            raw.contains("failed to authenticate", true) || raw.contains("auth", true) ->
                "autenticación rechazada; vuelve a emparejar"
            raw.contains("Connection refused", true) || raw.contains("failed to connect", true) ->
                "el dispositivo no acepta la conexión; revisa la depuración inalámbrica"
            raw.isBlank() -> javaClass.simpleName
            else -> raw.lineSequence().first().take(180)
        }
    }

    override fun onCleared() {
        repo.close()
        repo.stopDiscovery()
        super.onCleared()
    }

    private companion object {
        const val KEY_MANUAL_HISTORY = "manual_history"
        const val MANUAL_HISTORY_LIMIT = 8
        const val SEPARATOR = "\u0000"
    }
}

private fun parseDensity(output: String, key: String): Int? =
    Regex("$key density:\\s*(\\d+)").find(output)?.groupValues?.get(1)?.toIntOrNull()

private fun List<DeviceCandidate>.ordered(): List<DeviceCandidate> =
    sortedWith(
        compareBy<DeviceCandidate>(
            { it.alias.isNullOrBlank() && it.model.isNullOrBlank() },
            { it.pairing },
            { it.displayName.lowercase() },
        ),
    )

private fun AdbEndpoint.addressKey(): String = "$host:$port"

private fun sameDevice(a: AdbEndpoint, b: AdbEndpoint): Boolean =
    a.host == b.host || serialFromMdnsName(a.name) == serialFromMdnsName(b.name)
