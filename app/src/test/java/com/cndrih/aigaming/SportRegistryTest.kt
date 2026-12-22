package com.cndrih.aigaming

import com.cndrih.aigaming.domain.ModelAvailability
import com.cndrih.aigaming.domain.SportCategoryType
import com.cndrih.aigaming.domain.SportModelFamily
import com.cndrih.aigaming.domain.SportRegistry
import org.junit.Assert.*
import org.junit.Test

class SportRegistryTest {
    @Test fun catalogueContainsAllCategoriesInSuppliedOrder() {
        assertEquals(36, SportRegistry.all.size)
        assertEquals(listOf(
            "American Football", "Australian Rules", "Bandy", "Baseball", "Basketball",
            "Boxing", "Cricket", "Cycling", "Darts", "Esports", "Floorball", "Football",
            "Formula 1", "Futsal", "Gaelic Sports", "Golf", "Greyhounds", "Handball",
            "Hockey", "Horse Racing", "Ice Hockey", "Lacrosse", "MMA", "Motor Sports",
            "Rugby Union", "Sailing", "Snooker", "Speedway", "Table Tennis", "Tennis",
            "Trotting", "UEFA Champions League", "Virtual Sports", "Volleyball",
            "Water Polo", "Winter Sports"
        ), SportRegistry.all.map { it.displayName })
    }

    @Test fun idsAreUniqueAndProviderCodesPresent() {
        assertEquals(SportRegistry.all.size, SportRegistry.all.map { it.id }.toSet().size)
        assertTrue(SportRegistry.all.all { it.providerSportCode.isNotBlank() })
    }

    @Test fun uefaIsACompetitionUnderFootball() {
        val uefa = SportRegistry.requireById("uefa-champions-league")
        assertEquals(SportCategoryType.COMPETITION, uefa.categoryType)
        assertEquals("football", uefa.providerSportCode)
        assertEquals(SportModelFamily.TEAM_SCORE, uefa.modelFamily)
    }

    @Test fun baselineReadinessIsExplicit() {
        assertEquals(listOf("football"), SportRegistry.all.filter {
            it.availability == ModelAvailability.FOOTBALL_BASELINE
        }.map { it.id })
        assertEquals(listOf("darts", "snooker", "table-tennis", "tennis"),
            SportRegistry.all.filter {
                it.availability == ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE
            }.map { it.id })
        assertEquals(ModelAvailability.AMERICAN_FOOTBALL_BASELINE, SportRegistry.requireById("american-football").availability)
        assertEquals(ModelAvailability.BASEBALL_BASELINE, SportRegistry.requireById("baseball").availability)
        assertEquals(ModelAvailability.BASKETBALL_BASELINE,
            SportRegistry.requireById("basketball").availability)
        assertEquals(ModelAvailability.RUGBY_UNION_BASELINE,
            SportRegistry.requireById("rugby-union").availability)
        assertEquals(ModelAvailability.AUSTRALIAN_RULES_BASELINE, SportRegistry.requireById("australian-rules").availability)
        assertEquals(ModelAvailability.CRICKET_FORMAT_BASELINES, SportRegistry.requireById("cricket").availability)
        assertEquals(ModelAvailability.HOCKEY_BASELINE, SportRegistry.requireById("hockey").availability)
        listOf("bandy", "floorball", "futsal", "handball", "ice-hockey", "lacrosse", "water-polo").forEach { id -> assertEquals(ModelAvailability.TEAM_SPORT_RATE_BASELINE, SportRegistry.requireById(id).availability) }
        assertTrue(SportRegistry.all.filter {
            it.id !in setOf("football", "american-football", "australian-rules", "baseball", "basketball", "rugby-union", "cricket", "hockey", "bandy", "floorball", "futsal", "handball", "ice-hockey", "lacrosse", "water-polo", "darts", "snooker", "table-tennis", "tennis")
        }.all { it.availability == ModelAvailability.MODEL_PIPELINE_PENDING })
    }

    @Test fun unknownCategoryIsRejected() {
        try {
            SportRegistry.requireById("not-a-sport")
            fail("Unknown category must not silently fall back.")
        } catch (_: IllegalArgumentException) { }
    }
}
