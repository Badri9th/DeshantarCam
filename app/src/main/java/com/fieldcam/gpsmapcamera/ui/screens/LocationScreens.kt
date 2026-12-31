package com.fieldcam.gpsmapcamera.ui.screens

import android.graphics.Point
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fieldcam.gpsmapcamera.data.CoordinateConverter
import com.fieldcam.gpsmapcamera.model.SavedLocation
import com.fieldcam.gpsmapcamera.stamp.MiniMapFetcher
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import kotlin.math.hypot
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onAddManualLocation: () -> Unit,
  onEditManualLocation: (SavedLocation) -> Unit,
) {
  val context = LocalContext.current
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
        title = { Text("Map Data & Locations") },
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
      FloatingActionButton(onClick = onAddManualLocation) {
        Icon(Icons.Default.Add, contentDescription = "Add Manual Location")
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (message != null) {
        item {
          Text(message ?: "", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
        }
      }

      item {
        var hasCenteredInitially by remember { mutableStateOf(false) }
        var recenterOnLiveSeq by remember { mutableIntStateOf(0) }
        var lastHandledRecenterSeq by remember { mutableIntStateOf(0) }

        Card(modifier = Modifier.fillMaxWidth().height(210.dp)) {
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
                }
              },
              update = { map ->
                if (live.hasFix) {
                  val pt = GeoPoint(live.latitude, live.longitude)
                  val existingMarker = map.overlays.firstOrNull { it is Marker } as? Marker
                  if (existingMarker != null) {
                    existingMarker.position = pt
                    existingMarker.title = live.shortAddress.ifBlank { "Current GPS" }
                  } else {
                    val marker = Marker(map).apply {
                      position = pt
                      title = live.shortAddress.ifBlank { "Current GPS" }
                      setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(marker)
                  }
                  if (!hasCenteredInitially) {
                    hasCenteredInitially = true
                    lastHandledRecenterSeq = recenterOnLiveSeq
                    map.controller.setCenter(pt)
                  } else if (lastHandledRecenterSeq != recenterOnLiveSeq) {
                    lastHandledRecenterSeq = recenterOnLiveSeq
                    map.controller.animateTo(pt)
                  }
                  map.invalidate()
                }
              },
              modifier = Modifier.fillMaxSize(),
            )

            SmallFloatingActionButton(
              onClick = {
                if (live.hasFix) {
                  recenterOnLiveSeq++
                } else {
                  viewModel.locationManager.refreshOnce()
                }
              },
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
              contentColor = if (live.hasFix) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(40.dp),
            ) {
              Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = "Center on live GPS",
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      item {
        val activeSaved = saved.firstOrNull { it.id == settings.selectedManualLocationId }
        val dlLat = activeSaved?.latitude ?: live.latitude
        val dlLng = activeSaved?.longitude ?: live.longitude
        val hasTarget = dlLat != 0.0 || dlLng != 0.0
        Card(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Offline Map Cache", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                Text(if (isDownloadingMap) "Saving…" else "Download Area")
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

      item {
        val isAutoSelected = settings.selectedManualLocationId == null
        Card(
          colors = CardDefaults.cardColors(
            containerColor = if (isAutoSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.updateSettings { it.copy(selectedManualLocationId = null) } },
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Detected GPS Address (Live)", fontWeight = FontWeight.Bold)
              Text(live.fullAddress, style = MaterialTheme.typography.bodySmall)
              Text(
                CoordinateConverter.formatCoordinates(live.latitude, live.longitude, settings.stampConfig.coordinateFormat),
                style = MaterialTheme.typography.labelSmall,
              )
            }
            if (isAutoSelected) {
              Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      item {
        Text("Saved Manual Address List (${selectableList.size})", fontWeight = FontWeight.Bold)
        if (selectableList.isEmpty()) {
          Text(
            "No saved addresses yet. Tap + to save a manual address list so you can reuse any address anytime.",
            style = MaterialTheme.typography.bodySmall,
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
          distanceMeters = distMeters,
          selectable = true,
          selected = selected,
          onSelect = {
            viewModel.updateSettings { it.copy(selectedManualLocationId = loc.id) }
            message = "Active stamp address: ${loc.title}"
          },
          onEdit = { onEditManualLocation(loc) },
          onDelete = { viewModel.settingsRepo.deleteLocation(loc.id) },
        )
      }

      if (lockedOutRangeList.isNotEmpty()) {
        item {
          Text("Geofence Locked — Out of Range (${lockedOutRangeList.size})", fontWeight = FontWeight.Bold)
          Text(
            "Move within the saved radius (or edit & turn off Geofence Lock) to apply.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
        items(lockedOutRangeList, key = { it.id }) { loc ->
          val distMeters = if (live.hasFix) {
            CoordinateConverter.distanceMeters(live.latitude, live.longitude, loc.latitude, loc.longitude)
          } else null
          SavedLocationCard(
            loc = loc,
            distanceMeters = distMeters,
            selectable = false,
            selected = false,
            onSelect = { message = "Out of range — move within ${loc.radiusMeters}m or disable geofence lock" },
            onEdit = { onEditManualLocation(loc) },
            onDelete = { viewModel.settingsRepo.deleteLocation(loc.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun SavedLocationCard(
  loc: SavedLocation,
  distanceMeters: Float?,
  selectable: Boolean,
  selected: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(
      containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        selectable -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
      },
    ),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
  ) {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(loc.title, fontWeight = FontWeight.Bold)
          Spacer(Modifier.width(8.dp))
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
              selected || selectable -> Color(0xFF10B981)
              else -> Color(0xFFEF4444)
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        val fullLine = listOf(loc.line1Address, loc.city, loc.state, loc.pincode, loc.country)
          .filter { it.isNotBlank() }.joinToString(", ")
        Text(fullLine, style = MaterialTheme.typography.bodySmall)
      }
      if (selected) {
        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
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
