package com.campsitereservationapp.ui.campsite

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.ui.components.AppIcons
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/*
 * Shared pieces of the campsite form screens (register and edit):
 * a labelled white text box and the poster picker.
 *
 * Purpose: gives the campsite forms the same white boxes on grey cards as
 * the lottery forms, so every owner form looks alike.
 *
 * Design rationale: sits next to LotteryFormParts.kt and is used inside its
 * [LotterySection] cards. Kept internal to the campsite package because only
 * the form screens use it. Colours come from ui/theme.
 *
 * Outstanding issues: none.
 *
 * Citation: polished with Claude Code (Claude Opus 5.5, Anthropic), accessed Nov 30, 2026.
 */

/**
 * A labelled white text box on a grey form card.
 *
 * @param label text above the box, e.g. "Name"
 * @param value what is typed in
 * @param onValueChange called with the new text
 * @param placeholder grey hint shown while empty
 * @param modifier extra layout options
 * @param minLines how tall the box starts; above 1 lets the text wrap onto several lines
 * @param keyboardType the keyboard to show, e.g. [KeyboardType.Number] for capacity
 */
@Composable
internal fun CampsiteTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CampText)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, fontSize = 14.sp) },
            singleLine = minLines == 1,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CampWhite,
                unfocusedContainerColor = CampWhite,
                focusedBorderColor = CampPrimary,
                unfocusedBorderColor = CampWhite,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * A white box for the campsite's poster: the picture when there is one,
 * otherwise an "add a photo" prompt. Tapping it opens the photo picker.
 *
 * @param poster the chosen poster, or null if none yet
 * @param onPick called when the box is tapped
 */
@Composable
internal fun PosterPicker(poster: ImageBitmap?, onPick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (poster != null) 180.dp else 120.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CampWhite)
            .clickable(onClick = onPick),
        contentAlignment = Alignment.Center,
    ) {
        if (poster != null) {
            Image(
                bitmap = poster,
                contentDescription = "Campsite poster",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(AppIcons.AddPhoto, contentDescription = null, tint = CampPrimary, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(4.dp))
                Text("Tap to add a photo", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = CampText)
                Text("Shown on your campsite's card", fontSize = 12.sp, color = CampSubtleText)
            }
        }
    }
}
