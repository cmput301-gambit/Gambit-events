package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText


/**
 * Screen for registering a lottery's campsites (US 02.04.02).
 *
 * **Purpose:** allows campsite owners to enter which campsites to set up a lottery for - allowing
 * them to proceed to a screen which would allow them to create the registration, reservation,
 * winner amounts, start stage, and waitlist capacity.
 *
 * **Design rationale:** collects state from [LotteryFormViewModel], renders
 * text input fields, displays field validation errors inline, and automatically
 * navigates back once the campsite is successfully saved to the repository.
 *
 * **Outstanding issues:**
 *
 * @param navController navigation controller used to return to the previous screen on completion
 * @param viewModel view model managing form UI state and save logic
 */
@Composable
fun OwnerLotteryCampsiteSelectionScreen(
    navController: NavController,
    viewModel: LotteryFormViewModel = viewModel(factory = LotteryFormViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val campsites = remember { mutableStateListOf<Campsite>()}
    val campsiteLotteryDict: MutableMap<String, List<Boolean>> = remember { mutableStateMapOf() }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            navController.popBackStack()
        }
    }


    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            campsites.addAll(viewModel.getCampsites())
            // Creates a map when the campsites are loaded with the campsite's id as the key it creates
            // a bool list which contains whether the campsite has a lottery (to prevent overriding)
            // and whether the campsite id is in the current lottery provided to the viewModel
            campsites.forEach { campsite ->
                campsiteLotteryDict[campsite.id] = listOf(
                    viewModel.campsiteHasLottery(campsite.id),
                    false
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeader(
            title = "New Lottery",
            onBack = { navController.popBackSafely() },
            subtitle = "Which campsites would you like to create a lottery for?",
        )

        if (!state.isLoading && campsites.isEmpty()) {
            LotteryHint("You don't have any campsites yet. Register one from Owner Home first.")
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(campsites) { campsite ->
                CampsiteRow(campsite, viewModel, campsiteLotteryDict)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        IconActionButton(
            text = "Next",
            icon = AppIcons.Forward,
            onClick = {
                navController.navigate("OwnerLotteryDetails")
            },
            color = if (campsites.isNotEmpty()) CampPrimary else CampTertiary,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * One campsite the owner can tick to include in the lottery, on its own card. Shows a red note
 * when the campsite is already in another lottery.
 *
 * @param campsite the campsite to show
 * @param viewModel view model that records which campsites are picked
 * @param campsiteLotteryDict for each campsite ID: whether it already has a lottery, and whether
 * it is in the lottery being edited
 */
@Composable
fun CampsiteRow(campsite: Campsite, viewModel: LotteryFormViewModel, campsiteLotteryDict: Map<String, List<Boolean>>) {
    val checked = remember {  mutableStateOf(campsiteLotteryDict[campsite.id]?.get(1) ?: false)}
    LaunchedEffect(campsiteLotteryDict[campsite.id]?.get(1) != null) {
        checked.value = campsiteLotteryDict[campsite.id]?.get(1) == true

    }
    val lotteryConflict = remember { mutableStateOf(false)}
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Checkbox(
                checked = checked.value,
                onCheckedChange = {
                    checked.value = it
                    if (!it) {
                        viewModel.onCampsitesChangeRemove(campsite.id)
                        lotteryConflict.value = false
                    } else {
                        // Check if campsite is already in a lottery
                        if (campsiteLotteryDict[campsite.id]?.get(0) == false || campsiteLotteryDict[campsite.id]?.get(1) == true) {
                            viewModel.onCampsitesChangeAdd(campsite.id)
                        } else {
                            lotteryConflict.value = true
                        }
                    }
                },
                colors = CheckboxDefaults.colors(checkedColor = CampPrimary),
            )
            Icon(AppIcons.Campsite, contentDescription = null, tint = CampPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(campsite.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = CampText)
                if (lotteryConflict.value && campsiteLotteryDict[campsite.id]?.get(1) == false) {
                    Text(
                        "Cannot select campsite, campsite is already linked to a lottery.",
                        fontSize = 13.sp,
                        color = CampRed,
                    )
                }
            }
        }
    }
}
