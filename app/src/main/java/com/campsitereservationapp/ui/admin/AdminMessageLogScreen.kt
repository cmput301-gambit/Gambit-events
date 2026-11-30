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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.PersonLine
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampCream
import com.campsitereservationapp.ui.theme.CampOutline
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Screen listing every message campsite owners sent to entrants, for the admin (US 03.12.01).
 *
 * **Purpose:** lets an admin review the log of owner-to-entrant messages,
 * newest first, with who sent each one, who got it, and which stay it was about.
 *
 * **Design rationale:** styled like [AdminNotificationLogScreen] (shared
 * [ScreenHeader], theme colours, grey rounded cards, profile pictures for
 * sender and recipient). Each card leads with the campsite and stay so the
 * admin has context, and the message itself sits in a lighter bubble.
 * Read-only, so there are no popups.
 *
 * **Outstanding issues:** None.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model providing the live message log
 */
@Composable
fun AdminMessageLogScreen(
    navController: NavController,
    viewModel: AdminMessageLogViewModel = viewModel(factory = AdminMessageLogViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Message Log",
            onBack = { navController.popBackSafely() },
            subtitle = when {
                state.isLoading -> "Loading..."
                state.messages.size == 1 -> "1 message from owners"
                else -> "${state.messages.size} messages from owners"
            },
        )

        if (state.messages.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No owner messages sent yet.",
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
                items(state.messages, key = { it.message.id }) { row ->
                    AdminMessageCard(row)
                }
            }
        }
    }
}

/**
 * Card showing one owner message: the campsite and stay it was about, when
 * it was sent, the message, and who sent and received it.
 *
 * @param row the message with names, pictures and its stay
 */
@Composable
private fun AdminMessageCard(row: AdminMessageRow) {
    val message = row.message

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // The pill takes whatever space the time leaves, so names only wrap when truly long
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Pill(
                    text = row.campsiteName ?: "Removed reservation",
                    color = CampPrimary,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                )
                Text(
                    text = message.sentAt.format(DATE_TIME_FORMAT),
                    fontSize = 12.sp,
                    color = CampSubtleText
                )
            }

            row.stayDates?.let { dates ->
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Dates,
                        contentDescription = "Stay dates",
                        tint = CampSubtleText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stayLabel(dates), fontSize = 12.sp, color = CampSubtleText)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // The message itself, in a lighter bubble
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CampCream)
                    .padding(12.dp)
            ) {
                Text(
                    text = message.text.ifBlank { "(no message text)" },
                    fontSize = 15.sp,
                    color = CampText,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            PersonLine(
                label = "From",
                name = row.senderName ?: "Unnamed owner",
                deviceId = message.senderId,
                picture = row.senderPicture,
            )

            Spacer(modifier = Modifier.height(8.dp))

            PersonLine(
                label = "To",
                name = row.recipientName ?: "Unnamed user",
                deviceId = message.recipientId,
                picture = row.recipientPicture,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (message.read) CampOutline else CampPrimary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (message.read) "Read" else "Not read yet",
                    fontSize = 12.sp,
                    color = CampSubtleText
                )
            }
        }
    }
}

private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
private val SHORT_DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
private val DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

/** "Dec 3 to Dec 6, 2026" */
private fun stayLabel(dates: DateRange): String =
    "${dates.start.format(SHORT_DATE_FORMAT)} to ${dates.finish.format(DATE_FORMAT)}"
