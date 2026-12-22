package com.cndrih.aigaming.domain

data class SportMarketGuide(
    val sportId: String,
    val description: String,
    val markets: List<String>,
    val primaryStrategy: String,
    val settlementWarning: String
)

/** Market and settlement reference for all 36 catalogue entries. */
object SportMarketCatalog {
    private val sportNotes = mapOf(
        "american-football" to "Check quarterback status, EPA per play, possessions, weather and spread/total separately. Confirm overtime settlement.",
        "australian-rules" to "Compare match result and handicap against point-margin distributions; verify venue, ruck/forward availability and scoring-shot conversion.",
        "bandy" to "Price goal totals from venue-adjusted scoring and confirmed goalkeepers; manpower and late goalie removal alter totals.",
        "baseball" to "Separate moneyline, run line and totals. Confirm starting pitchers, bullpen availability, lineup and park/weather effects.",
        "basketball" to "Use possessions and efficiency before spread or total markets; confirm rotations and minutes. Check overtime inclusion.",
        "boxing" to "Keep fight winner separate from method/round props; use opponent-adjusted punch and finish data, not win streaks alone.",
        "cricket" to "Do not mix Test, ODI and T20 rates. Check toss, confirmed XI, pitch and weather before innings or player markets.",
        "cycling" to "Stage type and rider role dominate outright pricing; compare rider head-to-head and podium markets when breakaway uncertainty is high.",
        "darts" to "Compare match, leg handicap and checkout/180 markets separately; use format-adjusted averages and checkout rates.",
        "esports" to "Lock title, patch, roster, map veto and best-of format before map or series pricing. Do not pool different games.",
        "floorball" to "Use high-danger shots, goalkeeper and special teams for goals/handicap; score state and empty-net periods matter.",
        "football" to "Compare 1X2, handicap, BTTS and goal totals from the same score distribution; confirm lineups and competition context.",
        "formula-1" to "Outright has high field variance; driver head-to-head and top-finisher markets need grid, tyre, reliability and pit-stop evidence.",
        "futsal" to "Use futsal possession, accumulated fouls, keeper and flying-goalkeeper phases; football xG is not a substitute.",
        "gaelic-sports" to "Identify Gaelic football versus hurling before any totals/handicap model; both score goals and points but tactical and rate profiles differ.",
        "golf" to "Field-wide outright has substantial variance; compare placements and head-to-heads with course, weather and tee-time-wave data.",
        "greyhounds" to "Use trap, sectional times, track/distance and verified scratches; place/forecast terms depend on field size and operator rules.",
        "handball" to "Confirm goalkeeper, suspensions and 7v6 usage; totals and handicap depend on pace and fast-break share.",
        "hockey" to "This catalogue entry means field hockey. Confirm cards, penalty corners, circle entries and goalkeeper; do not substitute ice-hockey data.",
        "horse-racing" to "Reprice after final field, scratchings, going, draw, jockey and place terms; place and each-way settlement is bookmaker-specific.",
        "ice-hockey" to "Separate regulation 3-way from moneyline including overtime/shootout; starting goalie and special teams are critical.",
        "lacrosse" to "Check faceoff share, possession efficiency, goalie and man-up conversion; league rules and overtime settlement vary.",
        "mma" to "Separate winner from method/round; model striking, wrestling, grappling, cardio and format. Medical/weight-cut uncertainty is material.",
        "motor-sports" to "Identify the actual series and vehicle rules; compare qualifying, race pace, reliability and H2H rather than generic motorsport data.",
        "rugby-union" to "Use 22-entry scoring, set piece, territory and discipline; verify competition rules for extra time and handicap settlement.",
        "sailing" to "Wind, current, course and fleet strength dominate; verify race discard and series points rules before placement markets.",
        "snooker" to "Use frame format, break-building, potting and safety; long-frame markets require opponent-adjusted data.",
        "speedway" to "Gate draw, rider form, track preparation and heat lineup matter; check meeting and heat settlement rules.",
        "table-tennis" to "Use point/serve/receive and game format; avoid mixing best-of-five and best-of-seven records.",
        "tennis" to "Surface-adjust serve/return and best-of-three/five format; check retirement, walkover and tiebreak settlement.",
        "trotting" to "Check gait reliability, start method, distance, track and driver; verify non-runner and disqualification rules.",
        "uefa-champions-league" to "Use the football model with UCL stage and squad context; qualification and 90-minute result are different markets.",
        "virtual-sports" to "Disabled until vendor rules, RNG version and audited historical outcomes are independently verified. Do not infer patterns from streaks.",
        "volleyball" to "Use serve/receive, side-out, attack and block rates with best-of-three/five set format; match and set handicap differ.",
        "water-polo" to "Use man-up conversion, exclusions, goalkeeper and possession; confirm regulation versus extra-time settlement.",
        "winter-sports" to "Identify the exact discipline and event format; course, snow/weather, start order and equipment vary across disciplines."
    )

    fun all(): List<SportMarketGuide> = SportRegistry.all.map { sport ->
        val notes = sportNotes[sport.id] ?: sport.modelApproach
        SportMarketGuide(
            sportId = sport.id,
            description = sport.modelApproach,
            markets = sport.primaryMarkets,
            primaryStrategy = notes,
            settlementWarning = when (sport.id) {
                "ice-hockey" -> "Do not equate regulation 3-way with moneyline including overtime or shootout."
                "horse-racing", "greyhounds", "trotting" -> "Place terms, dead heats, deductions and non-runner rules must come from the selected bookmaker's market rules."
                "tennis", "table-tennis", "volleyball", "esports", "darts", "snooker" -> "Handicap and totals settlement depends on the exact match/sets/games/legs/frames format."
                "virtual-sports" -> "No prediction or betting recommendation is enabled."
                else -> "Confirm the bookmaker's market rules, time period and overtime/extra-time inclusion before comparing prices."
            }
        )
    }

    fun forSport(sportId: String): SportMarketGuide =
        all().firstOrNull { it.sportId == sportId }
            ?: throw IllegalArgumentException("No market guide for $sportId")
}
