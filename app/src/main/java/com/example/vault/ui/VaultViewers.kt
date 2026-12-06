package com.example.vault.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.vault.VaultCrypto
import com.example.vault.VaultFileItem
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun VaultFileViewerRouter(
  item: VaultFileItem,
  siblingImages: List<VaultFileItem>,
  loadDecryptedBytes: suspend (VaultFileItem) -> Result<ByteArray>,
  decryptToTempFile: suspend (VaultFileItem) -> Result<File>,
  onShredTempFiles: () -> Unit,
  onSaveNote: (VaultFileItem, String, String) -> Unit,
  onExportFile: (VaultFileItem, Uri) -> Unit,
  onClose: () -> Unit,
) {
  when {
    item.isNote -> {
      VaultNoteEditorScreen(
        existingItem = item,
        loadDecryptedBytes = loadDecryptedBytes,
        onSave = { title, body -> onSaveNote(item, title, body) },
        onClose = onClose,
      )
    }
    item.isImage -> {
      VaultImagePagerViewer(
        initialItem = item,
        images = siblingImages.ifEmpty { listOf(item) },
        loadDecryptedBytes = loadDecryptedBytes,
        onExportFile = onExportFile,
        onClose = onClose,
      )
    }
    item.isVideo -> {
      VaultVideoPlayerViewer(
        item = item,
        decryptToTempFile = decryptToTempFile,
        onShredTempFiles = onShredTempFiles,
        onExportFile = onExportFile,
        onClose = onClose,
      )
    }
    item.isAudio -> {
      VaultAudioPlayerViewer(
        item = item,
        decryptToTempFile = decryptToTempFile,
        onShredTempFiles = onShredTempFiles,
        onExportFile = onExportFile,
        onClose = onClose,
      )
    }
    else -> {
      VaultDocumentViewer(
        item = item,
        loadDecryptedBytes = loadDecryptedBytes,
        decryptToTempFile = decryptToTempFile,
        onShredTempFiles = onShredTempFiles,
        onExportFile = onExportFile,
        onClose = onClose,
      )
    }
  }
}

@Composable
private fun ViewerTopBar(
  title: String,
  subtitle: String? = null,
  onBack: () -> Unit,
  trailing: @Composable () -> Unit = {},
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .background(VaultPalette.Surface)
        .padding(horizontal = 8.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("vault_viewer_back")) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = VaultPalette.TextPrimary,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = VaultPalette.TextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            color = VaultPalette.TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
          )
        }
      }
    }
    trailing()
  }
}

@Composable
private fun VaultImagePagerViewer(
  initialItem: VaultFileItem,
  images: List<VaultFileItem>,
  loadDecryptedBytes: suspend (VaultFileItem) -> Result<ByteArray>,
  onExportFile: (VaultFileItem, Uri) -> Unit,
  onClose: () -> Unit,
) {
  val initialPage = images.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
  val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { images.size })
  val currentItem = images.getOrElse(pagerState.currentPage) { initialItem }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      if (uri != null) onExportFile(currentItem, uri)
    }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color.Black)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_image_viewer"),
  ) {
    ViewerTopBar(
      title = currentItem.name,
      subtitle = "${pagerState.currentPage + 1} / ${images.size} • Pinch or double-tap to zoom",
      onBack = onClose,
      trailing = {
        IconButton(onClick = { exportLauncher.launch(currentItem.name) }) {
          Icon(VaultIcons.Download, contentDescription = "Export image", tint = VaultPalette.Secondary)
        }
      },
    )

    HorizontalPager(
      state = pagerState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { page ->
      val imgItem = images[page]
      ZoomableEncryptedImagePage(item = imgItem, loadDecryptedBytes = loadDecryptedBytes)
    }
  }
}

