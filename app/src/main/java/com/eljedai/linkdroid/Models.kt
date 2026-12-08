package com.eljedai.linkdroid

enum class DeviceKind(val label: String) {
    PHONE("Teléfono"),
    TABLET("Tablet"),
    WATCH("Reloj"),
    VR("VR"),
    TV("TV"),
    OTHER("Dispositivo");

    companion object {
        fun from(characteristics: String, model: String, manufacturer: String, device: String): DeviceKind {
            val haystack = "$model $manufacturer $device".lowercase()
            val chars = characteristics.lowercase()
            return when {
                "watch" in chars || "watch" in haystack || "wear" in haystack -> WATCH
                "oculus" in haystack || "quest" in haystack || "pico" in haystack -> VR
                "tv" in chars || "tv" in haystack -> TV
                "tablet" in chars -> TABLET
                model.isBlank() && manufacturer.isBlank() -> OTHER
                else -> PHONE
            }
        }
    }
}

data class DeviceProfile(
    val serial: String,
    val model: String,
    val manufacturer: String,
    val kind: DeviceKind,
    val transport: String,
    val release: String,
    val sdk: String,
    val address: String,
    val alias: String? = null,
) {
    val title: String get() = "${kind.label} $model"
}

data class SavedDevice(
    val serial: String,
    val model: String = "",
    val manufacturer: String = "",
    val alias: String = "",
)

/**
 * One mDNS candidate before connecting. `model` and `alias` come from the saved device store or
 * from a short authorized probe; until then the serial parsed from the ADB service name is shown.
 */
data class DeviceCandidate(
    val name: String,
    val host: String,
    val port: Int,
    val pairing: Boolean = false,
    val model: String? = null,
    val alias: String? = null,
) {
    val address: String get() = "$host:$port"
    val serial: String get() = serialFromMdnsName(name)
    val displayName: String
        get() = alias?.takeIf { it.isNotBlank() }
            ?: model?.takeIf { it.isNotBlank() }
            ?: serial
}

fun serialFromMdnsName(name: String): String {
    val trimmed = name.removePrefix("adb-")
    val lastDash = trimmed.lastIndexOf('-')
    return if (lastDash > 0) trimmed.substring(0, lastDash) else trimmed
}

data class PairPrompt(
    val name: String,
    val host: String,
    val port: Int,
    val connectEndpoint: AdbEndpoint? = null,
)

enum class Phase { IDLE, SEARCHING, PAIRING, CONNECTING, CONNECTED, ERROR }

enum class Screen { SCAN, DEVICE, APPS, SCREEN, SOUNDS, FILES }

/** Battery data read from `dumpsys battery` plus the (optional) power_supply sysfs files. */
data class BatteryInfo(
    val levelPercent: Int? = null,
    val status: String = "",
    val health: String = "",
    val source: String = "",
    val temperatureC: Float? = null,
    val voltageMv: Int? = null,
    val technology: String = "",
    val chargeCounterMah: Int? = null,
    val capacityMah: Int? = null,
    val designMah: Int? = null,
    val healthPercent: Int? = null,
    val cycles: Int? = null,
    val currentMa: Float? = null,
    val remainingMinutes: Int? = null,
) {
    val hasDetails: Boolean
        get() = capacityMah != null || designMah != null || cycles != null || currentMa != null
}

/** Uptime, storage and RAM of the connected device. */
data class DeviceStats(
    val uptimeSeconds: Long? = null,
    val storageFreeBytes: Long? = null,
    val storageTotalBytes: Long? = null,
    val ramTotalKb: Long? = null,
    val ramFreeKb: Long? = null,
)

data class DeviceFile(
    val name: String,
    val directory: Boolean,
    val size: Long = 0L,
)

data class UiState(
    val phase: Phase = Phase.IDLE,
    val screen: Screen = Screen.SCAN,
    val message: String = "Buscando dispositivos por WiFi…",
    val device: DeviceProfile? = null,
    val deviceAlias: String? = null,
    val candidates: List<DeviceCandidate> = emptyList(),
    val packages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val showHidden: Boolean = false,
    val hidePrompt: String? = null,
    val query: String = "",
    val busy: Boolean = false,
    val pairPrompt: PairPrompt? = null,
    val nearby: Int = 0,
    val mdnsReady: Boolean = false,
    val dpiCurrent: Int? = null,
    val dpiPhysical: Int? = null,
    val dpiLoading: Boolean = false,
    val notificationSounds: List<String> = emptyList(),
    val ringtoneSounds: List<String> = emptyList(),
    val soundsLoading: Boolean = false,
    val filePath: String = "/sdcard/",
    val files: List<DeviceFile> = emptyList(),
    val filesLoading: Boolean = false,
    val battery: BatteryInfo? = null,
    val stats: DeviceStats? = null,
    val statsLoading: Boolean = false,
    val capturePath: String? = null,
    val captureFresh: Boolean = false,
    val captureBusy: Boolean = false,
    val recordAvailable: Boolean? = null,
    val recording: Boolean = false,
    val recordSeconds: Int = 30,
    val recordElapsed: Int = 0,
    val recordPath: String? = null,
    val recordBusy: Boolean = false,
    val manualOutput: String = "",
    val manualRunning: Boolean = false,
    val manualHistory: List<String> = emptyList(),
) {
    val connected: Boolean get() = phase == Phase.CONNECTED
    val scanning: Boolean get() = phase == Phase.SEARCHING && !connected
    val currentPackages: List<String>
        get() = if (showHidden) {
            hiddenPackages.sorted()
        } else {
            packages.filter { it !in hiddenPackages }
        }
    val filteredPackages: List<String>
        get() = if (query.isBlank()) {
            currentPackages
        } else {
            currentPackages.filter { it.contains(query, ignoreCase = true) }
        }
}
