package com.campsitereservationapp.ui.owner

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Unit tests for [SharedLotteriesViewModel].
 *
 * **Purpose:** checks that the shared lotteries board lists the right lotteries and free
 * campsites, and that adding and withdrawing campsites work and report refusals (US 02.04.08).
 *
 * **Design rationale:** repositories are backed by [MockDataSource], so tests never touch
 * Firestore. The state is collected in the background so its WhileSubscribed flow runs.
 *
 * **Outstanding issues:** none.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedLotteriesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var lotteryRepository: LotteryRepository
    private lateinit var viewModel: SharedLotteriesViewModel

    private val regPeriod = DateRange(LocalDate.now().plusDays(1), LocalDate.now().plusDays(5))
    private val resPeriod = DateRange(LocalDate.now().plusDays(6), LocalDate.now().plusDays(10))

    private fun lottery(id: String, ownerId: String, campsiteId: String, shared: Boolean) = Lottery(
        id = id,
        ownerId = ownerId,
        campsiteIds = mutableListOf(campsiteId),
        registrationPeriod = regPeriod,
        reservationPeriod = resPeriod,
        stage = LotteryStatus.DRAFT,
        shared = shared,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        campsiteRepository = CampsiteRepository(
            MockDataSource(
                listOf(
                    Campsite(id = "camp-host", ownerId = "owner-host", name = "Host Camp"),
                    Campsite(id = "camp-private", ownerId = "owner-host", name = "Private Camp"),
                    Campsite(id = "camp-mine-1", ownerId = "owner-me", name = "Mine One"),
                    Campsite(id = "camp-mine-2", ownerId = "owner-me", name = "Mine Two"),
                )
            )
        )
        lotteryRepository = LotteryRepository(
            MockDataSource(
                listOf(
                    lottery("lottery-shared", "owner-host", "camp-host", shared = true),
                    lottery("lottery-private", "owner-host", "camp-private", shared = false),
                )
            ),
            campsiteRepository,
        )
        viewModel = SharedLotteriesViewModel(lotteryRepository, campsiteRepository, "owner-me")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun listsOnlySharedDraftsAndFreeCampsites() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("lottery-shared"), state.joinable.map { it.lottery.id })
        assertEquals(listOf("Host Camp"), state.joinable.single().hostCampsiteNames)
        assertTrue(state.joined.isEmpty())
        assertEquals(listOf("camp-mine-1", "camp-mine-2"), state.freeCampsites.map { it.id })
    }

    @Test
    fun addingCampsites_movesLotteryToJoined() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.startAdding("lottery-shared")
        viewModel.toggleCampsite("camp-mine-1")
        viewModel.confirmAdding()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.joinable.isEmpty())
        assertEquals(listOf("Mine One"), state.joined.single().myCampsiteNames)
        assertTrue(state.joined.single().canWithdraw)
        assertEquals(listOf("camp-mine-2"), state.freeCampsites.map { it.id })
        assertNull(state.addingToLotteryId)
        assertEquals(SharedLotteriesViewModel.ADDED, state.message)
    }

    @Test
    fun confirmAdding_withNothingPicked_asksToPick() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        viewModel.startAdding("lottery-shared")
        viewModel.confirmAdding()
        advanceUntilIdle()

        assertEquals(SharedLotteriesViewModel.PICK_ONE, viewModel.uiState.value.message)
        assertEquals(listOf("camp-host"), lotteryRepository.get("lottery-shared")!!.campsiteIds)
    }

    @Test
    fun addingToOpenedLottery_reportsFailure() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        viewModel.startAdding("lottery-shared")
        viewModel.toggleCampsite("camp-mine-1")
        // The host opens the lottery before the owner confirms.
        lotteryRepository.update(lotteryRepository.get("lottery-shared")!!.opened()!!)
        viewModel.confirmAdding()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SharedLotteriesViewModel.ADD_FAILED, state.message)
        assertFalse(state.isWorking)
        assertEquals("lottery-shared", state.addingToLotteryId)
    }

    @Test
    fun toggleCampsite_twice_unpicksIt() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        viewModel.startAdding("lottery-shared")
        viewModel.toggleCampsite("camp-mine-1")
        viewModel.toggleCampsite("camp-mine-1")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.selectedCampsiteIds.isEmpty())
    }

    @Test
    fun withdraw_returnsLotteryToJoinable() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-me", listOf("camp-mine-1"))
        advanceUntilIdle()

        viewModel.withdraw("lottery-shared")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.joined.isEmpty())
        assertEquals(listOf("lottery-shared"), state.joinable.map { it.lottery.id })
        assertEquals(SharedLotteriesViewModel.WITHDRAWN, state.message)
    }

    @Test
    fun openedLotteryYouJoined_cantBeWithdrawnFrom() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-me", listOf("camp-mine-1"))
        lotteryRepository.update(lotteryRepository.get("lottery-shared")!!.opened()!!)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.joined.single().canWithdraw)

        viewModel.withdraw("lottery-shared")
        advanceUntilIdle()

        assertEquals(SharedLotteriesViewModel.WITHDRAW_FAILED, viewModel.uiState.value.message)
    }

    @Test
    fun ownSharedLottery_isNotListedAsJoinable() = runTest {
        val hostViewModel = SharedLotteriesViewModel(lotteryRepository, campsiteRepository, "owner-host")
        backgroundScope.launch(testDispatcher) { hostViewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(hostViewModel.uiState.value.joinable.isEmpty())
    }
}
