package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ChetiAccentTheme

@Immutable
data class ChetiExtendedColors(
    val sidebarBg: Color,
    val codeBg: Color,
    val codeHeaderBg: Color,
    val codeText: Color,
    val subtleBorder: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val userBubbleText: Color,
    val mutedText: Color,
    val success: Color,
    val successContainer: Color,
    val errorContainer: Color,
    val isDark: Boolean,
    val messageFontSizeSp: Float
) {
    val accentGradient: Brush get() = Brush.linearGradient(listOf(accentStart, accentEnd))
    val accentHorizontalGradient: Brush get() = Brush.horizontalGradient(listOf(accentStart, accentEnd))
    val softGlowGradient: Brush
        get() = Brush.radialGradient(
            listOf(
                accentStart.copy(alpha = 0.24f),
                accentEnd.copy(alpha = 0.06f),
                Color.Transparent
            )
        )
}

val LocalChetiColors = staticCompositionLocalOf {
    ChetiExtendedColors(
        sidebarBg = DarkSidebar,
        codeBg = DarkCodeBg,
        codeHeaderBg = DarkCodeHeader,
        codeText = DarkTextPrimary,
        subtleBorder = DarkOutlineSubtle,
        accentStart = AccentStart,
        accentEnd = AccentEnd,
        userBubbleStart = AccentStart,
        userBubbleEnd = AccentEnd,
        userBubbleText = Color.White,
        mutedText = DarkTextMuted,
        success = StatusSuccess,
        successContainer = StatusSuccessContainerDark,
        errorContainer = StatusErrorContainerDark,
        isDark = true,
        messageFontSizeSp = 15f
    )
}

@Composable
fun ChetiAiTheme(
    darkTheme: Boolean = true,
    accentTheme: ChetiAccentTheme = ChetiAccentTheme.PURPLE,
    messageFontSizeSp: Float = 15f,
    content: @Composable () -> Unit
) {
    val accentStart = Color(accentTheme.startHex)
    val accentEnd = Color(accentTheme.endHex)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentStart,
            onPrimary = Color(0xFF140B33),
            primaryContainer = accentEnd.copy(alpha = 0.34f),
            onPrimaryContainer = Color(0xFFF3EEFF),
            secondary = accentEnd,
            onSecondary = Color.White,
            secondaryContainer = DarkSurfaceHighest,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = AccentCyanGlow,
            onTertiary = Color(0xFF002430),
            background = DarkBg,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceElevated,
            onSurfaceVariant = DarkTextSecondary,
            surfaceContainerLowest = DarkBg,
            surfaceContainerLow = DarkSidebar,
            surfaceContainer = DarkSurface,
            surfaceContainerHigh = DarkSurfaceElevated,
            surfaceContainerHighest = DarkSurfaceHighest,
            outline = DarkOutline,
            outlineVariant = DarkOutlineSubtle,
            error = StatusError,
            onError = Color(0xFF3B0615),
            errorContainer = StatusErrorContainerDark,
            onErrorContainer = Color(0xFFFFD8E0)
        )
    } else {
        lightColorScheme(
            primary = accentEnd,
            onPrimary = Color.White,
            primaryContainer = accentStart.copy(alpha = 0.2f),
            onPrimaryContainer = Color(0xFF1E1348),
            secondary = accentStart,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceElevated,
            onSecondaryContainer = LightTextPrimary,
            tertiary = Color(0xFF0A84A8),
            onTertiary = Color.White,
            background = LightBg,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceElevated,
            onSurfaceVariant = LightTextSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = LightSidebar,
            surfaceContainer = LightSurface,
            surfaceContainerHigh = LightSurfaceElevated,
            surfaceContainerHighest = LightSurfaceHighest,
            outline = LightOutline,
            outlineVariant = LightOutlineSubtle,
            error = Color(0xFFD63259),
            onError = Color.White,
            errorContainer = StatusErrorContainerLight,
            onErrorContainer = Color(0xFF5D0A22)
        )
    }

    val extendedColors = if (darkTheme) {
        ChetiExtendedColors(
            sidebarBg = DarkSidebar,
            codeBg = DarkCodeBg,
            codeHeaderBg = DarkCodeHeader,
            codeText = Color(0xFFEDE8FF),
            subtleBorder = DarkOutlineSubtle,
            accentStart = accentStart,
            accentEnd = accentEnd,
            userBubbleStart = accentStart.copy(alpha = 0.92f),
            userBubbleEnd = accentEnd,
            userBubbleText = Color.White,
            mutedText = DarkTextMuted,
            success = StatusSuccess,
            successContainer = StatusSuccessContainerDark,
            errorContainer = StatusErrorContainerDark,
            isDark = true,
            messageFontSizeSp = messageFontSizeSp.coerceIn(13f, 19f)
        )
    } else {
        ChetiExtendedColors(
            sidebarBg = LightSidebar,
            codeBg = LightCodeBg,
            codeHeaderBg = LightCodeHeader,
            codeText = Color(0xFFEDE8FF),
            subtleBorder = LightOutlineSubtle,
            accentStart = accentStart,
            accentEnd = accentEnd,
            userBubbleStart = accentStart,
            userBubbleEnd = accentEnd,
            userBubbleText = Color.White,
            mutedText = LightTextMuted,
            success = Color(0xFF0E9F6E),
            successContainer = StatusSuccessContainerLight,
            errorContainer = StatusErrorContainerLight,
            isDark = false,
            messageFontSizeSp = messageFontSizeSp.coerceIn(13f, 19f)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    CompositionLocalProvider(LocalChetiColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChetiTypography,
            shapes = shapes,
            content = content
        )
    }
}

object ChetiTheme {
    val extended: ChetiExtendedColors
        @Composable get() = LocalChetiColors.current
}
