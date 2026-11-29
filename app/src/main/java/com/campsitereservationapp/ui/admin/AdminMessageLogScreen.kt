package com.campsitereservationapp.ui.admin

import androidx.compose.foundation.Image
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.R
import com.campsitereservationapp.model.DateRange
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Screen listing every message campsite owners sent to entrants, for the admin (US 03.12.01).
 *
 * **Purpose:** lets an admin review the log of owner-to-entrant messages,
 * newest first, with who sent each one, who got it, and which stay it was about.
 *
 * **Design rationale:** styled like [AdminNotificationLogScreen] and
 * [AdminImageListScreen] (cream page, back arrow and logo header, large
 * title, grey rounded cards). Each card leads with the campsite and stay so
 * the admin has context, and the message itself sits in a lighter bubble.
 * Read-only, so there are no popups.
 *
 * **Outstanding issues:** None.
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
                text = "Message Log",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Text(
                text = when {
                    state.isLoading -> "Loading..."
                    state.messages.size == 1 -> "1 message from owners"
                    else -> "${state.messages.size} messages from owners"
                },
                fontSize = 14.sp,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (state.messages.isEmpty() && !state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No owner messages sent yet.",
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
                    items(state.messages, key = { it.message.id }) { row ->
                        AdminMessageCard(row)
                    }
                }
            }
        }
    }
}

/**
 * Card showing one owner message: the campsite and stay it was about, when
 * it was sent, the message, and who sent and received it.
 *
 * @param row the message with names and its stay
 */
@Composable
private fun AdminMessageCard(row: AdminMessageRow) {
    val message = row.message

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFCCCCCC))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // The pill takes whatever space the time leaves, so names only wrap when truly long
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF4C6B3E))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = row.campsiteName ?: "Removed reservation",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = message.sentAt.format(DATE_TIME_FORMAT),
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
            }

            row.stayDates?.let { dates ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Stay: ${stayLabel(dates)}",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // The message itself, in a lighter bubble
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF5F1EA))
                    .padding(12.dp)
            ) {
                Text(
                    text = message.text.ifBlank { "(no message text)" },
                    fontSize = 15.sp,
                    color = Color.Black,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "From: ${row.senderName ?: "Unnamed owner"}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = "Device ID: ${message.senderId}",
                fontSize = 11.sp,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "To: ${row.recipientName ?: "Unnamed user"}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = "Device ID: ${message.recipientId}",
                fontSize = 11.sp,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (message.read) Color(0xFF8A8A8A) else Color(0xFF4C6B3E))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (message.read) "Read" else "Not read yet",
                    fontSize = 12.sp,
                    color = Color.DarkGray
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
