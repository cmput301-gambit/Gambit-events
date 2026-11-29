package com.campsitereservationapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bottom navigation bar for the entrant home screen: four round buttons
 * for Campsites, Lotteries, Reservations and Profile.
 *
 * @param onCampsites called when Campsites is tapped
 * @param onLotteries called when Lotteries is tapped
 * @param onReservations called when Reservations is tapped
 * @param onProfile called when Profile is tapped
 */
@Composable
fun EntrantBottomBar(
    onCampsites: () -> Unit,
    onLotteries: () -> Unit,
    onReservations: () -> Unit,
    onProfile: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Color(0xFFC8C8C8))
            .navigationBarsPadding()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BarItem("Campsites", Icons.Filled.Search, Color(0xFF55713D), onCampsites)
        BarItem("Lotteries", Icons.Filled.Star, Color(0xFFA0C4E8), onLotteries)
        BarItem("Reservations", Icons.Filled.DateRange, Color(0xFF55713D), onReservations)
        BarItem("Profile", Icons.Filled.Person, Color(0xFFA0C4E8), onProfile)
    }
}

/** One round icon with its label underneath. */
@Composable
private fun BarItem(label: String, icon: ImageVector, circle: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(circle)
                .padding(14.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}