package com.cndrih.aigaming

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import com.cndrih.aigaming.domain.PreviewPredictions
import com.cndrih.aigaming.domain.Sport
import com.cndrih.aigaming.domain.SportsPrediction
import com.cndrih.aigaming.domain.StrategyLibrary
import com.cndrih.aigaming.domain.summarizePredictions
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.cndrih.aigaming.data.OpenAiCompatibleProviderClient
import com.cndrih.aigaming.data.SecureProviderKeyStore
import com.cndrih.aigaming.data.ProviderConfigStore
import com.cndrih.aigaming.data.SportsAiPredictionService
import com.cndrih.aigaming.data.SportsEventData
import com.cndrih.aigaming.data.GeneratedPredictionStore
import com.cndrih.aigaming.data.LiveSportsEvent
import com.cndrih.aigaming.data.SportsDataConfigStore
import com.cndrih.aigaming.data.SportsDataRepository
import com.cndrih.aigaming.ui.AnalyzeEventBottomSheet
import com.cndrih.aigaming.ui.LiveSportsEventCard
import com.cndrih.aigaming.ui.SportsDataProviderSettingsCard
import com.cndrih.aigaming.ui.AiAnalysisSkeletonList
import com.cndrih.aigaming.ui.ProviderModelsSkeleton
import java.util.concurrent.Executors
import kotlinx.coroutines.delay
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.ExperimentalMaterial3Api

private val AppBlack = Color(0xFF000000)
private val CardDark = Color(0xFF171717)
private val CardRaised = Color(0xFF222222)
private val BottomBarDark = Color(0xFF151515)
private val AccentGreen = Color(0xFF39E75F)
private val AccentGreenDark = Color(0xFF21C955)
private val MainText = Color(0xFFFFFFFF)
private val MutedText = Color(0xFFAAAAAA)
private val DividerDark = Color(0xFF303030)
private val WarningYellow = Color(0xFFFFC107)
private val ErrorRed = Color(0xFFEF5350)
private val ProviderExecutor = Executors.newSingleThreadExecutor()
private val MainThreadHandler = Handler(Looper.getMainLooper())

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = false

        setContent {
            AISportsTheme {
                SportsApp()
            }
        }
    }
}

