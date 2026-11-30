package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampPrimaryLight
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampYellow

/**
 * Board of shared lotteries, where an owner lists their campsites in another owner's lottery
 * (US 02.04.08).
 *
 * **Purpose:** shows the shared lotteries the owner hosts (with a shortcut to Edit Lottery,
 * where they open them), the ones they have joined, and the ones still taking campsites, and
 * lets the owner add their free campsites to one or withdraw them while it is still a DRAFT.
 *
 * **Design rationale:** uses the shared [ScreenHeader], cards and [IconActionButton] like the
 * restyled admin screens. Picking campsites happens in a dialog, so the board stays one list.
 * All state and actions live in [SharedLotteriesViewModel].
 *
 * **Outstanding issues:** none.
 *
 * @param navController navigation controller used to go back
 * @param viewModel view model holding the board and its actions
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
 */
@Composable
fun SharedLotteriesScreen(
    navController: NavController,
    viewModel: SharedLotteriesViewModel = viewModel(factory = SharedLotteriesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Shared Lotteries",
            onBack = { navController.popBackSafely() },
            subtitle = if (state.isLoading) "Loading..." else "List your campsites with other owners",
        )

        state.message?.let { message ->
            Text(
                text = message,
                color = CampPrimaryDark,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.dismissMessage() }
                    .padding(bottom = 12.dp)
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.hosted.isNotEmpty()) {
                item { SectionTitle("Lotteries you're hosting") }
                items(state.hosted, key = { "hosted-${it.lottery.id}" }) { item ->
                    SharedLotteryCard(item = item, othersLabel = "From other owners") {
                        val coOwners = item.lottery.coOwnerIds.size
                        Text(
                            text = if (item.lottery.isOpenToCoOwners) {
                                when (coOwners) {
                                    0 -> "No other owners have joined yet. Open it from Edit Lottery whenever you're ready."
                                    1 -> "1 other owner has joined. Open it from Edit Lottery when you're ready."
                                    else -> "$coOwners other owners have joined. Open it from Edit Lottery when you're ready."
                                }
                            } else {
                                "Open to entrants. Its campsites are locked."
                            },
                            fontSize = 13.sp,
                            color = CampSubtleText,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        IconActionButton(
                            text = if (item.lottery.isOpenToCoOwners) "Edit / open lottery" else "Edit lottery",
                            icon = AppIcons.Edit,
                            onClick = { navController.navigate("EditLottery/${item.lottery.id}") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (state.joined.isNotEmpty()) {
                item { SectionTitle("Lotteries you've joined") }
                items(state.joined, key = { "joined-${it.lottery.id}" }) { item ->
                    SharedLotteryCard(item = item) {
                        if (item.canWithdraw) {
                            IconActionButton(
                                text = "Withdraw my campsites",
                                icon = AppIcons.Reject,
                                onClick = { viewModel.withdraw(item.lottery.id) },
                                color = CampRed,
                                enabled = !state.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Text(
                                "The host has opened this lottery, so its campsites are locked.",
                                fontSize = 13.sp,
                                color = CampSubtleText,
                            )
                        }
                    }
                }
            }

            item { SectionTitle("Open to join") }
            if (state.joinable.isEmpty() && !state.isLoading) {
                item {
                    Text(
                        "No other owner is sharing a lottery right now. To start one, create a " +
                            "lottery and tick \"Share with other owners\".",
                        fontSize = 14.sp,
                        color = CampSubtleText,
                    )
                }
            }
            items(state.joinable, key = { "joinable-${it.lottery.id}" }) { item ->
                SharedLotteryCard(item = item) {
                    IconActionButton(
                        text = "Add my campsites",
                        icon = AppIcons.Add,
                        onClick = { viewModel.startAdding(item.lottery.id) },
                        enabled = !state.isWorking && state.freeCampsites.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.freeCampsites.isEmpty()) {
                        Text(
                            if (state.hasCampsites) "All your campsites are already in a lottery."
                            else "You don't have any campsites yet. Register one from Owner Home first.",
                            fontSize = 13.sp,
                            color = CampSubtleText,
                        )
                    }
                }
            }
        }
    }

    if (state.addingToLotteryId != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelAdding,
            title = { Text("Add your campsites") },
            text = {
                Column {
                    Text(
                        "These campsites will use the host's registration and reservation dates.",
                        fontSize = 14.sp,
                        color = CampSubtleText,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.freeCampsites.forEach { campsite ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleCampsite(campsite.id) }
                        ) {
                            Checkbox(
                                checked = campsite.id in state.selectedCampsiteIds,
                                onCheckedChange = { viewModel.toggleCampsite(campsite.id) },
                            )
                            Text(campsite.name, color = CampText)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmAdding, enabled = !state.isWorking) {
                    Text(if (state.isWorking) "Adding..." else "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelAdding) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = CampPrimaryDark,
        modifier = Modifier.padding(top = 4.dp)
    )
}

/**
 * Card for one shared lottery: its stage, dates, winner count and campsites, with the
 * action that fits the viewer underneath.
 *
 * @param item the lottery and its campsite names
 * @param othersLabel how to introduce the co-owners' campsites
 * @param actions the buttons or notes to show at the bottom
 */
@Composable
private fun SharedLotteryCard(
    item: SharedLotteryItem,
    othersLabel: String = "Also listed",
    actions: @Composable () -> Unit,
) {
    val lottery = item.lottery
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.hostCampsiteNames.joinToString(", ").ifBlank { "Shared lottery" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    modifier = Modifier.weight(1f),
                )
                Pill(
                    text = lottery.stage.name,
                    color = if (lottery.isOpenToCoOwners) CampYellow else CampPrimaryLight,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            DetailLine(AppIcons.Dates, "Registration ${format(lottery.registrationPeriod)}")
            DetailLine(AppIcons.Dates, "Reservations ${format(lottery.reservationPeriod)}")
            DetailLine(
                AppIcons.Lottery,
                if (lottery.winnerAmount == 1) "1 winner" else "${lottery.winnerAmount} winners",
            )
            if (item.otherCampsiteNames.isNotEmpty()) {
                DetailLine(AppIcons.Campsite, "$othersLabel: ${item.otherCampsiteNames.joinToString(", ")}")
            }
            if (item.myCampsiteNames.isNotEmpty()) {
                DetailLine(AppIcons.Campsite, "Yours: ${item.myCampsiteNames.joinToString(", ")}")
            }
            Spacer(modifier = Modifier.height(12.dp))
            actions()
        }
    }
}

private fun format(range: DateRange): String = "${range.start} to ${range.finish}"
