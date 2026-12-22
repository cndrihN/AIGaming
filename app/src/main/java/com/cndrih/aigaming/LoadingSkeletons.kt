package com.cndrih.aigaming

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/** Reusable animated skeleton placeholders for provider-backed content loading. */
@Composable
fun ShimmerSkeletonContent(
    lines: Int = 3,
    showLeadingAvatar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aigaming-skeleton-shimmer")
    val shift by transition.animateFloat(
        initialValue = -520f,
        targetValue = 920f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aigaming-skeleton-shift"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val shimmer = Brush.linearGradient(
        colors = listOf(base.copy(alpha = 0.45f), base.copy(alpha = 0.95f), base.copy(alpha = 0.45f)),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 0f)
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (showLeadingAvatar) Box(Modifier.size(48.dp).background(shimmer, CircleShape))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth(0.48f).height(14.dp).background(shimmer, RoundedCornerShape(8.dp)))
                Box(Modifier.fillMaxWidth(0.82f).height(10.dp).background(shimmer, RoundedCornerShape(8.dp)))
            }
        }
        repeat(lines.coerceIn(1, 6)) { index ->
            val width = when (index % 3) {
                0 -> 1f
                1 -> 0.88f
                else -> 0.66f
            }
            Box(
                Modifier.fillMaxWidth(width).height(if (index == 0) 12.dp else 9.dp)
                    .background(shimmer, RoundedCornerShape(8.dp))
            )
        }
    }
}

@Composable
fun ShimmerSkeletonCard(
    lines: Int = 3,
    showLeadingAvatar: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )
    ) {
        Column(Modifier.padding(16.dp)) {
            ShimmerSkeletonContent(lines = lines, showLeadingAvatar = showLeadingAvatar)
        }
    }
}
