package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_cancel
import io.github.raghavsatyadev.phonebackup.shared.resources.action_next
import io.github.raghavsatyadev.phonebackup.shared.resources.action_ok
import io.github.raghavsatyadev.phonebackup.shared.resources.date_dialog_title
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** Date picker, then time picker. Material3 pickers work in UTC millis, so convert at the edges. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun DateTimeDialog(initial: LocalDateTime, onDismiss: () -> Unit, onConfirm: (LocalDateTime) -> Unit) {
  // U3: rememberSaveable keeps the selected date & step across configuration changes / rotation.
  var pickedDateIso by rememberSaveable { mutableStateOf<String?>(null) }
  val date = pickedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
  val use24Hour = isSystem24HourFormat()
  if (date == null) {
    val dateState =
      rememberDatePickerState(
        initialSelectedDateMillis = initial.date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
      )
    DatePickerDialog(
      onDismissRequest = onDismiss,
      confirmButton = {
        TextButton(
          onClick = {
            val millis = dateState.selectedDateMillis ?: return@TextButton
            pickedDateIso = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date.toString()
          },
          enabled = dateState.selectedDateMillis != null,
        ) {
          Text(stringResource(Res.string.action_next))
        }
      },
      dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    ) {
      DatePicker(state = dateState, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
  } else {
    val timeState = rememberTimePickerState(initial.hour, initial.minute, is24Hour = use24Hour)
    AlertDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
      properties = DialogProperties(usePlatformDefaultWidth = false),
      onDismissRequest = onDismiss,
      title = { Text(stringResource(Res.string.date_dialog_title)) },
      text = {
        // U3: use compact TimeInput on short screens (landscape) and allow scrolling so buttons stay reachable.
        BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (this@BoxWithConstraints.maxHeight < 360.dp) {
              TimeInput(state = timeState)
            } else {
              TimePicker(state = timeState)
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = { onConfirm(LocalDateTime(date, LocalTime(timeState.hour, timeState.minute, initial.second))) }
        ) {
          Text(stringResource(Res.string.action_ok))
        }
      },
      dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
  }
}

@Preview(name = "Date Picker Dialog", showBackground = true, widthDp = 420, heightDp = 620)
@Composable
private fun ShareDateTimeDialogPreview() {
  PreviewTheme(dark = false) {
    DateTimeDialog(initial = LocalDateTime(2026, 11, 8, 19, 42), onDismiss = {}, onConfirm = {})
  }
}

/** "2024-05-01 14:30" — fixed format so it reads the same everywhere. */
fun LocalDateTime.display(): String {
  fun Int.two() = toString().padStart(2, '0')
  return "$year-${month.ordinal.plus(1).two()}-${day.two()} ${hour.two()}:${minute.two()}"
}
