package com.fieldcam.gpsmapcamera.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fieldcam.gpsmapcamera.model.CoordinateFormat
import com.fieldcam.gpsmapcamera.model.DistanceUnit
import com.fieldcam.gpsmapcamera.model.MapPosition
import com.fieldcam.gpsmapcamera.model.MapStyle
import com.fieldcam.gpsmapcamera.model.PressureUnit
import com.fieldcam.gpsmapcamera.model.StampFont
import com.fieldcam.gpsmapcamera.model.StampOrientation
import com.fieldcam.gpsmapcamera.model.StampPosition
import com.fieldcam.gpsmapcamera.model.StampSize
import com.fieldcam.gpsmapcamera.model.StampTemplateType
import com.fieldcam.gpsmapcamera.model.TempUnit
import com.fieldcam.gpsmapcamera.model.WindUnit
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import com.fieldcam.gpsmapcamera.ui.components.LiveStampOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateSelectionScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onCustomize: () -> Unit,
) {
  val settings by viewModel.settings.collectAsState()
  val liveLoc by viewModel.liveLocation.collectAsState()
  val resolvedLoc by viewModel.resolvedLocation.collectAsState()
  val weather by viewModel.weather.collectAsState()
  val sensors by viewModel.sensors.collectAsState()
  val mapBmp by viewModel.miniMapBitmap.collectAsState()

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = { Text("Stamp Templates", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onCustomize) {
            Icon(Icons.Default.Tune, contentDescription = "Customize", tint = MaterialTheme.colorScheme.primary)
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      items(StampTemplateType.entries) { tpl ->
        val selected = settings.stampConfig.template == tpl
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { viewModel.updateStampConfig { it.copy(template = tpl) } },
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(tpl.displayName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                  if (selected) {
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = MaterialTheme.colorScheme.primary,
                    ) {
                      Text(
                        "ACTIVE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Text(
                  tpl.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (selected) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                  }
                }
              }
            }

            // Crisp live stamp preview container
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A1017))
                .padding(vertical = 8.dp),
            ) {
              LiveStampOverlay(
                config = settings.stampConfig.copy(template = tpl),
                resolvedLoc = resolvedLoc,
                live = liveLoc,
                weather = weather,
                sensors = sensors,
                mapBitmap = mapBmp,
                isFrontCamera = false,
              )
            }

            if (selected) {
              Button(
                onClick = onCustomize,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Customize This Template", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

private enum class CustomizeTab(val label: String) {
  LAYOUT("Layout"),
  MAP("Map"),
  FIELDS("Fields"),
  STYLE("Style"),
  BRANDING("Branding"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateCustomizationScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val settings by viewModel.settings.collectAsState()
  val cfg = settings.stampConfig
  val liveLoc by viewModel.liveLocation.collectAsState()
  val resolvedLoc by viewModel.resolvedLocation.collectAsState()
  val weather by viewModel.weather.collectAsState()
  val sensors by viewModel.sensors.collectAsState()
  val mapBmp by viewModel.miniMapBitmap.collectAsState()

  var activeTab by remember { mutableStateOf(CustomizeTab.LAYOUT) }

  val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
    if (uri != null) {
      viewModel.updateStampConfig { it.copy(logoPath = uri.toString(), showLogo = true) }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = {
          Column {
            Text("Customize Stamp", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(cfg.template.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      // Pinned Live Stamp Preview
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF0A1017))
          .padding(vertical = 10.dp),
      ) {
        LiveStampOverlay(
          config = cfg,
          resolvedLoc = resolvedLoc,
          live = liveLoc,
          weather = weather,
          sensors = sensors,
          mapBitmap = mapBmp,
          isFrontCamera = false,
        )
      }

      // Sleek Pill Tab Bar (Layout • Map • Fields • Style • Branding)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CustomizeTab.entries.forEach { tab ->
          val selected = activeTab == tab
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
              .clickable { activeTab = tab }
              .padding(horizontal = 16.dp, vertical = 8.dp),
          ) {
            Text(
              text = tab.label,
              fontSize = 13.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Tabbed Content Area
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        when (activeTab) {
          CustomizeTab.LAYOUT -> {
            item {
              CustomizeCard("Position & Orientation") {
                Text("Stamp Position", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  StampPosition.entries.forEach { pos ->
                    FilterChip(
                      selected = cfg.position == pos,
                      onClick = { viewModel.updateStampConfig { it.copy(position = pos) } },
                      label = { Text(pos.label) },
                    )
                  }
                }
                Text("Orientation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  StampOrientation.entries.forEach { ori ->
                    FilterChip(
                      selected = cfg.orientation == ori,
                      onClick = { viewModel.updateStampConfig { it.copy(orientation = ori) } },
                      label = { Text(ori.label) },
                    )
                  }
                }
              }
            }
            item {
              var scaleText by remember { mutableStateOf(cfg.stampScalePercent.toString()) }
              LaunchedEffect(cfg.stampScalePercent) {
                if (scaleText.toIntOrNull() != cfg.stampScalePercent) scaleText = cfg.stampScalePercent.toString()
              }
              CustomizeCard("Overall Size") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  StampSize.entries.forEach { sz ->
                    val pct = (sz.scaleFactor * 100).toInt()
                    FilterChip(
                      selected = cfg.stampScalePercent == pct,
                      onClick = {
                        scaleText = pct.toString()
                        viewModel.updateStampConfig { it.copy(size = sz, stampScalePercent = pct) }
                      },
                      label = { Text("${sz.label} ($pct%)") },
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Slider(
                    value = cfg.stampScalePercent.coerceIn(50, 180).toFloat(),
                    onValueChange = { v ->
                      val pct = v.toInt().coerceIn(50, 180)
                      scaleText = pct.toString()
                      viewModel.updateStampConfig { it.copy(stampScalePercent = pct) }
                    },
                    valueRange = 50f..180f,
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = scaleText,
                    onValueChange = { raw ->
                      val digits = raw.filter { it.isDigit() }.take(3)
                      scaleText = digits
                      val parsed = digits.toIntOrNull()
                      if (parsed != null && parsed in 50..180) {
                        viewModel.updateStampConfig { it.copy(stampScalePercent = parsed) }
                      }
                    },
                    label = { Text("%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(76.dp),
                  )
                }
              }
            }
            item {
              CustomizeCard("Card Box & Spacing") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilterChip(
                    selected = cfg.stampWidthPercent == 100 && cfg.stampPaddingPercent == 100 && cfg.stampLineSpacingPercent == 100 && cfg.stampMarginPercent == 100,
                    onClick = {
                      viewModel.updateStampConfig {
                        it.copy(stampWidthPercent = 100, stampPaddingPercent = 100, stampLineSpacingPercent = 100, stampCornerPercent = 100, stampMarginPercent = 100)
                      }
                    },
                    label = { Text("Default") },
                  )
                  FilterChip(
                    selected = cfg.stampPaddingPercent <= 55 && cfg.stampLineSpacingPercent <= 75,
                    onClick = {
                      viewModel.updateStampConfig {
                        it.copy(stampWidthPercent = 100, stampPaddingPercent = 50, stampLineSpacingPercent = 70, stampCornerPercent = 75, stampMarginPercent = 40)
                      }
                    },
                    label = { Text("Compact") },
                  )
                  FilterChip(
                    selected = cfg.stampWidthPercent <= 80,
                    onClick = {
                      viewModel.updateStampConfig {
                        it.copy(stampWidthPercent = 78, stampPaddingPercent = 75, stampLineSpacingPercent = 85, stampCornerPercent = 110, stampMarginPercent = 70)
                      }
                    },
                    label = { Text("Narrow") },
                  )
                }
                LabeledSlider("Width", cfg.stampWidthPercent, 50f..100f) { v -> viewModel.updateStampConfig { it.copy(stampWidthPercent = v) } }
                LabeledSlider("Height / Padding", cfg.stampPaddingPercent, 30f..200f) { v -> viewModel.updateStampConfig { it.copy(stampPaddingPercent = v) } }
                LabeledSlider("Line Spacing", cfg.stampLineSpacingPercent, 50f..160f) { v -> viewModel.updateStampConfig { it.copy(stampLineSpacingPercent = v) } }
                LabeledSlider("Corner Radius", cfg.stampCornerPercent, 0f..200f) { v -> viewModel.updateStampConfig { it.copy(stampCornerPercent = v) } }
                LabeledSlider("Edge Margin", cfg.stampMarginPercent, 0f..150f) { v -> viewModel.updateStampConfig { it.copy(stampMarginPercent = v) } }
              }
            }
          }

          CustomizeTab.MAP -> {
            item {
              CustomizeCard("Mini Map") {
                ToggleRow("Show Map Thumbnail", cfg.showMap) { v -> viewModel.updateStampConfig { it.copy(showMap = v) } }
                Text("Map Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  MapStyle.entries.forEach { ms ->
                    FilterChip(
                      selected = cfg.mapStyle == ms,
                      onClick = { viewModel.updateStampConfig { it.copy(mapStyle = ms) } },
                      label = { Text(ms.label) },
                    )
                  }
                }
                Text("Map Position", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  MapPosition.entries.forEach { mp ->
                    FilterChip(
                      selected = cfg.mapPosition == mp,
                      onClick = { viewModel.updateStampConfig { it.copy(mapPosition = mp) } },
                      label = { Text("Map ${mp.label}") },
                    )
                  }
                }
              }
            }
            item {
              CustomizeCard("Coordinates") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  CoordinateFormat.entries.forEach { fmt ->
                    FilterChip(
                      selected = cfg.coordinateFormat == fmt,
                      onClick = { viewModel.updateStampConfig { it.copy(coordinateFormat = fmt) } },
                      label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }
              }
            }
          }

          CustomizeTab.FIELDS -> {
            item {
              CustomizeCard("Location & Address") {
                ToggleRow("Short Address", cfg.showShortAddress) { v -> viewModel.updateStampConfig { it.copy(showShortAddress = v) } }
                ToggleRow("Full Address", cfg.showFullAddress) { v -> viewModel.updateStampConfig { it.copy(showFullAddress = v) } }
                ToggleRow("Country Flag", cfg.showCountryFlag) { v -> viewModel.updateStampConfig { it.copy(showCountryFlag = v) } }
                ToggleRow("Latitude / Longitude", cfg.showLatLng) { v -> viewModel.updateStampConfig { it.copy(showLatLng = v) } }
                ToggleRow("Plus Code", cfg.showPlusCode) { v -> viewModel.updateStampConfig { it.copy(showPlusCode = v) } }
              }
            }
            item {
              CustomizeCard("Time & Weather") {
                ToggleRow("Date & Time", cfg.showDateTime) { v -> viewModel.updateStampConfig { it.copy(showDateTime = v) } }
                ToggleRow("24-Hour Format", cfg.use24Hour) { v -> viewModel.updateStampConfig { it.copy(use24Hour = v) } }
                ToggleRow("Time Zone", cfg.showTimezone) { v -> viewModel.updateStampConfig { it.copy(showTimezone = v) } }
                ToggleRow("Temperature / Weather", cfg.showWeather) { v -> viewModel.updateStampConfig { it.copy(showWeather = v) } }
                ToggleRow("Humidity", cfg.showHumidity) { v -> viewModel.updateStampConfig { it.copy(showHumidity = v) } }
                ToggleRow("Wind Speed", cfg.showWind) { v -> viewModel.updateStampConfig { it.copy(showWind = v) } }
                ToggleRow("Atmospheric Pressure", cfg.showPressure) { v -> viewModel.updateStampConfig { it.copy(showPressure = v) } }
                ToggleRow("Air Quality Index (AQI)", cfg.showAqi) { v -> viewModel.updateStampConfig { it.copy(showAqi = v) } }
              }
            }
            item {
              CustomizeCard("Sensors & Telemetry") {
                ToggleRow("Altitude", cfg.showAltitude) { v -> viewModel.updateStampConfig { it.copy(showAltitude = v) } }
                ToggleRow("GPS Accuracy", cfg.showAccuracy) { v -> viewModel.updateStampConfig { it.copy(showAccuracy = v) } }
                ToggleRow("GNSS Satellites", cfg.showSatellites) { v -> viewModel.updateStampConfig { it.copy(showSatellites = v) } }
                ToggleRow("GPS Speed", cfg.showSpeed) { v -> viewModel.updateStampConfig { it.copy(showSpeed = v) } }
                ToggleRow("GPS Bearing", cfg.showBearing) { v -> viewModel.updateStampConfig { it.copy(showBearing = v) } }
                ToggleRow("Compass", cfg.showCompass) { v -> viewModel.updateStampConfig { it.copy(showCompass = v) } }
                ToggleRow("Azimuth / Bearing", cfg.showAzimuth) { v -> viewModel.updateStampConfig { it.copy(showAzimuth = v) } }
                ToggleRow("Magnetic Field (µT)", cfg.showMagneticField) { v -> viewModel.updateStampConfig { it.copy(showMagneticField = v) } }
                ToggleRow("Sound Level (dB)", cfg.showSoundLevel) { v -> viewModel.updateStampConfig { it.copy(showSoundLevel = v) } }
              }
            }
            item {
              CustomizeCard("Details & Meta") {
                ToggleRow("Note / Hashtag", cfg.showNote) { v -> viewModel.updateStampConfig { it.copy(showNote = v) } }
                ToggleRow("Person Name", cfg.showPersonName) { v -> viewModel.updateStampConfig { it.copy(showPersonName = v) } }
                ToggleRow("Contact Number", cfg.showContactNumber) { v -> viewModel.updateStampConfig { it.copy(showContactNumber = v) } }
                ToggleRow("Sequence Number", cfg.showSequenceNumber) { v -> viewModel.updateStampConfig { it.copy(showSequenceNumber = v) } }
                ToggleRow("Camera Indicator", cfg.showCameraIndicator) { v -> viewModel.updateStampConfig { it.copy(showCameraIndicator = v) } }
                ToggleRow("Reporting Tag", cfg.showReportingTag) { v -> viewModel.updateStampConfig { it.copy(showReportingTag = v) } }
              }
            }
          }

          CustomizeTab.STYLE -> {
            item {
              CustomizeCard("Typography") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  StampFont.entries.forEach { f ->
                    FilterChip(
                      selected = cfg.font == f,
                      onClick = { viewModel.updateStampConfig { it.copy(font = f) } },
                      label = { Text(f.label) },
                    )
                  }
                }
              }
            }
            item {
              CustomizeCard("Background Color & Opacity") {
                val bgColors = listOf(0xCC111827L, 0xCC000000L, 0x990F172AL, 0xCC0C4A6EL, 0xCC064E3BL, 0xCCFFFFFFL)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  bgColors.forEach { c ->
                    val isSelected = (cfg.bgColorArgb and 0x00FFFFFFL) == (c and 0x00FFFFFFL)
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(c.toInt()))
                        .border(
                          width = if (isSelected) 3.dp else 1.dp,
                          color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                          shape = CircleShape,
                        )
                        .clickable {
                          val alphaBits = cfg.bgColorArgb and 0xFF000000L
                          val merged = alphaBits or (c and 0x00FFFFFFL)
                          val autoText = if ((c and 0x00FFFFFFL) == 0x00FFFFFFL) 0xFF0F172AL else 0xFFFFFFFFL
                          viewModel.updateStampConfig { it.copy(bgColorArgb = merged, textColorArgb = autoText) }
                        },
                    )
                  }
                }
                LabeledSlider("Opacity", cfg.bgAlphaPercent, 0f..100f) { v ->
                  val alphaByte = ((v * 255) / 100).toLong()
                  val nextBg = (alphaByte shl 24) or (cfg.bgColorArgb and 0x00FFFFFFL)
                  viewModel.updateStampConfig { it.copy(bgColorArgb = nextBg) }
                }
              }
            }
            item {
              CustomizeCard("Date Format & Units") {
                val datePresets = listOf("dd/MM/yyyy hh:mm a", "yyyy-MM-dd HH:mm:ss", "EEE, dd MMM yyyy hh:mm a", "MM/dd/yyyy hh:mm a")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  datePresets.forEach { pat ->
                    FilterChip(
                      selected = cfg.dateFormatPattern == pat,
                      onClick = { viewModel.updateStampConfig { it.copy(dateFormatPattern = pat) } },
                      label = { Text(pat, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  TempUnit.entries.forEach { u -> FilterChip(selected = cfg.tempUnit == u, onClick = { viewModel.updateStampConfig { it.copy(tempUnit = u) } }, label = { Text(u.symbol) }) }
                  DistanceUnit.entries.forEach { u -> FilterChip(selected = cfg.distanceUnit == u, onClick = { viewModel.updateStampConfig { it.copy(distanceUnit = u) } }, label = { Text(u.label) }) }
                  WindUnit.entries.forEach { u -> FilterChip(selected = cfg.windUnit == u, onClick = { viewModel.updateStampConfig { it.copy(windUnit = u) } }, label = { Text(u.label) }) }
                  PressureUnit.entries.forEach { u -> FilterChip(selected = cfg.pressureUnit == u, onClick = { viewModel.updateStampConfig { it.copy(pressureUnit = u) } }, label = { Text(u.label) }) }
                }
              }
            }
          }

          CustomizeTab.BRANDING -> {
            item {
              var note by remember(cfg.noteText) { mutableStateOf(cfg.noteText) }
              var person by remember(cfg.personName) { mutableStateOf(cfg.personName) }
              var contact by remember(cfg.contactNumber) { mutableStateOf(cfg.contactNumber) }
              var tag by remember(cfg.reportingTag) { mutableStateOf(cfg.reportingTag) }
              var textLogo by remember(cfg.textLogoTitle) { mutableStateOf(cfg.textLogoTitle) }

              CustomizeCard("Logo & Watermark") {
                ToggleRow("Show Brand Logo", cfg.showLogo) { v -> viewModel.updateStampConfig { it.copy(showLogo = v) } }
                ToggleRow("DeshantarCam Watermark", cfg.showWatermark) { v -> viewModel.updateStampConfig { it.copy(showWatermark = v) } }
                OutlinedTextField(
                  value = textLogo,
                  onValueChange = {
                    textLogo = it
                    viewModel.updateStampConfig { s -> s.copy(textLogoTitle = it, showLogo = it.isNotBlank() || s.logoPath.isNotBlank()) }
                  },
                  label = { Text("Text Logo (e.g. ACME)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Logo")
                  }
                  if (cfg.logoPath.isNotBlank()) {
                    OutlinedButton(onClick = { viewModel.updateStampConfig { it.copy(logoPath = "") } }) {
                      Text("Clear")
                    }
                  }
                }
              }

              Spacer(Modifier.height(14.dp))

              CustomizeCard("Custom Stamp Text") {
                OutlinedTextField(value = note, onValueChange = { note = it; viewModel.updateStampConfig { s -> s.copy(noteText = it) } }, label = { Text("Note / Hashtag") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = person, onValueChange = { person = it; viewModel.updateStampConfig { s -> s.copy(personName = it) } }, label = { Text("Person Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it; viewModel.updateStampConfig { s -> s.copy(contactNumber = it) } }, label = { Text("Contact Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tag, onValueChange = { tag = it; viewModel.updateStampConfig { s -> s.copy(reportingTag = it) } }, label = { Text("Reporting Tag Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              }
            }
          }
        }

        item { Spacer(Modifier.height(28.dp)) }
      }
    }
  }
}

@Composable
private fun CustomizeCard(
  title: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = MaterialTheme.colorScheme.primary,
      )
      content()
    }
  }
}

@Composable
private fun LabeledSlider(
  label: String,
  valuePercent: Int,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Int) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("$valuePercent%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
    Slider(
      value = valuePercent.toFloat().coerceIn(range.start, range.endInclusive),
      onValueChange = { v -> onValueChange(v.toInt().coerceIn(range.start.toInt(), range.endInclusive.toInt())) },
      valueRange = range,
    )
  }
}

@Composable
fun SectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 8.dp),
  )
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
