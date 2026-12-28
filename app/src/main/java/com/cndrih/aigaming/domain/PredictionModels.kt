package com.cndrih.aigaming.domain

enum class Sport(val label: String) {
    ALL("All sports"),
    HORSE_RACING("Horse Racing"),
    HOUND_RACING("Hound Racing"),
    RUGBY_LEAGUE("Rugby League"),
    RUGBY_UNION("Rugby Union"),
    FOOTBALL("Football")
}

enum class MainTab(val label: String) {
    HOME("Home"),
    STATS("Stats"),
    STRATEGIES("Strategies"),
    SETTINGS("Settings")
}

data class SportsPrediction(
    val id: String,
    val sport: Sport,
    val eventName: String,
    val competition: String,
    val eventTime: String,
    val venue: String,
    val selection: String,
    val predictedOutcome: String,
    val confidence: Int,
    val confidenceLabel: String,
    val recommendedMarket: String,
    val strategy: String,
    val explanation: String,
    val insights: List<String>,
    val risk: String,
    val alternative: String,
    val invalidation: String,
    val isAiGenerated: Boolean = false,
    val providerName: String = "",
    val modelName: String = "",
    val dataSource: String = "",
    val sourceReference: String = "",
    val webSourceReferences: List<String> = emptyList(),
    val generatedAt: Long = 0L
)

data class BettingStrategy(
    val title: String,
    val sports: Set<Sport>,
    val market: String,
    val risk: String,
    val summary: String,
    val example: String,
    val detail: List<String>
)

data class SettledPrediction(
    val id: String,
    val correct: Boolean?
)

object StrategyLibrary {
    val all = listOf(
        BettingStrategy(
            "Form Analysis", setOf(Sport.HORSE_RACING, Sport.HOUND_RACING, Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION, Sport.FOOTBALL),
            "Research method", "Informational", "Compare recent performances in context rather than relying on a single result.",
            "Review several recent events and note changes in venue, distance, opposition and conditions.",
            listOf("Use comparable events and conditions.", "Check whether the sample size is meaningful.", "Treat missing or stale data as uncertainty.")
        ),
        BettingStrategy(
            "Win Betting", setOf(Sport.HORSE_RACING, Sport.HOUND_RACING),
            "Win", "High", "A win market requires the selected runner to finish first.",
            "Review the official race card, field size, current terms and runner condition first.",
            listOf("Confirm the runner is declared.", "Compare the price with a carefully estimated probability.", "A strong favourite can still lose.")
        ),
        BettingStrategy(
            "Each-Way / Place", setOf(Sport.HORSE_RACING),
            "Each-Way / Place", "Medium to High", "Place terms depend on the event, field size and bookmaker rules.",
            "Read the number of places and fraction of the win odds before comparing value.",
            listOf("Check the exact place terms.", "Understand that each-way stakes usually contain two parts.", "Calculate the total stake and possible returns.")
        ),
        BettingStrategy(
            "Trap and Sectional Review", setOf(Sport.HOUND_RACING),
            "Win / Place", "High", "Compare trap history with sectional times and track conditions.",
            "A fast early split may matter differently across tracks and distances.",
            listOf("Use official sectional timing.", "Account for the runner's racing style.", "Avoid conclusions from a small sample.")
        ),
        BettingStrategy(
            "Handicap Betting", setOf(Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION, Sport.FOOTBALL),
            "Points / Goals Handicap", "High", "A handicap adjusts the starting margin for a team or side.",
            "Compare the handicap with a modelled expected margin built from verified data.",
            listOf("Check the exact line and settlement rules.", "Account for team selection and venue.", "Do not confuse confidence with value.")
        ),
        BettingStrategy(
            "Over / Under", setOf(Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION, Sport.FOOTBALL),
            "Total Points / Goals", "Medium to High", "A total market compares the final combined score with a stated line.",
            "Review scoring rates, pace, weather and competition-specific rules.",
            listOf("Use sport-specific scoring data.", "Check overtime and extra-time settlement rules.", "Model uncertainty around the total.")
        ),
        BettingStrategy(
            "Match Winner", setOf(Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION, Sport.FOOTBALL),
            "1X2 / Match Winner", "Medium to High", "A match-winner market selects the team or side that wins.",
            "Compare home and away strength with a price that reflects the market's margin.",
            listOf("Check confirmed team news.", "Use opponent-adjusted recent form.", "Include draw probability where the market allows it.")
        ),
        BettingStrategy(
            "Value and Odds", setOf(Sport.HORSE_RACING, Sport.HOUND_RACING, Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION, Sport.FOOTBALL),
            "Price comparison", "Informational", "A selection is not value simply because it is likely to win.",
            "Compare your estimated probability with the implied probability after accounting for market margin.",
            listOf("Convert decimal odds to implied probability.", "Account for bookmaker margin.", "Only compare like-for-like markets.")
        ),
        BettingStrategy(
            "Bankroll Management", Sport.entries.filter { it != Sport.ALL }.toSet(),
            "Risk management", "Lower risk when disciplined", "Set a fixed entertainment budget and never chase losses.",
            "Decide a maximum amount you can afford to lose before engaging.",
            listOf("Never borrow to bet.", "Use small, pre-set limits.", "Stop when the limit is reached and take a break.")
        )
    )
}
