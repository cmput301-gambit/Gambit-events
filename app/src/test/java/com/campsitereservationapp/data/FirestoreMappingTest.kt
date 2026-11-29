package com.campsitereservationapp.data

import com.campsitereservationapp.model.Admin
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.CampsiteOwner
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Entrant
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.ReservationStatus
import com.campsitereservationapp.model.User
import com.campsitereservationapp.model.WaitingList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Unit tests for the Firestore conversion functions in each repository's
 * companion object. Does not test FirestoreDataSource itself, which
 *  * needs a running database.
 *
 * **Purpose:** checks that campsites, users and notifications survive being
 * saved to Firestore and loaded back without losing or changing anything.
 *
 * **Design rationale:** toMap and fromMap are plain functions, so they can be
 * tested on the computer without Firebase. Round-trip tests (object, to map,
 * back to object) catch typos in field names on either side. Extra tests feed
 * in the exact shapes Firestore really returns, such as whole numbers as Long.
 *
 * **Outstanding issues:** None.
 */
class FirestoreMappingTest {

    // ---------- Campsite ----------

    private val mooseMeadow = Campsite(
        id = "campsite-moose-meadow",
        ownerId = "owner-jill",
        name = "Moose Meadow",
        description = "Riverside tent pads with bear lockers.",
        location = "Jasper, AB",
        capacity = 3,
        posterImageId = "image-moose-poster",
        tags = listOf("riverside", "tent-only"),
        latitude = 52.8737,
        longitude = -118.0814,
        availability = DateRange(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 8, 31)),
        rules = "Quiet hours 10pm-7am. No open fires.",
    )

    @Test
    fun campsite_roundTrip_keepsEveryField() {
        val map = CampsiteRepository.toMap(mooseMeadow)

        assertEquals(mooseMeadow, CampsiteRepository.fromMap(mooseMeadow.id, map))
    }

    @Test
    fun campsite_roundTrip_withNoOptionalFields() {
        val pineRidge = SampleData.campsites.first { it.id == "campsite-pine-ridge" }

        val map = CampsiteRepository.toMap(pineRidge)

        assertEquals(pineRidge, CampsiteRepository.fromMap(pineRidge.id, map))
    }

    @Test
    fun campsite_toMap_doesNotStoreTheId() {
        assertFalse("id" in CampsiteRepository.toMap(mooseMeadow))
    }

    @Test
    fun campsite_fromMap_acceptsWholeNumbersAsLong() {
        // Firestore always returns whole numbers as Long, even if saved as Int.
        val fromFirestore = mapOf("name" to "Moose Meadow", "capacity" to 3L)

        assertEquals(3, CampsiteRepository.fromMap("campsite-moose-meadow", fromFirestore).capacity)
    }

    @Test
    fun campsite_fromMap_withOnlyOneDate_hasNoAvailability() {
        val fromFirestore = mapOf("name" to "Moose Meadow", "availabilityStart" to "2027-06-01")

        assertNull(CampsiteRepository.fromMap("campsite-moose-meadow", fromFirestore).availability)
    }

    // ---------- User ----------

    @Test
    fun user_roundTrip_keepsAllThreeRoles() {
        val sam = User(
            id = "admin-sam",
            name = "Sam Okafor",
            email = "sam@example.com",
            phone = "780-555-0142",
            notificationsEnabled = false,
            entrant = Entrant("admin-sam"),
            owner = CampsiteOwner("admin-sam"),
            admin = Admin("admin-sam"),
        )

        val map = UserRepository.toMap(sam)

        assertEquals(sam, UserRepository.fromMap(sam.id, map))
    }

    @Test
    fun user_roundTrip_worksForEverySampleUser() {
        for (user in SampleData.users) {
            assertEquals(user, UserRepository.fromMap(user.id, UserRepository.toMap(user)))
        }
    }

    @Test
    fun user_fromMap_withNoRoleFields_hasNoRoles() {
        val user = UserRepository.fromMap("device-123", mapOf("name" to "Priya Shah"))

        assertFalse(user.isEntrant)
        assertFalse(user.isOwner)
        assertFalse(user.isAdmin)
    }

    // ---------- Notification ----------

    private val priyaWon = Notification.won(
        id = "notification-1",
        recipientId = "entrant-priya",
        lotteryId = "lottery-summer-2027",
        campsiteName = "Moose Meadow",
        createdAt = LocalDate.of(2027, 5, 15),
    )

    @Test
    fun notification_roundTrip_keepsEveryField() {
        val map = NotificationRepository.toMap(priyaWon)

        assertEquals(priyaWon, NotificationRepository.fromMap(priyaWon.id, map))
    }

    @Test
    fun notification_roundTrip_keepsReadStatus() {
        val read = priyaWon.markRead()

        assertTrue(NotificationRepository.fromMap(read.id, NotificationRepository.toMap(read)).read)
    }

    @Test
    fun notification_savesTypeAsText() {
        assertEquals("LOTTERY_WON", NotificationRepository.toMap(priyaWon)["type"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun notification_fromMap_withUnknownType_isRejected() {
        // Better to skip a broken notification than to tell someone they won.
        NotificationRepository.fromMap("notification-1", mapOf("type" to "LOTTERY_MAYBE"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun notification_fromMap_withMissingType_isRejected() {
        NotificationRepository.fromMap("notification-1", mapOf("message" to "Hello"))
    }

    private val bobbysMessage = Notification.fromOwner(
        id = "notification-2",
        recipientId = "entrant-priya",
        lotteryId = "lottery-summer-2027",
        senderId = "owner-bobby",
        text = "Gate opens at 3pm",
        batchId = "batch-1",
        sentAt = LocalDateTime.of(2027, 5, 15, 14, 5, 9),
    )

    @Test
    fun ownerMessage_roundTrip_keepsSenderBatchAndSendTime() {
        val map = NotificationRepository.toMap(bobbysMessage)

        assertEquals(bobbysMessage, NotificationRepository.fromMap(bobbysMessage.id, map))
        assertEquals("OWNER_MESSAGE", map["type"])
        assertEquals("2027-05-15T14:05:09", map["sentAt"])
    }

    @Test
    fun notification_fromOldDocument_withoutOwnerFields_stillLoads() {
        // Saved before owner messages existed: no senderId, batchId or sentAt.
        val old = mapOf(
            "recipientId" to "entrant-priya",
            "lotteryId" to "lottery-summer-2027",
            "type" to "LOTTERY_WON",
            "message" to "You won",
            "createdAt" to "2027-05-15",
            "read" to false,
        )

        val loaded = NotificationRepository.fromMap("notification-old", old)

        assertEquals("", loaded.senderId)
        assertEquals("", loaded.batchId)
        assertNull(loaded.sentAt)
        assertEquals(LocalDate.of(2027, 5, 15), loaded.createdAt)
    }
    // ---------- Lottery ----------

    private val mooseLottery = Lottery(
        id = "lottery-moose-summer",
        ownerId = "owner-jill",
        campsiteIds = mutableListOf("campsite-moose-meadow", "campsite-aspen-hollow"),
        registrationPeriod = DateRange(LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 14)),
        reservationPeriod = DateRange(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 8, 31)),
        stage = LotteryStatus.CLOSED,
        winnerAmount = 2,
        sentNotifications = true,
        waitingList = WaitingList(
            entrantList = listOf("entrant-priya", "entrant-noah", "entrant-ali"),
            entrantWinners = listOf("entrant-noah"),
            entrantLosers = listOf("entrant-ali"),
            entrantsDeclined = listOf("entrant-priya"),
            entrantCap = 3,
            isFull = true,
        ),
    )

    @Test
    fun lottery_roundTrip_keepsEveryFieldIncludingTheWaitingList() {
        val map = LotteryRepository.toMap(mooseLottery)

        assertEquals(mooseLottery, LotteryRepository.fromMap(mooseLottery.id, map))
    }

    @Test
    fun lottery_roundTrip_keepsSharingAndCoOwners() {
        val shared = mooseLottery.copy(shared = true, coOwnerIds = listOf("owner-bobby", "owner-dana"))

        assertEquals(shared, LotteryRepository.fromMap(shared.id, LotteryRepository.toMap(shared)))
    }

    @Test
    fun lottery_fromMap_withoutSharingFields_isNotShared() {
        val oldDocument = LotteryRepository.toMap(mooseLottery) - "shared" - "coOwnerIds"

        val lottery = LotteryRepository.fromMap(mooseLottery.id, oldDocument)

        assertFalse(lottery.shared)
        assertTrue(lottery.coOwnerIds.isEmpty())
    }

    @Test
    fun lottery_roundTrip_worksForEverySampleLottery() {
        for (lottery in SampleData.lotteries) {
            assertEquals(lottery, LotteryRepository.fromMap(lottery.id, LotteryRepository.toMap(lottery)))
        }
    }

    @Test
    fun lottery_fromMap_acceptsWholeNumbersAsLong() {
        val fromFirestore = LotteryRepository.toMap(mooseLottery) +
                mapOf("winnerAmount" to 2L, "waitingList" to mapOf("entrantCap" to 3L))

        val lottery = LotteryRepository.fromMap(mooseLottery.id, fromFirestore)

        assertEquals(2, lottery.winnerAmount)
        assertEquals(3, lottery.waitingList.entrantCap)
    }

    @Test(expected = IllegalArgumentException::class)
    fun lottery_fromMap_withUnknownStage_isRejected() {
        // Better to skip a broken lottery than to draw it by mistake.
        LotteryRepository.fromMap(mooseLottery.id, LotteryRepository.toMap(mooseLottery) + ("stage" to "MAYBE"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun lottery_fromMap_withMissingDate_isRejected() {
        LotteryRepository.fromMap(mooseLottery.id, LotteryRepository.toMap(mooseLottery) - "registrationStart")
    }

    // ---------- Reservation ----------

    private val priyaAtPineRidge = Reservation(
        id = "reservation-priya-pine",
        entrantId = "entrant-priya",
        campsiteId = "campsite-pine-ridge",
        lotteryId = "lottery-pine-summer",
        dates = DateRange(LocalDate.of(2027, 7, 10), LocalDate.of(2027, 7, 14)),
        createdAt = LocalDateTime.of(2027, 5, 16, 9, 30, 15),
    )

    @Test
    fun reservation_roundTrip_keepsEveryField() {
        val map = ReservationRepository.toMap(priyaAtPineRidge)

        assertEquals(priyaAtPineRidge, ReservationRepository.fromMap(priyaAtPineRidge.id, map))
    }

    @Test
    fun reservation_roundTrip_keepsCancelledStatus() {
        val cancelled = priyaAtPineRidge.cancelled()!!

        val rebuilt = ReservationRepository.fromMap(cancelled.id, ReservationRepository.toMap(cancelled))

        assertEquals(ReservationStatus.CANCELLED, rebuilt.status)
    }

    @Test
    fun reservation_roundTrip_keepsRejectedStatusAndReason() {
        val rejected = priyaAtPineRidge.rejected("Forest fire nearby")!!

        val rebuilt = ReservationRepository.fromMap(rejected.id, ReservationRepository.toMap(rejected))

        assertEquals(rejected, rebuilt)
        assertEquals("Forest fire nearby", rebuilt.rejectionReason)
    }

    @Test
    fun reservation_savesEntrantIdUnderTheNameTheFilterUses() {
        // observeForEntrant filters on "entrantId", so the saved field must match.
        assertEquals("entrant-priya", ReservationRepository.toMap(priyaAtPineRidge)["entrantId"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun reservation_fromMap_withUnknownStatus_isRejected() {
        ReservationRepository.fromMap(
            priyaAtPineRidge.id,
            ReservationRepository.toMap(priyaAtPineRidge) + ("status" to "MAYBE"),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun reservation_fromMap_withMissingDate_isRejected() {
        ReservationRepository.fromMap(
            priyaAtPineRidge.id,
            ReservationRepository.toMap(priyaAtPineRidge) - "finish",
        )
    }
    @Test(expected = IllegalArgumentException::class)
    fun reservation_fromMap_withMissingCreationTime_isRejected() {
        ReservationRepository.fromMap(
            priyaAtPineRidge.id,
            ReservationRepository.toMap(priyaAtPineRidge) - "createdAt",
        )
    }

}