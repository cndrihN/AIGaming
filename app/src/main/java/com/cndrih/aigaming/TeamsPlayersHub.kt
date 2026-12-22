package com.cndrih.aigaming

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cndrih.aigaming.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TeamsPlayersHub(
    sport: String,
    provider: SportsProviderProfile,
    providerApiKey: String?
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { TeamPlayerDataClient() }
    var teams by remember(provider.id, sport) { mutableStateOf<List<TeamProfile>>(emptyList()) }
    var players by remember { mutableStateOf<List<PlayerProfile>>(emptyList()) }
    var selectedTeam by remember { mutableStateOf<TeamProfile?>(null) }
    var selectedPlayer by remember { mutableStateOf<PlayerProfile?>(null) }
    var query by remember { mutableStateOf("") }
    var loadingTeams by remember { mutableStateOf(false) }
    var loadingPlayers by remember { mutableStateOf(false) }
    var source by remember { mutableStateOf<String?>(null) }
    var retrievedAt by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf("Sync a licensed team and squad feed to browse verified profiles.") }
    var aiInsight by remember { mutableStateOf<String?>(null) }
    var aiLoading by remember { mutableStateOf(false) }

    fun loadTeams() {
        scope.launch {
            loadingTeams = true
            status = "Loading current teams…"
            try {
                val snapshot = client.fetchTeams(provider, providerApiKey, sport)
                teams = snapshot.records
                source = snapshot.sourceName
                retrievedAt = snapshot.retrievedAtEpochMs
                selectedTeam = null
                players = emptyList()
                status = if (teams.isEmpty()) "The provider returned no teams for this sport." else "${teams.size} teams loaded."
            } catch (error: Exception) {
                status = error.message ?: "Unable to load teams."
            } finally { loadingTeams = false }
        }
    }

    fun loadSquad(team: TeamProfile) {
        selectedTeam = team
        players = emptyList()
        aiInsight = null
        scope.launch {
            loadingPlayers = true
            status = "Loading ${team.name} squad…"
            try {
                val snapshot = client.fetchPlayers(provider, providerApiKey, sport, team.id)
                players = snapshot.records
                source = snapshot.sourceName
                retrievedAt = snapshot.retrievedAtEpochMs
                status = if (players.isEmpty()) "No squad records were returned for ${team.name}." else "${players.size} squad members loaded."
            } catch (error: Exception) {
                status = error.message ?: "Unable to load this squad."
            } finally { loadingPlayers = false }
        }
    }

    fun generateTeamInsight() {
        val team = selectedTeam ?: return
        scope.launch {
            aiLoading = true
            aiInsight = null
            try {
                val store = AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() }
                val profile = store.activeProfile() ?: error("Add an OpenAI-compatible AI profile in Settings.")
                val key = store.apiKey(profile.id) ?: error("Save an API key for the active AI profile.")
                val rosterFacts = players.joinToString("\n") {
                    "${it.name}; position=${it.position ?: "unknown"}; appearances=${it.appearances ?: "unknown"}; goals=${it.goals ?: "unknown"}; assists=${it.assists ?: "unknown"}; availability=${it.availability ?: "unknown"}"
                }
                val prompt = "Sport: $sport\nTeam: ${team.name}\nCompetition: ${team.competition ?: "unknown"}\nForm: ${team.form ?: "unknown"}\nPlayed/W-D-L: ${team.played ?: "unknown"}/${team.wins ?: "unknown"}-${team.draws ?: "unknown"}-${team.losses ?: "unknown"}\nSquad facts:\n$rosterFacts\n\nSummarise only the supplied verified facts, notable data gaps and what additional information is needed for a fair performance assessment. Do not invent injuries, transfers, rankings, results or statistics; do not predict a guaranteed winner or recommend a wager."
                aiInsight = OpenAiCompatibleClient().complete(
                    AiProviderConfig(profile.baseUrl, profile.model, key, profile.apiKeyHeader, profile.apiKeyPrefix),
                    "You are a cautious sports data analyst. Treat the supplied feed as the only evidence and explicitly identify missing or stale information.",
                    prompt
                ).text
            } catch (error: Exception) {
                aiInsight = error.message ?: "AI analysis could not be generated."
            } finally { aiLoading = false }
        }
    }

    Card(shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(Icons.Default.Groups, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("TEAMS & PLAYERS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Squads, profiles and player history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { loadTeams() }, enabled = !loadingTeams) {
                    Text(if (loadingTeams) "Syncing…" else "Sync")
                }
            }
            Text("Live profiles come from your selected sports-data provider. No sample players or fabricated statistics are displayed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (loadingTeams || loadingPlayers) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (teams.isNotEmpty()) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    label = { Text("Search teams") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Text("TEAMS · ${teams.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(teams.filter { it.name.contains(query, true) || (it.competition?.contains(query, true) == true) }, key = { it.id }) { team ->
                        TeamProfileCard(team, selectedTeam?.id == team.id) { loadSquad(team) }
                    }
                }
            }
            selectedTeam?.let { team ->
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(team.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(listOfNotNull(team.competition, team.country).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { generateTeamInsight() }, enabled = !aiLoading && !loadingPlayers) {
                        Text(if (aiLoading) "Analysing…" else "AI insight")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TeamMetric("Rank", team.rank?.toString() ?: "—")
                    TeamMetric("Played", team.played?.toString() ?: "—")
                    TeamMetric("W-D-L", listOfNotNull(team.wins, team.draws, team.losses).takeIf { it.size == 3 }?.joinToString("-") ?: "—")
                    TeamMetric("Points", team.points?.toString() ?: "—")
                }
                if (!team.form.isNullOrBlank()) Text("Recent form: ${team.form}", style = MaterialTheme.typography.bodyMedium)
                if (aiInsight != null) Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(aiInsight!!, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
                Text("SQUAD · ${players.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (loadingPlayers) {
                    repeat(3) { Surface(Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {} }
                } else if (players.isEmpty()) {
                    Text("Choose Sync or select this team again to retrieve its squad.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(players, key = { it.id }) { player ->
                            PlayerAvatarCard(player) { selectedPlayer = player }
                        }
                    }
                }
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (source != null && retrievedAt != null) {
                Text("Source: $source · Updated ${SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(retrievedAt!!))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    selectedPlayer?.let { player ->
        ModalBottomSheet(onDismissRequest = { selectedPlayer = null }) {
            PlayerDetailSheet(
                player = player,
                teamName = selectedTeam?.name.orEmpty(),
                sourceName = source.orEmpty(),
                onAiInsight = {
                    scope.launch {
                        aiLoading = true
                        aiInsight = null
                        try {
                            val store = AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() }
                            val profile = store.activeProfile() ?: error("Add an AI profile in Settings.")
                            val key = store.apiKey(profile.id) ?: error("Save an API key for the active AI profile.")
                            val facts = buildString {
                                append("Player: ${player.name}\nTeam: ${selectedTeam?.name ?: "unknown"}\nSport: $sport\nPosition: ${player.position ?: "unknown"}\nAge: ${player.age ?: "unknown"}\nNationality: ${player.nationality ?: "unknown"}\nSeason appearances/goals/assists: ${player.appearances ?: "unknown"}/${player.goals ?: "unknown"}/${player.assists ?: "unknown"}\n")
                                player.history.forEach { append("${it.season}: team=${it.team ?: "unknown"}, apps=${it.appearances ?: "unknown"}, goals=${it.goals ?: "unknown"}, assists=${it.assists ?: "unknown"}\n") }
                            }
                            aiInsight = OpenAiCompatibleClient().complete(
                                AiProviderConfig(profile.baseUrl, profile.model, key, profile.apiKeyHeader, profile.apiKeyPrefix),
                                "You analyse sports player records conservatively. Use only supplied facts. Never fabricate career history, injury status, awards or statistics.",
                                facts + "\nSummarise career trajectory, current season data and important missing fields. Do not make betting recommendations."
                            ).text
                        } catch (error: Exception) { aiInsight = error.message ?: "AI analysis failed." }
                        finally { aiLoading = false }
                    }
                },
                aiLoading = aiLoading,
                aiInsight = aiInsight
            )
        }
    }
}

@Composable
private fun TeamProfileCard(team: TeamProfile, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(230.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (team.logoUrl != null) AsyncImage(team.logoUrl, team.name, Modifier.size(42.dp), contentScale = ContentScale.Fit)
                else Surface(Modifier.size(42.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(contentAlignment = Alignment.Center) { Text(team.name.take(1).uppercase(), fontWeight = FontWeight.Bold) }
                }
                Column(Modifier.weight(1f)) {
                    Text(team.name, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(team.shortName ?: team.competition ?: "Team profile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rank ${team.rank ?: "—"}", style = MaterialTheme.typography.labelSmall)
                Text("Form ${team.form ?: "—"}", style = MaterialTheme.typography.labelSmall)
            }
            Text("Tap to open squad", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun TeamMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PlayerAvatarCard(player: PlayerProfile, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(112.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (player.avatarUrl != null) {
                AsyncImage(player.avatarUrl, player.name, Modifier.size(68.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Surface(Modifier.size(68.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, modifier = Modifier.size(36.dp)) }
                }
            }
            Text(player.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(listOfNotNull(player.number?.let { "#$it" }, player.position).joinToString(" · ").ifBlank { "Player" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun PlayerDetailSheet(
    player: PlayerProfile,
    teamName: String,
    sourceName: String,
    onAiInsight: () -> Unit,
    aiLoading: Boolean,
    aiInsight: String?
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (player.avatarUrl != null) AsyncImage(player.avatarUrl, player.name, Modifier.size(88.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            else Surface(Modifier.size(88.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, modifier = Modifier.size(46.dp)) }
            }
            Column(Modifier.weight(1f)) {
                Text(player.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(listOfNotNull(player.position, teamName.takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                Text(player.nationality ?: "Nationality not supplied", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider()
        Text("PLAYER PROFILE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TeamMetric("Number", player.number?.toString() ?: "—")
            TeamMetric("Age", player.age?.toString() ?: "—")
            TeamMetric("Height", player.heightCm?.let { "$it cm" } ?: "—")
            TeamMetric("Weight", player.weightKg?.let { "$it kg" } ?: "—")
        }
        Text("Season statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TeamMetric("Apps", player.appearances?.toString() ?: "—")
            TeamMetric("Goals", player.goals?.toString() ?: "—")
            TeamMetric("Assists", player.assists?.toString() ?: "—")
            TeamMetric("Minutes", player.minutesPlayed?.toString() ?: "—")
        }
        Text("Availability: ${player.availability ?: "Not supplied by provider"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Career / season history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (player.history.isEmpty()) Text("No career history was returned by the provider.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        player.history.forEach { row ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(row.season + (row.team?.let { " · $it" } ?: ""), fontWeight = FontWeight.SemiBold)
                Text("Apps ${row.appearances ?: "—"} · Goals ${row.goals ?: "—"} · Assists ${row.assists ?: "—"} · Minutes ${row.minutes ?: "—"}", style = MaterialTheme.typography.bodySmall)
                if (row.from != null || row.to != null) Text("Period: ${row.from ?: "?"} – ${row.to ?: "present"}", style = MaterialTheme.typography.labelSmall)
            }
            HorizontalDivider()
        }
        TextButton(onClick = onAiInsight, enabled = !aiLoading) { Text(if (aiLoading) "Generating AI analysis…" else "Analyse player with AI") }
        aiInsight?.let { Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) { Text(it, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) } }
        Text("Source: ${sourceName.ifBlank { "Unknown" }} · Profile fields reflect the provider response; unavailable fields are not inferred.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
