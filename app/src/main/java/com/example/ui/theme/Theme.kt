package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = WarmSandGold,
    onPrimary = DeepObsidianNavy,
    primaryContainer = SteelBlueSlate,
    onPrimaryContainer = SoftChampagneSand,
    secondary = MistySageGrey,
    onSecondary = DeepObsidianNavy,
    secondaryContainer = ElevatedSlateCard,
    onSecondaryContainer = CrispOffWhite,
    tertiary = SoftChampagneSand,
    onTertiary = MidnightNavy,
    background = DeepObsidianNavy,
    onBackground = CrispOffWhite,
    surface = MidnightNavy,
    onSurface = CrispOffWhite,
    surfaceVariant = ElevatedSlateCard,
    onSurfaceVariant = MistySageGrey,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = ElevatedSlateCard,
    surfaceContainerHigh = SteelBlueSlate,
    outline = Color(0xFF7B8CA3),
    outlineVariant = Color(0xFF3E485E),
    error = ExpenseCoralDark,
    onError = DeepObsidianNavy
)

private val LightColorScheme = lightColorScheme(
    primary = RichWarmBronze,
    onPrimary = PureWhiteSurface,
    primaryContainer = WarmSandTintContainer,
    onPrimaryContainer = MidnightNavy,
    secondary = SteelBlueSlate,
    onSecondary = PureWhiteSurface,
    secondaryContainer = SoftSageSurfaceVariant,
    onSecondaryContainer = DeepInkSlate,
    tertiary = MistySageGrey,
    onTertiary = MidnightNavy,
    background = MistAlabasterBg,
    onBackground = DeepInkSlate,
    surface = PureWhiteSurface,
    onSurface = DeepInkSlate,
    surfaceVariant = SoftSageSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLow = PureWhiteSurface,
    surfaceContainer = PureWhiteSurface,
    surfaceContainerHigh = SoftSageSurfaceVariant,
    outline = Color(0xFF8394A0),
    outlineVariant = LightBorderSubtle,
    error = ExpenseCoralLight,
    onError = PureWhiteSurface
)

@Immutable
data class BamperSemanticColors(
    val income: Color,
    val financeRt: Color,
    val expense: Color,
    val warning: Color,
    val sandAccent: Color,
    val dockContainer: Color,
    val dockBorder: Color,
    val dockActivePill: Color,
    val dockActiveContent: Color,
    val dockInactiveContent: Color,
    val dockCenterStart: Color,
    val dockCenterEnd: Color,
    val dockCenterIconTint: Color,
    val cardShadowElevation: Dp,
    val isDark: Boolean
)

val LocalBamperColors = staticCompositionLocalOf {
    BamperSemanticColors(
        income = IncomeEmeraldDark,
        financeRt = FinanceRtSkyDark,
        expense = ExpenseCoralDark,
        warning = WarningAmberDark,
        sandAccent = WarmSandGold,
        dockContainer = MidnightNavy,
        dockBorder = SteelBlueSlate,
        dockActivePill = WarmSandGold.copy(alpha = 0.22f),
        dockActiveContent = WarmSandGold,
        dockInactiveContent = MistySageGrey,
        dockCenterStart = SoftChampagneSand,
        dockCenterEnd = WarmSandGold,
        dockCenterIconTint = DeepObsidianNavy,
        cardShadowElevation = 0.dp,
        isDark = true
    )
}

private val BamperShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun Bamper08Theme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val semantic = if (isDark) {
        BamperSemanticColors(
            income = IncomeEmeraldDark,
            financeRt = FinanceRtSkyDark,
            expense = ExpenseCoralDark,
            warning = WarningAmberDark,
            sandAccent = WarmSandGold,
            dockContainer = Color(0xFF1F2433),
            dockBorder = SteelBlueSlate,
            dockActivePill = WarmSandGold.copy(alpha = 0.22f),
            dockActiveContent = WarmSandGold,
            dockInactiveContent = MistySageGrey,
            dockCenterStart = SoftChampagneSand,
            dockCenterEnd = WarmSandGold,
            dockCenterIconTint = DeepObsidianNavy,
            cardShadowElevation = 0.dp,
            isDark = true
        )
    } else {
        BamperSemanticColors(
            income = IncomeEmeraldLight,
            financeRt = FinanceRtSkyLight,
            expense = ExpenseCoralLight,
            warning = WarningAmberLight,
            sandAccent = RichWarmBronze,
            dockContainer = PureWhiteSurface,
            dockBorder = LightDockBorder,
            dockActivePill = WarmSandTintContainer,
            dockActiveContent = RichWarmBronze,
            dockInactiveContent = MutedSlateText,
            dockCenterStart = LightWarmBronzeStart,
            dockCenterEnd = RichWarmBronze,
            dockCenterIconTint = PureWhiteSurface,
            cardShadowElevation = 2.dp,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalBamperColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BamperTypography,
            shapes = BamperShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
