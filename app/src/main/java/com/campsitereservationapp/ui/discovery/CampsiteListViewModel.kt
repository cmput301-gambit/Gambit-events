package com.campsitereservationapp.ui.discovery

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteFilter
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.ImageRepository
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Rating
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.forEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Date
import java.util.Dictionary

/**
 * Everything the campsite list screen needs to draw itself.
 *
 * The screen reads only this class. It never talks to a repository directly.
 *
 * @property campsites the campsites to show, already filtered by [CampsiteFilter]
 * @property campsiteFilter the instance of [CampsiteFilter] currently being applied to the
 * database.
 * @property isLoading true until the first list of campsites arrives
 * @property campsiteRatings average rating for each campsite, by campsite ID; campsites with no ratings are missing
 * @property posters each campsite's poster as Base64 JPEG text, by campsite ID; campsites with no poster are missing
 * @property activeLotteryCampsiteIds campsites in an OPEN lottery, so their cards show an "ACTIVE LOTTERY" tag
 */
data class CampsiteListUiState(
    val campsites: List<Campsite> = emptyList(),
    val campsiteFilter: CampsiteFilter = CampsiteFilter(),
    val isLoading: Boolean = true,
    val campsiteRatings: Map<String, Float> = emptyMap(),
    val scannedCampsiteExists: Boolean? = null,
    val posters: Map<String, String> = emptyMap(),
    val activeLotteryCampsiteIds: Set<String> = emptySet(),
)

/**
 * Holds the state for the entrant's campsite list screen.
 *
 * **Purpose:** shows campsites to entrants and filters them by search text
 * (US 01.01.01, 01.01.03). Reference example of the team's ViewModel pattern.
 *
 * **Design rationale:** MVVM. Receives its repository from the
 * [com.campsitereservationapp.data.AppContainer] through [Factory], and
 * subscribes to the repository's live stream, so the list updates on its own
 * whenever campsite data changes.
 *
 * **Outstanding issues:** Huge popin when loading the individual scores for each campsite.
 *
 * @property campsiteRepository The shared repository campsites come from
 * @property ratingRepository The shared repository ratings come from, for each card's stars
 * @property imageRepository The shared repository posters come from, for each card's picture
 * @property lotteryRepository The shared repository lotteries come from, for each card's active lottery tag
 */
