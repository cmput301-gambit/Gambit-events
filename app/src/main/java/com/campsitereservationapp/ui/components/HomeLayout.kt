package com.campsitereservationapp.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.R
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.cb

/*
 * The shared frame of the entrant and owner home pages: the top bar, the
 * welcome line, and a bottom bar whose buttons can open upwards into a small
 * menu (a "speed dial").
 *
 * Purpose: keeps both home pages looking and behaving the same, so each page
 * only supplies its own list and its own bar buttons.
 *
 * Design rationale: [HomeLayout] owns which menu is open, so it can darken the
 * rest of the page behind an open menu and close it on Back or a tap on the
 * dark area. A bar button either opens a menu of 2-3 round buttons (each with
 * its label beside it) or, with no menu, just runs its action. Labels are
 * drawn outside the round buttons so they don't widen the bar's columns, and
 * buttons on the right half put their labels on the left so long ones stay on
 * screen.
 *
 * Outstanding issues: none.
 */

/** Height of the grey bar behind the buttons, so the page can leave room for it. */
private val BottomBarHeight = 104.dp

/** How long the dark pill takes to grow behind an opening menu. */
private const val PILL_MILLIS = 220

/** How long the menu's buttons and labels take to fade in or out. */
private const val FADE_MILLIS = 140

/**
 * Fill of the pill behind an open menu, also used for the icons on its white
 * buttons: dark green normally, dark blue in colour blind mode so the menu
 * matches the blue and orange colour blind palette.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; colour blind version of the bottom bar menu.
 */
private val MenuPill: Color get() = cb(CampPrimaryDark, Color(0xFF003A5C))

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
 * @property actions the menu it opens, bottom to top; empty means it runs [onClick] instead
 * @property onClick what a button with no menu does
 */
data class BarTab(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val actions: List<MenuAction> = emptyList(),
    val onClick: () -> Unit = {},
)

/**
 * A home page: the page's content on top, the bottom bar underneath, and the
 * dimming that appears while one of the bar's menus is open.
 *
 * @param tabs the bar's buttons, left to right
 * @param content the page above the bar, usually a [HomeTopBar], a [WelcomeLine] and a list
 */
@Composable
fun HomeLayout(tabs: List<BarTab>, content: @Composable ColumnScope.() -> Unit) {
    var openTab by rememberSaveable { mutableStateOf<Int?>(null) }
    BackHandler(enabled = openTab != null) { openTab = null }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            content()
            // Leaves room for the bar, which is drawn on top of the page.
            Spacer(Modifier.navigationBarsPadding().height(BottomBarHeight))
        }

        // Grey bar background.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(CampTertiary)
                .navigationBarsPadding()
                .height(BottomBarHeight)
        )

        // Darkens everything else while a menu is open; tapping it closes the menu.
        AnimatedVisibility(visible = openTab != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openTab = null },
                    )
            )
        }

        BottomBar(
            tabs = tabs,
            openTab = openTab,
            onOpenTabChange = { openTab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/**
 * The home pages' top bar: the mail icon on the left, the logo in the middle,
 * and an optional button on the right.
 *
 * @param onInboxClick called when the mail icon is tapped
 * @param hasUnread true to put a red dot on the mail icon, for unread messages or notifications
 * @param trailing an optional button for the right side, such as search
 */
@Composable
fun HomeTopBar(
    onInboxClick: () -> Unit,
    hasUnread: Boolean = false,
    trailing: (@Composable BoxScope.() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(110.dp)
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onInboxClick,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(56.dp),
        ) {
            Box {
                Icon(
                    imageVector = AppIcons.Message,
                    contentDescription = if (hasUnread) "Inbox, unread items" else "Inbox",
                    tint = CampText,
                    modifier = Modifier.size(40.dp),
                )
                if (hasUnread) {
                    // Red dot with a ring the colour of the page, on the icon's corner.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .background(CampBackground, CircleShape)
                            .padding(2.dp)
                            .background(CampRed, CircleShape),
                    )
                }
            }
        }
        Image(
            painter = painterResource(R.drawable.primary_logo),
            contentDescription = "App logo",
            modifier = Modifier.height(100.dp)
        )
        trailing?.invoke(this)
    }
}

/**
 * The big greeting under the top bar, with the user's name in bold green on
 * its own line.
 *
 * @param greeting the first line, e.g. "Welcome back"
 * @param name the user's name; blank leaves the name line out
 */
@Composable
fun WelcomeLine(greeting: String, name: String) {
    Text(
        text = buildAnnotatedString {
            append(greeting)
            if (name.isNotBlank()) {
                append("\n")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CampPrimary)) {
                    append(name)
                }
            }
        },
        fontSize = 32.sp,
        lineHeight = 40.sp,
        color = CampText,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp)
    )
}

/** The bar's row of buttons. The grey background and the dimming are drawn by [HomeLayout]. */
@Composable
private fun BottomBar(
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
                onTap = {
                    when {
                        tab.actions.isEmpty() -> { onOpenTabChange(null); tab.onClick() }
                        openTab == index -> onOpenTabChange(null)
                        else -> onOpenTabChange(index)
                    }
                },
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
        targetValue = if (isOpen) MenuPill else Color.Transparent,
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
        RoundIcon(icon = action.icon, fill = CampWhite, description = action.label, onClick = onClick, tint = MenuPill)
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
