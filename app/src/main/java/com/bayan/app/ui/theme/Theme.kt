package com.bayan.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private fun bayanMaterialScheme(c: BayanColors, dark: Boolean) =
    if (dark) darkColorScheme(
        background   = c.background,
        surface      = c.cardColor,
        surfaceVariant = c.cardBg,
        primary      = c.primary,
        onPrimary    = c.primaryForeground,
        primaryContainer = c.secondary,
        onPrimaryContainer = c.secondaryFg,
        secondary    = c.secondary,
        onSecondary  = c.secondaryFg,
        secondaryContainer = c.muted,
        onSecondaryContainer = c.secondaryFg,
        tertiary     = c.accent,
        onTertiary   = c.accentFg,
        tertiaryContainer = c.accent,
        onTertiaryContainer = c.accentFg,
        onBackground = c.primary,
        onSurface    = c.primary,
        onSurfaceVariant = c.mutedFg,
        outline      = c.borderColor,
        outlineVariant = c.borderColor,
        inverseSurface = c.primary,
        inverseOnSurface = c.primaryForeground,
        inversePrimary = c.accent,
        error        = c.destructive,
        onError      = c.destructiveFg,
        errorContainer = c.destructive,
        onErrorContainer = c.destructiveFg,
        scrim = c.primary.copy(alpha = 0.45f),
    ) else lightColorScheme(
        background   = c.background,
        surface      = c.cardColor,
        surfaceVariant = c.cardBg,
        primary      = c.primary,
        onPrimary    = c.primaryForeground,
        primaryContainer = c.secondary,
        onPrimaryContainer = c.secondaryFg,
        secondary    = c.secondary,
        onSecondary  = c.secondaryFg,
        secondaryContainer = c.muted,
        onSecondaryContainer = c.secondaryFg,
        tertiary     = c.accent,
        onTertiary   = c.accentFg,
        tertiaryContainer = c.accent,
        onTertiaryContainer = c.accentFg,
        onBackground = c.primary,
        onSurface    = c.primary,
        onSurfaceVariant = c.mutedFg,
        outline      = c.borderColor,
        outlineVariant = c.borderColor,
        inverseSurface = c.primary,
        inverseOnSurface = c.primaryForeground,
        inversePrimary = c.accent,
        error        = c.destructive,
        onError      = c.destructiveFg,
        errorContainer = c.destructive,
        onErrorContainer = c.destructiveFg,
        scrim = c.primary.copy(alpha = 0.45f),
    )

@Composable
fun BayanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val bayanColors = if (darkTheme) DarkBayanColors else LightBayanColors
    val materialColors = bayanMaterialScheme(bayanColors, darkTheme)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalBayanColors provides bayanColors) {
        MaterialTheme(
            colorScheme = materialColors,
            typography  = BayanTypography,
            content     = content,
        )
    }
}
