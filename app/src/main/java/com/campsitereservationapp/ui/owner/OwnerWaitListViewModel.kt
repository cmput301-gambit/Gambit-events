package com.campsitereservationapp.ui.owner

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.data.MessageRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.ui.campsite.CampsiteFormUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * One person on a lottery's waitlist.
 *
 * @property id their device ID
 * @property name their name, or their device ID if they haven't set one
 * @property picture their profile picture as Base64 JPEG text, or null for the placeholder
 */
data class WaitlistEntrant(val id: String, val name: String, val picture: String?)

/**
 * One of the owner's lotteries and who has joined it.
 *
 * @property lotteryId ID of the lottery
 * @property campsiteNames names of the campsites in the lottery, joined with commas
 * @property entrants everyone on the waitlist, in the order they joined
 * @property stage the lottery's current stage, such as OPEN or CLOSED
 * @property canDrawNow true when the viewing owner can draw it straight away:
 *   they host it and it is OPEN
 */
data class LotteryWaitlist(
    val lotteryId: String,
    val campsiteNames: String,
    val entrants: List<WaitlistEntrant>,
    val stage: LotteryStatus = LotteryStatus.OPEN,
    val canDrawNow: Boolean = false,
) {
    /** Everyone's names, in waitlist order. */
    val entrantNames: List<String> get() = entrants.map { it.name }
}

/**
 * Everything the owner waitlist screen needs to draw.
 *
 * @property lotteries the current owner's lotteries and their waitlists
 * @property isLoading true until the first data arrives, so the screen doesn't
 *   wrongly say there are no lotteries while loading
 * @property lotteryPendingRemoval the lottery the owner tapped Remove on, waiting
 *  for them to confirm; null when no confirmation popup is showing
 * @property lotteryPendingDraw the lottery the owner tapped Draw Now on, waiting
 *  for them to confirm; null when no confirmation popup is showing
 */
data class OwnerWaitlistUiState(
    val lotteries: List<LotteryWaitlist> = emptyList(),
    val isLoading: Boolean = true,
    val lotteryPendingRemoval: String? = null,
    val lotteryPendingDraw: String? = null,
)

/**
 * Holds the state for the owner's lottery waitlist screen.
 *
 * **Purpose:** shows a campsite owner who has joined the waitlist for each
 * of their lotteries (US 02.09.01).
 *
 * **Design rationale:** MVVM, like the other screens. Combines the live
 * streams from the lottery, campsite and user repositories, so the list
 * updates on its own when someone joins or leaves. Starts in a loading
 * state until the first data arrives.
 *
 * **Outstanding issues:** loads all users to look up names and pictures,
 * which is fine for this app's size.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param lotteryRepository where the owner's lotteries come from
 * @param campsiteRepository used to show campsite names
 * @param userRepository used to turn entrant IDs into names
 * @param currentOwnerId ID of the owner viewing the screen
 * @param reservationRepository used to delete a removed lottery's reservations
 * @param messageRepository used to delete those reservations' messages
 * @param imageRepository the entrants' profile pictures
 */
