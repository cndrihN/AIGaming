package com.cndrih.aigaming

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cndrih.aigaming.data.PredictionHistoryStore
import com.cndrih.aigaming.data.VerifiedSportHistoryStore
import com.cndrih.aigaming.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryPaginationInstrumentedTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun verifiedProviderResultsAreReturnedInStablePages() {
        context.deleteDatabase("aigaming_verified_sport_history.db")
        val store = VerifiedSportHistoryStore(context)
        try {
            val start = 1_800_000_000_000L
            val records = (0 until 23).map { index ->
                val timestamp = start + index * 60_000L
                VerifiedSportHistoryRecord(
                    eventId = "event-$index",
                    sportId = "basketball",
                    canonicalCompetitionId = "competition",
                    seasonId = "2026",
                    participants = listOf(
                        VerifiedSportParticipantResult("team-a", "home", "100", null, true, "finished", mapOf("offensive_rating" to 112.0)),
                        VerifiedSportParticipantResult("team-b", "away", "95", null, false, "finished", mapOf("offensive_rating" to 105.0))
                    ),
                    venue = "Arena",
                    round = "Round $index",
                    format = "regular",
                    providerId = "test-provider",
                    providerEventId = "provider-event-$index",
                    sourceId = "test-provider",
                    sourceUpdatedAtEpochMs = timestamp + 1_000L,
                    retrievedAtEpochMs = timestamp + 2_000L,
                    resultObservedAtEpochMs = timestamp + 2_000L,
                    ageMinutesAtRetrieval = 0,
                    startsAtEpochMs = timestamp,
                    eventName = "Team A vs Team B $index"
                )
            }
            assertEquals(23, store.save(records))
            val first = store.pageForSport("basketball", pageSize = 20, offset = 0)
            val second = store.pageForSport("basketball", pageSize = 20, offset = first.nextOffset)
            assertEquals(20, first.records.size)
            assertEquals(3, second.records.size)
            assertEquals(23, first.totalCount)
            assertEquals(23, second.totalCount)
            assertTrue(first.hasMore)
            assertFalse(second.hasMore)
            assertEquals("event-22", first.records.first().eventId)
        } finally {
            store.close()
            context.deleteDatabase("aigaming_verified_sport_history.db")
        }
    }

    @Test
    fun savedPredictionHistorySupportsLoadMorePages() {
        context.deleteDatabase("aigaming_predictions.db")
        val store = PredictionHistoryStore(context)
        try {
            repeat(23) { index ->
                val input = PredictionInput(
                    homeTeam = "Home $index",
                    awayTeam = "Away $index",
                    homeExpectedGoals = 1.5,
                    awayExpectedGoals = 1.0,
                    homeMatchesUsed = 8,
                    awayMatchesUsed = 8,
                    dataAgeMinutes = 5
                )
                store.save(PredictionRecord.create(input, PredictionEngine.predict(input), 1_800_000_000_000L + index))
            }
            val first = store.page(offset = 0, pageSize = 20)
            val second = store.page(offset = first.nextOffset, pageSize = 20)
            assertEquals(20, first.records.size)
            assertEquals(3, second.records.size)
            assertEquals(23, first.totalCount)
            assertTrue(first.hasMore)
            assertFalse(second.hasMore)
        } finally {
            store.close()
            context.deleteDatabase("aigaming_predictions.db")
        }
    }
}
