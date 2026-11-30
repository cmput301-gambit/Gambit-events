package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.ui.popBackSafely
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.CampsiteQr
import com.campsitereservationapp.ui.campsite.CampsiteDetailsLayout
import com.campsitereservationapp.ui.campsite.CampsiteDetailsViewModel
import com.campsitereservationapp.ui.campsite.PillButton
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.toImageBitmap
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampWhite

/**
 * Screen displaying full details of an owner's campsite (US 02.01.04).
 *
 * **Purpose:** allows a campsite owner to view all details entered for their campsite, the
 * ratings and reviews campers left (US 01.13.02), and jump to its booked dates, lottery,
 * reservations, guest messages and QR code.
 *
 * **Design rationale:** reuses [CampsiteDetailsLayout] so it looks like the entrant view, with
 * an Owner View tag and the owner's buttons ("View Booked Dates", "View Reservations",
 * "Edit Lottery", "Messages", and "QR Code" for the campsite's owner, US 02.02.01)
 * in place of the waitlist buttons. Owners can't rate their own campsite here.
 *
 * **Outstanding issues:** none.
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
    var showQr by remember { mutableStateOf(false) }

    LaunchedEffect(campsiteId) {
        viewModel.updateViewedCampSiteId(campsiteId)
    }

    CampsiteDetailsLayout(
        state = state,
        onClose = { navController.popBackSafely() },
        tag = "Owner View",
    ) {
        PillButton(
            text = "View Booked Dates",
            icon = AppIcons.Dates,
            onClick = { navController.navigate("BookedDates/$campsiteId") },
            modifier = Modifier.fillMaxWidth(),
            containerColor = CampPrimary,
            contentColor = CampWhite,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PillButton(
                text = "Edit Lottery",
                icon = AppIcons.Edit,
                onClick = { state.lotteryId?.let { navController.navigate("EditLottery/$it") } },
                enabled = state.lotteryId != null,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = "Reservations",
                icon = AppIcons.Lottery,
                onClick = { navController.navigate("OwnerReservations") },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Lets the owner message entrants who reserved this campsite (US 02.12.01).
            PillButton(
                text = "Messages",
                icon = AppIcons.Message,
                onClick = { navController.navigate("OwnerGuests/$campsiteId") },
                modifier = Modifier.weight(1f),
            )
            // Owner shares a QR code that opens this campsite (US 02.02.01).
            if (state.isViewerOwner) {
                PillButton(
                    text = "QR Code",
                    icon = AppIcons.Share,
                    onClick = { showQr = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showQr) {
        CampsiteQrDialog(
            campsiteId = state.viewedCampsite.id,
            campsiteName = state.viewedCampsite.name,
            onDismiss = { showQr = false }
        )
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
