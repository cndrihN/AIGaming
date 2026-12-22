package com.cndrih.aigaming.domain

/**
 * Canonical completed football result. Team and competition IDs must be stable provider-mapped IDs.
 * Names are deliberately excluded from model identity.
 */
data class HistoricalFootballMatch(
    val providerEventId: String,
    val competitionId: String,
    val seasonId: String,
    val homeTeamId: String,
    val awayTeamId: String,
    val homeGoals: Int,
    val awayGoals: Int,
    val status: String,
    val playedAtEpochMs: Long,
    val retrievedAtEpochMs: Long
) {
    init {
        require(providerEventId.isNotBlank() && competitionId.isNotBlank() && seasonId.isNotBlank()) {
            "Provider event, competition and season IDs are required."
        }
        require(homeTeamId.isNotBlank() && awayTeamId.isNotBlank() && homeTeamId != awayTeamId) {
            "Distinct home and away team IDs are required."
        }
        require(homeGoals >= 0 && awayGoals >= 0) { "Final scores cannot be negative." }
        require(playedAtEpochMs > 0 && retrievedAtEpochMs > 0) { "Match timestamps must be positive." }
    }
}

data class FootballTeamVenueRecord(
    val home: TeamVenueStats?,
    val away: TeamVenueStats?
)

data class FootballHistoricalDataset(
    val competitionId: String,
    val seasonId: String,
    val matchCount: Int,
    val leagueBaseline: LeagueScoringBaseline,
    val teams: Map<String, FootballTeamVenueRecord>,
    val latestSourceRetrievalEpochMs: Long
)

/**
 * Builds venue-split aggregates from verified completed results in one competition and season.
 * Provider adapters must resolve team aliases and mark only genuinely settled events as completed.
 */
object FootballHistoryAggregator {
    private val completedStatuses = setOf("finished", "final", "completed")

    fun aggregate(
        matches: List<HistoricalFootballMatch>,
        competitionId: String,
        seasonId: String,
        asOfEpochMs: Long
    ): FootballHistoricalDataset {
        require(competitionId.isNotBlank() && seasonId.isNotBlank()) {
            "Competition and season IDs are required."
        }
        require(asOfEpochMs > 0) { "Reference timestamp must be positive." }

        val selected = matches.filter {
            it.competitionId == competitionId &&
                it.seasonId == seasonId &&
                it.status.trim().lowercase() in completedStatuses &&
                it.playedAtEpochMs <= asOfEpochMs
        }
        require(selected.isNotEmpty()) { "No completed historical matches are available for this competition and season." }

        val duplicateIds = selected.groupingBy { it.providerEventId }.eachCount().filterValues { it > 1 }.keys
        require(duplicateIds.isEmpty()) { "Historical results contain duplicate provider event IDs." }

        val homeGoals = selected.sumOf { it.homeGoals }
        val awayGoals = selected.sumOf { it.awayGoals }
        val baseline = LeagueScoringBaseline(
            homeGoalsPerMatch = homeGoals.toDouble() / selected.size,
            awayGoalsPerMatch = awayGoals.toDouble() / selected.size
        )

        data class Totals(var matches: Int = 0, var scored: Int = 0, var conceded: Int = 0) {
            fun toStats() = TeamVenueStats(this.matches, scored, conceded)
        }
        data class MutableTeam(val home: Totals = Totals(), val away: Totals = Totals())

        val teams = mutableMapOf<String, MutableTeam>()
        selected.forEach { match ->
            val home = teams.getOrPut(match.homeTeamId) { MutableTeam() }
            home.home.matches++
            home.home.scored += match.homeGoals
            home.home.conceded += match.awayGoals

            val away = teams.getOrPut(match.awayTeamId) { MutableTeam() }
            away.away.matches++
            away.away.scored += match.awayGoals
            away.away.conceded += match.homeGoals
        }

        val records = teams.mapValues { (_, value) ->
            FootballTeamVenueRecord(
                home = value.home.takeIf { it.matches > 0 }?.toStats(),
                away = value.away.takeIf { it.matches > 0 }?.toStats()
            )
        }
        return FootballHistoricalDataset(
            competitionId = competitionId,
            seasonId = seasonId,
            matchCount = selected.size,
            leagueBaseline = baseline,
            teams = records,
            latestSourceRetrievalEpochMs = selected.maxOf { it.retrievedAtEpochMs }
        )
    }
}
