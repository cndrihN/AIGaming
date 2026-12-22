package com.cndrih.aigaming

import com.cndrih.aigaming.data.OddsApiEvent
import com.cndrih.aigaming.data.OddsApiEventMapper
import com.cndrih.aigaming.data.OddsApiBookmaker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OddsApiEventMapperTest {
    @Test
    fun mapsFootballOddsEventToCanonicalFootballEvent() {
        val event = OddsApiEvent(
            id = "ev-1",
            sportKey = "soccer_epl",
            sportTitle = "EPL",
            commenceTimeEpochMs = 1_800_000_000_000L,
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            bookmakers = listOf(OddsApiBookmaker("bet365_au", "Bet365", 1_800_000_000_000L, emptyList()))
        )
        val mapped = OddsApiEventMapper.map(event, 1_800_000_010_000L)
        assertEquals("football", mapped.sportId)
        assertEquals("the-odds-api:ev-1", mapped.eventId)
        assertEquals(2, mapped.participants.size)
        assertEquals("Arsenal", mapped.participants.first().name)
    }

    @Test
    fun keepsUnsupportedProviderKeysExplicitlyUnmapped() {
        assertTrue(OddsApiEventMapper.mapSportKey("some_new_sport").startsWith("unmapped:"))
        assertTrue(OddsApiEventMapper.mapSportKey("rugbyleague_nrl").startsWith("unmapped:"))
        assertEquals("rugby-union", OddsApiEventMapper.mapSportKey("rugbyunion_super_league"))
    }
}
