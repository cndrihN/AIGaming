package com.cndrih.aigaming

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cndrih.aigaming.domain.BettingStrategy
import com.cndrih.aigaming.domain.MainTab
import com.cndrih.aigaming.domain.Sport
import com.cndrih.aigaming.domain.StrategyLibrary
import com.cndrih.aigaming.domain.summarizePredictions
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.cndrih.aigaming.data.OpenAiCompatibleProviderClient
import com.cndrih.aigaming.data.SecureProviderKeyStore
import com.cndrih.aigaming.data.SportsDataConfigStore
import com.cndrih.aigaming.data.SportsDataRepository
import com.cndrih.aigaming.data.SportsEventsDatabase
import com.cndrih.aigaming.data.RoomSportsDataStore
import com.cndrih.aigaming.data.SportsEventEntity
import com.cndrih.aigaming.data.PredictionAutoProcessor
import com.cndrih.aigaming.ui.LiveSportsEventDetailsScreen
import com.cndrih.aigaming.ui.LiveSportsEventCard
import com.cndrih.aigaming.ui.SportsDataProviderSettingsCard
import com.cndrih.aigaming.ui.AiAnalysisSkeletonList
import com.cndrih.aigaming.ui.ProviderModelsSkeleton
import java.util.concurrent.Executors
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.ExperimentalMaterial3Api

private val AppBlack = Color(0xFFF6F7F9)
private val CardDark = Color(0xFFFFFFFF)
private val CardRaised = Color(0xFFF0F2F4)
private val BottomBarDark = Color(0xFFFFFFFF)
private val AccentGreen = Color(0xFF218A49)
private val AccentGreenDark = Color(0xFF176B37)
private val MainText = Color(0xFF20252B)
private val MutedText = Color(0xFF667085)
private val DividerDark = Color(0xFFE3E7EB)
private val WarningYellow = Color(0xFF9A6700)
private val ErrorRed = Color(0xFFC62828)
private val OnAccent = Color(0xFF102619)
private val ChipSelected = Color(0xFF343A40)
private val ChipUnselected = Color(0xFFE8EAED)
private val ChipText = Color(0xFF343A40)
private val ProviderExecutor = Executors.newSingleThreadExecutor()
private val MainThreadHandler = Handler(Looper.getMainLooper())

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = true

        setContent {
            AISportsTheme {
                SportsApp()
            }
        }
    }
}

