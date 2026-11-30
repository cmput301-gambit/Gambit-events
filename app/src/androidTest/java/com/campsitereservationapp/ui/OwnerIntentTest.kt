package com.campsitereservationapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.ui.TestRepositories.Companion.JILL
import com.campsitereservationapp.ui.TestRepositories.Companion.LAKESIDE_LOTTERY
import com.campsitereservationapp.ui.TestRepositories.Companion.LIAM
import com.campsitereservationapp.ui.TestRepositories.Companion.LIAM_RESERVATION
import com.campsitereservationapp.ui.TestRepositories.Companion.PINE_RIDGE_LOTTERY
import com.campsitereservationapp.ui.campsite.CampsiteFormViewModel
import com.campsitereservationapp.ui.campsite.EditLotteryScreen
import com.campsitereservationapp.ui.campsite.LotteryFormViewModel
import com.campsitereservationapp.ui.campsite.RegisterCampsiteScreen
import com.campsitereservationapp.ui.owner.OwnerReservationListScreen
import com.campsitereservationapp.ui.owner.OwnerReservationListViewModel
import com.campsitereservationapp.ui.owner.OwnerWaitlistScreen
import com.campsitereservationapp.ui.owner.OwnerWaitlistViewModel
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Intent tests for the campsite owner's flows: registering a campsite,
 * editing a lottery, viewing and drawing a waitlist, and rejecting a
 * reservation (US 02.01.01 to 02.09.01).
 *
 * **Purpose:** checks that an owner can do each completed story by tapping
 * through the real screens, and that the change is saved in the repositories.
 *
 * **Design rationale:** each test shows one real screen with a ViewModel
 * built from [TestRepositories] (mock data sources, never live Firestore).
 * The signed-in owner is Jill Mason, who owns Pine Ridge and Lakeside Loop.
 *
 * **Outstanding issues:** the poster photo picker and QR code sharing need
 * other apps, so they aren't covered here.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; test file written with AI.
 */
