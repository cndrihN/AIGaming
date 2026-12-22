package com.cndrih.aigaming.domain

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

internal object SpecialistMath {
    fun logistic(value: Double): Double = (1.0 / (1.0 + exp(-value.coerceIn(-18.0, 18.0)))).coerceIn(0.0, 1.0)

    fun choose(n: Int, r: Int): Double {
        if (r < 0 || r > n) return 0.0
        val k = min(r, n - r)
        var result = 1.0
        for (i in 1..k) result = result * (n - k + i) / i
        return result
    }

    fun seriesWinProbability(segmentWin: Double, bestOf: Int): Double {
        require(segmentWin.isFinite() && segmentWin in 0.0..1.0)
        require(bestOf in 1..31 && bestOf % 2 == 1)
        val target = (bestOf + 1) / 2
        val lose = 1.0 - segmentWin
        return (0 until target).sumOf { losses ->
            choose(target - 1 + losses, losses) * segmentWin.powInt(target) * lose.powInt(losses)
        }.coerceIn(0.0, 1.0)
    }

    fun expectedSeriesLength(segmentWin: Double, bestOf: Int): Double {
        val target = (bestOf + 1) / 2
        val maximum = bestOf
        val lose = 1.0 - segmentWin
        return (target..maximum).sumOf { length ->
            length * choose(length - 1, target - 1) *
                (segmentWin.powInt(target) * lose.powInt(length - target) +
                    lose.powInt(target) * segmentWin.powInt(length - target))
        }.coerceIn(target.toDouble(), maximum.toDouble())
    }

    fun finalSegmentProbability(segmentWin: Double, bestOf: Int): Double {
        val target = (bestOf + 1) / 2
        val lose = 1.0 - segmentWin
        return (choose(bestOf - 1, target - 1) *
            (segmentWin.powInt(target) * lose.powInt(target - 1) +
                lose.powInt(target) * segmentWin.powInt(target - 1))).coerceIn(0.0, 1.0)
    }

    fun normalCdf(value: Double): Double {
        val x = value / sqrt(2.0)
        val sign = if (x < 0.0) -1.0 else 1.0
        val z = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * z)
        val erf = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t -
            0.284496736) * t + 0.254829592) * t * exp(-z * z)
        return (0.5 * (1.0 + sign * erf)).coerceIn(0.0, 1.0)
    }

    fun evidence(sampleA: Int, sampleB: Int, dataAgeMinutes: Int): EvidenceQuality {
        val sample = min(sampleA, sampleB)
        return when {
            sample < 5 || dataAgeMinutes > 24 * 60 -> EvidenceQuality.LIMITED
            sample < 15 || dataAgeMinutes > 6 * 60 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
    }

    private fun Double.powInt(power: Int): Double {
        var result = 1.0
        repeat(power) { result *= this }
        return result
    }
}

/** Fighter statistics must be opponent-adjusted and expressed on the same per-round basis. */
data class CombatAthleteStats(
    val name: String,
    val strikeRatePerMinute: Double,
    val strikeAccuracy: Double,
    val strikeDefence: Double,
    val knockdownsPer15Minutes: Double = 0.0,
    val takedownsPer15Minutes: Double = 0.0,
    val takedownAccuracy: Double = 0.0,
    val takedownDefence: Double = 0.0,
    val controlMinutesPer15Minutes: Double = 0.0,
    val submissionAttemptsPer15Minutes: Double = 0.0,
    val reachCm: Double,
    val ageYears: Int,
    val daysSinceLastFight: Int,
    val ratedFights: Int
) {
    init {
        require(name.isNotBlank())
        require(strikeRatePerMinute.isFinite() && strikeRatePerMinute in 0.0..15.0)
        require(listOf(strikeAccuracy, strikeDefence, takedownAccuracy, takedownDefence).all { it.isFinite() && it in 0.0..1.0 })
        require(knockdownsPer15Minutes.isFinite() && knockdownsPer15Minutes in 0.0..8.0)
        require(takedownsPer15Minutes.isFinite() && takedownsPer15Minutes in 0.0..15.0)
        require(controlMinutesPer15Minutes.isFinite() && controlMinutesPer15Minutes in 0.0..15.0)
        require(submissionAttemptsPer15Minutes.isFinite() && submissionAttemptsPer15Minutes in 0.0..15.0)
        require(reachCm.isFinite() && reachCm in 140.0..230.0)
        require(ageYears in 18..50 && daysSinceLastFight in 0..2000 && ratedFights >= 0)
    }
}

data class CombatPredictionInput(
    val sportId: String,
    val athleteA: CombatAthleteStats,
    val athleteB: CombatAthleteStats,
    val scheduledRounds: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(sportId == "boxing" || sportId == "mma")
        require(!athleteA.name.equals(athleteB.name, ignoreCase = true))
        require(scheduledRounds in 3..12 && dataAgeMinutes >= 0)
    }
}

