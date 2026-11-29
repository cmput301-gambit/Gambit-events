package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.CampsiteOwner
import com.campsitereservationapp.model.Entrant
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Unit tests for [AdminNotificationLogViewModel].
 *
 * **Purpose:** checks the admin sees every notification newest first, with
 * the names and pictures of who received and sent it, that filtering by kind works, and
 * that the log updates when a new notification is sent (US 03.08.01).
 *
 * **Design rationale:** repositories backed by [MockDataSource], so nothing
 * touches Firestore.
 *
 * **Outstanding issues:** None.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminNotificationLogViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var viewModel: AdminNotificationLogViewModel

    private val drawDay = LocalDate.of(2026, 11, 20)

    private val priyaWon = Notification.won(
        "notif-won-priya", "entrant-priya", "lottery-pine-ridge-july", "Pine Ridge", drawDay,
    )
    private val noahLost = Notification.lost(
        "notif-lost-noah", "entrant-noah", "lottery-pine-ridge-july", "Pine Ridge", drawDay,
    )
    private val morningMessage = Notification.fromOwner(
        "notif-msg-morning", "entrant-priya", "lottery-pine-ridge-july", "owner-bobby",
        "Reminder: quiet hours start at 10pm.", "batch-quiet-hours",
        LocalDateTime.of(2026, 11, 25, 9, 15),
    )
    private val afternoonMessage = Notification.fromOwner(
        "notif-msg-afternoon", "entrant-priya", "lottery-pine-ridge-july", "owner-bobby",
        "The north trail is closed for repairs this week.", "batch-trail",
        LocalDateTime.of(2026, 11, 25, 14, 30),
    )

    // Sent to someone whose profile was later deleted.
    private val deletedUserWon = Notification.won(
        "notif-won-gone", "entrant-deleted", "lottery-aspen-august", "Aspen Hollow", LocalDate.of(2026, 11, 18),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        notificationRepository = NotificationRepository(
            MockDataSource(listOf(priyaWon, noahLost, morningMessage, afternoonMessage, deletedUserWon))
        )
        val userRepository = UserRepository(MockDataSource(listOf(
            User("entrant-priya", name = "Priya Patel", entrant = Entrant("entrant-priya")),
            User("entrant-noah", name = "Noah Walters", entrant = Entrant("entrant-noah")),
            User(
                "owner-bobby", name = "Bobby Singh", profileImageId = "image-bobby-face",
                owner = CampsiteOwner("owner-bobby"),
            ),
        )))
        val imageRepository = ImageRepository(MockDataSource(listOf(
            Image("image-bobby-face", "owner-bobby", ImageKind.PROFILE, "owner-bobby", BOBBY_FACE),
        )))
        viewModel = AdminNotificationLogViewModel(notificationRepository, userRepository, imageRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.startCollecting() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
    }

    private fun ids() = viewModel.uiState.value.notifications.map { it.notification.id }

    private fun rowFor(notification: Notification) =
        viewModel.uiState.value.notifications.first { it.notification.id == notification.id }

    @Test
    fun beforeDataArrives_isLoading() = runTest {
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun adminSeesEveryNotification_newestFirst() = runTest {
        startCollecting()
        advanceUntilIdle()

        val ids = ids()
        assertEquals(5, ids.size)
        assertEquals(5, viewModel.uiState.value.totalCount)
        // Owner messages from Nov 25 by time, then the Nov 20 draw, then Nov 18.
        assertEquals(listOf(afternoonMessage.id, morningMessage.id), ids.take(2))
        assertEquals(setOf(priyaWon.id, noahLost.id), ids.subList(2, 4).toSet())
        assertEquals(deletedUserWon.id, ids.last())
    }

    @Test
    fun eachRowShowsRecipientAndSenderNames() = runTest {
        startCollecting()
        advanceUntilIdle()

        val message = rowFor(afternoonMessage)
        assertEquals("Priya Patel", message.recipientName)
        assertEquals("Bobby Singh", message.senderName)

        // The app sent the lottery result, so there is no sender.
        val result = rowFor(noahLost)
        assertEquals("Noah Walters", result.recipientName)
        assertNull(result.senderName)
    }

    @Test
    fun eachRowShowsProfilePictures_whenTheUserHasOne() = runTest {
        startCollecting()
        advanceUntilIdle()

        val message = rowFor(afternoonMessage)
        assertEquals(BOBBY_FACE, message.senderPicture)
        assertNull(message.recipientPicture)
    }

    @Test
    fun notificationToDeletedUser_stillShows_withNoName() = runTest {
        startCollecting()
        advanceUntilIdle()

        assertNull(rowFor(deletedUserWon).recipientName)
    }

    @Test
    fun filteringByKind_showsOnlyThatKind_andKeepsTotal() = runTest {
        startCollecting()
        advanceUntilIdle()

        viewModel.onTypeFilterChange(NotificationType.OWNER_MESSAGE)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(NotificationType.OWNER_MESSAGE, state.typeFilter)
        assertEquals(listOf(afternoonMessage.id, morningMessage.id), ids())
        assertEquals(5, state.totalCount)
    }

    @Test
    fun clearingTheFilter_showsEverythingAgain() = runTest {
        startCollecting()
        advanceUntilIdle()

        viewModel.onTypeFilterChange(NotificationType.LOTTERY_WON)
        advanceUntilIdle()
        assertEquals(2, ids().size)

        viewModel.onTypeFilterChange(null)
        advanceUntilIdle()
        assertEquals(5, ids().size)
    }

    @Test
    fun newNotification_appearsAtTheTopRightAway() = runTest {
        startCollecting()
        advanceUntilIdle()

        val newMessage = Notification.fromOwner(
            "notif-msg-evening", "entrant-noah", "lottery-pine-ridge-july", "owner-bobby",
            "Firewood is available at the front gate.", "batch-firewood",
            LocalDateTime.of(2026, 11, 26, 18, 0),
        )
        notificationRepository.add(newMessage)
        advanceUntilIdle()

        assertEquals(6, viewModel.uiState.value.totalCount)
        assertEquals(newMessage.id, ids().first())
    }

    private companion object {
        const val BOBBY_FACE = "/9j/4AAQSkZJRgABAQEASABIAAD/2wBD"
    }
}
