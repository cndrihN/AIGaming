package com.cndrih.aigaming.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cndrih.aigaming.data.LiveSportsEvent
import com.cndrih.aigaming.domain.Sport

private val LiveCard = Color(0xFF171717)
private val LiveText = Color.White
private val LiveMuted = Color(0xFFAAAAAA)
private val LiveGreen = Color(0xFF39E75F)
private val LiveBorder = Color(0xFF303030)

@Composable
fun LiveSportsEventCard(
    event: LiveSportsEvent,
    enabled: Boolean = true,
    onAnalyze: () -> Unit
) {
    val icon = when (event.sport) {
        Sport.HORSE_RACING -> Icons.Outlined.EmojiEvents
        Sport.HOUND_RACING -> Icons.Outlined.Pets
        Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION -> Icons.Outlined.Sports
        Sport.FOOTBALL -> Icons.Outlined.SportsSoccer
        Sport.ALL -> Icons.Outlined.Sports
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = LiveCard),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LiveBorder),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp,
            pressedElevation = 1.dp,
            focusedElevation = 1.dp,
            hoveredElevation = 1.dp,
            draggedElevation = 1.dp,
            disabledElevation = 1.dp
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = event.sport.label, tint = LiveGreen)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(event.sport.label.uppercase(), color = LiveGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(event.eventName, color = LiveText, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(shape = CircleShape, color = LiveGreen.copy(alpha = 0.13f)) {
                    Text("LIVE DATA", color = LiveGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
            }
            Text(
                listOf(event.competition, event.venue, event.eventTime).filter { it.isNotBlank() }.joinToString(" · "),
                color = LiveMuted,
                fontSize = 10.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                "Participants: " + event.participants.take(6).joinToString(", ") +
                    if (event.participants.size > 6) " +${event.participants.size - 6} more" else "",
                color = LiveText,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                "Source: ${event.sourceName} · ${event.status.ifBlank { "Status unavailable" }}",
                color = LiveMuted,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
            Button(
                onClick = onAnalyze,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LiveGreen, contentColor = Color.Black)
            ) {
                Text("Analyse this event with AI", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}
