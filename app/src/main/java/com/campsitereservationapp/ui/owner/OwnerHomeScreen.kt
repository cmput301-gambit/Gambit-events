package com.campsitereservationapp.ui.owner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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

/**
 * Home page for campsite owners (US 02.01.01, US 02.03.01, US 02.09.01, US 02.10.02, US 02.04.08).
 *
 * **Purpose:** shows the owner's own campsites as big poster cards, each with
 * an Edit button, and gives every owner task through the bottom bar:
 * Campsites (your campsites, add one), Lotteries (create, shared lotteries,
 * your lotteries), Guests (reservations, sent notifications) and Profile (edit
 * profile, switch to the entrant or admin view).
 *
 * **Design rationale:** laid out like the entrant home page (mail icon and
 * logo on top, a welcome line, a list of [CampsitePosterCard]s) so the two
 * homes feel like one app; both use [HomeLayout], whose bar buttons open
 * upwards into small menus. With no campsites yet,
 * the page offers a "Make one?" link to the register form.
 *
 * **Outstanding issues:** nothing checks that the user is actually an owner,
 * and Admin View shows for every user (the same as on the entrant home).
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 * @param viewModel provides the owner's name, campsites, ratings and posters
 */
@Composable
fun OwnerHomeScreen(
    navController: NavController,
    viewModel: OwnerHomeViewModel = viewModel(factory = OwnerHomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val go: (String) -> Unit = { route -> navController.navigate(route) }

    OwnerHomeContent(
        state = state,
        tabs = listOf(
            BarTab(
                "Campsites", AppIcons.Tent, CampPrimary,
                actions = listOf(
                    MenuAction("Your Campsites", AppIcons.ListView) { go("OwnerCampsiteList") },
                    MenuAction("Add Campsite", AppIcons.Add) { go("RegisterCampsite") },
                ),
            ),
            BarTab(
                "Lotteries", AppIcons.LotteryTab, CampSecondary,
                actions = listOf(
                    MenuAction("Your Lotteries", AppIcons.ListView) { go("OwnerWaitlists") },
                    // Lets owners list campsites in another owner's lottery (US 02.04.08).
                    MenuAction("Shared Lotteries", AppIcons.Group) { go("SharedLotteries") },
                    MenuAction("Create Lottery", AppIcons.Add) { go("OwnerLotteryCampsiteSelectionScreen") },
                ),
            ),
            BarTab(
                "Guests", AppIcons.Guests, CampPrimary,
                actions = listOf(
                    MenuAction("Sent Notifications", AppIcons.Notification) { go("SentNotifications") },
                    MenuAction("Reservations", AppIcons.Dates) { go("OwnerReservations") },
                ),
            ),
            BarTab(
                "Profile", AppIcons.User, CampSecondary,
                actions = listOf(
                    MenuAction("Edit Profile", AppIcons.Edit) { go("UserSettings") },
                    MenuAction("Entrant View", AppIcons.SwitchView) {
                        // Entrant home is the start page, so go back to it instead of stacking a second copy.
                        navController.navigate("EntrantHome") {
                            popUpTo("EntrantHome") { inclusive = true }
                        }
                    },
                    MenuAction("Admin View", AppIcons.Admin) { go("AdminHome") },
                ),
            ),
        ),
        onInboxClick = { go("Inbox?side=owner") },
        onAddCampsite = { go("RegisterCampsite") },
        onEditCampsite = { id -> go("EditCampsite/$id") },
    )
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param tabs the bottom bar's buttons and their menus
 * @param onInboxClick called when the mail icon is tapped
 * @param onAddCampsite called when "Make one?" is tapped
 * @param onEditCampsite called with a campsite's ID when its Edit button is tapped
 */
@Composable
fun OwnerHomeContent(
    state: OwnerHomeUiState,
    tabs: List<BarTab>,
    onInboxClick: () -> Unit,
    onAddCampsite: () -> Unit,
    onEditCampsite: (campsiteId: String) -> Unit,
) {
    HomeLayout(tabs = tabs) {
        HomeTopBar(onInboxClick = onInboxClick, hasUnread = state.hasUnread)
        WelcomeLine(greeting = "Welcome, Campsite Owner", name = state.ownerName)
        Text(
            "Your Campsites",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = CampText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        )

        when {
            state.isLoading -> Spacer(Modifier.weight(1f))
            state.campsites.isEmpty() -> NoCampsitesYet(
                onAddCampsite = onAddCampsite,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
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
                        rating = state.ratings[campsite.id],
                        poster = state.posters[campsite.id],
                        buttonText = "Edit",
                        buttonIcon = AppIcons.Edit,
                        onButtonClick = { onEditCampsite(campsite.id) },
                    )
                }
            }
        }
    }
}

/**
 * What the page shows before the owner has any campsites.
 *
 * @param onAddCampsite called when "Make one?" is tapped
 * @param modifier extra layout options
 */
@Composable
private fun NoCampsitesYet(onAddCampsite: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("You have no campsites yet.", fontSize = 18.sp, color = CampSubtleText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Make one?",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CampPrimary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clickable(onClick = onAddCampsite)
                .padding(8.dp)
        )
    }
}

private val previewTabs = listOf(
    BarTab("Campsites", AppIcons.Tent, CampPrimary, listOf(MenuAction("Add Campsite", AppIcons.Add) {})),
    BarTab("Lotteries", AppIcons.LotteryTab, CampSecondary, listOf(MenuAction("Create Lottery", AppIcons.Add) {})),
    BarTab("Guests", AppIcons.Guests, CampPrimary, listOf(MenuAction("Reservations", AppIcons.Dates) {})),
    BarTab("Profile", AppIcons.User, CampSecondary, listOf(MenuAction("Edit Profile", AppIcons.Edit) {})),
)

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun OwnerHomeWithCampsitesPreview() {
    CampsiteReservationAppTheme {
        OwnerHomeContent(
            state = OwnerHomeUiState(
                ownerName = "Bobby Singh",
                campsites = listOf(
                    Campsite("c1", ownerId = "o1", name = "Pine Ridge", capacity = 6),
                    Campsite("c2", ownerId = "o1", name = "Aspen Hollow", capacity = 4),
                ),
                ratings = mapOf("c1" to 4.5f),
                isLoading = false,
            ),
            tabs = previewTabs,
            onInboxClick = {},
            onAddCampsite = {},
            onEditCampsite = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun OwnerHomeEmptyPreview() {
    CampsiteReservationAppTheme {
        OwnerHomeContent(
            state = OwnerHomeUiState(isLoading = false),
            tabs = previewTabs,
            onInboxClick = {},
            onAddCampsite = {},
            onEditCampsite = {},
        )
    }
}
