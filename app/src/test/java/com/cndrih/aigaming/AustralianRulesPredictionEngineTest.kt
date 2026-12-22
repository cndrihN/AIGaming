package com.cndrih.aigaming
import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test
class AustralianRulesPredictionEngineTest{
 private fun input()=AustralianRulesPredictionInput("Home","Away",.48,.57,.43,.52,55.0,3.0,-1.0,2.0,0.0,1.0,-2.0,5.0,24.0,18,17,30)
 @Test fun scoringShotsUseSixOneScoring(){val r=AustralianRulesPredictionEngine.predict(input());assertEquals(r.expectedHomeGoals*6+r.expectedHomeBehinds,r.expectedHomePoints-11,1e-8);assertEquals(r.expectedAwayGoals*6+r.expectedAwayBehinds,r.expectedAwayPoints+3,1e-8)}
 @Test fun probabilitiesNormalizeWithDraw(){val r=AustralianRulesPredictionEngine.predict(input());assertEquals(1.0,r.homeWinProbability+r.drawProbability+r.awayWinProbability,1e-8);assertTrue(r.drawProbability>0);assertTrue(r.homeWinProbability>r.awayWinProbability)}
 @Test fun totalLineAndEvidence(){val r=AustralianRulesPredictionEngine.predict(input(),165.5);assertNotNull(r.overThresholdProbability);assertEquals(EvidenceQuality.GOOD,r.evidenceQuality)}
 @Test fun sampleFreshnessControlsEvidence(){assertEquals(EvidenceQuality.LIMITED,AustralianRulesPredictionEngine.predict(input().copy(homeGamesUsed=3,dataAgeMinutes=2000)).evidenceQuality)}
 @Test fun invalidConversionIsRejected(){try{input().copy(homeGoalsPerScoringShot=1.2);fail("Expected validation")}catch(_:IllegalArgumentException){}}
 @Test fun strictSportRoute(){assertEquals(AustralianRulesPredictionEngine.MODEL_NAME,SportPredictionRouter.predictAustralianRules("australian-rules",input()).modelName);try{SportPredictionRouter.predictAustralianRules("football",input());fail("Expected route rejection")}catch(_:IllegalArgumentException){}}
}
