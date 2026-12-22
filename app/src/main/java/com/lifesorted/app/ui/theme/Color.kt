package com.lifesorted.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light palette — warm off-white neutrals with calm sage-teal accents
val LightBackground = Color(0xFFF7F8F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0F2EE)
val LightOutline = Color(0xFFE2E6E0)
val LightOutlineVariant = Color(0xFFECEFE9)

val LightPrimary = Color(0xFF2F6F62)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDFEEEA)
val LightOnPrimaryContainer = Color(0xFF143831)

val LightSecondary = Color(0xFF556660)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE6ECE9)
val LightOnSecondaryContainer = Color(0xFF1F2B27)

val LightOnBackground = Color(0xFF1D2421)
val LightOnSurface = Color(0xFF1D2421)
val LightOnSurfaceVariant = Color(0xFF5E6B65)

// Dark palette — deep calm charcoal with soft sage accents
val DarkBackground = Color(0xFF111513)
val DarkSurface = Color(0xFF1A201D)
val DarkSurfaceVariant = Color(0xFF242C28)
val DarkOutline = Color(0xFF2F3A34)
val DarkOutlineVariant = Color(0xFF242C28)

val DarkPrimary = Color(0xFF78C2B1)
val DarkOnPrimary = Color(0xFF0A2E27)
val DarkPrimaryContainer = Color(0xFF203A34)
val DarkOnPrimaryContainer = Color(0xFFCAEBE3)

val DarkSecondary = Color(0xFF9EB1A9)
val DarkOnSecondary = Color(0xFF1A2622)
val DarkSecondaryContainer = Color(0xFF28332E)
val DarkOnSecondaryContainer = Color(0xFFD5E1DC)

val DarkOnBackground = Color(0xFFE8ECE9)
val DarkOnSurface = Color(0xFFE8ECE9)
val DarkOnSurfaceVariant = Color(0xFF9BA8A2)

/**
 * Semantic colors for calendar delivery states (default, modified, skipped,
 * rate-change indicator) so visuals stay serene and readable in both themes.
 */
@Immutable
data class StatusColors(
    val deliveredBg: Color,
    val deliveredFg: Color,
    val modifiedBg: Color,
    val modifiedFg: Color,
    val modifiedDot: Color,
    val skippedBg: Color,
    val skippedFg: Color,
    val rateChangeDot: Color,
    val disabledFg: Color
)

val LightStatusColors = StatusColors(
    deliveredBg = Color(0xFFEBF4F1),
    deliveredFg = Color(0xFF265C51),
    modifiedBg = Color(0xFFFBF3E2),
    modifiedFg = Color(0xFF8C5B12),
    modifiedDot = Color(0xFFC48420),
    skippedBg = Color(0xFFF9ECEC),
    skippedFg = Color(0xFFA04848),
    rateChangeDot = Color(0xFF4C6EF5),
    disabledFg = Color(0xFFB5BDB8)
)

val DarkStatusColors = StatusColors(
    deliveredBg = Color(0xFF1E322D),
    deliveredFg = Color(0xFF8CD0C0),
    modifiedBg = Color(0xFF332919),
    modifiedFg = Color(0xFFE8BE72),
    modifiedDot = Color(0xFFE0AC4F),
    skippedBg = Color(0xFF352121),
    skippedFg = Color(0xFFE59595),
    rateChangeDot = Color(0xFF8DA2FB),
    disabledFg = Color(0xFF4E5953)
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
