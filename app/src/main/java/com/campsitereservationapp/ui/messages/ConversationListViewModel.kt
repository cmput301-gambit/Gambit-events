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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
 * **Design rationale:** MVVM, built only from existing repositories. Which
 * conversations show comes from [observeConversations], the same rule the mail
 * dot on both home screens uses, so the dot and this list always agree. Every
 * active reservation gets a row, even with no messages yet, so an entrant can
 * start a chat with an owner from here. Only the people in the list are looked
 * up, and their pictures are fetched once each through [ProfilePictures], so the
 * phone never downloads other users' messages, profiles or photos.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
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

    private val pictures = ProfilePictures(imageRepository)

    /** The current tab state. The screen collects this and redraws every time it changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ConversationListUiState> =
        observeConversations(reservationRepository, campsiteRepository, messageRepository, currentUserId, asOwner)
            .flatMapLatest { conversations ->
                // Watch only the people this list shows, for their names and pictures.
                val otherIds = conversations.map { it.otherId }.distinct()
                observeEach(otherIds) { userRepository.observe(it) }.map { users ->
                    val usersById = users.filterNotNull().associateBy { it.id }
                    val rows = conversations.map { conversation ->
                        val other = usersById[conversation.otherId]
                        val newest = conversation.messages.maxByOrNull { it.sentAt }
                        ConversationRow(
                            reservationId = conversation.reservation.id,
                            name = other?.name?.takeIf { it.isNotBlank() } ?: if (asOwner) "Guest" else "Campsite owner",
                            picture = pictures.get(other?.profileImageId),
                            campsiteName = conversation.campsite.name,
                            lastMessage = newest?.text,
                            lastMessageIsMine = newest?.senderId == currentUserId,
                            lastActivity = newest?.sentAt ?: conversation.reservation.createdAt,
                            unreadCount = conversation.unreadCount,
                        )
                    }.sortedByDescending { it.lastActivity }
                    ConversationListUiState(conversations = rows, isLoading = false)
                }
            }
            .stateIn(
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
