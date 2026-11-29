package com.campsitereservationapp.data

import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.DateRange
import java.time.LocalDate

/**
 * A filter that acts on a [CampsiteRepository] based on its given values.
 *
 * **Purpose:** an [Entrant] wants to find a specific campsite based on their
 * qualifications. Each field is entered optionally and returns a list of
 * [Campsite]s which fulfill the requirements.
 *
 * **Design rationale:** plain data class with no Firestore code, so it's
 * easy to unit test. CampsiteRepository handles saving and loading.
 *
 * **Outstanding issues:**
 * - Does not have a [com.campsitereservationapp.model.DateRange] as the class does not exist yet.
 *
 * @property searchText the text to query the [CampsiteRepository] name with.
 * @property location the string to query the [CampsiteRepository] locations against.
 * @property occupancy minimum number of people that the query results must accommodate for.
 * @property occupancyText A string representation of the occupancy, which becomes an empty string
 * when the occupancy is 0.
 * @constructor Creates a CampsiteFilter. Every field has a default, so tests can
 * set only the fields they care about.
 */
data class CampsiteFilter (
     var searchText: String = "",
     var location: String = "",
     var occupancy: Int = 0,
     var dateRange: DateRange? = null,
     var activeLotteryOnly: Boolean = false,
) {
    val occupancyText: String
        get() = if (occupancy == 0) "" else occupancy.toString()
    /**
    * Returns a static list of all campsites that fulfill the current filter.
    *
    * @param inputCampsites List of the campsites to apply the filter to
    * @param activeLotteryCampsiteIds campsites in an OPEN lottery; only used when
    * [activeLotteryOnly] is on, since the filter can't look lotteries up itself
    * @return a list of campsites that fulfill the filter
    */
    public fun apply(
        inputCampsites: List<Campsite>,
        activeLotteryCampsiteIds: Set<String> = emptySet(),
    ): List<Campsite>{
        val ret = mutableListOf<Campsite>()
        inputCampsites.forEach {
            if(nameMatch(it) && locationMatch(it) && occupancyMatch(it) && dateRangeMatch(it) &&
                (!activeLotteryOnly || it.id in activeLotteryCampsiteIds)){
                    ret.add(it)
            }
        }
        return ret
    }
    /**
     * Returns a bool for if the location of the given [Campsite] matches the requested location.
     * Always returns true of the location field is blank.
     *
     * @param campsite [Campsite] to apply the filter to
     * @return bool for if the campsite contains the given location.
     */
    private fun locationMatch(campsite: Campsite): Boolean {
        if(location.isBlank()) return true
        return campsite.location.contains(location, ignoreCase = true)
    }
    /**
     * Returns a bool for if the name of the given [Campsite] matches the requested name.
     * Always returns true of the name field is blank.
     *
     * @param campsite [Campsite] to apply the filter to
     * @return bool for if the campsite contains the given location.
     */
    private fun nameMatch(campsite: Campsite): Boolean{
        if(searchText.isBlank()) return true
        return campsite.name.contains(searchText, ignoreCase = true)
    }
    /**
     * Returns a bool for if the occupancy of the given campsite is greater than or equal to
     * the requested min occupancy.
     * Always returns true of the occupancy is 0 (the default value).
     *
     * @param campsite List of the campsites to apply the filter to
     * @return bool for if the campsite contains the given location.
     */
    private fun occupancyMatch(campsite: Campsite): Boolean {
        if (occupancy == 0) return true
        return campsite.capacity >= occupancy
    }

/**
     * Returns a bool for if the desired date range is fully within the available date range.
     * Always returns true desired date range is not provided (null).
     * Always returns false if the campsite's availability is null.
     *
     * @param campsite [Campsite] to check availability
     * @return bool for if the campsite's availability fully encases the entrant's wanted date range.
     */
    private fun dateRangeMatch(campsite: Campsite): Boolean {
        val wanted = dateRange ?: return true              // no date filter, so everything matches
        val available = campsite.availability ?: return false


        return !wanted.start.isBefore(available.start) &&
                !wanted.finish.isAfter(available.finish)
    }
}