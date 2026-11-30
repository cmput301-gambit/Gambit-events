package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.ui.campsite.LotteryErrors
import com.campsitereservationapp.ui.campsite.LotterySection
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampPrimaryLight
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Screen where a campsite owner sends a notification to everyone on one
 * lottery's waiting list (US 02.10.01).
 *
 * **Purpose:** shows who the message goes to, a box for the message with a
 * character counter, and the result of the send. Anyone who doesn't own the
 * lottery sees why instead.
 *
 * **Design rationale:** styled like the other owner forms: a [ScreenHeader]
 * with the lottery's campsites, grey [LotterySection] cards holding white
 * boxes, and a full-width icon button.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to go back
 * @param lotteryId the lottery whose waiting list is messaged
 * @param viewModel view model holding the screen state
 */
@Composable
fun NotifyWaitlistScreen(
    navController: NavController,
    lotteryId: String,
    viewModel: NotifyWaitlistViewModel = viewModel(factory = NotifyWaitlistViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(lotteryId) { viewModel.load(lotteryId) }
    NotifyWaitlistContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onDraftChanged = viewModel::onDraftChanged,
        onSend = viewModel::send,
    )
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 * @param onDraftChanged called with the new message text
 * @param onSend called when Send is tapped
 */
@Composable
fun NotifyWaitlistContent(
    state: NotifyWaitlistUiState,
    onBack: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onSend: () -> Unit,
) {
    val blockedReason = state.blockedReason
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Notify Waitlist",
            onBack = onBack,
            subtitle = state.campsiteNames.ifBlank { null },
        )

        when {
            state.isLoading -> Unit
            blockedReason != null -> Text(
                text = blockedReason,
                fontSize = 18.sp,
                color = CampSubtleText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 80.dp),
            )
            else -> {
                val length = state.draft.trim().length
                val tooLong = length > Notification.MAX_LENGTH

                LotterySection("Message", AppIcons.Message) {
                    DetailLine(
                        AppIcons.Guests,
                        if (state.waitlistCount == 1) "Goes to 1 person on the waitlist"
                        else "Goes to ${state.waitlistCount} people on the waitlist",
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.draft,
                        onValueChange = onDraftChanged,
                        enabled = !state.isSending,
                        placeholder = { Text("Write a message to everyone on the waitlist", fontSize = 14.sp) },
                        isError = tooLong,
                        minLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CampWhite,
                            unfocusedContainerColor = CampWhite,
                            disabledContainerColor = CampWhite,
                            focusedBorderColor = CampPrimary,
                            unfocusedBorderColor = CampWhite,
                            disabledBorderColor = CampWhite,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // Character counter, red once the message is too long.
                    Text(
                        text = "$length/${Notification.MAX_LENGTH}",
                        fontSize = 12.sp,
                        color = if (tooLong) CampRed else CampSubtleText,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))
                LotteryErrors(listOfNotNull(state.error))
                state.result?.let { SentConfirmation(it) }
                Spacer(Modifier.height(8.dp))

                IconActionButton(
                    text = if (state.isSending) "Sending..." else "Send",
                    icon = AppIcons.Send,
                    onClick = onSend,
                    enabled = state.canSend,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** A light green box saying the message went out, e.g. "Sent to 3 entrants." */
@Composable
private fun SentConfirmation(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(CampPrimaryLight, RoundedCornerShape(12.dp))
            .padding(12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CampPrimaryDark)
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun NotifyWaitlistPreview() {
    CampsiteReservationAppTheme {
        NotifyWaitlistContent(
            state = NotifyWaitlistUiState(
                isLoading = false,
                campsiteNames = "Pine Ridge, Aspen Hollow",
                waitlistCount = 12,
                draft = "Reminder: registration closes Friday at midnight.",
                result = "Sent to 12 entrants.",
            ),
            onBack = {},
            onDraftChanged = {},
            onSend = {},
        )
    }
}
