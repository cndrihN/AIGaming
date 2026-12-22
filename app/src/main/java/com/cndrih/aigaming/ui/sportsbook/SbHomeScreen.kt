package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SbHomeScreen(
    onOpenMatch: () -> Unit,
    onOpenRace: () -> Unit,
    onPredict: () -> Unit,
    onOpenLab: () -> Unit = {}
) {
    var selectedSport by remember { mutableStateOf("Football") }
    var query by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.background(Sb.Bg),
        verticalArrangement = Arrangement.spacedBy(Sb.PadS)
    ) {
        item {
            SbTopBar(
                onRewards = onOpenLab,
                onBalance = onOpenLab,
                onProfile = onOpenLab
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(Sb.RadiusS),
                color = Sb.BrandDeep,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable(onClick = onOpenLab)
            ) {
                Text(
                    "Open Statistical Prediction Lab  ›",
                    color = Sb.BrandBright,
                    fontSize = Sb.Type.Caption,
                    fontWeight = Sb.Type.Semi,
                    modifier = Modifier.padding(horizontal = Sb.PadM, vertical = Sb.PadS)
                )
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(Sb.RadiusM),
                color = Sb.Surface2,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Sb.PadM, vertical = Sb.PadM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = Sb.TextMuted)
                    Spacer(Modifier.width(Sb.PadS))
                    Text("Search", color = Sb.TextMuted, fontSize = Sb.Type.Body)
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Sb.PadL),
                horizontalArrangement = Arrangement.spacedBy(Sb.PadS)
            ) {
                SbData.categories.forEach { category ->
                    val icon = when (category) {
                        "Esports" -> "🎮"
                        "Football" -> "⚽"
                        "Scores" -> "6"
                        "Jewels" -> "💎"
                        else -> "🏇"
                    }
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface2) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(72.dp).padding(vertical = Sb.PadM).clickable { onPredict() }
                        ) {
                            Text(icon, fontSize = 22.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(category, color = Sb.TextSub, fontSize = Sb.Type.Caption)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(Sb.PadXS)) }
        item { Box(Modifier.padding(horizontal = Sb.PadL)) { SbPromoBanner(onClick = onPredict) } }
        item { Spacer(Modifier.height(Sb.PadXS)) }
        item { SbChips(items = SbData.sportTabs, selected = selectedSport, onSelect = { selectedSport = it }) }
        item { SbSectionHeader("Featured Matches", action = "View All", onAction = onPredict) }
        item {
            Surface(
                shape = RoundedCornerShape(Sb.RadiusM),
                color = Sb.Surface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable(onClick = onOpenMatch)
            ) {
                Column(Modifier.padding(Sb.PadL), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                    Text("PREDICTION TREBLE", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                    Text("Full Time Result", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                    Text("⚽ Braga (v Academico Viseu)", color = Sb.Text, fontSize = Sb.Type.Body)
                    Text("⚽ Inter Milan (v Lazio)", color = Sb.Text, fontSize = Sb.Type.Body)
                    Text("⚽ Sporting (v Estoril)", color = Sb.Text, fontSize = Sb.Type.Body)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SbBoostTag("VALUE BOOST")
                        Spacer(Modifier.width(Sb.PadS))
                        Text("🔥 864", color = Sb.AccentYellow, fontSize = Sb.Type.Caption)
                    }
                    Row(modifier = Modifier.fillMaxWidth().background(Sb.Surface2).padding(Sb.PadS), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("2.83 → 3.13", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                        Text("Combined 33.3%", color = Sb.BrandBright, fontSize = Sb.Type.Caption)
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(Sb.RadiusM),
                color = Sb.Surface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable(onClick = onOpenMatch)
            ) {
                Column(Modifier.padding(Sb.PadL), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                    Text("HO HO NO CLEAN SHEET", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                    Text("Both Teams to Score", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                    Text("⚽ Yes (Braga v Academico)", color = Sb.Text, fontSize = Sb.Type.Body)
                    Text("⚽ Yes (Inter Milan v Lazio)", color = Sb.Text, fontSize = Sb.Type.Body)
                    Text("⚽ Yes (Sporting v Estoril)", color = Sb.Text, fontSize = Sb.Type.Body)
                    SbBoostTag("+5% ACCA BOOST")
                }
            }
        }
        item { SbSectionHeader("Wed 23 Dec", action = "Racing", onAction = onOpenRace) }
        item {
            Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable(onClick = onOpenMatch)) {
                Column(Modifier.padding(Sb.PadL), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                        Text("X", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                        Text("2", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        Text("🇮🇹 Inter Milan", color = Sb.Text, fontSize = Sb.Type.Body, modifier = Modifier.weight(1f))
                        SbProbabilityChip("1", SbData.match.homeWin, modifier = Modifier.weight(0.5f), onClick = onOpenMatch)
                        SbProbabilityChip("X", SbData.match.draw, modifier = Modifier.weight(0.5f), onClick = onOpenMatch)
                        SbProbabilityChip("2", SbData.match.awayWin, modifier = Modifier.weight(0.5f), onClick = onOpenMatch)
                    }
                    Text("🇮🇹 Lazio", color = Sb.Text, fontSize = Sb.Type.Body)
                }
            }
        }
        item { Spacer(Modifier.height(Sb.PadXL)) }
    }
}
