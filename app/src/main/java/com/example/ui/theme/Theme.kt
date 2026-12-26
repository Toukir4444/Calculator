package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

private val CalcDarkColorScheme = darkColorScheme(
    primary = CalcBluePrimaryDark,
    onPrimary = CalcOnBluePrimaryDark,
    primaryContainer = CalcBlueContainerDark,
    onPrimaryContainer = CalcOnBlueContainerDark,
    secondary = CalcSecondaryDark,
    onSecondary = CalcOnSecondaryDark,
    secondaryContainer = CalcSecondaryContainerDark,
    onSecondaryContainer = CalcOnSecondaryContainerDark,
    tertiary = CalcTertiaryDark,
    onTertiary = CalcOnTertiaryDark,
    tertiaryContainer = CalcTertiaryContainerDark,
    onTertiaryContainer = CalcOnTertiaryContainerDark,
    background = CalcBackgroundDark,
    onBackground = CalcOnSurfaceDark,
    surface = CalcBackgroundDark,
    onSurface = CalcOnSurfaceDark,
    surfaceVariant = CalcDisplayBgDark,
    onSurfaceVariant = CalcOnSurfaceVariantDark,
    surfaceContainerLowest = CalcBackgroundDark,
    surfaceContainerLow = CalcDigitSurfaceDark,
    surfaceContainer = CalcDisplayBgDark,
    surfaceContainerHigh = Color(0xFF282E37),
    surfaceContainerHighest = Color(0xFF323943),
    outlineVariant = CalcOutlineVariantDark,
    error = CalcErrorDark,
    errorContainer = CalcErrorContainerDark,
    onErrorContainer = CalcOnErrorContainerDark,
)

private val CalcLightColorScheme = lightColorScheme(
    primary = CalcBluePrimaryLight,
    onPrimary = CalcOnBluePrimaryLight,
    primaryContainer = CalcBlueContainerLight,
    onPrimaryContainer = CalcOnBlueContainerLight,
    secondary = CalcSecondaryLight,
    onSecondary = CalcOnSecondaryLight,
    secondaryContainer = CalcSecondaryContainerLight,
    onSecondaryContainer = CalcOnSecondaryContainerLight,
    tertiary = CalcTertiaryLight,
    onTertiary = CalcOnTertiaryLight,
    tertiaryContainer = CalcTertiaryContainerLight,
    onTertiaryContainer = CalcOnTertiaryContainerLight,
    background = CalcBackgroundLight,
    onBackground = CalcOnSurfaceLight,
    surface = CalcBackgroundLight,
    onSurface = CalcOnSurfaceLight,
    surfaceVariant = CalcDisplayBgLight,
    onSurfaceVariant = CalcOnSurfaceVariantLight,
    surfaceContainerLowest = CalcBackgroundLight,
    surfaceContainerLow = CalcDigitSurfaceLight,
    surfaceContainer = CalcDisplayBgLight,
    surfaceContainerHigh = Color(0xFFE7ECF5),
    surfaceContainerHighest = Color(0xFFDFE5EF),
    outlineVariant = CalcOutlineVariantLight,
    error = CalcErrorLight,
    errorContainer = CalcErrorContainerLight,
    onErrorContainer = CalcOnErrorContainerLight,
)

private val CalcShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Immutable
data class CalculatorSurfaceTokens(
    val displayBackground: Color,
    val keypadBackground: Color,
    val digitContainer: Color,
    val digitContent: Color,
    val operatorContainer: Color,
    val operatorContent: Color,
    val clearContainer: Color,
    val clearContent: Color,
    val equalsContainer: Color,
    val equalsContent: Color,
    val scientificContainer: Color,
    val scientificContent: Color,
    val dragHandle: Color,
)

val LocalCalculatorTokens = staticCompositionLocalOf {
    CalculatorSurfaceTokens(
        displayBackground = CalcDisplayBgLight,
        keypadBackground = CalcBackgroundLight,
        digitContainer = CalcDigitSurfaceLight,
        digitContent = CalcOnSurfaceLight,
        operatorContainer = CalcSecondaryContainerLight,
        operatorContent = CalcOnSecondaryContainerLight,
        clearContainer = CalcTertiaryContainerLight,
        clearContent = CalcOnTertiaryContainerLight,
        equalsContainer = CalcBlueContainerLight,
        equalsContent = CalcOnBlueContainerLight,
        scientificContainer = Color.Transparent,
        scientificContent = CalcOnSurfaceVariantLight,
        dragHandle = CalcOutlineVariantLight,
    )
}

private fun tokensFromScheme(scheme: ColorScheme, isDark: Boolean): CalculatorSurfaceTokens {
    return CalculatorSurfaceTokens(
        displayBackground = scheme.surfaceContainerHigh,
        keypadBackground = if (isDark) scheme.background else scheme.surface,
        digitContainer = scheme.surfaceContainerLow,
        digitContent = scheme.onSurface,
        operatorContainer = scheme.secondaryContainer,
        operatorContent = scheme.onSecondaryContainer,
        clearContainer = scheme.tertiaryContainer,
        clearContent = scheme.onTertiaryContainer,
        equalsContainer = scheme.primaryContainer,
        equalsContent = scheme.onPrimaryContainer,
        scientificContainer = Color.Transparent,
        scientificContent = scheme.onSurfaceVariant,
        dragHandle = scheme.onSurfaceVariant.copy(alpha = 0.45f),
    )
}

@Composable
fun CalculatorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> CalcDarkColorScheme
        else -> CalcLightColorScheme
    }

    val tokens = tokensFromScheme(colorScheme, useDark)

    CompositionLocalProvider(LocalCalculatorTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = CalcShapes,
            content = content,
        )
    }
}
