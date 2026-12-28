package com.cndrih.aigaming.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.cndrih.aigaming.domain.Sport
import com.cndrih.aigaming.domain.SportsPrediction
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

@Entity(
    tableName = "sports_events",
    indices = [Index(value = ["sourceName"]), Index(value = ["sportName"])]
)
data class SportsEventEntity(
    @PrimaryKey val eventId: String,
    val sportName: String,
    val eventName: String,
    val competition: String,
    val eventTime: String,
    val venue: String,
    val eventStatus: String,
    val participantsJson: String,
    val sourceName: String,
    val sourceUrl: String,
    val providerEventId: String,
    val teamOrRunnerIdsJson: String,
    val leagueId: String,
    val season: String,
    val dataFacts: String,
    val regionCode: String,
    val eventFingerprint: String,
    val lastFetchedAt: Long,
    val analysisDataSnapshot: String? = null,
    val predictionJson: String? = null,
    val predictionFingerprint: String? = null,
    val predictionStatus: String = PredictionState.PENDING,
    val predictionError: String? = null,
    val predictionGeneratedAt: Long = 0L,
    val predictionExpiresAt: Long = 0L
) {
    fun toLiveSportsEvent(): LiveSportsEvent {
        val sport = Sport.entries.firstOrNull { it.name == sportName } ?: Sport.ALL
        return LiveSportsEvent(
            id = eventId,
            sport = sport,
            eventName = eventName,
            competition = competition,
            eventTime = eventTime,
            venue = venue,
            status = eventStatus,
            participants = jsonStringList(participantsJson),
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            providerEventId = providerEventId,
            teamOrRunnerIds = jsonStringList(teamOrRunnerIdsJson),
            leagueId = leagueId,
            season = season,
            dataFacts = dataFacts,
            regionCode = regionCode
        )
    }

    fun predictionOrNull(): SportsPrediction? =
        predictionJson?.let(PredictionJsonCodec::decode)

    companion object {
        fun from(event: LiveSportsEvent, now: Long = System.currentTimeMillis()): SportsEventEntity {
            val fingerprint = event.fingerprint()
            return SportsEventEntity(
                eventId = event.id,
                sportName = event.sport.name,
                eventName = event.eventName,
                competition = event.competition,
                eventTime = event.eventTime,
                venue = event.venue,
                eventStatus = event.status,
                participantsJson = JSONArray(event.participants).toString(),
                sourceName = event.sourceName,
                sourceUrl = event.sourceUrl,
                providerEventId = event.providerEventId,
                teamOrRunnerIdsJson = JSONArray(event.teamOrRunnerIds).toString(),
                leagueId = event.leagueId,
                season = event.season,
                dataFacts = event.dataFacts,
                regionCode = event.regionCode,
                eventFingerprint = fingerprint,
                lastFetchedAt = now
            )
        }
    }
}

object PredictionState {
    const val PENDING = "PENDING"
    const val ANALYZING = "ANALYZING"
    const val READY = "READY"
    const val WAITING_FOR_PROVIDER = "WAITING_FOR_PROVIDER"
    const val FAILED = "FAILED"
    const val NOT_PREDICTABLE = "NOT_PREDICTABLE"
}

@Dao
interface SportsEventDao {
    @Query("SELECT * FROM sports_events ORDER BY eventTime ASC, eventName ASC")
    fun observeAll(): Flow<List<SportsEventEntity>>

    @Query("SELECT * FROM sports_events ORDER BY eventTime ASC, eventName ASC")
    suspend fun getAll(): List<SportsEventEntity>

