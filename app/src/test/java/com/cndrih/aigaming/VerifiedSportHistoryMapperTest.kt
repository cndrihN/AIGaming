package com.cndrih.aigaming
import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test
class VerifiedSportHistoryMapperTest {
 private fun event(status:CanonicalEventStatus=CanonicalEventStatus.FINISHED)=CanonicalSportEvent(
  eventId="evt-1",sportId="cricket",competitionId="comp-provider",seasonId="2026",
  eventName="Team A v Team B",startsAtEpochMs=1_800_000_000_000,status=status,
  participants=listOf(EventParticipant("p1","Team A",providerIds=mapOf("licensed" to "ta")),EventParticipant("p2","Team B",providerIds=mapOf("licensed" to "tb"))),
  venue="Ground",round="Final",format="T20",providerId="licensed",providerEventId="p-event-1",
  sourceUpdatedAtEpochMs=1_800_000_100_000,retrievedAtEpochMs=1_800_000_160_000)
 private fun aliases()=EntityAliasMatcher(listOf(
  EntityAlias(AliasEntityType.PARTICIPANT,"team-a","Team A",setOf("A"),mapOf("licensed" to "ta")),
  EntityAlias(AliasEntityType.PARTICIPANT,"team-b","Team B",setOf("B"),mapOf("licensed" to "tb")),
  EntityAlias(AliasEntityType.COMPETITION,"comp-1","Premier T20",setOf("Premier League"),mapOf("licensed" to "comp-provider"))
 ))
 private fun item(status:CanonicalEventStatus=CanonicalEventStatus.FINISHED)=LicensedHistoricalEvent(event(status),CanonicalEventResult("r1",status,listOf(ParticipantResult("p1","170/6",isWinner=true),ParticipantResult("p2","165/8",isWinner=false)),"finished","licensed",1_800_000_170_000))
 @Test fun mapsFinishedMultiSportResultsWithSourceAndFreshness(){val r=VerifiedSportHistoryMapper.map(item(),aliases())!!;assertEquals("cricket",r.sportId);assertEquals("team-a",r.participants[0].canonicalParticipantId);assertEquals("comp-1",r.canonicalCompetitionId);assertEquals("licensed",r.sourceId);assertEquals(1L,r.ageMinutesAtRetrieval)}
 @Test fun rejectsUnfinishedEvents(){assertNull(VerifiedSportHistoryMapper.map(item(CanonicalEventStatus.SCHEDULED),aliases()))}
 @Test fun rejectsUnmatchedParticipants(){val bad=EntityAliasMatcher(emptyList());assertNull(VerifiedSportHistoryMapper.map(item(),bad))}
 @Test fun rejectsMissingCompetitionAlias(){val partial=EntityAliasMatcher(aliasesForParticipantsOnly());assertNull(VerifiedSportHistoryMapper.map(item(),partial))}
 private fun aliasesForParticipantsOnly()=listOf(EntityAlias(AliasEntityType.PARTICIPANT,"team-a","Team A",emptySet(),mapOf("licensed" to "ta")),EntityAlias(AliasEntityType.PARTICIPANT,"team-b","Team B",emptySet(),mapOf("licensed" to "tb")))
}
