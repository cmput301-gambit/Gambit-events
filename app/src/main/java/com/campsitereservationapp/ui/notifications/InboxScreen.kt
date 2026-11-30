package com.campsitereservationapp.ui.notifications

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.components.notificationTypeColor
import com.campsitereservationapp.ui.components.notificationTypeLabel
import com.campsitereservationapp.ui.messages.ConversationListUiState
import com.campsitereservationapp.ui.messages.ConversationListViewModel
import com.campsitereservationapp.ui.messages.ConversationRow
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * The user's inbox, with two tabs: Messages and Notifications.
 *
 * **Purpose:** Messages lists the user's conversations, one per active
 * booking, with the other person's picture and name, the campsite and the
 * newest message (US 01.14.01, 02.12.01). From the entrant home those are
 * chats with campsite owners; from the owner home, chats with guests.
 * Notifications lists lottery results and owner messages, each tagged with
 * its kind, newest first (US 01.03.01, 01.03.02). Tapping a notification
 * marks it read and, for a win, opens the booking page.
 *
 * **Design rationale:** the Messages tab is a plain list of pictures and
 * names like a messaging app; the Notifications tab uses white cards with
 * coloured [Pill] tags, the same tags as the admin Notification Log. Each tab
 * shows how many unread items it has, so the user knows where to look.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to go back and open conversations and bookings
 * @param asOwner true when opened from the owner home, so Messages shows chats with guests
 * @param inboxViewModel the user's notifications
 * @param conversationsViewModel the user's conversations on this side
 */
@Composable
fun InboxScreen(
    navController: NavController,
    asOwner: Boolean = false,
    inboxViewModel: InboxViewModel = viewModel(factory = InboxViewModel.Factory),
    conversationsViewModel: ConversationListViewModel = viewModel(
        key = "conversations-owner-$asOwner",
        factory = ConversationListViewModel.provideFactory(asOwner),
    ),
) {
    val inbox by inboxViewModel.uiState.collectAsState()
    val conversations by conversationsViewModel.uiState.collectAsState()

    InboxContent(
        inbox = inbox,
        conversations = conversations,
        asOwner = asOwner,
        onBack = { navController.popBackSafely() },
        onOpenConversation = { id -> navController.navigate("Conversation/$id") },
        onNotificationTapped = { notification ->
            inboxViewModel.onNotificationTapped(notification)
            if (notification.type == NotificationType.LOTTERY_WON) {
                navController.navigate("Reserve/${notification.lotteryId}")
            }
        },
    )
}

/**
 * The page itself, without the ViewModels, so it can be previewed.
 *
 * @param inbox the user's notifications
 * @param conversations the user's conversations
 * @param asOwner true on the owner side, which changes the empty-list wording
 * @param onBack called when the back arrow is tapped
 * @param onOpenConversation called with a reservation ID when a conversation is tapped
 * @param onNotificationTapped called when a notification is tapped
 */
@Composable
fun InboxContent(
    inbox: InboxUiState,
    conversations: ConversationListUiState,
    asOwner: Boolean,
    onBack: () -> Unit,
    onOpenConversation: (reservationId: String) -> Unit,
    onNotificationTapped: (Notification) -> Unit,
) {
    var showNotifications by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(title = "Inbox", onBack = onBack)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TabPill("Messages", conversations.unreadCount, selected = !showNotifications) { showNotifications = false }
            TabPill("Notifications", inbox.unreadCount, selected = showNotifications) { showNotifications = true }
        }
        Spacer(Modifier.height(12.dp))

        if (showNotifications) {
            NotificationsTab(inbox.notifications, onNotificationTapped)
        } else {
            MessagesTab(conversations, asOwner, onOpenConversation)
        }
    }
}

/**
 * A rounded tab button with an unread count beside its label.
 *
 * @param label the tab's name
 * @param unread how many unread items the tab has; 0 hides the count
 * @param selected true for the tab being shown
 * @param onClick called when the tab is tapped
 */
@Composable
private fun TabPill(label: String, unread: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(if (selected) CampPrimary else CampWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) CampWhite else CampText,
        )
        if (unread > 0) {
            Spacer(Modifier.width(8.dp))
            UnreadBubble(unread)
        }
    }
}

/** A small red circle with a count in it. */
@Composable
private fun UnreadBubble(count: Int) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .background(CampRed, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 9) "9+" else count.toString(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CampWhite,
        )
    }
}

/**
 * The Messages tab: one row per conversation, newest activity first.
 *
 * @param state the conversations
 * @param asOwner true on the owner side, which changes the empty-list wording
 * @param onOpen called with a reservation ID when a row is tapped
 */
