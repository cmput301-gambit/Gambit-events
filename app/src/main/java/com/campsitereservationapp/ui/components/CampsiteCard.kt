package com.campsitereservationapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import androidx.compose.ui.Alignment

/*
 * Rounded green card showing a campsite's name with action buttons beside it.
 *
 * Purpose: used by the admin campsite list (`AdminCampsiteListScreen`) so each
 * campsite shows as one card with its buttons on the right.
 *
 * Design rationale: the caller passes the buttons in as a slot, so the same card
 * works for any role's actions.
 *
 * Outstanding issues: None.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; file header and KDoc.
 */

/**
 * Card with the campsite [name] on the left and [buttons] stacked on the right.
 *
 * @param name campsite name shown in large text
 * @param modifier layout changes; the card always fills the width
 * @param buttons action buttons, stacked vertically and right-aligned
 */
@Composable
fun CampsiteCard(
    name: String,
    modifier: Modifier = Modifier,
    buttons: @Composable ColumnScope.() -> Unit = {}
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = name,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ){
                buttons()
            }

        }
    }
}

/** Android Studio preview of a card with two buttons. */
@Preview(showBackground = true)
@Composable
fun CampsiteCardPreview() {
    CampsiteReservationAppTheme {
        CampsiteCard(
            name = "Old Mountain Campsite A",
            modifier = Modifier.padding(16.dp)
        ) {
            Button(onClick = {}) { Text("Edit Camp") }
            Button(onClick = {}) { Text("View More") }
        }
    }
}