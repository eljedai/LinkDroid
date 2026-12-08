package com.eljedai.linkdroid

import android.content.Context
import com.flyfishxu.kadb.Kadb
import com.flyfishxu.kadb.cert.KadbCert
import com.flyfishxu.kadb.cert.OkioFilePrivateKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath
import okio.sink
import java.io.File
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

class AdbRepository(context: Context) {

    private val appContext = context.applicationContext
    val mdns = AdbMdns(appContext)
    private val store = DeviceStore(appContext)
    private val hiddenStore = HiddenStore(appContext)

    private var client: Kadb? = null
    private var connectedEndpoint: AdbEndpoint? = null

    init {
        val keyPath = File(appContext.noBackupFilesDir, "adbkey.pem").absolutePath.toPath()
        KadbCert.configure(store = OkioFilePrivateKeyStore(privateKeyPath = keyPath))
    }

    fun startDiscovery() {
        mdns.start()
    }

    fun stopDiscovery() {
        mdns.close()
    }

    fun restartDiscovery() {
        mdns.restart()
    }

    fun state(): MdnsState = mdns.state.value

    fun connectEndpoint(): AdbEndpoint? = state().connect.firstOrNull()

    fun pairEndpoint(): AdbEndpoint? = state().pair.firstOrNull()

    suspend fun connect(endpoint: AdbEndpoint): DeviceProfile = withContext(Dispatchers.IO) {
        close()
        val next = Kadb.create(
            host = endpoint.host,
            port = endpoint.port,
            connectTimeout = 6_000,
            socketTimeout = 0,
        )
        try {
            next.shell("echo linkdroid").output
            client = next
            connectedEndpoint = endpoint
            profile(endpoint)
        } catch (error: Throwable) {
            runCatching { next.close() }
            throw error
        }
    }

    suspend fun pair(host: String, port: Int, code: String) = withContext(Dispatchers.IO) {
        Kadb.pair(host, port, code.trim())
        Unit
    }

    suspend fun savedDevices(): Map<String, SavedDevice> = store.all()

    suspend fun saveProfile(profile: DeviceProfile) {
        store.save(profile.serial, profile.model, profile.manufacturer)
    }

    suspend fun setAlias(serial: String, alias: String) {
        store.setAlias(serial, alias)
    }

    /**
     * Best-effort profile for a candidate using a short-lived connection. Only works when this
     * host key is already authorized; pairing-only devices fall back to their mDNS serial.
     */
    suspend fun probe(endpoint: AdbEndpoint): DeviceProfile? = withContext(Dispatchers.IO) {
        val probe = runCatching {
            Kadb.create(
                host = endpoint.host,
                port = endpoint.port,
                connectTimeout = 4_000,
                socketTimeout = 4_000,
            )
        }.getOrNull() ?: return@withContext null
        try {
            val props = probe.shell("getprop").output
            profileFrom(props, endpoint)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { probe.close() }
        }
    }

    suspend fun profile(endpoint: AdbEndpoint? = connectedEndpoint): DeviceProfile =
        withContext(Dispatchers.IO) {
            profileFrom(shell("getprop"), endpoint)
        }

    private fun profileFrom(props: String, endpoint: AdbEndpoint?): DeviceProfile {
        val device = prop(props, "ro.product.device")
        val model = prop(props, "ro.product.model").ifBlank { endpoint?.name ?: "Android" }
        val manufacturer = prop(props, "ro.product.manufacturer")
        val characteristics = prop(props, "ro.build.characteristics")
        val serial = prop(props, "ro.serialno")
            .ifBlank { endpoint?.let { serialFromMdnsName(it.name) }.orEmpty() }
        return DeviceProfile(
            serial = serial,
            model = model,
            manufacturer = manufacturer,
            kind = DeviceKind.from(characteristics, model, manufacturer, device),
            transport = "WiFi",
            release = prop(props, "ro.build.version.release"),
            sdk = prop(props, "ro.build.version.sdk"),
            address = endpoint?.let { "${it.host}:${it.port}" }.orEmpty(),
        )
    }

    suspend fun packages(): List<String> = withContext(Dispatchers.IO) {
        val output = shell("pm list packages")
        output.lineSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .sorted()
            .toList()
    }

    suspend fun install(apk: File) = withContext(Dispatchers.IO) {
        val live = client ?: error("No hay dispositivo conectado")
        live.install(apk)
        Unit
    }

    suspend fun uninstall(packageName: String) = withContext(Dispatchers.IO) {
        val live = client ?: error("No hay dispositivo conectado")
        live.uninstall(packageName)
        Unit
    }

    // ----- Apps ocultas ----------------------------------------------------------------------

    fun hiddenApps(serial: String): Set<String> = hiddenStore.apps(serial)

    fun saveHiddenApps(serial: String, packages: Set<String>) {
        hiddenStore.save(serial, packages)
    }

