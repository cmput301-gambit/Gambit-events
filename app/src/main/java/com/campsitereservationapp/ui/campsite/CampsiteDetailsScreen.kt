package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Rating
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.BackLogoBar
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.StarPicker
import com.campsitereservationapp.ui.components.StarRow
import com.campsitereservationapp.ui.components.formatScore
import com.campsitereservationapp.ui.components.rememberImageBitmap
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampOutline
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampPrimaryLight
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/**
 * Used to represent the finite states of the main button at the bottom of the screen.
 */
enum class CampsiteDetailsMainButtonState {
    JOIN,
    LEAVE,
    UNAVAILABLE
}

/**
 * Screen used to fulfill US 01.01.05, 01.01.06, 01.02.01, 01.02.02, 01.13.01, 01.13.02, and US 03.04.01 (View campsite details).
 *
 * **Purpose:** displays details for a campsite to entrants and administrators, including its
 * poster, star score and the reviews other campers wrote.
 *
 * **Design rationale:** follows the entrant campsite details mockup through the shared
 * [CampsiteDetailsLayout]: the standard back-arrow header, the name, poster, location,
 * capacity, stars with a Rate pill, the description, then Join Waitlist above Leave Waitlist
 * and Reserve. Administrators see an Admin View tag and a Remove Campsite button instead of
 * the entrant actions (US 03.04.01). Rating works like a product review: tap the stars, then
 * optionally write a few words before submitting (US 01.13.02). Reserve opens the campsite's
 * lottery on the reserve screen, which tells non-winners they can't book yet.
 *
 * **Outstanding issues:** none.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewedCampsiteId ID of the campsite to display
 * @param isAdmin true if viewing as an administrator (US 03.04.01)
 * @param viewModel view model holding campsite details state
 */
