package com.fieldcam.gpsmapcamera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.fieldcam.gpsmapcamera.R
import kotlinx.coroutines.delay

private val SplashBackground = Color(0xFF1A222B)
private val FooterTextColor = Color(0xFFCBD5E1)

@Composable
fun SplashScreen(
  onSplashFinished: () -> Unit,
) {
  var finished by remember { mutableStateOf(false) }

  val mainComp by rememberLottieComposition(
    LottieCompositionSpec.RawRes(R.raw.splash_animation)
  )
  val mainProgress by animateLottieCompositionAsState(
    composition = mainComp,
    iterations = 1,
    isPlaying = mainComp != null,
  )

  val signatureComp by rememberLottieComposition(
    LottieCompositionSpec.RawRes(R.raw.signature)
  )
  val signatureProgress by animateLottieCompositionAsState(
    composition = signatureComp,
    iterations = 1,
    isPlaying = signatureComp != null,
    speed = 1.15f,
  )

  fun finishOnce() {
    if (!finished) {
      finished = true
      onSplashFinished()
    }
  }

  LaunchedEffect(mainComp, mainProgress) {
    if (mainComp != null && mainProgress >= 1f) {
      finishOnce()
    }
  }

  // Fallback in case the animation fails to load on a device
  LaunchedEffect(Unit) {
    delay(4800L)
    finishOnce()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(SplashBackground),
    contentAlignment = Alignment.Center,
  ) {
    // Full-screen responsive splash animation (576x1024 native portrait)
    LottieAnimation(
      composition = mainComp,
      progress = { mainProgress },
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Bottom footer: animated signature + "Developed by Badri9th"
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (signatureComp != null) {
        LottieAnimation(
          composition = signatureComp,
          progress = { signatureProgress },
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .height(34.dp)
            .aspectRatio(640f / 360f),
        )
        Spacer(modifier = Modifier.height(2.dp))
      }
      Text(
        text = "Developed by Badri9th",
        color = FooterTextColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.9.sp,
      )
    }
  }
}
