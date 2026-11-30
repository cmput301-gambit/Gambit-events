package com.campsitereservationapp.ui.campsite

import android.util.Log
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Message
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.User
import com.campsitereservationapp.model.WaitingList
import com.campsitereservationapp.service.NotificationHandler
import com.campsitereservationapp.ui.owner.OwnerWaitlistViewModel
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Unit tests for [com.campsitereservationapp.ui.owner.OwnerWaitlistViewModel].
 *
 * **Purpose:** checks an owner sees only their own lotteries, with the
 * campsite name and the names of everyone on each waitlist, and that the
 * screen shows loading until data arrives (US 02.09.01).
 *
 * **Design rationale:** repositories backed by [MockDataSource], so nothing
 * touches Firestore.
 *
 * **Outstanding issues:** None.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OwnerWaitlistViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var lotteryRepository: LotteryRepository
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var userRepository: UserRepository
    private lateinit var messageRepository: MessageRepository
    private lateinit var reservationRepository: ReservationRepository
    private lateinit var imageRepository: ImageRepository

    private val registrationPeriod = DateRange(LocalDate.now().plusDays(1), LocalDate.now().plusDays(5))
    private val reservationPeriod = DateRange(LocalDate.now().plusDays(6), LocalDate.now().plusDays(8))

    private val bobbysLottery = Lottery(
        "lottery-pine-ridge",
        ownerId = "owner-bobby",
        campsiteIds = mutableListOf("campsite-pine-ridge"),
        registrationPeriod = registrationPeriod,
        reservationPeriod = reservationPeriod,
        stage = LotteryStatus.OPEN,
        waitingList = WaitingList(mutableListOf("entrant-priya", "entrant-ali")),
    )
    private val jillsLottery = Lottery(
        "lottery-aspen-hollow",
        ownerId = "owner-jill",
        campsiteIds = mutableListOf("campsite-aspen-hollow"),
        registrationPeriod = registrationPeriod,
        reservationPeriod = reservationPeriod,
        stage = LotteryStatus.OPEN,
        waitingList = WaitingList(mutableListOf("entrant-ben")),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        campsiteRepository = CampsiteRepository(MockDataSource(listOf(
            Campsite("campsite-pine-ridge", ownerId = "owner-bobby", name = "Pine Ridge"),
            Campsite("campsite-aspen-hollow", ownerId = "owner-jill", name = "Aspen Hollow"),
        )))
        imageRepository = ImageRepository(MockDataSource(listOf(
            Image("img-priya", "entrant-priya", ImageKind.PROFILE, "entrant-priya", "priya-jpeg"),
        )))
        userRepository = UserRepository(MockDataSource(listOf(
            User(id = "entrant-priya", name = "Priya Shah", profileImageId = "img-priya"),
            User(id = "entrant-ali", name = "Ali Khan"),
        )))
        lotteryRepository = LotteryRepository(
            MockDataSource(listOf(bobbysLottery, jillsLottery)), campsiteRepository)
        messageRepository = MessageRepository(MockDataSource(listOf(
            Message(id="message-bobby", reservationId="reservation-bobby"),



        )))
        reservationRepository = ReservationRepository(MockDataSource(listOf(
            Reservation(id="reservation-bobby", lotteryId=bobbysLottery.id, dates = DateRange(
                LocalDate.now(), LocalDate.now().plusDays(1))),
        )))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModelFor(ownerId: String) =
        OwnerWaitlistViewModel(lotteryRepository, campsiteRepository, userRepository, ownerId, reservationRepository,
            messageRepository, imageRepository)

    private fun TestScope.startCollecting(viewModel: OwnerWaitlistViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
    }

    @Test
    fun ownerSeesOnlyTheirOwnLotteries() = runTest {
        val viewModel = viewModelFor("owner-bobby")
        startCollecting(viewModel)
        advanceUntilIdle()

        val lotteries = viewModel.uiState.value.lotteries
        assertEquals(1, lotteries.size)
        assertEquals("lottery-pine-ridge", lotteries[0].lotteryId)
        assertEquals("Pine Ridge", lotteries[0].campsiteNames)
    }

    @Test
    fun waitlistShowsEntrantNames() = runTest {
        val viewModel = viewModelFor("owner-bobby")
        startCollecting(viewModel)
        advanceUntilIdle()

        assertEquals(listOf("Priya Shah", "Ali Khan"), viewModel.uiState.value.lotteries[0].entrantNames)
    }

    @Test
    fun waitlistShowsProfilePicturesWhereSet() = runTest {
        val viewModel = viewModelFor("owner-bobby")
        startCollecting(viewModel)
        advanceUntilIdle()

        // Priya has a picture; Ali doesn't, so the screen shows the placeholder.
        assertEquals(listOf("priya-jpeg", null), viewModel.uiState.value.lotteries[0].entrants.map { it.picture })
    }

    @Test
    fun entrantWithNoSavedName_showsTheirId() = runTest {
        val viewModel = viewModelFor("owner-jill")
        startCollecting(viewModel)
        advanceUntilIdle()

        assertEquals(listOf("entrant-ben"), viewModel.uiState.value.lotteries[0].entrantNames)
    }

    @Test
    fun ownerWithNoLotteries_seesEmptyList() = runTest {
        val viewModel = viewModelFor("owner-sam")
        startCollecting(viewModel)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.lotteries.isEmpty())
    }

    @Test
    fun someoneJoining_showsUpOnTheWaitlist() = runTest {
        val viewModel = viewModelFor("owner-bobby")
        startCollecting(viewModel)
        advanceUntilIdle()

        lotteryRepository.update(bobbysLottery.copy(
            waitingList = WaitingList(mutableListOf("entrant-priya", "entrant-ali", "entrant-ben"))))
        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.lotteries[0].entrantNames.size)
    }

    @Test
    fun beforeDataArrives_isLoading() = runTest {
        val viewModel = viewModelFor("owner-bobby")

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun afterDataArrives_stopsLoading() = runTest {
        val viewModel = viewModelFor("owner-sam")
        startCollecting(viewModel)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.lotteries.isEmpty())
    }

    // ---- Draw Now ----

    private fun useDrawingRepository() {
        lotteryRepository = LotteryRepository(
            MockDataSource(listOf(bobbysLottery, jillsLottery)),
            campsiteRepository,
            NotificationHandler(NotificationRepository(MockDataSource())),
        )
    }




    @Test
    fun confirmDraw_drawsTheLotteryAndHidesTheButton() = runTest {
        useDrawingRepository()
        val viewModel = viewModelFor("owner-bobby")
        startCollecting(viewModel)
        viewModel.requestDraw(bobbysLottery.id)
        viewModel.confirmDraw()
        advanceUntilIdle()

        val drawn = lotteryRepository.get(bobbysLottery.id)!!
        assertEquals(LotteryStatus.CLOSED, drawn.stage)
        assertEquals(1, drawn.waitingList.entrantWinners.size)
        val shown = viewModel.uiState.value.lotteries[0]
        assertEquals(LotteryStatus.CLOSED, shown.stage)
        assertFalse(shown.canDrawNow)
        assertNull(viewModel.uiState.value.lotteryPendingDraw)
    }

    @Test
    fun cleanupAfterDeletion() = runTest {
        val viewModel = viewModelFor("owner-bobby")
        startCollecting(viewModel)
        viewModel.requestRemoval(bobbysLottery.id)
        viewModel.confirmRemoval()
        advanceUntilIdle()
        assert(reservationRepository.get("reservation-bobby")==null)
        assert(messageRepository.get("message-bobby")==null)
    }
}