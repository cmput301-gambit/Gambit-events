package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Rating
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

/**
 * Unit tests for [OwnerHomeViewModel].
 *
 * **Purpose:** checks that the owner home page shows only the current owner's
 * campsites, sorted by name, with their own posters and average ratings, and
 * greets the owner by name.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OwnerHomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userRepository: UserRepository
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var ratingRepository: RatingRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var messageRepository: MessageRepository
    private lateinit var viewModel: OwnerHomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        userRepository = UserRepository(MockDataSource())
        campsiteRepository = CampsiteRepository(MockDataSource())
        ratingRepository = RatingRepository(MockDataSource())
        imageRepository = ImageRepository(MockDataSource())
        notificationRepository = NotificationRepository(MockDataSource())
        messageRepository = MessageRepository(MockDataSource())
        viewModel = OwnerHomeViewModel(
            userRepository, campsiteRepository, ratingRepository, imageRepository,
            notificationRepository, messageRepository, ReservationRepository(MockDataSource()), "owner-bobby"
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsLoadingThenShowsEmptyListForNewOwner() = runTest {
        assertTrue(viewModel.uiState.value.isLoading)
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.campsites.isEmpty())
        assertEquals("", state.ownerName)
    }

    @Test
    fun showsOnlyOwnCampsitesSortedWithNamePostersAndRatings() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        userRepository.add(User(id = "owner-bobby", name = "Bobby Singh"))
        imageRepository.add(Image("img-pine", "owner-bobby", ImageKind.CAMPSITE, "camp-pine", "pine-jpeg"))
        campsiteRepository.add(
            Campsite(id = "camp-pine", ownerId = "owner-bobby", name = "Pine Ridge", capacity = 6, posterImageId = "img-pine")
        )
        campsiteRepository.add(Campsite(id = "camp-aspen", ownerId = "owner-bobby", name = "aspen Hollow", capacity = 4))
        campsiteRepository.add(Campsite(id = "camp-elk", ownerId = "owner-jill", name = "Elk Island", capacity = 8))
        ratingRepository.add(Rating(id = "u1_camp-pine", userId = "u1", campsiteId = "camp-pine", score = 5f))
        ratingRepository.add(Rating(id = "u2_camp-pine", userId = "u2", campsiteId = "camp-pine", score = 4f))
        ratingRepository.add(Rating(id = "u1_camp-elk", userId = "u1", campsiteId = "camp-elk", score = 2f))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Bobby Singh", state.ownerName)
        // Jill's campsite is left out, and sorting ignores capital letters.
        assertEquals(listOf("camp-aspen", "camp-pine"), state.campsites.map { it.id })
        assertEquals(mapOf("camp-pine" to 4.5f), state.ratings)
        assertEquals(mapOf("camp-pine" to "pine-jpeg"), state.posters)
    }
}
