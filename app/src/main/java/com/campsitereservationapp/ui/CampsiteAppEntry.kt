package com.campsitereservationapp.ui

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.campsitereservationapp.model.CampsiteQr
import com.campsitereservationapp.ui.admin.AdminCampsiteListScreen
import com.campsitereservationapp.ui.admin.AdminHomeScreen
import com.campsitereservationapp.ui.admin.AdminImageListScreen
import com.campsitereservationapp.ui.admin.AdminMessageLogScreen
import com.campsitereservationapp.ui.admin.AdminNotificationLogScreen
import com.campsitereservationapp.ui.admin.AdminProfileListScreen
import com.campsitereservationapp.ui.admin.AdminRatingListScreen
import com.campsitereservationapp.ui.campsite.BookedDatesScreen
import com.campsitereservationapp.ui.campsite.EditCampsiteScreen
import com.campsitereservationapp.ui.campsite.EditLotteryScreen
import com.campsitereservationapp.ui.campsite.LotteryFormViewModel
import com.campsitereservationapp.ui.campsite.OwnerEditLotteryCampsiteSelectionScreen
import com.campsitereservationapp.ui.campsite.OwnerLotteryCampsiteSelectionScreen
import com.campsitereservationapp.ui.campsite.OwnerLotteryDetailsScreen
import com.campsitereservationapp.ui.owner.OwnerCampsiteDetailsScreen
import com.campsitereservationapp.ui.owner.OwnerCampsiteListScreen
import com.campsitereservationapp.ui.owner.OwnerHomeScreen
import com.campsitereservationapp.ui.owner.OwnerWaitlistScreen
import com.campsitereservationapp.ui.owner.NotifyWaitlistScreen
import com.campsitereservationapp.ui.owner.SentNotificationsScreen
import com.campsitereservationapp.ui.owner.SharedLotteriesScreen
import com.campsitereservationapp.ui.campsite.RegisterCampsiteScreen
import com.campsitereservationapp.ui.campsite.CampsiteDetailsScreen
import com.campsitereservationapp.ui.discovery.CampsiteListScreen
import com.campsitereservationapp.ui.home.EntrantHomeScreen
import com.campsitereservationapp.ui.lotteries.MyLotteriesScreen
import com.campsitereservationapp.ui.profile.EntrantSettingsScreen
import com.campsitereservationapp.ui.notifications.InboxScreen
import com.campsitereservationapp.ui.reservations.ReservationListScreen
import com.campsitereservationapp.ui.reservations.ReserveScreen
import com.campsitereservationapp.ui.home.PolicyAndGuidelinesScreen
import com.campsitereservationapp.ui.messages.ConversationScreen
import com.campsitereservationapp.ui.messages.OwnerGuestsScreen
import com.campsitereservationapp.ui.owner.OwnerReservationListScreen
import com.campsitereservationapp.ui.profile.AccessibilityScreen
import com.campsitereservationapp.ui.theme.AccessibilityRepository

/**
 * Top-level Jetpack Compose navigation entry point for the Campsite Reservation Application.
 *
 * **Purpose:** manages the navigation host graph, mapping route identifiers to composable
 * screens across entrant, campsite owner, admin, and settings flows.
 *
 * **Design rationale:** uses Jetpack Navigation Compose with a single [rememberNavController]
 * instance to handle route switching and backstack navigation cleanly.
 *
 * **Outstanding issues:** deep-linking and bottom navigation bar integration pending.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 */
