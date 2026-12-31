package com.fieldcam.gpsmapcamera.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.fieldcam.gpsmapcamera.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import kotlin.math.max

private const val DEVELOPER_EMAIL = "badri9th@gmail.com"
private const val GITHUB_NEW_ISSUE_URL = "https://github.com/Badri9th/DeshantarCam/issues/new"
private const val MAX_SCREENSHOTS = 3
private const val MAX_VIDEOS = 1
private const val MAX_VIDEO_BYTES = 20L * 1024L * 1024L
private const val MAX_IMAGE_DIMENSION = 1280
private const val ATTACHMENTS_DIR_NAME = "report_attachments"

private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
private val COORD_PAIR_REGEX = Regex("""[-+]?\d{1,3}\.\d{3,}\s*[,;/]\s*[-+]?\d{1,3}\.\d{3,}""")
private val LABELED_COORD_REGEX = Regex(
  """\b(lat(?:itude)?|lon(?:gitude)?|lng)\s*[:=]\s*[-+]?\d{1,3}(?:\.\d+)?""",
  RegexOption.IGNORE_CASE,
)

private enum class ReportType(
  val label: String,
  val placeholder: String,
) {
  Problem("Problem", "What happened, and what did you expect?"),
  Idea("Idea", "Describe your feature idea or suggestion…"),
  Question("Question", "What would you like to ask?"),
}

