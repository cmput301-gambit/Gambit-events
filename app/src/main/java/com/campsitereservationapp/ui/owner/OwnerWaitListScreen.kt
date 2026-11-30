package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.ui.popBackSafely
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampCream
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampYellow
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Screen where a campsite owner sees who joined each of their lotteries (US 02.09.01).
 *
 * **Purpose:** lists the owner's lotteries as cards, each with its campsites,
 * stage, and everyone on its waitlist (picture and name). Each card has
 * buttons to edit the lottery, message its waitlist, delete it, and for the
 * host of an open lottery, draw it straight away.
 *
 * **Design rationale:** the same look as the admin and My Lotteries lists
 * ([ScreenHeader], white cards, [Pill]s, [IconActionButton]s). Deleting and
 * drawing can't be undone, so both ask first in a popup.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to go back and open the edit and notify pages
 * @param viewModel view model holding the waitlist state
 */
@Composable
fun OwnerWaitlistScreen(
    navController: NavController,
    viewModel: OwnerWaitlistViewModel = viewModel(factory = OwnerWaitlistViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    OwnerWaitlistContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onEdit = { id -> navController.navigate("OwnerEditLotteryCampsiteSelectionScreen/$id") },
        onNotify = { id -> navController.navigate("NotifyWaitlist/$id") },
        onRequestDraw = viewModel::requestDraw,
        onRequestDelete = viewModel::requestRemoval,
    )

    // "Are you sure?" popup, shown while a removal is waiting for confirmation.
    if (state.lotteryPendingRemoval != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelRemoval,
            title = { Text("Delete lottery?") },
            text = { Text("This permanently deletes the lottery, its waitlist and any bookings made from it.") },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRemoval) { Text("Delete", color = CampRed) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRemoval) { Text("Cancel") }
            },
        )
    }

    // "Draw now?" popup, shown while a draw is waiting for confirmation.
    if (state.lotteryPendingDraw != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelDraw,
            title = { Text("Draw lottery now?") },
            text = {
                Text(
                    "Winners will be picked from the current waitlist and everyone will be " +
                        "notified. Registration closes and this can't be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDraw) { Text("Draw Now") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDraw) { Text("Cancel") }
            },
        )
    }
}

/**
 * The page itself, without the ViewModel or popups, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 * @param onEdit called with a lottery's ID when Edit is tapped
 * @param onNotify called with a lottery's ID when Message is tapped
 * @param onRequestDraw called with a lottery's ID when Draw Now is tapped
 * @param onRequestDelete called with a lottery's ID when Delete is tapped
 */
@Composable
fun OwnerWaitlistContent(
    state: OwnerWaitlistUiState,
    onBack: () -> Unit,
    onEdit: (lotteryId: String) -> Unit,
    onNotify: (lotteryId: String) -> Unit,
    onRequestDraw: (lotteryId: String) -> Unit,
    onRequestDelete: (lotteryId: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Your Lotteries",
            onBack = onBack,
            subtitle = when {
                state.lotteries.isEmpty() -> null
                state.lotteries.size == 1 -> "1 lottery"
                else -> "${state.lotteries.size} lotteries"
            },
        )

        when {
            state.isLoading -> Unit
            state.lotteries.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("You don't have any lotteries yet.", fontSize = 18.sp, color = CampSubtleText)
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                items(state.lotteries, key = { it.lotteryId }) { lottery ->
                    WaitlistCard(
                        lottery = lottery,
                        onEdit = { onEdit(lottery.lotteryId) },
                        onNotify = { onNotify(lottery.lotteryId) },
                        onRequestDraw = { onRequestDraw(lottery.lotteryId) },
                        onRequestDelete = { onRequestDelete(lottery.lotteryId) },
                    )
                }
            }
        }
    }
}

/** One lottery: its campsites and stage, everyone on its waitlist, and its buttons. */
@Composable
private fun WaitlistCard(
    lottery: LotteryWaitlist,
    onEdit: () -> Unit,
    onNotify: () -> Unit,
    onRequestDraw: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = lottery.campsiteNames,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Pill(text = stageLabel(lottery.stage), color = stageColor(lottery.stage))
            }
            Text(
                text = when (lottery.entrants.size) {
                    1 -> "1 person on the waitlist"
                    else -> "${lottery.entrants.size} people on the waitlist"
                },
                fontSize = 14.sp,
                color = CampSubtleText,
            )

            Spacer(Modifier.height(10.dp))

            // Everyone on the waitlist, in a lighter box.
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CampCream, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                if (lottery.entrants.isEmpty()) {
                    Text("No one has joined yet.", fontSize = 14.sp, color = CampSubtleText)
                } else {
                    lottery.entrants.forEach { entrant ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfileAvatar(imageData = entrant.picture, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = entrant.name,
                                fontSize = 15.sp,
                                color = CampText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconActionButton("Edit", AppIcons.Edit, onEdit, Modifier.weight(1f))
                IconActionButton("Message", AppIcons.Message, onNotify, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Only the host of an OPEN lottery can draw it early.
                if (lottery.canDrawNow) {
                    IconActionButton("Draw Now", AppIcons.Draw, onRequestDraw, Modifier.weight(1f), color = CampSecondary)
                }
                IconActionButton("Delete", AppIcons.Delete, onRequestDelete, Modifier.weight(1f), color = CampRed)
            }
        }
    }
}

private fun stageLabel(stage: LotteryStatus): String = when (stage) {
    LotteryStatus.DRAFT -> "Draft"
    LotteryStatus.OPEN -> "Open"
    LotteryStatus.DRAWN -> "Drawing"
    LotteryStatus.CLOSED -> "Drawn"
}

private fun stageColor(stage: LotteryStatus): Color = when (stage) {
    LotteryStatus.DRAFT -> CampTertiary
    LotteryStatus.OPEN -> CampPrimary
    LotteryStatus.DRAWN -> CampYellow
    LotteryStatus.CLOSED -> CampSecondary
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun OwnerWaitlistPreview() {
    CampsiteReservationAppTheme {
        OwnerWaitlistContent(
            state = OwnerWaitlistUiState(
                lotteries = listOf(
                    LotteryWaitlist(
                        lotteryId = "l1",
                        campsiteNames = "Pine Ridge, Aspen Hollow",
                        entrants = listOf(
                            WaitlistEntrant("e1", "Priya Shah", null),
                            WaitlistEntrant("e2", "Ali Khan", null),
                        ),
                        canDrawNow = true,
                    ),
                    LotteryWaitlist(
                        lotteryId = "l2",
                        campsiteNames = "Elk Island",
                        entrants = emptyList(),
                        stage = LotteryStatus.CLOSED,
                    ),
                ),
                isLoading = false,
            ),
            onBack = {},
            onEdit = {},
            onNotify = {},
            onRequestDraw = {},
            onRequestDelete = {},
        )
    }
}
