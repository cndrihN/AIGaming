package com.cndrih.aigaming.ui.redesign

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cndrih.aigaming.TeamsPlayersHub
import com.cndrih.aigaming.data.AiModelCatalogClient
import com.cndrih.aigaming.data.AiProviderProfile
import com.cndrih.aigaming.data.AiProviderProfileStore
import com.cndrih.aigaming.data.AiSportsDataPipeline
import com.cndrih.aigaming.data.PredictionHistoryStore
import com.cndrih.aigaming.data.SpecialistPredictionHistoryEntry
import com.cndrih.aigaming.data.SpecialistPredictionHistoryStore
import com.cndrih.aigaming.data.SportsFixtureStore
import com.cndrih.aigaming.data.StoredSportsFixture
import com.cndrih.aigaming.domain.PredictionRecord
import com.cndrih.aigaming.domain.SportDefinition
import com.cndrih.aigaming.domain.SportRegistry
import com.cndrih.aigaming.ui.theme.AIGamingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private enum class PrimaryDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    SPORTS("Sports", Icons.Rounded.SportsSoccer),
    PREDICTIONS("Predictions", Icons.Rounded.AutoAwesome),
    STRATEGIES("Strategies", Icons.Rounded.Lightbulb),
    STATISTICS("Statistics", Icons.Rounded.QueryStats)
}

