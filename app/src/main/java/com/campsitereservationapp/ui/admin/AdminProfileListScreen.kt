package com.campsitereservationapp.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.User
import androidx.compose.material3.Icon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.google.firebase.firestore.core.ViewChange
import java.nio.file.WatchEvent


/**
 * Screen listing every profile for admin management (US 03.02.01, 03.07.01).
 *
 * **Purpose:** lets an admin remove any profile, or remove a campsite owner
 * who broke the rules, after confirming in a popup.
 *
 * **Design rationale:** barebones card list matching [AdminCampsiteListScreen],
 * bound to [AdminProfileListViewModel]. "Remove as owner" only appears on
 * owners' cards. The admin's own card has no Remove buttons.
 *
 * **Outstanding issues:** no styling has been applied yet.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model managing the live profile list and removals
 */

private val Cream = Color(0xFFEDE6DA)
private val CardGrey = Color(0xFFC8C8C8)
private val Green = Color(0xFF55713D)
private val Blue = Color(0xFFA0C4E8)
private val Red = Color(0xFFD94040)

@Composable
fun AdminProfileListScreen(
    navController: NavController,
    viewModel: AdminProfileListViewModel = viewModel(factory = AdminProfileListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Cream)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        IconButton(onClick = {navController.popBackStack()}) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }

        Text("User List", fontSize = 36.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        FilterCheckbox("Entrants", state.showEntrants, viewModel::onShowEntrantsChange)
        FilterCheckbox("Campsite Owners", state.showOwners, viewModel::onShowOwnersChange)

        Spacer(modifier = Modifier.height(16.dp))

        if (state.users.isEmpty() && !state.isLoading) {
            Text(
                text = "No profiles found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(state.users, key = {it.id}) { user ->
                    ProfileTile(
                        user = user,
                        showRemove = user.id != state.currentUserId,
                        onRemoval = {
                            if (user.isOwner) viewModel.requestOwnerRemoval(user)
                            else viewModel.requestProfileRemoval(user)
                        },
                    )

                }
            }
        }
    }

    // "Are you sure?" popup, shown while a removal is waiting for confirmation.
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
                    Text("Remove", color = MaterialTheme.colorScheme.error)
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
 * Labelled checkbox to show or hide a type of profile
 *
 * @param label
 * @param checked
 * @param onChange
 */

@Composable
private fun FilterCheckbox(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.clickable {onChange(!checked)},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = Green),
        )
        Text(label, fontSize = 14.sp)
    }
}

@Composable
private fun ProfileTile(user: User, showRemove: Boolean, onRemoval: () -> Unit) {
    val isOwner = user.isOwner

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(28.dp))
            .background(CardGrey)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(if (isOwner) Blue else Green)
                    .padding(10.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                AdminProfileListViewModel.displayName(user),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(if (isOwner) "Campsite Owner" else "Camper", fontSize = 14.sp)
        }
        if (showRemove) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Red)
                    .clickable(onClick = onRemoval),
            contentAlignment = Alignment.Center
            ) {
                Text("X", color = Color.White, fontSize = 14.sp)
            }
        }
    }
}