    @Query("SELECT * FROM sports_events WHERE eventId = :eventId LIMIT 1")
    suspend fun getById(eventId: String): SportsEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SportsEventEntity)

    @Query("DELETE FROM sports_events WHERE sourceName = :sourceName AND eventId NOT IN (:keepIds)")
    suspend fun deleteMissingFromSource(sourceName: String, keepIds: List<String>)

    @Query("DELETE FROM sports_events WHERE sourceName = :sourceName")
    suspend fun deleteAllFromSource(sourceName: String)

    @Query("UPDATE sports_events SET predictionStatus = 'PENDING', predictionError = NULL WHERE predictionStatus = 'ANALYZING'")
    suspend fun resetInterruptedAnalysis()

    @Query("UPDATE sports_events SET predictionStatus = :status, predictionError = :error, predictionExpiresAt = :retryAt WHERE eventId = :eventId AND eventFingerprint = :expectedFingerprint")
    suspend fun updateStatus(
        eventId: String,
        expectedFingerprint: String,
        status: String,
        error: String?,
        retryAt: Long
    ): Int

    @Query("UPDATE sports_events SET predictionStatus = 'ANALYZING', predictionError = NULL WHERE eventId = :eventId AND eventFingerprint = :expectedFingerprint AND predictionStatus != 'ANALYZING'")
    suspend fun claimAnalysis(eventId: String, expectedFingerprint: String): Int

    @Query("UPDATE sports_events SET predictionExpiresAt = :expiresAt, predictionStatus = 'READY', predictionError = NULL WHERE eventId = :eventId AND eventFingerprint = :expectedFingerprint AND predictionFingerprint = :dataFingerprint")
    suspend fun extendPredictionCache(
        eventId: String,
        expectedFingerprint: String,
        dataFingerprint: String,
        expiresAt: Long
    ): Int

    @Query("UPDATE sports_events SET analysisDataSnapshot = :analysisDataSnapshot, predictionJson = :predictionJson, predictionFingerprint = :dataFingerprint, predictionStatus = 'READY', predictionError = NULL, predictionGeneratedAt = :generatedAt, predictionExpiresAt = :expiresAt WHERE eventId = :eventId AND eventFingerprint = :expectedFingerprint")
    suspend fun savePrediction(
        eventId: String,
        expectedFingerprint: String,
        analysisDataSnapshot: String,
        predictionJson: String,
        dataFingerprint: String,
        generatedAt: Long,
        expiresAt: Long
    ): Int
}

@Database(
    entities = [SportsEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SportsEventsDatabase : RoomDatabase() {
    abstract fun sportsEventDao(): SportsEventDao

    companion object {
        @Volatile private var INSTANCE: SportsEventsDatabase? = null

        fun get(context: Context): SportsEventsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SportsEventsDatabase::class.java,
                    "ai_sports_events.db"
                ).build().also { INSTANCE = it }
            }
    }
}

class RoomSportsDataStore(private val database: SportsEventsDatabase) {
    private val dao = database.sportsEventDao()

    fun observeEvents(): Flow<List<SportsEventEntity>> = dao.observeAll()

    suspend fun getEvents(): List<SportsEventEntity> = dao.getAll()

    suspend fun getEvent(eventId: String): SportsEventEntity? = dao.getById(eventId)

    suspend fun sync(result: SportsDataRefreshResult) {
        val now = result.refreshedAt
        database.withTransaction {
            result.events.forEach { event ->
                val fresh = SportsEventEntity.from(event, now)
                val previous = dao.getById(event.id)
                if (previous != null && previous.eventFingerprint == fresh.eventFingerprint) {
                    dao.upsert(
                        fresh.copy(
                            analysisDataSnapshot = previous.analysisDataSnapshot,
                            predictionJson = previous.predictionJson,
                            predictionFingerprint = previous.predictionFingerprint,
                            predictionStatus = previous.predictionStatus,
                            predictionError = previous.predictionError,
                            predictionGeneratedAt = previous.predictionGeneratedAt,
                            predictionExpiresAt = previous.predictionExpiresAt
                        )
                    )
                } else {
                    // Any event/runner/team/score/status/form-data change invalidates its prediction.
                    dao.upsert(fresh.copy(predictionStatus = PredictionState.PENDING))
                }
            }

            result.successfulSources.forEach { source ->
                val currentIds = result.events.filter { it.sourceName == source }.map { it.id }.distinct()
                if (currentIds.isEmpty()) dao.deleteAllFromSource(source)
                else dao.deleteMissingFromSource(source, currentIds)
            }
        }
    }

    suspend fun resetInterruptedAnalysis() = dao.resetInterruptedAnalysis()

    suspend fun updatePredictionStatus(
        event: SportsEventEntity,
        status: String,
        message: String?,
        retryAt: Long
    ) {
        dao.updateStatus(
            eventId = event.eventId,
            expectedFingerprint = event.eventFingerprint,
            status = status,
            error = message,
            retryAt = retryAt
        )
    }

    suspend fun claimPrediction(event: SportsEventEntity): Boolean =
        dao.claimAnalysis(event.eventId, event.eventFingerprint) == 1

    suspend fun extendPredictionCache(
        event: SportsEventEntity,
        fingerprint: String,
        expiresAt: Long
    ) {
        dao.extendPredictionCache(
            eventId = event.eventId,
            expectedFingerprint = event.eventFingerprint,
            dataFingerprint = fingerprint,
            expiresAt = expiresAt
        )
    }

