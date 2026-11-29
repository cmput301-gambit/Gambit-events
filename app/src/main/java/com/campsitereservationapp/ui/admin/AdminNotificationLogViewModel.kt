package com.campsitereservationapp.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.campsitereservationapp.CampsiteApp
import com.campsitereservationapp.data.NotificationRepository
import com.campsitereservationapp.data.UserRepository
import com.campsitereservationapp.model.Notification
import com.campsitereservationapp.model.NotificationType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * One notification as the admin sees it: the notification plus the names of
 * the person who got it and the person who sent it.
 *
 * @property notification the notification itself
 * @property recipientName the recipient's name; null if they haven't set one or their profile is gone
 * @property senderName the owner's name; null for notifications the app sent
 * by itself, or if the owner hasn't set a name or their profile is gone
 */
data class AdminNotificationRow(
    val notification: Notification,
    val recipientName: String? = null,
    val senderName: String? = null,
)

/**
 * UI state for the admin notification log screen.
 *
 * @property notifications the notifications that match [typeFilter], newest first
 * @property totalCount how many notifications exist in total, before filtering
 * @property typeFilter the kind of notification being shown; null shows every kind
 * @property isLoading true until the first list of notifications arrives
 */
data class AdminNotificationLogUiState(
    val notifications: List<AdminNotificationRow> = emptyList(),
    val totalCount: Int = 0,
    val typeFilter: NotificationType? = null,
    val isLoading: Boolean = true,
)

/**
 * ViewModel for the admin notification log screen (US 03.08.01).
 *
 * **Purpose:** lets an admin read every notification the app has sent
 * (lottery wins and losses, owner messages and reservation rejections),
 * newest first, with who received and who sent each one.
 *
 * **Design rationale:** MVVM, following [AdminRatingListViewModel]. Combines
 * the live notifications and users streams so each row shows names instead
 * of raw IDs, and the log updates as soon as a new notification is sent.
 * Uses [Notification.sortTime] so owner messages (which have a time) and
 * lottery results (which only have a date) sort together. The log is
 * read-only: the story is about reviewing, and notifications are kept on
 * purpose as the admin's record. Filtering by type happens here, in memory,
 * because the admin already has the whole list.
 *
 * **Outstanding issues:** the admin screens don't yet check that the current
 * user is actually an admin. Lottery results only have a date, so ones from
 * the same day are in no particular order. Notifications a user received are
 * deleted along with their profile, so those drop out of the log.
 *
 * @property notificationRepository the shared repository providing every notification
 * @property userRepository the shared repository providing recipients' and senders' names
 */
class AdminNotificationLogViewModel(
    notificationRepository: NotificationRepository,
    userRepository: UserRepository,
) : ViewModel() {

    private val typeFilter = MutableStateFlow<NotificationType?>(null)

    /** Live screen state: every notification (or one kind) with names, newest first. */
    val uiState: StateFlow<AdminNotificationLogUiState> =
        combine(
            notificationRepository.observeAll(),
            userRepository.observeAll(),
            typeFilter,
        ) { notifications, users, filter ->
            val userNames = users.associate { it.id to it.name.ifBlank { null } }
            AdminNotificationLogUiState(
                notifications = notifications
                    .filter { filter == null || it.type == filter }
                    .sortedByDescending { it.sortTime }
                    .map {
                        AdminNotificationRow(
                            notification = it,
                            recipientName = userNames[it.recipientId],
                            senderName = userNames[it.senderId],
                        )
                    },
                totalCount = notifications.size,
                typeFilter = filter,
                isLoading = false,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AdminNotificationLogUiState(),
        )

    /**
     * Shows only one kind of notification, or every kind.
     *
     * @param type the kind to show; null shows every kind
     */
    fun onTypeFilterChange(type: NotificationType?) {
        typeFilter.value = type
    }

    companion object {
        /**
         * Factory providing [AdminNotificationLogViewModel] initialized with [CampsiteApp.container].
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CampsiteApp
                AdminNotificationLogViewModel(
                    app.container.notificationRepository,
                    app.container.userRepository,
                )
            }
        }
    }
}
