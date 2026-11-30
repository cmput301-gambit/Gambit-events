package com.campsitereservationapp.ui.owner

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampCream
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Screen where a campsite owner sees the notifications they sent to their
 * lotteries' waiting lists (US 02.10.02).
 *
 * **Purpose:** lists one card per send, newest first, with the lottery's
 * campsites, the message, how many entrants it went to and when it was sent.
 *
 * **Design rationale:** styled like the admin Notification Log
 * ([ScreenHeader], white cards, the message in a cream box) so owners and
 * admins read sent messages the same way.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to go back
 * @param viewModel view model holding the screen state
 */
@Composable
fun SentNotificationsScreen(
    navController: NavController,
    viewModel: SentNotificationsViewModel = viewModel(factory = SentNotificationsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    SentNotificationsContent(state = state, onBack = { navController.popBackSafely() })
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 */
@Composable
fun SentNotificationsContent(state: SentNotificationsUiState, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Sent Notifications",
            onBack = onBack,
            subtitle = when (state.sends.size) {
                0 -> null
                1 -> "1 message sent"
                else -> "${state.sends.size} messages sent"
            },
        )

        when {
            state.isLoading -> Unit
            state.sends.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("You haven't sent any notifications yet.", fontSize = 18.sp, color = CampSubtleText)
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                items(state.sends, key = { it.batchId }) { send -> SentCard(send) }
            }
        }
    }
}

private val sentAtFormat = DateTimeFormatter.ofPattern("MMM d, yyyy, h:mm a")

/**
 * One sent message: where it went, what it said, and when.
 *
 * @param send the send to show
 */
@Composable
private fun SentCard(send: SentNotification) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = send.campsiteNames,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    modifier = Modifier.weight(1f),
                )
                if (send.lotteryDeleted) {
                    Spacer(Modifier.width(8.dp))
                    Pill(text = "Lottery deleted", color = CampTertiary)
                }
            }

            Spacer(Modifier.height(10.dp))

            // The message itself, in a lighter box.
            Text(
                text = send.message.ifBlank { "(no message text)" },
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = CampText,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CampCream, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            )

            Spacer(Modifier.height(10.dp))
            val entrants = if (send.recipientCount == 1) "1 entrant" else "${send.recipientCount} entrants"
            DetailLine(AppIcons.Guests, "Sent to $entrants")
            DetailLine(AppIcons.Dates, send.sentAt.format(sentAtFormat))
        }
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun SentNotificationsPreview() {
    CampsiteReservationAppTheme {
        SentNotificationsContent(
            state = SentNotificationsUiState(
                sends = listOf(
                    SentNotification(
                        batchId = "b1",
                        message = "Reminder: registration closes Friday at midnight.",
                        campsiteNames = "Pine Ridge, Aspen Hollow",
                        recipientCount = 12,
                        sentAt = LocalDateTime.of(2026, 11, 28, 18, 30),
                    ),
                    SentNotification(
                        batchId = "b2",
                        message = "The lake trail is closed this week.",
                        campsiteNames = "Elk Island",
                        recipientCount = 1,
                        sentAt = LocalDateTime.of(2026, 11, 20, 9, 5),
                        lotteryDeleted = true,
                    ),
                ),
                isLoading = false,
            ),
            onBack = {},
        )
    }
}
