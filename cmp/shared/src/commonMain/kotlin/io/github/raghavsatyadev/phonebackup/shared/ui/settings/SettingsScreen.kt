@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.raghavsatyadev.phonebackup.shared.nav.NEW_SERVER_CONTAINER_KEY
import io.github.raghavsatyadev.phonebackup.shared.nav.NewServerCorner
import io.github.raghavsatyadev.phonebackup.shared.nav.serverContainerKey
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_add_by_address
import io.github.raghavsatyadev.phonebackup.shared.resources.action_back
import io.github.raghavsatyadev.phonebackup.shared.resources.action_discard
import io.github.raghavsatyadev.phonebackup.shared.resources.action_hide_token
import io.github.raghavsatyadev.phonebackup.shared.resources.action_keep_editing
import io.github.raghavsatyadev.phonebackup.shared.resources.action_pair
import io.github.raghavsatyadev.phonebackup.shared.resources.action_show_token
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_computer
import io.github.raghavsatyadev.phonebackup.shared.resources.name_label
import io.github.raghavsatyadev.phonebackup.shared.resources.action_save
import io.github.raghavsatyadev.phonebackup.shared.resources.action_test
import io.github.raghavsatyadev.phonebackup.shared.resources.address_label
import io.github.raghavsatyadev.phonebackup.shared.resources.address_placeholder
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_arrow_back
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_check_circle
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_error
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_key
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_wifi
import io.github.raghavsatyadev.phonebackup.shared.resources.saved
import io.github.raghavsatyadev.phonebackup.shared.resources.settings_discard_body
import io.github.raghavsatyadev.phonebackup.shared.resources.settings_discard_title
import io.github.raghavsatyadev.phonebackup.shared.resources.settings_intro
import io.github.raghavsatyadev.phonebackup.shared.resources.settings_title
import io.github.raghavsatyadev.phonebackup.shared.resources.test_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.test_ok
import io.github.raghavsatyadev.phonebackup.shared.resources.test_running
import io.github.raghavsatyadev.phonebackup.shared.resources.token_label
import io.github.raghavsatyadev.phonebackup.shared.ui.theme.DelayedLoadingIndicator
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsRoute(
  viewModel: SettingsViewModel,
  isNew: Boolean,
  onBack: () -> Unit,
  onPair: (address: String, name: String) -> Unit,
  localId: String? = null,
  extra: @Composable () -> Unit = {},
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  SettingsContent(
    state = state,
    isNew = isNew,
    localId = localId,
    onEvent = viewModel::onEvent,
    onBack = onBack,
    onPair = {
      val saved = viewModel.save()
      onPair(saved.address, saved.label)
    },
    extra = extra,
  )
}

/** Stateless PC add/edit form with connection test result and optional [extra] desktop section. */
@Composable
fun SettingsContent(
  state: SettingsUiState,
  isNew: Boolean,
  onEvent: (SettingsEvent) -> Unit,
  onBack: () -> Unit,
  onPair: () -> Unit,
  modifier: Modifier = Modifier,
  localId: String? = null,
  /** More settings under the form (the desktop app's photo folder). */
  extra: @Composable () -> Unit = {},
) {
  val hasUnsavedChanges =
    !state.saved && (!isNew || state.name.isNotBlank() || state.address.isNotBlank() || state.token.isNotBlank())
  var confirmDiscard by rememberSaveable { mutableStateOf(false) }
  var showToken by rememberSaveable { mutableStateOf(false) }

  val handleBack: () -> Unit = {
    if (hasUnsavedChanges) confirmDiscard = true else onBack()
  }
  val backState = rememberNavigationEventState(NavigationEventInfo.None)
  NavigationBackHandler(
    state = backState,
    isBackEnabled = hasUnsavedChanges,
    onBackCompleted = { confirmDiscard = true },
  )

  if (confirmDiscard) {
    AlertDialog(
      onDismissRequest = { confirmDiscard = false },
      title = { Text(stringResource(Res.string.settings_discard_title)) },
      text = { Text(stringResource(Res.string.settings_discard_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            confirmDiscard = false
            onBack()
          },
        ) {
          Text(stringResource(Res.string.action_discard), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDiscard = false }) {
          Text(stringResource(Res.string.action_keep_editing))
        }
      },
    )
  }

  val containerKey = if (isNew) NEW_SERVER_CONTAINER_KEY else localId?.let(::serverContainerKey)
  val sharedMod =
    when {
      containerKey == null -> Modifier
      // A new PC's form grows out of the add-by-address FAB, so it starts from the FAB's corner.
      isNew ->
        Modifier.sharedContainer(
          containerKey,
          fullScreen = true,
          cardCorner = NewServerCorner,
          backdrop = MaterialTheme.colorScheme.background,
        )
      else ->
        Modifier.sharedContainer(
          containerKey,
          fullScreen = true,
          backdrop = MaterialTheme.colorScheme.background,
        )
    }
  Scaffold(
    modifier = modifier.then(sharedMod).imePadding(),
    topBar = {
      TopAppBar(
        title = { Text(stringResource(if (isNew) Res.string.action_add_by_address else Res.string.settings_title)) },
        navigationIcon = {
          val backLabel = stringResource(Res.string.action_back)
          IconTooltip(backLabel) {
            IconButton(onClick = handleBack, shapes = IconButtonDefaults.shapes()) {
              Icon(painterResource(Res.drawable.ic_arrow_back), backLabel)
            }
          }
        },
      )
    },
  ) { padding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        stringResource(Res.string.settings_intro),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedTextField(
        value = state.name,
        onValueChange = { onEvent(SettingsEvent.NameChanged(it)) },
        label = { Text(stringResource(Res.string.name_label)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_computer), null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = state.address,
        onValueChange = { onEvent(SettingsEvent.AddressChanged(it)) },
        label = { Text(stringResource(Res.string.address_label)) },
        placeholder = { Text(stringResource(Res.string.address_placeholder)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_wifi), null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = state.token,
        onValueChange = { onEvent(SettingsEvent.TokenChanged(it)) },
        label = { Text(stringResource(Res.string.token_label)) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_key), null) },
        trailingIcon = {
          TextButton(onClick = { showToken = !showToken }) {
            Text(stringResource(if (showToken) Res.string.action_hide_token else Res.string.action_show_token))
          }
        },
        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
      )
      val height = ButtonDefaults.MediumContainerHeight
      Button(
        onClick = onPair,
        enabled = state.address.isNotBlank(),
        shapes = ButtonDefaults.shapesFor(height),
        contentPadding = ButtonDefaults.contentPaddingFor(height),
        modifier = Modifier.fillMaxWidth().heightIn(min = height),
      ) {
        Icon(painterResource(Res.drawable.ic_key), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(stringResource(Res.string.action_pair), style = ButtonDefaults.textStyleFor(height))
      }
      OutlinedButton(
        onClick = { onEvent(SettingsEvent.Test) },
        enabled = state.address.isNotBlank() && state.token.isNotBlank() && state.test != TestResult.Running,
        shapes = ButtonDefaults.shapesFor(height),
        contentPadding = ButtonDefaults.contentPaddingFor(height),
        modifier = Modifier.fillMaxWidth().heightIn(min = height),
      ) {
        Icon(painterResource(Res.drawable.ic_wifi), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(stringResource(Res.string.action_test), style = ButtonDefaults.textStyleFor(height))
      }
      OutlinedButton(
        onClick = { onEvent(SettingsEvent.Save) },
        // Without an address there is no PC to save.
        enabled = !state.saved && state.address.isNotBlank(),
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth(),
      ) {
        if (state.saved) {
          Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(ButtonDefaults.IconSize))
          Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(stringResource(if (state.saved) Res.string.saved else Res.string.action_save))
      }
      TestResultView(state.test)
      extra()
    }
  }
}

private fun previewSettingsState(test: TestResult? = null, saved: Boolean = true) =
  SettingsUiState(
    name = "Living Room PC",
    address = "192.168.1.20",
    token = "pb_live_49a2f8b1c",
    saved = saved,
    test = test,
  )

@Preview(name = "Add PC - Light", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsNewLightPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(state = SettingsUiState(saved = false), isNew = true, onEvent = {}, onBack = {}, onPair = {})
  }
}

