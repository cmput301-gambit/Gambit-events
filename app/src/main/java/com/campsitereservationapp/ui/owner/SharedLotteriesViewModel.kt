package com.campsitereservationapp.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.Lottery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * One shared lottery as the shared lotteries board shows it (US 02.04.08).
 *
 * @property lottery the shared lottery
 * @property hostCampsiteNames names of the host's campsites in it
 * @property otherCampsiteNames names of the co-owners' campsites in it, other than the viewer's
 * @property myCampsiteNames names of the viewer's own campsites in it; empty if they haven't joined
 * @property canWithdraw true if the viewer joined and the lottery is still a DRAFT
 */
data class SharedLotteryItem(
    val lottery: Lottery,
    val hostCampsiteNames: List<String>,
    val otherCampsiteNames: List<String>,
    val myCampsiteNames: List<String>,
    val canWithdraw: Boolean,
)

/**
 * UI state for the shared lotteries board (US 02.04.08).
 *
 * @property hosted shared lotteries the viewer created, at any stage, so they can open them
 * @property joinable shared DRAFT lotteries hosted by other owners that the viewer hasn't joined
 * @property joined lotteries the viewer is a co-owner of, at any stage
 * @property freeCampsites the viewer's campsites that aren't in any lottery yet
 * @property hasCampsites true if the viewer has registered any campsite at all
 * @property addingToLotteryId the lottery the viewer is picking campsites for, or null
 * @property selectedCampsiteIds the campsites picked so far
 * @property isWorking true while adding or withdrawing
 * @property message a short result or error to show, or null
 * @property isLoading true until the first data arrives
 */
data class SharedLotteriesUiState(
    val hosted: List<SharedLotteryItem> = emptyList(),
    val joinable: List<SharedLotteryItem> = emptyList(),
    val joined: List<SharedLotteryItem> = emptyList(),
    val freeCampsites: List<Campsite> = emptyList(),
    val hasCampsites: Boolean = false,
    val addingToLotteryId: String? = null,
    val selectedCampsiteIds: Set<String> = emptySet(),
    val isWorking: Boolean = false,
    val message: String? = null,
    val isLoading: Boolean = true,
)

// The parts of the state the user changes, kept apart from the live data.
private data class SharedLotteriesInput(
    val addingToLotteryId: String? = null,
    val selectedCampsiteIds: Set<String> = emptySet(),
    val isWorking: Boolean = false,
    val message: String? = null,
)

/**
 * ViewModel for the shared lotteries board, where owners list their campsites in another
 * owner's lottery (US 02.04.08).
 *
 * **Purpose:** shows the shared lotteries the current owner hosts (so they can open them from
 * Edit Lottery), the shared DRAFT lotteries other owners are hosting, and the ones the current
 * owner has joined, and lets them add their free campsites to one or withdraw them.
 *
 * **Design rationale:** MVVM. Combines live lotteries and campsites so the board updates when
 * another owner joins or the host opens the lottery. Adding and withdrawing call the named
 * actions [LotteryRepository.addCampsitesToShared] and [LotteryRepository.withdrawFromShared],
 * which check ownership and stage inside a transaction.
 *
 * **Outstanding issues:** hosts are shown by their campsites' names, since owners have no
 * display name.
 *
 * @property lotteryRepository the shared repository lotteries are read from and changed in
 * @property campsiteRepository the shared repository campsite names come from
 * @property currentUserId ID of the logged-in campsite owner
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
 */
