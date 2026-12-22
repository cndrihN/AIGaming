package com.cndrih.aigaming
import com.cndrih.aigaming.data.LicensedProviderCoverage
import org.junit.Assert.*
import org.junit.Test
class LicensedProviderCoverageTest {
 private fun coverage()=LicensedProviderCoverage(true,"cricket",setOf("ipl-2026"),1000,9000,true,true)
 @Test fun acceptsOnlyFullyLicensedRequestedCoverage(){coverage().requireAllows("cricket","ipl-2026",2000,8000)}
 @Test fun rejectsWrongSport(){try{coverage().requireAllows("football","ipl-2026",2000,8000);fail("Expected rejection")}catch(_:SecurityException){}}
 @Test fun rejectsUnlicensedCompetition(){try{coverage().requireAllows("cricket","other",2000,8000);fail("Expected rejection")}catch(_:SecurityException){}}
 @Test fun rejectsIncompleteDateRange(){try{coverage().requireAllows("cricket","ipl-2026",500,8000);fail("Expected rejection")}catch(_:SecurityException){}}
 @Test fun rejectsMissingDisplayRight(){try{coverage().copy(appDisplay=false).requireAllows("cricket","ipl-2026",2000,8000);fail("Expected rejection")}catch(_:SecurityException){}}
}
