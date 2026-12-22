package com.cndrih.aigaming.domain
import kotlin.math.exp
import kotlin.math.sqrt

data class AustralianRulesPredictionInput(
 val homeTeam:String,val awayTeam:String,
 val homeScoringShotsPerEntry:Double,val homeGoalsPerScoringShot:Double,
 val awayScoringShotsPerEntry:Double,val awayGoalsPerScoringShot:Double,
 val expectedEntriesPerTeam:Double,
 val homePossessionTerritoryAdjustment:Double=0.0,val awayPossessionTerritoryAdjustment:Double=0.0,
 val homeClearanceAdjustment:Double=0.0,val awayClearanceAdjustment:Double=0.0,
 val homeRosterAdjustmentPoints:Double=0.0,val awayRosterAdjustmentPoints:Double=0.0,
 val homeAdvantagePoints:Double=5.0,val marginStandardDeviation:Double=24.0,
 val homeGamesUsed:Int,val awayGamesUsed:Int,val dataAgeMinutes:Int
){
 init{
  require(homeTeam.isNotBlank()&&awayTeam.isNotBlank())
  require(listOf(homeScoringShotsPerEntry,homeGoalsPerScoringShot,awayScoringShotsPerEntry,awayGoalsPerScoringShot,expectedEntriesPerTeam,homePossessionTerritoryAdjustment,awayPossessionTerritoryAdjustment,homeClearanceAdjustment,awayClearanceAdjustment,homeRosterAdjustmentPoints,awayRosterAdjustmentPoints,homeAdvantagePoints,marginStandardDeviation).all{it.isFinite()})
  require(homeScoringShotsPerEntry in 0.0..1.5&&awayScoringShotsPerEntry in 0.0..1.5)
  require(homeGoalsPerScoringShot in 0.0..1.0&&awayGoalsPerScoringShot in 0.0..1.0)
  require(expectedEntriesPerTeam in 20.0..100.0)
  require(listOf(homePossessionTerritoryAdjustment,awayPossessionTerritoryAdjustment,homeClearanceAdjustment,awayClearanceAdjustment,homeRosterAdjustmentPoints,awayRosterAdjustmentPoints).all{it in -30.0..30.0})
  require(homeAdvantagePoints in -15.0..15.0&&marginStandardDeviation in 10.0..55.0)
  require(homeGamesUsed>=0&&awayGamesUsed>=0&&dataAgeMinutes>=0)
 }
}
data class AustralianRulesPredictionResult(
 val expectedHomeGoals:Double,val expectedHomeBehinds:Double,val expectedAwayGoals:Double,val expectedAwayBehinds:Double,
 val expectedHomePoints:Double,val expectedAwayPoints:Double,val expectedTotalPoints:Double,val expectedPointMargin:Double,
 val homeWinProbability:Double,val drawProbability:Double,val awayWinProbability:Double,val overThresholdProbability:Double?,
 val evidenceQuality:EvidenceQuality,val modelName:String=AustralianRulesPredictionEngine.MODEL_NAME
){
 init{
  require(kotlin.math.abs(homeWinProbability+drawProbability+awayWinProbability-1.0)<1e-8)
  require(listOf(homeWinProbability,drawProbability,awayWinProbability).all{it in 0.0..1.0})
  require(overThresholdProbability==null||overThresholdProbability in 0.0..1.0)
  require(kotlin.math.abs(expectedHomePoints-(expectedHomeGoals*6+expectedHomeBehinds))<1e-8)
  require(kotlin.math.abs(expectedAwayPoints-(expectedAwayGoals*6+expectedAwayBehinds))<1e-8)
 }
}
object AustralianRulesPredictionEngine{
 const val MODEL_NAME="Australian Rules scoring-shot and territory baseline v1"
 fun predict(i:AustralianRulesPredictionInput,totalPointsLine:Double?=null):AustralianRulesPredictionResult{
  require(totalPointsLine==null||(totalPointsLine.isFinite()&&totalPointsLine in 40.0..300.0))
  fun score(shotsPerEntry:Double,goalRate:Double,territory:Double,clearance:Double,roster:Double,home:Boolean):Triple<Double,Double,Double>{
   val shots=shotsPerEntry*i.expectedEntriesPerTeam;val goals=shots*goalRate;val behinds=shots-goals
   return Triple(goals,behinds,goals*6+behinds+territory+clearance+roster+(if(home)i.homeAdvantagePoints else 0.0))
  }
  val h=score(i.homeScoringShotsPerEntry,i.homeGoalsPerScoringShot,i.homePossessionTerritoryAdjustment,i.homeClearanceAdjustment,i.homeRosterAdjustmentPoints,true)
  val a=score(i.awayScoringShotsPerEntry,i.awayGoalsPerScoringShot,i.awayPossessionTerritoryAdjustment,i.awayClearanceAdjustment,i.awayRosterAdjustmentPoints,false)
  val margin=h.third-a.third;val sd=i.marginStandardDeviation
  val draw=(cdf(0.5/sd)-cdf(-0.5/sd)).coerceIn(0.0,1.0)
  val hw=(cdf((margin-0.5)/sd)-draw/2).coerceIn(0.0,1.0-draw);val aw=1-draw-hw
  val total=h.third+a.third
  val over=totalPointsLine?.let{(1-cdf((it-total)/(sd*sqrt(2.0))).coerceIn(0.0,1.0))}
  val n=minOf(i.homeGamesUsed,i.awayGamesUsed)
  val quality=when{n<5||i.dataAgeMinutes>1440->EvidenceQuality.LIMITED;n<10||i.dataAgeMinutes>240->EvidenceQuality.MODERATE;else->EvidenceQuality.GOOD}
  return AustralianRulesPredictionResult(h.first,h.second,a.first,a.second,h.third,a.third,total,margin,hw,draw,aw,over,quality)
 }
 private fun cdf(v:Double):Double{val x=v/sqrt(2.0);val s=if(x<0)-1.0 else 1.0;val z=kotlin.math.abs(x);val t=1/(1+0.3275911*z);val e=1-(((((1.061405429*t-1.453152027)*t)+1.421413741)*t-0.284496736)*t+0.254829592)*t*exp(-z*z);return(0.5*(1+s*e)).coerceIn(0.0,1.0)}
}