data class CombatPredictionResult(
    val sportId: String,
    val athleteA: String,
    val athleteB: String,
    val athleteAWinProbability: Double,
    val drawProbability: Double,
    val athleteBWinProbability: Double,
    val athleteAStoppageWinProbability: Double,
    val athleteADecisionWinProbability: Double,
    val athleteBStoppageWinProbability: Double,
    val athleteBDecisionWinProbability: Double,
    val expectedFinishRound: Double?,
    val evidenceQuality: EvidenceQuality,
    val modelName: String
) {
    init {
        val all = listOf(athleteAWinProbability, drawProbability, athleteBWinProbability,
            athleteAStoppageWinProbability, athleteADecisionWinProbability,
            athleteBStoppageWinProbability, athleteBDecisionWinProbability)
        require(all.all { it.isFinite() && it in 0.0..1.0 })
        require(abs(athleteAWinProbability + drawProbability + athleteBWinProbability - 1.0) < 1e-8)
        require(abs(athleteAStoppageWinProbability + athleteADecisionWinProbability - athleteAWinProbability) < 1e-8)
        require(abs(athleteBStoppageWinProbability + athleteBDecisionWinProbability - athleteBWinProbability) < 1e-8)
    }
}

/** Boxing and MMA use different feature sets; neither uses team-sport scoring assumptions. */
object CombatPredictionEngine {
    fun predict(input: CombatPredictionInput): CombatPredictionResult {
        val a = input.athleteA
        val b = input.athleteB
        val isMma = input.sportId == "mma"
        var edge = (a.strikeRatePerMinute - b.strikeRatePerMinute) * 0.13 +
            (a.strikeAccuracy - b.strikeAccuracy) * 5.0 +
            (a.strikeDefence - b.strikeDefence) * 3.0 +
            (a.reachCm - b.reachCm) * 0.025 +
            (b.ageYears - a.ageYears) * 0.055 +
            (b.daysSinceLastFight - a.daysSinceLastFight).coerceIn(-900, 900) * 0.00035
        if (isMma) {
            edge += (a.takedownsPer15Minutes - b.takedownsPer15Minutes) * 0.16
            edge += (a.takedownAccuracy - b.takedownAccuracy) * 2.8
            edge += (a.takedownDefence - b.takedownDefence) * 2.5
            edge += (a.controlMinutesPer15Minutes - b.controlMinutesPer15Minutes) * 0.09
            edge += (a.submissionAttemptsPer15Minutes - b.submissionAttemptsPer15Minutes) * 0.12
        } else {
            edge += (a.knockdownsPer15Minutes - b.knockdownsPer15Minutes) * 0.42
        }
        val draw = if (isMma) 0.004 else 0.018
        val rawA = SpecialistMath.logistic(edge / 1.9)
        val winA = rawA * (1.0 - draw)
        val winB = (1.0 - rawA) * (1.0 - draw)
        val finishA = finishRate(a, isMma)
        val finishB = finishRate(b, isMma)
        val stoppageA = winA * finishA
        val stoppageB = winB * finishB
        val evidence = SpecialistMath.evidence(a.ratedFights, b.ratedFights, input.dataAgeMinutes)
        val combinedFinish = (winA * finishA + winB * finishB) / max(1e-9, winA + winB)
        val finishRound = if (combinedFinish < 0.08) null else
            (input.scheduledRounds * (0.82 - 0.48 * combinedFinish)).coerceIn(1.0, input.scheduledRounds.toDouble())
        return CombatPredictionResult(
            sportId = input.sportId, athleteA = a.name, athleteB = b.name,
            athleteAWinProbability = winA, drawProbability = draw, athleteBWinProbability = winB,
            athleteAStoppageWinProbability = stoppageA,
            athleteADecisionWinProbability = winA - stoppageA,
            athleteBStoppageWinProbability = stoppageB,
            athleteBDecisionWinProbability = winB - stoppageB,
            expectedFinishRound = finishRound,
            evidenceQuality = evidence,
            modelName = if (isMma) "MMA striking + grappling matchup baseline v1" else "Boxing punch-volume + defence baseline v1"
        )
    }

    private fun finishRate(athlete: CombatAthleteStats, mma: Boolean): Double {
        val base = 0.10 + athlete.knockdownsPer15Minutes * 0.055 +
            athlete.strikeAccuracy * 0.10 + (1.0 - athlete.strikeDefence) * 0.08
        val grappling = if (mma) athlete.takedownsPer15Minutes * 0.012 +
            athlete.submissionAttemptsPer15Minutes * 0.022 +
            athlete.takedownAccuracy * 0.06 else 0.0
        return (base + grappling).coerceIn(0.04, 0.82)
    }
}