@Composable
private fun ZoomableEncryptedImagePage(
  item: VaultFileItem,
  loadDecryptedBytes: suspend (VaultFileItem) -> Result<ByteArray>,
) {
  var scale by remember(item.id) { mutableFloatStateOf(1f) }
  var offset by remember(item.id) { mutableStateOf(Offset.Zero) }
  var loadError by remember(item.id) { mutableStateOf<String?>(null) }

  val bitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = item.id) {
      val result = loadDecryptedBytes(item)
      result.onSuccess { bytes ->
        val decoded = withContext(Dispatchers.Default) {
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        VaultCrypto.wipe(bytes)
        if (decoded != null) {
          value = decoded.asImageBitmap()
        } else {
          loadError = "Unable to decode image."
        }
      }.onFailure { err ->
        loadError = err.message ?: "Decryption failed."
      }
    }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .pointerInput(item.id) {
          detectTapGestures(
            onDoubleTap = {
              if (scale > 1.05f) {
                scale = 1f
                offset = Offset.Zero
              } else {
                scale = 2.5f
              }
            }
          )
        }
        .pointerInput(item.id) {
          detectTransformGestures { _, pan, zoom, _ ->
            val nextScale = (scale * zoom).coerceIn(1f, 5f)
            scale = nextScale
            offset =
              if (nextScale > 1.02f) {
                Offset(offset.x + pan.x, offset.y + pan.y)
              } else {
                Offset.Zero
              }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    val bmp = bitmap
    when {
      loadError != null -> Text(loadError!!, color = VaultPalette.Danger, fontSize = 14.sp)
      bmp == null -> CircularProgressIndicator(color = VaultPalette.Accent)
      else -> {
        Image(
          bitmap = bmp,
          contentDescription = item.name,
          contentScale = ContentScale.Fit,
          modifier =
            Modifier
              .fillMaxSize()
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
              },
        )
      }
    }
  }
}

