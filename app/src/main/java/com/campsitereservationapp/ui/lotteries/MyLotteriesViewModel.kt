package com.campsitereservationapp.ui.lotteries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.CampsiteRepository
import com.campsitereservationapp.data.LotteryRepository
import com.campsitereservationapp.data.ReservationRepository
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.Reservation
import com.campsitereservationapp.model.ReservationStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Where the entrant stands in one lottery. Listed in the order the page
 * shows them: things to act on first, finished ones last.
 */
enum class MyLotteryStatus {
    /** Picked in the draw and hasn't booked yet. */
    WON,

    /** Registration is still open; the draw hasn't happened. */
    WAITING,

    /** Registration has closed and the draw runs the next time the app opens. */
    DRAWING,

    /** Won and booked their dates. */
    BOOKED,

    /** Won, but the owner turned their booking down, so they can't book again (US 02.08.01). */
    REJECTED,

    /** Not picked in the draw. */
    NOT_SELECTED,

    /** Won, then gave up their spot. */
    DECLINED,
}

/**
 * One card on the My Lotteries page.
 *
 * @property lotteryId the lottery's ID, for booking
 * @property campsiteId the first campsite in the lottery, opened when the card is tapped; blank if none is left
 * @property campsiteNames the lottery's campsites, e.g. "Pine Ridge, Aspen Hollow"
 * @property status where the entrant stands
 * @property registration when entrants can join
 * @property stay the dates winners can book
 */
data class MyLotteryItem(
    val lotteryId: String,
    val campsiteId: String,
    val campsiteNames: String,
    val status: MyLotteryStatus,
    val registration: DateRange,
    val stay: DateRange,
)

/**
 * Everything the My Lotteries page shows.
 *
 * @property lotteries the lotteries the entrant joined, things to act on first
 * @property isLoading true until the first data arrives, so the page doesn't flash "no lotteries"
 */
data class MyLotteriesUiState(
    val lotteries: List<MyLotteryItem> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * Holds the state for the entrant's My Lotteries page.
 *
 * **Purpose:** lists every lottery the entrant joined and where they stand in
 * each: waiting for the draw, won (book now), booked, rejected by the owner,
 * not selected or declined.
 *
 * **Design rationale:** MVVM, built only from what the repositories already
 * store. [LotteryRepository.listLotteries] finds the lotteries the entrant is
 * on the waiting list of (winners, losers and decliners stay on it), the
 * campsites give each card its names, and the entrant's reservations tell a
 * winner who has booked apart from one who hasn't. Joining, leaving and
 * booking stay on the campsite details and reserve pages.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @property lotteryRepository where the entrant's lotteries come from
 * @property campsiteRepository the campsite names for each card
 * @property reservationRepository the entrant's bookings, to spot winners who already booked
 * @property currentUserId the device ID of the entrant using the app
 */
class MyLotteriesViewModel(
    lotteryRepository: LotteryRepository,
    campsiteRepository: CampsiteRepository,
    reservationRepository: ReservationRepository,
    currentUserId: String,
) : ViewModel() {

    /** The current page state. The screen collects this and redraws every time it changes. */
    val uiState: StateFlow<MyLotteriesUiState> = combine(
        lotteryRepository.listLotteries(userId = currentUserId),
        campsiteRepository.observeAll(),
        reservationRepository.observeForEntrant(currentUserId),
    ) { lotteries, campsites, reservations ->
        val names = campsites.associate { it.id to it.name }
        MyLotteriesUiState(
            lotteries = lotteries
                .map { lottery ->
                    val ownCampsites = lottery.campsiteIds.filter { it in names }
                    MyLotteryItem(
                        lotteryId = lottery.id,
                        campsiteId = ownCampsites.firstOrNull().orEmpty(),
                        campsiteNames = ownCampsites.joinToString(", ") { names.getValue(it) }
                            .ifBlank { "Removed campsite" },
                        status = statusOf(lottery, currentUserId, reservations),
                        registration = lottery.registrationPeriod,
                        stay = lottery.reservationPeriod,
                    )
                }
                .sortedWith(compareBy({ it.status.ordinal }, { it.registration.finish })),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MyLotteriesUiState(),
    )

    companion object {
        /**
         * Works out where an entrant stands in a lottery they joined.
         *
         * @param lottery the lottery
         * @param userId the entrant
         * @param reservations the entrant's reservations
         * @return the entrant's status in that lottery
         */
        fun statusOf(lottery: Lottery, userId: String, reservations: List<Reservation>): MyLotteryStatus {
            val list = lottery.waitingList
            return when {
                userId in list.entrantsDeclined -> MyLotteryStatus.DECLINED
                userId in list.entrantWinners -> {
                    // Same order as the reserve page: an active booking first, then a rejected one,
                    // which blocks booking again. A cancelled booking can be remade, so it counts as won.
                    val own = reservations.filter { it.lotteryId == lottery.id }
                    when {
                        own.any { it.isActive } -> MyLotteryStatus.BOOKED
                        own.any { it.status == ReservationStatus.REJECTED } -> MyLotteryStatus.REJECTED
                        else -> MyLotteryStatus.WON
                    }
                }
                userId in list.entrantLosers -> MyLotteryStatus.NOT_SELECTED
                lottery.stage == LotteryStatus.OPEN -> MyLotteryStatus.WAITING
                else -> MyLotteryStatus.DRAWING
            }
        }

        /** Builds this ViewModel with the shared repositories from the AppContainer. */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                MyLotteriesViewModel(
                    app.container.lotteryRepository,
                    app.container.campsiteRepository,
                    app.container.reservationRepository,
                    app.container.currentUserId,
                )
            }
        }
    }
}
