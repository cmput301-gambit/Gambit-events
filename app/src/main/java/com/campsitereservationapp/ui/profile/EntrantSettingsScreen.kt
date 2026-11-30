package com.campsitereservationapp.ui.profile

import com.campsitereservationapp.ui.popBackSafely
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.User
import com.campsitereservationapp.ui.campsite.CampsiteTextField
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.MenuButton
import com.campsitereservationapp.ui.components.PrimaryButton
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.components.loadJpegBytes
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import kotlinx.coroutines.launch

/*
 * The user's profile page (route "UserSettings").
 *
 * Purpose: shows who the user is (picture, name, email, phone) and holds their
 * account settings: editing the profile, the notification opt-out (US 01.10.01),
 * the policy page (US 01.11.01) and Delete Account (US 01.08.01).
 *
 * Design rationale: laid out like the team's profile sketch: an Edit icon in the
 * top-right corner opens the existing edit popup, the round picture and details
 * sit centred at the top, and the settings follow below. Uses the shared
 * ProfileAvatar, MenuButton, IconActionButton and CampsiteTextField so it
 * matches the other restyled screens. All state lives in EntrantSettingsViewModel.
 *
 * Outstanding issues: picking a new picture shows it right away, before Save
 * is pressed (the ViewModel keeps it in the screen state until then).
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 */

/**
 * Screen for viewing the user's profile and managing their account settings.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model managing profile state and updates
 */
@Composable
fun EntrantSettingsScreen(
    navController: NavController,
    viewModel: EntrantSettingsViewModel = viewModel(factory = EntrantSettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    //Used when the user wants to pick a new profile picture.
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                loadJpegBytes(context, uri)?.let { viewModel.onProfilePicturePicked(it) }
            }
        }
    }

    EntrantSettingsContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onToggleUpdateUser = viewModel::toggleUpdateUserOpen,
        onCancelEdit = viewModel::cancelEditProfile,
        onSaveProfile = viewModel::updateUserDetails,
        onToggleNotifications = viewModel::toggleReceiveNotifications,
        onPolicyClick = { navController.navigate("PolicyAndGuidelines") },
        onDeleteAccount = viewModel::requestDeleteAccount,
        photoPickerLauncher = photoPickerLauncher,
        onProfilePictureRemoved = viewModel::onProfilePictureRemoved
    )

    // "Are you sure?" popup for deleting the account (US 01.08.01).
    if (state.isDeleteConfirmOpen) {
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteAccount,
            title = { Text("Delete your account?") },
            text = {
                Text(
                    "This will permanently delete your profile and take you off every " +
                        "waiting list. Your reservations, messages, notifications and ratings " +
                        "will be deleted too. This can't be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteAccount) {
                    Text("Delete", color = CampRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteAccount) { Text("Cancel") }
            },
        )
    }

    state.deleteError?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteError,
            title = { Text("Something went wrong") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissDeleteError) { Text("OK") }
            },
        )
    }

    state.updateError?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdateError,
            title = { Text("Something went wrong updating your profile.") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissUpdateError) { Text("OK") }
            },
        )
    }

    // Once the profile is gone, leave settings and clear the back stack so
    // Back can't return to a deleted profile.
    LaunchedEffect(state.accountDeleted) {
        if (state.accountDeleted) {
            navController.navigate("EntrantHome") {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
}

/**
 * The profile page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 * @param onToggleUpdateUser opens or closes the edit popup (the Edit icon)
 * @param onCancelEdit closes the edit popup and throws away an unsaved picture
 * @param onSaveProfile saves the edited name, phone and email
 * @param onProfilePictureRemoved clears the profile picture
 * @param onToggleNotifications flips the notification opt-out
 * @param onPolicyClick opens the policy and guidelines page
 * @param onDeleteAccount asks to delete the account (a confirm popup follows)
 * @param photoPickerLauncher opens the system photo picker; null in previews
 * @param modifier extra layout options
 */
@Composable
fun EntrantSettingsContent(
    state: EntrantSettingsState,
    onBack: () -> Unit,
    onToggleUpdateUser: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveProfile: (name: String?, phone: String?, email: String?) -> Unit,
    onProfilePictureRemoved: () -> Unit,
    onToggleNotifications: () -> Unit,
    onPolicyClick: () -> Unit,
    onDeleteAccount: () -> Unit,
    photoPickerLauncher: ManagedActivityResultLauncher<PickVisualMediaRequest, Uri?>?,
    modifier: Modifier = Modifier,
) {
    val user = state.currentUser

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CampBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top row: back on the left, Edit on the right (as in the sketch).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp), // clears the status bar
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = AppIcons.Back,
                        contentDescription = "Back",
                        modifier = Modifier.size(32.dp),
                        tint = CampPrimaryDark
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggleUpdateUser) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = "Edit profile",
                        modifier = Modifier.size(28.dp),
                        tint = CampPrimaryDark
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            ProfileAvatar(imageData = state.currentProfileImage, size = 160.dp)
            Spacer(Modifier.height(16.dp))

            Text(
                text = user.name.ifBlank { "No name yet" },
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = CampPrimaryDark,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            DetailLine(AppIcons.Email, user.email.ifBlank { "No email" })
            DetailLine(AppIcons.Phone, user.phone.ifBlank { "No phone number" })
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Device ID: ${user.id}",
                fontSize = 11.sp,
                color = CampSubtleText,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(40.dp))

            // Notification preference, on a white card.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CampWhite, RoundedCornerShape(20.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AppIcons.Notification, contentDescription = null, tint = CampPrimary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Notifications", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = CampText)
                    Text(
                        text = if (user.notificationsEnabled) "You'll get lottery and booking updates" else "Turned off",
                        fontSize = 12.sp,
                        color = CampSubtleText
                    )
                }
                Switch(
                    checked = user.notificationsEnabled,
                    onCheckedChange = { onToggleNotifications() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CampWhite,
                        checkedTrackColor = CampPrimary
                    )
                )
            }

            Spacer(Modifier.height(16.dp))
            MenuButton("Policy and guidelines", AppIcons.Info, color = CampWhite, onClick = onPolicyClick)

            Spacer(Modifier.height(40.dp))
            IconActionButton(
                text = "Delete Account",
                icon = AppIcons.Delete,
                onClick = onDeleteAccount,
                color = CampRed,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }

        if (state.isUpdateUserOpen) {
            EditProfilePopup(
                state = state,
                // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for Cancel keeping an unsaved picture.
                onDismiss = onCancelEdit,
                onSave = onSaveProfile,
                onPickPicture = {
                    photoPickerLauncher?.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemovePicture = onProfilePictureRemoved
            )
        }
    }
}

