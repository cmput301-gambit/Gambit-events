package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.LotteryError
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampTertiary
import java.time.LocalDate
import java.time.temporal.ChronoUnit


/**
 * Screen for editing a lottery's campsites selection (US 02.04.02).
 *
 * **Purpose:** allows campsite owners to see which campsites are currently selected for a lottery
 * and allows them to add or remove campsites (minimum of 1 campsite, campsites cannot have more than
 * one lottery but one lottery may have more than one campsite.)
 *
 * **Design rationale:** collects state from [LotteryFormViewModel] and shows each campsite as a
 * card ([CampsiteRow]) under the standard [ScreenHeader], like the create-lottery chooser. Moves
 * on to Edit Lottery once the selection is saved.
 *
 * **Outstanding issues:**
 *
 * @param navController navigation controller used to return to the previous screen on completion
 * @param viewModel view model managing form UI state and save logic
 */
@Composable
fun OwnerEditLotteryCampsiteSelectionScreen(
    navController: NavController,
    lotteryId: String,
    viewModel: LotteryFormViewModel = viewModel(factory = LotteryFormViewModel.provideFactory(lotteryId))
) {
    val state by viewModel.uiState.collectAsState()
    val campsites = remember { mutableStateListOf<Campsite>()}

    val campsiteLotteryDict: MutableMap<String, List<Boolean>> = remember { mutableStateMapOf() }
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            navController.navigate("EditLottery/${lotteryId}")
        }
    }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            campsites.addAll(viewModel.getCampsites())
            campsites.forEach { campsite ->
                //viewModel.startingCampsiteIds.add(campsite.id)
                // Creates a map when the campsites are loaded with the campsite's id as the key it creates
                // a bool list which contains whether the campsite has a lottery (to prevent overriding)
                // and whether the campsite id is in the current lottery provided to the viewModel.
                campsiteLotteryDict[campsite.id] = listOf(
                    viewModel.campsiteHasLottery(campsite.id),
                    campsite.id in viewModel.returnCampsiteIds()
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
            title = "Lottery Campsites",
            onBack = { navController.popBackSafely() },
            subtitle = "Tick the campsites this lottery should include",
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
                if (campsites.isNotEmpty()) {
                    viewModel.save()
                    // overrides the registration period and reservation period when they error in saving.
                    if (viewModel.getErrors().contains(LotteryError.REGISTRATION_PERIOD_IN_PAST)) {
                        val registrationStart: LocalDate = state.registrationPeriod.start
                        viewModel.onRegistrationPeriodChange(DateRange(registrationStart, LocalDate.now()))

                        val reservationStart: LocalDate = state.reservationPeriod.start
                        if (reservationStart.isBefore(LocalDate.now())) {
                            val reservationPeriod = ChronoUnit.DAYS.between(reservationStart, state.reservationPeriod.start)
                            viewModel.onReservationPeriodChange(
                                DateRange(LocalDate.now().plusDays(1),
                                    LocalDate.now().plusDays(reservationPeriod+1)))
                        }
                        viewModel.save()
                    }
                }
            },
            color = if (campsites.isNotEmpty()) CampPrimary else CampTertiary,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
