package com.fieldcam.gpsmapcamera.ui.components

import androidx.camera.core.ImageCapture
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fieldcam.gpsmapcamera.model.GridMode
import com.fieldcam.gpsmapcamera.model.LiveLocationState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Measures the child with swapped width/height constraints on quarter-turn rotations (±90°)
 * and rotates it via graphicsLayer so landscape badges reserve proper layout height and
 * never overlap neighboring toolbar items.
 */
fun Modifier.rotateLayout(angleDeg: Float): Modifier = layout { measurable, constraints ->
  val isQuarterTurn = abs(angleDeg) > 45f && abs(angleDeg) < 135f
  val childConstraints = if (isQuarterTurn) {
    constraints.copy(
      minWidth = constraints.minHeight,
      maxWidth = constraints.maxHeight,
      minHeight = constraints.minWidth,
      maxHeight = constraints.maxWidth,
    )
  } else constraints

  val placeable = measurable.measure(childConstraints)
  val layoutW = if (isQuarterTurn) placeable.height else placeable.width
  val layoutH = if (isQuarterTurn) placeable.width else placeable.height

  layout(layoutW, layoutH) {
    placeable.placeWithLayer(
      x = (layoutW - placeable.width) / 2,
      y = (layoutH - placeable.height) / 2,
    ) {
      rotationZ = angleDeg
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TooltipIconButton(
  rotationDeg: Float,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(38.dp)
      .graphicsLayer { rotationZ = rotationDeg }
      .clip(CircleShape)
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

/**
 * Floating pill top toolbar capsule: Flash • Aspect Ratio • Timer • Grid • More/Settings.
 * Only icons and labels rotate in place; the capsule remains pinned horizontally at top.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingTopToolbar(
  flashMode: Int,
  aspectRatioLabel: String,
  timerSeconds: Int,
  gridMode: GridMode,
  activeTopMenu: String,
  hasMoreActive: Boolean,
  uiRot: Float,
  onCycleFlash: () -> Unit,
  onToggleAspectMenu: () -> Unit,
  onToggleTimerMenu: () -> Unit,
  onCycleGrid: () -> Unit,
  onToggleMoreMenu: () -> Unit,
  onShowTooltip: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(28.dp),
    color = Color(0xB80E151D),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // 1. Flash (bare icon — rotates in place)
      val flashLabel = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> "Flash: On"
        ImageCapture.FLASH_MODE_OFF -> "Flash: Off"
        else -> "Flash: Auto"
      }
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .combinedClickable(
            onClick = onCycleFlash,
            onLongClick = { onShowTooltip(flashLabel) },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = when (flashMode) {
            ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
            ImageCapture.FLASH_MODE_OFF -> Icons.Default.FlashOff
            else -> Icons.Default.FlashAuto
          },
          contentDescription = flashLabel,
          tint = when (flashMode) {
            ImageCapture.FLASH_MODE_ON -> DeshantarAmberBright
            ImageCapture.FLASH_MODE_OFF -> Color.White.copy(alpha = 0.6f)
            else -> Color.White
          },
          modifier = Modifier.size(21.dp).graphicsLayer { rotationZ = uiRot },
        )
      }

      // 2. Aspect Ratio (bare label — rotates in place)
      val ratioOpen = activeTopMenu == "aspect"
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .combinedClickable(
            onClick = onToggleAspectMenu,
            onLongClick = { onShowTooltip("Aspect Ratio ($aspectRatioLabel)") },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = aspectRatioLabel,
          color = if (ratioOpen) DeshantarAmberBright else Color.White,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          modifier = Modifier.graphicsLayer { rotationZ = uiRot },
        )
      }

      // 3. Timer (bare icon/seconds — rotates in place)
      val timerOpen = activeTopMenu == "timer"
      val timerActive = timerSeconds > 0
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .combinedClickable(
            onClick = onToggleTimerMenu,
            onLongClick = { onShowTooltip("Shutter Timer") },
          ),
        contentAlignment = Alignment.Center,
      ) {
        if (timerActive) {
          Text(
            "${timerSeconds}s",
            color = DeshantarAmberBright,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.graphicsLayer { rotationZ = uiRot },
          )
        } else {
          Icon(
            Icons.Default.Timer,
            contentDescription = "Timer",
            tint = if (timerOpen) DeshantarAmberBright else Color.White,
            modifier = Modifier.size(21.dp).graphicsLayer { rotationZ = uiRot },
          )
        }
      }

      // 4. Grid (direct toggle: Off -> 3x3 -> 4x4)
      val gridOn = gridMode != GridMode.NONE
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .combinedClickable(
            onClick = onCycleGrid,
            onLongClick = { onShowTooltip("Grid: ${gridMode.label}") },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.GridOn,
          contentDescription = "Grid",
          tint = if (gridOn) DeshantarAmberBright else Color.White.copy(alpha = 0.85f),
          modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = uiRot },
        )
      }

      // 5. More / Settings (FX Filters, QR Scanner & Settings)
      val moreOpen = activeTopMenu == "more" || activeTopMenu == "fx"
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .combinedClickable(
            onClick = onToggleMoreMenu,
            onLongClick = { onShowTooltip("FX Filters, QR & Settings") },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Settings,
          contentDescription = "More tools & Settings",
          tint = if (moreOpen || hasMoreActive) DeshantarAmberBright else Color.White,
          modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = uiRot },
        )
      }
    }
  }
}

/**
 * Live recording timer pill. Uses [rotateLayout] so landscape rotation reserves proper
 * layout height and never overlaps the top toolbar capsule.
 */
@Composable
fun RecTimerBadge(
  recordingSeconds: Int,
  isRecordingPaused: Boolean,
  targetUiRotationDeg: Float,
  modifier: Modifier = Modifier,
) {
  val mins = recordingSeconds / 60
  val secs = recordingSeconds % 60
  val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)
  Row(
    modifier = modifier
      .padding(vertical = 4.dp)
      .rotateLayout(targetUiRotationDeg)
      .clip(RoundedCornerShape(16.dp))
      .background(if (isRecordingPaused) Color(0xFFD97706) else Color(0xFFDC2626))
      .padding(horizontal = 11.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White))
    Text(
      text = if (isRecordingPaused) "PAUSED $formattedTime" else "REC $formattedTime",
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      maxLines = 1,
    )
  }
}

/**
 * Long-press tooltip banner using [rotateLayout] so landscape rotation never overlaps the
 * top toolbar capsule.
 */
@Composable
fun TooltipBanner(
  text: String,
  targetUiRotationDeg: Float,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0xFF0F172A).copy(alpha = 0.96f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .padding(vertical = 4.dp)
      .rotateLayout(targetUiRotationDeg)
      .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp)),
  ) {
    Text(
      text = text,
      color = Color.White,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
    )
  }
}

