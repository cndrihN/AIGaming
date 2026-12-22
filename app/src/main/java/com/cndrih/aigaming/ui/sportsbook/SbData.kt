package com.cndrih.aigaming.ui.sportsbook

/** Sample content modeled on the reference screenshots, re-framed as predictions. */
object SbData {

    val races = listOf(
        SbRace(
            id = "r6", meeting = "Box 1 Photography", number = 6,
            title = "Race 6 · Q1 Lakeside", distance = "390m",
            postTime = "20:15", countdown = "4m 0s to post", flag = "🏇",
            betBoost = SbBetBoost("Spin Effects", "Fixed Win", 0.92f, 0.98f),
            runners = listOf(
                SbRunner("r6-1", 1, "Spin Effects", "Jeff Crawford", "126", 0.923f, 0.99f, 0.92f, 0.99f, 0xFFFF4B4B),
                SbRunner("r6-2", 2, "Voodoo Mac", "Ben Mccarthy", "54336", 0.091f, 0.63f, 0.12f, 0.63f, 0xFF202020),
                SbRunner("r6-4", 4, "Should You", "David Slocan", "82642", 0.083f, 0.58f, 0.15f, 0.58f, 0xFF3B82F6),
                SbRunner("r6-5", 5, "Lady Shazam", "Unknown", "11234", 0.062f, 0.42f, 0.08f, 0.42f, 0xFF8BC34A),
                SbRunner("r6-9", 9, "Pinch Of Salt", "Craig Roberts", "53575", 0.14f, 0.33f, 0.16f, 0.33f, 0xFFB8E986, true),
                SbRunner("r6-8", 8, "Jungle Cha Cha", "Craig Roberts", "53575", 0.22f, 0.44f, 0.24f, 0.44f, 0xFFE8E8E8)
            )
        ),
        SbRace(
            id = "r8", meeting = "Globe Derby", number = 8,
            title = "Race 8 · Globe Derby", distance = "1800m",
            postTime = "20:11", countdown = "0m 37s", flag = "🏇",
            runners = listOf(
                SbRunner("r8-1", 1, "Beetle Boo", "Craig Roberts", "53575", 0.51f, 0.71f, 0.49f, 0.70f, 0xFFFF4B4B)
            )
        ),
        SbRace("r4", "Darwin", 4, "Race 4 · Darwin", "1600m", "20:12", "1m 22s", "🏇", emptyList()),
        SbRace("r7", "Angle Park", 7, "Race 7 · Angle Park", "500m", "20:16", "5m", "🐕", emptyList()),
        SbRace("r8b", "Bulli", 8, "Race 8 · Bulli", "400m", "20:18", "7m", "🐕", emptyList()),
        SbRace("r5", "Gloucester Park", 5, "Race 5 · Gloucester Park", "2130m", "20:20", "9m", "🏇", emptyList()),
        SbRace("r2", "Mandurah", 2, "Race 2 · Mandurah", "1600m", "20:25", "14m", "🏇", emptyList())
    )

    val match = SbMatch(
        id = "m1", competition = "Italy Super Cup · 23 Dec 06:00",
        home = "Inter Milan", away = "Lazio", kickoff = "23 Dec 06:00",
        homeFlag = "🇮🇹", awayFlag = "🇮🇹",
        homeWin = 0.588f, draw = 0.238f, awayWin = 0.238f,
        bttsYes = 0.667f, over25 = 0.667f, over15 = 0.877f,
        homeTrophy = 0.735f, awayTrophy = 0.265f,
        combined = SbBetBoost("Inter Milan & Yes", "Result/Both Teams to Score", 0.263f, 0.333f)
    )

    val marketLines = listOf(
        SbMarketLine("Inter Milan", "Full Time Result", 0.588f, "55.5k"),
        SbMarketLine("Yes", "Both Teams to Score", 0.667f, "30.1k"),
        SbMarketLine("Over 2.5", "Total Goals", 0.667f, "10.3k"),
        SbMarketLine("Over 1.5", "Total Goals", 0.877f, "6k"),
        SbMarketLine("Inter Milan", "To Lift the Trophy", 0.735f, "5k")
    )

    val profileStats = listOf(
        SbProfileStat("Sire", "West On Augie (AUS)"),
        SbProfileStat("Dam", "Back Seat Betty (AUS)"),
        SbProfileStat("Type", "Bitch"),
        SbProfileStat("Prize Money", "$3,894"),
        SbProfileStat("Overall", "22-1-1-5"),
        SbProfileStat("Raced Distance", "352 - 457"),
        SbProfileStat("Winning Distance", "352")
    )

    val previousRuns = listOf(
        SbPreviousRun("12 Dec", "Q1 Lakeside", "1st", "352m · 20.14 · 4.55"),
        SbPreviousRun("05 Dec", "Q1 Lakeside", "3rd", "352m · 20.31 · 11.20"),
        SbPreviousRun("28 Nov", "Angle Park", "5th", "500m · 29.88 · 9.40"),
        SbPreviousRun("21 Nov", "Q1 Lakeside", "—", "Scratched", true)
    )

    val tips = listOf(
        SbTip("Bankroll discipline with fractional Kelly", "STAKING", "Size each prediction by edge, not confidence alone. Cap exposure at 2% of your allocation.", 0.92f, 4),
        SbTip("Reading form against market movement", "ANALYSIS", "A shortening price with flat form often signals sharp money. Fade with care.", 0.84f, 6),
        SbTip("Why place markets are less volatile", "MARKETS", "Place probabilities absorb fewer shocks than win markets in small fields.", 0.78f, 3),
        SbTip("Avoiding the favourite-longshot bias", "THEORY", "Longshots are systematically overpriced. Filter edges below 5%.", 0.88f, 5)
    )

    val performance = SbPerformance(predictions = 128, resolved = 96, hits = 61, roiPercent = 7.4f)

    val categories = listOf("Esports", "Football", "Scores", "Jewels", "Horses")
    val sportTabs = listOf("Esports", "Football", "NBA", "Casino", "NHL", "Racing", "NFL")
    val raceDays = listOf("Next to jump", "Today", "Wednesday", "Thursday", "Saturday")
    val marketTabs = listOf("Fixed", "Bet Builder", "Tote", "Exotics", "More Markets")
    val footballTabs = listOf("Popular", "Bet Builder", "Top Bets", "Quick Players", "Scorers", "Shots", "Cards/Fouls", "Player Stats")
    val quickPicks = listOf("Globe Derby", "Darwin", "Q1 Lakeside", "Angle Park", "Bulli", "Gloucester Park")
}
