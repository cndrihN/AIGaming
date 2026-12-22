package com.cndrih.aigaming
import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test
class CricketPredictionEngineTest {
 private fun input(f:CricketFormat)=CricketPredictionInput(f,"Home","Away",5.0,4.8,4.5,4.6,when(f){CricketFormat.TEST->80.0;CricketFormat.ODI->50.0;CricketFormat.T20->20.0},.9,.88,"Home",CricketTossDecision.BAT,1.02,.05,8.0,-4.0,.2,16,15,20)
 @Test fun testHasTwoInningsAndDrawRisk(){val r=CricketPredictionEngine.predict(input(CricketFormat.TEST));assertEquals(2,r.inningsPerTeam);assertTrue(r.drawOrTieProbability>0);assertTrue(r.modelName.contains("Test"))}
 @Test fun odiAndT20UseTheirOwnFormatBounds(){val odi=CricketPredictionEngine.predict(input(CricketFormat.ODI));val t20=CricketPredictionEngine.predict(input(CricketFormat.T20));assertEquals(1,odi.inningsPerTeam);assertEquals(1,t20.inningsPerTeam);assertTrue(odi.expectedTotalRuns>t20.expectedTotalRuns);assertTrue(odi.modelName.contains("ODI"));assertTrue(t20.modelName.contains("T20"))}
 @Test fun tossAndConditionsAffectProjection(){val base=input(CricketFormat.T20).copy(tossWinner=null,tossDecision=null);val a=CricketPredictionEngine.predict(base);val b=CricketPredictionEngine.predict(base.copy(tossWinner="Home",tossDecision=CricketTossDecision.BAT));assertNotEquals(a.expectedHomeRuns,b.expectedHomeRuns,1e-8)}
 @Test fun probabilitiesNormalize(){val r=CricketPredictionEngine.predict(input(CricketFormat.ODI));assertEquals(1.0,r.homeWinProbability+r.drawOrTieProbability+r.awayWinProbability,1e-8)}
 @Test fun evidenceUsesSampleAndFreshness(){assertEquals(EvidenceQuality.LIMITED,CricketPredictionEngine.predict(input(CricketFormat.T20).copy(homeMatchesUsed=2,dataAgeMinutes=3000)).evidenceQuality)}
 @Test fun oversOutsideFormatRejected(){try{input(CricketFormat.T20).copy(expectedOversPerInnings=30.0);fail("Expected validation")}catch(_:IllegalArgumentException){}}
}
