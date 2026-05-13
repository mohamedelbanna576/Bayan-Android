package com.bayan.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ── Color data holder ────────────────────────────────────────────────────────

data class BayanColors(
    val background: Color,
    val primary: Color,
    val primaryForeground: Color,
    val secondary: Color,
    val secondaryFg: Color,
    val accent: Color,
    val accentFg: Color,
    val cardColor: Color,
    val cardBg: Color,
    val muted: Color,
    val mutedFg: Color,
    val borderColor: Color,
    val destructive: Color,
    val destructiveFg: Color,
)

// ── Light palette ────────────────────────────────────────────────────────────

val LightBayanColors = BayanColors(
    background        = Color(0xFFF4F1EA),
    primary           = Color(0xFF3C4B43),
    primaryForeground = Color(0xFFF4F1EA),
    secondary         = Color(0xFFEBE5D5),
    secondaryFg       = Color(0xFF3C4B43),
    accent            = Color(0xFFD4B886),
    accentFg          = Color(0xFF3C4B43),
    cardColor         = Color(0xFFFFFFFF),
    cardBg            = Color(0xFFF9F6EF),
    muted             = Color(0xFFEBE5D5),
    mutedFg           = Color(0xFF7A8E84),
    borderColor       = Color(0xFFE0D9C8),
    destructive       = Color(0xFFC0392B),
    destructiveFg     = Color(0xFFFFFFFF),
)

// ── Dark palette ─────────────────────────────────────────────────────────────

val DarkBayanColors = BayanColors(
    background        = Color(0xFF1A1F1C),
    primary           = Color(0xFFE8E3DA),
    primaryForeground = Color(0xFF1A1F1C),
    secondary         = Color(0xFF2A312D),
    secondaryFg       = Color(0xFFE8E3DA),
    accent            = Color(0xFFD4B886),
    accentFg          = Color(0xFF1A1F1C),
    cardColor         = Color(0xFF232A26),
    cardBg            = Color(0xFF1E2521),
    muted             = Color(0xFF2A312D),
    mutedFg           = Color(0xFF8B9B92),
    borderColor       = Color(0xFF3A433D),
    destructive       = Color(0xFFE74C3C),
    destructiveFg     = Color(0xFFFFFFFF),
)

// ── CompositionLocal ─────────────────────────────────────────────────────────

val LocalBayanColors = staticCompositionLocalOf { LightBayanColors }

// ── Backward-compatible accessors (resolve from CompositionLocal) ────────────

val Background: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.background
val Primary: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.primary
val PrimaryForeground: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.primaryForeground
val Secondary: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.secondary
val SecondaryFg: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.secondaryFg
val Accent: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.accent
val AccentFg: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.accentFg
val CardColor: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.cardColor
val CardBg: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.cardBg
val Muted: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.muted
val MutedFg: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.mutedFg
val BorderColor: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.borderColor
val Destructive: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.destructive
val DestructiveFg: Color
    @Composable @ReadOnlyComposable get() = LocalBayanColors.current.destructiveFg
