package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.ui.popBackSafely
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.CampsiteError
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.components.loadJpegBytes
import com.campsitereservationapp.ui.components.rememberImageBitmap
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampWhite
import kotlinx.coroutines.launch

/**
 * Screen for registering a campsite with a two-step form flow and image selection (US 02.01.01, US 02.01.02).
 *
 * **Purpose:** allows campsite owners to enter primary details (Name, Location, Description, Capacity)
 * on Step 1, and optional details (Image selection via Photo Picker, Tags) on Step 2.
 *
 * **Design rationale:** collects state from [CampsiteFormViewModel] and shows the fields
 * across two steps ("Continue" to proceed, "Skip" or "Register" to save), with validation errors
 * under the form, and goes back automatically once saved. Styled like the lottery forms: grey
 * cards ([LotterySection]) holding white boxes ([CampsiteTextField], [PosterPicker]). Back on
 * step 2 returns to step 1 so nothing typed is lost.
 *
 * **Outstanding issues:** None.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to return to the previous screen on completion
 * @param viewModel view model managing form UI state and save logic
 */
@Composable
fun RegisterCampsiteScreen(
    navController: NavController,
    viewModel: CampsiteFormViewModel = viewModel(factory = CampsiteFormViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            navController.popBackStack()
        }
    }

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

    val goBack = {
        if (currentStep == 2) currentStep = 1 else navController.popBackSafely()
    }
    // Back on step 2 returns to step 1 instead of throwing the whole form away.
    BackHandler(enabled = currentStep == 2) { currentStep = 1 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Register Campsite",
            onBack = { goBack() },
            subtitle = if (currentStep == 1) "Step 1 of 2: the basics" else "Step 2 of 2: optional extras",
        )

        if (currentStep == 1) {
            LotterySection("Details", AppIcons.Campsite) {
                CampsiteTextField(
                    label = "Name",
                    value = state.name,
                    onValueChange = {
                        step1Error = null
                        viewModel.onNameChange(it)
                    },
                    placeholder = "e.g. Pine Ridge",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CampsiteTextField(
                    label = "Location",
                    value = state.location,
                    onValueChange = {
                        step1Error = null
                        viewModel.onLocationChange(it)
                    },
                    placeholder = "e.g. Jasper, Alberta",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CampsiteTextField(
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
                CampsiteTextField(
                    label = "Description and amenities",
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    placeholder = "Fire pits, showers, lake access...",
                    minLines = 3,
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Rules and policies (US 02.11.01)
                CampsiteTextField(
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
        } else {
            LotterySection("Poster", AppIcons.AddPhoto) {
                PosterPicker(
                    poster = imageBitmap,
                    onPick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
                if (imageBitmap != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    IconActionButton(
                        text = "Remove photo",
                        icon = AppIcons.Delete,
                        onClick = viewModel::onPosterImageRemoved,
                        color = CampRed,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LotterySection("Tags", AppIcons.ListView) {
                CampsiteTextField(
                    label = "Tags, separated by commas",
                    value = tagsText,
                    onValueChange = { newTagsText ->
                        tagsText = newTagsText
                        viewModel.onTagsChange(newTagsText.split(",").map { it.trim() })
                    },
                    placeholder = "e.g. lakeside, pets allowed",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            LotteryErrors(
                state.errors.map(::formatCampsiteError) +
                    if (state.saveError) listOf("Failed to save campsite. Please try again.") else emptyList()
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Skipping drops any tags typed so far; a chosen photo is kept.
                IconActionButton(
                    text = "Skip",
                    icon = AppIcons.Forward,
                    onClick = {
                        viewModel.onTagsChange(emptyList())
                        viewModel.save()
                    },
                    color = CampWhite,
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                )
                IconActionButton(
                    text = if (state.isSaving) "Saving..." else "Register",
                    icon = AppIcons.Accept,
                    onClick = { viewModel.save() },
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Converts a [CampsiteError] validation enum value into a user-friendly error message string.
 *
 * @param error the validation error encountered
 * @return human-readable description of the validation rule violation
 */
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