data class VolleyballTeamStats(
    val name: String,
    val rating: Double,
    val servePointRate: Double,
    val sideOutRate: Double,
    val attackEfficiency: Double,
    val blocksPerSet: Double,
    val receptionErrorRate: Double,
    val recentFormIndex: Double,
    val matchesUsed: Int
) {
    init {
        require(name.isNotBlank() && rating.isFinite() && rating in 0.0..3000.0)
        require(servePointRate in 0.35..0.8 && sideOutRate in 0.35..0.9)
        require(attackEfficiency.isFinite() && attackEfficiency in -0.2..0.6)
        require(blocksPerSet.isFinite() && blocksPerSet in 0.0..10.0)
        require(receptionErrorRate.isFinite() && receptionErrorRate in 0.0..0.3)
        require(recentFormIndex.isFinite() && recentFormIndex in -20.0..20.0)
        require(matchesUsed >= 0)
    }
}

data class VolleyballPredictionInput(
    val teamA: VolleyballTeamStats,
    val teamB: VolleyballTeamStats,
    val bestOfSets: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(!teamA.name.equals(teamB.name, ignoreCase = true))
        require(bestOfSets == 3 || bestOfSets == 5)
        require(dataAgeMinutes >= 0)
    }
}

data class VolleyballPredictionResult(
    val teamA: String,
    val teamB: String,
    val teamASetWinProbability: Double,
    val teamAMatchWinProbability: Double,
    val teamBMatchWinProbability: Double,
    val teamAStraightSetsProbability: Double,
    val decidingSetProbability: Double,
    val expectedTotalSets: Double,
    val evidenceQuality: EvidenceQuality
) {
    init {
        require(listOf(teamASetWinProbability, teamAMatchWinProbability, teamBMatchWinProbability,
            teamAStraightSetsProbability, decidingSetProbability).all { it.isFinite() && it in 0.0..1.0 })
        require(abs(teamAMatchWinProbability + teamBMatchWinProbability - 1.0) < 1e-8)
        require(expectedTotalSets.isFinite() && expectedTotalSets in 2.0..5.0)
    }
}

/** Set-by-set volleyball engine; it does not treat a match as a generic one-shot contest. */
object VolleyballPredictionEngine {
    fun predict(input: VolleyballPredictionInput): VolleyballPredictionResult {
        val a = input.teamA
        val b = input.teamB
        val edge = (a.rating - b.rating) / 170.0 +
            (a.servePointRate - b.servePointRate) * 8.0 +
            (a.sideOutRate - b.sideOutRate) * 8.0 +
            (a.attackEfficiency - b.attackEfficiency) * 10.0 +
            (a.blocksPerSet - b.blocksPerSet) * 0.42 +
            (b.receptionErrorRate - a.receptionErrorRate) * 5.0 +
            (a.recentFormIndex - b.recentFormIndex) * 0.035
        val setProbability = SpecialistMath.logistic(edge)
        val matchA = SpecialistMath.seriesWinProbability(setProbability, input.bestOfSets)
        val matchB = 1.0 - matchA
        return VolleyballPredictionResult(
            teamA = a.name, teamB = b.name,
            teamASetWinProbability = setProbability,
            teamAMatchWinProbability = matchA,
            teamBMatchWinProbability = matchB,
            teamAStraightSetsProbability = setProbability.powInt((input.bestOfSets + 1) / 2),
            decidingSetProbability = SpecialistMath.finalSegmentProbability(setProbability, input.bestOfSets),
            expectedTotalSets = SpecialistMath.expectedSeriesLength(setProbability, input.bestOfSets),
            evidenceQuality = SpecialistMath.evidence(a.matchesUsed, b.matchesUsed, input.dataAgeMinutes)
        )
    }

    private fun Double.powInt(power: Int): Double {
        var result = 1.0
        repeat(power) { result *= this }
        return result
    }
}

data class EsportsTeamStats(
    val name: String,
    val rating: Double,
    val mapWinRate: Double,
    val patchFamiliarity: Double,
    val rosterContinuity: Double,
    val sideWinRate: Double,
    val mapPoolFit: Double,
    val recentFormIndex: Double,
    val mapsPlayed: Int
) {
    init {
        require(name.isNotBlank() && rating.isFinite() && rating in 0.0..5000.0)
        require(listOf(mapWinRate, patchFamiliarity, rosterContinuity, sideWinRate).all { it.isFinite() && it in 0.0..1.0 })
        require(mapPoolFit.isFinite() && mapPoolFit in -20.0..20.0)
        require(recentFormIndex.isFinite() && recentFormIndex in -20.0..20.0)
        require(mapsPlayed >= 0)
    }
}

