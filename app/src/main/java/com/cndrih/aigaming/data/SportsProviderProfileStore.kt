package com.cndrih.aigaming.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Stores provider metadata locally and encrypts each provider's API key in a separate Keystore slot. */
class SportsProviderProfileStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val secrets = SecureApiKeyStore(context.applicationContext)

    @Synchronized
    fun listProfiles(): List<SportsProviderProfile> {
        val json = preferences.getString(PROFILES_KEY, "[]") ?: "[]"
        val array = runCatching { JSONArray(json) }.getOrElse { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            runCatching { decodeProfile(array.getJSONObject(index)) }.getOrNull()
        }
    }

    @Synchronized
    fun saveProfile(profile: SportsProviderProfile, apiKey: String? = null) {
        if (!apiKey.isNullOrBlank()) secrets.save(apiKey.trim(), profile.credentialSlot)
        val profiles = listProfiles().filterNot { it.id == profile.id } + profile
        preferences.edit().putString(
            PROFILES_KEY,
            JSONArray().apply { profiles.forEach { put(encodeProfile(it)) } }.toString()
        ).apply()
    }

    fun apiKeyFor(profileId: String): String? {
        require(profileId.matches(Regex("[a-z0-9][a-z0-9._-]{1,63}"))) { "Provider ID is invalid." }
        return secrets.read("sports_$profileId")
    }

    @Synchronized
    fun deleteProfile(profileId: String) {
        val remaining = listProfiles().filterNot { it.id == profileId }
        preferences.edit().putString(
            PROFILES_KEY,
            JSONArray().apply { remaining.forEach { put(encodeProfile(it)) } }.toString()
        ).apply()
        secrets.clear("sports_$profileId")
    }

    private fun encodeProfile(profile: SportsProviderProfile) = JSONObject()
        .put("id", profile.id)
        .put("name", profile.name)
        .put("baseUrl", profile.baseUrl)
        .put("fixturesPath", profile.fixturesPath)
        .put("apiKeyHeader", profile.apiKeyHeader)
        .put("apiKeyPrefix", profile.apiKeyPrefix)

    private fun decodeProfile(json: JSONObject) = SportsProviderProfile(
        id = json.getString("id"),
        name = json.getString("name"),
        baseUrl = json.getString("baseUrl"),
        fixturesPath = json.getString("fixturesPath"),
        apiKeyHeader = json.optString("apiKeyHeader", "Authorization"),
        apiKeyPrefix = json.optString("apiKeyPrefix", "Bearer ")
    )

    private companion object {
        const val PREFERENCES = "sports_provider_profiles"
        const val PROFILES_KEY = "profiles_json"
    }
}
