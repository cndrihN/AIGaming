package com.cndrih.aigaming

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cndrih.aigaming.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamsPlayersHub(sport: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable(sport) { mutableStateOf("teams") }
    var query by rememberSaveable(sport) { mutableStateOf("") }
    var report by remember { mutableStateOf<AiSportsResearchReport?>(null) }
    var selectedEntity by remember { mutableStateOf<SportsResearchEntity?>(null) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Search the web for current teams, squads and player profiles.") }

    fun research(searchQuery: String = query, selectedMode: String = mode) {
        if (searchQuery.isBlank()) {
            status = "Enter a team, player or competition to research."
            return
        }
        scope.launch {
            loading = true
            status = "AI is searching current web pages, news and profile images in the background…"
            report = null
            try {
                val aiStore = AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() }
                val aiProfile = aiStore.activeProfile()
                    ?: error("AI web research is not configured on this device.")
                val aiKey = aiStore.apiKey(aiProfile.id)
                    ?: error("The configured AI model has no saved API key.")
                val webKey = SecureApiKeyStore(context.applicationContext).read("brave_search")
                    ?: error("Add a Brave Search API key in Settings to enable AI web research.")
                val selectedModel = if (aiProfile.model.equals(AiModelCatalogClient.AUTOMATIC_MODEL_ID, ignoreCase = true)) {
                    val availableModels = AiModelCatalogClient().listModels(
                        baseUrl = aiProfile.baseUrl,
                        apiKey = aiKey,
                        apiKeyHeader = aiProfile.apiKeyHeader,
                        apiKeyPrefix = aiProfile.apiKeyPrefix
                    )
                    AiModelCatalogClient().selectAutomaticModel(availableModels)
                        ?: error("The endpoint did not return a usable chat model.")
                } else {
                    aiProfile.model
                }
                val result = AiSportsResearchAgent().research(
                    config = AiProviderConfig(aiProfile.baseUrl, selectedModel, aiKey, aiProfile.apiKeyHeader, aiProfile.apiKeyPrefix),
                    braveApiKey = webKey,
                    sport = sport,
                    query = searchQuery.trim(),
                    mode = selectedMode
                )
                report = result
                status = "Research complete · " + result.entities.size + " verified profile cards · " +
                    result.sources.size + " source pages · " + result.toolCalls + " web tool calls."
            } catch (error: Exception) {
                status = error.message ?: "The AI research request failed."
            } finally {
                loading = false
            }
        }
    }

    Card(shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(Icons.Default.Groups, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("TEAMS & PLAYERS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Live web research and player profiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (loading) CircularProgressIndicator(modifier = Modifier.size(25.dp), strokeWidth = 2.dp)
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = mode == "teams", onClick = { mode = "teams"; report = null }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Teams") }
                SegmentedButton(selected = mode == "players", onClick = { mode = "players"; report = null }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Players") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (mode == "teams") "Team, league or competition" else "Player name or team squad") },
                placeholder = { Text(if (mode == "teams") "e.g. Premier League teams" else "e.g. Arsenal current squad") },
                singleLine = true
            )
            Button(onClick = { research() }, enabled = !loading && query.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (loading) "Researching…" else "Research current " + mode)
            }
            if (loading) {
                ShimmerSkeletonContent(lines = 3, showLeadingAvatar = true)
            }
            report?.let { data ->
                if (data.summary.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(data.summary, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(if (mode == "teams") "TEAMS FOUND · ${data.entities.size}" else "PLAYERS FOUND · ${data.entities.size}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(data.entities, key = { it.id }) { entity ->
                        if (entity.kind == "team") {
                            ResearchTeamCard(entity) {
                                val squadQuery = entity.name + " current squad players"
                                query = squadQuery
                                mode = "players"
                                report = null
                                research(squadQuery, "players")
                            }
                        } else {
                            ResearchPlayerCard(entity) { selectedEntity = entity }
                        }
                    }
                }
                Text("SOURCES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                data.sources.forEach { source ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(source.url))) }
                                    .onFailure { status = "Could not open source page on this device." }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text(source.title.ifBlank { source.domain }, maxLines = 2) }
                        Text(source.domain + (source.fetchedAtEpochMs?.let {
                            " · fetched " + SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(it))
                        } ?: ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("Retrieved at " + SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(data.retrievedAtEpochMs)) +
                    " · Sources can be incomplete or stale; confirm important team news with official sources.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("AI research uses a configured model and permitted public-web search. It is read-only and respects website access controls.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    selectedEntity?.let { entity ->
        ModalBottomSheet(onDismissRequest = { selectedEntity = null }) {
            ResearchPlayerDetail(entity) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    .onFailure { status = "Could not open source page on this device." }
            }
        }
    }
}

@Composable
private fun ResearchTeamCard(entity: SportsResearchEntity, onClick: () -> Unit) {
    Card(Modifier.width(240.dp).clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (entity.avatarUrl != null) AsyncImage(entity.avatarUrl, entity.name,
                    Modifier.size(48.dp), contentScale = ContentScale.Fit)
                else Surface(Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Groups, null) }
                }
                Column(Modifier.weight(1f)) {
                    Text(entity.name, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(entity.subtitle ?: "Team profile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            entity.recentForm?.let { Text("Recent form: " + it, style = MaterialTheme.typography.bodySmall) }
            entity.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 4) }
            Text("Research squad  →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ResearchPlayerCard(entity: SportsResearchEntity, onClick: () -> Unit) {
    Card(Modifier.width(126.dp).clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (entity.avatarUrl != null) {
                AsyncImage(entity.avatarUrl, entity.name, Modifier.size(72.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Surface(Modifier.size(72.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, modifier = Modifier.size(38.dp)) }
                }
            }
            Text(entity.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(entity.position ?: entity.teamName ?: "Player", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResearchPlayerDetail(entity: SportsResearchEntity, onOpenSource: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (entity.avatarUrl != null) AsyncImage(entity.avatarUrl, entity.name,
                Modifier.size(88.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            else Surface(Modifier.size(88.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, modifier = Modifier.size(46.dp)) }
            }
            Column(Modifier.weight(1f)) {
                Text(entity.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(listOfNotNull(entity.position, entity.teamName, entity.subtitle).distinct().joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall)
                Text(listOfNotNull(entity.nationality, entity.age).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        entity.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        entity.availability?.let {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Availability: " + it, Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
        entity.recentForm?.let {
            Text("Recent form: " + it, style = MaterialTheme.typography.bodyMedium)
        }
        if (entity.stats.isNotEmpty()) {
            HorizontalDivider()
            Text("CURRENT / REPORTED STATISTICS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            entity.stats.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(row.label, style = MaterialTheme.typography.bodySmall)
                    Text(row.value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (entity.history.isNotEmpty()) {
            HorizontalDivider()
            Text("CAREER & SEASON HISTORY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            entity.history.forEach { row ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(row.period, fontWeight = FontWeight.SemiBold)
                    Text(row.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        HorizontalDivider()
        Text("SOURCE PAGES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        entity.sourceUrls.forEachIndexed { index, url ->
            TextButton(onClick = { onOpenSource(url) }, contentPadding = PaddingValues(0.dp)) {
                Text("Open source ${index + 1}", maxLines = 1)
            }
        }
        Text("Profile details are AI-extracted summaries of web sources, not an official player register. Verify availability, injuries and statistics before relying on them.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
