package com.cndrih.aigaming

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.net.Uri
import coil.compose.AsyncImage
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.cndrih.aigaming.data.LicensedHistoricalResultsClient
import com.cndrih.aigaming.data.LicensedHistoryIngestionService
import com.cndrih.aigaming.data.EntityAliasJsonParser
import com.cndrih.aigaming.data.FootballHistoryCacheStore
import com.cndrih.aigaming.domain.EntityAliasMatcher
import com.cndrih.aigaming.domain.AliasEntityType
import com.cndrih.aigaming.domain.AliasResolution
import com.cndrih.aigaming.domain.FootballHistoryAggregator
import com.cndrih.aigaming.domain.FootballPredictionInputFactory
import com.cndrih.aigaming.data.AiProviderConfig
import com.cndrih.aigaming.data.AiProviderProfile
import com.cndrih.aigaming.data.AiProviderProfileStore
import com.cndrih.aigaming.data.OpenAiCompatibleClient
import com.cndrih.aigaming.data.AiCurrencyRateStore
import com.cndrih.aigaming.data.AiCurrencyMath
import com.cndrih.aigaming.data.AiSportsResearchAgent
import com.cndrih.aigaming.data.BraveWebResearchClient
import com.cndrih.aigaming.data.PredictionHistoryStore
import com.cndrih.aigaming.data.NormalizedSportsDataClient
import com.cndrih.aigaming.data.SportsProviderProfile
import com.cndrih.aigaming.data.SportsProviderProfileStore
import com.cndrih.aigaming.data.SportsFixtureStore
import com.cndrih.aigaming.data.StoredSportsFixture
import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.MatchOutcome
import com.cndrih.aigaming.domain.PredictionEngine
import com.cndrih.aigaming.domain.PredictionInput
import com.cndrih.aigaming.domain.PredictionMetrics
import com.cndrih.aigaming.domain.PredictionRecord
import com.cndrih.aigaming.domain.SportCategoryType
import com.cndrih.aigaming.domain.SportRegistry
import com.cndrih.aigaming.domain.PredictionResult
import com.cndrih.aigaming.domain.EloContestInput
import com.cndrih.aigaming.domain.EloContestPrediction
import com.cndrih.aigaming.domain.ModelAvailability
import com.cndrih.aigaming.domain.SportDefinition
import com.cndrih.aigaming.domain.SportPredictionRouter
import com.cndrih.aigaming.domain.GameAnalysisPlaybook
import com.cndrih.aigaming.domain.MarketOutcomeQuote
import com.cndrih.aigaming.domain.MarketValueAnalyzer
import com.cndrih.aigaming.domain.BookmakerPayoutCalculator
import com.cndrih.aigaming.domain.EventNameMatcher
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cndrih.aigaming.data.SecureApiKeyStore
import com.cndrih.aigaming.data.OddsApiClient
import com.cndrih.aigaming.data.OddsApiEvent
import com.cndrih.aigaming.data.OddsApiSettings
import com.cndrih.aigaming.data.OddsApiSettingsStore
import com.cndrih.aigaming.data.BookmakerPlatformCatalog
import com.cndrih.aigaming.data.CanonicalEventStore
import com.cndrih.aigaming.data.OddsApiEventMapper
import com.cndrih.aigaming.data.OddsApiSportsFeedMapper
import com.cndrih.aigaming.data.VerifiedSportHistoryStore
import com.cndrih.aigaming.ui.theme.AIGamingTheme
import com.cndrih.aigaming.ui.theme.GreenPrimary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AIGamingApp() }
    }
}

private enum class AppTab(val label: String) {
    HOME("Home"), PREDICT("Predict"), INSIGHTS("Insights"), SETTINGS("Settings")
}

private data class FixturePreview(
    val competition: String,
    val home: String,
    val away: String,
    val kickoff: String,
    val homeOdds: String,
    val drawOdds: String,
    val awayOdds: String
)

