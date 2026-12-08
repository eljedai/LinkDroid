package com.eljedai.linkdroid

import java.util.Locale
import kotlin.math.abs

/**
 * Pure parsers for the device status panel. They are kept free of Android APIs so they can be
 * covered by unit tests.
 */

private val STATUS_LABELS = mapOf(
    1 to "Desconocido",
    2 to "Cargando",
    3 to "Descargando",
    4 to "Sin carga",
    5 to "Llena",
)

private val HEALTH_LABELS = mapOf(
    1 to "Desconocida",
    2 to "Buena",
    3 to "Sobrecalentada",
    4 to "Agotada",
    5 to "Sobretensión",
    6 to "Fallo",
    7 to "Fría",
)

/** Reads `dumpsys battery` and the optional power_supply sysfs values. */
internal fun parseBattery(dumpsys: String, sysfs: Map<String, String> = emptyMap()): BatteryInfo {
    val fields = dumpsys.lineSequence()
        .mapNotNull { line ->
            val separator = line.indexOf(':')
            if (separator <= 0) {
                null
            } else {
                line.substring(0, separator).trim().lowercase() to line.substring(separator + 1).trim()
            }
        }
        .toMap()

    val scale = fields["scale"]?.toIntOrNull()?.takeIf { it > 0 } ?: 100
    val level = fields["level"]?.toIntOrNull()
    val percent = level?.let { (it * 100 / scale).coerceIn(0, 100) }

    val status = fields["status"]?.toIntOrNull()?.let { STATUS_LABELS[it] }.orEmpty()
    val health = fields["health"]?.toIntOrNull()?.let { HEALTH_LABELS[it] }.orEmpty()

    val source = when {
        fields["ac powered"] == "true" -> "Corriente"
        fields["usb powered"] == "true" -> "USB"
        fields["wireless powered"] == "true" -> "Inalámbrico"
        fields["dock powered"] == "true" -> "Base"
        else -> "Batería"
    }

    val fullRaw = sysfs["charge_full"]?.toLongOrNull()?.takeIf { it > 0 }
    val designRaw = sysfs["charge_full_design"]?.toLongOrNull()?.takeIf { it > 0 }
    val counterRaw = sysfs["charge_counter"]?.toLongOrNull()?.takeIf { it > 0 }
    val dumpsysCounter = fields["charge counter"]?.toLongOrNull()?.takeIf { it > 0 }

    // Sysfs charge files share one unit (µAh or mAh): a phone never holds more than 100.000 mAh,
    // so any larger value means µAh. `dumpsys battery` always reports the counter in µAh.
    val microUnits = listOfNotNull(fullRaw, designRaw, counterRaw).any { it > 100_000 }
    fun toMilli(raw: Long?): Int? =
        raw?.let { if (microUnits) (it / 1000).toInt() else it.toInt() }

    val capacity = toMilli(fullRaw)
    val design = toMilli(designRaw)
    val rawCounter = toMilli(counterRaw) ?: dumpsysCounter?.let { (it / 1000).toInt() }
    val counter = if (capacity != null && rawCounter != null && percent != null) {
        val expected = capacity * percent / 100f
        if (rawCounter < expected * 0.5f || rawCounter > expected * 1.5f) null else rawCounter
    } else {
        rawCounter
    }

    val current = sysfs["current_now"]?.toLongOrNull()?.let { microToMilli(abs(it), threshold = 10_000) }
        ?.toFloat()?.let(::abs)
    val remaining = if (status == "Descargando" && current != null && current > 0f && counter != null) {
        (counter / current * 60f).toInt().coerceIn(1, 60 * 24 * 30)
    } else {
        null
    }

    return BatteryInfo(
        levelPercent = percent,
        status = status,
        health = health,
        source = source,
        temperatureC = fields["temperature"]?.toIntOrNull()?.let { it / 10f },
        voltageMv = fields["voltage"]?.toIntOrNull(),
        technology = fields["technology"].orEmpty(),
        chargeCounterMah = counter,
        capacityMah = capacity,
        designMah = design,
        healthPercent = if (capacity != null && design != null && design > 0) {
            (capacity * 100f / design).toInt().coerceIn(0, 150)
        } else {
            null
        },
        cycles = sysfs["cycle_count"]?.trim()?.toIntOrNull(),
        currentMa = current,
        remainingMinutes = remaining,
    )
}

/**
 * Parses uptime, `stat -f`/`df` output and `/proc/meminfo`. Any unreadable section is null.
 */
internal fun parseDeviceStats(
    uptimeRaw: String,
    storageRaw: String,
    meminfoRaw: String,
): DeviceStats {
    val uptime = uptimeRaw.trim().split(Regex("\\s+")).firstOrNull()?.toDoubleOrNull()?.toLong()

    var free: Long? = null
    var total: Long? = null
    val statParts = storageRaw.substringBefore("__LD_DF__")
        .trim()
        .split(Regex("\\s+"))
        .mapNotNull { it.toLongOrNull() }
    if (statParts.size >= 3 && statParts[2] > 0) {
        free = statParts[0] * statParts[2]
        total = statParts[1] * statParts[2]
    } else {
        val dfLine = storageRaw.substringAfter("__LD_DF__", "")
            .lineSequence()
            .map { it.trim() }
            .lastOrNull { line ->
                val parts = line.split(Regex("\\s+"))
                parts.size >= 4 && parts[1].toLongOrNull() != null && parts[3].toLongOrNull() != null
            }
        if (dfLine != null) {
            val parts = dfLine.split(Regex("\\s+"))
            total = parts[1].toLongOrNull()?.times(1024)
            free = parts[3].toLongOrNull()?.times(1024)
        }
    }

    val mem = meminfoRaw.lineSequence()
        .mapNotNull { line ->
            val separator = line.indexOf(':')
            if (separator <= 0) {
                null
            } else {
                line.substring(0, separator).trim() to
                    line.substring(separator + 1).trim().substringBefore(' ').toLongOrNull()
            }
        }
        .toMap()

    return DeviceStats(
        uptimeSeconds = uptime,
        storageFreeBytes = free,
        storageTotalBytes = total,
        ramTotalKb = mem["MemTotal"],
        ramFreeKb = mem["MemAvailable"],
    )
}

/** Accepts both the µAh/µA values used by sysfs and devices that already report mAh/mA. */
private fun microToMilli(value: Long?, threshold: Long = 50_000): Int? {
    if (value == null || value < 0) return null
    return if (value > threshold) (value / 1000).toInt() else value.toInt()
}

internal fun formatBytes(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "—"
    val gb = bytes / 1024.0 / 1024.0 / 1024.0
    return if (gb >= 1.0) {
        String.format(Locale.getDefault(), "%.1f GB", gb)
    } else {
        String.format(Locale.getDefault(), "%.0f MB", bytes / 1024.0 / 1024.0)
    }
}

internal fun formatUptime(seconds: Long?): String {
    if (seconds == null || seconds <= 0) return "—"
    val days = seconds / 86_400
    val hours = (seconds % 86_400) / 3_600
    val minutes = (seconds % 3_600) / 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}min"
        else -> "${minutes}min"
    }
}

internal fun formatRemaining(minutes: Int?): String {
    if (minutes == null || minutes <= 0) return ""
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 -> "${hours}h ${rest}min restantes"
        else -> "${rest}min restantes"
    }
}