@Preview(
  name = "Add PC - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 891,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SettingsNewDarkPreview() {
  PreviewTheme(dark = true) {
    SettingsContent(state = SettingsUiState(saved = false), isNew = true, onEvent = {}, onBack = {}, onPair = {})
  }
}

@Preview(name = "Test OK", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsTestOkPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Ok("Raghav-PC", "D:\\PhoneBackup\\Photos")),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
    )
  }
}

@Preview(name = "Test Failed", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsTestFailedPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Failed("HTTP 401: invalid upload token"), saved = false),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
    )
  }
}

@Preview(name = "Test Running", showBackground = true, widthDp = 412, heightDp = 891)
@Composable
private fun SettingsTestRunningPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Running),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
    )
  }
}

@Preview(name = "Desktop Edit + Folder Card", showBackground = true, widthDp = 720, heightDp = 960)
@Composable
private fun SettingsDesktopWithFolderPreview() {
  PreviewTheme(dark = false) {
    SettingsContent(
      state = previewSettingsState(test = TestResult.Ok("Raghav-PC", "D:\\PhoneBackup\\Photos")),
      isNew = false,
      onEvent = {},
      onBack = {},
      onPair = {},
      extra = {
        FolderCardContent(
          state =
            FolderUiState(
              current = "D:\\PhoneBackup\\Photos",
              canChange = true,
              draft = "E:\\Archive\\PhonePhotos",
              message = FolderMessage.Changed("D:\\PhoneBackup\\Photos"),
            ),
          onEvent = {},
        )
      },
    )
  }
}

@Composable
private fun TestResultView(test: TestResult?) {
  val motion = MaterialTheme.motionScheme
  val fadeInSpec = motion.defaultEffectsSpec<Float>()
  val scaleSpec = motion.defaultSpatialSpec<Float>()
  val fadeOutSpec = motion.fastEffectsSpec<Float>()
  AnimatedContent(
    targetState = test,
    transitionSpec = {
      (fadeIn(fadeInSpec) + scaleIn(scaleSpec, initialScale = 0.96f)) togetherWith fadeOut(fadeOutSpec)
    },
    contentKey = { it?.let { r -> r::class } },
    label = "test-result",
  ) { t ->
    val c = MaterialTheme.colorScheme
    when (t) {
      null -> Box(Modifier.fillMaxWidth())
      TestResult.Running ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          DelayedLoadingIndicator(Modifier.size(40.dp))
          Text(stringResource(Res.string.test_running), style = MaterialTheme.typography.bodyLarge)
        }
      is TestResult.Ok ->
        ResultCard(Res.drawable.ic_check_circle, stringResource(Res.string.test_ok, t.host, t.folder), c.primaryContainer, c.onPrimaryContainer)
      is TestResult.Failed ->
        ResultCard(Res.drawable.ic_error, stringResource(Res.string.test_failed, t.reason), c.errorContainer, c.onErrorContainer)
    }
  }
}

@Composable
private fun ResultCard(icon: DrawableResource, text: String, container: Color, content: Color) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Icon(painterResource(icon), null)
      Text(text, style = MaterialTheme.typography.bodyMedium)
    }
  }
}
