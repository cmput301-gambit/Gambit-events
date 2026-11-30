package com.campsitereservationapp.data

import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.model.Lottery
import com.campsitereservationapp.model.LotteryStatus
import com.campsitereservationapp.model.WaitingList
import com.campsitereservationapp.service.NotificationHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Stores and provides [Lottery] objects.
 *
 * **Purpose:** lets owners create and run lotteries, lets entrants join and
 * leave waiting lists (US 01.02.02), and draws winners once a lottery is
 * ready. Also runs shared lotteries, where several owners list their
 * campsites in one lottery (US 02.04.08).
 *
 * **Design rationale:** extends [Repository], which holds the shared rules;
 * this class adds lottery-specific queries such as [listLotteries] and
 * [deleteByCampsite]. Every change to a lottery goes through modify, so the
 * read, change and save happen as one step and two devices can't overwrite
 * each other (for example, two entrants joining at the same moment). Its
 * companion object converts lotteries to and from Firestore documents.
 *
 * **Outstanding issues:** [listLotteries] filters on the device, so every
 * device downloads every lottery. Fine for a class project, but with many
 * lotteries the common filters should move into Firestore queries.
 *
 * @param dataSource where lotteries are kept, such as [firestoreDataSource]
 * or a [MockDataSource] in tests
 * @property campsiteRepository used to look up the campsites in a lottery
 * @property notificationHandler sends win/lose notifications after a draw;
 * null in tests that don't draw
 */
