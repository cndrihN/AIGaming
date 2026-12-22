package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** bet365-style branded header. */
@Composable
fun SbTopBar(
    balance: String = "$0.00",
    onRewards: () -> Unit = {},
    onBalance: () -> Unit = {},
    onProfile: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Sb.BrandDeep, Sb.BrandDeepSoft)))
            .padding(horizontal = Sb.PadL, vertical = Sb.PadM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            val brand = androidx.compose.ui.text.buildAnnotatedString {
                append("AI")
                pushStyle(androidx.compose.ui.text.SpanStyle(color = Sb.AccentYellow))
                append("GAMING")
                pop()
            }
            Text(brand, fontSize = 22.sp, fontWeight = Sb.Type.Black)
        }
        Spacer(Modifier.width(Sb.PadS))
        PillButton("Rewards", outlined = true, onClick = onRewards)
        Spacer(Modifier.width(Sb.PadS))
        PillButton(balance, outlined = true, trailingPlus = true, onClick = onBalance)
        Spacer(Modifier.width(Sb.PadS))
        IconButton(onClick = onProfile, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = Sb.Text)
        }
    }
}

@Composable
private fun PillButton(
    text: String,
    outlined: Boolean = false,
    trailingPlus: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (outlined) Color.Transparent else Sb.Brand,
        border = if (outlined) BorderStroke(1.dp, Sb.BrandBright) else null,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Sb.PadM, vertical = Sb.PadXS)
        ) {
            Text(text, color = Sb.Text, fontSize = Sb.Type.Caption, fontWeight = Sb.Type.Semi)
            if (trailingPlus) {
                Spacer(Modifier.width(4.dp))
                Text("+", color = Sb.BrandBright, fontSize = Sb.Type.Body, fontWeight = Sb.Type.Bold)
            }
        }
    }
}

/** Detail header with back button, title, optional subtitle and search. */
@Composable
fun SbDetailTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    onSearch: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Sb.BrandDeep)
            .padding(horizontal = Sb.PadXS, vertical = Sb.PadS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Sb.Text)
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Sb.Text, fontSize = Sb.Type.Title, fontWeight = Sb.Type.Bold)
            if (subtitle != null) {
                Text(subtitle, color = Sb.TextSub, fontSize = Sb.Type.Caption)
            }
        }
        if (onSearch != null) {
            IconButton(onClick = onSearch) {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = Sb.Text)
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

/** Horizontal chip row. */
@Composable
fun SbChips(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Sb.PadL),
        horizontalArrangement = Arrangement.spacedBy(Sb.PadS)
    ) {
        items.forEach { item ->
            val active = item == selected
            Surface(
                shape = RoundedCornerShape(50),
                color = if (active) Sb.Surface2 else Color.Transparent,
                border = if (active) BorderStroke(1.dp, Sb.Border) else BorderStroke(1.dp, Sb.Border),
                modifier = Modifier.clickable { onSelect(item) }
            ) {
                Text(
                    item,
                    color = if (active) Sb.Text else Sb.TextSub,
                    fontSize = Sb.Type.Caption,
                    fontWeight = if (active) Sb.Type.Bold else Sb.Type.Medium,
                    modifier = Modifier.padding(horizontal = Sb.PadM, vertical = Sb.PadXS)
                )
            }
        }
    }
}

/** Probability chip, styled like an odds button but showing model probability. */
@Composable
fun SbProbabilityChip(
    label: String,
    probability: Float,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val strong = probability >= 0.65f
    val color = when {
        strong -> Sb.Brand
        probability >= 0.45f -> Sb.AccentYellow
        else -> Sb.Surface2
    }
    val textColor = if (strong || probability >= 0.45f) Sb.Bg else Sb.Text
    Surface(
        shape = RoundedCornerShape(Sb.RadiusS),
        color = color,
        border = if (highlighted) BorderStroke(2.dp, Sb.BrandBright) else null,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = Sb.PadS, vertical = Sb.PadS)
        ) {
            Text(label, color = textColor, fontSize = Sb.Type.Caption, fontWeight = Sb.Type.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                "${(probability * 100).toInt()}%",
                color = textColor,
                fontSize = Sb.Type.Subtitle,
                fontWeight = Sb.Type.Bold
            )
        }
    }
}

