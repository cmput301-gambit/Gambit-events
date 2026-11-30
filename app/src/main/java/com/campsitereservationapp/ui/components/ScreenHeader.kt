package com.campsitereservationapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.R
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/**
 * The top of a screen: a back arrow on the left and the Gambit logo on the right.
 *
 * **Purpose:** gives every screen the same way back, instead of each one
 * drawing its own "Back" text or arrow.
 *
 * **Design rationale:** split from [ScreenHeader] so screens with their own
 * big welcome text (like Admin Home) can still use the same top row.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param onBack called when the back arrow is tapped
 * @param modifier extra layout options
 */
@Composable
fun BackLogoBar(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 40.dp), // clears the status bar
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = AppIcons.Back,
                contentDescription = "Back",
                modifier = Modifier.size(32.dp),
                tint = CampPrimaryDark
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Image(
            painter = painterResource(R.drawable.primary_logo),
            contentDescription = "App Logo",
            modifier = Modifier.height(60.dp)
        )
    }
}

/**
 * A [BackLogoBar] followed by the screen's title and an optional line under it.
 *
 * **Purpose:** the standard header for list and log screens.
 *
 * **Design rationale:** one shared header keeps titles the same size and
 * colour on every screen.
 *
 * **Outstanding issues:** none.
 *
 * @param title the screen's name, e.g. "Notification Log"
 * @param onBack called when the back arrow is tapped
 * @param modifier extra layout options
 * @param subtitle a short line under the title, e.g. "12 notifications"; null for none
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        BackLogoBar(onBack = onBack)
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = CampPrimaryDark,
            lineHeight = 40.sp
        )
        if (subtitle != null) {
            Text(text = subtitle, fontSize = 14.sp, color = CampSubtleText)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun ScreenHeaderPreview() {
    CampsiteReservationAppTheme {
        ScreenHeader(title = "Notification Log", onBack = {}, subtitle = "12 notifications")
    }
}
