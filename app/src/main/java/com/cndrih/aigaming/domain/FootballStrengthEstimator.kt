package com.cndrih.aigaming.domain

/**
 * Finished-match aggregates for one team in one venue context and one competition window.
 * The caller must keep competition, season and venue context consistent across inputs.
 */
data class TeamVenueStats(
    val matches: Int,
    val goalsFor: Int,
    val goalsAgainst: Int
) {
    init {
        require(matches > 0) { "At least one finished match is required for each team." }
        require(goalsFor >= 0 && goalsAgainst >= 0) { "Goal totals cannot be negative." }
    }
}

data class LeagueScoringBaseline(
    val homeGoalsPerMatch: Double,
    val awayGoalsPerMatch: Double
) {
    init {
        require(homeGoalsPerMatch.isFinite() && homeGoalsPerMatch >= 0.0) {
            "League home scoring average must be non-negative and finite."
        }
        require(awayGoalsPerMatch.isFinite() && awayGoalsPerMatch >= 0.0) {
            "League away scoring average must be non-negative and finite."
        }
    }
}

data class FootballXgEstimate(
    val homeExpectedGoals: Double,
    val awayExpectedGoals: Double,
    val homeMatchesUsed: Int,
    val awayMatchesUsed: Int,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = FootballStrengthEstimator.MODEL_NAME
)

/**
 * Transparent, shrinkage-adjusted football expected-goals baseline.
 *
 * Home-team home-venue attack is compared with the league home scoring rate;
 * away-team away-venue attack is compared with the league away scoring rate.
 * Defensive factors use goals conceded in the corresponding venue context.
 * Prior matches pull small samples toward league averages to reduce overfitting.
 *
 * This is a baseline estimator, not a trained or calibrated forecasting model.
 */
object FootballStrengthEstimator {
    const val MODEL_NAME = "Venue-adjusted smoothed team strengths v1"
    private const val DEFAULT_PRIOR_MATCHES = 5.0
    private const val MAX_EXPECTED_GOALS = 8.0

    fun estimate(
        homeTeamHomeStats: TeamVenueStats,
        awayTeamAwayStats: TeamVenueStats,
        league: LeagueScoringBaseline,
        priorMatches: Double = DEFAULT_PRIOR_MATCHES,
        dataAgeMinutes: Int = 0
    ): FootballXgEstimate {
        require(priorMatches.isFinite() && priorMatches > 0.0) {
            "Prior match weight must be positive and finite."
        }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }

        val homeAttack = relativeStrength(
            smoothedRate(homeTeamHomeStats.goalsFor, homeTeamHomeStats.matches, league.homeGoalsPerMatch, priorMatches),
            league.homeGoalsPerMatch
        )
        val homeDefenceConceded = relativeStrength(
            smoothedRate(homeTeamHomeStats.goalsAgainst, homeTeamHomeStats.matches, league.awayGoalsPerMatch, priorMatches),
            league.awayGoalsPerMatch
        )

        val awayAttack = relativeStrength(
            smoothedRate(awayTeamAwayStats.goalsFor, awayTeamAwayStats.matches, league.awayGoalsPerMatch, priorMatches),
            league.awayGoalsPerMatch
        )
        val awayDefenceConceded = relativeStrength(
            smoothedRate(awayTeamAwayStats.goalsAgainst, awayTeamAwayStats.matches, league.homeGoalsPerMatch, priorMatches),
            league.homeGoalsPerMatch
        )

        val homeXg = (league.homeGoalsPerMatch * homeAttack * awayDefenceConceded)
            .coerceIn(0.0, MAX_EXPECTED_GOALS)
        val awayXg = (league.awayGoalsPerMatch * awayAttack * homeDefenceConceded)
            .coerceIn(0.0, MAX_EXPECTED_GOALS)

        val minimumSample = minOf(homeTeamHomeStats.matches, awayTeamAwayStats.matches)
        val quality = when {
            minimumSample < 5 || dataAgeMinutes > 24 * 60 -> EvidenceQuality.LIMITED
            minimumSample < 10 || dataAgeMinutes > 4 * 60 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }

        return FootballXgEstimate(
            homeExpectedGoals = homeXg,
            awayExpectedGoals = awayXg,
            homeMatchesUsed = homeTeamHomeStats.matches,
            awayMatchesUsed = awayTeamAwayStats.matches,
            evidenceQuality = quality
        )
    }

    /**
     * A zero league scoring rate can occur in a tiny history sample. There is no
     * evidence to estimate a relative attack/defence multiplier in that dimension,
     * so use neutral strength rather than divide by zero or fabricate a signal.
     * The resulting prediction remains LIMITED because these samples are small.
     */
    private fun relativeStrength(smoothedRate: Double, leagueAverage: Double): Double =
        if (leagueAverage == 0.0) 1.0 else smoothedRate / leagueAverage

    private fun smoothedRate(goals: Int, matches: Int, leagueAverage: Double, prior: Double): Double =
        (goals + prior * leagueAverage) / (matches + prior)
}
