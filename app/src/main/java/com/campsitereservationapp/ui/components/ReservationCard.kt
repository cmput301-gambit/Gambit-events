package com.campsitereservationapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.model.Reservation

/**
 * Card for one reservation in a list, with a chat button and unread badge.
 *
 * **Purpose:** used by the owner's reservation list (`OwnerReservationListScreen`)
 * and the entrant's (`ReservationListScreen`).
 *
 * **Design rationale:** one shared card so both roles' lists look the same;
 * styled from the team's Figma design guide.
 *
 * **Outstanding issues:** the entrant side may need its own wording later.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; Purpose / Design rationale / Outstanding issues lines.
 *
 * @param name text shown on the card
 * @param partySize how many people, or null to hide the line
 * @param unreadCount unread messages shown on the chat badge
 * @param onClick called when the card is tapped
 * @param onChatClick called when the chat button is tapped
 * @param profileImage the guest's profile picture as Base64 JPEG text, or null for the placeholder
 */
@Composable
fun ReservationCard(
    name: String,
    partySize: Int?,
    unreadCount: Int,
    onClick: () -> Unit,
    onChatClick: () -> Unit,
    profileImage: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFC8C8C8))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(imageData = profileImage, size = 52.dp)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 20.dp)
        ) {
            Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (partySize != null) Text("$partySize person")
        }
        BadgedBox(
            badge = {
                if (unreadCount > 0) Badge {
                    Text("$unreadCount")
                }
            }
        ) {
            IconButton(
                onClick = onChatClick,
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0xFFA0C4E8),CircleShape)
            ) {
                Icon(Icons.Filled.Email, contentDescription = "Chat")
            }
        }

    }

}