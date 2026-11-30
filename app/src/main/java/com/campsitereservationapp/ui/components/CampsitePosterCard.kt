package com.campsitereservationapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Big rounded campsite card with the poster as its background.
 *
 * **Purpose:** shows one campsite on a home page: its poster, star rating,
 * name and capacity, plus one action button ("Details" for entrants, "Edit"
 * for owners).
 *
 * **Design rationale:** started as the card on the new entrant home page;
 * it lives in components so both home pages share it. The button's text,
 * icon and action are parameters, which is the only thing that differs
 * between the two homes. A dark overlay keeps the
 * white text readable on light photos; with no poster the card is plain green.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param campsite the campsite to show
 * @param rating its average star rating, or null for "No ratings yet"
 * @param poster its poster as Base64 JPEG text, or null for a plain card
 * @param buttonText the action button's label, e.g. "Edit"
 * @param onButtonClick called when the action button is tapped
 * @param buttonIcon an optional icon before the button's label
 * @param modifier extra layout options
 */
@Composable
fun CampsitePosterCard(
    campsite: Campsite,
    rating: Float?,
    poster: String?,
    buttonText: String,
    onButtonClick: () -> Unit,
    buttonIcon: ImageVector? = null,
    cardColor: Color = CampPrimary,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberImageBitmap(poster)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 200.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(color = cardColor),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = campsite.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            // Dark overlay so the white text stays readable over photos.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.4f)),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (rating != null) {
                    StarRow(score = rating, starSize = 24.dp)
                } else {
                    Text(
                        "No ratings yet",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    campsite.name,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Capacity: ${campsite.capacity}",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 14.sp,
                )
            }

            Spacer(Modifier.width(12.dp))

            Button(
                onClick = onButtonClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CampSecondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            ) {
                if (buttonIcon != null) {
                    Icon(buttonIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(buttonText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CampsitePosterCardPreview() {
    CampsiteReservationAppTheme {
        CampsitePosterCard(
            campsite = Campsite("c1", ownerId = "o1", name = "Pine Ridge", capacity = 6),
            rating = 4.5f,
            poster = null,
            buttonText = "Edit",
            buttonIcon = AppIcons.Edit,
            onButtonClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
