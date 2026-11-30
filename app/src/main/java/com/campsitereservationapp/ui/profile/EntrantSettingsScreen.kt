package com.campsitereservationapp.ui.profile

import com.campsitereservationapp.ui.popBackSafely
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.R
import com.campsitereservationapp.model.User
import com.campsitereservationapp.ui.components.loadJpegBytes
import com.campsitereservationapp.ui.components.rememberImageBitmap
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import kotlinx.coroutines.launch

/**
 * Screen for managing user profile settings, notification toggles, and account details.
 *
 * **Purpose:** the Settings screen (route `UserSettings`). The user edits their
 * name, email, phone (US 01.07.03) and profile picture (01.08.02), turns
 * notifications off (01.10.01), opens the policy (01.11.01) and deletes their
 * account (01.08.01).
 *
 * **Design rationale:** MVVM. This composable wires [EntrantSettingsViewModel]
 * and the photo picker to [EntrantSettingsContent], which only draws state, so
 * previews can show it without a ViewModel. Confirm and error popups are driven
 * by flags in [EntrantSettingsState].
 *
 * **Outstanding issues:** None.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; Purpose / Design rationale / Outstanding issues lines and EntrantSettingsContent KDoc.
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

    val imageBitmap = rememberImageBitmap(state.currentProfileImage)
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
        onSaveProfile = viewModel::updateUserDetails,
        onToggleNotifications = viewModel::toggleReceiveNotifications,
        onPolicyClick = { navController.navigate("PolicyAndGuidelines") },
        onDeleteAccount = viewModel::requestDeleteAccount,
        profileImageBitmap = imageBitmap,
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
 * Draws the settings screen from [state], with no ViewModel, so it can be previewed.
 *
 * @param state profile, notification and popup state to show
 * @param profileImageBitmap the current profile picture, or null for the placeholder
 * @param onBack called when the back arrow is tapped
 * @param onToggleUpdateUser opens or closes the profile edit form
 * @param onSaveProfile called with the edited name, phone and email when Update is tapped
 * @param onProfilePictureRemoved called when Remove Image is tapped
 * @param onToggleNotifications called when the notifications switch is flipped
 * @param onPolicyClick opens the policy screen
 * @param onDeleteAccount asks to delete the account (shows the confirm popup)
 * @param photoPickerLauncher opens the system photo picker, or null in previews
 * @param modifier layout changes for the whole screen
 */