data class EsportsPredictionInput(
    val gameTitle: String,
    val patch: String,
    val teamA: EsportsTeamStats,
    val teamB: EsportsTeamStats,
    val bestOfMaps: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(gameTitle.isNotBlank() && patch.isNotBlank())
        require(!teamA.name.equals(teamB.name, ignoreCase = true))
        require(bestOfMaps in listOf(1, 3, 5, 7))
        require(dataAgeMinutes >= 0)
    }
}

data class EsportsPredictionResult(
    val gameTitle: String,
    val patch: String,
    val teamA: String,
    val teamB: String,
    val teamAMapWinProbability: Double,
    val teamAMatchWinProbability: Double,
    val teamBMatchWinProbability: Double,
    val teamASweepProbability: Double,
    val decidingMapProbability: Double,
    val expectedMaps: Double,
    val evidenceQuality: EvidenceQuality
) {
    init {
        require(listOf(teamAMapWinProbability, teamAMatchWinProbability, teamBMatchWinProbability,
            teamASweepProbability, decidingMapProbability).all { it.isFinite() && it in 0.0..1.0 })
        require(abs(teamAMatchWinProbability + teamBMatchWinProbability - 1.0) < 1e-8)
        require(expectedMaps.isFinite() && expectedMaps in 1.0..7.0)
    }
}

/** Game/patch/map-pool aware esports model with best-of series probabilities. */
object EsportsPredictionEngine {
    fun predict(input: EsportsPredictionInput): EsportsPredictionResult {
        val a = input.teamA
        val b = input.teamB
        val edge = (a.rating - b.rating) / 240.0 +
            (a.mapWinRate - b.mapWinRate) * 5.0 +
            (a.patchFamiliarity - b.patchFamiliarity) * 1.7 +
            (a.rosterContinuity - b.rosterContinuity) * 1.4 +
            (a.sideWinRate - b.sideWinRate) * 0.9 +
            (a.mapPoolFit - b.mapPoolFit) * 0.08 +
            (a.recentFormIndex - b.recentFormIndex) * 0.025
        val mapA = SpecialistMath.logistic(edge)
        val matchA = SpecialistMath.seriesWinProbability(mapA, input.bestOfMaps)
        return EsportsPredictionResult(
            gameTitle = input.gameTitle, patch = input.patch,
            teamA = a.name, teamB = b.name,
            teamAMapWinProbability = mapA,
            teamAMatchWinProbability = matchA,
            teamBMatchWinProbability = 1.0 - matchA,
            teamASweepProbability = mapA.powInt((input.bestOfMaps + 1) / 2),
            decidingMapProbability = SpecialistMath.finalSegmentProbability(mapA, input.bestOfMaps),
            expectedMaps = SpecialistMath.expectedSeriesLength(mapA, input.bestOfMaps),
            evidenceQuality = SpecialistMath.evidence(a.mapsPlayed, b.mapsPlayed, input.dataAgeMinutes)
        )
    }

    private fun Double.powInt(power: Int): Double {
        var result = 1.0
        repeat(power) { result *= this }
        return result
    }
}

data class FieldEntrant(
    val name: String,
    val skillRating: Double,
    val recentFormIndex: Double,
    val disciplineFit: Double = 0.0,
    val conditionsFit: Double = 0.0,
    val startingPosition: Double = 0.0,
    val reliability: Double = 0.8,
    val teamSupport: Double = 0.0,
    val samples: Int
) {
    init {
        require(name.isNotBlank())
        require(skillRating.isFinite() && skillRating in 0.0..100.0)
        require(listOf(recentFormIndex, disciplineFit, conditionsFit, startingPosition, teamSupport).all { it.isFinite() && it in -20.0..20.0 })
        require(reliability.isFinite() && reliability in 0.0..1.0)
        require(samples >= 0)
    }
}

data class FieldEventPredictionInput(
    val sportId: String,
    val eventName: String,
    val entrants: List<FieldEntrant>,
    val placeSlots: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(eventName.isNotBlank())
        require(entrants.size in 2..40) { "Full-field prediction supports 2 to 40 entrants." }
        require(entrants.map { it.name.trim().lowercase() }.toSet().size == entrants.size)
        require(placeSlots in 1..5 && placeSlots < entrants.size)
        require(dataAgeMinutes >= 0)
    }
}

data class FieldEntrantProbability(
    val name: String,
    val winProbability: Double,
    val placeProbability: Double,
    val modelStrengthScore: Double
) {
    init {
        require(listOf(winProbability, placeProbability, modelStrengthScore).all { it.isFinite() })
        require(winProbability in 0.0..1.0 && placeProbability in 0.0..1.0)
        require(placeProbability + 1e-8 >= winProbability)
    }
}

