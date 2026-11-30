/**
 * Purpose: the controls for colour blind mode, text size and UI size.
 *
 * Design rationale: reads and writes [com.campsitereservationapp.ui.theme.AccessibilityRepository]
 * directly; there is no ViewModel because the settings are local and need no loading.
 *
 * Outstanding issues: none known.
 */
package com.campsitereservationapp.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.ui.theme.AccessibilityRepository

private val textSizes = listOf("Small" to 0.85f, "Default" to 1f, "Large" to 1.25f, "Extra large" to 1.5f)
private val uiSizes = listOf("Default" to 1f, "Large" to 1.15f, "Larger" to 1.3f)

/**
 * Accessibility settings: color blind mode, text size and button/UI size.
 * Drop this into the settings screen.
 */
@Composable
fun AccessibilitySettingsSection(modifier: Modifier = Modifier) {
    val repository = AccessibilityRepository.get(LocalContext.current)
    val settings by repository.settings.collectAsState()

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Text("Accessibility", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Color blind mode", modifier = Modifier.weight(1f))
            Switch(checked = settings.colorBlind, onCheckedChange = repository::setColorBlind)
        }

        Spacer(Modifier.height(16.dp))
        Text("Text size", fontWeight = FontWeight.Medium)
        ChoiceRow(textSizes, settings.textScale, repository::setTextScale)

        Spacer(Modifier.height(16.dp))
        Text("Button and component size", fontWeight = FontWeight.Medium)
        ChoiceRow(uiSizes, settings.uiScale, repository::setUiScale)

        Spacer(Modifier.height(16.dp))
        Text(
            "Preview: this is how text will look.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun ChoiceRow(options: List<Pair<String, Float>>, selected: Float, onSelect: (Float) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, value) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}