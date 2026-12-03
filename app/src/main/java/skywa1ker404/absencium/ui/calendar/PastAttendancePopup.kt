package skywa1ker404.absencium.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.domain.planPastAttendance
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.DatePickerPopup
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.PopupBody
import skywa1ker404.absencium.ui.components.PopupShell

/**
 * Past attendance: pick a date and say how many days you were present since then; the earlier days with lectures are filled
 * backwards from yesterday using the weekly timetable. The preview says exactly what will be saved, and Undo takes it all back.
 */
@Composable
fun PastAttendancePopup(
    data: CalendarData,
    today: LocalDate,
    viewModel: CalendarViewModel,
    onDismiss: () -> Unit,
) {
    var sinceIso by rememberSaveable { mutableStateOf(today.minusDays(14).toString()) }
    var countText by rememberSaveable { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    val since = LocalDate.parse(sinceIso)
    if (picking) {
        DatePickerPopup(initial = since, onPicked = { sinceIso = it.toString() }, onDismiss = { picking = false }, title = "Since which day?")
        return
    }
    val count = countText.toIntOrNull()
    val plan = if (count != null) data.planPastAttendance(since, count, today) else null
    PopupShell(onDismissRequest = onDismiss, dismissOnOutsideTap = true) {
        PopupBody(title = "Past attendance", onClose = onDismiss) {
            HintText("Say how many days you were present since a date. Earlier days with lectures are filled backwards from yesterday using your timetable.")
            PillButton(text = "Since ${since.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy"))}", tonal = true, onClick = { picking = true }, modifier = Modifier.fillMaxWidth())
            AppTextField(
                value = countText,
                onValueChange = { countText = it.filter(Char::isDigit).take(3) },
                placeholder = { Text("Days present") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            when {
                plan == null -> HintText("Type the number of days you were present.")
                plan.lectureDays == 0 -> HintText("No lecture days between that date and yesterday. Check the timetable and the date.")
                else -> {
                    val extra = if (count != null && count > plan.lectureDays) " You typed more days than there were lectures, so every day is Present." else ""
                    HintText(
                        "${plan.lectureDays} lecture days. ${plan.present} will be Present (the latest ones), ${plan.absent} Absent." +
                            (if (plan.kept > 0) " ${plan.kept} already marked, kept." else "") + extra,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton(text = "Cancel", tonal = true, onClick = onDismiss, modifier = Modifier.weight(1f))
                PillButton(
                    text = "Fill",
                    enabled = plan != null && plan.days.isNotEmpty(),
                    onClick = {
                        if (plan != null) viewModel.fillPast(plan)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
