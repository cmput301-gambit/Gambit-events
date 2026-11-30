package com.campsitereservationapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.campsitereservationapp.ui.theme.CampHover
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/*
Sources:
- Anthropic, Claude AI Sonnet 5.5 - Modifying Button and Outline for UI
- Kotlin Documentation - Structure for Button component: https://kotlinlang.org/api/compose-multiplatform/material3/androidx.compose.material3/-button.html

 */

/*
 * Shared full-width buttons in the Gambit colours.
 *
 * Purpose: three button styles (primary, secondary, outline) from the Figma
 * design guide, so screens could share one look.
 *
 * Design rationale: thin wrappers over Material 3 buttons that read colours
 * from the theme, so colour blind mode recolours them too.
 *
 * Outstanding issues: no screen uses these yet (screens style their own
 * Material buttons). The `shape` parameter on PrimaryButton and
 * SecondaryButton is accepted but never applied.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; file header and KDoc.
 */

/**
 * Filled button in the primary colour, for the main action on a screen.
 * Turns grey when disabled.
 *
 * @param text label on the button
 * @param onClick called when tapped
 * @param modifier layout changes; the button always fills the width
 * @param enabled false greys the button out and ignores taps
 * @param shape currently ignored (see Outstanding issues)
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick:() -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    ) {
    Button (
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.tertiary
        )
    ) {
        Text(text)
    }
}

/**
 * Filled button in the secondary colour, for a less important action.
 *
 * @param text label on the button
 * @param onClick called when tapped
 * @param modifier layout changes; the button always fills the width
 * @param enabled false ignores taps
 * @param shape currently ignored (see Outstanding issues)
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick:() -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
) {
    Button (
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        )
    ) {
        Text(text)
    }
}

/**
 * Outlined button with primary-coloured text, for actions like Cancel.
 *
 * @param text label on the button
 * @param onClick called when tapped
 * @param modifier layout changes; the button always fills the width
 */
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(text, color = MaterialTheme.colorScheme.primary)
    }
}

/** Android Studio preview of every button style. */
@Preview(showBackground = true)
@Composable
fun ButtonsPreview() {
    CampsiteReservationAppTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryButton(text = "Reserve", onClick = {})
            PrimaryButton(text = "Disabled", onClick = {}, enabled = false)
            SecondaryButton(text = "View details", onClick = {})
            OutlineButton(text = "Cancel", onClick = {})
        }
    }
}