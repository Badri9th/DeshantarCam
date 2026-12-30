package com.fieldcam.gpsmapcamera.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.fieldcam.gpsmapcamera.export.BeforeAfterPair
import com.fieldcam.gpsmapcamera.export.BeforeAfterReportConfig
import com.fieldcam.gpsmapcamera.export.PdfReportConfig
import com.fieldcam.gpsmapcamera.export.ReportGenerators
import com.fieldcam.gpsmapcamera.model.MediaItem
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val allMedia by viewModel.mediaItems.collectAsState()
  val photos = remember(allMedia) { allMedia.filter { !it.isVideo } }

  LaunchedEffect(Unit) {
    viewModel.refreshMedia()
  }

  var activeTab by remember { mutableStateOf("PDF") } // PDF, BEF_AFT, KMZ, CSV
  var isBusy by remember { mutableStateOf(false) }
  var statusMsg by remember { mutableStateOf<String?>(null) }

  // PDF Report State
  val selectedPdfIds = remember { mutableStateListOf<Long>() }
  var companyName by remember { mutableStateOf("") }
  var projectName by remember { mutableStateOf("") }
  var reportTitle by remember { mutableStateOf("Field Photo Report") }
  var reportBy by remember { mutableStateOf("") }
  var supervisor by remember { mutableStateOf("") }
  var remark by remember { mutableStateOf("") }
  var twoColumns by remember { mutableStateOf(false) }

  // Before / After State
  var baCompany by remember { mutableStateOf("") }
  var baTitle by remember { mutableStateOf("Before / After Comparison") }
  var baPreparedBy by remember { mutableStateOf("") }
  var baSummary by remember { mutableStateOf("") }
  var pendingBefore by remember { mutableStateOf<MediaItem?>(null) }
  var pendingAfter by remember { mutableStateOf<MediaItem?>(null) }
  var pairTitle by remember { mutableStateOf("Zone A") }
  var pairDesc by remember { mutableStateOf("") }
  val baPairs = remember { mutableStateListOf<BeforeAfterPair>() }

  // KML / KMZ State
  val selectedKmzIds = remember { mutableStateListOf<Long>() }
  var kmzTitle by remember { mutableStateOf("Survey Report") }
  var exportAsKmz by remember { mutableStateOf(true) }
  var includeRoute by remember { mutableStateOf(true) }
  var includeAddrTime by remember { mutableStateOf(true) }

  // CSV Survey Log State
  val selectedCsvIds = remember { mutableStateListOf<Long>() }
  var csvTitle by remember { mutableStateOf("Field Survey Log") }
  var csvGeotaggedOnly by remember { mutableStateOf(false) }
  var csvIncludeVideos by remember { mutableStateOf(true) }
  val csvPool = remember(allMedia, csvGeotaggedOnly, csvIncludeVideos) {
    allMedia.filter { item ->
      (csvIncludeVideos || !item.isVideo) &&
        (!csvGeotaggedOnly || (item.latitude != null && item.longitude != null))
    }
  }

  fun shareGeneratedFile(uri: Uri, mimeType: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title))
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Reports & Exports") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = activeTab == "PDF", onClick = { activeTab = "PDF" }, label = { Text("PDF Photo Report") })
          FilterChip(selected = activeTab == "BEF_AFT", onClick = { activeTab = "BEF_AFT" }, label = { Text("Before / After") })
          FilterChip(selected = activeTab == "KMZ", onClick = { activeTab = "KMZ" }, label = { Text("KML / KMZ") })
          FilterChip(selected = activeTab == "CSV", onClick = { activeTab = "CSV" }, label = { Text("CSV") })
        }
      }

      if (statusMsg != null) {
        item { Text(statusMsg ?: "", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium) }
      }
      if (isBusy) {
        item { CircularProgressIndicator() }
      }

      when (activeTab) {
        "PDF" -> {
          item {
            OutlinedTextField(reportTitle, { reportTitle = it }, label = { Text("Report Title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(companyName, { companyName = it }, label = { Text("Company / Organization") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(projectName, { projectName = it }, label = { Text("Project Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(reportBy, { reportBy = it }, label = { Text("Report By") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(supervisor, { supervisor = it }, label = { Text("Supervisor") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(remark, { remark = it }, label = { Text("Remark") }, modifier = Modifier.fillMaxWidth())
            ToggleRow("2 Photos Per Row Layout", twoColumns) { twoColumns = it }
          }

          item {
            Text("Select Photos (${selectedPdfIds.size}/${ReportGenerators.MAX_PDF_PHOTOS})", fontWeight = FontWeight.Bold)
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(top = 4.dp),
            ) {
              OutlinedButton(
                enabled = photos.isNotEmpty(),
                onClick = {
                  selectedPdfIds.clear()
                  selectedPdfIds.addAll(photos.take(ReportGenerators.MAX_PDF_PHOTOS).map { it.id })
                },
              ) { Text("Select Max (${minOf(photos.size, ReportGenerators.MAX_PDF_PHOTOS)})") }
              if (selectedPdfIds.isNotEmpty()) {
                OutlinedButton(onClick = { selectedPdfIds.clear() }) { Text("Clear") }
              }
            }
            if (photos.size > ReportGenerators.MAX_PDF_PHOTOS || selectedPdfIds.size >= ReportGenerators.MAX_PDF_PHOTOS) {
              Text(
                "Note: PDF reports are capped at ${ReportGenerators.MAX_PDF_PHOTOS} photos (${photos.size} available). Use the CSV tab for unlimited survey logs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
            PhotoPickerStrip(
              photos = photos,
              isSelected = { it.id in selectedPdfIds },
              onToggle = { item ->
                if (item.id in selectedPdfIds) selectedPdfIds.remove(item.id)
                else if (selectedPdfIds.size < ReportGenerators.MAX_PDF_PHOTOS) selectedPdfIds.add(item.id)
              },
            )
          }

          item {
            Button(
              enabled = !isBusy && selectedPdfIds.isNotEmpty(),
              onClick = {
                scope.launch {
                  isBusy = true
                  val chosen = photos.filter { it.id in selectedPdfIds }
                  val uri = viewModel.generatePhotoPdf(
                    chosen,
                    PdfReportConfig(companyName, projectName, reportTitle, reportBy, supervisor, remark, twoColumns),
                  )
                  isBusy = false
                  if (uri != null) {
                    statusMsg = "PDF report generated"
                    shareGeneratedFile(uri, "application/pdf", "Share PDF Report")
                  } else {
                    statusMsg = "Failed to generate PDF"
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Generate & Share PDF Report")
            }
          }
        }

        "BEF_AFT" -> {
          item {
            OutlinedTextField(baTitle, { baTitle = it }, label = { Text("Report Title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(baCompany, { baCompany = it }, label = { Text("Company Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(baPreparedBy, { baPreparedBy = it }, label = { Text("Prepared By") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(baSummary, { baSummary = it }, label = { Text("Summary (Optional)") }, modifier = Modifier.fillMaxWidth())
          }

          item {
            Card(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add Comparison Group", fontWeight = FontWeight.Bold)
                OutlinedTextField(pairTitle, { pairTitle = it }, label = { Text("Comparison Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pairDesc, { pairDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())

                Text("Pick BEFORE Photo:", style = MaterialTheme.typography.labelMedium)
                PhotoPickerStrip(photos, { pendingBefore?.id == it.id }) { pendingBefore = it }

                Text("Pick AFTER Photo:", style = MaterialTheme.typography.labelMedium)
                PhotoPickerStrip(photos, { pendingAfter?.id == it.id }) { pendingAfter = it }

                OutlinedButton(
                  enabled = pendingBefore != null && pendingAfter != null,
                  onClick = {
                    baPairs.add(BeforeAfterPair(pairTitle, pairDesc, pendingBefore!!, pendingAfter!!))
                    pendingBefore = null
                    pendingAfter = null
                    pairDesc = ""
                  },
                ) {
                  Icon(Icons.Default.Add, contentDescription = null)
                  Text(" Add Comparison Group (${baPairs.size})")
                }
              }
            }
          }

          item {
            Button(
              enabled = !isBusy && baPairs.isNotEmpty(),
              onClick = {
                scope.launch {
                  isBusy = true
                  val uri = viewModel.generateBeforeAfterPdf(
                    baPairs.toList(),
                    BeforeAfterReportConfig(baCompany, baTitle, baPreparedBy, baSummary),
                  )
                  isBusy = false
                  if (uri != null) {
                    statusMsg = "Before/After PDF generated"
                    shareGeneratedFile(uri, "application/pdf", "Share Before/After PDF")
                  } else {
                    statusMsg = "Failed to generate Before/After PDF"
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Generate Before / After PDF")
            }
          }
        }

        "KMZ" -> {
          val geotagged = photos.filter { it.latitude != null && it.longitude != null }
          item {
            OutlinedTextField(kmzTitle, { kmzTitle = it }, label = { Text("Report Title") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(selected = exportAsKmz, onClick = { exportAsKmz = true }, label = { Text("KMZ (Bundled Photos)") })
              FilterChip(selected = !exportAsKmz, onClick = { exportAsKmz = false }, label = { Text("KML (XML Pins)") })
            }
            ToggleRow("Include Route Line (Survey Path)", includeRoute) { includeRoute = it }
            ToggleRow("Include Address & Timestamp", includeAddrTime) { includeAddrTime = it }
          }

          item {
            Text(
              "Select Geotagged Photos (${selectedKmzIds.size}/${ReportGenerators.MAX_KML_ITEMS} • Available: ${geotagged.size})",
              fontWeight = FontWeight.Bold,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(top = 4.dp),
            ) {
              OutlinedButton(
                enabled = geotagged.isNotEmpty(),
                onClick = {
                  selectedKmzIds.clear()
                  selectedKmzIds.addAll(geotagged.take(ReportGenerators.MAX_KML_ITEMS).map { it.id })
                },
              ) { Text("Select Max (${minOf(geotagged.size, ReportGenerators.MAX_KML_ITEMS)})") }
              if (selectedKmzIds.isNotEmpty()) {
                OutlinedButton(onClick = { selectedKmzIds.clear() }) { Text("Clear") }
              }
            }
            if (geotagged.size > ReportGenerators.MAX_KML_ITEMS || selectedKmzIds.size >= ReportGenerators.MAX_KML_ITEMS) {
              Text(
                "Note: KML/KMZ exports are capped at ${ReportGenerators.MAX_KML_ITEMS} items (${geotagged.size} geotagged available). Use the CSV tab for unlimited records.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
            PhotoPickerStrip(
              photos = geotagged,
              isSelected = { it.id in selectedKmzIds },
              onToggle = { item ->
                if (item.id in selectedKmzIds) selectedKmzIds.remove(item.id)
                else if (selectedKmzIds.size < ReportGenerators.MAX_KML_ITEMS) selectedKmzIds.add(item.id)
              },
            )
          }

          item {
            Button(
              enabled = !isBusy && selectedKmzIds.isNotEmpty(),
              onClick = {
                scope.launch {
                  isBusy = true
                  val chosen = geotagged.filter { it.id in selectedKmzIds }
                  val uri = viewModel.exportKmlOrKmz(chosen, kmzTitle, exportAsKmz, includeRoute, includeAddrTime)
                  isBusy = false
                  if (uri != null) {
                    val mime = if (exportAsKmz) "application/vnd.google-earth.kmz" else "application/vnd.google-earth.kml+xml"
                    statusMsg = if (exportAsKmz) "KMZ exported" else "KML exported"
                    shareGeneratedFile(uri, mime, "Open / Share Geospatial Report")
                  } else {
                    statusMsg = "Export failed"
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(if (exportAsKmz) "Export & Share KMZ" else "Export & Share KML")
            }
          }
        }

        "CSV" -> {
          val selectedCsvItems = csvPool.filter { it.id in selectedCsvIds }
          item {
            OutlinedTextField(
              csvTitle,
              { csvTitle = it },
              label = { Text("CSV Report Title") },
              modifier = Modifier.fillMaxWidth(),
            )
            ToggleRow("Geotagged Items Only", csvGeotaggedOnly) { csvGeotaggedOnly = it }
            ToggleRow("Include Videos", csvIncludeVideos) { csvIncludeVideos = it }
            Card(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Excel / QGIS / ArcGIS Ready (Unlimited)", fontWeight = FontWeight.Bold)
                Text(
                  "UTF-8 with BOM and RFC-4180 escaping. Columns: Filename, Type, Timestamp, Latitude, Longitude, Altitude_m, UTM, MGRS, PlusCode, Address, GoogleMapsUrl, Folder, SizeBytes.",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          item {
            Text(
              if (selectedCsvItems.isEmpty()) "Optional Selection (Exporting all ${csvPool.size})"
              else "Selected Items (${selectedCsvItems.size}/${csvPool.size})",
              fontWeight = FontWeight.Bold,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(top = 4.dp),
            ) {
              OutlinedButton(
                enabled = csvPool.isNotEmpty(),
                onClick = {
                  selectedCsvIds.clear()
                  selectedCsvIds.addAll(csvPool.map { it.id })
                },
              ) { Text("Select All (${csvPool.size})") }
              if (selectedCsvIds.isNotEmpty()) {
                OutlinedButton(onClick = { selectedCsvIds.clear() }) { Text("Clear") }
              }
            }
            PhotoPickerStrip(
              photos = csvPool,
              isSelected = { it.id in selectedCsvIds },
              onToggle = { item ->
                if (item.id in selectedCsvIds) selectedCsvIds.remove(item.id)
                else selectedCsvIds.add(item.id)
              },
            )
          }

          item {
            val exportTarget = if (selectedCsvItems.isNotEmpty()) selectedCsvItems else csvPool
            Button(
              enabled = !isBusy && exportTarget.isNotEmpty(),
              onClick = {
                scope.launch {
                  isBusy = true
                  val uri = ReportGenerators.exportCsv(context, exportTarget, csvTitle)
                  isBusy = false
                  if (uri != null) {
                    statusMsg = "CSV exported (${exportTarget.size} records)"
                    shareGeneratedFile(uri, "text/csv", "Share CSV Survey Log")
                  } else {
                    statusMsg = "CSV export failed"
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                if (selectedCsvItems.isNotEmpty()) "Export Selected (${selectedCsvItems.size}) & Share CSV"
                else "Export All (${csvPool.size}) & Share CSV",
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun PhotoPickerStrip(
  photos: List<MediaItem>,
  isSelected: (MediaItem) -> Boolean,
  onToggle: (MediaItem) -> Unit,
) {
  if (photos.isEmpty()) {
    Text("No photos available yet. Capture geotagged photos first.", style = MaterialTheme.typography.bodySmall)
    return
  }
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
    items(photos, key = { "${it.isVideo}_${it.id}" }) { item ->
      val selected = isSelected(item)
      Box(
        modifier = Modifier
          .size(78.dp)
          .clip(RoundedCornerShape(8.dp))
          .border(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
            shape = RoundedCornerShape(8.dp),
          )
          .clickable { onToggle(item) },
      ) {
        Image(
          painter = rememberAsyncImagePainter(Uri.parse(item.uriString)),
          contentDescription = item.displayName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        if (item.isVideo) {
          Text(
            "VID",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(3.dp)
              .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
              .padding(horizontal = 4.dp, vertical = 1.dp),
          )
        }
        if (selected) {
          Icon(
            Icons.Default.CheckCircle,
            contentDescription = "Selected",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp),
          )
        }
      }
    }
  }
}
