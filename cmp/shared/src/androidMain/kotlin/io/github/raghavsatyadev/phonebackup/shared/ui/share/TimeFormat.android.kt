package io.github.raghavsatyadev.phonebackup.shared.ui.share

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun isSystem24HourFormat(): Boolean = DateFormat.is24HourFormat(LocalContext.current)