class LotteryRepository(
    dataSource: DataSource<Lottery>,
    val campsiteRepository: CampsiteRepository,
    val notificationHandler: NotificationHandler? = null,
) : Repository<Lottery>(dataSource) {

    /**
     * Lists the lotteries that match every condition given. Conditions left
     * as null are not checked.
     *
     * Example: `listLotteries(lotteryStage = LotteryStatus.OPEN, ownerId = "owner-bobby")`
     * returns every open lottery run by owner-bobby.
     *
     * The three `entrantIn...` conditions are about one entrant, so they
     * are only checked when [userId] is given.
     *
     * @param lotteryStage only lotteries in this stage
     * @param campsiteId only lotteries that include this campsite
     * @param ownerId only lotteries run by this owner, as host or co-owner (US 02.04.08)
     * @param userId only lotteries this entrant joined
     * @param entrantInLosers whether [userId] must (true) or must not (false) be a loser
     * @param entrantInWinners whether [userId] must (true) or must not (false) be a winner
     * @param entrantInDeclined whether [userId] must (true) or must not (false) have declined
     * @param hasSentNotifications only lotteries whose notifications have (true) or haven't (false) been sent
     * @return a stream that emits the matching lotteries every time lotteries change
     */
    fun listLotteries(
        lotteryStage: LotteryStatus? = null,
        campsiteId: String? = null,
        ownerId: String? = null,
        userId: String? = null,
        entrantInLosers: Boolean? = null,
        entrantInWinners: Boolean? = null,
        entrantInDeclined: Boolean? = null,
        hasSentNotifications: Boolean? = null,
        lotteryId: String? = null,
    ): Flow<List<Lottery>> =
        observeAll().map { lotteries ->
            lotteries.filter { lottery ->
                val waitingList = lottery.waitingList
                (lotteryStage == null || lottery.stage == lotteryStage) &&
                        (campsiteId == null || campsiteId in lottery.campsiteIds) &&
                        (ownerId == null || lottery.isRunBy(ownerId)) &&
                        (hasSentNotifications == null || lottery.sentNotifications == hasSentNotifications) &&
                        (userId == null || (
                                userId in waitingList.entrantList &&
                                        (entrantInWinners == null || (userId in waitingList.entrantWinners) == entrantInWinners) &&
                                        (entrantInLosers == null || (userId in waitingList.entrantLosers) == entrantInLosers) &&
                                        (entrantInDeclined == null || (userId in waitingList.entrantsDeclined) == entrantInDeclined)
                                )) &&
                        (lotteryId == null || lottery.id == lotteryId)
            }
        }

    fun getLotteryFromCampsiteId(
        campsiteId: String? = null,
    ): Flow<List<Lottery>> =
        observeAll().map { lotteries ->
            lotteries.filter { lottery ->
                        (campsiteId == null || campsiteId in lottery.campsiteIds)
            }
        }


    /**
     * Draws every lottery that is ready (stage DRAWN), then sends each
     * entrant their win or lose notification.
     *
     * Safe to call from several devices at once: each draw happens inside
     * modify, so only one device draws a given lottery and only that device
     * sends its notifications. The stage is what guards this (the draw moves
     * it from DRAWN to CLOSED), not [Lottery.sentNotifications]: a lottery
     * drawn before and then set back to OPEN in Edit Lottery still has that
     * flag set, and must still be drawn and notified again.
     *
     * @return true when the draws ran; false, without drawing anything, if
     * this repository has no [notificationHandler]
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; fix for lotteries reopened after a draw never being drawn again.
     */
    suspend fun drawLotteries(): Boolean {
        val handler = notificationHandler ?: return false
        // One snapshot of the lotteries ready to draw, not a live stream.
        // Ask the server, not the phone's cache, so recent changes are seen. CRUCIAL
        val ready = getAll().filter { it.stage == LotteryStatus.DRAWN }
        for (lottery in ready) drawAndNotify(lottery.id, handler)
        return true
    }

    /**
     * Draws one lottery in the DRAWN stage and sends its win/lose
     * notifications. Does nothing if it isn't DRAWN (for example, another
     * device already drew it).
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for Draw Now needing an app restart to finish.
     */
    private suspend fun drawAndNotify(lotteryId: String, handler: NotificationHandler) {
        val drawn = modify(lotteryId) { it.drawn() } ?: return
        val campsites = drawn.campsiteIds.mapNotNull { campsiteRepository.get(it) }
        handler.sendResultNotifications(drawn, campsites)
        modify(drawn.id) { it.markNotified() }
    }

    /**
     * Automatically draws every open lottery whose registration period has
     * ended, then notifies each entrant whether they won (US 02.05.01).
     *
     * Called when the app starts on any device, so the owner doesn't have to
     * do anything. Safe to run on many devices at once: moving each lottery
     * to DRAWN and drawing it both happen inside modify, so each lottery is
     * drawn exactly once and its notifications are sent once.
     *
     * Outstanding issues: a lottery is only drawn once someone opens the
     * app after registration ends. If the app closes between the draw and
     * the notifications, those notifications are not retried.
     *
     * @param today the current date; tests pass a fixed date
     * @return true when the draws ran; false, without changing anything, if
     * this repository has no [notificationHandler]
     */
    suspend fun drawDueLotteries(today: LocalDate = LocalDate.now()): Boolean {
        if (notificationHandler == null) return false
        // Only start a transaction for lotteries that are actually due.
        // Ask the server, not the phone's cache, so recent changes are seen. CRUCIAL
        val due = getAll().filter { it.readyToDraw(today) != null }
        for (lottery in due) {
            // Null means another device already moved it, which is fine.
            modify(lottery.id) { it.readyToDraw(today) }
        }
        return drawLotteries()
    }

    /**
     * Draws an open lottery straight away, without waiting for its
     * registration period to end, then notifies each entrant whether they
     * won. Only the lottery's host can do this, since only the host
     * controls its stage (US 02.04.08).
     *
     * Moving it to DRAWN and the draw itself ([drawAndNotify]) both happen
     * inside modify, so a lottery is still drawn and notified only once, even
     * if the automatic draw runs at the same time.
     *
     * @param lotteryId the lottery to draw
     * @param hostId the owner asking; must be the lottery's host
     * @return true if the lottery was drawn; false if it doesn't exist, isn't
     * OPEN, isn't theirs, or this repository has no [notificationHandler]
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; Draw Now button for owners and lottery screen restyle.
     */
    suspend fun drawNow(lotteryId: String, hostId: String): Boolean {
        val handler = notificationHandler ?: return false
        modify(lotteryId) { lottery ->
            if (lottery.ownerId == hostId) lottery.readyToDrawNow() else null
        } ?: return false
        // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for Draw Now needing an app restart to finish.
        // Draw this lottery directly, not through a scan of every lottery,
        // so it is finished straight away instead of on the next app start.
        drawAndNotify(lotteryId, handler)
        return true
    }

    /**
     * Adds an entrant to a lottery's waiting list and saves it, as one step.
     *
     * @param lotteryId the lottery to join
     * @param entrantId the entrant's userId
     * @return the saved lottery, or null if joining isn't allowed (not OPEN,
     * already joined, full, or the lottery no longer exists)
     */
    suspend fun joinWaitingList(lotteryId: String, entrantId: String): Lottery? =
        modify(lotteryId) { it.withEntrant(entrantId) }

    /**
     * Removes an entrant from a lottery's waiting list and saves it, as one
     * step, freeing their spot for someone else (US 01.02.02).
     *
     * @param lotteryId the lottery to leave
     * @param entrantId the entrant's userId
     * @return the saved lottery, or null if leaving isn't allowed (not OPEN,
     * not on the list, or the lottery no longer exists)
     */
    suspend fun leaveWaitingList(lotteryId: String, entrantId: String): Lottery? =
        modify(lotteryId) { it.withoutEntrant(entrantId) }

    /**
     * Removes all lotteries associated with a campsite, or updates multi-campsite lotteries
     * by removing the deleted campsite ID from their list, deleting the lottery if no campsites remain.
     *
     * In a shared lottery, if this was a co-owner's last campsite in it, they
     * stop being a co-owner too (US 02.04.08).
     *
     * @param campsiteId ID of the campsite being deleted
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    suspend fun deleteByCampsite(campsiteId: String) {
        // Read the owner now: the cascade deletes the campsite itself last.
        val ownerId = campsiteRepository.get(campsiteId)?.ownerId
        for (lottery in getAll()) {
            if (campsiteId !in lottery.campsiteIds) continue
            val remaining = lottery.campsiteIds.filter { it != campsiteId }.toMutableList()
            if (remaining.isEmpty()) {
                delete(lottery.id)
                continue
            }
            val leavesCoOwner = ownerId != null && ownerId in lottery.coOwnerIds &&
                remaining.none { campsiteRepository.get(it)?.ownerId == ownerId }
            update(
                lottery.copy(
                    campsiteIds = remaining,
                    coOwnerIds = if (leavesCoOwner) lottery.coOwnerIds - ownerId else lottery.coOwnerIds,
                )
            )
        }
    }

    /**
     * Removes a deleted user from every lottery's waiting list and results,
     * whatever stage the lottery is at (US 01.08.01, 03.02.01).
     *
     * @param userId the ID of the deleted user
     */
    suspend fun removeUserFromAll(userId: String) {
        for (lottery in getAll()) {
            // Only start a transaction for lotteries the user is actually in.
            if (lottery.withoutUser(userId) != null) {
                modify(lottery.id) { it.withoutUser(userId) }
            }
        }
    }

    /**
     * Removes an owner from every lottery they run, used when the owner is
     * removed (US 03.07.01) or deletes their profile. A lottery only they run
     * is deleted. A shared lottery keeps going without them: their campsites
     * are dropped and, if they were the host, the first co-owner takes over
     * (US 02.04.08).
     *
     * @param ownerId the ID of the owner being removed
     */
    suspend fun deleteByOwner(ownerId: String) {
        val theirCampsiteIds = campsiteRepository.getByOwner(ownerId).map { it.id }.toSet()
        for (lottery in getAll()) {
            if (!lottery.isRunBy(ownerId)) continue
            val kept = modify(lottery.id) { it.withoutOwner(ownerId, theirCampsiteIds) }
            if (kept == null || kept.campsiteIds.isEmpty()) delete(lottery.id)
        }
    }

    /**
     * Adds an owner's campsites to another owner's shared lottery, making
     * them a co-owner, and sets each campsite's availability to the
     * lottery's reservation period, as creating a lottery does (US 02.04.08).
     *
     * @param lotteryId the shared lottery
     * @param coOwnerId the owner adding campsites
     * @param campsiteIds the campsites to add
     * @return the saved lottery, or null if nothing was added: a campsite is
     * missing, isn't [coOwnerId]'s, or is already in a lottery, or the
     * lottery is gone, not shared, or no longer a DRAFT
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    suspend fun addCampsitesToShared(
        lotteryId: String,
        coOwnerId: String,
        campsiteIds: List<String>,
    ): Lottery? {
        val ids = campsiteIds.distinct()
        if (ids.isEmpty()) return null
        val campsites = ids.map { campsiteRepository.get(it) ?: return null }
        if (campsites.any { it.ownerId != coOwnerId }) return null
        // A campsite can only be in one lottery at a time.
        val taken = getAll().flatMap { it.campsiteIds }.toSet()
        if (ids.any { it in taken }) return null
        val saved = modify(lotteryId) { it.withSharedCampsites(coOwnerId, ids) } ?: return null
        campsites.forEach { campsiteRepository.update(it.copy(availability = saved.reservationPeriod)) }
        return saved
    }

    /**
     * Takes a co-owner and all their campsites out of a shared lottery while
     * it is still a DRAFT, and clears those campsites' availability
     * (US 02.04.08).
     *
     * @param lotteryId the shared lottery
     * @param coOwnerId the co-owner withdrawing
     * @return the saved lottery, or null if they aren't a co-owner, the
     * lottery is gone, or it is no longer a DRAFT
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    suspend fun withdrawFromShared(lotteryId: String, coOwnerId: String): Lottery? =
        removeOwnerCampsites(lotteryId, coOwnerId) { it }

    /**
     * Lets the host take a co-owner and their campsites out of a shared
     * lottery while it is still a DRAFT (US 02.04.08).
     *
     * @param lotteryId the shared lottery
     * @param hostId the owner asking; must be the lottery's host
     * @param coOwnerId the co-owner to remove
     * @return the saved lottery, or null if [hostId] isn't the host,
     * [coOwnerId] isn't a co-owner, or the lottery isn't a DRAFT
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    suspend fun removeCoOwner(lotteryId: String, hostId: String, coOwnerId: String): Lottery? =
        removeOwnerCampsites(lotteryId, coOwnerId) { if (it.ownerId == hostId) it else null }

    // Removes a co-owner from a DRAFT lottery, if check allows it, then
    // clears the availability of the campsites that were taken out.
    private suspend fun removeOwnerCampsites(
        lotteryId: String,
        coOwnerId: String,
        check: (Lottery) -> Lottery?,
    ): Lottery? {
        val theirs = campsiteRepository.getByOwner(coOwnerId).map { it.id }.toSet()
        var removed = emptyList<String>()
        val saved = modify(lotteryId) { current ->
            // Overwritten, not added to, so a transaction retry is harmless.
            removed = current.campsiteIds.filter { it in theirs }
            check(current)?.withoutCoOwner(coOwnerId, theirs)
        } ?: return null
        removed.forEach { id ->
            campsiteRepository.get(id)?.let { campsiteRepository.update(it.copy(availability = null)) }
        }
        return saved
    }

    /**
     * Saves the host's lottery form (US 02.04.01, 02.04.06). For a lottery
     * that already exists, the host's own campsite picks replace the host's
     * campsites, while the co-owners' campsites, the co-owner list and the
     * waiting list's entrants are kept from the latest saved copy, so a
     * co-owner joining while the host edits isn't lost (US 02.04.08). When this
     * save opens a shared DRAFT, every co-owner is notified, after the save so
     * a transaction retry can't send twice.
     *
     * @param lottery the lottery as the host's form built it
     * @return the saved lottery
     * @throws IllegalStateException if the lottery was deleted or another
     * owner is now its host
     *
     * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 29, 2026; shared lotteries across campsite owners (US 02.04.08).
     */
    suspend fun saveAsHost(lottery: Lottery): Lottery {
        if (get(lottery.id) == null) return add(lottery)
        val hostOwned = campsiteRepository.getByOwner(lottery.ownerId).map { it.id }.toSet()
        val hostPicks = lottery.campsiteIds.filter { it in hostOwned }
        var wasDraft = false
        val saved = modify(lottery.id) { current ->
            if (current.ownerId != lottery.ownerId) return@modify null
            // Overwritten, not added to, so a transaction retry is harmless.
            wasDraft = current.stage == LotteryStatus.DRAFT
            lottery.copy(
                campsiteIds = (hostPicks + current.campsiteIds.filterNot { it in hostOwned })
                    .distinct().toMutableList(),
                coOwnerIds = current.coOwnerIds,
                // Can't stop sharing while other owners still have campsites in it.
                shared = lottery.shared || current.coOwnerIds.isNotEmpty(),
                waitingList = current.waitingList.copy(entrantCap = lottery.waitingList.entrantCap),
            )
        } ?: throw IllegalStateException("Lottery ${lottery.id} is gone or has a new host")
        if (wasDraft && saved.stage == LotteryStatus.OPEN && saved.coOwnerIds.isNotEmpty()) {
            val campsites = saved.campsiteIds.mapNotNull { campsiteRepository.get(it) }
            notificationHandler?.sendSharedLotteryOpened(saved, campsites)
        }
        return saved
    }

    companion object {
        /**
         * Creates the Firestore data source for lotteries, used by [AppContainer].
         *
         * @return a data source backed by the "lotteries" collection
         */
        fun firestoreDataSource(): FirestoreDataSource<Lottery> =
            FirestoreDataSource("lotteries", ::toMap, ::fromMap)

        /**
         * Converts a lottery into the fields saved in Firestore.
         *
         * The ID is not included because it is the document ID. Dates are
         * saved as "yyyy-MM-dd" text, the stage by name (such as "OPEN"), and
         * the waiting list as a nested map.
         *
         * @param lottery the lottery to convert
         * @return the fields to save
         */
        fun toMap(lottery: Lottery): Map<String, Any?> = mapOf(
            "ownerId" to lottery.ownerId,
            "campsiteIds" to lottery.campsiteIds,
            "registrationStart" to lottery.registrationPeriod.start.toString(),
            "registrationFinish" to lottery.registrationPeriod.finish.toString(),
            "reservationStart" to lottery.reservationPeriod.start.toString(),
            "reservationFinish" to lottery.reservationPeriod.finish.toString(),
            "stage" to lottery.stage.name,
            "winnerAmount" to lottery.winnerAmount,
            "sentNotifications" to lottery.sentNotifications,
            "shared" to lottery.shared,
            "coOwnerIds" to lottery.coOwnerIds,
            "waitingList" to mapOf(
                "entrantList" to lottery.waitingList.entrantList,
                "entrantLosers" to lottery.waitingList.entrantLosers,
                "entrantWinners" to lottery.waitingList.entrantWinners,
                "entrantsDeclined" to lottery.waitingList.entrantsDeclined,
                "entrantCap" to lottery.waitingList.entrantCap,
                "isFull" to lottery.waitingList.isFull,
            ),
        )

        /**
         * Rebuilds a lottery from a Firestore document.
         *
         * Missing optional fields fall back to the same defaults as
         * [Lottery]'s constructor. A missing or unknown stage, or missing
         * dates, throw, so the document is skipped rather than drawn by mistake.
         *
         * @param id the document ID, used as the lottery ID
         * @param data the saved fields
         * @return the rebuilt lottery
         * @throws IllegalArgumentException if the stage or a date is missing or invalid
         */
        fun fromMap(id: String, data: Map<String, Any?>): Lottery {
            val waitingList = data["waitingList"] as? Map<*, *> ?: emptyMap<String, Any?>()
            return Lottery(
                id = id,
                ownerId = data["ownerId"] as? String ?: "",
                campsiteIds = readStringList(data["campsiteIds"]) as MutableList<String>,
                registrationPeriod = readDateRange(data["registrationStart"], data["registrationFinish"]),
                reservationPeriod = readDateRange(data["reservationStart"], data["reservationFinish"]),
                stage = LotteryStatus.valueOf(data["stage"] as? String ?: ""),
                winnerAmount = (data["winnerAmount"] as? Number)?.toInt() ?: 1,
                sentNotifications = data["sentNotifications"] as? Boolean ?: false,
                shared = data["shared"] as? Boolean ?: false,
                coOwnerIds = readStringList(data["coOwnerIds"]),
                waitingList = WaitingList(
                    entrantList = readStringList(waitingList["entrantList"]),
                    entrantLosers = readStringList(waitingList["entrantLosers"]),
                    entrantWinners = readStringList(waitingList["entrantWinners"]),
                    entrantsDeclined = readStringList(waitingList["entrantsDeclined"]),
                    entrantCap = (waitingList["entrantCap"] as? Number)?.toInt() ?: -1,
                    isFull = waitingList["isFull"] as? Boolean ?: false,
                ),
            )
        }

        // Reads a list of IDs, ignoring anything that isn't text.
        private fun readStringList(value: Any?): List<String> =
            (value as? List<*>)?.filterIsInstance<String>().orEmpty()

        // Both dates are required, so a missing one throws and the document is skipped.
        private fun readDateRange(start: Any?, finish: Any?): DateRange {
            val startText = requireNotNull(start as? String) { "Lottery is missing a start date" }
            val finishText = requireNotNull(finish as? String) { "Lottery is missing a finish date" }
            return DateRange(LocalDate.parse(startText), LocalDate.parse(finishText))
        }
    }
}
