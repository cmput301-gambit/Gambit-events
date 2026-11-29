package com.campsitereservationapp.ui.owner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

/**
 * Home screen for campsite owners (US 02.01.01, US 02.03.01, US 02.09.01, US 02.10.02, US 02.04.08).
 *
 * **Purpose:** provides entry points for campsite owner management tasks,
 * including registering a campsite, viewing the list of owned campsites, viewing waitlists,
 * viewing sent notifications, and joining other owners' shared lotteries.
 *
 * **Design rationale:** barebones layout using Material 3 text and buttons
 * to provide navigation options for campsite owners without styling bloat.
 *
 * **Outstanding issues:** none.
 *
 * @param navController navigation controller used for screen transitions
 */
@Composable
fun OwnerHomeScreen(
    navController: NavController
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "Back",
            modifier = Modifier.clickable { navController.popBackStack() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Welcome, Camp Owner",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { navController.navigate("RegisterCampsite") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Register Campsite")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { navController.navigate("OwnerCampsiteList") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View My List of Campsites")
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { navController.navigate("OwnerWaitlists") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Lottery Waitlists")
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { navController.navigate("SentNotifications") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Sent Notifications")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { navController.navigate("OwnerLotteryCampsiteSelectionScreen") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create Lottery")
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Lets owners list campsites in another owner's lottery (US 02.04.08).
        OutlinedButton(
            onClick = { navController.navigate("SharedLotteries") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Shared Lotteries")
        }

        Spacer(modifier = Modifier.height(12.dp))
        //Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { navController.navigate("OwnerReservations") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Reservations")
        }
    }
}
