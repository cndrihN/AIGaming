package com.cndrih.aigaming.data

data class OddsApiSport(
    val key: String,
    val title: String,
    val group: String,
    val active: Boolean
)

data class OddsApiOutcomeQuote(
    val name: String,
    val decimalOdds: Double
)

data class OddsApiMarket(
    val key: String,
    val outcomes: List<OddsApiOutcomeQuote>
)

data class OddsApiBookmaker(
    val key: String,
    val title: String,
    val lastUpdateEpochMs: Long?,
    val markets: List<OddsApiMarket>
)

data class OddsApiEvent(
    val id: String,
    val sportKey: String,
    val sportTitle: String,
    val commenceTimeEpochMs: Long,
    val homeTeam: String,
    val awayTeam: String,
    val bookmakers: List<OddsApiBookmaker>
)

data class OddsApiSnapshot(
    val retrievedAtEpochMs: Long,
    val events: List<OddsApiEvent>
)