private val commonSportIds = listOf("football", "basketball", "tennis", "cricket", "baseball")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialAIGamingApp() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("aigaming_preferences", Context.MODE_PRIVATE)
    }
    val fixtureStore = remember(context) { SportsFixtureStore(context.applicationContext) }
    val historyStore = remember(context) { PredictionHistoryStore(context.applicationContext) }
    val specialistStore = remember(context) { SpecialistPredictionHistoryStore(context.applicationContext) }
    val sportsPipeline = remember(context) { AiSportsDataPipeline(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var themeMode by remember {
        mutableStateOf(preferences.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val darkMode = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }

    var destination by rememberSaveable { mutableStateOf(PrimaryDestination.HOME) }
    var selectedSportId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFixture by remember { mutableStateOf<StoredSportsFixture?>(null) }
    var selectedPrediction by remember { mutableStateOf<PredictionRecord?>(null) }
    var showAnalysis by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var refreshMessage by remember { mutableStateOf("") }
    var refreshIsError by remember { mutableStateOf(false) }
    var fixtures by remember { mutableStateOf(emptyList<StoredSportsFixture>()) }
    var predictions by remember { mutableStateOf(emptyList<PredictionRecord>()) }
    var specialistPredictions by remember { mutableStateOf(emptyList<SpecialistPredictionHistoryEntry>()) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var cacheStatus by remember { mutableStateOf("") }

    suspend fun loadLocalFromStore() {
        val data = withContext(Dispatchers.IO) {
            val retentionHours = preferences.getInt("cache_expiry_hours", 6).coerceIn(1, 24)
            if (preferences.getBoolean("auto_cache_clearing", true)) {
                runCatching {
                    fixtureStore.pruneStaleCache(retentionHours.toLong() * 60L * 60L * 1000L)
                }
            }
            Triple(
                runCatching { fixtureStore.currentAndUpcoming(limit = 500) }.getOrDefault(emptyList()),
                runCatching { historyStore.recent(1000) }.getOrDefault(emptyList()),
                runCatching { specialistStore.recent(limit = 100) }.getOrDefault(emptyList())
            )
        }
        fixtures = data.first
        predictions = data.second
        specialistPredictions = data.third
        isInitialLoading = false
    }

    fun loadLocalData() {
        if (isRefreshing) return
        scope.launch {
            isRefreshing = true
            try {
                loadLocalFromStore()
            } finally {
                isRefreshing = false
            }
        }
    }

    fun refreshSportsData(sportIds: List<String>) {
        if (isRefreshing) return
        scope.launch {
            isRefreshing = true
            refreshIsError = false
            refreshMessage = "Searching public sports sources and checking their fixture details…"
            try {
                val result = sportsPipeline.refresh(sportIds.distinct().take(5))
                preferences.edit().putLong("last_ai_sports_refresh", result.retrievedAtEpochMs).apply()
                loadLocalFromStore()
                refreshIsError = result.fixturesSaved == 0
                refreshMessage = buildString {
                    append("Found ").append(result.fixturesDiscovered)
                        .append(" source-verified fixtures; saved ").append(result.fixturesSaved).append(". ")
                    append("Generated ").append(result.modelRunsSaved).append(" evidence-backed model runs.")
                    if (result.modelRunsSkipped > 0) {
                        append(" ").append(result.modelRunsSkipped).append(" runs skipped because evidence was insufficient or already recent.")
                    }
                    result.warnings.forEach { append(" ").append(it) }
                }
            } catch (error: Exception) {
                refreshIsError = true
                refreshMessage = error.message ?: "Sports data refresh failed. Check your AI Settings and connection."
                runCatching { loadLocalFromStore() }
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        preferences.edit().putString("theme_mode", themeMode).apply()
        loadLocalFromStore()
        val lastRefresh = preferences.getLong("last_ai_sports_refresh", 0L)
        val refreshDue = lastRefresh == 0L ||
            System.currentTimeMillis() - lastRefresh >= 6L * 60L * 60L * 1000L
        if (refreshDue && sportsPipeline.isConfigured()) {
            refreshSportsData(commonSportIds)
        } else if (!sportsPipeline.isConfigured()) {
            refreshMessage = "Add your AI endpoint and API key in Settings to load current sports data."
        }
    }
    LaunchedEffect(themeMode) {
        preferences.edit().putString("theme_mode", themeMode).apply()
    }
    LaunchedEffect(refreshKey) {
        if (refreshKey > 0) {
            refreshSportsData(selectedSportId?.let { listOf(it) } ?: commonSportIds)
        }
    }
    LaunchedEffect(destination, selectedSportId, fixtures.size) {
        val sportId = selectedSportId
        if (destination == PrimaryDestination.SPORTS && sportId != null &&
            !isRefreshing && fixtures.none { it.sport.equals(sportId, true) } &&
            sportsPipeline.isConfigured()
        ) {
            refreshSportsData(listOf(sportId))
        }
    }

    val selectedSport = selectedSportId?.let { SportRegistry.byId(it) }
    val title = when {
        showAnalysis -> "Match Analysis"
        showSettings -> "Settings"
        selectedSport != null && destination == PrimaryDestination.SPORTS -> selectedSport.displayName
        else -> destination.labelOrAppTitle()
    }

    AIGamingTheme(darkTheme = darkMode) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        if (showAnalysis || showSettings || (selectedSport != null && destination == PrimaryDestination.SPORTS)) {
                            IconButton(onClick = {
                                when {
                                    showAnalysis -> {
                                        showAnalysis = false
                                        selectedFixture = null
                                        selectedPrediction = null
                                    }
                                    showSettings -> showSettings = false
                                    else -> selectedSportId = null
                                }
                            }) {
                                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        if (!showAnalysis && !showSettings) {
                            IconButton(onClick = { showSearch = true }) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search")
                            }
                            IconButton(onClick = {
                                themeMode = if (darkMode) "LIGHT" else "DARK"
                            }) {
                                Icon(
                                    if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (darkMode) "Use light theme" else "Use dark theme"
                                )
                            }
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                            }
                        } else if (!showSettings) {
                            IconButton(onClick = { refreshKey++ }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!showAnalysis && !showSettings) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp
                    ) {
                        PrimaryDestination.entries.forEach { item ->
                            NavigationBarItem(
                                selected = destination == item,
                                onClick = {
                                    destination = item
                                    selectedSportId = null
                                    showAnalysis = false
                                    showSettings = false
                                    selectedFixture = null
                                    selectedPrediction = null
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF008A3E),
                                    selectedTextColor = Color(0xFF008A3E),
                                    indicatorColor = Color(0xFFD0F8D8),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            when {
                showSettings -> SettingsScreen(
                    modifier = Modifier.padding(padding),
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                    preferences = preferences,
                    cacheStatus = cacheStatus,
                    onClearExpiredCache = {
                        scope.launch {
                            val removed = withContext(Dispatchers.IO) {
                                runCatching { fixtureStore.clearCache() }.getOrDefault(0)
                            }
                            fixtures = emptyList()
                            cacheStatus = "Cleared " + removed + " cached fixture records and their quote observations. Prediction history was preserved."
                        }
                    },
                    onAiSettingsSaved = { refreshSportsData(commonSportIds) },
                )
                showAnalysis -> MatchAnalysisScreen(
                    modifier = Modifier.padding(padding),
                    fixture = selectedFixture,
                    prediction = selectedPrediction ?: selectedFixture?.let { fixture ->
                        matchingPrediction(predictions, fixture)
                    },
                    fixtureStore = fixtureStore,
                    onViewPredictions = {
                        showAnalysis = false
                        destination = PrimaryDestination.PREDICTIONS
                    }
                )
                destination == PrimaryDestination.HOME -> HomeDashboardScreen(
                    modifier = Modifier.padding(padding),
                    fixtures = fixtures,
                    predictions = predictions,
                    specialistPredictions = specialistPredictions,
                    loading = isRefreshing || isInitialLoading,
                    refreshMessage = refreshMessage,
                    refreshIsError = refreshIsError,
                    searchQuery = searchQuery,
                    onRefresh = { refreshSportsData(commonSportIds) },
                    onSeeSports = { destination = PrimaryDestination.SPORTS },
                    onFixtureClick = {
                        selectedFixture = it
                        selectedPrediction = null
                        showAnalysis = true
                    },
                    onPredictionClick = {
                        selectedPrediction = it
                        selectedFixture = null
                        showAnalysis = true
                    },
                    onSeePredictions = { destination = PrimaryDestination.PREDICTIONS }
                )
                destination == PrimaryDestination.SPORTS -> SportsScreen(
                    modifier = Modifier.padding(padding),
                    fixtures = fixtures,
                    loading = isRefreshing || isInitialLoading,
                    refreshMessage = refreshMessage,
                    refreshIsError = refreshIsError,
                    searchQuery = searchQuery,
                    selectedSport = selectedSport,
                    onRefresh = { refreshSportsData(selectedSportId?.let { listOf(it) } ?: commonSportIds) },
                    onSportClick = { selectedSportId = it.id },
                    onFixtureClick = {
                        selectedFixture = it
                        selectedPrediction = null
                        showAnalysis = true
                    }
                )
                destination == PrimaryDestination.PREDICTIONS -> PredictionsFeedScreen(
                    modifier = Modifier.padding(padding),
                    fixtures = fixtures,
                    predictions = predictions,
                    specialistPredictions = specialistPredictions,
                    loading = isRefreshing || isInitialLoading,
                    refreshMessage = refreshMessage,
                    refreshIsError = refreshIsError,
                    searchQuery = searchQuery,
                    onRefresh = { refreshSportsData(commonSportIds) },
                    onFixtureClick = {
                        selectedFixture = it
                        selectedPrediction = null
                        showAnalysis = true
                    },
                    onPredictionClick = {
                        selectedPrediction = it
                        selectedFixture = null
                        showAnalysis = true
                    }
                )
                destination == PrimaryDestination.STRATEGIES -> StrategiesScreen(
                    modifier = Modifier.padding(padding),
                    predictions = predictions,
                    specialistPredictions = specialistPredictions,
                    loading = isRefreshing || isInitialLoading,
                    refreshMessage = refreshMessage,
                    refreshIsError = refreshIsError,
                    onRefresh = { refreshSportsData(commonSportIds) }
                )
                else -> StatisticsScreen(
                    modifier = Modifier.padding(padding),
                    predictions = predictions,
                    specialistPredictions = specialistPredictions,
                    loading = isRefreshing || isInitialLoading,
                    refreshMessage = refreshMessage,
                    refreshIsError = refreshIsError,
                    onRefresh = { refreshSportsData(commonSportIds) }
                )
            }
        }
        if (showSearch) {
        AlertDialog(
            onDismissRequest = { showSearch = false },
            title = { Text("Search AIGaming") },
            text = {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Teams, sports or competitions") }
                )
            },
            confirmButton = {
                TextButton(onClick = { showSearch = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { searchQuery = ""; showSearch = false }) { Text("Clear") }
            }
        )
        }
    }
}

private fun PrimaryDestination.labelOrAppTitle(): String =
    if (this == PrimaryDestination.HOME) "AIGaming" else label

private fun matchingPrediction(
    records: List<PredictionRecord>,
    fixture: StoredSportsFixture
): PredictionRecord? = records.firstOrNull {
    it.input.homeTeam.equals(fixture.homeTeam, ignoreCase = true) &&
        it.input.awayTeam.equals(fixture.awayTeam, ignoreCase = true)
}

private fun isLive(status: String): Boolean {
    val value = status.lowercase(Locale.ROOT)
    return value.contains("live") || value.contains("in-play") ||
        value.contains("in play") || value.contains("in_progress") ||
        value.contains("in progress") || value == "ht" ||
        value.contains("half-time") || value.contains("halftime") ||
        value.contains("1st half") || value.contains("2nd half") ||
        value.contains("extra time") || value.contains("penalt")
}

private fun fixtureDate(timestamp: Long): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

private fun formatKickoff(timestamp: Long): String =
    SimpleDateFormat("EEE dd MMM · HH:mm", Locale.getDefault()).format(Date(timestamp))

private fun formatRetrieved(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(timestamp))

private fun pct(value: Double): String =
    String.format(Locale.getDefault(), "%.0f%%", value * 100.0)

private fun outcomeKey(name: String?): String? {
    val value = name?.uppercase(Locale.ROOT) ?: return null
    return when {
        value.contains("HOME") || value == "1" -> "HOME"
        value.contains("DRAW") || value == "X" -> "DRAW"
        value.contains("AWAY") || value == "2" -> "AWAY"
        else -> null
    }
}

private fun predictedOutcome(record: PredictionRecord): Pair<String, Double> {
    val outcomes = listOf(
        "HOME" to record.result.homeWinProbability,
        "DRAW" to record.result.drawProbability,
        "AWAY" to record.result.awayWinProbability
    )
    return outcomes.maxByOrNull { it.second } ?: ("HOME" to 0.0)
}

@Composable
private fun RefreshStatusCard(
    message: String,
    isError: Boolean,
    onRefresh: () -> Unit
) {
    if (message.isBlank()) return
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isError) "Data retrieval needs attention" else "AI sports data",
                    fontWeight = FontWeight.SemiBold,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onRefresh) { Text("Refresh") }
        }
    }
}

@Composable
private fun HomeDashboardScreen(
    modifier: Modifier,
    fixtures: List<StoredSportsFixture>,
    predictions: List<PredictionRecord>,
    specialistPredictions: List<SpecialistPredictionHistoryEntry>,
    loading: Boolean,
    refreshMessage: String,
    refreshIsError: Boolean,
    searchQuery: String,
    onRefresh: () -> Unit,
    onSeeSports: () -> Unit,
    onFixtureClick: (StoredSportsFixture) -> Unit,
    onPredictionClick: (PredictionRecord) -> Unit,
    onSeePredictions: () -> Unit
) {
    val filteredFixtures = fixtures.filter { fixture ->
        searchQuery.isBlank() ||
            fixture.homeTeam.contains(searchQuery, true) ||
            fixture.awayTeam.contains(searchQuery, true) ||
            fixture.competition.contains(searchQuery, true)
    }
    val liveMatches = filteredFixtures.filter { isLive(it.status) }
    val shownMatches = if (liveMatches.isNotEmpty()) liveMatches else filteredFixtures.take(5)
    val recentPredictions = predictions.take(3)
    val recentSpecialistRuns = specialistPredictions.take(2)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = if (liveMatches.isNotEmpty()) "Live Matches Today" else "Matches Today",
                action = "Refresh",
                onAction = onRefresh
            )
            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
            }
        }
        if (refreshMessage.isNotBlank()) {
            item { RefreshStatusCard(refreshMessage, refreshIsError, onRefresh) }
        }
        if (shownMatches.isEmpty()) {
            if (loading) {
                item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 4, showLeadingAvatar = true) }
                item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3) }
            } else {
                item {
                    EmptyCard(
                        title = "No verified fixtures found yet",
                        body = "AIGaming only shows events whose participants and date are supported by retrieved public sources. Refresh to search again.",
                        action = "Refresh",
                        onAction = onRefresh
                    )
                }
            }
        }
        if (shownMatches.isNotEmpty()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    shownMatches.take(3).forEach { fixture ->
                        FixtureMiniCard(
                            fixture = fixture,
                            modifier = Modifier.weight(1f),
                            onClick = { onFixtureClick(fixture) }
                        )
                    }
                }
            }
        }
        item {
            SectionHeader("Sports Categories", "See All", onSeeSports)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                commonSportIds.mapNotNull { id -> SportRegistry.byId(id) }.forEach { sport ->
                    SportCategoryTile(
                        sport = sport,
                        modifier = Modifier.weight(1f),
                        onClick = onSeeSports
                    )
                }
            }
        }
        item { SectionHeader("Top Predictions", action = "See All", onAction = onSeePredictions) }
        if (recentPredictions.isEmpty() && recentSpecialistRuns.isEmpty()) {
            item {
                if (loading) {
                    com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3)
                } else {
                    EmptyCard(
                        title = "No evidence-backed predictions yet",
                        body = "AIGaming generates a model run only when the retrieved sources contain enough recent participant history. No sample probabilities are invented.",
                        action = "View Predictions",
                        onAction = onSeePredictions
                    )
                }
            }
        } else {
            items(recentPredictions, key = { it.id }) { record ->
                PredictionRecordCard(record = record, onClick = { onPredictionClick(record) })
            }
            items(recentSpecialistRuns, key = { it.id }) { run ->
                SpecialistRunCard(run)
            }
        }
        item {
            SectionHeader("Upcoming Matches")
            if (filteredFixtures.isEmpty()) {
                Text(
                    if (loading) "Searching public fixtures…" else "No upcoming events passed the source-evidence checks.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        items(filteredFixtures.filterNot { isLive(it.status) }.take(5), key = { it.providerId + ":" + it.fixtureId }) { fixture ->
            FixtureCard(fixture = fixture, onClick = { onFixtureClick(fixture) })
        }
        if (searchQuery.isNotBlank()) {
            item {
                Text(
                    "Search filters sports and fixture lists. Matching home-screen results are shown above when available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SportsScreen(
    modifier: Modifier,
    fixtures: List<StoredSportsFixture>,
    loading: Boolean,
    refreshMessage: String,
    refreshIsError: Boolean,
    searchQuery: String,
    selectedSport: SportDefinition?,
    onRefresh: () -> Unit,
    onSportClick: (SportDefinition) -> Unit,
    onFixtureClick: (StoredSportsFixture) -> Unit
) {
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var fixtureFilter by rememberSaveable { mutableStateOf("All") }
    if (selectedSport == null) {
        val visibleSports = SportRegistry.all.filter {
            searchQuery.isBlank() || it.displayName.contains(searchQuery, true)
        }
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        SportRegistry.all.size.toString() + " supported sports and competitions",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onRefresh, enabled = !loading) {
                        if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Refresh")
                    }
                }
            }
            if (refreshMessage.isNotBlank()) {
                item { RefreshStatusCard(refreshMessage, refreshIsError, onRefresh) }
            }
            if (loading && fixtures.isEmpty()) {
                item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3, showLeadingAvatar = true) }
                item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3, showLeadingAvatar = true) }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Live", "Upcoming").forEach { filter ->
                        FilterChip(
                            selected = categoryFilter == filter,
                            onClick = { categoryFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                }
            }
            items(visibleSports.filter { sport ->
                val sportFixtures = fixtures.filter { fixtureMatchesSport(it, sport) }
                when (categoryFilter) {
                    "Live" -> sportFixtures.any { isLive(it.status) }
                    "Upcoming" -> sportFixtures.any { !isLive(it.status) }
                    else -> true
                }
            }, key = { it.id }) { sport ->
                val sportFixtures = fixtures.filter { fixtureMatchesSport(it, sport) }
                SportRowCard(
                    sport = sport,
                    liveCount = sportFixtures.count { isLive(it.status) },
                    upcomingCount = sportFixtures.count { !isLive(it.status) },
                    onClick = { onSportClick(sport) }
                )
            }
            if (visibleSports.isEmpty()) {
                item { EmptyCard("No sports match this search", "Try another sport or competition name.") }
            }
        }
    } else {
        val sportFixtures = fixtures.filter { fixtureMatchesSport(it, selectedSport) }
        val filtered = sportFixtures.filter { fixture ->
            when (fixtureFilter) {
                "Live" -> isLive(fixture.status)
                "Today" -> fixtureDate(fixture.startAtEpochMs) == LocalDate.now()
                "Tomorrow" -> fixtureDate(fixture.startAtEpochMs) == LocalDate.now().plusDays(1)
                else -> true
            }
        }.filter {
            searchQuery.isBlank() ||
                it.homeTeam.contains(searchQuery, true) ||
                it.awayTeam.contains(searchQuery, true) ||
                it.competition.contains(searchQuery, true)
        }
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    selectedSport.modelApproach,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("All", "Live", "Today", "Tomorrow").forEach { filter ->
                        FilterChip(
                            selected = fixtureFilter == filter,
                            onClick = { fixtureFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                    TextButton(onClick = onRefresh, enabled = !loading) {
                        if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.Refresh, contentDescription = null)
                    }
                }
                if (refreshMessage.isNotBlank()) {
                    RefreshStatusCard(refreshMessage, refreshIsError, onRefresh)
                }
            }
            if (loading && sportFixtures.isEmpty()) {
                item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 4, showLeadingAvatar = true) }
                item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3) }
            }
            items(filtered, key = { it.providerId + ":" + it.fixtureId }) { fixture ->
                FixtureCard(fixture = fixture, onClick = { onFixtureClick(fixture) })
            }
            if (filtered.isEmpty() && !loading) {
                item {
                    EmptyCard(
                        title = "No verified " + selectedSport.displayName + " fixtures",
                        body = "No fixture passed the participant, date and source checks. The AI will not invent names, schedules or scores.",
                        action = "Refresh",
                        onAction = onRefresh
                    )
                }
            }
            item {
                SectionHeader("AI Team & Player Research")
                Text(
                    "Background research uses the configured AI model and read-only public web search. Source links and freshness are retained with research results.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                TeamsPlayersHub(sport = selectedSport.displayName)
            }
        }
    }
}

