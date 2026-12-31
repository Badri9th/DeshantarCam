package com.fieldcam.gpsmapcamera

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.osmdroid.config.Configuration
import java.io.File
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fieldcam.gpsmapcamera.ui.MainViewModel
import com.fieldcam.gpsmapcamera.ui.screens.AddGpsStampScreen
import com.fieldcam.gpsmapcamera.ui.screens.AddLocationScreen
import com.fieldcam.gpsmapcamera.ui.screens.CameraScreen
import com.fieldcam.gpsmapcamera.ui.screens.GalleryScreen
import com.fieldcam.gpsmapcamera.ui.screens.LocationScreen
import com.fieldcam.gpsmapcamera.ui.screens.MediaViewerScreen
import com.fieldcam.gpsmapcamera.ui.screens.PhotoMapScreen
import com.fieldcam.gpsmapcamera.ui.screens.ReportProblemScreen
import com.fieldcam.gpsmapcamera.ui.screens.ReportsScreen
import com.fieldcam.gpsmapcamera.ui.screens.SettingsScreen
import com.fieldcam.gpsmapcamera.ui.screens.SplashScreen
import com.fieldcam.gpsmapcamera.ui.screens.TemplateCustomizationScreen
import com.fieldcam.gpsmapcamera.ui.screens.TemplateSelectionScreen
import com.fieldcam.gpsmapcamera.ui.theme.GpsMapCameraTheme

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    runCatching {
      val osmCfg = Configuration.getInstance()
      osmCfg.userAgentValue = packageName
      val osmBase = File(filesDir, "osmdroid").apply { mkdirs() }
      osmCfg.osmdroidBasePath = osmBase
      osmCfg.osmdroidTileCache = File(osmBase, "tiles").apply { mkdirs() }
      osmCfg.tileFileSystemCacheMaxBytes = 150L * 1024L * 1024L
    }
    enableEdgeToEdge()
    setContent {
      val settings by viewModel.settings.collectAsState()

      GpsMapCameraTheme(themeMode = settings.themeMode, accentColor = settings.accentColor) {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = "splash") {
          composable("splash") {
            SplashScreen(
              showOnboarding = !settings.hasCompletedOnboarding,
              onSplashFinished = {
                if (!settings.hasCompletedOnboarding) {
                  viewModel.updateSettings { it.copy(hasCompletedOnboarding = true) }
                }
                navController.navigate("camera") {
                  popUpTo("splash") { inclusive = true }
                  launchSingleTop = true
                }
              },
            )
          }
          composable("camera") {
            CameraScreen(
              viewModel = viewModel,
              onOpenLocations = { navController.navigate("locations") },
              onOpenTemplates = { navController.navigate("templates") },
              onOpenGallery = { navController.navigate("gallery") },
              onOpenReports = { navController.navigate("reports") },
              onOpenSettings = { navController.navigate("settings") },
              onOpenAddGpsStamp = { navController.navigate("add_gps_stamp") },
            )
          }
          composable(
            route = "add_gps_stamp?uri={uri}",
            arguments = listOf(
              navArgument("uri") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
            ),
          ) { backStackEntry ->
            AddGpsStampScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onOpenGallery = {
                navController.navigate("gallery") {
                  popUpTo("camera")
                }
              },
              initialMediaUri = backStackEntry.arguments?.getString("uri"),
            )
          }
          composable("templates") {
            TemplateSelectionScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onCustomize = { navController.navigate("template_customize") },
            )
          }
          composable("template_customize") {
            TemplateCustomizationScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable("locations") {
            LocationScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onAddManualLocation = {
                navController.navigate("add_location")
              },
              onEditManualLocation = { loc ->
                navController.navigate("add_location?locationId=${Uri.encode(loc.id)}")
              },
            )
          }
          composable(
            route = "add_location?locationId={locationId}",
            arguments = listOf(
              navArgument("locationId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
            ),
          ) { backStackEntry ->
            val locationId = backStackEntry.arguments?.getString("locationId")
            val savedLocations by viewModel.savedLocations.collectAsState()
            val existingLocation = locationId?.let { id ->
              savedLocations.firstOrNull { it.id == id }
            }
            if (locationId != null && existingLocation == null) {
              LaunchedEffect(locationId) {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                  navController.popBackStack()
                }
              }
            } else {
              AddLocationScreen(
                viewModel = viewModel,
                existingLocation = existingLocation,
                onBack = {
                  if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                  }
                },
              )
            }
          }
          composable("gallery") {
            GalleryScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onOpenViewer = { item ->
                navController.navigate("viewer?uri=${Uri.encode(item.uriString)}")
              },
              onOpenPhotoMap = { navController.navigate("photo_map") },
            )
          }
          composable(
            route = "viewer?uri={uri}",
            arguments = listOf(
              navArgument("uri") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
            ),
          ) { backStackEntry ->
            val uriString = backStackEntry.arguments?.getString("uri")
            val mediaItems by viewModel.mediaItems.collectAsState()
            val mediaLoaded by viewModel.mediaLoaded.collectAsState()
            val item = uriString?.let { target ->
              mediaItems.firstOrNull { it.uriString == target }
            }
            when {
              item != null -> {
                MediaViewerScreen(
                  item = item,
                  viewModel = viewModel,
                  onBack = {
                    if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                      navController.popBackStack()
                    }
                  },
                  onOpenPhotoMap = { navController.navigate("photo_map") },
                  onReStamp = { uriStr -> navController.navigate("add_gps_stamp?uri=${Uri.encode(uriStr)}") },
                )
              }
              uriString == null || mediaLoaded -> {
                LaunchedEffect(uriString, mediaLoaded) {
                  if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                  }
                }
              }
              else -> {
                LaunchedEffect(uriString) {
                  viewModel.refreshMedia()
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
                }
              }
            }
          }
          composable("photo_map") {
            PhotoMapScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onOpenViewer = { item ->
                navController.navigate("viewer?uri=${Uri.encode(item.uriString)}")
              },
            )
          }
          composable("reports") {
            ReportsScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
            )
          }
          composable("settings") {
            SettingsScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onOpenReportProblem = { navController.navigate("report_problem") },
            )
          }
          composable("report_problem") {
            ReportProblemScreen(
              onBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }

  override fun onStop() {
    super.onStop()
    viewModel.stopTelemetry()
  }
}
