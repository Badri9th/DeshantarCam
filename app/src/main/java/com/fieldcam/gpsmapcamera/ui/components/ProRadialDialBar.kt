package com.fieldcam.gpsmapcamera.ui.components

import android.hardware.camera2.CaptureRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.Iso
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val DeshantarAmber = Color(0xFFFFA726)
val DeshantarAmberBright = Color(0xFFFFD166)
val ProPanelBg = Color(0xDB0E151D)
val ProPanelBorder = Color(0x28FFFFFF)

enum class ProControlType(
  val shortLabel: String,
  val fullLabel: String,
  val icon: ImageVector,
) {
  FOCUS("MF", "Focus", Icons.Default.CenterFocusWeak),
  SHUTTER("S", "Shutter", Icons.Default.ShutterSpeed),
  ISO("ISO", "ISO", Icons.Default.Iso),
  EXPOSURE("EV", "Exposure", Icons.Default.Exposure),
  WHITE_BALANCE("WB", "White Balance", Icons.Default.WbSunny),
}

data class ProWbOption(
  val label: String,
  val kelvinHint: String,
  val awbMode: Int,
)

val ProWbOptions: List<ProWbOption> = listOf(
  ProWbOption("AUTO", "Auto", CaptureRequest.CONTROL_AWB_MODE_AUTO),
  ProWbOption("2800K", "Tungsten", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT),
  ProWbOption("4000K", "Fluor", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT),
  ProWbOption("5500K", "Daylight", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT),
  ProWbOption("6500K", "Cloudy", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
  ProWbOption("7500K", "Shade", CaptureRequest.CONTROL_AWB_MODE_SHADE),
)

data class ProCameraState(
  val focusDistance: Float? = null,      // null = AF, otherwise diopters (0f = infinity)
  val shutterTimeNs: Long? = null,       // null = Auto, otherwise nanoseconds
  val iso: Int? = null,                  // null = Auto
  val evIndex: Int = 0,                  // 0 = Auto/neutral
  val wbIndex: Int = 0,                  // 0 = AUTO
) {
  val hasAnyManualOverride: Boolean
    get() = focusDistance != null || shutterTimeNs != null || iso != null || wbIndex != 0
}

fun formatShutterSpeed(ns: Long?): String {
  if (ns == null) return "AUTO"
  val sec = ns / 1_000_000_000.0
  return if (sec >= 0.8) {
    String.format(Locale.US, "%.1f\"", sec).replace(".0\"", "\"")
  } else {
    val denom = (1.0 / sec).roundToInt().coerceAtLeast(1)
    "1/$denom"
  }
}

fun formatFocusDistance(diopters: Float?): String {
  if (diopters == null) return "AF"
  if (diopters <= 0.05f) return "∞"
  val meters = 1f / diopters
  return if (meters >= 1.5f) {
    String.format(Locale.US, "%.1fm", meters)
  } else {
    String.format(Locale.US, "%.0fcm", meters * 100f)
  }
}

@Composable
fun ProRadialDialToolbar(
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  activeControl: ProControlType?,
  onSelectControl: (ProControlType?) -> Unit,
  proState: ProCameraState,
  maxFocusDiopters: Float,
  isoRange: IntRange,
  shutterRangeNs: LongRange,
  evRange: IntRange,
  evStepSize: Float,
  onUpdateState: (ProCameraState) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val arrowRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(220),
    label = "proArrowRot",
  )

  val focusSteps = remember(maxFocusDiopters) {
    val maxD = maxFocusDiopters.coerceAtLeast(1f)
    buildList<Float?> {
      add(null) // Auto
      val count = 16
      for (i in 0..count) {
        add((maxD * i) / count.toFloat())
      }
    }
  }

  val shutterSteps = remember(shutterRangeNs) {
    val candidates = listOf(
      250_000L,       // 1/4000
      500_000L,       // 1/2000
      1_000_000L,     // 1/1000
      2_000_000L,     // 1/500
      4_000_000L,     // 1/250
      8_000_000L,     // 1/125
      16_666_667L,    // 1/60
      33_333_333L,    // 1/30
      66_666_667L,    // 1/15
      125_000_000L,   // 1/8
      250_000_000L,   // 1/4
      500_000_000L,   // 1/2
      1_000_000_000L, // 1"
    ).filter { it in shutterRangeNs }
    listOf<Long?>(null) + candidates.ifEmpty { listOf(16_666_667L, 33_333_333L, 8_000_000L) }
  }

  val isoSteps = remember(isoRange) {
    val candidates = listOf(50, 80, 100, 160, 200, 320, 400, 640, 800, 1250, 1600, 2500, 3200, 6400)
      .filter { it in isoRange }
    listOf<Int?>(null) + candidates.ifEmpty { listOf(100, 200, 400, 800, 1600) }
  }

  val evSteps = remember(evRange) {
    evRange.toList().ifEmpty { listOf(-4, -3, -2, -1, 0, 1, 2, 3, 4) }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Curved Radial Scrub Dial (appears smoothly above the 5 Pro icons)
    AnimatedVisibility(
      visible = expanded && activeControl != null,
      enter = fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(140)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom),
    ) {
      val ctrl = activeControl ?: return@AnimatedVisibility
      val (labels, selectedIdx, isAuto) = when (ctrl) {
        ProControlType.FOCUS -> {
          val idx = focusSteps.indexOfFirst { it == proState.focusDistance }.coerceAtLeast(0)
          Triple(focusSteps.map(::formatFocusDistance), idx, proState.focusDistance == null)
        }
        ProControlType.SHUTTER -> {
          val idx = shutterSteps.indexOfFirst { it == proState.shutterTimeNs }.coerceAtLeast(0)
          Triple(shutterSteps.map(::formatShutterSpeed), idx, proState.shutterTimeNs == null)
        }
        ProControlType.ISO -> {
          val idx = isoSteps.indexOfFirst { it == proState.iso }.coerceAtLeast(0)
          Triple(isoSteps.map { it?.toString() ?: "AUTO" }, idx, proState.iso == null)
        }
        ProControlType.EXPOSURE -> {
          val idx = evSteps.indexOfFirst { it == proState.evIndex }.coerceAtLeast(evSteps.indexOf(0).coerceAtLeast(0))
          val fmt = evSteps.map { e ->
            val v = e * evStepSize
            if (e == 0) "0.0" else String.format(Locale.US, "%+.1f", v)
          }
          Triple(fmt, idx, proState.evIndex == 0)
        }
        ProControlType.WHITE_BALANCE -> {
          val idx = proState.wbIndex.coerceIn(0, ProWbOptions.lastIndex)
          Triple(ProWbOptions.map { it.label }, idx, idx == 0)
        }
      }

      val applyIndex: (Int) -> Unit = { newIdx ->
        val clamped = newIdx.coerceIn(0, labels.lastIndex)
        if (clamped != selectedIdx) {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          when (ctrl) {
            ProControlType.FOCUS -> onUpdateState(proState.copy(focusDistance = focusSteps[clamped]))
            ProControlType.SHUTTER -> onUpdateState(proState.copy(shutterTimeNs = shutterSteps[clamped]))
            ProControlType.ISO -> onUpdateState(proState.copy(iso = isoSteps[clamped]))
            ProControlType.EXPOSURE -> onUpdateState(proState.copy(evIndex = evSteps[clamped]))
            ProControlType.WHITE_BALANCE -> onUpdateState(proState.copy(wbIndex = clamped))
          }
        }
      }

      val resetToAuto: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        when (ctrl) {
          ProControlType.FOCUS -> onUpdateState(proState.copy(focusDistance = null))
          ProControlType.SHUTTER -> onUpdateState(proState.copy(shutterTimeNs = null))
          ProControlType.ISO -> onUpdateState(proState.copy(iso = null))
          ProControlType.EXPOSURE -> onUpdateState(proState.copy(evIndex = 0))
          ProControlType.WHITE_BALANCE -> onUpdateState(proState.copy(wbIndex = 0))
        }
      }

      CurvedRadialScrubDial(
        title = ctrl.fullLabel,
        valueText = labels[selectedIdx],
        subtitleText = if (ctrl == ProControlType.WHITE_BALANCE) ProWbOptions[selectedIdx].kelvinHint else null,
        itemCount = labels.size,
        selectedIndex = selectedIdx,
        isAuto = isAuto,
        onSelectIndex = applyIndex,
        onResetAuto = resetToAuto,
        onClose = { onSelectControl(null) },
      )
    }

    // 2. Collapsible 5-icon Pro Toolbar (Focus, Shutter, ISO, Exposure, White Balance)
    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn(tween(180)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(140)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Bottom),
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = ProPanelBg,
        border = BorderStroke(1.dp, ProPanelBorder),
        modifier = Modifier
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ProControlType.entries.forEach { ctrl ->
            val isSelected = activeControl == ctrl
            val valueLabel = when (ctrl) {
              ProControlType.FOCUS -> formatFocusDistance(proState.focusDistance)
              ProControlType.SHUTTER -> formatShutterSpeed(proState.shutterTimeNs)
              ProControlType.ISO -> proState.iso?.toString() ?: "AUTO"
              ProControlType.EXPOSURE -> {
                if (proState.evIndex == 0) "0.0" else String.format(Locale.US, "%+.1f", proState.evIndex * evStepSize)
              }
              ProControlType.WHITE_BALANCE -> ProWbOptions.getOrNull(proState.wbIndex)?.label ?: "AUTO"
            }
            val isModified = when (ctrl) {
              ProControlType.FOCUS -> proState.focusDistance != null
              ProControlType.SHUTTER -> proState.shutterTimeNs != null
              ProControlType.ISO -> proState.iso != null
              ProControlType.EXPOSURE -> proState.evIndex != 0
              ProControlType.WHITE_BALANCE -> proState.wbIndex != 0
            }

            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) DeshantarAmber.copy(alpha = 0.22f) else Color.Transparent)
                .clickable {
                  onSelectControl(if (isSelected) null else ctrl)
                }
                .padding(vertical = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Icon(
                imageVector = ctrl.icon,
                contentDescription = ctrl.fullLabel,
                tint = when {
                  isSelected -> DeshantarAmberBright
                  isModified -> DeshantarAmber
                  else -> Color.White.copy(alpha = 0.85f)
                },
                modifier = Modifier.size(19.dp),
              )
              Text(
                text = valueLabel,
                fontSize = 9.5.sp,
                fontWeight = if (isSelected || isModified) FontWeight.Bold else FontWeight.Medium,
                color = when {
                  isSelected -> DeshantarAmberBright
                  isModified -> DeshantarAmber
                  else -> Color.White.copy(alpha = 0.7f)
                },
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // 3. Minimal Centered Up-Arrow Pull Handle (Photon Camera style)
    Box(
      modifier = Modifier
        .padding(top = 2.dp, bottom = 2.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(if (expanded || proState.hasAnyManualOverride || proState.evIndex != 0) DeshantarAmber.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f))
        .clickable { onToggleExpanded() }
        .padding(horizontal = 18.dp, vertical = 2.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Default.KeyboardArrowUp,
          contentDescription = if (expanded) "Hide Pro controls" else "Show Pro controls",
          tint = if (expanded || proState.hasAnyManualOverride || proState.evIndex != 0) DeshantarAmberBright else Color.White,
          modifier = Modifier
            .size(18.dp)
            .rotate(arrowRotation),
        )
        if (!expanded && (proState.hasAnyManualOverride || proState.evIndex != 0)) {
          Text(
            text = "PRO",
            color = DeshantarAmberBright,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun CurvedRadialScrubDial(
  title: String,
  valueText: String,
  subtitleText: String?,
  itemCount: Int,
  selectedIndex: Int,
  isAuto: Boolean,
  onSelectIndex: (Int) -> Unit,
  onResetAuto: () -> Unit,
  onClose: () -> Unit,
) {
  var dragAccumPx by remember { mutableFloatStateOf(0f) }
  val maxIdx = (itemCount - 1).coerceAtLeast(1)

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = ProPanelBg,
    border = BorderStroke(1.dp, ProPanelBorder),
    modifier = Modifier
      .padding(horizontal = 16.dp, vertical = 4.dp)
      .fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 10.dp, bottom = 6.dp, start = 14.dp, end = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top header: AUTO reset | Active Value Pill | Close
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = if (isAuto) DeshantarAmber else Color.White.copy(alpha = 0.14f),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onResetAuto),
        ) {
          Text(
            text = "AUTO",
            color = if (isAuto) Color.Black else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "$title  •  $valueText",
            color = DeshantarAmberBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          )
          if (!subtitleText.isNullOrBlank()) {
            Text(
              text = subtitleText,
              color = Color.White.copy(alpha = 0.65f),
              fontSize = 10.sp,
            )
          }
        }

        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClose),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close dial",
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      // Curved semi-circular radial scrub arc with smooth dragging & tap-to-jump
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(74.dp)
          .pointerInput(itemCount, selectedIndex) {
            detectTapGestures { offset ->
              val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
              val target = (frac * maxIdx).roundToInt()
              onSelectIndex(target)
            }
          }
          .pointerInput(itemCount, selectedIndex) {
            detectHorizontalDragGestures(
              onDragStart = { dragAccumPx = 0f },
              onHorizontalDrag = { change, dragAmount ->
                change.consume()
                dragAccumPx += dragAmount
                val stepPx = (size.width / maxIdx.toFloat()).coerceIn(14f, 48f)
                if (kotlin.math.abs(dragAccumPx) >= stepPx) {
                  val steps = (dragAccumPx / stepPx).toInt()
                  dragAccumPx -= steps * stepPx
                  // Dragging right increments value smoothly
                  onSelectIndex((selectedIndex + steps).coerceIn(0, maxIdx))
                }
              },
            )
          },
      ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(74.dp)) {
          val w = size.width
          val h = size.height
          // Large arc sweeping gracefully across the width
          val radius = (w * 0.62f).coerceAtLeast(180f)
          val cx = w / 2f
          val cy = h * 0.28f + radius

          val startDeg = 232f
          val sweepDeg = 76f

          // Subtle background arc track
          drawArc(
            color = Color.White.copy(alpha = 0.14f),
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = false,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
          )

          // Active amber progress arc from left edge to selected value
          val activeFrac = if (maxIdx > 0) selectedIndex / maxIdx.toFloat() else 0f
          drawArc(
            brush = Brush.horizontalGradient(
              colors = listOf(Color(0xFFE67E00), DeshantarAmber, DeshantarAmberBright),
            ),
            startAngle = startDeg,
            sweepAngle = sweepDeg * activeFrac,
            useCenter = false,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
          )

          // Tick marks distributed evenly along the arc
          for (i in 0..maxIdx) {
            val frac = i / maxIdx.toFloat()
            val angleRad = ((startDeg + sweepDeg * frac) * PI / 180.0)
            val isSelected = i == selectedIndex
            val isMajor = i == 0 || i == maxIdx || i % 4 == 0
            val innerLen = when {
              isSelected -> 20.dp.toPx()
              isMajor -> 13.dp.toPx()
              else -> 7.dp.toPx()
            }
            val outerR = radius + 6.dp.toPx()
            val innerR = radius - innerLen

            val startPt = Offset(
              cx + (outerR * cos(angleRad)).toFloat(),
              cy + (outerR * sin(angleRad)).toFloat(),
            )
            val endPt = Offset(
              cx + (innerR * cos(angleRad)).toFloat(),
              cy + (innerR * sin(angleRad)).toFloat(),
            )

            drawLine(
              color = when {
                isSelected -> DeshantarAmberBright
                i < selectedIndex -> DeshantarAmber.copy(alpha = 0.72f)
                isMajor -> Color.White.copy(alpha = 0.55f)
                else -> Color.White.copy(alpha = 0.25f)
              },
              start = startPt,
              end = endPt,
              strokeWidth = if (isSelected) 3.2.dp.toPx() else if (isMajor) 1.8.dp.toPx() else 1.2.dp.toPx(),
              cap = StrokeCap.Round,
            )

            if (isSelected) {
              val knobPt = Offset(
                cx + (radius * cos(angleRad)).toFloat(),
                cy + (radius * sin(angleRad)).toFloat(),
              )
              drawCircle(
                color = DeshantarAmber.copy(alpha = 0.35f),
                radius = 10.dp.toPx(),
                center = knobPt,
              )
              drawCircle(
                color = Color.White,
                radius = 4.2.dp.toPx(),
                center = knobPt,
              )
            }
          }
        }
      }
    }
  }
}