@Composable
private fun VaultVideoPlayerViewer(
  item: VaultFileItem,
  decryptToTempFile: suspend (VaultFileItem) -> Result<File>,
  onShredTempFiles: () -> Unit,
  onExportFile: (VaultFileItem, Uri) -> Unit,
  onClose: () -> Unit,
) {
  var tempFile by remember(item.id) { mutableStateOf<File?>(null) }
  var error by remember(item.id) { mutableStateOf<String?>(null) }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      if (uri != null) onExportFile(item, uri)
    }

  LaunchedEffect(item.id) {
    decryptToTempFile(item)
      .onSuccess { tempFile = it }
      .onFailure { error = it.message ?: "Unable to decrypt video." }
  }

  DisposableEffect(item.id) {
    onDispose { onShredTempFiles() }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color.Black)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_video_viewer"),
  ) {
    ViewerTopBar(
      title = item.name,
      subtitle = formatByteSize(item.sizeBytes),
      onBack = onClose,
      trailing = {
        IconButton(onClick = { exportLauncher.launch(item.name) }) {
          Icon(VaultIcons.Download, contentDescription = "Export video", tint = VaultPalette.Secondary)
        }
      },
    )

    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
      val file = tempFile
      when {
        error != null -> Text(error!!, color = VaultPalette.Danger, fontSize = 14.sp)
        file == null -> CircularProgressIndicator(color = VaultPalette.Accent)
        else -> {
          AndroidView(
            factory = { ctx ->
              VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(Uri.fromFile(file))
                setOnPreparedListener { mp ->
                  mp.isLooping = false
                  start()
                }
              }
            },
            onRelease = { view -> runCatching { view.stopPlayback() } },
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
private fun VaultAudioPlayerViewer(
  item: VaultFileItem,
  decryptToTempFile: suspend (VaultFileItem) -> Result<File>,
  onShredTempFiles: () -> Unit,
  onExportFile: (VaultFileItem, Uri) -> Unit,
  onClose: () -> Unit,
) {
  var player by remember(item.id) { mutableStateOf<MediaPlayer?>(null) }
  var isPlaying by remember(item.id) { mutableStateOf(false) }
  var durationMs by remember(item.id) { mutableIntStateOf(0) }
  var positionMs by remember(item.id) { mutableIntStateOf(0) }
  var error by remember(item.id) { mutableStateOf<String?>(null) }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      if (uri != null) onExportFile(item, uri)
    }

  LaunchedEffect(item.id) {
    decryptToTempFile(item)
      .onSuccess { file ->
        runCatching {
          val mp =
            MediaPlayer().apply {
              setDataSource(file.absolutePath)
              prepare()
              setOnCompletionListener { isPlaying = false }
            }
          durationMs = mp.duration.coerceAtLeast(1)
          player = mp
          mp.start()
          isPlaying = true
        }.onFailure { error = it.message ?: "Unable to play audio file." }
      }
      .onFailure { error = it.message ?: "Unable to decrypt audio." }
  }

  LaunchedEffect(player, isPlaying) {
    while (player != null && isPlaying) {
      positionMs = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
      delay(200L)
    }
  }

  DisposableEffect(item.id) {
    onDispose {
      runCatching {
        player?.stop()
        player?.release()
      }
      player = null
      onShredTempFiles()
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_audio_viewer"),
  ) {
    ViewerTopBar(
      title = item.name,
      subtitle = formatByteSize(item.sizeBytes),
      onBack = onClose,
      trailing = {
        IconButton(onClick = { exportLauncher.launch(item.name) }) {
          Icon(VaultIcons.Download, contentDescription = "Export audio", tint = VaultPalette.Secondary)
        }
      },
    )

    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
      when {
        error != null -> Text(error!!, color = VaultPalette.Danger, fontSize = 14.sp)
        player == null -> CircularProgressIndicator(color = VaultPalette.Accent)
        else -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(VaultPalette.Surface)
                .border(1.dp, VaultPalette.Border, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(84.dp)
                  .clip(CircleShape)
                  .background(VaultPalette.AccentSoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = VaultIcons.Audio,
                contentDescription = null,
                tint = VaultPalette.Accent,
                modifier = Modifier.size(40.dp),
              )
            }
            Text(
              text = item.name,
              color = VaultPalette.TextPrimary,
              fontSize = 16.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )

            Column(modifier = Modifier.fillMaxWidth()) {
              Slider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                onValueChange = { nextPos ->
                  positionMs = nextPos.toInt()
                  runCatching { player?.seekTo(positionMs) }
                },
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                colors =
                  SliderDefaults.colors(
                    thumbColor = VaultPalette.Accent,
                    activeTrackColor = VaultPalette.Accent,
                    inactiveTrackColor = VaultPalette.SurfaceElevated,
                  ),
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDurationMs(positionMs), color = VaultPalette.TextSecondary, fontSize = 12.sp)
                Text(formatDurationMs(durationMs), color = VaultPalette.TextSecondary, fontSize = 12.sp)
              }
            }

            IconButton(
              onClick = {
                val mp = player ?: return@IconButton
                if (isPlaying) {
                  runCatching { mp.pause() }
                  isPlaying = false
                } else {
                  runCatching { mp.start() }
                  isPlaying = true
                }
              },
              modifier =
                Modifier
                  .size(64.dp)
                  .clip(CircleShape)
                  .background(VaultPalette.Accent),
            ) {
              Icon(
                imageVector = if (isPlaying) VaultIcons.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = VaultPalette.Background,
                modifier = Modifier.size(32.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VaultDocumentViewer(
  item: VaultFileItem,
  loadDecryptedBytes: suspend (VaultFileItem) -> Result<ByteArray>,
  decryptToTempFile: suspend (VaultFileItem) -> Result<File>,
  onShredTempFiles: () -> Unit,
  onExportFile: (VaultFileItem, Uri) -> Unit,
  onClose: () -> Unit,
) {
  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      if (uri != null) onExportFile(item, uri)
    }

  DisposableEffect(item.id) {
    onDispose { onShredTempFiles() }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_document_viewer"),
  ) {
    ViewerTopBar(
      title = item.name,
      subtitle = "${item.mimeType} • ${formatByteSize(item.sizeBytes)}",
      onBack = onClose,
      trailing = {
        IconButton(onClick = { exportLauncher.launch(item.name) }) {
          Icon(VaultIcons.Download, contentDescription = "Export file", tint = VaultPalette.Secondary)
        }
      },
    )

    when {
      item.isPdf -> {
        var pages by remember(item.id) { mutableStateOf<List<ImageBitmap>>(emptyList()) }
        var error by remember(item.id) { mutableStateOf<String?>(null) }
        var isLoading by remember(item.id) { mutableStateOf(true) }

        LaunchedEffect(item.id) {
          decryptToTempFile(item)
            .onSuccess { file ->
              val rendered =
                withContext(Dispatchers.IO) {
                  runCatching {
                    val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(pfd)
                    try {
                      val list = mutableListOf<ImageBitmap>()
                      val maxPages = renderer.pageCount.coerceAtMost(40)
                      for (i in 0 until maxPages) {
                        val page = renderer.openPage(i)
                        val scale = 2
                        val w = (page.width * scale).coerceAtMost(1400)
                        val h = (page.height * scale).coerceAtMost(2000)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        list.add(bmp.asImageBitmap())
                      }
                      list
                    } finally {
                      renderer.close()
                      pfd.close()
                    }
                  }
                }
              rendered.onSuccess { pages = it }
              rendered.onFailure { error = it.message ?: "Unable to render PDF." }
              isLoading = false
            }
            .onFailure {
              error = it.message ?: "Decryption failed."
              isLoading = false
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
          when {
            isLoading -> CircularProgressIndicator(color = VaultPalette.Accent)
            error != null -> Text(error!!, color = VaultPalette.Danger, fontSize = 14.sp)
            pages.isEmpty() -> Text("PDF has no pages.", color = VaultPalette.TextSecondary)
            else -> {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                itemsIndexed(pages) { index, pageBmp ->
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      "Page ${index + 1} of ${pages.size}",
                      color = VaultPalette.TextSecondary,
                      fontSize = 12.sp,
                    )
                    Image(
                      bitmap = pageBmp,
                      contentDescription = "PDF page ${index + 1}",
                      contentScale = ContentScale.FillWidth,
                      modifier =
                        Modifier
                          .fillMaxWidth()
                          .aspectRatio(pageBmp.width.toFloat() / pageBmp.height.toFloat().coerceAtLeast(1f))
                          .clip(RoundedCornerShape(8.dp)),
                    )
                  }
                }
              }
            }
          }
        }
      }

      item.isPlainTextDoc -> {
        var textContent by remember(item.id) { mutableStateOf<String?>(null) }
        var error by remember(item.id) { mutableStateOf<String?>(null) }

        LaunchedEffect(item.id) {
          loadDecryptedBytes(item)
            .onSuccess { bytes ->
              textContent = String(bytes, Charsets.UTF_8)
              VaultCrypto.wipe(bytes)
            }
            .onFailure { error = it.message ?: "Unable to decrypt text document." }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp)) {
          when {
            error != null -> Text(error!!, color = VaultPalette.Danger)
            textContent == null -> CircularProgressIndicator(color = VaultPalette.Accent, modifier = Modifier.align(Alignment.Center))
            else -> {
              Text(
                text = textContent!!,
                color = VaultPalette.TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                modifier =
                  Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(12.dp))
                    .background(VaultPalette.Surface)
                    .border(1.dp, VaultPalette.Border, RoundedCornerShape(12.dp))
                    .padding(14.dp),
              )
            }
          }
        }
      }

      else -> {
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(VaultPalette.Surface)
                .border(1.dp, VaultPalette.Border, RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(VaultIcons.Document, contentDescription = null, tint = VaultPalette.Accent, modifier = Modifier.size(44.dp))
            Text(item.name, color = VaultPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
              "${item.mimeType} • ${formatByteSize(item.sizeBytes)}",
              color = VaultPalette.TextSecondary,
              fontSize = 13.sp,
            )
            Text(
              "Encrypted with AES-256-GCM. Export a decrypted copy to open it in an external app.",
              color = VaultPalette.TextMuted,
              fontSize = 12.sp,
            )
            Button(
              onClick = { exportLauncher.launch(item.name) },
              colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
            ) {
              Text("Export Copy", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun VaultNoteEditorScreen(
  existingItem: VaultFileItem?,
  loadDecryptedBytes: suspend (VaultFileItem) -> Result<ByteArray>,
  onSave: (title: String, body: String) -> Unit,
  onClose: () -> Unit,
) {
  var title by remember(existingItem?.id) { mutableStateOf(existingItem?.name ?: "") }
  var body by remember(existingItem?.id) { mutableStateOf("") }
  var isLoading by remember(existingItem?.id) { mutableStateOf(existingItem != null) }

  LaunchedEffect(existingItem?.id) {
    if (existingItem != null) {
      loadDecryptedBytes(existingItem).onSuccess { bytes ->
        body = String(bytes, Charsets.UTF_8)
        VaultCrypto.wipe(bytes)
      }
      isLoading = false
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_note_editor"),
  ) {
    ViewerTopBar(
      title = if (existingItem == null) "New Encrypted Note" else "Edit Note",
      subtitle = "AES-256-GCM encrypted",
      onBack = onClose,
      trailing = {
        Button(
          onClick = { onSave(title.ifBlank { "Untitled Note" }, body) },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
          modifier = Modifier.padding(end = 6.dp).testTag("vault_note_save_button"),
        ) {
          Icon(Icons.Default.Check, contentDescription = null, tint = VaultPalette.Background, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.size(4.dp))
          Text("Save", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
    )

    if (isLoading) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = VaultPalette.Accent)
      }
    } else {
      Column(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it.take(120) },
          label = { Text("Title") },
          singleLine = true,
          colors = vaultTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("vault_note_title_input"),
        )
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text("Encrypted note content") },
          colors = vaultTextFieldColors(),
          modifier = Modifier.fillMaxWidth().weight(1f).testTag("vault_note_body_input"),
        )
      }
    }
  }
}

private fun formatDurationMs(ms: Int): String {
  val totalSec = (ms / 1000).coerceAtLeast(0)
  val mins = totalSec / 60
  val secs = totalSec % 60
  return String.format(Locale.US, "%02d:%02d", mins, secs)
}
