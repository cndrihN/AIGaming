package com.cndrih.aigaming

import com.cndrih.aigaming.data.OddsApiBookmaker
import com.cndrih.aigaming.data.OddsApiEvent
import com.cndrih.aigaming.data.OddsApiMarket
import com.cndrih.aigaming.data.OddsApiOutcomeQuote
import com.cndrih.aigaming.data.OddsApiSnapshot
import com.cndrih.aigaming.data.OddsApiSportsFeedMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OddsApiSportsFeedMapperTest {
    @Test
    fun mapsFootballEventAndTimestampedBookmakerQuotes() {
        val retrievedAt = 1_800_000_100_000L
        val updatedAt = retrievedAt - 15_000L
        val snapshot = OddsApiSnapshot(
            retrievedAtEpochMs = retrievedAt,
            events = listOf(
                OddsApiEvent(
                    id = "event-123",
                    sportKey = "soccer_epl",
                    sportTitle = "English Premier League",
                    commenceTimeEpochMs = retrievedAt + 3_600_000L,
                    homeTeam = "Arsenal",
                    awayTeam = "Chelsea",
                    bookmakers = listOf(
                        OddsApiBookmaker(
                            key = "example",
                            title = "Example Bookmaker",
                            lastUpdateEpochMs = updatedAt,
                            markets = listOf(
                                OddsApiMarket(
                                    key = "h2h",
                                    outcomes = listOf(
                                        OddsApiOutcomeQuote("Arsenal", 1.9),
                                        OddsApiOutcomeQuote("Draw", 3.5),
                                        OddsApiOutcomeQuote("Chelsea", 4.2)
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )

        val feed = OddsApiSportsFeedMapper.map(snapshot)
        val fixture = feed.fixtures.single()

        assertEquals("The Odds API", feed.providerName)
        assertEquals(retrievedAt, feed.retrievedAtEpochMs)
        assertEquals("event-123", fixture.id)
        assertEquals("football", fixture.sport)
        assertEquals("English Premier League", fixture.competition)
        assertEquals("Arsenal", fixture.homeTeam)
        assertEquals("Chelsea", fixture.awayTeam)
        assertEquals(updatedAt, fixture.sourceUpdatedAtEpochMs)
        assertEquals(3, fixture.odds.size)
        assertEquals("h2h", fixture.odds.first().market)
        assertEquals("Example Bookmaker", fixture.odds.first().bookmaker)
        assertEquals(updatedAt, fixture.odds.first().observedAtEpochMs)
    }

    @Test
    fun fallsBackToRetrievalTimeWhenBookmakerTimestampIsMissing() {
        val retrievedAt = 1_800_000_100_000L
        val feed = OddsApiSportsFeedMapper.map(
            OddsApiSnapshot(
                retrievedAt,
                listOf(
                    OddsApiEvent(
                        "event-1", "tennis_atp", "ATP",
                        retrievedAt + 60_000L, "Player A", "Player B",
                        listOf(OddsApiBookmaker("book", "Book", null, emptyList()))
                    )
                )
            )
        )

        assertEquals(retrievedAt, feed.fixtures.single().sourceUpdatedAtEpochMs)
    }

    @Test
    fun rejectsDuplicateEventIdsAndInvalidRetrievalTime() {
        val event = OddsApiEvent(
            "duplicate", "soccer_epl", "EPL", 1_800_000_000_000L,
            "Arsenal", "Chelsea", emptyList()
        )
        assertThrows(IllegalArgumentException::class.java) {
            OddsApiSportsFeedMapper.map(OddsApiSnapshot(1_800_000_000_000L, listOf(event, event)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            OddsApiSportsFeedMapper.map(OddsApiSnapshot(0L, emptyList()))
        }
    }
}
