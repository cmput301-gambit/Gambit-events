package com.campsitereservationapp.ui.campsite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.LotteryError
import com.campsitereservationapp.model.LotteryStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset


/**
 * Screen for setting the details of new lotteries. (US 02.04.07, US 02.04.03, US 02.04.08)
 *
 * **Purpose:** allows campsite owners to enter the details of the lottery they would like to create.
 * This includes the registration date, reservation date, amount of winners, optional waitlist cap, and
 * whether it's status is OPEN or DRAFT, and whether other owners may add their campsites to it.
 *
 * **Design rationale:** collects state from [LotteryFormViewModel], renders
 * text input fields, displays field validation errors inline, and automatically
 * navigates back once the lottery is successfully saved to the repository.
 *
 * **Outstanding issues:**
 *
 * @param navController navigation controller used to return to the previous screen on completion
 * @param viewModel view model managing form UI state and save logic
 */
@Composable
fun OwnerLotteryDetailsScreen(
    navController: NavController,
    viewModel: LotteryFormViewModel = viewModel(factory = LotteryFormViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val campsites = remember { mutableStateListOf<Campsite>()}
    val pickerStateRegistration = rememberDateRangePickerState()
    val pickerStateReservation = rememberDateRangePickerState()
    val registrationPeriodStart = pickerStateRegistration.selectedStartDateMillis
    val registrationPeriodEnd = pickerStateRegistration.selectedEndDateMillis
    val reservationPeriodStart = pickerStateReservation.selectedStartDateMillis
    val reservationPeriodEnd = pickerStateReservation.selectedEndDateMillis
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            navController.popBackStack()
        }
        // Replace, not add, so the list isn't doubled when this runs again.
        val loaded = viewModel.getCampsites()
        campsites.clear()
        campsites.addAll(loaded)
    }

    LaunchedEffect( registrationPeriodEnd) {
        if (registrationPeriodStart != null && registrationPeriodEnd != null) {
            viewModel.onRegistrationPeriodChange(DateRange(registrationPeriodStart.toLocalDate(),
                registrationPeriodEnd.toLocalDate()))
        }
    }

    LaunchedEffect( reservationPeriodEnd) {
        if (reservationPeriodStart != null && reservationPeriodEnd != null) {
            viewModel.onReservationPeriodChange(DateRange(reservationPeriodStart.toLocalDate(),
                reservationPeriodEnd.toLocalDate()))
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
            modifier = Modifier.clickable { navController.popBackStack() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Create your Lottery",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        // dateRangeModifier for both registration and reservation periods. Full width, because
        // the picker draws days at a fixed size and anything narrower cuts off the last column.
        val dateRangeModifier = Modifier
            .height(400.dp)
            .fillMaxWidth()
            .align(Alignment.CenterHorizontally)

        // Registration Date Period
        Text("Registration  Date Range For Each Campsite", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(16.dp))
        DateRangePicker(
            state = pickerStateRegistration,
            modifier = dateRangeModifier,

        )
        Spacer(modifier = Modifier.height(32.dp))

        // Reservation Date Period
        Text("Reservation Date Range For Each Campsite", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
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
                    //modifier = Modifier.fillMaxWidth()
                )
            }
            // Waitlist Capacity
            Column (modifier = Modifier.fillMaxWidth()) {
                Text("Capacity of waitlist (optional)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = state.waitlistCapacity,
                    onValueChange = viewModel::onWaitlistCapacityChange,
                    placeholder = { Text("Enter Waitlist Maximum") },
                    //modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SharedLotteryToggle(state, viewModel)

        MinimalDropdownMenu(viewModel, selected = state.lotteryStage)
        if (state.lotteryStage=="DRAWN") {
            Text(
                text = "Cannot start a lottery in the DRAWN stage. Create an OPEN lottery first.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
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
                text = "Failed to save Lottery. Please try again.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Button(
            onClick = {
                if (state.lotteryStage!="DRAWN") {
                    viewModel.save()
                }
            },
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isSaving) "Saving..." else "Submit")
        }
    }
}


/**
 * Checkbox for sharing a lottery with other campsite owners (US 02.04.08). Other owners can add
 * their campsites while it is a DRAFT; it can't be unticked once they have.
 *
 * @param state the lottery form state
 * @param viewModel view model that stores the choice
 */
@Composable
internal fun SharedLotteryToggle(state: LotteryFormUiState, viewModel: LotteryFormViewModel) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Checkbox(
            checked = state.shared,
            onCheckedChange = viewModel::onSharedChange,
            enabled = state.coOwners.isEmpty() && (state.shared || viewModel.canTurnOnSharing()),
        )
        Column {
            Text("Share with other owners", style = MaterialTheme.typography.labelLarge)
            Text(
                text = if (!state.shared && !viewModel.canTurnOnSharing()) {
                    "Only a DRAFT lottery can be shared, since other owners can't join once it's open."
                } else if (viewModel.isNewlyShared()) {
                    "It will be saved as a DRAFT so other owners can add their campsites. " +
                        "Open it from Edit Lottery when they're done."
                } else if (state.coOwners.isEmpty()) {
                    "Other owners can add their campsites while this lottery is a DRAFT."
                } else {
                    "Other owners have added campsites, so this lottery stays shared."
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Dropdown for picking a lottery's stage. Only offers [LotteryFormViewModel.stageOptions], so a
 * new shared lottery can only start as a DRAFT (US 02.04.08).
 *
 * @param viewModel view model that stores the chosen stage
 * @param lotteryStage the stage to show first when editing, or null for "Select Option"
 * @param selected the stage currently in the form; when it changes (for example, sharing sets it
 * to DRAFT) the dropdown shows it. Blank leaves the text alone.
 */
@Composable
fun MinimalDropdownMenu(
    viewModel: LotteryFormViewModel,
    lotteryStage: MutableState<String>? = null,
    selected: String = "",
) {
    var expanded by remember { mutableStateOf(false) }
    var initialText = "Select Option"
    if (lotteryStage != null) {
        initialText = lotteryStage.value
    }
    val textFieldState = rememberTextFieldState(initialText)
    LaunchedEffect(selected) {
        if (selected.isNotBlank()) textFieldState.setTextAndPlaceCursorAtEnd(selected)
    }

    val options: List<String> = viewModel.stageOptions()
    val checkedIndex = options.indexOf(textFieldState.text.toString())
    Box(
        modifier = Modifier
            .padding(16.dp)
    ) {
        ExposedDropdownMenuBox (
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            TextField(
                // The `menuAnchor` modifier must be passed to the text field to handle
                // expanding/collapsing the menu on click. A read-only text field has
                // the anchor type `PrimaryNotEditable`.
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                state = textFieldState,
                readOnly = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                label = { Text("Lottery Status") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.textFieldColors(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MenuDefaults.groupStandardContainerColor,
                shape = MenuDefaults.standaloneGroupShape,
            ) {
                val optionCount = options.size
                options.forEachIndexed { index, option ->
                    SelectableDropdownMenuItem(
                        shapes = MenuDefaults.itemShape(index, optionCount),
                        text = { Text(option, style = MaterialTheme.typography.bodyLarge) },
                        selected = index == checkedIndex,
                        onClick = {
                            textFieldState.setTextAndPlaceCursorAtEnd(option)
                            expanded = false
                            viewModel.onStageChange(option)
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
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
        LotteryError.INVALID_WAITING_LIST -> "Waiting list must be valid."
        LotteryError.NO_OWNER_ID -> "Owner must be identified."
        LotteryError.SHARED_MUST_START_AS_DRAFT -> "A newly shared lottery must be saved as a DRAFT first, so other owners can add their campsites. Open it from Edit Lottery afterwards."
    }
}

private fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate() //Currently uses UTC, not sure if this needs to be changed