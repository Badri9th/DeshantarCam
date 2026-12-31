package com.fieldcam.gpsmapcamera.data

import android.content.Context
import android.content.SharedPreferences
import com.fieldcam.gpsmapcamera.model.AppSettings
import com.fieldcam.gpsmapcamera.model.NotePreset
import com.fieldcam.gpsmapcamera.model.SavedLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class SettingsRepository(context: Context) {
  private sealed interface PersistTask {
    data class Settings(val value: AppSettings) : PersistTask
    data class Locations(val value: List<SavedLocation>) : PersistTask
    data class Notes(val value: List<NotePreset>) : PersistTask
  }

  private val prefs: SharedPreferences =
    context.getSharedPreferences("gps_map_camera_prefs", Context.MODE_PRIVATE)
  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
  private val stateLock = Any()

  private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val persistChannel = Channel<PersistTask>(Channel.UNLIMITED)

  private val _settings = MutableStateFlow(loadSettings())
  val settings: StateFlow<AppSettings> = _settings.asStateFlow()

  private val _savedLocations = MutableStateFlow(loadLocations())
  val savedLocations: StateFlow<List<SavedLocation>> = _savedLocations.asStateFlow()

  private val _notes = MutableStateFlow(loadNotes())
  val notes: StateFlow<List<NotePreset>> = _notes.asStateFlow()

  init {
    persistScope.launch {
      for (task in persistChannel) {
        runCatching {
          when (task) {
            is PersistTask.Settings ->
              prefs.edit().putString(KEY_SETTINGS, json.encodeToString(task.value)).apply()
            is PersistTask.Locations ->
              prefs.edit().putString(KEY_LOCATIONS, json.encodeToString(task.value)).apply()
            is PersistTask.Notes ->
              prefs.edit().putString(KEY_NOTES, json.encodeToString(task.value)).apply()
          }
        }
      }
    }
  }

  private fun loadSettings(): AppSettings {
    val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
    return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
  }

  private fun loadLocations(): List<SavedLocation> {
    val raw = prefs.getString(KEY_LOCATIONS, null) ?: return emptyList()
    return runCatching { json.decodeFromString<List<SavedLocation>>(raw) }.getOrDefault(emptyList())
  }

  private fun loadNotes(): List<NotePreset> {
    val raw = prefs.getString(KEY_NOTES, null) ?: return listOf(
      NotePreset("default_1", "Site Inspection", "Captured by DeshantarCam"),
      NotePreset("default_2", "Progress Check", "#SiteProgress #Verified"),
    )
    return runCatching { json.decodeFromString<List<NotePreset>>(raw) }.getOrDefault(emptyList())
  }

  fun updateSettings(transform: (AppSettings) -> AppSettings) {
    synchronized(stateLock) {
      val updated = transform(_settings.value)
      _settings.value = updated
      persistChannel.trySend(PersistTask.Settings(updated))
    }
  }

  fun incrementFileSequence() {
    updateSettings { cur ->
      val next = if (cur.fileNameConfig.sequenceNumber >= 99999) 1 else cur.fileNameConfig.sequenceNumber + 1
      cur.copy(fileNameConfig = cur.fileNameConfig.copy(sequenceNumber = next))
    }
  }

  fun incrementStampSequence() {
    updateSettings { cur ->
      val next = if (cur.stampConfig.stampSequenceCounter >= 99999) 1 else cur.stampConfig.stampSequenceCounter + 1
      cur.copy(stampConfig = cur.stampConfig.copy(stampSequenceCounter = next))
    }
  }

  fun addOrUpdateLocation(location: SavedLocation) {
    synchronized(stateLock) {
      val list = _savedLocations.value.toMutableList()
      val idx = list.indexOfFirst { it.id == location.id }
      if (idx >= 0) list[idx] = location else list.add(0, location)
      val snapshot = list.toList()
      _savedLocations.value = snapshot
      persistChannel.trySend(PersistTask.Locations(snapshot))
    }
  }

  fun deleteLocation(id: String) {
    synchronized(stateLock) {
      val list = _savedLocations.value.filterNot { it.id == id }
      _savedLocations.value = list
      persistChannel.trySend(PersistTask.Locations(list))
      if (_settings.value.selectedManualLocationId == id) {
        updateSettings { it.copy(selectedManualLocationId = null) }
      }
    }
  }

  fun addNote(note: NotePreset) {
    synchronized(stateLock) {
      val list = listOf(note) + _notes.value.filterNot { it.id == note.id }
      _notes.value = list
      persistChannel.trySend(PersistTask.Notes(list))
    }
  }

  fun deleteNote(id: String) {
    synchronized(stateLock) {
      val list = _notes.value.filterNot { it.id == id }
      _notes.value = list
      persistChannel.trySend(PersistTask.Notes(list))
    }
  }

  fun mergeBackup(locations: List<SavedLocation>, notes: List<NotePreset>): Pair<Int, Int> {
    synchronized(stateLock) {
      val curLocs = _savedLocations.value.toMutableList()
      var addedLocs = 0
      for (loc in locations) {
        if (curLocs.none { it.id == loc.id || (it.title == loc.title && it.latitude == loc.latitude) }) {
          curLocs.add(loc)
          addedLocs++
        }
      }
      val locSnapshot = curLocs.toList()
      _savedLocations.value = locSnapshot
      persistChannel.trySend(PersistTask.Locations(locSnapshot))

      val curNotes = _notes.value.toMutableList()
      var addedNotes = 0
      for (n in notes) {
        if (curNotes.none { it.id == n.id || (it.title == n.title && it.content == n.content) }) {
          curNotes.add(n)
          addedNotes++
        }
      }
      val noteSnapshot = curNotes.toList()
      _notes.value = noteSnapshot
      persistChannel.trySend(PersistTask.Notes(noteSnapshot))
      return addedLocs to addedNotes
    }
  }

  companion object {
    private const val KEY_SETTINGS = "app_settings_v1"
    private const val KEY_LOCATIONS = "saved_locations_v1"
    private const val KEY_NOTES = "saved_notes_v1"
  }
}
