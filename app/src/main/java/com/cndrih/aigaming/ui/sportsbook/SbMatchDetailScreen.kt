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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp

@Composable
fun SbMatchDetailScreen(
    onBack: () -> Unit,
    onSaveSelection: (SbSelection) -> Unit
) {
    val match = SbData.match
    var tab by remember { mutableStateOf("Popular") }
    var selected by remember { mutableStateOf<SbSelection?>(null) }

    Column(Modifier.fillMaxWidth().background(Sb.Bg)) {
        SbDetailTopBar(title = match.competition, onBack = onBack)
        Row(Modifier.fillMaxWidth().background(Sb.BrandDeep).padding(vertical = Sb.PadS), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("${match.home} v ${match.away}", color = Sb.Text, fontSize = Sb.Type.Title, fontWeight = Sb.Type.Bold)
            Text("  ⌄", color = Sb.BrandBright)
        }
        SbChips(items = SbData.footballTabs, selected = tab, onSelect = { tab = it })

        LazyColumn(verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
            item {
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Column(Modifier.padding(Sb.PadM), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Full Time Result", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                            Spacer(Modifier.weight(1f))
                            SbBoostTag("EARLY PAYOUT")
                            Spacer(Modifier.width(Sb.PadS))
                            Text("90° + Stoppage Time", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                            SbProbabilityChip("1", match.homeWin, Modifier.weight(1f), onClick = {
                                selected = SbSelection("m1-1", "${match.home} v ${match.away}", "Full Time Result", match.home, "1", match.homeWin, "Full Time Result")
                            })
                            SbProbabilityChip("X", match.draw, Modifier.weight(1f), onClick = {
                                selected = SbSelection("m1-x", "${match.home} v ${match.away}", "Full Time Result", "Draw", "X", match.draw, "Full Time Result")
                            })
                            SbProbabilityChip("2", match.awayWin, Modifier.weight(1f), onClick = {
                                selected = SbSelection("m1-2", "${match.home} v ${match.away}", "Full Time Result", match.away, "2", match.awayWin, "Full Time Result")
                            })
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Column(Modifier.padding(Sb.PadM), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        Text("To Lift the Trophy", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                            SbProbabilityChip(match.home, match.homeTrophy, Modifier.weight(1f), onClick = {
                                selected = SbSelection("m1-t1", "${match.home} v ${match.away}", "To Lift the Trophy", match.home, "Winner", match.homeTrophy, "To Lift the Trophy")
                            })
                            SbProbabilityChip(match.away, match.awayTrophy, Modifier.weight(1f), onClick = {
                                selected = SbSelection("m1-t2", "${match.home} v ${match.away}", "To Lift the Trophy", match.away, "Winner", match.awayTrophy, "To Lift the Trophy")
                            })
                        }
                    }
                }
            }
            item {
                match.combined?.let { combined ->
                    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                        Column(Modifier.padding(Sb.PadM), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(combined.runner, color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                                    Text("Result / Both Teams to Score", color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                                }
                                Text("${(combined.oldProbability*100).toInt()}% » ${(combined.newProbability*100).toInt()}%", color = Sb.AccentYellow, fontSize = Sb.Type.Heading, fontWeight = Sb.Type.Black)
                            }
                            SbBoostTag("VALUE BOOST")
                        }
                    }
                }
            }
            item { SbSectionHeader("Markets", action = "See all", onAction = {}) }
            items(SbData.marketLines.size) { index ->
                val line = SbData.marketLines[index]
                MarketLineRow(line, onClick = {
                    selected = SbSelection(line.label + index, "${match.home} v ${match.away}", line.market, line.label, line.market, line.probability, line.market)
                })
            }
            item { Spacer(Modifier.height(Sb.PadXS)) }
            item {
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Column(Modifier.padding(Sb.PadM), verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        Text("BET BUILDER", color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Black)
                        listOf("Inter Milan: Over 1 Corners in 1st Half", "Lazio: Over 2 Corners in 1st Half", "Inter Milan: Over 1 Corners in 2nd Half").forEach {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("○", color = Sb.TextMuted, fontSize = Sb.Type.Body)
                                Spacer(Modifier.width(Sb.PadS))
                                Text(it, color = Sb.TextSub, fontSize = Sb.Type.Caption)
                            }
                        }
                        Text("View 5 more legs", color = Sb.BrandBright, fontSize = Sb.Type.Caption)
                        SbDivider()
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Combined probability", color = Sb.TextSub, fontSize = Sb.Type.Caption)
                            Text("33.3%", color = Sb.AccentYellow, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                        }
                    }
                }
            }
            item { SbSectionHeader("Goalscorers") }
            item {
                Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL)) {
                    Row(Modifier.padding(Sb.PadM), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Any time", color = Sb.Text, fontSize = Sb.Type.Body)
                        Text("First", color = Sb.TextSub, fontSize = Sb.Type.Body)
                        Text("Last", color = Sb.TextSub, fontSize = Sb.Type.Body)
                    }
                }
            }
            item { Spacer(Modifier.height(Sb.PadXL)) }
        }

        selected?.let { sel ->
            SbSelectionSlip(selection = sel, onClear = { selected = null }, onAction = { onSaveSelection(sel) })
        }
    }
}

@Composable
private fun MarketLineRow(line: SbMarketLine, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(Sb.RadiusM), color = Sb.Surface, modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable(onClick = onClick)) {
        Row(Modifier.padding(Sb.PadM), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(4.dp), color = Sb.Surface3) {
                Text("🔥 ${line.interest}", color = Sb.AccentYellow, fontSize = Sb.Type.Micro, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
            }
            Spacer(Modifier.width(Sb.PadM))
            Column(modifier = Modifier.weight(1f)) {
                Text(line.label, color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                Text(line.market, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
            }
            Surface(shape = RoundedCornerShape(Sb.RadiusS), color = Sb.Surface3) {
                Text("${(line.probability*100).toInt()}%", color = Sb.AccentYellow, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold, modifier = Modifier.padding(horizontal = Sb.PadM, vertical = Sb.PadS))
            }
        }
    }
}
