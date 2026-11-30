package com.campsitereservationapp.data

import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.model.WaitingList
import com.campsitereservationapp.service.NotificationHandler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Unit tests for [LotteryRepository].
 *
 * **Purpose:** verifies that [LotteryRepository] correctly handles saving, updating,
 * and deleting lotteries, including campsite deletions via [LotteryRepository.deleteByCampsite],
 * leaving a waiting list (US 01.02.02), and shared lotteries (US 02.04.08).
 *
 *  *
 *  * **Design rationale:** each test gets fresh repositories backed by
 *  * [MockDataSource], so tests never touch Firestore and can't affect each
 *  * other. Draw tests pass a fixed date so they behave the same on any day.
 *  *
 *  * **Outstanding issues:** None.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LotteryRepositoryTest {

    private lateinit var campsiteRepository: CampsiteRepository
    private lateinit var lotteryRepository: LotteryRepository

    private val regPeriod = DateRange(LocalDate.now().plusDays(1), LocalDate.now().plusDays(5))
    private val resPeriod = DateRange(LocalDate.now().plusDays(6), LocalDate.now().plusDays(10))

    @Before
    fun setUp() {
        campsiteRepository = CampsiteRepository(MockDataSource())
        lotteryRepository = LotteryRepository(MockDataSource(), campsiteRepository)
    }

    @Test
    fun deleteByCampsite_deletesLottery_whenOnlyThatCampsiteIsInLottery() = runTest {
        val lottery = Lottery(
            id = "lottery-101",
            ownerId = "owner-dana",
            campsiteIds = mutableListOf("camp-alpha"),
            registrationPeriod = regPeriod,
            reservationPeriod = resPeriod,
            stage = LotteryStatus.OPEN
        )
        lotteryRepository.add(lottery)

        assertEquals(1, lotteryRepository.getAll().size)

        lotteryRepository.deleteByCampsite("camp-alpha")

        assertTrue(lotteryRepository.getAll().isEmpty())
    }

    @Test
    fun deleteByCampsite_removesCampsiteId_whenMultiCampsiteLottery() = runTest {
        val lottery = Lottery(
            id = "lottery-102",
            ownerId = "owner-dana",
            campsiteIds = mutableListOf("camp-alpha", "camp-beta"),
            registrationPeriod = regPeriod,
            reservationPeriod = resPeriod,
            stage = LotteryStatus.OPEN
        )
        lotteryRepository.add(lottery)

        lotteryRepository.deleteByCampsite("camp-alpha")

        val remaining = lotteryRepository.getAll()
        assertEquals(1, remaining.size)
        assertEquals(listOf("camp-beta"), remaining[0].campsiteIds)
    }

    @Test
    fun deleteByCampsite_doesNotAffectUnrelatedLotteries() = runTest {
        val lottery1 = Lottery(
            id = "lottery-1",
            ownerId = "owner-dana",
            campsiteIds = mutableListOf("camp-alpha"),
            registrationPeriod = regPeriod,
            reservationPeriod = resPeriod
        )
        val lottery2 = Lottery(
            id = "lottery-2",
            ownerId = "owner-dana",
            campsiteIds = mutableListOf("camp-beta"),
            registrationPeriod = regPeriod,
            reservationPeriod = resPeriod
        )
        lotteryRepository.add(lottery1)
        lotteryRepository.add(lottery2)

        lotteryRepository.deleteByCampsite("camp-alpha")

        val remaining = lotteryRepository.getAll()
        assertEquals(1, remaining.size)
        assertEquals("lottery-2", remaining[0].id)
    }

    private fun openLotteryWith(entrants: List<String>) = Lottery(
        id = "lottery-moose", ownerId = "owner-jill", campsiteIds = mutableListOf("camp-alpha"),
        registrationPeriod = regPeriod, reservationPeriod = resPeriod,
        stage = LotteryStatus.OPEN, winnerAmount = 1,
        waitingList = WaitingList(entrantList = entrants, entrantCap = 2, isFull = entrants.size == 2),
    )

    @Test
    fun leaveWaitingList_removesTheEntrantAndSaves() = runTest {
        lotteryRepository.add(openLotteryWith(listOf("entrant-priya", "entrant-noah")))

        lotteryRepository.leaveWaitingList("lottery-moose", "entrant-priya")

        val saved = lotteryRepository.get("lottery-moose")!!
        assertEquals(listOf("entrant-noah"), saved.waitingList.entrantList)
        assertFalse(saved.waitingList.isFull)
    }

    @Test
    fun leaveWaitingList_freesASpotForSomeoneElse() = runTest {
        lotteryRepository.add(openLotteryWith(listOf("entrant-priya", "entrant-noah")))
        assertNull(lotteryRepository.joinWaitingList("lottery-moose", "entrant-ali"))

        lotteryRepository.leaveWaitingList("lottery-moose", "entrant-priya")

        assertNotNull(lotteryRepository.joinWaitingList("lottery-moose", "entrant-ali"))
    }

    @Test
    fun leaveWaitingList_whenNotOnTheList_returnsNull() = runTest {
        lotteryRepository.add(openLotteryWith(listOf("entrant-noah")))

        assertNull(lotteryRepository.leaveWaitingList("lottery-moose", "entrant-priya"))
    }
    // ================== Automatic Draw Test ==================

    private val drawDay = LocalDate.of(2027, 5, 15)

    private val notificationRepository = NotificationRepository(MockDataSource())

    private fun drawingRepository() = LotteryRepository(
        MockDataSource(),
        CampsiteRepository(MockDataSource(SampleData.campsites)),
        NotificationHandler(notificationRepository),
    )

    private fun summerLottery(registrationEnds: LocalDate) = Lottery(
        id = "lottery-pine-summer", ownerId = "owner-bobby",
        campsiteIds = mutableListOf("campsite-pine-ridge"),
        registrationPeriod = DateRange(LocalDate.of(2027, 5, 1), registrationEnds),
        reservationPeriod = DateRange(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 30)),
        stage = LotteryStatus.OPEN, winnerAmount = 2,
        waitingList = WaitingList(
            entrantList = listOf("entrant-priya", "entrant-noah", "entrant-ali", "entrant-ben", "entrant-sara"),
        ),
    )

    @Test
    fun drawDueLotteries_drawsEndedLotteryAndNotifiesEveryEntrant() = runTest {
        val repository = drawingRepository()
        repository.add(summerLottery(registrationEnds = drawDay.minusDays(1)))

        repository.drawDueLotteries(drawDay)

        val drawn = repository.get("lottery-pine-summer")!!
        assertEquals(LotteryStatus.CLOSED, drawn.stage)
        assertTrue(drawn.sentNotifications)
        assertEquals(2, drawn.waitingList.entrantWinners.size)
        val notifications = notificationRepository.getAll()
        assertEquals(5, notifications.size)
        assertEquals(2, notifications.count { it.type == NotificationType.LOTTERY_WON })
    }

    @Test
    fun drawDueLotteries_leavesLotteriesStillTakingRegistrations() = runTest {
        val repository = drawingRepository()
        repository.add(summerLottery(registrationEnds = drawDay))

        repository.drawDueLotteries(drawDay)

        assertEquals(LotteryStatus.OPEN, repository.get("lottery-pine-summer")!!.stage)
        assertTrue(notificationRepository.getAll().isEmpty())
    }

    @Test
    fun drawDueLotteries_calledTwice_drawsAndNotifiesOnlyOnce() = runTest {
        // Like two phones opening the app on draw day.
        val repository = drawingRepository()
        repository.add(summerLottery(registrationEnds = drawDay.minusDays(1)))

        repository.drawDueLotteries(drawDay)
        val firstWinners = repository.get("lottery-pine-summer")!!.waitingList.entrantWinners
        repository.drawDueLotteries(drawDay)

        assertEquals(firstWinners, repository.get("lottery-pine-summer")!!.waitingList.entrantWinners)
        assertEquals(5, notificationRepository.getAll().size)
    }

    @Test
    fun drawDueLotteries_withoutHandler_changesNothing() = runTest {
        lotteryRepository.add(summerLottery(registrationEnds = drawDay.minusDays(1)))

        assertFalse(lotteryRepository.drawDueLotteries(drawDay))
        assertEquals(LotteryStatus.OPEN, lotteryRepository.get("lottery-pine-summer")!!.stage)
    }

    // ================== Draw Now ==================

    @Test
    fun drawNow_drawsBeforeRegistrationEndsAndNotifiesEveryEntrant() = runTest {
        val repository = drawingRepository()
        repository.add(summerLottery(registrationEnds = drawDay))

        assertTrue(repository.drawNow("lottery-pine-summer", "owner-bobby"))

        val drawn = repository.get("lottery-pine-summer")!!
        assertEquals(LotteryStatus.CLOSED, drawn.stage)
        assertTrue(drawn.sentNotifications)
        assertEquals(2, drawn.waitingList.entrantWinners.size)
        assertEquals(5, notificationRepository.getAll().size)
    }

    @Test
    fun drawNow_lotteryReopenedAfterAnEarlierDraw_drawsAndNotifiesAgain() = runTest {
        // Drawn once, then set back to OPEN in Edit Lottery: sentNotifications is still true.
        val repository = drawingRepository()
        repository.add(summerLottery(registrationEnds = drawDay).copy(sentNotifications = true))

        assertTrue(repository.drawNow("lottery-pine-summer", "owner-bobby"))

        assertEquals(LotteryStatus.CLOSED, repository.get("lottery-pine-summer")!!.stage)
        assertEquals(2, notificationRepository.getAll().count { it.type == NotificationType.LOTTERY_WON })
    }

    @Test
    fun drawNow_bySomeoneOtherThanTheHost_changesNothing() = runTest {
        val repository = drawingRepository()
        repository.add(summerLottery(registrationEnds = drawDay))

        assertFalse(repository.drawNow("lottery-pine-summer", "owner-jill"))

        assertEquals(LotteryStatus.OPEN, repository.get("lottery-pine-summer")!!.stage)
        assertTrue(notificationRepository.getAll().isEmpty())
    }



    // ---------- Shared lotteries (US 02.04.08) ----------

    private suspend fun setUpSharedDraft(): Lottery {
        campsiteRepository.add(Campsite(id = "camp-host", ownerId = "owner-host", name = "Host Camp"))
        campsiteRepository.add(Campsite(id = "camp-g1", ownerId = "owner-guest", name = "Guest One"))
        campsiteRepository.add(Campsite(id = "camp-g2", ownerId = "owner-guest", name = "Guest Two"))
        campsiteRepository.add(Campsite(id = "camp-other", ownerId = "owner-other", name = "Other"))
        return lotteryRepository.add(
            Lottery(
                id = "lottery-shared",
                ownerId = "owner-host",
                campsiteIds = mutableListOf("camp-host"),
                registrationPeriod = regPeriod,
                reservationPeriod = resPeriod,
                stage = LotteryStatus.DRAFT,
                shared = true,
            )
        )
    }

    @Test
    fun addCampsitesToShared_addsCampsitesAndSetsAvailability() = runTest {
        setUpSharedDraft()

        val saved = lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        assertNotNull(saved)
        assertEquals(listOf("camp-host", "camp-g1"), lotteryRepository.get("lottery-shared")!!.campsiteIds)
        assertEquals(listOf("owner-guest"), lotteryRepository.get("lottery-shared")!!.coOwnerIds)
        assertEquals(resPeriod, campsiteRepository.get("camp-g1")!!.availability)
    }

    @Test
    fun addCampsitesToShared_refusesSomeoneElsesCampsite() = runTest {
        setUpSharedDraft()

        assertNull(lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-other")))
        assertEquals(listOf("camp-host"), lotteryRepository.get("lottery-shared")!!.campsiteIds)
    }

    @Test
    fun addCampsitesToShared_refusesCampsiteAlreadyInALottery() = runTest {
        setUpSharedDraft()
        lotteryRepository.add(
            Lottery(
                id = "lottery-g", ownerId = "owner-guest", campsiteIds = mutableListOf("camp-g1"),
                registrationPeriod = regPeriod, reservationPeriod = resPeriod,
            )
        )

        assertNull(lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1")))
    }

    @Test
    fun addCampsitesToShared_refusesMissingCampsiteOrLottery() = runTest {
        setUpSharedDraft()

        assertNull(lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-missing")))
        assertNull(lotteryRepository.addCampsitesToShared("lottery-missing", "owner-guest", listOf("camp-g1")))
        assertNull(campsiteRepository.get("camp-g1")!!.availability)
    }

    @Test
    fun withdrawFromShared_removesOnlyTheirCampsitesAndClearsAvailability() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1", "camp-g2"))

        val saved = lotteryRepository.withdrawFromShared("lottery-shared", "owner-guest")

        assertNotNull(saved)
        val lottery = lotteryRepository.get("lottery-shared")!!
        assertEquals(listOf("camp-host"), lottery.campsiteIds)
        assertTrue(lottery.coOwnerIds.isEmpty())
        assertNull(campsiteRepository.get("camp-g1")!!.availability)
        assertNull(campsiteRepository.get("camp-g2")!!.availability)
    }

    @Test
    fun withdrawFromShared_refusedOnceOpen() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))
        lotteryRepository.update(lotteryRepository.get("lottery-shared")!!.opened()!!)

        assertNull(lotteryRepository.withdrawFromShared("lottery-shared", "owner-guest"))
        assertEquals(resPeriod, campsiteRepository.get("camp-g1")!!.availability)
    }

    @Test
    fun removeCoOwner_onlyTheHostCanRemove() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        assertNull(lotteryRepository.removeCoOwner("lottery-shared", "owner-other", "owner-guest"))
        assertNotNull(lotteryRepository.removeCoOwner("lottery-shared", "owner-host", "owner-guest"))
        assertEquals(listOf("camp-host"), lotteryRepository.get("lottery-shared")!!.campsiteIds)
    }

    @Test
    fun listLotteries_byOwner_includesLotteriesTheyCoOwn() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        assertEquals(1, lotteryRepository.listLotteries(ownerId = "owner-guest").first().size)
        assertEquals(1, lotteryRepository.listLotteries(ownerId = "owner-host").first().size)
        assertTrue(lotteryRepository.listLotteries(ownerId = "owner-other").first().isEmpty())
    }

    @Test
    fun saveAsHost_keepsCoOwnerCampsitesAddedWhileEditing() = runTest {
        val loaded = setUpSharedDraft()
        // A co-owner joins after the host opened the edit form.
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        lotteryRepository.saveAsHost(loaded.copy(winnerAmount = 4))

        val saved = lotteryRepository.get("lottery-shared")!!
        assertEquals(4, saved.winnerAmount)
        assertEquals(listOf("camp-host", "camp-g1"), saved.campsiteIds)
        assertEquals(listOf("owner-guest"), saved.coOwnerIds)
    }

    @Test
    fun saveAsHost_cannotUnshareWhileCoOwnersRemain() = runTest {
        val loaded = setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        lotteryRepository.saveAsHost(loaded.copy(shared = false))

        assertTrue(lotteryRepository.get("lottery-shared")!!.shared)
    }

    @Test
    fun saveAsHost_addsANewLottery() = runTest {
        val lottery = Lottery(
            id = "lottery-new", ownerId = "owner-host", campsiteIds = mutableListOf("camp-host"),
            registrationPeriod = regPeriod, reservationPeriod = resPeriod,
        )

        lotteryRepository.saveAsHost(lottery)

        assertEquals(lottery, lotteryRepository.get("lottery-new"))
    }

    @Test
    fun deleteByCampsite_coOwnersLastCampsite_removesThemAsCoOwner() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1", "camp-g2"))

        // Still has camp-g2 in the lottery, so still a co-owner.
        lotteryRepository.deleteByCampsite("camp-g1")
        assertEquals(listOf("owner-guest"), lotteryRepository.get("lottery-shared")!!.coOwnerIds)

        // That was their last one.
        lotteryRepository.deleteByCampsite("camp-g2")
        val lottery = lotteryRepository.get("lottery-shared")!!
        assertEquals(listOf("camp-host"), lottery.campsiteIds)
        assertTrue(lottery.coOwnerIds.isEmpty())
    }

    @Test
    fun deleteByOwner_hostOfSharedLottery_handsItToCoOwner() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        lotteryRepository.deleteByOwner("owner-host")

        val lottery = lotteryRepository.get("lottery-shared")!!
        assertEquals("owner-guest", lottery.ownerId)
        assertEquals(listOf("camp-g1"), lottery.campsiteIds)
        assertTrue(lottery.coOwnerIds.isEmpty())
    }

    @Test
    fun deleteByOwner_coOwner_leavesTheHostsLottery() = runTest {
        setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        lotteryRepository.deleteByOwner("owner-guest")

        val lottery = lotteryRepository.get("lottery-shared")!!
        assertEquals("owner-host", lottery.ownerId)
        assertEquals(listOf("camp-host"), lottery.campsiteIds)
    }

    // A repository that sends notifications, for the "lottery opened" notice.
    private fun useNotifyingRepository() {
        lotteryRepository = LotteryRepository(
            MockDataSource(), campsiteRepository, NotificationHandler(notificationRepository)
        )
    }

    @Test
    fun saveAsHost_openingSharedDraft_notifiesEachCoOwner() = runTest {
        useNotifyingRepository()
        val loaded = setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        lotteryRepository.saveAsHost(loaded.copy(stage = LotteryStatus.OPEN))

        val notices = notificationRepository.getAll()
        assertEquals(1, notices.size)
        assertEquals("owner-guest", notices.single().recipientId)
        assertEquals("owner-host", notices.single().senderId)
        assertEquals(NotificationType.SHARED_LOTTERY_OPENED, notices.single().type)
        assertEquals("lottery-shared", notices.single().lotteryId)
    }

    @Test
    fun saveAsHost_withoutOpening_sendsNothing() = runTest {
        useNotifyingRepository()
        val loaded = setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))

        lotteryRepository.saveAsHost(loaded.copy(winnerAmount = 3))

        assertTrue(notificationRepository.getAll().isEmpty())
    }

    @Test
    fun saveAsHost_openingWithNoCoOwners_sendsNothing() = runTest {
        useNotifyingRepository()
        val loaded = setUpSharedDraft()

        lotteryRepository.saveAsHost(loaded.copy(stage = LotteryStatus.OPEN))

        assertTrue(notificationRepository.getAll().isEmpty())
    }

    @Test
    fun saveAsHost_savingAnAlreadyOpenLottery_doesNotNotifyAgain() = runTest {
        useNotifyingRepository()
        val loaded = setUpSharedDraft()
        lotteryRepository.addCampsitesToShared("lottery-shared", "owner-guest", listOf("camp-g1"))
        lotteryRepository.saveAsHost(loaded.copy(stage = LotteryStatus.OPEN))

        lotteryRepository.saveAsHost(loaded.copy(stage = LotteryStatus.OPEN, winnerAmount = 2))

        assertEquals(1, notificationRepository.getAll().size)
    }
}
