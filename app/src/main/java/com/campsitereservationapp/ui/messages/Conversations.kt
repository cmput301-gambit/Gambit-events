package com.campsitereservationapp.ui.messages

import android.util.Log
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.Message
import com.campsitereservationapp.model.Reservation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

/*
 * Shared rules for which conversations a user's Inbox shows.
 *
 * Purpose: one place that decides which conversations belong on the entrant
 * side or the owner side of the Inbox (US 01.14.01, 02.12.01). The Messages
 * list and the mail dot on both home screens use it, so the dot only lights up
 * for messages the list can show and the user can open.
 *
 * Design rationale: built from existing repositories, with every query
 * filtered in the database: the user's own bookings (entrant side) or the
 * bookings at their campsites (owner side), and only messages they sent or
 * received. Nobody else's messages reach the phone.
 *
 * Outstanding issues: the entrant side still reads every campsite for names
 * and owners; campsites are public listings, so nothing private is sent.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 */

/**
 * One conversation the Inbox shows: an active booking and its messages.
 *
 * @property reservation the booking the conversation is about
 * @property campsite the booked campsite
 * @property otherId the other person: the owner on the entrant side, the guest on the owner side
 * @property messages the conversation's messages, in no set order
 * @property unreadCount messages sent to the user that they haven't opened
 */
data class Conversation(
    val reservation: Reservation,
    val campsite: Campsite,
    val otherId: String,
    val messages: List<Message>,
    val unreadCount: Int,
)

/**
 * Live list of a user's conversations on one side of the Inbox. A conversation
 * is an active booking that is the user's own (entrant side) or at one of their
 * campsites (owner side), leaving out bookings at your own campsite, which the
 * conversation screen won't open.
 *
 * @param reservationRepository the bookings the conversations are about
 * @param campsiteRepository the booked campsites and their owners
 * @param messageRepository the user's messages
 * @param userId the person using the phone
 * @param asOwner true for the owner side (chats with guests), false for the entrant side (chats with owners)
 * @return a stream that updates whenever a booking or one of the user's messages changes
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun observeConversations(
    reservationRepository: ReservationRepository,
    campsiteRepository: CampsiteRepository,
    messageRepository: MessageRepository,
    userId: String,
    asOwner: Boolean,
): Flow<List<Conversation>> {
    // The user's bookings on this side, with the campsites they're at.
    val bookings: Flow<Pair<List<Reservation>, Map<String, Campsite>>> =
        if (asOwner) {
            campsiteRepository.observeByOwner(userId).flatMapLatest { campsites ->
                val campsitesById = campsites.associateBy { it.id }
                observeEach(campsites.map { it.id }) { reservationRepository.observeForCampsite(it) }
                    .map { lists -> lists.flatten() to campsitesById }
            }
        } else {
            combine(
                reservationRepository.observeForEntrant(userId),
                campsiteRepository.observeAll(),
            ) { reservations, campsites -> reservations to campsites.associateBy { it.id } }
        }

    return combine(bookings, messageRepository.observeInvolving(userId)) { (reservations, campsitesById), messages ->
        val messagesByReservation = messages.groupBy { it.reservationId }
        reservations
            .filter { it.isActive }
            .mapNotNull { reservation ->
                val campsite = campsitesById[reservation.campsiteId] ?: return@mapNotNull null
                val mine = if (asOwner) campsite.ownerId == userId else reservation.entrantId == userId
                // Skip other people's bookings, and bookings at your own campsite.
                if (!mine || campsite.ownerId == reservation.entrantId) return@mapNotNull null
                val thread = messagesByReservation[reservation.id].orEmpty()
                Conversation(
                    reservation = reservation,
                    campsite = campsite,
                    otherId = if (asOwner) reservation.entrantId else campsite.ownerId,
                    messages = thread,
                    unreadCount = thread.count { it.recipientId == userId && !it.read },
                )
            }
    }
}

/**
 * Live total of a user's unread messages on one side of the Inbox, for the
 * mail dot on that side's home screen. Counts only what [observeConversations]
 * lists, so the dot never shows for a message the user can't open.
 *
 * @param reservationRepository the bookings the conversations are about
 * @param campsiteRepository the booked campsites and their owners
 * @param messageRepository the user's messages
 * @param userId the person using the phone
 * @param asOwner true for the owner home, false for the entrant home
 * @return a stream of the number of unread messages on that side
 */
fun observeUnreadMessageCount(
    reservationRepository: ReservationRepository,
    campsiteRepository: CampsiteRepository,
    messageRepository: MessageRepository,
    userId: String,
    asOwner: Boolean,
): Flow<Int> =
    observeConversations(reservationRepository, campsiteRepository, messageRepository, userId, asOwner)
        .map { conversations -> conversations.sumOf { it.unreadCount } }

/**
 * Watches one stream per ID and combines them into one live list, in the
 * same order as [ids]. An empty list of IDs gives an empty list straight away.
 *
 * @param ids the IDs to watch
 * @param observe opens the stream for one ID
 * @return a stream of the latest value for every ID
 */
internal inline fun <reified T> observeEach(ids: List<String>, crossinline observe: (String) -> Flow<T>): Flow<List<T>> =
    if (ids.isEmpty()) flowOf(emptyList())
    else combine(ids.map { observe(it) }) { values -> values.toList() }

/**
 * Looks up profile pictures one at a time and remembers them, so a screen only
 * downloads the pictures of the people it shows, once each.
 *
 * A new profile picture is saved under a new image ID, so a remembered picture
 * never goes stale. A failed lookup isn't remembered, so it is tried again on
 * the next update.
 *
 * @param imageRepository where the pictures are stored
 */
class ProfilePictures(private val imageRepository: ImageRepository) {

    private val found = mutableMapOf<String, String?>()

    /**
     * Returns a picture as Base64 JPEG text.
     *
     * @param imageId the picture's image ID, or null if the user has none
     * @return the picture, or null if there is none or it couldn't be loaded
     */
    suspend fun get(imageId: String?): String? {
        if (imageId.isNullOrBlank()) return null
        if (imageId in found) return found[imageId]
        return try {
            imageRepository.find(imageId)?.data.also { found[imageId] = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ProfilePictures", "Failed to load picture $imageId", e)
            null
        }
    }
}
