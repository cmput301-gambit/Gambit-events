package com.campsitereservationapp.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

/**
 * Unit tests for [Lottery].
 *
 * **Purpose:** checks validation, joining and leaving, drawing winners, and
 * marking notifications as sent, and sharing a lottery with other owners
 * (US 02.04.08).
 *
 * **Design rationale:** Lottery is immutable, so each test checks the copy
 * a method returns (or null when the change isn't allowed). Draw tests pass
 * a seeded Random so results are repeatable.
 *
 * **Outstanding issues:** None.
 */
class LotteryTest {
    val testCampsite = Campsite("camp1", ownerId = "Potato-Boy")
    val registrationPeriod = DateRange(
        LocalDate.now().plusDays(1),
        LocalDate.now().plusDays(5))

    val reservationPeriod = DateRange(
        LocalDate.now().plusDays(6),
        LocalDate.now().plusDays(8))

    val entrantId = "testUser1"

    private fun openLottery(waitingList: WaitingList = WaitingList(), winnerAmount: Int = 1) =
        Lottery("lottery-moose", ownerId = testCampsite.ownerId,
            campsiteIds = mutableListOf(testCampsite.id), registrationPeriod = registrationPeriod,
            reservationPeriod = reservationPeriod, stage = LotteryStatus.OPEN,
            winnerAmount = winnerAmount, waitingList = waitingList)

    @Test
    fun validLotteryHasNoErrors() {
        val lottery = Lottery("lottery1", ownerId = testCampsite.ownerId,
            campsiteIds = mutableListOf(testCampsite.id), registrationPeriod = registrationPeriod,
            reservationPeriod = reservationPeriod)
        assertTrue(lottery.isValid())
    }

    @Test
    fun addEntrantOpen() {
        val joined = openLottery().withEntrant(entrantId)

        assertTrue(entrantId in joined!!.waitingList.entrantList)
    }

    @Test
    fun addEntrantNotOpen() {
        val draft = openLottery().copy(stage = LotteryStatus.DRAFT)

        assertNull(draft.withEntrant(entrantId))
    }

    @Test
    fun removeEntrantOpen() {
        val lottery = openLottery(WaitingList(entrantList = listOf(entrantId)))

        val left = lottery.withoutEntrant(entrantId)

        assertFalse(entrantId in left!!.waitingList.entrantList)
    }

    @Test
    fun removeEntrantNotOpen() {
        val closed = openLottery(WaitingList(entrantList = listOf(entrantId)))
            .copy(stage = LotteryStatus.CLOSED)

        assertNull(closed.withoutEntrant(entrantId))
    }

    @Test
    fun drawn_picksExactlyWinnerAmountDistinctWinners() {
        val entrants = listOf("entrant-priya", "entrant-noah", "entrant-ali", "entrant-ben", "entrant-sara")
        val lottery = openLottery(WaitingList(entrantList = entrants), winnerAmount = 2)
            .copy(stage = LotteryStatus.DRAWN)

        val drawn = lottery.drawn(Random(42))!!

        assertEquals(LotteryStatus.CLOSED, drawn.stage)
        assertEquals(2, drawn.waitingList.entrantWinners.toSet().size)
        assertEquals(3, drawn.waitingList.entrantLosers.size)
        assertEquals(entrants.toSet(), (drawn.waitingList.entrantWinners + drawn.waitingList.entrantLosers).toSet())
    }

    @Test
    fun drawn_withMoreSpotsThanEntrants_everyoneWins() {
        val lottery = openLottery(WaitingList(entrantList = listOf("entrant-priya", "entrant-noah")), winnerAmount = 5)
            .copy(stage = LotteryStatus.DRAWN)

        val drawn = lottery.drawn()!!

        assertEquals(2, drawn.waitingList.entrantWinners.size)
        assertTrue(drawn.waitingList.entrantLosers.isEmpty())
    }

    @Test
    fun drawn_whenNotReadyToDraw_returnsNull() {
        assertNull(openLottery().drawn())
    }

    @Test
    fun markNotified_onlyOnce() {
        val closed = openLottery().copy(stage = LotteryStatus.CLOSED)

        val notified = closed.markNotified()!!

        assertTrue(notified.sentNotifications)
        assertNull(notified.markNotified())
    }

    @Test
    fun readyToDraw_dayAfterRegistrationEnds_movesToDrawn() {
        val dayAfter = registrationPeriod.finish.plusDays(1)

        val ready = openLottery().readyToDraw(dayAfter)

        assertEquals(LotteryStatus.DRAWN, ready?.stage)
    }

    @Test
    fun readyToDraw_onLastDayOfRegistration_returnsNull() {
        assertNull(openLottery().readyToDraw(registrationPeriod.finish))
    }

    @Test
    fun readyToDraw_whenNotOpen_returnsNull() {
        val dayAfter = registrationPeriod.finish.plusDays(1)
        val draft = openLottery().copy(stage = LotteryStatus.DRAFT)

        assertNull(draft.readyToDraw(dayAfter))
    }

    @Test
    fun readyToDrawNow_whileRegistrationStillOpen_movesToDrawn() {
        assertEquals(LotteryStatus.DRAWN, openLottery().readyToDrawNow()?.stage)
    }


    // ---- withoutUser (US 01.08.01, 03.02.01) ----

    @Test
    fun withoutUser_worksEvenAfterTheDraw() {
        val closed = openLottery(
            WaitingList(
                entrantList = listOf(entrantId, "entrant-noah"),
                entrantWinners = listOf(entrantId),
                entrantLosers = listOf("entrant-noah"),
            )
        ).copy(stage = LotteryStatus.CLOSED)

        // Leaving normally isn't allowed once the lottery is closed...
        assertNull(closed.withoutEntrant(entrantId))
        // ...but a deleted profile is still removed.
        val updated = closed.withoutUser(entrantId)!!
        assertEquals(listOf("entrant-noah"), updated.waitingList.entrantList)
        assertTrue(updated.waitingList.entrantWinners.isEmpty())
    }

