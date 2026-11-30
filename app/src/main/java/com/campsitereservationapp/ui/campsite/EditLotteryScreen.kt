package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.ui.popBackSafely
import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.setSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.LotteryError
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset


/**
 * Screen for editing an existing lottery's details (US 02.04.07, US 02.04.03, US 02.04.08).
 *
 * **Purpose:** allows campsite owners to edit details of an existing lottery. For a shared
 * lottery, the host can also share it and remove other owners' campsites, while a co-owner only
 * sees its details and can withdraw their own campsites.
 *
 * **Design rationale:** reuses [LotteryFormViewModel] via [LotteryFormViewModel.provideFactory]
 * in editing mode, pre-populating existing lottery values and saving updates.
 *
 * **Outstanding issues:**
 *
 * @param navController navigation controller used to return on completion
 * @param lotteryId ID of the lottery being edited
 * @param viewModel view model initialized in editing mode
 */
@SuppressLint("UnrememberedMutableState")
@Composable
fun EditLotteryScreen(
    navController: NavController,
    lotteryId: String,
    viewModel: LotteryFormViewModel = viewModel(factory = LotteryFormViewModel.provideFactory(lotteryId))
) {
    val state by viewModel.uiState.collectAsState()

    val waitlistCapacityInitialText = remember {mutableStateOf(state.waitlistCapacity)}

    val pickerStateRegistration = rememberDateRangePickerState()
    val pickerStateReservation = rememberDateRangePickerState()
    var registrationPeriodStart = pickerStateRegistration.selectedStartDateMillis
    var registrationPeriodEnd = pickerStateRegistration.selectedEndDateMillis
    var reservationPeriodStart = pickerStateReservation.selectedStartDateMillis
    var reservationPeriodEnd = pickerStateReservation.selectedEndDateMillis

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            leaveEditLottery(navController)
        }
        // Hides default "no waitlist cap" option.
        if (waitlistCapacityInitialText.value == "-1") {
            waitlistCapacityInitialText.value = ""
        }
    }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            pickerStateRegistration.setSelection(viewModel.getRegistrationRange().start, viewModel.getRegistrationRange().finish)
            pickerStateReservation.setSelection(viewModel.getReservationRange().start, viewModel.getReservationRange().finish)
            registrationPeriodStart = pickerStateRegistration.selectedStartDateMillis
            registrationPeriodEnd = pickerStateRegistration.selectedEndDateMillis
            reservationPeriodStart = pickerStateReservation.selectedStartDateMillis
            reservationPeriodEnd = pickerStateReservation.selectedEndDateMillis
        }
    }
    LaunchedEffect( registrationPeriodEnd) {
        if (registrationPeriodStart != null && registrationPeriodEnd != null) {
            viewModel.onRegistrationPeriodChange(DateRange(
                registrationPeriodStart!!.toLocalDate(),
                registrationPeriodEnd!!.toLocalDate()))
        }
    }

    LaunchedEffect( reservationPeriodEnd) {
        if (reservationPeriodStart != null && reservationPeriodEnd != null) {
            viewModel.onReservationPeriodChange(DateRange(
                reservationPeriodStart!!.toLocalDate(),
                reservationPeriodEnd!!.toLocalDate()))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeader(
            title = "Edit Lottery",
            onBack = { leaveEditLottery(navController) },
            subtitle = if (!state.isLoading && !state.loadError) "Stage: ${state.lotteryStage}" else null,
        )

        if (state.isLoading) {
            LotteryHint("Loading lottery details...")
        } else if (state.loadError) {
            LotteryErrors(listOf("Failed to load lottery details."))
        } else if (!state.isHost) {
            // A co-owner of a shared lottery can't change the host's settings (US 02.04.08).
            CoOwnerLotteryView(state, viewModel)
        } else {
            LotterySection("Registration dates", AppIcons.Dates, contentPadding = 0.dp) {
                LotteryDateRangePicker(pickerStateRegistration)
            }
            Spacer(modifier = Modifier.height(16.dp))

            LotterySection("Reservation dates", AppIcons.Dates, contentPadding = 0.dp) {
                LotteryDateRangePicker(pickerStateReservation)
            }
            Spacer(modifier = Modifier.height(16.dp))

            LotterySection("Winners and waitlist", AppIcons.Lottery) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LotteryNumberField(
                        label = "Number of winners",
                        value = state.winnerAmount,
                        onValueChange = viewModel::onWinnerAmountChange,
                        placeholder = "e.g. 3",
                        modifier = Modifier.weight(1f),
                    )
                    LotteryNumberField(
                        label = "Waitlist cap (optional)",
                        value = viewModel.getWaitinglistCapacity(),
                        onValueChange = viewModel::onWaitlistCapacityChange,
                        placeholder = "No limit",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            LotterySection("Stage and sharing", AppIcons.Info) {
                MinimalDropdownMenu(viewModel, mutableStateOf(state.lotteryStage), selected = state.lotteryStage)
                SharedLotteryToggle(state, viewModel)
            }

            CoOwnerList(state, viewModel)
            Spacer(modifier = Modifier.height(12.dp))

            LotteryErrors(
                state.errors.map(::formatLotteryError) +
                    if (state.saveError) listOf("Failed to save lottery. Please try again.") else emptyList()
            )
            Spacer(modifier = Modifier.height(8.dp))

            IconActionButton(
                text = if (state.isSaving) "Saving..." else "Save Changes",
                icon = AppIcons.Accept,
                onClick = { viewModel.save() },
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}


/**
 * Leaves Edit Lottery. When the owner came through the campsite chooser
 * (Waitlists → choose campsites → Edit Lottery), that step is closed too;
 * from anywhere else, such as campsite details or Shared Lotteries, only this
 * screen is closed, so the owner lands back where they started.
 *
 * @param navController navigation controller to pop
 */
private fun leaveEditLottery(navController: NavController) {
    val cameFromChooser = navController.previousBackStackEntry?.destination?.route
        ?.startsWith("OwnerEditLotteryCampsiteSelectionScreen") == true
    // Only the owner's tap is guarded. The chooser underneath is still animating
    // in after the first pop, so the second pop must skip the guard.
    // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for Edit Lottery no longer skipping the chooser.
    if (!navController.popBackSafely()) return
    if (cameFromChooser) navController.popBackStack()
}

/**
 * What a co-owner sees when they open a shared lottery they joined: the host's dates and a
 * button to withdraw their campsites while it is still a DRAFT (US 02.04.08).
 *
 * @param state the loaded lottery form state
 * @param viewModel view model that performs the withdrawal
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
 */
@Composable
private fun CoOwnerLotteryView(state: LotteryFormUiState, viewModel: LotteryFormViewModel) {
    LotterySection("Shared lottery", AppIcons.Lottery) {
        LotteryHint(
            "This is a shared lottery run by another owner. Only the host can change its dates, " +
                "winner count and stage."
        )
        Spacer(modifier = Modifier.height(8.dp))
        DetailLine(AppIcons.Info, "Stage: ${state.lotteryStage}")
        DetailLine(
            AppIcons.Dates,
            "Registration: ${state.registrationPeriod.start} to ${state.registrationPeriod.finish}",
        )
        DetailLine(
            AppIcons.Dates,
            "Reservations: ${state.reservationPeriod.start} to ${state.reservationPeriod.finish}",
        )
        DetailLine(AppIcons.User, "Winners: ${state.winnerAmount}")
        Spacer(modifier = Modifier.height(12.dp))
        LotteryErrors(listOfNotNull(state.actionError))
        if (state.lotteryStage == LotteryStatus.DRAFT.name) {
            IconActionButton(
                text = if (state.isSaving) "Withdrawing..." else "Withdraw my campsites",
                icon = AppIcons.Reject,
                onClick = viewModel::withdraw,
                color = CampRed,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LotteryHint("The host has opened this lottery, so its campsites are locked.")
        }
    }
}

/**
 * For the host of a shared lottery: the campsites other owners added, with a button to remove
 * an owner while the lottery is still a DRAFT (US 02.04.08).
 *
 * @param state the loaded lottery form state
 * @param viewModel view model that removes co-owners
 */
@Composable
private fun CoOwnerList(state: LotteryFormUiState, viewModel: LotteryFormViewModel) {
    if (state.coOwners.isEmpty()) return
    Spacer(modifier = Modifier.height(16.dp))
    LotterySection("Campsites from other owners", AppIcons.Campsite) {
        state.coOwners.forEach { coOwner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    coOwner.campsiteNames.joinToString(", ").ifBlank { "Owner ${coOwner.ownerId}" },
                    fontSize = 15.sp,
                    color = CampText,
                    modifier = Modifier.weight(1f),
                )
                if (state.lotteryStage == LotteryStatus.DRAFT.name) {
                    IconActionButton(
                        text = "Remove",
                        icon = AppIcons.Delete,
                        onClick = { viewModel.removeCoOwner(coOwner.ownerId) },
                        color = CampRed,
                        enabled = !state.isSaving,
                    )
                }
            }
        }
        LotteryErrors(listOfNotNull(state.actionError))
    }
}

/**
 * Converts a [LotteryError] validation enum value into a user-friendly error message string.
 *
 * @param error the validation error encountered
 * @return human-readable description of the validation rule violation
 */
private fun formatLotteryError(error: LotteryError): String {
    return when (error) {
        LotteryError.NO_CAMPSITES -> "Campsite(s) not provided."
        LotteryError.REGISTRATION_PERIOD_AFTER_RESERVATION_PERIOD -> "Registration period cannot be after the reservation period."
        LotteryError.WINNER_AMOUNT_LESS_THAN_ONE -> "Winner amount must be greater than 0."
        LotteryError.CAPACITY_NOT_A_NUMBER -> "Winner amount must be a valid number."
        LotteryError.REGISTRATION_PERIOD_IN_PAST -> "Registration period cannot be set in the past."
        LotteryError.RESERVATION_PERIOD_IN_PAST -> "Reservation period cannot be set in the past."
        LotteryError.INVALID_WAITING_LIST -> "Waitlist must be a valid number."
        LotteryError.NO_OWNER_ID -> "Owner must be identified."
        LotteryError.SHARED_MUST_START_AS_DRAFT -> "A newly shared lottery must be saved as a DRAFT first, so other owners can add their campsites. Open it from Edit Lottery afterwards."
    }
}
private fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate() //Currently uses UTC, not sure if this needs to be change