@Composable
fun CampsiteAppEntry() {
    val context = LocalContext.current
    val settings by AccessibilityRepository.get(context).settings.collectAsState()
    val density = LocalDensity.current

    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density * settings.uiScale,
            // divide by uiScale so the text slider stays independent of the UI size slider
            fontScale = density.fontScale * settings.textScale / settings.uiScale,
        )
    ) {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = "EntrantHome") {
            composable("EntrantHome") { EntrantHomeScreen(navController) }
            composable("OwnerHome") { OwnerHomeScreen(navController) }
            composable("RegisterCampsite") { RegisterCampsiteScreen(navController) }
            composable("OwnerLotteryCampsiteSelectionScreen") {
                OwnerLotteryCampsiteSelectionScreen(
                    navController
                )
            }
            composable("OwnerLotteryDetails") { backStackEntry ->
                val parentEntry = remember(backStackEntry) {
                    navController.getBackStackEntry("OwnerLotteryCampsiteSelectionScreen")
                }
                val viewModel: LotteryFormViewModel = viewModel(viewModelStoreOwner = parentEntry)
                OwnerLotteryDetailsScreen(navController, viewModel = viewModel)
            }
            composable(
                route = "EditLottery/{lotteryId}",
                arguments = listOf(navArgument("lotteryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val lotteryId =
                    backStackEntry.arguments?.getString("lotteryId") ?: return@composable
                EditLotteryScreen(navController, lotteryId = lotteryId)
            }
            composable(
                route = "OwnerEditLotteryCampsiteSelectionScreen/{lotteryId}",
                arguments = listOf(navArgument("lotteryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val lotteryId =
                    backStackEntry.arguments?.getString("lotteryId") ?: return@composable
                OwnerEditLotteryCampsiteSelectionScreen(navController, lotteryId = lotteryId)
            }
            composable("Reservations") { ReservationListScreen(navController) }
            composable("MyLotteries") { MyLotteriesScreen(navController) }
            composable("OwnerCampsiteList") { OwnerCampsiteListScreen(navController) }
            composable(
                route = "OwnerCampsiteDetails/{campsiteId}",
                arguments = listOf(navArgument("campsiteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val campId = backStackEntry.arguments?.getString("campsiteId") ?: return@composable
                OwnerCampsiteDetailsScreen(navController, campsiteId = campId)
            }
            composable(
                route = "BookedDates/{campsiteId}",
                arguments = listOf(navArgument("campsiteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val campId = backStackEntry.arguments?.getString("campsiteId") ?: return@composable
                BookedDatesScreen(navController, campsiteId = campId)
            }
            composable(
                route = "EditCampsite/{campsiteId}",
                arguments = listOf(navArgument("campsiteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val campId = backStackEntry.arguments?.getString("campsiteId") ?: return@composable
                EditCampsiteScreen(navController, campsiteId = campId)
            }
            composable("AdminHome") { AdminHomeScreen(navController) }
            composable("AdminCampsiteList") { AdminCampsiteListScreen(navController) }
            composable("AdminProfileList") { AdminProfileListScreen(navController) }
            composable("AdminRatingList") { AdminRatingListScreen(navController) }
            composable("AdminImageList") { AdminImageListScreen(navController) }
            composable("AdminNotificationLog") { AdminNotificationLogScreen(navController) }
            composable("AdminMessageLog") { AdminMessageLogScreen(navController) }
            composable("EntrantCampsiteSearch") { CampsiteListScreen(navController) }
            composable(
                route = "EntrantCampsiteDetails/{campsiteId}",
                arguments = listOf(navArgument("campsiteId") { type = NavType.StringType }),
                // Scanning a campsite QR code opens this screen (US 02.02.01)
                deepLinks = listOf(navDeepLink {
                    uriPattern = "${CampsiteQr.SCHEME}://${CampsiteQr.HOST}/{campsiteId}"
                })
            ) { backStackEntry ->
                Log.d(
                    "CampsiteAppEntry",
                    "Requesting Details screen with id='${backStackEntry.arguments?.getString("campsiteId")}'"
                )
                val campId = backStackEntry.arguments?.getString("campsiteId") ?: return@composable
                CampsiteDetailsScreen(navController, viewedCampsiteId = campId)
            }
            composable(
                route = "AdminCampsiteDetails/{campsiteId}",
                arguments = listOf(navArgument("campsiteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val campId = backStackEntry.arguments?.getString("campsiteId") ?: return@composable
                CampsiteDetailsScreen(navController, viewedCampsiteId = campId, isAdmin = true)
            }
            composable("UserSettings") { EntrantSettingsScreen(navController) }
            composable("OwnerWaitlists") { OwnerWaitlistScreen(navController) }
            composable(
                route = "NotifyWaitlist/{lotteryId}",
                arguments = listOf(navArgument("lotteryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val lotteryId =
                    backStackEntry.arguments?.getString("lotteryId") ?: return@composable
                NotifyWaitlistScreen(navController, lotteryId = lotteryId)
            }
            composable("SentNotifications") { SentNotificationsScreen(navController) }
            composable("SharedLotteries") { SharedLotteriesScreen(navController) }
            // "Inbox" opens the entrant side; "Inbox?side=owner" opens chats with guests.
            composable(
                route = "Inbox?side={side}",
                arguments = listOf(navArgument("side") {
                    type = NavType.StringType; defaultValue = "entrant"
                }),
            ) { backStackEntry ->
                InboxScreen(
                    navController,
                    asOwner = backStackEntry.arguments?.getString("side") == "owner"
                )
            }
            composable(
                route = "Reserve/{lotteryId}",
                arguments = listOf(navArgument("lotteryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val lotteryId =
                    backStackEntry.arguments?.getString("lotteryId") ?: return@composable
                ReserveScreen(navController, lotteryId = lotteryId)
            }
            composable("PolicyAndGuidelines") { PolicyAndGuidelinesScreen(navController) }
            composable(
                route = "OwnerGuests/{campsiteId}",
                arguments = listOf(navArgument("campsiteId") { type = NavType.StringType })
            ) { backStackEntry ->
                val campId = backStackEntry.arguments?.getString("campsiteId") ?: return@composable
                OwnerGuestsScreen(navController, campsiteId = campId)
            }
            composable(
                route = "Conversation/{reservationId}",
                arguments = listOf(navArgument("reservationId") { type = NavType.StringType })
            ) { backStackEntry ->
                val reservationId =
                    backStackEntry.arguments?.getString("reservationId") ?: return@composable
                ConversationScreen(navController, reservationId = reservationId)
            }
            composable("OwnerReservations") { OwnerReservationListScreen(navController) }
            composable("Accessibility") { AccessibilityScreen(navController) }
        }
    }
}

/**
 * Goes back one screen, ignoring taps that arrive while a screen change is still
 * animating, and never popping the last screen.
 *
 * Spamming a back arrow used to call [NavController.popBackStack] many times
 * in a row: screens were popped while they were still being drawn, and the
 * start screen itself could be popped, which crashed or blanked the app. Only
 * the screen that is fully on display (RESUMED) is allowed to go back.
 *
 * @return true if a screen was popped
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; fix for the app crashing when the back button is spammed.
 */
fun NavController.popBackSafely(): Boolean {
    val current = currentBackStackEntry ?: return false
    if (!current.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return false
    if (previousBackStackEntry == null) return false
    return popBackStack()
}