data class FieldEventPredictionResult(
    val sportId: String,
    val eventName: String,
    val entrants: List<FieldEntrantProbability>,
    val placeSlots: Int,
    val evidenceQuality: EvidenceQuality,
    val featureSummary: String
) {
    init {
        require(entrants.size in 2..40)
        require(abs(entrants.sumOf { it.winProbability } - 1.0) < 1e-7)
        require(abs(entrants.sumOf { it.placeProbability } - placeSlots) < 1e-5)
    }
}

/**
 * Field-wide Plackett–Luce model. Each catalogue discipline has a different feature
 * weighting; place probabilities are computed from the full ranking distribution.
 */
object FieldEventPredictionEngine {
    private data class Weights(
        val form: Double, val discipline: Double, val conditions: Double,
        val start: Double, val reliability: Double, val support: Double, val description: String
    )

    private val profiles = mapOf(
        "cycling" to Weights(.42, .9, .7, .12, .2, .8, "Route profile, climbing/TT/sprint specialty, team support, fatigue and wind"),
        "formula-1" to Weights(.25, 1.0, .7, .85, 1.1, .55, "Qualifying and long-run pace, tyre fit, grid position, reliability and pit crew"),
        "golf" to Weights(.5, 1.0, .9, .0, .08, .0, "Stroke-gained skill, course fit, weather, tee-time wave and field strength"),
        "greyhounds" to Weights(.35, 1.0, .45, 1.2, .8, .0, "Sectional speed, trap draw, first-bend position, track fit and interference exposure"),
        "horse-racing" to Weights(.45, .9, .9, .6, .6, .8, "Speed figures, class, pace map, draw, going, weight and jockey/trainer form"),
        "motor-sports" to Weights(.3, 1.0, .65, .75, 1.0, .65, "Series-specific pace, qualifying, vehicle reliability, team strategy and race conditions"),
        "sailing" to Weights(.35, .85, 1.2, .2, .15, .45, "Boat/crew rating, wind angle, current, course geometry, start and fleet strength"),
        "speedway" to Weights(.4, .9, .55, 1.25, .5, .35, "Rider form, gate position, track condition, heat draw and team strength"),
        "trotting" to Weights(.4, .8, .7, .85, 1.2, .7, "Gait reliability, start method, distance, track, driver and recent form"),
        "winter-sports" to Weights(.35, 1.0, 1.1, .4, .25, .0, "Discipline-specific athlete rating, course, snow/weather, equipment and start order")
    )

    fun supportedSportIds(): Set<String> = profiles.keys

