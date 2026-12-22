package com.cndrih.aigaming
import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test
class HockeyPredictionEngineTest {
 private fun input()=HockeyPredictionInput("Home","Away",18.0,15.0,.24,.22,.72,.68,6.0,5.0,.12,.1,.3,-.1,.1,0.0,.25,15,14,25)
 @Test fun shotsGoaliesAndPenaltyCornersDriveExpectedGoals(){val r=HockeyPredictionEngine.predict(input(),5.5);assertTrue(r.expectedHomeGoals>r.expectedAwayGoals);assertEquals(r.expectedHomeGoals+r.expectedAwayGoals,r.expectedTotalGoals,1e-9);assertNotNull(r.overThresholdProbability)}
 @Test fun probabilitiesNormalize(){val r=HockeyPredictionEngine.predict(input());assertEquals(1.0,r.homeWinProbability+r.drawProbability+r.awayWinProbability,1e-8)}
 @Test fun poorSampleAndStaleDataLimitEvidence(){assertEquals(EvidenceQuality.LIMITED,HockeyPredictionEngine.predict(input().copy(homeMatchesUsed=2,dataAgeMinutes=2000)).evidenceQuality)}
 @Test fun invalidGoalieRateRejected(){try{input().copy(homeGoalieSaveRate=1.5);fail("Expected validation")}catch(_:IllegalArgumentException){}}
 @Test fun routeIsStrict(){assertEquals(HockeyPredictionEngine.predict(input()).modelName,SportPredictionRouter.predictHockey("hockey",input()).modelName);try{SportPredictionRouter.predictHockey("ice-hockey",input());fail("Expected route rejection")}catch(_:IllegalArgumentException){}}
}
