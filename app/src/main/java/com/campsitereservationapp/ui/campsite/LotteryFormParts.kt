package com.campsitereservationapp.ui.campsite

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campsitereservationapp.ui.theme.CampPrimary
import com.campsitereservationapp.ui.theme.CampPrimaryDark
import com.campsitereservationapp.ui.theme.CampRed
import com.campsitereservationapp.ui.theme.CampSubtleText
import com.campsitereservationapp.ui.theme.CampTertiary
import com.campsitereservationapp.ui.theme.CampText
import com.campsitereservationapp.ui.theme.CampWhite

/*
 * Shared pieces of the form screens in this package: create and edit lottery
 * (OwnerLotteryDetailsScreen, EditLotteryScreen), the two campsite choosers, and
 * Edit Campsite.
 *
 * Purpose: gives these screens the same rounded cards, icon headings,
 * white input boxes and error list, instead of each drawing default Material
 * fields.
 *
 * Design rationale: kept in the campsite package and internal, since only
 * these form screens use them. Colours come from ui/theme.
 *
 * Outstanding issues: none.
 */

/**
 * A rounded grey card with an icon and heading at the top, holding one part of the form.
 *
 * @param title the heading, e.g. "Registration dates"
 * @param icon the icon in front of the heading, e.g. [com.campsitereservationapp.ui.components.AppIcons.Dates]
 * @param modifier extra layout options
 * @param contentPadding horizontal padding inside the card; date pickers pass 0.dp so they keep
 * the full width they need
 * @param content the fields inside the card
 */
@Composable
internal fun LotterySection(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(icon, contentDescription = null, tint = CampPrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CampPrimaryDark)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(modifier = Modifier.padding(horizontal = contentPadding), content = content)
        }
    }
}

/**
 * A date range picker sitting on its card, on the same grey as its card.
 * Full width, because the picker draws days at a fixed size and anything
 * narrower cuts off the last weekday column.
 *
 * @param state the picker's selected range
 */
@Composable
internal fun LotteryDateRangePicker(state: DateRangePickerState) {
    DateRangePicker(
        state = state,
        colors = DatePickerDefaults.colors(containerColor = CampTertiary),
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp),
    )
}

/**
 * A labelled white number box, such as the winner count.
 *
 * @param label text above the box
 * @param value what is typed in
 * @param onValueChange called with the new text
 * @param placeholder grey hint shown while empty
 * @param modifier extra layout options
 */
@Composable
internal fun LotteryNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) = FormTextField(label, value, onValueChange, placeholder, modifier, keyboardType = KeyboardType.Number)

/**
 * A labelled white text box for the campsite and lottery forms.
 *
 * @param label text above the box
 * @param value what is typed in
 * @param onValueChange called with the new text
 * @param placeholder grey hint shown while empty
 * @param modifier extra layout options
 * @param minLines more than 1 makes a taller box for longer text, such as rules
 * @param keyboardType which keyboard opens, e.g. numbers only
 */
@Composable
internal fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(modifier = modifier) {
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
 * Red messages under the form, one per line. Draws nothing when the list is empty.
 *
 * @param messages the messages to show
 */
@Composable
internal fun LotteryErrors(messages: List<String>) {
    if (messages.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        messages.forEach { message ->
            Text(
                text = message,
                color = CampRed,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

/**
 * A small grey hint line, for notes such as "Loading...".
 *
 * @param text the hint
 */
@Composable
internal fun LotteryHint(text: String) {
    Text(text, fontSize = 14.sp, color = CampSubtleText)
}