private val previewFixtures = listOf(
    FixturePreview("Premier League · Sample", "Arsenal", "Chelsea", "Today · 20:00", "1.92", "3.55", "4.10"),
    FixturePreview("La Liga · Sample", "Barcelona", "Sevilla", "Today · 22:30", "1.48", "4.40", "6.20"),
    FixturePreview("Serie A · Sample", "Inter", "Roma", "Tomorrow · 06:45", "1.75", "3.60", "4.80")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AIGamingApp() {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var darkMode by rememberSaveable { mutableStateOf(true) }
    var refreshToken by remember { mutableIntStateOf(0) }
    var selectedFixture by remember { mutableStateOf<StoredSportsFixture?>(null) }

    AIGamingTheme(darkTheme = darkMode) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("AIGAMING", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                            Text("SPORTS INTELLIGENCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    actions = {
                        IconButton(onClick = { refreshToken++ }) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            AppTab.HOME -> Icons.Default.Home
                            AppTab.PREDICT -> Icons.Default.AutoAwesome
                            AppTab.INSIGHTS -> Icons.Default.Analytics
                            AppTab.SETTINGS -> Icons.Default.Settings
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                AppTab.HOME -> DashboardScreen(
                    modifier = Modifier.padding(padding),
                    refreshToken = refreshToken,
                    onFixtureSelected = { fixture ->
                        selectedFixture = fixture
                        selectedTab = AppTab.PREDICT
                    }
                )
                AppTab.PREDICT -> PredictionsScreen(
                    modifier = Modifier.padding(padding),
                    selectedFixture = selectedFixture
                )
                AppTab.INSIGHTS -> InsightsScreen(Modifier.padding(padding))
                AppTab.SETTINGS -> SettingsScreen(
                    modifier = Modifier.padding(padding),
                    darkMode = darkMode,
                    onDarkModeChange = { darkMode = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScreen(
    modifier: Modifier = Modifier,
    refreshToken: Int,
    onFixtureSelected: (StoredSportsFixture) -> Unit
) {
    val context = LocalContext.current
    val profileStore = remember { SportsProviderProfileStore(context.applicationContext) }
    val fixtureStore = remember { SportsFixtureStore(context.applicationContext) }
    val oddsStore = remember { OddsApiSettingsStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var sport by rememberSaveable { mutableStateOf("football") }
    val sports = SportRegistry.all
    val selectedSport = SportRegistry.requireById(sport)
    var profiles by remember { mutableStateOf(profileStore.listProfiles()) }
    var fixtures by remember { mutableStateOf(fixtureStore.upcoming()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Saved fixtures · Pull down to refresh") }
    var sourceMenu by remember { mutableStateOf(false) }
    var selectedProfileId by rememberSaveable { mutableStateOf("") }
    var profileName by remember { mutableStateOf<String?>(null) }
    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()

    val refresh: () -> Unit = {
        val profile = selectedProfile
        if (profile == null) {
            message = "Connect a permitted sports-data provider in Settings to retrieve fixtures."
        } else scope.launch {
            loading = true
            message = "Refreshing " + selectedSport.displayName + "…"
            try {
                val snapshot = NormalizedSportsDataClient().fetchFixtures(
                    profile, profileStore.apiKeyFor(profile.id), selectedSport.providerSportCode
                )
                fixtureStore.saveSnapshot(profile.id, snapshot)
                fixtures = fixtureStore.upcoming()
                message = snapshot.fixtures.size.toString() + " fixtures · " + snapshot.providerName +
                    " · " + java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(snapshot.retrievedAtEpochMs))
            } catch (e: Exception) {
                message = "Feed unavailable: " + (e.message ?: e.javaClass.simpleName)
            } finally { loading = false }
        }
    }
    val visible = fixtures.filter {
        if (selectedSport.categoryType == SportCategoryType.COMPETITION)
            it.sport.equals("football", true) && (it.competition.contains("UEFA", true) || it.competition.contains("Champions League", true))
        else it.sport.equals(selectedSport.id, true) || it.sport.equals(selectedSport.providerSportCode, true)
    }.sortedBy { it.startAtEpochMs }
    val live = visible.filter { it.status.contains("live", true) || it.status.contains("in_play", true) || it.status.contains("in-play", true) }
    val upcoming = visible.filterNot { it in live }

    LaunchedEffect(refreshToken) { if (refreshToken > 0) refresh() }

    if (profileName != null) {
        ModalBottomSheet(onDismissRequest = { profileName = null }) {
            Column(Modifier.fillMaxWidth().padding(24.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PARTICIPANT PROFILE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                Text(profileName.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Verified biography, squad, season statistics and achievements will appear when supplied by the connected data source.")
                Text("No player or team information is fabricated.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    PullToRefreshBox(isRefreshing = loading, onRefresh = refresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("MATCH CENTRE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Sports, live now.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                        Text("Today's fixtures and match intelligence", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = refresh, enabled = !loading) { Icon(Icons.Default.Refresh, "Refresh", tint = MaterialTheme.colorScheme.primary) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LIVE & TODAY", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(live.size.toString() + " LIVE", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                val slides = (live + upcoming).take(12)
                if (slides.isEmpty()) {
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.SportsSoccer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            Text("No verified fixtures available", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Connect a sports-data feed or select another sport. AIGaming never fills the carousel with fictional matches.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    val pager = rememberPagerState(pageCount = { slides.size })
                    LaunchedEffect(slides.size) {
                        if (slides.size > 1) while (true) {
                            delay(6000)
                            pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
                        }
                    }
                    HorizontalPager(pager, Modifier.fillMaxWidth().height(205.dp), pageSpacing = 12.dp) { index ->
                        val match = slides[index]
                        Card(Modifier.fillMaxSize(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(match.competition, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (match in live) "● LIVE" else "UPCOMING", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(match.homeTeam, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                    Text("VS  " + match.awayTeam, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (match in live) "In progress" else java.text.SimpleDateFormat("EEE · HH:mm", java.util.Locale.getDefault()).format(java.util.Date(match.startAtEpochMs)), style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { onFixtureSelected(match) }) { Text("MATCH PREVIEW →") }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        repeat(slides.size) { index ->
                            Surface(Modifier.padding(horizontal = 3.dp).size(if (pager.currentPage == index) 18.dp else 6.dp, 6.dp),
                                shape = RoundedCornerShape(50), color = if (pager.currentPage == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant) {}
                        }
                    }
                }
            }
            item {
                Text("EXPLORE SPORTS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(sports) { entry ->
                        FilterChip(selected = sport == entry.id, onClick = { sport = entry.id }, label = { Text(entry.displayName) },
                            leadingIcon = if (sport == entry.id) ({ Icon(Icons.Default.SportsSoccer, null, Modifier.size(16.dp)) }) else null)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(selectedSport.displayName.uppercase(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text(visible.size.toString() + " fixtures in connected feed", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Box {
                        TextButton(onClick = { sourceMenu = true }) { Text("DATA SOURCE") }
                        DropdownMenu(expanded = sourceMenu, onDismissRequest = { sourceMenu = false }) {
                            profiles.forEach { p -> DropdownMenuItem(text = { Text(p.name) }, onClick = { selectedProfileId = p.id; sourceMenu = false; refresh() }) }
                            DropdownMenuItem(text = { Text("Refresh configured Odds API") }, onClick = {
                                sourceMenu = false
                                scope.launch {
                                    loading = true
                                    try {
                                        val settings = oddsStore.settings()
                                        val key = oddsStore.apiKey() ?: error("Add your Odds API key in Settings.")
                                        require(OddsApiEventMapper.mapSportKey(settings.sportKey) == selectedSport.providerSportCode) { "Configured Odds API sport does not match this category." }
                                        val snapshot = OddsApiClient(settings.baseUrl).fetchEventOdds(key, settings.sportKey, settings.regions, "h2h")
                                        val normalized = OddsApiSportsFeedMapper.map(snapshot)
                                        withContext(Dispatchers.IO) {
                                            fixtureStore.saveSnapshot(OddsApiSportsFeedMapper.PROVIDER_ID, normalized)
                                            fixtures = fixtureStore.upcoming()
                                        }
                                        message = normalized.fixtures.size.toString() + " events refreshed from The Odds API."
                                    } catch (e: Exception) { message = e.message ?: "Odds feed unavailable." }
                                    finally { loading = false }
                                }
                            })
                        }
                    }
                }
                Text(message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (live.isNotEmpty()) {
                item { Text("IN PLAY", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                items(live) { match -> MatchFixtureCard(match, true, onFixtureSelected) { profileName = it } }
            }
            item { Text("UPCOMING FIXTURES", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (upcoming.isEmpty()) item { Text("No upcoming " + selectedSport.displayName + " fixtures in this feed.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else items(upcoming.take(40)) { match -> MatchFixtureCard(match, false, onFixtureSelected) { profileName = it } }
        }
    }
}

@Composable
private fun MatchFixtureCard(
    fixture: StoredSportsFixture,
    live: Boolean,
    onAnalyse: (StoredSportsFixture) -> Unit,
    onProfile: (String) -> Unit
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fixture.competition, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (live) "● LIVE" else java.text.SimpleDateFormat("dd MMM · HH:mm", java.util.Locale.getDefault()).format(java.util.Date(fixture.startAtEpochMs)),
                    style = MaterialTheme.typography.labelSmall, color = if (live) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = { onProfile(fixture.homeTeam) }, contentPadding = PaddingValues(0.dp)) {
                        Text("⚽  " + fixture.homeTeam, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { onProfile(fixture.awayTeam) }, contentPadding = PaddingValues(0.dp)) {
                        Text("⚽  " + fixture.awayTeam, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Text("VS", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(fixture.providerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { onAnalyse(fixture) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)) { Text("Match preview") }
            }
        }
    }
}

@Composable
private fun ImportedFixtureCard(fixture: StoredSportsFixture, onAnalyse: () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fixture.competition, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fixture.sport.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                "${fixture.homeTeam}  vs  ${fixture.awayTeam}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                java.text.SimpleDateFormat("EEE dd MMM, HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(fixture.startAtEpochMs)),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Source: ${fixture.providerName}", style = MaterialTheme.typography.bodySmall)
                Text("${fixture.oddsCount} odds records", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "Status: ${fixture.status} · Retrieved: " +
                    java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(fixture.retrievedAtEpochMs)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onAnalyse, modifier = Modifier.fillMaxWidth()) {
                Text("Analyse this event")
            }
        }
    }
}

@Composable
private fun FixtureCarousel() {
    val pagerState = rememberPagerState(pageCount = { previewFixtures.size })
    LaunchedEffect(pagerState) {
        while (true) {
            delay(5_000)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % previewFixtures.size)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(220.dp),
            pageSpacing = 12.dp
        ) { page ->
            FixtureCard(previewFixtures[page])
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(previewFixtures.size) { index ->
                val active = pagerState.currentPage == index
                Surface(
                    modifier = Modifier.padding(horizontal = 3.dp).size(if (active) 18.dp else 7.dp, 7.dp),
                    shape = RoundedCornerShape(50),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ) {}
            }
        }
    }
}

@Composable
private fun HeroInsightCard() {
    Card(
modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("AI MATCH CENTRE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("Preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Make every match make sense.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Blend form, matchup context and market movement into transparent probability estimates.",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SuggestionPill("Form analysis")
                SuggestionPill("Odds value")
                SuggestionPill("AI insights")
            }
        }
    }
}

@Composable
private fun SuggestionPill(label: String) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), shape = RoundedCornerShape(50)) {
        Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FixtureCard(fixture: FixturePreview) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fixture.competition, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fixture.kickoff, style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(fixture.home, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(fixture.away, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Default.SportsSoccer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OddsChip("1", fixture.homeOdds, Modifier.weight(1f))
                OddsChip("X", fixture.drawOdds, Modifier.weight(1f))
                OddsChip("2", fixture.awayOdds, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OddsChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PredictionsScreen(
    modifier: Modifier = Modifier,
    selectedFixture: StoredSportsFixture? = null
) {
    val context = LocalContext.current
    val historyStore = remember { PredictionHistoryStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var selectedSportId by rememberSaveable { mutableStateOf("football") }
    var sportMenuExpanded by remember { mutableStateOf(false) }
    var aiExplanation by remember { mutableStateOf<String?>(null) }
    var aiStatus by remember { mutableStateOf("") }
    var explaining by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(historyStore.recent(100)) }
    var latest by remember { mutableStateOf<PredictionRecord?>(null) }
    var homeTeam by rememberSaveable { mutableStateOf("") }
    var awayTeam by rememberSaveable { mutableStateOf("") }
    var homeXg by rememberSaveable { mutableStateOf("") }
    var awayXg by rememberSaveable { mutableStateOf("") }
    var status by remember { mutableStateOf("Enter expected goals to run a transparent scenario.") }

    LaunchedEffect(selectedFixture?.providerId, selectedFixture?.fixtureId) {
        selectedFixture?.let { fixture ->
            val isChampionsLeague = fixture.sport.equals("football", true) &&
                (fixture.competition.contains("UEFA", true) || fixture.competition.contains("Champions League", true))
            val matchingSport = if (isChampionsLeague) {
                SportRegistry.byId("uefa-champions-league")
            } else {
                SportRegistry.byId(fixture.sport)
                    ?: SportRegistry.all.firstOrNull { it.providerSportCode.equals(fixture.sport, true) }
            }
            if (matchingSport != null) selectedSportId = matchingSport.id
            homeTeam = fixture.homeTeam
            awayTeam = fixture.awayTeam
            latest = null
            aiExplanation = null
            aiStatus = ""
            status = "Selected event from ${fixture.providerName}. Participant names were prefilled; model statistics are not inferred from fixture names."
        }
    }

    val selectedSport = SportRegistry.requireById(selectedSportId)
    val metrics = remember(history) { PredictionMetrics.from(history) }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Prediction lab", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Choose a sport to see the statistical model currently available for it.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SPORT CATEGORY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Box {
                        OutlinedButton(
                            onClick = { sportMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(selectedSport.displayName) }
                        DropdownMenu(
                            expanded = sportMenuExpanded,
                            onDismissRequest = { sportMenuExpanded = false }
                        ) {
                            SportRegistry.all.forEach { sport ->
                                DropdownMenuItem(
                                    text = { Text(sport.displayName) },
                                    onClick = {
                                        selectedSportId = sport.id
                                        sportMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        "Model family: ${selectedSport.modelFamily.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (selectedFixture != null) {
            item {
                Card(shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SELECTED PROVIDER EVENT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(selectedFixture.competition, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${selectedFixture.homeTeam} vs ${selectedFixture.awayTeam}")
                        Text(
                            "Source: ${selectedFixture.providerName} · Retrieved " +
                                java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(selectedFixture.retrievedAtEpochMs)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Fixture selection supplies event identity only. xG, ratings, lineups and sport statistics still require verified history or manual verified inputs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (selectedSport.id == "football" || selectedSport.id == "uefa-champions-league") {
            item {
                Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("FOOTBALL · POISSON xG BASELINE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Manual inputs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedTextField(
                            value = homeTeam,
                            onValueChange = { homeTeam = it },
                            label = { Text("Home team") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = awayTeam,
                            onValueChange = { awayTeam = it },
                            label = { Text("Away team") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = homeXg,
                                onValueChange = { homeXg = it },
                                label = { Text("Home xG") },
                                supportingText = { Text("0.0–8.0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = awayXg,
                                onValueChange = { awayXg = it },
                                label = { Text("Away xG") },
                                supportingText = { Text("0.0–8.0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                try {
                                    val cached = FootballHistoryCacheStore(context.applicationContext).latest()
                                    val aliasJson = context.getSharedPreferences("history_gateway_settings", Context.MODE_PRIVATE)
                                        .getString("aliases_json", "[]") ?: "[]"
                                    val aliasMatcher = EntityAliasMatcher(EntityAliasJsonParser.parse(aliasJson))
                                    val homeAlias = aliasMatcher.resolve(AliasEntityType.PARTICIPANT, cached?.providerId.orEmpty(), null, homeTeam.trim()) as? AliasResolution.Matched
                                    val awayAlias = aliasMatcher.resolve(AliasEntityType.PARTICIPANT, cached?.providerId.orEmpty(), null, awayTeam.trim()) as? AliasResolution.Matched
                                    val input = if (cached != null && homeAlias != null && awayAlias != null) {
                                        val asOf = System.currentTimeMillis()
                                        val dataset = FootballHistoryAggregator.aggregate(
                                            cached.matches, cached.competitionId, cached.seasonId, asOf
                                        )
                                        FootballPredictionInputFactory.create(
                                            homeTeamId = homeAlias.canonicalId,
                                            awayTeamId = awayAlias.canonicalId,
                                            homeTeamName = homeTeam.trim(),
                                            awayTeamName = awayTeam.trim(),
                                            dataset = dataset,
                                            asOfEpochMs = asOf
                                        ).predictionInput
                                    } else {
                                        PredictionInput(
                                            homeTeam = homeTeam.trim(),
                                            awayTeam = awayTeam.trim(),
                                            homeExpectedGoals = homeXg.toDoubleOrNull()
                                                ?: throw IllegalArgumentException("Enter valid manual xG values or sync verified history and aliases."),
                                            awayExpectedGoals = awayXg.toDoubleOrNull()
                                                ?: throw IllegalArgumentException("Enter valid manual xG values or sync verified history and aliases."),
                                            homeMatchesUsed = 0,
                                            awayMatchesUsed = 0,
                                            dataAgeMinutes = 0
                                        )
                                    }
                                    val result = PredictionEngine.predict(input)
                                    val record = PredictionRecord.create(input, result)
                                    historyStore.save(record)
                                    latest = record
                                    aiExplanation = null
                                    aiStatus = ""
                                    history = historyStore.recent(100)
                                    status = if (input.homeMatchesUsed > 0 && input.awayMatchesUsed > 0) "Prediction generated from verified, alias-resolved historical results and saved locally." else "Manual xG scenario calculated and saved locally; evidence remains LIMITED."
                                } catch (error: Exception) {
                                    status = error.message ?: "Could not calculate this scenario."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Generate & save football scenario") }
                        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Sync licensed finished results in Settings and define exact participant/competition aliases to derive venue-adjusted xG automatically. If history is unavailable or names do not resolve, the manual inputs remain illustrative and LIMITED.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (selectedSport.availability == ModelAvailability.MODEL_PIPELINE_PENDING) {
            item { SportModelPendingCard(selectedSport) }
        } else {
            item { SpecialistPredictionCard(selectedSport, selectedFixture) }
        }
        if (selectedSport.id != "virtual-sports") {
        }

        if (selectedSport.id == "football" || selectedSport.id == "uefa-champions-league") {
            latest?.let { record ->
                item {
                    PredictionResultCard(
                        result = record.result,
                        homeTeam = record.input.homeTeam,
                        awayTeam = record.input.awayTeam,
                        aiExplanation = aiExplanation,
                        aiStatus = aiStatus,
                        explaining = explaining,
                        onExplain = {
                            scope.launch {
                                explaining = true
                                aiStatus = "Requesting a constrained model explanation…"
                                try {
                                    aiExplanation = requestPredictionExplanation(context, record)
                                    aiStatus = "Explanation generated. The statistical probabilities were not changed."
                                } catch (error: Exception) {
                                    aiStatus = "AI explanation failed: " + (error.message ?: error.javaClass.simpleName)
                                } finally {
                                    explaining = false
                                }
                            }
                        }
                    )
                }
                item {
                    MarketValueComparisonCard(
                        outcomeNames = listOf(record.input.homeTeam, "Draw", record.input.awayTeam),
                        modelProbabilities = listOf(
                            record.result.homeWinProbability,
                            record.result.drawProbability,
                            record.result.awayWinProbability
                        ),
                        evidenceQuality = record.result.evidenceQuality
                    )

                    BookmakerComparisonCard(
                        homeTeam = record.input.homeTeam,
                        awayTeam = record.input.awayTeam,
                        outcomeNames = listOf(record.input.homeTeam, "Draw", record.input.awayTeam),
                        modelProbabilities = listOf(
                            record.result.homeWinProbability,
                            record.result.drawProbability,
                            record.result.awayWinProbability
                        )
                    )
                }
            }
            item {
                Text(if (selectedSport.id == "uefa-champions-league") "UEFA Champions League / Football prediction history" else "Football prediction history", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (history.isEmpty()) {
                item {
                    Text("Your saved football scenarios will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        history.take(8).forEach { record ->
                            PredictionHistoryCard(
                                record = record,
                                onSettle = { outcome ->
                                    historyStore.settle(record.id, outcome)
                                    history = historyStore.recent(100)
                                }
                            )
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FOOTBALL TRACKING · LAST 100", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Settled predictions: ${metrics.settledCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (metrics.accuracy == null) "Accuracy: awaiting settled results"
                            else "Accuracy: ${formatPercent(metrics.accuracy)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            if (metrics.brierScore == null) "Brier score: awaiting settled results"
                            else "Multiclass Brier score: ${String.format(java.util.Locale.US, "%.3f", metrics.brierScore)} (lower is better)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EloPredictionLabCard(sport: SportDefinition) {
    var participantA by rememberSaveable(sport.id) { mutableStateOf("") }
    var participantB by rememberSaveable(sport.id) { mutableStateOf("") }
    var ratingA by rememberSaveable(sport.id) { mutableStateOf("1500") }
    var ratingB by rememberSaveable(sport.id) { mutableStateOf("1500") }
    var deviationA by rememberSaveable(sport.id) { mutableStateOf("75") }
    var deviationB by rememberSaveable(sport.id) { mutableStateOf("75") }
    var matchesA by rememberSaveable(sport.id) { mutableStateOf("25") }
    var matchesB by rememberSaveable(sport.id) { mutableStateOf("25") }
    var dataAge by rememberSaveable(sport.id) { mutableStateOf("30") }
    var contextAdvantage by rememberSaveable(sport.id) { mutableStateOf("0") }
    var prediction by remember { mutableStateOf<EloContestPrediction?>(null) }
    var status by remember { mutableStateOf("Enter verified rating snapshots to calculate a two-outcome baseline.") }

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("PLAYER RATING · ELO BASELINE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Two-outcome head-to-head model for ${sport.displayName}.")
            OutlinedTextField(
                value = participantA, onValueChange = { participantA = it },
                label = { Text("Participant A") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = participantB, onValueChange = { participantB = it },
                label = { Text("Participant B") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ratingA, onValueChange = { ratingA = it }, label = { Text("A rating") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ratingB, onValueChange = { ratingB = it }, label = { Text("B rating") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = deviationA, onValueChange = { deviationA = it }, label = { Text("A rating uncertainty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = deviationB, onValueChange = { deviationB = it }, label = { Text("B rating uncertainty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = matchesA, onValueChange = { matchesA = it }, label = { Text("A rated matches") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = matchesB, onValueChange = { matchesB = it }, label = { Text("B rated matches") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dataAge, onValueChange = { dataAge = it }, label = { Text("Data age · minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = contextAdvantage, onValueChange = { contextAdvantage = it },
                    label = { Text("A context advantage") },
                    supportingText = { Text("Rating points; default 0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    try {
                        val input = EloContestInput(
                            participantA = participantA.trim(),
                            participantB = participantB.trim(),
                            ratingA = ratingA.toDoubleOrNull() ?: throw IllegalArgumentException("Enter a valid A rating."),
                            ratingB = ratingB.toDoubleOrNull() ?: throw IllegalArgumentException("Enter a valid B rating."),
                            ratingDeviationA = deviationA.toDoubleOrNull() ?: throw IllegalArgumentException("Enter a valid A rating uncertainty."),
                            ratingDeviationB = deviationB.toDoubleOrNull() ?: throw IllegalArgumentException("Enter a valid B rating uncertainty."),
                            matchesRatedA = matchesA.toIntOrNull() ?: throw IllegalArgumentException("Enter a valid A match count."),
                            matchesRatedB = matchesB.toIntOrNull() ?: throw IllegalArgumentException("Enter a valid B match count."),
                            dataAgeMinutes = dataAge.toIntOrNull() ?: throw IllegalArgumentException("Enter a valid data age."),
                            participantAContextAdvantage = contextAdvantage.toDoubleOrNull()
                                ?: throw IllegalArgumentException("Enter a valid context adjustment.")
                        )
                        prediction = SportPredictionRouter.predictHeadToHead(sport.id, input)
                        status = "Calculated from the supplied ratings. Source verification is still required."
                    } catch (error: Exception) {
                        prediction = null
                        status = error.message ?: "Could not calculate this scenario."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Calculate head-to-head probability") }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            prediction?.let { result ->
                HorizontalDivider()
                Text("MODELLED WIN PROBABILITY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(participantA.ifBlank { "Participant A" }, style = MaterialTheme.typography.labelMedium)
                        Text(formatPercent(result.participantAWinProbability), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(participantB.ifBlank { "Participant B" }, style = MaterialTheme.typography.labelMedium)
                        Text(formatPercent(result.participantBWinProbability), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                }
                LinearProgressIndicator(
                    progress = { result.participantAWinProbability.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Evidence: ${result.evidenceQuality.name}", style = MaterialTheme.typography.labelMedium)
                Text("Model: ${result.modelName}", style = MaterialTheme.typography.bodySmall)
                MarketValueComparisonCard(
                    outcomeNames = listOf(
                        participantA.ifBlank { "Participant A" },
                        participantB.ifBlank { "Participant B" }
                    ),
                    modelProbabilities = listOf(
                        result.participantAWinProbability,
                        result.participantBWinProbability
                    ),
                    evidenceQuality = result.evidenceQuality
                )
            }
            Text(
                "This generic Elo baseline uses rating snapshots, uncertainty, sample counts and data age only. It does not yet model court surface, serve/return, legs, frames, sets, player form or event-specific formats. Inputs are not independently verified, and these scenarios are not yet saved to history.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GameAnalysisPlaybookCard(sport: SportDefinition) {
    val profile = remember(sport.id) { GameAnalysisPlaybook.forSport(sport.id) }
    var expanded by rememberSaveable(sport.id) { mutableStateOf(false) }

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("GAME-BY-GAME ANALYSIS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(sport.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(profile.matchupFocus, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide analysis techniques" else "Show analysis techniques")
            }
            if (expanded) {
                Text("PRE-MATCH CHECKLIST", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                profile.preMatchChecklist.forEachIndexed { index, check ->
                    Text("${index + 1}. $check", style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                Text("MARKET SELECTION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(profile.marketApproach, style = MaterialTheme.typography.bodySmall)
                Text("IN-PLAY FACTORS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(profile.inPlayChecks, style = MaterialTheme.typography.bodySmall)
                Text("PASS / NO-PLAY CONDITIONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                profile.passConditions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                HorizontalDivider()
                Text("RESPONSIBLE ANALYSIS RULES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                GameAnalysisPlaybook.corePrinciples.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun MarketValueComparisonCard(
    outcomeNames: List<String>,
    modelProbabilities: List<Double>,
    evidenceQuality: EvidenceQuality
) {
    var odds by remember(outcomeNames) { mutableStateOf(List(outcomeNames.size) { "" }) }
    var report by remember(outcomeNames, modelProbabilities) {
        mutableStateOf<com.cndrih.aigaming.domain.MarketValueReport?>(null)
    }
    var status by remember { mutableStateOf("Enter the current decimal odds for each mutually exclusive outcome.") }

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ODDS & VALUE CHECK", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Compare your model with a no-vig market price. This is analysis, not a bet instruction.")
            outcomeNames.forEachIndexed { index, name ->
                OutlinedTextField(
                    value = odds[index],
                    onValueChange = { value ->
                        odds = odds.toMutableList().also { it[index] = value }
                    },
                    label = { Text("$name decimal odds") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = {
                    try {
                        val quotes = outcomeNames.mapIndexed { index, name ->
                            MarketOutcomeQuote(
                                outcomeName = name,
                                decimalOdds = odds[index].toDoubleOrNull()
                                    ?: throw IllegalArgumentException("Enter valid decimal odds for $name.")
                            )
                        }
                        report = MarketValueAnalyzer.analyze(
                            quotes = quotes,
                            modelProbabilities = modelProbabilities,
                            evidenceQuality = evidenceQuality,
                            modelCalibrationVerified = false
                        )
                        status = when (report?.status) {
                            com.cndrih.aigaming.domain.MarketReviewStatus.LIMITED_EVIDENCE ->
                                "LIMITED EVIDENCE: this comparison must not be used as a selection."
                            com.cndrih.aigaming.domain.MarketReviewStatus.MODEL_NOT_CALIBRATED ->
                                "RESEARCH ONLY: the model has not passed walk-forward calibration. Positive edges are not betting recommendations."
                            com.cndrih.aigaming.domain.MarketReviewStatus.POSITIVE_EDGE_REQUIRES_REVIEW ->
                                "Positive model-price difference detected. This requires independent validation; it is not a bet instruction."
                            else -> "No positive expected-return outcome identified by this model."
                        }
                    } catch (error: Exception) {
                        report = null
                        status = error.message ?: "Could not compare this market."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Compare odds with model") }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            report?.let { result ->
                HorizontalDivider()
                Text("Bookmaker overround: ${String.format(java.util.Locale.US, "%.2f%%", result.overround * 100.0)}")
                result.outcomes.forEach { outcome ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(outcome.outcomeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("No-vig market: ${formatPercent(outcome.noVigMarketProbability)} · Model: ${formatPercent(outcome.modelProbability)}")
                        Text("Probability edge: ${String.format(java.util.Locale.US, "%+.2f pp", outcome.probabilityEdge * 100.0)}")
                        Text("Expected return per 1 unit stake: ${String.format(java.util.Locale.US, "%+.3f", outcome.expectedReturnPerUnitStake)}")
                        Text("Model fair odds: ${outcome.modelFairOdds?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "N/A"}")
                    }
                }
                Text(
                    "The model is currently uncalibrated. Do not treat a positive expected return as evidence of a real or repeatable edge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}



@Composable
internal fun BookmakerComparisonCard(
    homeTeam: String,
    awayTeam: String,
    outcomeNames: List<String>,
    modelProbabilities: List<Double>
) {
    val context = LocalContext.current
    val settingsStore = remember { OddsApiSettingsStore(context.applicationContext) }
    val settings = remember { settingsStore.settings() }
    val apiKey = remember { settingsStore.apiKey() }
    val aiCurrencyStore = remember { AiCurrencyRateStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val predictedIndex = modelProbabilities.indices.maxByOrNull { modelProbabilities[it] } ?: 0
    val predictedSelection = outcomeNames.getOrNull(predictedIndex).orEmpty()
    val predictedProbability = modelProbabilities.getOrElse(predictedIndex) { 0.0 }
    var stake by rememberSaveable(homeTeam, awayTeam) { mutableStateOf("10.00") }
    var payoutCurrency by rememberSaveable(homeTeam, awayTeam) { mutableStateOf("USD") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var fxQuote by remember(payoutCurrency) { mutableStateOf(aiCurrencyStore.latest(payoutCurrency, "PGK")) }
    var fxLoading by remember { mutableStateOf(false) }
    var matchedEvent by remember(homeTeam, awayTeam) { mutableStateOf<OddsApiEvent?>(null) }
    var retrievedAt by remember(homeTeam, awayTeam) { mutableStateOf<Long?>(null) }
    var status by remember(homeTeam, awayTeam) {
        mutableStateOf("Fetch bookmaker quotes for this exact event. Configure an Odds API key in Settings first.")
    }
    var loading by remember { mutableStateOf(false) }

    val offers = matchedEvent?.bookmakers.orEmpty().mapNotNull { bookmaker ->
        val market = bookmaker.markets.firstOrNull { it.key == "h2h" } ?: return@mapNotNull null
        val selection = market.outcomes.firstOrNull {
            EventNameMatcher.isSameSelection(predictedSelection, it.name)
        } ?: return@mapNotNull null
        Triple(
            BookmakerPlatformCatalog.resolve(bookmaker.key, bookmaker.title),
            selection,
            bookmaker.lastUpdateEpochMs
        )
    }.sortedByDescending { it.second.decimalOdds }

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("BOOKMAKER COMPARISON", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("External platforms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Predicted outcome: " + predictedSelection + " · " + formatPercent(predictedProbability))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = stake,
                    onValueChange = { stake = it },
                    label = { Text("Illustrative stake (" + payoutCurrency + ")") },
                    supportingText = { Text("Calculator only; not a suggested stake.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    OutlinedButton(onClick = { currencyMenuExpanded = true }) { Text(payoutCurrency) }
                    DropdownMenu(expanded = currencyMenuExpanded, onDismissRequest = { currencyMenuExpanded = false }) {
                        listOf("PGK", "USD", "AUD", "EUR", "GBP", "NZD", "FJD", "SGD", "JPY").forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code) },
                                onClick = { payoutCurrency = code; currencyMenuExpanded = false }
                            )
                        }
                    }
                }
            }
            if (payoutCurrency != "PGK") {
                OutlinedButton(
                    enabled = !fxLoading,
                    onClick = {
                        scope.launch {
                            fxLoading = true
                            try {
                                val aiStore = AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() }
                                val profile = aiStore.activeProfile() ?: error("Add an OpenAI-compatible AI profile in Settings.")
                                val aiKey = aiStore.apiKey(profile.id) ?: error("Save an API key for the active AI profile.")
                                val webKey = SecureApiKeyStore(context.applicationContext).read("brave_search")
                                    ?: error("Add a Brave Search API key in Settings.")
                                val fresh = AiSportsResearchAgent().researchCurrency(
                                    AiProviderConfig(profile.baseUrl, profile.model, aiKey, profile.apiKeyHeader, profile.apiKeyPrefix),
                                    webKey, payoutCurrency, "PGK"
                                )
                                aiCurrencyStore.save(fresh)
                                fxQuote = aiCurrencyStore.latest(payoutCurrency, "PGK")
                            } catch (error: Exception) {
                                status = "AI currency research failed: " + (error.message ?: error.javaClass.simpleName)
                                fxQuote = aiCurrencyStore.latest(payoutCurrency, "PGK")
                            } finally { fxLoading = false }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (fxLoading) "Researching exchange rate…" else "AI research " + payoutCurrency + " → PGK rate") }
                if (fxLoading) ShimmerSkeletonContent(lines = 2, showLeadingAvatar = false)
            }
            Button(
                enabled = !loading,
                onClick = {
                    scope.launch {
                        loading = true
                        matchedEvent = null
                        retrievedAt = null
                        status = "Fetching the latest bookmaker prices…"
                        try {
                            val secret = apiKey.orEmpty()
                            require(secret.isNotBlank()) { "Save an Odds API key in Settings before fetching bookmaker prices." }
                            val configuredOddsBase = context.getSharedPreferences("odds_api_settings", Context.MODE_PRIVATE).getString("base_url", "https://api.the-odds-api.com") ?: "https://api.the-odds-api.com"
                            val snapshot = OddsApiClient(baseUrl = configuredOddsBase).fetchEventOdds(
                                apiKey = secret,
                                sportKey = settings.sportKey,
                                regions = settings.regions,
                                markets = "h2h"
                            )
                            retrievedAt = snapshot.retrievedAtEpochMs
                            val eventMatch = snapshot.events.firstOrNull {
                                EventNameMatcher.isExactMatch(
                                    requestedHome = homeTeam,
                                    requestedAway = awayTeam,
                                    feedHome = it.homeTeam,
                                    feedAway = it.awayTeam
                                )
                            }
                            matchedEvent = eventMatch
                            if (eventMatch != null) {
                                withContext(Dispatchers.IO) {
                                    val eventStore = CanonicalEventStore(context.applicationContext)
                                    try {
                                        eventStore.upsertEvent(
                                            OddsApiEventMapper.map(eventMatch, snapshot.retrievedAtEpochMs)
                                        )
                                    } finally {
                                        eventStore.close()
                                    }
                                }
                            }
                            status = if (matchedEvent == null) {
                                "No exact event match was returned. Check the sport key and region in Settings; no unrelated prices are shown."
                            } else {
                                "Matched " + matchedEvent!!.homeTeam + " vs " + matchedEvent!!.awayTeam +
                                    ". Event saved to the canonical sports store."
                            }
                        } catch (error: Exception) {
                            status = error.message ?: "Could not fetch bookmaker prices."
                        } finally {
                            loading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (loading) "Fetching…" else "Fetch latest bookmaker prices") }
            if (loading) ShimmerSkeletonContent(lines = 3, showLeadingAvatar = true)
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            matchedEvent?.let { event ->
                HorizontalDivider()
                Text(event.homeTeam + " vs " + event.awayTeam, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Event time: " + java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(event.commenceTimeEpochMs)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Current quotes for the highest-probability model outcome · H2H market")
                val stakeValue = stake.toDoubleOrNull()
                if (stakeValue == null || !stakeValue.isFinite() || stakeValue <= 0.0) {
                    Text("Enter a valid positive amount to calculate the illustrative payout.")
                } else if (offers.isEmpty()) {
                    Text("The matched event has no returned H2H price for '" + predictedSelection + "'.")
                } else {
                    offers.forEachIndexed { index, offer ->
                        val platform = offer.first
                        val quote = offer.second
                        val updateTime = offer.third
                        val estimate = runCatching {
                            BookmakerPayoutCalculator.calculate(stakeValue, quote.decimalOdds)
                        }.getOrNull()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (platform.logoUrl != null) {
                                AsyncImage(
                                    model = platform.logoUrl,
                                    contentDescription = platform.displayName + " site icon",
                                    modifier = Modifier.size(34.dp)
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(34.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(platform.displayName.take(1).uppercase(), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(platform.displayName, fontWeight = FontWeight.Bold)
                                Text(
                                    "Odds " + String.format(java.util.Locale.US, "%.2f", quote.decimalOdds) + " · " + predictedSelection,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (estimate != null) {
                                    Text(
                                        payoutCurrency + " " + String.format(java.util.Locale.US, "%,.2f", estimate.grossReturn) +
                                            " gross · " + payoutCurrency + " " + String.format(java.util.Locale.US, "%,.2f", estimate.netProfit) + " net if it wins",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (payoutCurrency == "PGK") {
                                        Text("PGK K" + String.format(java.util.Locale.US, "%,.2f", estimate.grossReturn) + " gross return")
                                    } else {
                                        val rate = fxQuote?.targetPerUnit
                                        if (rate != null && rate.isFinite() && rate > 0.0) {
                                            val grossPng = AiCurrencyMath.convert(estimate.grossReturn, rate)
                                            val netPng = AiCurrencyMath.convert(estimate.netProfit, rate)
                                            Text(
                                                "≈ PGK K" + String.format(java.util.Locale.US, "%,.2f", grossPng) +
                                                    " gross · K" + String.format(java.util.Locale.US, "%,.2f", netPng) + " net",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                "AI web-researched rate: 1 $payoutCurrency = " +
                                                    String.format(java.util.Locale.US, "%.6f", rate) + " PGK · " +
                                                    (fxQuote?.rateDate ?: "date not identified"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text("Use the AI research button above to find a sourced PGK reference rate.")
                                        }
                                    }
                                }
                                val effectiveUpdate = updateTime ?: retrievedAt
                                if (effectiveUpdate != null) {
                                    val stale = System.currentTimeMillis() - effectiveUpdate > 5 * 60 * 1000L
                                    Text(
                                        (if (updateTime == null) "Retrieved " else "Bookmaker updated ") +
                                            java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                                                .format(java.util.Date(effectiveUpdate)) +
                                            (if (stale) " · Possibly stale" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (stale) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "PNG access / authorization not verified",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            platform.website?.let { website ->
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(website)))
                                    }.onFailure {
                                        status = "Could not open the platform website on this device."
                                    }
                                }) { Text("Open") }
                            }
                        }
                        if (index < offers.lastIndex) HorizontalDivider()
                    }
                }
                retrievedAt?.let {
                    Text(
                        "Feed retrieved " + java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                            .format(java.util.Date(it)) + ". The odds feed does not confirm operator availability or licensing in PNG.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "Decimal odds are ratios, not currencies. Only stake and payout amounts are converted. FX reference data is published daily; actual bookmaker/bank conversion, fees and settlement can differ. AIGaming does not place bets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SportModelPendingCard(sport: SportDefinition) {
    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("MODEL PIPELINE IN DEVELOPMENT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
            Text(sport.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(sport.modelApproach, style = MaterialTheme.typography.bodyMedium)
            Text(
                "This category is registered, but a validated statistical prediction engine and provider data pipeline are not available yet. AIGaming will not generate placeholder probabilities for it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Planned markets: ${sport.primaryMarkets.joinToString(" · ")}", style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun loadActiveAiProviderConfig(context: Context): AiProviderConfig {
    val store = AiProviderProfileStore(context.applicationContext)
    store.ensureLegacyProfile()
    val profile = store.activeProfile() ?: throw IllegalStateException("Add an AI provider profile in Settings.")
    val key = store.apiKey(profile.id) ?: throw IllegalStateException("Save an API key for the active AI profile in Settings.")
    return AiProviderConfig(profile.baseUrl, profile.model, key, profile.apiKeyHeader, profile.apiKeyPrefix)
}

private suspend fun requestPredictionExplanation(context: Context, record: PredictionRecord): String {
    val config = loadActiveAiProviderConfig(context)
    val prompt = buildString {
        append("Match: ").append(record.input.homeTeam).append(" vs ").appendLine(record.input.awayTeam)
        append("Home xG entered: ").appendLine(record.input.homeExpectedGoals)
        append("Away xG entered: ").appendLine(record.input.awayExpectedGoals)
        append("Home win probability: ").appendLine(formatPercent(record.result.homeWinProbability))
        append("Draw probability: ").appendLine(formatPercent(record.result.drawProbability))
        append("Away win probability: ").appendLine(formatPercent(record.result.awayWinProbability))
        append("Over 2.5 probability: ").appendLine(formatPercent(record.result.over25Probability))
        append("Both teams to score probability: ").appendLine(formatPercent(record.result.bothTeamsToScoreProbability))
        append("Evidence quality: ").appendLine(record.result.evidenceQuality.name)
        append("Model: ").appendLine(record.result.modelName)
        appendLine()
        append("Explain the mathematical implications and uncertainty using only these inputs. The xG values were manually entered and are not independently verified. Do not invent form, injuries, lineups, weather, news or odds. Do not alter probabilities, recommend a wager, or claim certainty. State that this is limited scenario analysis.")
    }
    val response = OpenAiCompatibleClient().complete(
        config = config,
        systemPrompt = "Explain supplied sports model outputs conservatively. Treat provided values as the entire evidence base. Never fabricate missing facts or promise an outcome.",
        userPrompt = prompt
    )
    return response.text
}
@Composable
private fun PredictionResultCard(
    result: PredictionResult,
    homeTeam: String,
    awayTeam: String,
    aiExplanation: String?,
    aiStatus: String,
    explaining: Boolean,
    onExplain: () -> Unit
) {
    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("SCENARIO OUTPUT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(result.modelName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Evidence quality: ${result.evidenceQuality.name}", style = MaterialTheme.typography.labelMedium)
            HorizontalDivider()
            Text("1X2 probabilities", fontWeight = FontWeight.Bold)
            ProbabilityLine(homeTeam + " win", result.homeWinProbability)
            ProbabilityLine("Draw", result.drawProbability)
            ProbabilityLine(awayTeam + " win", result.awayWinProbability)
            HorizontalDivider()
            ProbabilityLine("Over 2.5 goals", result.over25Probability)
            ProbabilityLine("Both teams to score", result.bothTeamsToScoreProbability)
            Text("Most likely scorelines", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(
                result.mostLikelyScores.joinToString("  ·  ") {
                    "${it.homeGoals}-${it.awayGoals} (${formatPercent(it.probability)})"
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "The model assumes independent Poisson goal counts. It does not account for lineups, injuries, venue, weather, game state or unverified form data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onExplain,
                enabled = !explaining,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (explaining) "Generating explanation…" else "Generate AI explanation") }
            if (explaining) ShimmerSkeletonContent(lines = 3, showLeadingAvatar = false)
            if (aiStatus.isNotBlank()) {
                Text(aiStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            aiExplanation?.let { explanation ->
                HorizontalDivider()
                Text("AI EXPLANATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(explanation, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ProbabilityLine(label: String, probability: Double) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(formatPercent(probability), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PredictionHistoryCard(
    record: PredictionRecord,
    onSettle: (MatchOutcome) -> Unit,
    allowSettle: Boolean = true
) {
    Card(shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                record.input.homeTeam + " vs " + record.input.awayTeam,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "xG ${record.input.homeExpectedGoals}–${record.input.awayExpectedGoals} · Home ${formatPercent(record.result.homeWinProbability)} · Draw ${formatPercent(record.result.drawProbability)} · Away ${formatPercent(record.result.awayWinProbability)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (record.actualOutcome == null && allowSettle) {
                Text("Mark the verified match result:", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onSettle(MatchOutcome.HOME_WIN) }) { Text("Home win") }
                    TextButton(onClick = { onSettle(MatchOutcome.DRAW) }) { Text("Draw") }
                    TextButton(onClick = { onSettle(MatchOutcome.AWAY_WIN) }) { Text("Away win") }
                }
            } else if (record.actualOutcome != null) {
                Text(
                    "Settled result: ${record.actualOutcome.name.replace('_', ' ')}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text("Not settled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatPercent(value: Double): String =
    String.format(java.util.Locale.US, "%.1f%%", value * 100.0)

@Composable
private fun InsightsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val historyStore = remember { PredictionHistoryStore(context.applicationContext) }
    val records = remember { historyStore.recent(1000) }
    val metrics = remember(records) { PredictionMetrics.from(records) }
    val settledCount = metrics.settledCount
    val initialPage = remember { historyStore.page(offset = 0, pageSize = 20) }
    var visibleRecords by remember { mutableStateOf(initialPage.records) }
    var nextOffset by remember { mutableIntStateOf(initialPage.nextOffset) }
    var totalRecords by remember { mutableIntStateOf(initialPage.totalCount) }
    var hasMore by remember { mutableStateOf(initialPage.hasMore) }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Performance centre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("A transparent record of what the model gets right—and wrong.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp,
                draggedElevation = 0.dp,
                disabledElevation = 0.dp
            )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VERIFIED OUTCOME TRACKING", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("$settledCount settled scenarios", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        if (metrics.accuracy == null) "Accuracy: not available until outcomes are recorded"
                        else "Accuracy: ${formatPercent(metrics.accuracy)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        if (metrics.brierScore == null) "Brier score: not available yet"
                        else "Multiclass Brier score: ${String.format(java.util.Locale.US, "%.3f", metrics.brierScore)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Metrics use settled records from this device only. Accuracy is the share of settled outcomes whose most-probable 1X2 result was correct. Brier score is the multiclass squared-probability error; lower is better.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Text("Recent scenarios", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Showing ${visibleRecords.size} of $totalRecords saved scenarios", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (visibleRecords.isEmpty()) {
                Text("No saved scenarios yet. Generate one in Prediction Lab.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(visibleRecords, key = { it.id }) { record ->
            PredictionHistoryCard(record = record, onSettle = {}, allowSettle = false)
        }
        if (hasMore) {
            item {
                OutlinedButton(
                    onClick = {
                        val nextPage = historyStore.page(offset = nextOffset, pageSize = 20)
                        visibleRecords = visibleRecords + nextPage.records
                        nextOffset = nextPage.nextOffset
                        totalRecords = nextPage.totalCount
                        hasMore = nextPage.hasMore
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Load more prediction results") }
            }
        }
        item { VerifiedSportResultsSection() }
    }
}


@Composable
private fun VerifiedSportResultsSection() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val sports = remember { SportRegistry.all.filter { it.categoryType == SportCategoryType.SPORT } }
    var selectedSportId by remember { mutableStateOf("football") }
    var menuExpanded by remember { mutableStateOf(false) }
    var records by remember { mutableStateOf<List<com.cndrih.aigaming.domain.VerifiedSportHistoryRecord>>(emptyList()) }
    var nextOffset by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedSportId) {
        loading = true
        error = null
        try {
            val page = withContext(Dispatchers.IO) {
                val store = VerifiedSportHistoryStore(context)
                try { store.pageForSport(selectedSportId, pageSize = 20, offset = 0) }
                finally { store.close() }
            }
            records = page.records
            nextOffset = page.nextOffset
            totalCount = page.totalCount
            hasMore = page.hasMore
        } catch (failure: Exception) {
            error = failure.message ?: "Could not load verified results."
            records = emptyList()
            nextOffset = 0
            totalCount = 0
            hasMore = false
        } finally {
            loading = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Verified historical results", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Browse licensed, exact-alias-resolved provider results. Each page loads at most 20 records.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { menuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(sports.firstOrNull { it.id == selectedSportId }?.displayName ?: "Select sport")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                sports.forEach { sport ->
                    DropdownMenuItem(text = { Text(sport.displayName) }, onClick = {
                        selectedSportId = sport.id
                        menuExpanded = false
                    })
                }
            }
        }
        Text(if (loading) "Loading provider results…" else "Showing ${records.size} of $totalCount cached results",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        if (!loading && records.isEmpty() && error == null) {
            Text("No verified results are cached for this sport yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        records.forEach { record ->
            Card(shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp,
                draggedElevation = 0.dp,
                disabledElevation = 0.dp
            )) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(record.eventName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(record.startsAtEpochMs)) +
                            " · " + (record.canonicalCompetitionId ?: "Competition not mapped") +
                            " · " + (record.seasonId ?: "Season not mapped"),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(record.participants.joinToString("  ·  ") { participant ->
                        participant.canonicalParticipantId + ": " + (participant.score ?: "score unavailable") +
                            if (participant.isWinner == true || participant.rank == 1) " ✓" else ""
                    }, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Source: ${record.sourceId} · updated " +
                            java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(record.sourceUpdatedAtEpochMs)),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (hasMore) {
            OutlinedButton(
                enabled = !loading,
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        try {
                            val page = withContext(Dispatchers.IO) {
                                val store = VerifiedSportHistoryStore(context)
                                try { store.pageForSport(selectedSportId, pageSize = 20, offset = nextOffset) }
                                finally { store.close() }
                            }
                            records = records + page.records
                            nextOffset = page.nextOffset
                            totalCount = page.totalCount
                            hasMore = page.hasMore
                        } catch (failure: Exception) {
                            error = failure.message ?: "Could not load the next result page."
                        } finally {
                            loading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (loading) "Loading results…" else "Load more provider results") }
        }
    }
}


@Composable
private fun SettingsScreen(modifier: Modifier = Modifier, darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        runCatching { SecureApiKeyStore(context.applicationContext).clear("currencyapi") }
        context.getSharedPreferences("fx_provider_settings", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("currency_rate_cache", Context.MODE_PRIVATE).edit().clear().apply()
    }
    val prefs = remember { context.getSharedPreferences("provider_settings", android.content.Context.MODE_PRIVATE) }
    val aiProfileStore = remember { AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() } }
    var aiProfiles by remember { mutableStateOf(aiProfileStore.listProfiles()) }
    var activeAiProfileId by remember { mutableStateOf(aiProfileStore.activeProfile()?.id.orEmpty()) }
    val initialAiProfile = remember { aiProfileStore.activeProfile() }
    var providerName by remember { mutableStateOf(initialAiProfile?.name ?: (prefs.getString("provider_name", "My AI provider") ?: "My AI provider")) }
    var baseUrl by remember { mutableStateOf(initialAiProfile?.baseUrl ?: (prefs.getString("base_url", "https://api.openai.com/v1") ?: "https://api.openai.com/v1")) }
    var model by remember { mutableStateOf(initialAiProfile?.model ?: (prefs.getString("model", "gpt-4.1-mini") ?: "gpt-4.1-mini")) }
    var aiApiKeyHeader by remember { mutableStateOf(initialAiProfile?.apiKeyHeader ?: (prefs.getString("ai_key_header", "Authorization") ?: "Authorization")) }
    var aiApiKeyPrefix by remember { mutableStateOf(initialAiProfile?.apiKeyPrefix ?: (prefs.getString("ai_key_prefix", "Bearer ") ?: "Bearer ")) }
    var aiProfileMenuExpanded by remember { mutableStateOf(false) }
    var apiKey by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("No changes saved in this session.") }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sportsStore = remember { SportsProviderProfileStore(context.applicationContext) }
    var sportsProfiles by remember { mutableStateOf(sportsStore.listProfiles()) }
    var sportsProviderName by remember { mutableStateOf("") }
    var sportsBaseUrl by remember { mutableStateOf("https://api.example.com/v1") }
    var sportsFixturesPath by remember { mutableStateOf("/fixtures") }
    var sportsApiKeyHeader by remember { mutableStateOf("Authorization") }
    var sportsApiKeyPrefix by remember { mutableStateOf("Bearer ") }
    var sportsApiKey by remember { mutableStateOf("") }
    var sportsStatus by remember { mutableStateOf("Add an API that permits automated fixture access.") }
    var sportsTesting by remember { mutableStateOf(false) }
    val oddsStore = remember { OddsApiSettingsStore(context.applicationContext) }
    val savedOddsSettings = remember { oddsStore.settings() }
    var oddsApiSportKey by remember { mutableStateOf(savedOddsSettings.sportKey) }
    var oddsApiBaseUrl by remember { mutableStateOf(savedOddsSettings.baseUrl) }
    var oddsApiRegions by remember { mutableStateOf(savedOddsSettings.regions) }
    var oddsApiKey by remember { mutableStateOf("") }
    var oddsApiStatus by remember { mutableStateOf("No Odds API connection tested in this session.") }
    var oddsApiTesting by remember { mutableStateOf(false) }
    var oddsApiSports by remember { mutableStateOf<List<com.cndrih.aigaming.data.OddsApiSport>>(emptyList()) }
    var braveSearchKey by remember { mutableStateOf("") }
    var braveSearchStatus by remember { mutableStateOf("Configure Brave Search to enable AI web research.") }
    var braveSearchTesting by remember { mutableStateOf(false) }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Personalize your intelligence workspace.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("APPEARANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark theme")
                        Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("OPENAI-COMPATIBLE MODEL PROVIDERS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Save multiple named providers and switch the active model. Each API key is encrypted in its own Android Keystore slot.")
                    Box {
                        OutlinedButton(onClick = { aiProfileMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Active profile: " + (aiProfiles.firstOrNull { it.id == activeAiProfileId }?.name ?: "New profile"))
                        }
                        DropdownMenu(expanded = aiProfileMenuExpanded, onDismissRequest = { aiProfileMenuExpanded = false }) {
                            aiProfiles.forEach { profile ->
                                DropdownMenuItem(text = { Text(profile.name + " · " + profile.model) }, onClick = {
                                    activeAiProfileId = profile.id
                                    providerName = profile.name
                                    baseUrl = profile.baseUrl
                                    model = profile.model
                                    aiApiKeyHeader = profile.apiKeyHeader
                                    aiApiKeyPrefix = profile.apiKeyPrefix
                                    apiKey = ""
                                    aiProfileMenuExpanded = false
                                    status = if (aiProfileStore.apiKey(profile.id).isNullOrBlank()) "Profile selected; add its API key." else "Profile selected; encrypted API key is stored."
                                })
                            }
                            DropdownMenuItem(text = { Text("Create a new profile") }, onClick = {
                                activeAiProfileId = ""
                                providerName = ""
                                baseUrl = "https://api.openai.com/v1"
                                model = ""
                                aiApiKeyHeader = "Authorization"
                                aiApiKeyPrefix = "Bearer "
                                apiKey = ""
                                aiProfileMenuExpanded = false
                            })
                        }
                    }
                    OutlinedTextField(providerName, { providerName = it }, label = { Text("Provider name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(baseUrl, { baseUrl = it }, label = { Text("API base URL") }, supportingText = { Text("Example: https://api.openai.com/v1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(model, { model = it }, label = { Text("Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(aiApiKeyHeader, { aiApiKeyHeader = it }, label = { Text("API key header") }, supportingText = { Text("Default: Authorization") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(aiApiKeyPrefix, { aiApiKeyPrefix = it }, label = { Text("API key prefix") }, supportingText = { Text("Default: Bearer + space") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        apiKey, { apiKey = it },
                        label = { Text("API key (leave blank to keep current key)") },
                        singleLine = true,
                        visualTransformation = if (showKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        enabled = !testing,
                        onClick = {
                            scope.launch {
                                testing = true
                                status = "Testing provider connection…"
                                try {
                                    val secret = apiKey.takeIf { it.isNotBlank() } ?: activeAiProfileId.takeIf { it.isNotBlank() }?.let(aiProfileStore::apiKey).orEmpty()
                                    val result = OpenAiCompatibleClient().complete(
                                        AiProviderConfig(
                                            baseUrl.trim().trimEnd('/'),
                                            model.trim(),
                                            secret,
                                            aiApiKeyHeader.trim(),
                                            aiApiKeyPrefix
                                        ),
                                        "You are a connection test. Reply briefly.",
                                        "Reply with exactly: AIGaming connection successful"
                                    )
                                    status = "Connection successful: " + (result.model ?: model)
                                } catch (error: Exception) {
                                    status = "Connection failed: " + (error.message ?: error.javaClass.simpleName)
                                } finally {
                                    testing = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (testing) "Testing…" else "Test connection") }
                    Button(
                        onClick = {
                            val normalized = baseUrl.trim().trimEnd('/')
                            if (!normalized.startsWith("https://") && !normalized.startsWith("http://10.0.2.2")) {
                                status = "Use HTTPS for remote providers. HTTP is limited to Android emulator localhost."
                            } else if (model.isBlank() || normalized.isBlank()) {
                                status = "Base URL and model ID are required."
                            } else {
                                try {
                                    val profileId = providerName.trim().lowercase(java.util.Locale.US)
                                        .replace(Regex("[^a-z0-9._-]+"), "-").trim('-', '.', '_')
                                        .take(64).let { if (it.length < 2) "ai-provider" else it }
                                    val profile = AiProviderProfile(
                                        id = profileId,
                                        name = providerName.trim(),
                                        baseUrl = normalized,
                                        model = model.trim(),
                                        apiKeyHeader = aiApiKeyHeader.trim(),
                                        apiKeyPrefix = aiApiKeyPrefix
                                    )
                                    aiProfileStore.saveProfile(profile, apiKey.takeIf { it.isNotBlank() }, activate = true)
                                    aiProfiles = aiProfileStore.listProfiles()
                                    activeAiProfileId = profile.id
                                    prefs.edit().putString("provider_name", providerName.trim())
                                        .putString("base_url", normalized).putString("model", model.trim())
                                        .putString("ai_key_header", aiApiKeyHeader.trim())
                                        .putString("ai_key_prefix", aiApiKeyPrefix).apply()
                                    apiKey = ""
                                    status = "AI profile saved and activated. Its API key is encrypted on this device."
                                } catch (error: Exception) {
                                    status = "Could not save AI profile: ${error.message ?: error.javaClass.simpleName}"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save provider settings") }
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (aiProfiles.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Saved AI profiles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        aiProfiles.forEach { profile ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(profile.name + if (profile.id == activeAiProfileId) " · Active" else "", fontWeight = FontWeight.SemiBold)
                                    Text(profile.model + " · " + profile.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (aiProfileStore.apiKey(profile.id).isNullOrBlank()) "API key not saved" else "Encrypted API key saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    aiProfileStore.deleteProfile(profile.id)
                                    aiProfiles = aiProfileStore.listProfiles()
                                    activeAiProfileId = aiProfileStore.activeProfile()?.id.orEmpty()
                                    status = "Deleted profile and its encrypted credential."
                                }) { Text("Delete") }
                            }
                        }
                    }
                    Text("Keys are encrypted using Android Keystore. Never share screenshots of your API key.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI WEB SEARCH & BACKGROUND RESEARCH", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("The active AI model can call read-only web, recent-news and image-search functions. AIGaming executes them off the UI thread and returns source links for team/player research and exchange rates.")
                    OutlinedTextField(
                        value = braveSearchKey,
                        onValueChange = { braveSearchKey = it },
                        label = { Text("Brave Search API key (blank keeps saved key)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        enabled = !braveSearchTesting,
                        onClick = {
                            scope.launch {
                                braveSearchTesting = true
                                braveSearchStatus = "Testing read-only web search…"
                                try {
                                    val key = braveSearchKey.takeIf { it.isNotBlank() }
                                        ?: SecureApiKeyStore(context.applicationContext).read("brave_search").orEmpty()
                                    require(key.isNotBlank()) { "Enter a Brave Search API key first." }
                                    val count = BraveWebResearchClient().testConnection(key)
                                    braveSearchStatus = "Web search connected. Returned $count source pages in the test query."
                                } catch (error: Exception) {
                                    braveSearchStatus = "Web search test failed: " + (error.message ?: error.javaClass.simpleName)
                                } finally { braveSearchTesting = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (braveSearchTesting) "Testing…" else "Test web search") }
                    Button(
                        enabled = braveSearchKey.isNotBlank(),
                        onClick = {
                            try {
                                SecureApiKeyStore(context.applicationContext).save(braveSearchKey.trim(), "brave_search")
                                braveSearchKey = ""
                                braveSearchStatus = "Brave Search credential encrypted and saved on this device."
                            } catch (error: Exception) {
                                braveSearchStatus = error.message ?: "Could not save the web-search key."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save web-search key") }
                    OutlinedButton(
                        onClick = {
                            SecureApiKeyStore(context.applicationContext).clear("brave_search")
                            braveSearchKey = ""
                            braveSearchStatus = "Web-search key removed. Live AI web research is disabled."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Remove web-search key") }
                    Text(
                        braveSearchStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("The web-search API is the retrieval tool, not a currency conversion API. Exchange rates are sourced from web results and converted locally. Search/image access may require an eligible Brave plan.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SPORTS DATA PROVIDERS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Connect a licensed API or a feed whose terms permit automated access. API keys are encrypted separately for each provider.")
                    OutlinedTextField(
                        value = sportsProviderName,
                        onValueChange = { sportsProviderName = it },
                        label = { Text("Provider name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sportsBaseUrl,
                        onValueChange = { sportsBaseUrl = it },
                        label = { Text("API base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sportsFixturesPath,
                        onValueChange = { sportsFixturesPath = it },
                        label = { Text("Fixtures endpoint path") },
                        supportingText = { Text("Example: /v1/fixtures") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sportsApiKeyHeader,
                        onValueChange = { sportsApiKeyHeader = it },
                        label = { Text("API key header") },
                        supportingText = { Text("Common values: Authorization or x-api-key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sportsApiKeyPrefix,
                        onValueChange = { sportsApiKeyPrefix = it },
                        label = { Text("API key prefix") },
                        supportingText = { Text("Use Bearer + space for bearer tokens; leave blank for raw keys.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sportsApiKey,
                        onValueChange = { sportsApiKey = it },
                        label = { Text("API key (optional if feed is public)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            try {
                                val id = sportsProviderName.trim().lowercase(java.util.Locale.US)
                                    .replace(Regex("[^a-z0-9._-]+"), "-")
                                    .trim('-', '.', '_')
                                    .take(64)
                                    .let { if (it.length < 2) "provider-$it" else it }
                                val profile = SportsProviderProfile(
                                    id = id,
                                    name = sportsProviderName.trim(),
                                    baseUrl = sportsBaseUrl.trim().trimEnd('/'),
                                    fixturesPath = sportsFixturesPath.trim(),
                                    apiKeyHeader = sportsApiKeyHeader.trim(),
                                    apiKeyPrefix = sportsApiKeyPrefix
                                )
                                sportsStore.saveProfile(profile, sportsApiKey.takeIf { it.isNotBlank() })
                                sportsApiKey = ""
                                sportsProfiles = sportsStore.listProfiles()
                                sportsStatus = "Provider profile saved. Its key is encrypted on this device."
                            } catch (error: Exception) {
                                sportsStatus = error.message ?: "Could not save provider profile."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save sports provider") }
                    OutlinedButton(
                        enabled = !sportsTesting,
                        onClick = {
                            scope.launch {
                                sportsTesting = true
                                sportsStatus = "Connecting to sports provider…"
                                try {
                                    val id = sportsProviderName.trim().lowercase(java.util.Locale.US)
                                        .replace(Regex("[^a-z0-9._-]+"), "-")
                                        .trim('-', '.', '_')
                                        .take(64)
                                        .let { if (it.length < 2) "provider-$it" else it }
                                    val profile = SportsProviderProfile(
                                        id = id,
                                        name = sportsProviderName.trim(),
                                        baseUrl = sportsBaseUrl.trim().trimEnd('/'),
                                        fixturesPath = sportsFixturesPath.trim(),
                                        apiKeyHeader = sportsApiKeyHeader.trim(),
                                        apiKeyPrefix = sportsApiKeyPrefix
                                    )
                                    val secret = sportsApiKey.takeIf { it.isNotBlank() }
                                        ?: sportsStore.apiKeyFor(profile.id)
                                    val snapshot = NormalizedSportsDataClient().fetchFixtures(profile, secret, "football")
                                    sportsStatus = "Connected to ${snapshot.providerName}: ${snapshot.fixtures.size} fixtures returned."
                                } catch (error: Exception) {
                                    sportsStatus = "Provider test failed: " + (error.message ?: error.javaClass.simpleName)
                                } finally {
                                    sportsTesting = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (sportsTesting) "Testing…" else "Test fixtures endpoint") }
                    if (sportsTesting) ShimmerSkeletonContent(lines = 2, showLeadingAvatar = false)
                    Text(sportsStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (sportsProfiles.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Saved providers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        sportsProfiles.forEach { profile ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(profile.baseUrl + profile.fixturesPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    TextButton(onClick = {
                                        sportsProviderName = profile.name
                                        sportsBaseUrl = profile.baseUrl
                                        sportsFixturesPath = profile.fixturesPath
                                        sportsApiKeyHeader = profile.apiKeyHeader
                                        sportsApiKeyPrefix = profile.apiKeyPrefix
                                        sportsApiKey = ""
                                        sportsStatus = "Editing ${profile.name}. Leave the key blank to keep its encrypted credential."
                                    }) { Text("Edit") }
                                    TextButton(onClick = {
                                        sportsStore.deleteProfile(profile.id)
                                        sportsProfiles = sportsStore.listProfiles()
                                        sportsStatus = "Removed ${profile.name} and its stored API key."
                                    }) { Text("Remove") }
                                }
                            }
                        }
                    }
                    Text(
                        "The test expects AIGaming's normalized JSON fixture schema. Most sports APIs need a provider-specific adapter. This does not scrape Bet365 or bypass access restrictions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            val historyPrefs = context.getSharedPreferences("history_gateway_settings", Context.MODE_PRIVATE)
            var historyGatewayUrl by remember { mutableStateOf(historyPrefs.getString("base_url", "") ?: "") }
            var historyGatewayToken by remember { mutableStateOf("") }
            var historySportId by remember { mutableStateOf(historyPrefs.getString("sport_id", "football") ?: "football") }
            var historyCompetitionId by remember { mutableStateOf(historyPrefs.getString("competition_id", "") ?: "") }
            var historySeasonId by remember { mutableStateOf(historyPrefs.getString("season_id", "") ?: "") }
            var historyFromEpoch by remember { mutableStateOf(historyPrefs.getString("from_epoch_ms", "1704067200000") ?: "1704067200000") }
            var historyToEpoch by remember { mutableStateOf(historyPrefs.getString("to_epoch_ms", System.currentTimeMillis().toString()) ?: System.currentTimeMillis().toString()) }
            val aliasExample = """[
  {"type":"COMPETITION","canonicalId":"epl","canonicalName":"Premier League","aliases":["English Premier League"],"providerIds":{"your-provider":"competition-id"}},
  {"type":"PARTICIPANT","canonicalId":"arsenal","canonicalName":"Arsenal","aliases":["Arsenal FC"],"providerIds":{"your-provider":"participant-id"}}
]"""
            var historyAliasesJson by remember { mutableStateOf(historyPrefs.getString("aliases_json", aliasExample) ?: aliasExample) }
            var historyStatus by remember { mutableStateOf("Configure the gateway and exact provider-to-canonical aliases before syncing. Provider secrets stay server-side.") }
            var historySyncing by remember { mutableStateOf(false) }
            var cachedHistory by remember { mutableStateOf(FootballHistoryCacheStore(context.applicationContext).latest()) }
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LICENSED HISTORICAL RESULTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Sync completed results through your AIGaming gateway. The gateway must enforce provider licence rights for historical access and app display.")
                    OutlinedTextField(historyGatewayUrl, { historyGatewayUrl = it }, label = { Text("Gateway HTTPS base URL") }, placeholder = { Text("https://data.example.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(historyGatewayToken, { historyGatewayToken = it }, label = { Text("Gateway token (blank keeps saved token)") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(historySportId, { historySportId = it }, label = { Text("Sport ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(historyCompetitionId, { historyCompetitionId = it }, label = { Text("Provider competition ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(historySeasonId, { historySeasonId = it }, label = { Text("Provider season ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(historyFromEpoch, { historyFromEpoch = it }, label = { Text("From · epoch ms") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(historyToEpoch, { historyToEpoch = it }, label = { Text("To · epoch ms") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(historyAliasesJson, { historyAliasesJson = it }, label = { Text("Canonical alias mappings · JSON") }, supportingText = { Text("Exact aliases or provider IDs only. Unknown/ambiguous entities are excluded.") }, minLines = 5, maxLines = 9, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        try {
                            val endpoint = historyGatewayUrl.trim().trimEnd('/')
                            require(endpoint.startsWith("https://")) { "Historical results gateway must use HTTPS." }
                            require(historyCompetitionId.isNotBlank() && historySeasonId.isNotBlank()) { "Provider competition and season IDs are required." }
                            EntityAliasJsonParser.parse(historyAliasesJson)
                            historyPrefs.edit().putString("base_url", endpoint).putString("sport_id", historySportId.trim())
                                .putString("competition_id", historyCompetitionId.trim()).putString("season_id", historySeasonId.trim())
                                .putString("from_epoch_ms", historyFromEpoch.trim()).putString("to_epoch_ms", historyToEpoch.trim())
                                .putString("aliases_json", historyAliasesJson).apply()
                            if (historyGatewayToken.isNotBlank()) SecureApiKeyStore(context.applicationContext).save(historyGatewayToken.trim(), "history_gateway")
                            historyGatewayToken = ""
                            historyStatus = "Gateway settings and alias mappings saved securely."
                        } catch (error: Exception) { historyStatus = error.message ?: "Could not save gateway settings." }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Save gateway & alias settings") }
                    OutlinedButton(enabled = !historySyncing, onClick = {
                        scope.launch {
                            historySyncing = true
                            historyStatus = "Fetching licensed historical results…"
                            try {
                                val token = historyGatewayToken.takeIf { it.isNotBlank() }
                                    ?: SecureApiKeyStore(context.applicationContext).read("history_gateway").orEmpty()
                                require(token.isNotBlank()) { "Save the gateway token first." }
                                val from = historyFromEpoch.toLongOrNull() ?: throw IllegalArgumentException("From date must be epoch milliseconds.")
                                val to = historyToEpoch.toLongOrNull() ?: throw IllegalArgumentException("To date must be epoch milliseconds.")
                                val aliases = EntityAliasMatcher(EntityAliasJsonParser.parse(historyAliasesJson))
                                val snapshot = LicensedHistoricalResultsClient().fetch(
                                    gatewayBaseUrl = historyGatewayUrl.trim(),
                                    gatewayToken = token,
                                    sportId = historySportId.trim(),
                                    competitionId = historyCompetitionId.trim(),
                                    seasonId = historySeasonId.trim(),
                                    fromEpochMs = from,
                                    toEpochMs = to
                                )
                                val (mappedMatches, verifiedRecordCount, featureStatus) = withContext(Dispatchers.IO) {
                                    val verifiedStore = VerifiedSportHistoryStore(context.applicationContext)
                                    try {
                                        val matches = CanonicalEventStore(context.applicationContext).use { store ->
                                            LicensedHistoryIngestionService(store, verifiedStore).ingest(snapshot, aliases)
                                        }
                                        val count = verifiedStore.countForSport(historySportId.trim())
                                        val readiness = if (historySportId.trim() == "football" || historySportId.trim() == "uefa-champions-league") {
                                            "Football history is available to its dedicated xG adapter; feature eligibility is still competition/season and kickoff-time checked."
                                        } else {
                                            runCatching {
                                                val competition = (aliases.resolve(
                                                    AliasEntityType.COMPETITION,
                                                    snapshot.providerId,
                                                    historyCompetitionId.trim(),
                                                    historyCompetitionId.trim()
                                                ) as? AliasResolution.Matched)?.canonicalId
                                                    ?: throw IllegalArgumentException("The selected competition has no exact canonical alias.")
                                                val features = com.cndrih.aigaming.domain.SportHistoryFeatureAdapter.build(
                                                    records = verifiedStore.recordsForSport(historySportId.trim(), 10_000),
                                                    sportId = historySportId.trim(),
                                                    competitionId = competition,
                                                    seasonId = historySeasonId.trim(),
                                                    asOfEpochMs = System.currentTimeMillis()
                                                )
                                                "Sport feature adapter ready: ${features.completeEventCount} complete metric-backed events; " +
                                                    "${features.backtestEligibleEventCount} contain a verified winner/rank."
                                            }.getOrElse { "Licence and requested coverage passed, but this sport is not model-ready: " +
                                                (it.message ?: "required metrics or aliases are missing") }
                                        }
                                        Triple(matches, count, readiness)
                                    } finally {
                                        verifiedStore.close()
                                    }
                                }
                                val canonicalCompetition = mappedMatches.firstOrNull()?.competitionId
                                val canonicalSeason = mappedMatches.firstOrNull()?.seasonId
                                if (mappedMatches.isNotEmpty() && canonicalCompetition != null && canonicalSeason != null) {
                                    FootballHistoryAggregator.aggregate(mappedMatches, canonicalCompetition, canonicalSeason, System.currentTimeMillis())
                                    FootballHistoryCacheStore(context.applicationContext).save(
                                        canonicalCompetition, canonicalSeason, snapshot.providerId, snapshot.retrievedAtEpochMs, mappedMatches
                                    )
                                    cachedHistory = FootballHistoryCacheStore(context.applicationContext).latest()
                                    historyStatus = "Sync complete: ${snapshot.events.size} licensed finished events received; ${mappedMatches.size} Football results and ${verifiedRecordCount} verified multi-sport records cached. ${featureStatus}"
                                } else if (verifiedRecordCount > 0) {
                                    historyStatus = "Sync complete: ${snapshot.events.size} licensed finished events received; ${verifiedRecordCount} alias-resolved ${historySportId} history records cached. ${featureStatus}"
                                } else {
                                    historyStatus = "Gateway returned ${snapshot.events.size} finished events, but none passed exact participant/competition alias validation. No unresolved data was sent to a prediction model."
                                }
                            } catch (error: Exception) {
                                historyStatus = "Historical sync failed: " + (error.message ?: error.javaClass.simpleName)
                            } finally { historySyncing = false }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (historySyncing) "Syncing licensed history…" else "Sync & validate historical results") }
                    val displayedCachedHistory = cachedHistory
                    if (displayedCachedHistory != null) {
                        Text("Cached verified football history: ${displayedCachedHistory.matches.size} mapped matches · ${displayedCachedHistory.competitionId} · ${displayedCachedHistory.seasonId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(onClick = {
                        FootballHistoryCacheStore(context.applicationContext).clear()
                        historyStatus = "Cached football history cleared."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Clear cached football history") }
                    OutlinedButton(onClick = {
                        SecureApiKeyStore(context.applicationContext).clear("history_gateway")
                        historyGatewayToken = ""
                        historyStatus = "Gateway token removed from this device."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Remove gateway token") }
                    Text(historyStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Gateway metrics can include provider-supplied numeric fields in result.participants[].metrics. Rugby Union requires attack_points_per_22_entry, defence_points_allowed_per_22_entry and entries_per_match; optional set_piece_points_adjustment, discipline_points_adjustment and roster_points_adjustment are also accepted. Final scores alone do not create these inputs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Expected query: /v1/historical-results?sportId=…&competitionId=…&seasonId=…&from=…&to=…. Configure vendor credentials and licensing on the gateway server, not in this app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LIVE BOOKMAKER ODDS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Connect The Odds API to fetch current event prices and the bookmakers returning those prices. The API key is encrypted on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = oddsApiBaseUrl, onValueChange = { oddsApiBaseUrl = it }, label = { Text("Odds API endpoint") }, supportingText = { Text("Default: https://api.the-odds-api.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = oddsApiKey,
                        onValueChange = { oddsApiKey = it },
                        label = { Text("The Odds API key (blank keeps saved key)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = oddsApiSportKey,
                        onValueChange = { oddsApiSportKey = it },
                        label = { Text("Sport key") },
                        supportingText = { Text("Example: soccer_epl. Use the sport key returned by the provider.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = oddsApiRegions,
                        onValueChange = { oddsApiRegions = it },
                        label = { Text("Bookmaker regions") },
                        supportingText = { Text("Comma-separated, e.g. au,eu. This selects quote coverage, not user eligibility.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            try {
                                oddsStore.save(
                                    OddsApiSettings(oddsApiSportKey.trim(), oddsApiRegions.trim(), oddsApiBaseUrl.trim()),
                                    oddsApiKey.takeIf { it.isNotBlank() }
                                )
                                oddsApiKey = ""
                                oddsApiStatus = "Odds API settings saved. API key is encrypted on this device."
                            } catch (error: Exception) {
                                oddsApiStatus = error.message ?: "Could not save Odds API settings."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save bookmaker feed settings") }
                    OutlinedButton(
                        enabled = !oddsApiTesting,
                        onClick = {
                            scope.launch {
                                oddsApiTesting = true
                                oddsApiStatus = "Checking the Odds API and loading supported sport keys…"
                                try {
                                    val secret = oddsApiKey.takeIf { it.isNotBlank() } ?: oddsStore.apiKey().orEmpty()
                                    val sports = OddsApiClient(baseUrl = oddsApiBaseUrl.trim()).fetchSports(secret)
                                    oddsApiSports = sports.filter { it.active }
                                    oddsApiStatus = "Connected. " + oddsApiSports.size +
                                        " in-season sport keys returned. Use the exact key for the selected competition, such as soccer_epl."
                                } catch (error: Exception) {
                                    oddsApiStatus = "Odds API test failed: " + (error.message ?: error.javaClass.simpleName)
                                } finally {
                                    oddsApiTesting = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (oddsApiTesting) "Testing…" else "Test connection & load sport keys") }
                    if (oddsApiTesting) ShimmerSkeletonContent(lines = 2, showLeadingAvatar = false)
                    if (oddsApiSports.isNotEmpty()) {
                        Text("Available sport keys", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        oddsApiSports.take(30).forEach { sport ->
                            Text(sport.title + " · " + sport.key, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(oddsApiStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Bookmaker names and site icons appear only when the feed returns that operator for the event. The feed does not verify whether an operator is licensed or accepts customers in Papua New Guinea. Review local requirements and the operator's own terms. No bets are placed inside AIGaming.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    TextButton(onClick = {
                        runCatching { oddsStore.clearApiKey() }
                        oddsApiKey = ""
                        oddsApiStatus = "Saved Odds API key removed."
                    }) { Text("Remove saved Odds API key") }
                }
            }
        }
    }
}
