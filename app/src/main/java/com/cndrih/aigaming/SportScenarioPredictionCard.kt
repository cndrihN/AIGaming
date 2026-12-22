package com.cndrih.aigaming

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cndrih.aigaming.domain.SportDefinition
import com.cndrih.aigaming.domain.SportModelFamily
import com.cndrih.aigaming.domain.SportScenarioInput
import com.cndrih.aigaming.domain.SportScenarioPredictionEngine
import com.cndrih.aigaming.domain.SportScenarioResult
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

@Composable
fun SportScenarioPredictionCard(sport: SportDefinition) {
    val context = LocalContext.current
    var participantA by rememberSaveable(sport.id) { mutableStateOf("") }
    var participantB by rememberSaveable(sport.id) { mutableStateOf("") }
    var strengthA by rememberSaveable(sport.id) { mutableStateOf("1500") }
    var strengthB by rememberSaveable(sport.id) { mutableStateOf("1500") }
    var formA by rememberSaveable(sport.id) { mutableStateOf("0") }
    var formB by rememberSaveable(sport.id) { mutableStateOf("0") }
    var matchupA by rememberSaveable(sport.id) { mutableStateOf("0") }
    var matchupB by rememberSaveable(sport.id) { mutableStateOf("0") }
    var conditionsA by rememberSaveable(sport.id) { mutableStateOf("0") }
    var conditionsB by rememberSaveable(sport.id) { mutableStateOf("0") }
    var samplesA by rememberSaveable(sport.id) { mutableStateOf("0") }
    var samplesB by rememberSaveable(sport.id) { mutableStateOf("0") }
    var age by rememberSaveable(sport.id) { mutableStateOf("0") }
    var homeAdvantage by rememberSaveable(sport.id) { mutableStateOf("2") }
    var result by remember(sport.id) { mutableStateOf<SportScenarioResult?>(null) }
    var status by remember(sport.id) { mutableStateOf("Enter verified ratings and feature inputs to calculate a scenario.") }
    val profile = SportScenarioPredictionEngine.profile(sport.id)
    val teamSport = sport.modelFamily == SportModelFamily.TEAM_SCORE

    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("SPORT-AWARE SCENARIO BASELINE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(sport.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(profile.featureSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Pairwise comparison · user/provider-supplied evidence", style = MaterialTheme.typography.labelMedium)
            ScenarioField(participantA, { participantA = it }, if (teamSport) "Team A / home participant" else "Athlete / competitor A")
            ScenarioField(participantB, { participantB = it }, if (teamSport) "Team B / away participant" else "Athlete / competitor B")
            ScenarioPair(strengthA, { strengthA = it }, "A strength rating", strengthB, { strengthB = it }, "B strength rating", true)
            Text("Recent form index (−20 to +20)", style = MaterialTheme.typography.labelMedium)
            ScenarioPair(formA, { formA = it }, "A form", formB, { formB = it }, "B form", true)
            Text("Sport-specific matchup edge (−20 to +20)", style = MaterialTheme.typography.labelMedium)
            ScenarioPair(matchupA, { matchupA = it }, "A matchup", matchupB, { matchupB = it }, "B matchup", true)
            Text("Conditions / environment index (−20 to +20)", style = MaterialTheme.typography.labelMedium)
            ScenarioPair(conditionsA, { conditionsA = it }, "A conditions", conditionsB, { conditionsB = it }, "B conditions", true)
            Text("Evidence and context", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            ScenarioPair(samplesA, { samplesA = it }, "A sample size", samplesB, { samplesB = it }, "B sample size", false)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScenarioField(age, { age = it }, "Data age (minutes)", Modifier.weight(1f), false)
                if (teamSport) ScenarioField(homeAdvantage, { homeAdvantage = it }, "Home advantage", Modifier.weight(1f), true)
            }
            Button(onClick = {
                try {
                    val input = SportScenarioInput(
                        sportId = sport.id,
                        participantA = participantA.trim(),
                        participantB = participantB.trim(),
                        strengthA = strengthA.toDouble(),
                        strengthB = strengthB.toDouble(),
                        recentFormA = formA.toDouble(), recentFormB = formB.toDouble(),
                        matchupA = matchupA.toDouble(), matchupB = matchupB.toDouble(),
                        conditionsA = conditionsA.toDouble(), conditionsB = conditionsB.toDouble(),
                        homeAdvantage = if (teamSport) homeAdvantage.toDouble() else 0.0,
                        matchesA = samplesA.toInt(), matchesB = samplesB.toInt(),
                        dataAgeMinutes = age.toLong()
                    )
                    val calculated = SportScenarioPredictionEngine.predict(input)
                    result = calculated
                    val record = JSONObject().apply {
                        put("createdAt", System.currentTimeMillis())
                        put("sportId", sport.id)
                        put("participantA", calculated.participantA)
                        put("participantB", calculated.participantB)
                        put("probabilityA", calculated.probabilityA)
                        put("drawProbability", calculated.drawProbability)
                        put("probabilityB", calculated.probabilityB)
                        put("evidence", calculated.evidenceLabel)
                        put("model", calculated.modelLabel)
                    }
                    val prefs = context.getSharedPreferences("sport_scenario_history", Context.MODE_PRIVATE)
                    val all = JSONArray(prefs.getString("records", "[]") ?: "[]").put(record)
                    val retained = JSONArray()
                    for (index in maxOf(0, all.length() - 100) until all.length()) retained.put(all.getJSONObject(index))
                    prefs.edit().putString("records", retained.toString()).apply()
                    status = "Scenario calculated and saved locally. No external event data was inferred."
                } catch (error: Exception) {
                    result = null
                    status = error.message ?: "Unable to calculate this scenario. Check the inputs."
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Calculate ${sport.displayName} scenario")
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            result?.let { prediction ->
                HorizontalDivider()
                Text("PAIRWISE OUTCOME ESTIMATES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(prediction.modelLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScenarioProbability(prediction.participantA, prediction.probabilityA, Modifier.weight(1f))
                    if (prediction.drawProbability > 0.0) ScenarioProbability("Draw", prediction.drawProbability, Modifier.weight(1f))
                    ScenarioProbability(prediction.participantB, prediction.probabilityB, Modifier.weight(1f))
                }
                LinearProgressIndicator(progress = { prediction.probabilityA.toFloat() }, modifier = Modifier.fillMaxWidth())
                Text("Evidence: ${prediction.evidenceLabel} · score ${String.format(Locale.US, "%.2f", prediction.evidenceScore)}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Pairwise scenario estimates only—not outright race/field win probabilities, score/set projections or calibrated market probabilities. Dedicated provider-backed sport models and validation are still required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScenarioField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    decimal: Boolean = true
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        singleLine = true, modifier = modifier
    )
}

@Composable
private fun ScenarioPair(
    first: String, onFirst: (String) -> Unit, firstLabel: String,
    second: String, onSecond: (String) -> Unit, secondLabel: String,
    decimal: Boolean
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ScenarioField(first, onFirst, firstLabel, Modifier.weight(1f), decimal)
        ScenarioField(second, onSecond, secondLabel, Modifier.weight(1f), decimal)
    }
}

@Composable
private fun ScenarioProbability(label: String, probability: Double, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 2)
        Text(
            String.format(Locale.US, "%.1f%%", probability * 100.0),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
