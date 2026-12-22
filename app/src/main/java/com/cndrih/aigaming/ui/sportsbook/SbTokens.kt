package com.cndrih.aigaming.ui.sportsbook

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens for the sportsbook-style prediction UI. */
object Sb {
    val Brand = Color(0xFF00A678)
    val BrandBright = Color(0xFF00E19A)
    val BrandDeep = Color(0xFF003B2B)
    val BrandDeepSoft = Color(0xFF0A3D2E)
    val AccentYellow = Color(0xFFF2C94C)
    val AccentBlue = Color(0xFF56B9FF)

    val Bg = Color(0xFF0E100F)
    val Surface = Color(0xFF1B1F1D)
    val Surface2 = Color(0xFF242927)
    val Surface3 = Color(0xFF303634)
    val Border = Color(0xFF3A413E)

    val Text = Color(0xFFFFFFFF)
    val TextSub = Color(0xFFB9C1BD)
    val TextMuted = Color(0xFF7D8783)

    val Win = Color(0xFF00C08B)
    val Lose = Color(0xFFFF5B6B)
    val Void = Color(0xFF9AA3A0)

    val RadiusS = 6.dp
    val RadiusM = 10.dp
    val RadiusL = 14.dp

    val PadXS = 4.dp
    val PadS = 8.dp
    val PadM = 12.dp
    val PadL = 16.dp
    val PadXL = 24.dp

    object Type {
        val Micro = 10.sp
        val Caption = 12.sp
        val Body = 14.sp
        val Subtitle = 16.sp
        val Title = 18.sp
        val Heading = 22.sp
        val Display = 28.sp

        val Regular = FontWeight.Normal
        val Medium = FontWeight.Medium
        val Semi = FontWeight.SemiBold
        val Bold = FontWeight.Bold
        val Black = FontWeight.ExtraBold
    }
}
