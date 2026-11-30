package com.campsitereservationapp.model

import java.time.LocalDate
import kotlin.random.Random

/**
 * Errors that can occur when validating a [Lottery].
 *
 */
enum class LotteryError {
    NO_CAMPSITES,
    REGISTRATION_PERIOD_AFTER_RESERVATION_PERIOD,
    WINNER_AMOUNT_LESS_THAN_ONE,
    CAPACITY_NOT_A_NUMBER,
    REGISTRATION_PERIOD_IN_PAST,
    RESERVATION_PERIOD_IN_PAST,
    INVALID_WAITING_LIST,
    NO_OWNER_ID,
    /** A newly shared lottery must be saved as a DRAFT first so other owners can add campsites (US 02.04.08). */
    SHARED_MUST_START_AS_DRAFT,

}

/**
 * Different stages the lottery can be in.
 */
enum class LotteryStatus {
    DRAFT,
    OPEN,
    DRAWN,
    CLOSED
}

/**
 * Lottery data structure that can operate the associated waiting list.
 * Completes US 02.04.01 and resolved issue #24
 * Completes US 02.04.05 and resolves issue #28
 * Completes US 02.04.04 and partially resolves #27
 * Completes US 02.04.08 (shared lotteries with other campsite owners)
 *
 * **Purpose:** [LotteryRepository] is able to create and operate a [Lottery] which
 * holds information such as the campsites, the registration and reservation periods,
 * along with the winner amounts. [Lottery] is also able to draw the entrant winners.
 *
 * **Design rationale:** plain data class with no Firestore code, so it's
 * easy to unit test. [LotteryRepository] handles saving and loading.
 * Immutable like [Campsite]: every change returns a new copy, or null if
 * the change isn't allowed, so [LotteryRepository] can save changes safely
 * with modify.
 *
 * A lottery can be shared (US 02.04.08): the owner who made it is the host
 * and keeps control of the periods, winner count and stage, while other
 * owners ([coOwnerIds]) add their own campsites while it is still a DRAFT.
 * Co-owner IDs are stored on the lottery, not worked out from its
 * campsites, so "lotteries this owner runs" needs no campsite lookups.
 *
 * **Outstanding issues:** The model doesn't
 * know which campsite belongs to which owner, so callers pass a co-owner's
 * campsite IDs in when removing them.
 *
 * @property id unique ID, also used as the Firestore document ID
 * @property ownerId The userId of the campsite owner who created the lottery.
 * @property campsiteIds IDs of the campsites this lottery is for.
 * @property registrationPeriod Time period where entrants can join the waitlist
 * @property reservationPeriod Time period where entrants are allowed to make reservations
 * @property stage The current stage of the lottery
 * @property winnerAmount The amount of winners to be drawn from the waitlist
 * @property waitingList Contains the list of waiting entrants
 * @property sentNotifications true once win/lose notifications have been saved
 * @property shared true if other owners may add their campsites while it is a DRAFT (US 02.04.08)
 * @property coOwnerIds owners, other than the host [ownerId], who added campsites (US 02.04.08)
 * @constructor Creates a lottery. registrationPeriod and reservationPeriod do not have default
 * arguments.
 */

