package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Dark SCADA Control Room Palette
val ObsidianBg = Color(0xFF0A111D)
val ObsidianSurface = Color(0xFF111C2E)
val ObsidianSurfaceHigh = Color(0xFF192740)
val ObsidianBorder = Color(0xFF263858)
val SlateInkLight = Color(0xFFF1F5F9)
val SlateMutedLight = Color(0xFF94A3B8)

// Light Industrial Daylight Palette
val PorcelainBg = Color(0xFFF2F6FA)
val PorcelainSurface = Color(0xFFFFFFFF)
val PorcelainSurfaceHigh = Color(0xFFE8EFF7)
val PorcelainBorder = Color(0xFFCBD5E1)
val NavyInkDark = Color(0xFF0F172A)
val SlateMutedDark = Color(0xFF475569)

// High-Contrast Semantic Power Status Tokens
val PowerOnEmerald = Color(0xFF10B981)
val PowerOnBright = Color(0xFF22C55E)
val PowerOnDarkContainer = Color(0xFF062E22)
val PowerOnLightContainer = Color(0xFFD1FAE5)
val PowerOnDarkText = Color(0xFF34D399)
val PowerOnLightText = Color(0xFF047857)

val PowerOffCrimson = Color(0xFFEF4444)
val PowerOffBright = Color(0xFFDC2626)
val PowerOffDarkContainer = Color(0xFF3A1219)
val PowerOffLightContainer = Color(0xFFFEE2E2)
val PowerOffDarkText = Color(0xFFF87171)
val PowerOffLightText = Color(0xFFB91C1C)

// Role Badges & Accents
val AdminViolet = Color(0xFF8B5CF6)
val AdminVioletDarkBg = Color(0xFF251A47)
val AdminVioletLightBg = Color(0xFFEDE9FE)
val AdminVioletDarkText = Color(0xFFC4B5FD)
val AdminVioletLightText = Color(0xFF6D28D9)

val OperatorAmber = Color(0xFFF59E0B)
val OperatorAmberDarkBg = Color(0xFF362408)
val OperatorAmberLightBg = Color(0xFFFEF3C7)
val OperatorAmberLightText = Color(0xFFB45309)

val ViewerCyan = Color(0xFF0EA5E9)
val ViewerCyanDarkBg = Color(0xFF0A273B)
val ViewerCyanLightBg = Color(0xFFE0F2FE)
val ViewerCyanLightText = Color(0xFF0369A1)

@Immutable
data class GridPulseColors(
    val powerOnAccent: Color,
    val powerOnContainer: Color,
    val powerOnText: Color,
    val powerOffAccent: Color,
    val powerOffContainer: Color,
    val powerOffText: Color,
    val adminAccent: Color,
    val adminContainer: Color,
    val adminText: Color,
    val operatorAccent: Color,
    val operatorContainer: Color,
    val operatorText: Color,
    val viewerAccent: Color,
    val viewerContainer: Color,
    val viewerText: Color,
    val cardBorder: Color,
    val elevatedSurface: Color,
    val mutedText: Color,
    val isDark: Boolean
)

val DarkGridPulseColors = GridPulseColors(
    powerOnAccent = PowerOnBright,
    powerOnContainer = PowerOnDarkContainer,
    powerOnText = PowerOnDarkText,
    powerOffAccent = PowerOffCrimson,
    powerOffContainer = PowerOffDarkContainer,
    powerOffText = PowerOffDarkText,
    adminAccent = AdminViolet,
    adminContainer = AdminVioletDarkBg,
    adminText = AdminVioletDarkText,
    operatorAccent = OperatorAmber,
    operatorContainer = OperatorAmberDarkBg,
    operatorText = Color(0xFFFBBF24),
    viewerAccent = Color(0xFF38BDF8),
    viewerContainer = ViewerCyanDarkBg,
    viewerText = Color(0xFF7DD3FC),
    cardBorder = ObsidianBorder,
    elevatedSurface = ObsidianSurfaceHigh,
    mutedText = SlateMutedLight,
    isDark = true
)

val LightGridPulseColors = GridPulseColors(
    powerOnAccent = Color(0xFF059669),
    powerOnContainer = PowerOnLightContainer,
    powerOnText = PowerOnLightText,
    powerOffAccent = PowerOffBright,
    powerOffContainer = PowerOffLightContainer,
    powerOffText = PowerOffLightText,
    adminAccent = Color(0xFF7C3AED),
    adminContainer = AdminVioletLightBg,
    adminText = AdminVioletLightText,
    operatorAccent = Color(0xFFD97706),
    operatorContainer = OperatorAmberLightBg,
    operatorText = OperatorAmberLightText,
    viewerAccent = ViewerCyan,
    viewerContainer = ViewerCyanLightBg,
    viewerText = ViewerCyanLightText,
    cardBorder = PorcelainBorder,
    elevatedSurface = PorcelainSurfaceHigh,
    mutedText = SlateMutedDark,
    isDark = false
)

val LocalGridPulseColors = staticCompositionLocalOf { DarkGridPulseColors }
