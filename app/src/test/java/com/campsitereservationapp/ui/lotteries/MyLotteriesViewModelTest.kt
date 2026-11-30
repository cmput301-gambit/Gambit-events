package com.campsitereservationapp.ui.lotteries

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.model.WaitingList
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
 * Unit tests for [MyLotteriesViewModel].
 *
 * **Purpose:** checks that the entrant sees only the lotteries they joined,
 * with the right status for each (waiting, drawing, won, booked, not
 * selected, declined), winners first, and the campsite names on each card.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MyLotteriesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val priya = "entrant-priya"
    private val registration = DateRange(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 10))
    private val stay = DateRange(LocalDate.of(2027, 7, 2), LocalDate.of(2027, 7, 6))

    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var lotteryRepository: LotteryRepository
    private lateinit var reservationRepository: ReservationRepository
    private lateinit var viewModel: MyLotteriesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        campsiteRepository = CampsiteRepository(MockDataSource())
        lotteryRepository = LotteryRepository(MockDataSource(), campsiteRepository)
        reservationRepository = ReservationRepository(MockDataSource())
        viewModel = MyLotteriesViewModel(lotteryRepository, campsiteRepository, reservationRepository, priya)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun lottery(
        id: String,
        campsiteIds: List<String>,
        stage: LotteryStatus,
        waitingList: WaitingList,
        closes: LocalDate = registration.finish,
    ) = Lottery(
        id = id,
        ownerId = "owner-bobby",
        campsiteIds = campsiteIds.toMutableList(),
        registrationPeriod = DateRange(registration.start, closes),
        reservationPeriod = stay,
        stage = stage,
        waitingList = waitingList,
    )

    @Test
    fun startsLoadingThenShowsEmptyListForNewEntrant() = runTest {
        assertTrue(viewModel.uiState.value.isLoading)
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.lotteries.isEmpty())
    }

    @Test
    fun showsEachJoinedLotteryWithItsStatusWinnersFirst() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        campsiteRepository.add(Campsite(id = "camp-pine", ownerId = "owner-bobby", name = "Pine Ridge", capacity = 6))
        campsiteRepository.add(Campsite(id = "camp-aspen", ownerId = "owner-bobby", name = "Aspen Hollow", capacity = 4))
        // Waiting, closing later than the other waiting one.
        lotteryRepository.add(
            lottery("lot-open-late", listOf("camp-pine", "camp-aspen"), LotteryStatus.OPEN,
                WaitingList(entrantList = listOf(priya)), closes = LocalDate.of(2027, 6, 20))
        )
        lotteryRepository.add(
            lottery("lot-open-soon", listOf("camp-aspen"), LotteryStatus.OPEN, WaitingList(entrantList = listOf(priya)))
        )
        lotteryRepository.add(
            lottery("lot-won", listOf("camp-pine"), LotteryStatus.CLOSED,
                WaitingList(entrantList = listOf(priya, "u2"), entrantWinners = listOf(priya), entrantLosers = listOf("u2")))
        )
        lotteryRepository.add(
            lottery("lot-lost", listOf("camp-pine"), LotteryStatus.CLOSED,
                WaitingList(entrantList = listOf(priya), entrantLosers = listOf(priya)))
        )
        // Someone else's lottery is left out.
        lotteryRepository.add(
            lottery("lot-other", listOf("camp-pine"), LotteryStatus.OPEN, WaitingList(entrantList = listOf("u2")))
        )
        advanceUntilIdle()

        val items = viewModel.uiState.value.lotteries
        assertEquals(listOf("lot-won", "lot-open-soon", "lot-open-late", "lot-lost"), items.map { it.lotteryId })
        assertEquals(
            listOf(MyLotteryStatus.WON, MyLotteryStatus.WAITING, MyLotteryStatus.WAITING, MyLotteryStatus.NOT_SELECTED),
            items.map { it.status },
        )
        val shared = items.first { it.lotteryId == "lot-open-late" }
        assertEquals("Pine Ridge, Aspen Hollow", shared.campsiteNames)
        assertEquals("camp-pine", shared.campsiteId)
        assertEquals(stay, shared.stay)
    }

    @Test
    fun winnerWithActiveBookingShowsBooked() {
        val won = lottery("lot-won", listOf("camp-pine"), LotteryStatus.CLOSED,
            WaitingList(entrantList = listOf(priya), entrantWinners = listOf(priya)))
        val booking = Reservation(id = "res-1", entrantId = priya, campsiteId = "camp-pine", lotteryId = "lot-won", dates = stay)

        assertEquals(MyLotteryStatus.BOOKED, MyLotteriesViewModel.statusOf(won, priya, listOf(booking)))
        // A cancelled booking doesn't count, so they can book again.
        val cancelled = booking.copy(status = ReservationStatus.CANCELLED)
        assertEquals(MyLotteryStatus.WON, MyLotteriesViewModel.statusOf(won, priya, listOf(cancelled)))
        // A booking from a different lottery doesn't count either.
        val other = booking.copy(lotteryId = "lot-other")
        assertEquals(MyLotteryStatus.WON, MyLotteriesViewModel.statusOf(won, priya, listOf(other)))
    }

    @Test
    fun winnerWhoseBookingWasRejectedShowsRejectedNotWon() {
        val won = lottery("lot-won", listOf("camp-pine"), LotteryStatus.CLOSED,
            WaitingList(entrantList = listOf(priya), entrantWinners = listOf(priya)))
        val rejected = Reservation(
            id = "res-1", entrantId = priya, campsiteId = "camp-pine", lotteryId = "lot-won", dates = stay,
            status = ReservationStatus.REJECTED, rejectionReason = "Forest fire closure",
        )

        // The reserve page blocks rebooking after a rejection, so the card mustn't offer "Book".
        assertEquals(MyLotteryStatus.REJECTED, MyLotteriesViewModel.statusOf(won, priya, listOf(rejected)))
        // A rejection from a different lottery doesn't count.
        assertEquals(
            MyLotteryStatus.WON,
            MyLotteriesViewModel.statusOf(won, priya, listOf(rejected.copy(lotteryId = "lot-other"))),
        )
    }

    @Test
    fun declinedAndDrawPendingStatuses() {
        val declined = lottery("lot-1", listOf("camp-pine"), LotteryStatus.CLOSED,
            WaitingList(entrantList = listOf(priya), entrantsDeclined = listOf(priya)))
        val awaitingDraw = lottery("lot-2", listOf("camp-pine"), LotteryStatus.DRAWN,
            WaitingList(entrantList = listOf(priya)))

        assertEquals(MyLotteryStatus.DECLINED, MyLotteriesViewModel.statusOf(declined, priya, emptyList()))
        assertEquals(MyLotteryStatus.DRAWING, MyLotteriesViewModel.statusOf(awaitingDraw, priya, emptyList()))
    }

    @Test
    fun lotteryWhoseCampsitesWereRemovedStillShows() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        lotteryRepository.add(
            lottery("lot-gone", listOf("camp-deleted"), LotteryStatus.OPEN, WaitingList(entrantList = listOf(priya)))
        )
        advanceUntilIdle()

        val item = viewModel.uiState.value.lotteries.single()
        assertEquals("Removed campsite", item.campsiteNames)
        assertEquals("", item.campsiteId)
    }
}
