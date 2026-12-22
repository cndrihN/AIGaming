package com.cndrih.aigaming.domain

data class FootballPredictionInput(
    val predictionInput: PredictionInput,
    val xgEstimate: FootballXgEstimate,
    val competitionId: String,
    val seasonId: String,
    val historicalMatchesUsed: Int,
    val sourceRetrievedAtEpochMs: Long
)

/** Connects a canonical fixture and its competition history to the existing Poisson engine input. */
object FootballPredictionInputFactory {
    fun create(
        homeTeamId: String,
        awayTeamId: String,
        homeTeamName: String,
        awayTeamName: String,
        dataset: FootballHistoricalDataset,
        asOfEpochMs: Long,
        priorMatches: Double = 5.0
    ): FootballPredictionInput {
        require(homeTeamId.isNotBlank() && awayTeamId.isNotBlank() && homeTeamId != awayTeamId) {
            "Distinct home and away team IDs are required."
        }
        require(asOfEpochMs >= dataset.latestSourceRetrievalEpochMs) {
            "Prediction reference time cannot precede the historical data retrieval time."
        }
        val homeStats = dataset.teams[homeTeamId]?.home
            ?: throw IllegalArgumentException("No home-venue history is available for the home team.")
        val awayStats = dataset.teams[awayTeamId]?.away
            ?: throw IllegalArgumentException("No away-venue history is available for the away team.")

        val ageMinutes = ((asOfEpochMs - dataset.latestSourceRetrievalEpochMs) / 60_000L)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val estimate = FootballStrengthEstimator.estimate(
            homeTeamHomeStats = homeStats,
            awayTeamAwayStats = awayStats,
            league = dataset.leagueBaseline,
            priorMatches = priorMatches,
            dataAgeMinutes = ageMinutes
        )
        val input = PredictionInput(
            homeTeam = homeTeamName,
            awayTeam = awayTeamName,
            homeExpectedGoals = estimate.homeExpectedGoals,
            awayExpectedGoals = estimate.awayExpectedGoals,
            homeMatchesUsed = estimate.homeMatchesUsed,
            awayMatchesUsed = estimate.awayMatchesUsed,
            dataAgeMinutes = ageMinutes
        )
        return FootballPredictionInput(
            predictionInput = input,
            xgEstimate = estimate,
            competitionId = dataset.competitionId,
            seasonId = dataset.seasonId,
            historicalMatchesUsed = dataset.matchCount,
            sourceRetrievedAtEpochMs = dataset.latestSourceRetrievalEpochMs
        )
    }
}
