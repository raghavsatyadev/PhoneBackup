package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.runtime.Composable

/** True when the host OS / user prefers 24-hour time. */
@Composable internal expect fun isSystem24HourFormat(): Boolean