private data class SelectedAttachment(
  val uri: Uri,
  val displayName: String,
  val isVideo: Boolean,
  val sizeBytes: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportProblemScreen(
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val scrollState = rememberScrollState()

  var selectedType by remember { mutableStateOf(ReportType.Problem) }
  var message by remember { mutableStateOf("") }
  var replyEmail by remember { mutableStateOf("") }
  var includeDeviceDetails by remember { mutableStateOf(true) }
  var attachAppLog by remember { mutableStateOf(false) }
  var attachments by remember { mutableStateOf<List<SelectedAttachment>>(emptyList()) }
  var inlineNotice by remember { mutableStateOf<String?>(null) }
  var isErrorNotice by remember { mutableStateOf(false) }
  var isPreparing by remember { mutableStateOf(false) }

  val deviceDetailsLine = remember(context) { buildDeviceDetailsLine(context) }

  val mediaPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_SCREENSHOTS),
  ) { uris ->
    if (uris.isEmpty()) return@rememberLauncherForActivityResult
    inlineNotice = null
    isErrorNotice = false

    val updated = attachments.toMutableList()
    var imageCount = updated.count { !it.isVideo }
    var videoCount = updated.count { it.isVideo }
    val notices = mutableListOf<String>()

    for (uri in uris) {
      if (updated.any { it.uri == uri }) continue
      val mimeType = context.contentResolver.getType(uri).orEmpty()
      val isVideo = mimeType.startsWith("video/")
      val sizeBytes = queryUriSizeBytes(context, uri)
      val displayName = queryUriDisplayName(context, uri, isVideo)

      if (isVideo) {
        when {
          videoCount >= MAX_VIDEOS -> notices.add("Only one screen recording can be attached.")
          sizeBytes > MAX_VIDEO_BYTES -> notices.add("Video exceeds the 20 MB limit and was skipped.")
          else -> {
            updated.add(SelectedAttachment(uri, displayName, isVideo = true, sizeBytes = sizeBytes))
            videoCount++
          }
        }
      } else {
        if (imageCount >= MAX_SCREENSHOTS) {
          notices.add("You can attach up to $MAX_SCREENSHOTS screenshots.")
        } else {
          updated.add(SelectedAttachment(uri, displayName, isVideo = false, sizeBytes = sizeBytes))
          imageCount++
        }
      }
    }

    attachments = updated
    if (notices.isNotEmpty()) {
      inlineNotice = notices.distinct().joinToString(" ")
      isErrorNotice = true
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Report a problem",
            fontWeight = FontWeight.SemiBold,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "Goes straight to the developer at $DEVELOPER_EMAIL. You see everything that is included, and nothing is sent until you press Send.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        val options = ReportType.entries
        options.forEachIndexed { index, option ->
          val selected = selectedType == option
          SegmentedButton(
            selected = selected,
            onClick = { selectedType = option },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            icon = { SegmentedButtonDefaults.Icon(active = selected) },
            label = { Text(option.label) },
          )
        }
      }

      OutlinedTextField(
        value = message,
        onValueChange = {
          message = it
          if (isErrorNotice && inlineNotice != null) {
            inlineNotice = null
            isErrorNotice = false
          }
        },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(selectedType.placeholder) },
        minLines = 5,
        shape = RoundedCornerShape(14.dp),
      )

      OutlinedTextField(
        value = replyEmail,
        onValueChange = { replyEmail = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Your email, if you'd like a reply (optional)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = includeDeviceDetails,
            onCheckedChange = { includeDeviceDetails = it },
          )
          Text(
            text = "Include device details",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
        }
        Text(
          text = deviceDetailsLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = attachAppLog,
            onCheckedChange = { attachAppLog = it },
          )
          Text(
            text = "Attach app log",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
        }
        Text(
          text = "Recent messages from this app only. Map tile addresses are removed.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = {
            mediaPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
            )
          },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Icon(
            imageVector = Icons.Default.AttachFile,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Add screenshot or screen recording")
        }

        if (attachments.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            attachments.forEach { item ->
              InputChip(
                selected = false,
                onClick = {},
                label = {
                  Text(
                    text = item.displayName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = if (item.isVideo) Icons.Default.Videocam else Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                trailingIcon = {
                  IconButton(
                    onClick = {
                      attachments = attachments.filterNot { it.uri == item.uri }
                    },
                    modifier = Modifier.size(18.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Close,
                      contentDescription = "Remove ${item.displayName}",
                      modifier = Modifier.size(14.dp),
                    )
                  }
                },
              )
            }
          }
        }

        Text(
          text = "Screenshots are resized and their hidden data (including GPS) removed before sending. Up to 3 screenshots and one recording of up to 20 MB. Never included: your photos, locations or capture list.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (inlineNotice != null) {
        Text(
          text = inlineNotice.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = if (isErrorNotice) {
            MaterialTheme.colorScheme.error
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = {
            if (isPreparing || message.isBlank()) return@Button
            isPreparing = true
            inlineNotice = null
            isErrorNotice = false
            val reportType = selectedType
            val reportMessage = message.trim()
            val contactEmail = replyEmail.trim()
            val withDevice = includeDeviceDetails
            val withLog = attachAppLog
            val currentAttachments = attachments.toList()

            scope.launch {
              val preparedUris = withContext(Dispatchers.IO) {
                prepareAttachments(context, currentAttachments, withLog)
              }
              isPreparing = false

              val subject = buildEmailSubject(reportType)
              val body = buildEmailBody(
                type = reportType,
                message = reportMessage,
                replyEmail = contactEmail,
                deviceDetailsLine = if (withDevice) deviceDetailsLine else null,
                attachedLog = withLog && preparedUris.any { it.lastPathSegment?.endsWith("app_log.txt") == true },
                attachmentCount = currentAttachments.size,
              )

              val launched = if (preparedUris.isEmpty()) {
                launchPureMailto(context, subject, body)
              } else {
                launchEmailWithAttachments(context, subject, body, preparedUris)
              }

              if (!launched) {
                inlineNotice = "No email app found on this device. You can email $DEVELOPER_EMAIL directly."
                isErrorNotice = true
              }
            }
          },
          enabled = message.isNotBlank() && !isPreparing,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
          shape = RoundedCornerShape(14.dp),
        ) {
          if (isPreparing) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Preparing report…")
          } else {
            Text("Send report")
          }
        }

        OutlinedButton(
          onClick = {
            inlineNotice = null
            isErrorNotice = false
            val subject = buildEmailSubject(selectedType)
            val body = buildEmailBody(
              type = selectedType,
              message = message.trim(),
              replyEmail = replyEmail.trim(),
              deviceDetailsLine = if (includeDeviceDetails) deviceDetailsLine else null,
              attachedLog = false,
              attachmentCount = 0,
            )
            val launched = launchPureMailto(context, subject, body)
            if (!launched) {
              inlineNotice = "No email app found on this device. You can email $DEVELOPER_EMAIL directly."
              isErrorNotice = true
            }
          },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Email,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Send with my email app instead")
        }

        OutlinedButton(
          onClick = {
            inlineNotice = null
            isErrorNotice = false
            val githubUrl = buildGitHubIssueUrl(selectedType, message.trim())
            val opened = runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, githubUrl.toUri()))
            }.isSuccess
            if (!opened) {
              inlineNotice = "Could not open a browser for GitHub."
              isErrorNotice = true
            }
          },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Report on GitHub instead")
        }

        Text(
          text = "GitHub issues are public. Crash details and logs are never added there.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

private fun buildDeviceDetailsLine(context: Context): String {
  val metrics = context.resources.displayMetrics
  val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
  return "App: DeshantarCam ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • " +
    "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • " +
    "Device: ${Build.MANUFACTURER} ${Build.MODEL} • " +
    "CPU: $abi • " +
    "Screen: ${metrics.widthPixels}x${metrics.heightPixels} @ ${metrics.densityDpi} dpi"
}

private fun buildEmailSubject(type: ReportType): String =
  "[DeshantarCam ${type.label}] v${BuildConfig.VERSION_NAME}"

private fun buildEmailBody(
  type: ReportType,
  message: String,
  replyEmail: String,
  deviceDetailsLine: String?,
  attachedLog: Boolean,
  attachmentCount: Int,
): String = buildString {
  appendLine("Type: ${type.label}")
  appendLine()
  appendLine(message.ifBlank { "(No message entered)" })
  if (replyEmail.isNotBlank()) {
    appendLine()
    appendLine("Reply email: $replyEmail")
  }
  if (!deviceDetailsLine.isNullOrBlank()) {
    appendLine()
    appendLine("---")
    appendLine(deviceDetailsLine)
  }
  if (attachedLog || attachmentCount > 0) {
    appendLine()
    if (attachedLog) appendLine("Attached: scrubbed app log (app_log.txt)")
    if (attachmentCount > 0) appendLine("Attached media count: $attachmentCount")
  }
}

private fun buildGitHubIssueUrl(type: ReportType, message: String): String {
  val singleLine = message.replace(Regex("""\s+"""), " ").trim()
  val shortSummary = if (singleLine.length > 60) singleLine.take(57) + "…" else singleLine
  val title = if (shortSummary.isNotEmpty()) {
    "[${type.label}] $shortSummary"
  } else {
    "[${type.label}] DeshantarCam v${BuildConfig.VERSION_NAME}"
  }
  val publicBody = buildString {
    appendLine("### ${type.label}")
    appendLine()
    appendLine(message.ifBlank { "Describe the details here." })
    appendLine()
    appendLine("---")
    appendLine("App version: DeshantarCam ${BuildConfig.VERSION_NAME}")
  }
  val encodedTitle = URLEncoder.encode(title, Charsets.UTF_8.name())
  val encodedBody = URLEncoder.encode(publicBody, Charsets.UTF_8.name())
  return "$GITHUB_NEW_ISSUE_URL?title=$encodedTitle&body=$encodedBody"
}

private fun launchPureMailto(
  context: Context,
  subject: String,
  body: String,
): Boolean = runCatching {
  val intent = Intent(Intent.ACTION_SENDTO).apply {
    data = "mailto:$DEVELOPER_EMAIL".toUri()
    putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
    putExtra(Intent.EXTRA_SUBJECT, subject)
    putExtra(Intent.EXTRA_TEXT, body)
  }
  context.startActivity(Intent.createChooser(intent, "Send report"))
}.isSuccess

private fun launchEmailWithAttachments(
  context: Context,
  subject: String,
  body: String,
  uris: ArrayList<Uri>,
): Boolean = runCatching {
  val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
    type = "*/*"
    putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
    putExtra(Intent.EXTRA_SUBJECT, subject)
    putExtra(Intent.EXTRA_TEXT, body)
    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val first = uris.firstOrNull()
    if (first != null) {
      val clip = ClipData.newUri(context.contentResolver, "Report attachment", first)
      for (i in 1 until uris.size) {
        clip.addItem(ClipData.Item(uris[i]))
      }
      clipData = clip
    }
  }
  context.startActivity(Intent.createChooser(intent, "Send report"))
}.isSuccess

