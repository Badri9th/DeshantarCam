package com.fieldcam.gpsmapcamera.ui.screens

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fieldcam.gpsmapcamera.data.CoordinateConverter
import com.fieldcam.gpsmapcamera.data.MediaRepository
import com.fieldcam.gpsmapcamera.model.CoordinateFormat
import com.fieldcam.gpsmapcamera.model.MediaItem
import com.fieldcam.gpsmapcamera.model.ResolvedStampLocation
import com.fieldcam.gpsmapcamera.model.StampPosition
import com.fieldcam.gpsmapcamera.model.StampTemplateType
import com.fieldcam.gpsmapcamera.stamp.StampBitmapRenderer
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.pow
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class GroupMode(val label: String) {
  DATE("By Date"),
  MONTH("By Month"),
  YEAR("By Year"),
  NONE("No Grouping"),
}

private enum class SortMode(val label: String) {
  NEWEST("Newest"),
  OLDEST("Oldest"),
  LARGEST("Largest"),
  SMALLEST("Smallest"),
  NAME_AZ("Name A–Z"),
}

private enum class GpsFilter(val label: String) {
  ALL("All"),
  WITH_GPS("GPS Tagged"),
  NO_GPS("No GPS"),
}

private enum class OrientationFilter(val label: String) {
  ALL("All"),
  PORTRAIT("Portrait"),
  LANDSCAPE("Landscape"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onOpenViewer: (MediaItem) -> Unit,
  onOpenPhotoMap: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val items by viewModel.mediaItems.collectAsState()
  var filterType by remember { mutableStateOf("ALL") } // ALL, PHOTOS, VIDEOS, ORIGINALS
  var selectedFolder by remember { mutableStateOf("ALL") }
  var selectedYear by remember { mutableStateOf("ALL") }
  var sortMode by remember { mutableStateOf(SortMode.NEWEST) }
  var groupMode by remember { mutableStateOf(GroupMode.DATE) }
  var gpsFilter by remember { mutableStateOf(GpsFilter.ALL) }
  var orientationFilter by remember { mutableStateOf(OrientationFilter.ALL) }
  var gridColumns by remember { mutableIntStateOf(3) }
  var showSortFilterSheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var pendingConsentItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
  var searchQuery by remember { mutableStateOf("") }
  var fromDateMs by remember { mutableStateOf<Long?>(null) }
  var toDateMs by remember { mutableStateOf<Long?>(null) }
  var showSearchPanel by remember { mutableStateOf(false) }

  var selectionMode by remember { mutableStateOf(false) }
  val selectedKeys = remember { mutableStateListOf<String>() }

  val deleteConsentLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    val approved = result.resultCode == Activity.RESULT_OK
    viewModel.finishConsentDelete(pendingConsentItems, approved)
    pendingConsentItems = emptyList()
    if (approved) {
      selectedKeys.clear()
      selectionMode = false
    }
  }

  fun itemKey(item: MediaItem) = "${item.isVideo}_${item.id}"

  LaunchedEffect(Unit) {
    viewModel.refreshMedia()
  }

  val yearFmt = remember { SimpleDateFormat("yyyy", Locale.getDefault()) }
  val monthFmt = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
  val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

  val folders = remember(items) { listOf("ALL") + items.map { it.folderName }.distinct() }
  val years = remember(items) {
    listOf("ALL") + items.map { yearFmt.format(Date(it.dateAddedSec * 1000L)) }.distinct().sortedDescending()
  }

  val hasActiveFilters = filterType != "ALL" ||
    selectedFolder != "ALL" ||
    selectedYear != "ALL" ||
    sortMode != SortMode.NEWEST ||
    groupMode != GroupMode.DATE ||
    gpsFilter != GpsFilter.ALL ||
    orientationFilter != OrientationFilter.ALL

