package com.cndrih.aigaming.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ShimmerBase = Color(0xFF202020)
private val ShimmerHighlight = Color(0xFF343434)
private val SkeletonCard = Color(0xFF171717)
private val SkeletonStroke = Color(0xFF303030)

@Composable
private fun rememberCardShimmer(): Brush {
    val transition = rememberInfiniteTransition(label = "card-shimmer")
    val translateX by transition.animateFloat(
        initialValue = -420f,
        targetValue = 920f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer-offset"
    )
    return Brush.linearGradient(
        colors = listOf(ShimmerBase, ShimmerHighlight, ShimmerBase),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 330f, 180f)
    )
}

@Composable
private fun ShimmerBlock(
    modifier: Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(modifier.background(rememberCardShimmer(), shape))
}

@Composable
fun AiAnalysisSkeletonList() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("AI is analysing the event data", color = Color(0xFFAAAAAA))
            Spacer(Modifier.width(8.dp))
            ShimmerBlock(Modifier.size(9.dp), CircleShape)
        }
        repeat(2) {
            PredictionCardSkeleton()
        }
    }
}

@Composable
fun PredictionCardSkeleton() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SkeletonCard),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SkeletonStroke),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp,
            pressedElevation = 1.dp,
            focusedElevation = 1.dp,
            hoveredElevation = 1.dp,
            draggedElevation = 1.dp,
            disabledElevation = 1.dp
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBlock(Modifier.size(48.dp), RoundedCornerShape(14.dp))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    ShimmerBlock(Modifier.fillMaxWidth(0.72f).height(13.dp))
                    ShimmerBlock(Modifier.fillMaxWidth(0.48f).height(10.dp))
                    ShimmerBlock(Modifier.fillMaxWidth(0.34f).height(9.dp))
                }
                ShimmerBlock(Modifier.size(50.dp), RoundedCornerShape(CircleShape))
            }
            Spacer(Modifier.height(13.dp))
            ShimmerBlock(Modifier.fillMaxWidth(0.56f).height(10.dp))
            Spacer(Modifier.height(8.dp))
            ShimmerBlock(Modifier.fillMaxWidth(0.82f).height(14.dp))
            Spacer(Modifier.height(13.dp))
            ShimmerBlock(Modifier.fillMaxWidth().height(6.dp), RoundedCornerShape(CircleShape))
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBlock(Modifier.weight(1f).height(10.dp))
                Spacer(Modifier.width(12.dp))
                ShimmerBlock(Modifier.width(66.dp).height(11.dp))
            }
        }
    }
}

@Composable
fun ProviderModelsSkeleton() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SkeletonCard),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            ShimmerBlock(Modifier.fillMaxWidth(0.5f).height(11.dp))
            repeat(3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBlock(Modifier.size(16.dp), RoundedCornerShape(CircleShape))
                    Spacer(Modifier.width(9.dp))
                    ShimmerBlock(Modifier.fillMaxWidth(if (it == 1) 0.6f else 0.78f).height(11.dp))
                }
            }
        }
    }
}
