package com.campsitereservationapp.ui.owner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.isDark
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/*
 * The owner home page's bottom bar, whose buttons open upwards into a small
 * menu (a "speed dial").
 *
 * Purpose: gives the owner every task in three taps or fewer without a wall of
 * buttons. Tapping any bar button opens a dark pill above it with 2-3 round
 * buttons, each with its label beside it.
 *
 * Design rationale: the bar only draws itself; the page owns which tab is
 * open, so it can also darken the rest of the screen and close the menu on
 * Back. Labels are drawn outside the round buttons so they don't widen the
 * bar's columns; tabs on the right half put their labels on the left so long
 * ones like "Sent Notifications" stay on screen.
 *
 * Outstanding issues: none.
 */

/** Height of the grey bar behind the buttons, so the page can leave room for it. */
val OwnerBottomBarHeight = 104.dp

/** How long the dark pill takes to grow behind an opening menu. */
private const val PILL_MILLIS = 220

/** How long the menu's buttons and labels take to fade in or out. */
private const val FADE_MILLIS = 140

/**
 * One button in an open menu.
 *
 * @property label the text shown beside the button
 * @property icon the button's icon
 * @property onClick what the button does
 */
data class MenuAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * One button on the bar.
 *
 * @property label the text under the button
 * @property icon the button's icon
 * @property color the button's fill
 * @property actions the menu it opens, bottom to top
 */
data class BarTab(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val actions: List<MenuAction>,
)

/**
 * The bar's row of buttons. The grey background and the dimming are drawn
 * by the page, so an open menu can rise above everything else.
 *
 * @param tabs the buttons, left to right
 * @param openTab the index of the tab whose menu is open, or null
 * @param onOpenTabChange called with a tab's index to open it, or null to close
 * @param modifier extra layout options
 */
@Composable
fun OwnerBottomBar(
    tabs: List<BarTab>,
    openTab: Int?,
    onOpenTabChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        tabs.forEachIndexed { index, tab ->
            BarTabItem(
                tab = tab,
                isOpen = openTab == index,
                labelsOnLeft = index >= tabs.size / 2,
                onTap = { onOpenTabChange(if (openTab == index) null else index) },
                onAction = { action -> onOpenTabChange(null); action.onClick() },
            )
        }
    }
}

/** One bar button, with its menu rising out of it when open. */
@Composable
private fun BarTabItem(
    tab: BarTab,
    isOpen: Boolean,
    labelsOnLeft: Boolean,
    onTap: () -> Unit,
    onAction: (MenuAction) -> Unit,
) {
    // Timing: the pill darkens and grows first, then the buttons and their labels fade in
    // together once it's mostly there. Closing runs the other way round.
    val pillColor by animateColorAsState(
        targetValue = if (isOpen) CampPrimaryDark else Color.Transparent,
        animationSpec = tween(PILL_MILLIS),
        label = "pill",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(pillColor, RoundedCornerShape(34.dp))
                .padding(6.dp),
        ) {
            AnimatedVisibility(
                visible = isOpen,
                enter = expandVertically(tween(PILL_MILLIS), expandFrom = Alignment.Bottom, clip = false),
                exit = shrinkVertically(tween(PILL_MILLIS, delayMillis = FADE_MILLIS / 2), shrinkTowards = Alignment.Bottom, clip = false),
            ) {
                // Not the built-in fadeIn: mid-fade it paints only inside this narrow column, so
                // the labels hanging outside it stayed hidden until the fade ended, then popped in.
                // ModulateAlpha fades each piece in place instead.
                val alpha by transition.animateFloat(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            tween(FADE_MILLIS, delayMillis = PILL_MILLIS - FADE_MILLIS / 2)
                        } else {
                            tween(FADE_MILLIS)
                        }
                    },
                    label = "menu fade",
                ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        this.alpha = alpha
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                ) {
                    // Listed bottom to top, so the first action sits nearest the bar.
                    tab.actions.asReversed().forEach { action ->
                        ActionButton(action, labelsOnLeft, onClick = { onAction(action) })
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            RoundIcon(
                icon = if (isOpen) AppIcons.Reject else tab.icon,
                fill = tab.color,
                description = tab.label,
                onClick = onTap,
            )
        }
        Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CampText)
    }
}

/** A white round menu button with its label floating beside it. */
@Composable
private fun ActionButton(action: MenuAction, labelsOnLeft: Boolean, onClick: () -> Unit) {
    // The label hangs outside this 56dp box, so it doesn't widen the bar's columns.
    Box(modifier = Modifier.size(56.dp)) {
        RoundIcon(icon = action.icon, fill = CampWhite, description = action.label, onClick = onClick, tint = CampPrimaryDark)
        Text(
            text = action.label,
            color = CampWhite,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier
                .align(if (labelsOnLeft) Alignment.CenterEnd else Alignment.CenterStart)
                .wrapContentWidth(if (labelsOnLeft) Alignment.End else Alignment.Start, unbounded = true)
                .offset(x = if (labelsOnLeft) (-76).dp else 76.dp)
                .clickable(onClick = onClick),
        )
    }
}

/** A 56dp round button with an icon in the middle. */
@Composable
private fun RoundIcon(
    icon: ImageVector,
    fill: Color,
    description: String,
    onClick: () -> Unit,
    tint: Color = if (fill.isDark()) CampWhite else CampText,
) {
    Icon(
        imageVector = icon,
        contentDescription = description,
        tint = tint,
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(fill)
            .clickable(onClick = onClick)
            .padding(14.dp),
    )
}
