package com.cndrih.aigaming.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.cndrih.aigaming.domain.VerifiedSportHistoryRecord
import com.cndrih.aigaming.domain.VerifiedSportParticipantResult
import org.json.JSONArray
import org.json.JSONObject

data class VerifiedSportHistoryPage(
    val records: List<VerifiedSportHistoryRecord>,
    val offset: Int,
    val pageSize: Int,
    val totalCount: Int
) {
    val hasMore: Boolean get() = offset + records.size < totalCount
    val nextOffset: Int get() = offset + records.size
}

/** Local cache for alias-resolved, licence-checked multi-sport history and provider metrics. */
class VerifiedSportHistoryStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $RECORDS (
                provider_id TEXT NOT NULL,
                provider_event_id TEXT NOT NULL,
                sport_id TEXT NOT NULL,
                competition_id TEXT,
                season_id TEXT,
                starts_at INTEGER NOT NULL,
                source_updated_at INTEGER NOT NULL,
                retrieved_at INTEGER NOT NULL,
                record_json TEXT NOT NULL,
                PRIMARY KEY(provider_id, provider_event_id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_verified_sport_history ON $RECORDS(sport_id, starts_at DESC)")
        db.execSQL("CREATE INDEX idx_verified_sport_competition ON $RECORDS(sport_id, competition_id, season_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Forward-only schema migrations are added before increasing DATABASE_VERSION.
    }

    @Synchronized
    fun save(records: List<VerifiedSportHistoryRecord>): Int {
        if (records.isEmpty()) return 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            records.forEach { record ->
                val values = ContentValues().apply {
                    put("provider_id", record.providerId)
                    put("provider_event_id", record.providerEventId)
                    put("sport_id", record.sportId)
                    put("competition_id", record.canonicalCompetitionId)
                    put("season_id", record.seasonId)
                    put("starts_at", record.startsAtEpochMs)
                    put("source_updated_at", record.sourceUpdatedAtEpochMs)
                    put("retrieved_at", record.retrievedAtEpochMs)
                    put("record_json", encode(record))
                }
                db.insertWithOnConflict(RECORDS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return records.size
    }

    fun recordsForSport(sportId: String, limit: Int = 2_000): List<VerifiedSportHistoryRecord> {
        require(sportId.matches(Regex("[a-z0-9-]{2,64}"))) { "Sport ID is invalid." }
        require(limit in 1..10_000) { "History limit must be between 1 and 10,000." }
        val result = mutableListOf<VerifiedSportHistoryRecord>()
        readableDatabase.query(
            RECORDS, arrayOf("record_json"), "sport_id = ?", arrayOf(sportId),
            null, null, "starts_at DESC, source_updated_at DESC", limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { decode(cursor.getString(0)) }.getOrNull()?.let(result::add)
            }
        }
        return result
    }


    /** Bounded page of verified historical provider results. */
    fun pageForSport(sportId: String, pageSize: Int = 50, offset: Int = 0): VerifiedSportHistoryPage {
        require(sportId.matches(Regex("[a-z0-9-]{2,64}"))) { "Sport ID is invalid." }
        require(pageSize in 1..100) { "Page size must be between 1 and 100." }
        require(offset in 0..1_000_000) { "History offset is out of range." }
        val records = mutableListOf<VerifiedSportHistoryRecord>()
        readableDatabase.query(
            RECORDS, arrayOf("record_json"), "sport_id = ?", arrayOf(sportId),
            null, null,
            "starts_at DESC, source_updated_at DESC, provider_id ASC, provider_event_id ASC",
            "$pageSize OFFSET $offset"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { decode(cursor.getString(0)) }.getOrNull()?.let(records::add)
            }
        }
        return VerifiedSportHistoryPage(records, offset, pageSize, countForSport(sportId))
    }

    fun countForSport(sportId: String): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $RECORDS WHERE sport_id = ?", arrayOf(sportId)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Synchronized
    fun clearSport(sportId: String): Int =
        writableDatabase.delete(RECORDS, "sport_id = ?", arrayOf(sportId))

    private fun encode(record: VerifiedSportHistoryRecord): String =
        JSONObject().apply {
            put("eventId", record.eventId)
            put("sportId", record.sportId)
            put("competitionId", record.canonicalCompetitionId ?: JSONObject.NULL)
            put("seasonId", record.seasonId ?: JSONObject.NULL)
            put("participants", JSONArray().apply {
                record.participants.forEach { participant ->
                    put(JSONObject().apply {
                        put("canonicalParticipantId", participant.canonicalParticipantId)
                        put("role", participant.role)
                        put("score", participant.score ?: JSONObject.NULL)
                        put("rank", participant.rank ?: JSONObject.NULL)
                        put("isWinner", participant.isWinner ?: JSONObject.NULL)
                        put("status", participant.status ?: JSONObject.NULL)
                        put("metrics", JSONObject().apply {
                            participant.metrics.forEach { (key, value) -> put(key, value) }
                        })
                    })
                }
            })
            put("venue", record.venue ?: JSONObject.NULL)
            put("round", record.round ?: JSONObject.NULL)
            put("format", record.format ?: JSONObject.NULL)
            put("providerId", record.providerId)
            put("providerEventId", record.providerEventId)
            put("sourceId", record.sourceId)
            put("sourceUpdatedAtEpochMs", record.sourceUpdatedAtEpochMs)
            put("retrievedAtEpochMs", record.retrievedAtEpochMs)
            put("resultObservedAtEpochMs", record.resultObservedAtEpochMs)
            put("ageMinutesAtRetrieval", record.ageMinutesAtRetrieval)
            put("startsAtEpochMs", record.startsAtEpochMs)
            put("eventName", record.eventName)
        }.toString()

    private fun decode(json: String): VerifiedSportHistoryRecord {
        val item = JSONObject(json)
        val participants = item.getJSONArray("participants")
        val mappedParticipants = (0 until participants.length()).map { index ->
            val participant = participants.getJSONObject(index)
            val metricsJson = participant.optJSONObject("metrics") ?: JSONObject()
            val metrics = buildMap {
                val keys = metricsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = metricsJson.optDouble(key, Double.NaN)
                    if (value.isFinite()) put(key, value)
                }
            }
            VerifiedSportParticipantResult(
                canonicalParticipantId = participant.getString("canonicalParticipantId"),
                role = participant.getString("role"),
                score = participant.optString("score").takeUnless { it == "null" },
                rank = if (participant.isNull("rank")) null else participant.optInt("rank"),
                isWinner = if (participant.isNull("isWinner")) null else participant.optBoolean("isWinner"),
                status = participant.optString("status").takeUnless { it == "null" },
                metrics = metrics
            )
        }
        return VerifiedSportHistoryRecord(
            eventId = item.getString("eventId"),
            sportId = item.getString("sportId"),
            canonicalCompetitionId = item.optString("competitionId").takeUnless { it == "null" },
            seasonId = item.optString("seasonId").takeUnless { it == "null" },
            participants = mappedParticipants,
            venue = item.optString("venue").takeUnless { it == "null" },
            round = item.optString("round").takeUnless { it == "null" },
            format = item.optString("format").takeUnless { it == "null" },
            providerId = item.getString("providerId"),
            providerEventId = item.getString("providerEventId"),
            sourceId = item.getString("sourceId"),
            sourceUpdatedAtEpochMs = item.getLong("sourceUpdatedAtEpochMs"),
            retrievedAtEpochMs = item.getLong("retrievedAtEpochMs"),
            resultObservedAtEpochMs = item.getLong("resultObservedAtEpochMs"),
            ageMinutesAtRetrieval = item.getLong("ageMinutesAtRetrieval"),
            startsAtEpochMs = item.getLong("startsAtEpochMs"),
            eventName = item.getString("eventName")
        )
    }

    private companion object {
        const val DATABASE_NAME = "aigaming_verified_sport_history.db"
        const val DATABASE_VERSION = 1
        const val RECORDS = "verified_sport_history"
    }
}
