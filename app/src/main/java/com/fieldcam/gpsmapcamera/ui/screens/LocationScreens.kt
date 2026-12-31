package com.fieldcam.gpsmapcamera.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fieldcam.gpsmapcamera.data.CoordinateConverter
import com.fieldcam.gpsmapcamera.model.SavedLocation
import com.fieldcam.gpsmapcamera.stamp.MiniMapFetcher
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import java.util.Locale
import java.util.UUID
import kotlin.math.hypot

private const val QUICK_PIN_ID = "quick_pinned_location"
private val StampAmber = Color(0xFFF59E0B)
private val StampAmberOn = Color(0xFF1A1000)

private data class DroppedPin(
  val latitude: Double,
  val longitude: Double,
  val isGeocoding: Boolean = false,
  val title: String = "",
  val line1: String = "",
  val city: String = "",
  val state: String = "",
  val country: String = "",
  val pincode: String = "",
) {
  val fullAddress: String
    get() {
      val parts = listOf(line1, city, state, pincode, country).filter { it.isNotBlank() }
      return if (parts.isNotEmpty()) parts.joinToString(", ") else "Pinned coordinates"
    }

  val shortTitle: String
    get() = title.ifBlank {
      city.ifBlank {
        line1.substringBefore(",").trim().ifBlank { "Pinned Location" }
      }
    }
}

