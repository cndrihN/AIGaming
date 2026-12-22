package com.cndrih.aigaming.ui.sportsbook

/** UI-only models for the sportsbook-style experience. No wagering semantics. */

data class SbRunner(
    val id: String,
    val number: Int,
    val name: String,
    val trainer: String,
    val form: String,
    val winProbability: Float,
    val placeProbability: Float,
    val openWin: Float,
    val openPlace: Float,
    val boxColor: Long = 0xFFFFFFFF,
    val scratched: Boolean = false
)

data class SbRace(
    val id: String,
    val meeting: String,
    val number: Int,
    val title: String,
    val distance: String,
    val postTime: String,
    val countdown: String,
    val flag: String,
    val runners: List<SbRunner>,
    val betBoost: SbBetBoost? = null
)

data class SbBetBoost(
    val runner: String,
    val market: String,
    val oldProbability: Float,
    val newProbability: Float
)

data class SbSelection(
    val id: String,
    val event: String,
    val market: String,
    val runner: String,
    val line: String,
    val probability: Float,
    val confidenceLabel: String
)

data class SbMatch(
    val id: String,
    val competition: String,
    val home: String,
    val away: String,
    val kickoff: String,
    val homeFlag: String,
    val awayFlag: String,
    val homeWin: Float,
    val draw: Float,
    val awayWin: Float,
    val bttsYes: Float,
    val over25: Float,
    val over15: Float,
    val homeTrophy: Float,
    val awayTrophy: Float,
    val combined: SbBetBoost? = null
)

data class SbMarketLine(
    val label: String,
    val market: String,
    val probability: Float,
    val interest: String
)

data class SbProfileStat(
    val label: String,
    val value: String
)

data class SbPreviousRun(
    val date: String,
    val track: String,
    val result: String,
    val detail: String,
    val scratched: Boolean = false
)

data class SbTip(
    val title: String,
    val category: String,
    val summary: String,
    val confidence: Float,
    val readMinutes: Int
)

data class SbPerformance(
    val predictions: Int,
    val resolved: Int,
    val hits: Int,
    val roiPercent: Float
)
