package com.cndrih.aigaming.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.MatchOutcome
import com.cndrih.aigaming.domain.PredictionInput
import com.cndrih.aigaming.domain.PredictionRecord
import com.cndrih.aigaming.domain.PredictionResult
import com.cndrih.aigaming.domain.ScoreProbability
import org.json.JSONArray
import org.json.JSONObject

data class PredictionHistoryPage(
    val records: List<PredictionRecord>,
    val offset: Int,
    val pageSize: Int,
    val totalCount: Int
) {
    val hasMore: Boolean get() = offset + records.size < totalCount
    val nextOffset: Int get() = offset + records.size
}

/** Local-only prediction history. No fixture or prediction data leaves the device. */
class PredictionHistoryStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id TEXT PRIMARY KEY NOT NULL,
                created_at INTEGER NOT NULL,
                home_team TEXT NOT NULL,
                away_team TEXT NOT NULL,
                home_xg REAL NOT NULL,
                away_xg REAL NOT NULL,
                home_matches INTEGER NOT NULL,
                away_matches INTEGER NOT NULL,
                data_age INTEGER NOT NULL,
                p_home REAL NOT NULL,
                p_draw REAL NOT NULL,
                p_away REAL NOT NULL,
                p_over25 REAL NOT NULL,
                p_btts REAL NOT NULL,
                top_scores TEXT NOT NULL,
                evidence_quality TEXT NOT NULL,
                model_name TEXT NOT NULL,
                actual_outcome TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_predictions_created_at ON $TABLE(created_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema migrations are added here before incrementing DATABASE_VERSION.
    }

    fun save(record: PredictionRecord) {
        val values = ContentValues().apply {
            put("id", record.id)
            put("created_at", record.createdAtEpochMs)
            put("home_team", record.input.homeTeam)
            put("away_team", record.input.awayTeam)
            put("home_xg", record.input.homeExpectedGoals)
            put("away_xg", record.input.awayExpectedGoals)
            put("home_matches", record.input.homeMatchesUsed)
            put("away_matches", record.input.awayMatchesUsed)
            put("data_age", record.input.dataAgeMinutes)
            put("p_home", record.result.homeWinProbability)
            put("p_draw", record.result.drawProbability)
            put("p_away", record.result.awayWinProbability)
            put("p_over25", record.result.over25Probability)
            put("p_btts", record.result.bothTeamsToScoreProbability)
            put("top_scores", encodeScores(record.result.mostLikelyScores))
            put("evidence_quality", record.result.evidenceQuality.name)
            put("model_name", record.result.modelName)
            record.actualOutcome?.let { put("actual_outcome", it.name) }
        }
        writableDatabase.insertOrThrow(TABLE, null, values)
    }

    fun recent(limit: Int = 100): List<PredictionRecord> {
        require(limit in 1..1000) { "History limit must be between 1 and 1000." }
        val records = mutableListOf<PredictionRecord>()
        readableDatabase.query(
            TABLE,
            null,
            null,
            null,
            null,
            null,
            "created_at DESC",
            limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) records += cursor.toPredictionRecord()
        }
        return records
    }


    /** Bounded offset page for long local prediction histories. */
    fun page(offset: Int = 0, pageSize: Int = 25): PredictionHistoryPage {
        require(offset in 0..1_000_000) { "History offset is out of range." }
        require(pageSize in 1..100) { "Page size must be between 1 and 100." }
        val total = count()
        val records = mutableListOf<PredictionRecord>()
        readableDatabase.query(
            TABLE, null, null, null, null, null,
            "created_at DESC, id DESC", "$pageSize OFFSET $offset"
        ).use { cursor ->
            while (cursor.moveToNext()) records += cursor.toPredictionRecord()
        }
        return PredictionHistoryPage(records, offset, pageSize, total)
    }

    fun count(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun settle(id: String, outcome: MatchOutcome): Boolean {
        val values = ContentValues().apply { put("actual_outcome", outcome.name) }
        return writableDatabase.update(
            TABLE,
            values,
            "id = ? AND actual_outcome IS NULL",
            arrayOf(id)
        ) == 1
    }

    private fun android.database.Cursor.toPredictionRecord(): PredictionRecord {
        val input = PredictionInput(
            homeTeam = getString(getColumnIndexOrThrow("home_team")),
            awayTeam = getString(getColumnIndexOrThrow("away_team")),
            homeExpectedGoals = getDouble(getColumnIndexOrThrow("home_xg")),
            awayExpectedGoals = getDouble(getColumnIndexOrThrow("away_xg")),
            homeMatchesUsed = getInt(getColumnIndexOrThrow("home_matches")),
            awayMatchesUsed = getInt(getColumnIndexOrThrow("away_matches")),
            dataAgeMinutes = getInt(getColumnIndexOrThrow("data_age"))
        )
        val result = PredictionResult(
            homeWinProbability = getDouble(getColumnIndexOrThrow("p_home")),
            drawProbability = getDouble(getColumnIndexOrThrow("p_draw")),
            awayWinProbability = getDouble(getColumnIndexOrThrow("p_away")),
            over25Probability = getDouble(getColumnIndexOrThrow("p_over25")),
            bothTeamsToScoreProbability = getDouble(getColumnIndexOrThrow("p_btts")),
            mostLikelyScores = decodeScores(getString(getColumnIndexOrThrow("top_scores"))),
            evidenceQuality = runCatching {
                EvidenceQuality.valueOf(getString(getColumnIndexOrThrow("evidence_quality")))
            }.getOrDefault(EvidenceQuality.LIMITED),
            modelName = getString(getColumnIndexOrThrow("model_name"))
        )
        val outcomeIndex = getColumnIndexOrThrow("actual_outcome")
        val actualOutcome = if (isNull(outcomeIndex)) null else runCatching {
            MatchOutcome.valueOf(getString(outcomeIndex))
        }.getOrNull()
        return PredictionRecord(
            id = getString(getColumnIndexOrThrow("id")),
            createdAtEpochMs = getLong(getColumnIndexOrThrow("created_at")),
            input = input,
            result = result,
            actualOutcome = actualOutcome
        )
    }

    private fun encodeScores(scores: List<ScoreProbability>): String =
        JSONArray().apply {
            scores.forEach { score ->
                put(
                    JSONObject()
                        .put("home", score.homeGoals)
                        .put("away", score.awayGoals)
                        .put("probability", score.probability)
                )
            }
        }.toString()

    private fun decodeScores(json: String): List<ScoreProbability> {
        val array = JSONArray(json)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ScoreProbability(
                homeGoals = item.getInt("home"),
                awayGoals = item.getInt("away"),
                probability = item.getDouble("probability")
            )
        }
    }

    private companion object {
        const val DATABASE_NAME = "aigaming_predictions.db"
        const val DATABASE_VERSION = 1
        const val TABLE = "predictions"
    }
}