@RunWith(AndroidJUnit4::class)
class OwnerIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repos = TestRepositories()

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { CampsiteReservationAppTheme { content() } }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitFor(check: suspend () -> Boolean) {
        composeRule.waitUntil(TIMEOUT) { runBlocking { check() } }
    }

    // A text field found by its placeholder (when empty) or its current value.
    private fun field(text: String) = composeRule.onNode(hasSetTextAction() and hasText(text))

    private fun showRegisterCampsite() = show {
        RegisterCampsiteScreen(
            navController = rememberNavController(),
            viewModel = CampsiteFormViewModel(repos.campsites, repos.users, repos.images, JILL),
        )
    }

    /** US 02.01.01 and 02.01.02: an owner registers a new campsite with the two-step form. */
    @Test
    fun registerCampsite_savesNewCampsite() {
        showRegisterCampsite()

        field("e.g. Pine Ridge").performTextInput("Bow River Flats")
        field("e.g. Jasper, Alberta").performTextInput("Canmore, AB")
        field("How many people can stay").performTextInput("5")
        field("Fire pits, showers, lake access...").performTextInput("Riverside tent pads with mountain views.")
        composeRule.onNodeWithText("Continue").performScrollTo().performClick()

        composeRule.onNodeWithText("Step 2 of 2: optional extras").assertIsDisplayed()
        field("e.g. lakeside, pets allowed").performTextInput("riverside, firewood for sale")
        composeRule.onNodeWithText("Register").performScrollTo().performClick()

        waitFor { repos.campsites.getAll().any { it.name == "Bow River Flats" } }
        val saved = runBlocking { repos.campsites.getAll().first { it.name == "Bow River Flats" } }
        assertEquals(JILL, saved.ownerId)
        assertEquals("Canmore, AB", saved.location)
        assertEquals(5, saved.capacity)
        assertEquals(listOf("riverside", "firewood for sale"), saved.tags)
    }

    /** US 02.01.01: the form won't continue without a campsite name. */
    @Test
    fun registerCampsite_withoutName_showsErrorAndStays() {
        showRegisterCampsite()

        field("How many people can stay").performTextInput("5")
        composeRule.onNodeWithText("Continue").performScrollTo().performClick()

        composeRule.onNodeWithText("Please enter a campsite name.").assertExists()
        composeRule.onNodeWithText("Step 1 of 2: the basics").assertIsDisplayed()
        runBlocking { assertEquals(3, repos.campsites.getAll().size) }
    }

    /** US 02.04.03 and 02.04.07: an owner changes how many winners a lottery draws. */
    @Test
    fun editLottery_changeWinnerAmount_savesLottery() {
        showEditLottery()

        field("2").performTextReplacement("4")
        composeRule.onNodeWithText("Save Changes").performScrollTo().performClick()

        waitFor { repos.lotteries.get(LAKESIDE_LOTTERY)!!.winnerAmount == 4 }
    }

    /** US 02.04.03: a lottery can't be saved with zero winners. */
    @Test
    fun editLottery_zeroWinners_showsErrorAndKeepsLottery() {
        showEditLottery()

        field("2").performTextReplacement("0")
        composeRule.onNodeWithText("Save Changes").performScrollTo().performClick()

        composeRule.onNodeWithText("Winner amount must be greater than 0.").assertExists()
        runBlocking { assertEquals(2, repos.lotteries.get(LAKESIDE_LOTTERY)!!.winnerAmount) }
    }

    /** US 02.09.01: an owner sees who has joined each of their lotteries' waitlists. */
    @Test
    fun waitlist_showsEntrantsForEachLottery() {
        showWaitlist()

        composeRule.onNodeWithText("2 people on the waitlist").assertIsDisplayed()
        composeRule.onNodeWithText("Liam Chen").assertIsDisplayed()
        composeRule.onNodeWithText("Ava Thompson").assertIsDisplayed()
        // The draft Lakeside Loop lottery has no one yet.
        composeRule.onNodeWithText("No one has joined yet.").assertExists()
    }

    /** US 02.09.01: from the waitlist, the owner draws an open lottery early and entrants hear back. */
    @Test
    fun waitlist_drawNow_picksWinnerAndNotifiesEntrants() {
        showWaitlist()

        composeRule.onNodeWithText("Draw Now").performClick()
        composeRule.onNodeWithText("Draw lottery now?").assertIsDisplayed()
        composeRule.onNode(hasText("Draw Now") and hasAnyAncestor(isDialog())).performClick()

        waitFor { repos.lotteries.get(PINE_RIDGE_LOTTERY)!!.stage == LotteryStatus.CLOSED }
        val drawn = runBlocking { repos.lotteries.get(PINE_RIDGE_LOTTERY)!! }
        assertEquals(1, drawn.waitingList.entrantWinners.size)
        assertEquals(1, drawn.waitingList.entrantLosers.size)
        waitFor {
            repos.notifications.getAll().count { it.lotteryId == PINE_RIDGE_LOTTERY && it.type != NotificationType.OWNER_MESSAGE } == 2
        }
    }

    /** US 02.08.01: an owner rejects a guest's reservation with a reason, and the guest is told. */
    @Test
    fun rejectReservation_withReason_rejectsAndNotifiesGuest() {
        val viewModel = OwnerReservationListViewModel(
            repos.reservations, repos.campsites, repos.users, repos.images, repos.notificationHandler, JILL,
        )
        show { OwnerReservationListScreen(rememberNavController(), viewModel) }
        waitForText("Liam Chen - Pine Ridge")

        composeRule.onNodeWithText("Liam Chen - Pine Ridge").performClick()
        composeRule.onNodeWithContentDescription("Reject reservation").performClick()
        composeRule.onNodeWithText("Reject").assertIsNotEnabled()
        // The empty field shows its "Reason" label rather than the placeholder.
        field("Reason").performTextInput("Forest fire closure near Hinton")
        composeRule.onNodeWithText("Reject").assertIsEnabled().performClick()

        waitFor { repos.reservations.get(LIAM_RESERVATION)!!.status == ReservationStatus.REJECTED }
        assertEquals(
            "Forest fire closure near Hinton",
            runBlocking { repos.reservations.get(LIAM_RESERVATION)!!.rejectionReason },
        )
        waitFor {
            repos.notifications.getAll().any { it.recipientId == LIAM && it.type == NotificationType.RESERVATION_REJECTED }
        }
        // The rejected stay leaves the owner's active list; Priya's booking stays.
        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(hasText("Liam Chen - Pine Ridge")).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Priya Shah - Lakeside Loop").assertExists()
    }

    private fun showEditLottery() {
        val viewModel = LotteryFormViewModel(repos.lotteries, repos.campsites, JILL, LAKESIDE_LOTTERY)
        show { EditLotteryScreen(rememberNavController(), LAKESIDE_LOTTERY, viewModel) }
        waitForText("Save Changes")
    }

    private fun showWaitlist() {
        val viewModel = OwnerWaitlistViewModel(
            repos.lotteries, repos.campsites, repos.users, JILL,
            repos.reservations, repos.messages, repos.images,
        )
        show { OwnerWaitlistScreen(rememberNavController(), viewModel) }
        waitForText("Liam Chen")
        assertTrue(composeRule.onAllNodes(hasText("Draw Now")).fetchSemanticsNodes().size == 1)
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
