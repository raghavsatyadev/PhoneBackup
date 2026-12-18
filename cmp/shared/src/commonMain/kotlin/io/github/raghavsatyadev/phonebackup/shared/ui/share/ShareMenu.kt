package io.github.raghavsatyadev.phonebackup.shared.ui.share

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.components.OverflowMenu
import io.github.raghavsatyadev.appkit.components.OverflowMenuItem
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_more
import io.github.raghavsatyadev.phonebackup.shared.resources.action_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_settings
import io.github.raghavsatyadev.phonebackup.shared.resources.send_to
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Ends the share bar. With more than one paired PC and photos picked, a three-dot menu chooses which PC gets them
 * (locked while an upload runs) and holds Settings; otherwise Settings stands alone.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShareMenu(state: ShareUiState, onEvent: (ShareEvent) -> Unit, onOpenSettings: () -> Unit) {
  val settings = stringResource(Res.string.action_settings)
  val settingsIcon = painterResource(Res.drawable.ic_settings)
  if (state.showPcPicker && state.pcs.size > 1) {
    val sendTo = stringResource(Res.string.send_to)
    OverflowMenu(
      label = stringResource(Res.string.action_more),
      items =
        state.pcs.map { pc ->
          OverflowMenuItem(
            label = sendTo + " " + pc.label,
            enabled = !state.isUploading,
            selected = pc.localId == state.activePc,
          ) {
            onEvent(ShareEvent.SelectPc(pc.localId))
          }
        } + OverflowMenuItem(settings, settingsIcon, startsGroup = true, onClick = onOpenSettings),
    )
  } else {
    IconTooltip(settings) {
      IconButton(onClick = onOpenSettings, shapes = IconButtonDefaults.shapes()) { Icon(settingsIcon, settings) }
    }
  }
}
