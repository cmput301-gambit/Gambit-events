package com.campsitereservationapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.campsitereservationapp.ui.CampsiteAppEntry
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * The app's only activity.
 *
 * **Purpose:** the entry point Android opens. It applies the Gambit theme and
 * shows [CampsiteAppEntry], which holds the navigation graph for every screen.
 *
 * **Design rationale:** single activity with Compose navigation, so screens are
 * routes instead of separate activities. Startup work (device ID, automatic
 * lottery draws) lives in `CampsiteApp`, not here.
 *
 * **Outstanding issues:** None.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; class KDoc.
 */
class MainActivity : ComponentActivity() {
    /** Turns on edge-to-edge drawing and sets the Compose content. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampsiteReservationAppTheme {
                CampsiteAppEntry()
            }
        }
    }
}