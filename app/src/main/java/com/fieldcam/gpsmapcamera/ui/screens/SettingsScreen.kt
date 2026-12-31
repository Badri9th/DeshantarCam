package com.fieldcam.gpsmapcamera.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fieldcam.gpsmapcamera.BuildConfig
import com.fieldcam.gpsmapcamera.R
import com.fieldcam.gpsmapcamera.data.AppUpdateManager
import com.fieldcam.gpsmapcamera.data.CameraCapabilitiesHelper
import com.fieldcam.gpsmapcamera.data.DeviceCameraSpecs
import com.fieldcam.gpsmapcamera.data.FileNameBuilder
import com.fieldcam.gpsmapcamera.model.AccentColorOption
import com.fieldcam.gpsmapcamera.model.CameraAspectRatio
import com.fieldcam.gpsmapcamera.model.CameraExtensionMode
import com.fieldcam.gpsmapcamera.model.NotePreset
import com.fieldcam.gpsmapcamera.model.PhotoQuality
import com.fieldcam.gpsmapcamera.model.ThemeMode
import com.fieldcam.gpsmapcamera.model.TouchAction
import com.fieldcam.gpsmapcamera.model.VideoQualityOption
import com.fieldcam.gpsmapcamera.model.VolumeButtonAction
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import com.fieldcam.gpsmapcamera.ui.components.BetaBadge
import com.fieldcam.gpsmapcamera.ui.components.ReleaseNotesCard
import java.io.File
import java.util.Locale
import java.util.UUID

