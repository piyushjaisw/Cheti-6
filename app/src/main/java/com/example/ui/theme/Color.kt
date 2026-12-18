package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// CHETI AI Signature Dark Purple / Neon Palette
val DarkBg = Color(0xFF0B0A12)
val DarkSurface = Color(0xFF131120)
val DarkSurfaceElevated = Color(0xFF1A172B)
val DarkSurfaceHighest = Color(0xFF231F3A)
val DarkSidebar = Color(0xFF0F0D1A)
val DarkCodeBg = Color(0xFF0E0C18)
val DarkCodeHeader = Color(0xFF1A162C)
val DarkOutline = Color(0xFF2E284B)
val DarkOutlineSubtle = Color(0xFF221D38)
val DarkTextPrimary = Color(0xFFF3F0FF)
val DarkTextSecondary = Color(0xFFB3A9D9)
val DarkTextMuted = Color(0xFF7D74A3)

// CHETI AI Accent Gradient
val AccentStart = Color(0xFF9B7BFF)
val AccentMid = Color(0xFF8162F5)
val AccentEnd = Color(0xFF6D4CE6)
val AccentCyanGlow = Color(0xFF56D8FF)

// CHETI AI Clean Light Palette
val LightBg = Color(0xFFF7F5FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFF0ECFF)
val LightSurfaceHighest = Color(0xFFE6DFFF)
val LightSidebar = Color(0xFFF2EFFC)
val LightCodeBg = Color(0xFF181428)
val LightCodeHeader = Color(0xFF25203E)
val LightOutline = Color(0xFFD8CFF5)
val LightOutlineSubtle = Color(0xFFE5DFFA)
val LightTextPrimary = Color(0xFF1A1530)
val LightTextSecondary = Color(0xFF544B78)
val LightTextMuted = Color(0xFF7B729E)

// Semantic Status Colors
val StatusSuccess = Color(0xFF34D399)
val StatusSuccessContainerDark = Color(0xFF102E24)
val StatusSuccessContainerLight = Color(0xFFD8F7EA)
val StatusWarning = Color(0xFFFBBF24)
val StatusError = Color(0xFFFF6B8A)
val StatusErrorContainerDark = Color(0xFF351320)
val StatusErrorContainerLight = Color(0xFFFFE5EC)

val ChetiAccentGradient = Brush.linearGradient(
    colors = listOf(AccentStart, AccentEnd)
)

val ChetiSoftGlowGradient = Brush.radialGradient(
    colors = listOf(
        AccentStart.copy(alpha = 0.24f),
        AccentEnd.copy(alpha = 0.06f),
        Color.Transparent
    )
)