@Composable
fun CampsiteDetailsScreen(
    navController: NavController,
    viewedCampsiteId: String,
    isAdmin: Boolean = false,
    viewModel: CampsiteDetailsViewModel = viewModel(factory = CampsiteDetailsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(viewedCampsiteId) {
        viewModel.updateViewedCampSiteId(viewedCampsiteId)
    }

    var givenScore by remember { mutableIntStateOf(0) }
    var reviewText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    CampsiteDetailsLayout(
        state = state,
        onClose = { navController.popBackSafely() },
        tag = if (isAdmin) "Admin View" else null,
        showRateButton = !isAdmin && !state.hasGivenRating,
        onRate = {
            givenScore = 0
            reviewText = ""
            viewModel.toggleRatingPopup()
        },
        onDeleteMyReview = { confirmDelete = true },
    ) {
        if (isAdmin) {
            IconActionButton(
                text = "Remove Campsite",
                icon = AppIcons.Delete,
                onClick = {
                    viewModel.deleteCampsite(state.viewedCampsite.id)
                    navController.popBackSafely()
                },
                color = CampRed,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val buttonState = state.mainButtonState
            PillButton(
                text = if (buttonState == CampsiteDetailsMainButtonState.UNAVAILABLE) "Unavailable" else "Join Waitlist",
                icon = AppIcons.Add,
                onClick = viewModel::updateButtonState,
                enabled = buttonState == CampsiteDetailsMainButtonState.JOIN,
                fontSize = 20.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PillButton(
                    text = "Leave Waitlist",
                    icon = AppIcons.Reject,
                    onClick = viewModel::updateButtonState,
                    enabled = buttonState == CampsiteDetailsMainButtonState.LEAVE,
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = "Reserve",
                    icon = AppIcons.Dates,
                    onClick = { state.lotteryId?.let { navController.navigate("Reserve/$it") } },
                    enabled = state.lotteryId != null,
                    modifier = Modifier.weight(1f),
                    fontSize = 20.sp,
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete your review?") },
            text = { Text("Your stars and review for this campsite will be removed. You can rate it again afterwards.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteMyRating()
                }) { Text("Delete", color = CampRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }

    if (state.giveRatingPopupOpen) {
        RateDialog(
            campsiteName = state.viewedCampsite.name,
            score = givenScore,
            onScoreChange = { givenScore = it },
            review = reviewText,
            onReviewChange = { reviewText = it.take(Rating.MAX_REVIEW_LENGTH) },
            onSubmit = { viewModel.onCreateRating(givenScore.toFloat(), reviewText) },
            onDismiss = viewModel::toggleRatingPopup,
        )
    }
}

/**
 * The campsite details page shared by the entrant, admin and owner views (US 01.01.05,
 * 02.01.04, 03.04.01, 01.13.02).
 *
 * **Purpose:** one look for every campsite details screen: the standard back-arrow header,
 * optional view tag, name, poster, location, capacity, stars, description, other details and
 * reviews, with each screen's own buttons pinned at the bottom.
 *
 * **Design rationale:** stateless; the caller passes the state and its buttons, so the entrant
 * and owner screens only differ in their actions.
 *
 * **Outstanding issues:** none.
 *
 * @param state the campsite details to show
 * @param onClose called when the close button is tapped
 * @param tag optional label above the name, such as "Owner View"
 * @param showRateButton whether to show the Rate pill next to the stars
 * @param onRate called when the Rate pill is tapped
 * @param onDeleteMyReview called when the user deletes their own review, or null to hide Delete
 * @param actions the buttons pinned to the bottom of the screen
 */
@Composable
internal fun CampsiteDetailsLayout(
    state: CampsiteDetailsUiState,
    onClose: () -> Unit,
    tag: String? = null,
    showRateButton: Boolean = false,
    onRate: () -> Unit = {},
    onDeleteMyReview: (() -> Unit)? = null,
    actions: @Composable ColumnScope.() -> Unit,
) {
    val campsite = state.viewedCampsite
    val poster = rememberImageBitmap(state.poster)

    Column(
        Modifier
            .fillMaxSize()
            .background(CampBackground)
    ) {
        // The app's standard header: back arrow on the left, logo on the right
        BackLogoBar(onBack = onClose, modifier = Modifier.padding(horizontal = 8.dp))

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Shown when a link or QR code points at a campsite that no longer exists (US 02.02.01)
            if (state.notFound) {
                Text(
                    text = "Campsite not found. It may have been removed.",
                    color = CampRed
                )
                Spacer(Modifier.height(8.dp))
            }

            // View tag, e.g. Admin View (US 03.04.01) or Owner View (US 02.01.04)
            if (tag != null) {
                Pill(text = tag, color = CampPrimaryLight)
                Spacer(Modifier.height(6.dp))
            }

            // Campsite Name
            Text(
                campsite.name,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = CampPrimaryDark,
                lineHeight = 36.sp,
            )
            Spacer(Modifier.height(8.dp))

            // Poster
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CampOutline),
                contentAlignment = Alignment.Center,
            ) {
                if (poster != null) {
                    Image(
                        bitmap = poster,
                        contentDescription = campsite.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text("No photo yet", color = CampWhite, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))

            // Location and Capacity
            if (campsite.location.isNotBlank()) {
                IconDetailLine(AppIcons.Location, campsite.location)
            }
            IconDetailLine(AppIcons.Capacity, "Capacity: ${campsite.capacity}")
            Spacer(Modifier.height(4.dp))

            // Stars and Rate pill (US 01.13.01, 01.13.02)
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarRow(score = state.viewedCampsiteScore, starSize = 36.dp)
                Spacer(Modifier.width(12.dp))
                if (showRateButton) {
                    PillButton(text = "Rate", icon = AppIcons.Rating, onClick = onRate)
                }
            }
            Text(
                if (state.ratingCount == 0) "No ratings yet"
                else "${formatScore(state.viewedCampsiteScore)} (${state.ratingCount} " +
                    (if (state.ratingCount == 1) "rating)" else "ratings)"),
                fontSize = 13.sp,
                color = CampSubtleText,
            )
            Spacer(Modifier.height(12.dp))

            // Description / Amenities
            if (campsite.description.isNotBlank()) {
                Text(campsite.description, fontSize = 16.sp, color = CampText)
                Spacer(Modifier.height(12.dp))
            }

            // Other details
            if (campsite.tags.isNotEmpty()) {
                DetailLine("Tags", campsite.tags.joinToString(", "))
            }
            val lat = campsite.latitude
            val lon = campsite.longitude
            if (lat != null && lon != null) {
                DetailLine("Coordinates", "$lat, $lon")
            }
            campsite.availability?.let {
                DetailLine("Available", "${it.start} to ${it.finish}")
            }
            // What kind of lottery this campsite is in, and what one entry covers (US 02.04.08)
            state.lotterySummary?.let { LotteryKindLine(it) }
            Spacer(Modifier.height(12.dp))

            // Reviews campers wrote (US 01.13.02)
            Text("Reviews", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CampPrimaryDark)
            Spacer(Modifier.height(8.dp))
            if (state.reviews.isEmpty()) {
                Text(
                    "No written reviews yet.",
                    fontSize = 14.sp,
                    color = CampSubtleText,
                )
            } else {
                state.reviews.forEach { review ->
                    ReviewCard(review, onDelete = onDeleteMyReview)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // Buttons pinned to the bottom
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = actions,
        )
    }
}

/**
 * Light blue rounded button used for the campsite details actions, matching the
 * Details button on the campsite list.
 *
 * @param text the button label
 * @param onClick called when tapped
 * @param modifier extra layout options
 * @param icon optional built-in Material icon shown before the label, e.g. [AppIcons.Edit]
 * @param enabled whether the button can be tapped
 * @param fontSize size of the label
 * @param containerColor the button colour when enabled
 * @param contentColor the label colour when enabled
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 28, 2026; campsite details screen restyle.
 */
@Composable
internal fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fontSize: TextUnit = 16.sp,
    containerColor: Color = CampSecondary,
    contentColor: Color = CampText,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = CampTertiary,
            disabledContentColor = CampText.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontSize = fontSize)
    }
}

/**
 * One labelled line of extra campsite detail, such as tags or availability.
 *
 * @param label the bold label
 * @param value the detail text
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 28, 2026; campsite details screen restyle.
 */
@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text("$label: ", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CampText)
        Text(value, fontSize = 15.sp, color = CampText)
    }
}

/**
 * One line of campsite detail with an icon in front, such as the location or capacity.
 *
 * @param icon the built-in Material icon to show, e.g. [AppIcons.Location]
 * @param text the detail
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; owner and campsite screen restyle.
 */
@Composable
private fun IconDetailLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Icon(icon, contentDescription = null, tint = CampPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 18.sp, color = CampText)
    }
}

