package com.campsitereservationapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.ui.TestRepositories.Companion.ASPEN_HOLLOW
import com.campsitereservationapp.ui.TestRepositories.Companion.AVA
import com.campsitereservationapp.ui.TestRepositories.Companion.AVA_PICTURE
import com.campsitereservationapp.ui.TestRepositories.Companion.BOBBY
import com.campsitereservationapp.ui.TestRepositories.Companion.LAKESIDE_LOOP
import com.campsitereservationapp.ui.TestRepositories.Companion.LIAM
import com.campsitereservationapp.ui.TestRepositories.Companion.LIAM_RESERVATION
import com.campsitereservationapp.ui.TestRepositories.Companion.PINE_RIDGE
import com.campsitereservationapp.ui.TestRepositories.Companion.PINE_RIDGE_LOTTERY
import com.campsitereservationapp.ui.TestRepositories.Companion.SAM
import com.campsitereservationapp.ui.admin.AdminCampsiteListScreen
import com.campsitereservationapp.ui.admin.AdminCampsiteListViewModel
import com.campsitereservationapp.ui.admin.AdminImageListScreen
import com.campsitereservationapp.ui.admin.AdminImageListViewModel
import com.campsitereservationapp.ui.admin.AdminMessageLogScreen
import com.campsitereservationapp.ui.admin.AdminMessageLogViewModel
import com.campsitereservationapp.ui.admin.AdminNotificationLogScreen
import com.campsitereservationapp.ui.admin.AdminNotificationLogViewModel
import com.campsitereservationapp.ui.admin.AdminProfileListScreen
import com.campsitereservationapp.ui.admin.AdminProfileListViewModel
import com.campsitereservationapp.ui.admin.AdminRatingListScreen
import com.campsitereservationapp.ui.admin.AdminRatingListViewModel
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Intent tests for the admin's flows: browsing and removing profiles,
 * campsite owners, campsites, images and ratings, and reading the
 * notification and message logs (US 03.02.01 to 03.12.01).
 *
 * **Purpose:** checks that an admin can do each completed story by tapping
 * through the real screens, and that removals cascade in the repositories.
 *
 * **Design rationale:** each test shows one real admin screen with a
 * ViewModel built from [TestRepositories] (mock data sources, never live
 * Firestore). The signed-in admin is Sam Okafor. Every removal asks first,
 * so each test taps the card's button and then the popup's.
 *
 * **Outstanding issues:** none.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; test file written with AI.
 */