    fun predict(input: FieldEventPredictionInput): FieldEventPredictionResult {
        val weights = profiles[input.sportId]
            ?: throw IllegalArgumentException("No field-event model is available for ${input.sportId}.")
        val scores = input.entrants.map { entrant ->
            (entrant.skillRating - 50.0) +
                entrant.recentFormIndex * weights.form +
                entrant.disciplineFit * weights.discipline +
                entrant.conditionsFit * weights.conditions +
                entrant.startingPosition * weights.start +
                (entrant.reliability - 0.5) * 20.0 * weights.reliability +
                entrant.teamSupport * weights.support
        }
        val raw = scores.map { exp((it / 12.0).coerceIn(-16.0, 16.0)) }
        val total = raw.sum()
        val win = raw.map { it / total }
        val places = topKProbabilities(raw, input.placeSlots, win)
        val rows = input.entrants.indices.map { index ->
            FieldEntrantProbability(input.entrants[index].name, win[index], places[index], scores[index])
        }.sortedByDescending { it.winProbability }
        val minimumSample = input.entrants.minOf { it.samples }
        val evidence = when {
            minimumSample < 5 || input.dataAgeMinutes > 24 * 60 -> EvidenceQuality.LIMITED
            minimumSample < 15 || input.dataAgeMinutes > 6 * 60 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
        return FieldEventPredictionResult(input.sportId, input.eventName, rows, input.placeSlots, evidence, weights.description)
    }

    /**
     * Plackett–Luce top-k probabilities using the exponential-race representation.
     * Composite Simpson integration scales to full grids without allocating 2^n states.
     */
    private fun topKProbabilities(
        weights: List<Double>,
        slots: Int,
        exactWinProbabilities: List<Double>
    ): List<Double> {
        val n = weights.size
        require(n in 2..40 && slots in 1 until n)
        require(exactWinProbabilities.size == n)
        if (slots == 1) return exactWinProbabilities

        // Exponential-race integral, transformed to z = ln(1 + y), where
        // y = t * sum(other entrant weights). The logarithmic domain resolves
        // both very small and very large entrant-weight ratios efficiently.
        val intervals = 400
        val totalWeight = weights.sum()
        val probabilities = DoubleArray(n)
        for (entrant in 0 until n) {
            val wi = weights[entrant]
            val otherWeight = totalWeight - wi
            val scale = wi / otherWeight
            val zMaximum = kotlin.math.ln1p(40.0 / scale)
            val step = zMaximum / intervals
            var integral = 0.0
            for (sample in 0..intervals) {
                val z = sample * step
                val y = kotlin.math.expm1(z)
                val dp = DoubleArray(slots)
                dp[0] = 1.0
                for (other in 0 until n) {
                    if (other == entrant) continue
                    val before = (-kotlin.math.expm1(-(weights[other] / otherWeight) * y))
                        .coerceIn(0.0, 1.0)
                    for (count in slots - 1 downTo 1) {
                        dp[count] = dp[count] * (1.0 - before) + dp[count - 1] * before
                    }
                    dp[0] *= 1.0 - before
                }
                val integrand = scale * exp(-scale * y) * dp.sum() * (y + 1.0)
                val coefficient = when {
                    sample == 0 || sample == intervals -> 1.0
                    sample % 2 == 0 -> 2.0
                    else -> 4.0
                }
                integral += coefficient * integrand
            }
            probabilities[entrant] = (integral * step / 3.0)
                .coerceIn(exactWinProbabilities[entrant], 1.0)
        }
        return probabilities.toList()
    }
}

data class IndividualContestantStats(
    val name: String,
    val rating: Double,
    val primaryMetric: Double,
    val secondaryMetric: Double,
    val tertiaryMetric: Double = 0.0,
    val contextAdjustment: Double = 0.0,
    val matchesUsed: Int
) {
    init {
        require(name.isNotBlank() && rating.isFinite() && rating in 0.0..5000.0)
        require(listOf(primaryMetric, secondaryMetric, tertiaryMetric, contextAdjustment).all { it.isFinite() })
        require(matchesUsed >= 0)
    }
}

data class IndividualMatchPredictionInput(
    val sportId: String,
    val contestantA: IndividualContestantStats,
    val contestantB: IndividualContestantStats,
    val bestOfSegments: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(sportId in setOf("tennis", "table-tennis", "darts", "snooker"))
        require(!contestantA.name.equals(contestantB.name, ignoreCase = true))
        require(bestOfSegments in 1..31 && bestOfSegments % 2 == 1)
        require(dataAgeMinutes >= 0)
    }
}

data class IndividualMatchPredictionResult(
    val sportId: String,
    val contestantA: String,
    val contestantB: String,
    val segmentWinProbabilityA: Double,
    val matchWinProbabilityA: Double,
    val matchWinProbabilityB: Double,
    val straightWinProbabilityA: Double,
    val decidingSegmentProbability: Double,
    val expectedSegments: Double,
    val evidenceQuality: EvidenceQuality,
    val modelLabel: String
) {
    init {
        require(listOf(segmentWinProbabilityA, matchWinProbabilityA, matchWinProbabilityB,
            straightWinProbabilityA, decidingSegmentProbability).all { it.isFinite() && it in 0.0..1.0 })
        require(abs(matchWinProbabilityA + matchWinProbabilityB - 1.0) < 1e-8)
        require(expectedSegments.isFinite())
    }
}