@Composable
private fun AISportsTheme(content: @Composable () -> Unit) {
    val scheme = androidx.compose.material3.lightColorScheme(
        primary = AccentGreen,
        onPrimary = OnAccent,
        secondary = AccentGreenDark,
        onSecondary = OnAccent,
        background = AppBlack,
        onBackground = MainText,
        surface = CardDark,
        onSurface = MainText,
        surfaceVariant = CardRaised,
        onSurfaceVariant = MutedText,
        outline = DividerDark,
        error = ErrorRed
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SportsApp() {
    val context = LocalContext.current
    val database = remember(context) { SportsEventsDatabase.get(context) }
    val dataStore = remember(database) { RoomSportsDataStore(database) }
    val liveEvents by remember(dataStore) { dataStore.observeEvents() }
        .collectAsState(initial = emptyList())

    var activeTabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    var selectedSportName by rememberSaveable { mutableStateOf(Sport.ALL.name) }
    var sortMode by rememberSaveable { mutableStateOf("Soonest") }
    var selectedLiveEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var isLoadingLiveEvents by rememberSaveable { mutableStateOf(true) }
    var isRefreshingLiveData by rememberSaveable { mutableStateOf(false) }
    var liveDataStatus by rememberSaveable { mutableStateOf("Loading saved event data…") }
    var liveDataIsError by rememberSaveable { mutableStateOf(false) }
    val stateHolder = rememberSaveableStateHolder()
    val scheduledPredictionIds = remember { ConcurrentHashMap.newKeySet<String>() }

    val selectedSport = Sport.entries.firstOrNull { it.name == selectedSportName } ?: Sport.ALL
    val activeTab = MainTab.entries.firstOrNull { it.name == activeTabName } ?: MainTab.HOME
    val selectedLiveEvent = liveEvents.firstOrNull { it.eventId == selectedLiveEventId }
    val sortedLiveEvents = remember(liveEvents, sortMode) {
        if (sortMode == "Latest") liveEvents.sortedByDescending { it.eventTime }
        else liveEvents.sortedBy { it.eventTime }
    }

    LaunchedEffect(dataStore) {
        withContext(Dispatchers.IO) {
            dataStore.resetInterruptedAnalysis()
        }

        var lastSportsRefresh = 0L
        var lastConfigUpdatedAt = 0L
        val refreshIntervalMs = 15 * 60 * 1000L
        val predictionSemaphore = Semaphore(2)

        while (isActive) {
            val now = System.currentTimeMillis()
            val currentConfigUpdatedAt = withContext(Dispatchers.IO) {
                SportsDataConfigStore.lastUpdatedAt(context)
            }
            if (now - lastSportsRefresh >= refreshIntervalMs ||
                currentConfigUpdatedAt > lastConfigUpdatedAt
            ) {
                val sportsConfig = withContext(Dispatchers.IO) {
                    SportsDataConfigStore.load(context)
                }
                if (sportsConfig.hasAnyProvider) {
                    isRefreshingLiveData = true
                    liveDataStatus = "Fetching fixtures, racecards and current event data…"
                    liveDataIsError = false
                    try {
                        val refresh = withContext(Dispatchers.IO) {
                            SportsDataRepository.refreshToday(sportsConfig)
                        }
                        withContext(Dispatchers.IO) {
                            dataStore.sync(refresh)
                        }
                        liveDataStatus = refresh.sourceMessages.joinToString("  •  ")
                        liveDataIsError = refresh.successfulSources.isEmpty()
                    } catch (error: Exception) {
                        liveDataStatus = error.message ?: "Unable to refresh sports data. Saved events remain available."
                        liveDataIsError = true
                    } finally {
                        isRefreshingLiveData = false
                        isLoadingLiveEvents = false
                    }
                } else {
                    liveDataStatus = "Configure one or more sports-data feeds in Settings. Saved events will remain available."
                    liveDataIsError = false
                    isLoadingLiveEvents = false
                }
                lastSportsRefresh = System.currentTimeMillis()
                lastConfigUpdatedAt = currentConfigUpdatedAt
            }

            // The events are already persisted and visible. Analyse them without user actions.
            val storedEvents = withContext(Dispatchers.IO) { dataStore.getEvents() }
            val checkTime = System.currentTimeMillis()
            storedEvents.forEach { event ->
                val needsAnalysis =
                    event.predictionStatus == com.cndrih.aigaming.data.PredictionState.PENDING ||
                    event.predictionStatus == com.cndrih.aigaming.data.PredictionState.WAITING_FOR_PROVIDER ||
                    (event.predictionStatus == com.cndrih.aigaming.data.PredictionState.READY &&
                        (event.predictionJson == null || event.predictionExpiresAt <= checkTime)) ||
                    (event.predictionStatus == com.cndrih.aigaming.data.PredictionState.FAILED &&
                        event.predictionExpiresAt <= checkTime)
                if (needsAnalysis && scheduledPredictionIds.add(event.eventId)) {
                    launch(Dispatchers.IO) {
                        try {
                            predictionSemaphore.withPermit {
                                PredictionAutoProcessor.process(
                                    context = context,
                                    store = dataStore,
                                    eventSnapshot = event
                                )
                            }
                        } finally {
                            scheduledPredictionIds.remove(event.eventId)
                        }
                    }
                }
            }

            if (isLoadingLiveEvents) isLoadingLiveEvents = false
            delay(60 * 1000L)
        }
    }

    BackHandler(
        enabled = selectedLiveEventId != null || showNotifications || showFilterSheet
    ) {
        when {
            showFilterSheet -> showFilterSheet = false
            showNotifications -> showNotifications = false
            selectedLiveEventId != null -> selectedLiveEventId = null
        }
    }

    Scaffold(
        containerColor = AppBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (selectedLiveEvent == null) {
                NavigationBar(
                    containerColor = BottomBarDark,
                    contentColor = MainText,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MainTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                MainTab.HOME -> Icons.Outlined.Home
                                MainTab.STATS -> Icons.Outlined.BarChart
                                MainTab.STRATEGIES -> Icons.Outlined.Lightbulb
                                MainTab.SETTINGS -> Icons.Outlined.Settings
                            }
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier.weight(1f).height(64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) AccentGreen.copy(alpha = 0.13f)
                                            else Color.Transparent
                                        )
                                        .clickable { activeTabName = tab.name }
                                        .padding(
                                            horizontal = if (selected) 7.dp else 12.dp,
                                            vertical = 9.dp
                                        ),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.Icon(
                                        icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) AccentGreen else MutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (selected) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            tab.label,
                                            color = AccentGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AppBlack)
        ) {
            when {
                selectedLiveEvent != null -> {
                    LiveSportsEventDetailsScreen(
                        entity = selectedLiveEvent,
                        onBack = { selectedLiveEventId = null }
                    )
                }
                else -> {
                    stateHolder.SaveableStateProvider(activeTab.name) {
                        when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                selectedSport = selectedSport,
                                onSportSelected = { selectedSportName = it.name },
                                onFilter = { showFilterSheet = true },
                                onNotifications = { showNotifications = true },
                                liveEvents = sortedLiveEvents,
                                isLoadingLiveEvents = isLoadingLiveEvents,
                                isRefreshingLiveData = isRefreshingLiveData,
                                liveDataStatus = liveDataStatus,
                                liveDataIsError = liveDataIsError,
                                onOpenLiveEvent = { selectedLiveEventId = it }
                            )
                            MainTab.STATS -> StatsScreen()
                            MainTab.STRATEGIES -> StrategiesScreen()
                            MainTab.SETTINGS -> SettingsScreen()
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = CardRaised,
            icon = { androidx.compose.material3.Icon(Icons.Outlined.Notifications, null, tint = AccentGreen) },
            title = { Text("Notifications", color = MainText) },
            text = { Text("You're all caught up. Event alerts will appear here after a verified sports data provider is connected.", color = MutedText) },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) { Text("Got it", color = AccentGreen) }
            }
        )
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardDark,
            dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle(color = MutedText) }
        ) {
            FilterSheet(
                selectedSport = selectedSport,
                sortMode = sortMode,
                onSportSelected = { selectedSportName = it.name },
                onSortSelected = { sortMode = it },
                onApply = { showFilterSheet = false }
            )
        }
    }


}