    @Test
    fun withoutUser_notInLottery_returnsNull() {
        assertNull(openLottery().withoutUser(entrantId))
    }

    // ---------- Shared lotteries (US 02.04.08) ----------

    private fun sharedDraft() = Lottery(
        id = "lottery-shared",
        ownerId = "owner-host",
        campsiteIds = mutableListOf("camp-host"),
        registrationPeriod = registrationPeriod,
        reservationPeriod = reservationPeriod,
        stage = LotteryStatus.DRAFT,
        shared = true,
    )

    @Test
    fun withSharedCampsites_addsCampsitesAndCoOwner() {
        val joined = sharedDraft().withSharedCampsites("owner-guest", listOf("camp-g1", "camp-g2"))!!

        assertEquals(listOf("camp-host", "camp-g1", "camp-g2"), joined.campsiteIds)
        assertEquals(listOf("owner-guest"), joined.coOwnerIds)
        assertTrue(joined.isRunBy("owner-guest"))
        assertTrue(joined.isRunBy("owner-host"))
        assertFalse(joined.isRunBy("owner-stranger"))
    }

    @Test
    fun withSharedCampsites_secondAddBySameOwner_keepsOneCoOwnerEntry() {
        val joined = sharedDraft()
            .withSharedCampsites("owner-guest", listOf("camp-g1"))!!
            .withSharedCampsites("owner-guest", listOf("camp-g2"))!!

        assertEquals(listOf("owner-guest"), joined.coOwnerIds)
        assertEquals(3, joined.campsiteIds.size)
    }

    @Test
    fun withSharedCampsites_doesNotChangeTheOriginal() {
        val original = sharedDraft()
        original.withSharedCampsites("owner-guest", listOf("camp-g1"))

        assertEquals(listOf("camp-host"), original.campsiteIds)
        assertTrue(original.coOwnerIds.isEmpty())
    }

    @Test
    fun withSharedCampsites_refusedWhenNotShared() {
        assertNull(sharedDraft().copy(shared = false).withSharedCampsites("owner-guest", listOf("camp-g1")))
    }

    @Test
    fun withSharedCampsites_refusedOnceOpen() {
        assertNull(sharedDraft().opened()!!.withSharedCampsites("owner-guest", listOf("camp-g1")))
    }

    @Test
    fun withSharedCampsites_refusedForHostOrEmptyOrDuplicate() {
        val lottery = sharedDraft()
        assertNull(lottery.withSharedCampsites("owner-host", listOf("camp-g1")))
        assertNull(lottery.withSharedCampsites("owner-guest", emptyList()))
        assertNull(lottery.withSharedCampsites("owner-guest", listOf("camp-host")))
        assertNull(lottery.withSharedCampsites("", listOf("camp-g1")))
    }

    @Test
    fun withoutCoOwner_removesTheirCampsitesOnly() {
        val joined = sharedDraft().withSharedCampsites("owner-guest", listOf("camp-g1"))!!

        val left = joined.withoutCoOwner("owner-guest", setOf("camp-g1", "camp-g-elsewhere"))!!

        assertEquals(listOf("camp-host"), left.campsiteIds)
        assertTrue(left.coOwnerIds.isEmpty())
    }

    @Test
    fun withoutCoOwner_refusedOnceOpenOrForNonCoOwner() {
        val joined = sharedDraft().withSharedCampsites("owner-guest", listOf("camp-g1"))!!

        assertNull(joined.opened()!!.withoutCoOwner("owner-guest", setOf("camp-g1")))
        assertNull(joined.withoutCoOwner("owner-host", setOf("camp-host")))
        assertNull(joined.withoutCoOwner("owner-stranger", emptySet()))
    }

    @Test
    fun withoutOwner_hostLeaving_handsLotteryToFirstCoOwner() {
        val joined = sharedDraft()
            .withSharedCampsites("owner-guest", listOf("camp-g1"))!!
            .withSharedCampsites("owner-third", listOf("camp-t1"))!!
            .opened()!!

        val handedOver = joined.withoutOwner("owner-host", setOf("camp-host"))!!

        assertEquals("owner-guest", handedOver.ownerId)
        assertEquals(listOf("owner-third"), handedOver.coOwnerIds)
        assertEquals(listOf("camp-g1", "camp-t1"), handedOver.campsiteIds)
        assertEquals(LotteryStatus.OPEN, handedOver.stage)
    }

    @Test
    fun withoutOwner_onlyOwner_returnsNull() {
        assertNull(sharedDraft().withoutOwner("owner-host", setOf("camp-host")))
    }

    @Test
    fun withoutOwner_coOwnerLeavingOpenLottery_isAllowed() {
        val open = sharedDraft().withSharedCampsites("owner-guest", listOf("camp-g1"))!!.opened()!!

        val left = open.withoutOwner("owner-guest", setOf("camp-g1"))!!

        assertEquals(listOf("camp-host"), left.campsiteIds)
        assertTrue(left.coOwnerIds.isEmpty())
    }

    @Test
    fun isOpenToCoOwners_onlyForSharedDrafts() {
        assertTrue(sharedDraft().isOpenToCoOwners)
        assertFalse(sharedDraft().copy(shared = false).isOpenToCoOwners)
        assertFalse(sharedDraft().opened()!!.isOpenToCoOwners)
    }
}
