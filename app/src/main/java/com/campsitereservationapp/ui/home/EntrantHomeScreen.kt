package com.campsitereservationapp.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campsitereservationapp.R
import com.campsitereservationapp.model.Campsite
import com.campsitereservationapp.model.Image
import com.campsitereservationapp.ui.components.EntrantBottomBar
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment

/**
 * @param navController
 * @param viewModel
 */
@Composable
fun EntrantHomeScreen(
    navController: NavController,
    viewModel: EntrantHomeScreenViewModel = viewModel(factory = EntrantHomeScreenViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    EntrantHomeContent(
        state = state,
        onSearchClick = { navController.navigate("EntrantCampsiteSearch") },
        onNotificationsClick = { navController.navigate("Inbox") },
        onOwnerHomeClick = { navController.navigate("OwnerHome") },
        onSettingsClick = { navController.navigate("UserSettings") },
        onAdminHomeClick = { navController.navigate("AdminHome") },
        onReservationClick = {navController.navigate("Reservations")},
        onLotteriesClick = {navController.navigate("Lottery")},
        onProfileClick = {navController.navigate("UserSettings")},
        onCampsiteClick = {id -> navController.navigate("EntrantCampsiteDetails/$id")},
    )
}

/**
 * Screen coinciding with M2
 * Outstanding Issues
 * -(Low priority) Currently the search button sends you to a different screen
 * while in the mockup it should all be one screen that changes when the
 * top search bar is highlighted.
 */
@Composable
fun EntrantHomeContent(
    state: EntrantHomeUiState,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOwnerHomeClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAdminHomeClick: () -> Unit,
    onReservationClick: () -> Unit,
    onLotteriesClick: () -> Unit,
    onProfileClick: () -> Unit,
    onCampsiteClick: (campsiteId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    //val state by viewModel.uiState.collectAsState()

    var isSearchOpen by rememberSaveable { mutableStateOf(false)}
    var searchQuery by rememberSaveable {mutableStateOf("")}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.125f)
        ) {
            if(isSearchOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        placeholder = { Text("Search campsites...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null
                            )
                        }
                    )
                    IconButton(
                        onClick = {
                            isSearchOpen = false
                            searchQuery = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close search",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            } else {
                // Top-left: Mail / Inbox
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Image(
                        painter = painterResource(R.drawable.notification_icon),
                        contentDescription = "Messages",
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Center: Logo (swap R.drawable.your_logo with your drawable name)
                Image(
                    painter = painterResource(R.drawable.primary_logo),
                    contentDescription = "App logo",
                    modifier = Modifier
                        .height(48.dp)
                        .align(Alignment.Center)
                )

                // Top-right: Search icon
                IconButton(
                    onClick = { isSearchOpen = true },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Open search",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.notification_icon),
                contentDescription = "To notifications icon",
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(horizontal = 30.dp)
                    .clickable(onClick = onNotificationsClick)
                    .size(40.dp),
            )
        }

        Text(
            text = buildAnnotatedString {
                append("Welcome, Guest\n")
                withStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                ) {
                    append(state.entrantName)
                }
            },
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        )
        Text(
            "Available Campsites",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        )
        if (state.campsites.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No campsites yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

        }
        else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(state.campsites, key = {it.id} ) {campsite ->
                    HomeCampsiteCard(campsite, onClick = {onCampsiteClick(campsite.id)})
                }
            }
        }

        EntrantBottomBar(
            onCampsites = onSearchClick,
            onReservations = onReservationClick,
            onLotteries = onLotteriesClick,
            onProfile = onProfileClick,
            )

    }
}

/**
 * @param campsite
 * @param onClick
 */

@Composable
private fun HomeCampsiteCard(campsite: Campsite, onClick:() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 200.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                campsite.name,
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Capacity: ${campsite.capacity}",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 14.sp,
            )
        }
    }
}
@Preview(showBackground = true, name = "Long name, large font", fontScale = 1.5f)
@Composable
private fun EntrantHomeLongNamePreview() {
    MaterialTheme {
        EntrantHomeContent(
            state = EntrantHomeUiState(
                entrantName = "Test Entrant",
                campsites = listOf(
                    Campsite("c1", ownerId = "o1", name = "Pine Ridge", capacity = 6),
                    Campsite("c2", ownerId = "o1", name = "Aspen Hollow", capacity = 4),
                ),
            ),
            onSearchClick = {},
            onNotificationsClick = {},
            onOwnerHomeClick = {},
            onSettingsClick = {},
            onAdminHomeClick = {},
            onReservationClick = {},
            onLotteriesClick = {},
            onProfileClick = {},
            onCampsiteClick = {},
        )
    }
}



