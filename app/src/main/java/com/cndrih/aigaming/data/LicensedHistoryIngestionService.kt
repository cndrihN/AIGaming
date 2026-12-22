package com.cndrih.aigaming.data

import com.cndrih.aigaming.domain.EntityAliasMatcher
import com.cndrih.aigaming.domain.HistoricalFootballMatch
import com.cndrih.aigaming.domain.VerifiedFootballHistoryMapper

/**
 * Persists source-attributed licensed events/results, then exposes only safely-resolved football
 * matches to the existing historical aggregator. Unmatched entities remain stored for review.
 */
class LicensedHistoryIngestionService(
    private val store: CanonicalEventStore
) {
    fun ingest(
        snapshot: LicensedHistoricalResultsSnapshot,
        aliases: EntityAliasMatcher
    ): List<HistoricalFootballMatch> {
        require(snapshot.providerId.isNotBlank() && snapshot.retrievedAtEpochMs > 0L)
        val seenProviderEventIds = mutableSetOf<String>()
        val footballMatches = mutableListOf<HistoricalFootballMatch>()
        snapshot.events.forEach { item ->
            require(item.event.providerId == snapshot.providerId) {
                "Snapshot contains an event from a different provider."
            }
            require(seenProviderEventIds.add(item.event.providerEventId)) {
                "Snapshot contains duplicate provider event IDs."
            }
            store.upsertEvent(item.event)
            store.saveResult(item.event, item.result)
            VerifiedFootballHistoryMapper.map(item, aliases)?.let(footballMatches::add)
        }
        return footballMatches
    }
}
