package com.example.vault.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vault.VaultCrypto
import com.example.vault.VaultFileItem
import com.example.vault.VaultSectionIcon
import com.example.vault.VaultSortField
import com.example.vault.VaultSortOrder
import com.example.vault.VaultUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultSectionScreen(
  uiState: VaultUiState,
  loadThumbnail: suspend (VaultFileItem) -> ByteArray?,
  onBack: () -> Unit,
  onLock: () -> Unit,
  onSearchChange: (String) -> Unit,
  onSortChange: (VaultSortField, VaultSortOrder) -> Unit,
  onImportUris: (List<Uri>) -> Unit,
  onNewNote: () -> Unit,
  onOpenFile: (VaultFileItem) -> Unit,
  onToggleSelect: (String) -> Unit,
  onSelectAll: () -> Unit,
  onClearSelection: () -> Unit,
  onRenameFile: (VaultFileItem, String) -> Unit,
  onDeleteFiles: (Set<String>) -> Unit,
  onMoveFiles: (Set<String>, String) -> Unit,
  onExportFile: (VaultFileItem, Uri) -> Unit,
  onDismissBanners: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val section = uiState.activeSection ?: return
  val items = uiState.filteredAndSortedFiles(section.id)

  var showSortMenu by remember { mutableStateOf(false) }
  var showAddMenu by remember { mutableStateOf(false) }
  var renamingItem by remember { mutableStateOf<VaultFileItem?>(null) }
  var pendingDeleteIds by remember { mutableStateOf<Set<String>?>(null) }
  var pendingMoveIds by remember { mutableStateOf<Set<String>?>(null) }
  var pendingExportItem by remember { mutableStateOf<VaultFileItem?>(null) }

  // Zero-permission Photo Picker (multi-select) for Photos & Videos
  val visualMediaPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
      if (uris.isNotEmpty()) onImportUris(uris)
    }

  // Zero-permission Storage Access Framework (multi-select) for Documents, Audio & Other files
  val documentPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      if (uris.isNotEmpty()) onImportUris(uris)
    }

  // Zero-permission SAF export destination picker
  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      val item = pendingExportItem
      pendingExportItem = null
      if (uri != null && item != null) {
        onExportFile(item, uri)
      }
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_section_screen"),
  ) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
      // Top Navigation or Multi-Select Action Bar
      if (uiState.isMultiSelectActive) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(VaultPalette.SurfaceElevated)
              .border(1.dp, VaultPalette.Accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
              .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClearSelection) {
              Icon(Icons.Default.Close, contentDescription = "Cancel selection", tint = VaultPalette.TextPrimary)
            }
            Text(
              text = "${uiState.selectedFileIds.size} selected",
              color = VaultPalette.TextPrimary,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onSelectAll) {
              Text("All", color = VaultPalette.Secondary, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = { pendingMoveIds = uiState.selectedFileIds }) {
              Icon(VaultIcons.MoveFolder, contentDescription = "Move selected", tint = VaultPalette.TextPrimary)
            }
            IconButton(onClick = { pendingDeleteIds = uiState.selectedFileIds }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete selected", tint = VaultPalette.Danger)
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("vault_section_back")) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to sections",
                tint = VaultPalette.TextPrimary,
              )
            }
            Column {
              Text(
                text = section.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = VaultPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${items.size} encrypted item${if (items.size == 1) "" else "s"}",
                fontSize = 12.sp,
                color = VaultPalette.TextSecondary,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
              IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("vault_sort_button")) {
                Icon(VaultIcons.Sort, contentDescription = "Sort files", tint = VaultPalette.TextPrimary)
              }
              DropdownMenu(
                expanded = showSortMenu,
                onDismissRequest = { showSortMenu = false },
                containerColor = VaultPalette.SurfaceElevated,
              ) {
                VaultSortField.entries.forEach { field ->
                  val isActive = uiState.sortField == field
                  DropdownMenuItem(
                    text = {
                      val dir =
                        if (isActive) {
                          if (uiState.sortOrder == VaultSortOrder.ASC) " (Asc)" else " (Desc)"
                        } else {
                          ""
                        }
                      Text(
                        "Sort by ${field.label}$dir",
                        color = if (isActive) VaultPalette.Accent else VaultPalette.TextPrimary,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                      )
                    },
                    onClick = {
                      val nextOrder =
                        if (isActive) {
                          if (uiState.sortOrder == VaultSortOrder.ASC) VaultSortOrder.DESC else VaultSortOrder.ASC
                        } else {
                          VaultSortOrder.DESC
                        }
                      onSortChange(field, nextOrder)
                      showSortMenu = false
                    },
                  )
                }
              }
            }
            IconButton(onClick = onLock) {
              Icon(Icons.Default.Lock, contentDescription = "Lock Vault", tint = VaultPalette.Accent)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      VaultBannerStrip(
        statusMessage = uiState.statusMessage,
        errorMessage = uiState.errorMessage,
        onDismiss = onDismissBanners,
      )

      // Live Encryption / Export Progress Indicator
      uiState.progress?.let { prog ->
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(bottom = 10.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(VaultPalette.Surface)
              .border(1.dp, VaultPalette.Border, RoundedCornerShape(10.dp))
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(prog.label, color = VaultPalette.TextPrimary, fontSize = 13.sp)
            Text("${prog.current}/${prog.total}", color = VaultPalette.Accent, fontSize = 12.sp)
          }
          LinearProgressIndicator(
            progress = { prog.fraction },
            color = VaultPalette.Accent,
            trackColor = VaultPalette.SurfaceElevated,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
          )
        }
      }

      // Section Search Box
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search in ${section.name}...", color = VaultPalette.TextMuted, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VaultPalette.TextSecondary) },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search", tint = VaultPalette.TextSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = vaultTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("vault_section_search"),
      )

      Spacer(modifier = Modifier.height(12.dp))

      if (items.isEmpty()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = VaultIcons.forSection(section.iconType),
              contentDescription = null,
              tint = VaultPalette.TextMuted,
              modifier = Modifier.size(44.dp),
            )
            Text(
              text = if (uiState.searchQuery.isNotBlank()) "No matching items" else "No files in ${section.name} yet",
              color = VaultPalette.TextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text =
                if (section.iconType == VaultSectionIcon.NOTES) {
                  "Tap + to write an encrypted note."
                } else {
                  "Tap + to import & encrypt files."
                },
              color = VaultPalette.TextSecondary,
              fontSize = 13.sp,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 88.dp),
        ) {
          items(items, key = { it.id }) { item ->
            val isSelected = item.id in uiState.selectedFileIds
            VaultFileRowCard(
              item = item,
              isSelected = isSelected,
              loadThumbnail = loadThumbnail,
              onClick = {
                if (uiState.isMultiSelectActive) {
                  onToggleSelect(item.id)
                } else {
                  onOpenFile(item)
                }
              },
              onLongClick = { onToggleSelect(item.id) },
              onRename = { renamingItem = item },
              onMove = { pendingMoveIds = setOf(item.id) },
              onExport = {
                pendingExportItem = item
                exportLauncher.launch(item.name)
              },
              onDelete = { pendingDeleteIds = setOf(item.id) },
            )
          }
        }
      }
    }

    // Add Files / New Note FAB
    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)) {
      FloatingActionButton(
        onClick = {
          when (section.iconType) {
            VaultSectionIcon.PHOTOS ->
              visualMediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            VaultSectionIcon.VIDEOS ->
              visualMediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
              )
            VaultSectionIcon.NOTES -> onNewNote()
            VaultSectionIcon.AUDIO -> documentPicker.launch(arrayOf("audio/*"))
            VaultSectionIcon.DOCUMENTS ->
              documentPicker.launch(arrayOf("application/pdf", "text/*", "application/*"))
            else -> showAddMenu = true
          }
        },
        containerColor = VaultPalette.Accent,
        contentColor = VaultPalette.Background,
        modifier = Modifier.testTag("vault_add_file_fab"),
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add to ${section.name}")
      }

      DropdownMenu(
        expanded = showAddMenu,
        onDismissRequest = { showAddMenu = false },
        containerColor = VaultPalette.SurfaceElevated,
      ) {
        DropdownMenuItem(
          text = { Text("Import Photos / Videos", color = VaultPalette.TextPrimary) },
          onClick = {
            showAddMenu = false
            visualMediaPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
          },
        )
        DropdownMenuItem(
          text = { Text("Import Files / Audio / PDF", color = VaultPalette.TextPrimary) },
          onClick = {
            showAddMenu = false
            documentPicker.launch(arrayOf("*/*"))
          },
        )
        DropdownMenuItem(
          text = { Text("Write Encrypted Note", color = VaultPalette.TextPrimary) },
          onClick = {
            showAddMenu = false
            onNewNote()
          },
        )
      }
    }
  }

  renamingItem?.let { item ->
    var nextName by remember(item.id) { mutableStateOf(item.name) }
    AlertDialog(
      onDismissRequest = { renamingItem = null },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Rename File", fontWeight = FontWeight.SemiBold) },
      text = {
        OutlinedTextField(
          value = nextName,
          onValueChange = { nextName = it.take(120) },
          label = { Text("File name") },
          singleLine = true,
          colors = vaultTextFieldColors(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (nextName.isNotBlank()) {
              onRenameFile(item, nextName)
              renamingItem = null
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
        ) {
          Text("Save", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { renamingItem = null }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }

  pendingMoveIds?.let { ids ->
    val targets = uiState.sections.sortedBy { it.order }.filter { it.id != section.id }
    AlertDialog(
      onDismissRequest = { pendingMoveIds = null },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Move ${ids.size} item${if (ids.size == 1) "" else "s"} to...", fontWeight = FontWeight.SemiBold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          targets.forEach { target ->
            TextButton(
              onClick = {
                onMoveFiles(ids, target.id)
                pendingMoveIds = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(VaultIcons.forSection(target.iconType), contentDescription = null, tint = VaultPalette.Accent, modifier = Modifier.size(18.dp))
                Text(target.name, color = VaultPalette.TextPrimary)
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { pendingMoveIds = null }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }

  pendingDeleteIds?.let { ids ->
    AlertDialog(
      onDismissRequest = { pendingDeleteIds = null },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Delete permanently?", fontWeight = FontWeight.SemiBold) },
      text = {
        Text(
          "Delete ${ids.size} encrypted item${if (ids.size == 1) "" else "s"} from the Vault? This cannot be undone.",
          fontSize = 14.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteFiles(ids)
            pendingDeleteIds = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Danger),
        ) {
          Text("Delete", color = VaultPalette.TextPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteIds = null }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultFileRowCard(
  item: VaultFileItem,
  isSelected: Boolean,
  loadThumbnail: suspend (VaultFileItem) -> ByteArray?,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onRename: () -> Unit,
  onMove: () -> Unit,
  onExport: () -> Unit,
  onDelete: () -> Unit,
) {
  var menuOpen by remember { mutableStateOf(false) }

  val thumbBitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = item.id, key2 = item.hasThumbnail) {
      if (item.hasThumbnail) {
        val bytes = loadThumbnail(item)
        if (bytes != null) {
          val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
          VaultCrypto.wipe(bytes)
          value = bmp?.asImageBitmap()
        }
      }
    }

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(if (isSelected) VaultPalette.SurfaceHighlight else VaultPalette.Surface)
        .border(
          width = if (isSelected) 1.5.dp else 1.dp,
          color = if (isSelected) VaultPalette.Accent else VaultPalette.Border,
          shape = RoundedCornerShape(14.dp),
        )
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .padding(10.dp)
        .testTag("vault_file_${item.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(52.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(VaultPalette.SurfaceElevated),
      contentAlignment = Alignment.Center,
    ) {
      val bmp = thumbBitmap
      if (bmp != null) {
        Image(
          bitmap = bmp,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Icon(
          imageVector =
            when {
              item.isNote -> VaultIcons.Note
              item.isImage -> VaultIcons.Photo
              item.isVideo -> VaultIcons.Video
              item.isAudio -> VaultIcons.Audio
              item.isPdf || item.isPlainTextDoc -> VaultIcons.Document
              else -> VaultIcons.Folder
            },
          contentDescription = null,
          tint = VaultPalette.Accent,
          modifier = Modifier.size(24.dp),
        )
      }
      if (isSelected) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(VaultPalette.Accent.copy(alpha = 0.65f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.Check, contentDescription = "Selected", tint = VaultPalette.Background)
        }
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(
        text = item.name,
        color = VaultPalette.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${formatByteSize(item.sizeBytes)} • ${formatTimestamp(item.updatedAtMs)}",
        color = VaultPalette.TextSecondary,
        fontSize = 12.sp,
      )
    }

    Box {
      IconButton(onClick = { menuOpen = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = "File options", tint = VaultPalette.TextSecondary)
      }
      DropdownMenu(
        expanded = menuOpen,
        onDismissRequest = { menuOpen = false },
        containerColor = VaultPalette.SurfaceElevated,
      ) {
        DropdownMenuItem(
          text = { Text("Rename", color = VaultPalette.TextPrimary) },
          onClick = {
            menuOpen = false
            onRename()
          },
        )
        DropdownMenuItem(
          text = { Text("Move to section", color = VaultPalette.TextPrimary) },
          onClick = {
            menuOpen = false
            onMove()
          },
        )
        DropdownMenuItem(
          text = { Text("Export / Save copy", color = VaultPalette.Secondary) },
          onClick = {
            menuOpen = false
            onExport()
          },
        )
        DropdownMenuItem(
          text = { Text("Delete", color = VaultPalette.Danger) },
          onClick = {
            menuOpen = false
            onDelete()
          },
        )
      }
    }
  }
}
