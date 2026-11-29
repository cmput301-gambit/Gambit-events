package com.campsitereservationapp.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.RatingRepository
import com.campsitereservationapp.data.SampleData.campsites
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.ImageKind
import com.campsitereservationapp.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import com.campsitereservationapp.data.ImageRepository

/**
 * Everything the entrant home screen needs to properly address the current user.
 *
 * The screen reads only this class. It never talks to a repository directly.
 *
 * @property entrantName determines the text displayed in the "Welcome back, " textbox.
 */
data class EntrantHomeUiState(
    val entrantName: String = "",
    val campsites: List<Campsite> = emptyList(),
    val campsiteRating: Map<String, Float> = emptyMap(),
    val campsitePosters: Map<String, String> = emptyMap(),
)

/**
 * Holds the state for the entrant home screen.
 *
 * **Purpose:** provides an entry point for many subsequent screens covering most of the
 * entrant User Stories.
 *
 * **Design rationale:** MVVM. Receives its repository and user ID from the
 * [com.campsitereservationapp.data.AppContainer] through [Factory], and
 * subscribes to the repository's live stream, so the screen adapts correctly to the current user.
 *
 * **Outstanding issues:** Currently the default screen, when it should be determined by the
 * current users roles.
 *
 * @property userRepository The shared repository users come from
 * @property campsiteRepository The campsite storage
 * @property ratingRepository The ratings, averaged for each card
 * @property imageRepository The shared repository posters come from, for each card's picture
 * @property currentEntrantId The id of the current user as a string
 */
class EntrantHomeScreenViewModel(
    private val userRepository: UserRepository,
    campsiteRepository: CampsiteRepository,
    private val ratingRepository: RatingRepository,
    imageRepository: ImageRepository,
    private val currentEntrantId: String,
) : ViewModel() {

    //Name to be displayed on screen
    private val entrantName : MutableStateFlow<String> = MutableStateFlow<String>(
        currentEntrantId
    )
    //Updating the users name based on values from the userRepository. When the first time launch screen
    //is done, this should always return a real name instead of a blank or the device ID.
    init {
        viewModelScope.launch {
            try {
                val user: User = userRepository.getOrCreate(currentEntrantId)
                entrantName.update { user.name }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EntrantHome", "Failed to load user $currentEntrantId", e)
            }
        }
    }

    /**
     * The current screen state. The screen collects this and redraws
     * every time it changes.
     */
    val uiState: StateFlow<EntrantHomeUiState> =

        combine(
            userRepository.observe(currentEntrantId),
            campsiteRepository.observeAll(),
            ratingRepository.observeAll(),
            imageRepository.observeAll(),   // live posters for the cards
        ) { /*lotteries,*/ user, campsites, ratings, images  -> //The lotteries observing will be used to add an icon over the menu if any have changed
            val ratingsMap: Map <String, Float> = ratings
                .groupBy { it.campsiteId }
                .mapValues { (_, list) ->
                    list.map { it.score }.average().toFloat()
                }
            val posterData = images.filter { it.kind == ImageKind.CAMPSITE }.associate { it.id to it.data }
            val postersMap: Map<String, String> = campsites.mapNotNull { campsite ->
                campsite.posterImageId?.let { posterData[it] }?.let { campsite.id to it }
            }.toMap()
            EntrantHomeUiState(
                user?.name ?: "", //Not sure why this needs to be indexed at 0... it works when I add it though.
                campsites = campsites.sortedBy {it.name.lowercase()},
                campsiteRating = ratingsMap,
                campsitePosters = postersMap,
            )
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = EntrantHomeUiState(),
            )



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
                EntrantHomeScreenViewModel(
                    app.container.userRepository,
                    app.container.campsiteRepository,
                    app.container.ratingRepository,
                    app.container.imageRepository,
                    app.container.currentUserId
                )
            }
        }
    }
}