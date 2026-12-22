package com.cndrih.aigaming.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

data class StoredSportsFixture(
    val providerId: String,
    val providerName: String,
    val fixtureId: String,
    val sport: String,
    val competition: String,
    val homeTeam: String,
    val awayTeam: String,
    val startAtEpochMs: Long,
    val status: String,
    val sourceUpdatedAtEpochMs: Long,
    val retrievedAtEpochMs: Long,
    val oddsCount: Int,
    val sourceUrls: List<String> = emptyList()
)

/** Local fixture collection and timestamped odds observations, keyed by provider and event ID. */
class SportsFixtureStore(context: Context) : SQLiteOpenHelper(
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
            CREATE TABLE $FIXTURES (
                provider_id TEXT NOT NULL,
                fixture_id TEXT NOT NULL,
                provider_name TEXT NOT NULL,
                sport TEXT NOT NULL,
                competition TEXT NOT NULL,
                home_team TEXT NOT NULL,
                away_team TEXT NOT NULL,
                start_at INTEGER NOT NULL,
                status TEXT NOT NULL,
                source_updated_at INTEGER NOT NULL,
                retrieved_at INTEGER NOT NULL,
                source_urls TEXT NOT NULL DEFAULT '[]',
                PRIMARY KEY(provider_id, fixture_id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_fixtures_start ON $FIXTURES(start_at)")
        db.execSQL(
            """
            CREATE TABLE $ODDS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                provider_id TEXT NOT NULL,
                fixture_id TEXT NOT NULL,
                market TEXT NOT NULL,
                selection TEXT NOT NULL,
                decimal_odds REAL NOT NULL,
                bookmaker TEXT NOT NULL,
                observed_at INTEGER NOT NULL,
                retrieved_at INTEGER NOT NULL,
                UNIQUE(provider_id, fixture_id, market, selection, bookmaker, observed_at),
                FOREIGN KEY(provider_id, fixture_id)
                    REFERENCES $FIXTURES(provider_id, fixture_id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_odds_fixture_time ON $ODDS(provider_id, fixture_id, observed_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $FIXTURES ADD COLUMN source_urls TEXT NOT NULL DEFAULT '[]'")
        }
    }

    /** Upserts fixtures and appends new timestamped odds observations in one transaction. */
    fun saveSnapshot(providerId: String, snapshot: SportsFeedSnapshot): Int {
        require(providerId.matches(Regex("[a-z0-9][a-z0-9._-]{1,63}"))) { "Provider ID is invalid." }
        val db = writableDatabase
        var fixtureCount = 0
        db.beginTransaction()
        try {
            snapshot.fixtures.forEach { fixture ->
                val fixtureValues = ContentValues().apply {
                    put("provider_id", providerId)
                    put("fixture_id", fixture.id)
                    put("provider_name", snapshot.providerName)
                    put("sport", fixture.sport)
                    put("competition", fixture.competition)
                    put("home_team", fixture.homeTeam)
                    put("away_team", fixture.awayTeam)
                    put("start_at", fixture.startAtEpochMs)
                    put("status", fixture.status)
                    put("source_updated_at", fixture.sourceUpdatedAtEpochMs)
                    put("retrieved_at", snapshot.retrievedAtEpochMs)
                    put("source_urls", JSONArray(fixture.sourceUrls.filter { it.startsWith("https://", true) }.distinct()).toString())
                }
                val updated = db.update(
                    FIXTURES,
                    fixtureValues,
                    "provider_id = ? AND fixture_id = ?",
                    arrayOf(providerId, fixture.id)
                )
                if (updated == 0) db.insertOrThrow(FIXTURES, null, fixtureValues)
                fixtureCount++

                fixture.odds.forEach { quote ->
                    val quoteValues = ContentValues().apply {
                        put("provider_id", providerId)
                        put("fixture_id", fixture.id)
                        put("market", quote.market)
                        put("selection", quote.selection)
                        put("decimal_odds", quote.decimalOdds)
                        put("bookmaker", quote.bookmaker)
                        put("observed_at", quote.observedAtEpochMs)
                        put("retrieved_at", snapshot.retrievedAtEpochMs)
                    }
                    db.insertWithOnConflict(ODDS, null, quoteValues, SQLiteDatabase.CONFLICT_IGNORE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return fixtureCount
    }

    /** Returns active live fixtures plus scheduled fixtures without admitting finished events. */
    fun currentAndUpcoming(
        nowEpochMs: Long = System.currentTimeMillis(),
        limit: Int = 500
    ): List<StoredSportsFixture> {
        require(limit in 1..1000) { "Fixture limit must be between 1 and 1000." }
        val activeStatus = """
            lower(f.status) LIKE '%live%'
            OR lower(f.status) LIKE '%in-play%'
            OR lower(f.status) LIKE '%in play%'
            OR lower(f.status) LIKE '%in_progress%'
            OR lower(f.status) LIKE '%in progress%'
            OR lower(f.status) IN ('ht', 'halftime', 'half-time', '1st half', '2nd half', 'extra time', 'penalties')
        """.trimIndent()
        val sql = """
            SELECT f.*,
                (SELECT COUNT(*) FROM $ODDS o
                 WHERE o.provider_id = f.provider_id AND o.fixture_id = f.fixture_id) AS odds_count
            FROM $FIXTURES f
            WHERE ($activeStatus OR f.start_at >= ?)
              AND lower(f.status) NOT IN ('finished', 'final', 'cancelled', 'canceled', 'abandoned')
            ORDER BY f.start_at ASC
            LIMIT ?
        """.trimIndent()
        val fixtures = mutableListOf<StoredSportsFixture>()
        readableDatabase.rawQuery(sql, arrayOf(nowEpochMs.toString(), limit.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                fixtures += StoredSportsFixture(
                    providerId = cursor.getString(cursor.getColumnIndexOrThrow("provider_id")),
                    providerName = cursor.getString(cursor.getColumnIndexOrThrow("provider_name")),
                    fixtureId = cursor.getString(cursor.getColumnIndexOrThrow("fixture_id")),
                    sport = cursor.getString(cursor.getColumnIndexOrThrow("sport")),
                    competition = cursor.getString(cursor.getColumnIndexOrThrow("competition")),
                    homeTeam = cursor.getString(cursor.getColumnIndexOrThrow("home_team")),
                    awayTeam = cursor.getString(cursor.getColumnIndexOrThrow("away_team")),
                    startAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("start_at")),
                    status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                    sourceUpdatedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("source_updated_at")),
                    retrievedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("retrieved_at")),
                    oddsCount = cursor.getInt(cursor.getColumnIndexOrThrow("odds_count")),
                    sourceUrls = decodeSourceUrls(cursor.getString(cursor.getColumnIndexOrThrow("source_urls")))
                )
            }
        }
        return fixtures
    }

    fun upcoming(nowEpochMs: Long = System.currentTimeMillis(), limit: Int = 100): List<StoredSportsFixture> {
        require(limit in 1..1000) { "Fixture limit must be between 1 and 1000." }
        val sql = """
            SELECT f.*,
                (SELECT COUNT(*) FROM $ODDS o
                 WHERE o.provider_id = f.provider_id AND o.fixture_id = f.fixture_id) AS odds_count
            FROM $FIXTURES f
            WHERE f.start_at >= ? AND lower(f.status) NOT IN ('finished', 'final', 'cancelled', 'canceled')
            ORDER BY f.start_at ASC
            LIMIT ?
        """.trimIndent()
        val fixtures = mutableListOf<StoredSportsFixture>()
        readableDatabase.rawQuery(sql, arrayOf(nowEpochMs.toString(), limit.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                fixtures += StoredSportsFixture(
                    providerId = cursor.getString(cursor.getColumnIndexOrThrow("provider_id")),
                    providerName = cursor.getString(cursor.getColumnIndexOrThrow("provider_name")),
                    fixtureId = cursor.getString(cursor.getColumnIndexOrThrow("fixture_id")),
                    sport = cursor.getString(cursor.getColumnIndexOrThrow("sport")),
                    competition = cursor.getString(cursor.getColumnIndexOrThrow("competition")),
                    homeTeam = cursor.getString(cursor.getColumnIndexOrThrow("home_team")),
                    awayTeam = cursor.getString(cursor.getColumnIndexOrThrow("away_team")),
                    startAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("start_at")),
                    status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                    sourceUpdatedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("source_updated_at")),
                    retrievedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("retrieved_at")),
                    oddsCount = cursor.getInt(cursor.getColumnIndexOrThrow("odds_count")),
                    sourceUrls = decodeSourceUrls(cursor.getString(cursor.getColumnIndexOrThrow("source_urls")))
                )
            }
        }
        return fixtures
    }

    fun oddsForFixture(providerId: String, fixtureId: String): List<SportsMarketQuote> {
        val quotes = mutableListOf<SportsMarketQuote>()
        readableDatabase.query(
            ODDS,
            arrayOf("market", "selection", "decimal_odds", "bookmaker", "observed_at"),
            "provider_id = ? AND fixture_id = ?",
            arrayOf(providerId, fixtureId),
            null,
            null,
            "observed_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                quotes += SportsMarketQuote(
                    market = cursor.getString(0),
                    selection = cursor.getString(1),
                    decimalOdds = cursor.getDouble(2),
                    bookmaker = cursor.getString(3),
                    observedAtEpochMs = cursor.getLong(4)
                )
            }
        }
        return quotes
    }

    /** Removes stale locally cached snapshots by retrieval time, preserving prediction history. */
    fun pruneStaleCache(
        maxAgeMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Int {
        require(maxAgeMs in 1..(365L * 24L * 60L * 60L * 1000L)) {
            "Cache retention must be between 1 millisecond and 365 days."
        }
        val cutoff = (nowEpochMs - maxAgeMs).coerceAtLeast(0L)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(ODDS, "retrieved_at < ?", arrayOf(cutoff.toString()))
            val removed = db.delete(FIXTURES, "retrieved_at < ?", arrayOf(cutoff.toString()))
            db.setTransactionSuccessful()
            return removed
        } finally {
            db.endTransaction()
        }
    }

    /** Clears fixture and quote cache only; saved prediction history is stored separately. */
    fun clearCache(): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(ODDS, null, null)
            val removed = db.delete(FIXTURES, null, null)
            db.setTransactionSuccessful()
            return removed
        } finally {
            db.endTransaction()
        }
    }

    /** Explicit retention helper; never silently discards provider history during sync. */
    fun pruneBefore(cutoffEpochMs: Long): Int {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.delete(ODDS, "observed_at < ?", arrayOf(cutoffEpochMs.toString()))
            val removedFixtures = db.delete(FIXTURES, "start_at < ?", arrayOf(cutoffEpochMs.toString()))
            db.setTransactionSuccessful()
            removedFixtures
        } finally {
            db.endTransaction()
        }
    }

    private fun decodeSourceUrls(value: String): List<String> {
        val array = runCatching { JSONArray(value) }.getOrElse { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            array.optString(index).takeIf { it.startsWith("https://", true) && it.length <= 2048 }
        }.distinct().take(8)
    }

    private companion object {
        const val DATABASE_NAME = "aigaming_sports_data.db"
        const val DATABASE_VERSION = 2
        const val FIXTURES = "sports_fixtures"
        const val ODDS = "odds_observations"
    }
}
