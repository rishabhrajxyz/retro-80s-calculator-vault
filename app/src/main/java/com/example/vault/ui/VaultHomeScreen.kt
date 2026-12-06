package com.example.vault.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vault.VaultFileItem
import com.example.vault.VaultSection
import com.example.vault.VaultUiState

@Composable
fun VaultHomeScreen(
  uiState: VaultUiState,
  onOpenSection: (String) -> Unit,
  onOpenFile: (VaultFileItem) -> Unit,
  onSearchChange: (String) -> Unit,
  onCreateSection: (String) -> Unit,
  onRenameSection: (String, String) -> Unit,
  onDeleteSection: (String, Boolean) -> Unit,
  onReorderSection: (String, Boolean) -> Unit,
  onOpenSettings: () -> Unit,
  onLock: () -> Unit,
  onDismissBanners: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var renamingSection by remember { mutableStateOf<VaultSection?>(null) }
  var deletingSection by remember { mutableStateOf<VaultSection?>(null) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_home_screen"),
  ) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(VaultPalette.AccentSoft)
                .border(1.dp, VaultPalette.Accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = VaultIcons.ShieldLock,
              contentDescription = "Encrypted Vault",
              tint = VaultPalette.Accent,
              modifier = Modifier.size(22.dp),
            )
          }
          Column {
            Text(
              text = "Private Vault",
              fontSize = 19.sp,
              fontWeight = FontWeight.Bold,
              color = VaultPalette.TextPrimary,
            )
            Text(
              text = "AES-256-GCM • ${uiState.files.size} item${if (uiState.files.size == 1) "" else "s"} • ${formatByteSize(uiState.storageInfo.vaultUsedBytes)}",
              fontSize = 12.sp,
              color = VaultPalette.TextSecondary,
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("vault_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = "Vault settings",
              tint = VaultPalette.TextPrimary,
            )
          }
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(VaultPalette.SurfaceElevated)
                .border(1.dp, VaultPalette.Border, RoundedCornerShape(10.dp))
                .testTag("vault_lock_button")
                .clickable(role = Role.Button, onClick = onLock)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "Lock Vault",
              tint = VaultPalette.Accent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Lock",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = VaultPalette.TextPrimary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Strong default password 007 warning banner
      if (uiState.usingDefaultPassword) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(VaultPalette.WarningSoft)
              .border(1.dp, VaultPalette.Warning.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp)
              .testTag("vault_default_password_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Security recommendation",
            tint = VaultPalette.Warning,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Default passcode (007) is active",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = VaultPalette.TextPrimary,
            )
            Text(
              text = "Change it to a stronger 6+ digit passcode in Settings.",
              fontSize = 12.sp,
              color = VaultPalette.TextSecondary,
            )
          }
          TextButton(onClick = onOpenSettings) {
            Text("Change", color = VaultPalette.Warning, fontWeight = FontWeight.Bold)
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      // Status / error banners
      VaultBannerStrip(
        statusMessage = uiState.statusMessage,
        errorMessage = uiState.errorMessage,
        onDismiss = onDismissBanners,
      )

      // Global Search Input
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search all encrypted files & notes...", color = VaultPalette.TextMuted, fontSize = 14.sp) },
        leadingIcon = {
          Icon(Icons.Default.Search, contentDescription = null, tint = VaultPalette.TextSecondary)
        },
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
        modifier = Modifier.fillMaxWidth().testTag("vault_global_search"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      if (uiState.searchQuery.isNotBlank()) {
        val matches = uiState.filteredAndSortedFiles(sectionId = null)
        if (matches.isEmpty()) {
          Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
              text = "No encrypted files matching \"${uiState.searchQuery}\"",
              color = VaultPalette.TextSecondary,
              fontSize = 14.sp,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
          ) {
            items(matches, key = { it.id }) { item ->
              val secName = uiState.sections.firstOrNull { it.id == item.sectionId }?.name ?: ""
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VaultPalette.Surface)
                    .border(1.dp, VaultPalette.Border, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onOpenFile(item) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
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
                  modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.name,
                    color = VaultPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "$secName • ${formatByteSize(item.sizeBytes)} • ${formatTimestamp(item.updatedAtMs)}",
                    color = VaultPalette.TextSecondary,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }
        }
      } else {
        // Responsive Sections Grid
        val sortedSections = uiState.sections.sortedBy { it.order }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
          val columns = if (maxWidth >= 600.dp) 3 else 2
          LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 88.dp),
            modifier = Modifier.fillMaxSize().testTag("vault_sections_grid"),
          ) {
            itemsIndexed(sortedSections, key = { _, sec -> sec.id }) { idx, section ->
              SectionGridCard(
                section = section,
                fileCount = uiState.fileCountForSection(section.id),
                canMoveEarlier = idx > 0,
                canMoveLater = idx < sortedSections.lastIndex,
                onClick = { onOpenSection(section.id) },
                onRename = { renamingSection = section },
                onDelete = { deletingSection = section },
                onMoveEarlier = { onReorderSection(section.id, true) },
                onMoveLater = { onReorderSection(section.id, false) },
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showCreateDialog = true },
      containerColor = VaultPalette.Accent,
      contentColor = VaultPalette.Background,
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .padding(20.dp)
          .testTag("vault_add_section_fab"),
    ) {
      Icon(Icons.Default.Add, contentDescription = "Create custom section")
    }
  }

  if (showCreateDialog) {
    var secName by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("New Section", fontWeight = FontWeight.SemiBold) },
      text = {
        OutlinedTextField(
          value = secName,
          onValueChange = { secName = it.take(36) },
          label = { Text("Section name") },
          singleLine = true,
          colors = vaultTextFieldColors(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (secName.isNotBlank()) {
              onCreateSection(secName)
              showCreateDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
        ) {
          Text("Create", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }

  renamingSection?.let { target ->
    var editedName by remember(target.id) { mutableStateOf(target.name) }
    AlertDialog(
      onDismissRequest = { renamingSection = null },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Rename Section", fontWeight = FontWeight.SemiBold) },
      text = {
        OutlinedTextField(
          value = editedName,
          onValueChange = { editedName = it.take(36) },
          label = { Text("Section name") },
          singleLine = true,
          colors = vaultTextFieldColors(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (editedName.isNotBlank()) {
              onRenameSection(target.id, editedName)
              renamingSection = null
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
        ) {
          Text("Save", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { renamingSection = null }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }

  deletingSection?.let { target ->
    val count = uiState.fileCountForSection(target.id)
    AlertDialog(
      onDismissRequest = { deletingSection = null },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Delete \"${target.name}\"?", fontWeight = FontWeight.SemiBold) },
      text = {
        Text(
          if (count > 0) {
            "This section has $count encrypted file${if (count == 1) "" else "s"}. You can move them to Other files or delete them permanently."
          } else {
            "Delete this custom section?"
          },
          fontSize = 14.sp,
        )
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (count > 0) {
            TextButton(
              onClick = {
                onDeleteSection(target.id, false)
                deletingSection = null
              },
            ) {
              Text("Move Files", color = VaultPalette.Secondary)
            }
          }
          Button(
            onClick = {
              onDeleteSection(target.id, true)
              deletingSection = null
            },
            colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Danger),
          ) {
            Text(if (count > 0) "Delete All" else "Delete", color = VaultPalette.TextPrimary)
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingSection = null }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun SectionGridCard(
  section: VaultSection,
  fileCount: Int,
  canMoveEarlier: Boolean,
  canMoveLater: Boolean,
  onClick: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onMoveEarlier: () -> Unit,
  onMoveLater: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(VaultPalette.Surface)
        .border(1.dp, VaultPalette.Border, RoundedCornerShape(16.dp))
        .testTag("vault_section_${section.id}")
        .clickable(role = Role.Button, onClick = onClick)
        .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier =
          Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VaultPalette.SurfaceElevated),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = VaultIcons.forSection(section.iconType),
          contentDescription = null,
          tint = VaultPalette.Accent,
          modifier = Modifier.size(24.dp),
        )
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.size(32.dp),
        ) {
          Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = "Section options",
            tint = VaultPalette.TextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
          containerColor = VaultPalette.SurfaceElevated,
        ) {
          DropdownMenuItem(
            text = { Text("Rename", color = VaultPalette.TextPrimary) },
            onClick = {
              menuExpanded = false
              onRename()
            },
          )
          if (canMoveEarlier) {
            DropdownMenuItem(
              text = { Text("Move earlier", color = VaultPalette.TextPrimary) },
              onClick = {
                menuExpanded = false
                onMoveEarlier()
              },
            )
          }
          if (canMoveLater) {
            DropdownMenuItem(
              text = { Text("Move later", color = VaultPalette.TextPrimary) },
              onClick = {
                menuExpanded = false
                onMoveLater()
              },
            )
          }
          if (!section.isDefault) {
            DropdownMenuItem(
              text = { Text("Delete section", color = VaultPalette.Danger) },
              onClick = {
                menuExpanded = false
                onDelete()
              },
            )
          }
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = section.name,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = VaultPalette.TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "$fileCount item${if (fileCount == 1) "" else "s"}",
        fontSize = 12.sp,
        color = VaultPalette.TextSecondary,
      )
    }
  }
}

@Composable
internal fun VaultBannerStrip(
  statusMessage: String?,
  errorMessage: String?,
  onDismiss: () -> Unit,
) {
  if (!errorMessage.isNullOrBlank()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(VaultPalette.DangerSoft)
          .border(1.dp, VaultPalette.Danger.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = errorMessage,
        color = VaultPalette.TextPrimary,
        fontSize = 13.sp,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(8.dp))
      IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = VaultPalette.TextSecondary, modifier = Modifier.size(16.dp))
      }
    }
  }
  if (!statusMessage.isNullOrBlank()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(VaultPalette.AccentSoft)
          .border(1.dp, VaultPalette.Accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = statusMessage,
        color = VaultPalette.TextPrimary,
        fontSize = 13.sp,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(8.dp))
      IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = VaultPalette.TextSecondary, modifier = Modifier.size(16.dp))
      }
    }
  }
}
