package com.fieldcam.gpsmapcamera.ui.components

import android.hardware.camera2.CaptureRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.Iso
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

val DeshantarAmber = Color(0xFFFFA726)
val DeshantarAmberBright = Color(0xFFFFD166)
val DeshantarAmberMuted = Color(0xFF4A3314)
val ProPanelBg = Color(0xE00C131B)
val ProPanelEdge = Color(0x2AFFFFFF)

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
  ProWbOption("A", "Auto", CaptureRequest.CONTROL_AWB_MODE_AUTO),
  ProWbOption("2800", "Tungsten", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT),
  ProWbOption("4000", "Fluor", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT),
  ProWbOption("5500", "Daylight", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT),
  ProWbOption("6500", "Cloudy", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
  ProWbOption("7500", "Shade", CaptureRequest.CONTROL_AWB_MODE_SHADE),
)

data class ProCameraState(
  val focusDistance: Float? = null,
  val shutterTimeNs: Long? = null,
  val iso: Int? = null,
  val evIndex: Int = 0,
  val wbIndex: Int = 0,
) {
  val hasAnyManualOverride: Boolean
    get() = focusDistance != null || shutterTimeNs != null || iso != null || wbIndex != 0
}

fun formatShutterSpeed(ns: Long?): String {
  if (ns == null) return "A"
  val sec = ns / 1_000_000_000.0
  return if (sec >= 0.8) {
    String.format(Locale.US, "%.1f\"", sec).replace(".0\"", "\"")
  } else {
    val denom = (1.0 / sec).roundToInt().coerceAtLeast(1)
    "1/$denom"
  }
}

fun formatFocusDistance(diopters: Float?): String {
  if (diopters == null) return "A"
  if (diopters <= 0.05f) return "∞"
  val meters = 1f / diopters
  return if (meters >= 1.5f) {
    String.format(Locale.US, "%.1fm", meters)
  } else {
    String.format(Locale.US, "%.0fcm", meters * 100f)
  }
}

/**
 * Photon Camera–inspired collapsible semi-circle Pro wheel:
 * - Up to 2 active controls open simultaneously (Outer = primary bright amber pill, Inner = secondary muted amber pill)
 * - Smooth sliding curved tick rulers rotating beneath a fixed top-center amber indicator needle
 * - Direct touch drag on EITHER the outer ring or inner ring, with haptic tick feedback on every step
 */