/**
 * GPS accuracy warning gate (>20m) and compact GNSS satellite / speed / bearing status chips.
 */
@Composable
fun GnssStatusChips(
  liveLoc: LiveLocationState,
  modifier: Modifier = Modifier,
) {
  val poorGps = liveLoc.hasFix && liveLoc.accuracyMeters > 20f
  val hasGnssChips = liveLoc.satellitesUsed > 0 ||
    liveLoc.satellitesInView > 0 ||
    liveLoc.speedMps > 0.5f ||
    liveLoc.hasBearing
  if (!poorGps && !hasGnssChips) return

  Row(
    modifier = modifier.padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (poorGps) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xCC7F1D1D),
        border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.6f)),
      ) {
        Text(
          text = "⚠ Weak GPS (±${liveLoc.accuracyMeters.toInt()}m)",
          color = Color(0xFFFECACA),
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
    if (hasGnssChips) {
      val parts = buildList {
        if (liveLoc.satellitesUsed > 0 || liveLoc.satellitesInView > 0) {
          add("🛰 ${liveLoc.satellitesUsed}/${liveLoc.satellitesInView}")
        }
        if (liveLoc.speedMps > 0.5f) {
          add(String.format(Locale.US, "%.1f km/h", liveLoc.speedMps * 3.6f))
        }
        if (liveLoc.hasBearing) {
          add("${liveLoc.bearingDeg.toInt()}°")
        }
      }
      if (parts.isNotEmpty()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xA60E151D),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Text(
            text = parts.joinToString(" • "),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }
  }
}

/**
 * Animated corner-bracket focus reticle paired with an inline vertical EV/brightness drag slider.
 * Automatically flips sides near the right viewfinder edge and clamps within bounds.
 */
@Composable
fun FocusReticleAndEvSlider(
  tapOffset: Offset,
  focusLocked: Boolean,
  focusAlpha: Animatable<Float, AnimationVector1D>,
  focusScale: Animatable<Float, AnimationVector1D>,
  showEvSlider: Boolean,
  evIndex: Int,
  evMinIndex: Int,
  evMaxIndex: Int,
  evStepSize: Float,
  evLocked: Boolean,
  isDraggingEvSlider: Boolean,
  viewfinderSize: IntSize,
  onDraggingChange: (Boolean) -> Unit,
  onEvIndexChange: (Int) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val reticleColor = if (focusLocked) DeshantarAmberBright else DeshantarAmber
  val a = focusAlpha.value.coerceIn(0f, 1f)
  val s = focusScale.value

  Canvas(modifier = Modifier.fillMaxSize()) {
    val half = 34.dp.toPx() * s
    val arm = 12.dp.toPx() * s
    val strokeW = (if (focusLocked) 2.8.dp else 2.2.dp).toPx()
    val col = reticleColor.copy(alpha = a)
    val l = tapOffset.x - half
    val r = tapOffset.x + half
    val t = tapOffset.y - half
    val b = tapOffset.y + half

    // Top-left bracket
    drawLine(col, Offset(l, t), Offset(l + arm, t), strokeW, StrokeCap.Round)
    drawLine(col, Offset(l, t), Offset(l, t + arm), strokeW, StrokeCap.Round)
    // Top-right bracket
    drawLine(col, Offset(r, t), Offset(r - arm, t), strokeW, StrokeCap.Round)
    drawLine(col, Offset(r, t), Offset(r, t + arm), strokeW, StrokeCap.Round)
    // Bottom-left bracket
    drawLine(col, Offset(l, b), Offset(l + arm, b), strokeW, StrokeCap.Round)
    drawLine(col, Offset(l, b), Offset(l, b - arm), strokeW, StrokeCap.Round)
    // Bottom-right bracket
    drawLine(col, Offset(r, b), Offset(r - arm, b), strokeW, StrokeCap.Round)
    drawLine(col, Offset(r, b), Offset(r, b - arm), strokeW, StrokeCap.Round)

    // Crisp center dot
    drawCircle(
      color = col.copy(alpha = a * 0.85f),
      radius = (if (focusLocked) 4.dp else 2.8.dp).toPx(),
      center = tapOffset,
    )
  }

  if (showEvSlider && evMaxIndex > evMinIndex && viewfinderSize.width > 0 && viewfinderSize.height > 0) {
    val density = LocalDensity.current
    val latestEvIndex by rememberUpdatedState(evIndex)
    val latestEvMin by rememberUpdatedState(evMinIndex)
    val latestEvMax by rememberUpdatedState(evMaxIndex)
    val sliderW = 42.dp
    val sliderH = 132.dp
    val trackH = 104.dp
    val knobSize = 20.dp
    val labelH = 20.dp
    val labelGap = 4.dp
    val gap = 8.dp
    val edgePad = 10.dp
    val topSafe = if (focusLocked) 42.dp else 10.dp
    val reticleHalfPx = with(density) { 34.dp.toPx() * s }
    val sliderWPx = with(density) { sliderW.toPx() }
    val sliderHPx = with(density) { sliderH.toPx() }
    val travelHPx = with(density) { (trackH - knobSize).toPx() }.coerceAtLeast(1f)
    val gapPx = with(density) { gap.toPx() }
    val edgePadPx = with(density) { edgePad.toPx() }
    val topSafePx = with(density) { topSafe.toPx() }

    val rightX = tapOffset.x + reticleHalfPx + gapPx
    val rawX = if (rightX + sliderWPx <= viewfinderSize.width - edgePadPx) {
      rightX
    } else {
      tapOffset.x - reticleHalfPx - gapPx - sliderWPx
    }
    val maxX = (viewfinderSize.width - sliderWPx - edgePadPx).coerceAtLeast(edgePadPx)
    val clampedX = rawX.coerceIn(edgePadPx, maxX)

    val rawY = tapOffset.y - with(density) { (labelH + labelGap + trackH / 2f).toPx() }
    val maxY = (viewfinderSize.height - sliderHPx - edgePadPx).coerceAtLeast(topSafePx)
    val clampedY = rawY.coerceIn(topSafePx, maxY)

    val evRangeSpan = (evMaxIndex - evMinIndex).coerceAtLeast(1)
    val fraction = ((evIndex - evMinIndex).toFloat() / evRangeSpan).coerceIn(0f, 1f)
    val zeroFraction = ((0 - evMinIndex).toFloat() / evRangeSpan).coerceIn(0f, 1f)
    val evDisplayVal = evIndex * evStepSize
    val showReadout = isDraggingEvSlider || evIndex != 0
    val sliderEnabled = !evLocked
    var dragEvFloat by remember { mutableFloatStateOf(evIndex.toFloat()) }

    Column(
      modifier = Modifier
        .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
        .width(sliderW)
        .height(sliderH)
        .graphicsLayer { alpha = a * (if (sliderEnabled) 1f else 0.45f) }
        .pointerInput(tapOffset, sliderEnabled) {
          if (!sliderEnabled) return@pointerInput
          detectVerticalDragGestures(
            onDragStart = {
              dragEvFloat = latestEvIndex.toFloat()
              onDraggingChange(true)
            },
            onDragEnd = { onDraggingChange(false) },
            onDragCancel = { onDraggingChange(false) },
            onVerticalDrag = { change, dragAmount ->
              change.consume()
              val span = (latestEvMax - latestEvMin).coerceAtLeast(1)
              dragEvFloat = (dragEvFloat - (dragAmount / travelHPx) * span)
                .coerceIn(latestEvMin.toFloat(), latestEvMax.toFloat())
              val nextEv = dragEvFloat.roundToInt().coerceIn(latestEvMin, latestEvMax)
              if (nextEv != latestEvIndex) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onEvIndexChange(nextEv)
              }
            },
          )
        },
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier.height(labelH),
        contentAlignment = Alignment.Center,
      ) {
        if (showReadout) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Black.copy(alpha = 0.62f))
              .padding(horizontal = 5.dp, vertical = 1.dp),
          ) {
            Text(
              text = String.format(Locale.US, "%+.1f", evDisplayVal),
              color = DeshantarAmberBright,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }
      Spacer(Modifier.height(labelGap))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(trackH),
        contentAlignment = Alignment.TopCenter,
      ) {
        val travelH = trackH - knobSize
        val knobOffsetY = travelH * (1f - fraction)
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .padding(vertical = knobSize / 2),
        ) {
          val cx = size.width / 2f
          val trackW = 2.4.dp.toPx()
          val haloW = 4.2.dp.toPx()
          drawLine(
            color = Color.Black.copy(alpha = 0.38f),
            start = Offset(cx, 0f),
            end = Offset(cx, size.height),
            strokeWidth = haloW,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(cx, 0f),
            end = Offset(cx, size.height),
            strokeWidth = trackW,
            cap = StrokeCap.Round,
          )
          val zeroY = size.height * (1f - zeroFraction)
          val currY = size.height * (1f - fraction)
          if (abs(currY - zeroY) > 1f) {
            drawLine(
              color = reticleColor,
              start = Offset(cx, zeroY),
              end = Offset(cx, currY),
              strokeWidth = trackW,
              cap = StrokeCap.Round,
            )
          }
          drawLine(
            color = Color.White.copy(alpha = 0.72f),
            start = Offset(cx - 4.dp.toPx(), zeroY),
            end = Offset(cx + 4.dp.toPx(), zeroY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
        Box(
          modifier = Modifier
            .offset(y = knobOffsetY)
            .size(knobSize)
            .clip(CircleShape)
            .background(Color(0xD90E151D))
            .border(1.4.dp, reticleColor, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Brightness6,
            contentDescription = "Exposure Brightness",
            tint = reticleColor,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}
