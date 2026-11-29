package com.campsitereservationapp.ui.admin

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.ui.components.PersonLine
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.components.isDark
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampCream
import com.campsitereservationapp.ui.theme.CampOutline
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampYellow
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Screen listing every notification the app has sent, for the admin (US 03.08.01).
 *
 * **Purpose:** lets an admin review the log of all notifications, newest
 * first, see who got each one and who sent it, and narrow the log down to
 * one kind of notification.
 *
 * **Design rationale:** uses the shared [ScreenHeader] and theme colours like
 * the other admin screens. Each card has a coloured pill for its kind so the
 * admin can scan the log quickly, the message sits in a lighter box, and the
 * sender and recipient show their profile pictures. Read-only: there is
 * nothing to remove, so there are no popups.
 *
 * **Outstanding issues:** None.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model providing the live notification log
 */
@Composable
fun AdminNotificationLogScreen(
    navController: NavController,
    viewModel: AdminNotificationLogViewModel = viewModel(factory = AdminNotificationLogViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Notification Log",
            onBack = { navController.popBackStack() },
            subtitle = countLabel(state),
        )

        // Filter pills: All plus one per notification kind
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterPill(
                    label = "All",
                    color = CampPrimary,
                    selected = state.typeFilter == null,
                    onClick = { viewModel.onTypeFilterChange(null) }
                )
            }
            items(NotificationType.entries) { type ->
                FilterPill(
                    label = typeLabel(type),
                    color = typeColor(type),
                    selected = state.typeFilter == type,
                    onClick = { viewModel.onTypeFilterChange(type) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.notifications.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.typeFilter == null) "No notifications sent yet."
                    else "No ${typeLabel(state.typeFilter!!).lowercase()} notifications yet.",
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
                items(state.notifications, key = { it.notification.id }) { row ->
                    AdminNotificationCard(row)
                }
            }
        }
    }
}

/**
 * Rounded pill used to pick which kind of notification the log shows.
 *
 * @param label text on the pill
 * @param color fill colour when selected
 * @param selected true if this pill's filter is the active one
 * @param onClick called when the pill is tapped
 */
@Composable
private fun FilterPill(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(if (selected) color else CampWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected && color.isDark()) CampWhite else CampText
        )
    }
}

/**
 * Card showing one notification: its kind, when it was sent, the message,
 * and who received and sent it.
 *
 * @param row the notification with the names and pictures of its recipient and sender
 */
@Composable
private fun AdminNotificationCard(row: AdminNotificationRow) {
    val notification = row.notification
    val fromApp = notification.senderId.isBlank()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(text = typeLabel(notification.type), color = typeColor(notification.type))
                Spacer(modifier = Modifier.weight(1f))
                Text(text = whenLabel(notification), fontSize = 12.sp, color = CampSubtleText)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // The message itself, in a lighter box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CampCream)
                    .padding(12.dp)
            ) {
                Text(
                    text = notification.message.ifBlank { "(no message text)" },
                    fontSize = 15.sp,
                    color = CampText,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            PersonLine(
                label = "To",
                name = row.recipientName ?: "Unnamed user",
                deviceId = notification.recipientId,
                picture = row.recipientPicture,
            )

            Spacer(modifier = Modifier.height(8.dp))

            PersonLine(
                label = "From",
                name = if (fromApp) "Gambit (automatic)" else row.senderName ?: "Unnamed owner",
                deviceId = notification.senderId.ifBlank { null },
                picture = row.senderPicture,
                isApp = fromApp,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (notification.read) CampOutline else CampPrimary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (notification.read) "Read" else "Not read yet",
                    fontSize = 12.sp,
                    color = CampSubtleText
                )
            }
        }
    }
}

private val DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.getDefault())

/** "Showing 3 of 12" when filtered, otherwise "12 notifications". */
private fun countLabel(state: AdminNotificationLogUiState): String = when {
    state.isLoading -> "Loading..."
    state.typeFilter != null -> "Showing ${state.notifications.size} of ${state.totalCount}"
    state.totalCount == 1 -> "1 notification"
    else -> "${state.totalCount} notifications"
}

/** Shows the exact time for owner messages and just the date for everything else. */
private fun whenLabel(notification: Notification): String =
    notification.sentAt?.format(DATE_TIME_FORMAT) ?: notification.createdAt.format(DATE_FORMAT)

private fun typeLabel(type: NotificationType): String = when (type) {
    NotificationType.LOTTERY_WON -> "Lottery won"
    NotificationType.LOTTERY_LOST -> "Not selected"
    NotificationType.OWNER_MESSAGE -> "Owner message"
    NotificationType.RESERVATION_REJECTED -> "Rejected"
    NotificationType.SHARED_LOTTERY_OPENED -> "Lottery opened"
}

private fun typeColor(type: NotificationType): Color = when (type) {
    NotificationType.LOTTERY_WON -> CampPrimary
    NotificationType.LOTTERY_LOST -> CampYellow
    NotificationType.OWNER_MESSAGE -> CampSecondary
    NotificationType.RESERVATION_REJECTED -> CampRed
    NotificationType.SHARED_LOTTERY_OPENED -> CampYellow
}
