package dev.velkipo.bezeltv.helper.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.velkipo.bezeltv.helper.ipc.CompanionUpdateInfoPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.helperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bezeltv_helper_config"
)

/**
 * Persistent JSON-backed DataStore repository for [HelperConfig].
 */
class HelperConfigRepository(private val context: Context) {

    private val keyConfigJson = stringPreferencesKey("helper_config_json")
    private val keyBezelHiddenPackages = stringPreferencesKey("bezel_hidden_packages_json")
    private val keyCompanionUpdateInfo = stringPreferencesKey("companion_update_info_json")

    val configFlow: Flow<HelperConfig> = context.helperDataStore.data.map { prefs ->
        decodeOrDefault(prefs[keyConfigJson])
    }

    val hiddenPackagesFlow: Flow<Set<String>> = context.helperDataStore.data.map { prefs ->
        decodeStringSet(prefs[keyBezelHiddenPackages])
    }

    val companionUpdateInfoFlow: Flow<CompanionUpdateInfoPayload?> = context.helperDataStore.data.map { prefs ->
        decodeCompanionInfoOrNull(prefs[keyCompanionUpdateInfo])
    }

    suspend fun getConfig(): HelperConfig = configFlow.first()

    suspend fun setBezelHiddenPackages(packages: Set<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        context.helperDataStore.edit { prefs ->
            prefs[keyBezelHiddenPackages] = jsonFormatter.encodeToString(cleaned)
        }
    }

    suspend fun saveHiddenPackagesJson(rawJson: String): Boolean {
        val parsed = runCatching { jsonFormatter.decodeFromString<List<String>>(rawJson) }.getOrNull()
            ?: return false
        setBezelHiddenPackages(parsed.toSet())
        return true
    }

    suspend fun saveCompanionUpdateInfo(info: CompanionUpdateInfoPayload): Boolean {
        if (info.knownHelperVersionCode <= 0L) return false
        context.helperDataStore.edit { prefs ->
            prefs[keyCompanionUpdateInfo] = jsonFormatter.encodeToString(info)
        }
        return true
    }

    suspend fun saveCompanionUpdateInfoJson(rawJson: String): Boolean {
        val parsed = decodeCompanionInfoOrNull(rawJson) ?: return false
        return saveCompanionUpdateInfo(parsed)
    }

    suspend fun getConfigJson(): String = encode(getConfig())

    suspend fun saveConfig(config: HelperConfig) {
        val sanitized = config.copy(
            longPressTimeoutMs = config.longPressTimeoutMs.coerceIn(250L, 2000L)
        )
        context.helperDataStore.edit { prefs ->
            prefs[keyConfigJson] = encode(sanitized)
        }
    }

    suspend fun saveConfigJson(rawJson: String): Boolean {
        val parsed = decodeOrNull(rawJson) ?: return false
        saveConfig(parsed)
        return true
    }

    suspend fun updateConfig(transform: (HelperConfig) -> HelperConfig) {
        context.helperDataStore.edit { prefs ->
            val current = decodeOrDefault(prefs[keyConfigJson])
            val updated = transform(current)
            prefs[keyConfigJson] = encode(
                updated.copy(longPressTimeoutMs = updated.longPressTimeoutMs.coerceIn(250L, 2000L))
            )
        }
    }

    suspend fun resetToDefaults() {
        context.helperDataStore.edit { prefs ->
            prefs.remove(keyConfigJson)
        }
    }

    companion object {
        val jsonFormatter = Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

        fun encode(config: HelperConfig): String = jsonFormatter.encodeToString(config)

        fun decodeOrNull(raw: String?): HelperConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { jsonFormatter.decodeFromString<HelperConfig>(raw) }.getOrNull()
        }

        fun decodeOrDefault(raw: String?): HelperConfig = decodeOrNull(raw) ?: HelperConfig()

        fun decodeStringSet(raw: String?): Set<String> {
            if (raw.isNullOrBlank()) return emptySet()
            return runCatching {
                jsonFormatter.decodeFromString<List<String>>(raw)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }.getOrDefault(emptySet())
        }

        fun decodeCompanionInfoOrNull(raw: String?): CompanionUpdateInfoPayload? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                jsonFormatter.decodeFromString<CompanionUpdateInfoPayload>(raw)
            }.getOrNull()
        }
    }
}
