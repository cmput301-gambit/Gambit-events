package com.campsitereservationapp.ui.messages

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.coroutines.cancellation.CancellationException

/**
 * One entrant staying at the owner's campsite.
 *
 * @property reservationId ID of their reservation, used to open the conversation
 * @property guestName the entrant's name, or "Guest" if they haven't set one
 * @property dates the reserved dates as text, like "Dec 2 - Dec 4"
 * @property picture the entrant's profile picture as Base64 JPEG text, or null for the placeholder
 */
data class GuestItem(
    val reservationId: String,
    val guestName: String,
    val dates: String,
    val picture: String? = null,
)

/**
 * Everything the owner's guest list needs to draw.
 *
 * @property isLoading true until the first data arrives
 * @property guests the campsite's current and upcoming guests, earliest first
 * @property blockedReason why this user can't see the list, or null if they can
 * @property campsiteName the campsite's name, shown under the title
 */
data class OwnerGuestsUiState(
    val isLoading: Boolean = true,
    val guests: List<GuestItem> = emptyList(),
    val blockedReason: String? = null,
    val campsiteName: String = "",
)

/**
 * Holds the state for the list of entrants a campsite owner can message.
 *
 * **Purpose:** shows the owner who has an active reservation at one of
 * their campsites, so they can pick someone to message (US 02.12.01).
 * Only the campsite's owner can see the list; anyone else, or a campsite
 * that no longer exists, gets a message explaining why instead.
 *
 * **Design rationale:** MVVM, like the other screens. Checks the campsite's
 * owner first, so guest names and dates are never loaded for someone else.
 * Then watches the campsite's reservations and only the guests in them, so
 * the list updates on its own when someone reserves or cancels, without
 * downloading other users' profiles. Pictures are fetched once each through
 * [ProfilePictures]. Reservations that have already ended are left out, since
 * the story is about users who are reserving.
 *
 * **Outstanding issues:** this is a messaging list only; the owner's full
 * reservation lists are separate stories (02.07.01 to 02.07.03).
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param reservationRepository where the campsite's reservations come from
 * @param userRepository used to show entrants' names
 * @param campsiteRepository used to check who owns the campsite
 * @param imageRepository the entrants' profile pictures
 * @param currentUserId the person using the phone; must own the campsite
 * @param today used to hide reservations that have ended; tests pass a fixed date
 */
class OwnerGuestsViewModel(
    private val reservationRepository: ReservationRepository,
    private val userRepository: UserRepository,
    private val campsiteRepository: CampsiteRepository,
    private val imageRepository: ImageRepository,
    private val currentUserId: String,
    private val today: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(OwnerGuestsUiState())

    /** The current screen state. The screen redraws every time it changes. */
    val uiState: StateFlow<OwnerGuestsUiState> = _uiState.asStateFlow()

    private var watchJob: Job? = null

    private val pictures = ProfilePictures(imageRepository)

    /**
     * Starts showing the guests of one campsite. Called by the screen when it
     * opens. If the campsite is missing or the current user doesn't own it,
     * shows why instead of the list.
     *
     * @param campsiteId the owner's campsite
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun load(campsiteId: String) {
        watchJob?.cancel()
        watchJob = viewModelScope.launch {
            try {
                val campsite = campsiteRepository.get(campsiteId)
                if (campsite == null) {
                    _uiState.value = blocked("This campsite no longer exists.")
                    return@launch
                }
                if (campsite.ownerId != currentUserId) {
                    _uiState.value = blocked("Only this campsite's owner can message its guests.")
                    return@launch
                }
                reservationRepository.observeForCampsite(campsiteId).flatMapLatest { reservations ->
                    val current = reservations.filter { it.isActive && !it.dates.finish.isBefore(today) }
                    // Watch only these guests, for their names and pictures.
                    observeEach(current.map { it.entrantId }.distinct()) { userRepository.observe(it) }
                        .map { users ->
                            val usersById = users.filterNotNull().associateBy { it.id }
                            OwnerGuestsUiState(
                                isLoading = false,
                                campsiteName = campsite.name,
                                guests = current.map {
                                    val guest = usersById[it.entrantId]
                                    GuestItem(
                                        reservationId = it.id,
                                        guestName = guest?.name.takeUnless { name -> name.isNullOrBlank() } ?: "Guest",
                                        dates = "${it.dates.start.format(dayFormat)} - ${it.dates.finish.format(dayFormat)}",
                                        picture = pictures.get(guest?.profileImageId),
                                    )
                                },
                            )
                        }
                }.collect { _uiState.value = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OwnerGuests", "Failed to load guests for $campsiteId", e)
                _uiState.value = blocked("Couldn't load your guests. Check your connection and try again.")
            }
        }
    }

    // Shows dates like "Dec 2".
    private val dayFormat = DateTimeFormatter.ofPattern("MMM d")

    private fun blocked(reason: String) = OwnerGuestsUiState(isLoading = false, blockedReason = reason)

    companion object {
        /**
         * Builds this ViewModel with the shared repositories and the current
         * user's ID from the AppContainer.
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                OwnerGuestsViewModel(
                    app.container.reservationRepository,
                    app.container.userRepository,
                    app.container.campsiteRepository,
                    app.container.imageRepository,
                    app.container.currentUserId,
                )
            }
        }
    }
}