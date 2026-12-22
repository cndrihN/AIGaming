package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SbMyPicksScreen(
    picks: List<SbSelection>,
    onRemove: (Int) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxWidth().background(Sb.Bg)) {
        SbDetailTopBar(title = "My Predictions", onBack = onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
            item {
                Row(Modifier.fillMaxWidth().padding(Sb.PadL), horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                    PerformanceCard("Saved", picks.size.toString(), Modifier.weight(1f))
                    PerformanceCard("Avg confidence", if (picks.isEmpty()) "—" else "${(picks.map { it.probability }.average()*100).toInt()}%", Modifier.weight(1f))
                    PerformanceCard("Resolved", "0", Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = Sb.PadL), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(" Prediction slip", color = Sb.Text, fontSize = Sb.Type.Heading, fontWeight = Sb.Type.Black)
                    if (picks.isNotEmpty()) {
                        Text("Clear all", color = Sb.BrandBright, fontSize = Sb.Type.Caption, modifier = Modifier.clickable { picks.indices.reversed().forEach(onRemove) })
                    }
                }
            }
            if (picks.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                        Column(Modifier.padding(Sb.PadXL), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📋", fontSize = 40.sp)
                            Spacer(Modifier.height(Sb.PadS))
                            Text("No saved predictions yet", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                            Text("Tap a probability on any event to add it here.", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                        }
                    }
                }
            } else {
                itemsIndexed(picks) { index, pick ->
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                        Row(Modifier.padding(Sb.PadM), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pick.runner, color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                                Text(pick.market, color = Sb.TextSub, fontSize = Sb.Type.Caption)
                                Text(pick.event, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${(pick.probability*100).toInt()}%", color = Sb.BrandBright, fontSize = Sb.Type.Title, fontWeight = Sb.Type.Bold)
                                Text("Remove", color = Sb.Lose, fontSize = Sb.Type.Caption, modifier = Modifier.clickable { onRemove(index) })
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(Sb.PadXL)) }
        }
    }
}

@Composable
private fun PerformanceCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = modifier) {
        Column(Modifier.padding(Sb.PadM), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = Sb.BrandBright, fontSize = Sb.Type.Heading, fontWeight = Sb.Type.Black)
            Text(label, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
        }
    }
}