@Composable
private fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = leadingIcon,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ChipUnselected,
            labelColor = ChipText,
            iconColor = ChipText,
            selectedContainerColor = ChipSelected,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
            selectedTrailingIconColor = Color.White
        ),
        border = null
    )
}

@Composable
private fun HomeScreen(
    selectedSport: Sport,
    onSportSelected: (Sport) -> Unit,
    onFilter: () -> Unit,
    onNotifications: () -> Unit,
    liveEvents: List<SportsEventEntity>,
    isLoadingLiveEvents: Boolean,
    isRefreshingLiveData: Boolean,
    liveDataStatus: String,
    liveDataIsError: Boolean,
    onOpenLiveEvent: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 18.dp)) {
        AppTopBar(onNotifications = onNotifications)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sports overview", color = MainText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Fixtures and racecards from connected data sources", color = MutedText, fontSize = 12.sp)
            }
            androidx.compose.material3.IconButton(onClick = onFilter) {
                androidx.compose.material3.Icon(Icons.Outlined.Tune, contentDescription = "Filter events", tint = AccentGreen)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Live fixtures & racecards", color = MainText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Provider data · automatic AI analysis", color = MutedText, fontSize = 10.sp)
            }
            Surface(shape = CircleShape, color = AccentGreen.copy(alpha = 0.13f)) {
                Text(if (isRefreshingLiveData) "SYNCING" else "LIVE DATA", color = AccentGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(9.dp))
        if (isLoadingLiveEvents && liveEvents.isEmpty()) {
            AiAnalysisSkeletonList()
        } else if (liveEvents.isEmpty()) {
            EmptyStateCard("No provider events available",
                "Connect an authorised live fixtures or racecard provider in Settings. Only actual events returned by configured data sources are displayed.")
        } else {
            val displayedEvents = liveEvents.filter { selectedSport == Sport.ALL || it.sportName == selectedSport.name }
            if (displayedEvents.isEmpty()) {
                EmptyStateCard("No events for this sport", "Choose another sport or wait for the next provider refresh.")
            } else displayedEvents.take(50).forEach { event ->
                LiveSportsEventCard(entity = event, onOpen = { onOpenLiveEvent(event.eventId) })
                Spacer(Modifier.height(10.dp))
            }
        }
        if (liveDataStatus.isNotBlank()) {
            Text(liveDataStatus, color = if (liveDataIsError) ErrorRed else MutedText, fontSize = 9.sp, lineHeight = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp))
        }
        Spacer(Modifier.height(16.dp))
        SectionHeading("Filter by sport", "Connected provider events")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Sport.entries) { sport ->
                AppFilterChip(selected = selectedSport == sport, onClick = { onSportSelected(sport) },
                    label = { Text(if (sport == Sport.ALL) "All" else sport.label) },
                    leadingIcon = { SportGlyph(sport, size = 15.dp) })
            }
        }
        Spacer(Modifier.height(18.dp))
        ResponsibleFooter()
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AppTopBar(onNotifications: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(AccentGreen.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(27.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("AI Sports", color = MainText, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("PREDICTIONS", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.1.sp)
        }
        androidx.compose.material3.IconButton(onClick = onNotifications) {
            androidx.compose.material3.Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = MainText)
        }
    }
}

