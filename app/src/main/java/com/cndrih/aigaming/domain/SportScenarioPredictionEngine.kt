package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.max

enum class ScenarioOutcomeType { TEAM_MATCH, PLAYER_HEAD_TO_HEAD, FIGHT, RACE_HEAD_TO_HEAD, TOURNAMENT_HEAD_TO_HEAD, ESPORTS_MATCH, ENVIRONMENTAL_MATCH }

data class SportScenarioInput(
    val sportId: String, val participantA: String, val participantB: String,
    val strengthA: Double, val strengthB: Double,
    val recentFormA: Double = 0.0, val recentFormB: Double = 0.0,
    val matchupA: Double = 0.0, val matchupB: Double = 0.0,
    val conditionsA: Double = 0.0, val conditionsB: Double = 0.0,
    val homeAdvantage: Double = 0.0, val matchesA: Int = 0, val matchesB: Int = 0,
    val dataAgeMinutes: Long = 0L, val ratingUncertainty: Double = 100.0
) {
    init {
        require(participantA.isNotBlank() && participantB.isNotBlank() && participantA != participantB)
        require(listOf(strengthA, strengthB).all { it.isFinite() && it in 0.0..3000.0 })
        require(listOf(recentFormA, recentFormB, matchupA, matchupB, conditionsA, conditionsB).all { it.isFinite() && it in -20.0..20.0 })
        require(homeAdvantage.isFinite() && homeAdvantage in 0.0..20.0)
        require(matchesA in 0..10000 && matchesB in 0..10000)
        require(dataAgeMinutes in 0..10_000_000L)
        require(ratingUncertainty.isFinite() && ratingUncertainty in 20.0..500.0)
    }
}

data class SportScenarioProfile(
    val sportId: String, val outcomeType: ScenarioOutcomeType, val featureSummary: String,
    val formWeight: Double, val matchupWeight: Double, val conditionsWeight: Double,
    val homeWeight: Double, val drawRate: Double, val uncertaintyFloor: Double
)

data class SportScenarioResult(
    val sportId: String, val participantA: String, val participantB: String,
    val probabilityA: Double, val drawProbability: Double, val probabilityB: Double,
    val evidenceLabel: String, val evidenceScore: Double, val modelLabel: String, val featureSummary: String
) {
    init {
        require(listOf(probabilityA, drawProbability, probabilityB).all { it.isFinite() && it in 0.0..1.0 })
        require(kotlin.math.abs(probabilityA + drawProbability + probabilityB - 1.0) < 1e-8)
    }
}