    suspend fun savePrediction(
        eventId: String,
        expectedFingerprint: String,
        prediction: SportsPrediction,
        dataFingerprint: String,
        analysisDataSnapshot: String,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        val count = dao.savePrediction(
            eventId = eventId,
            expectedFingerprint = expectedFingerprint,
            analysisDataSnapshot = analysisDataSnapshot,
            predictionJson = PredictionJsonCodec.encode(prediction),
            dataFingerprint = dataFingerprint,
            generatedAt = now,
            expiresAt = now + PredictionAutoProcessor.CACHE_TTL_MS
        )
        return count == 1
    }
}

object PredictionJsonCodec {
    fun encode(prediction: SportsPrediction): String {
        val insights = JSONArray().apply { prediction.insights.forEach { put(it) } }
        val references = JSONArray().apply { prediction.webSourceReferences.forEach { put(it) } }
        return JSONObject()
            .put("id", prediction.id)
            .put("sport", prediction.sport.name)
            .put("eventName", prediction.eventName)
            .put("competition", prediction.competition)
            .put("eventTime", prediction.eventTime)
            .put("venue", prediction.venue)
            .put("selection", prediction.selection)
            .put("predictedOutcome", prediction.predictedOutcome)
            .put("confidence", prediction.confidence)
            .put("confidenceLabel", prediction.confidenceLabel)
            .put("recommendedMarket", prediction.recommendedMarket)
            .put("strategy", prediction.strategy)
            .put("explanation", prediction.explanation)
            .put("insights", insights)
            .put("risk", prediction.risk)
            .put("alternative", prediction.alternative)
            .put("invalidation", prediction.invalidation)
            .put("isAiGenerated", prediction.isAiGenerated)
            .put("providerName", prediction.providerName)
            .put("modelName", prediction.modelName)
            .put("dataSource", prediction.dataSource)
            .put("sourceReference", prediction.sourceReference)
            .put("webSourceReferences", references)
            .put("generatedAt", prediction.generatedAt)
            .toString()
    }

    fun decode(raw: String): SportsPrediction? = runCatching {
        val json = JSONObject(raw)
        val sport = Sport.entries.firstOrNull { it.name == json.optString("sport") } ?: return null
        if (sport == Sport.ALL) return null
        val insights = json.optJSONArray("insights") ?: JSONArray()
        val references = json.optJSONArray("webSourceReferences") ?: JSONArray()
        SportsPrediction(
            id = json.optString("id"),
            sport = sport,
            eventName = json.optString("eventName"),
            competition = json.optString("competition"),
            eventTime = json.optString("eventTime"),
            venue = json.optString("venue"),
            selection = json.optString("selection"),
            predictedOutcome = json.optString("predictedOutcome"),
            confidence = json.optInt("confidence").coerceIn(0, 100),
            confidenceLabel = json.optString("confidenceLabel"),
            recommendedMarket = json.optString("recommendedMarket"),
            strategy = json.optString("strategy"),
            explanation = json.optString("explanation"),
            insights = (0 until insights.length()).map { insights.optString(it) },
            risk = json.optString("risk"),
            alternative = json.optString("alternative"),
            invalidation = json.optString("invalidation"),
            isAiGenerated = json.optBoolean("isAiGenerated", true),
            providerName = json.optString("providerName"),
            modelName = json.optString("modelName"),
            dataSource = json.optString("dataSource"),
            sourceReference = json.optString("sourceReference"),
            webSourceReferences = (0 until references.length()).map { references.optString(it) },
            generatedAt = json.optLong("generatedAt")
        )
    }.getOrNull()
}

fun LiveSportsEvent.fingerprint(): String {
    val stable = buildString {
        appendLine(sport.name)
        appendLine(eventName)
        appendLine(competition)
        appendLine(eventTime)
        appendLine(venue)
        appendLine(status)
        appendLine(participants.joinToString("|"))
        appendLine(sourceName)
        appendLine(sourceUrl)
        appendLine(providerEventId)
        appendLine(teamOrRunnerIds.joinToString("|"))
        appendLine(leagueId)
        appendLine(season)
        appendLine(dataFacts)
        appendLine(regionCode)
    }
    return stable.sha256()
}

fun String.sha256(): String =
    MessageDigest.getInstance("SHA-256")
        .digest(toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun jsonStringList(raw: String): List<String> =
    runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { array.optString(it) }
    }.getOrDefault(emptyList())