private fun fixtureMatchesSport(fixture: StoredSportsFixture, sport: SportDefinition): Boolean =
    fixture.sport.equals(sport.id, true) ||
        fixture.sport.equals(sport.providerSportCode, true) ||
        (sport.id == "uefa-champions-league" && fixture.sport.equals("football", true) &&
            (fixture.competition.contains("UEFA", true) || fixture.competition.contains("Champions League", true)))

@Composable
private fun PredictionsFeedScreen(
    modifier: Modifier,
    fixtures: List<StoredSportsFixture>,
    predictions: List<PredictionRecord>,
    specialistPredictions: List<SpecialistPredictionHistoryEntry>,
    loading: Boolean,
    refreshMessage: String,
    refreshIsError: Boolean,
    searchQuery: String,
    onRefresh: () -> Unit,
    onFixtureClick: (StoredSportsFixture) -> Unit,
    onPredictionClick: (PredictionRecord) -> Unit
) {
    var period by rememberSaveable { mutableStateOf("Today") }
    val predictedFixtures = fixtures.mapNotNull { fixture ->
        val prediction = matchingPrediction(predictions, fixture)
        if (prediction == null) null else fixture to prediction
    }.filter { (fixture, _) ->
        val date = fixtureDate(fixture.startAtEpochMs)
        when (period) {
            "Today" -> date == LocalDate.now()
            "Tomorrow" -> date == LocalDate.now().plusDays(1)
            "Next 7 Days" -> !date.isBefore(LocalDate.now()) && !date.isAfter(LocalDate.now().plusDays(7))
            "Live" -> isLive(fixture.status)
            else -> true
        }
    }.filter { (fixture, record) ->
        searchQuery.isBlank() ||
            fixture.homeTeam.contains(searchQuery, true) ||
            fixture.awayTeam.contains(searchQuery, true) ||
            record.input.homeTeam.contains(searchQuery, true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (refreshMessage.isNotBlank()) {
                RefreshStatusCard(refreshMessage, refreshIsError, onRefresh)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "Predictions based on AI-extracted evidence and the saved sport-aware model runs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Today", "Tomorrow", "Next 7 Days", "Live").forEach { option ->
                    FilterChip(
                        selected = period == option,
                        onClick = { period = option },
                        label = { Text(option) }
                    )
                }
            }
        }
        if (loading && predictedFixtures.isEmpty() && specialistPredictions.isEmpty()) {
            item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 4, showLeadingAvatar = true) }
            item { com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3, showLeadingAvatar = true) }
        } else if (predictedFixtures.isEmpty() && specialistPredictions.isEmpty()) {
            item {
                EmptyCard(
                    title = "No evidence-backed predictions for " + period.lowercase(Locale.getDefault()),
                    body = "The app needs a verified upcoming fixture and at least five sourced recent results for each participant before saving a model run. No demo percentages are shown.",
                    action = "Refresh",
                    onAction = onRefresh
                )
            }
        } else if (predictedFixtures.isEmpty()) {
            item {
                InfoCard(
                    title = "AI model runs are available below",
                    body = "These runs were generated from recent-form inputs with matching public source links. Accuracy remains unavailable until real outcomes are recorded.",
                    icon = Icons.Rounded.AutoAwesome
                )
            }
        } else {
            items(predictedFixtures, key = { it.first.providerId + ":" + it.first.fixtureId }) { pair ->
                Column {
                    FixtureCard(fixture = pair.first, onClick = { onFixtureClick(pair.first) })
                    PredictionRecordCard(record = pair.second, onClick = { onPredictionClick(pair.second) })
                }
            }
        }
        item { SectionHeader("Other saved model runs") }
        if (specialistPredictions.isEmpty()) {
            item {
                Text(
                    "No specialist model runs have been saved yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            items(specialistPredictions.filter {
                searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.summary.contains(searchQuery, true)
            }, key = { it.id }) { item ->
                SpecialistRunCard(item)
            }
        }
    }
}

