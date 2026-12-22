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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
fun SbRaceDetailScreen(
    race: SbRace,
    onBack: () -> Unit,
    onOpenRunner: (SbRunner) -> Unit,
    onSaveSelection: (SbSelection) -> Unit
) {
    var marketTab by remember { mutableStateOf("Fixed") }
    var sort by remember { mutableStateOf("Form") }
    var selected by remember { mutableStateOf<SbRunner?>(null) }

    Column(Modifier.fillMaxWidth().background(Sb.Bg)) {
        SbDetailTopBar(
            title = race.meeting,
            subtitle = null,
            onBack = onBack,
            onSearch = { }
        )
        Row(Modifier.fillMaxWidth().background(Sb.BrandDeep).padding(horizontal = Sb.PadL, vertical = Sb.PadS), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("20:15 · ${race.countdown}", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                Text(race.distance, color = Sb.TextSub, fontSize = Sb.Type.Caption)
            }
            IconButton(onClick = {}) { Icon(Icons.Default.Notifications, contentDescription = "Notify", tint = Sb.Text) }
        }
        SbChips(items = SbData.marketTabs, selected = marketTab, onSelect = { marketTab = it })

        LazyColumn(verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
            item { Spacer(Modifier.height(Sb.PadXS)) }
            item {
                race.betBoost?.let { boost ->
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                        Column(Modifier.padding(Sb.PadM)) {
                            Text("VALUE BOOST »", color = Sb.BrandBright, fontSize = Sb.Type.Caption, fontWeight = Sb.Type.Bold)
                            Spacer(Modifier.height(Sb.PadS))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(32.dp).background(Color(0xFFFF4B4B)), contentAlignment = Alignment.Center) {
                                    Text("1", color = Color.White, fontWeight = Sb.Type.Black)
                                }
                                Spacer(Modifier.width(Sb.PadM))
                                Text("1  ${boost.runner}", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                                Spacer(Modifier.weight(1f))
                                Text("${(boost.oldProbability*100).toInt()}% » ${(boost.newProbability*100).toInt()}%", color = Sb.AccentYellow, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                            }
                            Text(boost.market, color = Sb.TextMuted, fontSize = Sb.Type.Caption, modifier = Modifier.padding(start = 44.dp))
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Row(Modifier.padding(Sb.PadM), verticalAlignment = Alignment.CenterVertically) {
                        Text("RACING INSIGHTS", color = Sb.Text, fontSize = Sb.Type.Body, fontWeight = Sb.Type.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("Overview and tips  ⌄", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("3 Places", color = Sb.Text, fontSize = Sb.Type.Body, fontWeight = Sb.Type.Semi)
                    Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        listOf("Form", "Flucs", "Overview").forEach { label ->
                            Surface(shape = RoundedCornerShape(Sb.RadiusS), color = if (sort == label) Sb.Surface3 else Sb.Surface2) {
                                Text("$label ⌄", color = if (sort == label) Sb.Text else Sb.TextSub, fontSize = Sb.Type.Caption, modifier = Modifier.padding(horizontal = Sb.PadS, vertical = Sb.PadXS).clickable { sort = label })
                            }
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("No.", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                    Text("☆", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                    Spacer(Modifier.weight(1f))
                    Text("Win ▾", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                    Spacer(Modifier.width(48.dp))
                    Text("Place", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                }
            }
            items(race.runners.size) { index -> RunnerRow(race.runners[index], selected?.id == race.runners[index].id, onOpenRunner, onSelect = { selected = it }) }
            item { Spacer(Modifier.height(Sb.PadXL)) }
        }

        selected?.let { runner ->
            SbSelectionSlip(
                selection = SbSelection(
                    id = runner.id, event = race.title, market = "Fixed Win",
                    runner = runner.name, line = "Win", probability = runner.winProbability,
                    confidenceLabel = "Fixed Win"
                ),
                onClear = { selected = null },
                onAction = {
                    onSaveSelection(
                        SbSelection(
                            id = runner.id, event = race.title, market = "Fixed Win",
                            runner = runner.name, line = "Win", probability = runner.winProbability,
                            confidenceLabel = "Fixed Win"
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun RunnerRow(
    runner: SbRunner,
    selected: Boolean,
    onOpenRunner: (SbRunner) -> Unit,
    onSelect: (SbRunner) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(Sb.RadiusM),
        color = if (selected) Sb.Surface3 else Sb.Surface,
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, Sb.Brand) else null,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable { onSelect(runner) }
    ) {
        Column(Modifier.padding(Sb.PadM)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(Color(runner.boxColor)), contentAlignment = Alignment.Center) {
                    Text(runner.number.toString(), color = Color.White, fontWeight = Sb.Type.Black)
                }
                Spacer(Modifier.width(Sb.PadM))
                Column(modifier = Modifier.weight(1f)) {
                    Text(runner.name + if (runner.scratched) " (Scratched)" else "", color = if (runner.scratched) Sb.TextMuted else Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                    Text("${runner.trainer}  ${runner.form}", color = Sb.TextMuted, fontSize = Sb.Type.Caption, modifier = Modifier.clickable { onOpenRunner(runner) })
                }
                SbProbabilityChip("Win", runner.winProbability, onClick = { onSelect(runner) })
                Spacer(Modifier.width(Sb.PadS))
                SbProbabilityChip("Place", runner.placeProbability, onClick = { onSelect(runner) })
            }
            Spacer(Modifier.height(Sb.PadS))
            Text("Open  ${(runner.openWin*100).toInt()}%   ${(runner.openPlace*100).toInt()}%", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
        }
    }
}
