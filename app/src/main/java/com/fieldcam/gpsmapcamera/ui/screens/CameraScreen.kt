package com.fieldcam.gpsmapcamera.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.location.Location
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.ScaleGestureDetector
import android.view.Surface
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.effects.OverlayEffect
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.fieldcam.gpsmapcamera.BuildConfig
import com.fieldcam.gpsmapcamera.data.AppUpdateManager
import com.fieldcam.gpsmapcamera.data.CameraCapabilitiesHelper
import com.fieldcam.gpsmapcamera.model.CameraAspectRatio
import com.fieldcam.gpsmapcamera.model.CameraFilter
import com.fieldcam.gpsmapcamera.model.GridMode
import com.fieldcam.gpsmapcamera.model.StampOrientation
import com.fieldcam.gpsmapcamera.model.StampPosition
import com.fieldcam.gpsmapcamera.model.TouchAction
import com.fieldcam.gpsmapcamera.model.VideoQualityOption
import com.fieldcam.gpsmapcamera.stamp.StampBitmapRenderer
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import com.fieldcam.gpsmapcamera.ui.components.BetaBadge
import com.fieldcam.gpsmapcamera.ui.components.DeshantarAmber
import com.fieldcam.gpsmapcamera.ui.components.DeshantarAmberBright
import com.fieldcam.gpsmapcamera.ui.components.HalfCircleZoomDial
import com.fieldcam.gpsmapcamera.ui.components.LiveStampOverlay
import com.fieldcam.gpsmapcamera.ui.components.ProCameraState
import com.fieldcam.gpsmapcamera.ui.components.ProControlType
import com.fieldcam.gpsmapcamera.ui.components.ProRadialDialToolbar
import com.fieldcam.gpsmapcamera.ui.components.ProWbOptions
import com.fieldcam.gpsmapcamera.ui.components.ReleaseNotesCard
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@kotlin.OptIn(ExperimentalFoundationApi::class)
@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraScreen(
  viewModel: MainViewModel,
  onOpenLocations: () -> Unit,
  onOpenTemplates: () -> Unit,
  onOpenGallery: () -> Unit,
  onOpenReports: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAddGpsStamp: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  val settings by viewModel.settings.collectAsState()
  val liveLoc by viewModel.liveLocation.collectAsState()
  val resolvedLoc by viewModel.resolvedLocation.collectAsState()
  val weather by viewModel.weather.collectAsState()
  val sensors by viewModel.sensors.collectAsState()
  val mapBmp by viewModel.miniMapBitmap.collectAsState()
  val lastUri by viewModel.lastCapturedUri.collectAsState()
  val lastThumb by viewModel.lastThumbnail.collectAsState()
  val banner by viewModel.statusBanner.collectAsState()
  val qrText by viewModel.qrDetected.collectAsState()
  val showNoteDialog by viewModel.pendingPostCaptureNotePrompt.collectAsState()
  val quickShareUri by viewModel.pendingQuickShareUri.collectAsState()
  val updateState by viewModel.updateState.collectAsState()

  var pendingApkInstallFile by remember { mutableStateOf<File?>(null) }
  val unknownAppsLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) {
    val file = pendingApkInstallFile
    if (file != null && file.exists() && AppUpdateManager.canInstallPackages(context)) {
      pendingApkInstallFile = null
      context.startActivity(AppUpdateManager.buildInstallApkIntent(context, file))
    }
  }

  LaunchedEffect(settings.autoCheckUpdates) {
    if (settings.autoCheckUpdates) {
      viewModel.checkForUpdates(manual = false)
    }
  }

  val latestSettings by rememberUpdatedState(settings)
  val latestLiveLoc by rememberUpdatedState(liveLoc)
  val latestResolvedLoc by rememberUpdatedState(resolvedLoc)
  val latestWeather by rememberUpdatedState(weather)
  val latestSensors by rememberUpdatedState(sensors)
  val latestMapBmp by rememberUpdatedState(mapBmp)

  fun requiredPerms(): Array<String> {
    val list = mutableListOf(
      Manifest.permission.CAMERA,
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
      Manifest.permission.RECORD_AUDIO,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      list += Manifest.permission.READ_MEDIA_IMAGES
      list += Manifest.permission.READ_MEDIA_VIDEO
    } else {
      list += Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return list.toTypedArray()
  }

  var hasCameraPerm by remember {
    mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
  }
  var hasLocationPerm by remember {
    mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
  }
  var hasAudioPerm by remember {
    mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
  }
  var hasMediaPerm by remember {
    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED)
  }

  val permLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { results ->
    hasCameraPerm = results[Manifest.permission.CAMERA] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    hasLocationPerm = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    hasAudioPerm = results[Manifest.permission.RECORD_AUDIO] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    hasMediaPerm = results[mediaPerm] == true ||
      ContextCompat.checkSelfPermission(context, mediaPerm) == PackageManager.PERMISSION_GRANTED
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPerm || !hasLocationPerm || !hasMediaPerm) {
      permLauncher.launch(requiredPerms())
    }
  }

  LaunchedEffect(hasLocationPerm, hasAudioPerm, hasMediaPerm) {
    viewModel.startTelemetry(hasLocationPerm, hasAudioPerm)
    viewModel.refreshMedia()
  }

  LaunchedEffect(quickShareUri) {
    val uri = quickShareUri ?: return@LaunchedEffect
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/jpeg"
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Geotagged Photo"))
    viewModel.consumeQuickShareUri()
  }

  LaunchedEffect(banner) {
    if (banner != null) {
      delay(2200L)
      viewModel.clearBanner()
    }
  }

  // Physical Device Orientation listener (0, 90, 180, 270) covering full 360° with clean 45° sectors
  var physicalSensorStep by remember { mutableIntStateOf(0) }
  DisposableEffect(context) {
    val listener = object : OrientationEventListener(context) {
      override fun onOrientationChanged(orientation: Int) {
        if (orientation == ORIENTATION_UNKNOWN) return
        val next = when {
          orientation >= 325 || orientation <= 35 -> 0
          orientation in 55..125 -> 90
          orientation in 145..215 -> 180
          orientation in 235..305 -> 270
          else -> physicalSensorStep
        }
        if (next != physicalSensorStep) {
          physicalSensorStep = next
        }
      }
    }
    if (listener.canDetectOrientation()) listener.enable()
    onDispose { listener.disable() }
  }

  val effectiveStep = when (settings.stampConfig.orientation) {
    StampOrientation.PORTRAIT -> 0
    StampOrientation.LANDSCAPE -> if (physicalSensorStep == 90 || physicalSensorStep == 270) physicalSensorStep else 270
    StampOrientation.AUTOMATIC -> physicalSensorStep
  }
  val latestEffectiveStep by rememberUpdatedState(effectiveStep)

  val targetUiRotationDeg = when (effectiveStep) {
    270 -> 90f
    90 -> -90f
    180 -> 180f
    else -> 0f
  }
  val targetSurfaceRotation = when (effectiveStep) {
    270 -> Surface.ROTATION_90
    90 -> Surface.ROTATION_270
    180 -> Surface.ROTATION_180
    else -> Surface.ROTATION_0
  }
  val uiRot by animateFloatAsState(
    targetValue = targetUiRotationDeg,
    animationSpec = tween(durationMillis = 220),
    label = "uiOrientation",
  )

  // Long-press tooltip state
  var tooltipLabel by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(tooltipLabel) {
    if (tooltipLabel != null) {
      delay(2200L)
      tooltipLabel = null
    }
  }

  fun showTooltip(label: String) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    tooltipLabel = label
  }

  var isVideoMode by remember { mutableStateOf(false) }
  var isFrontCamera by remember { mutableStateOf(false) }
  var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
  var zoomRatio by remember { mutableFloatStateOf(1f) }
  var minZoomRatio by remember { mutableFloatStateOf(1f) }
  var maxZoomRatio by remember { mutableFloatStateOf(6f) }
  var showFilters by remember { mutableStateOf(false) }
  var showExposurePanel by remember { mutableStateOf(false) }
  var activeTopMenu by remember { mutableStateOf("") } // "", "aspect", "timer", "more", "fx"
  var showAspectMenu by remember { mutableStateOf(false) }
  var showProfileDialog by remember { mutableStateOf(false) }
  var countdown by remember { mutableIntStateOf(0) }
  var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
  var focusLocked by remember { mutableStateOf(false) }
  var isDraggingEvSlider by remember { mutableStateOf(false) }
  var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
  var focusLongPressJob by remember { mutableStateOf<Job?>(null) }
  var focusTorchJob by remember { mutableStateOf<Job?>(null) }
  val focusScale = remember { androidx.compose.animation.core.Animatable(1.45f) }
  val focusAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
  var zoomPillVisible by remember { mutableStateOf(false) }
  LaunchedEffect(zoomRatio) {
    if (zoomRatio > 1.02f || zoomRatio < 0.98f) {
      zoomPillVisible = true
    } else {
      delay(900L)
      if (zoomRatio in 0.98f..1.02f) zoomPillVisible = false
    }
  }
  var lastAnimatedTap by remember { mutableStateOf<Offset?>(null) }
  var lastAnimatedLocked by remember { mutableStateOf(false) }
  LaunchedEffect(focusTapOffset, focusLocked, isDraggingEvSlider) {
    val tap = focusTapOffset
    if (tap == null) {
      lastAnimatedTap = null
      lastAnimatedLocked = false
      return@LaunchedEffect
    }
    if (isDraggingEvSlider) {
      focusScale.snapTo(1f)
      focusAlpha.snapTo(1f)
      return@LaunchedEffect
    }
    if (tap != lastAnimatedTap || focusLocked != lastAnimatedLocked) {
      lastAnimatedTap = tap
      lastAnimatedLocked = focusLocked
      focusScale.snapTo(if (focusLocked) 1.18f else 1.48f)
      focusAlpha.snapTo(1f)
      focusScale.animateTo(1f, tween(210))
    }
    if (!focusLocked) {
      delay(1250L)
      focusAlpha.animateTo(0f, tween(280))
      if (!focusLocked && !isDraggingEvSlider) focusTapOffset = null
    }
  }
  var activeRecording by remember { mutableStateOf<Recording?>(null) }
  var isRecordingVideo by remember { mutableStateOf(false) }
  var isRecordingPaused by remember { mutableStateOf(false) }
  var recordingSeconds by remember { mutableIntStateOf(0) }

  // Shutter flash & button capture animation state
  var showShutterFlash by remember { mutableStateOf(false) }
  var isShutterAnimating by remember { mutableStateOf(false) }
  var previewPopped by remember { mutableStateOf(false) }
  val shutterScale by animateFloatAsState(
    targetValue = if (isShutterAnimating) 0.80f else 1f,
    animationSpec = tween(durationMillis = 120),
    label = "shutterScale",
  )
  val flashAlpha by animateFloatAsState(
    targetValue = if (showShutterFlash) 0.82f else 0f,
    animationSpec = tween(durationMillis = 110),
    label = "shutterFlash",
  )
  val previewScale by animateFloatAsState(
    targetValue = if (previewPopped) 1.18f else 1f,
    animationSpec = tween(durationMillis = 150),
    label = "previewPop",
  )
  LaunchedEffect(lastUri) {
    if (lastUri != null) {
      previewPopped = true
      delay(160L)
      previewPopped = false
    }
  }

  // Exposure & Camera2 Pro hardware bounds
  var evMinIndex by remember { mutableIntStateOf(-4) }
  var evMaxIndex by remember { mutableIntStateOf(4) }
  var evStepSize by remember { mutableFloatStateOf(0.5f) }
  var proExpanded by remember { mutableStateOf(false) }
  var activeProControls by remember { mutableStateOf<List<ProControlType>>(emptyList()) }
  var showZoomDial by remember { mutableStateOf(false) }
  var proState by remember { mutableStateOf(ProCameraState(evIndex = settings.evIndex)) }
  var proMaxFocusDiopters by remember { mutableFloatStateOf(8f) }
  var proIsoRange by remember { mutableStateOf(100..3200) }
  var proShutterRangeNs by remember { mutableStateOf(250_000L..1_000_000_000L) }
  var meteredIso by remember { mutableStateOf<Int?>(null) }
  var meteredShutterNs by remember { mutableStateOf<Long?>(null) }
  var meteredFocusDiopters by remember { mutableStateOf<Float?>(null) }
  var lastMeterUpdateMs by remember { mutableLongStateOf(0L) }

  // Reset zoom, focus lock, and manual Pro overrides when switching lenses
  // (preserve launch-time settings.evIndex sync on initial composition)
  var lastLensIsFront by remember { mutableStateOf(isFrontCamera) }
  LaunchedEffect(isFrontCamera) {
    zoomRatio = 1f
    focusLocked = false
    focusTapOffset = null
    isDraggingEvSlider = false
    if (lastLensIsFront != isFrontCamera) {
      lastLensIsFront = isFrontCamera
      proState = ProCameraState()
    }
  }

  // Keep settings.evIndex synced with single source of truth proState.evIndex
  LaunchedEffect(proState.evIndex) {
    if (latestSettings.evIndex != proState.evIndex) {
      viewModel.updateSettings { it.copy(evIndex = proState.evIndex) }
    }
  }

  // Hold stable binding rotation when recording so an active recording isn't interrupted by rotating
  var bindSurfaceRotation by remember { mutableIntStateOf(targetSurfaceRotation) }
  LaunchedEffect(targetSurfaceRotation, isRecordingVideo) {
    if (!isRecordingVideo) {
      bindSurfaceRotation = targetSurfaceRotation
    }
  }

  LaunchedEffect(isRecordingVideo, isRecordingPaused) {
    if (!isRecordingVideo) {
      recordingSeconds = 0
      isRecordingPaused = false
    } else {
      while (isRecordingVideo) {
        delay(1000L)
        if (!isRecordingPaused) recordingSeconds++
      }
    }
  }

  var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
  var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
  var cameraRef by remember { mutableStateOf<Camera?>(null) }
  // Keep Camera2 Pro hardware ranges synced with the active camera lens
  LaunchedEffect(cameraRef) {
    val cam = cameraRef ?: return@LaunchedEffect
    runCatching {
      val info = Camera2CameraInfo.from(cam.cameraInfo)
      val minFocus = info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
      if (minFocus != null && minFocus > 0f) proMaxFocusDiopters = minFocus
      val isoR = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
      if (isoR != null) proIsoRange = isoR.lower..isoR.upper
      val expR = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
      if (expR != null) proShutterRangeNs = expR.lower..expR.upper
    }
  }
  // Apply real Camera2Interop manual Focus, Shutter, ISO, WB & EV controls
  LaunchedEffect(proState, cameraRef) {
    val cam = cameraRef ?: return@LaunchedEffect
    runCatching {
      val expState = cam.cameraInfo.exposureState
      val isAeOff = proState.iso != null || proState.shutterTimeNs != null
      if (expState.isExposureCompensationSupported) {
        evMinIndex = expState.exposureCompensationRange.lower
        evMaxIndex = expState.exposureCompensationRange.upper
        evStepSize = expState.exposureCompensationStep.toFloat()
      }
      val c2Ctrl = Camera2CameraControl.from(cam.cameraControl)
      if (!proState.hasAnyManualOverride) {
        c2Ctrl.clearCaptureRequestOptions()
      } else {
        val builder = CaptureRequestOptions.Builder()
        val fd = proState.focusDistance
        if (fd != null) {
          builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
          builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, fd)
        }
        if (isAeOff) {
          builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
          proState.iso?.let { isoVal ->
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, isoVal)
          }
          proState.shutterTimeNs?.let { shutterVal ->
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutterVal)
          }
        }
        if (proState.wbIndex != 0) {
          ProWbOptions.getOrNull(proState.wbIndex)?.let { wb ->
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, wb.awbMode)
          }
        }
        c2Ctrl.setCaptureRequestOptions(builder.build())
      }
      if (expState.isExposureCompensationSupported && !isAeOff) {
        cam.cameraControl.setExposureCompensationIndex(proState.evIndex.coerceIn(evMinIndex, evMaxIndex))
      }
    }
  }
  DisposableEffect(cameraRef, lifecycleOwner) {
    val cam = cameraRef
    if (cam == null) {
      onDispose { }
    } else {
      val obs = Observer<ZoomState> { zs ->
        minZoomRatio = zs.minZoomRatio.coerceAtLeast(0.5f)
        maxZoomRatio = zs.maxZoomRatio.coerceAtLeast(1f)
      }
      cam.cameraInfo.zoomState.observe(lifecycleOwner, obs)
      onDispose {
        cam.cameraInfo.zoomState.removeObserver(obs)
      }
    }
  }
  val previewView = remember {
    PreviewView(context).apply {
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
      scaleType = PreviewView.ScaleType.FILL_CENTER
    }
  }
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val latestIsFront by rememberUpdatedState(isFrontCamera)

  // Apply FX color filter + picture brightness live to PreviewView
  LaunchedEffect(settings.activeFilter, settings.brightnessOffset) {
    val cm = StampBitmapRenderer.filterColorMatrix(settings.activeFilter, settings.brightnessOffset)
    if (cm != null) {
      val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
      previewView.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
    } else {
      previewView.setLayerType(View.LAYER_TYPE_NONE, null)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      cameraRef?.cameraControl?.enableTorch(false)
      analysisExecutor.shutdown()
    }
  }

  fun captureNow() {
    val ic = imageCapture ?: return
    focusTorchJob?.cancel()
    if (flashMode != ImageCapture.FLASH_MODE_ON) {
      cameraRef?.cameraControl?.enableTorch(false)
    }
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    scope.launch {
      showShutterFlash = true
      isShutterAnimating = true
      delay(120L)
      showShutterFlash = false
      isShutterAnimating = false
    }
    ic.targetRotation = targetSurfaceRotation
    val capturedStep = effectiveStep
    val tmp = File(context.cacheDir, "raw_${System.currentTimeMillis()}.jpg")
    val opts = ImageCapture.OutputFileOptions.Builder(tmp).build()
    ic.takePicture(
      opts,
      ContextCompat.getMainExecutor(context),
      object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
          viewModel.onRawPhotoCaptured(tmp, isFrontCamera, capturedStep)
        }

        override fun onError(exception: ImageCaptureException) {
          viewModel.setBanner("Capture failed: ${exception.message}")
        }
      },
    )
  }

  fun triggerPhotoCapture() {
    val t = settings.timerSeconds
    if (t <= 0) {
      captureNow()
    } else {
      scope.launch {
        for (sec in t downTo 1) {
          countdown = sec
          delay(1000L)
        }
        countdown = 0
        captureNow()
      }
    }
  }

  @SuppressLint("MissingPermission")
  fun toggleVideoRecording() {
    val cur = activeRecording
    if (cur != null) {
      cur.stop()
      activeRecording = null
      isRecordingVideo = false
      return
    }
    val vc = videoCapture ?: return
    val name = "VID_${System.currentTimeMillis()}.mp4"
    val values = ContentValues().apply {
      put(MediaStore.Video.Media.DISPLAY_NAME, name)
      put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
      put(
        MediaStore.Video.Media.RELATIVE_PATH,
        "${Environment.DIRECTORY_MOVIES}/DeshantarCam/${settings.activeFolderName}",
      )
    }
    val builder = MediaStoreOutputOptions.Builder(
      context.contentResolver,
      MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
    ).setContentValues(values)

    if (liveLoc.hasFix) {
      val androidLoc = Location("gps").apply {
        latitude = resolvedLoc.latitude
        longitude = resolvedLoc.longitude
        altitude = liveLoc.altitudeMeters
      }
      builder.setLocation(androidLoc)
    }

    var pending = vc.output.prepareRecording(context, builder.build())
    if (settings.videoWithVoice && hasAudioPerm) {
      pending = pending.withAudioEnabled()
    }
    activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
      when (event) {
        is VideoRecordEvent.Start -> {
          isRecordingVideo = true
          isRecordingPaused = false
        }
        is VideoRecordEvent.Pause -> isRecordingPaused = true
        is VideoRecordEvent.Resume -> isRecordingPaused = false
        is VideoRecordEvent.Finalize -> {
          isRecordingVideo = false
          isRecordingPaused = false
          activeRecording = null
          viewModel.refreshMedia()
          viewModel.setBanner(if (event.hasError()) "Video error" else "GPS-stamped video saved")
        }
      }
    }
  }

  fun togglePauseResumeRecording() {
    val rec = activeRecording ?: return
    if (isRecordingPaused) {
      rec.resume()
      isRecordingPaused = false
    } else {
      rec.pause()
      isRecordingPaused = true
    }
  }

  fun snapPhotoDuringRecording() {
    val frame = previewView.bitmap ?: return
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    scope.launch {
      showShutterFlash = true
      delay(110L)
      showShutterFlash = false
    }
    viewModel.onVideoSnapshotCaptured(frame, isFrontCamera, effectiveStep)
  }

  var activeOverlayEffect by remember { mutableStateOf<OverlayEffect?>(null) }
  DisposableEffect(Unit) {
    onDispose {
      activeOverlayEffect?.close()
      activeOverlayEffect = null
    }
  }

  val videoBindRotation = if (isVideoMode) bindSurfaceRotation else Surface.ROTATION_0

  LaunchedEffect(flashMode, imageCapture, cameraRef, isFrontCamera) {
    imageCapture?.flashMode = flashMode
    val cam = cameraRef
    if (cam != null) {
      val torchOn = flashMode == ImageCapture.FLASH_MODE_ON && !isFrontCamera && cam.cameraInfo.hasFlashUnit()
      cam.cameraControl.enableTorch(torchOn)
    }
  }

  LaunchedEffect(
    hasCameraPerm,
    isFrontCamera,
    isVideoMode,
    settings.aspectRatio,
    settings.videoQuality,
    settings.videoFps,
    settings.videoStabilizationEnabled,
    settings.backPhotoResolutionKey,
    settings.frontPhotoResolutionKey,
    settings.qrScanEnabled,
    videoBindRotation,
  ) {
    if (!hasCameraPerm) return@LaunchedEffect
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
      val provider = providerFuture.get()
      val selector = if (isFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

      val selectedPhotoKey = if (isFrontCamera) {
        settings.frontPhotoResolutionKey
      } else {
        settings.backPhotoResolutionKey
      }
      val customPhotoSize = CameraCapabilitiesHelper.parseResolutionKey(selectedPhotoKey)

      // Match preview aspect ratio strategy to user-selected framing (4:3, 16:9, 1:1)
      val previewAspectStrategy = if (isVideoMode || settings.aspectRatio == CameraAspectRatio.RATIO_16_9) {
        AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
      } else {
        AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
      }
      val previewResSelector = ResolutionSelector.Builder()
        .setAspectRatioStrategy(previewAspectStrategy)
        .setResolutionStrategy(
          ResolutionStrategy(
            Size(1920, 1080),
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
          )
        )
        .build()

      val captureResSelector = if (customPhotoSize != null) {
        val r = customPhotoSize.width.toFloat() / customPhotoSize.height.toFloat().coerceAtLeast(1f)
        val aspectStrategy = if (abs(r - 16f / 9f) < 0.1f) {
          AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        } else {
          AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        }
        ResolutionSelector.Builder()
          .setAspectRatioStrategy(aspectStrategy)
          .setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
          .setResolutionStrategy(
            ResolutionStrategy(
              customPhotoSize,
              ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
            )
          )
          .build()
      } else {
        val autoAspectStrategy = if (settings.aspectRatio == CameraAspectRatio.RATIO_16_9) {
          AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        } else {
          AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        }
        ResolutionSelector.Builder()
          .setAspectRatioStrategy(autoAspectStrategy)
          .setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
          .setResolutionStrategy(
            ResolutionStrategy(
              Size(8192, 6144),
              ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
            )
          )
          .build()
      }

      val previewBuilder = Preview.Builder()
        .setResolutionSelector(previewResSelector)
      if (isVideoMode && settings.videoStabilizationEnabled) {
        runCatching { previewBuilder.setPreviewStabilizationEnabled(true) }
      }
      Camera2Interop.Extender(previewBuilder).setSessionCaptureCallback(
        object : CameraCaptureSession.CaptureCallback() {
          override fun onCaptureCompleted(
            session: CameraCaptureSession,
            request: CaptureRequest,
            result: TotalCaptureResult,
          ) {
            val now = System.currentTimeMillis()
            if (now - lastMeterUpdateMs < 220L) return
            lastMeterUpdateMs = now
            val iso = result.get(CaptureResult.SENSOR_SENSITIVITY)
            val expNs = result.get(CaptureResult.SENSOR_EXPOSURE_TIME)
            val fd = result.get(CaptureResult.LENS_FOCUS_DISTANCE)
            if (iso != null) meteredIso = iso
            if (expNs != null) meteredShutterNs = expNs
            if (fd != null) meteredFocusDiopters = fd
          }
        }
      )
      val preview = previewBuilder.build()
        .apply {
          surfaceProvider = previewView.surfaceProvider
        }

      val ic = ImageCapture.Builder()
        .setFlashMode(flashMode)
        .setTargetRotation(targetSurfaceRotation)
        .setResolutionSelector(captureResSelector)
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
        .build()
      imageCapture = ic

      val q = when (settings.videoQuality) {
        VideoQualityOption.UHD -> Quality.UHD
        VideoQualityOption.FHD -> Quality.FHD
        VideoQualityOption.HD -> Quality.HD
        VideoQualityOption.SD -> Quality.SD
      }
      val recorder = Recorder.Builder()
        .setQualitySelector(QualitySelector.from(q, FallbackStrategy.lowerQualityOrHigherThan(q)))
        .build()
      val targetFpsRange = if (isVideoMode && settings.videoFps > 0) {
        CameraCapabilitiesHelper.resolveTargetFpsRange(context, isFrontCamera, settings.videoFps)
      } else {
        null
      }
      val vcBuilder = VideoCapture.Builder(recorder).setTargetRotation(videoBindRotation)
      if (settings.videoStabilizationEnabled) {
        runCatching { vcBuilder.setVideoStabilizationEnabled(true) }
      }
      if (targetFpsRange != null) {
        vcBuilder.setTargetFrameRate(targetFpsRange)
      }
      val vc = vcBuilder.build()
      videoCapture = vc

      activeOverlayEffect?.close()
      activeOverlayEffect = null

      val groupBuilder = UseCaseGroup.Builder().addUseCase(preview)
      if (isVideoMode) {
        groupBuilder.addUseCase(vc)
        var cachedBmp: Bitmap? = null
        var lastRenderMs = 0L
        var lastUprightW = 0
        var lastStep = -1

        val overlay = OverlayEffect(
          CameraEffect.VIDEO_CAPTURE,
          0,
          Handler(Looper.getMainLooper()),
        ) { err ->
          err.printStackTrace()
        }
        overlay.setOnDrawListener { frame ->
          val canvas = frame.overlayCanvas
          canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

          val w = frame.size.width
          val h = frame.size.height
          val rot = frame.rotationDegrees
          val uprightW = if (rot == 90 || rot == 270) h else w
          val uprightH = if (rot == 90 || rot == 270) w else h

          val now = System.currentTimeMillis()
          val stepNow = latestEffectiveStep
          if (cachedBmp == null || now - lastRenderMs >= 950L || lastUprightW != uprightW || lastStep != stepNow) {
            lastRenderMs = now
            lastUprightW = uprightW
            lastStep = stepNow
            val newBmp = StampBitmapRenderer.renderStampBitmap(
              context = context,
              targetWidth = uprightW,
              config = latestSettings.stampConfig,
              resolvedLoc = latestResolvedLoc,
              live = latestLiveLoc,
              weather = latestWeather,
              sensors = latestSensors,
              mapThumb = latestMapBmp,
              isFrontCamera = latestIsFront,
              targetHeight = uprightH,
            )
            cachedBmp?.recycle()
            cachedBmp = newBmp
          }

          val bmp = cachedBmp
          if (bmp != null) {
            canvas.save()
            when (rot) {
              90 -> {
                canvas.translate(0f, h.toFloat())
                canvas.rotate(-90f)
              }
              180 -> {
                canvas.translate(w.toFloat(), h.toFloat())
                canvas.rotate(180f)
              }
              270 -> {
                canvas.translate(w.toFloat(), 0f)
                canvas.rotate(90f)
              }
            }
            val drawY = if (latestSettings.stampConfig.position == StampPosition.TOP) {
              0f
            } else {
              (uprightH - bmp.height).toFloat().coerceAtLeast(0f)
            }
            canvas.drawBitmap(bmp, 0f, drawY, null)
            canvas.restore()
          }
          true
        }
        activeOverlayEffect = overlay
        groupBuilder.addEffect(overlay)
      } else {
        groupBuilder.addUseCase(ic)
        if (settings.qrScanEnabled) {
          val reader = MultiFormatReader()
          val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(previewResSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
          analysis.setAnalyzer(analysisExecutor) { image ->
            runCatching {
              val plane = image.planes[0]
              val buf = plane.buffer
              val bytes = ByteArray(buf.remaining())
              buf.get(bytes)
              val source = PlanarYUVLuminanceSource(
                bytes, image.width, image.height, 0, 0, image.width, image.height, false
              )
              val res = reader.decode(BinaryBitmap(HybridBinarizer(source)))
              viewModel.setQrDetected(res.text)
            }
            image.close()
          }
          groupBuilder.addUseCase(analysis)
        }
      }

      val bindResult = runCatching {
        provider.unbindAll()
        cameraRef = provider.bindToLifecycle(lifecycleOwner, selector, groupBuilder.build())
      }
      if (bindResult.isFailure && isVideoMode) {
        activeOverlayEffect?.close()
        activeOverlayEffect = null
        val fallbackBind = runCatching {
          provider.unbindAll()
          cameraRef = provider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
        }
        if (fallbackBind.isFailure) {
          val safeVc = VideoCapture.withOutput(recorder).apply { targetRotation = videoBindRotation }
          videoCapture = safeVc
          runCatching {
            provider.unbindAll()
            cameraRef = provider.bindToLifecycle(lifecycleOwner, selector, preview, safeVc)
          }
        }
      }
      cameraRef?.let { cam ->
        val st = cam.cameraInfo.exposureState
        if (st.isExposureCompensationSupported) {
          evMinIndex = st.exposureCompensationRange.lower
          evMaxIndex = st.exposureCompensationRange.upper
          evStepSize = st.exposureCompensationStep.toFloat()
          val isAeOff = proState.iso != null || proState.shutterTimeNs != null
          if (!isAeOff) {
            cam.cameraControl.setExposureCompensationIndex(proState.evIndex.coerceIn(evMinIndex, evMaxIndex))
          }
        }
      }
    }, ContextCompat.getMainExecutor(context))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    if (!hasCameraPerm) {
      Column(
        modifier = Modifier.align(Alignment.Center).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("Camera & Location Permissions Required", color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { permLauncher.launch(requiredPerms()) }) {
          Text("Grant Permissions")
        }
      }
    } else {
      // Viewfinder (smoothly animated aspect ratio with clipToBounds so PreviewView never overflows!)
      val targetViewfinderRatio = if (isVideoMode || settings.aspectRatio == CameraAspectRatio.RATIO_16_9) {
        9f / 16f
      } else {
        1f / settings.aspectRatio.ratio
      }
      val effectiveViewfinderRatio by animateFloatAsState(
        targetValue = targetViewfinderRatio,
        animationSpec = tween(220),
        label = "viewfinderRatio",
      )
      val latestTouchAction by rememberUpdatedState(settings.touchAction)
      val latestIsEvLocked by rememberUpdatedState(settings.isEvLocked)
      val latestIsVideo by rememberUpdatedState(isVideoMode)
      val latestFlash by rememberUpdatedState(flashMode)
      val latestCam by rememberUpdatedState(cameraRef)
      val latestTriggerCapture by rememberUpdatedState(::triggerPhotoCapture)

      Box(
        modifier = Modifier
          .align(Alignment.Center)
          .fillMaxWidth()
          .aspectRatio(effectiveViewfinderRatio)
          .onSizeChanged { viewfinderSize = it }
          .clipToBounds()
          .then(
            if (isRecordingVideo) Modifier.border(2.5.dp, Color(0xFFEF4444))
            else Modifier
          ),
      ) {
        AndroidView(
          factory = { ctx ->
            var didPinchInGesture = false
            var didLockInGesture = false
            var downX = 0f
            var downY = 0f
            val scaleDetector = ScaleGestureDetector(
              ctx,
              object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                  focusLongPressJob?.cancel()
                  val cam = latestCam ?: return true
                  val zs = cam.cameraInfo.zoomState.value
                  val minZ = zs?.minZoomRatio ?: 1f
                  val maxZ = zs?.maxZoomRatio ?: 8f
                  val next = (zoomRatio * detector.scaleFactor).coerceIn(minZ, maxZ)
                  zoomRatio = next
                  cam.cameraControl.setZoomRatio(next)
                  didPinchInGesture = true
                  return true
                }
              },
            )
            previewView.apply {
              setOnTouchListener { v, event ->
                scaleDetector.onTouchEvent(event)
                when (event.actionMasked) {
                  MotionEvent.ACTION_DOWN -> {
                    didPinchInGesture = false
                    didLockInGesture = false
                    downX = event.x
                    downY = event.y
                    val holdX = event.x
                    val holdY = event.y
                    focusLongPressJob?.cancel()
                    focusLongPressJob = scope.launch {
                      delay(500L)
                      if (!didPinchInGesture) {
                        didLockInGesture = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        focusTapOffset = Offset(holdX, holdY)
                        focusLocked = true
                        val cam = latestCam
                        if (cam != null) {
                          val point = meteringPointFactory.createPoint(holdX, holdY)
                          val lockAction = FocusMeteringAction.Builder(
                            point,
                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                          ).disableAutoCancel().build()
                          cam.cameraControl.startFocusAndMetering(lockAction)
                        }
                      }
                    }
                  }
                  MotionEvent.ACTION_MOVE -> {
                    if (hypot(event.x - downX, event.y - downY) > 28f) {
                      focusLongPressJob?.cancel()
                    }
                  }
                  MotionEvent.ACTION_POINTER_DOWN -> {
                    focusLongPressJob?.cancel()
                    didPinchInGesture = true
                  }
                  MotionEvent.ACTION_CANCEL -> {
                    focusLongPressJob?.cancel()
                  }
                  MotionEvent.ACTION_UP -> {
                    focusLongPressJob?.cancel()
                    val dragDist = hypot(event.x - downX, event.y - downY)
                    if (!didPinchInGesture && !didLockInGesture && dragDist < 28f) {
                      if (latestTouchAction == TouchAction.CAPTURE && !latestIsVideo) {
                        latestTriggerCapture()
                      } else {
                        val tapX = event.x
                        val tapY = event.y
                        val wasLocked = focusLocked
                        focusLocked = false
                        focusTapOffset = Offset(tapX, tapY)
                        val cam = latestCam
                        if (cam != null) {
                          if (wasLocked) {
                            cam.cameraControl.cancelFocusAndMetering()
                          }
                          val point = meteringPointFactory.createPoint(tapX, tapY)
                          val flags = if (latestIsEvLocked) {
                            FocusMeteringAction.FLAG_AF
                          } else {
                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                          }
                          val action = FocusMeteringAction.Builder(point, flags)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                          focusTorchJob?.cancel()
                          focusTorchJob = scope.launch {
                            cam.cameraControl.startFocusAndMetering(action)
                          }
                        }
                      }
                      v.performClick()
                    }
                  }
                }
                true
              }
            }
          },
          modifier = Modifier.fillMaxSize(),
        )

        // Animated Corner-Bracket Focus Reticle (turns bright gold & persists when AE/AF LOCKED)
        focusTapOffset?.let { pt ->
          val reticleColor = if (focusLocked) DeshantarAmberBright else DeshantarAmber
          val a = focusAlpha.value.coerceIn(0f, 1f)
          val s = focusScale.value
          Canvas(modifier = Modifier.fillMaxSize()) {
            val half = 34.dp.toPx() * s
            val arm = 12.dp.toPx() * s
            val strokeW = (if (focusLocked) 2.8.dp else 2.2.dp).toPx()
            val col = reticleColor.copy(alpha = a)
            val l = pt.x - half
            val r = pt.x + half
            val t = pt.y - half
            val b = pt.y + half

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
              center = pt,
            )
          }

          // Inline vertical EV/brightness drag slider beside the focus reticle
          val isAeOff = proState.iso != null || proState.shutterTimeNs != null
          if (!isAeOff && evMaxIndex > evMinIndex && viewfinderSize.width > 0 && viewfinderSize.height > 0) {
            val density = LocalDensity.current
            val latestProState by rememberUpdatedState(proState)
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

            val rightX = pt.x + reticleHalfPx + gapPx
            val rawX = if (rightX + sliderWPx <= viewfinderSize.width - edgePadPx) {
              rightX
            } else {
              pt.x - reticleHalfPx - gapPx - sliderWPx
            }
            val maxX = (viewfinderSize.width - sliderWPx - edgePadPx).coerceAtLeast(edgePadPx)
            val clampedX = rawX.coerceIn(edgePadPx, maxX)

            val rawY = pt.y - with(density) { (labelH + labelGap + trackH / 2f).toPx() }
            val maxY = (viewfinderSize.height - sliderHPx - edgePadPx).coerceAtLeast(topSafePx)
            val clampedY = rawY.coerceIn(topSafePx, maxY)

            val evRangeSpan = (evMaxIndex - evMinIndex).coerceAtLeast(1)
            val fraction = ((proState.evIndex - evMinIndex).toFloat() / evRangeSpan).coerceIn(0f, 1f)
            val zeroFraction = ((0 - evMinIndex).toFloat() / evRangeSpan).coerceIn(0f, 1f)
            val evDisplayVal = proState.evIndex * evStepSize
            val showReadout = isDraggingEvSlider || proState.evIndex != 0
            val sliderEnabled = !latestIsEvLocked
            var dragEvFloat by remember { mutableFloatStateOf(proState.evIndex.toFloat()) }

            Column(
              modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(sliderW)
                .height(sliderH)
                .graphicsLayer { alpha = a * (if (sliderEnabled) 1f else 0.45f) }
                .pointerInput(pt, sliderEnabled) {
                  if (!sliderEnabled) return@pointerInput
                  detectVerticalDragGestures(
                    onDragStart = {
                      dragEvFloat = latestProState.evIndex.toFloat()
                      isDraggingEvSlider = true
                    },
                    onDragEnd = { isDraggingEvSlider = false },
                    onDragCancel = { isDraggingEvSlider = false },
                    onVerticalDrag = { change, dragAmount ->
                      change.consume()
                      val span = (latestEvMax - latestEvMin).coerceAtLeast(1)
                      dragEvFloat = (dragEvFloat - (dragAmount / travelHPx) * span)
                        .coerceIn(latestEvMin.toFloat(), latestEvMax.toFloat())
                      val nextEv = dragEvFloat.roundToInt().coerceIn(latestEvMin, latestEvMax)
                      if (nextEv != latestProState.evIndex) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        proState = latestProState.copy(evIndex = nextEv)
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
                  // Subtle dark halo for contrast on bright backgrounds
                  drawLine(
                    color = Color.Black.copy(alpha = 0.38f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = haloW,
                    cap = StrokeCap.Round,
                  )
                  // Base track
                  drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = trackW,
                    cap = StrokeCap.Round,
                  )
                  // Active amber segment from 0 EV to current EV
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
                  // Neutral 0 EV tick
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

        // Golden AE/AF LOCK Badge Pill (tap to unlock)
        if (focusLocked) {
          Row(
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 12.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(DeshantarAmber)
              .clickable {
                focusLocked = false
                focusTapOffset = null
                cameraRef?.cameraControl?.cancelFocusAndMetering()
              }
              .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "AE/AF Locked",
              tint = Color(0xFF1A1000),
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "AE/AF LOCK",
              color = Color(0xFF1A1000),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.6.sp,
            )
          }
        }

        // Pinch Zoom Indicator Pill (tap to reset to 1.0x)
        if (zoomPillVisible || zoomRatio > 1.02f || zoomRatio < 0.98f) {
          Box(
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 10.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color.Black.copy(alpha = 0.58f))
              .clickable {
                zoomRatio = 1f
                cameraRef?.cameraControl?.setZoomRatio(1f)
              }
              .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = String.format(Locale.US, "%.1f× Zoom", zoomRatio),
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        // Grid Overlay
        if (settings.gridMode != GridMode.NONE) {
          val div = if (settings.gridMode == GridMode.RULE_OF_THIRDS) 3 else 4
          Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 1 until div) {
              val x = size.width * i / div
              val y = size.height * i / div
              drawLine(Color.White.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), 1.5f)
              drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.5f)
            }
          }
        }

        // Camera Horizon Level
        if (settings.showCameraLevel) {
          val levelOk = abs(sensors.rollDeg) < 2.5f
          Box(
            modifier = Modifier
              .align(Alignment.Center)
              .graphicsLayer { rotationZ = uiRot },
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.size(68.dp)) {
              val c = if (levelOk) Color(0xFF22C55E) else Color.White.copy(alpha = 0.7f)
              drawCircle(c, radius = 26f, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
              drawLine(c, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.5f)
            }
          }
        }

        // Camera Shutter Capture Flash Animation Overlay
        if (flashAlpha > 0.01f) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color.White.copy(alpha = flashAlpha)),
          )
        }

        // Landscape-oriented Live Stamp Overlay along Left or Right viewfinder edge
        if (effectiveStep == 90 || effectiveStep == 270) {
          val isTopSetting = settings.stampConfig.position == StampPosition.TOP
          val placeOnLeft = (effectiveStep == 270 && !isTopSetting) || (effectiveStep == 90 && isTopSetting)
          Box(
            modifier = Modifier
              .align(if (placeOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
              .fillMaxHeight()
              .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = if (placeOnLeft) Alignment.CenterStart else Alignment.CenterEnd,
          ) {
            Box(
              modifier = Modifier
                .rotateLayout(targetUiRotationDeg)
                .fillMaxWidth(),
            ) {
              LiveStampOverlay(
                config = settings.stampConfig,
                resolvedLoc = resolvedLoc,
                live = liveLoc,
                weather = weather,
                sensors = sensors,
                mapBitmap = mapBmp,
                isFrontCamera = isFrontCamera,
                onClick = onOpenTemplates,
              )
            }
          }
        }
      }
    }

    // Ultra-Clean Floating Pill Top Toolbar (Flash • Aspect • Timer • Grid • More)
    // Only icons/text rotate in place; capsule stays pinned cleanly at top!
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(top = 8.dp, start = 16.dp, end = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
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
                onClick = {
                  flashMode = when (flashMode) {
                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                    else -> ImageCapture.FLASH_MODE_AUTO
                  }
                },
                onLongClick = { showTooltip(flashLabel) },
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
                onClick = { activeTopMenu = if (ratioOpen) "" else "aspect" },
                onLongClick = { showTooltip("Aspect Ratio (${settings.aspectRatio.label})") },
              ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = settings.aspectRatio.label,
              color = if (ratioOpen) DeshantarAmberBright else Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              modifier = Modifier.graphicsLayer { rotationZ = uiRot },
            )
          }

          // 3. Timer (bare icon/seconds — rotates in place)
          val timerOpen = activeTopMenu == "timer"
          val timerActive = settings.timerSeconds > 0
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .combinedClickable(
                onClick = { activeTopMenu = if (timerOpen) "" else "timer" },
                onLongClick = { showTooltip("Shutter Timer") },
              ),
            contentAlignment = Alignment.Center,
          ) {
            if (timerActive) {
              Text(
                "${settings.timerSeconds}s",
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
          val gridOn = settings.gridMode != GridMode.NONE
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .combinedClickable(
                onClick = {
                  val vals = GridMode.entries
                  val next = vals[(vals.indexOf(settings.gridMode) + 1) % vals.size]
                  viewModel.updateSettings { it.copy(gridMode = next) }
                },
                onLongClick = { showTooltip("Grid: ${settings.gridMode.label}") },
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
          val hasMoreActive = settings.qrScanEnabled || settings.activeFilter != CameraFilter.NORMAL
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .combinedClickable(
                onClick = { activeTopMenu = if (moreOpen) "" else "more" },
                onLongClick = { showTooltip("FX Filters, QR & Settings") },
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

      // Drop-down floating capsule for Aspect Ratio
      if (activeTopMenu == "aspect") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xD90E151D),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          ) {
            CameraAspectRatio.entries.forEach { ar ->
              val selected = settings.aspectRatio == ar
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(16.dp))
                  .background(if (selected) DeshantarAmber else Color.Transparent)
                  .clickable {
                    activeTopMenu = ""
                    viewModel.updateSettings { cur ->
                      fun matchesRatio(key: String): Boolean {
                        val sz = CameraCapabilitiesHelper.parseResolutionKey(key) ?: return true
                        val r = sz.width.toFloat() / sz.height.toFloat().coerceAtLeast(1f)
                        return when (ar) {
                          CameraAspectRatio.RATIO_16_9 -> abs(r - 16f / 9f) < 0.08f
                          CameraAspectRatio.RATIO_4_3 -> abs(r - 4f / 3f) < 0.08f
                          CameraAspectRatio.RATIO_1_1 -> abs(r - 1f) < 0.06f || abs(r - 4f / 3f) < 0.08f
                        }
                      }
                      cur.copy(
                        aspectRatio = ar,
                        backPhotoResolutionKey = if (matchesRatio(cur.backPhotoResolutionKey)) cur.backPhotoResolutionKey else "AUTO",
                        frontPhotoResolutionKey = if (matchesRatio(cur.frontPhotoResolutionKey)) cur.frontPhotoResolutionKey else "AUTO",
                      )
                    }
                  }
                  .padding(horizontal = 16.dp, vertical = 6.dp),
              ) {
                Text(
                  text = ar.label,
                  color = if (selected) Color(0xFF1A1000) else Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // Drop-down floating capsule for Timer
      if (activeTopMenu == "timer") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xD90E151D),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          ) {
            listOf(0, 3, 5, 10).forEach { sec ->
              val selected = settings.timerSeconds == sec
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(16.dp))
                  .background(if (selected) DeshantarAmber else Color.Transparent)
                  .clickable {
                    activeTopMenu = ""
                    viewModel.updateSettings { it.copy(timerSeconds = sec) }
                  }
                  .padding(horizontal = 14.dp, vertical = 6.dp),
              ) {
                Text(
                  text = if (sec == 0) "Off" else "${sec}s",
                  color = if (selected) Color(0xFF1A1000) else Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // Drop-down floating capsule for More (FX • QR • Settings)
      if (activeTopMenu == "more") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xD90E151D),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val fxOn = settings.activeFilter != CameraFilter.NORMAL
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (fxOn) DeshantarAmber else Color.White.copy(alpha = 0.10f))
                .clickable { activeTopMenu = "fx" }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
              Text(
                if (fxOn) settings.activeFilter.label else "FX Filters",
                color = if (fxOn) Color(0xFF1A1000) else Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }

            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (settings.qrScanEnabled) DeshantarAmber else Color.White.copy(alpha = 0.10f))
                .clickable { viewModel.updateSettings { it.copy(qrScanEnabled = !it.qrScanEnabled) } }
                .padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = if (settings.qrScanEnabled) Color(0xFF1A1000) else Color.White, modifier = Modifier.size(15.dp))
              Text("QR", color = if (settings.qrScanEnabled) Color(0xFF1A1000) else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }

            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable {
                  activeTopMenu = ""
                  onOpenSettings()
                }
                .padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
              Text("Settings", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // Drop-down horizontal FX Filters pill strip
      if (activeTopMenu == "fx" || showFilters) {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(bottom = 2.dp),
        ) {
          items(CameraFilter.entries) { filter ->
            val selected = settings.activeFilter == filter
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) DeshantarAmber else Color.White.copy(alpha = 0.12f))
                .clickable { viewModel.updateSettings { it.copy(activeFilter = filter) } }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Text(
                filter.label,
                color = if (selected) Color(0xFF1A1000) else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Dedicated EV & Brightness Control Panel with Individual Lock / Unlock
      if (showExposurePanel) {
        Surface(
          color = Color(0xFF0F172A).copy(alpha = 0.90f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val evVal = proState.evIndex * evStepSize
              Text(
                text = String.format(Locale.US, "Exposure (EV): %+.1f", evVal),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                  if (!settings.isEvLocked) {
                    proState = proState.copy(evIndex = 0)
                  }
                  viewModel.updateSettings {
                    it.copy(
                      evIndex = if (it.isEvLocked) it.evIndex else 0,
                      brightnessOffset = if (it.isBrightnessLocked) it.brightnessOffset else 0f,
                    )
                  }
                }) {
                  Text("Reset", color = Color(0xFF38BDF8), fontSize = 11.sp)
                }
                IconButton(
                  onClick = {
                    val nextLock = !settings.isEvLocked
                    viewModel.updateSettings { it.copy(isEvLocked = nextLock) }
                    showTooltip(if (nextLock) "Exposure (EV) Locked" else "Exposure (EV) Unlocked")
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(
                    imageVector = if (settings.isEvLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = "Lock EV",
                    tint = if (settings.isEvLocked) Color(0xFFFACC15) else Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            Slider(
              value = proState.evIndex.toFloat(),
              enabled = !settings.isEvLocked,
              onValueChange = { v ->
                val nextEv = v.toInt().coerceIn(evMinIndex, evMaxIndex)
                proState = proState.copy(evIndex = nextEv)
              },
              valueRange = evMinIndex.toFloat()..evMaxIndex.toFloat().coerceAtLeast(evMinIndex + 1f),
              modifier = Modifier.height(24.dp),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Brightness: ${(settings.brightnessOffset * 200).toInt()}%",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = {
                  val nextLock = !settings.isBrightnessLocked
                  viewModel.updateSettings { it.copy(isBrightnessLocked = nextLock) }
                  showTooltip(if (nextLock) "Brightness Locked" else "Brightness Unlocked")
                },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = if (settings.isBrightnessLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                  contentDescription = "Lock Brightness",
                  tint = if (settings.isBrightnessLocked) Color(0xFFFACC15) else Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Slider(
              value = settings.brightnessOffset,
              enabled = !settings.isBrightnessLocked,
              onValueChange = { v ->
                viewModel.updateSettings { it.copy(brightnessOffset = v) }
              },
              valueRange = -0.45f..0.45f,
              modifier = Modifier.height(24.dp),
            )
          }
        }
      }

      // Live Recording Timer Badge — use rotateLayout so landscape rotation reserves proper height
      if (isRecordingVideo) {
        val mins = recordingSeconds / 60
        val secs = recordingSeconds % 60
        val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)
        Row(
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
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

      // Long-press Tooltip Banner — use rotateLayout so landscape rotation never overlaps top toolbar
      if (tooltipLabel != null) {
        Surface(
          color = Color(0xFF0F172A).copy(alpha = 0.96f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(vertical = 4.dp)
            .rotateLayout(targetUiRotationDeg)
            .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp)),
        ) {
          Text(
            text = tooltipLabel ?: "",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
        }
      }

      if (liveLoc.isMockLocation) {
        Text(
          text = "⚠ Mock Location detected — disable in Developer Options for authentic stamps",
          color = Color(0xFFFDE047),
          fontSize = 11.sp,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }

      // GPS Accuracy Gate & compact GNSS telemetry status chips
      val poorGps = liveLoc.hasFix && liveLoc.accuracyMeters > 20f
      val hasGnssChips = liveLoc.satellitesUsed > 0 || liveLoc.satellitesInView > 0 || liveLoc.speedMps > 0.5f || liveLoc.hasBearing
      if (poorGps || hasGnssChips) {
        Row(
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(vertical = 2.dp),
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

      // Portrait / 180° Top Stamp Position
      if ((effectiveStep == 0 || effectiveStep == 180) && settings.stampConfig.position == StampPosition.TOP) {
        Box(modifier = Modifier.graphicsLayer { rotationZ = uiRot }) {
          LiveStampOverlay(
            config = settings.stampConfig,
            resolvedLoc = resolvedLoc,
            live = liveLoc,
            weather = weather,
            sensors = sensors,
            mapBitmap = mapBmp,
            isFrontCamera = isFrontCamera,
            onClick = onOpenTemplates,
          )
        }
      }
    }

    // Countdown / Status / QR overlay
    if (countdown > 0) {
      Text(
        text = "$countdown",
        color = Color.White,
        fontSize = 72.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.align(Alignment.Center).graphicsLayer { rotationZ = uiRot },
      )
    }

    if (banner != null) {
      Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.align(Alignment.Center).graphicsLayer { rotationZ = uiRot },
      ) {
        Text(banner ?: "", color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
      }
    }

    if (qrText != null) {
      AlertDialog(
        onDismissRequest = { viewModel.setQrDetected(null) },
        title = { Text("QR Code Detected") },
        text = { Text(qrText ?: "") },
        confirmButton = {
          TextButton(onClick = { viewModel.setQrDetected(null) }) { Text("Close") }
        },
      )
    }

    // Portrait / 180° Bottom Stamp Position — placed BEHIND the Pro/advanced controls overlay
    if ((effectiveStep == 0 || effectiveStep == 180) && settings.stampConfig.position == StampPosition.BOTTOM) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(bottom = 196.dp)
          .graphicsLayer { rotationZ = uiRot },
      ) {
        LiveStampOverlay(
          config = settings.stampConfig,
          resolvedLoc = resolvedLoc,
          live = liveLoc,
          weather = weather,
          sensors = sensors,
          mapBitmap = mapBmp,
          isFrontCamera = isFrontCamera,
          onClick = onOpenTemplates,
        )
      }
    }

    // Photon-style Pro Radial Dial + Shutter + Feature Bar (ALWAYS in front of the live stamp)
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .background(Color(if (proExpanded || showZoomDial) 0xE80B1017 else 0xCC0E151D))
        .navigationBarsPadding()
        .padding(bottom = 8.dp),
    ) {

      // Photon Camera-style Dual Semi-Circle Pro Wheel (up to 2 active rings at once!)
      ProRadialDialToolbar(
        expanded = proExpanded,
        onToggleExpanded = {
          proExpanded = !proExpanded
          if (proExpanded) {
            showZoomDial = false
            if (activeProControls.isEmpty()) {
              activeProControls = listOf(ProControlType.ISO)
            }
          } else {
            activeProControls = emptyList()
          }
        },
        activeControls = activeProControls,
        onToggleControl = { ctrl ->
          activeProControls = when {
            activeProControls.contains(ctrl) -> activeProControls.filterNot { it == ctrl }
            activeProControls.size >= 2 -> listOf(activeProControls.first(), ctrl)
            else -> activeProControls + ctrl
          }
        },
        proState = proState,
        maxFocusDiopters = proMaxFocusDiopters,
        isoRange = proIsoRange,
        shutterRangeNs = proShutterRangeNs,
        evRange = evMinIndex..evMaxIndex,
        evStepSize = evStepSize,
        onUpdateState = { next ->
          proState = next
        },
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
        onZoomChange = { next ->
          zoomRatio = next
          cameraRef?.cameraControl?.setZoomRatio(next)
        },
        onDismiss = { showZoomDial = false },
      )

      // Centered Zoom Preset Pills (0.6x, 1x, 2x, 3x/5x) — tap active pill to open half-circle zoom dial!
      val zoomPresets = remember(minZoomRatio, maxZoomRatio) {
        buildList {
          if (minZoomRatio <= 0.85f) {
            val uw = ((minZoomRatio * 10f).toInt() / 10f).coerceAtLeast(0.5f)
            add(uw to "${uw}x")
          }
          add(1f to "1x")
          if (maxZoomRatio >= 2f) add(2f to "2x")
          if (maxZoomRatio >= 3f) add(3f to "3x")
          if (maxZoomRatio >= 5f) add(5f to "5x")
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      ) {
        zoomPresets.forEach { (valZoom, label) ->
          val isClose = abs(zoomRatio - valZoom) < 0.22f
          val displayTxt = if (isClose && abs(zoomRatio - valZoom) >= 0.08f) {
            String.format(Locale.US, "%.1fx", zoomRatio)
          } else label
          Box(
            modifier = Modifier
              .graphicsLayer { rotationZ = uiRot }
              .height(28.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (isClose) DeshantarAmber else Color.White.copy(alpha = 0.14f))
              .combinedClickable(
                onClick = {
                  if (isClose) {
                    proExpanded = false
                    activeProControls = emptyList()
                    showZoomDial = !showZoomDial
                  } else {
                    val targetZoom = valZoom.coerceIn(minZoomRatio, maxZoomRatio)
                    zoomRatio = targetZoom
                    cameraRef?.cameraControl?.setZoomRatio(targetZoom)
                  }
                },
                onLongClick = {
                  proExpanded = false
                  activeProControls = emptyList()
                  showZoomDial = !showZoomDial
                },
              )
              .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              displayTxt,
              color = if (isClose) Color(0xFF1A1000) else Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Clean Mode Bar: Profile | PHOTO | VIDEO | Audio | Switch | Reports
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .combinedClickable(
              onClick = { showProfileDialog = true },
              onLongClick = { showTooltip("One-Tap Project / Site Profiles") },
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
          Icon(Icons.Default.Layers, contentDescription = "Site Profile", tint = DeshantarAmber, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          val activeProfName = settings.projectProfiles.firstOrNull { it.id == settings.activeProfileId }?.name ?: "SITE"
          Text(activeProfName.take(8).uppercase(), color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
                onClick = { isVideoMode = false },
                onLongClick = { showTooltip("Photo Capture Mode") },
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
                onClick = { isVideoMode = true },
                onLongClick = { showTooltip("Video Recording Mode (with Live GPS Stamp)") },
              )
              .padding(horizontal = 12.dp, vertical = 4.dp),
          )
          if (isVideoMode) {
            TooltipIconButton(
              rotationDeg = uiRot,
              onLongClick = { showTooltip(if (settings.videoWithVoice) "Video Microphone: On" else "Video Microphone: Muted") },
              onClick = {
                if (!isRecordingVideo) {
                  viewModel.updateSettings { it.copy(videoWithVoice = !it.videoWithVoice) }
                }
              },
            ) {
              Icon(
                if (settings.videoWithVoice) Icons.Default.Mic else Icons.Default.MicOff,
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
                onLongClick = { showTooltip("PDF, Before/After & KML/KMZ Reports") },
              )
              .padding(horizontal = 8.dp, vertical = 5.dp),
          ) {
            Icon(Icons.Default.Assessment, contentDescription = "Reports", tint = DeshantarAmberBright, modifier = Modifier.size(14.dp))
          }
          TooltipIconButton(
            rotationDeg = uiRot,
            onLongClick = { showTooltip("Switch Front / Rear Camera") },
            onClick = { if (!isRecordingVideo) isFrontCamera = !isFrontCamera },
          ) {
            Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White, modifier = Modifier.size(20.dp))
          }
        }
      }

      // Main Action Row: Preview | Map Data | Shutter/Record | Add Stamp | Template
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .graphicsLayer { rotationZ = uiRot }
            .combinedClickable(
              onClick = onOpenGallery,
              onLongClick = { showTooltip("Preview Gallery & Photo Map") },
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
                bitmap = lastThumb!!.asImageBitmap(),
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
          // Pause / Resume Recording button
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .graphicsLayer { rotationZ = uiRot }
              .combinedClickable(
                onClick = { togglePauseResumeRecording() },
                onLongClick = { showTooltip(if (isRecordingPaused) "Resume Video Recording" else "Pause Video Recording") },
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
                onLongClick = { showTooltip("Edit Address & Saved Map Locations") },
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
              onClick = { if (isVideoMode) toggleVideoRecording() else triggerPhotoCapture() },
              onLongClick = {
                showTooltip(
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
          // Snap Photo While Recording button
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .graphicsLayer { rotationZ = uiRot }
              .combinedClickable(
                onClick = { snapPhotoDuringRecording() },
                onLongClick = { showTooltip("Snap GPS-Stamped Photo While Recording") },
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
                onLongClick = { showTooltip("Add GPS Stamp to Existing Photos & Videos") },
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
              onLongClick = { showTooltip("Stamp Templates & Customizer") },
            ),
        ) {
          Icon(Icons.Default.Style, contentDescription = "Template", tint = DeshantarAmber)
          Text("Template", color = Color.White, fontSize = 10.sp)
        }
      }
    }

    if (showNoteDialog) {
      var noteDraft by remember { mutableStateOf(settings.stampConfig.noteText) }
      AlertDialog(
        onDismissRequest = { viewModel.dismissPostCaptureNotePrompt() },
        title = { Text("Update Note for Next Photo") },
        text = {
          OutlinedTextField(
            value = noteDraft,
            onValueChange = { noteDraft = it },
            label = { Text("Note / Hashtag") },
            singleLine = false,
          )
        },
        confirmButton = {
          TextButton(onClick = {
            viewModel.updateStampConfig { it.copy(noteText = noteDraft) }
            viewModel.dismissPostCaptureNotePrompt()
          }) { Text("Save") }
        },
        dismissButton = {
          TextButton(onClick = { viewModel.dismissPostCaptureNotePrompt() }) { Text("Skip") }
        },
      )
    }

    if (showProfileDialog) {
      var newProfileName by remember { mutableStateOf("") }
      AlertDialog(
        onDismissRequest = { showProfileDialog = false },
        title = { Text("Project / Site Profiles") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "One tap switches Folder, Note, Tag, Template & Logo together:",
              fontSize = 12.sp,
              color = Color.Gray,
            )
            settings.projectProfiles.forEach { prof ->
              val isActive = settings.activeProfileId == prof.id
              Surface(
                color = if (isActive) Color(0xFF0EA5E9).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    viewModel.applyProjectProfile(prof)
                    showProfileDialog = false
                  },
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(prof.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                      "Folder: ${prof.folderName} • ${prof.template.displayName.replace(" Template", "")}",
                      fontSize = 11.sp,
                      color = Color.Gray,
                    )
                    if (prof.noteText.isNotBlank()) {
                      Text("Note: ${prof.noteText}", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                  if (isActive) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = Color(0xFF38BDF8))
                  }
                }
              }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = newProfileName,
                onValueChange = { newProfileName = it },
                label = { Text("New Profile Name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = {
                  if (newProfileName.isNotBlank()) {
                    viewModel.saveCurrentAsProfile(newProfileName)
                    newProfileName = ""
                    showProfileDialog = false
                  }
                },
              ) {
                Icon(Icons.Default.Add, contentDescription = "Save Current as Profile")
              }
            }
          }
        },
        confirmButton = {
          TextButton(onClick = { showProfileDialog = false }) { Text("Close") }
        },
      )
    }

    val pendingUpdate = updateState.availableUpdate
    if (updateState.showStartupDialog && pendingUpdate != null) {
      AlertDialog(
        onDismissRequest = { if (!pendingUpdate.mandatory && !updateState.downloading) viewModel.dismissUpdatePopup() },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              "What's New • v${pendingUpdate.versionName}",
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
            )
            if (pendingUpdate.isPrerelease) {
              BetaBadge()
            }
          }
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              "v${BuildConfig.VERSION_NAME} → v${pendingUpdate.versionName}" +
                if (pendingUpdate.publishedAt.isNotBlank()) "  •  ${pendingUpdate.publishedAt}" else "",
              fontSize = 12.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Medium,
            )
            if (pendingUpdate.releaseNotes.isNotBlank()) {
              Column(
                modifier = Modifier
                  .heightIn(max = 260.dp)
                  .verticalScroll(rememberScrollState()),
              ) {
                ReleaseNotesCard(releaseNotes = pendingUpdate.releaseNotes)
              }
            }
            if (updateState.downloading) {
              val mbDone = String.format(Locale.US, "%.1f MB", updateState.downloadedBytes / (1024f * 1024f))
              val mbTot = if (updateState.totalBytes > 0) {
                String.format(Locale.US, " / %.1f MB", updateState.totalBytes / (1024f * 1024f))
              } else ""
              LinearProgressIndicator(
                progress = { (updateState.downloadProgress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
              )
              Text(
                "Downloading ${updateState.downloadProgress}% ($mbDone$mbTot)",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            updateState.errorMessage?.let { err ->
              Text(err, color = Color(0xFFDC2626), fontSize = 12.sp)
            }
          }
        },
        dismissButton = {
          if (!pendingUpdate.mandatory && !updateState.downloading) {
            TextButton(onClick = { viewModel.dismissUpdatePopup() }) { Text("Later") }
          }
        },
        confirmButton = {
          Button(
            enabled = !updateState.downloading,
            onClick = {
              viewModel.downloadAndInstallUpdate { apkFile ->
                if (AppUpdateManager.canInstallPackages(context)) {
                  context.startActivity(AppUpdateManager.buildInstallApkIntent(context, apkFile))
                } else {
                  pendingApkInstallFile = apkFile
                  unknownAppsLauncher.launch(AppUpdateManager.buildUnknownSourcesSettingsIntent(context))
                }
              }
            },
          ) {
            Text(
              when {
                updateState.downloading -> "Downloading…"
                updateState.downloadedApkPath != null -> "Install Now"
                else -> "Download & Install"
              }
            )
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TooltipIconButton(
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

private fun Modifier.rotateLayout(angleDeg: Float): Modifier = layout { measurable, constraints ->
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
