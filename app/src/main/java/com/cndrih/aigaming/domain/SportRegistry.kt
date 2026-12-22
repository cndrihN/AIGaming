package com.cndrih.aigaming.domain

enum class SportModelFamily { TEAM_SCORE, PLAYER_RATING, FIGHTER_OUTCOME, RACING, TOURNAMENT, CRICKET, ESPORTS, ENVIRONMENTAL }
enum class SportCategoryType { SPORT, COMPETITION }
enum class ModelAvailability { FOOTBALL_BASELINE, BASKETBALL_BASELINE, BASEBALL_BASELINE, AMERICAN_FOOTBALL_BASELINE, RUGBY_UNION_BASELINE, AUSTRALIAN_RULES_BASELINE, CRICKET_FORMAT_BASELINES, HOCKEY_BASELINE, TEAM_SPORT_RATE_BASELINE, ELO_HEAD_TO_HEAD_BASELINE, COMBAT_BASELINE, VOLLEYBALL_SET_BASELINE, ESPORTS_SERIES_BASELINE, FIELD_EVENT_BASELINE, INDIVIDUAL_FORMAT_BASELINE, GAELIC_SCORE_BASELINE, MODEL_PIPELINE_PENDING }

data class SportDefinition(
    val id: String,
    val displayName: String,
    val categoryType: SportCategoryType,
    val modelFamily: SportModelFamily,
    val modelApproach: String,
    val primaryMarkets: List<String>,
    val providerSportCode: String = id,
    val availability: ModelAvailability = ModelAvailability.MODEL_PIPELINE_PENDING
)

