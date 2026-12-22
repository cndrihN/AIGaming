package com.cndrih.aigaming.data

data class SportsProviderProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val fixturesPath: String,
    val apiKeyHeader: String = "Authorization",
    val apiKeyPrefix: String = "Bearer "
) {
    init {
        require(id.matches(Regex("[a-z0-9][a-z0-9._-]{1,63}"))) { "Provider ID must be a lowercase safe identifier." }
        require(name.isNotBlank()) { "Provider name is required." }
        require(baseUrl.startsWith("https://") || baseUrl.startsWith("http://10.0.2.2")) {
            "Remote sports-data endpoints must use HTTPS."
        }
        require(fixturesPath.startsWith("/") && !fixturesPath.contains("://")) {
            "Fixtures path must be a relative API path beginning with /."
        }
        require(apiKeyHeader.matches(Regex("[A-Za-z0-9-]{1,64}"))) { "API key header is invalid." }
        require(!apiKeyPrefix.contains('\n') && !apiKeyPrefix.contains('\r')) { "API key prefix is invalid." }
    }

    val credentialSlot: String get() = "sports_$id"
}

data class SportsMarketQuote(
    val market: String,
    val selection: String,
    val decimalOdds: Double,
    val bookmaker: String,
    val observedAtEpochMs: Long
)

data class SportsFixture(
    val id: String,
    val sport: String,
    val competition: String,
    val homeTeam: String,
    val awayTeam: String,
    val startAtEpochMs: Long,
    val status: String,
    val sourceUpdatedAtEpochMs: Long,
    val odds: List<SportsMarketQuote>,
    val sourceUrls: List<String> = emptyList()
)

data class SportsFeedSnapshot(
    val providerName: String,
    val retrievedAtEpochMs: Long,
    val fixtures: List<SportsFixture>
)
