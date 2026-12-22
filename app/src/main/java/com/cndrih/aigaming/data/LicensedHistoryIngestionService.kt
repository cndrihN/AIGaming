package com.cndrih.aigaming.data

import com.cndrih.aigaming.domain.EntityAliasMatcher
import com.cndrih.aigaming.domain.HistoricalFootballMatch
import com.cndrih.aigaming.domain.VerifiedFootballHistoryMapper
import com.cndrih.aigaming.domain.VerifiedSportHistoryMapper
import com.cndrih.aigaming.domain.VerifiedSportHistoryRecord

/** Persists source-attributed canonical events/results and all safely-resolved sport histories. */
class LicensedHistoryIngestionService(
    private val store: CanonicalEventStore,
    private val verifiedHistoryStore: VerifiedSportHistoryStore? = null
) {
    fun mapVerifiedSportRecords(
        snapshot: LicensedHistoricalResultsSnapshot,
        aliases: EntityAliasMatcher
    ): List<VerifiedSportHistoryRecord> {
        require(snapshot.providerId.isNotBlank() && snapshot.retrievedAtEpochMs > 0L)
        return snapshot.events.mapNotNull { item ->
            require(item.event.providerId == snapshot.providerId) {
                "Snapshot contains an event from a different provider."
            }
            VerifiedSportHistoryMapper.map(item, aliases)
        }
    }

    fun ingest(
        snapshot: LicensedHistoricalResultsSnapshot,
        aliases: EntityAliasMatcher
    ): List<HistoricalFootballMatch> {
        require(snapshot.providerId.isNotBlank() && snapshot.retrievedAtEpochMs > 0L)
        val seenProviderEventIds = mutableSetOf<String>()
        val footballMatches = mutableListOf<HistoricalFootballMatch>()
        val verifiedRecords = mutableListOf<VerifiedSportHistoryRecord>()

        snapshot.events.forEach { item ->
            require(item.event.providerId == snapshot.providerId) {
                "Snapshot contains an event from a different provider."
            }
            require(seenProviderEventIds.add(item.event.providerEventId)) {
                "Snapshot contains duplicate provider event IDs."
            }
            store.upsertEvent(item.event)
            store.saveResult(item.event, item.result)
            VerifiedSportHistoryMapper.map(item, aliases)?.let { verifiedRecords += it }
            VerifiedFootballHistoryMapper.map(item, aliases)?.let(footballMatches::add)
        }
        if (verifiedRecords.isNotEmpty()) verifiedHistoryStore?.save(verifiedRecords)
        return footballMatches
    }
}
