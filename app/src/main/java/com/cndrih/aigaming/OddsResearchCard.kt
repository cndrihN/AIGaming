package com.cndrih.aigaming

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cndrih.aigaming.data.AiProviderConfig
import com.cndrih.aigaming.data.AiProviderProfileStore
import com.cndrih.aigaming.data.AiSportsOddsReport
import com.cndrih.aigaming.data.AiSportsResearchAgent
import com.cndrih.aigaming.data.SecureApiKeyStore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OddsResearchCard(sport: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable(sport) { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Search for current public odds for a match, player contest, race or event.") }
    var report by remember { mutableStateOf<AiSportsOddsReport?>(null) }

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI WEB ODDS RESEARCH", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Current public prices · $sport", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Event, matchup, race or player") },
                placeholder = { Text("e.g. Team A vs Team B, next race at track") },
                supportingText = { Text("The sport is included automatically. Use the exact competition and event date when known.") },
                singleLine = true
            )
            Button(
                onClick = {
                    if (query.isBlank()) {
                        status = "Enter the event or matchup to search."
                    } else {
                        scope.launch {
                            loading = true
                            report = null
                            status = "AI is searching public odds pages and checking quoted prices against retrieved source text…"
                            try {
                                val store = AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() }
                                val profile = store.activeProfile() ?: error("Add an OpenAI-compatible AI profile in Settings.")
                                val aiKey = store.apiKey(profile.id) ?: error("Save an API key for the active AI profile.")
                                val braveKey = SecureApiKeyStore(context.applicationContext).read("brave_search")
                                    ?: error("Add a Brave Search API key in Settings.")
                                val result = AiSportsResearchAgent().researchOdds(
                                    AiProviderConfig(profile.baseUrl, profile.model, aiKey, profile.apiKeyHeader, profile.apiKeyPrefix),
                                    braveKey, sport, query.trim()
                                )
                                report = result
                                status = "Research complete · ${result.quotes.size} source-matched decimal prices · " +
                                    "${result.sources.size} pages searched."
                            } catch (failure: Exception) {
                                status = failure.message ?: "Odds research failed."
                            } finally {
                                loading = false
                            }
                        }
                    }
                },
                enabled = !loading && query.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (loading) "Researching odds…" else "Research current odds") }
            if (loading) {
                ShimmerSkeletonContent(lines = 3, showLeadingAvatar = false)
            }
            report?.let { data ->
                HorizontalDivider()
                Text(if (data.quotes.isEmpty()) "NO VERIFIED PRICE FOUND" else "SOURCE-MATCHED QUOTES · ${data.quotes.size}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (data.quotes.isEmpty()) {
                    data.sources.forEach { source ->
                        TextButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(source.url))) }
                                    .onFailure { status = "Could not open source page on this device." }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("Source: ${source.title.ifBlank { source.domain }}", maxLines = 2) }
                    }
                }
                data.quotes.forEach { quote ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(quote.bookmaker, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${quote.market} · ${quote.selection}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(String.format(Locale.US, "%.2f", quote.decimalOdds),
                                style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Text("Source: ${quote.source.title.ifBlank { quote.source.domain }} · ${quote.quoteDate ?: "quote date not identified"}",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(quote.source.url))) }
                                    .onFailure { status = "Could not open source page on this device." }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("Open source page") }
                    }
                    HorizontalDivider()
                }
                Text(data.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                Text("Retrieved " + SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(data.retrievedAtEpochMs)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Only public pages are searched. Prices are displayed only when the returned page text contains the quoted decimal figure and the exact page URL is retained. This does not guarantee the price is still available. The app does not log in, bypass access controls or place bets.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
