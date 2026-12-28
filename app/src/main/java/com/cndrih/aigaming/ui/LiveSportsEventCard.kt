package com.cndrih.aigaming.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cndrih.aigaming.data.PredictionState
import com.cndrih.aigaming.data.SportsEventEntity
import com.cndrih.aigaming.domain.Sport

private val LiveCard = Color(0xFF171717)
private val LiveText = Color.White
private val LiveMuted = Color(0xFFAAAAAA)
private val LiveGreen = Color(0xFF39E75F)
private val LiveBorder = Color(0xFF303030)

@Composable
private fun LiveShimmerLine(modifier: Modifier, radius: RoundedCornerShape = RoundedCornerShape(8.dp)) {
    val transition = rememberInfiniteTransition(label = "live-card-shimmer")
    val shift by transition.animateFloat(
        initialValue = -250f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live-shimmer-shift"
    )
    val brush = remember(shift) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF202020), Color(0xFF383838), Color(0xFF202020)),
            start = Offset(shift, 0f),
            end = Offset(shift + 230f, 48f)
        )
    }
    Box(modifier.background(brush, radius))
}

@Composable
fun LiveSportsEventCard(
    entity: SportsEventEntity,
    onOpen: () -> Unit
) {
    val event = entity.toLiveSportsEvent()
    val prediction = entity.predictionOrNull()
    val icon = when (event.sport) {
        Sport.HORSE_RACING -> Icons.Outlined.EmojiEvents
        Sport.HOUND_RACING -> Icons.Outlined.Pets
        Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION -> Icons.Outlined.Sports
        Sport.FOOTBALL -> Icons.Outlined.SportsSoccer
        Sport.ALL -> Icons.Outlined.Sports
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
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
            Spacer(Modifier.height(10.dp))
            when {
                entity.predictionStatus == PredictionState.READY && prediction != null -> {
                    Text("AI PREDICTION", color = LiveGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                        Text(prediction.selection, color = LiveText, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${prediction.confidence}%", color = LiveGreen, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(prediction.recommendedMarket, color = LiveMuted, fontSize = 10.sp)
                    LinearProgressIndicator(
                        progress = { prediction.confidence / 100f },
                        modifier = Modifier.fillMaxWidth().padding(top = 7.dp).height(5.dp),
                        color = LiveGreen,
                        trackColor = LiveBorder
                    )
                    Text("Uncalibrated AI estimate · tap for full analysis", color = LiveMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 5.dp))
                }
                entity.predictionStatus == PredictionState.NOT_PREDICTABLE -> {
                    Text("EVENT COMPLETED / NOT PREDICTABLE", color = LiveMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                entity.predictionStatus == PredictionState.WAITING_FOR_PROVIDER -> {
                    Text("PREDICTION NOT READY", color = LiveMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("Add an OpenAI-compatible provider in Settings to enable automatic analysis.", color = LiveMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                }
                entity.predictionStatus == PredictionState.FAILED -> {
                    Text("AI ANALYSIS TEMPORARILY UNAVAILABLE", color = Color(0xFFEF5350), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("Automatic retry is scheduled. The event data remains available.", color = LiveMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                }
                else -> {
                    Text("AI PREDICTION · GENERATING IN BACKGROUND", color = LiveGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LiveShimmerLine(Modifier.fillMaxWidth(0.72f).height(12.dp).padding(top = 4.dp))
                    LiveShimmerLine(Modifier.fillMaxWidth().height(5.dp).padding(top = 8.dp), RoundedCornerShape(CircleShape))
                    Text("Prediction details will appear here when the model finishes.", color = LiveMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Text(
                "Source: ${event.sourceName} · ${event.status.ifBlank { "Status unavailable" }}",
                color = LiveMuted,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