/** Small value-boost tag. */
@Composable
fun SbBoostTag(text: String) {
    Surface(shape = RoundedCornerShape(4.dp), color = Sb.Brand) {
        Text(
            text,
            color = Sb.Bg,
            fontSize = Sb.Type.Micro,
            fontWeight = Sb.Type.Black,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

/** Section header with optional action. */
@Composable
fun SbSectionHeader(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL, vertical = Sb.PadS),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Sb.Text, fontSize = Sb.Type.Title, fontWeight = Sb.Type.Bold)
        if (action != null && onAction != null) {
            Text(action, color = Sb.BrandBright, fontSize = Sb.Type.Caption, fontWeight = Sb.Type.Semi,
                modifier = Modifier.clickable(onClick = onAction))
        }
    }
}

/** Thin divider. */
@Composable
fun SbDivider(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(Sb.Border))
}

/** Bottom navigation matching the reference screenshots. */
@Composable
fun SbBottomNav(
    current: SbTab,
    onSelect: (SbTab) -> Unit,
    balance: String = "$0.00"
) {
    Surface(color = Sb.Surface, border = BorderStroke(1.dp, Sb.Border)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = Sb.PadS),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SbTab.entries.forEach { tab ->
                val active = tab == current
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelect(tab) }
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) Sb.BrandBright else Sb.TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tab.label,
                        color = if (active) Sb.BrandBright else Sb.TextSub,
                        fontSize = Sb.Type.Micro,
                        fontWeight = if (active) Sb.Type.Bold else Sb.Type.Medium
                    )
                    if (tab == SbTab.HOME) {
                        Text(balance, color = Sb.TextSub, fontSize = Sb.Type.Micro)
                    }
                }
            }
        }
    }
}

enum class SbTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    RACING("Racing", Icons.Default.QueryStats),
    ALL_SPORTS("All Sports", Icons.Default.SportsSoccer),
    IN_PLAY("In-Play", Icons.Default.QueryStats),
    MY_PICKS("My Picks", Icons.Default.Check),
    INSIGHTS("Insights", Icons.Default.Casino)
}

/** Selection slip shown at the bottom of detail screens. */
@Composable
fun SbSelectionSlip(
    selection: SbSelection,
    actionLabel: String = "Save Prediction",
    onClear: () -> Unit,
    onAction: () -> Unit
) {
    Surface(color = Color(0xFFF5F7F6)) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Sb.PadL, vertical = Sb.PadM),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Clear", tint = Sb.TextMuted)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(selection.runner, color = Sb.BrandDeep, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                    Text(selection.market, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                    Text(selection.event, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
                }
                Text(
                    "${(selection.probability * 100).toInt()}%",
                    color = Sb.Bg,
                    fontSize = Sb.Type.Heading,
                    fontWeight = Sb.Type.Black
                )
            }
            Row(modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Box(
                    modifier = Modifier.weight(1f).background(Sb.BrandDeep).clickable(onClick = onAction),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Set Allocation", color = Sb.BrandBright, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                }
                Box(
                    modifier = Modifier.weight(1f).background(Sb.Surface3).clickable(onClick = onAction),
                    contentAlignment = Alignment.Center
                ) {
                    Text(actionLabel, color = Sb.Text, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
                }
            }
        }
    }
}

/** Small stat cell used in profile grids. */
@Composable
fun SbStatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Sb.TextMuted, fontSize = Sb.Type.Caption)
        Spacer(Modifier.height(2.dp))
        Text(value, color = Sb.Text, fontSize = Sb.Type.Body, fontWeight = Sb.Type.Semi)
    }
}

/** Decorative promotion banner. */
@Composable
fun SbPromoBanner(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(Sb.RadiusM),
        color = Sb.BrandDeep,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(Sb.PadL),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("STAY IN THE ACTION", color = Sb.BrandBright, fontSize = Sb.Type.Micro, fontWeight = Sb.Type.Bold)
                Text("PLAYER GETS SUBBED?", color = Sb.Text, fontSize = Sb.Type.Heading, fontWeight = Sb.Type.Black)
                Text("YOUR PREDICTION UPDATES", color = Sb.AccentYellow, fontSize = Sb.Type.Subtitle, fontWeight = Sb.Type.Bold)
            }
            Text("📊", fontSize = 44.sp)
        }
    }
}
