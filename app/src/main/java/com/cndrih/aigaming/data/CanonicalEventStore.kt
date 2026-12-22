package com.cndrih.aigaming.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.cndrih.aigaming.domain.CanonicalEventResult
import com.cndrih.aigaming.domain.CanonicalEventStatus
import com.cndrih.aigaming.domain.CanonicalResultValidator
import com.cndrih.aigaming.domain.CanonicalSportEvent
import com.cndrih.aigaming.domain.EventParticipant
import com.cndrih.aigaming.domain.ParticipantResult
import org.json.JSONArray
import org.json.JSONObject

/** Provider-aware event/result store kept separate from the older fixture cache to allow forward migrations. */
class CanonicalEventStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $EVENTS (
                provider_id TEXT NOT NULL,
                provider_event_id TEXT NOT NULL,
                event_id TEXT NOT NULL,
                sport_id TEXT NOT NULL,
                competition_id TEXT,
                season_id TEXT,
                event_name TEXT NOT NULL,
                starts_at INTEGER NOT NULL,
                status TEXT NOT NULL,
                participants_json TEXT NOT NULL,
                venue TEXT,
                round_name TEXT,
                event_format TEXT,
                source_updated_at INTEGER NOT NULL,
                retrieved_at INTEGER NOT NULL,
                metadata_json TEXT NOT NULL,
                PRIMARY KEY(provider_id, provider_event_id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_canonical_sport_start ON $EVENTS(sport_id, starts_at)")
        db.execSQL(
            """
            CREATE TABLE $RESULTS (
                provider_id TEXT NOT NULL,
                provider_event_id TEXT NOT NULL,
                result_id TEXT NOT NULL,
                status TEXT NOT NULL,
                participants_json TEXT NOT NULL,
                summary TEXT,
                source_id TEXT NOT NULL,
                observed_at INTEGER NOT NULL,
                PRIMARY KEY(provider_id, provider_event_id, result_id),
                FOREIGN KEY(provider_id, provider_event_id)
                    REFERENCES $EVENTS(provider_id, provider_event_id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_canonical_result_time ON $RESULTS(observed_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Use forward-only migrations before incrementing DATABASE_VERSION.
    }

    fun upsertEvent(event: CanonicalSportEvent) {
        val values = ContentValues().apply {
            put("provider_id", event.providerId)
            put("provider_event_id", event.providerEventId)
            put("event_id", event.eventId)
            put("sport_id", event.sportId)
            put("competition_id", event.competitionId)
            put("season_id", event.seasonId)
            put("event_name", event.eventName)
            put("starts_at", event.startsAtEpochMs)
            put("status", event.status.name)
            put("participants_json", encodeParticipants(event.participants))
            put("venue", event.venue)
            put("round_name", event.round)
            put("event_format", event.format)
            put("source_updated_at", event.sourceUpdatedAtEpochMs)
            put("retrieved_at", event.retrievedAtEpochMs)
            put("metadata_json", event.metadataJson)
        }
        val db = writableDatabase
        val updated = db.update(
            EVENTS,
            values,
            "provider_id = ? AND provider_event_id = ?",
            arrayOf(event.providerId, event.providerEventId)
        )
        if (updated == 0) db.insertOrThrow(EVENTS, null, values)
    }

    fun saveResult(providerEvent: CanonicalSportEvent, result: CanonicalEventResult) {
        CanonicalResultValidator.validate(providerEvent, result)
        val values = ContentValues().apply {
            put("provider_id", providerEvent.providerId)
            put("provider_event_id", providerEvent.providerEventId)
            put("result_id", result.resultId)
            put("status", result.status.name)
            put("participants_json", encodeResultParticipants(result.participants))
            put("summary", result.summary)
            put("source_id", result.sourceId)
            put("observed_at", result.observedAtEpochMs)
        }
        writableDatabase.insertWithOnConflict(RESULTS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun eventsForSport(sportId: String, limit: Int = 250): List<CanonicalSportEvent> {
        require(sportId.isNotBlank()) { "Sport ID is required." }
        require(limit in 1..2000) { "Limit must be between 1 and 2,000." }
        val events = mutableListOf<CanonicalSportEvent>()
        readableDatabase.query(
            EVENTS, null, "sport_id = ?", arrayOf(sportId), null, null,
            "starts_at ASC", limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) events += decodeEvent(cursor)
        }
        return events
    }

    fun event(providerId: String, providerEventId: String): CanonicalSportEvent? {
        readableDatabase.query(
            EVENTS, null, "provider_id = ? AND provider_event_id = ?",
            arrayOf(providerId, providerEventId), null, null, null, "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) decodeEvent(cursor) else null
        }
    }

    fun results(providerId: String, providerEventId: String): List<CanonicalEventResult> {
        val results = mutableListOf<CanonicalEventResult>()
        readableDatabase.query(
            RESULTS, null, "provider_id = ? AND provider_event_id = ?",
            arrayOf(providerId, providerEventId), null, null, "observed_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results += CanonicalEventResult(
                    resultId = cursor.getString(cursor.getColumnIndexOrThrow("result_id")),
                    status = runCatching {
                        CanonicalEventStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("status")))
                    }.getOrDefault(CanonicalEventStatus.UNKNOWN),
                    participants = decodeResultParticipants(cursor.getString(cursor.getColumnIndexOrThrow("participants_json"))),
                    summary = cursor.getString(cursor.getColumnIndexOrThrow("summary")),
                    sourceId = cursor.getString(cursor.getColumnIndexOrThrow("source_id")),
                    observedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("observed_at"))
                )
            }
        }
        return results
    }

    private fun decodeEvent(cursor: android.database.Cursor): CanonicalSportEvent =
        CanonicalSportEvent(
            eventId = cursor.getString(cursor.getColumnIndexOrThrow("event_id")),
            sportId = cursor.getString(cursor.getColumnIndexOrThrow("sport_id")),
            competitionId = cursor.getString(cursor.getColumnIndexOrThrow("competition_id")),
            seasonId = cursor.getString(cursor.getColumnIndexOrThrow("season_id")),
            eventName = cursor.getString(cursor.getColumnIndexOrThrow("event_name")),
            startsAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("starts_at")),
            status = runCatching {
                CanonicalEventStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("status")))
            }.getOrDefault(CanonicalEventStatus.UNKNOWN),
            participants = decodeParticipants(cursor.getString(cursor.getColumnIndexOrThrow("participants_json"))),
            venue = cursor.getString(cursor.getColumnIndexOrThrow("venue")),
            round = cursor.getString(cursor.getColumnIndexOrThrow("round_name")),
            format = cursor.getString(cursor.getColumnIndexOrThrow("event_format")),
            providerId = cursor.getString(cursor.getColumnIndexOrThrow("provider_id")),
            providerEventId = cursor.getString(cursor.getColumnIndexOrThrow("provider_event_id")),
            sourceUpdatedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("source_updated_at")),
            retrievedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("retrieved_at")),
            metadataJson = cursor.getString(cursor.getColumnIndexOrThrow("metadata_json"))
        )

    private fun encodeParticipants(participants: List<EventParticipant>): String =
        JSONArray().apply {
            participants.forEach { participant ->
                val ids = JSONObject()
                participant.providerIds.forEach { (provider, value) -> ids.put(provider, value) }
                put(JSONObject().put("id", participant.participantId)
                    .put("name", participant.name).put("role", participant.role).put("providerIds", ids))
            }
        }.toString()

    private fun decodeParticipants(json: String): List<EventParticipant> {
        val array = JSONArray(json)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val idsJson = item.optJSONObject("providerIds") ?: JSONObject()
            val ids = buildMap {
                val keys = idsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, idsJson.getString(key))
                }
            }
            EventParticipant(item.getString("id"), item.getString("name"),
                item.optString("role", "competitor"), ids)
        }
    }

    private fun encodeResultParticipants(participants: List<ParticipantResult>): String =
        JSONArray().apply {
            participants.forEach { value ->
                val item = JSONObject().put("participantId", value.participantId)
                value.score?.let { item.put("score", it) }
                value.rank?.let { item.put("rank", it) }
                value.isWinner?.let { item.put("isWinner", it) }
                value.status?.let { item.put("status", it) }
                item.put("metrics", JSONObject().apply {
                    value.metrics.forEach { (key, metric) -> put(key, metric) }
                })
                put(item)
            }
        }.toString()

    private fun decodeResultParticipants(json: String): List<ParticipantResult> {
        val array = JSONArray(json)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ParticipantResult(
                participantId = item.getString("participantId"),
                score = item.optString("score").takeIf { item.has("score") },
                rank = if (item.has("rank")) item.optInt("rank") else null,
                isWinner = if (item.has("isWinner")) item.optBoolean("isWinner") else null,
                status = item.optString("status").takeIf { item.has("status") },
                metrics = buildMap {
                    val metricsJson = item.optJSONObject("metrics") ?: JSONObject()
                    val keys = metricsJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = metricsJson.optDouble(key, Double.NaN)
                        if (value.isFinite()) put(key, value)
                    }
                }
            )
        }
    }

    private companion object {
        const val DATABASE_NAME = "aigaming_canonical_events.db"
        const val DATABASE_VERSION = 1
        const val EVENTS = "canonical_events"
        const val RESULTS = "canonical_results"
    }
}
