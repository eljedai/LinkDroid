package com.eljedai.linkdroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceStatsTest {

    private val dumpsys = """
        Current Battery Service state:
          AC powered: false
          USB powered: true
          Wireless powered: false
          Dock powered: false
          Max charging current: 500000
          Charge counter: 3000000
          status: 2
          health: 2
          present: true
          level: 85
          scale: 100
          voltage: 4200
          temperature: 310
          technology: Li-ion
    """.trimIndent()

    @Test
    fun parsesBatteryFields() {
        val battery = parseBattery(dumpsys)
        assertEquals(85, battery.levelPercent)
        assertEquals("Cargando", battery.status)
        assertEquals("Buena", battery.health)
        assertEquals("USB", battery.source)
        assertEquals(31f, battery.temperatureC!!, 0.01f)
        assertEquals(4200, battery.voltageMv)
        assertEquals("Li-ion", battery.technology)
    }

    @Test
    fun parsesCapacityAndCyclesFromSysfs() {
        val battery = parseBattery(
            dumpsys,
            mapOf(
                "charge_full" to "4200000",
                "charge_full_design" to "4500000",
                "cycle_count" to "312",
                "current_now" to "-450000",
                "charge_counter" to "3000000",
            ),
        )
        assertEquals(4200, battery.capacityMah)
        assertEquals(4500, battery.designMah)
        assertEquals(93, battery.healthPercent)
        assertEquals(312, battery.cycles)
        assertEquals(450f, battery.currentMa!!, 0.01f)
        assertNull(battery.remainingMinutes)
    }

    @Test
    fun estimatesRemainingTimeWhileDischarging() {
        val battery = parseBattery(
            dumpsys.replace("status: 2", "status: 3").replace("USB powered: true", "USB powered: false"),
            mapOf(
                "charge_counter" to "2500000",
                "current_now" to "500000",
            ),
        )
        assertEquals("Descargando", battery.status)
        assertEquals(300, battery.remainingMinutes)
        assertEquals("Batería", battery.source)
    }

    @Test
    fun acceptsValuesAlreadyInMilliUnits() {
        val battery = parseBattery(dumpsys, mapOf("charge_full" to "4300", "charge_full_design" to "4500"))
        assertEquals(4300, battery.capacityMah)
        assertEquals(95, battery.healthPercent)
    }

    @Test
    fun hidesImplausibleChargeCounter() {
        val battery = parseBattery(
            dumpsys,
            mapOf("charge_full" to "3000000", "charge_counter" to "10000"),
        )
        assertEquals(3000, battery.capacityMah)
        assertNull(battery.chargeCounterMah)
    }

    @Test
    fun parsesStatsFromStatAndMeminfo() {
        val stats = parseDeviceStats(
            uptimeRaw = "12345.67 9876.54\n",
            storageRaw = "204800 409600 4096\n__LD_DF__\n" +
                "Filesystem 1K-blocks Used Available Use% Mounted on\n" +
                "/dev/block/dm-5 409600 204800 204800 50% /data\n",
            meminfoRaw = "MemTotal: 8000000 kB\nMemAvailable: 3000000 kB\n",
        )
        assertEquals(12345L, stats.uptimeSeconds)
        assertEquals(204800L * 4096, stats.storageFreeBytes)
        assertEquals(409600L * 4096, stats.storageTotalBytes)
        assertEquals(8000000L, stats.ramTotalKb)
        assertEquals(3000000L, stats.ramFreeKb)
    }

    @Test
    fun fallsBackToDfWhenStatIsUnavailable() {
        val stats = parseDeviceStats(
            uptimeRaw = "",
            storageRaw = "__LD_DF__\n" +
                "Filesystem 1K-blocks Used Available Use% Mounted on\n" +
                "/dev/block/dm-5 1000 600 400 60% /data\n",
            meminfoRaw = "",
        )
        assertNull(stats.uptimeSeconds)
        assertEquals(400L * 1024, stats.storageFreeBytes)
        assertEquals(1000L * 1024, stats.storageTotalBytes)
    }

    @Test
    fun formatsValuesForThePanel() {
        assertEquals("3d 4h", formatUptime(3 * 86_400L + 4 * 3_600L))
        assertEquals("2h 5min", formatUptime(2 * 3_600L + 5 * 60L))
        assertEquals("45min", formatUptime(45 * 60L))
        assertEquals("1h 15min restantes", formatRemaining(75))
        assertEquals("25min restantes", formatRemaining(25))
        assertEquals("", formatRemaining(null))
    }
}
