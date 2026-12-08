package com.eljedai.linkdroid

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.IOException

private val Context.deviceDataStore by preferencesDataStore(name = "linkdroid_devices")

/**
 * Saved model/manufacturer/alias per stable ADB serial, so the selector shows a friendly name
 * from the second run onwards even when the mDNS suffix changes.
 */
class DeviceStore(context: Context) {

    private val store = context.applicationContext.deviceDataStore

    suspend fun all(): Map<String, SavedDevice> {
        val preferences = store.data
            .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
            .first()
        return preferences.asMap()
            .mapNotNull { (key, value) ->
                if (!key.name.startsWith(PREFIX)) return@mapNotNull null
                (value as? String)?.let(::parse)
            }
            .associateBy { it.serial }
    }

    suspend fun save(serial: String, model: String, manufacturer: String) {
        if (serial.isBlank()) return
        store.edit { preferences ->
            val existing = (preferences[stringPreferencesKey(PREFIX + serial)] as? String)?.let(::parse)
            val merged = SavedDevice(
                serial = serial,
                model = model.ifBlank { existing?.model.orEmpty() },
                manufacturer = manufacturer.ifBlank { existing?.manufacturer.orEmpty() },
                alias = existing?.alias.orEmpty(),
            )
            preferences[stringPreferencesKey(PREFIX + serial)] = encode(merged)
        }
    }

    suspend fun setAlias(serial: String, alias: String) {
        if (serial.isBlank()) return
        store.edit { preferences ->
            val existing = (preferences[stringPreferencesKey(PREFIX + serial)] as? String)?.let(::parse)
            val merged = SavedDevice(
                serial = serial,
                model = existing?.model.orEmpty(),
                manufacturer = existing?.manufacturer.orEmpty(),
                alias = alias.trim(),
            )
            preferences[stringPreferencesKey(PREFIX + serial)] = encode(merged)
        }
    }

    private fun parse(raw: String): SavedDevice? = runCatching {
        val json = JSONObject(raw)
        SavedDevice(
            serial = json.optString("s"),
            model = json.optString("m"),
            manufacturer = json.optString("k"),
            alias = json.optString("a"),
        ).takeIf { it.serial.isNotBlank() }
    }.getOrNull()

    private fun encode(device: SavedDevice): String = JSONObject()
        .put("s", device.serial)
        .put("m", device.model)
        .put("k", device.manufacturer)
        .put("a", device.alias)
        .toString()

    private companion object {
        const val PREFIX = "device:"
    }
}
