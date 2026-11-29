package com.campsitereservationapp.ui.owner

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.R
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.CampsitePosterCard
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Home page for campsite owners (US 02.01.01, US 02.03.01, US 02.09.01, US 02.10.02, US 02.04.08).
 *
 * **Purpose:** shows the owner's own campsites as big poster cards, each with
 * an Edit button, and gives every owner task through the bottom bar:
 * Campsites (your campsites, add one), Lotteries (create, shared lotteries,
 * waitlists), Guests (reservations, sent notifications) and Profile (edit
 * profile, switch to the entrant view).
 *
 * **Design rationale:** laid out like the entrant home page (mail icon and
 * logo on top, a welcome line, a list of [CampsitePosterCard]s) so the two
 * homes feel like one app. The bar's buttons open upwards into small menus
 * ([OwnerBottomBar]); while one is open the rest of the page darkens, and
 * tapping the dark area or pressing Back closes it. With no campsites yet,
 * the page offers a "Make one?" link to the register form.
 *
 * **Outstanding issues:** nothing checks that the user is actually an owner.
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
                    MenuAction("Lottery Waitlists", AppIcons.ListView) { go("OwnerWaitlists") },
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
                ),
            ),
        ),
        onInboxClick = { go("Inbox") },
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
    var openTab by rememberSaveable { mutableStateOf<Int?>(null) }
    BackHandler(enabled = openTab != null) { openTab = null }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: mail on the left, logo in the middle.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(110.dp)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onInboxClick, modifier = Modifier.align(Alignment.CenterStart)) {
                    Image(
                        painter = painterResource(R.drawable.notification_icon),
                        contentDescription = "Messages",
                        modifier = Modifier.size(60.dp)
                    )
                }
                Image(
                    painter = painterResource(R.drawable.primary_logo),
                    contentDescription = "App logo",
                    modifier = Modifier.height(100.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = buildAnnotatedString {
                    append("Welcome, Campsite Owner")
                    if (state.ownerName.isNotBlank()) {
                        append("\n")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CampPrimary)) {
                            append(state.ownerName)
                        }
                    }
                },
                fontSize = 32.sp,
                lineHeight = 40.sp,
                color = CampText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            )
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

            // Leaves room for the bar, which is drawn on top of the page.
            Spacer(Modifier.navigationBarsPadding().height(OwnerBottomBarHeight))
        }

        // Grey bar background.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(CampTertiary)
                .navigationBarsPadding()
                .height(OwnerBottomBarHeight)
        )

        // Darkens everything else while a menu is open; tapping it closes the menu.
        AnimatedVisibility(visible = openTab != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openTab = null },
                    )
            )
        }

        OwnerBottomBar(
            tabs = tabs,
            openTab = openTab,
            onOpenTabChange = { openTab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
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