/**
 * Tells entrants what kind of lottery this campsite is in: just this campsite, several
 * campsites from the same owner, or a lottery shared between owners, and what else one waitlist
 * entry covers (US 02.04.08).
 *
 * @param summary the lottery's kind, other campsites and owners
 */
@Composable
private fun LotteryKindLine(summary: LotterySummary) {
    val others = summary.otherCampsites.joinToString(", ")
    val text = when (summary.kind) {
        LotteryKind.SOLO -> "Solo lottery for this campsite only."
        LotteryKind.ONE_OWNER ->
            "Multi-campsite lottery from this owner. One entry also covers $others."
        LotteryKind.SHARED ->
            "Shared lottery between ${summary.ownerNames.joinToString(", ")}." +
                if (others.isBlank()) "" else " One entry also covers $others."
    }
    DetailLine("Lottery", text)
}

/**
 * One camper's written review: name, stars and text (US 01.13.02). The
 * user's own review also gets a Delete button when [onDelete] is given.
 *
 * @param review the review to show
 * @param onDelete called when the user taps Delete on their own review, or null to hide it
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 28, 2026; entrants post and delete campsite reviews (US 01.13.02).
 */
@Composable
private fun ReviewCard(review: CampsiteReview, onDelete: (() -> Unit)?) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CampTertiary.copy(alpha = 0.4f))
            .padding(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (review.isMine) "${review.authorName} (you)" else review.authorName,
                fontWeight = FontWeight.SemiBold,
            )
            StarRow(score = review.rating.score, starSize = 16.dp)
        }
        Spacer(Modifier.height(4.dp))
        if (review.rating.hasReview) {
            Text(review.rating.review, style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                "You rated this campsite without a written review.",
                style = MaterialTheme.typography.bodyMedium,
                color = CampSubtleText,
            )
        }
        if (review.isMine && onDelete != null) {
            TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.End)) {
                Icon(AppIcons.Delete, contentDescription = null, tint = CampRed, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = CampRed)
            }
        }
    }
}

/**
 * Popup for rating a campsite: tap the stars, then optionally write a review
 * before submitting, like a product review (US 01.13.01, 01.13.02).
 *
 * @param campsiteName shown in the title
 * @param score the picked star count, or 0 if none yet
 * @param onScoreChange called when a star is tapped
 * @param review the review typed so far
 * @param onReviewChange called as the review is typed
 * @param onSubmit saves the rating and review
 * @param onDismiss closes the popup without saving
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 28, 2026; entrants post and delete campsite reviews (US 01.13.02).
 */
@Composable
private fun RateDialog(
    campsiteName: String,
    score: Int,
    onScoreChange: (Int) -> Unit,
    review: String,
    onReviewChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (campsiteName.isBlank()) "Rate this campsite" else "Rate $campsiteName") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StarPicker(score = score, onScoreChange = onScoreChange)
                Text(
                    when (score) {
                        0 -> "Tap a star to rate"
                        1 -> "Poor"
                        2 -> "Fair"
                        3 -> "Good"
                        4 -> "Very good"
                        else -> "Excellent"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CampSubtleText,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = review,
                    onValueChange = onReviewChange,
                    label = { Text("Write a review (optional)") },
                    placeholder = { Text("What did you like or dislike?") },
                    supportingText = { Text("${review.length}/${Rating.MAX_REVIEW_LENGTH}") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = onSubmit, enabled = score > 0) {
                Text(if (review.isBlank()) "Submit rating" else "Submit review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