private enum class SettingsSheet {
  NONE,
  PHOTO,
  VIDEO,
  CONTROLS,
  FOLDER,
  PROFILES,
  NAMING,
  NOTES,
  THEME,
  UPDATES,
  WHATS_NEW,
  ABOUT,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onOpenReportProblem: () -> Unit = {},
) {
  val context = LocalContext.current
  val uriHandler = LocalUriHandler.current
  val settings by viewModel.settings.collectAsState()
  val resolvedLoc by viewModel.resolvedLocation.collectAsState()
  val notes by viewModel.notes.collectAsState()
  val updateState by viewModel.updateState.collectAsState()

  var activeSheet by remember { mutableStateOf(SettingsSheet.NONE) }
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

  var inspectFrontLens by remember { mutableStateOf(false) }
  val cameraSpecs by produceState<DeviceCameraSpecs?>(initialValue = null, key1 = inspectFrontLens) {
    value = CameraCapabilitiesHelper.queryDeviceCameraSpecs(context, inspectFrontLens)
  }
  val rawSupportedOnInspectedLens = remember(context, inspectFrontLens) {
    CameraCapabilitiesHelper.supportsRawCapture(context, inspectFrontLens)
  }
  val hdr10BitBackSupported = remember(context) {
    CameraCapabilitiesHelper.isHdr10BitVideoSupported(context, false)
  }
  val hdr10BitFrontSupported = remember(context) {
    CameraCapabilitiesHelper.isHdr10BitVideoSupported(context, true)
  }

  val pendingUpdate = updateState.availableUpdate
  val fpsLabel = if (settings.videoFps <= 0) "Auto FPS" else "${settings.videoFps} FPS"
  val namingPreview = remember(settings.fileNameConfig, resolvedLoc) {
    FileNameBuilder.buildMediaFileName(
      settings.fileNameConfig,
      resolvedLoc,
      settings.stampConfig.noteText,
      settings.stampConfig.fullPlusCode,
    )
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        title = { Text("Settings", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // CAMERA
      item {
        SettingsCategorySection("Camera") {
          SettingsRow(
            icon = Icons.Default.CameraAlt,
            title = "Photo & Resolution",
            value = "${settings.effectiveJpegQuality}% • ${settings.aspectRatio.label}",
            onClick = { activeSheet = SettingsSheet.PHOTO },
          )
          RowDivider()
          SettingsRow(
            icon = Icons.Default.Videocam,
            title = "Video",
            value = "${settings.videoQuality.label} • $fpsLabel",
            onClick = { activeSheet = SettingsSheet.VIDEO },
          )
          RowDivider()
          SettingsRow(
            icon = Icons.Default.Tune,
            title = "Capture Controls",
            value = "${settings.touchAction.label.removePrefix("Tap to ")} • ${settings.volumeButtonAction.label.substringBefore(" ")}",
            onClick = { activeSheet = SettingsSheet.CONTROLS },
          )
        }
      }

      // STORAGE
      item {
        SettingsCategorySection("Storage") {
          SettingsRow(
            icon = Icons.Default.Folder,
            title = "Save Folder",
            value = settings.activeFolderName,
            onClick = { activeSheet = SettingsSheet.FOLDER },
          )
          RowDivider()
          SettingsRow(
            icon = Icons.Default.Workspaces,
            title = "Project Profiles",
            value = "${settings.projectProfiles.size} saved",
            onClick = { activeSheet = SettingsSheet.PROFILES },
          )
        }
      }

      // FILES & NOTES
      item {
        SettingsCategorySection("Files & Notes") {
          SettingsRow(
            icon = Icons.Default.Description,
            title = "File Naming",
            value = "${settings.fileNameConfig.prefix}_...",
            onClick = { activeSheet = SettingsSheet.NAMING },
          )
          RowDivider()
          SettingsRow(
            icon = Icons.Default.EditNote,
            title = "Note Presets",
            value = "${notes.size} saved",
            onClick = { activeSheet = SettingsSheet.NOTES },
          )
        }
      }

      // APPEARANCE
      item {
        SettingsCategorySection("Appearance") {
          SettingsRow(
            icon = Icons.Default.Palette,
            title = "Theme & Accent",
            value = "${settings.themeMode.label.substringBefore(" ")} • ${settings.accentColor.label.substringBefore(" ")}",
            onClick = { activeSheet = SettingsSheet.THEME },
          )
        }
      }

      // UPDATES
      item {
        val isCurrentBeta = BuildConfig.VERSION_NAME.contains("beta", ignoreCase = true) ||
          BuildConfig.VERSION_NAME.contains("alpha", ignoreCase = true) ||
          BuildConfig.VERSION_NAME.contains("rc", ignoreCase = true)
        SettingsCategorySection("Updates") {
          SettingsRow(
            icon = Icons.Default.SystemUpdate,
            title = "App Updates",
            value = if (pendingUpdate != null) "v${pendingUpdate.versionName} available" else "v${BuildConfig.VERSION_NAME}",
            highlightValue = pendingUpdate != null,
            badge = if (pendingUpdate?.isPrerelease == true) "BETA" else null,
            onClick = { activeSheet = SettingsSheet.UPDATES },
          )
          RowDivider()
          SettingsRow(
            icon = Icons.Default.AutoAwesome,
            title = "What's New",
            value = "v${BuildConfig.VERSION_NAME}",
            badge = if (isCurrentBeta) "BETA" else null,
            onClick = { activeSheet = SettingsSheet.WHATS_NEW },
          )
        }
      }

      // ABOUT
      item {
        SettingsCategorySection("About") {
          SettingsRow(
            icon = Icons.Default.BugReport,
            title = "Report a Problem",
            value = "Bug, Idea, Question",
            onClick = onOpenReportProblem,
          )
          RowDivider()
          SettingsRow(
            icon = Icons.Default.Info,
            title = "About DeshantarCam",
            value = "Badri9th",
            onClick = { activeSheet = SettingsSheet.ABOUT },
          )
        }
      }

      // Minimal Brand Footer
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "DeshantarCam v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Developed by Badri9th",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
          )
        }
      }
    }
  }

  // Focused Modal Bottom Sheets
  if (activeSheet != SettingsSheet.NONE) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { activeSheet = SettingsSheet.NONE },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        when (activeSheet) {
          SettingsSheet.PHOTO -> {
            SheetHeader("Photo & Resolution", "Quality, lens & aspect ratio")
            Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CameraAspectRatio.entries.forEach { ratio ->
                FilterChip(
                  selected = settings.aspectRatio == ratio,
                  onClick = { viewModel.updateSettings { it.copy(aspectRatio = ratio) } },
                  label = { Text(ratio.label) },
                )
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("JPEG Quality", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                "${settings.effectiveJpegQuality}%",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = settings.effectiveJpegQuality.toFloat(),
              onValueChange = { v ->
                val q = v.toInt().coerceIn(50, 100)
                val matched = PhotoQuality.entries.firstOrNull { kotlin.math.abs(it.jpegQuality - q) <= 2 } ?: PhotoQuality.HIGH
                viewModel.updateSettings { it.copy(customJpegQuality = q, photoQuality = matched) }
              },
              valueRange = 50f..100f,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SheetSwitchRow(
              title = "RAW / DNG Capture (Pro)",
              checked = settings.rawCaptureEnabled,
              subtitle = if (rawSupportedOnInspectedLens) {
                "RAW_SENSOR supported on this lens • DNG helper armed alongside JPEG"
              } else {
                "Not supported on this lens • falls back gracefully to JPEG"
              },
            ) { v ->
              viewModel.updateSettings { it.copy(rawCaptureEnabled = v) }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = !inspectFrontLens,
                onClick = { inspectFrontLens = false },
                label = { Text("Back Lens") },
              )
              FilterChip(
                selected = inspectFrontLens,
                onClick = { inspectFrontLens = true },
                label = { Text("Front Lens") },
              )
            }
            val selectedResKey = if (inspectFrontLens) settings.frontPhotoResolutionKey else settings.backPhotoResolutionKey
            val specs = cameraSpecs
            val photoOpts = if (specs != null) {
              CameraCapabilitiesHelper.filterResolutionsForAspect(specs.photoResolutions, settings.aspectRatio)
            } else emptyList()
            OptionCheckRow(
              label = "Auto (Best Quality)",
              selected = selectedResKey == "AUTO",
              onClick = {
                viewModel.updateSettings { cur ->
                  if (inspectFrontLens) cur.copy(frontPhotoResolutionKey = "AUTO") else cur.copy(backPhotoResolutionKey = "AUTO")
                }
              },
            )
            photoOpts.forEach { opt ->
              OptionCheckRow(
                label = opt.label,
                detail = opt.detail,
                selected = selectedResKey == opt.key,
                onClick = {
                  viewModel.updateSettings { cur ->
                    if (inspectFrontLens) cur.copy(frontPhotoResolutionKey = opt.key) else cur.copy(backPhotoResolutionKey = opt.key)
                  }
                },
              )
            }
          }

          SettingsSheet.VIDEO -> {
            SheetHeader("Video Settings", "Resolution & frame rate")
            Text("Quality", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val supportedQualities = cameraSpecs?.videoQualities ?: VideoQualityOption.entries
            supportedQualities.forEach { q ->
              OptionCheckRow(
                label = q.label,
                selected = settings.videoQuality == q,
                onClick = { viewModel.updateSettings { it.copy(videoQuality = q) } },
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text("Frame Rate", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val fpsOptions = listOf(0) + (cameraSpecs?.supportedFpsFor(settings.videoQuality) ?: listOf(30, 60))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              fpsOptions.distinct().forEach { fps ->
                FilterChip(
                  selected = settings.videoFps == fps,
                  onClick = { viewModel.updateSettings { it.copy(videoFps = fps) } },
                  label = { Text(if (fps <= 0) "Auto" else "$fps FPS") },
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SheetSwitchRow("Video Stabilization (EIS/OIS)", settings.videoStabilizationEnabled) { v ->
              viewModel.updateSettings { it.copy(videoStabilizationEnabled = v) }
            }
            val hdrStatus = when {
              hdr10BitBackSupported && hdr10BitFrontSupported -> "Supported on back & front cameras (HLG 10-bit)"
              hdr10BitBackSupported -> "Supported on back camera (HLG 10-bit)"
              hdr10BitFrontSupported -> "Supported on front camera (HLG 10-bit)"
              else -> "Not supported on this device • falls back to SDR"
            }
            SheetSwitchRow(
              title = "10-bit HDR Video (HLG)",
              checked = settings.hdrVideoEnabled,
              subtitle = hdrStatus,
            ) { v ->
              viewModel.updateSettings { it.copy(hdrVideoEnabled = v) }
            }
          }

          SettingsSheet.CONTROLS -> {
            SheetHeader("Capture Controls", "Gestures & post-capture")
            Text("Screen Tap Action", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TouchAction.entries.forEach { ta ->
                FilterChip(
                  selected = settings.touchAction == ta,
                  onClick = { viewModel.updateSettings { it.copy(touchAction = ta) } },
                  label = { Text(ta.label) },
                )
              }
            }
            Text("Volume Buttons", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              VolumeButtonAction.entries.forEach { va ->
                FilterChip(
                  selected = settings.volumeButtonAction == va,
                  onClick = { viewModel.updateSettings { it.copy(volumeButtonAction = va) } },
                  label = { Text(va.label) },
                )
              }
            }
            Text("Hardware Scene Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CameraExtensionMode.entries.forEach { mode ->
                FilterChip(
                  selected = settings.extensionMode == mode,
                  onClick = { viewModel.updateSettings { it.copy(extensionMode = mode) } },
                  label = { Text(mode.label) },
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SheetSwitchRow("Save Original Photo", settings.saveOriginalPhoto) { v ->
              viewModel.updateSettings { it.copy(saveOriginalPhoto = v) }
            }
            SheetSwitchRow("Mirror Front Camera", settings.mirrorFrontCamera) { v ->
              viewModel.updateSettings { it.copy(mirrorFrontCamera = v) }
            }
            SheetSwitchRow("Horizon Level", settings.showCameraLevel) { v ->
              viewModel.updateSettings { it.copy(showCameraLevel = v) }
            }
            SheetSwitchRow("Ask Note After Capture", settings.askNoteAfterCapture) { v ->
              viewModel.updateSettings { it.copy(askNoteAfterCapture = v) }
            }
            SheetSwitchRow("Quick Share After Capture", settings.quickShareAfterCapture) { v ->
              viewModel.updateSettings { it.copy(quickShareAfterCapture = v) }
            }
          }

          SettingsSheet.FOLDER -> {
            var newFolderName by remember { mutableStateOf("") }
            SheetHeader("Save Folder", "Pictures/DeshantarCam")
            settings.customFolders.forEach { folder ->
              OptionCheckRow(
                label = folder,
                selected = settings.activeFolderName == folder,
                onClick = { viewModel.updateSettings { it.copy(activeFolderName = folder) } },
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = newFolderName,
                onValueChange = { newFolderName = it },
                label = { Text("New folder name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              Button(
                enabled = newFolderName.isNotBlank(),
                onClick = {
                  val clean = newFolderName.trim()
                  if (clean.isNotBlank()) {
                    viewModel.updateSettings {
                      it.copy(
                        customFolders = (it.customFolders + clean).distinct(),
                        activeFolderName = clean,
                      )
                    }
                    newFolderName = ""
                  }
                },
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
              }
            }
          }

          SettingsSheet.PROFILES -> {
            var newProfileName by remember { mutableStateOf("") }
            SheetHeader("Project Profiles", "Quick presets for field sites")
            settings.projectProfiles.forEach { prof ->
              val isActive = settings.activeProfileId == prof.id
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                border = if (isActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { viewModel.applyProjectProfile(prof) },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(prof.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                      "${prof.folderName} • ${prof.reportingTag}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (isActive) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  }
                  IconButton(onClick = { viewModel.deleteProjectProfile(prof.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = newProfileName,
                onValueChange = { newProfileName = it },
                label = { Text("Save current as profile") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              Button(
                enabled = newProfileName.isNotBlank(),
                onClick = {
                  viewModel.saveCurrentAsProfile(newProfileName.trim())
                  newProfileName = ""
                },
              ) { Text("Save") }
            }
          }

          SettingsSheet.NAMING -> {
            val fn = settings.fileNameConfig
            SheetHeader("File Naming", "Preview & token order")
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "$namingPreview.jpg",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(12.dp),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = fn.prefix,
                onValueChange = { v -> viewModel.updateSettings { it.copy(fileNameConfig = fn.copy(prefix = v)) } },
                label = { Text("Prefix") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = fn.suffix,
                onValueChange = { v -> viewModel.updateSettings { it.copy(fileNameConfig = fn.copy(suffix = v)) } },
                label = { Text("Suffix") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            OutlinedTextField(
              value = fn.custom1,
              onValueChange = { v -> viewModel.updateSettings { it.copy(fileNameConfig = fn.copy(custom1 = v)) } },
              label = { Text("Custom Tag") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            fn.tokens.forEachIndexed { idx, tok ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(tok.type.label, modifier = Modifier.weight(1f), fontSize = 13.sp)
                IconButton(
                  enabled = idx > 0,
                  onClick = {
                    val list = fn.tokens.toMutableList()
                    val item = list.removeAt(idx)
                    list.add(idx - 1, item)
                    viewModel.updateSettings { it.copy(fileNameConfig = fn.copy(tokens = list)) }
                  },
                  modifier = Modifier.size(32.dp),
                ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Up", modifier = Modifier.size(16.dp)) }
                IconButton(
                  enabled = idx < fn.tokens.lastIndex,
                  onClick = {
                    val list = fn.tokens.toMutableList()
                    val item = list.removeAt(idx)
                    list.add(idx + 1, item)
                    viewModel.updateSettings { it.copy(fileNameConfig = fn.copy(tokens = list)) }
                  },
                  modifier = Modifier.size(32.dp),
                ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Down", modifier = Modifier.size(16.dp)) }
                Switch(
                  checked = tok.enabled,
                  onCheckedChange = { enabled ->
                    val list = fn.tokens.toMutableList()
                    list[idx] = tok.copy(enabled = enabled)
                    viewModel.updateSettings { it.copy(fileNameConfig = fn.copy(tokens = list)) }
                  },
                )
              }
            }
          }

          SettingsSheet.NOTES -> {
            var newNoteTitle by remember { mutableStateOf("") }
            var newNoteBody by remember { mutableStateOf("") }
            SheetHeader("Note Presets", "Tap to apply to stamp")
            notes.forEach { n ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    viewModel.updateStampConfig { it.copy(noteText = n.content, showNote = true) }
                    viewModel.setBanner("Applied note: ${n.title}")
                    activeSheet = SettingsSheet.NONE
                  },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(n.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                      n.content,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(onClick = { viewModel.settingsRepo.deleteNote(n.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            OutlinedTextField(
              value = newNoteTitle,
              onValueChange = { newNoteTitle = it },
              label = { Text("Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = newNoteBody,
              onValueChange = { newNoteBody = it },
              label = { Text("Note text") },
              modifier = Modifier.fillMaxWidth(),
            )
            Button(
              enabled = newNoteTitle.isNotBlank() && newNoteBody.isNotBlank(),
              modifier = Modifier.fillMaxWidth(),
              onClick = {
                viewModel.settingsRepo.addNote(
                  NotePreset(
                    id = UUID.randomUUID().toString(),
                    title = newNoteTitle.trim(),
                    content = newNoteBody.trim(),
                  )
                )
                newNoteTitle = ""
                newNoteBody = ""
              },
            ) { Text("Save Preset") }
          }

          SettingsSheet.THEME -> {
            SheetHeader("Theme & Accent", "Choose mode & brand color")
            Text("Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ThemeMode.entries.forEach { tm ->
              OptionCheckRow(
                label = tm.label,
                selected = settings.themeMode == tm,
                onClick = { viewModel.updateSettings { it.copy(themeMode = tm) } },
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              AccentColorOption.entries.forEach { acc ->
                val isSelected = settings.accentColor == acc
                val swatchColor = Color(acc.darkArgb)
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.clickable {
                    viewModel.updateSettings { it.copy(accentColor = acc) }
                  },
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(swatchColor)
                      .then(
                        if (isSelected) Modifier.padding(2.dp) else Modifier
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (acc == AccentColorOption.MONO) Color.Black else Color(0xFF1A1000),
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Text(
                    text = acc.label.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          SettingsSheet.UPDATES -> {
            SheetHeader("App Updates", "Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
            SheetSwitchRow("Auto-check on launch", settings.autoCheckUpdates) { v ->
              viewModel.updateSettings { it.copy(autoCheckUpdates = v) }
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  val next = !settings.includeBetaUpdates
                  viewModel.updateSettings { it.copy(includeBetaUpdates = next) }
                  viewModel.checkForUpdates(manual = true)
                }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text("Include Beta Releases", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                  BetaBadge()
                }
                Text(
                  "Receive pre-release builds before stable rollout",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = settings.includeBetaUpdates,
                onCheckedChange = { enabled ->
                  viewModel.updateSettings { it.copy(includeBetaUpdates = enabled) }
                  viewModel.checkForUpdates(manual = true)
                },
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
              text = updateState.statusText,
              style = MaterialTheme.typography.bodySmall,
              color = if (pendingUpdate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (pendingUpdate != null) FontWeight.SemiBold else FontWeight.Normal,
            )

            if (pendingUpdate != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  "What's New in v${pendingUpdate.versionName}",
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                )
                if (pendingUpdate.isPrerelease) BetaBadge()
              }
              if (pendingUpdate.releaseNotes.isNotBlank()) {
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
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                enabled = !updateState.checking && !updateState.downloading,
                onClick = { viewModel.checkForUpdates(manual = true) },
                modifier = Modifier.weight(1f),
              ) {
                Text(if (updateState.checking) "Checking…" else "Check Now")
              }
              if (pendingUpdate != null) {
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
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    when {
                      updateState.downloading -> "Downloading…"
                      updateState.errorMessage != null -> "Retry"
                      updateState.downloadedApkPath != null -> "Install Now"
                      else -> "Download"
                    }
                  )
                }
              }
            }
            if (pendingUpdate != null) {
              OutlinedButton(
                onClick = { runCatching { uriHandler.openUri(pendingUpdate.apkUrl) } },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Open APK in Browser (Fallback)")
              }
            }
          }

          SettingsSheet.WHATS_NEW -> {
            val isCurrentBeta = BuildConfig.VERSION_NAME.contains("beta", ignoreCase = true) ||
              BuildConfig.VERSION_NAME.contains("alpha", ignoreCase = true) ||
              BuildConfig.VERSION_NAME.contains("rc", ignoreCase = true)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "What's New in v${BuildConfig.VERSION_NAME}",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (isCurrentBeta) BetaBadge()
            }
            Text(
              text = if (isCurrentBeta) {
                "Beta pre-release changelog • Build ${BuildConfig.VERSION_CODE}"
              } else {
                "Stable release changelog • Build ${BuildConfig.VERSION_CODE}"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val currentNotes = remember(pendingUpdate, isCurrentBeta) {
              if (pendingUpdate != null && pendingUpdate.versionName == BuildConfig.VERSION_NAME && pendingUpdate.releaseNotes.isNotBlank()) {
                pendingUpdate.releaseNotes
              } else {
                buildCurrentVersionNotes(BuildConfig.VERSION_NAME, isCurrentBeta)
              }
            }
            ReleaseNotesCard(releaseNotes = currentNotes)
            OutlinedButton(
              onClick = { runCatching { uriHandler.openUri("https://github.com/Badri9th/DeshantarCam/releases") } },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("View All Releases on GitHub")
            }
          }

          SettingsSheet.ABOUT -> {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(76.dp)
                  .clip(RoundedCornerShape(22.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
              ) {
                Image(
                  painter = painterResource(id = R.drawable.ic_splash_logo),
                  contentDescription = "DeshantarCam",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.size(60.dp),
                )
              }
              Text(
                text = "DeshantarCam",
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Geo-tag camera & mapping for field surveys, site inspections, and documentation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Default.Person,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Badri Nath Choudhary",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Developer • @Badri9th",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                AboutLinkRow(
                  icon = Icons.Default.Code,
                  label = "GitHub",
                  handle = "github.com/Badri9th",
                  onClick = { runCatching { uriHandler.openUri("https://github.com/Badri9th") } },
                )
                HorizontalDivider(
                  modifier = Modifier.padding(start = 54.dp, end = 14.dp),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
                AboutLinkRow(
                  icon = Icons.Default.Language,
                  label = "LinkedIn",
                  handle = "Badri Nath Choudhary",
                  onClick = {
                    runCatching {
                      uriHandler.openUri("https://www.linkedin.com/in/badri-nath-choudhary-9b15a61b8/")
                    }
                  },
                )
                HorizontalDivider(
                  modifier = Modifier.padding(start = 54.dp, end = 14.dp),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
                AboutLinkRow(
                  icon = Icons.Default.PhotoCamera,
                  label = "Instagram",
                  handle = "@badri9th",
                  onClick = { runCatching { uriHandler.openUri("https://www.instagram.com/badri9th/") } },
                )
                HorizontalDivider(
                  modifier = Modifier.padding(start = 54.dp, end = 14.dp),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
                AboutLinkRow(
                  icon = Icons.Default.Email,
                  label = "Email",
                  handle = "badri9th@gmail.com",
                  onClick = { runCatching { uriHandler.openUri("mailto:badri9th@gmail.com") } },
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.PrivacyTip,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp).padding(top = 1.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "Privacy Note",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "All photos, videos, GPS data, and notes stay locally on your device. No account, no tracking, and no cloud uploads.",
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Support the Developer",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Text(
                  text = "DeshantarCam is free and ad-free. If it helps your field work, consider buying me a chai or supporting on Ko-fi!",
                  style = MaterialTheme.typography.bodySmall,
                  lineHeight = 16.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = { runCatching { uriHandler.openUri("https://buymeachai.ezee.li/badri9th") } },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = Color(0xFFFFB74D),
                      contentColor = Color(0xFF1A1000),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Default.LocalCafe,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Buy Me A Chai", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                  }
                  Button(
                    onClick = { runCatching { uriHandler.openUri("https://ko-fi.com/B3S02DB0H8") } },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = Color(0xFF72A4F2),
                      contentColor = Color(0xFF0A1426),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Favorite,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Support on Ko-fi", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                  }
                }
              }
            }

            OutlinedButton(
              onClick = { runCatching { uriHandler.openUri("https://github.com/Badri9th/DeshantarCam") } },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("View Source & Releases on GitHub")
            }
          }

          SettingsSheet.NONE -> Unit
        }
      }
    }
  }
}

@Composable
private fun SettingsCategorySection(
  title: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title.uppercase(Locale.US),
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.0.sp,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(start = 6.dp),
    )
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
  }
}

@Composable
private fun SettingsRow(
  icon: ImageVector,
  title: String,
  value: String,
  highlightValue: Boolean = false,
  badge: String? = null,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
      modifier = Modifier.size(38.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
        if (badge != null) BetaBadge()
      }
    }
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = if (highlightValue) FontWeight.SemiBold else FontWeight.Normal,
      color = if (highlightValue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
      modifier = Modifier.size(20.dp),
    )
  }
}

private fun buildCurrentVersionNotes(versionName: String, isBeta: Boolean): String {
  val header = if (isBeta) {
    "> **Beta Pre-Release** — You are running DeshantarCam v$versionName. Toggle Beta Updates anytime inside **Settings → Updates → App Updates**."
  } else {
    "> **Stable Release** — DeshantarCam v$versionName includes all verified features, improvements, and bug fixes."
  }
  return """
$header

### New Features
- True physical multi-lens enumeration with optical multiplier chips and per-lens Pro ISO/shutter/focus ranges.
- Dual-save original evidence (`_RAW_ORIG.jpg`) preserving untouched original JPEG & EXIF alongside stamped photos, plus Camera2 `DngCreator` RAW/DNG helper (`RAW / DNG Capture (Pro)` toggle).
- 10-bit HDR Video (`HLG_10_BIT`) toggle with automatic capability detection and safe SDR fallback.
- Hardware Scene Mode chips (`Off`, `Auto`, `Night`, `HDR`) wired via Camera2 `CONTROL_SCENE_MODE` hints.
- Map UX polish: zoom-aware photo marker clustering, chronological route polylines, and free pan/zoom with manual re-center button.
- App icon badge added next to the DeshantarCam watermark on live & rendered GPS stamps.
- Live auto-metered ISO, Shutter, and Focus readouts in Pro mode + Video Stabilization (EIS/OIS) toggle.
- Active offline map region pre-downloader (zooms 14–16, 2,500-tile cache) in Map Data & Locations.
- GPS accuracy warning gate (>20m) plus GNSS satellite count, speed, and bearing telemetry chips.
- Dynamic ticking clock and preview frame scrubber for video GPS stamping.
- One-time 3-card onboarding flow with theme-aware Splash Screen.
- Floating pill top toolbar with bare rotating icons (Flash, Aspect Ratio, Timer, Grid, More/Settings).
- What's New changelog viewer inside Settings for both beta and stable releases.
- Support the Developer buttons in About (Buy Me A Chai & Ko-fi).

### Improvements
- Async ordered `SettingsRepository` persistence moved off the main thread onto `Dispatchers.IO`.
- Decomposed reusable camera overlay widgets into `CameraOverlayWidgets.kt` (preserving landscape `rotateLayout` behavior).
- Hardened in-app updater with SHA-256 checksum verification, APK package/version validation, stale APK cleanup, Retry, and Open in Browser fallback.
- Live GPS stamp stays behind the Pro radial dial and zoom wheel overlay.
- Upgraded KML/KMZ export schema, UTF-8 BOM CSV export, and `.gmc` v2 encrypted backups (`GMCB2`).

### Bug Fixes
- Stopped forced map re-centering during live GPS updates in Location & Photo Map screens.
- Unified EV control to a single source of truth (`proState.evIndex`) and reset Pro state on lens switch.
- Properly recycled video overlay bitmaps and stabilized viewer/location route navigation.
""".trimIndent()
}

@Composable
private fun RowDivider() {
  HorizontalDivider(
    modifier = Modifier.padding(start = 68.dp, end = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
  )
}

@Composable
private fun SheetHeader(title: String, subtitle: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun SheetSwitchRow(
  title: String,
  checked: Boolean,
  subtitle: String? = null,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun AboutLinkRow(
  icon: ImageVector,
  label: String,
  handle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
      modifier = Modifier.size(32.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(17.dp),
        )
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
      Text(handle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
      modifier = Modifier.size(18.dp),
    )
  }
}

@Composable
private fun OptionCheckRow(
  label: String,
  selected: Boolean,
  detail: String? = null,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          label,
          fontSize = 14.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        )
        if (!detail.isNullOrBlank()) {
          Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      if (selected) {
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }
  }
}
