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

/**
 * These entries are deliberately fictional preview fixtures. They are not live events,
 * live odds, or model-generated recommendations.
 */
object PreviewPredictions {
    val all = listOf(
        SportsPrediction(
            id = "preview-horse-01",
            sport = Sport.HORSE_RACING,
            eventName = "Coastal Sprint Stakes",
            competition = "Race preview • 1,200 m",
            eventTime = "Today • 2:10 PM",
            venue = "Illustrative Park",
            selection = "Runner 4 • Silver Comet",
            predictedOutcome = "Illustrative win selection",
            confidence = 87,
            confidenceLabel = "Preview confidence",
            recommendedMarket = "Win Only",
            strategy = "Check recent speed figures before considering a win market.",
            explanation = "A demonstration analysis using sample form indicators. No current race card or verified runner data is connected.",
            insights = listOf(
                "Recent form data: sample only",
                "Track and distance suitability: not verified",
                "Trainer and jockey records: provider connection required"
            ),
            risk = "High",
            alternative = "Compare place terms and field size using an authorised race data source.",
            invalidation = "Do not rely on this preview if the runner, track conditions, distance or official race card differ."
        ),
        SportsPrediction(
            id = "preview-hound-01",
            sport = Sport.HOUND_RACING,
            eventName = "Harbour Greyhound Heat",
            competition = "Race preview • Heat 3",
            eventTime = "Today • 3:25 PM",
            venue = "Harbour Trial Track",
            selection = "Trap 2 • Quick Ember",
            predictedOutcome = "Illustrative top-place selection",
            confidence = 79,
            confidenceLabel = "Preview confidence",
            recommendedMarket = "Win + Place",
            strategy = "Compare trap history, sectional times and the going before choosing a market.",
            explanation = "This sample card demonstrates greyhound-specific fields. It does not represent an active race or a verified probability.",
            insights = listOf(
                "Trap performance: sample indicator",
                "Sectional timing: no verified feed",
                "Track condition: unavailable"
            ),
            risk = "High",
            alternative = "Review place terms only after checking the event rules and field size.",
            invalidation = "Scratchings, trap changes, track conditions or missing timing data invalidate this sample."
        ),
        SportsPrediction(
            id = "preview-league-01",
            sport = Sport.RUGBY_LEAGUE,
            eventName = "Eastern League Showcase",
            competition = "Rugby League • Preview",
            eventTime = "Tomorrow • 6:00 PM",
            venue = "Community Stadium",
            selection = "Harbour Hawks",
            predictedOutcome = "Illustrative match-winner lean",
            confidence = 82,
            confidenceLabel = "Preview confidence",
            recommendedMarket = "Match Winner",
            strategy = "Check team lists, recent defensive form and home/away splits before assessing the price.",
            explanation = "A fictional matchup used to demonstrate team-sport analysis. No confirmed teams, player availability or match feed is connected.",
            insights = listOf(
                "Recent results: demonstration data",
                "Player availability: not confirmed",
                "Head-to-head record: not connected"
            ),
            risk = "Medium",
            alternative = "Compare a points handicap only when verified team and market data are available.",
            invalidation = "Late team changes, injuries, suspensions and an unverified event schedule invalidate this preview."
        ),
        SportsPrediction(
            id = "preview-union-01",
            sport = Sport.RUGBY_UNION,
            eventName = "Pacific Union Trial",
            competition = "Rugby Union • Preview",
            eventTime = "Saturday • 4:30 PM",
            venue = "Pacific Field",
            selection = "Island XV",
            predictedOutcome = "Illustrative match-winner lean",
            confidence = 76,
            confidenceLabel = "Preview confidence",
            recommendedMarket = "Match Winner",
            strategy = "Assess set-piece performance, territory, discipline and confirmed starting line-ups.",
            explanation = "This is a demonstration fixture. Real player and competition data must be connected before producing a genuine prediction.",
            insights = listOf(
                "Set-piece metrics: unavailable",
                "Discipline profile: sample only",
                "Team selection: unconfirmed"
            ),
            risk = "Medium",
            alternative = "Avoid totals and handicap markets until verified scoring and team information is available.",
            invalidation = "A changed starting XV, weather, venue or competition format can materially change the analysis."
        ),
        SportsPrediction(
            id = "preview-football-01",
            sport = Sport.FOOTBALL,
            eventName = "City Derby Friendly",
            competition = "Football • Preview",
            eventTime = "Sunday • 7:00 PM",
            venue = "Central Arena",
            selection = "City United",
            predictedOutcome = "Illustrative match-winner lean",
            confidence = 85,
            confidenceLabel = "Preview confidence",
            recommendedMarket = "Match Winner",
            strategy = "Check confirmed line-ups, recent xG, home/away form and the available price.",
            explanation = "A fictional football matchup for the interface preview. No current competition fixtures or verified statistics are connected.",
            insights = listOf(
                "Expected goals: no verified data",
                "Recent form: illustrative only",
                "Player availability: not confirmed"
            ),
            risk = "Medium",
            alternative = "Consider goals markets only when team and scoring data are verified.",
            invalidation = "Line-up changes, missing xG data, weather and late odds movement can invalidate the sample."
        )
    )
}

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