@Composable
private fun StrategiesScreen(
    modifier: Modifier,
    predictions: List<PredictionRecord>,
    specialistPredictions: List<SpecialistPredictionHistoryEntry>,
    loading: Boolean,
    refreshMessage: String,
    refreshIsError: Boolean,
    onRefresh: () -> Unit
) {
    val settled = predictions.filter { it.actualOutcome != null }
    val latest = predictions.firstOrNull()
    val latestSpecialist = specialistPredictions.firstOrNull()
    val dynamicInsight = when {
        settled.isNotEmpty() -> "There are " + settled.size + " settled football scenarios in the local history. Review calibration and error patterns before treating a high estimate as evidence of value."
        latestSpecialist != null -> latestSpecialist.summary.take(900)
        latest != null -> {
            val top = predictedOutcome(latest)
            "The latest saved model run places its highest estimate on " + top.first.lowercase(Locale.getDefault()) +
                " at " + pct(top.second) + ". This is an uncalibrated model estimate, not a guarantee or a market edge."
        }
        else -> "No saved model runs are available yet. Dynamic insights will appear when there is real prediction history to evaluate."
    }
    val strategies = listOf(
        "High-Confidence Selections" to "Treat stronger model estimates as one input, not certainty. Check the evidence sample, data freshness, calibration and whether the underlying assumptions still hold.",
        "Value Betting" to "Compare a model probability with the market's implied probability after accounting for overround. A difference is only a research signal; the model may be wrong or poorly calibrated.",
        "Single Selections" to "Evaluate each event independently. Combining several uncertain outcomes multiplies the ways a multi-selection can fail.",
        "Bankroll Management" to "Set a fixed entertainment budget before the event. Use small, pre-decided stakes, never increase stakes to recover losses and stop when the limit is reached.",
        "Avoiding Risky Matches" to "Be cautious when lineups, injuries, historical samples, competition context or source freshness are missing or inconsistent.",
        "Live Match Strategies" to "Live conditions can change rapidly. Re-check clock, score, substitutions and verified match statistics; avoid rushed decisions based on a single event."
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (refreshMessage.isNotBlank()) RefreshStatusCard(refreshMessage, refreshIsError, onRefresh)
            Text("Educational guidance for interpreting predictions and uncertainty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            SectionHeader("AI Strategy Insights")
            if (loading && latestSpecialist == null && latest == null) {
                com.cndrih.aigaming.ShimmerSkeletonCard(lines = 4)
            } else {
                InfoCard(
                    title = "From your saved model data",
                    body = dynamicInsight,
                    icon = Icons.Rounded.AutoAwesome
                )
            }
        }
        if (specialistPredictions.isNotEmpty()) {
            item { SectionHeader("Recent AI model runs") }
            items(specialistPredictions.take(5), key = { it.id }) { run -> SpecialistRunCard(run) }
        }
        item { SectionHeader("Recommended Strategies") }
        items(strategies) { (title, body) ->
            InfoCard(title = title, body = body, icon = Icons.Rounded.Lightbulb)
        }
        item { SectionHeader("Risk Assessment") }
        item {
            InfoCard(
                "Lower relative uncertainty",
                "A larger, recent, comparable evidence sample with complete inputs and stable conditions. Lower relative uncertainty does not mean a likely win or guaranteed outcome.",
                Icons.Rounded.CheckCircle
            )
        }
        item {
            InfoCard(
                "Moderate uncertainty",
                "Some inputs are missing, the sample is limited, conditions may change or source freshness is mixed. Treat the model output as provisional.",
                Icons.Rounded.Tune
            )
        }
        item {
            InfoCard(
                "High uncertainty",
                "Sparse or stale history, unresolved participants, new lineups, volatile conditions or a model family that is not available for the selected category.",
                Icons.Rounded.Info
            )
        }
        item { SectionHeader("Strategy Example · Hypothetical") }
        item {
            ExampleCalculationCard()
        }
        item { SectionHeader("Responsible Betting") }
        item {
            InfoCard(
                "Keep it controlled",
                "Set money and time limits in advance. Never chase losses, borrow to bet, or make decisions when upset or under pressure. Betting always carries financial risk; the safest option is not to bet."
            )
        }
    }
}