  val filtered = remember(
    items,
    filterType,
    selectedFolder,
    selectedYear,
    sortMode,
    gpsFilter,
    orientationFilter,
    searchQuery,
    fromDateMs,
    toDateMs,
  ) {
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    val base = items.filter { item ->
      val typeOk = when (filterType) {
        "PHOTOS" -> !item.isVideo
        "VIDEOS" -> item.isVideo
        "ORIGINALS" -> item.displayName.contains("_RAW_ORIG", ignoreCase = true) ||
          item.displayName.endsWith(".dng", ignoreCase = true)
        else -> true
      }
      val folderOk = selectedFolder == "ALL" || item.folderName == selectedFolder
      val itemMs = item.dateAddedSec * 1000L
      val itemYear = yearFmt.format(Date(itemMs))
      val yearOk = selectedYear == "ALL" || itemYear == selectedYear
      val gpsOk = when (gpsFilter) {
        GpsFilter.ALL -> true
        GpsFilter.WITH_GPS -> item.latitude != null && item.longitude != null
        GpsFilter.NO_GPS -> item.latitude == null || item.longitude == null
      }
      val orientOk = when (orientationFilter) {
        OrientationFilter.ALL -> true
        OrientationFilter.PORTRAIT -> item.height >= item.width
        OrientationFilter.LANDSCAPE -> item.width > item.height
      }
      val searchOk = q.isBlank() ||
        item.displayName.lowercase(Locale.getDefault()).contains(q) ||
        item.folderName.lowercase(Locale.getDefault()).contains(q) ||
        item.addressHint.lowercase(Locale.getDefault()).contains(q) ||
        (item.latitude != null && String.format(Locale.US, "%.4f,%.4f", item.latitude, item.longitude).contains(q))
      val fromOk = fromDateMs == null || itemMs >= fromDateMs!!
      val toOk = toDateMs == null || itemMs <= toDateMs!!
      typeOk && folderOk && yearOk && gpsOk && orientOk && searchOk && fromOk && toOk
    }
    when (sortMode) {
      SortMode.NEWEST -> base.sortedByDescending { it.dateAddedSec }
      SortMode.OLDEST -> base.sortedBy { it.dateAddedSec }
      SortMode.LARGEST -> base.sortedByDescending { it.sizeBytes }
      SortMode.SMALLEST -> base.sortedBy { it.sizeBytes }
      SortMode.NAME_AZ -> base.sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }
  }

  val grouped = remember(filtered, groupMode) {
    when (groupMode) {
      GroupMode.NONE -> listOf("" to filtered)
      GroupMode.DATE -> filtered.groupBy { dateFmt.format(Date(it.dateAddedSec * 1000L)) }.toList()
      GroupMode.MONTH -> filtered.groupBy { monthFmt.format(Date(it.dateAddedSec * 1000L)) }.toList()
      GroupMode.YEAR -> filtered.groupBy { yearFmt.format(Date(it.dateAddedSec * 1000L)) }.toList()
    }
  }

  val photoCount = remember(filtered) { filtered.count { !it.isVideo } }
  val videoCount = remember(filtered) { filtered.count { it.isVideo } }
  val totalBytes = remember(filtered) { filtered.sumOf { it.sizeBytes } }
  val totalMbStr = remember(totalBytes) { String.format(Locale.US, "%.1f MB", totalBytes / (1024.0 * 1024.0)) }

  fun resetFilters() {
    filterType = "ALL"
    selectedFolder = "ALL"
    selectedYear = "ALL"
    sortMode = SortMode.NEWEST
    groupMode = GroupMode.DATE
    gpsFilter = GpsFilter.ALL
    orientationFilter = OrientationFilter.ALL
  }

