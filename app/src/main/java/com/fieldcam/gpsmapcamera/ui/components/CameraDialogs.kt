package com.fieldcam.gpsmapcamera.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fieldcam.gpsmapcamera.BuildConfig
import com.fieldcam.gpsmapcamera.data.AppVersionManifest
import com.fieldcam.gpsmapcamera.model.CameraAspectRatio
import com.fieldcam.gpsmapcamera.model.CameraFilter
import com.fieldcam.gpsmapcamera.model.ProjectProfile
import com.fieldcam.gpsmapcamera.ui.UpdateUiState
import java.util.Locale

@Composable
fun TopMenuAspectDropdown(
  selectedAspectRatio: CameraAspectRatio,
  onSelectAspectRatio: (CameraAspectRatio) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color(0xD90E151D),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
      CameraAspectRatio.entries.forEach { ar ->
        val selected = selectedAspectRatio == ar
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) DeshantarAmber else Color.Transparent)
            .clickable { onSelectAspectRatio(ar) }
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

@Composable
fun TopMenuTimerDropdown(
  timerSeconds: Int,
  onSelectTimer: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color(0xD90E151D),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
      listOf(0, 3, 5, 10).forEach { sec ->
        val selected = timerSeconds == sec
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) DeshantarAmber else Color.Transparent)
            .clickable { onSelectTimer(sec) }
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

@Composable
fun TopMenuMoreDropdown(
  activeFilter: CameraFilter,
  qrScanEnabled: Boolean,
  onOpenFx: () -> Unit,
  onToggleQr: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color(0xD90E151D),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val fxOn = activeFilter != CameraFilter.NORMAL
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(16.dp))
          .background(if (fxOn) DeshantarAmber else Color.White.copy(alpha = 0.10f))
          .clickable(onClick = onOpenFx)
          .padding(horizontal = 14.dp, vertical = 6.dp),
      ) {
        Text(
          if (fxOn) activeFilter.label else "FX Filters",
          color = if (fxOn) Color(0xFF1A1000) else Color.White,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
        )
      }

      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(16.dp))
          .background(if (qrScanEnabled) DeshantarAmber else Color.White.copy(alpha = 0.10f))
          .clickable(onClick = onToggleQr)
          .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          Icons.Default.QrCodeScanner,
          contentDescription = null,
          tint = if (qrScanEnabled) Color(0xFF1A1000) else Color.White,
          modifier = Modifier.size(15.dp),
        )
        Text(
          "QR",
          color = if (qrScanEnabled) Color(0xFF1A1000) else Color.White,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
        )
      }

      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(16.dp))
          .background(Color.White.copy(alpha = 0.10f))
          .clickable(onClick = onOpenSettings)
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

@Composable
fun TopMenuFiltersStrip(
  activeFilter: CameraFilter,
  onSelectFilter: (CameraFilter) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier = modifier.padding(bottom = 2.dp),
  ) {
    items(CameraFilter.entries) { filter ->
      val selected = activeFilter == filter
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(16.dp))
          .background(if (selected) DeshantarAmber else Color.White.copy(alpha = 0.12f))
          .clickable { onSelectFilter(filter) }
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

@Composable
fun ExposureBrightnessPanel(
  evIndex: Int,
  evMinIndex: Int,
  evMaxIndex: Int,
  evStepSize: Float,
  isEvLocked: Boolean,
  brightnessOffset: Float,
  isBrightnessLocked: Boolean,
  onEvIndexChange: (Int) -> Unit,
  onBrightnessChange: (Float) -> Unit,
  onReset: () -> Unit,
  onToggleEvLock: () -> Unit,
  onToggleBrightnessLock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0xFF0F172A).copy(alpha = 0.90f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 4.dp),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val evVal = evIndex * evStepSize
        Text(
          text = String.format(Locale.US, "Exposure (EV): %+.1f", evVal),
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(onClick = onReset) {
            Text("Reset", color = Color(0xFF38BDF8), fontSize = 11.sp)
          }
          IconButton(
            onClick = onToggleEvLock,
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              imageVector = if (isEvLocked) Icons.Default.Lock else Icons.Default.LockOpen,
              contentDescription = "Lock EV",
              tint = if (isEvLocked) Color(0xFFFACC15) else Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
      Slider(
        value = evIndex.toFloat(),
        enabled = !isEvLocked,
        onValueChange = { v -> onEvIndexChange(v.toInt().coerceIn(evMinIndex, evMaxIndex)) },
        valueRange = evMinIndex.toFloat()..evMaxIndex.toFloat().coerceAtLeast(evMinIndex + 1f),
        modifier = Modifier.height(24.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Brightness: ${(brightnessOffset * 200).toInt()}%",
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
        IconButton(
          onClick = onToggleBrightnessLock,
          modifier = Modifier.size(32.dp),
        ) {
          Icon(
            imageVector = if (isBrightnessLocked) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = "Lock Brightness",
            tint = if (isBrightnessLocked) Color(0xFFFACC15) else Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Slider(
        value = brightnessOffset,
        enabled = !isBrightnessLocked,
        onValueChange = onBrightnessChange,
        valueRange = -0.45f..0.45f,
        modifier = Modifier.height(24.dp),
      )
    }
  }
}

@Composable
fun QrDetectedDialog(
  qrText: String,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("QR Code Detected") },
    text = { Text(qrText) },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun PostCaptureNoteDialog(
  initialNote: String,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var noteDraft by remember { mutableStateOf(initialNote) }
  AlertDialog(
    onDismissRequest = onDismiss,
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
      TextButton(onClick = { onSave(noteDraft) }) { Text("Save") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Skip") }
    },
  )
}

@Composable
fun ProjectProfileDialog(
  profiles: List<ProjectProfile>,
  activeProfileId: String?,
  onSelectProfile: (ProjectProfile) -> Unit,
  onSaveCurrentAsProfile: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var newProfileName by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Project / Site Profiles") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "One tap switches Folder, Note, Tag, Template & Logo together:",
          fontSize = 12.sp,
          color = Color.Gray,
        )
        profiles.forEach { prof ->
          val isActive = activeProfileId == prof.id
          Surface(
            color = if (isActive) Color(0xFF0EA5E9).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectProfile(prof) },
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
                onSaveCurrentAsProfile(newProfileName)
                newProfileName = ""
              }
            },
          ) {
            Icon(Icons.Default.Add, contentDescription = "Save Current as Profile")
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun AppUpdateDialog(
  pendingUpdate: AppVersionManifest,
  updateState: UpdateUiState,
  onDismiss: () -> Unit,
  onConfirmInstall: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = { if (!pendingUpdate.mandatory && !updateState.downloading) onDismiss() },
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
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(50)),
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
        TextButton(onClick = onDismiss) { Text("Later") }
      }
    },
    confirmButton = {
      Button(
        enabled = !updateState.downloading,
        onClick = onConfirmInstall,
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
