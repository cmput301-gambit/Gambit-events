package com.campsitereservationapp.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.ui.TestRepositories.Companion.PINE_RIDGE
import com.campsitereservationapp.ui.TestRepositories.Companion.PINE_RIDGE_LOTTERY
import com.campsitereservationapp.ui.TestRepositories.Companion.PRIYA
import com.campsitereservationapp.ui.TestRepositories.Companion.PRIYA_RESERVATION
import com.campsitereservationapp.ui.campsite.CampsiteDetailsScreen
import com.campsitereservationapp.ui.campsite.CampsiteDetailsViewModel
import com.campsitereservationapp.ui.discovery.CampsiteListScreen
import com.campsitereservationapp.ui.discovery.CampsiteListViewModel
import com.campsitereservationapp.ui.home.PolicyAndGuidelinesScreen
import com.campsitereservationapp.ui.profile.EntrantSettingsScreen
import com.campsitereservationapp.ui.profile.EntrantSettingsViewModel
import com.campsitereservationapp.ui.reservations.ReservationListScreen
// ReservationListViewModel is declared in ui.campsite even though its file is in ui/reservations.
import com.campsitereservationapp.ui.campsite.ReservationListViewModel
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Intent tests for the entrant's flows: searching, campsite details, waiting
 * lists, reservations and profile settings (US 01.01.01 to 01.11.01).
 *
 * **Purpose:** checks that an entrant can do each completed story by tapping
 * through the real screens, and that the change is saved in the repositories.
 *
 * **Design rationale:** each test shows one real screen with a ViewModel
 * built from [TestRepositories] (mock data sources, never live Firestore).
 * Tests that need to move between screens host them in a small `NavHost`
 * with the app's real route names.
 *
 * **Outstanding issues:** the QR scanner (01.12.01) and photo picker need the
 * camera or gallery app, so they aren't covered here.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; test file written with AI.
 */
