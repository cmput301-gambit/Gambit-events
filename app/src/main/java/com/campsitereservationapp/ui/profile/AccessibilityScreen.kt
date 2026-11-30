/**
 * Purpose: the Accessibility screen (back arrow plus the settings section).
 *
 * Design rationale: reads and writes [com.campsitereservationapp.ui.theme.AccessibilityRepository]
 * directly; there is no ViewModel because the settings are local and need no loading.
 *
 * Outstanding issues: none known.
 */
package com.campsitereservationapp.ui.profile

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController

/**
 * Accessibility screen: color blind mode, text size and button/UI size.
 *
 * @param navController used by the back arrow
 */
@Composable
fun AccessibilityScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        IconButton(onClick = { navController.popBackSafely() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        AccessibilitySettingsSection()
    }
}