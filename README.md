<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" width="96" height="96" alt="Wallwidgy icon" />

# Wallwidgy

**A minimalist, high-performance Android wallpaper app built with Kotlin & Jetpack Compose.**

Browse 1,800+ curated mobile and desktop wallpapers, edit them live with optical effects, schedule automatic rotation, and sync favorites across devices — with no ads, tracking, or analytics SDKs.

<br />

[![Release](https://img.shields.io/github/v/release/not-ayan/Wallwidgy_Android?style=flat-square&color=1f1f1f&label=release)](https://github.com/not-ayan/Wallwidgy_Android/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-1f1f1f?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-1f1f1f?style=flat-square)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-1f1f1f?style=flat-square)](gradle/libs.versions.toml)
[![Build](https://img.shields.io/github/actions/workflow/status/not-ayan/Wallwidgy_Android/build.yml?branch=main&style=flat-square&color=1f1f1f&label=build)](https://github.com/not-ayan/Wallwidgy_Android/actions/workflows/build.yml)

<br />

[Download APK](https://github.com/not-ayan/Wallwidgy_Android/releases) · [Features](#features) · [Screenshots](#screenshots) · [Build Flavors](#build-flavors) · [Build from Source](#getting-started)

</div>

---

## Screenshots

### Phone

<table>
  <tr>
    <td align="center" width="20%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Home gallery" />
      <br /><sub><b>Home</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="Wallpaper details and color palette" />
      <br /><sub><b>Details & Palette</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Studio editor with Waves effect" />
      <br /><sub><b>Studio Effects</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="Auto rotate setup" />
      <br /><sub><b>Auto Rotate</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="Instant search modal" />
      <br /><sub><b>Search</b></sub>
    </td>
  </tr>
</table>

### Tablet

<table>
  <tr>
    <td align="center" width="50%">
      <img src="fastlane/metadata/android/en-US/images/tenInchScreenshots/1.png" alt="Tablet 5-column masonry grid" />
      <br /><sub><b>Adaptive Masonry Grid</b></sub>
    </td>
    <td align="center" width="50%">
      <img src="fastlane/metadata/android/en-US/images/tenInchScreenshots/2.png" alt="Tablet side-by-side detail viewer" />
      <br /><sub><b>Side-by-Side Viewer</b></sub>
    </td>
  </tr>
</table>

---

## Features

- **Adaptive Masonry Feed** — Fluid staggered layouts tailored for phones and tablets with Mobile / Desktop orientation filtering, category pills, shuffle order, and smooth hero transitions.
- **Studio Wallpaper Editor** — Crop, color-grade (brightness, contrast, saturation), and apply resolution-independent visual effects (**Atmosphere**, **Waves**, **Pixelate**, **Hexagons**, **Grid**, **Dot Grid**) with tap-to-fullscreen preview and hold-to-compare.
- **Detailed Metadata & Palettes** — Expandable details card with scene descriptions, resolution, art style, mood, tags, and a tap-to-copy color palette strip.
- **Auto-Rotation** — Schedule background rotation for Home, Lock, or separate screens from random picks, favorites, a category, a color tone, or any local folder via SAF.
- **Instant Search & Filtering** — Search across titles, categories, tags, series, moods, and colors, with live Desktop/Mobile result counts.
- **Community Gallery** — Optional account sign-in to browse, like, submit, and manage community wallpapers.
- **Privacy First** — Offline-first favorites, optional `1.1.1.1` / `8.8.8.8` DoH proxy fallback, custom index URLs, and **zero ads, tracking, or analytics SDKs**.

---

## Build Flavors

Wallwidgy ships two product flavors under the `distribution` dimension:

| Flavor | Audience | In-App GitHub Updater | On-Device Model Search | Universal APK |
| :--- | :--- | :---: | :---: | :---: |
| **`normal`** *(default)* | GitHub Releases / direct install | Included (`REQUEST_INSTALL_PACKAGES`) | Included (MediaPipe) | ~47 MB |
| **`fdroid`** | F-Droid / pure FOSS | Removed | Removed | ~2.7 MB |

The `fdroid` flavor omits `REQUEST_INSTALL_PACKAGES`, the GitHub updater UI/network logic, and `com.google.mediapipe:tasks-text` (along with its transitive `firebase-encoders`, `datatransport`, native JNI library, and runtime model download). Regular keyword, tag, category, series, mood, and color search work identically in both flavors.

---

## Getting Started

### Prerequisites

- **JDK 21+**
- **Android SDK** with `compileSdk 36` (`minSdk 24`, `targetSdk 36`)
- Included Gradle wrapper (`./gradlew`)

### Build Commands

```bash
# Normal flavor (default)
./gradlew assembleNormalDebug
./gradlew assembleNormalRelease
./gradlew testNormalDebugUnitTest

# F-Droid flavor
./gradlew assembleFdroidDebug
./gradlew assembleFdroidRelease
./gradlew testFdroidDebugUnitTest
```

### Release Signing

Release builds read optional signing credentials from environment variables:

- `RELEASE_KEYSTORE_PATH`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

When `RELEASE_KEYSTORE_PATH` is unset, release builds fall back to the debug signing key so anyone can compile from source.

---

## Project Structure

```text
app/src/
├── main/        # Shared Compose UI, editor, auto-rotate, networking, auth, community
├── normal/      # GitHub self-updater, REQUEST_INSTALL_PACKAGES, MediaPipe search
└── fdroid/      # Zero-dependency FOSS stubs (no self-updater, no MediaPipe)
```

---

## License

Released under the [MIT License](LICENSE).
