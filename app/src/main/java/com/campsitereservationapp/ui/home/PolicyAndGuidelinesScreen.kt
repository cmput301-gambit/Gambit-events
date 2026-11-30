package com.campsitereservationapp.ui.home

import com.campsitereservationapp.ui.popBackSafely
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.campsitereservationapp.R
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * Shows the app's policy and guidelines.
 *
 * **Purpose:** lets entrants read the app's terms and guidelines from the settings screen.
 *
 * **Design rationale:** static text only, so it has no ViewModel.
 *
 * **Outstanding issues:** the policy text is a placeholder.
 *
 * @param navController used to go back to the previous screen
 */
@Composable
fun PolicyAndGuidelinesScreen(
    navController: NavController,
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(all = 10.dp)
    ){
        Spacer(modifier = Modifier.padding(vertical = 15.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 5.dp)
                .fillMaxWidth()
        ){
            // Back Arrow Icon
            Image(
                painter = painterResource(R.drawable.arrow_left_green),
                contentDescription = "Back",
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = {navController.popBackSafely()})
            )
            Spacer(modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                "Policy & Guidelines\n",
                fontSize = 24.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(50.dp))

        Text(
                "1. Do not harass others.\n" +
                "This includes spam messaging or ratings. Any of either that violate these rules can be deleted.\n" +
                "\n" +
                "2. Do not upload irrelevant or inappropriate images.\n" +
                "Images used both for campsites and profile pictures can and will be removed if they are deemed unfit for the platform.\n" +
                "\n" +
                "We reserve the right to delete user profiles in the case that any rules are violated.",

        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Policy and Guidelines")
@Composable
fun PolicyAndGuidelinesScreenPreview() {
    CampsiteReservationAppTheme {
        PolicyAndGuidelinesScreen(navController = rememberNavController())
    }
}