  fun shareSelectedFiles() {
    val chosen = filtered.filter { itemKey(it) in selectedKeys }
    if (chosen.isEmpty()) return
    val uris = ArrayList(chosen.map { Uri.parse(it.uriString) })
    val hasImages = chosen.any { !it.isVideo }
    val hasVideos = chosen.any { it.isVideo }
    val mime = when {
      hasImages && hasVideos -> "*/*"
      hasVideos -> "video/*"
      else -> "image/*"
    }
    val intent = if (uris.size == 1) {
      Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uris.first())
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    } else {
      Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = mime
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    }
    context.startActivity(Intent.createChooser(intent, "Share ${uris.size} file(s)"))
  }

  Scaffold(
    topBar = {
      if (selectionMode) {
        TopAppBar(
          title = { Text("${selectedKeys.size} Selected") },
          navigationIcon = {
            IconButton(onClick = {
              selectionMode = false
              selectedKeys.clear()
            }) {
              Icon(Icons.Default.Close, contentDescription = "Cancel Selection")
            }
          },
          actions = {
            IconButton(onClick = {
              if (selectedKeys.size == filtered.size) {
                selectedKeys.clear()
              } else {
                selectedKeys.clear()
                selectedKeys.addAll(filtered.map { itemKey(it) })
              }
            }) {
              Icon(Icons.Default.SelectAll, contentDescription = "Select All")
            }
            IconButton(
              enabled = selectedKeys.isNotEmpty(),
              onClick = { shareSelectedFiles() },
            ) {
              Icon(Icons.Default.Share, contentDescription = "Share Selected")
            }
            IconButton(
              enabled = selectedKeys.isNotEmpty(),
              onClick = { showDeleteConfirm = true },
            ) {
              Icon(Icons.Default.Delete, contentDescription = "Delete Selected")
            }
          },
        )
      } else {
        TopAppBar(
          title = { Text("Preview (${filtered.size})") },
          navigationIcon = {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          },
          actions = {
            IconButton(onClick = { showSearchPanel = !showSearchPanel }) {
              Icon(Icons.Default.Search, contentDescription = "Search & Date Range")
            }
            IconButton(onClick = { showSortFilterSheet = true }) {
              BadgedBox(
                badge = {
                  if (hasActiveFilters) {
                    Badge()
                  }
                },
              ) {
                Icon(Icons.Default.Tune, contentDescription = "Sort & Filter")
              }
            }
            IconButton(onClick = { selectionMode = true }) {
              Icon(Icons.Default.CheckBox, contentDescription = "Select Multiple")
            }
            IconButton(onClick = onOpenPhotoMap) {
              Icon(Icons.Default.Map, contentDescription = "Image on Map")
            }
          },
        )
      }
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      // Quick Filter Chips LazyRow right below TopAppBar
      LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = filterType == "ALL" && gpsFilter == GpsFilter.ALL,
            onClick = {
              filterType = "ALL"
              gpsFilter = GpsFilter.ALL
            },
            label = { Text("All", fontSize = 12.sp) },
          )
        }
        item {
          FilterChip(
            selected = filterType == "PHOTOS",
            onClick = {
              filterType = if (filterType == "PHOTOS") "ALL" else "PHOTOS"
            },
            label = { Text("Photos", fontSize = 12.sp) },
          )
        }
        item {
          FilterChip(
            selected = filterType == "VIDEOS",
            onClick = {
              filterType = if (filterType == "VIDEOS") "ALL" else "VIDEOS"
            },
            label = { Text("Videos", fontSize = 12.sp) },
          )
        }
        item {
          FilterChip(
            selected = gpsFilter == GpsFilter.WITH_GPS,
            onClick = {
              gpsFilter = if (gpsFilter == GpsFilter.WITH_GPS) GpsFilter.ALL else GpsFilter.WITH_GPS
            },
            leadingIcon = {
              Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
            },
            label = { Text("GPS", fontSize = 12.sp) },
          )
        }
        item {
          FilterChip(
            selected = filterType == "ORIGINALS",
            onClick = {
              filterType = if (filterType == "ORIGINALS") "ALL" else "ORIGINALS"
            },
            label = { Text("Originals", fontSize = 12.sp) },
          )
        }
      }

      // Compact Summary Bar + 1-tap Column Density Toggle (2 / 3 / 4)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${filtered.size} items • ${photoCount}P / ${videoCount}V • $totalMbStr",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              gridColumns = when (gridColumns) {
                2 -> 3
                3 -> 4
                else -> 2
              }
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.GridView,
              contentDescription = "Toggle grid density",
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${gridColumns}×",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Column(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
          if (showSearchPanel || searchQuery.isNotBlank() || fromDateMs != null || toDateMs != null) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Search name, folder, address, GPS…", fontSize = 13.sp) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear Search", modifier = Modifier.size(18.dp))
                  }
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = {
                  val cal = Calendar.getInstance().apply { timeInMillis = fromDateMs ?: System.currentTimeMillis() }
                  DatePickerDialog(
                    context,
                    { _, y, m, d ->
                      cal.set(y, m, d, 0, 0, 0)
                      cal.set(Calendar.MILLISECOND, 0)
                      fromDateMs = cal.timeInMillis
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                  ).show()
                },
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  fromDateMs?.let { "From: ${dateFmt.format(Date(it))}" } ?: "From Date",
                  fontSize = 11.sp,
                )
              }
              OutlinedButton(
                onClick = {
                  val cal = Calendar.getInstance().apply { timeInMillis = toDateMs ?: System.currentTimeMillis() }
                  DatePickerDialog(
                    context,
                    { _, y, m, d ->
                      cal.set(y, m, d, 23, 59, 59)
                      cal.set(Calendar.MILLISECOND, 999)
                      toDateMs = cal.timeInMillis
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                  ).show()
                },
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  toDateMs?.let { "To: ${dateFmt.format(Date(it))}" } ?: "To Date",
                  fontSize = 11.sp,
                )
              }
              if (fromDateMs != null || toDateMs != null) {
                IconButton(onClick = {
                  fromDateMs = null
                  toDateMs = null
                }) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear Date Range", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
          if (hasActiveFilters) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val summaryParts = buildList {
                if (sortMode != SortMode.NEWEST) add(sortMode.label)
                if (groupMode != GroupMode.DATE) add(groupMode.label)
                when (filterType) {
                  "PHOTOS" -> add("Photos")
                  "VIDEOS" -> add("Videos")
                  "ORIGINALS" -> add("Originals")
                }
                if (gpsFilter != GpsFilter.ALL) add(gpsFilter.label)
                if (orientationFilter != OrientationFilter.ALL) add(orientationFilter.label)
                if (selectedYear != "ALL") add(selectedYear)
                if (selectedFolder != "ALL") add(selectedFolder)
              }
              Text(
                text = "Active: ${summaryParts.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              TextButton(onClick = { resetFilters() }) {
                Text("Reset", fontSize = 11.sp)
              }
            }
          }

      if (filtered.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("No captured photos or videos found.")
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(gridColumns),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          grouped.forEach { (header, groupItems) ->
            if (header.isNotBlank()) {
              item(span = { GridItemSpan(gridColumns) }, key = "hdr_$header") {
                val groupKeys = groupItems.map { itemKey(it) }
                val allDaySelected = groupKeys.isNotEmpty() && groupKeys.all { it in selectedKeys }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "$header (${groupItems.size})",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(if (allDaySelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                      .border(
                        width = 1.6.dp,
                        color = if (allDaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                        shape = CircleShape,
                      )
                      .clickable {
                        if (!selectionMode) selectionMode = true
                        if (allDaySelected) {
                          selectedKeys.removeAll(groupKeys.toSet())
                          if (selectedKeys.isEmpty()) selectionMode = false
                        } else {
                          groupKeys.forEach { k -> if (k !in selectedKeys) selectedKeys.add(k) }
                        }
                      },
                    contentAlignment = Alignment.Center,
                  ) {
                    if (allDaySelected) {
                      Icon(
                        Icons.Default.Check,
                        contentDescription = "Selected all for $header",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                }
              }
            }

            items(groupItems, key = { itemKey(it) }) { item ->
              val key = itemKey(item)
              val isSelected = key in selectedKeys
              val isDng = item.displayName.endsWith(".dng", ignoreCase = true)
              val isOrig = item.displayName.contains("_RAW_ORIG", ignoreCase = true) || isDng
              var videoCoilFailed by remember(item.uriString) { mutableStateOf(false) }
              val fallbackVideoThumb by produceState<Bitmap?>(
                initialValue = null,
                key1 = item.uriString,
                key2 = item.isVideo && videoCoilFailed,
              ) {
                value = if (item.isVideo && videoCoilFailed) {
                  MediaRepository.loadThumbnailBitmap(context, item.uriString, true, 320)
                } else {
                  null
                }
              }

              val cellShape = RoundedCornerShape(if (gridColumns == 4) 4.dp else 6.dp)
              Box(
                modifier = Modifier
                  .aspectRatio(1f)
                  .clip(cellShape)
                  .background(Color(0xFF1E293B))
                  .border(
                    width = if (isSelected) 3.dp else 0.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = cellShape,
                  )
                  .combinedClickable(
                    onClick = {
                      if (selectionMode) {
                        if (isSelected) selectedKeys.remove(key) else selectedKeys.add(key)
                      } else {
                        onOpenViewer(item)
                      }
                    },
                    onLongClick = {
                      if (!selectionMode) selectionMode = true
                      if (!isSelected) selectedKeys.add(key)
                    },
                  ),
              ) {
                if (item.isVideo && videoCoilFailed && fallbackVideoThumb != null) {
                  Image(
                    bitmap = fallbackVideoThumb!!.asImageBitmap(),
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  AsyncImage(
                    model = remember(item.uriString) {
                      ImageRequest.Builder(context)
                        .data(Uri.parse(item.uriString))
                        .crossfade(true)
                        .build()
                    },
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    onError = {
                      if (item.isVideo) {
                        videoCoilFailed = true
                      }
                    },
                    modifier = Modifier.fillMaxSize(),
                  )
                }

                // Crisp ORIG / DNG badge (top-left)
                if (isOrig) {
                  Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isDng) Color(0xFFB45309).copy(alpha = 0.88f) else Color(0xFF0369A1).copy(alpha = 0.88f),
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .padding(4.dp),
                  ) {
                    Text(
                      text = if (isDng) "DNG" else "ORIG",
                      color = Color.White,
                      fontSize = if (gridColumns >= 4) 8.sp else 9.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                  }
                }

                // Crisp GPS badge (bottom-left)
                if (item.latitude != null) {
                  Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                      .align(Alignment.BottomStart)
                      .padding(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "GPS tagged",
                        tint = Color.White,
                        modifier = Modifier.size(if (gridColumns >= 4) 8.dp else 10.dp),
                      )
                      if (gridColumns < 4) {
                        Text(
                          text = "GPS",
                          color = Color.White,
                          fontSize = 9.sp,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }

                // Crisp compact Video indicator pill (bottom-right)
                if (item.isVideo) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .padding(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(if (gridColumns >= 4) 10.dp else 12.dp),
                      )
                      if (gridColumns < 4) {
                        Text(
                          text = "VID",
                          color = Color.White,
                          fontSize = 9.sp,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }

                if (selectionMode) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(4.dp)
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.55f))
                      .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isSelected) {
                      Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
      }
    }

    if (showSortFilterSheet) {
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
        onDismissRequest = { showSortFilterSheet = false },
        sheetState = sheetState,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "Sort & Filter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Showing ${filtered.size} of ${items.size} items ($totalMbStr)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 420.dp)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Sort Order", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              SortMode.entries.forEach { sm ->
                FilterChip(
                  selected = sortMode == sm,
                  onClick = { sortMode = sm },
                  label = { Text(sm.label, fontSize = 11.sp) },
                )
              }
            }

            HorizontalDivider()
            Text("Group By", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GroupMode.entries.forEach { gm ->
                FilterChip(
                  selected = groupMode == gm,
                  onClick = { groupMode = gm },
                  label = { Text(gm.label, fontSize = 11.sp) },
                )
              }
            }

            HorizontalDivider()
            Text("Media Type", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(
                "ALL" to "All",
                "PHOTOS" to "Photos",
                "VIDEOS" to "Videos",
                "ORIGINALS" to "Originals",
              ).forEach { (k, label) ->
                FilterChip(
                  selected = filterType == k,
                  onClick = { filterType = k },
                  label = { Text(label, fontSize = 11.sp) },
                )
              }
            }

            HorizontalDivider()
            Text("GPS Location Tag", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GpsFilter.entries.forEach { gf ->
                FilterChip(
                  selected = gpsFilter == gf,
                  onClick = { gpsFilter = gf },
                  label = { Text(gf.label, fontSize = 11.sp) },
                )
              }
            }

            HorizontalDivider()
            Text("Orientation", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OrientationFilter.entries.forEach { of ->
                FilterChip(
                  selected = orientationFilter == of,
                  onClick = { orientationFilter = of },
                  label = { Text(of.label, fontSize = 11.sp) },
                )
              }
            }

            if (years.size > 2) {
              HorizontalDivider()
              Text("Year", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                years.forEach { yr ->
                  FilterChip(
                    selected = selectedYear == yr,
                    onClick = { selectedYear = yr },
                    label = { Text(if (yr == "ALL") "All Years" else yr, fontSize = 11.sp) },
                  )
                }
              }
            }

            if (folders.size > 2) {
              HorizontalDivider()
              Text("Folder", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                folders.forEach { folder ->
                  FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { selectedFolder = folder },
                    label = { Text(if (folder == "ALL") "All Folders" else folder, fontSize = 11.sp) },
                  )
                }
              }
            }
          }

          HorizontalDivider()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { resetFilters() },
              modifier = Modifier.weight(1f),
            ) {
              Text("Reset")
            }
            Button(
              onClick = { showSortFilterSheet = false },
              modifier = Modifier.weight(1f),
            ) {
              Text("Done")
            }
          }
        }
      }
    }

    if (showDeleteConfirm) {
      val toDelete = filtered.filter { itemKey(it) in selectedKeys }
      AlertDialog(
        onDismissRequest = { showDeleteConfirm = false },
        title = { Text("Delete ${toDelete.size} item(s)?") },
        text = { Text("Are you sure you want to permanently delete the selected photo(s)/video(s) from your device?") },
        dismissButton = {
          TextButton(onClick = { showDeleteConfirm = false }) {
            Text("Cancel")
          }
        },
        confirmButton = {
          Button(
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
            onClick = {
              showDeleteConfirm = false
              scope.launch {
                val res = viewModel.deleteMediaBatch(toDelete)
                if (res.systemConsentIntentSender != null) {
                  pendingConsentItems = res.pendingItems
                  deleteConsentLauncher.launch(
                    IntentSenderRequest.Builder(res.systemConsentIntentSender).build(),
                  )
                } else {
                  selectedKeys.clear()
                  selectionMode = false
                }
              }
            },
          ) {
            Text("Delete", color = Color.White)
          }
        },
      )
    }
  }
}