@Composable
private fun AISportsTheme(content: @Composable () -> Unit) {
    val scheme = androidx.compose.material3.darkColorScheme(
        primary = AccentGreen,
        onPrimary = AppBlack,
        secondary = AccentGreenDark,
        onSecondary = AppBlack,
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
    var activeTabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    var selectedSportName by rememberSaveable { mutableStateOf(Sport.ALL.name) }
    var sortMode by rememberSaveable { mutableStateOf("Soonest") }
    var selectedPredictionId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPredictionId by rememberSaveable { mutableStateOf<String?>(null) }
    var showDisclaimer by rememberSaveable { mutableStateOf(false) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showMarketSheet by rememberSaveable { mutableStateOf(false) }
    var showAnalyzeSheet by rememberSaveable { mutableStateOf(false) }
    var isGeneratingAi by rememberSaveable { mutableStateOf(false) }
    var aiStatusMessage by rememberSaveable { mutableStateOf("") }
    var aiStatusIsError by rememberSaveable { mutableStateOf(false) }
    var liveEvents by remember(context) { mutableStateOf(emptyList<LiveSportsEvent>()) }
    var isRefreshingLiveData by rememberSaveable { mutableStateOf(false) }
    var liveDataStatus by rememberSaveable { mutableStateOf("Live sports feeds have not been refreshed yet.") }
    var liveDataIsError by rememberSaveable { mutableStateOf(false) }
    var selectedMarket by rememberSaveable { mutableStateOf("Match Winner") }
    var generatedPredictions by remember(context) {
        mutableStateOf(GeneratedPredictionStore.load(context))
    }
    val stateHolder = rememberSaveableStateHolder()

    val selectedSport = Sport.entries.firstOrNull { it.name == selectedSportName } ?: Sport.ALL
    val activeTab = MainTab.entries.firstOrNull { it.name == activeTabName } ?: MainTab.HOME
    val allPredictions = remember(generatedPredictions) {
        generatedPredictions + PreviewPredictions.all
    }
    val selectedPrediction = allPredictions.firstOrNull { it.id == selectedPredictionId }
    val pendingPrediction = allPredictions.firstOrNull { it.id == pendingPredictionId }
    val filteredPredictions = remember(selectedSportName, sortMode, generatedPredictions) {
        val filtered = if (selectedSport == Sport.ALL) allPredictions
        else allPredictions.filter { it.sport == selectedSport }
        when (sortMode) {
            "Highest preview confidence" -> filtered.sortedByDescending { it.confidence }
            else -> filtered
        }
    }

    fun refreshLiveEvents() {
        if (isRefreshingLiveData) return
        val config = SportsDataConfigStore.load(context)
        if (!config.hasAnyProvider) {
            liveDataStatus = "Configure API-Sports, The Racing API or SportsEdgePro credentials in Settings to load live fixtures and racecards."
            liveDataIsError = true
            return
        }
        isRefreshingLiveData = true
        liveDataStatus = "Fetching today's fixtures and racecards from configured sports providers…"
        liveDataIsError = false
        ProviderExecutor.execute {
            try {
                val result = SportsDataRepository.refreshToday(config)
                MainThreadHandler.post {
                    liveEvents = result.events
                    isRefreshingLiveData = false
                    liveDataStatus = result.sourceMessages.joinToString("  •  ")
                    liveDataIsError = result.events.isEmpty()
                }
            } catch (error: Exception) {
                MainThreadHandler.post {
                    isRefreshingLiveData = false
                    liveDataStatus = error.message ?: "Unable to refresh sports data."
                    liveDataIsError = true
                }
            }
        }
    }

    fun analyseLiveEvent(event: LiveSportsEvent) {
        if (isGeneratingAi) return
        isGeneratingAi = true
        aiStatusMessage = "Enriching ${event.eventName} with provider statistics and web research…"
        aiStatusIsError = false
        ProviderExecutor.execute {
            try {
                val sportsConfig = SportsDataConfigStore.load(context)
                val (eventInput, evidence) = SportsDataRepository.enrichForAi(event, sportsConfig)
                val aiProvider = ProviderConfigStore.load(context)
                val generated = SportsAiPredictionService.generatePrediction(aiProvider, eventInput)
                val updated = listOf(generated) +
                    GeneratedPredictionStore.load(context).filterNot { it.id == generated.id }
                GeneratedPredictionStore.save(context, updated)
                MainThreadHandler.post {
                    generatedPredictions = updated
                    selectedSportName = generated.sport.name
                    activeTabName = MainTab.HOME.name
                    isGeneratingAi = false
                    aiStatusMessage = "Analysed by ${aiProvider.providerName} · ${aiProvider.model}; ${evidence.size} web source(s) found. Source facts are not independently verified."
                    aiStatusIsError = false
                }
            } catch (error: Exception) {
                MainThreadHandler.post {
                    isGeneratingAi = false
                    aiStatusMessage = error.message ?: "Unable to analyse this event."
                    aiStatusIsError = true
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (SportsDataConfigStore.load(context).hasAnyProvider) refreshLiveEvents()
        while (true) {
            delay(15 * 60 * 1000L)
            if (SportsDataConfigStore.load(context).hasAnyProvider) refreshLiveEvents()
        }
    }

    BackHandler(
        enabled = selectedPredictionId != null || showDisclaimer || showNotifications || showFilterSheet || showMarketSheet || showAnalyzeSheet
    ) {
        when {
            showMarketSheet -> showMarketSheet = false
            showFilterSheet -> showFilterSheet = false
            showAnalyzeSheet -> showAnalyzeSheet = false
            showNotifications -> showNotifications = false
            showDisclaimer -> showDisclaimer = false
            selectedPredictionId != null -> selectedPredictionId = null
        }
    }

    Scaffold(
        containerColor = AppBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (selectedPrediction == null) {
                NavigationBar(
                    containerColor = BottomBarDark,
                    contentColor = MainText,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    MainTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            MainTab.HOME -> Icons.Outlined.Home
                            MainTab.STATS -> Icons.Outlined.BarChart
                            MainTab.STRATEGIES -> Icons.Outlined.Lightbulb
                            MainTab.SETTINGS -> Icons.Outlined.Settings
                        }
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTabName = tab.name },
                            icon = { androidx.compose.material3.Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentGreen,
                                selectedTextColor = AccentGreen,
                                indicatorColor = AccentGreen.copy(alpha = 0.13f),
                                unselectedIconColor = MutedText,
                                unselectedTextColor = MutedText
                            )
                        )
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
            if (selectedPrediction != null) {
                PredictionDetailsScreen(
                    prediction = selectedPrediction,
                    selectedMarket = selectedMarket,
                    onBack = { selectedPredictionId = null },
                    onShare = { sharePrediction(context, selectedPrediction) },
                    onChooseMarket = { showMarketSheet = true }
                )
            } else {
                stateHolder.SaveableStateProvider(activeTab.name) {
                    when (activeTab) {
                        MainTab.HOME -> HomeScreen(
                            predictions = filteredPredictions,
                            selectedSport = selectedSport,
                            onSportSelected = { selectedSportName = it.name },
                            onFilter = { showFilterSheet = true },
                            onNotifications = { showNotifications = true },
                            onAnalyze = { showAnalyzeSheet = true },
                            isGeneratingAi = isGeneratingAi,
                            aiStatusMessage = aiStatusMessage,
                            aiStatusIsError = aiStatusIsError,
                            liveEvents = liveEvents,
                            isRefreshingLiveData = isRefreshingLiveData,
                            liveDataStatus = liveDataStatus,
                            liveDataIsError = liveDataIsError,
                            onRefreshLiveData = { refreshLiveEvents() },
                            onAnalyseLiveEvent = { analyseLiveEvent(it) },
                            onPredictionSelected = {
                                pendingPredictionId = it.id
                                showDisclaimer = true
                            }
                        )
                        MainTab.STATS -> StatsScreen()
                        MainTab.STRATEGIES -> StrategiesScreen()
                        MainTab.SETTINGS -> SettingsScreen()
                    }
                }
            }
        }
    }

    if (showDisclaimer) {
        AlertDialog(
            onDismissRequest = { showDisclaimer = false; pendingPredictionId = null },
            containerColor = CardRaised,
            title = { Text("Prediction disclaimer", color = MainText, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (pendingPrediction?.isAiGenerated == true) {
                        "This is an AI-generated estimate based on user-supplied event data. The app does not independently verify the source, the model's confidence is uncalibrated, and no outcome is guaranteed."
                    } else {
                        "This is fictional preview content, not a live event or verified prediction. It is not betting advice and must not be treated as a real selection."
                    },
                    color = MutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedPredictionId = pendingPredictionId
                        selectedMarket = pendingPrediction?.recommendedMarket ?: "Match Winner"
                        pendingPredictionId = null
                        showDisclaimer = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = AppBlack)
                ) { Text("Continue", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDisclaimer = false; pendingPredictionId = null }) {
                    Text("Cancel", color = MutedText)
                }
            }
        )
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

    if (showMarketSheet && selectedPrediction != null) {
        ModalBottomSheet(
            onDismissRequest = { showMarketSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardDark,
            dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle(color = MutedText) }
        ) {
            MarketPickerSheet(
                prediction = selectedPrediction,
                selectedMarket = selectedMarket,
                onMarketSelected = { selectedMarket = it },
                onApply = { showMarketSheet = false }
            )
        }
    }

    if (showAnalyzeSheet) {
        AnalyzeEventBottomSheet(
            onDismiss = { showAnalyzeSheet = false },
            onSubmit = { event ->
                showAnalyzeSheet = false
                isGeneratingAi = true
                aiStatusMessage = "Sending the supplied sports data to the selected AI model…"
                aiStatusIsError = false
                ProviderExecutor.execute {
                    try {
                        val provider = ProviderConfigStore.load(context)
                        val generated = SportsAiPredictionService.generatePrediction(provider, event)
                        val updated = listOf(generated) +
                            GeneratedPredictionStore.load(context).filterNot { it.id == generated.id }
                        GeneratedPredictionStore.save(context, updated)
                        MainThreadHandler.post {
                            generatedPredictions = updated
                            selectedSportName = generated.sport.name
                            activeTabName = MainTab.HOME.name
                            isGeneratingAi = false
                            aiStatusMessage = "Analysis generated by ${provider.providerName} · ${provider.model}. Review the supplied data source before relying on this estimate."
                            aiStatusIsError = false
                        }
                    } catch (error: Exception) {
                        MainThreadHandler.post {
                            isGeneratingAi = false
                            aiStatusMessage = error.message ?: "Unable to generate an AI analysis."
                            aiStatusIsError = true
                        }
                    }
                }
            }
        )
    }
}

private fun sharePrediction(context: Context, prediction: SportsPrediction) {
    val text = if (prediction.isAiGenerated) {
        "AI Sports Predictions analysis: ${prediction.eventName} — ${prediction.selection}. " +
            "Provider: ${prediction.providerName}. Model: ${prediction.modelName}. " +
            "Source supplied: ${prediction.dataSource}. AI estimate is uncalibrated; outcomes are uncertain."
    } else {
        "AI Sports Predictions sample preview: ${prediction.eventName} — ${prediction.selection}. " +
            "Illustrative only; not a live prediction."
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, if (prediction.isAiGenerated) "Share AI analysis" else "Share preview"))
}

@Composable
private fun HomeScreen(
    predictions: List<SportsPrediction>,
    selectedSport: Sport,
    onSportSelected: (Sport) -> Unit,
    onFilter: () -> Unit,
    onNotifications: () -> Unit,
    onAnalyze: () -> Unit,
    isGeneratingAi: Boolean,
    aiStatusMessage: String,
    aiStatusIsError: Boolean,
    liveEvents: List<LiveSportsEvent>,
    isRefreshingLiveData: Boolean,
    liveDataStatus: String,
    liveDataIsError: Boolean,
    onRefreshLiveData: () -> Unit,
    onAnalyseLiveEvent: (LiveSportsEvent) -> Unit,
    onPredictionSelected: (SportsPrediction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        AppTopBar(onNotifications = onNotifications)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Today's overview", color = MainText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Explore the five supported sports", color = MutedText, fontSize = 13.sp)
            }
            androidx.compose.material3.IconButton(onClick = onFilter) {
                androidx.compose.material3.Icon(Icons.Outlined.Tune, contentDescription = "Filter predictions", tint = AccentGreen)
            }
        }
        Spacer(Modifier.height(14.dp))
        PreviewNotice()
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Live fixtures & racecards", color = MainText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Automatic provider updates", color = MutedText, fontSize = 10.sp)
            }
            OutlinedButton(
                onClick = onRefreshLiveData,
                enabled = !isRefreshingLiveData,
                border = BorderStroke(1.dp, AccentGreen)
            ) {
                if (isRefreshingLiveData) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = AccentGreen, strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (isRefreshingLiveData) "Refreshing" else "Refresh", color = AccentGreen, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(9.dp))
        if (isRefreshingLiveData && liveEvents.isEmpty()) {
            AiAnalysisSkeletonList()
        } else if (liveEvents.isEmpty()) {
            EmptyStateCard(
                "No live fixtures loaded",
                "Add your sports provider credentials in Settings, then refresh to load actual fixtures and racecards."
            )
        } else {
            val displayedEvents = liveEvents.filter { selectedSport == Sport.ALL || it.sport == selectedSport }
            if (displayedEvents.isEmpty()) {
                EmptyStateCard("No events for this sport", "Try All sports or refresh the configured feeds.")
            } else {
                displayedEvents.take(12).forEach { event ->
                    LiveSportsEventCard(
                        event = event,
                        enabled = !isGeneratingAi,
                        onAnalyze = { onAnalyseLiveEvent(event) }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        if (liveDataStatus.isNotBlank()) {
            Text(
                liveDataStatus,
                color = if (liveDataIsError) ErrorRed else MutedText,
                fontSize = 9.sp,
                lineHeight = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onAnalyze,
            modifier = Modifier.fillMaxWidth().height(49.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = AppBlack)
        ) {
            Text("＋  Analyse sports data with AI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
        SectionHeading("Featured sports", "Swipe to explore")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(predictions.take(8)) { prediction ->
                FeaturedPredictionCard(prediction = prediction, onClick = { onPredictionSelected(prediction) })
            }
        }
        Spacer(Modifier.height(20.dp))
        SectionHeading("Select sport", "5 categories")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Sport.entries) { sport ->
                FilterChip(
                    selected = selectedSport == sport,
                    onClick = { onSportSelected(sport) },
                    label = { Text(if (sport == Sport.ALL) "All" else sport.label) },
                    leadingIcon = {
                        SportGlyph(sport, size = 15.dp)
                    }
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        val aiPredictions = predictions.filter { it.isAiGenerated }
        val previewPredictions = predictions.filterNot { it.isAiGenerated }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("AI analysed predictions", color = MainText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("MODEL OUTPUT", color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        if (isGeneratingAi) {
            AiAnalysisSkeletonList()
        } else if (aiPredictions.isEmpty()) {
            EmptyStateCard(
                "No AI predictions yet",
                "Add an event and its source statistics. The configured model will analyse the data before a result appears."
            )
        } else {
            aiPredictions.forEach { prediction ->
                PredictionCard(prediction = prediction, onClick = { onPredictionSelected(prediction) })
                Spacer(Modifier.height(12.dp))
            }
        }
        if (aiStatusMessage.isNotBlank()) {
            Text(
                aiStatusMessage,
                color = if (aiStatusIsError) ErrorRed else MutedText,
                fontSize = 10.sp,
                lineHeight = 15.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(15.dp))
        SectionHeading("Sample preview cards", "Fictional demo data")
        previewPredictions.forEach { prediction ->
            PredictionCard(prediction = prediction, onClick = { onPredictionSelected(prediction) })
            Spacer(Modifier.height(12.dp))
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
private fun PreviewNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xFF102516))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(Icons.Outlined.Info, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(9.dp))
        Text(
            "Preview mode · Sample events and confidence values are illustrative, not live predictions.",
            color = Color(0xFFD5F5DC),
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun FeaturedPredictionCard(prediction: SportsPrediction, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(285.dp)
            .height(164.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardRaised),
        border = BorderStroke(1.dp, DividerDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Box(Modifier.fillMaxSize().padding(15.dp)) {
            Column(Modifier.align(Alignment.TopStart)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SportGlyph(prediction.sport, size = 24.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(prediction.sport.label.uppercase(), color = AccentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                }
                Spacer(Modifier.height(11.dp))
                Text(prediction.eventName, color = MainText, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(prediction.competition, color = MutedText, fontSize = 12.sp, maxLines = 1)
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (prediction.isAiGenerated) "View analysis" else "View preview", color = AccentGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Text("→", color = AccentGreen, fontWeight = FontWeight.Bold)
            }
            ConfidenceRing(
                value = prediction.confidence,
                modifier = Modifier.align(Alignment.BottomEnd),
                size = 56.dp
            )
        }
    }
}

@Composable
private fun PredictionCard(prediction: SportsPrediction, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, DividerDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(CardRaised),
                    contentAlignment = Alignment.Center
                ) { SportGlyph(prediction.sport, size = 27.dp) }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(prediction.eventName, color = MainText, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(prediction.competition, color = MutedText, fontSize = 11.sp, maxLines = 1)
                    Text(prediction.eventTime, color = MutedText, fontSize = 10.sp)
                }
                ConfidenceRing(prediction.confidence, Modifier, 54.dp)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (prediction.isAiGenerated) "AI-GENERATED ANALYSIS" else "ILLUSTRATIVE SAMPLE",
                        color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.65.sp
                    )
                    Text(prediction.selection, color = MainText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                if (prediction.isAiGenerated) AiGeneratedPill() else PreviewPill()
            }
            Spacer(Modifier.height(9.dp))
            LinearProgressIndicator(
                progress = { prediction.confidence / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = AccentGreen,
                trackColor = DividerDark
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(prediction.strategy, color = MutedText, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Details  →", color = AccentGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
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
private fun ConfidenceRing(value: Int, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 58.dp) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { value.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxSize(),
            color = AccentGreen,
            trackColor = DividerDark,
            strokeWidth = 5.dp
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value.toString() + "%", color = MainText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PreviewPill() {
    Surface(shape = CircleShape, color = AccentGreen.copy(alpha = 0.13f)) {
        Text("SAMPLE", color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
    }
}

@Composable
private fun AiGeneratedPill() {
    Surface(shape = CircleShape, color = AccentGreen.copy(alpha = 0.18f)) {
        Text("AI RESULT", color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
    }
}

@Composable
private fun PredictionDetailsScreen(
    prediction: SportsPrediction,
    selectedMarket: String,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onChooseMarket: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                androidx.compose.material3.Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = MainText)
            }
            Text("Prediction details", color = MainText, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            androidx.compose.material3.IconButton(onClick = onShare) {
                androidx.compose.material3.Icon(Icons.Outlined.Share, contentDescription = "Share preview", tint = MainText)
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = CardRaised),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, DividerDark)
        ,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SportGlyph(prediction.sport, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(prediction.competition, color = MutedText, fontSize = 11.sp)
                            Text(prediction.eventName, color = MainText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    if (prediction.isAiGenerated) AiGeneratedPill() else PreviewPill()
                }
                Spacer(Modifier.height(12.dp))
                Text(prediction.venue + "  ·  " + prediction.eventTime, color = MutedText, fontSize = 11.sp)
                Divider(color = DividerDark, modifier = Modifier.padding(vertical = 13.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (prediction.isAiGenerated) "AI-GENERATED SELECTION" else "ILLUSTRATIVE SELECTION",
                            color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp
                        )
                        Text(prediction.selection, color = MainText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(prediction.predictedOutcome, color = MutedText, fontSize = 11.sp)
                    }
                    ConfidenceRing(prediction.confidence, size = 76.dp)
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { prediction.confidence / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = AccentGreen,
                    trackColor = DividerDark
                )
                Text(
                    if (prediction.isAiGenerated) "AI estimate · not calibrated against verified outcomes"
                    else "Sample value only · not a real probability",
                    color = MutedText, fontSize = 10.sp, modifier = Modifier.padding(top = 7.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF142319)),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.35f))
        ,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(23.dp))
                    Spacer(Modifier.width(9.dp))
                    Text("Predicted Winning Strategy", color = MainText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text("Suggested market", color = MutedText, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(selectedMarket.ifBlank { prediction.recommendedMarket }, color = AccentGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = onChooseMarket, border = BorderStroke(1.dp, AccentGreen)) {
                        Text("Choose", color = AccentGreen, fontSize = 11.sp)
                    }
                }
                Text(prediction.strategy, color = MainText, fontSize = 13.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(11.dp))
                Text("Why this market is shown", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(prediction.explanation, color = MutedText, fontSize = 11.sp, lineHeight = 16.sp)
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Risk label", color = MutedText, fontSize = 11.sp)
                    Spacer(Modifier.width(7.dp))
                    Text(prediction.risk, color = WarningYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        ExpandableInfoCard("Key insights", prediction.insights, true)
        ExpandableInfoCard("Recent performance", listOf("Verified historical results have not been connected.", "This preview does not calculate a real form trend." ))
        ExpandableInfoCard("Head-to-head statistics", listOf("No verified head-to-head dataset is available.", "Connect an authorised sports data source to populate this section."))
        ExpandableInfoCard(
            "Event analysis",
            listOf("Venue: " + prediction.venue, "Scheduled time: " + prediction.eventTime,
                if (prediction.isAiGenerated) "Submitted data source: " + prediction.dataSource
                else "This is fictional sample event data.")
        )
        ExpandableInfoCard(
            "AI reasoning summary",
            listOf(
                prediction.explanation,
                if (prediction.isAiGenerated) "Provider: ${prediction.providerName} · Model: ${prediction.modelName}. Model confidence is uncalibrated."
                else "No AI model generated this sample preview."
            )
        )
        if (prediction.isAiGenerated) {
            ExpandableInfoCard(
                "Data provenance",
                listOf(
                    "Primary sports-data provider: ${prediction.dataSource}",
                    if (prediction.sourceReference.isBlank()) "No primary source URL was supplied."
                    else "Primary source reference: ${prediction.sourceReference}",
                    if (prediction.webSourceReferences.isEmpty()) "No Tavily search-result URLs were attached."
                    else "Web research URLs: " + prediction.webSourceReferences.joinToString(" | "),
                    "The app checks input format but does not independently verify the source or the facts in scraped pages."
                )
            )
        }
        ExpandableInfoCard("Betting tips", listOf(prediction.alternative, "Compare prices and settlement rules before making any decision."))
        ExpandableInfoCard(
            "Conditions that invalidate this analysis",
            listOf(
                prediction.invalidation,
                if (prediction.isAiGenerated) "Treat this output as an uncalibrated AI estimate, not a guaranteed result."
                else "Do not use this sample card to place a wager."
            )
        )
        Spacer(Modifier.height(12.dp))
        ResponsibleFooter()
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ExpandableInfoCard(title: String, items: List<String>, initiallyExpanded: Boolean = false) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(1.dp, DividerDark)
    ,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp, hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = MainText, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                androidx.compose.material3.Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = AccentGreen
                )
            }
            if (expanded) {
                Divider(color = DividerDark)
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    items.forEach { item ->
                        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.Top) {
                            Text("•", color = AccentGreen, fontSize = 14.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(item, color = MutedText, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsScreen() {
    val summary = remember { summarizePredictions(emptyList()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        ScreenHeading("Stats & Analytics", "Track verified prediction outcomes")
        Spacer(Modifier.height(14.dp))
        PreviewNotice()
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            FilterChip(selected = true, onClick = {}, label = { Text("All sports") })
            FilterChip(selected = false, onClick = {}, label = { Text("30 days") })
            FilterChip(selected = false, onClick = {}, label = { Text("3 months") })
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
        EmptyChartCard("No verified results yet", "Accuracy and trend charts will populate after prediction outcomes are recorded. Preview confidence is not counted as accuracy.")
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
        border = BorderStroke(1.dp, DividerDark)
    ,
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
        border = BorderStroke(1.dp, DividerDark),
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        ScreenHeading("Betting Strategies", "Learn markets, odds and risk management")
        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF18251A)), shape = RoundedCornerShape(19.dp),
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
                FilterChip(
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
        border = BorderStroke(1.dp, DividerDark)
    ,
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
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
                    Text("Dark mode", color = MainText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Always enabled", color = MutedText, fontSize = 10.sp)
                }
                PreviewPill()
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
                    Text("Minimum preview confidence", color = MainText, fontSize = 12.sp, modifier = Modifier.weight(1f))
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
        border = BorderStroke(1.dp, DividerDark),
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
                Column(Modifier.height(320.dp).verticalScroll(rememberScrollState())) {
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
        Text("Filter predictions", color = MainText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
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
        listOf("Soonest", "Highest preview confidence").forEach { option ->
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
private fun MarketPickerSheet(
    prediction: SportsPrediction,
    selectedMarket: String,
    onMarketSelected: (String) -> Unit,
    onApply: () -> Unit
) {
    val markets = when (prediction.sport) {
        Sport.HORSE_RACING -> listOf("Win Only", "Win + Place", "Each-Way", "Exacta", "Quinella", "Trifecta")
        Sport.HOUND_RACING -> listOf("Win Only", "Win + Place", "Exacta", "Quinella", "Trifecta")
        Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION -> listOf("Match Winner", "Points Handicap", "Total Points")
        Sport.FOOTBALL -> listOf("Match Winner", "Draw No Bet", "Goals Over/Under", "Both Teams to Score", "Goals Handicap")
        Sport.ALL -> listOf("Match Winner")
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 25.dp)) {
        Text("Select bet type", color = MainText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("Markets are shown by sport. Check local event rules and availability.", color = MutedText, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        markets.forEach { market ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onMarketSelected(market) }.padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selectedMarket == market, onClick = { onMarketSelected(market) })
                Text(market, color = MainText, fontSize = 13.sp)
            }
        }
        Button(
            onClick = onApply,
            modifier = Modifier.fillMaxWidth().height(49.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = AppBlack)
        ) { Text("Apply", fontWeight = FontWeight.Bold) }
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