    suspend fun disabledPackages(): Set<String> = withContext(Dispatchers.IO) {
        shell("pm list packages -d")
            .lineSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    suspend fun isSystemPackage(packageName: String): Boolean = withContext(Dispatchers.IO) {
        shell("pm list packages -s $packageName").contains("package:$packageName")
    }

    suspend fun clearAppData(packageName: String): Boolean = withContext(Dispatchers.IO) {
        val output = shell("pm clear $packageName")
        !output.contains("Failed", ignoreCase = true) && !output.contains("Error", ignoreCase = true)
    }

    suspend fun disablePackage(packageName: String) = withContext(Dispatchers.IO) {
        val output = shell("pm disable-user --user 0 $packageName")
        ensureNoShellError(output, "no se pudo desactivar la app")
    }

    suspend fun enablePackage(packageName: String) = withContext(Dispatchers.IO) {
        val output = shell("pm enable --user 0 $packageName")
        ensureNoShellError(output, "no se pudo activar la app")
    }

    private fun ensureNoShellError(output: String, message: String) {
        if (output.contains("Error", ignoreCase = true) || output.contains("Exception", ignoreCase = true)) {
            error(output.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().ifBlank { message })
        }
    }

    // ----- DPI -------------------------------------------------------------------------------

    suspend fun run(command: String): String = withContext(Dispatchers.IO) { shell(command) }

    // ----- Sonidos ---------------------------------------------------------------------------

    suspend fun findSounds(directory: String): List<String> = withContext(Dispatchers.IO) {
        val output = runCatching {
            shell("find ${quote(directory)} -type f 2>/dev/null")
        }.getOrElse { "" }
        output.lineSequence()
            .map { it.trim() }
            .filter { path ->
                path.isNotEmpty() && path.substringAfterLast('.', "").lowercase() in AUDIO_EXTENSIONS
            }
            .sorted()
            .toList()
    }

    suspend fun mediaContentUri(fileName: String): String? = withContext(Dispatchers.IO) {
        val output = runCatching {
            shell("content query --uri content://media/external/audio/media --projection _id:_display_name")
        }.getOrElse { return@withContext null }
        val row = output.lineSequence()
            .firstOrNull { it.contains("_display_name=$fileName") }
            ?: return@withContext null
        val id = Regex("_id=(\\d+)").find(row)?.groupValues?.get(1) ?: return@withContext null
        "content://media/external/audio/media/$id"
    }

    suspend fun scanMedia(path: String) {
        run("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d ${quote("file://$path")}")
    }

    // ----- Archivos --------------------------------------------------------------------------

    suspend fun listFiles(path: String): List<DeviceFile> = withContext(Dispatchers.IO) {
        val live = client ?: error("No hay dispositivo conectado")
        val sync = live.openSync()
        try {
            sync.list(path).mapNotNull { entry ->
                val name = entry.name
                if (name.isBlank() || name == "." || name == "..") {
                    null
                } else {
                    DeviceFile(
                        name = name,
                        directory = (entry.mode and 0xF000) == 0x4000,
                        size = entry.size,
                    )
                }
            }
        } finally {
            runCatching { sync.close() }
        }.sortedWith(compareBy<DeviceFile>({ !it.directory }, { it.name.lowercase() }))
    }

    suspend fun pushFile(local: File, remote: String) = withContext(Dispatchers.IO) {
        val live = client ?: error("No hay dispositivo conectado")
        live.push(local, remote)
    }

    suspend fun pullFile(remote: String, output: OutputStream) = withContext(Dispatchers.IO) {
        val live = client ?: error("No hay dispositivo conectado")
        output.sink().use { live.pull(it, remote) }
    }

    suspend fun createDirectory(path: String) = run("mkdir -p ${quote(path)}")

    suspend fun removePath(path: String, directory: Boolean) =
        run(if (directory) "rm -rf ${quote(path)}" else "rm -f ${quote(path)}")

    suspend fun movePath(source: String, target: String) =
        run("mv ${quote(source)} ${quote(target)}")

    // ----- Estado del dispositivo ------------------------------------------------------------

    suspend fun deviceStatus(): Pair<BatteryInfo, DeviceStats> = withContext(Dispatchers.IO) {
        val batteryRaw = runCatching { shell("dumpsys battery") }.getOrElse { "" }
        val sysfs = runCatching { readBatterySysfs() }.getOrElse { emptyMap() }
        val systemRaw = runCatching {
            shell(
                "cat /proc/uptime 2>/dev/null; echo __LD_MEM__; " +
                    "cat /proc/meminfo 2>/dev/null; echo __LD_STORAGE__; " +
                    "stat -f -c '%a %b %S' /data 2>/dev/null; echo __LD_DF__; " +
                    "df -k /data 2>/dev/null",
            )
        }.getOrElse { "" }

        val uptime = systemRaw.substringBefore("__LD_MEM__")
        val meminfo = systemRaw.substringAfter("__LD_MEM__", "").substringBefore("__LD_STORAGE__")
        val storage = systemRaw.substringAfter("__LD_STORAGE__", "")

        parseBattery(batteryRaw, sysfs) to parseDeviceStats(uptime, storage, meminfo)
    }

    private suspend fun readBatterySysfs(): Map<String, String> {
        val bases = listOf("/sys/class/power_supply/battery", "/sys/class/power_supply/bms")
        val files = listOf(
            "charge_full",
            "charge_full_design",
            "cycle_count",
            "current_now",
            "charge_counter",
        )
        val paths = bases.flatMap { base -> files.map { "$base/$it" } }
        val command = paths.joinToString("; ") { path -> "echo __LD_FS__; cat $path 2>/dev/null" }
        val chunks = shell(command).split("__LD_FS__").drop(1)

        val values = mutableMapOf<String, String>()
        chunks.forEachIndexed { index, chunk ->
            val value = chunk.trim()
            if (value.isNotEmpty()) {
                values.putIfAbsent(files[index % files.size], value)
            }
        }
        return values
    }

    // ----- Captura y grabación ---------------------------------------------------------------

    suspend fun captureScreenshot(): File = withContext(Dispatchers.IO) {
        val remote = "/data/local/tmp/linkdroid-capture.png"
        shell("rm -f $remote; screencap -p $remote")
        val target = File(appContext.cacheDir, "LinkDroid_${timestamp()}.png")
        try {
            target.outputStream().use { pullFile(remote, it) }
        } finally {
            runCatching { shell("rm -f $remote") }
        }
        require(target.length() > 0) { "La captura llegó vacía" }
        target
    }

    suspend fun hasScreenrecord(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            shell("command -v screenrecord 2>/dev/null")
        }.getOrNull().orEmpty().trim().isNotEmpty()
    }

    suspend fun startScreenrecord(seconds: Int) = withContext(Dispatchers.IO) {
        shell(
            "rm -f $RECORD_REMOTE; " +
                "nohup screenrecord --time-limit $seconds --bit-rate 8000000 " +
                "$RECORD_REMOTE >/dev/null 2>&1 &",
        )
    }

    suspend fun stopScreenrecord() = withContext(Dispatchers.IO) {
        runCatching { shell("pkill -INT screenrecord 2>/dev/null; true") }
        Unit
    }

    suspend fun screenrecordRunning(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            shell("pidof screenrecord 2>/dev/null")
        }.getOrNull().orEmpty().trim().isNotEmpty()
    }

