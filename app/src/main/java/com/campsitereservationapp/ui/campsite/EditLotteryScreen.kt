package com.campsitereservationapp.ui.campsite

import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.LotteryError
import com.campsitereservationapp.model.LotteryStatus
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
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "Back",
            modifier = Modifier.clickable { leaveEditLottery(navController) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Edit your Lottery",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(16.dp))
        if (state.isLoading) {
            Text("Loading campsite details...")
        } else if (state.loadError) {
            Text("Failed to load lottery details.", color = MaterialTheme.colorScheme.error)
        } else if (!state.isHost) {
            // A co-owner of a shared lottery can't change the host's settings (US 02.04.08).
            CoOwnerLotteryView(state, viewModel)
        } else {
            // Registration Date Period
            // Same size as the create screen (OwnerLotteryDetailsScreen). Keep it full width: the picker
            // draws days at a fixed size, so any narrower cuts off the last weekday column.
            val dateRangeModifier = Modifier
                .height(400.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
            Text("Registration  Date Range", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(16.dp))
            DateRangePicker(
                state = pickerStateRegistration,
                modifier = dateRangeModifier,
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Reservation Date Period
            Text("Reservation Date Range", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(16.dp))
            DateRangePicker(
                state = pickerStateReservation,
                modifier = dateRangeModifier,
            )


            Row ()
            {
                // Winner Amount
                Column(modifier = Modifier.fillMaxWidth(0.5f))
                {
                    Text("Amount of Lottery Winners", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = state.winnerAmount,
                        onValueChange = viewModel::onWinnerAmountChange,
                        placeholder = { Text("Enter Winner Amount") },
                        //modifier = Modifier.fillMaxWidth(0.5f)
                    )
                }
                // Waitlist Capacity
                Column (modifier = Modifier.fillMaxWidth()) {
                    Text("Capacity of waitlist (optional)", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = viewModel.getWaitinglistCapacity(),
                        onValueChange = viewModel::onWaitlistCapacityChange,
                        placeholder = { Text("Enter Waitlist Maximum") },
                        //modifier = Modifier.fillMaxWidth(0.5f)
                    )
                }
            }

            SharedLotteryToggle(state, viewModel)
            CoOwnerList(state, viewModel)

            MinimalDropdownMenu(viewModel, mutableStateOf(state.lotteryStage), selected = state.lotteryStage)

            // Display Validation Errors
            if (state.errors.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    state.errors.forEach { error ->
                        Text(
                            text = formatLotteryError(error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (state.saveError) {
                Text(
                    text = "Failed to save campsite. Please try again.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = {
                    viewModel.save() },
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isSaving) "Saving..." else "Submit")
            }
        }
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
    navController.popBackStack()
    if (cameFromChooser) navController.popBackStack()
}

/**
 * What a co-owner sees when they open a shared lottery they joined: the host's dates and a
 * button to withdraw their campsites while it is still a DRAFT (US 02.04.08).
 *
 * @param state the loaded lottery form state
 * @param viewModel view model that performs the withdrawal
 */
@Composable
private fun CoOwnerLotteryView(state: LotteryFormUiState, viewModel: LotteryFormViewModel) {
    Text(
        "This is a shared lottery run by another owner. Only the host can change its dates, " +
            "winner count and stage.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Spacer(modifier = Modifier.height(12.dp))
    Text("Stage: ${state.lotteryStage}", style = MaterialTheme.typography.bodyMedium)
    Text(
        "Registration: ${state.registrationPeriod.start} to ${state.registrationPeriod.finish}",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "Reservations: ${state.reservationPeriod.start} to ${state.reservationPeriod.finish}",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text("Winners: ${state.winnerAmount}", style = MaterialTheme.typography.bodyMedium)
    Spacer(modifier = Modifier.height(16.dp))
    state.actionError?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(12.dp))
    }
    if (state.lotteryStage == LotteryStatus.DRAFT.name) {
        Button(
            onClick = viewModel::withdraw,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSaving) "Withdrawing..." else "Withdraw my campsites")
        }
    } else {
        Text(
            "The host has opened this lottery, so its campsites are locked.",
            style = MaterialTheme.typography.bodySmall,
        )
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
    Spacer(modifier = Modifier.height(12.dp))
    Text("Campsites from other owners", style = MaterialTheme.typography.labelLarge)
    state.coOwners.forEach { coOwner ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Text(
                coOwner.campsiteNames.joinToString(", ").ifBlank { "Owner ${coOwner.ownerId}" },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (state.lotteryStage == LotteryStatus.DRAFT.name) {
                TextButton(
                    onClick = { viewModel.removeCoOwner(coOwner.ownerId) },
                    enabled = !state.isSaving,
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    state.actionError?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
