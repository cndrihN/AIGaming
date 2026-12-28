package com.cndrih.aigaming.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object PredictionAutoProcessor {
    const val CACHE_TTL_MS = 60 * 60 * 1000L
    private const val RETRY_DELAY_MS = 15 * 60 * 1000L

    suspend fun process(
        context: Context,
        store: RoomSportsDataStore,
        eventSnapshot: SportsEventEntity,
        now: Long = System.currentTimeMillis()
    ) {
        val event = store.getEvent(eventSnapshot.eventId) ?: return
        if (event.eventFingerprint != eventSnapshot.eventFingerprint) return
        if (event.predictionStatus == PredictionState.ANALYZING ||
            event.predictionStatus == PredictionState.NOT_PREDICTABLE
        ) return
        if (event.predictionStatus == PredictionState.READY &&
            event.predictionJson != null &&
            event.predictionFingerprint != null &&
            event.predictionExpiresAt > now
        ) return
        if (event.predictionStatus == PredictionState.FAILED && event.predictionExpiresAt > now) return

        if (isTerminalEvent(event.eventStatus)) {
            store.updatePredictionStatus(event, PredictionState.NOT_PREDICTABLE, "Event is completed, cancelled or abandoned.", Long.MAX_VALUE)
            return
        }

        val aiProvider = runCatching { ProviderConfigStore.load(context) }.getOrElse { error ->
            if (event.predictionStatus != PredictionState.WAITING_FOR_PROVIDER) {
                store.updatePredictionStatus(
                    event,
                    PredictionState.WAITING_FOR_PROVIDER,
                    error.message ?: "Configure an OpenAI-compatible provider and fetch its model list in Settings.",
                    0L
                )
            }
            return
        }

        val claimed = store.claimPrediction(event)
        if (!claimed) return

        try {
            val sportsConfig = SportsDataConfigStore.load(context)
            val (eventInput, evidence) = withContext(Dispatchers.IO) {
                SportsDataRepository.enrichForAi(event.toLiveSportsEvent(), sportsConfig)
            }

            // The model cache key includes the event snapshot and the refreshed provider/web evidence.
            // If a form table, score, runner declaration or web result changed, its hash will differ.
            val currentDataFingerprint = (
                event.eventFingerprint + "\n" +
                    eventInput.dataSnapshot + "\n" +
                    eventInput.webSourceReferences.joinToString("\n") + "\n" +
                    evidence.joinToString("\n") { "${it.url}|${it.publishedDate}|${it.snippet}" }
                ).sha256()

            val currentAfterEnrichment = store.getEvent(event.eventId) ?: return
            if (currentAfterEnrichment.eventFingerprint != event.eventFingerprint) return

            if (currentAfterEnrichment.predictionJson != null &&
                currentAfterEnrichment.predictionFingerprint == currentDataFingerprint
            ) {
                store.extendPredictionCache(
                    event = currentAfterEnrichment,
                    fingerprint = currentDataFingerprint,
                    expiresAt = System.currentTimeMillis() + CACHE_TTL_MS
                )
                return
            }

            val prediction = withContext(Dispatchers.IO) {
                SportsAiPredictionService.generatePrediction(aiProvider, eventInput)
            }
            val saved = store.savePrediction(
                eventId = event.eventId,
                expectedFingerprint = event.eventFingerprint,
                prediction = prediction.copy(
                    webSourceReferences = eventInput.webSourceReferences.distinct().take(6)
                ),
                dataFingerprint = currentDataFingerprint,
                analysisDataSnapshot = eventInput.dataSnapshot
            )
            if (!saved) {
                // A provider refresh changed this event while inference was running.
                return
            }
        } catch (error: Exception) {
            store.updatePredictionStatus(
                event,
                PredictionState.FAILED,
                error.message ?: error.javaClass.simpleName,
                System.currentTimeMillis() + RETRY_DELAY_MS
            )
        }
    }

    private fun isTerminalEvent(status: String): Boolean {
        val value = status.trim().lowercase(Locale.ROOT)
        if (value.isBlank()) return false
        if (value.contains("not started") || value.contains("not finished") || value.contains("upcoming")) return false
        val terminalMarkers = listOf(
            "match finished", "finished", "full time", "full-time", "after race",
            "race finished", "completed", "cancelled", "canceled", "abandoned",
            "void", "final result", "result declared", "scratched"
        )
        return terminalMarkers.any(value::contains)
    }
}