    /** Pulls the finished recording into the app cache. Returns null if nothing was recorded. */
    suspend fun collectRecording(): File? = withContext(Dispatchers.IO) {
        val listing = runCatching { shell("ls -l $RECORD_REMOTE 2>/dev/null") }
            .getOrNull().orEmpty().trim()
        if (listing.isEmpty()) return@withContext null

        val target = File(appContext.cacheDir, "LinkDroid_${timestamp()}.mp4")
        try {
            target.outputStream().use { pullFile(RECORD_REMOTE, it) }
        } finally {
            runCatching { shell("rm -f $RECORD_REMOTE") }
        }
        target.takeIf { it.length() > 0 }
    }

    // ----- Código manual ---------------------------------------------------------------------

    /**
     * Runs a shell command on a dedicated ADB connection so a slow or endless command cannot
     * break the main session. Output is capped and the whole thing is killed after 20 seconds.
     */
    suspend fun manualShell(command: String): String = withContext(Dispatchers.IO) {
        val endpoint = connectedEndpoint ?: error("No hay dispositivo conectado")
        val live = Kadb.create(
            host = endpoint.host,
            port = endpoint.port,
            connectTimeout = 5_000,
            socketTimeout = 0,
        )
        val timedOut = AtomicBoolean(false)
        val watchdog = launch {
            delay(MANUAL_TIMEOUT_MS)
            timedOut.set(true)
            runCatching { live.close() }
        }
        try {
            val wrapped = "{ $command ; } 2>&1 | head -c $MANUAL_MAX_BYTES"
            live.shell(wrapped).output
        } catch (failure: Throwable) {
            if (timedOut.get()) error("Tiempo de espera agotado (20 s)") else throw failure
        } finally {
            watchdog.cancel()
            runCatching { live.close() }
        }
    }

    fun close() {
        runCatching { client?.close() }
        client = null
        connectedEndpoint = null
    }

    private fun shell(command: String): String {
        val live = client ?: error("No hay dispositivo conectado")
        return live.shell(command).output
    }

    private fun prop(props: String, key: String): String {
        val prefix = "[$key]: ["
        return props.lineSequence()
            .firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)
            ?.removeSuffix("]")
            ?.trim()
            .orEmpty()
    }

    private companion object {
        val AUDIO_EXTENSIONS = setOf("mp3", "ogg", "wav", "m4a", "aac", "flac")
        const val RECORD_REMOTE = "/data/local/tmp/linkdroid-recording.mp4"
        const val MANUAL_TIMEOUT_MS = 20_000L
        const val MANUAL_MAX_BYTES = 65_536
    }
}

private fun timestamp(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US).format(java.util.Date())

private fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
