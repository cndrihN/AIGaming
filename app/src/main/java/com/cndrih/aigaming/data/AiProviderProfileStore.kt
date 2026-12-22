package com.cndrih.aigaming.data

import android.content.Context
import org.json.JSONArray
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.util.Locale

data class AiProviderProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKeyHeader: String = "Authorization",
    val apiKeyPrefix: String = "Bearer "
)

/** Stores named OpenAI-compatible profiles; each credential is encrypted in its own Keystore slot. */
class AiProviderProfileStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val secrets = SecureApiKeyStore(appContext)

    @Synchronized
    fun ensureLegacyProfile() {
        if (listProfiles().isNotEmpty()) return
        val legacy = appContext.getSharedPreferences("provider_settings", Context.MODE_PRIVATE)
        val name = legacy.getString("provider_name", "My AI provider") ?: "My AI provider"
        val profile = AiProviderProfile(
            id = normalizeId(name),
            name = name,
            baseUrl = legacy.getString("base_url", "https://api.openai.com/v1") ?: "https://api.openai.com/v1",
            model = legacy.getString("model", "gpt-4.1-mini") ?: "gpt-4.1-mini",
            apiKeyHeader = legacy.getString("ai_key_header", "Authorization") ?: "Authorization",
            apiKeyPrefix = legacy.getString("ai_key_prefix", "Bearer ") ?: "Bearer "
        )
        val oldKey = runCatching { secrets.read() }.getOrNull()
        saveProfile(profile, oldKey, activate = true)
        // Remove the legacy credential only after the encrypted profile slot can read it back.
        if (oldKey != null && runCatching { secrets.read(credentialSlot(profile.id)) }.getOrNull() == oldKey) {
            secrets.clear()
        }
    }

    fun listProfiles(): List<AiProviderProfile> {
        val array = runCatching { JSONArray(preferences.getString(PROFILES_KEY, "[]") ?: "[]") }
            .getOrElse { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            runCatching { decode(array.getJSONObject(index)) }.getOrNull()
        }
    }

    fun activeProfileId(): String? = preferences.getString(ACTIVE_PROFILE_KEY, null)

    fun activeProfile(): AiProviderProfile? {
        val profiles = listProfiles()
        return profiles.firstOrNull { it.id == activeProfileId() } ?: profiles.firstOrNull()
    }

    fun apiKey(profileId: String): String? {
        validateId(profileId)
        return secrets.read(credentialSlot(profileId))
    }

    @Synchronized
    fun saveProfile(profile: AiProviderProfile, apiKey: String? = null, activate: Boolean = true) {
        validateProfile(profile)
        if (!apiKey.isNullOrBlank()) secrets.save(apiKey.trim(), credentialSlot(profile.id))
        val profiles = listProfiles().filterNot { it.id == profile.id } + profile
        val editor = preferences.edit().putString(
            PROFILES_KEY,
            JSONArray().apply { profiles.forEach { put(encode(it)) } }.toString()
        )
        if (activate) editor.putString(ACTIVE_PROFILE_KEY, profile.id)
        editor.apply()
    }

    fun activate(profileId: String) {
        require(listProfiles().any { it.id == profileId }) { "AI provider profile was not found." }
        preferences.edit().putString(ACTIVE_PROFILE_KEY, profileId).apply()
    }

    @Synchronized
    fun deleteProfile(profileId: String) {
        validateId(profileId)
        val remaining = listProfiles().filterNot { it.id == profileId }
        preferences.edit().putString(
            PROFILES_KEY,
            JSONArray().apply { remaining.forEach { put(encode(it)) } }.toString()
        ).apply()
        secrets.clear(credentialSlot(profileId))
        if (activeProfileId() == profileId) {
            preferences.edit().putString(ACTIVE_PROFILE_KEY, remaining.firstOrNull()?.id).apply()
        }
    }

    private fun validateProfile(profile: AiProviderProfile) {
        validateId(profile.id)
        require(profile.name.isNotBlank() && profile.name.length <= 80) { "Provider name must be 1–80 characters." }
        val endpoint = profile.baseUrl.trim().toHttpUrlOrNull()
        require(endpoint != null && (
            endpoint.scheme == "https" || (endpoint.scheme == "http" && endpoint.host == "10.0.2.2")
        )) {
            "AI endpoints must use HTTPS. Only the exact Android emulator host 10.0.2.2 is allowed over HTTP."
        }
        require(profile.model.isNotBlank() && profile.model.length <= 160) { "Model ID is required." }
        require(profile.apiKeyHeader.matches(Regex("[A-Za-z0-9-]{1,64}"))) { "API key header is invalid." }
        require(!profile.apiKeyPrefix.contains('\n') && !profile.apiKeyPrefix.contains('\r')) { "API key prefix is invalid." }
    }

    private fun validateId(id: String) {
        require(id.matches(Regex("[a-z0-9][a-z0-9._-]{1,63}"))) { "AI profile ID is invalid." }
    }

    private fun normalizeId(name: String): String = name.lowercase(Locale.US)
        .replace(Regex("[^a-z0-9._-]+"), "-").trim('-', '.', '_')
        .take(64).let { if (it.length < 2) "ai-provider" else it }

    private fun credentialSlot(id: String) = "ai_profile_$id"

    private fun encode(profile: AiProviderProfile) = JSONObject()
        .put("id", profile.id).put("name", profile.name).put("baseUrl", profile.baseUrl)
        .put("model", profile.model).put("apiKeyHeader", profile.apiKeyHeader)
        .put("apiKeyPrefix", profile.apiKeyPrefix)

    private fun decode(json: JSONObject) = AiProviderProfile(
        id = json.getString("id"), name = json.getString("name"), baseUrl = json.getString("baseUrl"),
        model = json.getString("model"), apiKeyHeader = json.optString("apiKeyHeader", "Authorization"),
        apiKeyPrefix = json.optString("apiKeyPrefix", "Bearer ")
    )

    private companion object {
        const val PREFERENCES = "ai_provider_profiles"
        const val PROFILES_KEY = "profiles_json"
        const val ACTIVE_PROFILE_KEY = "active_profile_id"
    }
}
