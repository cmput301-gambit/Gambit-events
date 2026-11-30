package com.campsitereservationapp.ui.messages

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Message
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.model.SenderRole
import com.campsitereservationapp.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Unit tests for [ConversationListViewModel].
 *
 * **Purpose:** checks that the Messages tab lists one conversation per active
 * booking on the right side (entrant or owner), with the other person's name,
 * picture and campsite, the newest message, unread counts, and newest
 * activity first. Bookings at your own campsite, other people's bookings and
 * cancelled bookings are left out, and the mail dot's unread count
 * ([observeUnreadMessageCount]) matches the list, including for someone who
 * is both a guest and an owner.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConversationListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val stay = DateRange(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4))

    private lateinit var reservationRepository: ReservationRepository
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var userRepository: UserRepository
    private lateinit var messageRepository: MessageRepository
    private lateinit var imageRepository: ImageRepository

    private fun booking(id: String, entrant: String, campsite: String, madeAt: LocalDateTime) = Reservation(
        id = id, entrantId = entrant, campsiteId = campsite, lotteryId = "lottery-1",
        dates = stay, createdAt = madeAt,
    )

    private fun message(id: String, reservation: String, from: String, to: String, at: LocalDateTime, text: String, read: Boolean = false) =
        Message(
            id = id, reservationId = reservation, senderId = from, recipientId = to,
            senderRole = if (from.startsWith("owner")) SenderRole.OWNER else SenderRole.ENTRANT,
            text = text, sentAt = at, read = read,
        )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        campsiteRepository = CampsiteRepository(MockDataSource(listOf(
            Campsite(id = "camp-pine", ownerId = "owner-bobby", name = "Pine Ridge"),
            Campsite(id = "camp-aspen", ownerId = "owner-jill", name = "Aspen Hollow"),
        )))
        userRepository = UserRepository(MockDataSource(listOf(
            User(id = "owner-bobby", name = "Bobby Singh", profileImageId = "img-bobby"),
            User(id = "owner-jill", name = "Jill Park"),
            User(id = "entrant-priya", name = "Priya Shah"),
            User(id = "entrant-ali", name = "Ali Khan"),
        )))
        imageRepository = ImageRepository(MockDataSource(listOf(
            Image("img-bobby", "owner-bobby", ImageKind.PROFILE, "owner-bobby", "bobby-jpeg"),
        )))
        val morning = LocalDateTime.of(2026, 11, 20, 9, 0)
        reservationRepository = ReservationRepository(MockDataSource(listOf(
            booking("res-priya-pine", "entrant-priya", "camp-pine", morning),
            booking("res-priya-aspen", "entrant-priya", "camp-aspen", morning.plusDays(1)),
            booking("res-ali-pine", "entrant-ali", "camp-pine", morning),
            // Cancelled, so no conversation row.
            booking("res-priya-old", "entrant-priya", "camp-pine", morning)
                .copy(status = ReservationStatus.CANCELLED),
            // Bobby booked his own campsite; the chat screen won't open that, so it's skipped.
            booking("res-bobby-self", "owner-bobby", "camp-pine", morning),
        )))
        messageRepository = MessageRepository(MockDataSource(listOf(
            message("m1", "res-priya-pine", "entrant-priya", "owner-bobby", LocalDateTime.of(2026, 11, 25, 10, 0), "Is there firewood?", read = true),
            message("m2", "res-priya-pine", "owner-bobby", "entrant-priya", LocalDateTime.of(2026, 11, 25, 11, 0), "Yes, by the fire pit."),
            message("m3", "res-priya-pine", "owner-bobby", "entrant-priya", LocalDateTime.of(2026, 11, 25, 11, 5), "See you Friday!"),
        )))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModelFor(userId: String, asOwner: Boolean) = ConversationListViewModel(
        reservationRepository, campsiteRepository, userRepository, messageRepository, imageRepository,
        userId, asOwner,
    )

    private fun TestScope.collect(viewModel: ConversationListViewModel) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun entrantSide_listsChatsWithOwners_newestFirst() = runTest {
        val viewModel = viewModelFor("entrant-priya", asOwner = false)
        collect(viewModel)
        advanceUntilIdle()

        val rows = viewModel.uiState.value.conversations
        // Pine Ridge has a message from Nov 25, newer than the Aspen booking on Nov 21.
        assertEquals(listOf("res-priya-pine", "res-priya-aspen"), rows.map { it.reservationId })

        val pine = rows[0]
        assertEquals("Bobby Singh", pine.name)
        assertEquals("bobby-jpeg", pine.picture)
        assertEquals("Pine Ridge", pine.campsiteName)
        assertEquals("See you Friday!", pine.lastMessage)
        assertFalse(pine.lastMessageIsMine)
        assertEquals(2, pine.unreadCount)

        val aspen = rows[1]
        assertEquals("Jill Park", aspen.name)
        assertNull(aspen.picture)
        assertNull(aspen.lastMessage)
        assertEquals(0, aspen.unreadCount)
        assertEquals(2, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun ownerSide_listsChatsWithGuests_andSkipsTheirOwnBooking() = runTest {
        val viewModel = viewModelFor("owner-bobby", asOwner = true)
        collect(viewModel)
        advanceUntilIdle()

        val rows = viewModel.uiState.value.conversations
        assertEquals(listOf("res-priya-pine", "res-ali-pine"), rows.map { it.reservationId })
        assertEquals(listOf("Priya Shah", "Ali Khan"), rows.map { it.name })
        // Bobby sent the newest message, and Priya's message to him was already read.
        assertTrue(rows[0].lastMessageIsMine)
        assertEquals(0, rows[0].unreadCount)
    }

    @Test
    fun sidesDontMix() = runTest {
        // Priya has no campsites, so her owner side is empty; Jill isn't anyone's guest.
        val priyaAsOwner = viewModelFor("entrant-priya", asOwner = true)
        val jillAsEntrant = viewModelFor("owner-jill", asOwner = false)
        collect(priyaAsOwner)
        collect(jillAsEntrant)
        advanceUntilIdle()

        assertTrue(priyaAsOwner.uiState.value.conversations.isEmpty())
        assertTrue(jillAsEntrant.uiState.value.conversations.isEmpty())
        assertFalse(priyaAsOwner.uiState.value.isLoading)
    }

    @Test
    fun guestAndOwnerInOnePerson_eachSideShowsOnlyItsOwnChats() = runTest {
        // Jill owns Aspen Hollow (Priya booked it) and is also a guest at Bobby's Pine Ridge.
        val day = LocalDateTime.of(2026, 11, 26, 9, 0)
        reservationRepository.add(booking("res-jill-pine", "owner-jill", "camp-pine", day))
        messageRepository.add(message("m-guest", "res-priya-aspen", "entrant-priya", "owner-jill", day, "Can I arrive early?"))
        messageRepository.add(message("m-host", "res-jill-pine", "owner-bobby", "owner-jill", day, "Welcome, Jill!"))

        val jillAsEntrant = viewModelFor("owner-jill", asOwner = false)
        val jillAsOwner = viewModelFor("owner-jill", asOwner = true)
        collect(jillAsEntrant)
        collect(jillAsOwner)
        advanceUntilIdle()

        assertEquals(listOf("res-jill-pine"), jillAsEntrant.uiState.value.conversations.map { it.reservationId })
        assertEquals(1, jillAsEntrant.uiState.value.unreadCount)
        assertEquals(listOf("res-priya-aspen"), jillAsOwner.uiState.value.conversations.map { it.reservationId })
        assertEquals(1, jillAsOwner.uiState.value.unreadCount)

        // Each home screen's dot counts only its own side, the same as the list.
        assertEquals(1, unreadFor("owner-jill", asOwner = false))
        assertEquals(1, unreadFor("owner-jill", asOwner = true))
    }

    @Test
    fun unreadCount_leavesOutMessagesOnCancelledBookings() = runTest {
        // The cancelled booking has no row to open, so its message can't keep the dot on.
        messageRepository.add(
            message("m-old", "res-priya-old", "owner-bobby", "entrant-priya", LocalDateTime.of(2026, 11, 26, 9, 0), "Refund sent")
        )

        assertEquals(2, unreadFor("entrant-priya", asOwner = false))
    }

    private suspend fun unreadFor(userId: String, asOwner: Boolean): Int =
        observeUnreadMessageCount(reservationRepository, campsiteRepository, messageRepository, userId, asOwner).first()
}