private fun prepareAttachments(
  context: Context,
  selected: List<SelectedAttachment>,
  includeLog: Boolean,
): ArrayList<Uri> {
  val dir = File(context.cacheDir, ATTACHMENTS_DIR_NAME).apply {
    if (exists()) deleteRecursively()
    mkdirs()
  }
  val authority = "${context.packageName}.fileprovider"
  val uris = ArrayList<Uri>()

  selected.forEachIndexed { index, attachment ->
    val targetFile = if (attachment.isVideo) {
      copyVideoToCache(context, attachment.uri, dir, index)
    } else {
      stripAndResizeImageToCache(context, attachment.uri, dir, index)
    }
    if (targetFile != null && targetFile.exists()) {
      runCatching {
        FileProvider.getUriForFile(context, authority, targetFile)
      }.getOrNull()?.let { uris.add(it) }
    }
  }

  if (includeLog) {
    val logFile = writeScrubbedAppLog(dir)
    if (logFile != null && logFile.exists()) {
      runCatching {
        FileProvider.getUriForFile(context, authority, logFile)
      }.getOrNull()?.let { uris.add(it) }
    }
  }

  return uris
}

private fun stripAndResizeImageToCache(
  context: Context,
  uri: Uri,
  outDir: File,
  index: Int,
): File? = runCatching {
  val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  context.contentResolver.openInputStream(uri)?.use { stream ->
    BitmapFactory.decodeStream(stream, null, boundsOpts)
  }
  if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

  var sampleSize = 1
  val longestEdge = max(boundsOpts.outWidth, boundsOpts.outHeight)
  while (longestEdge / (sampleSize * 2) >= MAX_IMAGE_DIMENSION) {
    sampleSize *= 2
  }

  val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
  val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
    BitmapFactory.decodeStream(stream, null, decodeOpts)
  } ?: return@runCatching null

  val rotationDegrees = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
      when (ExifInterface(stream).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
      )) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
    } ?: 0f
  }.getOrDefault(0f)

  val rotated = if (rotationDegrees != 0f) {
    val matrix = Matrix().apply { postRotate(rotationDegrees) }
    Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
      if (it != decoded) decoded.recycle()
    }
  } else {
    decoded
  }

  val scale = MAX_IMAGE_DIMENSION.toFloat() / max(rotated.width, rotated.height).toFloat()
  val finalBitmap = if (scale < 1f) {
    val targetW = (rotated.width * scale).toInt().coerceAtLeast(1)
    val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
    Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
      if (it != rotated) rotated.recycle()
    }
  } else {
    rotated
  }

  val outFile = File(outDir, "screenshot_${index + 1}.jpg")
  FileOutputStream(outFile).use { fos ->
    // Re-encoding bitmap to JPEG removes all EXIF/GPS metadata.
    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
  }
  finalBitmap.recycle()
  outFile
}.getOrNull()

