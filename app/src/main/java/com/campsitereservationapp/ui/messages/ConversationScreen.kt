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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.BackLogoBar
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Screen for the messages about one reservation (US 02.12.01, 01.14.01).
 *
 * **Purpose:** shows the conversation between a campsite owner and the
 * entrant who reserved, oldest first, with a box to send a new message.
 * Anyone who isn't part of the reservation sees why instead.
 *
 * **Design rationale:** laid out like a chat app so most of the screen is
 * messages: a compact header with the other person's picture, name and the
 * campsite, green bubbles for the user's own messages and white ones for
 * the other person's, and a message box with a round send button that moves
 * up with the keyboard.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to go back
 * @param reservationId the reservation the conversation is about
 * @param viewModel view model holding the conversation state
 */
@Composable
fun ConversationScreen(
    navController: NavController,
    reservationId: String,
    viewModel: ConversationViewModel = viewModel(factory = ConversationViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(reservationId) { viewModel.load(reservationId) }
    ConversationContent(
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
 * @param onSend called when the send button is tapped
 */
@Composable
fun ConversationContent(
    state: ConversationUiState,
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
            .navigationBarsPadding()
            .imePadding()
    ) {
        BackLogoBar(onBack = onBack)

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
                // Who the user is talking to, and about which campsite.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 12.dp),
                ) {
                    ProfileAvatar(imageData = state.otherPartyPicture, size = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = state.otherPartyName,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = CampPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(state.campsiteName, fontSize = 14.sp, color = CampSubtleText)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    if (state.messages.isEmpty()) {
                        item {
                            Text(
                                text = "No messages yet. Say hello!",
                                fontSize = 16.sp,
                                color = CampSubtleText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp),
                            )
                        }
                    }
                    items(state.messages, key = { it.id }) { message ->
                        MessageBubble(message)
                    }
                }

                state.error?.let { error ->
                    Text(error, color = CampRed, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
                }

                MessageInput(
                    draft = state.draft,
                    canSend = state.canSend,
                    onDraftChanged = onDraftChanged,
                    onSend = onSend,
                )
            }
        }
    }
}

/**
 * The message box and the round send button under the conversation.
 *
 * @param draft the message being typed
 * @param canSend whether the send button can be tapped
 * @param onDraftChanged called with the new text
 * @param onSend called when the send button is tapped
 */
@Composable
private fun MessageInput(
    draft: String,
    canSend: Boolean,
    onDraftChanged: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChanged,
            placeholder = { Text("Write a message", fontSize = 15.sp) },
            maxLines = 4,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CampWhite,
                unfocusedContainerColor = CampWhite,
                focusedBorderColor = CampPrimary,
                unfocusedBorderColor = CampWhite,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onSend,
            enabled = canSend,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = CampPrimary,
                contentColor = CampWhite,
                disabledContainerColor = CampTertiary,
                disabledContentColor = CampWhite,
            ),
            modifier = Modifier.size(52.dp),
        ) {
            Icon(AppIcons.Send, contentDescription = "Send")
        }
    }
}

/**
 * One message: on the right in green if the user sent it, on the left in
 * white if they received it.
 *
 * @param message the message to show
 */
@Composable
private fun MessageBubble(message: ConversationMessage) {
    val mine = message.isMine
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = if (mine) CampPrimary else CampWhite,
                        // The corner nearest the sender is squared off, like a speech bubble's tail.
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (mine) 18.dp else 4.dp,
                            bottomEnd = if (mine) 4.dp else 18.dp,
                        ),
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(message.text, fontSize = 15.sp, color = if (mine) CampWhite else CampText)
            }
            Spacer(Modifier.height(2.dp))
            Text(message.sentAt, fontSize = 11.sp, color = CampSubtleText)
        }
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun ConversationPreview() {
    CampsiteReservationAppTheme {
        ConversationContent(
            state = ConversationUiState(
                isLoading = false,
                campsiteName = "Pine Ridge",
                otherPartyName = "Priya Shah",
                messages = listOf(
                    ConversationMessage("m1", "Hi! Is there firewood at the site?", "2026-11-24 20:45", isMine = false),
                    ConversationMessage("m2", "Yes, there's a stack by the fire pit.", "2026-11-24 21:02", isMine = true),
                ),
            ),
            onBack = {},
            onDraftChanged = {},
            onSend = {},
        )
    }
}
