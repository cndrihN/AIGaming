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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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

@Composable
fun SbRacingScreen(
    onBack: () -> Unit,
    onOpenRace: (SbRace) -> Unit
) {
    var selectedDay by remember { mutableStateOf("Next to jump") }
    var ausNz by remember { mutableStateOf(true) }
    var row by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxWidth().background(Sb.Bg)) {
        SbDetailTopBar(title = "Racing", onBack = onBack)
        SbChips(items = SbData.raceDays, selected = selectedDay, onSelect = { selectedDay = it })
        Spacer(Modifier.height(Sb.PadS))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(Sb.PadS)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("NEXT TO JUMP", color = Sb.Text, fontSize = Sb.Type.Heading, fontWeight = Sb.Type.Black)
                    Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        FilterToggle("Aus/NZ", ausNz) { ausNz = it }
                        FilterToggle("ROW", row) { row = it }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Sb.PadS)) {
                        SbData.quickPicks.take(3).forEach { pick ->
                            Surface(shape = RoundedCornerShape(Sb.RadiusS), color = Sb.Surface2) {
                                Row(Modifier.padding(horizontal = Sb.PadS, vertical = Sb.PadXS), verticalAlignment = Alignment.CenterVertically) {
                                    Text("🏇", fontSize = Sb.Type.Caption)
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Sb.Brand, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(Sb.RadiusS), color = Sb.Surface2) {
                        Text("Quick Pick  ⌄", color = Sb.TextSub, fontSize = Sb.Type.Caption, modifier = Modifier.padding(horizontal = Sb.PadM, vertical = Sb.PadXS))
                    }
                }
            }
            items(SbData.races.size) { index ->
                val race = SbData.races[index]
                RaceRow(race = race, onClick = { onOpenRace(race) })
            }
            item { Spacer(Modifier.height(Sb.PadXL)) }
        }
    }
}

@Composable
private fun FilterToggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(Sb.RadiusS),
        color = Sb.Surface2,
        modifier = Modifier.clickable { onToggle(!checked) }
    ) {
        Row(Modifier.padding(horizontal = Sb.PadS, vertical = Sb.PadXS), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Sb.TextSub, fontSize = Sb.Type.Caption)
            Spacer(Modifier.width(4.dp))
            Surface(shape = RoundedCornerShape(4.dp), color = Sb.Brand) {
                if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = Sb.Bg, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun RaceRow(race: SbRace, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(Sb.RadiusM),
        color = Sb.Surface,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(Sb.PadM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(race.flag, fontSize = Sb.Type.Heading)
            Spacer(Modifier.width(Sb.PadM))
            Column(modifier = Modifier.weight(1f)) {
                Text(race.title, color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                Text(race.countdown, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
            }
            val count = if (race.id == "r6") "1" else if (race.id == "r4") "2" else "1"
            Surface(shape = RoundedCornerShape(4.dp), color = Sb.Brand) {
                Text("» $count", color = Sb.Bg, fontSize = Sb.Type.Caption, fontWeight = Sb.Type.Bold, modifier = Modifier.padding(horizontal = Sb.PadS, vertical = 4.dp))
            }
        }
    }
}
