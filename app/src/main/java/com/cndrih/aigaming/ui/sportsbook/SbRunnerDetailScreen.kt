package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SbRunnerDetailScreen(
    runnerName: String,
    onBack: () -> Unit,
    onSaveSelection: (SbSelection) -> Unit
) {
    var tab by remember { mutableStateOf("Career Stats") }
    val win = 0.0455f
    val place = 0.3182f

    Column(Modifier.fillMaxWidth().background(Sb.Bg)) {
        SbDetailTopBar(title = runnerName, onBack = onBack)
        Column(Modifier.fillMaxWidth().background(Sb.Surface).padding(Sb.PadL)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Win", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                Text("Place", color = Sb.TextSub, fontSize = Sb.Type.Caption)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${(win*100).toInt()}%", color = Sb.BrandBright, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                Text("${(place*100).toInt()}%", color = Sb.BrandBright, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
            }
            Spacer(Modifier.height(Sb.PadXS))
            LinearProgressIndicator(progress = { win }, color = Sb.BrandBright, trackColor = Sb.Surface3, modifier = Modifier.fillMaxWidth().height(6.dp))
            Spacer(Modifier.height(Sb.PadXS))
            LinearProgressIndicator(progress = { place }, color = Sb.BrandBright, trackColor = Sb.Surface3, modifier = Modifier.fillMaxWidth().height(6.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = Sb.PadL), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                    StatRow(listOf("🐾" to SbData.profileStats[0], "Dam" to SbData.profileStats[1], "Type" to SbData.profileStats[2]))
                    StatRow(listOf("$" to SbData.profileStats[3], "Overall" to SbData.profileStats[4]), large = true)
                    StatRow(listOf("📍" to SbData.profileStats[5], "Winning Distance" to SbData.profileStats[6]))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadL), modifier = Modifier.padding(horizontal = Sb.PadL)) {
                    listOf("Career Stats", "Previous Runs").forEach { label ->
                        Column(modifier = Modifier.clickable { tab = label }) {
                            Text(label, color = if (tab == label) Sb.Text else Sb.TextMuted, fontSize = Sb.Type.Subtitle, fontWeight = if (tab == label) Sb.Type.Bold else Sb.Type.Medium)
                            if (tab == label) Box(Modifier.fillMaxWidth().height(2.dp).background(Sb.BrandBright))
                        }
                    }
                }
            }
            if (tab == "Career Stats") {
                item {
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                        Column(Modifier.padding(Sb.PadM), verticalArrangement = Arrangement.spacedBy(Sb.PadM)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadXL)) {
                                SbStatCell("DLS", "23")
                                SbStatCell("DLW", "139")
                            }
                            SbDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadL)) {
                                SbStatCell("Track", "20-1-1-5", Modifier.weight(1f))
                                SbStatCell("Distance", "21-1-1-5", Modifier.weight(1f))
                                SbStatCell("Trk/Distance", "19-1-1-5", Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                items(SbData.previousRuns.size) { index ->
                    val run = SbData.previousRuns[index]
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                        Row(Modifier.padding(Sb.PadM), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${run.date} · ${run.track}", color = Sb.Text, fontSize = Sb.Type.Body, fontWeight = Sb.Type.Semi)
                                Text(run.detail, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                            }
                            Text(if (run.scratched) "Scratched" else run.result, color = if (run.scratched) Sb.TextMuted else Sb.BrandBright, fontSize = Sb.Type.Body, fontWeight = Sb.Type.Bold)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(Sb.PadXL)) }
        }

        SbSelectionSlip(
            selection = SbSelection(
                id = runnerName, event = "Race 6 Q1 Lakeside", market = "Fixed Win",
                runner = runnerName, line = "Win", probability = 0.51f, confidenceLabel = "Fixed Win"
            ),
            onClear = {},
            onAction = {
                onSaveSelection(
                    SbSelection(
                        id = runnerName, event = "Race 6 Q1 Lakeside", market = "Fixed Win",
                        runner = runnerName, line = "Win", probability = 0.51f, confidenceLabel = "Fixed Win"
                    )
                )
            }
        )
    }
}

@Composable
private fun StatRow(pairs: List<Pair<String, SbProfileStat>>, large: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
        pairs.forEach { (icon, stat) ->
            Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface2, modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(Sb.PadM)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(icon, fontSize = Sb.Type.Subtitle)
                        Spacer(Modifier.width(Sb.PadXS))
                        Text(stat.label, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                    }
                    Spacer(Modifier.height(Sb.PadXS))
                    Text(stat.value, color = Sb.Text, fontSize = if (large) Sb.Type.Subtitle else Sb.Type.Body, fontWeight = Sb.Type.Bold)
                }
            }
        }
    }
}