class OwnerWaitlistViewModel(
    val lotteryRepository: LotteryRepository,
    val campsiteRepository: CampsiteRepository,
    userRepository: UserRepository,
    val currentOwnerId: String,
    val reservationRepository: ReservationRepository,
    val messageRepository: MessageRepository,
    imageRepository: ImageRepository,
) : ViewModel() {

    init {
        // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for Draw Now needing an app restart to finish.
        // Finish any lottery whose registration ended while the app was open,
        // so the owner doesn't need to restart the app to see the results.
        viewModelScope.launch {
            try {
                lotteryRepository.drawDueLotteries()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OwnerWaitlist", "Failed to draw due lotteries", e)
            }
        }
    }

    // The lottery the admin tapped Remove on, until they confirm or cancel.
    private val pendingRemovalId = MutableStateFlow<String?>(null)

    /**
     * Removes a lottery from the repository by its ID.
     *
     * @param lotteryId ID of the lottery to delete
     */
    fun removeLottery(lotteryId: String) {
        viewModelScope.launch {
            try {
                // Null if it was already removed, for example by a second tap.
                val lottery = lotteryRepository.get(lotteryId) ?: return@launch
                lottery.campsiteIds.forEach { campsiteId ->
                    updateCampsite(campsiteId, ::removeAvailability)
                }

                val reservationList = reservationRepository.deleteByLottery(lotteryId)
                reservationList.forEach {reservation ->
                    messageRepository.deleteByReservation(reservation.id)
                }
                lotteryRepository.delete(lotteryId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OwnerWaitlist", "Failed to remove lottery $lotteryId", e)
            }
        }
    }

    /**
     * Called when the owner taps Remove. Opens the confirmation popup
     * instead of deleting straight away.
     *
     * @param lotteryId the id of the lottery the owner wants to remove.
     */
    fun requestRemoval(lotteryId: String) {
        pendingRemovalId.value = lotteryId
    }

    /**
     * Called when the owner taps Cancel or closes the popup. Nothing is deleted.
     */
    fun cancelRemoval() {
        pendingRemovalId.value = null
    }

    /**
     * Called when the owner confirms. Deletes the lottery waiting for
     * confirmation and closes the popup. Does nothing if no removal is pending.
     */
    fun confirmRemoval() {
        val lottery = pendingRemovalId.value ?: return
        pendingRemovalId.value = null
        removeLottery(lottery)
    }

    // The lottery the owner tapped Draw Now on, until they confirm or cancel.
    private val pendingDrawId = MutableStateFlow<String?>(null)

    /**
     * Called when the owner taps Draw Now. Opens a confirmation popup, since
     * a draw can't be undone.
     *
     * @param lotteryId the lottery the owner wants to draw
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; Draw Now button for owners and lottery screen restyle.
     */
    fun requestDraw(lotteryId: String) {
        pendingDrawId.value = lotteryId
    }

    /** Called when the owner taps Cancel or closes the popup. Nothing is drawn. */
    fun cancelDraw() {
        pendingDrawId.value = null
    }

    /**
     * Called when the owner confirms. Draws the lottery now and notifies its
     * entrants, then closes the popup. Does nothing if no draw is pending.
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; Draw Now button for owners and lottery screen restyle.
     */
    fun confirmDraw() {
        val lotteryId = pendingDrawId.value ?: return
        pendingDrawId.value = null
        viewModelScope.launch {
            try {
                // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for Draw Now needing an app restart to finish.
                // NonCancellable: leaving the screen must not stop a draw halfway,
                // which left it stuck until the app was restarted.
                val drew = withContext(NonCancellable) {
                    lotteryRepository.drawNow(lotteryId, currentOwnerId)
                }
                if (!drew) {
                    Log.w("OwnerWaitlist", "Lottery $lotteryId could not be drawn")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OwnerWaitlist", "Failed to draw lottery $lotteryId", e)
            }
        }
    }


    /**
     * Removes availability by sending an update to the state flow of the [CampsiteFormUiState].
     *
     * @param _uiStateC is the `MutableStateFlow<CampsiteFormUiState>` which will run '.update {}'
     * */
    private fun removeAvailability(_uiStateC: MutableStateFlow<CampsiteFormUiState>?=null) {
        _uiStateC?.update { it.copy(availability = null)}
    }

    /**
     * Updates a campsite based on the passed campsite's id. This is a general update function and will
     *  execute any specific update function passed as long as it takes a `MutableStateFlow<CampsiteFormUiState>`
     *  to accommodate the _uiState which will be passed into it.
     *
     *  @param campsiteId The id of the campsite to be updated
     *  @param update The update function to be executed by [updateCampsite]. Update function requires
     *  taking `MutableStateFlow<CampsiteFormUiState>` as an argument so _uiState may be supplied by [updateCampsite]
     *
     * */
    suspend fun updateCampsite(campsiteId: String, update: (MutableStateFlow<CampsiteFormUiState>?)-> Unit) {
        val _uiStateC = MutableStateFlow(CampsiteFormUiState(isLoading = true))
        val uiStateC: StateFlow<CampsiteFormUiState> = _uiStateC.asStateFlow()
        // A campsite deleted since the lottery was made has nothing to update.
        val loaded = campsiteRepository.get(campsiteId) ?: return
        var originalCampsite: Campsite? = null
        originalCampsite = loaded
        // Load in original campsite
        run {
            _uiStateC.update {
                it.copy(
                    isLoading = false,
                    loadError = false,
                    name = loaded.name,
                    description = loaded.description,
                    location = loaded.location,
                    capacity = loaded.capacity.toString(),
                    tags = loaded.tags,
                    latitude = loaded.latitude,
                    longitude = loaded.longitude,
                    availability = loaded.availability
                )
            }
        }
        val stateC = _uiStateC.value

        // Update campsite
        update(_uiStateC)

        val baseCampsite = originalCampsite ?: Campsite(
            id = campsiteId,
            ownerId = currentOwnerId
        )

        val campsite = baseCampsite.copy(
            name = stateC.name.trim(),
            description = stateC.description.trim(),
            location = stateC.location.trim(),
            capacity = stateC.capacity.toInt(),
            tags = stateC.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            latitude = stateC.latitude,
            longitude = stateC.longitude,
            availability = uiStateC.value.availability,
        )
        _uiStateC.update { it.copy(isSaving = true, saveError = false) }
        campsiteRepository.update(campsite)
        _uiStateC.update {
            it.copy(
                isSaving = false,
                isSaved = true,
                errors = emptyList(),
                saveError = false
            )
        }
    }

    /**
     * The current screen state. The screen collects this and redraws
     * every time it changes.
     */
    val uiState: StateFlow<OwnerWaitlistUiState> =
        combine(
            lotteryRepository.listLotteries(ownerId = currentOwnerId),
            campsiteRepository.observeAll(),
            // Users and their pictures come as one stream, since combine takes at most five.
            userRepository.observeAll().combine(imageRepository.observeProfilePictures()) { users, pictures ->
                users.associate { user ->
                    user.id to (user.name to user.profileImageId?.let { pictures[it] })
                }
            },
            pendingRemovalId,
            pendingDrawId,
        ) { lotteries, campsites, usersById, pending, pendingDraw ->
            OwnerWaitlistUiState(
                lotteries = lotteries.map { lottery ->
                    LotteryWaitlist(
                        lotteryId = lottery.id,
                        campsiteNames = campsites
                            .filter { it.id in lottery.campsiteIds }
                            .joinToString(", ") { it.name }
                            .ifBlank { "Unnamed campsite" },
                        entrants = lottery.waitingList.entrantList.map { id ->
                            val (name, picture) = usersById[id] ?: (null to null)
                            WaitlistEntrant(id, name.takeUnless { it.isNullOrBlank() } ?: id, picture)
                        },
                        stage = lottery.stage,
                        canDrawNow = lottery.ownerId == currentOwnerId && lottery.readyToDrawNow() != null,
                    )
                },
                isLoading = false,
                lotteryPendingRemoval = pending,
                lotteryPendingDraw = pendingDraw,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OwnerWaitlistUiState(),
        )




    companion object {
        /**
         * Builds this ViewModel with the shared repositories and the current
         * user's ID from the AppContainer.
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                OwnerWaitlistViewModel(
                    app.container.lotteryRepository,
                    app.container.campsiteRepository,
                    app.container.userRepository,
                    app.container.currentUserId,
                    app.container.reservationRepository,
                    app.container.messageRepository,
                    app.container.imageRepository,
                )
            }
        }
    }
}