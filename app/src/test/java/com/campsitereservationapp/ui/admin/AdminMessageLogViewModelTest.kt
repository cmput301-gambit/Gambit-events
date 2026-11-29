package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.CampsiteOwner
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Entrant
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Message
import com.campsitereservationapp.model.Reservation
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
 * Unit tests for [AdminMessageLogViewModel].
 *
 * **Purpose:** checks the admin sees every owner-to-entrant message newest
 * first, with the owner's and entrant's names and the stay it was about,
 * that entrant replies are left out, and that the log updates when an owner
 * sends a new message (US 03.12.01).
 *
 * **Design rationale:** repositories backed by [MockDataSource], so nothing
 * touches Firestore.
 *
 * **Outstanding issues:** None.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminMessageLogViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var messageRepository: MessageRepository
    private lateinit var viewModel: AdminMessageLogViewModel

    private val pineRidge = Campsite("campsite-pine-ridge", ownerId = "owner-bobby", name = "Pine Ridge", capacity = 6)
    private val aspenHollow = Campsite("campsite-aspen-hollow", ownerId = "owner-jill", name = "Aspen Hollow", capacity = 2)

    private val priyaStay = DateRange(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 6))
    private val priyaAtPine = Reservation(
        "res-priya-pine", "entrant-priya", "campsite-pine-ridge", "lottery-pine-december", priyaStay,
    )
    private val noahAtAspen = Reservation(
        "res-noah-aspen", "entrant-noah", "campsite-aspen-hollow", "lottery-aspen-december",
        DateRange(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12)),
    )

    private val bobbyToPriya = Message.fromOwner(
        "msg-bobby-priya", priyaAtPine, "owner-bobby", "Check-in is after 2pm. Site 4 is yours.",
    ).copy(sentAt = LocalDateTime.of(2026, 11, 25, 14, 30))
    private val jillToNoah = Message.fromOwner(
        "msg-jill-noah", noahAtAspen, "owner-jill", "Heads up: the water tap is off until spring.",
    ).copy(sentAt = LocalDateTime.of(2026, 11, 26, 9, 0))
    private val priyaReply = Message.fromEntrant(
        "msg-priya-reply", priyaAtPine, "owner-bobby", "Thanks! Can we arrive at 1pm?",
    ).copy(sentAt = LocalDateTime.of(2026, 11, 25, 15, 0))

    // About a reservation that was later removed, sent to someone whose profile is gone.
    private val orphanMessage = Message(
        id = "msg-orphan",
        reservationId = "res-gone",
        senderId = "owner-bobby",
        recipientId = "entrant-deleted",
        text = "Your booking has been moved to site 2.",
        sentAt = LocalDateTime.of(2026, 11, 20, 11, 45),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        messageRepository = MessageRepository(
            MockDataSource(listOf(bobbyToPriya, jillToNoah, priyaReply, orphanMessage))
        )
        val userRepository = UserRepository(MockDataSource(listOf(
            User(
                "entrant-priya", name = "Priya Patel", profileImageId = "image-priya-face",
                entrant = Entrant("entrant-priya"),
            ),
            User("entrant-noah", name = "Noah Walters", entrant = Entrant("entrant-noah")),
            User("owner-bobby", name = "Bobby Singh", owner = CampsiteOwner("owner-bobby")),
            User("owner-jill", name = "Jill Chen", owner = CampsiteOwner("owner-jill")),
        )))
        val reservationRepository = ReservationRepository(MockDataSource(listOf(priyaAtPine, noahAtAspen)))
        val campsiteRepository = CampsiteRepository(MockDataSource(listOf(pineRidge, aspenHollow)))
        val imageRepository = ImageRepository(MockDataSource(listOf(
            Image("image-priya-face", "entrant-priya", ImageKind.PROFILE, "entrant-priya", PRIYA_FACE),
        )))
        viewModel = AdminMessageLogViewModel(
            messageRepository, userRepository, reservationRepository, campsiteRepository, imageRepository,
        )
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

    private fun ids() = viewModel.uiState.value.messages.map { it.message.id }

    private fun rowFor(message: Message) =
        viewModel.uiState.value.messages.first { it.message.id == message.id }

    @Test
    fun beforeDataArrives_isLoading() = runTest {
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun adminSeesOnlyOwnerMessages_newestFirst() = runTest {
        startCollecting()
        advanceUntilIdle()

        assertEquals(listOf(jillToNoah.id, bobbyToPriya.id, orphanMessage.id), ids())
    }

    @Test
    fun entrantReplies_areLeftOut() = runTest {
        startCollecting()
        advanceUntilIdle()

        assertTrue(priyaReply.id !in ids())
    }

    @Test
    fun eachRowShowsNamesCampsiteAndStay() = runTest {
        startCollecting()
        advanceUntilIdle()

        val row = rowFor(bobbyToPriya)
        assertEquals("Bobby Singh", row.senderName)
        assertEquals("Priya Patel", row.recipientName)
        assertEquals("Pine Ridge", row.campsiteName)
        assertEquals(priyaStay, row.stayDates)
    }

    @Test
    fun messageAboutRemovedReservation_stillShows_withoutStay() = runTest {
        startCollecting()
        advanceUntilIdle()

        val row = rowFor(orphanMessage)
        assertEquals("Bobby Singh", row.senderName)
        assertNull(row.recipientName)
        assertNull(row.campsiteName)
        assertNull(row.stayDates)
    }

    @Test
    fun newOwnerMessage_appearsAtTheTopRightAway() = runTest {
        startCollecting()
        advanceUntilIdle()

        val newMessage = Message.fromOwner(
            "msg-bobby-priya-2", priyaAtPine, "owner-bobby", "Firewood is at the front gate.",
        ).copy(sentAt = LocalDateTime.of(2026, 11, 27, 18, 0))
        messageRepository.add(newMessage)
        advanceUntilIdle()

        assertEquals(newMessage.id, ids().first())
        assertEquals(4, viewModel.uiState.value.messages.size)
    }

    @Test
    fun eachRowShowsProfilePictures_whenTheUserHasOne() = runTest {
        startCollecting()
        advanceUntilIdle()

        val row = viewModel.uiState.value.messages.first { it.message.id == bobbyToPriya.id }
        assertEquals(PRIYA_FACE, row.recipientPicture)
        assertNull(row.senderPicture)
    }

    private companion object {
        const val PRIYA_FACE = "/9j/4AAQSkZJRgABAQEAYABgAAD/2wBD"
    }
}
