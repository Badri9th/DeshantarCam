package com.fieldcam.gpsmapcamera.ui.components

import android.hardware.camera2.CaptureRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val DeshantarAmber = Color(0xFFFFA726)
val DeshantarAmberBright = Color(0xFFFFD166)
val DeshantarAmberMuted = Color(0xFF4A3314)
val ProPanelBg = Color(0xE60C131B)
val ProPanelEdge = Color(0x28FFFFFF)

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
  val showLabel: Boolean = true,
)

val ProWbOptions: List<ProWbOption> = listOf(
  ProWbOption("A", "Auto", CaptureRequest.CONTROL_AWB_MODE_AUTO, showLabel = true),
  ProWbOption("2500K", "Warm", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, showLabel = false),
  ProWbOption("2800K", "Tungsten", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, showLabel = true),
  ProWbOption("3200K", "Warm", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, showLabel = false),
  ProWbOption("3600K", "Warm Fluor", CaptureRequest.CONTROL_AWB_MODE_WARM_FLUORESCENT, showLabel = false),
  ProWbOption("4000K", "Fluor", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT, showLabel = true),
  ProWbOption("4500K", "Neutral", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT, showLabel = false),
  ProWbOption("5000K", "Daylight", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT, showLabel = false),
  ProWbOption("5500K", "Daylight", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT, showLabel = true),
  ProWbOption("6000K", "Daylight", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, showLabel = false),
  ProWbOption("6500K", "Cloudy", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, showLabel = true),
  ProWbOption("7000K", "Cloudy", CaptureRequest.CONTROL_AWB_MODE_SHADE, showLabel = false),
  ProWbOption("7500K", "Shade", CaptureRequest.CONTROL_AWB_MODE_SHADE, showLabel = true),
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

private data class DialSpec(
  val title: String,
  val labels: List<String>,
  val showLabel: List<Boolean>,
  val currentIndex: Int,
  val onSelect: (Int) -> Unit,
)

/**
 * Unified Zoom-Wheel–style Pro Toolbar:
 * - Uses the exact same sleek compact arc dome, bright amber readout pill, crisp tick marks,
 *   1:1 continuous finger-tracking drag, and velocity fling decay as HalfCircleZoomDial!
 * - 1 control selected -> single sleek arc wheel above the 5 Pro icons
 * - 2 controls selected -> stacked sleek dual arc wheels (1st inner/bottom, 2nd outer/top)
 */
@Composable
fun ProRadialDialToolbar(
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  activeControls: List<ProControlType>, // [0] = primary/bottom wheel, [1] = optional 2nd/top wheel
  onToggleControl: (ProControlType) -> Unit,
  proState: ProCameraState,
  maxFocusDiopters: Float,
  isoRange: IntRange,
  shutterRangeNs: LongRange,
  evRange: IntRange,
  evStepSize: Float,
  onUpdateState: (ProCameraState) -> Unit,
  modifier: Modifier = Modifier,
  meteredIso: Int? = null,
  meteredShutterNs: Long? = null,
  meteredFocusDiopters: Float? = null,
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
      add(null)
      for (i in 0..32) add((maxD * i) / 32f)
    }
  }
  val shutterSteps = remember(shutterRangeNs) {
    val candidates = listOf(
      250_000L, 312_500L, 400_000L, 500_000L, 625_000L, 800_000L,
      1_000_000L, 1_250_000L, 1_562_500L, 2_000_000L, 2_500_000L, 3_125_000L,
      4_000_000L, 5_000_000L, 6_250_000L, 8_000_000L, 10_000_000L, 12_500_000L,
      16_666_667L, 20_000_000L, 25_000_000L, 33_333_333L, 40_000_000L, 50_000_000L,
      66_666_667L, 100_000_000L, 125_000_000L, 200_000_000L, 250_000_000L,
      500_000_000L, 1_000_000_000L,
    ).filter { it in shutterRangeNs }
    listOf<Long?>(null) + candidates.ifEmpty { listOf(8_000_000L, 16_666_667L, 33_333_333L) }
  }
  val isoSteps = remember(isoRange) {
    val candidates = listOf(
      50, 64, 80, 100, 125, 160, 200, 250, 320, 400, 500, 640,
      800, 1000, 1250, 1600, 2000, 2500, 3200, 4000, 5000, 6400,
    ).filter { it in isoRange }
    listOf<Int?>(null) + candidates.ifEmpty { listOf(100, 200, 400, 800, 1600) }
  }
  val evSteps = remember(evRange) {
    evRange.toList().ifEmpty { listOf(-4, -3, -2, -1, 0, 1, 2, 3, 4) }
  }

  fun buildSpec(ctrl: ProControlType): DialSpec = when (ctrl) {
    ProControlType.FOCUS -> {
      val idx = focusSteps.indexOfFirst { it == proState.focusDistance }.coerceAtLeast(0)
      DialSpec(
        title = "MF",
        labels = focusSteps.map(::formatFocusDistance),
        showLabel = focusSteps.indices.map { i -> i == 0 || i == 1 || i % 4 == 0 || i == focusSteps.lastIndex },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(focusDistance = focusSteps[i.coerceIn(0, focusSteps.lastIndex)])) },
      )
    }
    ProControlType.SHUTTER -> {
      val idx = shutterSteps.indexOfFirst { it == proState.shutterTimeNs }.coerceAtLeast(0)
      DialSpec(
        title = "S",
        labels = shutterSteps.map(::formatShutterSpeed),
        showLabel = shutterSteps.indices.map { i -> i == 0 || i == 1 || i % 4 == 0 || i == shutterSteps.lastIndex },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(shutterTimeNs = shutterSteps[i.coerceIn(0, shutterSteps.lastIndex)])) },
      )
    }
    ProControlType.ISO -> {
      val idx = isoSteps.indexOfFirst { it == proState.iso }.coerceAtLeast(0)
      DialSpec(
        title = "ISO",
        labels = isoSteps.map { it?.toString() ?: "A" },
        showLabel = isoSteps.map { v -> v == null || v in setOf(50, 100, 200, 400, 800, 1600, 3200, 6400) },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(iso = isoSteps[i.coerceIn(0, isoSteps.lastIndex)])) },
      )
    }
    ProControlType.EXPOSURE -> {
      val idx = evSteps.indexOfFirst { it == proState.evIndex }.coerceAtLeast(evSteps.indexOf(0).coerceAtLeast(0))
      DialSpec(
        title = "EV",
        labels = evSteps.map { e ->
          val v = e * evStepSize
          if (e == 0) "A" else if (abs(v - v.roundToInt()) > 0.05f) String.format(Locale.US, "%+.1f", v)
          else String.format(Locale.US, "%+.0f", v)
        },
        showLabel = evSteps.map { e ->
          val v = e * evStepSize
          e == 0 || abs(v - v.roundToInt()) < 0.05f || evSteps.size <= 9
        },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(evIndex = evSteps[i.coerceIn(0, evSteps.lastIndex)])) },
      )
    }
    ProControlType.WHITE_BALANCE -> {
      val idx = proState.wbIndex.coerceIn(0, ProWbOptions.lastIndex)
      DialSpec(
        title = "WB",
        labels = ProWbOptions.map { it.label },
        showLabel = ProWbOptions.map { it.showLabel },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(wbIndex = i.coerceIn(0, ProWbOptions.lastIndex))) },
      )
    }
  }

  val firstCtrl = activeControls.firstOrNull()
  val secondCtrl = if (activeControls.size >= 2) activeControls[1] else null

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    // 2nd control wheel (upper) — ONLY shown when 2 controls are active!
    AnimatedVisibility(
      visible = expanded && secondCtrl != null,
      enter = fadeIn(tween(150)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(120)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Bottom),
    ) {
      secondCtrl?.let { ctrl ->
        val spec = buildSpec(ctrl)
        ArcTickWheel(
          key = ctrl,
          title = spec.title,
          labels = spec.labels,
          showLabel = spec.showLabel,
          currentIndex = spec.currentIndex,
          isPrimaryAccent = true,
          onSelect = spec.onSelect,
          onResetAuto = { spec.onSelect(0) },
        )
      }
    }

    // 1st control wheel (inner/lower) — shown whenever 1 or 2 controls are active!
    AnimatedVisibility(
      visible = expanded && firstCtrl != null,
      enter = fadeIn(tween(150)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(120)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Bottom),
    ) {
      firstCtrl?.let { ctrl ->
        val spec = buildSpec(ctrl)
        ArcTickWheel(
          key = ctrl,
          title = spec.title,
          labels = spec.labels,
          showLabel = spec.showLabel,
          currentIndex = spec.currentIndex,
          isPrimaryAccent = secondCtrl == null,
          onSelect = spec.onSelect,
          onResetAuto = { spec.onSelect(0) },
        )
      }
    }

    // Sleek 5-icon Pro selector pill bar
    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn(tween(160)) + expandVertically(tween(180), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(120)) + shrinkVertically(tween(150), shrinkTowards = Alignment.Bottom),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(ProPanelBg)
          .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ProControlType.entries.forEach { ctrl ->
          val isFirst = ctrl == firstCtrl
          val isSecond = ctrl == secondCtrl
          val isPrimary = isSecond || (isFirst && secondCtrl == null)
          val isSecondary = isFirst && secondCtrl != null

          val valueLabel = when (ctrl) {
            ProControlType.FOCUS -> if (proState.focusDistance != null) {
              formatFocusDistance(proState.focusDistance)
            } else if (meteredFocusDiopters != null) {
              "A ${formatFocusDistance(meteredFocusDiopters)}"
            } else "A"
            ProControlType.SHUTTER -> if (proState.shutterTimeNs != null) {
              formatShutterSpeed(proState.shutterTimeNs)
            } else if (meteredShutterNs != null) {
              "A ${formatShutterSpeed(meteredShutterNs)}"
            } else "A"
            ProControlType.ISO -> if (proState.iso != null) {
              proState.iso.toString()
            } else if (meteredIso != null) {
              "A $meteredIso"
            } else "A"
            ProControlType.EXPOSURE -> {
              if (proState.evIndex == 0) "A" else {
                val v = proState.evIndex * evStepSize
                if (abs(v - v.roundToInt()) > 0.05f) String.format(Locale.US, "%+.1f", v)
                else String.format(Locale.US, "%+.0f", v)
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
              .clip(RoundedCornerShape(18.dp))
              .background(pillColor)
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleControl(ctrl)
              }
              .padding(vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = ctrl.icon,
              contentDescription = ctrl.fullLabel,
              tint = contentColor,
              modifier = Modifier.size(19.dp),
            )
            Text(
              text = valueLabel,
              color = if (isPrimary || isSecondary) contentColor else Color.White.copy(alpha = 0.78f),
              fontSize = 9.5.sp,
              fontWeight = if (isPrimary || isSecondary) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Minimal centered up/down arrow pull handle
    Box(
      modifier = Modifier
        .padding(vertical = 1.dp)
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
 * The signature Zoom-Wheel–style curved arc dial reused cleanly for all Pro controls:
 * - Sleek compact translucent arc dome
 * - Floating amber readout pill cleanly ABOVE the fixed amber needle (tap pill to reset to Auto!)
 * - True 1:1 continuous finger-tracking + smooth exponential fling momentum + haptic ticks
 */
@Composable
private fun ArcTickWheel(
  key: Any,
  title: String,
  labels: List<String>,
  showLabel: List<Boolean>,
  currentIndex: Int,
  isPrimaryAccent: Boolean,
  onSelect: (Int) -> Unit,
  onResetAuto: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()

  val scrollAnim = remember(key) { Animatable(currentIndex.toFloat()) }
  var lastBucket by remember(key) { mutableIntStateOf(currentIndex) }
  val maxIdx = (labels.lastIndex).coerceAtLeast(1)

  LaunchedEffect(currentIndex, key) {
    if (!scrollAnim.isRunning && abs(scrollAnim.value - currentIndex) > 0.55f) {
      scrollAnim.snapTo(currentIndex.toFloat())
    }
  }

  val activeIdx = scrollAnim.value.roundToInt().coerceIn(0, labels.lastIndex)
  val activeText = labels.getOrElse(activeIdx) { "A" }
  val pillBg = if (isPrimaryAccent) DeshantarAmber else DeshantarAmberMuted
  val pillFg = if (isPrimaryAccent) Color(0xFF1A1000) else DeshantarAmberBright

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp)
      .height(86.dp)
      .pointerInput(key, labels.size) {
        val pxPerStep = with(density) { 18.dp.toPx() }
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val vt = VelocityTracker()
          vt.addPosition(down.uptimeMillis, down.position)
          scope.launch { scrollAnim.stop() }
          horizontalDrag(down.id) { change ->
            val dx = change.positionChange().x
            change.consume()
            vt.addPosition(change.uptimeMillis, change.position)
            val next = (scrollAnim.value - dx / pxPerStep).coerceIn(0f, maxIdx.toFloat())
            scope.launch { scrollAnim.snapTo(next) }
            val b = next.roundToInt().coerceIn(0, labels.lastIndex)
            if (b != lastBucket) {
              lastBucket = b
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelect(b)
            }
          }
          val velSteps = -vt.calculateVelocity().x / pxPerStep
          scope.launch {
            if (abs(velSteps) > 1.2f) {
              scrollAnim.animateDecay(velSteps, exponentialDecay(frictionMultiplier = 2.6f)) {
                val clamped = value.coerceIn(0f, maxIdx.toFloat())
                if (value != clamped) scope.launch { scrollAnim.snapTo(clamped) }
                val b = clamped.roundToInt().coerceIn(0, labels.lastIndex)
                if (b != lastBucket) {
                  lastBucket = b
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelect(b)
                }
              }
            }
            val snapped = scrollAnim.value.coerceIn(0f, maxIdx.toFloat()).roundToInt().toFloat()
            scrollAnim.animateTo(snapped, tween(130))
            onSelect(snapped.toInt())
          }
        }
      },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val r = (w * 0.56f).coerceAtLeast(160.dp.toPx())
      val cx = w / 2f
      val cy = h * 0.36f + r

      // Sleek dark translucent arc dome (matches HalfCircleZoomDial!)
      drawArc(
        color = ProPanelBg,
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = true,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
      )
      drawArc(
        color = ProPanelEdge,
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 1.dp.toPx()),
      )

      val stepDeg = if (labels.size > 20) 6.5f else if (labels.size > 14) 8.5f else 11.5f
      val textPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 9.5.sp.toPx()
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
      }

      for (i in labels.indices) {
        val deg = 270f + (i - scrollAnim.value) * stepDeg
        if (deg < 222f || deg > 318f) continue
        val rad = deg * PI / 180.0
        val isMajor = showLabel.getOrElse(i) { true }
        val isSelected = i == activeIdx
        val edgeAlpha = (1f - (abs(deg - 270f) / 50f)).coerceIn(0.2f, 1f)
        val tickInner = r - (if (isMajor) 13.dp.toPx() else 7.dp.toPx())

        drawLine(
          color = when {
            isSelected -> if (isPrimaryAccent) DeshantarAmberBright else DeshantarAmber
            isMajor -> Color.White.copy(alpha = 0.82f * edgeAlpha)
            else -> Color.White.copy(alpha = 0.34f * edgeAlpha)
          },
          start = Offset(cx + (r - 2.dp.toPx()) * cos(rad).toFloat(), cy + (r - 2.dp.toPx()) * sin(rad).toFloat()),
          end = Offset(cx + tickInner * cos(rad).toFloat(), cy + tickInner * sin(rad).toFloat()),
          strokeWidth = if (isSelected) 2.2.dp.toPx() else if (isMajor) 1.8.dp.toPx() else 1.1.dp.toPx(),
          cap = StrokeCap.Round,
        )

        if (isMajor) {
          val tx = cx + (r - 25.dp.toPx()) * cos(rad).toFloat()
          val ty = cy + (r - 25.dp.toPx()) * sin(rad).toFloat()
          val baseColor = if (isSelected) DeshantarAmberBright else Color.White.copy(alpha = 0.72f)
          textPaint.color = baseColor.copy(alpha = baseColor.alpha * edgeAlpha).toArgb()
          drawContext.canvas.nativeCanvas.drawText(labels[i], tx, ty + 3.dp.toPx(), textPaint)
        }
      }

      // Fixed amber center indicator line (sits cleanly BELOW the readout pill!)
      drawLine(
        color = if (isPrimaryAccent) DeshantarAmberBright else DeshantarAmber,
        start = Offset(cx, cy - r + 2.dp.toPx()),
        end = Offset(cx, cy - r + 16.dp.toPx()),
        strokeWidth = 2.8.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    // Floating live readout pill cleanly above the needle (tap to reset to AUTO!)
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 3.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(pillBg)
        .clickable {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onResetAuto()
        }
        .padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
      Text(
        text = "$title  $activeText",
        color = pillFg,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

/**
 * Matching butter-smooth half-circle Zoom Dial with 1:1 finger tracking & velocity fling momentum.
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
  val scope = rememberCoroutineScope()

  val stops = remember(minZoom, maxZoom) {
    val list = mutableListOf<Float>()
    if (minZoom < 0.9f) list.add(((minZoom * 10f).toInt() / 10f).coerceAtLeast(0.5f))
    val base = listOf(1f, 1.5f, 2f, 3f, 4f, 5f, 6f, 8f, 10f)
    base.filter { it in minZoom..maxZoom }.forEach { list.add(it) }
    if (list.lastOrNull()?.let { abs(it - maxZoom) > 0.3f } == true) list.add(maxZoom)
    list.distinct().sorted()
  }

  val zoomAnim = remember { Animatable(zoomRatio) }
  var lastBucket by remember { mutableIntStateOf(-1) }

  LaunchedEffect(zoomRatio) {
    if (!zoomAnim.isRunning && abs(zoomAnim.value - zoomRatio) > 0.05f) {
      zoomAnim.snapTo(zoomRatio)
    }
  }

  val zoomFraction = ((zoomAnim.value - minZoom) / (maxZoom - minZoom).coerceAtLeast(0.5f)).coerceIn(0f, 1f)

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(150)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
    exit = fadeOut(tween(120)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Bottom),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .height(94.dp)
        .pointerInput(minZoom, maxZoom) {
          val span = (maxZoom - minZoom).coerceAtLeast(0.5f)
          val fullPx = with(density) { 240.dp.toPx() }
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val vt = VelocityTracker()
            vt.addPosition(down.uptimeMillis, down.position)
            scope.launch { zoomAnim.stop() }
            horizontalDrag(down.id) { change ->
              val dx = change.positionChange().x
              change.consume()
              vt.addPosition(change.uptimeMillis, change.position)
              val next = (zoomAnim.value - (dx / fullPx) * span).coerceIn(minZoom, maxZoom)
              scope.launch { zoomAnim.snapTo(next) }
              onZoomChange(next)
              val b = (next * 2f).roundToInt()
              if (b != lastBucket) {
                lastBucket = b
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            }
            val vel = -(vt.calculateVelocity().x / fullPx) * span
            if (abs(vel) > 0.4f) {
              scope.launch {
                zoomAnim.animateDecay(vel, exponentialDecay(frictionMultiplier = 2.8f)) {
                  val clamped = value.coerceIn(minZoom, maxZoom)
                  if (value != clamped) scope.launch { zoomAnim.snapTo(clamped) }
                  onZoomChange(clamped)
                }
              }
            }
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

        drawArc(
          color = ProPanelBg,
          startAngle = 210f,
          sweepAngle = 120f,
          useCenter = true,
          topLeft = Offset(cx - r, cy - r),
          size = Size(r * 2f, r * 2f),
        )
        drawArc(
          color = ProPanelEdge,
          startAngle = 210f,
          sweepAngle = 120f,
          useCenter = false,
          topLeft = Offset(cx - r, cy - r),
          size = Size(r * 2f, r * 2f),
          style = Stroke(width = 1.dp.toPx()),
        )

        val totalTicks = 40
        val centerDeg = 270f
        val spreadDeg = 82f
        for (i in 0..totalTicks) {
          val f = i / totalTicks.toFloat()
          val deg = centerDeg + (f - zoomFraction) * spreadDeg * 1.4f
          if (deg < 220f || deg > 320f) continue
          val rad = deg * PI / 180.0
          val isMajor = i % 5 == 0
          val tickInner = r - (if (isMajor) 14.dp.toPx() else 7.dp.toPx())
          drawLine(
            color = if (isMajor) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.32f),
            start = Offset(cx + (r - 2.dp.toPx()) * cos(rad).toFloat(), cy + (r - 2.dp.toPx()) * sin(rad).toFloat()),
            end = Offset(cx + tickInner * cos(rad).toFloat(), cy + tickInner * sin(rad).toFloat()),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        drawLine(
          color = DeshantarAmberBright,
          start = Offset(cx, cy - r + 2.dp.toPx()),
          end = Offset(cx, cy - r + 18.dp.toPx()),
          strokeWidth = 3.dp.toPx(),
          cap = StrokeCap.Round,
        )

        val textPaint = android.graphics.Paint().apply {
          isAntiAlias = true
          textAlign = android.graphics.Paint.Align.CENTER
          textSize = 10.sp.toPx()
          typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        stops.forEach { stop ->
          val sf = ((stop - minZoom) / (maxZoom - minZoom).coerceAtLeast(0.5f)).coerceIn(0f, 1f)
          val deg = centerDeg + (sf - zoomFraction) * spreadDeg * 1.4f
          if (deg in 226f..314f) {
            val rad = deg * PI / 180.0
            val tx = cx + (r - 28.dp.toPx()) * cos(rad).toFloat()
            val ty = cy + (r - 28.dp.toPx()) * sin(rad).toFloat()
            textPaint.color = if (abs(stop - zoomAnim.value) < 0.15f) DeshantarAmberBright.toArgb() else Color.White.copy(alpha = 0.72f).toArgb()
            val txt = if (stop == stop.roundToInt().toFloat()) "${stop.roundToInt()}x" else String.format(Locale.US, "%.1fx", stop)
            drawContext.canvas.nativeCanvas.drawText(txt, tx, ty + 4.dp.toPx(), textPaint)
          }
        }
      }

      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 4.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(DeshantarAmber)
          .padding(horizontal = 10.dp, vertical = 2.dp),
      ) {
        Text(
          text = String.format(Locale.US, "%.1fx", zoomAnim.value),
          color = Color(0xFF1A1000),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