class SharedLotteriesViewModel(
    private val lotteryRepository: LotteryRepository,
    private val campsiteRepository: CampsiteRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val input = MutableStateFlow(SharedLotteriesInput())

    /**
     * Observable stream of the board's state.
     */
    val uiState: StateFlow<SharedLotteriesUiState> = combine(
        lotteryRepository.observeAll(),
        campsiteRepository.observeAll(),
        input,
    ) { lotteries, campsites, input ->
        val byId = campsites.associateBy { it.id }
        val taken = lotteries.flatMap { it.campsiteIds }.toSet()
        val hosted = lotteries
            .filter { it.shared && it.ownerId == currentUserId }
            .map { toItem(it, byId) }
        val joinable = lotteries
            .filter { it.isOpenToCoOwners && !it.isRunBy(currentUserId) }
            .map { toItem(it, byId) }
        val joined = lotteries
            .filter { currentUserId in it.coOwnerIds }
            .map { toItem(it, byId) }
        val mine = campsites.filter { it.ownerId == currentUserId }
        SharedLotteriesUiState(
            hosted = hosted,
            joinable = joinable,
            joined = joined,
            freeCampsites = mine.filter { it.id !in taken },
            hasCampsites = mine.isNotEmpty(),
            addingToLotteryId = input.addingToLotteryId,
            selectedCampsiteIds = input.selectedCampsiteIds,
            isWorking = input.isWorking,
            message = input.message,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SharedLotteriesUiState(),
    )

    private fun toItem(lottery: Lottery, byId: Map<String, Campsite>): SharedLotteryItem {
        val campsites = lottery.campsiteIds.mapNotNull { byId[it] }
        return SharedLotteryItem(
            lottery = lottery,
            hostCampsiteNames = campsites.filter { it.ownerId == lottery.ownerId }.map { it.name },
            otherCampsiteNames = campsites
                .filter { it.ownerId != lottery.ownerId && it.ownerId != currentUserId }
                .map { it.name },
            // For the host, their campsites are already the card's title.
            myCampsiteNames = if (lottery.ownerId == currentUserId) emptyList()
            else campsites.filter { it.ownerId == currentUserId }.map { it.name },
            canWithdraw = currentUserId in lottery.coOwnerIds && lottery.isOpenToCoOwners,
        )
    }

    /**
     * Starts picking campsites to add to a shared lottery.
     *
     * @param lotteryId the lottery to add campsites to
     */
    fun startAdding(lotteryId: String) {
        input.update { SharedLotteriesInput(addingToLotteryId = lotteryId) }
    }

    /**
     * Picks or unpicks one of the owner's free campsites.
     *
     * @param campsiteId the campsite to toggle
     */
    fun toggleCampsite(campsiteId: String) {
        input.update {
            val picked = it.selectedCampsiteIds
            it.copy(selectedCampsiteIds = if (campsiteId in picked) picked - campsiteId else picked + campsiteId)
        }
    }

    /**
     * Stops picking campsites without adding any.
     */
    fun cancelAdding() {
        input.update { it.copy(addingToLotteryId = null, selectedCampsiteIds = emptySet()) }
    }

    /**
     * Adds the picked campsites to the lottery being joined.
     */
    fun confirmAdding() {
        val current = input.value
        val lotteryId = current.addingToLotteryId ?: return
        if (current.isWorking) return
        if (current.selectedCampsiteIds.isEmpty()) {
            input.update { it.copy(message = PICK_ONE) }
            return
        }
        input.update { it.copy(isWorking = true, message = null) }
        viewModelScope.launch {
            val saved = runSafely {
                lotteryRepository.addCampsitesToShared(
                    lotteryId, currentUserId, current.selectedCampsiteIds.toList()
                )
            }
            input.update {
                if (saved != null) SharedLotteriesInput(message = ADDED)
                else it.copy(isWorking = false, message = ADD_FAILED)
            }
        }
    }

    /**
     * Takes the owner's campsites out of a shared lottery they joined.
     *
     * @param lotteryId the lottery to withdraw from
     */
    fun withdraw(lotteryId: String) {
        if (input.value.isWorking) return
        input.update { it.copy(isWorking = true, message = null) }
        viewModelScope.launch {
            val saved = runSafely { lotteryRepository.withdrawFromShared(lotteryId, currentUserId) }
            input.update {
                it.copy(isWorking = false, message = if (saved != null) WITHDRAWN else WITHDRAW_FAILED)
            }
        }
    }

    /**
     * Hides the current message.
     */
    fun dismissMessage() {
        input.update { it.copy(message = null) }
    }

    // Runs a repository action, treating a failure like a refused change.
    private suspend fun <T> runSafely(action: suspend () -> T?): T? =
        try {
            action()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    companion object {
        internal const val PICK_ONE = "Pick at least one campsite to add."
        internal const val ADDED = "Your campsites were added to the lottery."
        internal const val ADD_FAILED =
            "Couldn't add your campsites. The lottery may have opened, or a campsite is already in a lottery."
        internal const val WITHDRAWN = "Your campsites were taken out of the lottery."
        internal const val WITHDRAW_FAILED =
            "Couldn't withdraw your campsites. The lottery may already be open."

        /**
         * ViewModel factory for [SharedLotteriesViewModel] built from [CampsiteApp.container].
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                SharedLotteriesViewModel(
                    app.container.lotteryRepository,
                    app.container.campsiteRepository,
                    app.container.currentUserId,
                )
            }
        }
    }
}
