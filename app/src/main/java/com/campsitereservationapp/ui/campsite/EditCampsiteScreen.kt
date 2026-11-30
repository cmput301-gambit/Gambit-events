package com.campsitereservationapp.ui.campsite

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.CampsiteError
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.components.loadJpegBytes
import com.campsitereservationapp.ui.components.rememberImageBitmap
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import kotlinx.coroutines.launch

/**
 * Screen for editing an existing campsite matching the registration flow (US 02.01.03).
 *
 * **Purpose:** allows campsite owners to edit details of an existing campsite using a 2-step flow,
 * or delete it along with its lotteries, reservations and ratings after confirming.
 *
 * **Design rationale:** reuses [CampsiteFormViewModel] via [CampsiteFormViewModel.provideFactory]
 * in editing mode, pre-populating existing values with live image picking capabilities. Uses the
 * standard [ScreenHeader] and the form cards and white fields from LotteryFormParts.kt.
 *
 * **Outstanding issues:** None.
 *
 * @param navController navigation controller used to return on completion
 * @param campsiteId ID of the campsite being edited
 * @param viewModel view model initialized in editing mode
 */
@Composable
fun EditCampsiteScreen(
    navController: NavController,
    campsiteId: String,
    viewModel: CampsiteFormViewModel = viewModel(factory = CampsiteFormViewModel.provideFactory(campsiteId))
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isSaved, state.isDeleted) {
        if (state.isSaved || state.isDeleted) {
            navController.popBackStack()
        }
    }

    var confirmDelete by remember { mutableStateOf(false) }

    var currentStep by remember { mutableIntStateOf(1) }
    var tagsText by remember(state.tags) { mutableStateOf(state.tags.joinToString(", ")) }
    var step1Error by remember { mutableStateOf<String?>(null) }

    val imageBitmap = rememberImageBitmap(state.posterImage)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // The photo is shrunk and read right away, so no long-lived URI permission is needed.
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                loadJpegBytes(context, uri)?.let { viewModel.onPosterImagePicked(it) }
            }
        }
    }

    val goBack: () -> Unit = {
        if (currentStep == 2) {
            currentStep = 1
        } else {
            navController.popBackStack()
        }
    }
    val pickPhoto: () -> Unit = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeader(
            title = "Edit Campsite",
            onBack = { goBack() },
            subtitle = if (currentStep == 1) "Step 1 of 2: the basics" else "Step 2 of 2: optional extras",
        )

        if (state.isLoading) {
            LotteryHint("Loading campsite details...")
        } else if (state.loadError) {
            LotteryErrors(listOf("Failed to load campsite details."))
        } else if (currentStep == 1) {
            LotterySection("Details", AppIcons.Campsite) {
                FormTextField(
                    label = "Name",
                    value = state.name,
                    onValueChange = {
                        step1Error = null
                        viewModel.onNameChange(it)
                    },
                    placeholder = "e.g. Pine Ridge",
                )
                Spacer(modifier = Modifier.height(12.dp))
                FormTextField(
                    label = "Location",
                    value = state.location,
                    onValueChange = {
                        step1Error = null
                        viewModel.onLocationChange(it)
                    },
                    placeholder = "e.g. Jasper, Alberta",
                )
                Spacer(modifier = Modifier.height(12.dp))
                FormTextField(
                    label = "Maximum capacity",
                    value = state.capacity,
                    onValueChange = {
                        step1Error = null
                        viewModel.onCapacityChange(it)
                    },
                    placeholder = "How many people can stay",
                    keyboardType = KeyboardType.Number,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            LotterySection("About", AppIcons.Info) {
                FormTextField(
                    label = "Description and amenities",
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    placeholder = "Fire pits, showers, lake access...",
                    minLines = 3,
                )
                Spacer(modifier = Modifier.height(12.dp))
                // Rules and policies (US 02.11.01)
                FormTextField(
                    label = "Rules and policies (optional)",
                    value = state.rules,
                    onValueChange = viewModel::onRulesChange,
                    placeholder = "Quiet hours, pets, campfires...",
                    minLines = 3,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            LotteryErrors(listOfNotNull(step1Error))
            Spacer(modifier = Modifier.height(8.dp))

            IconActionButton(
                text = "Continue",
                icon = AppIcons.Forward,
                onClick = {
                    val parsedCap = state.capacity.toIntOrNull()
                    if (state.name.isBlank()) {
                        step1Error = "Please enter a campsite name."
                    } else if (parsedCap == null || parsedCap <= 0) {
                        step1Error = "Please enter a valid positive capacity number."
                    } else {
                        step1Error = null
                        currentStep = 2
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Owner deletes this campsite and everything tied to it (lotteries,
            // reservations, ratings, poster) through CascadeDeleter.
            if (state.deleteError) {
                LotteryErrors(listOf("Failed to delete campsite. Please try again."))
                Spacer(modifier = Modifier.height(8.dp))
            }
            IconActionButton(
                text = if (state.isDeleting) "Deleting..." else "Delete Campsite",
                icon = AppIcons.Delete,
                onClick = { confirmDelete = true },
                color = CampRed,
                enabled = !state.isDeleting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            )
        } else {
            LotterySection("Poster", AppIcons.AddPhoto) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (imageBitmap != null) 180.dp else 120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CampWhite)
                        .clickable { pickPhoto() },
                    contentAlignment = Alignment.Center
                ) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Selected campsite image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(AppIcons.AddPhoto, contentDescription = null, tint = CampPrimary, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Tap to add a photo", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = CampText)
                            Text("Shown on your campsite's card", fontSize = 12.sp, color = CampSubtleText)
                        }
                    }
                }
                if (imageBitmap != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = { viewModel.onPosterImageRemoved() }) {
                        Icon(AppIcons.Delete, contentDescription = null, tint = CampRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove photo", color = CampRed)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            LotterySection("Tags", AppIcons.Lottery) {
                FormTextField(
                    label = "Tags, separated by commas",
                    value = tagsText,
                    onValueChange = { newTagsText ->
                        tagsText = newTagsText
                        val tagsList = newTagsText.split(",").map { it.trim() }
                        viewModel.onTagsChange(tagsList)
                    },
                    placeholder = "e.g. lakeside, pets allowed",
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            LotteryErrors(
                state.errors.map(::formatCampsiteError) +
                    if (state.saveError) listOf("Failed to save changes. Please try again.") else emptyList()
            )
            Spacer(modifier = Modifier.height(8.dp))

            IconActionButton(
                text = "Skip",
                icon = AppIcons.Forward,
                onClick = {
                    viewModel.onTagsChange(emptyList())
                    viewModel.save()
                },
                color = CampTertiary,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            IconActionButton(
                text = if (state.isSaving) "Saving..." else "Save",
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

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete campsite?") },
            text = {
                Text(
                    "This permanently deletes ${state.name.ifBlank { "this campsite" }} along with its " +
                        "lotteries, reservations, messages, ratings and poster. This can't be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteCampsite()
                }) { Text("Delete", color = CampRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

private fun formatCampsiteError(error: CampsiteError): String {
    return when (error) {
        CampsiteError.BLANK_NAME -> "Name cannot be empty."
        CampsiteError.BLANK_OWNER -> "Owner ID cannot be empty."
        CampsiteError.NON_POSITIVE_CAPACITY -> "Maximum capacity must be greater than 0."
        CampsiteError.CAPACITY_NOT_A_NUMBER -> "Maximum capacity must be a valid number."
        CampsiteError.INVALID_LATITUDE -> "Latitude coordinate is invalid."
        CampsiteError.INVALID_LONGITUDE -> "Longitude coordinate is invalid."
        CampsiteError.BLANK_TAG -> "Tags cannot contain blank items."
        CampsiteError.INVALID_AVAILABILITY -> "Availability dates are invalid."
    }
}
