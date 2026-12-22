package com.cndrih.aigaming

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cndrih.aigaming.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AiCurrencyConverterCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val codes = remember { listOf("PGK", "USD", "AUD", "NZD", "FJD", "SBD", "VUV", "EUR", "GBP", "JPY", "CNY", "SGD") }
    val cache = remember { AiCurrencyRateStore(context.applicationContext) }
    var fromCode by rememberSaveable { mutableStateOf("USD") }
    var toCode by rememberSaveable { mutableStateOf("PGK") }
    var amount by rememberSaveable { mutableStateOf("100.00") }
    var fromMenu by remember { mutableStateOf(false) }
    var toMenu by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var quote by remember(fromCode, toCode) { mutableStateOf(cache.latest(fromCode, toCode)) }
    var result by remember { mutableStateOf<Double?>(null) }
    var status by remember { mutableStateOf("AI will search current exchange-rate sources, then calculate the conversion on this device.") }

    fun calculate(current: StoredAiCurrencyRate? = quote) {
        val amountValue = amount.toDoubleOrNull()
        if (amountValue == null || !amountValue.isFinite() || amountValue < 0.0) {
            result = null
            status = "Enter a valid non-negative amount."
            return
        }
        if (current == null) {
            result = null
            status = "No researched rate is available. Search for the latest rate first."
            return
        }
        try {
            result = AiCurrencyMath.convert(amountValue, current.targetPerUnit)
            status = "Calculated locally using the AI-researched reference rate. No currency-conversion API is used."
        } catch (error: Exception) {
            result = null
            status = error.message ?: "Conversion amount is outside the supported numeric range."
        }
    }

    LaunchedEffect(quote, amount) {
        if (quote != null) calculate()
    }

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI CURRENCY RESEARCH & CONVERTER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Search the web for a recent rate between any supported pair. The model extracts and cites the rate; AIGaming performs the arithmetic locally.")
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it; result = null },
                label = { Text("Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { fromMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("From: $fromCode") }
                    DropdownMenu(expanded = fromMenu, onDismissRequest = { fromMenu = false }) {
                        codes.forEach { code ->
                            DropdownMenuItem(text = { Text(code) }, onClick = {
                                fromCode = code; fromMenu = false; quote = cache.latest(code, toCode); result = null
                            })
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { toMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("To: $toCode") }
                    DropdownMenu(expanded = toMenu, onDismissRequest = { toMenu = false }) {
                        codes.forEach { code ->
                            DropdownMenuItem(text = { Text(code) }, onClick = {
                                toCode = code; toMenu = false; quote = cache.latest(fromCode, code); result = null
                            })
                        }
                    }
                }
            }
            Button(
                enabled = !loading && fromCode != toCode,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        loading = true
                        result = null
                        status = "AI is searching exchange-rate evidence in the background…"
                        try {
                            val aiStore = AiProviderProfileStore(context.applicationContext).also { it.ensureLegacyProfile() }
                            val profile = aiStore.activeProfile() ?: error("Add an OpenAI-compatible AI provider in Settings.")
                            val aiKey = aiStore.apiKey(profile.id) ?: error("Save an API key for the active AI profile.")
                            val braveKey = SecureApiKeyStore(context.applicationContext).read("brave_search")
                                ?: error("Add a Brave Search API key in Settings.")
                            val fresh = AiSportsResearchAgent().researchCurrency(
                                AiProviderConfig(profile.baseUrl, profile.model, aiKey, profile.apiKeyHeader, profile.apiKeyPrefix),
                                braveKey,
                                fromCode,
                                toCode
                            )
                            cache.save(fresh)
                            val cachedQuote = cache.latest(fromCode, toCode)
                            quote = cachedQuote
                            calculate(cachedQuote)
                        } catch (error: Exception) {
                            status = error.message ?: "Unable to research an exchange rate."
                        } finally { loading = false }
                    }
                }
            ) {
                Text(if (loading) "Researching rate…" else "Research latest rate & convert")
            }
            if (loading) ShimmerSkeletonContent(lines = 2, showLeadingAvatar = false)
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            quote?.let { current ->
                HorizontalDivider()
                Text("AI-RESEARCHED REFERENCE RATE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("1 $fromCode = " + String.format(Locale.US, "%.6f", current.targetPerUnit) + " $toCode",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (result != null) {
                    Text(String.format(Locale.US, "%,.2f %s", amount.toDouble(), fromCode),
                        style = MaterialTheme.typography.bodyMedium)
                    Text(String.format(Locale.US, "%,.2f %s", result, toCode),
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                }
                Text("Rate date: " + (current.rateDate ?: "Not identified") +
                    " · Retrieved: " + SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(current.retrievedAtEpochMs)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val ageHours = ((System.currentTimeMillis() - current.retrievedAtEpochMs).coerceAtLeast(0L) / 3_600_000L)
                if (ageHours >= 24) {
                    Text("This researched rate is at least 24 hours old. Research again before relying on it.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
                val rateAgeDays = current.rateDate?.let { date ->
                    runCatching {
                        java.time.temporal.ChronoUnit.DAYS.between(
                            java.time.LocalDate.parse(date),
                            java.time.LocalDate.now(java.time.ZoneOffset.UTC)
                        )
                    }.getOrNull()
                }
                if (rateAgeDays != null && rateAgeDays > 3L) {
                    Text("The published reference rate is $rateAgeDays days old. Research again before relying on it.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
                Text(current.caveat, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("SOURCE PAGES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                current.sourceUrls.forEachIndexed { index, url ->
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    }, contentPadding = PaddingValues(0.dp)) { Text("Open source ${index + 1}") }
                }
                OutlinedButton(onClick = { calculate() }, modifier = Modifier.fillMaxWidth()) { Text("Recalculate amount") }
            }
            Text("Rates are reference estimates extracted from web sources, not guaranteed bank, card, cash or bookmaker settlement prices. Fees and spreads may differ. AI does not perform the arithmetic; AIGaming calculates the result locally.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
