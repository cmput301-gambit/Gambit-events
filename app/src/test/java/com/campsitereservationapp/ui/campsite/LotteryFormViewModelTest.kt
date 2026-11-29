package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
 * Unit tests for [LotteryFormViewModel]'s shared lottery behaviour (US 02.04.08).
 *
 * **Purpose:** checks that the form knows whether the viewer is the host, that only the host
 * can save, share or remove co-owners, and that a co-owner can withdraw.
 *
 * **Design rationale:** repositories are backed by [MockDataSource], so tests never touch
 * Firestore.
 *
 * **Outstanding issues:** the rest of the form (dates, winner count) is covered by its
 * screens only.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LotteryFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var lotteryRepository: LotteryRepository

    private val regPeriod = DateRange(LocalDate.now().plusDays(1), LocalDate.now().plusDays(5))
    private val resPeriod = DateRange(LocalDate.now().plusDays(6), LocalDate.now().plusDays(10))

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(testDispatcher)
        campsiteRepository = CampsiteRepository(
            MockDataSource(
                listOf(
                    Campsite(id = "camp-host", ownerId = "owner-host", name = "Host Camp"),
                    Campsite(id = "camp-guest", ownerId = "owner-guest", name = "Guest Camp"),
                )
            )
        )
        lotteryRepository = LotteryRepository(MockDataSource(), campsiteRepository)
        lotteryRepository.add(
            Lottery(
                id = "lottery-shared",
                ownerId = "owner-host",
                campsiteIds = mutableListOf("camp-host"),
                registrationPeriod = regPeriod,
                reservationPeriod = resPeriod,
                stage = LotteryStatus.DRAFT,
                winnerAmount = 2,
                shared = true,
            )
        )
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-guest"))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun formFor(userId: String) =
        LotteryFormViewModel(lotteryRepository, campsiteRepository, userId, "lottery-shared")

    @Test
    fun host_seesCoOwnersAndSharing() = runTest {
        val viewModel = formFor("owner-host")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isHost)
        assertTrue(state.shared)
        assertEquals(listOf(CoOwnerCampsites("owner-guest", listOf("Guest Camp"))), state.coOwners)
    }

    @Test
    fun host_cantUnshareWhileCoOwnersRemain() = runTest {
        val viewModel = formFor("owner-host")
        advanceUntilIdle()

        viewModel.onSharedChange(false)

        assertTrue(viewModel.uiState.value.shared)
    }

    @Test
    fun coOwner_isNotHost_andCantSave() = runTest {
        val viewModel = formFor("owner-guest")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isHost)

        viewModel.onWinnerAmountChange("9")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(2, lotteryRepository.get("lottery-shared")!!.winnerAmount)
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun coOwner_withdraw_removesTheirCampsites() = runTest {
        val viewModel = formFor("owner-guest")
        advanceUntilIdle()

        viewModel.withdraw()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(listOf("camp-host"), lotteryRepository.get("lottery-shared")!!.campsiteIds)
    }

    @Test
    fun coOwner_withdrawAfterOpening_showsError() = runTest {
        lotteryRepository.update(lotteryRepository.get("lottery-shared")!!.opened()!!)
        val viewModel = formFor("owner-guest")
        advanceUntilIdle()

        viewModel.withdraw()
        advanceUntilIdle()

        assertEquals(LotteryFormViewModel.WITHDRAW_FAILED, viewModel.uiState.value.actionError)
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun host_removeCoOwner_updatesFormAndLottery() = runTest {
        val viewModel = formFor("owner-host")
        advanceUntilIdle()

        viewModel.removeCoOwner("owner-guest")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.coOwners.isEmpty())
        assertEquals(listOf("camp-host"), state.campsiteIds)
        assertEquals(listOf("camp-host"), lotteryRepository.get("lottery-shared")!!.campsiteIds)
    }

    private fun newForm() = LotteryFormViewModel(lotteryRepository, campsiteRepository, "owner-host")

    @Test
    fun creating_sharingSetsStageToDraft_andOnlyOffersDraft() = runTest {
        val viewModel = newForm()
        viewModel.onStageChange("OPEN")

        viewModel.onSharedChange(true)

        assertEquals("DRAFT", viewModel.uiState.value.lotteryStage)
        assertEquals(listOf("DRAFT"), viewModel.stageOptions())
        viewModel.onStageChange("OPEN")
        assertEquals("DRAFT", viewModel.uiState.value.lotteryStage)
    }

    @Test
    fun creating_unshared_offersEveryStage() = runTest {
        val viewModel = newForm()

        viewModel.onStageChange("OPEN")

        assertEquals("OPEN", viewModel.uiState.value.lotteryStage)
        assertEquals(listOf("DRAFT", "OPEN", "DRAWN"), viewModel.stageOptions())
    }

    @Test
    fun creating_sharedLottery_savesAsDraft() = runTest {
        val viewModel = newForm()
        viewModel.onCampsitesChangeAdd("camp-host")
        viewModel.onWinnerAmountChange("1")
        viewModel.onSharedChange(true)

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val created = lotteryRepository.getAll().single { it.id != "lottery-shared" }
        assertTrue(created.shared)
        assertEquals(LotteryStatus.DRAFT, created.stage)
    }

    @Test
    fun editing_sharedLottery_hostCanOpenIt() = runTest {
        val viewModel = formFor("owner-host")
        advanceUntilIdle()

        viewModel.onStageChange("OPEN")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(LotteryStatus.OPEN, lotteryRepository.get("lottery-shared")!!.stage)
    }

    private suspend fun addUnsharedLottery(id: String, stage: LotteryStatus) {
        lotteryRepository.add(
            Lottery(
                id = id,
                ownerId = "owner-host",
                campsiteIds = mutableListOf("camp-host"),
                registrationPeriod = regPeriod,
                reservationPeriod = resPeriod,
                stage = stage,
            )
        )
    }

    private fun editFormFor(lotteryId: String) =
        LotteryFormViewModel(lotteryRepository, campsiteRepository, "owner-host", lotteryId)

    @Test
    fun editing_sharingADraft_forcesDraftUntilSaved() = runTest {
        addUnsharedLottery("lottery-plain", LotteryStatus.DRAFT)
        val viewModel = editFormFor("lottery-plain")
        advanceUntilIdle()
        viewModel.onStageChange("OPEN")

        viewModel.onSharedChange(true)

        assertEquals("DRAFT", viewModel.uiState.value.lotteryStage)
        assertEquals(listOf("DRAFT"), viewModel.stageOptions())
        viewModel.save()
        advanceUntilIdle()
        val saved = lotteryRepository.get("lottery-plain")!!
        assertTrue(saved.shared)
        assertEquals(LotteryStatus.DRAFT, saved.stage)
    }

    @Test
    fun editing_openLottery_cantBeShared() = runTest {
        addUnsharedLottery("lottery-open", LotteryStatus.OPEN)
        val viewModel = editFormFor("lottery-open")
        advanceUntilIdle()

        assertFalse(viewModel.canTurnOnSharing())
        viewModel.onSharedChange(true)

        assertFalse(viewModel.uiState.value.shared)
        assertEquals("OPEN", viewModel.uiState.value.lotteryStage)
    }

    @Test
    fun editing_alreadySharedDraft_offersOpen() = runTest {
        val viewModel = formFor("owner-host")
        advanceUntilIdle()

        assertFalse(viewModel.isNewlyShared())
        assertEquals(listOf("DRAFT", "OPEN", "DRAWN"), viewModel.stageOptions())
    }

    @Test
    fun host_save_keepsCoOwnerCampsites() = runTest {
        val viewModel = formFor("owner-host")
        advanceUntilIdle()

        viewModel.onWinnerAmountChange("3")
        viewModel.save()
        advanceUntilIdle()

        val saved = lotteryRepository.get("lottery-shared")!!
        assertEquals(3, saved.winnerAmount)
        assertEquals(listOf("camp-host", "camp-guest"), saved.campsiteIds)
        assertEquals(listOf("owner-guest"), saved.coOwnerIds)
    }
}
