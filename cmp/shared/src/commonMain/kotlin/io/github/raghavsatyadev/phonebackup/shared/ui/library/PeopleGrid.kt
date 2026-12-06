@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.phonebackup.shared.ui.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryClient
import io.github.raghavsatyadev.phonebackup.shared.data.GalleryPerson
import io.github.raghavsatyadev.phonebackup.shared.data.ServerConfig
import io.github.raghavsatyadev.phonebackup.shared.resources.Res
import io.github.raghavsatyadev.phonebackup.shared.resources.action_cancel
import io.github.raghavsatyadev.phonebackup.shared.resources.action_rename
import io.github.raghavsatyadev.phonebackup.shared.resources.action_save
import io.github.raghavsatyadev.phonebackup.shared.resources.bucket_count
import io.github.raghavsatyadev.phonebackup.shared.resources.ic_edit
import io.github.raghavsatyadev.phonebackup.shared.resources.people_empty
import io.github.raghavsatyadev.phonebackup.shared.resources.people_indexing
import io.github.raghavsatyadev.phonebackup.shared.resources.person_empty
import io.github.raghavsatyadev.phonebackup.shared.resources.person_unnamed
import io.github.raghavsatyadev.phonebackup.shared.resources.rename_failed
import io.github.raghavsatyadev.phonebackup.shared.resources.rename_person_hint
import io.github.raghavsatyadev.phonebackup.shared.resources.rename_person_label
import io.github.raghavsatyadev.phonebackup.shared.resources.rename_person_title
import io.github.raghavsatyadev.phonebackup.shared.ui.IconTooltip
import io.github.raghavsatyadev.phonebackup.shared.ui.PreviewTheme
import io.github.raghavsatyadev.phonebackup.shared.ui.previewLibraryState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Grid of recognised people with circular face avatars and optional background scan banner. */
@Composable
fun PeopleGrid(
  state: LibraryUiState,
  onOpenPerson: (Long, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier.fillMaxSize()) {
    if (state.facesScanning && state.facesTotal > 0) {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        Row(
          Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          LoadingIndicator(Modifier.size(22.dp))
          Text(
            stringResource(Res.string.people_indexing, state.facesScanned, state.facesTotal),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }
    if (state.people.isEmpty()) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          stringResource(Res.string.people_empty),
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.widthIn(max = 420.dp).padding(32.dp),
        )
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 132.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(state.people, key = { it.id }) { person ->
          PersonCard(state.config, person) { onOpenPerson(person.id, person.name) }
        }
      }
    }
  }
}

@Preview(name = "People Grid - Light", showBackground = true, widthDp = 412, heightDp = 720)
@Composable
private fun PeopleGridLightPreview() {
  PreviewTheme(dark = false) {
    PeopleGrid(state = previewLibraryState(view = LibraryView.People), onOpenPerson = { _, _ -> })
  }
}

@Preview(
  name = "People Grid - Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 720,
  uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun PeopleGridDarkPreview() {
  PreviewTheme(dark = true) {
    PeopleGrid(
      state = previewLibraryState(view = LibraryView.People, facesScanning = true),
      onOpenPerson = { _, _ -> },
    )
  }
}

@Preview(name = "People Grid - Empty", showBackground = true, widthDp = 412, heightDp = 500)
@Composable
private fun PeopleGridEmptyPreview() {
  PreviewTheme(dark = false) {
    PeopleGrid(state = previewLibraryState(view = LibraryView.People, empty = true), onOpenPerson = { _, _ -> })
  }
}

@Composable
private fun PersonCard(config: ServerConfig, person: GalleryPerson, onClick: () -> Unit) {
  val interactionSource = remember { MutableInteractionSource() }
  val hovered by interactionSource.collectIsHoveredAsState()
  val containerColor by
    animateColorAsState(
      targetValue =
        if (hovered) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainerLow,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "personHover",
    )
  val label = person.name.ifBlank { stringResource(Res.string.person_unnamed) }
  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    shape = MaterialTheme.shapes.large,
    color = containerColor,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    modifier = Modifier.hoverable(interactionSource),
  ) {
    Column(
      Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      FaceAvatar(config = config, faceId = person.face, contentDescription = label, modifier = Modifier.size(96.dp))
      Spacer(Modifier.height(10.dp))
      Text(
        label,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
      Text(
        pluralStringResource(Res.plurals.bucket_count, person.photos, person.photos),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/** Circular face crop fetched from `/api/gallery/face?id=<faceId>`. */
@Composable
fun FaceAvatar(
  config: ServerConfig,
  faceId: Long,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  AsyncImage(
    model = GalleryClient.faceUrl(config, faceId),
    contentDescription = contentDescription,
    contentScale = ContentScale.Crop,
    modifier = modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
  )
}

/** Dialog to name or rename a person; matching another person's name merges them on the PC. */
@Composable
fun RenamePersonDialog(
  initialName: String,
  saving: Boolean,
  error: String?,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var text by rememberSaveable(initialName) { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = { if (!saving) onDismiss() },
    title = { Text(stringResource(Res.string.rename_person_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text(stringResource(Res.string.rename_person_label)) },
          singleLine = true,
          enabled = !saving,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          stringResource(Res.string.rename_person_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (error != null) {
          Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(text.trim()) },
        enabled = !saving,
        shapes = ButtonDefaults.shapes(),
      ) {
        Text(stringResource(Res.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !saving) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )
}

@Preview(name = "Rename Person Dialog", showBackground = true)
@Composable
private fun RenamePersonDialogPreview() {
  PreviewTheme(dark = false) {
    RenamePersonDialog(initialName = "Aarav", saving = false, error = null, onDismiss = {}, onSave = {})
  }
}

/** Every photo containing one person, with a Rename action that also supports merging by name. */
@Composable
fun PersonRoute(
  library: LibraryViewModel,
  initialId: Long,
  initialName: String,
  onBack: () -> Unit,
  onOpenTag: (String) -> Unit,
  onOpenPerson: (Long, String) -> Unit,
) {
  val state by library.state.collectAsStateWithLifecycle()
  var personId by rememberSaveable(initialId) { mutableLongStateOf(initialId) }
  var renaming by rememberSaveable { mutableStateOf(false) }
  var saving by remember { mutableStateOf(false) }
  var renameError by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()

  val livePerson = state.people.firstOrNull { it.id == personId }
  val currentName = livePerson?.name ?: initialName
  val title = currentName.ifBlank { stringResource(Res.string.person_unnamed) }
  val failedPrefix = stringResource(Res.string.rename_failed, "")

  PhotoSetRoute(
    library = library,
    title = title,
    empty = stringResource(Res.string.person_empty),
    filter = remember(personId) { { photo -> personId in photo.people } },
    onBack = onBack,
    onOpenTag = onOpenTag,
    onOpenPerson = onOpenPerson,
    actions = {
      val renameLabel = stringResource(Res.string.action_rename)
      IconTooltip(renameLabel) {
        IconButton(
          onClick = {
            renameError = null
            renaming = true
          },
          shapes = IconButtonDefaults.shapes(),
        ) {
          Icon(painterResource(Res.drawable.ic_edit), renameLabel)
        }
      }
    },
  )

  if (renaming) {
    RenamePersonDialog(
      initialName = currentName,
      saving = saving,
      error = renameError,
      onDismiss = { renaming = false },
      onSave = { newName ->
        saving = true
        renameError = null
        scope.launch {
          try {
            personId = library.renamePerson(personId, newName)
            renaming = false
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            renameError = failedPrefix + (e.message ?: e.toString())
          } finally {
            saving = false
          }
        }
      },
    )
  }
}
