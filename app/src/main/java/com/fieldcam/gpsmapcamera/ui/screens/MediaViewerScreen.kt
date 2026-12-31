package com.fieldcam.gpsmapcamera.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn as AndroidxOptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.fieldcam.gpsmapcamera.model.MediaItem
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaViewerScreen(
  item: MediaItem,
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onOpenPhotoMap: () -> Unit = {},
  onReStamp: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  val allItems by viewModel.mediaItems.collectAsState()
  val pagerItems = remember(allItems, item) {
    if (allItems.isNotEmpty()) allItems else listOf(item)
  }

  val initialPage = remember(item.uriString) {
    val idx = pagerItems.indexOfFirst { it.uriString == item.uriString }
    if (idx >= 0) idx else 0
  }
  val pagerState = rememberPagerState(
    initialPage = initialPage.coerceIn(0, (pagerItems.size - 1).coerceAtLeast(0)),
    pageCount = { pagerItems.size },
  )

  var isImmersive by remember { mutableStateOf(false) }
  var isCurrentZoomed by remember { mutableStateOf(false) }
  var showInfoSheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var pendingConsentItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

  // Track Stamped vs Original selection per page item URI (true = Original, false = Stamped)
  val showOriginalByKey = remember { mutableStateMapOf<String, Boolean>() }

  val deleteConsentLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    val approved = result.resultCode == Activity.RESULT_OK
    val countBefore = pagerItems.size
    val deletedCount = pendingConsentItems.size
    viewModel.finishConsentDelete(pendingConsentItems, approved)
    pendingConsentItems = emptyList()
    if (approved && countBefore <= deletedCount) {
      onBack()
    }
  }

  // Safely get the currently focused page item
  val safePage = pagerState.currentPage.coerceIn(0, (pagerItems.size - 1).coerceAtLeast(0))
  val currentPageItem = pagerItems.getOrNull(safePage) ?: item
  val siblingPair = remember(currentPageItem, allItems) {
    findStampedOriginalPair(currentPageItem, allItems)
  }
  val showingOriginal = showOriginalByKey[currentPageItem.uriString]
    ?: isRawOriginalName(currentPageItem.displayName)
  val activeDisplayItem = remember(currentPageItem, siblingPair, showingOriginal) {
    if (siblingPair != null) {
      if (showingOriginal) siblingPair.original else siblingPair.stamped
    } else {
      currentPageItem
    }
  }

  // Reset zoom flag when user flips pages
  LaunchedEffect(safePage) {
    isCurrentZoomed = false
  }

  // Navigate back gracefully if the last media item was removed
  LaunchedEffect(allItems.size) {
    if (allItems.isEmpty() && pendingConsentItems.isEmpty()) {
      // Only auto-back if viewModel actually had items before; fallback item keeps initial open safe
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    HorizontalPager(
      state = pagerState,
      userScrollEnabled = !isCurrentZoomed,
      beyondViewportPageCount = 1,
      key = { page -> pagerItems.getOrNull(page)?.uriString ?: "page_$page" },
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val pageItem = pagerItems[page]
      val pagePair = remember(pageItem, allItems) {
        findStampedOriginalPair(pageItem, allItems)
      }
      val pageShowsOriginal = showOriginalByKey[pageItem.uriString]
        ?: isRawOriginalName(pageItem.displayName)
      val displayMedia = if (pagePair != null) {
        if (pageShowsOriginal) pagePair.original else pagePair.stamped
      } else {
        pageItem
      }
      val isPageActive = pagerState.currentPage == page

      if (!displayMedia.isVideo) {
        ZoomablePhotoPage(
          item = displayMedia,
          isActive = isPageActive,
          onZoomStateChanged = { zoomed ->
            if (isPageActive) {
              isCurrentZoomed = zoomed
            }
          },
          onSingleTap = { isImmersive = !isImmersive },
        )
      } else {
        ExoVideoPage(
          item = displayMedia,
          isActive = isPageActive,
          showControlsOverlay = !isImmersive,
          onSingleTap = { isImmersive = !isImmersive },
        )
      }
    }

    // Top chrome bar
    AnimatedVisibility(
      visible = !isImmersive,
      enter = fadeIn() + slideInVertically { -it },
      exit = fadeOut() + slideOutVertically { -it },
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      ViewerTopBar(
        title = activeDisplayItem.displayName,
        subtitle = buildViewerSubtitle(activeDisplayItem, safePage + 1, pagerItems.size),
        onBack = onBack,
      )
    }

    // Bottom chrome area (Compare toggle + Action Bar)
    AnimatedVisibility(
      visible = !isImmersive,
      enter = fadeIn() + slideInVertically { it },
      exit = fadeOut() + slideOutVertically { it },
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.65f),
                Color.Black.copy(alpha = 0.88f),
              ),
            ),
          )
          .navigationBarsPadding()
          .padding(top = 18.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (siblingPair != null) {
          StampedOriginalToggle(
            showingOriginal = showingOriginal,
            onSelectOriginal = { original ->
              showOriginalByKey[currentPageItem.uriString] = original
            },
          )
          Spacer(modifier = Modifier.height(10.dp))
        }

        ViewerBottomActionBar(
          hasLocation = activeDisplayItem.latitude != null && activeDisplayItem.longitude != null,
          onShare = {
            runCatching {
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (activeDisplayItem.isVideo) "video/*" else "image/*"
                putExtra(Intent.EXTRA_STREAM, Uri.parse(activeDisplayItem.uriString))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
              }
              context.startActivity(Intent.createChooser(intent, "Share Media"))
            }.onFailure {
              Toast.makeText(context, "Unable to share media", Toast.LENGTH_SHORT).show()
            }
          },
          onReStamp = { onReStamp(activeDisplayItem.uriString) },
          onOpenMap = onOpenPhotoMap,
          onInfo = { showInfoSheet = true },
          onDelete = { showDeleteConfirm = true },
        )
      }
    }
  }

  // Rich EXIF / GPS Info ModalBottomSheet
  if (showInfoSheet) {
    MediaInfoBottomSheet(
      item = activeDisplayItem,
      onDismiss = { showInfoSheet = false },
      onCopyCoordinates = { lat, lng ->
        val coordText = String.format(Locale.US, "%.6f, %.6f", lat, lng)
        clipboardManager.setText(AnnotatedString(coordText))
        Toast.makeText(context, "Coordinates copied: $coordText", Toast.LENGTH_SHORT).show()
      },
      onOpenGoogleMaps = { lat, lng ->
        runCatching {
          val mapsUri = Uri.parse("https://maps.google.com/?q=$lat,$lng")
          context.startActivity(Intent(Intent.ACTION_VIEW, mapsUri))
        }.onFailure {
          Toast.makeText(context, "No maps app available", Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // Delete confirmation dialog
  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Media?") },
      text = {
        Text("Permanently delete ${activeDisplayItem.displayName} from your device?")
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancel")
        }
      },
      confirmButton = {
        Button(
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
          onClick = {
            val target = activeDisplayItem
            val wasLastItem = pagerItems.size <= 1
            showDeleteConfirm = false
            scope.launch {
              val res = viewModel.deleteMediaBatch(listOf(target))
              if (res.systemConsentIntentSender != null) {
                pendingConsentItems = res.pendingItems
                deleteConsentLauncher.launch(
                  IntentSenderRequest.Builder(res.systemConsentIntentSender).build(),
                )
              } else if (target.uriString in res.deletedUris && wasLastItem) {
                onBack()
              }
            }
          },
        ) {
          Text("Delete", color = Color.White)
        }
      },
    )
  }
}

@Composable
private fun ViewerTopBar(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            Color.Black.copy(alpha = 0.80f),
            Color.Black.copy(alpha = 0.40f),
            Color.Transparent,
          ),
        ),
      )
      .statusBarsPadding()
      .padding(horizontal = 4.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Back",
        tint = Color.White,
      )
    }
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 16.dp),
    ) {
      Text(
        text = title,
        color = Color.White,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          color = Color.White.copy(alpha = 0.78f),
          style = MaterialTheme.typography.bodySmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun StampedOriginalToggle(
  showingOriginal: Boolean,
  onSelectOriginal: (Boolean) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = Color.Black.copy(alpha = 0.72f),
    tonalElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ComparePillSegment(
        label = "Stamped",
        selected = !showingOriginal,
        onClick = { onSelectOriginal(false) },
      )
      ComparePillSegment(
        label = "Original",
        selected = showingOriginal,
        onClick = { onSelectOriginal(true) },
      )
    }
  }
}

