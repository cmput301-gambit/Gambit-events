package com.campsitereservationapp.ui.admin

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
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * One owner message as the admin sees it: the message plus the names of the
 * people involved and which stay it was about.
 *
 * @property message the message itself
 * @property senderName the owner's name; null if they haven't set one or their profile is gone
 * @property recipientName the entrant's name; null if they haven't set one or their profile is gone
 * @property campsiteName the reserved campsite's name; null if the reservation or campsite is gone
 * @property stayDates the reserved dates; null if the reservation is gone
 * @property senderPicture the owner's profile picture as Base64 JPEG text; null if they have none
 * @property recipientPicture the entrant's profile picture as Base64 JPEG text; null if they have none
 */
data class AdminMessageRow(
    val message: Message,
    val senderName: String? = null,
    val recipientName: String? = null,
    val campsiteName: String? = null,
    val stayDates: DateRange? = null,
    val senderPicture: String? = null,
    val recipientPicture: String? = null,
)

/**
 * UI state for the admin message log screen.
 *
 * @property messages every message owners sent to entrants, newest first
 * @property isLoading true until the first list of messages arrives
 */
data class AdminMessageLogUiState(
    val messages: List<AdminMessageRow> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * ViewModel for the admin message log screen (US 03.12.01).
 *
 * **Purpose:** lets an admin read every message a campsite owner sent to an
 * entrant, newest first, with who sent it, who got it, and which
 * reservation it was about.
 *
 * **Design rationale:** MVVM, following [AdminNotificationLogViewModel].
 * Uses [MessageRepository.observeOwnerMessageLog], which already returns
 * owner messages newest first, and combines it with the users, reservations,
 * campsites and profile pictures streams so each row shows names, faces and
 * the stay instead of raw IDs. Read-only, like the notification log: messages can't be edited or
 * deleted, so the log can't be changed after the fact.
 *
 * **Outstanding issues:** the admin screens don't yet check that the current
 * user is actually an admin. Only owner-to-entrant messages are shown, as
 * the story asks; entrant replies (US 01.14.01) are left out. Messages are
 * deleted along with their reservation or either person's profile, so those
 * drop out of the log.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @property messageRepository the shared repository providing owner messages
 * @property userRepository the shared repository providing owners' and entrants' names
 * @property reservationRepository the shared repository providing the reservation each message is about
 * @property campsiteRepository the shared repository providing campsite names
 * @property imageRepository the shared repository providing profile pictures
 */
class AdminMessageLogViewModel(
    messageRepository: MessageRepository,
    userRepository: UserRepository,
    reservationRepository: ReservationRepository,
    campsiteRepository: CampsiteRepository,
    imageRepository: ImageRepository,
) : ViewModel() {

    /** Live screen state: every owner message with names and its stay, newest first. */
    val uiState: StateFlow<AdminMessageLogUiState> =
        combine(
            messageRepository.observeOwnerMessageLog(),
            userRepository.observeAll(),
            reservationRepository.observeAll(),
            campsiteRepository.observeAll(),
            imageRepository.observeProfilePictures(),
        ) { messages, users, reservations, campsites, pictures ->
            val userNames = users.associate { it.id to it.name.ifBlank { null } }
            val userPictures = users.associate { it.id to it.profileImageId?.let(pictures::get) }
            val reservationsById = reservations.associateBy { it.id }
            val campsiteNames = campsites.associate { it.id to it.name }
            AdminMessageLogUiState(
                messages = messages.map {
                    val reservation = reservationsById[it.reservationId]
                    AdminMessageRow(
                        message = it,
                        senderName = userNames[it.senderId],
                        recipientName = userNames[it.recipientId],
                        campsiteName = reservation?.let { r -> campsiteNames[r.campsiteId] },
                        stayDates = reservation?.dates,
                        senderPicture = userPictures[it.senderId],
                        recipientPicture = userPictures[it.recipientId],
                    )
                },
                isLoading = false,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AdminMessageLogUiState(),
        )

    companion object {
        /**
         * Factory providing [AdminMessageLogViewModel] initialized with [CampsiteApp.container].
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                AdminMessageLogViewModel(
                    app.container.messageRepository,
                    app.container.userRepository,
                    app.container.reservationRepository,
                    app.container.campsiteRepository,
                    app.container.imageRepository,
                )
            }
        }
    }
}
