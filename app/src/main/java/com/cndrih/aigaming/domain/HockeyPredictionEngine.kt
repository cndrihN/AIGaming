package com.cndrih.aigaming.domain

import kotlin.math.exp

data class HockeyPredictionInput(
    val homeTeam: String,
    val awayTeam: String,
    val homeShotsOnTarget: Double,
    val awayShotsOnTarget: Double,
    val homeShotConversion: Double,
    val awayShotConversion: Double,
    val homeGoalieSaveRate: Double,
    val awayGoalieSaveRate: Double,
    val homePenaltyCorners: Double,
    val awayPenaltyCorners: Double,
    val homePenaltyCornerConversion: Double,
    val awayPenaltyCornerConversion: Double,
    val homePowerPlayGoalsAdjustment: Double = 0.0,
    val awayPowerPlayGoalsAdjustment: Double = 0.0,
    val homeDisciplineGoalsAdjustment: Double = 0.0,
    val awayDisciplineGoalsAdjustment: Double = 0.0,
    val homeAdvantageGoals: Double = 0.25,
    val homeMatchesUsed: Int,
    val awayMatchesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank() && homeTeam != awayTeam)
        val values = listOf(homeShotsOnTarget, awayShotsOnTarget, homeShotConversion, awayShotConversion,
            homeGoalieSaveRate, awayGoalieSaveRate, homePenaltyCorners, awayPenaltyCorners,
            homePenaltyCornerConversion, awayPenaltyCornerConversion, homePowerPlayGoalsAdjustment,
            awayPowerPlayGoalsAdjustment, homeDisciplineGoalsAdjustment, awayDisciplineGoalsAdjustment,
            homeAdvantageGoals)
        require(values.all { it.isFinite() })
        require(homeShotsOnTarget in 1.0..40.0 && awayShotsOnTarget in 1.0..40.0)
        require(homeShotConversion in 0.01..0.8 && awayShotConversion in 0.01..0.8)
        require(homeGoalieSaveRate in 0.0..1.0 && awayGoalieSaveRate in 0.0..1.0)
        require(homePenaltyCorners in 0.0..25.0 && awayPenaltyCorners in 0.0..25.0)
        require(homePenaltyCornerConversion in 0.0..0.8 && awayPenaltyCornerConversion in 0.0..0.8)
        require(listOf(homePowerPlayGoalsAdjustment, awayPowerPlayGoalsAdjustment,
            homeDisciplineGoalsAdjustment, awayDisciplineGoalsAdjustment).all { it in -5.0..5.0 })
        require(homeAdvantageGoals in -1.0..1.0)
        require(homeMatchesUsed >= 0 && awayMatchesUsed >= 0 && dataAgeMinutes >= 0)
    }
}

data class HockeyPredictionResult(
    val expectedHomeGoals: Double,
    val expectedAwayGoals: Double,
    val expectedTotalGoals: Double,
    val homeWinProbability: Double,
    val drawProbability: Double,
    val awayWinProbability: Double,
    val overThresholdProbability: Double?,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = "Field Hockey shot, goalie and special-teams baseline v1"
) {
    init { require(kotlin.math.abs(homeWinProbability + drawProbability + awayWinProbability - 1.0) < 1e-8) }
}

object HockeyPredictionEngine {
    fun predict(i: HockeyPredictionInput, totalGoalsLine: Double? = null): HockeyPredictionResult {
        require(totalGoalsLine == null || (totalGoalsLine.isFinite() && totalGoalsLine in 0.5..15.5))
        // Opposing goalkeeper save rate reduces the opponent's conversion, while the team's own
        // shot conversion is its attacking quality before keeper adjustment.
        val homeOpenPlay = i.homeShotsOnTarget * i.homeShotConversion * (1.0 - i.awayGoalieSaveRate)
        val awayOpenPlay = i.awayShotsOnTarget * i.awayShotConversion * (1.0 - i.homeGoalieSaveRate)
        val home = (homeOpenPlay + i.homePenaltyCorners * i.homePenaltyCornerConversion +
            i.homePowerPlayGoalsAdjustment + i.homeDisciplineGoalsAdjustment + i.homeAdvantageGoals).coerceAtLeast(0.05)
        val away = (awayOpenPlay + i.awayPenaltyCorners * i.awayPenaltyCornerConversion +
            i.awayPowerPlayGoalsAdjustment + i.awayDisciplineGoalsAdjustment).coerceAtLeast(0.05)
        val h = poisson(home); val a = poisson(away)
        var hw=0.0; var dr=0.0; var aw=0.0; var over=0.0
        for(x in 0..16) for(y in 0..16) {
            val p=h[x]*a[y]
            when { x>y -> hw+=p; x==y -> dr+=p; else -> aw+=p }
            if(totalGoalsLine!=null && x+y>totalGoalsLine) over+=p
        }
        val total=hw+dr+aw
        val sample=minOf(i.homeMatchesUsed,i.awayMatchesUsed)
        val evidence=when { sample<5||i.dataAgeMinutes>1440->EvidenceQuality.LIMITED; sample<10||i.dataAgeMinutes>240->EvidenceQuality.MODERATE; else->EvidenceQuality.GOOD }
        return HockeyPredictionResult(home,away,home+away,hw/total,dr/total,aw/total,
            totalGoalsLine?.let{(over/total).coerceIn(0.0,1.0)},evidence)
    }
    private fun poisson(mean:Double):DoubleArray {
        val p=DoubleArray(17);p[0]=exp(-mean)
        for(k in 1 until 16)p[k]=p[k-1]*mean/k
        p[16]=(1.0-p.take(16).sum()).coerceAtLeast(0.0)
        return p
    }
}
