package com.campsitereservationapp.ui.components


import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/*
 * A text field with a label above it, in the Gambit pill style.
 *
 * Purpose: an early shared component for form fields (name, email and so on).
 *
 * Design rationale: one composable so every labelled field gets the same
 * rounded grey look with no underline.
 *
 * Outstanding issues: no screen uses it yet (forms build their own fields).
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; file header and KDoc.
 */

/**
 * Single-line text field with [label] shown above it.
 *
 * @param label text shown above the field
 * @param value current text in the field
 * @param onValueChange called with the new text on every keystroke
 * @param placeholder grey hint shown while the field is empty
 * @param modifier layout changes; the field always fills the width
 */
@Composable
fun LabelTextFields(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {Text(placeholder)},
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.tertiary,
                unfocusedContainerColor = MaterialTheme.colorScheme.tertiary,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
    }
}

/** Android Studio preview of an empty Name field. */
@Preview(showBackground = true)
@Composable
fun LabelTextFieldsPreview() {
    CampsiteReservationAppTheme {
        LabelTextFields(
            label = "Name",
            value = "",
            onValueChange = {},
            placeholder = "Enter your name"
        )
    }
}