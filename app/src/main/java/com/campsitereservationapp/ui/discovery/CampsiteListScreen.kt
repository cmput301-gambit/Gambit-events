package com.campsitereservationapp.ui.discovery

import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.camera.view.PreviewView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import java.time.LocalDate
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.QrScanner
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.roundToInt

/**
 * A temporary test screen. Feel free to replace. You can use it as an example for wiring the viewModel to the screen
 */
@Composable
fun CampsiteListScreen(
    navController: NavController,
    viewModel: CampsiteListViewModel = viewModel(factory = CampsiteListViewModel.Factory),
) {
    val qrScanner = QrScanner()
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val failedQRScan = remember {mutableStateOf(false)}
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        capturedBitmap = bitmap
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var displayFilters by remember { mutableStateOf(false) }

    //Checking if the row is
    val searchBarInteraction = remember { MutableInteractionSource() }
    val searchFieldInteraction = remember { MutableInteractionSource() }
    val searchBarHovered by searchBarInteraction.collectIsHoveredAsState()
    val searchFieldFocused by searchFieldInteraction.collectIsFocusedAsState()
    var showDatePicker by remember {mutableStateOf(false)}

    val showFiltersButton = searchBarHovered || searchFieldFocused || displayFilters

    val qrInput: MutableState<String?> = remember {mutableStateOf<String?>(null)}
    LaunchedEffect(state.scannedCampsiteExists) {
        Log.d("qrcode", "scannedCampsite Compose updated")
        if (state.scannedCampsiteExists == true) {
            Log.d("qrcode", "campsite FOUND, NAVIGATING")
            navController.navigate("EntrantCampsiteDetails/${qrInput.value}")
        }
    }
    Column(
        Modifier.padding(16.dp)
    ) {
        Spacer(modifier = Modifier.padding(vertical = 16.dp))
        /* Search Bar and Filters */
            //Temporary back button
            Text("Back",
                modifier = Modifier
                    .clickable(onClick =
                        {
                            navController.popBackStack()
                        }
                    )
            )
            Row () {
                /* Search bar */
                TextField(
                    value = state.campsiteFilter.searchText,
                    onValueChange = viewModel::onFilterName,
                    placeholder = { Text("Search") },
                    interactionSource = searchFieldInteraction
                )
                PreviewView(LocalContext.current)

                Button(
                    onClick = {
                        cameraLauncher.launch()
                    }
                ) {
                    Text("Scan QR Code")
                    capturedBitmap?.let { bitmap ->
                        qrScanner.scanQrFromBitmap(bitmap,
                            {
                                if (it.isNotEmpty()) {
                                    qrInput.value = it.first()
                                    viewModel.campsiteExistsById(it.first())
                                    Log.d("qrcode", "qr input: ${it.first()}")
                                }
                                if (it.isNotEmpty() && state.scannedCampsiteExists == true) {
                                    Log.d("qrcode","CAMPSITE FOUND")
                                    failedQRScan.value = false
                                    //navController.navigate("EntrantCampsiteDetails/${it}")
                                } else {
                                    Log.d("qrcode","CAMPSITE NOT FOUND")
                                    failedQRScan.value = false
                                }

                            },
                            {
                                Log.d("qrcode","QR CODE FAILED")
                                failedQRScan.value=true
                            })
                    }
                }
            }

            /* Filters Enable Button */
            if(showFiltersButton){
                TextButton(
                    onClick = {
                        displayFilters = !displayFilters
                    }
                ) {
                    Text("Filters")
                }
        }
        if (viewModel.scannedCampsiteExists == false) {
            Text("Scanned QR code returned invalid campsite")
        }
        if (failedQRScan.value) {
            Text("No QR code detected, please try again.")
        }


        /*Filters menu*/
        if(displayFilters){
            /*Guest Capacity Field*/
            Row(){
                Text("Guest Capacity")
                Text(state.campsiteFilter.occupancyText)
                Slider(
                    value = state.campsiteFilter.occupancy.toFloat(),
                    onValueChange = { viewModel.onFilterOccupancy(it.roundToInt().toString()) },
                    valueRange = 0f..20f, //TODO: Confirm the upper bound of this field somehow.
                    steps = 19 //TODO: Step count also relies on valueRange - 1, thus same problem as above.
                )
            }
            /*Location Field*/
            Row(){
                Text("Location")
                TextField(
                    value = state.campsiteFilter.location,
                    onValueChange = viewModel::onFilterLocation
                )
            }
            TextButton( onClick = { showDatePicker = true} ){
                Text(state.campsiteFilter.dateRange?.let { "${it.start} to ${it.finish}" } ?: "Any Dates")
            }
            /*Available Dates*/
            if(showDatePicker){
                DateFilterMenu(
                    onConfirm = viewModel::onFilterDateRange,
                    onDismiss = { showDatePicker = false }
                )
            }
        }

        LazyColumn {
            items(state.campsites, key = { it.id }) { campsite ->
                CampsiteSummaryCard(
                    campsite = campsite,
                    rating = state.campsiteRatings[campsite.id],
                    onClickDetails = {
                        navController.navigate("EntrantCampsiteDetails/${campsite.id}")
                    },
                )
            }
        }

    }
}

@Composable
fun CampsiteSummaryCard(
    campsite: Campsite,
    rating: Float?,
    onClickDetails: () -> Unit
) {
    val name: String = campsite.name
    val location: String = campsite.location
    val capacity: String = campsite.capacity.toString()
    Card(Modifier.padding(16.dp)){
        Text(name)
        //Image of campsite
        Row(){
            Column() {
                //Image of stars
                Text(location)
                Text("Capacity: $capacity")
                if (rating != null) Text(rating.toString()) //Rating goes here
            }
            Button(
                onClick = onClickDetails
            ) {
                Text("Details")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFilterMenu(
    onConfirm: (LocalDate?, LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDateRangePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onConfirm(
                    pickerState.selectedStartDateMillis?.toLocalDate(),
                    pickerState.selectedEndDateMillis?.toLocalDate(),
                )
                onDismiss()
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DateRangePicker(state = pickerState)
    }
}
fun qrResult(output: List<String>) {
    Log.d("output", output.toString())
}
fun qrError(output: Exception) {
    Log.d("output", output.toString())
}


private fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate() //Currently uses UTC, not sure if this needs to be changed