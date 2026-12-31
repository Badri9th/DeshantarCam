package com.fieldcam.gpsmapcamera.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.fieldcam.gpsmapcamera.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BgTop = Color(0xFF0E151D)
private val BgMid = Color(0xFF1A2430)
private val BgBottom = Color(0xFF0F161F)
private val AmberPrimary = Color(0xFFFFA726)
private val AmberBright = Color(0xFFFFD166)
private val AmberDeep = Color(0xFFE67E00)
private val GridSlate = Color(0xFF64748B)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFFCBD5E1)
private val TextSubtle = Color(0xFF94A3B8)
private val TrackDark = Color(0xFF263240)

@Composable
fun SplashScreen(
  showOnboarding: Boolean = false,
  onSplashFinished: () -> Unit,
) {
  var finished by remember { mutableStateOf(false) }
  var showingOnboardingPager by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf("Initializing GPS...") }
  val scope = rememberCoroutineScope()

  val bgTop = MaterialTheme.colorScheme.background
  val bgMid = MaterialTheme.colorScheme.surfaceContainerLow
  val bgBottom = MaterialTheme.colorScheme.background
  val accent = MaterialTheme.colorScheme.primary
  val accentBright = AmberBright
  val textMain = MaterialTheme.colorScheme.onBackground
  val textSub = MaterialTheme.colorScheme.onSurfaceVariant

  // Entrance animations
  val logoScale = remember { Animatable(0.84f) }
  val logoAlpha = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }
  val loadProgress = remember { Animatable(0f) }

  // Continuous radar & status dot animations
  val infinite = rememberInfiniteTransition(label = "splash_radar")
  val outerRotation by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 12000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "outer_rot",
  )
  val sweepRotation by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "sweep_rot",
  )
  val pulse1 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulse_1",
  )
  val pulse2 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, delayMillis = 1100, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulse_2",
  )
  val dotPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 3f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "dot_phase",
  )

  // Signature Lottie animation (amber-gold)
  val signatureComp by rememberLottieComposition(
    LottieCompositionSpec.RawRes(R.raw.signature)
  )
  val signatureProgress by animateLottieCompositionAsState(
    composition = signatureComp,
    iterations = 1,
    isPlaying = signatureComp != null,
    speed = 1.35f,
  )

  LaunchedEffect(Unit) {
    launch {
      logoAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    launch {
      logoScale.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }
    launch {
      delay(180L)
      titleAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    launch {
      loadProgress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
    }
    launch {
      delay(500L)
      statusMessage = "Searching satellites..."
      delay(600L)
      statusMessage = "Ready"
    }
    delay(1500L)
    if (showOnboarding) {
      showingOnboardingPager = true
    } else if (!finished) {
      finished = true
      onSplashFinished()
    }
  }

  if (showingOnboardingPager) {
    val pages = remember {
      listOf(
        Triple(
          Icons.Default.CameraAlt,
          "Live GPS & Pro Camera",
          "Capture geotagged photos and videos with live coordinates, weather, GNSS satellites, and smooth Pro dials.",
        ),
        Triple(
          Icons.Default.Map,
          "Offline Pins & Maps",
          "Save site locations with geofence locks, pre-download offline map tiles, and keep full encrypted .gmc backups.",
        ),
        Triple(
          Icons.Default.Description,
          "Reports & Batch Stamping",
          "Add GPS stamps to existing photos & videos with dynamic ticking clocks, and export PDF, CSV, or KML/KMZ reports.",
        ),
      )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(bgTop)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(24.dp),
    ) {
      TextButton(
        onClick = {
          if (!finished) {
            finished = true
            onSplashFinished()
          }
        },
        modifier = Modifier.align(Alignment.TopEnd),
      ) {
        Text("Skip", color = textSub)
      }

      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxWidth().weight(1f),
        ) { pageIdx ->
          val (icon, title, body) = pages[pageIdx]
          Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(28.dp),
              color = accent.copy(alpha = 0.16f),
              modifier = Modifier.size(96.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(46.dp))
              }
            }
            Spacer(Modifier.height(28.dp))
            Text(title, color = textMain, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(body, color = textSub, fontSize = 14.5.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(bottom = 24.dp),
        ) {
          repeat(pages.size) { i ->
            val selected = pagerState.currentPage == i
            Box(
              modifier = Modifier
                .size(width = if (selected) 24.dp else 8.dp, height = 8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) accent else textSub.copy(alpha = 0.35f)),
            )
          }
        }

        val isLast = pagerState.currentPage == pages.lastIndex
        Button(
          onClick = {
            if (isLast) {
              if (!finished) {
                finished = true
                onSplashFinished()
              }
            } else {
              scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MaterialTheme.colorScheme.onPrimary),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
          Text(if (isLast) "Get Started" else "Next", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
      }
    }
    return
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(bgTop, bgMid, bgBottom),
        )
      ),
  ) {
    // Responsive hero size that adapts smoothly across phones, foldables, and tablets
    val heroSize = min(maxWidth * 0.78f, maxHeight * 0.36f).coerceIn(220.dp, 360.dp)
    val logoSize = heroSize * 0.44f
    val progressWidth = (maxWidth * 0.62f).coerceIn(200.dp, 300.dp)

    // Soft centered ambient amber glow behind the hero emblem
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height * 0.39f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            AmberPrimary.copy(alpha = 0.16f),
            AmberDeep.copy(alpha = 0.05f),
            Color.Transparent,
          ),
          center = center,
          radius = heroSize.toPx() * 0.85f,
        ),
        center = center,
        radius = heroSize.toPx() * 0.85f,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.weight(1.05f))

      // Animated radar rings, globe grid & transparent DeshantarCam logo
      Box(
        modifier = Modifier.size(heroSize),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cx = size.width / 2f
          val cy = size.height / 2f
          val center = Offset(cx, cy)
          val maxR = size.minDimension / 2f

          // Subtle globe wireframe grid
          val globeR = maxR * 0.86f
          drawCircle(
            color = GridSlate.copy(alpha = 0.22f),
            radius = globeR,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
          )
          // Latitude ellipses
          listOf(0.32f, 0.64f).forEach { factor ->
            val ry = globeR * factor
            drawOval(
              color = GridSlate.copy(alpha = 0.14f),
              topLeft = Offset(cx - globeR, cy - ry),
              size = Size(globeR * 2f, ry * 2f),
              style = Stroke(width = 0.9.dp.toPx()),
            )
          }
          // Longitude ellipses
          listOf(0.36f, 0.70f).forEach { factor ->
            val rx = globeR * factor
            drawOval(
              color = GridSlate.copy(alpha = 0.14f),
              topLeft = Offset(cx - rx, cy - globeR),
              size = Size(rx * 2f, globeR * 2f),
              style = Stroke(width = 0.9.dp.toPx()),
            )
          }
          // Crosshair axes
          drawLine(
            color = GridSlate.copy(alpha = 0.16f),
            start = Offset(cx - maxR * 0.96f, cy),
            end = Offset(cx + maxR * 0.96f, cy),
            strokeWidth = 0.9.dp.toPx(),
          )
          drawLine(
            color = GridSlate.copy(alpha = 0.16f),
            start = Offset(cx, cy - maxR * 0.96f),
            end = Offset(cx, cy + maxR * 0.96f),
            strokeWidth = 0.9.dp.toPx(),
          )

          // Two smooth pulsing radar rings
          listOf(pulse1, pulse2).forEach { p ->
            val r = maxR * (0.48f + 0.44f * p)
            val alpha = (1f - p) * 0.36f
            drawCircle(
              color = AmberPrimary.copy(alpha = alpha),
              radius = r,
              center = center,
              style = Stroke(width = (1.6f * (1f - p) + 0.6f).dp.toPx()),
            )
          }

          // Outer slowly rotating dashed orbital ring
          rotate(degrees = outerRotation, pivot = center) {
            drawCircle(
              color = AmberPrimary.copy(alpha = 0.34f),
              radius = maxR * 0.76f,
              center = center,
              style = Stroke(
                width = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
              ),
            )
            // Tiny golden orbital nodes
            listOf(35.0, 215.0).forEach { deg ->
              val rad = deg * PI / 180.0
              val node = Offset(
                cx + (maxR * 0.76f * cos(rad)).toFloat(),
                cy + (maxR * 0.76f * sin(rad)).toFloat(),
              )
              drawCircle(
                color = AmberBright.copy(alpha = 0.85f),
                radius = 3.dp.toPx(),
                center = node,
              )
            }
          }

          // Inner sleek spinning golden sweep arc (replaces duplicate static ring!)
          val sweepR = maxR * 0.64f
          rotate(degrees = sweepRotation, pivot = center) {
            drawArc(
              brush = Brush.sweepGradient(
                colors = listOf(
                  Color.Transparent,
                  Color.Transparent,
                  AmberPrimary.copy(alpha = 0.25f),
                  AmberBright,
                ),
                center = center,
              ),
              startAngle = 0f,
              sweepAngle = 290f,
              useCenter = false,
              topLeft = Offset(cx - sweepR, cy - sweepR),
              size = Size(sweepR * 2f, sweepR * 2f),
              style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
            )
            // Bright leading satellite blip dot
            val rad = (290.0) * PI / 180.0
            val blip = Offset(
              cx + (sweepR * cos(rad)).toFloat(),
              cy + (sweepR * sin(rad)).toFloat(),
            )
            drawCircle(
              color = AmberBright.copy(alpha = 0.35f),
              radius = 7.dp.toPx(),
              center = blip,
            )
            drawCircle(
              color = Color.White,
              radius = 2.8.dp.toPx(),
              center = blip,
            )
          }
        }

        // Crisp transparent DeshantarCam "D" emblem
        Image(
          painter = painterResource(id = R.drawable.ic_splash_logo),
          contentDescription = "DeshantarCam Logo",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .size(logoSize)
            .scale(logoScale.value)
            .alpha(logoAlpha.value),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Sharp vector brand title & subtitle
      Column(
        modifier = Modifier.alpha(titleAlpha.value),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "DeshantarCam",
          color = textMain,
          fontSize = 31.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.4.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "GEO-TAG CAMERA & MAPPING",
          color = accent,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 2.6.sp,
        )
      }

      Spacer(modifier = Modifier.weight(0.75f))

      // Smooth filling progress bar + rotating status text + pulsing dots
      Column(
        modifier = Modifier.alpha(titleAlpha.value),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .width(progressWidth)
            .height(5.dp)
            .clip(RoundedCornerShape(50))
            .background(TrackDark),
        ) {
          val fraction = loadProgress.value.coerceIn(0f, 1f)
          Box(
            modifier = Modifier
              .fillMaxWidth(fraction)
              .height(5.dp)
              .clip(RoundedCornerShape(50))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(AmberDeep, AmberPrimary, AmberBright),
                )
              ),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3 pulsing wave status dots
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(3) { index ->
            val distance = kotlin.math.abs(dotPhase - index).let { d ->
              kotlin.math.min(d, 3f - d)
            }
            val active = (1f - (distance / 1.1f)).coerceIn(0f, 1f)
            Box(
              modifier = Modifier
                .size((5f + active * 2.5f).dp)
                .clip(CircleShape)
                .background(AmberPrimary.copy(alpha = 0.35f + active * 0.65f)),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
          targetState = statusMessage,
          transitionSpec = {
            fadeIn(tween(260)) togetherWith fadeOut(tween(180))
          },
          label = "splash_status",
        ) { msg ->
          Text(
            text = msg,
            color = if (msg == "Ready") accentBright else textSub,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
          )
        }
      }

      Spacer(modifier = Modifier.weight(0.65f))

      // Footer: Large amber-gold animated signature + "Developed by Badri9th"
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (signatureComp != null) {
          LottieAnimation(
            composition = signatureComp,
            progress = { signatureProgress },
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .width(116.dp)
              .aspectRatio(640f / 360f),
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Developed by Badri9th",
          color = TextMuted,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          letterSpacing = 1.0.sp,
        )
      }
    }
  }
}
