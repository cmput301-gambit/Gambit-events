package com.campsitereservationapp.ui.home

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
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.ui.messages.observeUnreadMessageCount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Everything the entrant home screen shows. The screen reads only this class
 * and never talks to a repository directly.
 *
 * @property entrantName the entrant's name for the welcome line; blank if they haven't set one
 * @property campsites every campsite, sorted by name
 * @property campsiteRating each campsite's average star rating, by campsite ID; unrated campsites are missing
 * @property campsitePosters each campsite's poster as Base64 JPEG text, by campsite ID; campsites with no poster are missing
 * @property isLoading true until the first data arrives, so the screen doesn't flash "no campsites"
 * @property hasUnread true when the entrant has unread messages or notifications, for the mail icon's dot
 */
data class EntrantHomeUiState(
    val entrantName: String = "",
    val campsites: List<Campsite> = emptyList(),
    val campsiteRating: Map<String, Float> = emptyMap(),
    val campsitePosters: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val hasUnread: Boolean = false,
)

/**
 * Holds the state for the entrant home screen.
 *
 * **Purpose:** provides the entrant's name and every campsite, with its
 * average rating and poster, for the home page's cards.
 *
 * **Design rationale:** MVVM. Receives its repositories and user ID from the
 * [com.campsitereservationapp.data.AppContainer] through [Factory], and
 * combines four live streams (the entrant's profile, campsites, ratings and
 * campsite images), so the page updates by itself when any of them change.
 * The profile itself is created at app start by `CampsiteApp`.
 *
 * **Outstanding issues:** this is the start page for everyone, when it should
 * depend on the current user's roles. Ratings and images are read for every
 * campsite, which is fine at our size.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @property userRepository where the entrant's name comes from
 * @property campsiteRepository the campsites to list
 * @property ratingRepository the ratings, averaged for each card
 * @property imageRepository the posters for each card
 * @property notificationRepository unread notifications, for the mail icon's dot
 * @property messageRepository unread messages, for the mail icon's dot
 * @property reservationRepository the bookings those messages are about, so the dot only counts
 * messages the entrant side of the Inbox shows ([observeUnreadMessageCount])
 * @property currentEntrantId the device ID of the entrant using the app
 */
class EntrantHomeScreenViewModel(
    userRepository: UserRepository,
    campsiteRepository: CampsiteRepository,
    ratingRepository: RatingRepository,
    imageRepository: ImageRepository,
    notificationRepository: NotificationRepository,
    messageRepository: MessageRepository,
    reservationRepository: ReservationRepository,
    currentEntrantId: String,
) : ViewModel() {

    /**
     * The current screen state. The screen collects this and redraws
     * every time it changes.
     */
    val uiState: StateFlow<EntrantHomeUiState> = combine(
        userRepository.observe(currentEntrantId),
        campsiteRepository.observeAll(),
        ratingRepository.observeAll(),
        imageRepository.observeAll(),
        notificationRepository.observeUnreadCount(currentEntrantId)
            .combine(
                observeUnreadMessageCount(
                    reservationRepository, campsiteRepository, messageRepository, currentEntrantId, asOwner = false,
                )
            ) { a, b -> a + b > 0 },
    ) { user, campsites, ratings, images, hasUnread ->
        val posterData = images.filter { it.kind == ImageKind.CAMPSITE }.associate { it.id to it.data }
        EntrantHomeUiState(
            entrantName = user?.name.orEmpty(),
            campsites = campsites.sortedBy { it.name.lowercase() },
            campsiteRating = ratings
                .groupBy { it.campsiteId }
                .mapValues { (_, list) -> list.map { it.score }.average().toFloat() },
            campsitePosters = campsites.mapNotNull { campsite ->
                campsite.posterImageId?.let { posterData[it] }?.let { campsite.id to it }
            }.toMap(),
            isLoading = false,
            hasUnread = hasUnread,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EntrantHomeUiState(),
    )

    companion object {
        /**
         * Builds this ViewModel with the shared repositories from the AppContainer.
         *
         * Android hands every factory the Application object under
         * APPLICATION_KEY. Because the manifest registers CampsiteApp, we can
         * cast it and reach the container. The ViewModel itself never sees
         * the container; it only receives the repositories it needs.
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                EntrantHomeScreenViewModel(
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
