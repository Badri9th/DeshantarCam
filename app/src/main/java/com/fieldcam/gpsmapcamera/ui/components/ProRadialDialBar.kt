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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
import kotlin.math.hypot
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

// Fine-grained WB steps mapped smoothly across Camera2 AWB modes
val ProWbOptions: List<ProWbOption> = listOf(
  ProWbOption("A", "Auto", CaptureRequest.CONTROL_AWB_MODE_AUTO, showLabel = true),
  ProWbOption("2500", "Warm", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, showLabel = false),
  ProWbOption("2800", "Tungsten", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, showLabel = true),
  ProWbOption("3200", "Warm", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, showLabel = false),
  ProWbOption("3600", "Warm Fluor", CaptureRequest.CONTROL_AWB_MODE_WARM_FLUORESCENT, showLabel = false),
  ProWbOption("4000", "Fluor", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT, showLabel = true),
  ProWbOption("4500", "Neutral", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT, showLabel = false),
  ProWbOption("5000", "Daylight", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT, showLabel = false),
  ProWbOption("5500", "Daylight", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT, showLabel = true),
  ProWbOption("6000", "Daylight", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, showLabel = false),
  ProWbOption("6500", "Cloudy", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, showLabel = true),
  ProWbOption("7000", "Cloudy", CaptureRequest.CONTROL_AWB_MODE_SHADE, showLabel = false),
  ProWbOption("7500", "Shade", CaptureRequest.CONTROL_AWB_MODE_SHADE, showLabel = true),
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
  val labels: List<String>,
  val showLabel: List<Boolean>,
  val currentIndex: Int,
  val onSelect: (Int) -> Unit,
)

/**
 * Photon Camera–style smooth rotating semi-circle Pro wheel:
 * - 1 control selected -> compact INNER wheel right above the 5 Pro icons
 * - 2 controls selected -> 1st control stays on INNER wheel, 2nd control opens on OUTER (upper) wheel
 * - True 1:1 continuous finger-tracking rotation + velocity fling momentum decay + haptic ticks
 * - Real fine 1/3-stop steps so EVERY minor tick mark glides smoothly with zero jumping
 */
