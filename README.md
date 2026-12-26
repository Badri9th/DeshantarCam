<div align="center">

<img src="docs/assets/logo.png" alt="DeshantarCam Logo" width="132" />

# DeshantarCam

**Pro Geo-Tag Camera, Live Mapping & Field Reporting for Android**

[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/Badri9th/DeshantarCam)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![CameraX](https://img.shields.io/badge/CameraX-1.4.2-0F9D58?style=flat-square)](https://developer.android.com/jetpack/androidx/releases/camera)
[![Release](https://img.shields.io/github/v/release/Badri9th/DeshantarCam?style=flat-square&color=FFA726)](https://github.com/Badri9th/DeshantarCam/releases/latest)
[![Pre-release](https://img.shields.io/github/v/release/Badri9th/DeshantarCam?include_prereleases&label=beta&style=flat-square&color=38BDF8)](https://github.com/Badri9th/DeshantarCam/releases)

Capture photos & videos with burned-in live GPS coordinates, interactive maps, weather, compass telemetry, pro manual camera controls, and exportable field reports — **100% locally on your device.**

[Download Latest APK](https://github.com/Badri9th/DeshantarCam/releases/latest) · [Report a Bug](https://github.com/Badri9th/DeshantarCam/issues) · [Developer](#developer)

</div>

---

## Screenshots

### Splash Screen, Camera & Pro Manual Wheel
| Splash Screen | Live Camera & GPS Stamp | Pro Curved Wheel (Camera2) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01_splash.png" width="240" alt="Splash Screen" /> | <img src="docs/screenshots/02_camera.png" width="240" alt="Camera Viewfinder" /> | <img src="docs/screenshots/03_pro_dial.png" width="240" alt="Pro Radial Wheel" /> |

### Stamp Templates & Tabbed Customizer
| Stamp Templates | Customize Stamp Studio | Add GPS Stamp (Batch) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/04_templates.png" width="240" alt="Stamp Templates" /> | <img src="docs/screenshots/05_customize.png" width="240" alt="Customize Stamp" /> | <img src="docs/screenshots/06_add_stamp.png" width="240" alt="Add GPS Stamp" /> |

### Settings, About, Locations & Reports
| Redesigned Settings | About & Privacy | Saved Locations | Field Reports |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/07_settings.png" width="190" alt="Settings" /> | <img src="docs/screenshots/08_about.png" width="190" alt="About DeshantarCam" /> | <img src="docs/screenshots/09_locations.png" width="190" alt="Saved Locations" /> | <img src="docs/screenshots/10_reports.png" width="190" alt="Field Reports" /> |

---

## Key Features

### Camera & Video Capture
- **Live & Burned-In GPS Stamps:** Real-time preview overlay with high-resolution JPEG stamping (`Bitmap` renderer) and real-time `OverlayEffect` burning onto MP4 video recordings.
- **Photon-Style Pro Manual Controls:** Collapsible curved sliding dials powered by **Camera2Interop** with **1:1 touch tracking, fling inertia & haptic ticks** for **Focus (MF)**, **Shutter Speed (S)**, **ISO**, **Exposure (EV)**, and **White Balance (WB)** — open up to 2 controls simultaneously.
- **Smooth Zoom Wheel & Presets:** Centered optical/ultrawide zoom pills (`0.6x`, `1x`, `2x`, `3x`, `5x`) with a matching half-circle sliding zoom dial.
- **Focus Brackets & AE/AF Lock:** Crisp animated amber corner brackets on tap-to-focus, plus **0.5s press-and-hold** for persistent **AE/AF LOCK** with haptic pulse.
- **Smart Video & Torch Controls:** Pause/resume video recording, snap GPS-stamped photos while recording, **always-on torch** when Flash is set to **ON**, uniform rotating circular top-bar controls (`Flash`, `Aspect`, `Timer`, `More`), FX filters, 3×3 / 4×4 grids, horizon level, and QR scanner.
- **True Aspect Ratio Framing:** Smoothly animated live framing for `4:3`, `16:9`, and `1:1` with hardware resolution detection per lens.

### Stamp Templates & Studio Customizer
- **6 Professional Templates:** Advance, Classic, Reporting, Navigation Compass, DateTime, and QR Verification.
- **Tabbed Customizer (`Layout • Map • Fields • Style • Branding`):** Pinned live stamp preview while editing position, size, card width/padding/spacing, mini-map style, 8 coordinate formats (`Decimal`, `DMS`, `UTM`, `MGRS/USNG`, etc.), 28 telemetry toggles, custom logos, notes, and **`DeshantarCam`** watermark.

### Batch Add GPS Stamp & Reports
- **Add GPS Stamp to Existing Media:** Pinned live preview with multi-select photo & MP4 video batch stamping, equal-size `Photos & Videos` / `Videos` pickers, custom location/date/time overrides, and live scale slider.
- **Exportable Field Reports:** Branded **PDF Photo Reports**, side-by-side **Before/After PDFs**, **Word (.doc)**, **CSV / Excel**, **Google Earth KML / KMZ**, and encrypted `.gmc` backups.

### Personalization, Privacy & OTA Updates
- **Themes & Accents:** `System`, `Dark`, `Light`, and **`True Black (AMOLED)`** modes paired with **5 selectable accent colors** (`Amber Gold`, `Sky Blue`, `Emerald`, `Coral Red`, `Pure White`).
- **Redesigned Settings:** Clean Pixel/iOS-style categorized cards with focused modal bottom sheets.
- **100% Local Privacy:** All photos, videos, GPS coordinates, and notes stay locally on your device. No account, no tracking, and no cloud uploads.
- **In-App Auto-Updater + Beta Channel:** Checks GitHub Releases for structured **What's New** changelogs (`New Features`, `Improvements`, `Bug Fixes`), downloads signed APKs with live progress, and supports an optional **Beta Updates** toggle in **Settings → Updates**.

---

## Installation

1. Download the latest signed APK from [**GitHub Releases**](https://github.com/Badri9th/DeshantarCam/releases/latest):
   - `DeshantarCam-release.apk`
2. Open the APK on your Android 10+ (API 29+) device and allow installation from your browser/file manager.
3. Future updates install cleanly **in-place** via the built-in updater — no uninstalling or data loss!

---

## Tech Stack
- **Language & UI:** Kotlin `2.3.20`, Jetpack Compose (`Material 3`), Navigation Compose, Lottie Compose `6.6.6`
- **Camera & Media:** AndroidX CameraX `1.4.2` (`core`, `camera2`, `lifecycle`, `video`, `view`, `effects`), Media3 `1.5.1`, ExifInterface `1.4.0`, Coil `2.7.0`
- **Maps & Location:** Google Play Services Location `21.3.0`, OSMDroid `6.1.20`
- **Utilities:** ZXing `3.5.3`, Kotlinx Serialization JSON `1.8.0`, Coroutines `1.10.2`

---

## Build Locally & Release Signing

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build signed release APK (requires keystore.properties locally)
./gradlew assembleRelease -PversionCode=21 -PversionName=1.5.2
```

### Automated GitHub Actions Releases
Configure these 4 secrets under **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64` — Base64-encoded release `.jks` keystore
- `KEYSTORE_PASSWORD` — Keystore password
- `KEY_ALIAS` — Key alias
- `KEY_PASSWORD` — Key password

Push any version tag to build, test, auto-generate structured changelogs, and publish automatically:
- **Stable release:** `git tag v1.6.0 && git push origin v1.6.0`
- **Beta pre-release:** `git tag v1.6.0-beta.1 && git push origin v1.6.0-beta.1` *(delivered only to users with **Beta Updates** enabled)*

---

## Developer

<div align="center">

**Badri Nath Choudhary** (`@Badri9th`)

[![GitHub](https://img.shields.io/badge/GitHub-Badri9th-181717?style=flat-square&logo=github)](https://github.com/Badri9th)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-Badri%20Nath%20Choudhary-0A66C2?style=flat-square&logo=linkedin)](https://www.linkedin.com/in/badri-nath-choudhary-9b15a61b8/)
[![Instagram](https://img.shields.io/badge/Instagram-@badri9th-E4405F?style=flat-square&logo=instagram&logoColor=white)](https://www.instagram.com/badri9th/)
[![Email](https://img.shields.io/badge/Email-badri9th@gmail.com-EA4335?style=flat-square&logo=gmail&logoColor=white)](mailto:badri9th@gmail.com)

<sub>Built with passion · Developed by <b>Badri9th</b></sub>

</div>
