package com.cndrih.aigaming.data

import android.content.Context

data class OddsApiSettings(
    val sportKey: String = "soccer_epl",
    val regions: String = "au,eu",
    val baseUrl: String = "https://api.the-odds-api.com"
)

/** Keeps public Odds API preferences in SharedPreferences and its key in Android Keystore AES-GCM. */
class OddsApiSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val secrets = SecureApiKeyStore(context.applicationContext)

    fun settings(): OddsApiSettings = OddsApiSettings(
        sportKey = preferences.getString(KEY_SPORT, "soccer_epl") ?: "soccer_epl",
        regions = preferences.getString(KEY_REGIONS, "au,eu") ?: "au,eu",
        baseUrl = preferences.getString(KEY_BASE_URL, "https://api.the-odds-api.com") ?: "https://api.the-odds-api.com"
    )

    fun apiKey(): String? = secrets.read(KEY_SLOT)

    @Synchronized
    fun save(settings: OddsApiSettings, apiKey: String? = null) {
        val endpoint = settings.baseUrl.trim().trimEnd('/')
        require(endpoint.startsWith("https://")) { "Odds API endpoint must use HTTPS." }
        require(settings.sportKey.matches(Regex("[A-Za-z0-9._-]{1,100}"))) { "Sport key is invalid." }
        val normalizedRegions = settings.regions.split(',')
            .map { it.trim().lowercase(java.util.Locale.US) }
            .filter { it.isNotBlank() }
            .distinct()
        require(normalizedRegions.isNotEmpty() && normalizedRegions.all { it.matches(Regex("[a-z0-9]{2,8}")) }) {
            "Enter one or more valid region codes, such as au,eu."
        }
        if (!apiKey.isNullOrBlank()) secrets.save(apiKey.trim(), KEY_SLOT)
        preferences.edit()
            .putString(KEY_SPORT, settings.sportKey.trim())
            .putString(KEY_REGIONS, normalizedRegions.joinToString(","))
            .putString(KEY_BASE_URL, endpoint)
            .apply()
    }

    fun clearApiKey() = secrets.clear(KEY_SLOT)

    private companion object {
        const val PREFERENCES = "odds_api_settings"
        const val KEY_SPORT = "sport_key"
        const val KEY_REGIONS = "regions"
        const val KEY_BASE_URL = "base_url"
        const val KEY_SLOT = "odds_api"
    }
}
