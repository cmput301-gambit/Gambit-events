package com.campsitereservationapp.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.ui.messages.observeUnreadMessageCount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Everything the owner home page shows.
 *
 * @property ownerName the owner's name for the welcome line; blank if they haven't set one
 * @property campsites the owner's own campsites, sorted by name
 * @property ratings each campsite's average star rating, by campsite ID; unrated campsites are missing
 * @property posters each campsite's poster as Base64 JPEG text, by campsite ID; campsites with no poster are missing
 * @property isLoading true until the first data arrives, so the screen doesn't flash "no campsites"
 * @property hasUnread true when the owner has unread messages or notifications, for the mail icon's dot
 */
data class OwnerHomeUiState(
    val ownerName: String = "",
    val campsites: List<Campsite> = emptyList(),
    val ratings: Map<String, Float> = emptyMap(),
    val posters: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val hasUnread: Boolean = false,
)

/**
 * Holds the state for the owner home page (US 02.01.01, 02.03.01).
 *
 * **Purpose:** lists the current owner's campsites, with their posters and
 * ratings, under a welcome line with the owner's name.
 *
 * **Design rationale:** MVVM, like the entrant home. It combines four live
 * streams (the owner's profile, their campsites, all ratings, and the images
 * they uploaded), so the page updates by itself when a campsite, rating or
 * poster changes. Posters come from the owner's own uploads, the same as
 * [OwnerCampsiteListViewModel].
 *
 * **Outstanding issues:** ratings are read for every campsite in the app and
 * then filtered, which is fine at our size.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @property userRepository where the owner's name comes from
 * @property campsiteRepository where the owner's campsites come from
 * @property ratingRepository the ratings, averaged for each card
 * @property imageRepository the posters for each card
 * @property notificationRepository unread notifications, for the mail icon's dot
 * @property messageRepository unread messages, for the mail icon's dot
 * @property reservationRepository the bookings those messages are about, so the dot only counts
 * messages the owner side of the Inbox shows ([observeUnreadMessageCount])
 * @property currentUserId the device ID of the owner using the app
 */
class OwnerHomeViewModel(
    userRepository: UserRepository,
    campsiteRepository: CampsiteRepository,
    ratingRepository: RatingRepository,
    imageRepository: ImageRepository,
    notificationRepository: NotificationRepository,
    messageRepository: MessageRepository,
    reservationRepository: ReservationRepository,
    currentUserId: String,
) : ViewModel() {

    /** The current page state. The screen collects this and redraws every time it changes. */
    val uiState: StateFlow<OwnerHomeUiState> = combine(
        userRepository.observe(currentUserId),
        campsiteRepository.observeByOwner(currentUserId),
        ratingRepository.observeAll(),
        imageRepository.observeByUploader(currentUserId),
        notificationRepository.observeUnreadCount(currentUserId)
            .combine(
                observeUnreadMessageCount(
                    reservationRepository, campsiteRepository, messageRepository, currentUserId, asOwner = true,
                )
            ) { a, b -> a + b > 0 },
    ) { user, campsites, ratings, images, hasUnread ->
        val ownIds = campsites.map { it.id }.toSet()
        val posterData = images.associate { it.id to it.data }
        OwnerHomeUiState(
            ownerName = user?.name.orEmpty(),
            campsites = campsites.sortedBy { it.name.lowercase() },
            ratings = ratings
                .filter { it.campsiteId in ownIds }
                .groupBy { it.campsiteId }
                .mapValues { (_, list) -> list.map { it.score }.average().toFloat() },
            posters = campsites.mapNotNull { campsite ->
                campsite.posterImageId?.let { posterData[it] }?.let { campsite.id to it }
            }.toMap(),
            isLoading = false,
            hasUnread = hasUnread,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OwnerHomeUiState(),
    )

    companion object {
        /** Builds this ViewModel with the shared repositories from the AppContainer. */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                OwnerHomeViewModel(
                    app.container.userRepository,
                    app.container.campsiteRepository,
                    app.container.ratingRepository,
                    app.container.imageRepository,
                    app.container.notificationRepository,
                    app.container.messageRepository,
                    app.container.reservationRepository,
                    app.container.currentUserId,
                )
            }
        }
    }
}