@RunWith(AndroidJUnit4::class)
class EntrantIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repos = TestRepositories()

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { CampsiteReservationAppTheme { content() } }
    }

    // Waits for a screen's data to load before the test taps anything.
    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitFor(check: suspend () -> Boolean) {
        composeRule.waitUntil(TIMEOUT) { runBlocking { check() } }
    }

    private fun showCampsiteSearch() = show {
        CampsiteListScreen(
            navController = rememberNavController(),
            viewModel = CampsiteListViewModel(repos.campsites, repos.ratings, repos.images, repos.lotteries),
        )
    }

    private fun settingsViewModel() =
        EntrantSettingsViewModel(repos.users, PRIYA, repos.cascadeDeleter, repos.images)

    /** US 01.01.01: typing in the search bar keeps only campsites whose name matches. */
    @Test
    fun searchByName_showsOnlyMatchingCampsites() {
        showCampsiteSearch()
        waitForText("Pine Ridge")

        composeRule.onNodeWithTag("searchField").performTextInput("lake")

        composeRule.onNodeWithText("Lakeside Loop").assertExists()
        composeRule.onNodeWithText("Pine Ridge").assertDoesNotExist()
        composeRule.onNodeWithText("Aspen Hollow").assertDoesNotExist()
    }

    /** US 01.01.03: filtering by location keeps only campsites in that place. */
    @Test
    fun filterByLocation_showsOnlyCampsitesThere() {
        showCampsiteSearch()
        waitForText("Pine Ridge")

        composeRule.onNodeWithTag("locationField").performTextInput("Elk Island")

        composeRule.onNodeWithText("Aspen Hollow").assertExists()
        composeRule.onNodeWithText("Pine Ridge").assertDoesNotExist()
        composeRule.onNodeWithText("Lakeside Loop").assertDoesNotExist()
    }

    /** US 01.01.03: the Active Lotteries switch hides campsites with no open lottery. */
    @Test
    fun activeLotteryFilter_showsOnlyCampsitesWithOpenLottery() {
        showCampsiteSearch()
        waitForText("Aspen Hollow")

        composeRule.onNode(isToggleable()).performClick()

        composeRule.onNodeWithText("Pine Ridge").assertExists()
        // Lakeside Loop's lottery is still a draft, and Aspen Hollow has none.
        composeRule.onNodeWithText("Lakeside Loop").assertDoesNotExist()
        composeRule.onNodeWithText("Aspen Hollow").assertDoesNotExist()
    }

    /** US 01.01.05: the details screen shows the campsite's information and reviews. */
    @Test
    fun campsiteDetails_showsInformationAndReviews() {
        show {
            CampsiteDetailsScreen(
                navController = rememberNavController(),
                viewedCampsiteId = PINE_RIDGE,
                viewModel = detailsViewModel(),
            )
        }
        waitForText("Shaded riverside sites with fire pits and pit toilets.")

        composeRule.onNodeWithText("Pine Ridge").assertIsDisplayed()
        composeRule.onNodeWithText("Hinton, AB", substring = true).assertExists()
        composeRule.onNodeWithText("Quiet sites and the cleanest outhouses", substring = true).assertExists()
        composeRule.onNodeWithText("Liam Chen", substring = true).assertExists()
    }

    /** US 01.02.01 and 01.02.02: an entrant joins a lottery's waiting list, then leaves it. */
    @Test
    fun joinThenLeaveWaitingList_updatesTheLottery() {
        show {
            CampsiteDetailsScreen(
                navController = rememberNavController(),
                viewedCampsiteId = PINE_RIDGE,
                viewModel = detailsViewModel(),
            )
        }
        waitForText("Shaded riverside sites with fire pits and pit toilets.")

        composeRule.onNodeWithText("Join Waitlist").assertIsEnabled().performClick()
        waitFor { PRIYA in repos.lotteries.get(PINE_RIDGE_LOTTERY)!!.waitingList.entrantList }
        composeRule.onNodeWithText("Join Waitlist").assertIsNotEnabled()

        composeRule.onNodeWithText("Leave Waitlist").assertIsEnabled().performClick()
        waitFor { PRIYA !in repos.lotteries.get(PINE_RIDGE_LOTTERY)!!.waitingList.entrantList }
        composeRule.onNodeWithText("Join Waitlist").assertIsEnabled()
    }

    /** US 01.06.01: the entrant sees their upcoming reservation. */
    @Test
    fun reservations_showsUpcomingStay() {
        showReservations()

        composeRule.onNodeWithText("Lakeside Loop").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmed").assertIsDisplayed()
    }

    /** US 01.07.01: cancelling a reservation asks first, then removes it from the list. */
    @Test
    fun cancelReservation_afterConfirming_cancelsIt() {
        showReservations()

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Cancel your stay at Lakeside Loop?").assertIsDisplayed()
        composeRule.onNodeWithText("Yes, cancel").performClick()

        waitFor { repos.reservations.get(PRIYA_RESERVATION)!!.status == ReservationStatus.CANCELLED }
        composeRule.onNodeWithText("No active reservations.").assertIsDisplayed()
    }

    /** US 01.07.01: tapping "Keep it" leaves the reservation alone. */
    @Test
    fun cancelReservation_keepIt_leavesReservationConfirmed() {
        showReservations()

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Keep it").performClick()

        composeRule.onNodeWithText("Lakeside Loop").assertIsDisplayed()
        runBlocking {
            assertEquals(ReservationStatus.CONFIRMED, repos.reservations.get(PRIYA_RESERVATION)!!.status)
        }
    }

    /** US 01.07.03: the entrant edits their name and phone number. */
    @Test
    fun editProfile_savesNewDetails() {
        show { EntrantSettingsScreen(rememberNavController(), settingsViewModel()) }
        waitForText("Priya Shah")

        composeRule.onNodeWithContentDescription("Edit profile").performClick()
        composeRule.onNodeWithText("Edit Profile").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction() and hasText("Priya Shah")).performTextReplacement("Priya Patel")
        composeRule.onNode(hasSetTextAction() and hasText("780-555-0198")).performTextReplacement("780-555-0123")
        composeRule.onNodeWithText("Save").performClick()

        waitFor { repos.users.get(PRIYA)!!.name == "Priya Patel" }
        runBlocking { assertEquals("780-555-0123", repos.users.get(PRIYA)!!.phone) }
        composeRule.onNodeWithText("Priya Patel").assertIsDisplayed()
        composeRule.onNodeWithText("Edit Profile").assertDoesNotExist()
    }

    /** US 01.10.01: the entrant turns off notifications. */
    @Test
    fun notificationSwitch_turnsNotificationsOff() {
        show { EntrantSettingsScreen(rememberNavController(), settingsViewModel()) }
        waitForText("Priya Shah")

        composeRule.onNode(isToggleable()).assertIsOn().performClick()

        waitFor { !repos.users.get(PRIYA)!!.notificationsEnabled }
        composeRule.onNode(isToggleable()).assertIsOff()
        composeRule.onNodeWithText("Turned off").assertIsDisplayed()
    }

    /** US 01.08.01: cancelling the confirm popup keeps the profile. */
    @Test
    fun deleteAccount_cancel_keepsProfile() {
        showSettingsWithNavigation()

        composeRule.onNodeWithText("Delete Account").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete your account?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Delete your account?").assertDoesNotExist()
        runBlocking { assertEquals("Priya Shah", repos.users.get(PRIYA)?.name) }
    }

    /** US 01.08.01: confirming deletes the profile and its data, then goes home. */
    @Test
    fun deleteAccount_confirm_deletesProfileAndGoesHome() {
        showSettingsWithNavigation()

        composeRule.onNodeWithText("Delete Account").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete").performClick()

        waitFor { repos.users.get(PRIYA) == null }
        runBlocking { assertNull(repos.reservations.get(PRIYA_RESERVATION)) }
        waitForText(HOME_TEXT)
    }

    /** US 01.11.01: the policy and guidelines page opens from settings. */
    @Test
    fun policyButton_opensPolicyAndGuidelines() {
        showSettingsWithNavigation()

        composeRule.onNodeWithText("Policy and guidelines").performScrollTo().performClick()

        waitForText("Policy & Guidelines", substring = true)
        composeRule.onNodeWithText("Do not harass others", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("inappropriate images", substring = true).assertIsDisplayed()
    }

    private fun detailsViewModel() = CampsiteDetailsViewModel(
        repos.lotteries, repos.campsites, repos.ratings, PRIYA,
        repos.cascadeDeleter, repos.users, repos.images,
    )

    private fun showReservations() {
        val viewModel = ReservationListViewModel(
            repos.reservations, repos.campsites, PRIYA, notificationHandler = repos.notificationHandler,
        )
        show { ReservationListScreen(rememberNavController(), viewModel) }
        waitForText("Lakeside Loop")
    }

    // Settings inside a NavHost with the real route names, so its navigation can be followed.
    private fun showSettingsWithNavigation() {
        val viewModel = settingsViewModel()
        show {
            val navController = rememberNavController()
            NavHost(navController, startDestination = "UserSettings") {
                composable("UserSettings") { EntrantSettingsScreen(navController, viewModel) }
                composable("PolicyAndGuidelines") { PolicyAndGuidelinesScreen(navController) }
                composable("EntrantHome") { Text(HOME_TEXT) }
            }
        }
        waitForText("Priya Shah")
    }

    private companion object {
        const val TIMEOUT = 5_000L
        const val HOME_TEXT = "Entrant home"
    }
}
