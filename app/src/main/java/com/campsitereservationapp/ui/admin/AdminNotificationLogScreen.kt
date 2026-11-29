package com.campsitereservationapp.ui.admin

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.R
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Screen listing every notification the app has sent, for the admin (US 03.08.01).
 *
 * **Purpose:** lets an admin review the log of all notifications, newest
 * first, see who got each one and who sent it, and narrow the log down to
 * one kind of notification.
 *
 * **Design rationale:** styled like [AdminImageListScreen] (cream page, back
 * arrow and logo header, large title, grey rounded cards). Each card has a
 * coloured pill for its kind so the admin can scan the log quickly. Read-only:
 * there is nothing to remove, so there are no popups.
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEDE6DA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Top Header Row (Back Arrow and Logo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(32.dp),
                        tint = Color.Black
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Image(
                    painter = painterResource(R.drawable.primary_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier.height(60.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Notification Log",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Text(
                text = countLabel(state),
                fontSize = 14.sp,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Filter pills: All plus one per notification kind
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterPill(
                        label = "All",
                        color = Color(0xFF4C6B3E),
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
            .background(if (selected) color else Color(0xFFE0E0E0))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected && color.isDark()) Color.White else Color.Black
        )
    }
}

/**
 * Card showing one notification: its kind, when it was sent, the message,
 * and who received and sent it.
 *
 * @param row the notification and the names of its recipient and sender
 */
@Composable
private fun AdminNotificationCard(row: AdminNotificationRow) {
    val notification = row.notification

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFCCCCCC))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = typeColor(notification.type)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(color)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = typeLabel(notification.type),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (color.isDark()) Color.White else Color.Black
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = whenLabel(notification),
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = notification.message.ifBlank { "(no message text)" },
                fontSize = 15.sp,
                color = Color.Black,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "To: ${row.recipientName ?: "Unnamed user"}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = "Device ID: ${notification.recipientId}",
                fontSize = 11.sp,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "From: ${senderLabel(row)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            if (notification.senderId.isNotBlank()) {
                Text(
                    text = "Device ID: ${notification.senderId}",
                    fontSize = 11.sp,
                    color = Color.DarkGray
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (notification.read) Color(0xFF8A8A8A) else Color(0xFF4C6B3E))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (notification.read) "Read" else "Not read yet",
                    fontSize = 12.sp,
                    color = Color.DarkGray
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

/** The owner's name, or a note that the app sent it by itself. */
private fun senderLabel(row: AdminNotificationRow): String = when {
    row.notification.senderId.isBlank() -> "Gambit (automatic)"
    else -> row.senderName ?: "Unnamed owner"
}

private fun typeLabel(type: NotificationType): String = when (type) {
    NotificationType.LOTTERY_WON -> "Lottery won"
    NotificationType.LOTTERY_LOST -> "Not selected"
    NotificationType.OWNER_MESSAGE -> "Owner message"
    NotificationType.RESERVATION_REJECTED -> "Rejected"
}

private fun typeColor(type: NotificationType): Color = when (type) {
    NotificationType.LOTTERY_WON -> Color(0xFF4C6B3E)
    NotificationType.LOTTERY_LOST -> Color(0xFFE2C044)
    NotificationType.OWNER_MESSAGE -> Color(0xFF90C2E7)
    NotificationType.RESERVATION_REJECTED -> Color(0xFFE53935)
}

/** True for colours dark enough that white text reads better than black. */
private fun Color.isDark(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f