/**
 * The popup the Edit icon opens: name, email, phone and profile picture.
 *
 * @param state the current profile, used to fill the boxes
 * @param onDismiss closes the popup without saving, throwing away an unsaved picture
 * @param onSave saves the typed name, phone and email
 * @param onPickPicture opens the photo picker
 * @param onRemovePicture clears the profile picture
 */
@Composable
private fun EditProfilePopup(
    state: EntrantSettingsState,
    onDismiss: () -> Unit,
    onSave: (name: String?, phone: String?, email: String?) -> Unit,
    onPickPicture: () -> Unit,
    onRemovePicture: () -> Unit,
) {
    val user = state.currentUser
    var name by remember(user.name) { mutableStateOf(user.name) }
    var phone by remember(user.phone) { mutableStateOf(user.phone) }
    var email by remember(user.email) { mutableStateOf(user.email) }

    // A Dialog dims the page behind it, so the cream card stands out.
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(CampBackground, RoundedCornerShape(24.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Edit Profile",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CampPrimaryDark
            )
            Spacer(Modifier.height(16.dp))

            ProfileAvatar(imageData = state.currentProfileImage, size = 110.dp)
            Row(horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onPickPicture) {
                    Text("Choose picture", color = CampPrimary)
                }
                if (state.currentProfileImage != null) {
                    TextButton(onClick = onRemovePicture) {
                        Text("Remove", color = CampRed)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            CampsiteTextField("Name", name, { name = it }, placeholder = "Your name")
            Spacer(Modifier.height(12.dp))
            CampsiteTextField(
                "Email", email, { email = it },
                placeholder = "you@example.com",
                keyboardType = KeyboardType.Email
            )
            Spacer(Modifier.height(12.dp))
            CampsiteTextField(
                "Phone Number", phone, { phone = it },
                placeholder = "780-555-0123",
                keyboardType = KeyboardType.Phone
            )

            Spacer(Modifier.height(20.dp))
            PrimaryButton(text = "Save", onClick = { onSave(name, phone, email) })
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CampSubtleText)
            }
        }
    }
}

private val previewUser = User(
    id = "1234",
    name = "Avery Lin",
    email = "avery.lin@example.com",
    phone = "780-111-1111",
    notificationsEnabled = true,
)

@Preview(showBackground = true, showSystemUi = true, name = "Profile")
@Composable
private fun EntrantSettingsPreview() {
    CampsiteReservationAppTheme {
        EntrantSettingsContent(
            state = EntrantSettingsState(currentUser = previewUser),
            onBack = {}, onToggleUpdateUser = {}, onCancelEdit = {}, onSaveProfile = { _, _, _ -> },
            onToggleNotifications = {}, onPolicyClick = {}, onDeleteAccount = {},
            photoPickerLauncher = null,
            onProfilePictureRemoved = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Edit popup open")
@Composable
private fun EntrantSettingsPopupPreview() {
    CampsiteReservationAppTheme {
        EntrantSettingsContent(
            state = EntrantSettingsState(currentUser = previewUser, isUpdateUserOpen = true),
            onBack = {}, onToggleUpdateUser = {}, onCancelEdit = {}, onSaveProfile = { _, _, _ -> },
            onToggleNotifications = {}, onPolicyClick = {}, onDeleteAccount = {},
            photoPickerLauncher = null,
            onProfilePictureRemoved = {}
        )
    }
}
