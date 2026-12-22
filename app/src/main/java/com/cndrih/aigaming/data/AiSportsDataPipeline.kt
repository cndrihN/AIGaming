package com.cndrih.aigaming.data

import android.content.Context
import com.cndrih.aigaming.domain.SportScenarioPredictionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AiSportsPipelineResult(
    val fixturesDiscovered: Int,
    val fixturesSaved: Int,
    val modelRunsSaved: Int,
    val modelRunsSkipped: Int,
    val warnings: List<String>,
    val retrievedAtEpochMs: Long
)

/**
 * Coordinates public-web discovery, AI evidence extraction, persistence and the
 * existing deterministic sport-aware prediction engine.
 *
 * The model never writes a prediction directly: it supplies bounded inputs that
 * must pass validation in AiSportsResearchAgent and SportScenarioPredictionEngine.
 */
class AiSportsDataPipeline(context: Context) {
    private val appContext = context.applicationContext
    private val fixtureStore = SportsFixtureStore(appContext)
    private val specialistHistory = SpecialistPredictionHistoryStore(appContext)
    private val providerStore = AiProviderProfileStore(appContext)
    private val modelCatalog = AiModelCatalogClient()
    private val researchAgent = AiSportsResearchAgent()

    suspend fun isConfigured(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            providerStore.ensureLegacyProfile()
            val profile = providerStore.activeProfile() ?: return@runCatching false
            !profile.baseUrl.isBlank() && !providerStore.apiKey(profile.id).isNullOrBlank()
        }.getOrDefault(false)
    }

    suspend fun refresh(sportIds: List<String>, daysAhead: Int = 7): AiSportsPipelineResult {
        require(sportIds.isNotEmpty() && sportIds.size <= 5) { "Refresh one to five sports at a time." }
        providerStore.ensureLegacyProfile()
        val profile = providerStore.activeProfile()
            ?: throw IllegalStateException("Add an AI provider in Settings before refreshing sports data.")
        val apiKey = providerStore.apiKey(profile.id)?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Save an API key in AI Settings before refreshing sports data.")
        val model = if (profile.model.equals(AiModelCatalogClient.AUTOMATIC_MODEL_ID, ignoreCase = true)) {
            val available = modelCatalog.listModels(
                baseUrl = profile.baseUrl,
                apiKey = apiKey,
                apiKeyHeader = profile.apiKeyHeader,
                apiKeyPrefix = profile.apiKeyPrefix
            )
            modelCatalog.selectAutomaticModel(available)
                ?: throw IllegalStateException("The endpoint did not return a suitable text/chat model.")
        } else {
            profile.model
        }
        val config = AiProviderConfig(
            baseUrl = profile.baseUrl,
            model = model,
            apiKey = apiKey,
            apiKeyHeader = profile.apiKeyHeader,
            apiKeyPrefix = profile.apiKeyPrefix
        )
        val report = researchAgent.researchFixtures(config, sportIds.distinct(), daysAhead)
        val fixtureCount = if (report.fixtures.isEmpty()) 0 else withContext(Dispatchers.IO) {
            fixtureStore.saveSnapshot(
                AI_PUBLIC_WEB_PROVIDER_ID,
                SportsFeedSnapshot(
                    providerName = "AI public web research",
                    retrievedAtEpochMs = report.retrievedAtEpochMs,
                    fixtures = report.fixtures
                )
            )
        }

        val warnings = mutableListOf<String>()
        var savedPredictions = 0
        var skippedPredictions = 0
        if (report.fixtures.isNotEmpty()) {
            val evidence = try {
                researchAgent.researchScenarioInputs(config, report.fixtures)
            } catch (error: Exception) {
                warnings += "Fixtures were saved, but recent-form research was unavailable: ${error.message ?: "request failed"}"
                emptyList()
            }
            val recentIds = withContext(Dispatchers.IO) {
                specialistHistory.recent(limit = 100).filter {
                    System.currentTimeMillis() - it.createdAtEpochMs < PREDICTION_REFRESH_WINDOW_MS
                }.mapNotNull { it.inputs["fixtureId"] }.toSet()
            }
            evidence.forEach { row ->
                if (row.fixtureId in recentIds) {
                    skippedPredictions++
                } else {
                    val result = runCatching { SportScenarioPredictionEngine.predict(row.input) }.getOrElse {
                        skippedPredictions++
                        return@forEach
                    }
                    val probabilityText = String.format(
                        java.util.Locale.US,
                        "Home %.1f%% · Draw %.1f%% · Away %.1f%%",
                        result.probabilityA * 100.0,
                        result.drawProbability * 100.0,
                        result.probabilityB * 100.0
                    )
                    val sources = row.sources.map { it.url }.distinct().take(6)
                    val summary = buildString {
                        append(probabilityText)
                        append("\n\nEvidence: ").append(result.evidenceLabel).append(". ")
                        append(row.evidenceSummary)
                        append("\n\nModel: ").append(result.modelLabel)
                        append("\n\nSource pages:")
                        sources.forEach { append("\n").append(it) }
                        append("\n\nThis is an uncertain model estimate from public research, not a guaranteed result.")
                    }
                    withContext(Dispatchers.IO) {
                        specialistHistory.save(
                            sportId = row.input.sportId,
                            title = "${row.input.participantA} vs ${row.input.participantB}",
                            summary = summary,
                            inputs = mapOf(
                                "fixtureId" to row.fixtureId,
                                "sportId" to row.input.sportId,
                                "participantA" to row.input.participantA,
                                "participantB" to row.input.participantB,
                                "probabilityA" to result.probabilityA.toString(),
                                "drawProbability" to result.drawProbability.toString(),
                                "probabilityB" to result.probabilityB.toString(),
                                "matchesA" to row.input.matchesA.toString(),
                                "matchesB" to row.input.matchesB.toString(),
                                "evidenceScore" to result.evidenceScore.toString(),
                                "model" to result.modelLabel,
                                "sources" to sources.joinToString("\n")
                            )
                        )
                    }
                    savedPredictions++
                }
            }
            if (evidence.size < report.fixtures.size) {
                skippedPredictions += (report.fixtures.size - evidence.size).coerceAtLeast(0)
            }
        }
        if (report.fixtures.isEmpty()) {
            warnings += "No fixtures passed participant, date and source-evidence checks for the selected sports."
        } else if (savedPredictions == 0) {
            warnings += "Fixtures are available, but no predictions were saved because enough recent, source-backed form data was not found."
        }
        return AiSportsPipelineResult(
            fixturesDiscovered = report.fixtures.size,
            fixturesSaved = fixtureCount,
            modelRunsSaved = savedPredictions,
            modelRunsSkipped = skippedPredictions,
            warnings = warnings,
            retrievedAtEpochMs = report.retrievedAtEpochMs
        )
    }

    companion object {
        const val AI_PUBLIC_WEB_PROVIDER_ID = "ai-public-web"
        const val PREDICTION_REFRESH_WINDOW_MS = 8L * 60L * 60L * 1000L
    }
}
