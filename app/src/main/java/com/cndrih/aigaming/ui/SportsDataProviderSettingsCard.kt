package com.cndrih.aigaming.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import com.cndrih.aigaming.data.SportsDataConfig
import com.cndrih.aigaming.data.SportsDataConfigStore

private val Background = Color(0xFF171717)
private val Foreground = Color.White
private val Muted = Color(0xFFAAAAAA)
private val Green = Color(0xFF39E75F)
private val Border = Color(0xFF303030)
private val Red = Color(0xFFEF5350)

@Composable
fun SportsDataProviderSettingsCard() {
    val context = LocalContext.current
    var savedStatus by remember { mutableStateOf(SportsDataConfigStore.load(context)) }
    var apiSports by rememberSaveable { mutableStateOf("") }
    var racingUser by rememberSaveable { mutableStateOf("") }
    var racingPassword by rememberSaveable { mutableStateOf("") }
    var greyhoundKey by rememberSaveable { mutableStateOf("") }
    var tavilyKey by rememberSaveable { mutableStateOf("") }
    var domains by rememberSaveable { mutableStateOf(SportsDataConfigStore.loadAllowedDomainsText(context)) }
    var message by rememberSaveable { mutableStateOf("Configure the feeds you have subscriptions for. All feeds are optional.") }
    var error by rememberSaveable { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Foreground,
        unfocusedTextColor = Foreground,
        focusedBorderColor = Green,
        unfocusedBorderColor = Border,
        focusedLabelColor = Green,
        unfocusedLabelColor = Muted,
        cursorColor = Green
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = Background),
        shape = RoundedCornerShape(19.dp),
        border = BorderStroke(1.dp, Border),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp, pressedElevation = 1.dp, focusedElevation = 1.dp,
            hoveredElevation = 1.dp, draggedElevation = 1.dp, disabledElevation = 1.dp
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = Green)
                Spacer(Modifier.width(9.dp))
                Column {
                    Text("Live sports data & web research", color = Foreground, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Optional API subscriptions and web search", color = Muted, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("API-SPORTS · FOOTBALL + RUGBY", color = Green, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            SecretField(apiSports, { apiSports = it }, "API-Sports key", fieldColors)
            Spacer(Modifier.height(10.dp))
            Text("THE RACING API · HORSE RACING", color = Green, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            PlainField(racingUser, { racingUser = it }, "Racing API username", fieldColors)
            Spacer(Modifier.height(8.dp))
            SecretField(racingPassword, { racingPassword = it }, "Racing API password", fieldColors)
            Spacer(Modifier.height(10.dp))
            Text("SPORTSEDGEPRO · GREYHOUND RACING", color = Green, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            SecretField(greyhoundKey, { greyhoundKey = it }, "Greyhound Data API bearer key", fieldColors)
            Spacer(Modifier.height(10.dp))
            Text("TAVILY · WEB SEARCH", color = Green, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            SecretField(tavilyKey, { tavilyKey = it }, "Tavily Search API key", fieldColors)
            Spacer(Modifier.height(8.dp))
            PlainField(domains, { domains = it }, "Permitted public website domains", fieldColors, singleLine = false)

            Text(
                "Provider plan notes: The Racing API horse search requires Standard and its full horse-results endpoint requires Pro. SportsEdgePro rich greyhound cards require Basic or above. Provider league coverage and quotas depend on your subscription.",
                color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 9.dp)
            )
            Text(
                "Jsoup only reads HTTPS search-result pages on domains you explicitly list above and only when robots.txt permits the path. Check each site's terms and obtain permission where required. It never logs in, bypasses paywalls/CAPTCHAs or follows redirects.",
                color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 7.dp)
            )
            Text(
                "Credentials are encrypted with Android Keystore at rest. Keys stored in a client app can still be extracted from a compromised or reverse-engineered device; a private backend proxy is safer for production.",
                color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 7.dp)
            )
            Text(
                "Live event cards are stored in the local Room database. The app fetches feeds at startup and every 15 minutes while open. Predictions run automatically in the background and are cached for one hour; event or refreshed statistics changes invalidate the cached result.",
                color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 7.dp)
            )
            Text(
                "Configured: API-Sports ${if (savedStatus.apiSportsKey.isNotBlank()) "✓" else "—"} · Horse racing ${if (savedStatus.racingUsername.isNotBlank() && savedStatus.racingPassword.isNotBlank()) "✓" else "—"} · Greyhound ${if (savedStatus.greyhoundApiKey.isNotBlank()) "✓" else "—"} · Web search ${if (savedStatus.tavilyApiKey.isNotBlank()) "✓" else "—"}",
                color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 7.dp)
            )
            Text(
                "Leave a secret field blank to keep its previously saved credential. Enter a new value to replace it.",
                color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val updated = SportsDataConfig(
                                apiSportsKey = apiSports.trim(),
                                racingUsername = racingUser.trim(),
                                racingPassword = racingPassword.trim(),
                                greyhoundApiKey = greyhoundKey.trim(),
                                tavilyApiKey = tavilyKey.trim(),
                                allowedScrapeDomains = domains.split(',', ';', '\n').map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
                            )
                            SportsDataConfigStore.save(context, updated, domains)
                            savedStatus = SportsDataConfigStore.load(context)
                            message = "Credentials saved securely. Live data refresh will use the configured providers."
                            error = false
                        } catch (e: Exception) {
                            message = e.message ?: "Unable to save provider settings."
                            error = true
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.Black)
                ) { Text("Save data providers", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                TextButton(onClick = {
                    SportsDataConfigStore.clearAll(context)
                    apiSports = ""; racingUser = ""; racingPassword = ""; greyhoundKey = ""; tavilyKey = ""; domains = ""
                    savedStatus = SportsDataConfigStore.load(context)
                    message = "All sports-data and search credentials removed from this device."
                    error = false
                }) { Text("Clear providers", color = Muted, fontSize = 10.sp) }
            }
            Text(message, color = if (error) Red else Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun SecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: androidx.compose.material3.TextFieldColors
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = colors
    )
}

@Composable
private fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: androidx.compose.material3.TextFieldColors,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 3,
        colors = colors
    )
}
