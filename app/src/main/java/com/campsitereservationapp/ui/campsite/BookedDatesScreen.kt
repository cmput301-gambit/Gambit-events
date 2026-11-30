@file:Suppress("NewApi")

package com.campsitereservationapp.ui.campsite

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.ProfileAvatar
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import java.time.LocalDate

/**
 * Screen displaying currently booked dates for a campsite (US 02.06.01).
 *
 * **Purpose:** lets a campsite owner see which days are taken, a month at a
 * time, and who has booked them.
 *
 * **Design rationale:** a calendar card with arrow buttons to change month,
 * booked days filled in green, then one card per upcoming booking with the
 * guest's picture, name and dates. Styled like the other owner lists
 * ([ScreenHeader], white cards, theme colours).
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController navigation controller used to return to previous screen
 * @param campsiteId ID of the campsite whose booked dates to view
 * @param viewModel view model providing booked dates state
 */
@Composable
fun BookedDatesScreen(
    navController: NavController,
    campsiteId: String,
    viewModel: BookedDatesViewModel = viewModel(factory = BookedDatesViewModel.provideFactory(campsiteId))
) {
    val state by viewModel.uiState.collectAsState()
    BookedDatesContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
    )
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 * @param onPreviousMonth called when the left arrow is tapped
 * @param onNextMonth called when the right arrow is tapped
 */
@Composable
fun BookedDatesContent(
    state: BookedDatesUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        ScreenHeader(
            title = "Booked Dates",
            onBack = onBack,
            subtitle = state.campsiteName.ifBlank { null },
        )

        MonthCalendarCard(
            monthName = state.monthName.ifBlank { "Month" },
            bookedDays = state.bookedDaysOfMonth,
            blanksBeforeFirstDay = state.blanksBeforeFirstDay,
            daysInMonth = state.daysInMonth,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Upcoming bookings",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = CampText,
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (state.bookedDatesList.isEmpty() && !state.isLoading) {
            Text(
                text = "No upcoming bookings for this campsite.",
                fontSize = 16.sp,
                color = CampSubtleText,
            )
        } else {
            state.bookedDatesList.forEach { item ->
                BookedDateEntryCard(item = item)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

/**
 * Calendar for one month, lined up by weekday, with booked days filled in.
 *
 * @param monthName display name of the month
 * @param bookedDays set of day-of-month integers that are booked
 * @param blanksBeforeFirstDay weekday offset before day 1 (Sunday = 0, Monday = 1, ...)
 * @param daysInMonth total days in the active month
 * @param onPreviousMonth callback when previous month arrow is clicked
 * @param onNextMonth callback when next month arrow is clicked
 */
@Composable
private fun MonthCalendarCard(
    monthName: String,
    bookedDays: Set<Int>,
    blanksBeforeFirstDay: Int,
    daysInMonth: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Month name with arrows to change month
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(AppIcons.Previous, contentDescription = "Previous month", tint = CampPrimaryDark)
                }
                Text(
                    text = monthName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampPrimaryDark,
                )
                IconButton(onClick = onNextMonth) {
                    Icon(AppIcons.Forward, contentDescription = "Next month", tint = CampPrimaryDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Day headers: S M T W T F S
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { header ->
                    Text(
                        text = header,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CampPrimary,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Weekday aligned grid cells: blanks before day 1 + days 1..daysInMonth
            val cells: List<Int?> = List(blanksBeforeFirstDay) { null } + (1..daysInMonth)
            cells.chunked(7).forEach { rowCells ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    (rowCells + List(7 - rowCells.size) { null }).forEach { day ->
                        DayCell(day = day, isBooked = day != null && day in bookedDays)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Legend, so the green squares explain themselves.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(CampPrimary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Booked", fontSize = 13.sp, color = CampSubtleText)
            }
        }
    }
}

/** One day in the calendar; blank when [day] is null, filled green when booked. */
@Composable
private fun DayCell(day: Int?, isBooked: Boolean) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isBooked) CampPrimary else CampWhite),
        contentAlignment = Alignment.Center
    ) {
        if (day != null) {
            Text(
                text = day.toString(),
                fontSize = 14.sp,
                color = if (isBooked) CampWhite else CampText,
                fontWeight = if (isBooked) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

/**
 * One booking: the guest's picture and name, and their dates.
 *
 * @param item booked date item to display
 */
@Composable
private fun BookedDateEntryCard(item: BookedDateItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(imageData = item.entrantPicture, size = 44.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = item.entrantName,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                )
                DetailLine(AppIcons.Dates, item.dateRangeText)
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun BookedDatesPreview() {
    CampsiteReservationAppTheme {
        BookedDatesContent(
            state = BookedDatesUiState(
                campsiteName = "Pine Ridge",
                monthName = "December 2026",
                blanksBeforeFirstDay = 2,
                daysInMonth = 31,
                bookedDaysOfMonth = setOf(3, 4, 5, 18, 19),
                bookedDatesList = listOf(
                    BookedDateItem("r1", "Priya Shah", "Dec 3–5", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)),
                    BookedDateItem("r2", "Ali Khan", "Dec 18–19", LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 19)),
                ),
                isLoading = false,
            ),
            onBack = {},
            onPreviousMonth = {},
            onNextMonth = {},
        )
    }
}
