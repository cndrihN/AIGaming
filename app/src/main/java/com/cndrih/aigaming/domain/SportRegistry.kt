package com.cndrih.aigaming.domain

enum class SportModelFamily { TEAM_SCORE, PLAYER_RATING, FIGHTER_OUTCOME, RACING, TOURNAMENT, CRICKET, ESPORTS, ENVIRONMENTAL }
enum class SportCategoryType { SPORT, COMPETITION }
enum class ModelAvailability { FOOTBALL_BASELINE, BASKETBALL_BASELINE, BASEBALL_BASELINE, AMERICAN_FOOTBALL_BASELINE, RUGBY_UNION_BASELINE, AUSTRALIAN_RULES_BASELINE, CRICKET_FORMAT_BASELINES, HOCKEY_BASELINE, TEAM_SPORT_RATE_BASELINE, ELO_HEAD_TO_HEAD_BASELINE, MODEL_PIPELINE_PENDING }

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
        sport("boxing", "Boxing", SportModelFamily.FIGHTER_OUTCOME, "Opponent-adjusted fighter ratings, reach, age, activity and style matchup", "Fight winner", "Method of victory", "Rounds"),
        sport("cricket", "Cricket", SportModelFamily.CRICKET, "Separate Test, ODI and T20 innings models with wickets, toss and conditions", "Match winner", "Top batter", "Top bowler", availability = ModelAvailability.CRICKET_FORMAT_BASELINES),
        sport("cycling", "Cycling", SportModelFamily.RACING, "Rider strength, team support, route profile, weather and stage type", "Stage winner", "Podium", "Head-to-head"),
        sport("darts", "Darts", SportModelFamily.PLAYER_RATING, "Leg/set scoring averages, checkout rates and opponent-adjusted ratings", "Match winner", "Handicap", "180s", availability = ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE),
        sport("esports", "Esports", SportModelFamily.ESPORTS, "Game-specific ratings, map pool, patch, roster and match format", "Match winner", "Map winner", "Map handicap"),
        sport("floorball", "Floorball", SportModelFamily.TEAM_SCORE, "Venue-adjusted scoring, shot quality, special teams and team form", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("football", "Football", SportModelFamily.TEAM_SCORE, "Competition-adjusted team strengths, expected goals and scoreline probabilities", "1X2", "Both teams to score", "Goal totals", availability = ModelAvailability.FOOTBALL_BASELINE),
        sport("formula-1", "Formula 1", SportModelFamily.RACING, "Qualifying pace, long-run pace, circuit fit, tyre strategy and reliability", "Race winner", "Podium", "Head-to-head"),
        sport("futsal", "Futsal", SportModelFamily.TEAM_SCORE, "Possession, shot quality, rotation, goalkeeper and goal rates", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("gaelic-sports", "Gaelic Sports", SportModelFamily.TEAM_SCORE, "Sport-code-aware scoring, possession, territory and team strength", "Match winner", "Handicap", "Total points"),
        sport("golf", "Golf", SportModelFamily.TOURNAMENT, "Stroke-gained skill, course fit, field strength and round conditions", "Tournament winner", "Top 5/10/20", "Head-to-head"),
        sport("greyhounds", "Greyhounds", SportModelFamily.RACING, "Trap, split times, track-distance form, grade and interference risk", "Race winner", "Forecast", "Place"),
        sport("handball", "Handball", SportModelFamily.TEAM_SCORE, "Attack/defence efficiency, goalkeeper performance, pace and suspensions", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("hockey", "Hockey", SportModelFamily.TEAM_SCORE, "Shots, penalty corners, special teams, goalie saves and venue-adjusted scoring", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.HOCKEY_BASELINE),
        sport("horse-racing", "Horse Racing", SportModelFamily.RACING, "Speed figures, class, pace, draw, going, distance and trainer/jockey form", "Race winner", "Place", "Forecast"),
        sport("ice-hockey", "Ice Hockey", SportModelFamily.TEAM_SCORE, "Expected goals, shot quality, goalie strength, special teams and rest", "Moneyline", "Puck line", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("lacrosse", "Lacrosse", SportModelFamily.TEAM_SCORE, "Possession efficiency, faceoffs, shot quality and goalie performance", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("mma", "MMA", SportModelFamily.FIGHTER_OUTCOME, "Opponent-adjusted striking, wrestling, grappling, age, reach and camp changes", "Fight winner", "Method of victory", "Rounds"),
        sport("motor-sports", "Motor Sports", SportModelFamily.RACING, "Qualifying, pace, circuit fit, reliability, team and race conditions", "Race winner", "Podium", "Head-to-head"),
        sport("rugby-union", "Rugby Union", SportModelFamily.TEAM_SCORE, "22-entry scoring, set-piece, territory, discipline and scoring efficiency", "Match winner", "Handicap", "Total points", availability = ModelAvailability.RUGBY_UNION_BASELINE),
        sport("sailing", "Sailing", SportModelFamily.ENVIRONMENTAL, "Crew/boat ratings, wind, current, course, fleet and race conditions", "Race winner", "Podium", "Head-to-head"),
        sport("snooker", "Snooker", SportModelFamily.PLAYER_RATING, "Frame-level scoring, break-building, safety and opponent-adjusted ratings", "Match winner", "Frame handicap", "Total frames", availability = ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE),
        sport("speedway", "Speedway", SportModelFamily.RACING, "Rider form, gate position, track condition, heat draw and team strength", "Race winner", "Meeting winner", "Head-to-head"),
        sport("table-tennis", "Table Tennis", SportModelFamily.PLAYER_RATING, "Point-level ratings, serve/receive, form, format and matchup", "Match winner", "Game handicap", "Total games", availability = ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE),
        sport("tennis", "Tennis", SportModelFamily.PLAYER_RATING, "Surface-adjusted Elo, serve/return points, fatigue and matchup", "Match winner", "Set handicap", "Total games", availability = ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE),
        sport("trotting", "Trotting", SportModelFamily.RACING, "Start method, gait reliability, form, track, distance and driver", "Race winner", "Place", "Forecast"),
        SportDefinition("uefa-champions-league", "UEFA Champions League", SportCategoryType.COMPETITION, SportModelFamily.TEAM_SCORE, "Football model with competition-stage, draw and squad-context features", listOf("1X2", "Qualification", "Goal totals"), "football"),
        sport("virtual-sports", "Virtual Sports", SportModelFamily.ESPORTS, "Vendor/game-specific event rules, verified outcome history and simulation version", "Event winner", "Outcome market", "Totals"),
        sport("volleyball", "Volleyball", SportModelFamily.TEAM_SCORE, "Side-out efficiency, serve/receive, rotation and set-level strength", "Match winner", "Set handicap", "Total sets"),
        sport("water-polo", "Water Polo", SportModelFamily.TEAM_SCORE, "Possession, shot conversion, exclusions, goalkeeper and scoring rates", "Match winner", "Handicap", "Total goals", availability = ModelAvailability.TEAM_SPORT_RATE_BASELINE),
        sport("winter-sports", "Winter Sports", SportModelFamily.RACING, "Discipline-specific athlete ratings, course, weather and start order", "Event winner", "Podium", "Head-to-head")
    )

    private fun sport(id: String, name: String, family: SportModelFamily, approach: String, vararg markets: String, availability: ModelAvailability = ModelAvailability.MODEL_PIPELINE_PENDING) =
        SportDefinition(id, name, SportCategoryType.SPORT, family, approach, markets.toList(), id, availability)

    fun byId(id: String): SportDefinition? = all.firstOrNull { it.id == id }
    fun requireById(id: String): SportDefinition = byId(id) ?: throw IllegalArgumentException("Unsupported sport category: $id")
}