data class Lottery(
    override val id: String = "",
    val ownerId: String = "",
    val campsiteIds: MutableList<String> = mutableListOf(),
    val registrationPeriod: DateRange = DateRange(LocalDate.now().plusDays(1), LocalDate.now().plusDays(5)),
    val reservationPeriod: DateRange = DateRange(LocalDate.now().plusDays(6), LocalDate.now().plusDays(10)),
    val stage: LotteryStatus = LotteryStatus.DRAFT,
    val winnerAmount: Int = 1,
    val waitingList: WaitingList = WaitingList(),
    val sentNotifications: Boolean = false,
    val shared: Boolean = false,
    val coOwnerIds: List<String> = emptyList(),
) : Identifiable {

    /**
     * Checks whether an owner runs this lottery, as its host or as a
     * co-owner of a shared lottery (US 02.04.08).
     *
     * @param userId the owner's userId
     * @return true if [userId] is the host or a co-owner
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    fun isRunBy(userId: String): Boolean = userId == ownerId || userId in coOwnerIds

    /**
     * True while other owners can still add campsites: shared and a DRAFT.
     */
    val isOpenToCoOwners: Boolean
        get() = shared && stage == LotteryStatus.DRAFT

    fun validate() : List<LotteryError> {
        val errors = mutableListOf<LotteryError>()
        if (winnerAmount < 1) {
            errors.add(LotteryError.WINNER_AMOUNT_LESS_THAN_ONE)
        }
        if (campsiteIds.isEmpty()) {
            errors.add(LotteryError.NO_CAMPSITES)
        }
        if (registrationPeriod.finish.isAfter(reservationPeriod.start)) {
            errors.add(LotteryError.REGISTRATION_PERIOD_AFTER_RESERVATION_PERIOD)
        }
        if (registrationPeriod.finish.isBefore(LocalDate.now())) {
            errors.add(LotteryError.REGISTRATION_PERIOD_IN_PAST)
        }
        if (reservationPeriod.finish.isBefore(LocalDate.now())) {
            errors.add(LotteryError.RESERVATION_PERIOD_IN_PAST)
        }
        if (!waitingList.isValid()) {
            errors.add(LotteryError.INVALID_WAITING_LIST)
        }
        if (ownerId.isBlank()) {
            errors.add(LotteryError.NO_OWNER_ID)
        }
        return errors
    }

    /**
     * Checks whether this lottery has everything it needs to be saved.
     *
     * @return true if the lottery has no validation errors, false otherwise
     */
    fun isValid(): Boolean {
        return validate().isEmpty()
    }

    /**
     * Returns a copy of this lottery with an entrant added to the waiting list.
     *
     * @param entrantId the entrant's userId
     * @return the updated lottery, or null if the lottery isn't OPEN, the
     * entrant already joined, or the waiting list is full
     */
    fun withEntrant(entrantId: String): Lottery? {
        if (stage != LotteryStatus.OPEN) return null
        return waitingList.withEntrant(entrantId)?.let { copy(waitingList = it) }
    }

    /**
     * Returns a copy of this lottery with an entrant removed from the
     * waiting list (US 01.02.02).
     *
     * @param entrantId the entrant's userId
     * @return the updated lottery, or null if the lottery isn't OPEN or the
     * entrant isn't on the waiting list
     */
    fun withoutEntrant(entrantId: String): Lottery? {
        if (stage != LotteryStatus.OPEN) return null
        return waitingList.withoutEntrant(entrantId)?.let { copy(waitingList = it) }
    }

    /**
     * Returns a copy of this lottery that entrants can join.
     *
     * @return the updated lottery, or null if it isn't a DRAFT
     */
    fun opened(): Lottery? =
        if (stage == LotteryStatus.DRAFT) copy(stage = LotteryStatus.OPEN) else null

    /**
     * Returns a copy of this lottery marked ready to draw, once its
     * registration period is over (US 02.05.01). Registration includes its
     * last day, so a lottery is ready from the day after it closes.
     *
     * @param today the current date
     * @return the lottery in the DRAWN stage, or null if it isn't OPEN or
     * registration hasn't ended yet
     */
    fun readyToDraw(today: LocalDate): Lottery? =
        if (stage == LotteryStatus.OPEN && today.isAfter(registrationPeriod.finish)) {
            copy(stage = LotteryStatus.DRAWN)
        } else {
            null
        }

    /**
     * Returns a copy of this lottery marked ready to draw right away, for an
     * owner who doesn't want to wait for registration to end. Like
     * [readyToDraw], but ignores the dates.
     *
     * @return the lottery in the DRAWN stage, or null if it isn't OPEN
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; Draw Now button for owners and lottery screen restyle.
     */
    fun readyToDrawNow(): Lottery? =
        if (stage == LotteryStatus.OPEN) copy(stage = LotteryStatus.DRAWN) else null

    /**
     * Returns a copy of this lottery with winners picked at random and
     * everyone else marked as a loser. The stage moves from DRAWN to CLOSED.
     * Results from any earlier draw (including declines) are replaced, and
     * [sentNotifications] goes back to false, since nobody has been told the
     * new results yet.
     *
     * @param random the source of randomness; tests pass a seeded one so
     * results are repeatable
     * @return the drawn lottery, or null if the stage isn't DRAWN
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; fix for lotteries reopened after a draw never being drawn again.
     */
    fun drawn(random: Random = Random.Default): Lottery? {
        if (stage != LotteryStatus.DRAWN) return null
        val entrants = waitingList.entrantList.distinct()
        val winners = entrants.shuffled(random).take(winnerAmount.coerceAtLeast(0))
        val losers = entrants.filterNot { it in winners }
        return copy(
            stage = LotteryStatus.CLOSED,
            sentNotifications = false,
            waitingList = waitingList.copy(
                entrantWinners = winners,
                entrantLosers = losers,
                entrantsDeclined = emptyList(),
            ),
        )
    }

    /**
     * Returns a copy of this lottery where a winner has declined their spot.
     *
     * @param entrantId the winner's userId
     * @return the updated lottery, or null if they aren't a winner or already declined
     */
    fun withDecline(entrantId: String): Lottery? =
        waitingList.withDecline(entrantId)?.let { copy(waitingList = it) }

    /**
     * Returns a copy of this lottery marked as having sent its win/lose
     * notifications, so they are never sent twice.
     *
     * @return the updated lottery, or null if it isn't CLOSED or was already marked
     */
    fun markNotified(): Lottery? =
        if (stage == LotteryStatus.CLOSED && !sentNotifications) copy(sentNotifications = true) else null

    /**
     * Returns a copy of this lottery with a deleted user removed from its
     * waiting list and results. Unlike [withoutEntrant], this works at any
     * stage, because a deleted profile must not stay in any lottery
     * (US 01.08.01, 03.02.01).
     *
     * @param userId the user to remove
     * @return the updated lottery, or null if they weren't in it
     */
    fun withoutUser(userId: String): Lottery? =
        waitingList.withoutUser(userId)?.let { copy(waitingList = it) }

    /**
     * Returns a copy of this shared lottery with another owner's campsites
     * added, making that owner a co-owner (US 02.04.08).
     *
     * @param coOwnerId the owner adding campsites; must not be the host
     * @param campsiteIds the campsites to add, all owned by [coOwnerId]
     * @return the updated lottery, or null if it isn't shared, isn't a DRAFT,
     * [coOwnerId] is the host, no campsites were given, or one is already in it
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    fun withSharedCampsites(coOwnerId: String, campsiteIds: List<String>): Lottery? {
        if (!isOpenToCoOwners || coOwnerId.isBlank() || coOwnerId == ownerId) return null
        if (campsiteIds.isEmpty() || campsiteIds.any { it in this.campsiteIds }) return null
        return copy(
            campsiteIds = (this.campsiteIds + campsiteIds.distinct()).toMutableList(),
            coOwnerIds = (coOwnerIds + coOwnerId).distinct(),
        )
    }

    /**
     * Returns a copy of this lottery without a co-owner and their campsites,
     * used when they withdraw or the host removes them (US 02.04.08). Only
     * allowed while the lottery is a DRAFT, so entrants never see campsites
     * disappear from a lottery they joined.
     *
     * @param coOwnerId the co-owner to remove
     * @param theirCampsiteIds the co-owner's campsites; any not in the lottery are ignored
     * @return the updated lottery, or null if it isn't a DRAFT or
     * [coOwnerId] isn't a co-owner
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    fun withoutCoOwner(coOwnerId: String, theirCampsiteIds: Collection<String>): Lottery? {
        if (stage != LotteryStatus.DRAFT || coOwnerId !in coOwnerIds) return null
        return withoutOwner(coOwnerId, theirCampsiteIds)
    }

    /**
     * Returns a copy of this lottery without a deleted owner and their
     * campsites, at any stage (US 03.07.01, 01.08.01). If the host is
     * removed, the first co-owner becomes the host, so the other owners'
     * campsites stay listed.
     *
     * @param userId the owner being removed
     * @param theirCampsiteIds that owner's campsites; any not in the lottery are ignored
     * @return the updated lottery, or null if [userId] doesn't run it or it
     * has no other owner to take over (the caller should delete it then)
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    fun withoutOwner(userId: String, theirCampsiteIds: Collection<String>): Lottery? {
        if (!isRunBy(userId)) return null
        val remaining = campsiteIds.filterNot { it in theirCampsiteIds }.toMutableList()
        if (userId in coOwnerIds) {
            return copy(campsiteIds = remaining, coOwnerIds = coOwnerIds - userId)
        }
        val newHost = coOwnerIds.firstOrNull() ?: return null
        return copy(ownerId = newHost, campsiteIds = remaining, coOwnerIds = coOwnerIds - newHost)
    }
}
