package com.campsitereservationapp.ui.components

import android.widget.DatePicker
import androidx.compose.material3.DatePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.tooling.preview.Preview
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/*
 * A calendar date picker for the app.
 *
 * Purpose: an early shared component for picking dates.
 *
 * Design rationale: wraps Material 3's DatePicker so it picks up the app theme.
 *
 * Outstanding issues: no screen uses it (the forms use their own date
 * dialogs). It doesn't report the picked date to the caller, ignores
 * `modifier`, and imports `android.widget.DatePicker` without using it.
 * Fix it up or delete it.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; file header and KDoc.
 */

/**
 * Shows a Material calendar that remembers its own selected date.
 *
 * @param modifier currently ignored (see Outstanding issues)
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CampsiteDatePicker(
    modifier: Modifier = Modifier
) {
    DatePicker(state = rememberDatePickerState())
}

/** Android Studio preview of the date picker. */
@Preview(showBackground = true)
@Composable
fun CampsiteDatePickerPreview() {
    CampsiteReservationAppTheme {
        CampsiteDatePicker()
    }
}