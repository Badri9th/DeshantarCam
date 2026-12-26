package com.fieldcam.gpsmapcamera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.fieldcam.gpsmapcamera.R
import kotlinx.coroutines.delay

private val SplashBackground = Color(0xFF232D38)

@Composable
fun SplashScreen(
  onSplashFinished: () -> Unit,
) {
  var finished by remember { mutableStateOf(false) }

  val compositionResult = rememberLottieComposition(
    LottieCompositionSpec.RawRes(R.raw.splash_animation)
  )
  val composition = compositionResult.value
  val progress by animateLottieCompositionAsState(
    composition = composition,
    iterations = 1,
    isPlaying = composition != null,
  )

  fun finishOnce() {
    if (!finished) {
      finished = true
      onSplashFinished()
    }
  }

  LaunchedEffect(composition, progress) {
    if (composition != null && progress >= 1f) {
      finishOnce()
    }
  }

  // Fallback in case the animation fails to load on a device
  LaunchedEffect(Unit) {
    delay(4500L)
    finishOnce()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(SplashBackground),
    contentAlignment = Alignment.Center,
  ) {
    LottieAnimation(
      composition = composition,
      progress = { progress },
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth(0.85f)
        .aspectRatio(1f),
    )
  }
}
