package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.User
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampYellow

/**
 * Screen listing every profile for admin management (US 03.02.01, 03.05.01, 03.07.01).
 *
 * **Purpose:** lets an admin browse every profile, and remove any profile or
 * a campsite owner who broke the rules, after confirming in a popup.
 *
 * **Design rationale:** uses the shared [ScreenHeader] and theme colours like
 * the other admin screens, bound to [AdminProfileListViewModel]. Each card
 * shows the user's profile picture, role pills and contact details.
 * "Remove as owner" only appears on owners' cards. The admin's own card has
 * no Remove buttons.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model managing the live profile list and removals
 */
@Composable
fun AdminProfileListScreen(
    navController: NavController,
    viewModel: AdminProfileListViewModel = viewModel(factory = AdminProfileListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Profiles",
            onBack = { navController.popBackSafely() },
            subtitle = when {
                state.isLoading -> "Loading..."
                state.users.size == 1 -> "1 profile"
                else -> "${state.users.size} profiles"
            },
        )

        if (state.users.isEmpty() && !state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No profiles found.",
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
                items(state.users, key = { it.id }) { user ->
                    AdminProfileCard(
                        user = user,
                        picture = state.pictures[user.id],
                        isCurrentUser = user.id == state.currentUserId,
                        onRemoveProfile = { viewModel.requestProfileRemoval(user) },
                        onRemoveOwner = { viewModel.requestOwnerRemoval(user) },
                    )
                }
            }
        }
    }

    state.pendingRemoval?.let { removal ->
        val name = AdminProfileListViewModel.displayName(removal.user)
        val (title, message) = when (removal) {
            is ProfileRemoval.WholeProfile -> "Remove profile?" to
                "This will permanently delete $name's profile, along with their waiting list " +
                "spots, reservations, messages, notifications, ratings, and any campsites " +
                "and lotteries they own. This can't be undone."
            is ProfileRemoval.OwnerRole -> "Remove campsite owner?" to
                "This will permanently delete every campsite and lottery $name owns and " +
                "stop them from being an owner. Their entrant profile is kept. This can't be undone."
        }
        AlertDialog(
            onDismissRequest = viewModel::cancelRemoval,
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRemoval) {
                    Text("Remove", color = CampRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRemoval) {
                    Text("Cancel")
                }
            },
        )
    }

    state.errorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            title = { Text("Something went wrong") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) { Text("OK") }
            },
        )
    }
}

/**
 * Card showing one profile: picture, name, role pills, contact details, and
 * the Remove buttons.
 *
 * @param user the profile to show
 * @param picture the user's profile picture as Base64 JPEG text, or null for the placeholder
 * @param isCurrentUser true for the admin's own card, which hides the Remove buttons
 * @param onRemoveProfile callback when "Remove profile" is clicked
 * @param onRemoveOwner callback when "Remove as owner" is clicked
 */
@Composable
private fun AdminProfileCard(
    user: User,
    picture: String?,
    isCurrentUser: Boolean,
    onRemoveProfile: () -> Unit,
    onRemoveOwner: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(imageData = picture, size = 56.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AdminProfileListViewModel.displayName(user) + if (isCurrentUser) " (you)" else "",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CampText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (user.isEntrant) Pill(text = "Entrant", color = CampSecondary)
                        if (user.isOwner) Pill(text = "Owner", color = CampPrimary)
                        if (user.isAdmin) Pill(text = "Admin", color = CampYellow)
                        if (!user.isEntrant && !user.isOwner && !user.isAdmin) {
                            Pill(text = "No roles", color = CampWhite)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (user.email.isNotBlank()) DetailLine(AppIcons.Email, user.email)
            if (user.phone.isNotBlank()) DetailLine(AppIcons.Phone, user.phone)
            DetailLine(AppIcons.Info, "Device ID: ${user.id}")

            if (!isCurrentUser) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    if (user.isOwner) {
                        OutlinedButton(
                            onClick = onRemoveOwner,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(2.dp, CampRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Remove as owner", color = CampRed, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    IconActionButton(
                        text = "Remove profile",
                        icon = AppIcons.Delete,
                        onClick = onRemoveProfile,
                        color = CampRed,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
