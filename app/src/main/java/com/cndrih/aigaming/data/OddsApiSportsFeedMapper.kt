package com.cndrih.aigaming.data

/**
 * Converts The Odds API's current event/market response into the app's shared fixture cache.
 * This adapter is intentionally limited to events returned by the configured Odds API sport key;
 * historical results still come only from the separately licensed history gateway.
 */
object OddsApiSportsFeedMapper {
    const val PROVIDER_ID = "the-odds-api"

    fun map(snapshot: OddsApiSnapshot): SportsFeedSnapshot {
        require(snapshot.retrievedAtEpochMs > 0L) { "Odds API retrieval timestamp must be positive." }
        val fixtures = snapshot.events.map { event ->
            require(event.id.isNotBlank()) { "Odds API event ID is required." }
            require(event.homeTeam.isNotBlank() && event.awayTeam.isNotBlank()) {
                "Odds API event participants are required."
            }
            require(event.commenceTimeEpochMs > 0L) { "Odds API event start time is invalid." }
            require(event.sportKey.isNotBlank()) { "Odds API sport key is required." }

            val odds = event.bookmakers.flatMap { bookmaker ->
                bookmaker.markets.flatMap { market ->
                    market.outcomes.mapNotNull { outcome ->
                        if (outcome.name.isBlank() || !outcome.decimalOdds.isFinite() || outcome.decimalOdds <= 1.0) {
                            null
                        } else {
                            SportsMarketQuote(
                                market = market.key,
                                selection = outcome.name,
                                decimalOdds = outcome.decimalOdds,
                                bookmaker = bookmaker.title.ifBlank { bookmaker.key },
                                observedAtEpochMs = bookmaker.lastUpdateEpochMs ?: snapshot.retrievedAtEpochMs
                            )
                        }
                    }
                }
            }
            SportsFixture(
                id = event.id,
                sport = OddsApiEventMapper.mapSportKey(event.sportKey),
                competition = event.sportTitle.ifBlank { event.sportKey },
                homeTeam = event.homeTeam,
                awayTeam = event.awayTeam,
                startAtEpochMs = event.commenceTimeEpochMs,
                status = "scheduled",
                sourceUpdatedAtEpochMs = event.bookmakers.mapNotNull { it.lastUpdateEpochMs }.maxOrNull()
                    ?: snapshot.retrievedAtEpochMs,
                odds = odds
            )
        }
        val duplicateIds = fixtures.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys
        require(duplicateIds.isEmpty()) { "Odds API snapshot contains duplicate event IDs." }
        return SportsFeedSnapshot(
            providerName = "The Odds API",
            retrievedAtEpochMs = snapshot.retrievedAtEpochMs,
            fixtures = fixtures
        )
    }
}