@Composable
private fun MessagesTab(state: ConversationListUiState, asOwner: Boolean, onOpen: (String) -> Unit) {
    when {
        state.isLoading -> Unit
        state.conversations.isEmpty() -> EmptyTab(
            if (asOwner) "No guests to message yet. Chats appear here once someone books one of your campsites."
            else "No conversations yet. Chats with campsite owners appear here once you have a booking."
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(bottom = 20.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            items(state.conversations, key = { it.reservationId }) { row ->
                ConversationRowItem(row, onClick = { onOpen(row.reservationId) })
            }
        }
    }
}

/**
 * One conversation: the other person's picture (with an unread dot), their
 * name, the campsite, the newest message and when it was sent.
 *
 * @param row the conversation to show
 * @param onClick called when the row is tapped
 */
@Composable
private fun ConversationRowItem(row: ConversationRow, onClick: () -> Unit) {
    val unread = row.unreadCount > 0
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Box {
            ProfileAvatar(imageData = row.picture, size = 58.dp)
            if (unread) {
                // Red dot with a white ring, on the picture's corner.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .background(CampBackground, CircleShape)
                        .padding(2.dp)
                        .background(CampRed, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = " · ${row.campsiteName}",
                    fontSize = 13.sp,
                    color = CampSubtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    row.lastMessage == null -> "No messages yet. Say hello!"
                    row.lastMessageIsMine -> "You: ${row.lastMessage}"
                    else -> row.lastMessage
                },
                fontSize = 14.sp,
                fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (row.lastMessage == null) FontStyle.Italic else FontStyle.Normal,
                color = if (unread) CampText else CampSubtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timeLabel(row.lastActivity),
                fontSize = 12.sp,
                color = if (unread) CampPrimary else CampSubtleText,
                fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
            )
            if (unread) {
                Spacer(Modifier.height(4.dp))
                UnreadBubble(row.unreadCount)
            }
        }
    }
}

/**
 * The Notifications tab: one card per notification, newest first.
 *
 * @param notifications the user's notifications
 * @param onTap called when a notification is tapped
 */
@Composable
private fun NotificationsTab(notifications: List<Notification>, onTap: (Notification) -> Unit) {
    if (notifications.isEmpty()) {
        EmptyTab("No notifications yet.")
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        items(notifications, key = { it.id }) { notification ->
            NotificationCard(notification, onClick = { onTap(notification) })
        }
    }
}

/**
 * One notification: its kind as a coloured tag, when it arrived, and the
 * message. Unread ones have a red dot and bold text.
 *
 * @param notification the notification to show
 * @param onClick called when the card is tapped
 */
@Composable
private fun NotificationCard(notification: Notification, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    text = notificationTypeLabel(notification.type),
                    color = notificationTypeColor(notification.type),
                )
                Spacer(Modifier.weight(1f))
                if (!notification.read) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(CampRed, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = notification.sentAt?.let(::timeLabel)
                        ?: notification.createdAt.format(DAY_FORMAT),
                    fontSize = 12.sp,
                    color = CampSubtleText,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = notification.message,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = if (notification.read) FontWeight.Normal else FontWeight.Bold,
                color = CampText,
            )
        }
    }
}

/** A centred grey message for an empty tab. */
@Composable
private fun EmptyTab(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 16.sp, color = CampSubtleText, textAlign = TextAlign.Center)
    }
}

private val TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a")
private val DAY_FORMAT = DateTimeFormatter.ofPattern("MMM d")

/** "3:42 PM" for today, otherwise the day, like "Nov 28". */
private fun timeLabel(time: LocalDateTime): String =
    if (time.toLocalDate() == LocalDate.now()) time.format(TIME_FORMAT) else time.format(DAY_FORMAT)

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun InboxMessagesPreview() {
    val now = LocalDateTime.now()
    CampsiteReservationAppTheme {
        InboxContent(
            inbox = InboxUiState(unreadCount = 2),
            conversations = ConversationListUiState(
                isLoading = false,
                conversations = listOf(
                    ConversationRow("r1", "Bobby Singh", null, "Pine Ridge", "See you Friday!", false, now, 2),
                    ConversationRow("r2", "Jill Park", null, "Aspen Hollow", "Thanks for the info", true, now.minusDays(3), 0),
                    ConversationRow("r3", "Sam Lee", null, "Elk Island", null, false, now.minusDays(6), 0),
                ),
            ),
            asOwner = false,
            onBack = {},
            onOpenConversation = {},
            onNotificationTapped = {},
        )
    }
}
