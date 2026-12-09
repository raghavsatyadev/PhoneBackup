package io.github.raghavsatyadev.phonebackup.shared.nav

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable

/**
 * A shared content state that follows a predictive-back swipe. Navigation 3 1.3 (Android) runs
 * predictive back as a deferred transition, and by default (FollowContainer) a shared element only
 * copies the scene's own scale and offset, so the grow/shrink screens sat frozen until release.
 * Android uses SeekToTarget to move the bounds with the gesture's progress; desktop has no deferred
 * transitions (CMP 1.13) and keeps the plain state.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal expect fun SharedTransitionScope.rememberSeekableSharedContentState(
  key: Any,
): SharedTransitionScope.SharedContentState
