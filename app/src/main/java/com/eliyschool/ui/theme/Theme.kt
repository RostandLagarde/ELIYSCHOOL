package com.eliyschool.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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

private val KamerDarkColorScheme = darkColorScheme(
    primary = LuminousCobalt,
    onPrimary = Color(0xFF0A1438),
    primaryContainer = DeepCobaltContainer,
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = GlowingEmerald,
    onSecondary = Color(0xFF04261C),
    secondaryContainer = DeepEmeraldContainer,
    onSecondaryContainer = Color(0xFFC7F9E7),
    tertiary = RadiantGold,
    onTertiary = Color(0xFF2B1E02),
    tertiaryContainer = DeepGoldContainer,
    onTertiaryContainer = Color(0xFFFFECC2),
    background = DarkCanvas,
    onBackground = MilkyText,
    surface = DarkCard,
    onSurface = MilkyText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = MoonSlate,
    outline = DarkOutline,
    outlineVariant = Color(0xFF262C4A),
    error = NeonCoral,
    onError = Color(0xFF3E0614),
    errorContainer = DeepCoralContainer,
    onErrorContainer = Color(0xFFFFD8DF)
)

private val KamerMilkyLightColorScheme = lightColorScheme(
    primary = ElectricCobalt,
    onPrimary = Color.White,
    primaryContainer = CobaltTint,
    onPrimaryContainer = Color(0xFF081650),
    secondary = CameroonEmerald,
    onSecondary = Color.White,
    secondaryContainer = EmeraldTint,
    onSecondaryContainer = Color(0xFF02261A),
    tertiary = SunnyAmber,
    onTertiary = Color.White,
    tertiaryContainer = AmberTint,
    onTertiaryContainer = Color(0xFF2E1800),
    background = MilkyCanvas,
    onBackground = InkMidnight,
    surface = MilkyCard,
    onSurface = InkMidnight,
    surfaceVariant = MilkyOat,
    onSurfaceVariant = InkSlate,
    outline = MilkyOutline,
    outlineVariant = Color(0xFFECE7DB),
    error = CoralCrimson,
    onError = Color.White,
    errorContainer = CoralTint,
    onErrorContainer = Color(0xFF450415)
)

val KamerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Immutable
data class KamerExtraColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val goldAccent: Color,
    val emeraldAccent: Color,
    val cobaltAccent: Color,
    val coralAccent: Color,
    val violetAccent: Color,
    val milkyHighlight: Color
)

val LocalKamerColors = staticCompositionLocalOf {
    KamerExtraColors(
        isDark = false,
        cardBorder = MilkyOutline,
        goldAccent = AmberGold,
        emeraldAccent = CameroonEmerald,
        cobaltAccent = ElectricCobalt,
        coralAccent = CoralCrimson,
        violetAccent = SubjectViolet,
        milkyHighlight = MilkyCard
    )
}

enum class ThemePreference { SYSTEM, MILKY_LIGHT, MIDNIGHT_DARK }

@Composable
fun EliySchoolTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.MILKY_LIGHT -> false
        ThemePreference.MIDNIGHT_DARK -> true
    }

    val colorScheme = if (useDark) KamerDarkColorScheme else KamerMilkyLightColorScheme
    val extraColors = if (useDark) {
        KamerExtraColors(
            isDark = true,
            cardBorder = DarkOutline,
            goldAccent = RadiantGold,
            emeraldAccent = GlowingEmerald,
            cobaltAccent = LuminousCobalt,
            coralAccent = NeonCoral,
            violetAccent = Color(0xFFA78BFA),
            milkyHighlight = MilkyText
        )
    } else {
        KamerExtraColors(
            isDark = false,
            cardBorder = MilkyOutline,
            goldAccent = AmberGold,
            emeraldAccent = CameroonEmerald,
            cobaltAccent = ElectricCobalt,
            coralAccent = CoralCrimson,
            violetAccent = SubjectViolet,
            milkyHighlight = MilkyCard
        )
    }

    CompositionLocalProvider(LocalKamerColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KamerTypography,
            shapes = KamerShapes,
            content = content
        )
    }
}
