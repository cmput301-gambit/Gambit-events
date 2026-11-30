package com.campsitereservationapp.ui.reservations

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampCream
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.ui.campsite.ReservationListItem
import com.campsitereservationapp.ui.campsite.ReservationListUiState
import com.campsitereservationapp.ui.campsite.ReservationListViewModel
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Reservation List Screen (US 01.06.01, 01.07.01, 01.14.01)
 *
 * **Purpose:** shows the entrant's reservations, active or past, including ones the
 * owner rejected (with their reason). Each one has a
 * Message owner button that opens the conversation with the campsite owner, and
 * active ones can be cancelled after a confirmation popup.
 *
 * **Design rationale:** styled like the other lists ([ScreenHeader], white cards,
 * [Pill]s, [IconActionButton]s, theme colours). The Active / Past switch uses the
 * same rounded pills as the admin logs.
 *
 * **Outstanding issues:** reservations the entrant cancelled aren't shown anywhere.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController used by the back button to return to the home screen
 * @param viewModel provides the entrant's reservations and cancels them
 */
@Composable
fun ReservationListScreen(
    navController: NavController,
    viewModel: ReservationListViewModel = viewModel(factory = ReservationListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    ReservationListContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onShowPastChange = viewModel::onShowPastChange,
        onCancel = viewModel::cancel,
        onMessage = { navController.navigate("Conversation/$it") },
        onCheckedChanged = viewModel::onToggleReceiveCSV,
        onNotifyChanged = viewModel::onToggleSendNotification,
        onCsvLaunched = viewModel::onCsvLaunched,
        onSendCsv = viewModel::sendCSV
    )
}

/**
 * Draws the reservation list from [state], with no ViewModel, so it can be previewed without Firebase.
 *
 * @param state the reservations to show
 * @param onBack called when the back button is tapped
 * @param onCancel called with a reservation's ID once the entrant confirms cancelling
 * @param onCheckedChanged called when the send CSV checkbox is toggled
 * @param onCsvLaunched called when the CSV launcher starts, to ensure it isn't called multiple times
 * @param onSendCsv called inside the launcher to attempt a csv download
 * @param onMessage called with a reservation's ID when the entrant taps Message owner
 */
@Composable
fun ReservationListContent(
    state: ReservationListUiState,
    onBack: () -> Unit,
    onShowPastChange: (Boolean) -> Unit,
    onCancel: (reservationId: String) -> Unit,
    onCheckedChanged: (Boolean) -> Unit,
    onCsvLaunched: () -> Unit,
    onSendCsv: (Context, Uri, ReservationListItem?) -> Unit,
    onMessage: (reservationId: String) -> Unit = {},
    onNotifyChanged: (Boolean) -> Unit = {},
) {
    // The reservation the entrant tapped Cancel on, waiting for confirmation.
    var toCancel by remember { mutableStateOf<ReservationListItem?>(null) }
    // Used to provide the csv with the reservation info as its called after toCancel is cleared
    var toLogCSV by remember { mutableStateOf<ReservationListItem?>(null) }

    // Sending CSV code
    val context = LocalContext.current // context for writing CSV

    // Creating launcher for making csv
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            onSendCsv(context, uri, toLogCSV)
            toLogCSV = null
        } else {
            Log.d("Csv", "Failed to get uri.")
        }
    }

    LaunchedEffect(state.csvRequested) {
        if (state.csvRequested) {
            launcher.launch("cancellation.csv")
            onCsvLaunched()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(title = "My Reservations", onBack = onBack)

        // Active / Past switch, as pills like the admin logs.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterPill("Active", selected = !state.showPast, onClick = { onShowPastChange(false) })
            FilterPill("Past", selected = state.showPast, onClick = { onShowPastChange(true) })
        }

        Spacer(Modifier.height(16.dp))

        when {
            state.isLoading -> Unit
            state.reservations.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (state.showPast) "No past reservations." else "No active reservations.",
                    fontSize = 18.sp,
                    color = CampSubtleText,
                )
            }
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.reservations, key = { it.reservation.id }) { item ->
                    ReservationCard(
                        item = item,
                        isPast = state.showPast,
                        onMessage = { onMessage(item.reservation.id) },
                        onCancel = { toCancel = item },
                    )
                }
            }
        }
    }

    val dismissDialog = {
        toCancel = null
        onCheckedChanged(false)
        onNotifyChanged(false)
    }

    // Confirmation box, so a stray tap can't cancel a trip.
    toCancel?.let { item ->
        AlertDialog(
            onDismissRequest = dismissDialog,
            title = { Text("Cancel reservation?") },
            text = {
                Column(modifier = Modifier) {
                    Text("Cancel your stay at ${item.campsiteName}?")
                    Spacer(Modifier.height(12.dp))
                    // CSV Toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            onCheckedChange = onCheckedChanged,
                            checked = state.sendCSV
                        )
                        Text(
                            "I want a downloadable CSV of my cancellation.",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            onCheckedChange = onNotifyChanged,
                            checked = state.sendNotification
                        )
                        Text(
                            // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; reservation/cancellation confirmation notification tick box (US 01.05.02, 01.07.02).
                            "Send me a notification confirming my cancellation.",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    toLogCSV = item
                    onCancel(item.reservation.id)
                    toCancel = null
                }) { Text("Yes, cancel") }
            },
            dismissButton = {
                TextButton(onClick = dismissDialog) { Text("Keep it") }
            }
        )
    }
}