private data class PhotoCluster(
  val items: List<MediaItem>,
  val centerLat: Double,
  val centerLng: Double,
)

private fun clusterThresholdMeters(zoomLevel: Int): Float {
  if (zoomLevel >= 19) return 0f
  val metersPerTileAtEquator = 40_075_000.0 / 2.0.pow(zoomLevel.coerceIn(1, 20))
  return (metersPerTileAtEquator * 0.20).toFloat().coerceAtLeast(15f)
}

private fun clusterMediaItems(items: List<MediaItem>, zoomLevel: Int): List<PhotoCluster> {
  val threshold = clusterThresholdMeters(zoomLevel)
  if (threshold <= 0f || items.size <= 1) {
    return items.mapNotNull { item ->
      val lat = item.latitude ?: return@mapNotNull null
      val lng = item.longitude ?: return@mapNotNull null
      PhotoCluster(listOf(item), lat, lng)
    }
  }
  val clusters = mutableListOf<MutableList<MediaItem>>()
  val centers = mutableListOf<Pair<Double, Double>>()
  for (item in items) {
    val lat = item.latitude ?: continue
    val lng = item.longitude ?: continue
    val idx = centers.indexOfFirst { (cLat, cLng) ->
      CoordinateConverter.distanceMeters(cLat, cLng, lat, lng) <= threshold
    }
    if (idx >= 0) {
      val group = clusters[idx]
      group.add(item)
      val n = group.size.toDouble()
      val (oldLat, oldLng) = centers[idx]
      centers[idx] = ((oldLat * (n - 1) + lat) / n) to ((oldLng * (n - 1) + lng) / n)
    } else {
      clusters.add(mutableListOf(item))
      centers.add(lat to lng)
    }
  }
  return clusters.mapIndexed { i, group ->
    PhotoCluster(group, centers[i].first, centers[i].second)
  }
}

