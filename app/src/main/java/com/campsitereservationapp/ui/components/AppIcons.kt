package com.campsitereservationapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Festival
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampYellow
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme

/*
 * The app's icons and the small icon-bearing parts every screen can reuse.
 *
 * Purpose: one place that says which icon means what (a campsite is always
 * a map pin, removing is always a trash can), plus the menu buttons, action
 * buttons, labels and detail lines first built for the admin screens.
 *
 * Design rationale: the icons are Material's built-in ones, from
 * material-icons-core plus material-icons-extended for the rarer ones (tent,
 * group of people). Naming them by
 * meaning in [AppIcons] means a screen asks for `AppIcons.Campsite`, not
 * "whichever pin icon", so the same thing looks the same everywhere. Colours
 * come from ui/theme.
 *
 * Outstanding issues: core has no photo icon, so [AppIcons.Photos] uses a
 * portrait frame. The extended set adds a few MB to the APK because release
 * builds aren't shrunk (no isMinifyEnabled); turning shrinking on would fix it.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 */

/** The app's icons, named by what they mean. */
object AppIcons {
    val Back = Icons.AutoMirrored.Filled.ArrowBack
    val Forward = Icons.AutoMirrored.Filled.KeyboardArrowRight
    val Previous = Icons.AutoMirrored.Filled.KeyboardArrowLeft

    // Things in the app
    val Campsite = Icons.Filled.LocationOn
    val User = Icons.Filled.Person
    val Rating = Icons.Filled.Star
    val Photos = Icons.Filled.AccountBox
    val Notification = Icons.Filled.Notifications
    val Message = Icons.Filled.Email
    val Lottery = Icons.AutoMirrored.Filled.List
    val Dates = Icons.Filled.DateRange

    // Home page bars and their menus
    val Tent = Icons.Filled.Festival
    val LotteryTab = Icons.Filled.Star
    val Guests = Icons.Filled.People
    val Group = Icons.Filled.Groups
    val ListView = Icons.AutoMirrored.Filled.FormatListBulleted
    val SwitchView = Icons.Filled.SwapHoriz
    val Search = Icons.Filled.Search
    val AddPhoto = Icons.Filled.AddPhotoAlternate
    val Admin = Icons.Filled.AdminPanelSettings

    // Details on a card
    val Location = Icons.Filled.LocationOn
    val Capacity = Icons.Filled.Person
    val Email = Icons.Filled.Email
    val Phone = Icons.Filled.Phone
    val Info = Icons.Filled.Info

    // Actions
    val Add = Icons.Filled.Add
    val Edit = Icons.Filled.Edit
    val Delete = Icons.Filled.Delete
    val Send = Icons.AutoMirrored.Filled.Send
    val Share = Icons.Filled.Share
    val Accept = Icons.Filled.Check
    val Reject = Icons.Filled.Close
    val Draw = Icons.Filled.PlayArrow
}

/**
 * Large rounded menu button with an icon on the left and an arrow on the
 * right, as on Admin Home.
 *
 * @param text the button label
 * @param icon the icon shown before the label, e.g. [AppIcons.Campsite]
 * @param modifier extra layout options
 * @param color the button's fill; text and icons turn white on dark fills
 * @param onClick called when the button is tapped (last, so it can go in `{ }` after the call)
 */
@Composable
fun MenuButton(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = CampPrimary,
    onClick: () -> Unit,
) {
    val contentColor = if (color.isDark()) CampWhite else CampText
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColor),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(AppIcons.Forward, contentDescription = null)
    }
}

/**
 * Smaller rounded button with an icon before its label, for actions on a
 * card such as "View More" or "Remove".
 *
 * @param text the button label
 * @param icon the icon shown before the label, e.g. [AppIcons.Delete]
 * @param onClick called when the button is tapped
 * @param modifier extra layout options
 * @param color the button's fill, e.g. [CampRed] for removing; text turns white on dark fills
 * @param enabled whether the button can be tapped
 */
@Composable
fun IconActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CampPrimary,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = if (color.isDark()) CampWhite else CampText,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, fontWeight = FontWeight.Bold)
    }
}

/**
 * One small line of detail with an icon in front, such as a location or email.
 *
 * @param icon the icon to show, e.g. [AppIcons.Location]
 * @param text the detail
 */
@Composable
fun DetailLine(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CampSubtleText, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, fontSize = 14.sp, color = CampSubtleText)
    }
}

/**
 * A small rounded coloured label, such as a notification kind or a user role.
 *
 * @param text the label
 * @param color the fill colour; the text turns white on dark fills
 * @param modifier extra layout options
 */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (color.isDark()) CampWhite else CampText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * One person on a card: their picture, a line like "From: name", and their
 * device ID underneath.
 *
 * @param label "From", "To", "Guest" and so on
 * @param name the name to show
 * @param deviceId the person's device ID; null hides the line (for the app itself)
 * @param picture their profile picture as Base64 JPEG text, or null for the placeholder
 * @param isApp true when the app sent it by itself, which shows a bell instead of a face
 */
@Composable
fun PersonLine(
    label: String,
    name: String,
    deviceId: String?,
    picture: String?,
    isApp: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isApp) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CampSecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Notification,
                    contentDescription = null,
                    tint = CampText,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            ProfileAvatar(imageData = picture, size = 36.dp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = "$label: $name",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = CampText
            )
            if (deviceId != null) {
                Text(text = "Device ID: $deviceId", fontSize = 11.sp, color = CampSubtleText)
            }
        }
    }
}

/** True for colours dark enough that white text reads better than black. */
fun Color.isDark(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

@Preview(showBackground = true)
@Composable
private fun AppIconsPreview() {
    CampsiteReservationAppTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            MenuButton("Browse Campsites", AppIcons.Campsite, onClick = {})
            Spacer(modifier = Modifier.height(12.dp))
            MenuButton("Notification Log", AppIcons.Notification, onClick = {}, color = CampSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            Row {
                IconActionButton("View More", AppIcons.Info, onClick = {}, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                IconActionButton("Remove", AppIcons.Delete, onClick = {}, color = CampRed, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            DetailLine(AppIcons.Location, "Elk Island, AB")
            DetailLine(AppIcons.Capacity, "Fits 6 people")
            Spacer(modifier = Modifier.height(12.dp))
            Row {
                Pill("Entrant", CampSecondary)
                Spacer(modifier = Modifier.width(6.dp))
                Pill("Owner", CampPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Pill("Admin", CampYellow)
            }
            Spacer(modifier = Modifier.height(12.dp))
            PersonLine("From", "Bobby Singh", "owner-bobby", picture = null)
        }
    }
}
