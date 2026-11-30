package com.campsitereservationapp.ui.admin

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.BackLogoBar
import com.campsitereservationapp.ui.components.MenuButton
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText

/**
 * Admin welcome and management portal screen (US 03.04.01).
 *
 * **Purpose:** provides entry points for every admin task: browsing and
 * removing campsites, profiles, ratings and photos, and reading the
 * notification and message logs.
 *
 * **Design rationale:** the buttons are split into two groups so the colours
 * mean something: green buttons change things (moderation), blue buttons
 * only read (logs). Each button has an icon so the admin can find it at a
 * glance. Uses the shared [BackLogoBar], [MenuButton] and [AppIcons].
 *
 * **Outstanding issues:** Nothing checks if the user is an admin. Maybe we use a password?
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used for screen transitions
 */
@Composable
fun AdminHomeScreen(
    navController: NavController
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BackLogoBar(onBack = { navController.popBackSafely() })

        Spacer(modifier = Modifier.height(32.dp))

        Text(text = "Welcome,", fontSize = 40.sp, color = CampText)
        Text(
            text = "Admin",
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = CampPrimary
        )

        Spacer(modifier = Modifier.height(32.dp))

        SectionLabel("Moderate")
        MenuButton("Browse Campsites", AppIcons.Campsite, color = CampPrimary, modifier = Modifier.padding(bottom = 12.dp)) {
            navController.navigate("AdminCampsiteList")
        }
        MenuButton("Browse Users", AppIcons.User, color = CampPrimary, modifier = Modifier.padding(bottom = 12.dp)) {
            navController.navigate("AdminProfileList")
        }
        MenuButton("Browse Ratings", AppIcons.Rating, color = CampPrimary, modifier = Modifier.padding(bottom = 12.dp)) {
            navController.navigate("AdminRatingList")
        }
        MenuButton("Browse All Photos", AppIcons.Photos, color = CampPrimary, modifier = Modifier.padding(bottom = 12.dp)) {
            navController.navigate("AdminImageList")
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionLabel("Review logs")
        MenuButton("Notification Log", AppIcons.Notification, color = CampSecondary, modifier = Modifier.padding(bottom = 12.dp)) {
            navController.navigate("AdminNotificationLog")
        }
        MenuButton("Message Log", AppIcons.Message, color = CampSecondary, modifier = Modifier.padding(bottom = 12.dp)) {
            navController.navigate("AdminMessageLog")
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(text = "Viewing as: Admin", fontSize = 15.sp, color = CampSubtleText)

        Spacer(modifier = Modifier.height(20.dp))
    }
}

/**
 * Small heading above a group of buttons.
 *
 * @param text the heading
 */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = CampPrimaryDark,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    )
}