class CampsiteListViewModel(
    private val campsiteRepository: CampsiteRepository,
    private val ratingRepository: RatingRepository,
    private val imageRepository: ImageRepository,
    private val lotteryRepository: LotteryRepository,
) : ViewModel() {

    // State that belongs to this screen only: what the user typed.
    // Private and mutable, so only this ViewModel can change it.
    private val campsiteFilter : MutableStateFlow<CampsiteFilter> = MutableStateFlow(CampsiteFilter())

    private val _scannedCampsiteExists = MutableStateFlow<Boolean?>(null)



    val uiStateCombine = combine(
        campsiteRepository.observeAll(), // live campsite list from the repository
        campsiteFilter,                 // live filter from the user
        ratingRepository.observeAll(),  // live ratings, so averages stay current
        imageRepository.observeAll(),   // live posters for the cards
        lotteryRepository.observeAll(), // live lotteries, for the active lottery tag


    ) { campsites, filter, ratings, images, lotteries ->
        val posterData = images.filter { it.kind == ImageKind.CAMPSITE }.associate { it.id to it.data }
        // Same rule as the owner's list: only OPEN lotteries count as active.
        val activeIds = lotteries
            .filter { it.stage == LotteryStatus.OPEN }
            .flatMap { it.campsiteIds }
            .toSet()
        // Turn raw data into exactly what the screen needs to draw.
        CampsiteListUiState(
            campsites = filter.apply(campsites, activeIds),//.filter { it.name.contains(query, ignoreCase = true) },
            campsiteFilter = filter,
            isLoading = false, // data has arrived, so we're done loading
            // One download of all ratings, averaged per campsite on the device.
            campsiteRatings = ratings.groupBy { it.campsiteId }
                .mapValues { (_, forCampsite) -> forCampsite.map { it.score }.average().toFloat() },
            posters = campsites.mapNotNull { campsite ->
                campsite.posterImageId?.let { posterData[it] }?.let { campsite.id to it }
            }.toMap(),
            activeLotteryCampsiteIds = activeIds,
        )
    }


    /**
     * The current screen state. The screen collects this and redraws
     * every time it changes.
     */
    val uiState: StateFlow<CampsiteListUiState> =
    // combine() listens to two streams at once. Whenever EITHER one
    // changes (new campsite data, or new search text), the block below
        // runs again with the latest value from each.
        combine(
            uiStateCombine, _scannedCampsiteExists

        ) { state, scannedExists ->
            state.copy(scannedCampsiteExists = scannedExists)
        }
            // stateIn() turns the stream into a StateFlow the screen can read.
            .stateIn(
                // Tie the subscription to this ViewModel's lifetime.
                // It's cancelled automatically when the ViewModel is cleared.
                scope = viewModelScope,
                // Stop the listener once the screen is gone for 5 seconds
                started = SharingStarted.WhileSubscribed(5_000),
                // What the screen shows before any data arrives.
                // Its isLoading = true lets the screen show a spinner.
                initialValue = CampsiteListUiState(),
            )

    /**
     * Called by the screen whenever the search text changes.
     *
     * Updating [campsiteFilter] makes combine() recalculate the state,
     * so the filtered list updates automatically.
     *
     * @param query the new search text
     */
    fun onFilterName(query: String) {
        campsiteFilter.update { it.copy(searchText = query) }
    }
    /**
     * Called by the screen whenever the occupancy changes.
     *
     * Updating [campsiteFilter] makes combine() recalculate the state,
     * so the filtered list updates automatically.
     *
     * @param occupancy the new minimum occupancy to filter by
     */
    fun onFilterOccupancy(occupancy: String){
        var newOccupancy : Int? = occupancy.toIntOrNull()
        if(newOccupancy == null) newOccupancy = 0
        campsiteFilter.update { it.copy(occupancy = newOccupancy) }
    }

    /**
     * Called by the screen whenever the location changes.
     *
     * Updating [campsiteFilter] makes combine() recalculate the state,
     * so the filtered list updates automatically.
     *
     * @param location the location to filter by
     */
    fun onFilterLocation(location: String){
        campsiteFilter.update { it.copy(location = location) }
    }
    /**
     * Called by the screen whenever the DatePicker confirms a new selection.
     *
     * Updating [campsiteFilter] makes combine() recalculate the state,
     * so the filtered list updates automatically.
     *
     * @param start the start date to filter by.
     * @param finish the end date to filter by.
     */
    fun onFilterDateRange(start: LocalDate?, finish: LocalDate?){
        val newRange = if(start != null && finish != null && !finish.isBefore(start)) {
            DateRange(start, finish)
        }else null
        campsiteFilter.update { it.copy(dateRange = newRange) }
    }

    fun campsiteExistsById(campsiteId: String) {
        viewModelScope.launch {
            _scannedCampsiteExists.value = (campsiteRepository.get(campsiteId) != null)
            Log.d("qr", "Scanned Campsite Exists: ${uiState.value.scannedCampsiteExists}")
        }
    }

    fun resetScannedCampsiteExists() {
        _scannedCampsiteExists.value = null
    }
    /**
     * Called by the screen when the "Active Lotteries" switch changes.
     *
     * Updating [campsiteFilter] makes combine() recalculate the state,
     * so the filtered list updates automatically.
     *
     * @param activeOnly true to show only campsites in an OPEN lottery
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    fun onFilterActiveLottery(activeOnly: Boolean) {
        campsiteFilter.update { it.copy(activeLotteryOnly = activeOnly) }
    }



    companion object {
        /**
         * Builds this ViewModel with the shared repository from the AppContainer.
         *
         * Android hands every factory the Application object under
         * APPLICATION_KEY. Because the manifest registers CampsiteApp, we can
         * cast it and reach the container. The ViewModel itself never sees
         * the container; it only receives the repository it needs.
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                CampsiteListViewModel(
                    app.container.campsiteRepository,
                    app.container.ratingRepository,
                    app.container.imageRepository,
                    app.container.lotteryRepository,
                )
            }
        }
    }
}