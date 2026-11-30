package com.campsitereservationapp.ui.reservations

import com.campsitereservationapp.ui.popBackSafely
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.campsitereservationapp.ui.components.CircleActionButton
import com.campsitereservationapp.ui.components.RejectRed
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampTertiary
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.ui.discovery.DateFilterMenu
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.campsite.LotteryErrors
import com.campsitereservationapp.ui.campsite.LotteryHint
import com.campsitereservationapp.ui.campsite.LotterySection
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampText

/**
 * Screen where a lottery winner sees the free dates and reserves some
 * (US 01.04.01, 01.05.01).
 *
 * **Purpose:** shows the campsite name and its free date ranges, lets the
 * user pick check-in and check-out in a date range picker, and shows a
 * confirmation once reserved: the campsite details, the booked dates, and
 * when the reservation was made. Anyone who can't reserve sees why instead
 * of the form. Before reserving, the entrant must tick "Read & Agree to Rules
 * and Policy" on the confirmation card (mockup M34, US 02.11.01).
 *
 * **Design rationale:** uses the standard [ScreenHeader] and the form cards shared with the
 * lottery screens, so it looks like the rest of the app.
 *
 * **Outstanding issues:** the picker lets you select days outside the free ranges, and picking
 * one shows an error.
 *
 * @param navController navigation controller used to go back
 * @param lotteryId the lottery the user won
 * @param viewModel view model holding the reserve state
 */
