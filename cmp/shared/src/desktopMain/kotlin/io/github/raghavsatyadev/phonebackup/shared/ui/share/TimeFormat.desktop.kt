package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.runtime.Composable
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal actual fun isSystem24HourFormat(): Boolean {
  val pattern =
    DateTimeFormatterBuilder.getLocalizedDateTimePattern(null, FormatStyle.SHORT, IsoChronology.INSTANCE, Locale.getDefault())
  return 'H' in pattern
}