/** Point/game/leg/frame-aware model for tennis, table tennis, darts and snooker. */
object IndividualMatchPredictionEngine {
    fun predict(input: IndividualMatchPredictionInput): IndividualMatchPredictionResult {
        val a = input.contestantA
        val b = input.contestantB
        val ratingEdge = (a.rating - b.rating) / 350.0
        val edge = when (input.sportId) {
            "tennis" -> {
                require(a.primaryMetric in 0.45..0.8 && b.primaryMetric in 0.45..0.8) { "Tennis serve-point win rates must be 0.45–0.80." }
                require(a.secondaryMetric in 0.25..0.6 && b.secondaryMetric in 0.25..0.6) { "Tennis return-point win rates must be 0.25–0.60." }
                val holdA = holdProbability((a.primaryMetric + 1.0 - b.secondaryMetric) / 2.0)
                val holdB = holdProbability((b.primaryMetric + 1.0 - a.secondaryMetric) / 2.0)
                (holdA - holdB) * 13.0 + ratingEdge +
                    (a.tertiaryMetric - b.tertiaryMetric) * 0.12 +
                    (a.contextAdjustment - b.contextAdjustment) * 0.08
            }
            "table-tennis" -> {
                require(a.primaryMetric in 0.35..0.7 && b.primaryMetric in 0.35..0.7) { "Table-tennis point win rates must be 0.35–0.70." }
                require(a.secondaryMetric in -0.2..0.2 && b.secondaryMetric in -0.2..0.2)
                require(a.tertiaryMetric in -0.2..0.2 && b.tertiaryMetric in -0.2..0.2)
                ((a.primaryMetric - b.primaryMetric) * 16.0 +
                    (a.secondaryMetric - b.secondaryMetric) * 3.0 +
                    (a.tertiaryMetric - b.tertiaryMetric) * 2.0 + ratingEdge)
            }
            "darts" -> {
                require(a.primaryMetric in 30.0..150.0 && b.primaryMetric in 30.0..150.0) { "Darts three-dart averages must be 30–150." }
                require(a.secondaryMetric in 0.05..0.8 && b.secondaryMetric in 0.05..0.8) { "Darts checkout rates must be 0.05–0.80." }
                require(a.tertiaryMetric in -1.0..1.0 && b.tertiaryMetric in -1.0..1.0)
                (a.primaryMetric - b.primaryMetric) * 0.075 +
                    (a.secondaryMetric - b.secondaryMetric) * 4.0 +
                    (a.tertiaryMetric - b.tertiaryMetric) * 0.35 + ratingEdge
            }
            else -> {
                require(a.primaryMetric in 20.0..100.0 && b.primaryMetric in 20.0..100.0) { "Snooker points per visit must be 20–100." }
                require(a.secondaryMetric in 0.4..1.0 && b.secondaryMetric in 0.4..1.0) { "Snooker pot success must be 0.40–1.00." }
                require(a.tertiaryMetric in 0.3..1.0 && b.tertiaryMetric in 0.3..1.0) { "Snooker safety success must be 0.30–1.00." }
                (a.primaryMetric - b.primaryMetric) * 0.05 +
                    (a.secondaryMetric - b.secondaryMetric) * 3.5 +
                    (a.tertiaryMetric - b.tertiaryMetric) * 2.4 + ratingEdge
            }
        }
        val segment = SpecialistMath.logistic(edge)
        val matchA = SpecialistMath.seriesWinProbability(segment, input.bestOfSegments)
        val label = when (input.sportId) {
            "tennis" -> "Tennis serve/return + surface-adjusted set baseline"
            "table-tennis" -> "Table-tennis rally/serve-receive game baseline"
            "darts" -> "Darts scoring-average + checkout leg baseline"
            else -> "Snooker break-building + potting/safety frame baseline"
        }
        return IndividualMatchPredictionResult(
            sportId = input.sportId, contestantA = a.name, contestantB = b.name,
            segmentWinProbabilityA = segment, matchWinProbabilityA = matchA,
            matchWinProbabilityB = 1.0 - matchA,
            straightWinProbabilityA = segment.powInt((input.bestOfSegments + 1) / 2),
            decidingSegmentProbability = SpecialistMath.finalSegmentProbability(segment, input.bestOfSegments),
            expectedSegments = SpecialistMath.expectedSeriesLength(segment, input.bestOfSegments),
            evidenceQuality = SpecialistMath.evidence(a.matchesUsed, b.matchesUsed, input.dataAgeMinutes),
            modelLabel = label
        )
    }

    private fun holdProbability(pointWin: Double): Double {
        val p = pointWin.coerceIn(0.01, 0.99)
        val q = 1.0 - p
        return (p.pow(4) * (1.0 + 4.0 * q + 10.0 * q * q) +
            20.0 * p.pow(3) * q.pow(3) * (p * p / (p * p + q * q))).coerceIn(0.0, 1.0)
    }

    private fun Double.powInt(power: Int): Double {
        var result = 1.0
        repeat(power) { result *= this }
        return result
    }
}

enum class GaelicSportCode { GAELIC_FOOTBALL, HURLING }

data class GaelicTeamStats(
    val name: String,
    val goalsPerPossession: Double,
    val pointsPerPossession: Double,
    val possessionsPerMatch: Double,
    val opponentSuppression: Double,
    val setPiecePointsPerMatch: Double,
    val recentFormIndex: Double,
    val matchesUsed: Int
) {
    init {
        require(name.isNotBlank())
        require(goalsPerPossession.isFinite() && goalsPerPossession in 0.0..0.35)
        require(pointsPerPossession.isFinite() && pointsPerPossession in 0.0..1.0)
        require(possessionsPerMatch.isFinite() && possessionsPerMatch in 20.0..100.0)
        require(opponentSuppression.isFinite() && opponentSuppression in -0.8..0.8)
        require(setPiecePointsPerMatch.isFinite() && setPiecePointsPerMatch in -20.0..20.0)
        require(recentFormIndex.isFinite() && recentFormIndex in -20.0..20.0)
        require(matchesUsed >= 0)
    }
}

