package com.eljedai.linkdroid

import android.content.Context

/**
 * Persists the packages hidden from the app's list, per device serial. An app is considered
 * "hidden" when we have cleared its data and disabled it with `pm disable-user`.
 */
class HiddenStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("linkdroid-hidden", Context.MODE_PRIVATE)

    fun apps(serial: String): Set<String> =
        preferences.getStringSet(key(serial), emptySet()).orEmpty().toSet()

    fun save(serial: String, packages: Set<String>) {
        preferences.edit().putStringSet(key(serial), packages).apply()
    }

    private fun key(serial: String): String = "hidden:${serial.ifBlank { "unknown" }}"
}
