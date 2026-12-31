package com.fieldcam.gpsmapcamera.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.fieldcam.gpsmapcamera.data.PhysicalLensInfo
import java.util.Locale
import kotlin.math.abs

data class LensZoomChip(
  val zoomValue: Float,
  val label: String,
  val physicalLens: PhysicalLensInfo? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CameraBottomBar(
  // Pro radial dial state
  proExpanded: Boolean,
  onToggleProExpanded: () -> Unit,
  activeProControls: List<ProControlType>,
  onToggleProControl: (ProControlType) -> Unit,
  proState: ProCameraState,
  proMaxFocusDiopters: Float,
  proIsoRange: IntRange,
  proShutterRangeNs: LongRange,
  evRange: IntRange,
  evStepSize: Float,
  onUpdateProState: (ProCameraState) -> Unit,
  meteredIso: Int?,
  meteredShutterNs: Long?,
  meteredFocusDiopters: Float?,
  // Zoom & lens chips
  showZoomDial: Boolean,
  onShowZoomDialChange: (Boolean) -> Unit,
  zoomRatio: Float,
  minZoomRatio: Float,
  maxZoomRatio: Float,
  physicalBackLenses: List<PhysicalLensInfo>,
  selectedLensId: String?,
  isFrontCamera: Boolean,
  onZoomChange: (Float) -> Unit,
  onSelectPhysicalLens: (PhysicalLensInfo?, Float) -> Unit,
  // Mode bar
  activeProfileName: String,
  onOpenProfileDialog: () -> Unit,
  isVideoMode: Boolean,
  isRecordingVideo: Boolean,
  isRecordingPaused: Boolean,
  videoWithVoice: Boolean,
  onSelectVideoMode: (Boolean) -> Unit,
  onToggleVideoVoice: () -> Unit,
  onOpenReports: () -> Unit,
  onSwitchCamera: () -> Unit,
  // Main action row
  lastThumb: Bitmap?,
  lastUri: Uri?,
  previewScale: Float,
  shutterScale: Float,
  uiRot: Float,
  onOpenGallery: () -> Unit,
  onOpenLocations: () -> Unit,
  onTogglePauseResume: () -> Unit,
  onShutterClick: () -> Unit,
  onSnapDuringRecording: () -> Unit,
  onOpenAddGpsStamp: () -> Unit,
  onOpenTemplates: () -> Unit,
  onShowTooltip: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(Color(if (proExpanded || showZoomDial) 0xE80B1017 else 0xCC0E151D))
      .navigationBarsPadding()
      .padding(bottom = 8.dp),
  ) {
    // Photon Camera-style Dual Semi-Circle Pro Wheel (up to 2 active rings at once!)
    ProRadialDialToolbar(
      expanded = proExpanded,
      onToggleExpanded = onToggleProExpanded,
      activeControls = activeProControls,
      onToggleControl = onToggleProControl,
      proState = proState,
      maxFocusDiopters = proMaxFocusDiopters,
      isoRange = proIsoRange,
      shutterRangeNs = proShutterRangeNs,
      evRange = evRange,
      evStepSize = evStepSize,
      onUpdateState = onUpdateProState,
      meteredIso = meteredIso,
      meteredShutterNs = meteredShutterNs,
      meteredFocusDiopters = meteredFocusDiopters,
    )

    // Matching Half-Circle Zoom Dial (opens when tapping active zoom pill)
    HalfCircleZoomDial(
      visible = showZoomDial && !proExpanded,
      zoomRatio = zoomRatio,
      minZoom = minZoomRatio,
      maxZoom = maxZoomRatio.coerceAtLeast(minZoomRatio + 0.5f),
      onZoomChange = onZoomChange,
      onDismiss = { onShowZoomDialChange(false) },
    )

    // Centered Physical Lens + Zoom Preset Pills (0.6x, 1x, 2x, Macro, etc.)
    LensZoomChipsBar(
      minZoomRatio = minZoomRatio,
      maxZoomRatio = maxZoomRatio,
      zoomRatio = zoomRatio,
      physicalBackLenses = physicalBackLenses,
      selectedLensId = selectedLensId,
      isFrontCamera = isFrontCamera,
      uiRot = uiRot,
      onChipClick = { chip, isSelected ->
        if (isSelected) {
          if (proExpanded) onToggleProExpanded()
          onShowZoomDialChange(!showZoomDial)
        } else {
          val targetZoom = chip.zoomValue.coerceIn(minZoomRatio, maxZoomRatio)
          onSelectPhysicalLens(chip.physicalLens, targetZoom)
        }
      },
      onChipLongClick = { chip ->
        val phys = chip.physicalLens
        if (phys != null) {
          val rawTag = if (phys.supportsRawDng) " • RAW" else ""
          onShowTooltip("${phys.label} (${String.format(Locale.US, "%.1f", phys.focalLengthMm)}mm$rawTag)")
        } else {
          if (proExpanded) onToggleProExpanded()
          onShowZoomDialChange(!showZoomDial)
        }
      },
    )

    // Clean Mode Bar: Profile | PHOTO | VIDEO | Audio | Reports | Switch
    CameraModeSwitcherBar(
      activeProfileName = activeProfileName,
      isVideoMode = isVideoMode,
      isRecordingVideo = isRecordingVideo,
      videoWithVoice = videoWithVoice,
      uiRot = uiRot,
      onOpenProfileDialog = onOpenProfileDialog,
      onSelectVideoMode = onSelectVideoMode,
      onToggleVideoVoice = onToggleVideoVoice,
      onOpenReports = onOpenReports,
      onSwitchCamera = onSwitchCamera,
      onShowTooltip = onShowTooltip,
    )

    // Main Action Row: Preview | Map Data / Pause | Shutter/Record | Add Stamp / Snap | Template
    CameraShutterActionBar(
      isVideoMode = isVideoMode,
      isRecordingVideo = isRecordingVideo,
      isRecordingPaused = isRecordingPaused,
      lastThumb = lastThumb,
      lastUri = lastUri,
      previewScale = previewScale,
      shutterScale = shutterScale,
      uiRot = uiRot,
      onOpenGallery = onOpenGallery,
      onOpenLocations = onOpenLocations,
      onTogglePauseResume = onTogglePauseResume,
      onShutterClick = onShutterClick,
      onSnapDuringRecording = onSnapDuringRecording,
      onOpenAddGpsStamp = onOpenAddGpsStamp,
      onOpenTemplates = onOpenTemplates,
      onShowTooltip = onShowTooltip,
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LensZoomChipsBar(
  minZoomRatio: Float,
  maxZoomRatio: Float,
  zoomRatio: Float,
  physicalBackLenses: List<PhysicalLensInfo>,
  selectedLensId: String?,
  isFrontCamera: Boolean,
  uiRot: Float,
  onChipClick: (LensZoomChip, Boolean) -> Unit,
  onChipLongClick: (LensZoomChip) -> Unit,
  modifier: Modifier = Modifier,
) {
  val zoomPresets = remember(minZoomRatio, maxZoomRatio, physicalBackLenses, isFrontCamera) {
    if (!isFrontCamera && physicalBackLenses.size > 1) {
      val list = mutableListOf<LensZoomChip>()
      physicalBackLenses.forEach { lens ->
        val targetZ = lens.opticalMultiplier.coerceIn(minZoomRatio, maxZoomRatio)
        list += LensZoomChip(targetZ, lens.label, lens)
      }
      listOf(2f, 3f, 5f).forEach { z ->
        if (maxZoomRatio >= z && list.none { abs(it.zoomValue - z) < 0.28f && it.physicalLens?.isMacro != true }) {
          list += LensZoomChip(z, "${z.toInt()}x", null)
        }
      }
      list.sortedWith(compareBy({ it.physicalLens?.isMacro == true }, { it.zoomValue }))
    } else {
      buildList {
        if (minZoomRatio <= 0.85f) {
          val uw = ((minZoomRatio * 10f).toInt() / 10f).coerceAtLeast(0.5f)
          add(LensZoomChip(uw, "${uw}x"))
        }
        add(LensZoomChip(1f, "1x"))
        if (maxZoomRatio >= 2f) add(LensZoomChip(2f, "2x"))
        if (maxZoomRatio >= 3f) add(LensZoomChip(3f, "3x"))
        if (maxZoomRatio >= 5f) add(LensZoomChip(5f, "5x"))
      }
    }
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
  ) {
    zoomPresets.forEach { chip ->
      val phys = chip.physicalLens
      val isSelected = if (phys != null && selectedLensId != null) {
        selectedLensId == phys.id && abs(zoomRatio - chip.zoomValue) < 0.3f
      } else {
        abs(zoomRatio - chip.zoomValue) < 0.22f
      }
      val displayTxt = if (isSelected && phys?.isMacro != true && abs(zoomRatio - chip.zoomValue) >= 0.08f) {
        String.format(Locale.US, "%.1fx", zoomRatio)
      } else {
        chip.label
      }
      Box(
        modifier = Modifier
          .graphicsLayer { rotationZ = uiRot }
          .height(28.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(if (isSelected) DeshantarAmber else Color.White.copy(alpha = 0.14f))
          .combinedClickable(
            onClick = { onChipClick(chip, isSelected) },
            onLongClick = { onChipLongClick(chip) },
          )
          .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          displayTxt,
          color = if (isSelected) Color(0xFF1A1000) else Color.White,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CameraModeSwitcherBar(
  activeProfileName: String,
  isVideoMode: Boolean,
  isRecordingVideo: Boolean,
  videoWithVoice: Boolean,
  uiRot: Float,
  onOpenProfileDialog: () -> Unit,
  onSelectVideoMode: (Boolean) -> Unit,
  onToggleVideoVoice: () -> Unit,
  onOpenReports: () -> Unit,
  onSwitchCamera: () -> Unit,
  onShowTooltip: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .clip(RoundedCornerShape(10.dp))
        .background(Color.White.copy(alpha = 0.10f))
        .combinedClickable(
          onClick = onOpenProfileDialog,
          onLongClick = { onShowTooltip("One-Tap Project / Site Profiles") },
        )
        .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
      Icon(Icons.Default.Layers, contentDescription = "Site Profile", tint = DeshantarAmber, modifier = Modifier.size(14.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        activeProfileName.take(8).uppercase(),
        color = Color.White,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "PHOTO",
        color = if (!isVideoMode) Color.Black else Color.White.copy(alpha = 0.72f),
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(if (!isVideoMode) DeshantarAmber else Color.Transparent)
          .combinedClickable(
            enabled = !isRecordingVideo,
            onClick = { onSelectVideoMode(false) },
            onLongClick = { onShowTooltip("Photo Capture Mode") },
          )
          .padding(horizontal = 12.dp, vertical = 4.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = "VIDEO",
        color = if (isVideoMode) Color.White else Color.White.copy(alpha = 0.72f),
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(if (isVideoMode) Color(0xFFDC2626) else Color.Transparent)
          .combinedClickable(
            enabled = !isRecordingVideo,
            onClick = { onSelectVideoMode(true) },
            onLongClick = { onShowTooltip("Video Recording Mode (with Live GPS Stamp)") },
          )
          .padding(horizontal = 12.dp, vertical = 4.dp),
      )
      if (isVideoMode) {
        TooltipIconButton(
          rotationDeg = uiRot,
          onLongClick = { onShowTooltip(if (videoWithVoice) "Video Microphone: On" else "Video Microphone: Muted") },
          onClick = { if (!isRecordingVideo) onToggleVideoVoice() },
        ) {
          Icon(
            if (videoWithVoice) Icons.Default.Mic else Icons.Default.MicOff,
            contentDescription = "Video Audio",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .background(Color.White.copy(alpha = 0.10f))
          .combinedClickable(
            onClick = onOpenReports,
            onLongClick = { onShowTooltip("PDF, Before/After & KML/KMZ Reports") },
          )
          .padding(horizontal = 8.dp, vertical = 5.dp),
      ) {
        Icon(Icons.Default.Assessment, contentDescription = "Reports", tint = DeshantarAmberBright, modifier = Modifier.size(14.dp))
      }
      TooltipIconButton(
        rotationDeg = uiRot,
        onLongClick = { onShowTooltip("Switch Front / Rear Camera") },
        onClick = { if (!isRecordingVideo) onSwitchCamera() },
      ) {
        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White, modifier = Modifier.size(20.dp))
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CameraShutterActionBar(
  isVideoMode: Boolean,
  isRecordingVideo: Boolean,
  isRecordingPaused: Boolean,
  lastThumb: Bitmap?,
  lastUri: Uri?,
  previewScale: Float,
  shutterScale: Float,
  uiRot: Float,
  onOpenGallery: () -> Unit,
  onOpenLocations: () -> Unit,
  onTogglePauseResume: () -> Unit,
  onShutterClick: () -> Unit,
  onSnapDuringRecording: () -> Unit,
  onOpenAddGpsStamp: () -> Unit,
  onOpenTemplates: () -> Unit,
  onShowTooltip: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .graphicsLayer { rotationZ = uiRot }
        .combinedClickable(
          onClick = onOpenGallery,
          onLongClick = { onShowTooltip("Preview Gallery & Photo Map") },
        ),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .graphicsLayer { scaleX = previewScale; scaleY = previewScale }
          .clip(CircleShape)
          .background(Color(0xFF1E293B))
          .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (lastThumb != null) {
          Image(
            bitmap = lastThumb.asImageBitmap(),
            contentDescription = "Preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else if (lastUri != null) {
          Image(
            painter = rememberAsyncImagePainter(lastUri),
            contentDescription = "Preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(Icons.Default.PhotoLibrary, contentDescription = "Preview", tint = Color.White)
        }
      }
      Text("Preview", color = Color.White, fontSize = 10.sp)
    }

    if (isRecordingVideo) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .graphicsLayer { rotationZ = uiRot }
          .combinedClickable(
            onClick = onTogglePauseResume,
            onLongClick = { onShowTooltip(if (isRecordingPaused) "Resume Video Recording" else "Pause Video Recording") },
          ),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (isRecordingPaused) Color(0xFFFACC15) else Color.White.copy(alpha = 0.22f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
            contentDescription = if (isRecordingPaused) "Resume" else "Pause",
            tint = if (isRecordingPaused) Color.Black else Color.White,
          )
        }
        Text(if (isRecordingPaused) "Resume" else "Pause", color = Color.White, fontSize = 10.sp)
      }
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .graphicsLayer { rotationZ = uiRot }
          .combinedClickable(
            onClick = onOpenLocations,
            onLongClick = { onShowTooltip("Edit Address & Saved Map Locations") },
          ),
      ) {
        Icon(Icons.Default.LocationOn, contentDescription = "Map Data", tint = DeshantarAmberBright)
        Text("Map Data", color = Color.White, fontSize = 10.sp)
      }
    }

    // Shutter / Record / Stop Button
    Box(
      modifier = Modifier
        .size(72.dp)
        .graphicsLayer { scaleX = shutterScale; scaleY = shutterScale }
        .clip(CircleShape)
        .border(4.dp, if (isRecordingVideo) Color(0xFFEF4444) else Color.White, CircleShape)
        .padding(6.dp)
        .combinedClickable(
          onClick = onShutterClick,
          onLongClick = {
            onShowTooltip(
              when {
                isRecordingVideo -> "Stop Video Recording"
                isVideoMode -> "Start Video Recording"
                else -> "Capture Photo"
              }
            )
          },
        ),
      contentAlignment = Alignment.Center,
    ) {
      if (isRecordingVideo) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFEF4444)),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(if (isVideoMode) Color(0xFFDC2626) else DeshantarAmber),
        )
      }
    }

    if (isRecordingVideo) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .graphicsLayer { rotationZ = uiRot }
          .combinedClickable(
            onClick = onSnapDuringRecording,
            onLongClick = { onShowTooltip("Snap GPS-Stamped Photo While Recording") },
          ),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.PhotoCamera,
            contentDescription = "Snap Photo",
            tint = Color.Black,
          )
        }
        Text("Snap", color = Color.White, fontSize = 10.sp)
      }
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .graphicsLayer { rotationZ = uiRot }
          .combinedClickable(
            onClick = onOpenAddGpsStamp,
            onLongClick = { onShowTooltip("Add GPS Stamp to Existing Photos & Videos") },
          ),
      ) {
        Icon(Icons.Default.AddLocationAlt, contentDescription = "Add GPS Stamp", tint = DeshantarAmber)
        Text(
          "Add Stamp",
          color = Color.White,
          fontSize = 10.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .graphicsLayer { rotationZ = uiRot }
        .combinedClickable(
          onClick = onOpenTemplates,
          onLongClick = { onShowTooltip("Stamp Templates & Customizer") },
        ),
    ) {
      Icon(Icons.Default.Style, contentDescription = "Template", tint = DeshantarAmber)
      Text("Template", color = Color.White, fontSize = 10.sp)
    }
  }
}
