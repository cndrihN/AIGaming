package com.cndrih.aigaming.data

import com.cndrih.aigaming.domain.CanonicalEventResult
import com.cndrih.aigaming.domain.CanonicalEventStatus
import com.cndrih.aigaming.domain.CanonicalSportEvent
import com.cndrih.aigaming.domain.EventParticipant
import com.cndrih.aigaming.domain.ParticipantResult
import com.cndrih.aigaming.domain.LicensedHistoricalEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Client for AIGaming's own licensed-data gateway. Sportradar documents its APIs as B2B and
 * instructs customers to proxy requests through their server; provider credentials therefore
 * must never be embedded in the Android application.
 *
 * Gateway response contract is documented in docs/HISTORICAL_DATA_PROVIDERS.md.
 */
class LicensedHistoricalResultsClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetch(
        gatewayBaseUrl: String,
        gatewayToken: String,
        sportId: String,
        competitionId: String,
        seasonId: String,
        fromEpochMs: Long,
        toEpochMs: Long
    ): LicensedHistoricalResultsSnapshot = withContext(Dispatchers.IO) {
        require(gatewayToken.isNotBlank()) { "Licensed data gateway token is required." }
        require(sportId.matches(Regex("[a-z0-9-]{2,64}"))) { "Sport ID is invalid." }
        require(competitionId.isNotBlank() && seasonId.isNotBlank()) { "Competition and season IDs are required." }
        require(fromEpochMs > 0L && toEpochMs >= fromEpochMs) { "Historical date range is invalid." }
        val base = gatewayBaseUrl.trim().trimEnd('/').toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Gateway URL is invalid.")
        require(base.isHttps) { "Licensed data gateway must use HTTPS." }
        val url = base.newBuilder()
            .addPathSegments("v1/historical-results")
            .addQueryParameter("sportId", sportId)
            .addQueryParameter("competitionId", competitionId)
            .addQueryParameter("seasonId", seasonId)
            .addQueryParameter("from", fromEpochMs.toString())
            .addQueryParameter("to", toEpochMs.toString())
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer $gatewayToken")
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Licensed results gateway returned HTTP ${response.code}.")
            }
            val root = runCatching { JSONObject(body) }
                .getOrElse { throw IllegalStateException("Licensed results gateway returned invalid JSON.") }
            val providerId = root.optString("providerId").trim()
            val license = root.optJSONObject("license")
                ?: throw IllegalStateException("Provider licence metadata is missing.")
            if (providerId.isBlank() || !license.optBoolean("historicalResults", false) ||
                !license.optBoolean("appDisplay", false)
            ) {
                throw SecurityException("Provider licence does not permit historical results and app display.")
            }
            val coverage = root.optJSONObject("coverage")
                ?: throw SecurityException("Provider coverage metadata is missing.")
            val coverageCompetitions = coverage.optJSONArray("competitionIds")
                ?: throw SecurityException("Provider competition coverage is missing.")
            val coverageModel = LicensedProviderCoverage(
                active = coverage.optBoolean("active", false),
                sportId = coverage.optString("sportId"),
                competitionIds = (0 until coverageCompetitions.length()).map { coverageCompetitions.optString(it) }.toSet(),
                fromEpochMs = coverage.optLong("fromEpochMs", 0L),
                toEpochMs = coverage.optLong("toEpochMs", 0L),
                historicalResults = coverage.optBoolean("historicalResults", false),
                appDisplay = coverage.optBoolean("appDisplay", false)
            )
            coverageModel.requireAllows(sportId, competitionId, fromEpochMs, toEpochMs)
            val retrievedAt = root.optLong("retrievedAtEpochMs", 0L)
            require(retrievedAt > 0L) { "Gateway retrieval timestamp is missing." }
            val eventsJson = root.optJSONArray("events")
                ?: throw IllegalStateException("Gateway response has no events array.")
            val events = (0 until eventsJson.length()).mapNotNull { index ->
                val item = eventsJson.optJSONObject(index) ?: return@mapNotNull null
                parseVerifiedEvent(item, providerId, retrievedAt)
            }
            LicensedHistoricalResultsSnapshot(
                providerId = providerId,
                licenseReference = license.optString("reference").takeIf { it.isNotBlank() },
                retrievedAtEpochMs = retrievedAt,
                events = events
            )
        }
    }

    private fun parseVerifiedEvent(
        item: JSONObject,
        providerId: String,
        retrievedAt: Long
    ): LicensedHistoricalEvent? {
        val eventJson = item.optJSONObject("event") ?: return null
        val resultJson = item.optJSONObject("result") ?: return null
        val providerEventId = eventJson.optString("providerEventId").trim()
        val eventId = eventJson.optString("eventId").trim()
        val sportId = eventJson.optString("sportId").trim()
        val eventName = eventJson.optString("eventName").trim()
        val startsAt = eventJson.optLong("startsAtEpochMs", 0L)
        val sourceUpdated = eventJson.optLong("sourceUpdatedAtEpochMs", 0L)
        if (providerEventId.isBlank() || eventId.isBlank() || sportId.isBlank() ||
            eventName.isBlank() || startsAt <= 0L || sourceUpdated <= 0L
        ) return null

        val participantsJson = eventJson.optJSONArray("participants") ?: return null
        val participants = (0 until participantsJson.length()).mapNotNull { participantIndex ->
            val p = participantsJson.optJSONObject(participantIndex) ?: return@mapNotNull null
            val id = p.optString("participantId").trim()
            val name = p.optString("name").trim()
            if (id.isBlank() || name.isBlank()) return@mapNotNull null
            val idsJson = p.optJSONObject("providerIds") ?: JSONObject()
            val providerIds = buildMap {
                val keys = idsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    idsJson.optString(key).takeIf { it.isNotBlank() }?.let { put(key, it) }
                }
            }
            EventParticipant(id, name, p.optString("role", "competitor"), providerIds)
        }
        if (participants.size < 2) return null

        val eventStatus = parseStatus(eventJson.optString("status"))
        val resultStatus = parseStatus(resultJson.optString("status"))
        if (eventStatus != CanonicalEventStatus.FINISHED || resultStatus != CanonicalEventStatus.FINISHED) {
            return null
        }
        val event = CanonicalSportEvent(
            eventId = eventId,
            sportId = sportId,
            competitionId = eventJson.optString("competitionId").takeIf { it.isNotBlank() },
            seasonId = eventJson.optString("seasonId").takeIf { it.isNotBlank() },
            eventName = eventName,
            startsAtEpochMs = startsAt,
            status = eventStatus,
            participants = participants,
            venue = eventJson.optString("venue").takeIf { it.isNotBlank() },
            round = eventJson.optString("round").takeIf { it.isNotBlank() },
            format = eventJson.optString("format").takeIf { it.isNotBlank() },
            providerId = providerId,
            providerEventId = providerEventId,
            sourceUpdatedAtEpochMs = sourceUpdated,
            retrievedAtEpochMs = retrievedAt,
            metadataJson = eventJson.optJSONObject("metadata")?.toString() ?: "{}"
        )
        val resultParticipantsJson = resultJson.optJSONArray("participants") ?: return null
        val resultParticipants = (0 until resultParticipantsJson.length()).mapNotNull { resultIndex ->
            val p = resultParticipantsJson.optJSONObject(resultIndex) ?: return@mapNotNull null
            val id = p.optString("participantId").trim()
            if (id.isBlank()) return@mapNotNull null
            val metricsJson = p.optJSONObject("metrics") ?: JSONObject()
            val metrics = buildMap {
                val keys = metricsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = metricsJson.optDouble(key, Double.NaN)
                    if (key.matches(Regex("[A-Za-z][A-Za-z0-9_]{0,63}")) && value.isFinite()) put(key, value)
                }
            }
            ParticipantResult(
                participantId = id,
                score = p.optString("score").takeIf { it.isNotBlank() && it != "null" },
                rank = p.optInt("rank").takeIf { it > 0 },
                isWinner = if (p.has("isWinner") && !p.isNull("isWinner")) p.optBoolean("isWinner") else null,
                status = p.optString("status").takeIf { it.isNotBlank() && it != "null" },
                metrics = metrics
            )
        }
        if (resultParticipants.isEmpty()) return null
        val result = CanonicalEventResult(
            resultId = resultJson.optString("resultId", providerEventId),
            status = resultStatus,
            participants = resultParticipants,
            summary = resultJson.optString("summary").takeIf { it.isNotBlank() },
            sourceId = providerId,
            observedAtEpochMs = resultJson.optLong("observedAtEpochMs", retrievedAt)
        )
        com.cndrih.aigaming.domain.CanonicalResultValidator.validate(event, result)
        return LicensedHistoricalEvent(event, result)
    }

    private fun parseStatus(value: String): CanonicalEventStatus =
        when (value.trim().uppercase()) {
            "FINISHED", "FINAL", "COMPLETED" -> CanonicalEventStatus.FINISHED
            "LIVE", "IN_PROGRESS" -> CanonicalEventStatus.LIVE
            "CANCELLED", "CANCELED" -> CanonicalEventStatus.CANCELLED
            "POSTPONED" -> CanonicalEventStatus.POSTPONED
            "SCHEDULED", "NOT_STARTED" -> CanonicalEventStatus.SCHEDULED
            else -> CanonicalEventStatus.UNKNOWN
        }
}


data class LicensedHistoricalResultsSnapshot(
    val providerId: String,
    val licenseReference: String?,
    val retrievedAtEpochMs: Long,
    val events: List<LicensedHistoricalEvent>
)
