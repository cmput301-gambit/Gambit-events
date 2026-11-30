/**
 * Purpose: the Gambit colour palette (from the Figma design guide), used by
 * Theme.kt and directly by screens.
 *
 * Design rationale: colours that change in colour blind mode are getters that
 * call cb() from AccessibilitySettings.kt, so they switch without restarting
 * the app. The rest are plain constants.
 *
 * Outstanding issues: only CampPrimary, CampPrimaryDark, CampPrimaryLight,
 * CampSecondary and CampRed have colour blind versions.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; file header and KDoc for the first seven colours.
 */
package com.campsitereservationapp.ui.theme

import androidx.compose.ui.graphics.Color

/** Beige page background. */
val CampBackground = Color(0xFFEDE7D9)

/** Main green for buttons, headers and selected items (blue in colour blind mode). */
val CampPrimary: Color get() = cb(Color(0xFF55713D), Color(0xFF0072B2))

/** Light blue for secondary buttons and chips (orange in colour blind mode). */
val CampSecondary: Color get() = cb(Color(0xFFA0C4E8), Color(0xFFE69F00))

/** Brown for pressed or hovered items. */
val CampHover = Color(0xFF4F3824)

/** Black body text. */
val CampText = Color(0xFF000000)

/** Light grey for cards, text fields and disabled buttons. */
val CampTertiary = Color(0xFFC3C4C2)

/** White text on coloured buttons and white cards. */
val CampWhite = Color(0xFFFFFFFF)

/** Dark green for page titles (dark blue in colour blind mode). */
val CampPrimaryDark: Color get() = cb(Color(0xFF2C3E2B), Color(0xFF003A5C))

/**
 * Pale green behind the users own chat bubbles and other light green
 * highlights (pale blue in colour blind mode).
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; colour blind version of the light green.
 */
val CampPrimaryLight: Color get() = cb(Color(0xFFDCE5D3), Color(0xFFD3E5F2))

/** Light cream for popups and boxes that sit inside a grey card. */
val CampCream = Color(0xFFF5F1EA)

/** Yellow for stars and "not selected" lottery results. */
val CampYellow = Color(0xFFE2C044)

/** Red for delete, remove and reject buttons. */
val CampRed: Color get() = cb(Color(0xFFD94040), Color(0xFFD55E00))

/** Dark grey for small helper text such as dates and device IDs. */
val CampSubtleText = Color(0xFF4A4A4A)

/** Mid grey for outlines and "already read" dots. */
val CampOutline = Color(0xFF8A8A8A)
