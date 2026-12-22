package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SbInsightsScreen(onBack: () -> Unit) {
    val perf = SbData.performance
    Column(Modifier.fillMaxWidth().background(Sb.Bg)) {
        SbDetailTopBar(title = "Strategy Hub", onBack = onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
            item {
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Column(Modifier.padding(Sb.PadL), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        Text("Performance centre", color = Sb.Text, fontSize = Sb.Type.Heading, fontWeight = Sb.Type.Black)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SbStatCell("Predictions", perf.predictions.toString(), Modifier.weight(1f))
                            SbStatCell("Resolved", perf.resolved.toString(), Modifier.weight(1f))
                            SbStatCell("Hits", perf.hits.toString(), Modifier.weight(1f))
                            SbStatCell("ROI", "+${perf.roiPercent}%", Modifier.weight(1f))
                        }
                        Text("Hit rate", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                        LinearProgressIndicator(progress = { perf.hits / perf.resolved.toFloat() }, color = Sb.BrandBright, trackColor = Sb.Surface3, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item { SbSectionHeader("Strategy notes") }
            items(SbData.tips) { tip ->
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Column(Modifier.padding(Sb.PadM), verticalArrangement = Arrangement.spacedBy(Sb.PadXS)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SbBoostTag(tip.category)
                            Spacer(Modifier.width(Sb.PadS))
                            Text("${tip.readMinutes} min read", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                        }
                        Text(tip.title, color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                        Text(tip.summary, color = Sb.TextSub, fontSize = Sb.Type.Caption)
                        Text("Confidence ${(tip.confidence*100).toInt()}%", color = Sb.BrandBright, fontSize = Sb.Type.Caption)
                    }
                }
            }
            item { Spacer(Modifier.height(Sb.PadXL)) }
        }
    }
}