private fun createClusterIcon(
  context: android.content.Context,
  count: Int,
): BitmapDrawable {
  val density = context.resources.displayMetrics.density
  val diameterDp = when {
    count >= 100 -> 46f
    count >= 10 -> 42f
    else -> 38f
  }
  val sizePx = (diameterDp * density).roundToInt().coerceAtLeast(48)
  val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)
  val cx = sizePx / 2f
  val cy = sizePx / 2f
  val radius = sizePx / 2f - 2f * density

  val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = if (count >= 10) android.graphics.Color.parseColor("#0369A1") else android.graphics.Color.parseColor("#0284C7")
    style = Paint.Style.FILL
  }
  val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    style = Paint.Style.STROKE
    strokeWidth = 2.5f * density
  }
  val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    textSize = (if (count >= 100) 12f else 13f) * density
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
  }

  canvas.drawCircle(cx, cy, radius, fillPaint)
  canvas.drawCircle(cx, cy, radius, strokePaint)
  val label = if (count > 99) "99+" else count.toString()
  val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
  canvas.drawText(label, cx, textY, textPaint)
  return BitmapDrawable(context.resources, bitmap)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoMapScreen(
  viewModel: MainViewModel,
  onBack: () -> Unit,
  onOpenViewer: (MediaItem) -> Unit,
) {
  val context = LocalContext.current
  val settings by viewModel.settings.collectAsState()
  val items by viewModel.mediaItems.collectAsState()
  val geotagged = remember(items) {
    items
      .filter { it.latitude != null && it.longitude != null }
      .sortedBy { it.dateAddedSec }
  }
  var showRoute by remember { mutableStateOf(settings.showMapRoutePolylines) }
  var selectedPhoto by remember { mutableStateOf<MediaItem?>(null) }
  var hasCenteredInitially by remember { mutableStateOf(false) }
  var clusterZoomLevel by remember { mutableIntStateOf(13) }
  val clusterIconCache = remember { mutableMapOf<Int, BitmapDrawable>() }
  val clusters = remember(geotagged, clusterZoomLevel) {
    clusterMediaItems(geotagged, clusterZoomLevel)
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Image on Map (${geotagged.size})") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
      AndroidView(
        factory = { ctx ->
          Configuration.getInstance().userAgentValue = ctx.packageName
          MapView(ctx).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(13.0)
            addMapListener(object : MapListener {
              override fun onScroll(event: ScrollEvent?): Boolean = false
              override fun onZoom(event: ZoomEvent?): Boolean {
                val z = (event?.zoomLevel ?: zoomLevelDouble).roundToInt()
                if (z != clusterZoomLevel) {
                  clusterZoomLevel = z
                }
                return false
              }
            })
          }
        },
        update = { map ->
          map.overlays.clear()

          if (showRoute && geotagged.size >= 2) {
            val routePoints = geotagged.mapNotNull { item ->
              val lat = item.latitude ?: return@mapNotNull null
              val lng = item.longitude ?: return@mapNotNull null
              GeoPoint(lat, lng)
            }
            if (routePoints.size >= 2) {
              val routeLine = Polyline(map).apply {
                setPoints(routePoints)
                outlinePaint.color = android.graphics.Color.parseColor("#0284C7")
                outlinePaint.strokeWidth = 3.5f * map.context.resources.displayMetrics.density
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.isAntiAlias = true
                infoWindow = null
              }
              map.overlays.add(routeLine)
            }
          }

          clusters.forEach { cluster ->
            if (cluster.items.size == 1) {
              val item = cluster.items.first()
              val marker = Marker(map).apply {
                position = GeoPoint(cluster.centerLat, cluster.centerLng)
                title = item.displayName
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                  selectedPhoto = item
                  true
                }
              }
              map.overlays.add(marker)
            } else {
              val count = cluster.items.size
              val hasVideos = cluster.items.any { it.isVideo }
              val marker = Marker(map).apply {
                position = GeoPoint(cluster.centerLat, cluster.centerLng)
                title = if (hasVideos) "$count items" else "$count photos"
                icon = clusterIconCache.getOrPut(count) { createClusterIcon(map.context, count) }
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                infoWindow = null
                setOnMarkerClickListener { _, mapView ->
                  val targetZoom = (mapView.zoomLevelDouble + 2.0).coerceAtMost(mapView.maxZoomLevel)
                  if (mapView.zoomLevelDouble < mapView.maxZoomLevel - 0.5) {
                    selectedPhoto = null
                    mapView.controller.animateTo(
                      GeoPoint(cluster.centerLat, cluster.centerLng),
                      targetZoom,
                      300L,
                    )
                  } else {
                    selectedPhoto = cluster.items.last()
                  }
                  true
                }
              }
              map.overlays.add(marker)
            }
          }

          if (!hasCenteredInitially && geotagged.isNotEmpty()) {
            hasCenteredInitially = true
            val latest = geotagged.last()
            val latestLat = latest.latitude
            val latestLng = latest.longitude
            if (latestLat != null && latestLng != null) {
              if (geotagged.size == 1) {
                map.controller.setZoom(15.0)
                map.controller.setCenter(GeoPoint(latestLat, latestLng))
                clusterZoomLevel = 15
              } else {
                val points = geotagged.mapNotNull { item ->
                  val lat = item.latitude ?: return@mapNotNull null
                  val lng = item.longitude ?: return@mapNotNull null
                  GeoPoint(lat, lng)
                }
                map.controller.setCenter(GeoPoint(latestLat, latestLng))
                val box = BoundingBox.fromGeoPointsSafe(points)
                if (box.latitudeSpan > 0.0001 || box.longitudeSpanWithDateLine > 0.0001) {
                  map.post {
                    if (map.width > 0 && map.height > 0) {
                      runCatching {
                        map.zoomToBoundingBox(box, false, (48 * map.context.resources.displayMetrics.density).roundToInt())
                        val z = map.zoomLevelDouble.roundToInt()
                        if (z != clusterZoomLevel) clusterZoomLevel = z
                      }
                    }
                  }
                }
              }
            }
          }
          map.invalidate()
        },
        modifier = Modifier.fillMaxSize(),
      )

      if (geotagged.size >= 2) {
        FilterChip(
          selected = showRoute,
          onClick = { showRoute = !showRoute },
          label = { Text("Route", fontSize = 12.sp) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Route,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
          ),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(12.dp),
        )
      }

      if (geotagged.isEmpty()) {
        Card(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(16.dp),
        ) {
          Text(
            text = "No geotagged photos or videos found yet.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          )
        }
      }

      selectedPhoto?.let { photo ->
        val thumb by produceState<Bitmap?>(initialValue = null, key1 = photo.uriString) {
          value = MediaRepository.loadThumbnailBitmap(context, photo.uriString, photo.isVideo, 180)
        }
        Card(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(12.dp)
            .clickable { onOpenViewer(photo) },
        ) {
          Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (thumb != null) {
              Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)),
              )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
              Text(photo.displayName, fontWeight = FontWeight.Bold, maxLines = 1)
              Text("${photo.latitude}, ${photo.longitude}", style = MaterialTheme.typography.bodySmall)
              Text("Tap to open full viewer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }
  }
}