private fun parseLatLngQuery(raw: String): Pair<Double, Double>? {
  val match = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*[,\s]\s*(-?\d+(?:\.\d+)?)\s*$""").matchEntire(raw.trim())
    ?: return null
  val lat = match.groupValues[1].toDoubleOrNull() ?: return null
  val lng = match.groupValues[2].toDoubleOrNull() ?: return null
  if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
  return lat to lng
}

private fun createAmberPinDrawable(context: Context): BitmapDrawable {
  val d = context.resources.displayMetrics.density
  val w = (36f * d).toInt().coerceAtLeast(36)
  val h = (46f * d).toInt().coerceAtLeast(46)
  val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)

  val cx = w / 2f
  val r = 13f * d
  val cy = r + 3f * d
  val tipY = h - 3f * d

  // Subtle shadow at pin tip
  val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.argb(90, 0, 0, 0)
    style = Paint.Style.FILL
  }
  canvas.drawOval(
    cx - 6.5f * d,
    tipY - 2.5f * d,
    cx + 6.5f * d,
    tipY + 2.5f * d,
    shadowPaint,
  )

  // Teardrop path
  val pinPath = Path().apply {
    addCircle(cx, cy, r, Path.Direction.CW)
    moveTo(cx - r * 0.78f, cy + r * 0.56f)
    quadTo(cx - r * 0.25f, tipY - 8f * d, cx, tipY)
    quadTo(cx + r * 0.25f, tipY - 8f * d, cx + r * 0.78f, cy + r * 0.56f)
    close()
  }

  val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(245, 158, 11) // Amber #F59E0B
    style = Paint.Style.FILL
  }
  canvas.drawPath(pinPath, fillPaint)

  val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    style = Paint.Style.STROKE
    strokeWidth = 2f * d
    strokeJoin = Paint.Join.ROUND
  }
  canvas.drawPath(pinPath, strokePaint)

  val innerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(26, 16, 0)
    style = Paint.Style.FILL
  }
  canvas.drawCircle(cx, cy, 4.6f * d, innerDotPaint)

  return BitmapDrawable(context.resources, bitmap)
}

private fun createLiveGpsDotDrawable(context: Context): BitmapDrawable {
  val d = context.resources.displayMetrics.density
  val size = (22f * d).toInt().coerceAtLeast(22)
  val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)
  val c = size / 2f

  val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.argb(65, 59, 130, 246)
    style = Paint.Style.FILL
  }
  canvas.drawCircle(c, c, c - 1f, halo)

  val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    style = Paint.Style.FILL
  }
  canvas.drawCircle(c, c, 6.5f * d, border)

  val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(37, 99, 235)
    style = Paint.Style.FILL
  }
  canvas.drawCircle(c, c, 4.5f * d, core)

  return BitmapDrawable(context.resources, bitmap)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onAddManualLocation: () -> Unit,
  onEditManualLocation: (SavedLocation) -> Unit,
) {
  val context = LocalContext.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val settings by viewModel.settings.collectAsState()
  val live by viewModel.liveLocation.collectAsState()
  val saved by viewModel.savedLocations.collectAsState()
  var message by remember { mutableStateOf<String?>(null) }

  var showExportDialog by rememberSaveable { mutableStateOf(false) }
  var exportPassphrase by rememberSaveable { mutableStateOf("") }
  var exportIncludeSettings by rememberSaveable { mutableStateOf(true) }
  var exportPassphraseVisible by remember { mutableStateOf(false) }

  var showImportDialog by rememberSaveable { mutableStateOf(false) }
  var importPassphrase by rememberSaveable { mutableStateOf("") }
  var importIncludeSettings by rememberSaveable { mutableStateOf(true) }
  var importPassphraseVisible by remember { mutableStateOf(false) }

  val scope = rememberCoroutineScope()
  var isDownloadingMap by remember { mutableStateOf(false) }
  var mapDownloadProgress by remember { mutableIntStateOf(0) }
  var mapDownloadTotal by remember { mutableIntStateOf(0) }
  var cachedTileCount by remember { mutableIntStateOf(MiniMapFetcher.countCachedTiles(context)) }

  // Search & tap-to-pinpoint state
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var isSearching by remember { mutableStateOf(false) }
  var droppedPin by remember { mutableStateOf<DroppedPin?>(null) }
  var geocodeRequestSeq by remember { mutableIntStateOf(0) }
  var animateTargetPoint by remember { mutableStateOf<GeoPoint?>(null) }
  var animateTargetSeq by remember { mutableIntStateOf(0) }
  var lastHandledAnimateSeq by remember { mutableIntStateOf(0) }
  var hasCenteredInitially by remember { mutableStateOf(false) }

  // Save Spot dialog state
  var showSaveSpotDialog by remember { mutableStateOf(false) }
  var saveSpotName by remember { mutableStateOf("") }
  var saveSpotEnforceGeofence by remember { mutableStateOf(false) }
  var saveSpotRadius by remember { mutableIntStateOf(100) }
  var saveSpotActivateNow by remember { mutableStateOf(true) }

  val amberPinDrawable = remember(context) { createAmberPinDrawable(context) }
  val liveDotDrawable = remember(context) { createLiveGpsDotDrawable(context) }

  fun dropPinAndGeocode(targetLat: Double, targetLng: Double, moveCamera: Boolean, seedTitle: String = "") {
    val reqId = ++geocodeRequestSeq
    droppedPin = DroppedPin(
      latitude = targetLat,
      longitude = targetLng,
      isGeocoding = true,
      title = seedTitle,
    )
    if (moveCamera) {
      animateTargetPoint = GeoPoint(targetLat, targetLng)
      animateTargetSeq++
    }
    scope.launch {
      val addr = withContext(Dispatchers.IO) {
        viewModel.locationManager.reverseGeocode(targetLat, targetLng)
      }
      if (reqId != geocodeRequestSeq) return@launch
      if (addr != null) {
        val line1 = listOfNotNull(
          addr.featureName?.takeIf { it != addr.postalCode && it != addr.locality },
          addr.thoroughfare,
          addr.subLocality,
        ).distinct().joinToString(", ").ifBlank {
          addr.getAddressLine(0)?.substringBefore(",")?.trim() ?: ""
        }
        val city = addr.locality ?: addr.subAdminArea ?: ""
        val state = addr.adminArea ?: ""
        val country = addr.countryName ?: ""
        val pincode = addr.postalCode ?: ""
        val autoTitle = seedTitle.ifBlank {
          addr.featureName?.takeIf { it != addr.postalCode && it.length <= 36 }
            ?: addr.subLocality?.takeIf { it.isNotBlank() }
            ?: city.ifBlank { line1.substringBefore(",").trim().ifBlank { "Pinned Location" } }
        }
        droppedPin = DroppedPin(
          latitude = targetLat,
          longitude = targetLng,
          isGeocoding = false,
          title = autoTitle,
          line1 = line1,
          city = city,
          state = state,
          country = country,
          pincode = pincode,
        )
      } else {
        droppedPin = DroppedPin(
          latitude = targetLat,
          longitude = targetLng,
          isGeocoding = false,
          title = seedTitle.ifBlank { "Pinned Location" },
          line1 = String.format(Locale.US, "%.5f, %.5f", targetLat, targetLng),
        )
      }
    }
  }

  val latestDropPin by rememberUpdatedState(::dropPinAndGeocode)

  fun performSearch() {
    val q = searchQuery.trim()
    if (q.isEmpty()) return
    keyboardController?.hide()
    message = null
    val coords = parseLatLngQuery(q)
    if (coords != null) {
      dropPinAndGeocode(coords.first, coords.second, moveCamera = true)
      return
    }
    isSearching = true
    scope.launch {
      val results = withContext(Dispatchers.IO) {
        viewModel.locationManager.forwardGeocode(q)
      }
      isSearching = false
      val best = results.firstOrNull()
      if (best != null) {
        dropPinAndGeocode(best.latitude, best.longitude, moveCamera = true, seedTitle = q)
      } else {
        message = "No location found for \"$q\""
      }
    }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/octet-stream")
  ) { uri ->
    if (uri != null) {
      runCatching {
        val bytes = viewModel.exportBackupBytes(
          passphrase = exportPassphrase,
          includeSettings = exportIncludeSettings,
        )
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        exportPassphrase = ""
        message = if (exportIncludeSettings) {
          "Exported encrypted backup (locations, notes & settings)"
        } else {
          "Exported encrypted backup (locations & notes)"
        }
      }.onFailure { message = "Export failed: ${it.message}" }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
        val result = viewModel.importBackupBytes(
          bytes = bytes,
          passphrase = importPassphrase,
          includeSettings = importIncludeSettings,
        )
        if (!result.startsWith("Invalid")) {
          importPassphrase = ""
        }
        message = result
      }.onFailure { message = "Import failed: ${it.message}" }
    }
  }

  val selectableList = saved.filter { loc ->
    !loc.enforceGeofence || (live.hasFix && CoordinateConverter.distanceMeters(live.latitude, live.longitude, loc.latitude, loc.longitude) <= loc.radiusMeters)
  }
  val lockedOutRangeList = saved.filter { it !in selectableList }
  val activeSaved = saved.firstOrNull { it.id == settings.selectedManualLocationId }

  if (showSaveSpotDialog && droppedPin != null) {
    val pin = droppedPin!!
    AlertDialog(
      onDismissRequest = { showSaveSpotDialog = false },
      title = { Text("Save Pinned Spot") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            pin.fullAddress,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            CoordinateConverter.formatCoordinates(pin.latitude, pin.longitude, settings.stampConfig.coordinateFormat),
            style = MaterialTheme.typography.labelSmall,
            color = StampAmber,
          )
          OutlinedTextField(
            value = saveSpotName,
            onValueChange = { saveSpotName = it },
            label = { Text("Spot name") },
            placeholder = { Text("e.g. Site Office, Gate B, Home") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Geofence lock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                "Only selectable within radius",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = saveSpotEnforceGeofence,
              onCheckedChange = { saveSpotEnforceGeofence = it },
            )
          }
          if (saveSpotEnforceGeofence) {
            Column {
              Text("Radius: ${saveSpotRadius}m", style = MaterialTheme.typography.labelMedium)
              Slider(
                value = saveSpotRadius.toFloat(),
                onValueChange = { saveSpotRadius = it.toInt() },
                valueRange = 50f..1000f,
                steps = 18,
              )
            }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { saveSpotActivateNow = !saveSpotActivateNow },
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = saveSpotActivateNow,
              onCheckedChange = { saveSpotActivateNow = it },
            )
            Text("Use on camera stamp immediately", style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveSpotDialog = false }) {
          Text("Cancel")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val savedItem = SavedLocation(
              id = UUID.randomUUID().toString(),
              title = saveSpotName.trim().ifBlank { pin.shortTitle },
              line1Address = pin.line1.ifBlank { String.format(Locale.US, "%.5f, %.5f", pin.latitude, pin.longitude) },
              city = pin.city,
              state = pin.state,
              country = pin.country,
              pincode = pin.pincode,
              latitude = pin.latitude,
              longitude = pin.longitude,
              radiusMeters = saveSpotRadius,
              enforceGeofence = saveSpotEnforceGeofence,
              usePinCoordinates = true,
            )
            viewModel.settingsRepo.addOrUpdateLocation(savedItem)
            if (saveSpotActivateNow) {
              viewModel.updateSettings { it.copy(selectedManualLocationId = savedItem.id) }
            }
            showSaveSpotDialog = false
            message = if (saveSpotActivateNow) {
              "Saved & active on stamp: ${savedItem.title}"
            } else {
              "Saved to list: ${savedItem.title}"
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = StampAmber,
            contentColor = StampAmberOn,
          ),
        ) {
          Text("Save")
        }
      },
    )
  }

  if (showExportDialog) {
    AlertDialog(
      onDismissRequest = { showExportDialog = false },
      title = { Text("Export Encrypted Backup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Saves a v2 AES-GCM encrypted .gmc file (PBKDF2-SHA256, 100k iterations).",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = exportPassphrase,
            onValueChange = { exportPassphrase = it },
            label = { Text("Passphrase (optional)") },
            supportingText = { Text("Leave blank to use default compatibility key") },
            singleLine = true,
            visualTransformation = if (exportPassphraseVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { exportPassphraseVisible = !exportPassphraseVisible }) {
                Icon(
                  imageVector = if (exportPassphraseVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (exportPassphraseVisible) "Hide passphrase" else "Show passphrase",
                )
              }
            },
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { exportIncludeSettings = !exportIncludeSettings },
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = exportIncludeSettings,
              onCheckedChange = { exportIncludeSettings = it },
            )
            Text("Include app settings & profiles", style = MaterialTheme.typography.bodyMedium)
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { showExportDialog = false }) {
          Text("Cancel")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showExportDialog = false
            exportLauncher.launch("locations_backup.gmc")
          },
        ) {
          Text("Export")
        }
      },
    )
  }

  if (showImportDialog) {
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      title = { Text("Import Encrypted Backup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Supports both v2 and legacy v1 .gmc backup files.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = importPassphrase,
            onValueChange = { importPassphrase = it },
            label = { Text("Passphrase (optional)") },
            supportingText = { Text("Leave blank if exported without a custom passphrase") },
            singleLine = true,
            visualTransformation = if (importPassphraseVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { importPassphraseVisible = !importPassphraseVisible }) {
                Icon(
                  imageVector = if (importPassphraseVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (importPassphraseVisible) "Hide passphrase" else "Show passphrase",
                )
              }
            },
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { importIncludeSettings = !importIncludeSettings },
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = importIncludeSettings,
              onCheckedChange = { importIncludeSettings = it },
            )
            Text("Include app settings & profiles", style = MaterialTheme.typography.bodyMedium)
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) {
          Text("Cancel")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showImportDialog = false
            importLauncher.launch(arrayOf("*/*"))
          },
        ) {
          Text("Select File")
        }
      },
    )
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Pick Stamp Location") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { viewModel.locationManager.refreshOnce() }) {
            Icon(Icons.Default.MyLocation, contentDescription = "Refresh GPS")
          }
          IconButton(onClick = { showExportDialog = true }) {
            Icon(Icons.Default.Upload, contentDescription = "Export .gmc")
          }
          IconButton(onClick = { showImportDialog = true }) {
            Icon(Icons.Default.Download, contentDescription = "Import .gmc")
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddManualLocation,
        containerColor = StampAmber,
        contentColor = StampAmberOn,
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Manual Location")
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item { Spacer(Modifier.height(2.dp)) }

      if (message != null) {
        item {
          Surface(
            color = StampAmber.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = message ?: "",
                color = StampAmber,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = { message = null },
                modifier = Modifier.size(22.dp),
              ) {
                Icon(
                  Icons.Default.Close,
                  contentDescription = "Dismiss",
                  tint = StampAmber,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      // 1. Top Search Bar right above the map
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search place, address, or lat, lng…") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null)
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.size(34.dp),
                ) {
                  Icon(
                    Icons.Default.Close,
                    contentDescription = "Clear search",
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              if (isSearching) {
                CircularProgressIndicator(
                  modifier = Modifier
                    .padding(end = 10.dp)
                    .size(18.dp),
                  strokeWidth = 2.dp,
                  color = StampAmber,
                )
              } else {
                IconButton(
                  onClick = { performSearch() },
                  enabled = searchQuery.isNotBlank(),
                ) {
                  Icon(
                    Icons.Default.Search,
                    contentDescription = "Search location",
                    tint = if (searchQuery.isNotBlank()) StampAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { performSearch() }),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // 2. Interactive Tap-to-Pinpoint Map (osmdroid)
      item {
        val pinMarkerHolder = remember { arrayOfNulls<Marker>(1) }
        val liveMarkerHolder = remember { arrayOfNulls<Marker>(1) }

        Card(
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
              factory = { ctx ->
                Configuration.getInstance().userAgentValue = ctx.packageName
                MapView(ctx).apply {
                  setTileSource(TileSourceFactory.MAPNIK)
                  setMultiTouchControls(true)
                  controller.setZoom(15.5)
                  setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                      MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                  }
                  overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                      latestDropPin(p.latitude, p.longitude, false, "")
                      return true
                    }

                    override fun longPressHelper(p: GeoPoint): Boolean {
                      latestDropPin(p.latitude, p.longitude, false, "")
                      return true
                    }
                  }))
                }
              },
              update = { map ->
                // Live GPS dot marker (subtle blue circle)
                if (live.hasFix) {
                  val livePt = GeoPoint(live.latitude, live.longitude)
                  val existingLive = liveMarkerHolder[0]
                  if (existingLive != null) {
                    existingLive.position = livePt
                  } else {
                    val liveMarker = Marker(map).apply {
                      position = livePt
                      icon = liveDotDrawable
                      setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                      infoWindow = null
                      setOnMarkerClickListener { _, _ -> true }
                    }
                    liveMarkerHolder[0] = liveMarker
                    // Add beneath pin marker if pin exists
                    val insertIdx = map.overlays.indexOfFirst { it == pinMarkerHolder[0] }
                    if (insertIdx >= 0) map.overlays.add(insertIdx, liveMarker) else map.overlays.add(liveMarker)
                  }
                }

                // Active amber teardrop pin (dropped pin takes priority; else show active saved location pin)
                val pinPt = when {
                  droppedPin != null -> GeoPoint(droppedPin!!.latitude, droppedPin!!.longitude)
                  activeSaved != null -> GeoPoint(activeSaved.latitude, activeSaved.longitude)
                  else -> null
                }
                if (pinPt != null) {
                  val existingPin = pinMarkerHolder[0]
                  if (existingPin != null) {
                    existingPin.position = pinPt
                  } else {
                    val marker = Marker(map).apply {
                      position = pinPt
                      icon = amberPinDrawable
                      setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                      infoWindow = null
                      setOnMarkerClickListener { _, _ -> true }
                    }
                    pinMarkerHolder[0] = marker
                    map.overlays.add(marker)
                  }
                } else {
                  pinMarkerHolder[0]?.let {
                    map.overlays.remove(it)
                    pinMarkerHolder[0] = null
                  }
                }

                // Initial centering only once (free pan/zoom afterwards!)
                if (!hasCenteredInitially) {
                  val initialPt = when {
                    activeSaved != null -> GeoPoint(activeSaved.latitude, activeSaved.longitude)
                    live.hasFix -> GeoPoint(live.latitude, live.longitude)
                    live.latitude != 0.0 || live.longitude != 0.0 -> GeoPoint(live.latitude, live.longitude)
                    else -> null
                  }
                  if (initialPt != null) {
                    hasCenteredInitially = true
                    map.controller.setCenter(initialPt)
                  }
                }

                // Explicit camera animation (search result or "My Location" FAB)
                val target = animateTargetPoint
                if (target != null && lastHandledAnimateSeq != animateTargetSeq) {
                  lastHandledAnimateSeq = animateTargetSeq
                  map.controller.animateTo(target)
                }

                map.invalidate()
              },
              modifier = Modifier.fillMaxSize(),
            )

            // Subtle top-left hint badge
            Surface(
              color = Color.Black.copy(alpha = 0.62f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.LocationOn,
                  contentDescription = null,
                  tint = StampAmber,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = if (droppedPin == null) "Tap anywhere to drop pin" else "Tap again to move pin",
                  color = Color.White,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
            }

            // Small amber "My Location" FAB inside map corner
            SmallFloatingActionButton(
              onClick = {
                if (live.hasFix) {
                  animateTargetPoint = GeoPoint(live.latitude, live.longitude)
                  animateTargetSeq++
                } else {
                  viewModel.locationManager.refreshOnce()
                  message = "Refreshing live GPS…"
                }
              },
              containerColor = StampAmber,
              contentColor = StampAmberOn,
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(40.dp),
            ) {
              Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = "Jump to live GPS",
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Selected Pin Card right below the map
      val pin = droppedPin
      if (pin != null) {
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = BorderStroke(1.5.dp, StampAmber),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = StampAmber,
                    modifier = Modifier.size(22.dp),
                  )
                  Column {
                    Text(
                      text = if (pin.isGeocoding) "Looking up address…" else pin.shortTitle,
                      fontWeight = FontWeight.Bold,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = CoordinateConverter.formatCoordinates(
                        pin.latitude,
                        pin.longitude,
                        settings.stampConfig.coordinateFormat,
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      color = StampAmber,
                    )
                  }
                }
                IconButton(
                  onClick = { droppedPin = null },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear pin",
                    modifier = Modifier.size(18.dp),
                  )
                }
              }

              if (pin.isGeocoding) {
                LinearProgressIndicator(
                  color = StampAmber,
                  modifier = Modifier.fillMaxWidth(),
                )
              } else {
                Text(
                  text = pin.fullAddress,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    val quickPin = SavedLocation(
                      id = QUICK_PIN_ID,
                      title = pin.shortTitle,
                      line1Address = pin.line1.ifBlank {
                        String.format(Locale.US, "%.5f, %.5f", pin.latitude, pin.longitude)
                      },
                      city = pin.city,
                      state = pin.state,
                      country = pin.country,
                      pincode = pin.pincode,
                      latitude = pin.latitude,
                      longitude = pin.longitude,
                      radiusMeters = 100,
                      enforceGeofence = false,
                      usePinCoordinates = true,
                    )
                    viewModel.settingsRepo.addOrUpdateLocation(quickPin)
                    viewModel.updateSettings { it.copy(selectedManualLocationId = QUICK_PIN_ID) }
                    message = "Stamp updated to pinned spot: ${quickPin.title}"
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = StampAmber,
                    contentColor = StampAmberOn,
                  ),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Use on Stamp", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                  onClick = {
                    saveSpotName = pin.shortTitle
                    saveSpotEnforceGeofence = false
                    saveSpotRadius = 100
                    saveSpotActivateNow = true
                    showSaveSpotDialog = true
                  },
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Default.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Save Spot")
                }
              }
            }
          }
        }
      }

      // 3. Clear "Currently Showing on Stamp" card
      item {
        val isAutoSelected = settings.selectedManualLocationId == null || activeSaved == null
        Text(
          text = "Currently Showing on Stamp",
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleSmall,
          modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(6.dp))

        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isAutoSelected) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHigh
            },
          ),
          border = BorderStroke(1.5.dp, StampAmber),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (isAutoSelected) Icons.Default.GpsFixed else Icons.Default.LocationOn,
                contentDescription = null,
                tint = StampAmber,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (isAutoSelected) "Live GPS" else activeSaved.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                  )
                  Surface(
                    color = StampAmber.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = if (isAutoSelected) "AUTO" else if (activeSaved.id == QUICK_PIN_ID) "PINNED" else "SAVED",
                      color = StampAmber,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                val activeAddr = if (isAutoSelected) {
                  live.fullAddress
                } else {
                  listOf(activeSaved.line1Address, activeSaved.city, activeSaved.state, activeSaved.pincode, activeSaved.country)
                    .filter { it.isNotBlank() }.joinToString(", ")
                }
                Text(
                  text = activeAddr,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                val activeLat = if (isAutoSelected) live.latitude else activeSaved.latitude
                val activeLng = if (isAutoSelected) live.longitude else activeSaved.longitude
                Text(
                  text = CoordinateConverter.formatCoordinates(activeLat, activeLng, settings.stampConfig.coordinateFormat),
                  style = MaterialTheme.typography.labelSmall,
                  color = StampAmber,
                )
              }
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Active on stamp",
                tint = StampAmber,
              )
            }

            if (!isAutoSelected) {
              OutlinedButton(
                onClick = {
                  viewModel.updateSettings { it.copy(selectedManualLocationId = null) }
                  message = "Switched back to Live GPS"
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(
                  imageVector = Icons.Default.MyLocation,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Switch back to Live GPS")
              }
            }
          }
        }
      }

      // 4. Saved Locations list
      item {
        Text(
          text = "Saved Addresses (${selectableList.size})",
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleSmall,
          modifier = Modifier.padding(top = 6.dp),
        )
        if (selectableList.isEmpty()) {
          Spacer(Modifier.height(4.dp))
          Text(
            "No saved addresses yet. Drop a pin on the map and tap Save Spot, or tap + to add one manually.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(selectableList, key = { it.id }) { loc ->
        val selected = settings.selectedManualLocationId == loc.id
        val distMeters = if (live.hasFix) {
          CoordinateConverter.distanceMeters(live.latitude, live.longitude, loc.latitude, loc.longitude)
        } else null
        SavedLocationCard(
          loc = loc,
          formattedCoords = CoordinateConverter.formatCoordinates(
            loc.latitude,
            loc.longitude,
            settings.stampConfig.coordinateFormat,
          ),
          distanceMeters = distMeters,
          selectable = true,
          selected = selected,
          onSelect = {
            viewModel.updateSettings { it.copy(selectedManualLocationId = loc.id) }
            message = "Active on stamp: ${loc.title}"
          },
          onEdit = { onEditManualLocation(loc) },
          onDelete = { viewModel.settingsRepo.deleteLocation(loc.id) },
        )
      }

      if (lockedOutRangeList.isNotEmpty()) {
        item {
          Text(
            text = "Geofence Locked — Out of Range (${lockedOutRangeList.size})",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 6.dp),
          )
          Text(
            "Move within the saved radius (or edit & turn off Geofence Lock) to apply.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        items(lockedOutRangeList, key = { it.id }) { loc ->
          val distMeters = if (live.hasFix) {
            CoordinateConverter.distanceMeters(live.latitude, live.longitude, loc.latitude, loc.longitude)
          } else null
          SavedLocationCard(
            loc = loc,
            formattedCoords = CoordinateConverter.formatCoordinates(
              loc.latitude,
              loc.longitude,
              settings.stampConfig.coordinateFormat,
            ),
            distanceMeters = distMeters,
            selectable = false,
            selected = false,
            onSelect = { message = "Out of range — move within ${loc.radiusMeters}m or disable geofence lock" },
            onEdit = { onEditManualLocation(loc) },
            onDelete = { viewModel.settingsRepo.deleteLocation(loc.id) },
          )
        }
      }

      // 5. Offline Map Cache (compact footer card BELOW Saved Locations)
      item {
        val dlLat = droppedPin?.latitude ?: activeSaved?.latitude ?: live.latitude
        val dlLng = droppedPin?.longitude ?: activeSaved?.longitude ?: live.longitude
        val hasTarget = dlLat != 0.0 || dlLng != 0.0
        Spacer(Modifier.height(4.dp))
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Offline Map Cache", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                  text = if (isDownloadingMap) {
                    "Downloading tiles ($mapDownloadProgress / $mapDownloadTotal)…"
                  } else {
                    "$cachedTileCount tiles cached • Pre-fetch zooms 14–16"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              FilledTonalButton(
                enabled = hasTarget && !isDownloadingMap,
                onClick = {
                  isDownloadingMap = true
                  mapDownloadProgress = 0
                  mapDownloadTotal = 0
                  scope.launch {
                    val res = MiniMapFetcher.downloadRegionOffline(
                      context = context,
                      lat = dlLat,
                      lng = dlLng,
                      style = settings.stampConfig.mapStyle,
                      zooms = 14..16,
                      radiusTiles = 2,
                    ) { done, total ->
                      mapDownloadProgress = done
                      mapDownloadTotal = total
                    }
                    isDownloadingMap = false
                    cachedTileCount = MiniMapFetcher.countCachedTiles(context)
                    message = "Offline map ready: ${res.downloaded} saved, ${res.skipped} cached" +
                      if (res.failed > 0) ", ${res.failed} failed" else ""
                  }
                },
              ) {
                Icon(Icons.Default.Download, contentDescription = "Download area offline", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isDownloadingMap) "Saving…" else "Download Area", fontSize = 12.sp)
              }
            }
            if (isDownloadingMap && mapDownloadTotal > 0) {
              LinearProgressIndicator(
                progress = { (mapDownloadProgress.toFloat() / mapDownloadTotal).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      // Extra bottom padding so the FAB never overlaps the footer card
      item { Spacer(Modifier.height(76.dp)) }
    }
  }
}

@Composable
private fun SavedLocationCard(
  loc: SavedLocation,
  formattedCoords: String,
  distanceMeters: Float?,
  selectable: Boolean,
  selected: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        selectable -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
      },
    ),
    border = if (selected) BorderStroke(1.5.dp, StampAmber) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onSelect),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = loc.title,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (selected) {
            Surface(
              color = StampAmber.copy(alpha = 0.2f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "Active on Stamp",
                color = StampAmber,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          } else {
            val distText = distanceMeters?.let { d ->
              if (d < 1000f) "${d.toInt()}m away" else String.format(Locale.US, "%.1fkm away", d / 1000f)
            }
            val badge = when {
              !loc.enforceGeofence -> distText ?: "Saved"
              selectable -> "IN RANGE (${loc.radiusMeters}m)"
              else -> "LOCKED (${loc.radiusMeters}m)"
            }
            Text(
              text = badge,
              color = when {
                selectable -> Color(0xFF10B981)
                else -> Color(0xFFEF4444)
              },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        val fullLine = listOf(loc.line1Address, loc.city, loc.state, loc.pincode, loc.country)
          .filter { it.isNotBlank() }.joinToString(", ")
        Text(
          text = fullLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formattedCoords,
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) StampAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        )
      }
      if (selected) {
        Icon(
          Icons.Default.CheckCircle,
          contentDescription = "Active on stamp",
          tint = StampAmber,
          modifier = Modifier.padding(horizontal = 2.dp),
        )
      }
      IconButton(onClick = onEdit) {
        Icon(Icons.Default.Edit, contentDescription = "Edit")
      }
      IconButton(onClick = onDelete) {
        Icon(Icons.Default.Delete, contentDescription = "Delete")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLocationScreen(
  viewModel: MainViewModel,
  existingLocation: SavedLocation? = null,
  onBack: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val live by viewModel.liveLocation.collectAsState()

  var lat by remember {
    mutableDoubleStateOf(existingLocation?.latitude ?: if (live.hasFix) live.latitude else 28.6139)
  }
  var lng by remember {
    mutableDoubleStateOf(existingLocation?.longitude ?: if (live.hasFix) live.longitude else 77.2090)
  }
  var latText by remember { mutableStateOf(String.format(Locale.US, "%.6f", lat)) }
  var lngText by remember { mutableStateOf(String.format(Locale.US, "%.6f", lng)) }
  var recenterSeq by remember { mutableIntStateOf(1) }

  var searchQuery by remember { mutableStateOf("") }
  var title by remember { mutableStateOf(existingLocation?.title ?: "") }
  var line1 by remember { mutableStateOf(existingLocation?.line1Address ?: live.line1Address) }
  var city by remember { mutableStateOf(existingLocation?.city ?: live.city) }
  var state by remember { mutableStateOf(existingLocation?.state ?: live.state) }
  var country by remember { mutableStateOf(existingLocation?.country ?: live.country) }
  var pincode by remember { mutableStateOf(existingLocation?.pincode ?: live.pincode) }
  var radius by remember { mutableIntStateOf(existingLocation?.radiusMeters ?: 100) }
  var enforceGeofence by remember { mutableStateOf(existingLocation?.enforceGeofence ?: false) }
  var usePinCoordinates by remember { mutableStateOf(existingLocation?.usePinCoordinates ?: false) }

  fun reverseFill(targetLat: Double, targetLng: Double, recenter: Boolean = false) {
    lat = targetLat
    lng = targetLng
    latText = String.format(Locale.US, "%.6f", targetLat)
    lngText = String.format(Locale.US, "%.6f", targetLng)
    if (recenter) recenterSeq++
    scope.launch {
      val addr = viewModel.locationManager.reverseGeocode(targetLat, targetLng)
      if (addr != null) {
        line1 = addr.getAddressLine(0)?.substringBefore(",") ?: line1
        city = addr.locality ?: addr.subAdminArea ?: ""
        state = addr.adminArea ?: ""
        country = addr.countryName ?: ""
        pincode = addr.postalCode ?: ""
      }
    }
  }

  val latestReverseFill by rememberUpdatedState(::reverseFill)

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(if (existingLocation == null) "Add Manual Address" else "Edit Saved Address") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    val mapHolder = remember { arrayOfNulls<MapView>(1) }
    val markerHolder = remember { arrayOfNulls<Marker>(1) }
    var lastHandledRecenter by remember { mutableIntStateOf(0) }

    Column(
      modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Spacer(Modifier.height(2.dp))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text("Search area or place") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = {
          scope.launch {
            val list = viewModel.locationManager.forwardGeocode(searchQuery)
            list.firstOrNull()?.let { a -> reverseFill(a.latitude, a.longitude, recenter = true) }
          }
        }) {
          Icon(Icons.Default.Search, contentDescription = "Search")
        }
      }

      // Interactive map lives OUTSIDE LazyColumn so Compose never steals pan/tap/pin-drag touches.
      Card(modifier = Modifier.fillMaxWidth().height(235.dp)) {
        Box(modifier = Modifier.fillMaxSize()) {
          AndroidView(
            factory = { ctx ->
              Configuration.getInstance().userAgentValue = ctx.packageName
              val touchSlopPx = 56f * ctx.resources.displayMetrics.density
              val pinTipOffsetPx = 18f * ctx.resources.displayMetrics.density
              MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(16.0)
                setOnTouchListener { v, event ->
                  when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                      v.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                      v.parent?.requestDisallowInterceptTouchEvent(false)
                  }
                  false
                }
                overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                  override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    latestReverseFill(p.latitude, p.longitude, false)
                    return true
                  }
                  override fun longPressHelper(p: GeoPoint): Boolean {
                    latestReverseFill(p.latitude, p.longitude, false)
                    return true
                  }
                }))
                val marker = Marker(this).apply {
                  position = GeoPoint(lat, lng)
                  setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                  infoWindow = null
                  setOnMarkerClickListener { _, _ -> true }
                }
                markerHolder[0] = marker
                overlays.add(marker)

                // Topmost overlay catches direct pin dragging without requiring a hidden long-press.
                overlays.add(object : Overlay() {
                  private var draggingPin = false
                  private var movedBeyondTap = false
                  private var downX = 0f
                  private var downY = 0f
                  private val screenPt = Point()

                  override fun onTouchEvent(e: MotionEvent, mapView: MapView): Boolean {
                    val m = markerHolder[0] ?: return false
                    when (e.actionMasked) {
                      MotionEvent.ACTION_DOWN -> {
                        mapView.projection.toPixels(m.position, screenPt)
                        val dx = e.x - screenPt.x.toFloat()
                        val dy = e.y - (screenPt.y.toFloat() - pinTipOffsetPx)
                        if (hypot(dx, dy) <= touchSlopPx) {
                          draggingPin = true
                          movedBeyondTap = false
                          downX = e.x
                          downY = e.y
                          return true
                        }
                      }
                      MotionEvent.ACTION_MOVE -> {
                        if (draggingPin) {
                          if (!movedBeyondTap && hypot(e.x - downX, e.y - downY) > 10f) {
                            movedBeyondTap = true
                          }
                          if (movedBeyondTap) {
                            val gp = mapView.projection.fromPixels(e.x.toInt(), e.y.toInt())
                            m.position = GeoPoint(gp.latitude, gp.longitude)
                            lat = gp.latitude
                            lng = gp.longitude
                            latText = String.format(Locale.US, "%.6f", gp.latitude)
                            lngText = String.format(Locale.US, "%.6f", gp.longitude)
                            mapView.invalidate()
                          }
                          return true
                        }
                      }
                      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (draggingPin) {
                          draggingPin = false
                          if (movedBeyondTap) {
                            val gp = mapView.projection.fromPixels(e.x.toInt(), e.y.toInt())
                            latestReverseFill(gp.latitude, gp.longitude, false)
                          }
                          return true
                        }
                      }
                    }
                    return false
                  }
                })
                mapHolder[0] = this
              }
            },
            update = { map ->
              val pt = GeoPoint(lat, lng)
              markerHolder[0]?.position = pt
              if (lastHandledRecenter != recenterSeq) {
                lastHandledRecenter = recenterSeq
                map.controller.setCenter(pt)
              }
              map.invalidate()
            },
            modifier = Modifier.fillMaxSize(),
          )

          Icon(
            imageVector = Icons.Default.CenterFocusStrong,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.45f),
            modifier = Modifier.align(Alignment.Center).size(22.dp),
          )

          FilledTonalButton(
            onClick = {
              val center = mapHolder[0]?.mapCenter
              if (center != null) {
                latestReverseFill(center.latitude, center.longitude, false)
              }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
          ) {
            Text("Pin Map Center", fontSize = 11.sp)
          }
        }
      }

      Text(
        "Tap map, drag pin directly, or click Pin Map Center • ${String.format(Locale.US, "%.6f, %.6f", lat, lng)}",
        style = MaterialTheme.typography.labelSmall,
      )

      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = latText,
            onValueChange = { latText = it },
            label = { Text("Lat") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = lngText,
            onValueChange = { lngText = it },
            label = { Text("Lng") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(onClick = {
            val newLat = latText.toDoubleOrNull()
            val newLng = lngText.toDoubleOrNull()
            if (newLat != null && newLng != null) {
              reverseFill(newLat, newLng, recenter = true)
            }
          }) {
            Text("Set")
          }
          IconButton(onClick = {
            if (live.hasFix) reverseFill(live.latitude, live.longitude, recenter = true)
          }) {
            Icon(Icons.Default.MyLocation, contentDescription = "Use Live GPS")
          }
        }
      }

      item {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Saved Name (e.g. Site Office, School, Home)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      item {
        OutlinedTextField(
          value = line1,
          onValueChange = { line1 = it },
          label = { Text("Address Line 1") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            label = { Text("City") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = state,
            onValueChange = { state = it },
            label = { Text("State") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = pincode,
            onValueChange = { pincode = it },
            label = { Text("Pincode") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = country,
            onValueChange = { country = it },
            label = { Text("Country") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Use saved pin coordinates on stamp", fontWeight = FontWeight.Medium)
            Text(
              "ON = stamp this pin's Lat/Lng; OFF = keep phone's live Lat/Lng with this address",
              style = MaterialTheme.typography.bodySmall,
            )
          }
          Switch(checked = usePinCoordinates, onCheckedChange = { usePinCoordinates = it })
        }
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Restrict to Geofence Radius only", fontWeight = FontWeight.Medium)
            Text(
              "OFF = selectable anytime from your saved list; ON = only selectable within radius",
              style = MaterialTheme.typography.bodySmall,
            )
          }
          Switch(checked = enforceGeofence, onCheckedChange = { enforceGeofence = it })
        }
      }
      if (enforceGeofence) {
        item {
          Text("Geofence Radius: ${radius}m", fontWeight = FontWeight.Medium)
          Slider(
            value = radius.toFloat(),
            onValueChange = { radius = it.toInt() },
            valueRange = 50f..1000f,
            steps = 18,
          )
        }
      }
      item {
        fun buildSaved() = SavedLocation(
          id = existingLocation?.id ?: UUID.randomUUID().toString(),
          title = title.ifBlank { city.ifBlank { "Saved Site" } },
          line1Address = line1,
          city = city,
          state = state,
          country = country,
          pincode = pincode,
          latitude = lat,
          longitude = lng,
          radiusMeters = radius,
          enforceGeofence = enforceGeofence,
          usePinCoordinates = usePinCoordinates,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              viewModel.settingsRepo.addOrUpdateLocation(buildSaved())
              onBack()
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("Save to List")
          }
          Button(
            onClick = {
              val savedItem = buildSaved()
              viewModel.settingsRepo.addOrUpdateLocation(savedItem)
              viewModel.updateSettings { it.copy(selectedManualLocationId = savedItem.id) }
              onBack()
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("Save & Use Now")
          }
        }
      }
    }
    }
  }
}
