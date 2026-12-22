package com.meatproxy.sensorkit.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.meatproxy.sensorkit.domain.model.AppThemeMode

data class TelemetryColors(
    val axisX: Color,
    val axisY: Color,
    val axisZ: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val accent: Color,
    val cardBorder: Color
)

private val LightTelemetryColors = TelemetryColors(
    axisX = Color(0xFF0284C7),
    axisY = Color(0xFF059669),
    axisZ = Color(0xFFD97706),
    positive = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    accent = Color(0xFF0284C7),
    cardBorder = Color(0xFFE2E8F0)
)

private val DarkTelemetryColors = TelemetryColors(
    axisX = Color(0xFF38BDF8),
    axisY = Color(0xFF34D399),
    axisZ = Color(0xFFFBBF24),
    positive = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    accent = Color(0xFF22D3EE),
    cardBorder = Color(0xFF283140)
)

private val AmoledTelemetryColors = TelemetryColors(
    axisX = Color(0xFF38BDF8),
    axisY = Color(0xFF34D399),
    axisZ = Color(0xFFFBBF24),
    positive = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    accent = Color(0xFF22D3EE),
    cardBorder = Color(0xFF22262E)
)

val LocalTelemetryColors = staticCompositionLocalOf { DarkTelemetryColors }
val LocalThemeMode = staticCompositionLocalOf { AppThemeMode.BLACK }

private val WhiteColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF075985),
    secondary = Color(0xFF059669),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val BlackColorScheme = darkColorScheme(
    primary = Color(0xFF22D3EE),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    background = Color(0xFF111418),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111418),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2530),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLow = Color(0xFF171C24),
    surfaceContainer = Color(0xFF1C232D),
    surfaceContainerHigh = Color(0xFF252E3B),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF283140),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val AmoledColorScheme = darkColorScheme(
    primary = Color(0xFF22D3EE),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF0A2E38),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFF22C55E),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF062C17),
    onSecondaryContainer = Color(0xFFDCFCE7),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF0E0E10),
    onSurfaceVariant = Color(0xFF9CA3AF),
    surfaceContainerLow = Color(0xFF070709),
    surfaceContainer = Color(0xFF0B0B0D),
    surfaceContainerHigh = Color(0xFF141418),
    outline = Color(0xFF2A2E37),
    outlineVariant = Color(0xFF1E222A),
    error = Color(0xFFEF4444),
    onError = Color(0xFF000000)
)

private val SensorKitTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun SensorKitTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.WHITE -> WhiteColorScheme
        AppThemeMode.BLACK -> BlackColorScheme
        AppThemeMode.AMOLED -> AmoledColorScheme
    }
    val telemetryColors = when (themeMode) {
        AppThemeMode.WHITE -> LightTelemetryColors
        AppThemeMode.BLACK -> DarkTelemetryColors
        AppThemeMode.AMOLED -> AmoledTelemetryColors
    }
    val isLight = themeMode == AppThemeMode.WHITE

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
        }
    }

    CompositionLocalProvider(
        LocalTelemetryColors provides telemetryColors,
        LocalThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SensorKitTypography,
            content = content
        )
    }
}