private fun copyVideoToCache(
  context: Context,
  uri: Uri,
  outDir: File,
  index: Int,
): File? = runCatching {
  val size = queryUriSizeBytes(context, uri)
  if (size > MAX_VIDEO_BYTES) return@runCatching null
  val outFile = File(outDir, "recording_${index + 1}.mp4")
  context.contentResolver.openInputStream(uri)?.use { input ->
    FileOutputStream(outFile).use { output ->
      val buffer = ByteArray(16 * 1024)
      var total = 0L
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        total += read
        if (total > MAX_VIDEO_BYTES) {
          outFile.delete()
          return@runCatching null
        }
        output.write(buffer, 0, read)
      }
    }
  } ?: return@runCatching null
  outFile
}.getOrNull()

private fun writeScrubbedAppLog(outDir: File): File? = runCatching {
  val process = ProcessBuilder("logcat", "-d", "-t", "200", "--pid=${Process.myPid()}")
    .redirectErrorStream(true)
    .start()
  val rawOutput = process.inputStream.bufferedReader().use { it.readText() }
  process.waitFor()
  val scrubbed = scrubLogText(rawOutput)
  val outFile = File(outDir, "app_log.txt")
  outFile.writeText(scrubbed.ifBlank { "No recent app log entries available." })
  outFile
}.getOrNull()

private fun scrubLogText(raw: String): String = raw
  .replace(URL_REGEX, "[url removed]")
  .replace(COORD_PAIR_REGEX, "[coords removed]")
  .replace(LABELED_COORD_REGEX) { match -> "${match.groupValues[1]}=[removed]" }

private fun queryUriDisplayName(context: Context, uri: Uri, isVideo: Boolean): String {
  val fallback = if (isVideo) "Screen recording" else "Screenshot"
  return runCatching {
    context.contentResolver.query(
      uri,
      arrayOf(OpenableColumns.DISPLAY_NAME),
      null,
      null,
      null,
    )?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
      } else {
        null
      }
    }
  }.getOrNull() ?: fallback
}

private fun queryUriSizeBytes(context: Context, uri: Uri): Long {
  val queried = runCatching {
    context.contentResolver.query(
      uri,
      arrayOf(OpenableColumns.SIZE),
      null,
      null,
      null,
    )?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
      } else {
        -1L
      }
    }
  }.getOrNull() ?: -1L
  if (queried >= 0L) return queried

  return runCatching {
    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
  }.getOrDefault(-1L).coerceAtLeast(0L)
}