@Composable
fun EntrantSettingsContent(
    state: EntrantSettingsState,
    profileImageBitmap: ImageBitmap?,
    onBack: () -> Unit,
    onToggleUpdateUser: () -> Unit,
    onSaveProfile: (name: String?, phone: String?, email: String?) -> Unit,
    onProfilePictureRemoved: () -> Unit,
    onToggleNotifications: () -> Unit,
    onPolicyClick: () -> Unit,
    onDeleteAccount: () -> Unit,
    photoPickerLauncher: ManagedActivityResultLauncher<PickVisualMediaRequest, Uri?>?,
    modifier: Modifier = Modifier,
) {
    var tempNewName by remember(state.currentUser.name) { mutableStateOf(state.currentUser.name) }
    var tempNewPhone by remember(state.currentUser.phone) { mutableStateOf(state.currentUser.phone) }
    var tempNewEmail by remember(state.currentUser.email) { mutableStateOf(state.currentUser.email) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CampBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(20.dp))

            // Back Arrow Icon
            Image(
                painter = painterResource(R.drawable.arrow_left_green),
                contentDescription = "Back",
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onBack)
            )

            Spacer(Modifier.height(24.dp))

            // Account Details Title
            Text(
                text = "Account Details",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = CampPrimary
            )

            Spacer(Modifier.height(20.dp))

            // Name
            Text(
                text = "Name",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )
            Text(
                text = if (state.currentUser.name.isNotBlank()) state.currentUser.name else "Not provided",
                fontSize = 18.sp,
                color = CampSubtleText
            )

            Spacer(Modifier.height(18.dp))

            // Email
            Text(
                text = "Email",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )
            Text(
                text = if (state.currentUser.email.isNotBlank()) state.currentUser.email else "Not provided",
                fontSize = 18.sp,
                color = CampSubtleText
            )

            Spacer(Modifier.height(18.dp))

            // Phone Number
            Text(
                text = "Phone Number",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )
            Text(
                text = if (state.currentUser.phone.isNotBlank()) state.currentUser.phone else "Not provided",
                fontSize = 18.sp,
                color = CampSubtleText
            )

            Spacer(Modifier.height(18.dp))

            // Profile Picture
            Text(
                text = "Profile Picture",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )
            Spacer(Modifier.height(8.dp))
            ProfilePicture(profileImageBitmap)

            Spacer(Modifier.height(18.dp))

            // Device ID
            Text(
                text = "Device ID",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )
            Text(
                text = state.currentUser.id,
                fontSize = 12.sp,
                color = CampSubtleText
            )

            Spacer(Modifier.height(24.dp))

            // Update Account Details Button
            Button(
                onClick = onToggleUpdateUser,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CampPrimary,
                    contentColor = CampWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Update Account Details",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(32.dp))

            // Notifications Section Title
            Text(
                text = "Notifications",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = CampPrimary
            )

            Spacer(Modifier.height(12.dp))

            // Receive Notifications Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Receive Notifications",
                    fontSize = 22.sp,
                    color = CampText
                )
                Switch(
                    checked = state.currentUser.notificationsEnabled,
                    onCheckedChange = { onToggleNotifications() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CampWhite,
                        checkedTrackColor = CampPrimary
                    )
                )
            }

            Spacer(Modifier.height(40.dp))

            // Bottom Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Policy and guidelines",
                    fontSize = 15.sp,
                    color = CampText,
                    modifier = Modifier.clickable { onPolicyClick() }
                )

                Text(
                    text = "Delete Account",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = CampRed,
                    modifier = Modifier.clickable { onDeleteAccount() }
                )
            }
        }

        // Edit Profile Popup
        if (state.isUpdateUserOpen) {
            Popup(
                alignment = Alignment.Center,
                onDismissRequest = onToggleUpdateUser,
                properties = PopupProperties(focusable = true),
            ) {
                Box(
                    Modifier
                        .background(CampWhite, RoundedCornerShape(20.dp))
                        .padding(20.dp)
                        .fillMaxWidth(0.85f)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            "Update Account Details",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = CampPrimary
                        )

                        Spacer(Modifier.height(16.dp))

                        Text("Name", fontWeight = FontWeight.Bold)
                        TextField(
                            value = tempNewName,
                            onValueChange = { tempNewName = it },
                            placeholder = { Text("New Name") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))

                        Text("Email", fontWeight = FontWeight.Bold)
                        TextField(
                            value = tempNewEmail,
                            onValueChange = { tempNewEmail = it },
                            placeholder = { Text("New Email") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))

                        Text("Phone Number", fontWeight = FontWeight.Bold)
                        TextField(
                            value = tempNewPhone,
                            onValueChange = { tempNewPhone = it },
                            placeholder = { Text("New Phone") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))

                        Text("Profile Picture", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        ProfilePicture(profileImageBitmap, size = 120.dp)
                        TextButton(onClick = {
                            photoPickerLauncher?.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }) {
                            Text("Choose new profile picture", color = CampPrimary)
                        }
                        if (profileImageBitmap != null) {
                            TextButton(onClick = onProfilePictureRemoved) {
                                Text("Remove Image", color = CampRed)
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = { onSaveProfile(tempNewName, tempNewPhone, tempNewEmail) },
                            colors = ButtonDefaults.buttonColors(containerColor = CampPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Update", textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePicture(
    profileImageBitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(CampTertiary)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (profileImageBitmap != null) {
            Image(
                bitmap = profileImageBitmap,
                contentDescription = "Current profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "No profile picture found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampSubtleText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Accepts .PNG, .JPEG, .IMG, and .JPG.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampSubtleText,
                    textAlign = TextAlign.Center,
                    fontSize = 9.sp
                )
            }
        }
    }
}

private val previewUser = User(
    id = "1234",
    name = "Test User",
    email = "test@example.com",
    phone = "780-111-1111",
    notificationsEnabled = true,
    profileImageId = "1"
)

@Preview(showBackground = true, showSystemUi = true, name = "Settings")
@Composable
private fun EntrantSettingsPreview() {
    CampsiteReservationAppTheme {
        EntrantSettingsContent(
            state = EntrantSettingsState(
                currentUser = previewUser
            ),
            onBack = {}, onToggleUpdateUser = {}, onSaveProfile = { _, _, _ -> },
            onToggleNotifications = {}, onPolicyClick = {}, onDeleteAccount = {}, profileImageBitmap = null,
            photoPickerLauncher = null,
            onProfilePictureRemoved = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Update popup open")
@Composable
private fun EntrantSettingsPopupPreview() {
    CampsiteReservationAppTheme {
        EntrantSettingsContent(
            state = EntrantSettingsState(
                currentUser = previewUser,
                isUpdateUserOpen = true
            ),
            onBack = {}, onToggleUpdateUser = {}, onSaveProfile = { _, _, _ -> },
            onToggleNotifications = {}, onPolicyClick = {}, onDeleteAccount = {}, profileImageBitmap = null,
            photoPickerLauncher = null,
            onProfilePictureRemoved = {}
        )
    }
}