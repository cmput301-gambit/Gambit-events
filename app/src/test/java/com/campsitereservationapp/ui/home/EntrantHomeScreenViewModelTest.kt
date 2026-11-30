package com.campsitereservationapp.ui.home

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Message
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.Rating
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Unit tests for [EntrantHomeScreenViewModel].
 *
 * **Purpose:** checks that the entrant home greets the entrant by name and
 * lists every campsite, sorted by name, with its average rating and poster.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EntrantHomeScreenViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val stay = DateRange(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4))
    private lateinit var userRepository: UserRepository
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var ratingRepository: RatingRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var messageRepository: MessageRepository
    private lateinit var reservationRepository: ReservationRepository
    private lateinit var viewModel: EntrantHomeScreenViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        userRepository = UserRepository(MockDataSource())
        campsiteRepository = CampsiteRepository(MockDataSource())
        ratingRepository = RatingRepository(MockDataSource())
        imageRepository = ImageRepository(MockDataSource())
        notificationRepository = NotificationRepository(MockDataSource())
        messageRepository = MessageRepository(MockDataSource())
        reservationRepository = ReservationRepository(MockDataSource())
        viewModel = EntrantHomeScreenViewModel(
            userRepository, campsiteRepository, ratingRepository, imageRepository,
            notificationRepository, messageRepository, reservationRepository, "entrant-priya"
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsLoadingThenShowsEmptyList() = runTest {
        assertTrue(viewModel.uiState.value.isLoading)
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.campsites.isEmpty())
        assertEquals("", state.entrantName)
        assertFalse(state.hasUnread)
    }

    @Test
    fun mailDotShowsForAnUnreadNotificationOrMessage() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        // Read items don't count.
        notificationRepository.add(Notification(id = "n1", recipientId = "entrant-priya", message = "You won!", read = true))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasUnread)

        // An unread message from the owner of a campsite Priya booked turns the dot on.
        campsiteRepository.add(Campsite(id = "camp-pine", ownerId = "owner-bobby", name = "Pine Ridge"))
        reservationRepository.add(
            Reservation(id = "res-1", entrantId = "entrant-priya", campsiteId = "camp-pine", dates = stay)
        )
        messageRepository.add(
            Message(id = "m1", reservationId = "res-1", senderId = "owner-bobby", recipientId = "entrant-priya", text = "Hi!")
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasUnread)
    }

    @Test
    fun mailDotIgnoresMessagesTheEntrantInboxDoesNotShow() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        // Priya owns Aspen Hollow, and Ali booked it. She also booked Pine Ridge, then cancelled.
        campsiteRepository.add(Campsite(id = "camp-aspen", ownerId = "entrant-priya", name = "Aspen Hollow"))
        campsiteRepository.add(Campsite(id = "camp-pine", ownerId = "owner-bobby", name = "Pine Ridge"))
        reservationRepository.add(
            Reservation(id = "res-ali", entrantId = "entrant-ali", campsiteId = "camp-aspen", dates = stay)
        )
        reservationRepository.add(
            Reservation(
                id = "res-old", entrantId = "entrant-priya", campsiteId = "camp-pine", dates = stay,
                status = ReservationStatus.CANCELLED,
            )
        )

        // A guest's message belongs on her owner side, and a cancelled booking has no chat to open.
        messageRepository.add(
            Message(id = "m1", reservationId = "res-ali", senderId = "entrant-ali", recipientId = "entrant-priya", text = "Is there parking?")
        )
        messageRepository.add(
            Message(id = "m2", reservationId = "res-old", senderId = "owner-bobby", recipientId = "entrant-priya", text = "Sorry to see you go")
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasUnread)
    }

    @Test
    fun showsNameAndEveryCampsiteSortedWithRatingsAndPosters() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        userRepository.add(User(id = "entrant-priya", name = "Priya Patel"))
        imageRepository.add(Image("img-elk", "owner-jill", ImageKind.CAMPSITE, "camp-elk", "elk-jpeg"))
        // A profile picture must never be used as a poster.
        imageRepository.add(Image("img-face", "owner-bobby", ImageKind.PROFILE, "owner-bobby", "face-jpeg"))
        campsiteRepository.add(
            Campsite(id = "camp-elk", ownerId = "owner-jill", name = "Elk Island", capacity = 8, posterImageId = "img-elk")
        )
        campsiteRepository.add(
            Campsite(id = "camp-aspen", ownerId = "owner-bobby", name = "aspen Hollow", capacity = 4, posterImageId = "img-face")
        )
        ratingRepository.add(Rating(id = "u1_camp-elk", userId = "u1", campsiteId = "camp-elk", score = 3f))
        ratingRepository.add(Rating(id = "u2_camp-elk", userId = "u2", campsiteId = "camp-elk", score = 4f))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Priya Patel", state.entrantName)
        // Every owner's campsites are listed, and sorting ignores capital letters.
        assertEquals(listOf("camp-aspen", "camp-elk"), state.campsites.map { it.id })
        assertEquals(mapOf("camp-elk" to 3.5f), state.campsiteRating)
        assertEquals(mapOf("camp-elk" to "elk-jpeg"), state.campsitePosters)
    }
}
