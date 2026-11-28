package com.campsitereservationapp.ui.entrant

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.SampleData
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.Rating
import com.campsitereservationapp.ui.campsite.CampsiteDetailsMainButtonState
import com.campsitereservationapp.service.CascadeDeleter
import com.campsitereservationapp.ui.campsite.CampsiteDetailsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class CampsiteDetailsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: CampsiteRepository
    private lateinit var userRepository: UserRepository

    private lateinit var ratingRepository: RatingRepository

    private lateinit var lotteryRepository: LotteryRepository
    private lateinit var viewModel: CampsiteDetailsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = CampsiteRepository(MockDataSource(SampleData.campsites))
        userRepository = UserRepository(MockDataSource(SampleData.users))
        ratingRepository = RatingRepository(MockDataSource())
        lotteryRepository = LotteryRepository(MockDataSource(SampleData.lotteries), repository)
        viewModel = CampsiteDetailsViewModel(lotteryRepository, repository, ratingRepository, "entrant-user",
            CascadeDeleter(
                UserRepository(MockDataSource()),
                repository,
                lotteryRepository,
                ReservationRepository(MockDataSource()),
                NotificationRepository(MockDataSource()),
                ratingRepository,
                MessageRepository(MockDataSource()),
                ImageRepository(MockDataSource()),
            ),
            userRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun valid_CanJoinCampsiteLottery() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }
        val campId = "campsite-lakeside-loop"
        viewModel.updateViewedCampSiteId(campId)

        println(repository.get(campId))
        advanceUntilIdle()
        println("valid_CanJoinCampsiteLottery: " + "Attempting to join campsite ${viewModel.uiState.value.viewedCampsite}")
        println("valid_CanJoinCampsiteLottery: " + "Currently viewed campsite lottery waitlist: ${lotteryRepository.listLotteries(campsiteId = "campsite-lakeside-loop").first()[0].waitingList.entrantList}")
        assertEquals(viewModel.uiState.value.viewedCampsite.id, campId)
        assertEquals(viewModel.uiState.value.mainButtonState, CampsiteDetailsMainButtonState.JOIN)
        viewModel.updateButtonState()

        advanceUntilIdle()

        assertEquals(CampsiteDetailsMainButtonState.LEAVE, viewModel.uiState.value.mainButtonState)
        //"campsite-aspen-hollow"
    }
    @Test
    fun valid_CanLeaveCampsiteLottery() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }
        val campId = "campsite-aspen-hollow"
        viewModel.updateViewedCampSiteId(campId)

        println(repository.get(campId))
        advanceUntilIdle()
        println("valid_CanLeaveCampsiteLottery: " + "Attempting to leave campsite ${viewModel.uiState.value.viewedCampsite}")
        println("valid_CanLeaveCampsiteLottery: " + "Currently viewed campsite lottery waitlist: ${lotteryRepository.listLotteries(campsiteId = "campsite-lakeside-loop").first()[0].waitingList.entrantList}")
        assertEquals(viewModel.uiState.value.viewedCampsite.id, campId)
        assertEquals(viewModel.uiState.value.mainButtonState, CampsiteDetailsMainButtonState.LEAVE)
        viewModel.updateButtonState()

        advanceUntilIdle()

        assertEquals(CampsiteDetailsMainButtonState.JOIN, viewModel.uiState.value.mainButtonState)
    }
    @Test
    fun valid_CanJoinAndLeaveCampsiteLottery() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }
        val campId = "camp-a"
        val camp: Campsite = Campsite(
            id = campId,
            availability = DateRange(LocalDate.now().minusDays(1), LocalDate.now().plusDays(1)),
        )
        val lottery: Lottery = Lottery(
            id = "lottery-c",
            campsiteIds = mutableListOf(campId),
            registrationPeriod = DateRange(LocalDate.now().minusDays(1), LocalDate.now().plusDays(1)),
            reservationPeriod = DateRange(LocalDate.now().plusDays(2), LocalDate.now().plusDays(3)),
            stage = LotteryStatus.OPEN
        )

        lotteryRepository.add(lottery)
        repository.add(camp)

        viewModel.updateViewedCampSiteId(campId)

        println(repository.get(campId))

        advanceUntilIdle()

        println("valid_CanJoinAndLeaveCampsiteLottery: " + "Attempting to leave campsite ${viewModel.uiState.value.viewedCampsite}")
        println("valid_CanJoinAndLeaveCampsiteLottery: " + "Currently viewed campsite lottery waitlist: ${lotteryRepository.listLotteries(campsiteId = "campsite-lakeside-loop").first()[0].waitingList.entrantList}")
        assertEquals(campId, viewModel.uiState.value.viewedCampsite.id)
        assertEquals(CampsiteDetailsMainButtonState.JOIN, viewModel.uiState.value.mainButtonState)
        viewModel.updateButtonState()

        advanceUntilIdle()

        assertEquals(CampsiteDetailsMainButtonState.LEAVE, viewModel.uiState.value.mainButtonState)
        val updatedLottery = lotteryRepository.get("lottery-c")
        assert(updatedLottery?.waitingList?.entrantList?.contains("entrant-user") == true)

        viewModel.updateButtonState()

        advanceUntilIdle()

        assertEquals(CampsiteDetailsMainButtonState.JOIN, viewModel.uiState.value.mainButtonState)
        val leftLottery = lotteryRepository.get("lottery-c")
        assert(leftLottery?.waitingList?.entrantList?.contains("entrant-user") == false)

    }

    // US 02.02.01: only the campsite's owner sees the QR code button.
    @Test
    fun isViewerOwner_trueForOwner() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }
        repository.add(Campsite(id = "camp-owned", ownerId = "entrant-user", name = "Mine"))

        viewModel.updateViewedCampSiteId("camp-owned")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isViewerOwner)
        assertFalse(viewModel.uiState.value.notFound)
    }

    @Test
    fun isViewerOwner_falseForOtherUser() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }
        repository.add(Campsite(id = "camp-theirs", ownerId = "someone-else", name = "Theirs"))

        viewModel.updateViewedCampSiteId("camp-theirs")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isViewerOwner)
        assertFalse(viewModel.uiState.value.notFound)
    }

    // US 02.02.01: a QR code for a deleted campsite shows "not found" instead of crashing.
    @Test
    fun missingCampsite_isNotFoundAndNotOwned() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }

        viewModel.updateViewedCampSiteId("no-such-campsite")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notFound)
        assertFalse(viewModel.uiState.value.isViewerOwner)
        assertEquals(CampsiteDetailsMainButtonState.UNAVAILABLE, viewModel.uiState.value.mainButtonState)
    }

    @Test
    fun blankCampsiteId_isNotNotFound() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {  }
        }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.notFound)
        assertFalse(viewModel.uiState.value.isViewerOwner)
    }

    @Test
    fun rateWithReview_savesTrimmedReview_andShowsItAsMine() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.updateViewedCampSiteId("campsite-pine-ridge")
        testScheduler.advanceUntilIdle()

        viewModel.onCreateRating(4f, "  Quiet spot, great lake view  ")
        testScheduler.advanceUntilIdle()

        val saved = ratingRepository.get(RatingRepository.idFor("entrant-user", "campsite-pine-ridge"))
        assertEquals("Quiet spot, great lake view", saved?.review)
        val state = viewModel.uiState.value
        assertTrue(state.hasGivenRating)
        assertEquals(1, state.ratingCount)
        assertTrue(state.reviews.single().isMine)
    }

    @Test
    fun rateWithStarsOnly_savesNoReview_andCountsTheRating() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.updateViewedCampSiteId("campsite-pine-ridge")
        testScheduler.advanceUntilIdle()

        viewModel.onCreateRating(5f)
        testScheduler.advanceUntilIdle()

        val saved = ratingRepository.get(RatingRepository.idFor("entrant-user", "campsite-pine-ridge"))
        assertEquals(5f, saved!!.score)
        assertFalse(saved.hasReview)
        assertEquals(1, viewModel.uiState.value.ratingCount)
        // Shown to its author only, so they can delete it.
        assertTrue(viewModel.uiState.value.reviews.single().isMine)
    }

    @Test
    fun reviewsList_showsOtherCampersReviewsWithNames_ownFirst_andSkipsStarOnly() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        ratingRepository.add(
            Rating(id = "r-priya", userId = "entrant-priya", campsiteId = "campsite-pine-ridge", score = 3f, review = "Bit noisy")
        )
        ratingRepository.add(
            Rating(id = "r-bobby", userId = "owner-bobby", campsiteId = "campsite-pine-ridge", score = 5f)
        )
        ratingRepository.add(
            Rating(id = "r-other", userId = "entrant-priya", campsiteId = "campsite-lakeside-loop", score = 2f, review = "Elsewhere")
        )
        viewModel.updateViewedCampSiteId("campsite-pine-ridge")
        viewModel.onCreateRating(4f, "Loved it")
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.ratingCount)
        assertEquals(listOf("Loved it", "Bit noisy"), state.reviews.map { it.rating.review })
        assertTrue(state.reviews[0].isMine)
        assertEquals("Priya Shah", state.reviews[1].authorName)
        assertFalse(state.reviews[1].isMine)
    }

    @Test
    fun tooLongReview_isCutToTheLimit() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.updateViewedCampSiteId("campsite-pine-ridge")
        testScheduler.advanceUntilIdle()

        viewModel.onCreateRating(3f, "x".repeat(Rating.MAX_REVIEW_LENGTH + 50))
        testScheduler.advanceUntilIdle()

        val saved = ratingRepository.get(RatingRepository.idFor("entrant-user", "campsite-pine-ridge"))
        assertEquals(Rating.MAX_REVIEW_LENGTH, saved?.review?.length)
    }

    @Test
    fun deleteMyRating_removesMyReview_andLetsMeRateAgain() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        ratingRepository.add(
            Rating(id = "r-priya", userId = "entrant-priya", campsiteId = "campsite-pine-ridge", score = 3f, review = "Bit noisy")
        )
        viewModel.updateViewedCampSiteId("campsite-pine-ridge")
        viewModel.onCreateRating(4f, "Loved it")
        testScheduler.advanceUntilIdle()

        viewModel.deleteMyRating()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.hasGivenRating)
        assertEquals(1, state.ratingCount)
        assertEquals(listOf("Bit noisy"), state.reviews.map { it.rating.review })
        assertEquals(3f, state.viewedCampsiteScore)
        // Someone else's review is untouched.
        assertTrue(ratingRepository.get("r-priya") != null)
    }

    @Test
    fun otherCampersStarOnlyRatings_areNotShownAsReviews() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        ratingRepository.add(Rating(id = "r-priya", userId = "entrant-priya", campsiteId = "campsite-pine-ridge", score = 3f))
        viewModel.updateViewedCampSiteId("campsite-pine-ridge")
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.reviews.isEmpty())
    }
}
