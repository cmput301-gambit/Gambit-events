package com.campsitereservationapp.ui.campsite

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryError
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.WaitingList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException


/**
 * UI state for the lottery registration/edit form.
 *
 * @property isLoading true while loading existing campsite data for editing
 * @property loadError true if loading existing campsite data failed (null or exception)
 * @property isSaving true while the campsite is being saved to the repository
 * @property saveError true if saving to the repository failed with an exception
 * @property isSaved true if the campsite was successfully saved
 * @property campsiteIds list of campsiteIds associated with the lottery
 * @property registrationPeriod DateRange of valid registration period
 * @property reservationPeriod DateRange of valid reservation period
 * @property winnerAmount Amount of winners to be drawn at lottery closing.
 * @property waitlistCapacity Max amount of entrants able to join the waitlist.
 * @property lotteryStage current stage of the lottery.
 * @property errors list of validation errors encountered during save attempts
 * @property shared true if other owners may add their campsites to this lottery (US 02.04.08)
 * @property isHost true if the current user created this lottery and may edit it; false for a
 * co-owner of a shared lottery, who can only withdraw their campsites (US 02.04.08)
 * @property coOwners the other owners' campsites in this shared lottery, one entry per co-owner
 * @property actionError message to show when withdrawing or removing a co-owner fails, or null
 */

/**
 * One co-owner's campsites in a shared lottery, as the lottery form shows them (US 02.04.08).
 *
 * @property ownerId the co-owner's userId
 * @property campsiteNames names of the campsites they added
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
 */
data class CoOwnerCampsites(
    val ownerId: String,
    val campsiteNames: List<String>,
)

data class LotteryFormUiState(
    val isLoading: Boolean = false,
    val loadError: Boolean = false,
    val isSaving: Boolean = false,
    val saveError: Boolean = false,
    val isSaved: Boolean = false,
    val campsiteIds: MutableList<String> = mutableListOf(),
    val registrationPeriod: DateRange = DateRange(LocalDate.now().plusDays(1), LocalDate.now().plusDays(5)),
    val reservationPeriod: DateRange = DateRange(LocalDate.now().plusDays(6), LocalDate.now().plusDays(10)),
    val winnerAmount: String = "",
    val waitlistCapacity: String = "",
    val lotteryStage: String = "",
    val errors: List<LotteryError> = emptyList(),
    val shared: Boolean = false,
    val isHost: Boolean = true,
    val coOwners: List<CoOwnerCampsites> = emptyList(),
    val actionError: String? = null,
)

/**
 * Holds the state for the lottery campsite selection and details editing form.
 *
 * **Purpose:** allows campsite owners to register a new lottery (US 02.04.02, US 02.04.03, US 02.04.07)
 * or update details about an existing campsite US (02.04.06).
 *
 * **Design rationale:** MVVM. Receives its repositories and current user ID from the
 * [com.campsitereservationapp.data.AppContainer] through [Factory], handling validation,
 * persisting new or updated lotteries with stable ID generation for retry safety, preserving
 * unedited fields via copy, handling async load and save errors safely. Saves go through
 * [LotteryRepository.saveAsHost], so co-owners who join a shared lottery while the host edits it
 * aren't overwritten (US 02.04.08).
 *
 * **Outstanding issues:** co-owners are shown by their user ID, since owners have no display name.
 *
 * @property lotteryRepository the shared repository campsites are added/updated in
 * @property currentUserId ID of the owner registering or updating the campsite
 * @property editingLotteryId optional ID of an existing lottery being edited, or null for creation
 */
