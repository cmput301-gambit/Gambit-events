package com.campsitereservationapp.ui

import android.graphics.Bitmap
import android.graphics.Color
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.MockDataSource
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Admin
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.CampsiteOwner
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Entrant
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.Message
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.model.Rating
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.SenderRole
import com.campsitereservationapp.model.User
import com.campsitereservationapp.model.WaitingList
import com.campsitereservationapp.service.CascadeDeleter
import com.campsitereservationapp.service.NotificationHandler
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Every repository the app uses, backed by in-memory [MockDataSource]s and
 * filled with a small, realistic set of Alberta campsites, people and bookings.
 *
 * **Purpose:** the shared fixture for the intent (UI) tests. Each test makes
 * a fresh `TestRepositories()`, builds the ViewModel it needs from these
 * repositories, shows the screen, taps through it, and then checks both the
 * screen and the repositories.
 *
 * **Design rationale:** the tests never launch `MainActivity`, because
 * `CampsiteApp` builds the real Firestore `AppContainer`. Building the
 * ViewModels by hand from mock repositories means no test ever touches live
 * Firestore, and every test starts from the same known data. Dates are
 * relative to today so the open lottery and upcoming stays stay valid.
 *
 * **Outstanding issues:** none.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; test file written with AI.
 */
class TestRepositories {

    val today: LocalDate = LocalDate.now()

    val users = UserRepository(MockDataSource(listOf(
        User(
            id = PRIYA, name = "Priya Shah", email = "priya.shah@example.com",
            phone = "780-555-0198", entrant = Entrant(PRIYA),
        ),
        User(id = LIAM, name = "Liam Chen", email = "liam.chen@example.com", entrant = Entrant(LIAM)),
        User(
            id = AVA, name = "Ava Thompson", phone = "587-555-0117",
            profileImageId = AVA_PICTURE, entrant = Entrant(AVA),
        ),
        User(
            id = JILL, name = "Jill Mason", email = "jill@pineridgecamping.ca",
            entrant = Entrant(JILL), owner = CampsiteOwner(JILL),
        ),
        User(id = BOBBY, name = "Bobby Smith", email = "bobby@example.com", owner = CampsiteOwner(BOBBY)),
        User(id = SAM, name = "Sam Okafor", entrant = Entrant(SAM), admin = Admin(SAM)),
    )))

    val campsites = CampsiteRepository(MockDataSource(listOf(
        Campsite(
            id = PINE_RIDGE, ownerId = JILL, name = "Pine Ridge",
            description = "Shaded riverside sites with fire pits and pit toilets.",
            location = "Hinton, AB", capacity = 6, posterImageId = PINE_RIDGE_POSTER,
            tags = listOf("riverside", "pets allowed"),
            availability = DateRange(today.minusDays(7), today.plusDays(60)),
        ),
        Campsite(
            id = LAKESIDE_LOOP, ownerId = JILL, name = "Lakeside Loop",
            description = "Lakefront sites with a boat launch and hot showers.",
            location = "Sylvan Lake, AB", capacity = 4,
            availability = DateRange(today.minusDays(7), today.plusDays(60)),
        ),
        Campsite(
            id = ASPEN_HOLLOW, ownerId = BOBBY, name = "Aspen Hollow",
            description = "Quiet walk-in tent sites in an aspen grove.",
            location = "Elk Island, AB", capacity = 2,
        ),
    )))

    val notifications = NotificationRepository(MockDataSource(listOf(
        Notification(
            id = "note-liam-won", recipientId = LIAM, lotteryId = "lottery-pine-ridge-summer",
            type = NotificationType.LOTTERY_WON,
            message = "You won the Pine Ridge lottery! Book your stay before registration closes.",
            createdAt = today.minusDays(3),
        ),
        Notification(
            id = "note-ava-washrooms", recipientId = AVA, lotteryId = PINE_RIDGE_LOTTERY,
            type = NotificationType.OWNER_MESSAGE, senderId = JILL,
            message = "Heads up: the north loop washrooms are closed for repairs this weekend.",
            createdAt = today.minusDays(1),
        ),
    )))

    val notificationHandler = NotificationHandler(notifications)

