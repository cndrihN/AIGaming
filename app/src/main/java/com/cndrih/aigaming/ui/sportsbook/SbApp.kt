package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Root of the sportsbook-style prediction experience.
 * Navigation is local state so it works without the navigation-compose graph.
 */
@Composable
fun SbApp(onOpenLab: () -> Unit = {}) {
    var tab by remember { mutableStateOf(SbTab.HOME) }
    var showRaceDetail by remember { mutableStateOf(false) }
    var showRunnerDetail by remember { mutableStateOf(false) }
    var showMatchDetail by remember { mutableStateOf(false) }
    var showMyPicks by remember { mutableStateOf(false) }
    var showInsights by remember { mutableStateOf(false) }
    var currentRace by remember { mutableStateOf(SbData.races.first()) }
    var currentRunner by remember { mutableStateOf("Beetle Boo") }
    val picks = remember { mutableStateListOf<SbSelection>() }

    fun savePick(selection: SbSelection) {
        picks.add(0, selection)
        showRaceDetail = false
        showRunnerDetail = false
        showMatchDetail = false
        showMyPicks = true
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            SbBottomNav(current = tab, onSelect = { selected ->
                tab = selected
                showRaceDetail = false
                showRunnerDetail = false
                showMatchDetail = false
                showMyPicks = false
                showInsights = false
                if (selected == SbTab.MY_PICKS) showMyPicks = true
                if (selected == SbTab.INSIGHTS) showInsights = true
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                showRaceDetail -> SbRaceDetailScreen(
                    race = currentRace,
                    onBack = { showRaceDetail = false },
                    onOpenRunner = { runner ->
                        currentRunner = runner.name
                        showRunnerDetail = true
                    },
                    onSaveSelection = { savePick(it) }
                )
                showRunnerDetail -> SbRunnerDetailScreen(
                    runnerName = currentRunner,
                    onBack = { showRunnerDetail = false },
                    onSaveSelection = { savePick(it) }
                )
                showMatchDetail -> SbMatchDetailScreen(
                    onBack = { showMatchDetail = false },
                    onSaveSelection = { savePick(it) }
                )
                showMyPicks -> SbMyPicksScreen(
                    picks = picks,
                    onRemove = { index -> if (index in picks.indices) picks.removeAt(index) },
                    onBack = { showMyPicks = false; tab = SbTab.HOME }
                )
                showInsights -> SbInsightsScreen(onBack = { showInsights = false; tab = SbTab.HOME })
                tab == SbTab.HOME -> SbHomeScreen(
                    onOpenMatch = { showMatchDetail = true },
                    onOpenRace = { tab = SbTab.RACING },
                    onPredict = { showMatchDetail = true },
                    onOpenLab = onOpenLab
                )
                tab == SbTab.RACING -> SbRacingScreen(
                    onBack = { tab = SbTab.HOME },
                    onOpenRace = { race ->
                        currentRace = race
                        showRaceDetail = true
                    }
                )
                tab == SbTab.ALL_SPORTS -> SbHomeScreen(
                    onOpenMatch = { showMatchDetail = true },
                    onOpenRace = { tab = SbTab.RACING },
                    onPredict = { showMatchDetail = true }
                )
                tab == SbTab.IN_PLAY -> SbHomeScreen(
                    onOpenMatch = { showMatchDetail = true },
                    onOpenRace = { tab = SbTab.RACING },
                    onPredict = { showMatchDetail = true }
                )
                else -> SbHomeScreen(
                    onOpenMatch = { showMatchDetail = true },
                    onOpenRace = { tab = SbTab.RACING },
                    onPredict = { showMatchDetail = true }
                )
            }
        }
    }
}