@Composable
private fun ExampleCalculationCard() {
    val estimatedProbability = 0.60
    val decimalOdds = 1.90
    val impliedProbability = 1.0 / decimalOdds
    val edge = estimatedProbability - impliedProbability
    val stake = 10.0
    val grossReturn = stake * decimalOdds
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Example figures only — not live market data", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        CalculationRow("Estimated probability", pct(estimatedProbability))
        CalculationRow("Hypothetical decimal odds", String.format(Locale.getDefault(), "%.2f", decimalOdds))
        CalculationRow("Implied probability", pct(impliedProbability))
        CalculationRow("Difference before costs", String.format(Locale.getDefault(), "%+.1f pp", edge * 100.0))
        CalculationRow("Example stake", String.format(Locale.getDefault(), "%.2f units", stake))
        CalculationRow("Potential gross return", String.format(Locale.getDefault(), "%.2f units", grossReturn))
        Text(
            "The arithmetic does not account for margin, taxes, settlement rules or model error. A positive difference does not establish a real or repeatable advantage.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalculationRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatisticsScreen(
    modifier: Modifier,
    predictions: List<PredictionRecord>,
    specialistPredictions: List<SpecialistPredictionHistoryEntry>,
    loading: Boolean,
    refreshMessage: String,
    refreshIsError: Boolean,
    onRefresh: () -> Unit
) {
    var range by rememberSaveable { mutableStateOf("30 days") }
    val days = when (range) {
        "7 days" -> 7L
        "90 days" -> 90L
        "1 year" -> 365L
        else -> 30L
    }
    val cutoff = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
    val visible = predictions.filter { it.createdAtEpochMs >= cutoff }
    val settled = visible.filter { it.actualOutcome != null }
    val scored = settled.mapNotNull { record ->
        val actual = outcomeKey(record.actualOutcome?.name)
        if (actual == null) null else predictedOutcome(record).first to actual
    }
    val correct = scored.count { it.first == it.second }
    val incorrect = scored.size - correct
    val accuracy = if (scored.isEmpty()) null else correct.toDouble() / scored.size.toDouble()
    val totalRuns = visible.size + specialistPredictions.count { it.createdAtEpochMs >= cutoff }
    val bySport = specialistPredictions
        .filter { it.createdAtEpochMs >= cutoff }
        .groupingBy { it.sportId }
        .eachCount()
        .toMutableMap()
    if (visible.isNotEmpty()) bySport["football"] = (bySport["football"] ?: 0) + visible.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (refreshMessage.isNotBlank()) RefreshStatusCard(refreshMessage, refreshIsError, onRefresh)
            if (loading && visible.isEmpty() && specialistPredictions.isEmpty()) {
                com.cndrih.aigaming.ShimmerSkeletonCard(lines = 3)
            }
            Text("Prediction performance from AI model runs and real outcomes recorded on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("7 days", "30 days", "90 days", "1 year").forEach { option ->
                    FilterChip(selected = range == option, onClick = { range = option }, label = { Text(option) })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Model runs", totalRuns.toString(), Modifier.weight(1f))
                MetricCard("Settled", settled.size.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Correct", correct.toString(), Modifier.weight(1f))
                MetricCard("Incorrect", incorrect.toString(), Modifier.weight(1f))
            }
        }
        item {
            InfoCard(
                title = "Prediction accuracy",
                body = accuracy?.let { pct(it) + " across " + scored.size + " settled football outcomes." }
                    ?: "Not available. Accuracy appears only after real outcomes are recorded and matched to saved football predictions.",
                icon = Icons.Rounded.Analytics
            )
        }
        item {
            Text(
                "Confidence calibration and time-series accuracy require sufficient settled samples; no trend is fabricated when the sample is empty.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        item { SectionHeader("Performance by sport") }
        if (bySport.isEmpty()) {
            item { EmptyCard("No sport-level model history yet", "Sport breakdowns are built from locally saved specialist model runs and football scenarios.") }
        } else {
            items(bySport.entries.sortedByDescending { it.value }) { entry ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(SportRegistry.byId(entry.key)?.displayName ?: entry.key.replace('-', ' ').replaceFirstChar { it.uppercase() })
                    Text(entry.value.toString() + " runs", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modifier: Modifier,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    preferences: android.content.SharedPreferences,
    cacheStatus: String,
    onClearExpiredCache: () -> Unit,
    onAiSettingsSaved: () -> Unit
) {
    var automaticCacheClearing by remember { mutableStateOf(preferences.getBoolean("auto_cache_clearing", true)) }
    var liveNotifications by remember { mutableStateOf(preferences.getBoolean("notify_live", true)) }
    var predictionNotifications by remember { mutableStateOf(preferences.getBoolean("notify_predictions", true)) }
    var matchReminders by remember { mutableStateOf(preferences.getBoolean("notify_reminders", false)) }
    var cacheExpiry by remember { mutableIntStateOf(preferences.getInt("cache_expiry_hours", 6)) }
    var explanationStyle by remember { mutableStateOf(preferences.getString("explanation_style", "Balanced") ?: "Balanced") }
    var showAbout by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Appearance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM", "LIGHT", "DARK").forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text("Theme choice is saved on this device and applies across the redesigned screens.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Text("Data Preferences", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PreferenceSwitch("Automatic cache clearing", automaticCacheClearing) {
                    automaticCacheClearing = it
                    preferences.edit().putBoolean("auto_cache_clearing", it).apply()
                }
                Text("Cache expiry", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 6, 12, 24).forEach { hours ->
                        FilterChip(
                            selected = cacheExpiry == hours,
                            onClick = {
                                cacheExpiry = hours
                                preferences.edit().putInt("cache_expiry_hours", hours).apply()
                            },
                            label = { Text(hours.toString() + "h") }
                        )
                    }
                }
                Text("When enabled, fixture snapshots older than this duration are removed during app refresh. Saved prediction history is retained.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onClearExpiredCache) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Clear fixture cache")
                }
                if (cacheStatus.isNotBlank()) Text(cacheStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        item {
            Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreferenceSwitch("Live match updates", liveNotifications) {
                    liveNotifications = it
                    preferences.edit().putBoolean("notify_live", it).apply()
                }
                PreferenceSwitch("Prediction updates", predictionNotifications) {
                    predictionNotifications = it
                    preferences.edit().putBoolean("notify_predictions", it).apply()
                }
                PreferenceSwitch("Match reminders", matchReminders) {
                    matchReminders = it
                    preferences.edit().putBoolean("notify_reminders", it).apply()
                }
                Text("Notification preferences are saved locally. Delivery requires an enabled event scheduler and Android notification permission.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Text("AI Preferences", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Prediction explanation detail")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Concise", "Balanced", "Technical").forEach { style ->
                        FilterChip(
                            selected = explanationStyle == style,
                            onClick = {
                                explanationStyle = style
                                preferences.edit().putString("explanation_style", style).apply()
                            },
                            label = { Text(style) }
                        )
                    }
                }
                Text("Model explanations remain grounded in available inputs and cited research.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Text("AI Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            AiProviderSettingsCard(onSaved = onAiSettingsSaved)
        }
        item {
            Text("AI Research", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            InfoCard(
                title = "Teams and player research",
                body = "Explore the Sports tab for read-only team, squad and player research. Research results should retain source links and timestamps and respect website access restrictions.",
                icon = Icons.Rounded.AutoAwesome
            )
        }
        item {
            Text("Data & Privacy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            InfoCard(
                title = "Local prediction history",
                body = "Saved prediction scenarios and their outcomes remain on this device. Clearing expired fixture cache does not delete prediction history."
            )
            androidx.compose.material3.Button(
                onClick = { showAbout = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("About AIGaming")
            }
            Text("Privacy Policy and Terms of Service can be added here when the project publishes its official documents.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("AIGaming") },
            text = { Text("AIGaming provides sports data exploration, transparent statistical estimates and AI-assisted public-web research. Predictions are uncertain estimates, not guarantees.") },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } }
        )
    }
}

private fun providerProfileId(name: String): String =
    name.lowercase(Locale.US)
        .replace(Regex("[^a-z0-9._-]+"), "-")
        .trim('-', '.', '_')
        .take(64)
        .let { if (it.length < 2) "ai-provider" else it }

/**
 * Minimal OpenAI-compatible provider setup. API keys are never prefilled into the
 * text field and are stored through Android Keystore-backed profile storage.
 */
@Composable
private fun AiProviderSettingsCard(onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileStore = remember(context) {
        AiProviderProfileStore(context.applicationContext).also { store ->
            runCatching { store.ensureLegacyProfile() }
        }
    }
    var activeProfile by remember { mutableStateOf(profileStore.activeProfile()) }
    var providerName by rememberSaveable {
        mutableStateOf(activeProfile?.name ?: "OpenAI")
    }
    var endpoint by rememberSaveable {
        mutableStateOf(activeProfile?.baseUrl ?: "https://api.openai.com/v1")
    }
    // Keep the secret out of Android's saveable instance-state bundle.
    var apiKey by remember { mutableStateOf("") }
    var selectedModel by rememberSaveable {
        mutableStateOf(activeProfile?.model ?: AiModelCatalogClient.AUTOMATIC_MODEL_ID)
    }
    var models by remember { mutableStateOf(emptyList<String>()) }
    var hasSavedKey by remember {
        mutableStateOf(activeProfile?.let { profile ->
            runCatching { profileStore.apiKey(profile.id) }.getOrNull()?.isNotBlank() == true
        } ?: false)
    }
    var loadingModels by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }

    val modelCatalog = remember { AiModelCatalogClient() }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Connect one OpenAI-compatible provider. Its API key is encrypted on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = providerName,
                onValueChange = { providerName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Provider name") },
                placeholder = { Text("OpenAI") },
                singleLine = true
            )
            OutlinedTextField(
                value = endpoint,
                onValueChange = { endpoint = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("OpenAI-compatible Endpoint") },
                placeholder = { Text("https://api.openai.com/v1") },
                supportingText = { Text("Use the API base URL; model discovery uses its /models endpoint.") },
                singleLine = true
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("API key") },
                placeholder = {
                    Text(if (hasSavedKey) "Saved securely — enter a new key to replace it" else "Paste your API key")
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            if (hasSavedKey) {
                Text(
                    "An API key is already encrypted in Android Keystore storage.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text("Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Load the models published by your endpoint, then choose one or let AIGaming select automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedModel == AiModelCatalogClient.AUTOMATIC_MODEL_ID,
                    onClick = { selectedModel = AiModelCatalogClient.AUTOMATIC_MODEL_ID },
                    label = { Text("Automatic") },
                    leadingIcon = if (selectedModel == AiModelCatalogClient.AUTOMATIC_MODEL_ID) {
                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
                models.forEach { model ->
                    FilterChip(
                        selected = selectedModel == model,
                        onClick = { selectedModel = model },
                        label = { Text(model, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        scope.launch {
                            loadingModels = true
                            status = "Loading models from the endpoint…"
                            statusIsError = false
                            try {
                                val key = apiKey.trim().ifBlank {
                                    activeProfile?.let { profileStore.apiKey(it.id) }.orEmpty()
                                }
                                val loaded = modelCatalog.listModels(
                                    baseUrl = endpoint,
                                    apiKey = key
                                )
                                models = loaded
                                if (selectedModel != AiModelCatalogClient.AUTOMATIC_MODEL_ID &&
                                    loaded.none { it == selectedModel }
                                ) {
                                    selectedModel = AiModelCatalogClient.AUTOMATIC_MODEL_ID
                                }
                                status = "Loaded ${loaded.size} models. Choose one or keep Automatic."
                            } catch (error: Exception) {
                                status = error.message ?: "Could not load models."
                                statusIsError = true
                            } finally {
                                loadingModels = false
                            }
                        }
                    },
                    enabled = !loadingModels && !saving,
                    modifier = Modifier.weight(1f)
                ) {
                    if (loadingModels) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Load models")
                    }
                }
                androidx.compose.material3.Button(
                    onClick = {
                        scope.launch {
                            saving = true
                            statusIsError = false
                            try {
                                require(providerName.isNotBlank()) { "Enter a provider name." }
                                require(endpoint.isNotBlank()) { "Enter the OpenAI-compatible endpoint." }
                                modelCatalog.normalizeBaseUrl(endpoint)
                                val profileId = activeProfile?.id ?: providerProfileId(providerName)
                                val existingKey = activeProfile?.let { profileStore.apiKey(it.id) }
                                require(apiKey.isNotBlank() || !existingKey.isNullOrBlank()) {
                                    "Enter an API key before saving this provider."
                                }
                                val profile = AiProviderProfile(
                                    id = profileId,
                                    name = providerName.trim(),
                                    baseUrl = modelCatalog.normalizeBaseUrl(endpoint),
                                    model = selectedModel,
                                    apiKeyHeader = "Authorization",
                                    apiKeyPrefix = "Bearer "
                                )
                                withContext(Dispatchers.IO) {
                                    profileStore.saveProfile(
                                        profile = profile,
                                        apiKey = apiKey.trim().takeIf { it.isNotBlank() },
                                        activate = true
                                    )
                                }
                                activeProfile = profile
                                hasSavedKey = true
                                apiKey = ""
                                status = "AI provider settings saved securely. Refreshing sports data…"
                                statusIsError = false
                                onSaved()
                            } catch (error: Exception) {
                                status = error.message ?: "Could not save AI settings."
                                statusIsError = true
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving && !loadingModels,
                    modifier = Modifier.weight(1f)
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Save settings")
                    }
                }
            }
            if (status.isNotBlank()) {
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "Automatic mode fetches the model catalogue when AI research runs and selects a suitable text/chat model. The selected model and endpoint are saved locally; the API key is encrypted separately.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PreferenceSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MatchAnalysisScreen(
    modifier: Modifier,
    fixture: StoredSportsFixture?,
    prediction: PredictionRecord?,
    fixtureStore: SportsFixtureStore,
    onViewPredictions: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val home = fixture?.homeTeam ?: prediction?.input?.homeTeam.orEmpty()
    val away = fixture?.awayTeam ?: prediction?.input?.awayTeam.orEmpty()
    val quotes = remember(fixture?.providerId, fixture?.fixtureId) {
        if (fixture == null) emptyList() else runCatching {
            fixtureStore.oddsForFixture(fixture.providerId, fixture.fixtureId)
        }.getOrDefault(emptyList())
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(fixture?.competition ?: "Saved model scenario", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text(fixture?.status?.uppercase(Locale.getDefault()) ?: "MODEL RUN", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    TeamIdentity(home, Modifier.weight(1f))
                    Text("VS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TeamIdentity(away, Modifier.weight(1f))
                }
                if (fixture != null) {
                    Text(formatKickoff(fixture.startAtEpochMs), style = MaterialTheme.typography.bodyMedium)
                    Text("Source: " + fixture.providerName + " · Retrieved " + formatRetrieved(fixture.retrievedAtEpochMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (prediction != null) {
                    Text("Saved " + formatRetrieved(prediction.createdAtEpochMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            TabRow(selectedTabIndex = selectedTab) {
                listOf("Prediction", "Stats", "H2H", "Form").forEachIndexed { index, label ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(label) })
                }
            }
        }
        when (selectedTab) {
            0 -> {
                if (prediction == null) {
                    item {
                        EmptyCard(
                            title = "No model prediction is saved for this fixture",
                            body = "The participant names are available, but verified model inputs are still required. AIGaming will not invent expected goals, form, injuries or probabilities.",
                            action = "View Predictions",
                            onAction = onViewPredictions
                        )
                    }
                } else {
                    item {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Win Probability", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ProbabilityCell(home.ifBlank { "Home" }, prediction.result.homeWinProbability)
                                ProbabilityCell("Draw", prediction.result.drawProbability)
                                ProbabilityCell(away.ifBlank { "Away" }, prediction.result.awayWinProbability)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Text("Model pick", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            val best = predictedOutcome(prediction)
                            Text(
                                best.first + " · " + pct(best.second),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Model: " + prediction.result.modelName + " · Evidence: " + prediction.result.evidenceQuality.name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Text("Estimated probabilities are research baselines and may be uncalibrated. They are not guarantees.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        InfoCard(
                            title = "Key Insights",
                            body = "The highest estimated outcome is " + predictedOutcome(prediction).first.lowercase(Locale.getDefault()) +
                                ". The calculation used " + prediction.input.homeMatchesUsed + " home-team and " +
                                prediction.input.awayMatchesUsed + " away-team matches; source-data age was " +
                                prediction.input.dataAgeMinutes + " minutes.",
                            icon = Icons.Rounded.TrendingUp
                        )
                    }
                    item {
                        androidx.compose.material3.Button(onClick = onViewPredictions, modifier = Modifier.fillMaxWidth()) {
                            Text("View saved predictions")
                        }
                    }
                }
                if (quotes.isNotEmpty()) {
                    item { SectionHeader("Available sourced prices") }
                    items(quotes) { quote ->
                        CalculationRow(quote.market + " · " + quote.selection, String.format(Locale.getDefault(), "%.2f", quote.decimalOdds))
                        Text(quote.bookmaker + " · Observed " + formatRetrieved(quote.observedAtEpochMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            1 -> {
                item {
                    if (prediction == null) {
                        EmptyCard("No verified statistics attached", "Match statistics are shown only when they are part of a saved model input or sourced event record.")
                    } else {
                        InfoCard(
                            title = "Model input summary",
                            body = "Home expected goals: " + prediction.input.homeExpectedGoals +
                                " · Away expected goals: " + prediction.input.awayExpectedGoals +
                                " · Home sample: " + prediction.input.homeMatchesUsed +
                                " · Away sample: " + prediction.input.awayMatchesUsed +
                                " · Data age: " + prediction.input.dataAgeMinutes + " minutes."
                        )
                    }
                }
            }
            2 -> item {
                EmptyCard("Head-to-head data unavailable", "No verified head-to-head history is attached to this fixture. No past meetings are generated or inferred.")
            }
            else -> item {
                EmptyCard("Recent form unavailable", "Recent results, home/away trends and player availability require a dated, verified source dataset.")
            }
        }
    }
}

@Composable
private fun ProbabilityCell(label: String, probability: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        CircularProgressIndicator(
            progress = { probability.toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.size(68.dp),
            strokeWidth = 7.dp,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(pct(probability), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FixtureMiniCard(
    fixture: StoredSportsFixture,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (isLive(fixture.status)) "LIVE" else "FEATURED", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text(fixture.homeTeam, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("vs " + fixture.awayTeam, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatKickoff(fixture.startAtEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FixtureCard(fixture: StoredSportsFixture, onClick: () -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(fixture.competition, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(if (isLive(fixture.status)) "LIVE" else fixture.status.uppercase(Locale.getDefault()), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamIdentity(fixture.homeTeam, Modifier.weight(1f))
                Text("vs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TeamIdentity(fixture.awayTeam, Modifier.weight(1f))
                Icon(Icons.Rounded.ChevronRight, contentDescription = "View match analysis", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatKickoff(fixture.startAtEpochMs), style = MaterialTheme.typography.bodySmall)
                Text(
                    if (fixture.oddsCount > 0) fixture.oddsCount.toString() + " sourced prices" else "No odds retrieved",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            fixture.sourceUrls.take(2).forEach { sourceUrl ->
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sourceUrl)))
                        }
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        "Source · " + sourceUrl.substringAfter("://").substringBefore('/').removePrefix("www."),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamIdentity(name: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString(""),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
        Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SportCategoryTile(sport: SportDefinition, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(sportIcon(sport.id), contentDescription = sport.displayName, modifier = Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(5.dp))
        Text(sport.displayName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SportRowCard(
    sport: SportDefinition,
    liveCount: Int,
    upcomingCount: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(sportIcon(sport.id), contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(sport.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Live " + liveCount + " · Upcoming " + upcomingCount, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun sportIcon(id: String): ImageVector = when (id) {
    "football", "uefa-champions-league" -> Icons.Rounded.SportsSoccer
    "basketball" -> Icons.Rounded.SportsBasketball
    "tennis", "table-tennis" -> Icons.Rounded.SportsTennis
    else -> Icons.Rounded.Sports
}

@Composable
private fun PredictionRecordCard(record: PredictionRecord, onClick: () -> Unit) {
    val best = predictedOutcome(record)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MODEL PREDICTION", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(pct(best.second), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(record.input.homeTeam + " vs " + record.input.awayTeam, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Highest estimate: " + best.first + " · " + record.result.modelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(
                progress = { best.second.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text("Saved " + formatRetrieved(record.createdAtEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SpecialistRunCard(item: SpecialistPredictionHistoryEntry) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(SportRegistry.byId(item.sportId)?.displayName ?: item.sportId, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Text("Saved " + formatRetrieved(item.createdAtEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (action != null) {
            TextButton(onClick = onAction) {
                Text(action, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun EmptyCard(
    title: String,
    body: String,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) {
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
    icon: ImageVector? = null
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}