/** Ordered catalogue of every supplied bet365 category. UEFA Champions League is a football competition. */
object SportRegistry {
    val all: List<SportDefinition> = listOf(
        sport("american-football", "American Football", SportModelFamily.TEAM_SCORE, "Drive efficiency, EPA, pace, turnovers and team strength", "Moneyline", "Spread", "Total points", availability = ModelAvailability.AMERICAN_FOOTBALL_BASELINE),
        sport("australian-rules", "Australian Rules", SportModelFamily.TEAM_SCORE, "Scoring shots, goals/behinds, territory, possession and clearances", "Match winner", "Handicap", "Total points", availability = ModelAvailability.AUSTRALIAN_RULES_BASELINE),
        sport("bandy", "Bandy", SportModelFamily.TEAM_SCORE, "Goal rates, venue effects, form and special teams", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("baseball", "Baseball", SportModelFamily.TEAM_SCORE, "Starting pitcher, bullpen, park factors, lineup and run environment", "Moneyline", "Run line", "Total runs", availability = ModelAvailability.BASEBALL_BASELINE),
        sport("basketball", "Basketball", SportModelFamily.TEAM_SCORE, "Possessions, offensive/defensive rating, pace and player availability", "Moneyline", "Spread", "Total points", availability = ModelAvailability.BASKETBALL_BASELINE),
        sport("boxing", "Boxing", SportModelFamily.FIGHTER_OUTCOME, "Opponent-adjusted punch volume, accuracy, defence, reach, age and finish rates", "Fight winner", "Method of victory", "Rounds", availability = ModelAvailability.COMBAT_BASELINE),
        sport("cricket", "Cricket", SportModelFamily.CRICKET, "Separate Test, ODI and T20 innings models with wickets, toss and conditions", "Match winner", "Top batter", "Top bowler", availability = ModelAvailability.CRICKET_FORMAT_BASELINES),
        sport("cycling", "Cycling", SportModelFamily.RACING, "Field-wide rider strength, stage type, route fit, team support, fatigue and weather", "Stage winner", "Podium", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("darts", "Darts", SportModelFamily.PLAYER_RATING, "Three-dart scoring averages, checkout rates, throw order and leg format", "Match winner", "Handicap", "180s", availability = ModelAvailability.INDIVIDUAL_FORMAT_BASELINE),
        sport("esports", "Esports", SportModelFamily.ESPORTS, "Game/patch-aware ratings, map pool, side, roster continuity and best-of series", "Match winner", "Map winner", "Map handicap", availability = ModelAvailability.ESPORTS_SERIES_BASELINE),
        sport("floorball", "Floorball", SportModelFamily.TEAM_SCORE, "Venue-adjusted scoring, shot quality, special teams and team form", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("football", "Football", SportModelFamily.TEAM_SCORE, "Competition-adjusted team strengths, expected goals and scoreline probabilities", "1X2", "Both teams to score", "Goal totals", availability = ModelAvailability.FOOTBALL_BASELINE),
        sport("formula-1", "Formula 1", SportModelFamily.RACING, "Field-wide qualifying and long-run pace, tyre fit, grid, reliability and pit strategy", "Race winner", "Podium", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("futsal", "Futsal", SportModelFamily.TEAM_SCORE, "Possession, shot quality, rotation, goalkeeper and goal rates", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("gaelic-sports", "Gaelic Sports", SportModelFamily.TEAM_SCORE, "Separate Gaelic football/hurling goals, points, possessions, suppression and set pieces", "Match winner", "Handicap", "Total points", availability = ModelAvailability.GAELIC_SCORE_BASELINE),
        sport("golf", "Golf", SportModelFamily.TOURNAMENT, "Field-wide strokes-gained skill, course fit, weather and tee-time wave", "Tournament winner", "Top 5/10/20", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("greyhounds", "Greyhounds", SportModelFamily.RACING, "Field-wide sectional speed, trap draw, first-bend position, track and interference risk", "Race winner", "Forecast", "Place", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("handball", "Handball", SportModelFamily.TEAM_SCORE, "Attack/defence efficiency, goalkeeper performance, pace and suspensions", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("hockey", "Hockey", SportModelFamily.TEAM_SCORE, "Shots, penalty corners, special teams, goalie saves and venue-adjusted scoring", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.HOCKEY_BASELINE),
        sport("horse-racing", "Horse Racing", SportModelFamily.RACING, "Field-wide speed figures, class, pace, draw, going, distance and jockey/trainer form", "Race winner", "Place", "Forecast", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("ice-hockey", "Ice Hockey", SportModelFamily.TEAM_SCORE, "Expected goals, shot quality, goalie strength, special teams and rest", "Moneyline", "Puck line", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("lacrosse", "Lacrosse", SportModelFamily.TEAM_SCORE, "Possession efficiency, faceoffs, shot quality and goalie performance", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("mma", "MMA", SportModelFamily.FIGHTER_OUTCOME, "Opponent-adjusted striking, wrestling, grappling, control and finish rates", "Fight winner", "Method of victory", "Rounds", availability = ModelAvailability.COMBAT_BASELINE),
        sport("motor-sports", "Motor Sports", SportModelFamily.RACING, "Field-wide series-specific pace, qualifying, reliability, team and race conditions", "Race winner", "Podium", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("rugby-union", "Rugby Union", SportModelFamily.TEAM_SCORE, "22-entry scoring, set-piece, territory, discipline and scoring efficiency", "Match winner", "Handicap", "Total points", availability = ModelAvailability.RUGBY_UNION_BASELINE),
        sport("sailing", "Sailing", SportModelFamily.ENVIRONMENTAL, "Field-wide boat/crew ratings, wind, current, course geometry and fleet", "Race winner", "Podium", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("snooker", "Snooker", SportModelFamily.PLAYER_RATING, "Frame-level break-building, potting, safety success and match format", "Match winner", "Frame handicap", "Total frames", availability = ModelAvailability.INDIVIDUAL_FORMAT_BASELINE),
        sport("speedway", "Speedway", SportModelFamily.RACING, "Field-wide rider form, gate position, track condition, heat draw and team strength", "Race winner", "Meeting winner", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        sport("table-tennis", "Table Tennis", SportModelFamily.PLAYER_RATING, "Rally point strength, serve/receive edge, form and best-of games format", "Match winner", "Game handicap", "Total games", availability = ModelAvailability.INDIVIDUAL_FORMAT_BASELINE),
        sport("tennis", "Tennis", SportModelFamily.PLAYER_RATING, "Serve-point and return-point strength, surface fit, fatigue and best-of sets", "Match winner", "Set handicap", "Total games", availability = ModelAvailability.INDIVIDUAL_FORMAT_BASELINE),
        sport("trotting", "Trotting", SportModelFamily.RACING, "Field-wide gait reliability, start method, form, track, distance and driver", "Race winner", "Place", "Forecast", availability = ModelAvailability.FIELD_EVENT_BASELINE),
        SportDefinition("uefa-champions-league", "UEFA Champions League", SportCategoryType.COMPETITION, SportModelFamily.TEAM_SCORE, "Football model with competition-stage, draw and squad-context features", listOf("1X2", "Qualification", "Goal totals"), "football", ModelAvailability.FOOTBALL_BASELINE),
        sport("virtual-sports", "Virtual Sports", SportModelFamily.ESPORTS, "Vendor/game-specific event rules, verified outcome history and simulation version", "Event winner", "Outcome market", "Totals"),
        sport("volleyball", "Volleyball", SportModelFamily.TEAM_SCORE, "Set-level serve/receive, side-out, attack efficiency, blocks and best-of format", "Match winner", "Set handicap", "Total sets", availability = ModelAvailability.VOLLEYBALL_SET_BASELINE),
        sport("water-polo", "Water Polo", SportModelFamily.TEAM_SCORE, "Possession, shot conversion, exclusions, goalkeeper and scoring rates", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("winter-sports", "Winter Sports", SportModelFamily.RACING, "Field-wide discipline-specific ratings, course, weather, equipment and start order", "Event winner", "Podium", "Head-to-head", availability = ModelAvailability.FIELD_EVENT_BASELINE)
    )

    private fun sport(id: String, name: String, family: SportModelFamily, approach: String, vararg markets: String, availability: ModelAvailability = ModelAvailability.MODEL_PIPELINE_PENDING) =
        SportDefinition(id, name, SportCategoryType.SPORT, family, approach, markets.toList(), id, availability)

    fun byId(id: String): SportDefinition? = all.firstOrNull { it.id == id }
    fun requireById(id: String): SportDefinition = byId(id) ?: throw IllegalArgumentException("Unsupported sport category: $id")
}
