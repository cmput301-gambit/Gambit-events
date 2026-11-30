/**
 * Purpose: the Gambit Material theme that wraps every screen (applied in
 * MainActivity).
 *
 * Design rationale: one fixed light colour scheme built from the colours in
 * Color.kt, rebuilt on each recomposition so colour blind mode switches live.
 *
 * Outstanding issues: no dark mode.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; file header.
 */
package com.campsitereservationapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * The app's one colour scheme.
 *
 * Material fills any colour left unset with its own purple defaults, which
 * showed up as lavender cards, chat bubbles, chips and popups. So every
 * container, outline and error colour is set here too: plain `Card()`s come
 * out grey, popups cream, and selected chips light blue.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix so colour blind mode recolours every themed colour, not just some.
 */
// A function, not a val, so colour blind mode (CampPrimary etc. are getters) switches live.
private fun lightScheme() = lightColorScheme(
    primary = CampPrimary,
    onPrimary = CampWhite,
    primaryContainer = CampPrimaryLight,
    onPrimaryContainer = CampPrimaryDark,
    secondary = CampSecondary,
    onSecondary = CampText,
    secondaryContainer = CampSecondary,
    onSecondaryContainer = CampText,
    tertiary = CampTertiary,
    onTertiary = CampWhite,
    tertiaryContainer = CampTertiary,
    onTertiaryContainer = CampText,
    background = CampBackground,
    onBackground = CampText,
    surface = CampBackground,
    onSurface = CampText,
    surfaceVariant = CampTertiary,
    onSurfaceVariant = CampSubtleText,
    surfaceContainerLowest = CampWhite,
    surfaceContainerLow = CampCream,
    surfaceContainer = CampCream,
    surfaceContainerHigh = CampCream,
    surfaceContainerHighest = CampTertiary,
    outline = CampOutline,
    outlineVariant = CampTertiary,
    error = CampRed,
    onError = CampWhite,
)

/**
 * Wraps the app in the Gambit colours and text styles. Always light: the app
 * has no dark mode.
 *
 * @param content the screens to draw
 */
@Composable
fun CampsiteReservationAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = lightScheme(),
        typography = Typography,
        content = content
    )
}