@RunWith(AndroidJUnit4::class)
class AdminIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repos = TestRepositories()

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { CampsiteReservationAppTheme { content() } }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitFor(check: suspend () -> Boolean) {
        composeRule.waitUntil(TIMEOUT) { runBlocking { check() } }
    }

    // The confirm button inside a popup, not the card button with the same label.
    private fun popupButton(text: String) = composeRule.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    private fun showProfiles() {
        val viewModel = AdminProfileListViewModel(repos.users, repos.images, repos.cascadeDeleter, SAM)
        show { AdminProfileListScreen(rememberNavController(), viewModel) }
        waitForText("Ava Thompson")
    }

    /** US 03.05.01 and 03.02.01: the admin browses profiles and removes one, with everything it owns. */
    @Test
    fun profiles_removeProfile_deletesUserAndTheirData() {
        showProfiles()
        composeRule.onNodeWithText("Bobby Smith").assertExists()

        // Profiles are sorted by name, so Ava Thompson's card is first.
        composeRule.onAllNodesWithText("Remove profile").onFirst().performClick()
        composeRule.onNodeWithText("Remove profile?").assertIsDisplayed()
        popupButton("Remove").performClick()

        waitFor { repos.users.get(AVA) == null }
        runBlocking {
            assertFalse(AVA in repos.lotteries.get(PINE_RIDGE_LOTTERY)!!.waitingList.entrantList)
            assertNull(repos.ratings.get(RatingRepository.idFor(AVA, LAKESIDE_LOOP)))
            assertNull(repos.images.get(AVA_PICTURE))
        }
        composeRule.onNodeWithText("Ava Thompson").assertDoesNotExist()
    }

    /** US 03.07.01: removing a campsite owner deletes their campsites but keeps their profile. */
    @Test
    fun profiles_removeOwner_deletesCampsitesAndKeepsProfile() {
        showProfiles()

        // Bobby Smith is the first owner in name order.
        composeRule.onAllNodesWithText("Remove as owner").onFirst().performClick()
        composeRule.onNodeWithText("Remove campsite owner?").assertIsDisplayed()
        popupButton("Remove").performClick()

        waitFor { repos.campsites.get(ASPEN_HOLLOW) == null }
        val bobby = runBlocking { repos.users.get(BOBBY) }
        assertNotNull(bobby)
        assertNull(bobby!!.owner)
    }

    /** US 03.04.01: the admin removes a campsite, along with its lottery, bookings and ratings. */
    @Test
    fun campsites_removeCampsite_deletesItAndItsData() {
        show { AdminCampsiteListScreen(rememberNavController(), AdminCampsiteListViewModel(repos.campsites, repos.cascadeDeleter)) }
        waitForText("Pine Ridge")
        composeRule.onNodeWithText("Aspen Hollow").assertExists()

        // Pine Ridge is the first card.
        composeRule.onAllNodesWithText("Remove").onFirst().performClick()
        composeRule.onNodeWithText("Remove campsite?").assertIsDisplayed()
        popupButton("Remove").performClick()

        waitFor { repos.campsites.get(PINE_RIDGE) == null }
        runBlocking {
            assertNull(repos.lotteries.get(PINE_RIDGE_LOTTERY))
            assertNull(repos.reservations.get(LIAM_RESERVATION))
            assertNull(repos.ratings.get(RatingRepository.idFor(LIAM, PINE_RIDGE)))
        }
        composeRule.onNodeWithText("Pine Ridge").assertDoesNotExist()
        composeRule.onNodeWithText("Lakeside Loop").assertExists()
    }

    /** US 03.06.01 and 03.03.01: the admin browses uploaded images and removes a profile picture. */
    @Test
    fun images_removeImage_deletesItAndClearsProfilePicture() {
        show {
            AdminImageListScreen(
                rememberNavController(),
                AdminImageListViewModel(repos.images, repos.users, repos.cascadeDeleter),
            )
        }
        waitForText("Uploaded by Ava Thompson")
        composeRule.onNodeWithText("Uploaded by Jill Mason").assertExists()

        // Sorted by uploader name, so Ava's profile picture comes first.
        composeRule.onAllNodesWithContentDescription("Remove Image").onFirst().performClick()
        composeRule.onNodeWithText("What is your reason for removing?").assertIsDisplayed()
        composeRule.onNodeWithText("Violates Policy").performClick()
        composeRule.onNodeWithText("Remove Image").performClick()

        waitFor { repos.images.get(AVA_PICTURE) == null }
        runBlocking { assertNull(repos.users.get(AVA)!!.profileImageId) }
        composeRule.onNodeWithText("Uploaded by Ava Thompson").assertDoesNotExist()
    }

    /** US 03.09.01 and 03.10.01: the admin removes a rating along with its written review. */
    @Test
    fun ratings_removeRatingWithReview_deletesIt() {
        show {
            AdminRatingListScreen(
                rememberNavController(),
                AdminRatingListViewModel(repos.ratings, repos.campsites, repos.users),
            )
        }
        waitForText("By Liam Chen")
        composeRule.onNodeWithText("Quiet sites and the cleanest outhouses", substring = true).assertExists()

        // Sorted by campsite name: Lakeside Loop first, then Pine Ridge.
        composeRule.onAllNodesWithText("Remove")[1].performClick()
        composeRule.onNodeWithText("Remove rating and review?").assertIsDisplayed()
        popupButton("Remove").performClick()

        waitFor { repos.ratings.get(RatingRepository.idFor(LIAM, PINE_RIDGE)) == null }
        composeRule.onNodeWithText("By Liam Chen").assertDoesNotExist()
        composeRule.onNodeWithText("By Ava Thompson").assertExists()
    }

    /** US 03.08.01: the admin reads the notification log and filters it by kind. */
    @Test
    fun notificationLog_showsNotificationsAndFiltersByKind() {
        show {
            AdminNotificationLogScreen(
                rememberNavController(),
                AdminNotificationLogViewModel(repos.notifications, repos.users, repos.images),
            )
        }
        waitForText("You won the Pine Ridge lottery", substring = true)
        composeRule.onNodeWithText("north loop washrooms", substring = true).assertExists()
        composeRule.onNodeWithText("Gambit (automatic)", substring = true).assertExists()

        // The filter pills come before the cards, so the first "Owner message" is the pill.
        composeRule.onAllNodesWithText("Owner message").onFirst().performClick()

        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(hasText("You won the Pine Ridge lottery", substring = true))
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("north loop washrooms", substring = true).assertExists()
    }

    /** US 03.12.01: the admin reads owner messages; entrant replies are left out. */
    @Test
    fun messageLog_showsOwnerMessagesOnly() {
        show {
            AdminMessageLogScreen(
                rememberNavController(),
                AdminMessageLogViewModel(repos.messages, repos.users, repos.reservations, repos.campsites, repos.images),
            )
        }
        waitForText("Your site is #14, right by the boat launch.")

        composeRule.onNodeWithText("Lakeside Loop", substring = true).assertExists()
        composeRule.onNodeWithText("Jill Mason", substring = true).assertExists()
        composeRule.onNodeWithText("Thanks Jill, see you then!").assertDoesNotExist()
        runBlocking { assertEquals(2, repos.messages.getAll().size) }
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
