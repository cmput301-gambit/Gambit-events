package com.campsitereservationapp.ui.messages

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Screen where a campsite owner picks a guest to message (US 02.12.01).
 *
 * **Purpose:** lists the entrants with an active reservation at the
 * owner's campsite, each with their picture, dates and a Message button
 * that opens the conversation. Anyone who isn't the campsite's owner sees
 * a message instead of the list.
 *
 * **Design rationale:** styled like the other owner lists ([ScreenHeader]
 * with the campsite's name, white cards, [ProfileAvatar]s, [IconActionButton]s).
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to go back and open a conversation
 * @param campsiteId the owner's campsite
 * @param viewModel view model holding the guest list
 */
@Composable
fun OwnerGuestsScreen(
    navController: NavController,
    campsiteId: String,
    viewModel: OwnerGuestsViewModel = viewModel(factory = OwnerGuestsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(campsiteId) { viewModel.load(campsiteId) }
    OwnerGuestsContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onMessage = { reservationId -> navController.navigate("Conversation/$reservationId") },
    )
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 * @param onMessage called with a guest's reservation ID when Message is tapped
 */
@Composable
fun OwnerGuestsContent(
    state: OwnerGuestsUiState,
    onBack: () -> Unit,
    onMessage: (reservationId: String) -> Unit,
) {
    val blockedReason = state.blockedReason
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Message Guests",
            onBack = onBack,
            subtitle = state.campsiteName.ifBlank { null },
        )

        when {
            state.isLoading -> Unit
            blockedReason != null || state.guests.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = blockedReason ?: "No one has an upcoming reservation at this campsite yet.",
                    fontSize = 18.sp,
                    color = CampSubtleText,
                    textAlign = TextAlign.Center,
                )
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                items(state.guests, key = { it.reservationId }) { guest ->
                    GuestCard(guest, onMessage = { onMessage(guest.reservationId) })
                }
            }
        }
    }
}

/** One guest: their picture, name and dates, and a Message button. */
@Composable
private fun GuestCard(guest: GuestItem, onMessage: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(imageData = guest.picture, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = guest.guestName,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                DetailLine(AppIcons.Dates, guest.dates)
            }
            Spacer(Modifier.width(8.dp))
            IconActionButton(text = "Message", icon = AppIcons.Message, onClick = onMessage)
        }
    }
}

@Preview(showBackground = true, heightDp = 600)
@Composable
private fun OwnerGuestsPreview() {
    CampsiteReservationAppTheme {
        OwnerGuestsContent(
            state = OwnerGuestsUiState(
                isLoading = false,
                campsiteName = "Pine Ridge",
                guests = listOf(
                    GuestItem("r1", "Priya Shah", "Dec 2 - Dec 4"),
                    GuestItem("r2", "Ali Khan", "Dec 10 - Dec 12"),
                ),
            ),
            onBack = {},
            onMessage = {},
        )
    }
}