@Composable
fun ProRadialDialToolbar(
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  activeControls: List<ProControlType>, // max 2: [0] = INNER wheel, [1] = OUTER wheel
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
  val scope = rememberCoroutineScope()

  val arrowRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(220),
    label = "proArrowRot",
  )

  // Smooth fine-grained focus steps (48 micro-steps from ∞ to macro)
  val focusSteps = remember(maxFocusDiopters) {
    val maxD = maxFocusDiopters.coerceAtLeast(1f)
    buildList<Float?> {
      add(null)
      for (i in 0..32) add((maxD * i) / 32f)
    }
  }
  // Fine 1/3-stop shutter speeds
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
  // Fine 1/3-stop ISO sensitivities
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
        labels = focusSteps.map(::formatFocusDistance),
        showLabel = focusSteps.indices.map { i -> i == 0 || i == 1 || i % 4 == 0 || i == focusSteps.lastIndex },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(focusDistance = focusSteps[i.coerceIn(0, focusSteps.lastIndex)])) },
      )
    }
    ProControlType.SHUTTER -> {
      val majors = setOf(0, 1, 4, 7, 10, 13, 16, 19, 22, 25, 27, 29, 30, 31)
      val idx = shutterSteps.indexOfFirst { it == proState.shutterTimeNs }.coerceAtLeast(0)
      DialSpec(
        labels = shutterSteps.map(::formatShutterSpeed),
        showLabel = shutterSteps.indices.map { i -> i in majors || i % 3 == 1 || i == shutterSteps.lastIndex },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(shutterTimeNs = shutterSteps[i.coerceIn(0, shutterSteps.lastIndex)])) },
      )
    }
    ProControlType.ISO -> {
      val idx = isoSteps.indexOfFirst { it == proState.iso }.coerceAtLeast(0)
      DialSpec(
        labels = isoSteps.map { it?.toString() ?: "A" },
        showLabel = isoSteps.map { v -> v == null || v in setOf(50, 100, 200, 400, 800, 1600, 3200, 6400) },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(iso = isoSteps[i.coerceIn(0, isoSteps.lastIndex)])) },
      )
    }
    ProControlType.EXPOSURE -> {
      val idx = evSteps.indexOfFirst { it == proState.evIndex }.coerceAtLeast(evSteps.indexOf(0).coerceAtLeast(0))
      DialSpec(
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
        labels = ProWbOptions.map { it.label },
        showLabel = ProWbOptions.map { it.showLabel },
        currentIndex = idx,
        onSelect = { i -> onUpdateState(proState.copy(wbIndex = i.coerceIn(0, ProWbOptions.lastIndex))) },
      )
    }
  }

  // IMPORTANT: Inner wheel = 1st selected (ALWAYS used when only 1 option is active!)
  //            Outer wheel = 2nd selected (ONLY shown when 2 options are active!)
  val innerCtrl = activeControls.firstOrNull()
  val outerCtrl = if (activeControls.size >= 2) activeControls[1] else null

  val innerSpec = innerCtrl?.let(::buildSpec)
  val outerSpec = outerCtrl?.let(::buildSpec)

  // Continuous 1:1 float scroll positions with smooth fling decay
  val innerScroll = remember { Animatable(0f) }
  val outerScroll = remember { Animatable(0f) }

  var lastInnerTick by remember { mutableIntStateOf(-1) }
  var lastOuterTick by remember { mutableIntStateOf(-1) }

  // Sync wheel position smoothly whenever user switches which control occupies each ring
  LaunchedEffect(innerCtrl) {
    val target = (innerSpec?.currentIndex ?: 0).toFloat()
    innerScroll.snapTo(target)
    lastInnerTick = target.roundToInt()
  }
  LaunchedEffect(outerCtrl) {
    val target = (outerSpec?.currentIndex ?: 0).toFloat()
    outerScroll.snapTo(target)
    lastOuterTick = target.roundToInt()
  }

  val targetDomeHeight by animateDpAsState(
    targetValue = when {
      outerCtrl != null -> 208.dp
      innerCtrl != null -> 148.dp
      else -> 76.dp
    },
    animationSpec = tween(220),
    label = "domeHeight",
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Bottom),
      exit = fadeOut(tween(140)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp)
          .height(targetDomeHeight),
      ) {
        // Dark translucent dome + 1:1 continuous rotating rulers with velocity fling
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .then(
              if (innerSpec != null) {
                Modifier.pointerInput(innerCtrl, outerCtrl, innerSpec.labels.size, outerSpec?.labels?.size) {
                  val cx = size.width / 2f
                  val cy = size.height.toFloat() - with(density) { 38.dp.toPx() }
                  val splitRadius = with(density) { 126.dp.toPx() }
                  val pxPerStep = with(density) { 18.dp.toPx() }

                  awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val distFromCenter = hypot(down.position.x - cx, down.position.y - cy)
                    val touchOuter = outerSpec != null && distFromCenter >= splitRadius
                    val targetAnim = if (touchOuter) outerScroll else innerScroll
                    val targetSpec = if (touchOuter) outerSpec else innerSpec
                    if (targetSpec == null) return@awaitEachGesture

                    val maxIdx = targetSpec.labels.lastIndex.toFloat()
                    val vt = VelocityTracker()
                    vt.addPosition(down.uptimeMillis, down.position)

                    scope.launch { targetAnim.stop() }

                    horizontalDrag(down.id) { change ->
                      val dx = change.positionChange().x
                      change.consume()
                      vt.addPosition(change.uptimeMillis, change.position)
                      val nextVal = (targetAnim.value - dx / pxPerStep).coerceIn(0f, maxIdx)
                      scope.launch { targetAnim.snapTo(nextVal) }

                      val bucket = nextVal.roundToInt()
                      if (touchOuter) {
                        if (bucket != lastOuterTick) {
                          lastOuterTick = bucket
                          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          targetSpec.onSelect(bucket)
                        }
                      } else {
                        if (bucket != lastInnerTick) {
                          lastInnerTick = bucket
                          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          targetSpec.onSelect(bucket)
                        }
                      }
                    }

                    // Smooth fling momentum decay + soft settle onto nearest notch
                    val vx = vt.calculateVelocity().x
                    val velSteps = -vx / pxPerStep
                    scope.launch {
                      if (abs(velSteps) > 1.2f) {
                        targetAnim.animateDecay(
                          initialVelocity = velSteps,
                          animationSpec = exponentialDecay(frictionMultiplier = 2.6f),
                        ) {
                          val clamped = value.coerceIn(0f, maxIdx)
                          if (value != clamped) {
                            scope.launch { targetAnim.snapTo(clamped) }
                          }
                          val bucket = clamped.roundToInt()
                          if (touchOuter) {
                            if (bucket != lastOuterTick) {
                              lastOuterTick = bucket
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              targetSpec.onSelect(bucket)
                            }
                          } else {
                            if (bucket != lastInnerTick) {
                              lastInnerTick = bucket
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              targetSpec.onSelect(bucket)
                            }
                          }
                        }
                      }
                      val snapped = targetAnim.value.coerceIn(0f, maxIdx).roundToInt().toFloat()
                      targetAnim.animateTo(snapped, tween(140))
                      targetSpec.onSelect(snapped.toInt())
                    }
                  }
                }
              } else Modifier
            ),
        ) {
          val w = size.width
          val h = size.height
          val cx = w / 2f
          val cy = h - 38.dp.toPx()
          val domeRadius = when {
            outerSpec != null -> (w * 0.50f).coerceAtLeast(166.dp.toPx())
            innerSpec != null -> (w * 0.42f).coerceAtLeast(124.dp.toPx())
            else -> 0f
          }

          if (innerSpec != null) {
            val domePath = Path().apply {
              addOval(
                Rect(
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
                colors = listOf(Color(0xEE141E29), Color(0xF60B1118)),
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
              size = Size(domeRadius * 2f, domeRadius * 2f),
              style = Stroke(width = 1.dp.toPx()),
            )
          } else {
            drawRoundRect(
              color = ProPanelBg,
              topLeft = Offset(4.dp.toPx(), 6.dp.toPx()),
              size = Size(w - 8.dp.toPx(), h - 10.dp.toPx()),
              cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            )
          }

          // INNER WHEEL (always used for single selection; 1st control when 2 selected)
          if (innerSpec != null) {
            val innerR = if (outerSpec != null) domeRadius - 82.dp.toPx() else domeRadius - 26.dp.toPx()
            val isPrimary = outerSpec == null
            drawSmoothRulerRing(
              cx = cx,
              cy = cy,
              radius = innerR,
              labels = innerSpec.labels,
              showLabel = innerSpec.showLabel,
              scrollPos = innerScroll.value,
              selectedIndex = innerScroll.value.roundToInt(),
              stepDeg = if (innerSpec.labels.size > 20) 7.5f else if (innerSpec.labels.size > 14) 9.5f else 13f,
              accentColor = if (isPrimary) DeshantarAmberBright else DeshantarAmber,
              isPrimary = isPrimary,
            )
          }

          // OUTER (UPPER) WHEEL (ONLY shown when 2 controls are selected!)
          if (outerSpec != null) {
            val outerR = domeRadius - 24.dp.toPx()
            drawSmoothRulerRing(
              cx = cx,
              cy = cy,
              radius = outerR,
              labels = outerSpec.labels,
              showLabel = outerSpec.showLabel,
              scrollPos = outerScroll.value,
              selectedIndex = outerScroll.value.roundToInt(),
              stepDeg = if (outerSpec.labels.size > 20) 6.5f else if (outerSpec.labels.size > 14) 8.5f else 11.5f,
              accentColor = DeshantarAmberBright,
              isPrimary = true,
            )
          }
        }

        // Bottom 5 Pro Control Icons inside the dome
        Row(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ProControlType.entries.forEach { ctrl ->
            val isOuter = ctrl == outerCtrl
            val isInner = ctrl == innerCtrl
            val isPrimary = isOuter || (isInner && outerCtrl == null)
            val isSecondary = isInner && outerCtrl != null

            val valueLabel = when (ctrl) {
              ProControlType.FOCUS -> formatFocusDistance(proState.focusDistance)
              ProControlType.SHUTTER -> formatShutterSpeed(proState.shutterTimeNs)
              ProControlType.ISO -> proState.iso?.toString() ?: "A"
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

    // Minimal centered up/down arrow pull handle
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

        // Fixed amber center indicator line (sits cleanly BELOW the readout pill)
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

      // Live Zoom readout pill cleanly above the needle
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

private fun DrawScope.drawSmoothRulerRing(
  cx: Float,
  cy: Float,
  radius: Float,
  labels: List<String>,
  showLabel: List<Boolean>,
  scrollPos: Float,
  selectedIndex: Int,
  stepDeg: Float,
  accentColor: Color,
  isPrimary: Boolean,
) {
  val textPaint = android.graphics.Paint().apply {
    isAntiAlias = true
    textAlign = android.graphics.Paint.Align.CENTER
    textSize = (if (isPrimary) 11.5.sp else 9.5.sp).toPx()
    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
  }

  // Fixed top-center amber indicator needle — sits cleanly BELOW the label (zero overlap!)
  drawLine(
    color = accentColor,
    start = Offset(cx, cy - radius + 1.dp.toPx()),
    end = Offset(cx, cy - radius - 14.dp.toPx()),
    strokeWidth = (if (isPrimary) 2.6.dp else 2.dp).toPx(),
    cap = StrokeCap.Round,
  )

  for (i in labels.indices) {
    val deg = -90f + (i - scrollPos) * stepDeg
    if (deg !in -166f..-14f) continue

    val rad = deg * PI / 180.0
    val isMajor = showLabel.getOrElse(i) { true }
    val isSelected = i == selectedIndex

    // Smooth tick length hierarchy
    val innerLen = when {
      isSelected -> 12.dp.toPx()
      isMajor -> 10.dp.toPx()
      else -> 5.5.dp.toPx()
    }
    val p1 = Offset(cx + radius * cos(rad).toFloat(), cy + radius * sin(rad).toFloat())
    val p2 = Offset(cx + (radius - innerLen) * cos(rad).toFloat(), cy + (radius - innerLen) * sin(rad).toFloat())

    // Gentle edge fade as ticks roll off the sides of the dome
    val edgeAlpha = (1f - (abs(deg + 90f) / 78f)).coerceIn(0.18f, 1f)

    drawLine(
      color = when {
        isSelected -> accentColor
        isMajor -> Color.White.copy(alpha = (if (isPrimary) 0.9f else 0.65f) * edgeAlpha)
        else -> Color.White.copy(alpha = (if (isPrimary) 0.45f else 0.30f) * edgeAlpha)
      },
      start = p1,
      end = p2,
      strokeWidth = if (isSelected) 2.4.dp.toPx() else if (isMajor) 1.5.dp.toPx() else 1.1.dp.toPx(),
      cap = StrokeCap.Round,
    )

    // Tangential label cleanly ABOVE the tick & needle (zero overlap!)
    if (isMajor || isSelected) {
      val labelR = radius + (if (isPrimary) 17.dp else 13.dp).toPx()
      val lx = cx + labelR * cos(rad).toFloat()
      val ly = cy + labelR * sin(rad).toFloat()
      val baseColor = if (isSelected) accentColor else Color.White.copy(alpha = if (isPrimary) 0.9f else 0.62f)
      textPaint.color = baseColor.copy(alpha = baseColor.alpha * edgeAlpha).toArgb()
      rotate(degrees = deg + 90f, pivot = Offset(lx, ly)) {
        drawContext.canvas.nativeCanvas.drawText(labels[i], lx, ly + 4.dp.toPx(), textPaint)
      }
    }
  }
}
