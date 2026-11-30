package com.campsitereservationapp.ui.components

import androidx.compose.ui.graphics.Color
import com.campsitereservationapp.model.NotificationType
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampYellow

/*
 * The name and colour of each kind of notification, for the little tags on
 * notification cards.
 *
 * Purpose: the entrant's Inbox and the admin Notification Log tag
 * notifications the same way, so a green "Lottery won" means the same thing
 * on both.
 *
 * Design rationale: two plain functions with a `when` over every
 * [NotificationType], so adding a new type is a compile error until it gets a
 * label and a colour here. Colours come from ui/theme.
 *
 * Outstanding issues: none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 */

/**
 * The short name shown on a notification's tag.
 *
 * @param type the kind of notification
 * @return a label such as "Lottery won"
 */
fun notificationTypeLabel(type: NotificationType): String = when (type) {
    NotificationType.LOTTERY_WON -> "Lottery won"
    NotificationType.LOTTERY_LOST -> "Not selected"
    NotificationType.OWNER_MESSAGE -> "Owner message"
    NotificationType.RESERVATION_REJECTED -> "Rejected"
    NotificationType.SHARED_LOTTERY_OPENED -> "Lottery opened"
    // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; reservation/cancellation confirmation notification tick box (US 01.05.02, 01.07.02).
    NotificationType.RESERVATION_CONFIRMED -> "Reserved"
    NotificationType.RESERVATION_CANCELLED -> "Cancelled"
}

/**
 * The fill colour of a notification's tag.
 *
 * @param type the kind of notification
 * @return green for wins, yellow for lottery news, blue for owner messages, red for rejections
 */
fun notificationTypeColor(type: NotificationType): Color = when (type) {
    NotificationType.LOTTERY_WON -> CampPrimary
    NotificationType.LOTTERY_LOST -> CampYellow
    NotificationType.OWNER_MESSAGE -> CampSecondary
    NotificationType.RESERVATION_REJECTED -> CampRed
    NotificationType.SHARED_LOTTERY_OPENED -> CampYellow
    // Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; reservation/cancellation confirmation notification tick box (US 01.05.02, 01.07.02).
    NotificationType.RESERVATION_CONFIRMED -> CampPrimary
    NotificationType.RESERVATION_CANCELLED -> CampTertiary
}
