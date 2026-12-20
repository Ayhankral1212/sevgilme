package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class DengeExtendedColors(
    val income: Color,
    val incomeBg: Color,
    val expense: Color,
    val expenseBg: Color,
    val urgent: Color,
    val urgentBg: Color,
    val important: Color,
    val importantBg: Color,
    val deferrable: Color,
    val deferrableBg: Color,
    val info: Color,
    val infoBg: Color,
    val warning: Color,
    val warningBg: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = DengeExtendedColors(
    income = IncomeGreenLight,
    incomeBg = IncomeGreenBgLight,
    expense = ExpenseRedLight,
    expenseBg = ExpenseRedBgLight,
    urgent = UrgentRedLight,
    urgentBg = UrgentRedBgLight,
    important = ImportantOrangeLight,
    importantBg = ImportantOrangeBgLight,
    deferrable = DeferrableGreenLight,
    deferrableBg = DeferrableGreenBgLight,
    info = InfoBlueLight,
    infoBg = InfoBlueBgLight,
    warning = WarningAmberLight,
    warningBg = WarningAmberBgLight,
    heroStart = Navy900,
    heroEnd = Navy700,
    isDark = false,
)

private val DarkExtendedColors = DengeExtendedColors(
    income = IncomeGreenDark,
    incomeBg = IncomeGreenBgDark,
    expense = ExpenseRedDark,
    expenseBg = ExpenseRedBgDark,
    urgent = UrgentRedDark,
    urgentBg = UrgentRedBgDark,
    important = ImportantOrangeDark,
    importantBg = ImportantOrangeBgDark,
    deferrable = DeferrableGreenDark,
    deferrableBg = DeferrableGreenBgDark,
    info = InfoBlueDark,
    infoBg = InfoBlueBgDark,
    warning = WarningAmberDark,
    warningBg = WarningAmberBgDark,
    heroStart = Color(0xFF0E1B33),
    heroEnd = Color(0xFF1A3259),
    isDark = true,
)

val LocalDengeColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = InfoBlueLight,
    onSecondary = Color.White,
    secondaryContainer = InfoBlueBgLight,
    onSecondaryContainer = InfoBlueLight,
    tertiary = IncomeGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = IncomeGreenBgLight,
    onTertiaryContainer = IncomeGreenLight,
    error = ExpenseRedLight,
    onError = Color.White,
    errorContainer = ExpenseRedBgLight,
    onErrorContainer = ExpenseRedLight,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE5EAF0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = SurfaceLight,
    surfaceContainerHigh = Color(0xFFEEF2F7),
    surfaceContainerHighest = SurfaceVariantLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FB4EE),
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Navy100,
    secondary = InfoBlueDark,
    onSecondary = Navy950,
    secondaryContainer = InfoBlueBgDark,
    onSecondaryContainer = InfoBlueDark,
    tertiary = IncomeGreenDark,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = IncomeGreenBgDark,
    onTertiaryContainer = IncomeGreenDark,
    error = ExpenseRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ExpenseRedBgDark,
    onErrorContainer = ExpenseRedDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1F2D45),
    surfaceContainerLowest = Color(0xFF070C16),
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevatedDark,
    surfaceContainerHigh = SurfaceVariantDark,
    surfaceContainerHighest = Color(0xFF243554),
)

val DengeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object DengeTheme {
    val colors: DengeExtendedColors
        @Composable get() = LocalDengeColors.current
}

@Composable
fun DengeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalDengeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DengeTypography,
            shapes = DengeShapes,
            content = content,
        )
    }
}