class LotteryFormViewModel(
    private val lotteryRepository: LotteryRepository,
    private val campsiteRepository: CampsiteRepository,
    private val currentUserId: String,
    private val editingLotteryId: String? = null,
) : ViewModel() {
    private val campsiteIds = mutableListOf<String>()
    private var startingCampsiteIds = mutableListOf<String>()
    private val _uiState = MutableStateFlow(LotteryFormUiState(isLoading = editingLotteryId != null))

    /**
     * Observable stream of the current form UI state.
     */
    val uiState: StateFlow<LotteryFormUiState> = _uiState.asStateFlow()

    private var originalLottery: Lottery? = null

    // Stable ID generation across save retries
    private val newLotteryId by lazy { lotteryRepository.newId() }

    init {
        if (editingLotteryId != null) {
            viewModelScope.launch {
                try {

                    val loaded = lotteryRepository.get(editingLotteryId)
                    originalLottery = loaded
                    if (loaded != null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                loadError = false,
                                campsiteIds = loaded.campsiteIds,
                                registrationPeriod = loaded.registrationPeriod,
                                reservationPeriod = loaded.reservationPeriod,
                                winnerAmount = loaded.winnerAmount.toString(),
                                waitlistCapacity = loaded.waitingList.entrantCap.toString(),
                                lotteryStage = loaded.stage.toString(),
                                shared = loaded.shared,
                                isHost = loaded.ownerId == currentUserId,
                                coOwners = coOwnersOf(loaded),
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, loadError = true) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update { it.copy(isLoading = false, loadError = true) }
                }
            }
        }
    }

    /**
     * Returns a list of campsites based on the owner's id [currentUserId].
     * Screens call this from a LaunchedEffect, so a failed read (for example,
     * no network) is logged and gives an empty list instead of crashing.
     *
     * */
    suspend fun getCampsites(): List<Campsite> =
        try {
            campsiteRepository.getByOwner(currentUserId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("LotteryForm", "Failed to load campsites", e)
            emptyList()
        }

    /**
     * Updates the lottery's assigned winner amount from input in the form state.
     *
     * @param winnerAmount new winner amount as a string
     */
    fun onWinnerAmountChange(winnerAmount: String) {
        _uiState.update { it.copy(winnerAmount = winnerAmount) }
    }

    /**
     * Updates the lottery's assigned waitlist capacity from input in the form state.
     *
     * @param waitlistCapacity new waitlist capacity as a string
     */
    fun onWaitlistCapacityChange(waitlistCapacity: String) {
        _uiState.update { it.copy(waitlistCapacity = waitlistCapacity) }
    }

    /**
     * Sets whether other owners may add their campsites to this lottery (US 02.04.08).
     * Sharing can't be turned off while co-owners still have campsites in it, and can't be
     * turned on for a lottery already saved past DRAFT. Turning it on sets the stage to DRAFT.
     *
     * @param shared true to share the lottery with other owners
     */
    fun onSharedChange(shared: Boolean) {
        _uiState.update {
            when {
                !shared && it.coOwners.isNotEmpty() -> it
                shared && !canTurnOnSharing() -> it
                // A newly shared lottery is saved as a DRAFT first, so other owners get a chance to join.
                shared && !wasSavedShared -> it.copy(shared = true, lotteryStage = LotteryStatus.DRAFT.name)
                else -> it.copy(shared = shared)
            }
        }
    }

    // True if the lottery was already saved as shared, so the host may now open it.
    private val wasSavedShared: Boolean
        get() = originalLottery?.shared == true

    /**
     * True while sharing is being turned on and hasn't been saved yet (US 02.04.08).
     *
     * @return true if the form shares a lottery that wasn't saved as shared
     */
    fun isNewlyShared(): Boolean = _uiState.value.shared && !wasSavedShared

    /**
     * Whether the owner may tick "Share with other owners": always when creating, and when
     * editing only if the lottery is still saved as a DRAFT, since other owners can only join a
     * DRAFT (US 02.04.08).
     *
     * @return true if sharing can be turned on
     */
    fun canTurnOnSharing(): Boolean {
        val saved = originalLottery ?: return true
        return saved.shared || saved.stage == LotteryStatus.DRAFT
    }

    /**
     * The stages the owner may pick right now. A lottery that is newly shared can only be saved
     * as a DRAFT, so other owners can add their campsites before it opens; once it has been
     * saved as shared, the host can open it from Edit Lottery (US 02.04.08).
     *
     * @return the stage names to offer
     */
    fun stageOptions(): List<String> =
        if (isNewlyShared()) listOf(LotteryStatus.DRAFT.name)
        else listOf(LotteryStatus.DRAFT.name, LotteryStatus.OPEN.name, LotteryStatus.DRAWN.name)

    /**
     * Takes the current user's campsites out of a shared lottery they joined as a co-owner
     * (US 02.04.08). Sets [LotteryFormUiState.isSaved] on success so the screen closes.
     */
    fun withdraw() {
        val lotteryId = editingLotteryId ?: return
        if (_uiState.value.isHost || _uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            val saved = try {
                lotteryRepository.withdrawFromShared(lotteryId, currentUserId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _uiState.update {
                if (saved != null) it.copy(isSaving = false, isSaved = true)
                else it.copy(isSaving = false, actionError = WITHDRAW_FAILED)
            }
        }
    }

    /**
     * Lets the host take a co-owner and their campsites out of this shared lottery while it is
     * still a DRAFT (US 02.04.08).
     *
     * @param coOwnerId the co-owner to remove
     */
    fun removeCoOwner(coOwnerId: String) {
        val lotteryId = editingLotteryId ?: return
        if (!_uiState.value.isHost || _uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            val saved = try {
                lotteryRepository.removeCoOwner(lotteryId, currentUserId, coOwnerId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (saved == null) {
                _uiState.update { it.copy(isSaving = false, actionError = REMOVE_FAILED) }
                return@launch
            }
            originalLottery = saved
            val coOwners = coOwnersOf(saved)
            _uiState.update {
                it.copy(isSaving = false, campsiteIds = saved.campsiteIds, coOwners = coOwners)
            }
        }
    }

    // Groups the other owners' campsites in a lottery by owner, for the form to list.
    private suspend fun coOwnersOf(lottery: Lottery): List<CoOwnerCampsites> {
        if (lottery.coOwnerIds.isEmpty()) return emptyList()
        val campsites = lottery.campsiteIds.mapNotNull { campsiteRepository.get(it) }
        return lottery.coOwnerIds.map { ownerId ->
            CoOwnerCampsites(ownerId, campsites.filter { it.ownerId == ownerId }.map { it.name })
        }
    }

    /**
     * Updates the lottery's assigned stage from input in the form state.
     *
     * @param lotteryStage new lottery stage as a string.
     */
    fun onStageChange(lotteryStage: String) {
        if (lotteryStage !in stageOptions()) return
        _uiState.update { it.copy(lotteryStage = lotteryStage)}
    }

    /**
     * @return Returns the registration date range as a [DateRange]
     *
     */
    fun getRegistrationRange(): DateRange {
        return uiState.value.registrationPeriod
    }

    /**
     * @return Returns the reservation date range as a [DateRange]
     *
     */
    fun getReservationRange(): DateRange {
        return uiState.value.reservationPeriod
    }

    /**
     * @return Returns the waitinglist capacity as it should be displayed on the form. In this case, whenever
     * the capacity is -1 or "" it will return "". This is because during saving anything other than
     * a positive integer will throw an error while a blank value should be able to pass and just
     * set the entrant cap to -1 (no cap).
     *
     */
    fun getWaitinglistCapacity(): String {
        if (uiState.value.waitlistCapacity=="-1" || uiState.value.waitlistCapacity=="") {
            return ""
        }
        return uiState.value.waitlistCapacity
    }


    /**
     * Creates a copy of the list of campsiteIds and tries to remove the passed [campsiteId].
     *
     *  @param campsiteId A campsite id string of the newly removed campsite.
     *  @return Returns true if successfully removed, false otherwise.
     * */
    fun onCampsitesChangeRemove(campsiteId: String): Boolean {
        val campsiteIdsCopy = uiState.value.campsiteIds.toMutableList()
        var bool = campsiteIdsCopy.remove(campsiteId)
        _uiState.update { it.copy(campsiteIds=campsiteIdsCopy)}
        return bool
    }

    /**
     * Creates a copy of the list of campsiteIds and tries to add the passed [campsiteId].
     *
     *  @param campsiteId A campsite id string of the newly added campsite.
     *  @return Returns true
     * */
    fun onCampsitesChangeAdd(campsiteId: String): Boolean {
        val campsiteIdsCopy = uiState.value.campsiteIds.toMutableList()
        var bool = campsiteIdsCopy.add(campsiteId)
        _uiState.update { it.copy(campsiteIds=campsiteIdsCopy)}
        return bool
    }

    /**
     *
     * @return Returns the mutable string list of campsiteIds.
     * */
    fun returnCampsiteIds(): MutableList<String> {
        startingCampsiteIds = uiState.value.campsiteIds.toMutableList()
        return uiState.value.campsiteIds
    }
    
    /**
     * Updates the lottery's registration period when called.
     *
     * @param registrationPeriod new DateRange to update the state's registration period.
     */
    fun onRegistrationPeriodChange(registrationPeriod: DateRange) {
        _uiState.update { it.copy(registrationPeriod = registrationPeriod) }
    }

    /**
     * Updates the lottery's reservation period when called.
     *
     * @param reservationPeriod new DateRange to update the state's reservation period.
     */
    fun onReservationPeriodChange(reservationPeriod: DateRange) {
        _uiState.update { it.copy(reservationPeriod = reservationPeriod) }
    }


    /**
     * Returns whether the passed campsiteId is associated with a lottery. We can do this by just
     * getting the very first lottery listed with the campsiteId as an argument.
     * @param campsiteId campsiteId of the campsite to determine if it is already in a lottery.
     * @return Returns true if it is already in a lottery, false otherwise (or if the
     * lotteries couldn't be read, since screens call this from a LaunchedEffect).
     */
    suspend fun campsiteHasLottery(campsiteId: String): Boolean =
        try {
            val lottery: Lottery? = lotteryRepository.listLotteries(campsiteId=campsiteId).first().firstOrNull()
            lottery != null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("LotteryForm", "Failed to check lotteries for $campsiteId", e)
            false
        }


    /**
     * Adds availability by sending an update to the state flow of the [CampsiteFormUiState].
     *
     * @param _uiStateC is the `MutableStateFlow<CampsiteFormUiState>` which will run '.update {}'
     * */
    private fun addAvailability(_uiStateC: MutableStateFlow<CampsiteFormUiState>?=null) {
        _uiStateC?.update { it.copy(availability = uiState.value.reservationPeriod)}
    }

    fun getErrors(): List<LotteryError> {
        return uiState.value.errors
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
     *  to accommodate the _uiState which will be passed into it. Completes (US 02.04.01)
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
            ownerId = currentUserId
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
     * Validates form inputs, trims text values, parses capacity, and saves the campsite
     * to the repository (adding a new one or updating an existing one, preserving unedited fields
     * and maintaining stable IDs for retry safety). Prevents saving if loading is active or
     * encountered a load error. Promotes the user to a campsite owner upon new registration.
     * Sets [LotteryFormUiState.isSaving] during the operation and [LotteryFormUiState.isSaved]
     * upon success, or [LotteryFormUiState.saveError] on exception.
     */
    fun save() {
        val state = _uiState.value
        if (state.isLoading || state.loadError || state.isSaving || state.isSaved) return
        // Only the host edits a shared lottery's details (US 02.04.08).
        if (!state.isHost) return

        val parsedWinnerAmount = state.winnerAmount.toIntOrNull()

        var parsedWaitlistCapacity = state.waitlistCapacity.toIntOrNull()
        // This allows default argument (-1) and an empty string to pass while other characters would
        // be set to null which would throw an error and not allow the user to save until cleared.
        if (state.waitlistCapacity == "") {
            parsedWaitlistCapacity = -1
        }

        val baseLottery = originalLottery ?: Lottery(
            id = newLotteryId,
            ownerId = currentUserId
        )

        var convertedStage = baseLottery.stage
        when (state.lotteryStage) {
            "OPEN" -> convertedStage = LotteryStatus.OPEN
            "DRAFT" -> convertedStage = LotteryStatus.DRAFT
            "DRAWN" -> convertedStage = LotteryStatus.DRAWN
            "CLOSED" -> convertedStage = LotteryStatus.CLOSED
        }
        val lottery = baseLottery.copy(
            campsiteIds = state.campsiteIds,
            registrationPeriod = state.registrationPeriod,
            reservationPeriod = state.reservationPeriod,
            winnerAmount = parsedWinnerAmount ?: 0,
            waitingList = baseLottery.waitingList.copy(entrantCap = parsedWaitlistCapacity ?: -2),
            stage = convertedStage,
            shared = state.shared,
        )

        val errors = lottery.validate().toMutableList()
        if (isNewlyShared() && lottery.stage != LotteryStatus.DRAFT) {
            errors.add(LotteryError.SHARED_MUST_START_AS_DRAFT)
        }
        if (parsedWinnerAmount == null) {
            errors.remove(LotteryError.WINNER_AMOUNT_LESS_THAN_ONE)
            errors.add(LotteryError.CAPACITY_NOT_A_NUMBER)
        }

        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors.distinct()) }
            return
        }

        _uiState.update { it.copy(isSaving = true, saveError = false) }
        viewModelScope.launch {
            try {
                // Adds a new lottery, or merges with the saved copy so co-owners' campsites
                // added meanwhile are kept (US 02.04.08).
                val saved = lotteryRepository.saveAsHost(lottery)
                _uiState.update { it.copy(isSaving = false, isSaved = true, errors = emptyList(), saveError = false) }
                // For each starting campsiteId remove its availability and afterward adds to the
                // availabilities of each campsite now in the lottery.
                startingCampsiteIds.forEach { campsiteId ->
                    updateCampsite(campsiteId, ::removeAvailability)
                }
                saved.campsiteIds.forEach { campsiteId ->
                    updateCampsite(campsiteId, ::addAvailability)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    companion object {
        /**
         * Provides a ViewModel factory for [LotteryFormViewModel], supporting both
         * registration mode and editing mode for an existing campsite.
         */
        fun provideFactory(editingLotteryId: String? = null) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                LotteryFormViewModel(
                    lotteryRepository = app.container.lotteryRepository,
                    campsiteRepository = app.container.campsiteRepository,
                    currentUserId = app.container.currentUserId,
                    editingLotteryId = editingLotteryId
                )
            }
        }

        /** Default factory for creating new campsites. */
        val Factory = provideFactory(null)

        internal const val WITHDRAW_FAILED =
            "Couldn't withdraw your campsites. The lottery may already be open."
        internal const val REMOVE_FAILED =
            "Couldn't remove that owner. The lottery may already be open."
    }
}
