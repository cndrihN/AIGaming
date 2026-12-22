package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.ln

enum class TeamSportCode { BANDY, HANDBALL, ICE_HOCKEY, FLOORBALL, FUTSAL, LACROSSE, WATER_POLO }

/**
 * Sport-specific scoring-rate baseline for high-tempo team sports.
 * Inputs are rates over the regulation match, already adjusted for opponent strength.
 * Ice hockey output is regulation-time only: overtime/shootout settlement is not inferred.
 */
data class TeamSportRateInput(
    val sport: TeamSportCode,
    val homeTeam: String,
    val awayTeam: String,
    val homeScoringOpportunities: Double,
    val awayScoringOpportunities: Double,
    val homeConversionRate: Double,
    val awayConversionRate: Double,
    val homeOpponentSuppression: Double = 0.0,
    val awayOpponentSuppression: Double = 0.0,
    val homeGoalkeeperSaveRate: Double? = null,
    val awayGoalkeeperSaveRate: Double? = null,
    val homeSpecialTeamsAdjustment: Double = 0.0,
    val awaySpecialTeamsAdjustment: Double = 0.0,
    val homeAdvantage: Double = 0.0,
    val homeMatchesUsed: Int,
    val awayMatchesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank() && homeTeam != awayTeam)
        require(listOf(homeScoringOpportunities, awayScoringOpportunities, homeConversionRate,
            awayConversionRate, homeOpponentSuppression, awayOpponentSuppression,
            homeSpecialTeamsAdjustment, awaySpecialTeamsAdjustment, homeAdvantage).all { it.isFinite() })
        require(homeScoringOpportunities in 0.1..200.0 && awayScoringOpportunities in 0.1..200.0)
        require(homeConversionRate in 0.001..1.0 && awayConversionRate in 0.001..1.0)
        require(homeOpponentSuppression in -0.8..0.8 && awayOpponentSuppression in -0.8..0.8)
        require(homeGoalkeeperSaveRate == null || homeGoalkeeperSaveRate in 0.0..1.0)
        require(awayGoalkeeperSaveRate == null || awayGoalkeeperSaveRate in 0.0..1.0)
        require(homeSpecialTeamsAdjustment in -10.0..10.0 && awaySpecialTeamsAdjustment in -10.0..10.0)
        require(homeAdvantage in -5.0..5.0)
        require(homeMatchesUsed >= 0 && awayMatchesUsed >= 0 && dataAgeMinutes >= 0)
    }
}

data class TeamSportRateResult(
    val sport: TeamSportCode,
    val expectedHomeScore: Double,
    val expectedAwayScore: Double,
    val expectedTotal: Double,
    val homeWinProbability: Double,
    val drawProbability: Double,
    val awayWinProbability: Double,
    val overLineProbability: Double?,
    val evidenceQuality: EvidenceQuality,
    val settlementNote: String
) {
    init {
        require(listOf(expectedHomeScore, expectedAwayScore, expectedTotal, homeWinProbability,
            drawProbability, awayWinProbability).all { it.isFinite() })
        require(kotlin.math.abs(homeWinProbability + drawProbability + awayWinProbability - 1.0) < 1e-8)
    }
}

