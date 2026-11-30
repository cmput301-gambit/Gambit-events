package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.ui.popBackSafely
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.R
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.rememberImageBitmap
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampOutline
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/**
 * Screen listing all campsites registered by the owner matching the design mockup (US 02.03.01).
 *
 * **Purpose:** provides campsite owners a centralized list of their registered campsites and styled campsite cards.
 *
 * **Design rationale:** displays top header with back arrow, logo, and notification icon, and dark green
 * campsite cards with image thumbnail, conditional active lottery badge, "Edit Camp", and "View More" action buttons.
 *
 * **Outstanding issues:** rating stars excluded per specification.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel view model holding live owner campsite list state
 */
@Composable
fun OwnerCampsiteListScreen(
    navController: NavController,
    viewModel: OwnerCampsiteListViewModel = viewModel(factory = OwnerCampsiteListViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(36.dp))

        // Top Header Bar with Back Arrow
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { navController.popBackSafely() }
            ) {
                IconButton(onClick = { navController.popBackSafely() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(28.dp),
                        tint = CampPrimaryDark
                    )
                }
                Text(
                    text = "Back",
                    style = MaterialTheme.typography.titleMedium,
                    color = CampPrimaryDark
                )
            }

            Image(
                painter = painterResource(R.drawable.primary_logo),
                contentDescription = "App Logo",
                modifier = Modifier.height(48.dp)
            )

            IconButton(onClick = { navController.navigate("Inbox?side=owner") }) {
                Icon(
                    imageVector = AppIcons.Message,
                    contentDescription = "Inbox",
                    tint = CampText,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "My Campsites",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = CampPrimaryDark
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Campsite Card List
        if (state.campsites.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "You haven't registered any campsites yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampSubtleText
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.campsites, key = { it.campsite.id }) { item ->
                    OwnerCampsiteCardItem(
                        item = item,
                        onEditCamp = {
                            navController.navigate("EditCampsite/${item.campsite.id}")
                        },
                        onViewMore = {
                            navController.navigate("OwnerCampsiteDetails/${item.campsite.id}")
                        }
                    )
                }
            }
        }
    }
}

/**
 * Custom styled owner campsite card matching the mockup design.
 *
 * @param item owner campsite item containing campsite data and active lottery status
 * @param onEditCamp callback when "Edit Camp" is tapped
 * @param onViewMore callback when "View More" is tapped
 */
@Composable
private fun OwnerCampsiteCardItem(
    item: OwnerCampsiteItem,
    onEditCamp: () -> Unit,
    onViewMore: () -> Unit
) {
    val campsite = item.campsite
    val imageBitmap = rememberImageBitmap(item.posterImage)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = CampPrimary
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Campsite Image / Thumbnail Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CampOutline),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = campsite.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = campsite.name,
                        color = CampWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Details and Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (item.hasActiveLottery) {
                        Text(
                            text = "ACTIVE LOTTERY",
                            color = CampSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Text(
                        text = campsite.name,
                        color = CampWhite,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEditCamp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CampTertiary,
                            contentColor = CampText
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "Edit Camp",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = onViewMore,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CampSecondary,
                            contentColor = CampText
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "View More",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
