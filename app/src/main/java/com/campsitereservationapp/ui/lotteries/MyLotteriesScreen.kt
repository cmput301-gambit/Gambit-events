package com.campsitereservationapp.ui.lotteries

import com.campsitereservationapp.ui.popBackSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.model.DateRange
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.components.DetailLine
import com.campsitereservationapp.ui.components.IconActionButton
import com.campsitereservationapp.ui.components.Pill
import com.campsitereservationapp.ui.components.ScreenHeader
import com.campsitereservationapp.ui.theme.CampBackground
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSecondary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite
import com.campsitereservationapp.ui.theme.CampYellow
import com.campsitereservationapp.ui.theme.CampsiteReservationAppTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The entrant's My Lotteries page, opened from Lotteries on the entrant home bar.
 *
 * **Purpose:** shows every lottery the entrant joined and where they stand:
 * waiting for the draw, won (with a Book button), booked, booking rejected,
 * not selected or declined. Tapping a card opens that campsite's details.
 *
 * **Design rationale:** read-only, like the reservations list. Joining,
 * leaving and booking already live on the campsite details and reserve pages,
 * so this page links to them instead of repeating them. Winners who haven't
 * booked are listed first because they have something to do.
 *
 * **Outstanding issues:** none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 *
 * @param navController used to go back, open a campsite, book, or find campsites
 * @param viewModel provides the entrant's lotteries
 */
@Composable
fun MyLotteriesScreen(
    navController: NavController,
    viewModel: MyLotteriesViewModel = viewModel(factory = MyLotteriesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    MyLotteriesContent(
        state = state,
        onBack = { navController.popBackSafely() },
        onOpenCampsite = { id -> navController.navigate("EntrantCampsiteDetails/$id") },
        onBook = { lotteryId -> navController.navigate("Reserve/$lotteryId") },
        onFindCampsites = { navController.navigate("EntrantCampsiteSearch") },
    )
}

/**
 * The page itself, without the ViewModel, so it can be previewed.
 *
 * @param state what to show
 * @param onBack called when the back arrow is tapped
 * @param onOpenCampsite called with a campsite's ID when a card is tapped
 * @param onBook called with a lottery's ID when a winner taps Book
 * @param onFindCampsites called when "Find a campsite" is tapped on the empty page
 */
@Composable
fun MyLotteriesContent(
    state: MyLotteriesUiState,
    onBack: () -> Unit,
    onOpenCampsite: (campsiteId: String) -> Unit,
    onBook: (lotteryId: String) -> Unit,
    onFindCampsites: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampBackground)
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            title = "My Lotteries",
            onBack = onBack,
            subtitle = if (state.lotteries.isEmpty()) null else countLabel(state.lotteries.size),
        )

        when {
            state.isLoading -> Unit
            state.lotteries.isEmpty() -> NoLotteriesYet(onFindCampsites)
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                items(state.lotteries, key = { it.lotteryId }) { item ->
                    LotteryCard(item, onOpenCampsite = onOpenCampsite, onBook = onBook)
                }
            }
        }
    }
}

/**
 * One lottery: its campsites, the entrant's status, the key dates, and a
 * Book button for winners who haven't booked.
 */
@Composable
private fun LotteryCard(
    item: MyLotteryItem,
    onOpenCampsite: (String) -> Unit,
    onBook: (String) -> Unit,
) {
    val canOpen = item.campsiteId.isNotBlank()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canOpen) { onOpenCampsite(item.campsiteId) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CampWhite),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.campsiteNames,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampText,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Pill(text = statusLabel(item.status), color = statusColor(item.status))
            }
            Spacer(Modifier.height(8.dp))
            DetailLine(AppIcons.Dates, dateLine(item))
            DetailLine(AppIcons.Campsite, "Stay window ${format(item.stay)}")
            if (item.status == MyLotteryStatus.WON) {
                Spacer(Modifier.height(10.dp))
                IconActionButton(
                    text = "Book your dates",
                    icon = AppIcons.Dates,
                    onClick = { onBook(item.lotteryId) },
                )
            }
        }
    }
}

/** What the page shows before the entrant joins any lottery. */
@Composable
private fun NoLotteriesYet(onFindCampsites: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("You haven't joined any lotteries yet.", fontSize = 18.sp, color = CampSubtleText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Find a campsite",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CampPrimary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clickable(onClick = onFindCampsites)
                .padding(8.dp)
        )
    }
}

private fun countLabel(count: Int): String = if (count == 1) "1 lottery" else "$count lotteries"

private fun statusLabel(status: MyLotteryStatus): String = when (status) {
    MyLotteryStatus.WON -> "You won!"
    MyLotteryStatus.WAITING -> "Waiting for draw"
    MyLotteryStatus.DRAWING -> "Drawing soon"
    MyLotteryStatus.BOOKED -> "Booked"
    MyLotteryStatus.REJECTED -> "Booking rejected"
    MyLotteryStatus.NOT_SELECTED -> "Not selected"
    MyLotteryStatus.DECLINED -> "Declined"
}

private fun statusColor(status: MyLotteryStatus): Color = when (status) {
    MyLotteryStatus.WON -> CampYellow
    MyLotteryStatus.WAITING, MyLotteryStatus.DRAWING -> CampSecondary
    MyLotteryStatus.BOOKED -> CampPrimary
    MyLotteryStatus.REJECTED -> CampRed
    MyLotteryStatus.NOT_SELECTED, MyLotteryStatus.DECLINED -> CampTertiary
}

/** The date that matters most for this status, e.g. when the draw happens. */
private fun dateLine(item: MyLotteryItem): String = when (item.status) {
    MyLotteryStatus.WAITING -> "Registration closes ${item.registration.finish.format(dayFormat)}"
    else -> "Registration ran ${format(item.registration)}"
}

// Shows dates like "Jul 2".
private val dayFormat = DateTimeFormatter.ofPattern("MMM d")

private fun format(range: DateRange): String =
    "${range.start.format(dayFormat)} - ${range.finish.format(dayFormat)}"

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun MyLotteriesPreview() {
    val today = LocalDate.of(2027, 6, 1)
    fun item(id: String, name: String, status: MyLotteryStatus) = MyLotteryItem(
        lotteryId = id,
        campsiteId = "c-$id",
        campsiteNames = name,
        status = status,
        registration = DateRange(today, today.plusDays(5)),
        stay = DateRange(today.plusDays(30), today.plusDays(33)),
    )
    CampsiteReservationAppTheme {
        MyLotteriesContent(
            state = MyLotteriesUiState(
                lotteries = listOf(
                    item("1", "Pine Ridge", MyLotteryStatus.WON),
                    item("2", "Aspen Hollow, Elk Island", MyLotteryStatus.WAITING),
                    item("3", "Bow River", MyLotteryStatus.NOT_SELECTED),
                ),
                isLoading = false,
            ),
            onBack = {},
            onOpenCampsite = {},
            onBook = {},
            onFindCampsites = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 600)
@Composable
private fun MyLotteriesEmptyPreview() {
    CampsiteReservationAppTheme {
        MyLotteriesContent(
            state = MyLotteriesUiState(isLoading = false),
            onBack = {},
            onOpenCampsite = {},
            onBook = {},
            onFindCampsites = {},
        )
    }
}