@Composable
private fun ComparePillSegment(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
  val fg = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.85f)
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .background(bg)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = fg,
      fontSize = 12.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
  }
}

@Composable
private fun ViewerBottomActionBar(
  hasLocation: Boolean,
  onShare: () -> Unit,
  onReStamp: () -> Unit,
  onOpenMap: () -> Unit,
  onInfo: () -> Unit,
  onDelete: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ViewerActionItem(
      icon = Icons.Default.Share,
      label = "Share",
      onClick = onShare,
    )
    ViewerActionItem(
      icon = Icons.Default.AutoFixHigh,
      label = "Re-stamp",
      onClick = onReStamp,
    )
    ViewerActionItem(
      icon = Icons.Default.Map,
      label = "Map",
      tint = if (hasLocation) Color.White else Color.White.copy(alpha = 0.55f),
      onClick = onOpenMap,
    )
    ViewerActionItem(
      icon = Icons.Default.Info,
      label = "Info",
      onClick = onInfo,
    )
    ViewerActionItem(
      icon = Icons.Default.Delete,
      label = "Delete",
      tint = Color(0xFFFF8A80),
      onClick = onDelete,
    )
  }
}

@Composable
private fun ViewerActionItem(
  icon: ImageVector,
  label: String,
  tint: Color = Color.White,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = label,
      color = tint,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
    )
  }
}

