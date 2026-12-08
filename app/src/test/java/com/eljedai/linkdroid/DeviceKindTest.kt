package com.eljedai.linkdroid

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceKindTest {
    @Test
    fun wearOsWatchIsAWatch() {
        assertEquals(
            DeviceKind.WATCH,
            DeviceKind.from("nosdcard,watch", "SM-R920", "samsung", "projectxbl"),
        )
    }

    @Test
    fun questIsVr() {
        assertEquals(
            DeviceKind.VR,
            DeviceKind.from("", "Quest 3", "Oculus", "eureka"),
        )
    }

    @Test
    fun phoneIsPhone() {
        assertEquals(
            DeviceKind.PHONE,
            DeviceKind.from("", "Pixel 8", "Google", "shiba"),
        )
    }
}