/**
 * One reservation: the campsite, its status, the dates, and buttons to
 * message the owner or cancel. A booking the owner rejected shows their
 * reason instead of a Cancel button (US 02.08.01).
 *
 * @param item the reservation and its campsite's name
 * @param isPast true on the Past tab, where the stay is over and can't be cancelled
 * @param onMessage called when Message owner is tapped
 * @param onCancel called when Cancel is tapped
 */
@Composable
private fun ReservationCard(
    item: ReservationListItem,
    isPast: Boolean,
    onMessage: () -> Unit,
    onCancel: () -> Unit,
) {
    val rejected = item.reservation.status == ReservationStatus.REJECTED
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.campsiteName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Pill(
                    text = when {
                        rejected -> "Rejected"
                        isPast -> "Past"
                        else -> "Confirmed"
                    },
                    color = when {
                        rejected -> CampRed
                        isPast -> CampTertiary
                        else -> CampPrimary
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
            DetailLine(AppIcons.Dates, formatDates(item.reservation))
            if (rejected) {
                // The owner's reason, in a light box like a message.
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.reservation.rejectionReason
                        .ifBlank { "The campsite owner turned this booking down." },
                    fontSize = 14.sp,
                    color = CampText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CampCream)
                        .padding(12.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconActionButton("Message owner", AppIcons.Message, onMessage, Modifier.weight(1f))
                if (!isPast && !rejected) {
                    IconActionButton("Cancel", AppIcons.Reject, onCancel, Modifier.weight(1f), color = CampRed)
                }
            }
        }
    }
}

/**
 * A rounded pill for picking which reservations to show.
 *
 * @param label text on the pill
 * @param selected true if this pill is the current choice
 * @param onClick called when the pill is tapped
 */
@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(if (selected) CampPrimary else CampWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) CampWhite else CampText,
        )
    }
}

// Shows dates like "Jul 2 - Jul 18".
private val dayFormat = DateTimeFormatter.ofPattern("MMM d")

private fun formatDates(reservation: Reservation): String =
    "${reservation.dates.start.format(dayFormat)} - ${reservation.dates.finish.format(dayFormat)}"

@Preview(showBackground = true)
@Composable
fun ReservationsListScreenPreview() {
    CampsiteReservationAppTheme {
        ReservationListContent(
            state = ReservationListUiState(
                isLoading = false,
                reservations = listOf(
                    ReservationListItem(
                        Reservation(
                            id = "reservation-1",
                            entrantId = "entrant-priya",
                            campsiteId = "campsite-pine-ridge",
                            lotteryId = "lottery-a",
                            dates = DateRange(LocalDate.of(2027, 7, 2), LocalDate.of(2027, 7, 18)),
                        ),
                        "Pine Ridge",
                    ),
                    ReservationListItem(
                        Reservation(
                            id = "reservation-2",
                            entrantId = "entrant-priya",
                            campsiteId = "campsite-aspen-hollow",
                            lotteryId = "lottery-b",
                            dates = DateRange(LocalDate.of(2027, 8, 4), LocalDate.of(2027, 8, 6)),
                            status = ReservationStatus.REJECTED,
                            rejectionReason = "The site is closed for a forest fire ban.",
                        ),
                        "Aspen Hollow",
                    ),
                ),
            ),
            onBack = {},
            onShowPastChange = {},
            onCancel = {},
            onCheckedChanged = {},
            onCsvLaunched = {},
            onSendCsv = { _, _, _ -> }
        )
    }
}
