package com.campsitereservationapp.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDateTime

/**
 * One row in the Messages list: a conversation about one reservation.
 *
 * @property reservationId the reservation, used to open the conversation
 * @property name the other person's name
 * @property picture their profile picture as Base64 JPEG text, or null for the placeholder
 * @property campsiteName the reserved campsite
 * @property lastMessage the newest message's text, or null if nobody has written yet
 * @property lastMessageIsMine true if the user sent the newest message
 * @property lastActivity when the newest message was sent, or when the booking was made if there are none
 * @property unreadCount messages sent to the user that they haven't opened
 */
data class ConversationRow(
    val reservationId: String,
    val name: String,
    val picture: String?,
    val campsiteName: String,
    val lastMessage: String?,
    val lastMessageIsMine: Boolean,
    val lastActivity: LocalDateTime,
    val unreadCount: Int,
)

/**
 * Everything the Messages tab shows.
 *
 * @property conversations one row per active reservation, newest activity first
 * @property isLoading true until the first data arrives, so the tab doesn't flash "no messages"
 */
data class ConversationListUiState(
    val conversations: List<ConversationRow> = emptyList(),
    val isLoading: Boolean = true,
) {
    /** How many messages across every row haven't been opened, for the tab's badge. */
    val unreadCount: Int get() = conversations.sumOf { it.unreadCount }
}

/**
 * Holds the state for the Messages tab of the Inbox.
 *
 * **Purpose:** lists the user's conversations, one per active reservation,
 * with the other person's picture and name, the campsite, the newest message
 * and how many are unread (US 01.14.01, 02.12.01). From the entrant home it
 * lists chats with campsite owners; from the owner home, chats with guests.
 *
 * **Design rationale:** MVVM, built only from existing repositories. Every
 * active reservation gets a row, even with no messages yet, so an entrant can
 * start a chat with an owner from here. Combines five live streams so the list
 * re-sorts by itself when a message arrives. A booking the user made at their
 * own campsite is left out, since the conversation screen won't open it.
 *
 * **Outstanding issues:** reads every reservation and message and filters
 * them here, which is fine at our size.
 *
 * @param reservationRepository the reservations the conversations are about
 * @param campsiteRepository campsite names and owners
 * @param userRepository the other person's name and picture ID
 * @param messageRepository the messages themselves
 * @param imageRepository profile pictures
 * @param currentUserId the person using the phone
 * @param asOwner true for the owner side (chats with guests), false for the entrant side (chats with owners)
 */
class ConversationListViewModel(
    reservationRepository: ReservationRepository,
    campsiteRepository: CampsiteRepository,
    userRepository: UserRepository,
    messageRepository: MessageRepository,
    imageRepository: ImageRepository,
    currentUserId: String,
    asOwner: Boolean,
) : ViewModel() {

    /** The current tab state. The screen collects this and redraws every time it changes. */
    val uiState: StateFlow<ConversationListUiState> = combine(
        reservationRepository.observeAll(),
        campsiteRepository.observeAll(),
        userRepository.observeAll(),
        messageRepository.observeAll(),
        imageRepository.observeProfilePictures(),
    ) { reservations, campsites, users, messages, pictures ->
        val campsitesById = campsites.associateBy { it.id }
        val usersById = users.associateBy { it.id }
        val messagesByReservation = messages.groupBy { it.reservationId }

        val rows = reservations
            .filter { it.isActive }
            .mapNotNull { reservation ->
                val campsite = campsitesById[reservation.campsiteId] ?: return@mapNotNull null
                val mine = if (asOwner) campsite.ownerId == currentUserId else reservation.entrantId == currentUserId
                // Skip other people's bookings, and bookings at your own campsite.
                if (!mine || campsite.ownerId == reservation.entrantId) return@mapNotNull null

                val otherId = if (asOwner) reservation.entrantId else campsite.ownerId
                val other = usersById[otherId]
                val thread = messagesByReservation[reservation.id].orEmpty()
                val newest = thread.maxByOrNull { it.sentAt }
                ConversationRow(
                    reservationId = reservation.id,
                    name = other?.name?.takeIf { it.isNotBlank() } ?: if (asOwner) "Guest" else "Campsite owner",
                    picture = other?.profileImageId?.let { pictures[it] },
                    campsiteName = campsite.name,
                    lastMessage = newest?.text,
                    lastMessageIsMine = newest?.senderId == currentUserId,
                    lastActivity = newest?.sentAt ?: reservation.createdAt,
                    unreadCount = thread.count { it.recipientId == currentUserId && !it.read },
                )
            }
            .sortedByDescending { it.lastActivity }

        ConversationListUiState(conversations = rows, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConversationListUiState(),
    )

    companion object {
        /**
         * Builds this ViewModel with the shared repositories from the AppContainer.
         *
         * @param asOwner true for the owner side of the Inbox, false for the entrant side
         */
        fun provideFactory(asOwner: Boolean) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                ConversationListViewModel(
                    app.container.reservationRepository,
                    app.container.campsiteRepository,
                    app.container.userRepository,
                    app.container.messageRepository,
                    app.container.imageRepository,
                    app.container.currentUserId,
                    asOwner,
                )
            }
        }
    }
}