@Composable
private fun SportGlyph(sport: Sport, size: androidx.compose.ui.unit.Dp = 20.dp) {
    val icon = when (sport) {
        Sport.ALL -> Icons.Outlined.Tune
        Sport.HORSE_RACING -> Icons.Outlined.EmojiEvents
        Sport.HOUND_RACING -> Icons.Outlined.Pets
        Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION -> Icons.Outlined.Sports
        Sport.FOOTBALL -> Icons.Outlined.SportsSoccer
    }
    androidx.compose.material3.Icon(
        imageVector = icon,
        contentDescription = sport.label,
        tint = AccentGreen,
        modifier = Modifier.size(size)
    )
}

@Composable
private fun StatsScreen() {
    val summary = remember { summarizePredictions(emptyList()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 18.dp)) {
        ScreenHeading("Stats & Analytics", "Track verified prediction outcomes")
        Spacer(Modifier.height(14.dp))
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            AppFilterChip(selected = true, onClick = {}, label = { Text("All sports") })
            AppFilterChip(selected = false, onClick = {}, label = { Text("30 days") })
            AppFilterChip(selected = false, onClick = {}, label = { Text("3 months") })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Accuracy", summary.accuracyPercent?.let { String.format("%.1f%%", it) } ?: "—", "Verified settled results", Modifier.weight(1f))
            StatTile("Total", summary.total.toString(), "Recorded predictions", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Correct", summary.correct.toString(), "Settled wins", Modifier.weight(1f))
            StatTile("Incorrect", summary.incorrect.toString(), "Settled losses", Modifier.weight(1f))
            StatTile("Pending", summary.pending.toString(), "Awaiting outcome", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        SectionHeading("Prediction accuracy", "Historical results only")
        EmptyChartCard("No verified results yet", "Accuracy and trend charts will populate after prediction outcomes are recorded. Only recorded and settled outcomes are used to calculate accuracy.")
        Spacer(Modifier.height(15.dp))
        SectionHeading("Performance by sport", "Verified outcomes only")
        Sport.entries.filter { it != Sport.ALL }.forEach { sport ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
                Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    SportGlyph(sport, size = 23.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(sport.label, color = MainText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text("No results", color = MutedText, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ResponsibleFooter()
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun StatTile(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(17.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = MutedText, fontSize = 10.sp)
            Text(value, color = MainText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MutedText, fontSize = 9.sp, lineHeight = 12.sp)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (value == "—" || value == "0") 0f else 0.3f },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = AccentGreen,
                trackColor = DividerDark
            )
        }
    }
}

@Composable
private fun EmptyChartCard(title: String, message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(19.dp),
        modifier = Modifier.fillMaxWidth()
    ,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Icon(Icons.Outlined.BarChart, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, color = MainText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(message, color = MutedText, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun StrategiesScreen() {
    var selectedSportName by rememberSaveable { mutableStateOf(Sport.ALL.name) }
    val selectedSport = Sport.entries.firstOrNull { it.name == selectedSportName } ?: Sport.ALL
    val strategies = StrategyLibrary.all.filter { selectedSport == Sport.ALL || selectedSport in it.sports }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 18.dp)) {
        ScreenHeading("Betting Strategies", "Learn markets, odds and risk management")
        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEDF7F0)), shape = RoundedCornerShape(19.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            Column(Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = WarningYellow, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("Strategy of the day", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Understand value before considering a market", color = MainText, fontSize = 12.sp)
                    }
                }
                Text(
                    "A higher chance of winning does not automatically mean a good price. Compare estimated probability with implied probability, and always include the bookmaker margin.",
                    color = MutedText, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        SectionHeading("Choose a sport", "Sport-specific learning")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Sport.entries) { sport ->
                AppFilterChip(
                    selected = selectedSport == sport,
                    onClick = { selectedSportName = sport.name },
                    label = { Text(if (sport == Sport.ALL) "All" else sport.label) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionHeading("Explore strategies", strategies.size.toString() + " topics")
        strategies.forEach { strategy ->
            StrategyCard(strategy)
        }
        Spacer(Modifier.height(10.dp))
        ResponsibleFooter()
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun StrategyCard(strategy: BettingStrategy) {
    var expanded by rememberSaveable(strategy.title) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(strategy.title, color = MainText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(strategy.market + "  ·  " + strategy.risk + " risk", color = AccentGreen, fontSize = 10.sp)
                    Text(strategy.summary, color = MutedText, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 5.dp))
                }
                androidx.compose.material3.Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse strategy" else "Expand strategy",
                    tint = AccentGreen
                )
            }
            if (expanded) {
                Divider(color = DividerDark)
                Column(Modifier.padding(14.dp)) {
                    Text("Example", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(strategy.example, color = MainText, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                    strategy.detail.forEach { point ->
                        Row(Modifier.padding(bottom = 7.dp), verticalAlignment = Alignment.Top) {
                            androidx.compose.material3.Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(point, color = MutedText, fontSize = 11.sp, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("ai_sports_preferences", Context.MODE_PRIVATE) }
    var aiInsights by rememberSaveable { mutableStateOf(prefs.getBoolean("ai_insights", true)) }
    var notifications by rememberSaveable { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var reminders by rememberSaveable { mutableStateOf(prefs.getBoolean("reminders", false)) }
    var detailedAnalysis by rememberSaveable { mutableStateOf(prefs.getBoolean("detailed_analysis", true)) }
    var statisticalInsights by rememberSaveable { mutableStateOf(prefs.getBoolean("statistical_insights", true)) }
    var minimumConfidence by rememberSaveable { mutableStateOf(prefs.getFloat("minimum_confidence", 60f)) }
    var defaultSport by rememberSaveable { mutableStateOf(prefs.getString("default_sport", Sport.ALL.name) ?: Sport.ALL.name) }

    fun saveBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 18.dp)) {
        ScreenHeading("Settings", "Personalise your sports analysis")
        Spacer(Modifier.height(18.dp))
        SettingsGroupTitle("APP PREFERENCES")
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            SettingSwitchRow("Enable AI insights", "Show available analysis summaries", aiInsights) {
                aiInsights = it
                saveBoolean("ai_insights", it)
            }
            Divider(color = DividerDark)
            SettingSwitchRow("Prediction notifications", "Receive prediction update alerts", notifications) {
                notifications = it
                saveBoolean("notifications", it)
            }
            Divider(color = DividerDark)
            SettingSwitchRow("Event reminders", "Remind me before selected events", reminders) {
                reminders = it
                saveBoolean("reminders", it)
            }
            Divider(color = DividerDark)
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Light mode", color = MainText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Always enabled", color = MutedText, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        SettingsGroupTitle("OPENAI-COMPATIBLE AI PROVIDER")
        ProviderSettingsCard()
        Spacer(Modifier.height(18.dp))
        SettingsGroupTitle("LIVE SPORTS DATA & WEB RESEARCH")
        SportsDataProviderSettingsCard()
        Spacer(Modifier.height(18.dp))
        SettingsGroupTitle("PREDICTION PREFERENCES")
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            SettingSwitchRow("Detailed AI analysis", "Show expanded reasoning sections", detailedAnalysis) {
                detailedAnalysis = it
                saveBoolean("detailed_analysis", it)
            }
            Divider(color = DividerDark)
            SettingSwitchRow("Statistical insights", "Show available event statistics", statisticalInsights) {
                statisticalInsights = it
                saveBoolean("statistical_insights", it)
            }
            Divider(color = DividerDark)
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Minimum AI confidence", color = MainText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(minimumConfidence.toInt().toString() + "%", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = minimumConfidence,
                    onValueChange = {
                        minimumConfidence = it
                        prefs.edit().putFloat("minimum_confidence", it).apply()
                    },
                    valueRange = 50f..95f
                )
                Text("A display filter only. It does not change model accuracy.", color = MutedText, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        SettingsGroupTitle("DEFAULT SPORT")
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            Column(Modifier.padding(13.dp)) {
                Sport.entries.forEach { sport ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            defaultSport = sport.name
                            prefs.edit().putString("default_sport", sport.name).apply()
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SportGlyph(sport, size = 19.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(if (sport == Sport.ALL) "All sports" else sport.label, color = MainText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        RadioButton(selected = defaultSport == sport.name, onClick = {
                            defaultSport = sport.name
                            prefs.edit().putString("default_sport", sport.name).apply()
                        })
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        SettingsGroupTitle("ABOUT & SUPPORT")
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            AboutRow("App version", "1.0.0")
            Divider(color = DividerDark)
            AboutRow("Privacy policy", "Add your published policy URL")
            Divider(color = DividerDark)
            AboutRow("Terms of service", "Add your published terms URL")
            Divider(color = DividerDark)
            AboutRow("Responsible gambling", "Limits, support and safer play")
            Divider(color = DividerDark)
            AboutRow("Contact & support", "Support details not configured")
        }
        Spacer(Modifier.height(18.dp))
        ResponsibleFooter()
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ProviderSettingsCard() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("ai_sports_provider", Context.MODE_PRIVATE) }
    var providerName by rememberSaveable { mutableStateOf(prefs.getString("provider_name", "OpenAI") ?: "OpenAI") }
    var endpoint by rememberSaveable { mutableStateOf(prefs.getString("endpoint", "https://api.openai.com/v1") ?: "https://api.openai.com/v1") }
    var apiKey by remember { mutableStateOf(SecureProviderKeyStore.read(context).orEmpty()) }
    var autoSelect by rememberSaveable { mutableStateOf(prefs.getBoolean("auto_select_model", true)) }
    var selectedModel by rememberSaveable { mutableStateOf(prefs.getString("selected_model", "") ?: "") }
    var models by rememberSaveable {
        mutableStateOf(prefs.getString("available_models", "").orEmpty().lineSequence().filter { it.isNotBlank() }.toList())
    }
    var fetching by rememberSaveable { mutableStateOf(false) }
    var showModelPicker by rememberSaveable { mutableStateOf(false) }
    var statusMessage by rememberSaveable { mutableStateOf("Fetch available models from your provider's OpenAI-compatible /models endpoint.") }
    var statusIsError by rememberSaveable { mutableStateOf(false) }

    fun saveProvider() {
        prefs.edit()
            .putString("provider_name", providerName.trim())
            .putString("endpoint", endpoint.trim().trimEnd('/'))
            .putBoolean("auto_select_model", autoSelect)
            .putString("selected_model", selectedModel)
            .apply()
        if (apiKey.isNotBlank()) SecureProviderKeyStore.save(context, apiKey.trim())
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(19.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("AI provider connection", color = MainText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Configure the model that will analyse sports data", color = MutedText, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(13.dp))
            ProviderTextField(providerName, { providerName = it }, "Provider name", "OpenAI, OpenRouter, gateway…")
            Spacer(Modifier.height(9.dp))
            ProviderTextField(endpoint, { endpoint = it }, "API base endpoint", "https://api.openai.com/v1")
            Spacer(Modifier.height(9.dp))
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("API key") },
                placeholder = { Text("Enter provider API key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MainText,
                    unfocusedTextColor = MainText,
                    focusedBorderColor = AccentGreen,
                    unfocusedBorderColor = DividerDark,
                    focusedLabelColor = AccentGreen,
                    unfocusedLabelColor = MutedText,
                    cursorColor = AccentGreen
                )
            )
            Text(
                "Encrypted with Android Keystore on this device. The key is not stored in source code.",
                color = MutedText, fontSize = 10.sp, lineHeight = 14.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Auto-select model", color = MainText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Use the first model returned by the provider", color = MutedText, fontSize = 10.sp)
                }
                Switch(
                    checked = autoSelect,
                    onCheckedChange = {
                        autoSelect = it
                        if (it && models.isNotEmpty()) {
                            selectedModel = models.first()
                            prefs.edit().putString("selected_model", selectedModel).apply()
                        }
                        prefs.edit().putBoolean("auto_select_model", it).apply()
                    }
                )
            }
            if (!autoSelect) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showModelPicker = true },
                    enabled = models.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AccentGreen)
                ) {
                    Text(
                        if (selectedModel.isBlank()) "Select a fetched model" else selectedModel,
                        color = AccentGreen, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    if (selectedModel.isBlank()) "No model selected yet" else "Selected model: $selectedModel",
                    color = AccentGreen, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (fetching) {
                Spacer(Modifier.height(9.dp))
                ProviderModelsSkeleton()
            }
            if (models.isNotEmpty()) {
                Text("${models.size} model(s) fetched from provider", color = MutedText, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    onClick = {
                        saveProvider()
                        statusMessage = "Provider settings saved."
                        statusIsError = false
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = AppBlack)
                ) { Text("Save provider", fontWeight = FontWeight.Bold, fontSize = 11.sp) }

                OutlinedButton(
                    onClick = {
                        val base = endpoint.trim().trimEnd('/')
                        val key = apiKey.trim()
                        saveProvider()
                        if (providerName.isBlank() || base.isBlank() || key.isBlank()) {
                            statusMessage = "Enter a provider name, endpoint and API key first."
                            statusIsError = true
                        } else {
                            fetching = true
                            statusMessage = "Fetching available models…"
                            statusIsError = false
                            ProviderExecutor.execute {
                                try {
                                    val fetched = OpenAiCompatibleProviderClient.fetchModels(base, key)
                                    MainThreadHandler.post {
                                        models = fetched
                                        prefs.edit().putString("available_models", fetched.joinToString("\n")).apply()
                                        if (autoSelect && fetched.isNotEmpty()) {
                                            selectedModel = fetched.first()
                                            prefs.edit().putString("selected_model", selectedModel).apply()
                                        } else if (selectedModel !in fetched) {
                                            selectedModel = ""
                                            prefs.edit().putString("selected_model", "").apply()
                                        }
                                        fetching = false
                                        statusMessage = if (fetched.isEmpty()) "Provider returned no model IDs." else "Fetched ${fetched.size} model(s) successfully."
                                        statusIsError = false
                                    }
                                } catch (error: Exception) {
                                    MainThreadHandler.post {
                                        fetching = false
                                        statusMessage = error.message ?: "Unable to fetch models."
                                        statusIsError = true
                                    }
                                }
                            }
                        }
                    },
                    enabled = !fetching,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, AccentGreen)
                ) {
                    if (fetching) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = AccentGreen, strokeWidth = 2.dp)
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(if (fetching) "Fetching…" else "Fetch models", color = AccentGreen, fontSize = 11.sp)
                }
            }
            Text(statusMessage, color = if (statusIsError) ErrorRed else MutedText, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 10.dp))
            TextButton(
                onClick = {
                    SecureProviderKeyStore.clear(context)
                    apiKey = ""
                    statusMessage = "Saved API key removed from this device."
                    statusIsError = false
                },
                modifier = Modifier.align(Alignment.End)
            ) { Text("Clear saved API key", color = MutedText, fontSize = 10.sp) }
        }
    }

    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            containerColor = CardRaised,
            title = { Text("Choose provider model", color = MainText, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.height(320.dp).verticalScroll(rememberScrollState()).statusBarsPadding()) {
                    models.forEach { model ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selectedModel = model
                                prefs.edit().putString("selected_model", model).apply()
                                showModelPicker = false
                            }.padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedModel == model, onClick = {
                                selectedModel = model
                                prefs.edit().putString("selected_model", model).apply()
                                showModelPicker = false
                            })
                            Text(model, color = MainText, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) { Text("Close", color = AccentGreen) }
            }
        )
    }
}

@Composable
private fun ProviderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MainText,
            unfocusedTextColor = MainText,
            focusedBorderColor = AccentGreen,
            unfocusedBorderColor = DividerDark,
            focusedLabelColor = AccentGreen,
            unfocusedLabelColor = MutedText,
            cursorColor = AccentGreen
        )
    )
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MainText, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(subtitle, color = MutedText, fontSize = 10.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AboutRow(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MainText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MutedText, fontSize = 10.sp)
        }
        Text("›", color = MutedText, fontSize = 20.sp)
    }
}

@Composable
private fun FilterSheet(
    selectedSport: Sport,
    sortMode: String,
    onSportSelected: (Sport) -> Unit,
    onSortSelected: (String) -> Unit,
    onApply: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 25.dp)) {
        Text("Filter events", color = MainText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Text("SPORT", color = MutedText, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Sport.entries.forEach { sport ->
            Row(Modifier.fillMaxWidth().clickable { onSportSelected(sport) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                SportGlyph(sport, size = 20.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (sport == Sport.ALL) "All sports" else sport.label, color = MainText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                RadioButton(selected = selectedSport == sport, onClick = { onSportSelected(sport) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("SORT BY", color = MutedText, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        listOf("Soonest", "Latest").forEach { option ->
            Row(Modifier.fillMaxWidth().clickable { onSortSelected(option) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(option, color = MainText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                RadioButton(selected = sortMode == option, onClick = { onSortSelected(option) })
            }
        }
        Button(
            onClick = onApply,
            modifier = Modifier.fillMaxWidth().height(49.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = AppBlack)
        ) { Text("Apply filters", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun ScreenHeading(title: String, subtitle: String) {
    Column(Modifier.padding(top = 20.dp, bottom = 6.dp)) {
        Text(title, color = MainText, fontWeight = FontWeight.Bold, fontSize = 23.sp)
        Text(subtitle, color = MutedText, fontSize = 12.sp)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = MainText, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(subtitle, color = MutedText, fontSize = 10.sp)
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(text, color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 8.dp, start = 2.dp))
}

@Composable
private fun EmptyStateCard(title: String, message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Icon(Icons.Outlined.Search, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(30.dp))
            Text(title, color = MainText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(message, color = MutedText, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun ResponsibleFooter() {
    Text(
        "Responsible play: predictions are uncertain. Never stake money you cannot afford to lose. No strategy guarantees a win.",
        color = MutedText,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
    )
}