@Composable
fun ProRadialDialToolbar(
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  activeControls: List<ProControlType>, // max 2: last = outer (primary), first (if 2) = inner (secondary)
  onToggleControl: (ProControlType) -> Unit,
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
  val density = LocalDensity.current

  val arrowRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(220),
    label = "proArrowRot",
  )

  val focusSteps = remember(maxFocusDiopters) {
    val maxD = maxFocusDiopters.coerceAtLeast(1f)
    buildList<Float?> {
      add(null)
      for (i in 0..12) add((maxD * i) / 12f)
    }
  }
  val shutterSteps = remember(shutterRangeNs) {
    val candidates = listOf(
      250_000L, 500_000L, 1_000_000L, 2_000_000L, 4_000_000L, 8_000_000L,
      16_666_667L, 33_333_333L, 66_666_667L, 125_000_000L, 250_000_000L,
      500_000_000L, 1_000_000_000L,
    ).filter { it in shutterRangeNs }
    listOf<Long?>(null) + candidates.ifEmpty { listOf(16_666_667L, 33_333_333L, 8_000_000L) }
  }
  val isoSteps = remember(isoRange) {
    val candidates = listOf(50, 100, 200, 400, 800, 1600, 3200, 6400)
      .filter { it in isoRange }
    listOf<Int?>(null) + candidates.ifEmpty { listOf(100, 200, 400, 800, 1600) }
  }
  val evSteps = remember(evRange) {
    evRange.toList().ifEmpty { listOf(-4, -3, -2, -1, 0, 1, 2, 3, 4) }
  }

  fun labelsAndIndex(ctrl: ProControlType): Triple<List<String>, Int, (Int) -> Unit> = when (ctrl) {
    ProControlType.FOCUS -> Triple(
      focusSteps.map(::formatFocusDistance),
      focusSteps.indexOfFirst { it == proState.focusDistance }.coerceAtLeast(0),
      { idx -> onUpdateState(proState.copy(focusDistance = focusSteps[idx.coerceIn(0, focusSteps.lastIndex)])) },
    )
    ProControlType.SHUTTER -> Triple(
      shutterSteps.map(::formatShutterSpeed),
      shutterSteps.indexOfFirst { it == proState.shutterTimeNs }.coerceAtLeast(0),
      { idx -> onUpdateState(proState.copy(shutterTimeNs = shutterSteps[idx.coerceIn(0, shutterSteps.lastIndex)])) },
    )
    ProControlType.ISO -> Triple(
      isoSteps.map { it?.toString() ?: "A" },
      isoSteps.indexOfFirst { it == proState.iso }.coerceAtLeast(0),
      { idx -> onUpdateState(proState.copy(iso = isoSteps[idx.coerceIn(0, isoSteps.lastIndex)])) },
    )
    ProControlType.EXPOSURE -> Triple(
      evSteps.map { e ->
        val v = e * evStepSize
        if (e == 0) "A" else String.format(Locale.US, "%+.0f", v).let { s ->
          if (abs(v - v.roundToInt()) > 0.05f) String.format(Locale.US, "%+.1f", v) else s
        }
      },
      evSteps.indexOfFirst { it == proState.evIndex }.coerceAtLeast(evSteps.indexOf(0).coerceAtLeast(0)),
      { idx -> onUpdateState(proState.copy(evIndex = evSteps[idx.coerceIn(0, evSteps.lastIndex)])) },
    )
    ProControlType.WHITE_BALANCE -> Triple(
      ProWbOptions.map { it.label },
      proState.wbIndex.coerceIn(0, ProWbOptions.lastIndex),
      { idx -> onUpdateState(proState.copy(wbIndex = idx.coerceIn(0, ProWbOptions.lastIndex))) },
    )
  }

  val outerCtrl = activeControls.lastOrNull()
  val innerCtrl = if (activeControls.size >= 2) activeControls.first() else null

  val outerData = outerCtrl?.let(::labelsAndIndex)
  val innerData = innerCtrl?.let(::labelsAndIndex)

  val outerAnimatedIdx by animateFloatAsState(
    targetValue = (outerData?.second ?: 0).toFloat(),
    animationSpec = tween(160),
    label = "outerDialAnim",
  )
  val innerAnimatedIdx by animateFloatAsState(
    targetValue = (innerData?.second ?: 0).toFloat(),
    animationSpec = tween(160),
    label = "innerDialAnim",
  )

  // Drag target tracking (0 = outer, 1 = inner)
  var draggingRing by remember { mutableStateOf(-1) }
  var dragAccumPx by remember { mutableFloatStateOf(0f) }

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(140)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom),
    ) {
      val domeHeight: Dp = when {
        innerCtrl != null -> 212.dp
        outerCtrl != null -> 168.dp
        else -> 78.dp
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp)
          .height(domeHeight),
      ) {
        // Semi-circle dark translucent dome + rotating concentric tick rulers
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .then(
              if (outerData != null) {
                Modifier.pointerInput(outerCtrl, innerCtrl, outerData.second, innerData?.second) {
                  val cx = size.width / 2f
                  val cy = size.height.toFloat() - with(density) { 46.dp.toPx() }
                  val innerCutoffR = with(density) { 104.dp.toPx() }
                  detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                      dragAccumPx = 0f
                      val dist = hypot(startOffset.x - cx, startOffset.y - cy)
                      draggingRing = if (innerData != null && dist < innerCutoffR) 1 else 0
                    },
                    onDragEnd = { draggingRing = -1 },
                    onDragCancel = { draggingRing = -1 },
                    onHorizontalDrag = { change, dragAmount ->
                      change.consume()
                      dragAccumPx += dragAmount
                      val stepPx = with(density) { 26.dp.toPx() }
                      if (abs(dragAccumPx) >= stepPx) {
                        val deltaSteps = -(dragAccumPx / stepPx).toInt() // Slide left = increase value (natural wheel!)
                        dragAccumPx += deltaSteps * stepPx
                        val target = if (draggingRing == 1 && innerData != null) innerData else outerData
                        val nextIdx = (target.second + deltaSteps).coerceIn(0, target.first.lastIndex)
                        if (nextIdx != target.second) {
                          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          target.third(nextIdx)
                        }
                      }
                    },
                  )
                }
              } else Modifier
            ),
        ) {
          val w = size.width
          val h = size.height
          val domeRadius = (w * 0.50f).coerceAtLeast(160.dp.toPx())
          val cx = w / 2f
          val cy = h - 38.dp.toPx()

          // Draw sleek half-circle dome backdrop
          if (outerData != null) {
            val domePath = Path().apply {
              addOval(
                androidx.compose.ui.geometry.Rect(
                  left = cx - domeRadius,
                  top = cy - domeRadius,
                  right = cx + domeRadius,
                  bottom = cy + domeRadius,
                )
              )
            }
            drawPath(
              path = domePath,
              brush = Brush.verticalGradient(
                colors = listOf(Color(0xEE141E29), Color(0xF50B1118)),
                startY = (cy - domeRadius).coerceAtLeast(0f),
                endY = h,
              ),
            )
            drawArc(
              color = ProPanelEdge,
              startAngle = 180f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = Offset(cx - domeRadius, cy - domeRadius),
              size = androidx.compose.ui.geometry.Size(domeRadius * 2f, domeRadius * 2f),
              style = Stroke(width = 1.dp.toPx()),
            )
          }

          // Bottom rounded pill strip behind the 5 icons when no dial is open
          if (outerData == null) {
            drawRoundRect(
              color = ProPanelBg,
              topLeft = Offset(4.dp.toPx(), 6.dp.toPx()),
              size = androidx.compose.ui.geometry.Size(w - 8.dp.toPx(), h - 10.dp.toPx()),
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            )
          }

          // Outer curved rotating ruler (primary active control)
          if (outerData != null) {
            val outerR = if (innerData != null) domeRadius - 22.dp.toPx() else domeRadius - 26.dp.toPx()
            drawRotatingRulerRing(
              cx = cx,
              cy = cy,
              radius = outerR,
              labels = outerData.first,
              animatedIndex = outerAnimatedIdx,
              selectedIndex = outerData.second,
              stepDeg = 20f,
              accentColor = DeshantarAmberBright,
              isPrimary = true,
            )
          }

          // Inner curved rotating ruler (secondary active control when 2 selected)
          if (innerData != null) {
            val innerR = domeRadius - 74.dp.toPx()
            drawRotatingRulerRing(
              cx = cx,
              cy = cy,
              radius = innerR,
              labels = innerData.first,
              animatedIndex = innerAnimatedIdx,
              selectedIndex = innerData.second,
              stepDeg = 22f,
              accentColor = DeshantarAmber,
              isPrimary = false,
            )
          }
        }

        // Bottom row of 5 Pro control icons inside the dome (just like Photon Camera!)
        Row(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ProControlType.entries.forEach { ctrl ->
            val isPrimary = ctrl == outerCtrl
            val isSecondary = ctrl == innerCtrl
            val valueLabel = when (ctrl) {
              ProControlType.FOCUS -> formatFocusDistance(proState.focusDistance)
              ProControlType.SHUTTER -> formatShutterSpeed(proState.shutterTimeNs)
              ProControlType.ISO -> proState.iso?.toString() ?: "A"
              ProControlType.EXPOSURE -> {
                if (proState.evIndex == 0) "A" else {
                  val v = proState.evIndex * evStepSize
                  String.format(Locale.US, "%+.1f", v).replace(".0", "")
                }
              }
              ProControlType.WHITE_BALANCE -> ProWbOptions.getOrNull(proState.wbIndex)?.label ?: "A"
            }

            val pillColor = when {
              isPrimary -> DeshantarAmber
              isSecondary -> DeshantarAmberMuted
              else -> Color.Transparent
            }
            val contentColor = when {
              isPrimary -> Color(0xFF1A1000)
              isSecondary -> DeshantarAmberBright
              else -> Color.White
            }

            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(pillColor)
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onToggleControl(ctrl)
                }
                .padding(vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Icon(
                imageVector = ctrl.icon,
                contentDescription = ctrl.fullLabel,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = valueLabel,
                color = if (isPrimary || isSecondary) contentColor else Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = if (isPrimary || isSecondary) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Minimal centered up/down arrow handle (matches Photon Camera!)
    Box(
      modifier = Modifier
        .padding(vertical = 2.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          if (expanded || proState.hasAnyManualOverride || proState.evIndex != 0)
            DeshantarAmber.copy(alpha = 0.24f)
          else Color.White.copy(alpha = 0.14f)
        )
        .clickable { onToggleExpanded() }
        .padding(horizontal = 20.dp, vertical = 2.dp),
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

/**
 * Matching semi-circle rotating Zoom Dial that opens above the centered zoom pills (1x, 2x, 3x...).
 */
@Composable
fun HalfCircleZoomDial(
  visible: Boolean,
  zoomRatio: Float,
  minZoom: Float,
  maxZoom: Float,
  onZoomChange: (Float) -> Unit,
  onDismiss: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  val stops = remember(minZoom, maxZoom) {
    val list = mutableListOf<Float>()
    if (minZoom < 0.9f) list.add(((minZoom * 10f).toInt() / 10f).coerceAtLeast(0.5f))
    val base = listOf(1f, 1.5f, 2f, 3f, 4f, 5f, 6f, 8f, 10f)
    base.filter { it in minZoom..maxZoom }.forEach { list.add(it) }
    if (list.lastOrNull()?.let { abs(it - maxZoom) > 0.3f } == true) list.add(maxZoom)
    list.distinct().sorted()
  }

  val zoomFraction = ((zoomRatio - minZoom) / (maxZoom - minZoom).coerceAtLeast(0.5f)).coerceIn(0f, 1f)
  var lastTickBucket by remember { mutableStateOf(-1) }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(150)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
    exit = fadeOut(tween(120)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Bottom),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .height(92.dp)
        .pointerInput(minZoom, maxZoom, zoomRatio) {
          detectHorizontalDragGestures { change, dragAmount ->
            change.consume()
            val span = (maxZoom - minZoom).coerceAtLeast(0.5f)
            val delta = -(dragAmount / with(density) { 210.dp.toPx() }) * span
            val next = (zoomRatio + delta).coerceIn(minZoom, maxZoom)
            val bucket = (next * 2f).roundToInt()
            if (bucket != lastTickBucket) {
              lastTickBucket = bucket
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onZoomChange(next)
          }
        }
        .pointerInput(Unit) {
          detectTapGestures(onDoubleTap = { onDismiss() })
        },
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val r = (w * 0.56f).coerceAtLeast(160.dp.toPx())
        val cx = w / 2f
        val cy = h * 0.36f + r

        // Dark translucent arc dome
        drawArc(
          color = ProPanelBg,
          startAngle = 210f,
          sweepAngle = 120f,
          useCenter = true,
          topLeft = Offset(cx - r, cy - r),
          size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
        )
        drawArc(
          color = ProPanelEdge,
          startAngle = 210f,
          sweepAngle = 120f,
          useCenter = false,
          topLeft = Offset(cx - r, cy - r),
          size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
          style = Stroke(width = 1.dp.toPx()),
        )

        // Sliding tick marks representing minZoom..maxZoom
        val totalTicks = 30
        val centerDeg = 270f
        val spreadDeg = 76f
        val offsetFrac = zoomFraction

        for (i in 0..totalTicks) {
          val f = i / totalTicks.toFloat()
          val deg = centerDeg + (f - offsetFrac) * spreadDeg * 1.4f
          if (deg < 222f || deg > 318f) continue
          val rad = deg * PI / 180.0
          val isMajor = i % 5 == 0
          val tickInner = r - (if (isMajor) 14.dp.toPx() else 8.dp.toPx())
          val p1 = Offset(cx + (r - 2.dp.toPx()) * cos(rad).toFloat(), cy + (r - 2.dp.toPx()) * sin(rad).toFloat())
          val p2 = Offset(cx + tickInner * cos(rad).toFloat(), cy + tickInner * sin(rad).toFloat())
          drawLine(
            color = if (isMajor) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f),
            start = p1,
            end = p2,
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        // Fixed amber center indicator line
        drawLine(
          color = DeshantarAmberBright,
          start = Offset(cx, cy - r - 2.dp.toPx()),
          end = Offset(cx, cy - r + 20.dp.toPx()),
          strokeWidth = 3.dp.toPx(),
          cap = StrokeCap.Round,
        )

        // Draw crisp stop labels along the arc
        val textPaint = android.graphics.Paint().apply {
          isAntiAlias = true
          textAlign = android.graphics.Paint.Align.CENTER
          textSize = 10.sp.toPx()
          typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        stops.forEach { stop ->
          val sf = ((stop - minZoom) / (maxZoom - minZoom).coerceAtLeast(0.5f)).coerceIn(0f, 1f)
          val deg = centerDeg + (sf - offsetFrac) * spreadDeg * 1.4f
          if (deg in 226f..314f) {
            val rad = deg * PI / 180.0
            val tx = cx + (r - 26.dp.toPx()) * cos(rad).toFloat()
            val ty = cy + (r - 26.dp.toPx()) * sin(rad).toFloat()
            textPaint.color = if (abs(stop - zoomRatio) < 0.15f) DeshantarAmberBright.toArgb() else Color.White.copy(alpha = 0.72f).toArgb()
            val txt = if (stop == stop.roundToInt().toFloat()) "${stop.roundToInt()}x" else String.format(Locale.US, "%.1fx", stop)
            drawContext.canvas.nativeCanvas.drawText(txt, tx, ty + 4.dp.toPx(), textPaint)
          }
        }
      }

      // Live Zoom readout pill at top center of dome
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 6.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(DeshantarAmber)
          .padding(horizontal = 10.dp, vertical = 2.dp),
      ) {
        Text(
          text = String.format(Locale.US, "%.1fx", zoomRatio),
          color = Color(0xFF1A1000),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

private fun DrawScope.drawRotatingRulerRing(
  cx: Float,
  cy: Float,
  radius: Float,
  labels: List<String>,
  animatedIndex: Float,
  selectedIndex: Int,
  stepDeg: Float,
  accentColor: Color,
  isPrimary: Boolean,
) {
  val subTicksPerStep = 5
  val textPaint = android.graphics.Paint().apply {
    isAntiAlias = true
    textAlign = android.graphics.Paint.Align.CENTER
    textSize = (if (isPrimary) 12.sp else 10.sp).toPx()
    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
  }

  // Fixed top-center amber indicator needle
  drawLine(
    color = accentColor,
    start = Offset(cx, cy - radius - (if (isPrimary) 18.dp else 14.dp).toPx()),
    end = Offset(cx, cy - radius + 12.dp.toPx()),
    strokeWidth = (if (isPrimary) 2.6.dp else 2.dp).toPx(),
    cap = StrokeCap.Round,
  )

  for (i in labels.indices) {
    val deg = -90f + (i - animatedIndex) * stepDeg
    if (deg in -168f..-12f) {
      val rad = deg * PI / 180.0
      val isSelected = i == selectedIndex

      // Major tick mark
      val p1 = Offset(cx + radius * cos(rad).toFloat(), cy + radius * sin(rad).toFloat())
      val p2 = Offset(cx + (radius - 10.dp.toPx()) * cos(rad).toFloat(), cy + (radius - 10.dp.toPx()) * sin(rad).toFloat())
      drawLine(
        color = if (isSelected) accentColor else Color.White.copy(alpha = if (isPrimary) 0.9f else 0.65f),
        start = p1,
        end = p2,
        strokeWidth = if (isSelected) 2.6.dp.toPx() else 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Label rotated tangentially along the arc (Photon Camera style!)
      val labelR = radius + (if (isPrimary) 13.dp else 11.dp).toPx()
      val lx = cx + labelR * cos(rad).toFloat()
      val ly = cy + labelR * sin(rad).toFloat()
      textPaint.color = if (isSelected) accentColor.toArgb() else Color.White.copy(alpha = if (isPrimary) 0.9f else 0.62f).toArgb()
      rotate(degrees = deg + 90f, pivot = Offset(lx, ly)) {
        drawContext.canvas.nativeCanvas.drawText(labels[i], lx, ly + 4.dp.toPx(), textPaint)
      }
    }

    // Fine minor tick marks between steps
    if (i < labels.lastIndex) {
      for (s in 1 until subTicksPerStep) {
        val frac = i + s / subTicksPerStep.toFloat()
        val mdeg = -90f + (frac - animatedIndex) * stepDeg
        if (mdeg in -168f..-12f) {
          val mrad = mdeg * PI / 180.0
          val mp1 = Offset(cx + radius * cos(mrad).toFloat(), cy + radius * sin(mrad).toFloat())
          val mp2 = Offset(cx + (radius - 6.dp.toPx()) * cos(mrad).toFloat(), cy + (radius - 6.dp.toPx()) * sin(mrad).toFloat())
          drawLine(
            color = Color.White.copy(alpha = if (isPrimary) 0.42f else 0.28f),
            start = mp1,
            end = mp2,
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
    }
  }
}