    val lotteries = LotteryRepository(
        MockDataSource(listOf(
            Lottery(
                id = PINE_RIDGE_LOTTERY, ownerId = JILL, campsiteIds = mutableListOf(PINE_RIDGE),
                registrationPeriod = DateRange(today.minusDays(1), today.plusDays(7)),
                reservationPeriod = DateRange(today.plusDays(8), today.plusDays(12)),
                stage = LotteryStatus.OPEN, winnerAmount = 1,
                waitingList = WaitingList(entrantList = listOf(LIAM, AVA)),
            ),
            Lottery(
                id = LAKESIDE_LOTTERY, ownerId = JILL, campsiteIds = mutableListOf(LAKESIDE_LOOP),
                registrationPeriod = DateRange(today.plusDays(2), today.plusDays(9)),
                reservationPeriod = DateRange(today.plusDays(10), today.plusDays(14)),
                stage = LotteryStatus.DRAFT, winnerAmount = 2,
            ),
        )),
        campsites,
        notificationHandler,
    )

    val reservations = ReservationRepository(MockDataSource(listOf(
        Reservation(
            id = PRIYA_RESERVATION, entrantId = PRIYA, campsiteId = LAKESIDE_LOOP,
            lotteryId = "lottery-lakeside-fall", dates = DateRange(today.plusDays(20), today.plusDays(23)),
        ),
        Reservation(
            id = LIAM_RESERVATION, entrantId = LIAM, campsiteId = PINE_RIDGE,
            lotteryId = "lottery-pine-ridge-summer", dates = DateRange(today.plusDays(15), today.plusDays(18)),
        ),
    )))

    val ratings = RatingRepository(MockDataSource(listOf(
        Rating(
            id = RatingRepository.idFor(LIAM, PINE_RIDGE), userId = LIAM, campsiteId = PINE_RIDGE,
            score = 4.5f, review = "Quiet sites and the cleanest outhouses I've seen.",
        ),
        Rating(
            id = RatingRepository.idFor(AVA, LAKESIDE_LOOP), userId = AVA, campsiteId = LAKESIDE_LOOP,
            score = 3f,
        ),
    )))

    val messages = MessageRepository(MockDataSource(listOf(
        Message(
            id = "msg-jill-site", reservationId = PRIYA_RESERVATION, senderId = JILL, recipientId = PRIYA,
            senderRole = SenderRole.OWNER, text = "Your site is #14, right by the boat launch.",
            sentAt = LocalDateTime.now().minusHours(5).withNano(0),
        ),
        Message(
            id = "msg-priya-thanks", reservationId = PRIYA_RESERVATION, senderId = PRIYA, recipientId = JILL,
            senderRole = SenderRole.ENTRANT, text = "Thanks Jill, see you then!",
            sentAt = LocalDateTime.now().minusHours(4).withNano(0),
        ),
    )))

    val images = ImageRepository(MockDataSource(listOf(
        Image(id = AVA_PICTURE, uploaderId = AVA, kind = ImageKind.PROFILE, targetId = AVA, data = tinyJpeg(Color.BLUE)),
        Image(
            id = PINE_RIDGE_POSTER, uploaderId = JILL, kind = ImageKind.CAMPSITE,
            targetId = PINE_RIDGE, data = tinyJpeg(Color.GREEN),
        ),
    )))

    val cascadeDeleter = CascadeDeleter(
        users, campsites, lotteries, reservations, notifications, ratings, messages, images,
    )

    companion object {
        const val PRIYA = "entrant-priya"
        const val LIAM = "entrant-liam"
        const val AVA = "entrant-ava"
        const val JILL = "owner-jill"
        const val BOBBY = "owner-bobby"
        const val SAM = "admin-sam"

        const val PINE_RIDGE = "campsite-pine-ridge"
        const val LAKESIDE_LOOP = "campsite-lakeside-loop"
        const val ASPEN_HOLLOW = "campsite-aspen-hollow"

        const val PINE_RIDGE_LOTTERY = "lottery-pine-ridge"
        const val LAKESIDE_LOTTERY = "lottery-lakeside"

        const val PRIYA_RESERVATION = "reservation-priya-lakeside"
        const val LIAM_RESERVATION = "reservation-liam-pine-ridge"

        const val AVA_PICTURE = "image-ava-profile"
        const val PINE_RIDGE_POSTER = "image-pine-ridge-poster"

        /** A real 8x8 one-colour JPEG as Base64, so image screens can draw it. */
        fun tinyJpeg(color: Int): String {
            val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
            val bytes = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, bytes)
            return Image.encode(bytes.toByteArray())
        }
    }
}
