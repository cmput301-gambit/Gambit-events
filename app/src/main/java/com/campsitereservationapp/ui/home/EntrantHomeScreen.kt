package com.campsitereservationapp.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.BarTab
import com.campsitereservationapp.ui.components.CampsitePosterCard
import com.campsitereservationapp.ui.components.HomeLayout
import com.campsitereservationapp.ui.components.HomeTopBar
import com.campsitereservationapp.ui.components.MenuAction
import com.campsitereservationapp.ui.components.WelcomeLine
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew

/**
 * Home page for entrants, and the app's start page.
 *
 * **Purpose:** greets the entrant by name and lists every campsite as a big
 * poster card with a Details button. The bottom bar opens campsite search,
 * the entrant's lotteries and reservations, and a Profile menu with Edit
 * Profile and the switches to the owner and admin homes.
 *
 * **Design rationale:** built on the shared [HomeLayout] and
 * [CampsitePosterCard], so it looks and behaves like the owner home. Campsites,
 * Lotteries and Reservations each open one page, so they skip the menu; only
 * Profile opens one.
 *
 * **Outstanding issues:** the Owner View and Admin View buttons show for every
 * user, and the admin screens don't check roles (as before this remake).
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel provides the entrant's name, the campsites, ratings and posters
 */
@Composable
fun EntrantHomeScreen(
    navController: NavController,
    viewModel: EntrantHomeScreenViewModel = viewModel(factory = EntrantHomeScreenViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val go: (String) -> Unit = { route -> navController.navigate(route) }

    EntrantHomeContent(
        state = state,
        tabs = listOf(
            BarTab("Campsites", AppIcons.Search, CampPrimary, onClick = { go("EntrantCampsiteSearch") }),
            BarTab("Lotteries", AppIcons.LotteryTab, CampSecondary, onClick = { go("MyLotteries") }),
            BarTab("Reservations", AppIcons.Dates, CampPrimary, onClick = { go("Reservations") }),
            BarTab(
                "Profile", AppIcons.User, CampSecondary,
                actions = listOf(
                    MenuAction("Edit Profile", AppIcons.Edit) { go("UserSettings") },
                    MenuAction("Accessibility", Icons.Rounded.AccessibilityNew) { go("Accessibility") },
                    MenuAction("Owner View", AppIcons.Tent) { go("OwnerHome") },
                    MenuAction("Admin View", AppIcons.Admin) { go("AdminHome") },
                ),
            ),
        ),
        onInboxClick = { go("Inbox") },
        onSearchClick = { go("EntrantCampsiteSearch") },
        onCampsiteClick = { id -> go("EntrantCampsiteDetails/$id") },
    )
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param tabs the bottom bar's buttons and their menus
 * @param onInboxClick called when the mail icon is tapped
 * @param onSearchClick called when the search icon is tapped
 * @param onCampsiteClick called with a campsite's ID when its Details button is tapped
 */
@Composable
fun EntrantHomeContent(
    state: EntrantHomeUiState,
    tabs: List<BarTab>,
    onInboxClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCampsiteClick: (campsiteId: String) -> Unit,
) {
    HomeLayout(tabs = tabs) {
        HomeTopBar(onInboxClick = onInboxClick, hasUnread = state.hasUnread) {
            IconButton(onClick = onSearchClick, modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(
                    imageVector = AppIcons.Search,
                    contentDescription = "Search campsites",
                    tint = CampText,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        WelcomeLine(greeting = "Welcome back,", name = state.entrantName)
        Text(
            "Available Campsites",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = CampText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        )

        when {
            state.isLoading -> Spacer(Modifier.weight(1f))
            state.campsites.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No campsites yet.", fontSize = 18.sp, color = CampSubtleText)
            }
            else -> LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(state.campsites, key = { it.id }) { campsite ->
                    CampsitePosterCard(
                        campsite = campsite,
                        rating = state.campsiteRating[campsite.id],
                        poster = state.campsitePosters[campsite.id],
                        buttonText = "Details",
                        onButtonClick = { onCampsiteClick(campsite.id) },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun EntrantHomePreview() {
    CampsiteReservationAppTheme {
        EntrantHomeContent(
            state = EntrantHomeUiState(
                entrantName = "Priya Patel",
                campsites = listOf(
                    Campsite("c1", ownerId = "o1", name = "Pine Ridge", capacity = 6),
                    Campsite("c2", ownerId = "o1", name = "Aspen Hollow", capacity = 4),
                ),
                campsiteRating = mapOf("c1" to 4.5f),
                isLoading = false,
            ),
            tabs = listOf(
                BarTab("Campsites", AppIcons.Search, CampPrimary),
                BarTab("Lotteries", AppIcons.LotteryTab, CampSecondary),
                BarTab("Reservations", AppIcons.Dates, CampPrimary),
                BarTab("Profile", AppIcons.User, CampSecondary),
            ),
            onInboxClick = {},
            onSearchClick = {},
            onCampsiteClick = {},
        )
    }
}
