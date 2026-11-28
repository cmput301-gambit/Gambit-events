package com.campsitereservationapp.ui.owner

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.campsitereservationapp.model.CampsiteQr
import com.campsitereservationapp.ui.components.toImageBitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.ui.campsite.CampsiteDetailsViewModel

/**
 * Screen displaying full details of an owner's campsite (US 02.01.04).
 *
 * **Purpose:** allows a campsite owner to view all details entered for their campsite,
 * offering quick navigation placeholders for lottery management and viewing booked dates.
 *
 * **Design rationale:** displays owner view badge, complete property details, and
 * owner action buttons ("View Booked Dates", "Edit Lottery", "View Reservations", "Message Guests",
 * and "Show QR Code" for the campsite's owner, US 02.02.01).
 *
 * **Outstanding issues:** "Edit Lottery" and "View Reservations" actions are placeholders for lottery/reservation stories.
 *
 * @param navController navigation controller used for screen transitions
 * @param campsiteId ID of the campsite to display
 * @param viewModel view model providing campsite details state
 */
@Composable
fun OwnerCampsiteDetailsScreen(
    navController: NavController,
    campsiteId: String,
    viewModel: CampsiteDetailsViewModel = viewModel(factory = CampsiteDetailsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val lotteryId = remember { mutableStateOf<String?>("")}

    LaunchedEffect(campsiteId) {
        viewModel.updateViewedCampSiteId(campsiteId)
        lotteryId.value = viewModel.getLotteryIdByCampsiteId(campsiteId)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "Back",
            modifier = Modifier.clickable { navController.popBackStack() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Owner View",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = state.viewedCampsite.name,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (state.viewedCampsite.location.isNotBlank()) {
            Text("Location: ${state.viewedCampsite.location}")
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text("Capacity: ${state.viewedCampsite.capacity}")

        if (state.viewedCampsite.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Description (Amenities):\n${state.viewedCampsite.description}")
        }

        if (state.viewedCampsite.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Tags: ${state.viewedCampsite.tags.joinToString(", ")}")
        }

        val lat = state.viewedCampsite.latitude
        val lon = state.viewedCampsite.longitude
        if (lat != null && lon != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Coordinates: $lat, $lon")
        }

        val availability = state.viewedCampsite.availability
        if (availability != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Available: ${availability.start} to ${availability.finish}")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { navController.navigate("BookedDates/${state.viewedCampsite.id}") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Booked Dates")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    if (lotteryId.value != "null") {
                        navController.navigate("EditLottery/${lotteryId.value}")
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Edit Lottery")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = { /* Placeholder for View Reservations story */ },
                modifier = Modifier.weight(1f)
            ) {
                Text("View Reservations")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Lets the owner message entrants who reserved this campsite (US 02.12.01).
        OutlinedButton(
            onClick = { navController.navigate("OwnerGuests/$campsiteId") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Message Guests")
        }

        // Owner shares a QR code that opens this campsite (US 02.02.01).
        if (state.isViewerOwner) {
            var showQr by remember { mutableStateOf(false) }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showQr = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Show QR Code")
            }

            if (showQr) {
                CampsiteQrDialog(
                    campsiteId = state.viewedCampsite.id,
                    campsiteName = state.viewedCampsite.name,
                    onDismiss = { showQr = false }
                )
            }
        }
    }
}

/**
 * Popup showing a campsite's QR code and link, with a Share button (US 02.02.01).
 *
 * @param campsiteId ID of the campsite the QR code opens
 * @param campsiteName name shown above the QR code
 * @param onDismiss called when the popup is closed
 */
@Composable
private fun CampsiteQrDialog(
    campsiteId: String,
    campsiteName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val link = remember(campsiteId) { CampsiteQr.linkFor(campsiteId) }
    val qr = remember(link) { CampsiteQr.encode(link).toImageBitmap() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(campsiteName) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    bitmap = qr,
                    contentDescription = "QR code for $campsiteName",
                    modifier = Modifier.size(240.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(link, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val send = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, campsiteName)
                    .putExtra(Intent.EXTRA_TEXT, link)
                context.startActivity(Intent.createChooser(send, "Share campsite"))
            }) {
                Text("Share")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}