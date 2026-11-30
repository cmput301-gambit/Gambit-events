package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.components.rememberImageBitmap
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampCream
import com.campsitereservationapp.ui.theme.CampOutline
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/**
 * Screen listing every uploaded image for the admin (US 03.06.01, 03.03.01).
 *
 * **Purpose:** lets an admin browse all campsite posters and profile pictures in a 2-column grid,
 * see who uploaded each one along with their Device ID, and remove ones that break rules with a styled reason dialog.
 *
 * **Design rationale:** uses the shared [ScreenHeader] and theme colours like
 * the other admin screens, with a 2-column grid, red delete badge buttons,
 * and a removal reason popup dialog.
 *
 * **Outstanding issues:** The removal reason isn't saved or sent anywhere.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model providing the live image list and removals
 */
@Composable
fun AdminImageListScreen(
    navController: NavController,
    viewModel: AdminImageListViewModel = viewModel(factory = AdminImageListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "Uploaded Images",
            onBack = { navController.popBackSafely() },
            subtitle = when {
                state.isLoading -> "Loading..."
                state.images.size == 1 -> "1 image"
                else -> "${state.images.size} images"
            },
        )

        if (state.images.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No photos uploaded yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampSubtleText
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.images, key = { it.image.id }) { row ->
                    AdminImageGridCard(
                        row = row,
                        onRemove = { viewModel.requestRemoval(row) }
                    )
                }
            }
        }
    }

    // Removal Reason Dialog / Popup
    state.imagePendingRemoval?.let { _ ->
        var selectedReason by remember { mutableStateOf<String?>("Violates Policy") }

        Dialog(onDismissRequest = viewModel::cancelRemoval) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CampCream)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "What is your reason for removing?",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CampText,
                        textAlign = TextAlign.Center,
                        lineHeight = 26.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "This image will be deleted. This can't be undone.",
                        fontSize = 14.sp,
                        color = CampSubtleText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Option 1: Violates Policy
                    Button(
                        onClick = { selectedReason = "Violates Policy" },
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedReason == "Violates Policy") CampPrimary else CampWhite,
                            contentColor = if (selectedReason == "Violates Policy") CampWhite else CampText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Violates Policy", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Option 2: Other
                    Button(
                        onClick = { selectedReason = "Other" },
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedReason == "Other") CampSecondary else CampWhite,
                            contentColor = CampText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Other", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Option 3: Cancel
                    Button(
                        onClick = viewModel::cancelRemoval,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CampWhite,
                            contentColor = CampText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Final Action: Remove Image
                    Button(
                        onClick = viewModel::confirmRemoval,
                        enabled = selectedReason != null,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CampRed,
                            contentColor = CampWhite,
                            disabledContainerColor = CampRed.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Remove Image", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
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
 * Grid card showing one uploaded image with a red X delete badge and uploader information including Device ID.
 *
 * @param row the image and its uploader's name
 * @param onRemove callback when the red delete badge is clicked
 */
@Composable
private fun AdminImageGridCard(
    row: AdminImageRow,
    onRemove: () -> Unit,
) {
    val bitmap = rememberImageBitmap(row.image.data)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CampOutline),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Uploaded photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = "Can't show this photo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CampSubtleText
                    )
                }

                // Red Circle "X" Delete Badge Button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(CampRed)
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Reject,
                        contentDescription = "Remove Image",
                        tint = CampWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = kindLabel(row.image.kind),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CampText
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "Uploaded by ${row.uploaderName ?: "unnamed user"}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = CampText,
                lineHeight = 15.sp
            )

            Text(
                text = "Device ID: ${row.image.uploaderId}",
                fontSize = 11.sp,
                color = CampSubtleText,
                lineHeight = 14.sp
            )
        }
    }
}

private fun kindLabel(kind: ImageKind): String = when (kind) {
    ImageKind.CAMPSITE -> "Campsite thumbnail"
    ImageKind.PROFILE -> "Profile picture"
}