/** Transparent pairwise baseline for categories without a dedicated validated engine. */
object SportScenarioPredictionEngine {
    private val profiles = buildMap {
        fun add(id: String, type: ScenarioOutcomeType, summary: String, form: Double, matchup: Double, conditions: Double, home: Double, draw: Double, floor: Double = 100.0) {
            put(id, SportScenarioProfile(id, type, summary, form, matchup, conditions, home, draw, floor))
        }
        add("american-football", ScenarioOutcomeType.TEAM_MATCH, "QB/drive efficiency, EPA, turnovers, trenches, pace and weather", .75, .85, .8, .35, .035)
        add("australian-rules", ScenarioOutcomeType.TEAM_MATCH, "Clearances, territory, inside-50 entries and scoring conversion", .8, .8, .8, .4, .025)
        add("bandy", ScenarioOutcomeType.TEAM_MATCH, "Goal rates, goalie strength, venue and special teams", .8, .7, .75, .4, .045)
        add("baseball", ScenarioOutcomeType.TEAM_MATCH, "Starting pitcher, bullpen, batting order, park and run environment", .7, .9, .85, .15, .025)
        add("basketball", ScenarioOutcomeType.TEAM_MATCH, "Possessions, offensive/defensive efficiency, pace and player minutes", .8, .9, .65, .4, .005)
        add("boxing", ScenarioOutcomeType.FIGHT, "Opponent-adjusted striking, defence, reach, age, wrestling and finish rates", .65, 1.0, .45, 0.0, .005, 85.0)
        add("cricket", ScenarioOutcomeType.TEAM_MATCH, "Format-specific batting, bowling, wickets, toss, pitch and weather", .75, .9, .85, .15, .08)
        add("cycling", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Rider ability, stage profile, team support, fatigue and wind", .8, .9, 1.0, 0.0, 0.0, 90.0)
        add("darts", ScenarioOutcomeType.PLAYER_HEAD_TO_HEAD, "Scoring average, first-nine pace, checkout and format", .7, .9, .35, 0.0, 0.0, 90.0)
        add("esports", ScenarioOutcomeType.ESPORTS_MATCH, "Game title, patch, map pool, roster, side and series format", .85, .95, .7, 0.0, 0.0, 90.0)
        add("floorball", ScenarioOutcomeType.TEAM_MATCH, "Shot quality, goalkeeper, transition defence and special teams", .8, .8, .75, .35, .04)
        add("football", ScenarioOutcomeType.TEAM_MATCH, "xG strength, pressing, set pieces, goalkeeper and confirmed lineup", .8, .9, .7, .45, .24)
        add("formula-1", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Qualifying, long-run pace, tyres, pit strategy and reliability", .65, 1.0, 1.0, 0.0, 0.0, 90.0)
        add("futsal", ScenarioOutcomeType.TEAM_MATCH, "Possession value, shot quality, rotations, fouls and goalkeeper", .8, .85, .75, .35, .035)
        add("gaelic-sports", ScenarioOutcomeType.TEAM_MATCH, "Code-aware scoring, possession, territory, turnovers and conditions", .8, .8, .9, .4, .025)
        add("golf", ScenarioOutcomeType.TOURNAMENT_HEAD_TO_HEAD, "Strokes-gained skills, course fit, field strength and weather", .65, .9, 1.0, 0.0, 0.0, 95.0)
        add("greyhounds", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Trap, split times, track-distance form, grade and interference", .65, 1.0, .9, 0.0, 0.0, 100.0)
        add("handball", ScenarioOutcomeType.TEAM_MATCH, "Attack/defence efficiency, goalkeeper, pace and suspensions", .8, .8, .7, .35, .035)
        add("hockey", ScenarioOutcomeType.TEAM_MATCH, "Circle entries, penalty corners, shot conversion and goalkeeper", .8, .8, .75, .35, .16)
        add("horse-racing", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Speed figures, class, pace, draw, going, distance and connections", .65, 1.0, 1.0, 0.0, 0.0, 100.0)
        add("ice-hockey", ScenarioOutcomeType.TEAM_MATCH, "Expected goals, shot quality, goalie, special teams and rest", .8, .85, .8, .35, .12)
        add("lacrosse", ScenarioOutcomeType.TEAM_MATCH, "Possession efficiency, faceoffs, shot quality and goalie", .8, .85, .7, .35, .025)
        add("mma", ScenarioOutcomeType.FIGHT, "Striking, wrestling, grappling, cardio, reach and opponent quality", .65, 1.0, .45, 0.0, .005, 85.0)
        add("motor-sports", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Series-specific pace, qualifying, reliability and race strategy", .7, 1.0, 1.0, 0.0, 0.0, 95.0)
        add("rugby-union", ScenarioOutcomeType.TEAM_MATCH, "Set-piece, gain-line, territory, kicking and discipline", .8, .85, .8, .4, .045)
        add("sailing", ScenarioOutcomeType.ENVIRONMENTAL_MATCH, "Boat/crew rating, wind angle, current, course and fleet", .65, .9, 1.0, 0.0, 0.0, 100.0)
        add("snooker", ScenarioOutcomeType.PLAYER_HEAD_TO_HEAD, "Frame strength, break-building, potting and safety exchanges", .7, .9, .4, 0.0, 0.0, 90.0)
        add("speedway", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Rider form, gate position, track and heat draw", .7, .95, .9, 0.0, 0.0, 95.0)
        add("table-tennis", ScenarioOutcomeType.PLAYER_HEAD_TO_HEAD, "Point-level rating, serve/receive, format and matchup", .75, .9, .4, 0.0, 0.0, 85.0)
        add("tennis", ScenarioOutcomeType.PLAYER_HEAD_TO_HEAD, "Surface-adjusted strength, hold/break, serve/return and fatigue", .75, .95, .55, 0.0, 0.0, 90.0)
        add("trotting", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Gait reliability, start method, distance, track and driver", .65, 1.0, .95, 0.0, 0.0, 100.0)
        add("virtual-sports", ScenarioOutcomeType.ESPORTS_MATCH, "Verified simulation rules/version and independently audited outcome history", 0.0, 0.0, 0.0, 0.0, 0.0, 150.0)
        add("volleyball", ScenarioOutcomeType.TEAM_MATCH, "Side-out, serve/receive, block, attack efficiency and rotations", .8, .9, .55, .3, 0.0)
        add("water-polo", ScenarioOutcomeType.TEAM_MATCH, "Man-up conversion, exclusions, shot conversion and goalkeeper", .8, .85, .65, .35, .04)
        add("winter-sports", ScenarioOutcomeType.RACE_HEAD_TO_HEAD, "Discipline-specific athlete rating, course, weather and start order", .65, .95, 1.0, 0.0, 0.0, 100.0)
    }

    fun supportedSportIds(): Set<String> = profiles.keys + "uefa-champions-league"
    fun profile(sportId: String): SportScenarioProfile {
        val canonical = if (sportId == "uefa-champions-league") "football" else sportId
        return profiles[canonical] ?: throw IllegalArgumentException("No scenario profile for $sportId")
    }

    fun predict(input: SportScenarioInput): SportScenarioResult {
        val sport = SportRegistry.requireById(input.sportId)
        require(sport.categoryType == SportCategoryType.SPORT || input.sportId == "uefa-champions-league") { "Select a sport category." }
        val p = profile(input.sportId)
        require(input.sportId != "virtual-sports") {
            "Virtual Sports predictions are disabled until audited provider rules, simulation versions and sufficient verified results are available. Recent streaks are not predictive evidence."
        }
        val sampleFactor = (minOf(input.matchesA, input.matchesB).toDouble() / 30.0).coerceIn(0.0, 1.0)
        val freshnessFactor = (1.0 - input.dataAgeMinutes.toDouble() / (7.0 * 24.0 * 60.0)).coerceIn(0.0, 1.0)
        val uncertainty = max(p.uncertaintyFloor, input.ratingUncertainty)
        val ratingDelta = (input.strengthA - input.strengthB) / uncertainty
        val formDelta = (input.recentFormA - input.recentFormB) / 20.0 * p.formWeight
        val matchupDelta = (input.matchupA - input.matchupB) / 20.0 * p.matchupWeight
        val conditionDelta = (input.conditionsA - input.conditionsB) / 20.0 * p.conditionsWeight
        val homeDelta = input.homeAdvantage / 20.0 * p.homeWeight
        val evidenceShrink = 0.35 + 0.65 * sampleFactor * freshnessFactor
        val logit = (ratingDelta + formDelta + matchupDelta + conditionDelta + homeDelta) * evidenceShrink
        val rawA = 1.0 / (1.0 + exp(-logit.coerceIn(-12.0, 12.0)))
        val draw = p.drawRate
        val a = rawA * (1.0 - draw)
        val b = (1.0 - rawA) * (1.0 - draw)
        val evidence = (0.2 + 0.55 * sampleFactor + 0.25 * freshnessFactor).coerceIn(0.0, 1.0)
        val label = when {
            minOf(input.matchesA, input.matchesB) < 5 -> "LIMITED · small sample"
            input.dataAgeMinutes > 7 * 24 * 60 -> "LIMITED · stale data"
            evidence >= 0.8 -> "MODERATE · scenario inputs only"
            else -> "LIMITED · scenario inputs only"
        }
        return SportScenarioResult(input.sportId, input.participantA, input.participantB, a, draw, b, label, evidence,
            "Sport-aware pairwise scenario baseline · \${sport.displayName}", p.featureSummary)
    }
}
