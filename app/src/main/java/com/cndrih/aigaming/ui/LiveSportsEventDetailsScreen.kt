package com.cndrih.aigaming.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cndrih.aigaming.data.PredictionState
import com.cndrih.aigaming.data.SportsEventEntity
import com.cndrih.aigaming.domain.Sport

private val DetailBg = Color(0xFF171717)
private val DetailText = Color.White
private val DetailMuted = Color(0xFFAAAAAA)
private val DetailGreen = Color(0xFF39E75F)
private val DetailLine = Color(0xFF303030)

@Composable
fun LiveSportsEventDetailsScreen(
    entity: SportsEventEntity,
    onBack: () -> Unit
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 17.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = DetailText)
            }
            Text("Event details", color = DetailText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DetailBg),
            shape = RoundedCornerShape(19.dp),
            border = BorderStroke(1.dp, DetailLine),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = event.sport.label, tint = DetailGreen)
                    Spacer(Modifier.width(9.dp))
                    Text(event.sport.label.uppercase(), color = DetailGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(event.eventName, color = DetailText, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 9.dp))
                Text(event.competition, color = DetailMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Text(listOf(event.eventTime, event.venue, event.status).filter { it.isNotBlank() }.joinToString(" · "), color = DetailMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 9.dp))
                Spacer(Modifier.height(12.dp))
                Text("PARTICIPANTS", color = DetailGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                event.participants.forEach { participant ->
                    Text("• $participant", color = DetailText, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Text("Source: ${event.sourceName}", color = DetailMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DetailBg),
            shape = RoundedCornerShape(19.dp),
            border = BorderStroke(1.dp, DetailLine),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("AI PREDICTION", color = DetailGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                when {
                    entity.predictionStatus == PredictionState.READY && prediction != null -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 9.dp)) {
                            Text(prediction.selection, color = DetailText, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${prediction.confidence}%", color = DetailGreen, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(prediction.predictedOutcome, color = DetailMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
                        Text(prediction.recommendedMarket, color = DetailGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 11.dp))
                        LinearProgressIndicator(
                            progress = { prediction.confidence / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 7.dp).height(6.dp),
                            color = DetailGreen,
                            trackColor = DetailLine
                        )
                        Text("AI confidence is an uncalibrated model estimate, not historical accuracy or a proven probability.", color = DetailMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
                        Text("Predicted Winning Strategy", color = DetailGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                        Text(prediction.strategy, color = DetailText, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                        Text("Analysis", color = DetailGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                        Text(prediction.explanation, color = DetailMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                        Text("Key insights", color = DetailGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                        prediction.insights.forEach { Text("• $it", color = DetailMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
                        Text("Risk: ${prediction.risk}", color = DetailMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
                        Text("Alternative: ${prediction.alternative}", color = DetailMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                        Text("Invalidation conditions: ${prediction.invalidation}", color = DetailMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                        Text("Provider: ${prediction.providerName} · ${prediction.modelName}", color = DetailMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 11.dp))
                    }
                    entity.predictionStatus == PredictionState.WAITING_FOR_PROVIDER -> {
                        Text("Connect your OpenAI-compatible provider and choose a model in Settings. Predictions will begin automatically when the provider is configured.", color = DetailMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
                    }
                    entity.predictionStatus == PredictionState.NOT_PREDICTABLE -> {
                        Text("This event is completed, cancelled or abandoned. The app does not generate a new pre-event prediction.", color = DetailMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
                    }
                    entity.predictionStatus == PredictionState.FAILED -> {
                        Text("The last AI request could not be completed. The app will retry automatically after its retry interval.", color = DetailMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
                        entity.predictionError?.let { Text(it, color = Color(0xFFEF5350), fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp)) }
                    }
                    else -> {
                        Text("The event is saved. AI analysis is running in the background. This section will fill automatically when the model responds.", color = DetailMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
                        Spacer(Modifier.height(13.dp))
                        repeat(4) { index ->
                            LiveDetailShimmer(Modifier.fillMaxWidth(if (index == 1) 0.66f else 0.94f).height(if (index == 2) 7.dp else 13.dp))
                            Spacer(Modifier.height(9.dp))
                        }
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = DetailGreen,
                            trackColor = DetailLine
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DetailBg),
            shape = RoundedCornerShape(19.dp),
            border = BorderStroke(1.dp, DetailLine),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(15.dp)) {
                Text("DATA SOURCES", color = DetailGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(event.sourceName, color = DetailText, fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp))
                Text(event.sourceUrl, color = DetailMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                prediction?.webSourceReferences.orEmpty().forEach { source ->
                    Text(source, color = DetailMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Text("Last fetched: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(entity.lastFetchedAt))}", color = DetailMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 8.dp))
                if (entity.predictionGeneratedAt > 0L) {
                    Text("Prediction cached: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(entity.predictionGeneratedAt))}", color = DetailMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 4.dp))
                }
                entity.analysisDataSnapshot?.takeIf { it.isNotBlank() }?.let { snapshot ->
                    Text("DATA SNAPSHOT USED FOR AI", color = DetailGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 13.dp))
                    Text(snapshot.take(2200), color = DetailMuted, fontSize = 9.sp, lineHeight = 13.sp, modifier = Modifier.padding(top = 5.dp))
                }
                if (entity.predictionExpiresAt > System.currentTimeMillis() && entity.predictionStatus == PredictionState.READY) {
                    Text("Prediction cache expires: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(entity.predictionExpiresAt))}", color = DetailMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LiveDetailShimmer(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "detail-prediction-shimmer")
    val offset by transition.animateFloat(
        initialValue = -320f,
        targetValue = 640f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "detail-shimmer-offset"
    )
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFF202020), Color(0xFF3A3A3A), Color(0xFF202020)),
        start = Offset(offset, 0f),
        end = Offset(offset + 280f, 48f)
    )
    Box(modifier.background(brush, RoundedCornerShape(8.dp)))
}