@Composable
private fun ZoomablePhotoPage(
  item: MediaItem,
  isActive: Boolean,
  onZoomStateChanged: (Boolean) -> Unit,
  onSingleTap: () -> Unit,
) {
  var scale by remember(item.uriString) { mutableFloatStateOf(1f) }
  var offset by remember(item.uriString) { mutableStateOf(Offset.Zero) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }

  // Reset zoom/pan cleanly when swiped off-screen
  LaunchedEffect(isActive) {
    if (!isActive && scale != 1f) {
      scale = 1f
      offset = Offset.Zero
      onZoomStateChanged(false)
    }
  }

  fun clampOffset(raw: Offset, currentScale: Float): Offset {
    if (currentScale <= 1.01f || containerSize.width == 0 || containerSize.height == 0) {
      return Offset.Zero
    }
    val maxX = ((currentScale - 1f) * containerSize.width) / 2f
    val maxY = ((currentScale - 1f) * containerSize.height) / 2f
    return Offset(
      x = raw.x.coerceIn(-maxX, maxX),
      y = raw.y.coerceIn(-maxY, maxY),
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .onSizeChanged { containerSize = it }
      .pointerInput(item.uriString) {
        detectTapGestures(
          onTap = { onSingleTap() },
          onDoubleTap = { tapOffset ->
            if (scale > 1.05f) {
              scale = 1f
              offset = Offset.Zero
              onZoomStateChanged(false)
            } else {
              val targetScale = 2.5f
              val cx = containerSize.width / 2f
              val cy = containerSize.height / 2f
              val rawOffset = Offset(
                x = (cx - tapOffset.x) * (targetScale - 1f),
                y = (cy - tapOffset.y) * (targetScale - 1f),
              )
              scale = targetScale
              offset = clampOffset(rawOffset, targetScale)
              onZoomStateChanged(true)
            }
          },
        )
      }
      // Custom gesture handler that only consumes pan when zoomed OR when pinching (2+ pointers),
      // leaving single-finger horizontal swipes at 1x completely free for HorizontalPager.
      .pointerInput(item.uriString) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.count { it.pressed }
            val zoomChange = event.calculateZoom()
            val panChange = event.calculatePan()

            val isPinching = pointerCount >= 2 || abs(zoomChange - 1f) > 0.005f
            if (isPinching) {
              val newScale = (scale * zoomChange).coerceIn(1f, 4f)
              val newOffset = if (newScale > 1.01f) {
                clampOffset(offset + panChange, newScale)
              } else {
                Offset.Zero
              }
              scale = newScale
              offset = newOffset
              onZoomStateChanged(newScale > 1.05f)
              event.changes.forEach { change ->
                if (change.positionChanged()) change.consume()
              }
            } else if (scale > 1.05f) {
              offset = clampOffset(offset + panChange, scale)
              event.changes.forEach { change ->
                if (change.positionChanged()) change.consume()
              }
            }
          } while (event.changes.any { it.pressed })
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = Uri.parse(item.uriString),
      contentDescription = item.displayName,
      contentScale = ContentScale.Fit,
      modifier = Modifier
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

@AndroidxOptIn(UnstableApi::class)
@Composable
private fun ExoVideoPage(
  item: MediaItem,
  isActive: Boolean,
  showControlsOverlay: Boolean,
  onSingleTap: () -> Unit,
) {
  val context = LocalContext.current
  val speedSteps = remember { listOf(0.5f, 1.0f, 1.5f, 2.0f) }
  var isMuted by remember(item.uriString) { mutableStateOf(false) }
  var speedIndex by remember(item.uriString) { mutableStateOf(1) }

  val exoPlayer = remember(item.uriString) {
    ExoPlayer.Builder(context).build().apply {
      setMediaItem(Media3Item.fromUri(Uri.parse(item.uriString)))
      repeatMode = Player.REPEAT_MODE_OFF
      prepare()
      playWhenReady = isActive
    }
  }

  // Pause immediately when user swipes away from this page
  LaunchedEffect(isActive) {
    if (!isActive) {
      exoPlayer.pause()
    }
  }

  LaunchedEffect(isMuted) {
    exoPlayer.volume = if (isMuted) 0f else 1f
  }

  LaunchedEffect(speedIndex) {
    exoPlayer.setPlaybackSpeed(speedSteps[speedIndex])
  }

  DisposableEffect(exoPlayer) {
    onDispose {
      exoPlayer.release()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          player = exoPlayer
          useController = true
          setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
          setOnClickListener { onSingleTap() }
        }
      },
      update = { view ->
        if (view.player !== exoPlayer) {
          view.player = exoPlayer
        }
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Floating Mute & Speed Controls pill
    AnimatedVisibility(
      visible = showControlsOverlay,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.TopEnd)
        .statusBarsPadding()
        .padding(top = 60.dp, end = 12.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.65f),
          modifier = Modifier
            .clip(CircleShape)
            .clickable { isMuted = !isMuted },
        ) {
          Icon(
            imageVector = if (isMuted) {
              Icons.AutoMirrored.Filled.VolumeOff
            } else {
              Icons.AutoMirrored.Filled.VolumeUp
            },
            contentDescription = if (isMuted) "Unmute" else "Mute",
            tint = Color.White,
            modifier = Modifier
              .padding(9.dp)
              .size(20.dp),
          )
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.65f),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { speedIndex = (speedIndex + 1) % speedSteps.size },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Speed,
              contentDescription = "Playback speed",
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = formatSpeed(speedSteps[speedIndex]),
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaInfoBottomSheet(
  item: MediaItem,
  onDismiss: () -> Unit,
  onCopyCoordinates: (Double, Double) -> Unit,
  onOpenGoogleMaps: (Double, Double) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val dateStr = remember(item.dateAddedSec) {
    SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault())
      .format(Date(item.dateAddedSec * 1000L))
  }
  val hasGps = item.latitude != null && item.longitude != null

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Media Details & EXIF",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      HorizontalDivider()

      InfoRow(label = "File Name", value = item.displayName)
      InfoRow(label = "Folder", value = item.folderName.ifBlank { "DeshantarCam" })
      InfoRow(label = "Type", value = if (item.isVideo) "Video" else "Photo")
      if (item.width > 0 && item.height > 0) {
        InfoRow(label = "Resolution", value = "${item.width} × ${item.height} px")
      }
      InfoRow(label = "File Size", value = formatFileSize(item.sizeBytes))
      InfoRow(label = "Captured", value = dateStr)

      if (hasGps) {
        val lat = item.latitude!!
        val lng = item.longitude!!
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "GPS Location",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        InfoRow(
          label = "Coordinates",
          value = String.format(Locale.US, "%.6f, %.6f", lat, lng),
        )
        if (item.addressHint.isNotBlank()) {
          InfoRow(label = "Address", value = item.addressHint)
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onCopyCoordinates(lat, lng) },
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy Coords", maxLines = 1)
          }
          Button(
            onClick = { onOpenGoogleMaps(lat, lng) },
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Google Maps", maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun InfoRow(
  label: String,
  value: String,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
    )
  }
}

private data class StampedOriginalPair(
  val stamped: MediaItem,
  val original: MediaItem,
)

private fun stripExtension(name: String): String {
  val dot = name.lastIndexOf('.')
  return if (dot > 0) name.substring(0, dot) else name
}

private fun isRawOriginalName(displayName: String): Boolean {
  return stripExtension(displayName).contains("_RAW_ORIG", ignoreCase = true)
}

private fun extractCompareBaseKey(displayName: String): String {
  val stem = stripExtension(displayName)
  return when {
    stem.endsWith("_RAW_ORIG", ignoreCase = true) -> stem.dropLast("_RAW_ORIG".length)
    stem.endsWith("_STAMP", ignoreCase = true) -> stem.dropLast("_STAMP".length)
    else -> stem
  }.lowercase(Locale.US)
}

private fun findStampedOriginalPair(
  current: MediaItem,
  allItems: List<MediaItem>,
): StampedOriginalPair? {
  if (allItems.size < 2 || current.isVideo) return null
  val baseKey = extractCompareBaseKey(current.displayName)
  if (baseKey.isBlank()) return null

  return if (isRawOriginalName(current.displayName)) {
    val stampedSibling = allItems.firstOrNull { candidate ->
      candidate.uriString != current.uriString &&
        !candidate.isVideo &&
        !isRawOriginalName(candidate.displayName) &&
        extractCompareBaseKey(candidate.displayName) == baseKey
    }
    stampedSibling?.let { StampedOriginalPair(stamped = it, original = current) }
  } else {
    val origSibling = allItems.firstOrNull { candidate ->
      candidate.uriString != current.uriString &&
        !candidate.isVideo &&
        isRawOriginalName(candidate.displayName) &&
        extractCompareBaseKey(candidate.displayName) == baseKey
    }
    origSibling?.let { StampedOriginalPair(stamped = current, original = it) }
  }
}

private fun buildViewerSubtitle(
  item: MediaItem,
  position: Int,
  total: Int,
): String {
  val dateStr = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
    .format(Date(item.dateAddedSec * 1000L))
  return if (total > 1) "$position / $total  •  $dateStr" else dateStr
}

private fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "Unknown"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  return when {
    mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
    else -> String.format(Locale.US, "%.1f KB", kb)
  }
}

private fun formatSpeed(speed: Float): String {
  return if (speed % 1f == 0f) {
    "${speed.toInt()}x"
  } else {
    String.format(Locale.US, "%.1fx", speed)
  }
}