object TeamSportRateEngine {
    fun predict(input: TeamSportRateInput, overLine: Double? = null): TeamSportRateResult {
        require(overLine == null || (overLine.isFinite() && overLine >= 0.5))
        val homeKeeperFactor = input.homeGoalkeeperSaveRate?.let { 1.0 - it } ?: 1.0
        val awayKeeperFactor = input.awayGoalkeeperSaveRate?.let { 1.0 - it } ?: 1.0
        val home = (input.homeScoringOpportunities * input.homeConversionRate *
            (1.0 - input.awayOpponentSuppression) * awayKeeperFactor +
            input.homeSpecialTeamsAdjustment + input.homeAdvantage).coerceAtLeast(0.05)
        val away = (input.awayScoringOpportunities * input.awayConversionRate *
            (1.0 - input.homeOpponentSuppression) * homeKeeperFactor +
            input.awaySpecialTeamsAdjustment).coerceAtLeast(0.05)
        val maxBucket = when (input.sport) {
            TeamSportCode.ICE_HOCKEY, TeamSportCode.FLOORBALL, TeamSportCode.FUTSAL -> 16
            TeamSportCode.BANDY, TeamSportCode.HANDBALL, TeamSportCode.LACROSSE, TeamSportCode.WATER_POLO -> 24
        }
        val h = poisson(home, maxBucket)
        val a = poisson(away, maxBucket)
        var hw = 0.0; var dr = 0.0; var aw = 0.0; var over = 0.0
        for (x in h.indices) for (y in a.indices) {
            val p = h[x] * a[y]
            when { x > y -> hw += p; x == y -> dr += p; else -> aw += p }
            if (overLine != null && x + y > overLine) over += p
        }
        val total = hw + dr + aw
        val minimumSample = minOf(input.homeMatchesUsed, input.awayMatchesUsed)
        val evidence = when {
            minimumSample < 5 || input.dataAgeMinutes > 1440 -> EvidenceQuality.LIMITED
            minimumSample < 12 || input.dataAgeMinutes > 360 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
        val note = if (input.sport == TeamSportCode.ICE_HOCKEY)
            "Regulation-time probabilities only; overtime and shootout settlement are excluded."
        else "Regulation-time result baseline; competition-specific extra-time rules are not inferred."
        return TeamSportRateResult(input.sport, home, away, home + away,
            hw / total, dr / total, aw / total,
            overLine?.let { (over / total).coerceIn(0.0, 1.0) }, evidence, note)
    }

    private fun poisson(mean: Double, cap: Int): DoubleArray {
        val p = DoubleArray(cap + 1)
        p[0] = exp(-mean)
        for (i in 1 until cap) p[i] = p[i - 1] * mean / i
        p[cap] = (1.0 - p.take(cap).sum()).coerceAtLeast(0.0)
        return p
    }
}

/** Calibration diagnostics for settled three-way forecasts; bins expose reliability, not a promise. */
data class CalibrationBin(val lowerInclusive: Double, val upperExclusive: Double,
    val count: Int, val meanForecast: Double?, val observedFrequency: Double?)

data class ThreeWayCalibrationReport(val settledCount: Int, val multiclassBrierScore: Double?,
    val logLoss: Double?, val accuracy: Double?, val reliabilityBins: List<CalibrationBin>)

object ThreeWayCalibration {
    data class Observation(val probabilities: List<Double>, val actualIndex: Int) {
        init {
            require(probabilities.size == 3 && probabilities.all { it.isFinite() && it in 0.0..1.0 })
            require(kotlin.math.abs(probabilities.sum() - 1.0) < 1e-6)
            require(actualIndex in 0..2)
        }
    }
    fun evaluate(observations: List<Observation>, bins: Int = 10): ThreeWayCalibrationReport {
        require(bins in 2..20)
        if (observations.isEmpty()) return ThreeWayCalibrationReport(0, null, null, null,
            (0 until bins).map { CalibrationBin(it.toDouble()/bins, (it+1).toDouble()/bins, 0, null, null) })
        var brier = 0.0; var logLoss = 0.0; var correct = 0
        val forecastValues = mutableListOf<Pair<Double, Boolean>>()
        observations.forEach { o ->
            val predicted = o.probabilities.indices.maxBy { o.probabilities[it] }
            if (predicted == o.actualIndex) correct++
            o.probabilities.forEachIndexed { i, p ->
                val target = if (i == o.actualIndex) 1.0 else 0.0
                brier += (p-target)*(p-target)
                forecastValues += p to (target == 1.0)
            }
            logLoss -= ln(o.probabilities[o.actualIndex].coerceAtLeast(1e-15))
        }
        val reliability = (0 until bins).map { index ->
            val lower = index.toDouble()/bins; val upper = (index+1).toDouble()/bins
            val values = forecastValues.filter { it.first >= lower && (it.first < upper || index == bins-1 && it.first <= upper) }
            CalibrationBin(lower, upper, values.size,
                values.takeIf { it.isNotEmpty() }?.map { it.first }?.average(),
                values.takeIf { it.isNotEmpty() }?.count { it.second }?.toDouble()?.div(values.size))
        }
        return ThreeWayCalibrationReport(observations.size, brier/(observations.size*3.0),
            logLoss/observations.size, correct.toDouble()/observations.size, reliability)
    }
}
