package com.campsitereservationapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The app's text styles.
 *
 * **Purpose:** passed to `MaterialTheme` by `CampsiteReservationAppTheme`, so
 * every `Text` that uses `MaterialTheme.typography` gets these sizes.
 *
 * **Design rationale:** only `bodyLarge` is set; every other style keeps the
 * Material 3 default. Text size scaling for accessibility is done in
 * `AccessibilitySettings`, not here.
 *
 * **Outstanding issues:** still the Android Studio starter file (the commented
 * out styles are unused examples).
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; KDoc.
 */
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
    /* Other default text styles to override
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
    */
)