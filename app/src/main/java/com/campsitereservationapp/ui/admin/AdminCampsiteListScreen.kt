package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/**
 * Screen displaying the full list of campsites for admin management (US 03.04.01, 03.01.01).
 *
 * **Purpose:** allows administrators to view all campsites in the app, view details,
 * and remove any campsite after confirming in a popup.
 *
 * **Design rationale:** uses the shared [ScreenHeader] and theme colours like the
 * other admin screens. Each card shows the campsite's summary with "View More" and
 * "Remove" buttons bound to [AdminCampsiteListViewModel]. Removing asks for
 * confirmation first, since it also deletes the campsite's lotteries, reservations
 * and ratings, and can't be undone.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model managing live campsite list state and removal
 */
@Composable
fun AdminCampsiteListScreen(
    navController: NavController,
    viewModel: AdminCampsiteListViewModel = viewModel(factory = AdminCampsiteListViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Campsites",
            onBack = { navController.popBackSafely() },
            subtitle = when {
                state.isLoading -> "Loading..."
                state.campsites.size == 1 -> "1 campsite"
                else -> "${state.campsites.size} campsites"
            },
        )

        if (state.campsites.isEmpty() && !state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No campsites found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampSubtleText
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.campsites, key = { it.id }) { campsite ->
                    AdminCampsiteCard(
                        campsite = campsite,
                        onViewMore = {
                            navController.navigate("AdminCampsiteDetails/${campsite.id}")
                        },
                        onRemove = {
                            viewModel.requestRemoval(campsite)
                        }
                    )
                }
            }
        }
    }

    state.campsitePendingRemoval?.let { campsite ->
        AlertDialog(
            onDismissRequest = viewModel::cancelRemoval,
            title = { Text("Remove campsite?") },
            text = {
                Text("This will permanently delete ${campsite.name} along with its lotteries, reservations and ratings. This can't be undone.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRemoval) {
                    Text("Remove", color = CampRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRemoval) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * Card displaying campsite summary information with View More and Remove buttons.
 *
 * @param campsite the campsite to show
 * @param onViewMore callback when "View More" is clicked
 * @param onRemove callback when "Remove" is clicked
 */
@Composable
private fun AdminCampsiteCard(
    campsite: Campsite,
    onViewMore: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = campsite.name,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (campsite.location.isNotBlank()) {
                DetailLine(AppIcons.Location, campsite.location)
            }
            DetailLine(
                AppIcons.Capacity,
                if (campsite.capacity == 1) "Fits 1 person" else "Fits ${campsite.capacity} people"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                IconActionButton(
                    text = "View More",
                    icon = AppIcons.Info,
                    onClick = onViewMore,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconActionButton(
                    text = "Remove",
                    icon = AppIcons.Delete,
                    onClick = onRemove,
                    color = CampRed,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
