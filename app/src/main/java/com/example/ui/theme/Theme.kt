package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class QuizSemanticColors(
    val correct: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val wrong: Color,
    val wrongContainer: Color,
    val onWrongContainer: Color,
    val streak: Color,
    val streakContainer: Color,
    val onStreakContainer: Color,
    val cardBorder: Color,
    val cardBorderStrong: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
)

private val DarkSemanticColors = QuizSemanticColors(
    correct = EmeraldCorrectDark,
    correctContainer = EmeraldCorrectContainerDark,
    onCorrectContainer = EmeraldOnContainerDark,
    wrong = CoralWrongDark,
    wrongContainer = CoralWrongContainerDark,
    onWrongContainer = CoralOnContainerDark,
    streak = AmberStreakDark,
    streakContainer = AmberStreakContainerDark,
    onStreakContainer = AmberOnContainerDark,
    cardBorder = ObsidianBorder,
    cardBorderStrong = ObsidianBorderStrong,
    heroGradientStart = Color(0xFF111C33),
    heroGradientEnd = Color(0xFF0D1426),
)

private val LightSemanticColors = QuizSemanticColors(
    correct = EmeraldCorrectLight,
    correctContainer = EmeraldCorrectContainerLight,
    onCorrectContainer = EmeraldOnContainerLight,
    wrong = CoralWrongLight,
    wrongContainer = CoralWrongContainerLight,
    onWrongContainer = CoralOnContainerLight,
    streak = AmberStreakLight,
    streakContainer = AmberStreakContainerLight,
    onStreakContainer = AmberOnContainerLight,
    cardBorder = DaylightBorder,
    cardBorderStrong = Color(0xFFCBD5E1),
    heroGradientStart = Color(0xFFEFF6FF),
    heroGradientEnd = Color(0xFFFFFFFF),
)

val LocalQuizSemanticColors = staticCompositionLocalOf { DarkSemanticColors }

private val QuizPulseDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = CyanPulseOnPrimary,
    primaryContainer = CyanPulseDim,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = IndigoAccent,
    onSecondary = Color(0xFF0F1035),
    secondaryContainer = IndigoAccentContainer,
    onSecondaryContainer = IndigoOnContainer,
    tertiary = AmberStreakDark,
    onTertiary = Color(0xFF281800),
    tertiaryContainer = AmberStreakContainerDark,
    onTertiaryContainer = AmberOnContainerDark,
    background = ObsidianCanvas,
    onBackground = SlateInkPrimary,
    surface = ObsidianSurface,
    onSurface = SlateInkPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SlateInkSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF293852),
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderStrong,
    error = CoralWrongDark,
    onError = Color(0xFFFFFFFF),
    errorContainer = CoralWrongContainerDark,
    onErrorContainer = CoralOnContainerDark,
)

private val QuizPulseLightColorScheme = lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = CobaltOnContainerLight,
    secondary = VioletSecondaryLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = VioletContainerLight,
    onSecondaryContainer = VioletOnContainerLight,
    tertiary = AmberStreakLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = AmberStreakContainerLight,
    onTertiaryContainer = AmberOnContainerLight,
    background = DaylightCanvas,
    onBackground = InkPrimaryLight,
    surface = DaylightSurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = DaylightSurfaceHigh,
    onSurfaceVariant = InkSecondaryLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = DaylightCanvas,
    surfaceContainer = DaylightSurfaceHigh,
    surfaceContainerHigh = DaylightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD8E1EE),
    outline = DaylightBorder,
    outlineVariant = Color(0xFFCBD5E1),
    error = CoralWrongLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = CoralWrongContainerLight,
    onErrorContainer = CoralOnContainerLight,
)

val QuizPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object QuizPulseTheme {
    val semantic: QuizSemanticColors
        @Composable
        get() = LocalQuizSemanticColors.current
}

@Composable
fun QuizPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) QuizPulseDarkColorScheme else QuizPulseLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalQuizSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuizPulseTypography,
            shapes = QuizPulseShapes,
            content = content,
        )
    }
}
