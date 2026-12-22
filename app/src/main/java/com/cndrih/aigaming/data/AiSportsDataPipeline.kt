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
 * Loads fixtures from the public ESPN scoreboard first, then uses the configured AI
 * provider only for fallback discovery and evidence-backed form analysis. Fixture
 * retrieval therefore works even when no AI provider key has been configured.
 */
class AiSportsDataPipeline(context: Context) {
    private val appContext = context.applicationContext
    private val fixtureStore = SportsFixtureStore(appContext)
    private val specialistHistory = SpecialistPredictionHistoryStore(appContext)
    private val providerStore = AiProviderProfileStore(appContext)
    private val modelCatalog = AiModelCatalogClient()
    private val espnFixtures = EspnPublicFixtureClient()
    private val researchAgent = AiSportsResearchAgent()

    /** Public scoreboards are keyless, so the data refresh can always be attempted. */
    suspend fun isConfigured(): Boolean = true

    suspend fun refresh(sportIds: List<String>, daysAhead: Int = 7): AiSportsPipelineResult {
        require(sportIds.isNotEmpty() && sportIds.size <= 10) { "Refresh one to ten sports at a time." }

        val warnings = mutableListOf<String>()
        val publicReport = espnFixtures.fetchFixtures(sportIds.distinct(), daysAhead)
        warnings += publicReport.warnings
        var fixtures = publicReport.fixtures

        val aiConfigResult = loadAiConfig()
        val config = aiConfigResult.first
        aiConfigResult.second?.let { warnings += it }

        // Use AI web search as a secondary discovery path only when the direct scoreboard
        // source has no events. Never allow an empty AI array to suppress direct fixtures.
        if (fixtures.isEmpty() && config != null) {
            try {
                val aiReport = researchAgent.researchFixtures(config, sportIds.distinct().take(5), daysAhead)
                fixtures = aiReport.fixtures
                if (fixtures.isNotEmpty()) {
                    warnings += "Some fixtures were discovered through AI-assisted public web research."
                }
            } catch (error: Exception) {
                warnings += "AI fallback discovery failed: ${(error.message ?: "request failed").take(220)}"
            }
        }

        val retrievedAt = System.currentTimeMillis()
        val providerName = if (fixtures.any { it.sourceUrls.any { url -> url.contains("espn.com", true) } }) {
            "ESPN public scoreboard"
        } else {
            "AI public web research"
        }
        val fixtureCount = if (fixtures.isEmpty()) 0 else withContext(Dispatchers.IO) {
            fixtureStore.saveSnapshot(
                FIXTURE_PROVIDER_ID,
                SportsFeedSnapshot(
                    providerName = providerName,
                    retrievedAtEpochMs = retrievedAt,
                    fixtures = fixtures.distinctBy { it.id }
                )
            )
        }

        if (config == null) {
            if (fixtures.isNotEmpty()) {
                warnings += "Fixtures were loaded without an AI provider. Add an AI endpoint and API key in Settings to generate evidence-backed predictions."
            } else {
                warnings += "No fixtures were returned for these sports and dates. Configure an AI provider to enable secondary public-web discovery and prediction research."
            }
            return AiSportsPipelineResult(
                fixturesDiscovered = fixtures.size,
                fixturesSaved = fixtureCount,
                modelRunsSaved = 0,
                modelRunsSkipped = 0,
                warnings = warnings.distinct(),
                retrievedAtEpochMs = retrievedAt
            )
        }

        var savedPredictions = 0
        var skippedPredictions = 0
        if (fixtures.isNotEmpty()) {
            val evidence = try {
                researchAgent.researchScenarioInputs(config, fixtures)
            } catch (error: Exception) {
                warnings += "Fixtures were loaded, but recent-form research failed: ${(error.message ?: "request failed").take(220)}"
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
            if (evidence.size < fixtures.size) {
                skippedPredictions += (fixtures.size - evidence.size).coerceAtLeast(0)
            }
        }

        if (fixtures.isEmpty()) {
            warnings += "No upcoming or live fixtures passed the available public-source checks for the selected sports."
        } else if (savedPredictions == 0) {
            warnings += "Fixtures are available, but predictions were not saved because recent participant form could not be sufficiently verified or recent model runs already exist."
        }
        return AiSportsPipelineResult(
            fixturesDiscovered = fixtures.size,
            fixturesSaved = fixtureCount,
            modelRunsSaved = savedPredictions,
            modelRunsSkipped = skippedPredictions,
            warnings = warnings.distinct(),
            retrievedAtEpochMs = retrievedAt
        )
    }

    private suspend fun loadAiConfig(): Pair<AiProviderConfig?, String?> {
        return try {
            providerStore.ensureLegacyProfile()
            val profile = providerStore.activeProfile()
                ?: return null to "AI predictions are disabled because no AI provider is configured."
            val apiKey = providerStore.apiKey(profile.id)?.takeIf { it.isNotBlank() }
                ?: return null to "AI predictions are disabled because the configured provider has no saved API key."
            val model = if (profile.model.equals(AiModelCatalogClient.AUTOMATIC_MODEL_ID, ignoreCase = true)) {
                val available = modelCatalog.listModels(
                    baseUrl = profile.baseUrl,
                    apiKey = apiKey,
                    apiKeyHeader = profile.apiKeyHeader,
                    apiKeyPrefix = profile.apiKeyPrefix
                )
                modelCatalog.selectAutomaticModel(available)
                    ?: return null to "The AI endpoint did not return a suitable text/chat model. Fixtures can still load."
            } else {
                profile.model
            }
            AiProviderConfig(
                baseUrl = profile.baseUrl,
                model = model,
                apiKey = apiKey,
                apiKeyHeader = profile.apiKeyHeader,
                apiKeyPrefix = profile.apiKeyPrefix
            ) to null
        } catch (error: Exception) {
            null to "AI prediction setup is unavailable: ${(error.message ?: "provider configuration error").take(180)}"
        }
    }

    companion object {
        const val FIXTURE_PROVIDER_ID = "public-scoreboards"
        const val PREDICTION_REFRESH_WINDOW_MS = 8L * 60L * 60L * 1000L
    }
}
