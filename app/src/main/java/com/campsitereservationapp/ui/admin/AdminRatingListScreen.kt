package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.components.StarRow
import com.campsitereservationapp.ui.components.formatScore
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText

/**
 * Screen listing every campsite rating and its written review for admin
 * management (US 03.09.01, 01.13.02).
 *
 * **Purpose:** lets an admin read ratings and reviews and remove ones that
 * break the app's rules, after confirming in a popup.
 *
 * **Design rationale:** styled like [AdminImageListScreen] (shared [ScreenHeader],
 * theme colours, grey rounded cards), bound to
 * [AdminRatingListViewModel]. A review is part of its rating, so the review
 * text shows on the rating's card and Remove deletes both.
 *
 * **Outstanding issues:** None.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model managing the live rating list and removals
 */
@Composable
fun AdminRatingListScreen(
    navController: NavController,
    viewModel: AdminRatingListViewModel = viewModel(factory = AdminRatingListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Ratings",
            onBack = { navController.popBackSafely() },
            subtitle = when {
                state.isLoading -> "Loading..."
                state.ratings.size == 1 -> "1 rating"
                else -> "${state.ratings.size} ratings"
            },
        )

        if (state.ratings.isEmpty() && !state.isLoading) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No ratings found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampSubtleText
                )
            }
        } else {
            state.ratings.forEach { row ->
                AdminRatingCard(row = row, onRemove = { viewModel.requestRemoval(row) })
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // "Are you sure?" popup, shown while a removal is waiting for confirmation.
    state.ratingPendingRemoval?.let { row ->
        AlertDialog(
            onDismissRequest = viewModel::cancelRemoval,
            title = { Text(if (row.rating.hasReview) "Remove rating and review?" else "Remove rating?") },
            text = {
                Text(
                    "This will permanently delete this ${formatScore(row.rating.score)}-star " +
                        (if (row.rating.hasReview) "rating and its review" else "rating") +
                        " for ${row.campsiteName}. This can't be undone."
                )
            },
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
 * Card showing one rating, its written review if any, who left it, and a
 * Remove button (US 03.09.01, 01.13.02).
 *
 * @param row the rating and its campsite name
 * @param onRemove callback when "Remove" is clicked
 */
@Composable
private fun AdminRatingCard(
    row: AdminRatingRow,
    onRemove: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.campsiteName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = CampText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StarRow(score = row.rating.score, starSize = 20.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${formatScore(row.rating.score)} / 5",
                            fontSize = 14.sp,
                            color = CampText
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconActionButton(
                    text = "Remove",
                    icon = AppIcons.Delete,
                    onClick = onRemove,
                    color = CampRed,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (row.rating.hasReview) {
                Text(
                    text = "“${row.rating.review}”",
                    fontSize = 15.sp,
                    color = CampText,
                )
            } else {
                Text(
                    text = "No written review",
                    fontSize = 15.sp,
                    fontStyle = FontStyle.Italic,
                    color = CampSubtleText,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "By ${row.raterName ?: "unnamed user"}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = CampText,
                lineHeight = 15.sp
            )
            Text(
                text = "Device ID: ${row.rating.userId}",
                fontSize = 11.sp,
                color = CampSubtleText,
                lineHeight = 14.sp
            )
        }
    }
}