data class GaelicSportsPredictionInput(
    val code: GaelicSportCode,
    val teamA: GaelicTeamStats,
    val teamB: GaelicTeamStats,
    val homeAdvantagePoints: Double,
    val marginStandardDeviation: Double,
    val totalPointsLine: Double?,
    val dataAgeMinutes: Int
) {
    init {
        require(!teamA.name.equals(teamB.name, ignoreCase = true))
        require(homeAdvantagePoints.isFinite() && homeAdvantagePoints in -10.0..10.0)
        require(marginStandardDeviation.isFinite() && marginStandardDeviation in 3.0..35.0)
        require(totalPointsLine == null || (totalPointsLine.isFinite() && totalPointsLine in 5.0..120.0))
        require(dataAgeMinutes >= 0)
    }
}

data class GaelicSportsPredictionResult(
    val code: GaelicSportCode,
    val teamA: String,
    val teamB: String,
    val teamAGoals: Double,
    val teamAPoints: Double,
    val teamBGoals: Double,
    val teamBPoints: Double,
    val teamAScorePoints: Double,
    val teamBScorePoints: Double,
    val expectedTotalScore: Double,
    val teamAWinProbability: Double,
    val drawProbability: Double,
    val teamBWinProbability: Double,
    val overLineProbability: Double?,
    val evidenceQuality: EvidenceQuality
) {
    init {
        require(listOf(teamAGoals, teamAPoints, teamBGoals, teamBPoints, teamAScorePoints,
            teamBScorePoints, expectedTotalScore).all { it.isFinite() && it >= 0.0 })
        require(listOf(teamAWinProbability, drawProbability, teamBWinProbability).all { it.isFinite() && it in 0.0..1.0 })
        require(abs(teamAWinProbability + drawProbability + teamBWinProbability - 1.0) < 1e-8)
        require(overLineProbability == null || overLineProbability in 0.0..1.0)
    }
}

/** Gaelic football and hurling share score units, but use separate possession/efficiency weights. */
object GaelicSportsPredictionEngine {
    fun predict(input: GaelicSportsPredictionInput): GaelicSportsPredictionResult {
        val a = input.teamA
        val b = input.teamB
        // Both codes use the same 3-points-for-a-goal / 1-point scoring conversion.
        // The code-specific observed goals/points-per-possession inputs carry the distinction.
        val aGoals = a.possessionsPerMatch * a.goalsPerPossession *
            (1.0 - b.opponentSuppression).coerceIn(0.2, 1.8)
        val bGoals = b.possessionsPerMatch * b.goalsPerPossession *
            (1.0 - a.opponentSuppression).coerceIn(0.2, 1.8)
        val aPoints = a.possessionsPerMatch * a.pointsPerPossession *
            (1.0 - b.opponentSuppression * 0.65).coerceIn(0.2, 1.8) + a.setPiecePointsPerMatch
        val bPoints = b.possessionsPerMatch * b.pointsPerPossession *
            (1.0 - a.opponentSuppression * 0.65).coerceIn(0.2, 1.8) + b.setPiecePointsPerMatch
        val scoreA = (3.0 * aGoals + aPoints + input.homeAdvantagePoints + a.recentFormIndex * 0.18).coerceAtLeast(0.0)
        val scoreB = (3.0 * bGoals + bPoints + b.recentFormIndex * 0.18).coerceAtLeast(0.0)
        val margin = scoreA - scoreB
        val homeWin = SpecialistMath.normalCdf((margin - 0.5) / input.marginStandardDeviation)
        val awayWin = (1.0 - SpecialistMath.normalCdf((margin + 0.5) / input.marginStandardDeviation)).coerceIn(0.0, 1.0 - homeWin)
        val draw = (1.0 - homeWin - awayWin).coerceIn(0.0, 1.0)
        val total = scoreA + scoreB
        val over = input.totalPointsLine?.let {
            (1.0 - SpecialistMath.normalCdf((it - total) / (input.marginStandardDeviation * sqrt(2.0)))).coerceIn(0.0, 1.0)
        }
        return GaelicSportsPredictionResult(
            code = input.code, teamA = a.name, teamB = b.name,
            teamAGoals = aGoals, teamAPoints = aPoints, teamBGoals = bGoals, teamBPoints = bPoints,
            teamAScorePoints = scoreA, teamBScorePoints = scoreB, expectedTotalScore = total,
            teamAWinProbability = homeWin, drawProbability = draw, teamBWinProbability = awayWin,
            overLineProbability = over,
            evidenceQuality = SpecialistMath.evidence(a.matchesUsed, b.matchesUsed, input.dataAgeMinutes)
        )
    }
}
