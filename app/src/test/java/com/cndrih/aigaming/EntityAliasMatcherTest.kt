package com.cndrih.aigaming

import com.cndrih.aigaming.domain.LicensedHistoricalEvent
import com.cndrih.aigaming.domain.AliasEntityType
import com.cndrih.aigaming.domain.AliasResolution
import com.cndrih.aigaming.domain.CanonicalEventResult
import com.cndrih.aigaming.domain.CanonicalEventStatus
import com.cndrih.aigaming.domain.CanonicalSportEvent
import com.cndrih.aigaming.domain.EntityAlias
import com.cndrih.aigaming.domain.EntityAliasMatcher
import com.cndrih.aigaming.domain.EventParticipant
import com.cndrih.aigaming.domain.ParticipantResult
import com.cndrih.aigaming.domain.VerifiedFootballHistoryMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntityAliasMatcherTest {
    private val aliases = listOf(
        EntityAlias(AliasEntityType.PARTICIPANT, "team-ars", "Arsenal", setOf("Arsenal FC", "The Gunners"), mapOf("provider" to "p-1")),
        EntityAlias(AliasEntityType.PARTICIPANT, "team-che", "Chelsea", setOf("Chelsea FC")),
        EntityAlias(AliasEntityType.COMPETITION, "league-epl", "Premier League", setOf("English Premier League"), mapOf("provider" to "comp-1"))
    )

    @Test fun normalizesPunctuationCaseAndDiacritics() {
        val matcher = EntityAliasMatcher(aliases)
        val result = matcher.resolve(AliasEntityType.PARTICIPANT, "other", null, "  ARSÉNAL-FC ")
        assertTrue(result is AliasResolution.Matched)
        assertEquals("team-ars", (result as AliasResolution.Matched).canonicalId)
    }

    @Test fun providerIdTakesPrecedenceOverDisplayName() {
        val matcher = EntityAliasMatcher(aliases)
        val result = matcher.resolve(AliasEntityType.PARTICIPANT, "provider", "p-1", "A different label")
        assertEquals("team-ars", (result as AliasResolution.Matched).canonicalId)
    }

    @Test fun ambiguousAliasesAreNeverAutoMerged() {
        val matcher = EntityAliasMatcher(aliases + EntityAlias(
            AliasEntityType.PARTICIPANT, "team-other", "Arsenal FC", setOf("Arsenal")
        ))
        val result = matcher.resolve(AliasEntityType.PARTICIPANT, "unknown", null, "Arsenal")
        assertTrue(result is AliasResolution.Ambiguous)
    }

    @Test fun unmatchedNamesRemainUnresolved() {
        assertEquals(
            AliasResolution.Unmatched,
            EntityAliasMatcher(aliases).resolve(AliasEntityType.PARTICIPANT, "provider", null, "Unknown XI")
        )
    }

    @Test fun onlyVerifiedFinishedFootballResultsMapToHistory() {
        val event = CanonicalSportEvent(
            eventId = "canonical-event",
            sportId = "football",
            competitionId = "comp-1",
            seasonId = "season-2026",
            eventName = "Arsenal v Chelsea",
            startsAtEpochMs = 1_790_000_000_000,
            status = CanonicalEventStatus.FINISHED,
            participants = listOf(
                EventParticipant("home-p", "Arsenal FC", "home", mapOf("provider" to "p-1")),
                EventParticipant("away-p", "Chelsea FC", "away")
            ),
            venue = null,
            round = null,
            format = null,
            providerId = "provider",
            providerEventId = "event-1",
            sourceUpdatedAtEpochMs = 1_790_000_001_000,
            retrievedAtEpochMs = 1_790_000_002_000
        )
        val result = CanonicalEventResult(
            resultId = "result-1",
            status = CanonicalEventStatus.FINISHED,
            participants = listOf(
                ParticipantResult("home-p", score = "2"),
                ParticipantResult("away-p", score = "1")
            ),
            sourceId = "provider",
            observedAtEpochMs = 1_790_000_002_000
        )
        val mapped = VerifiedFootballHistoryMapper.map(
            LicensedHistoricalEvent(event, result),
            EntityAliasMatcher(aliases)
        )
        assertEquals("team-ars", mapped?.homeTeamId)
        assertEquals("team-che", mapped?.awayTeamId)
        assertEquals("league-epl", mapped?.competitionId)
        assertEquals(2, mapped?.homeGoals)
        assertEquals(1, mapped?.awayGoals)
    }

    @Test fun unresolvedParticipantPreventsHistoryContamination() {
        val event = CanonicalSportEvent(
            "event", "football", "comp-1", "season", "Arsenal v Unknown",
            1_790_000_000_000, CanonicalEventStatus.FINISHED,
            listOf(EventParticipant("h", "Arsenal", "home"), EventParticipant("a", "Unknown", "away")),
            null, null, null, "provider", "event-2", 1_790_000_001_000, 1_790_000_002_000
        )
        val result = CanonicalEventResult(
            "result", CanonicalEventStatus.FINISHED,
            listOf(ParticipantResult("h", score = "2"), ParticipantResult("a", score = "0")),
            sourceId = "provider", observedAtEpochMs = 1_790_000_002_000
        )
        assertNull(VerifiedFootballHistoryMapper.map(
            LicensedHistoricalEvent(event, result), EntityAliasMatcher(aliases)
        ))
    }
}