@Composable
fun ReserveScreen(
    navController: NavController,
    lotteryId: String,
    viewModel: ReserveViewModel = viewModel(factory = ReserveViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val campsitesAvailable = remember { mutableStateListOf<Campsite>()}
    val isLoaded = remember { mutableStateOf(false)}
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            isLoaded.value = true
            campsitesAvailable.addAll(viewModel.campsites.value.orEmpty())
        } else {
            viewModel.load(lotteryId)
        }

    }

    val confirmation = state.confirmation
    val blockedReason = state.blockedReason

    //Sending CSV code
    val context = LocalContext.current //context for writing CSV

    //Creating launcher for making csv
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if(uri != null){
            viewModel.sendCSV(context, uri)
        }else{
            Log.d("Csv", "Failed to get uri.")
        }
    }

    LaunchedEffect(state.csvRequested) {
        if (state.csvRequested) {
            launcher.launch("reservation.csv")
            viewModel.onCsvLaunched()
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
            title = "Reserve Your Dates",
            onBack = { navController.popBackSafely() },
            subtitle = state.campsiteName.ifBlank { null },
        )
        if (campsitesAvailable.count() > 1 && isLoaded.value) {
            LotterySection("Choose your campsite", AppIcons.Campsite) {
                val (selectedOption, onOptionSelected) = remember {
                    mutableStateOf(
                        campsitesAvailable[0].id
                    )
                }
                LaunchedEffect(selectedOption) {
                    viewModel.onCampsiteChange(selectedOption)
                }
                // Note that Modifier.selectableGroup() is essential to ensure correct accessibility behavior
                Column(Modifier.selectableGroup()) {
                    campsitesAvailable.forEach { text ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .selectable(
                                    selected = (text.id == selectedOption),
                                    onClick = {
                                        onOptionSelected(text.id)
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (text.id == selectedOption),
                                onClick = null, // null recommended for accessibility with screen readers
                                colors = RadioButtonDefaults.colors(selectedColor = CampPrimary),
                            )
                            Text(
                                text = text.name,
                                fontSize = 16.sp,
                                color = CampText,
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        when {
            state.isLoading -> LotteryHint("Loading...")
            confirmation != null -> ConfirmationSection(
                campsiteName = state.campsiteName,
                campsiteLocation = state.campsiteLocation,
                campsiteCapacity = state.campsiteCapacity,
                reservation = confirmation,
                onDone = { navController.popBackSafely() },
            )
            blockedReason != null -> LotteryHint(blockedReason)
            else -> ReserveForm(state, viewModel,
                onReserveClicked = {
                    viewModel.reserve()
                },
                onCancelClicked = { navController.popBackSafely() },
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * The free dates, the date picker button, and the rules confirmation card.
 *
 * @param state what to show
 * @param viewModel receives the picked dates and the Reserve tap
 * @param onReserveClicked callback when the green confirm button is tapped
 * @param onCancelClicked callback when the red cancel button is tapped
 */
@Composable
private fun ReserveForm(
    state: ReserveUiState,
    viewModel: ReserveViewModel,
    onReserveClicked: () -> Unit,
    onCancelClicked: () -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val checkIn = state.checkIn
    val checkOut = state.checkOut

    LotterySection("Free dates", AppIcons.Dates) {
        if (state.freeRanges.isEmpty()) {
            LotteryHint("No free dates left.")
        }
        state.freeRanges.forEach { range -> DetailLine(AppIcons.Dates, "${range.start} to ${range.finish}") }
        Spacer(modifier = Modifier.height(12.dp))
        IconActionButton(
            text = if (checkIn != null && checkOut != null) "$checkIn to $checkOut" else "Choose dates",
            icon = AppIcons.Edit,
            onClick = { showPicker = true },
            color = CampSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (showPicker) {
        DateFilterMenu(
            onConfirm = viewModel::onDatesPicked,
            onDismiss = { showPicker = false },
        )
    }

    state.error?.let { message ->
        Spacer(modifier = Modifier.height(8.dp))
        LotteryErrors(listOf(message))
    }
    Spacer(modifier = Modifier.height(12.dp))

    //CSV Toggle
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            onCheckedChange = viewModel::onToggleReceiveCSV,
            checked = state.sendCSV,
            colors = CheckboxDefaults.colors(checkedColor = CampPrimary),
        )
        Text("I want a downloadable CSV of my reservation.", fontSize = 15.sp, color = CampText)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            onCheckedChange = viewModel::onToggleSendNotification,
            checked = state.sendNotification,
            colors = CheckboxDefaults.colors(checkedColor = CampPrimary),
        )
        // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; reservation/cancellation confirmation notification tick box (US 01.05.02, 01.07.02).
        Text("Send me a notification confirming my reservation.", fontSize = 15.sp, color = CampText)
    }

    Spacer(modifier = Modifier.height(16.dp))
    RulesConfirmationCard(
        entrantName = state.entrantName,
        campsiteCapacity = state.campsiteCapacity,
        rules = state.campsiteRules,
        rulesAccepted = state.rulesAccepted,
        canConfirm = state.canConfirm,
        onRulesAcceptedChange = viewModel::onRulesAcceptedChange,
        onCancel = onCancelClicked,
        onConfirm = onReserveClicked,
    )
}

/**
 * Card where the entrant agrees to the campsite rules and confirms the
 * reservation (mockup M34 marker 1, US 02.11.01).
 *
 * **Purpose:** shows who is reserving and for how many people, a "Read &
 * Agree to Rules and Policy" checkbox whose label opens the rules, and red
 * (cancel) and green (confirm) circle buttons. Confirm stays disabled until
 * the box is ticked.
 *
 * **Design rationale:** stateless; the agreement lives in [ReserveUiState] so
 * the gate is unit-testable in [ReserveViewModel]. Only whether the rules
 * dialog is open is kept here, because it is pure UI.
 *
 * **Outstanding issues:** the mockup's profile picture is left out for now.
 * Party size shows the campsite's capacity, since reservations don't record
 * a guest count yet.
 *
 * @param entrantName the entrant's profile name, or blank if they haven't set one
 * @param campsiteCapacity how many people the campsite holds, as text
 * @param rules the campsite's rules and policies, or blank if none were set
 * @param rulesAccepted whether the checkbox is ticked
 * @param canConfirm whether the green confirm button is enabled
 * @param onRulesAcceptedChange called when the checkbox is ticked or unticked
 * @param onCancel called when the red button is tapped
 * @param onConfirm called when the green button is tapped
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 27, 2026; entrants confirm campsite rules before reserving (US 02.11.01).
 */
@Composable
private fun RulesConfirmationCard(
    entrantName: String,
    campsiteCapacity: String,
    rules: String,
    rulesAccepted: Boolean,
    canConfirm: Boolean,
    onRulesAcceptedChange: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    var showRules by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CampTertiary)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = entrantName.ifBlank { "You" },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        if (campsiteCapacity.isNotBlank()) {
            Text("$campsiteCapacity people", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = rulesAccepted,
                onCheckedChange = onRulesAcceptedChange,
                colors = CheckboxDefaults.colors(checkedColor = CampPrimary),
            )
            Text(
                text = "Read & Agree to Rules and Policy",
                style = MaterialTheme.typography.bodySmall,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { showRules = true },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CircleActionButton(
                icon = Icons.Default.Close,
                contentDescription = "Cancel reservation",
                color = RejectRed,
                enabled = true,
                onClick = onCancel,
            )
            CircleActionButton(
                icon = Icons.Default.Check,
                contentDescription = "Confirm reservation",
                color = CampPrimary,
                enabled = canConfirm,
                onClick = onConfirm,
            )
        }
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = { Text("Rules and Policy") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(rules.ifBlank { "The owner hasn't listed any rules for this campsite." })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRulesAcceptedChange(true)
                    showRules = false
                }) { Text("I Agree") }
            },
            dismissButton = {
                TextButton(onClick = { showRules = false }) { Text("Close") }
            },
        )
    }
}

/**
 * The confirmation shown once a reservation is saved.
 *
 * @param campsiteName the reserved campsite
 * @param campsiteLocation where the campsite is
 * @param campsiteCapacity how many guests the campsite holds
 * @param reservation the saved reservation, including when it was made
 * @param onDone called when the user taps Done
 */
@Composable
private fun ConfirmationSection(
    campsiteName: String,
    campsiteLocation: String,
    campsiteCapacity: String,
    reservation: Reservation,
    onDone: () -> Unit,
) {
    LotterySection("Reservation confirmed", AppIcons.Accept) {
        Text(campsiteName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CampText)
        Spacer(modifier = Modifier.height(4.dp))
        if (campsiteLocation.isNotBlank()) DetailLine(AppIcons.Location, campsiteLocation)
        DetailLine(AppIcons.Capacity, "Capacity: $campsiteCapacity")
        DetailLine(AppIcons.Dates, "${reservation.dates.start} to ${reservation.dates.finish}")
        DetailLine(AppIcons.Info, "Booked at: ${reservation.createdAt.toString().replace('T', ' ')}")
    }
    Spacer(modifier = Modifier.height(16.dp))
    IconActionButton(
        text = "Done",
        icon = AppIcons.Accept,
        onClick = onDone,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    )
}
