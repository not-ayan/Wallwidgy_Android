# Wallwidgy

Wallwidgy is a modern, high-performance Android wallpaper application built entirely in Kotlin and Jetpack Compose. It features a Material Design 3 interface, responsive staggered grids, offline favorites, auto-rotation, community wallpapers, and a built-in wallpaper editor with visual effects.

You can download pre-compiled APKs from the [Releases](https://github.com/not-ayan/Wallwidgy_Android/releases) page. Unsigned testing APKs are built by GitHub Actions on the [Build Workflow](https://github.com/not-ayan/Wallwidgy_Android/actions/workflows/build.yml) page.

## Features

- **Staggered Grid View**: Fluid masonry layout with smooth loading skeletons, category pills, and Mobile/Desktop filtering.
- **Search & Filtering**: Search wallpapers by title, category, tags, series, mood, and colors.
- **In-App Wallpaper Editor**: Crop, color adjustments (brightness, contrast, saturation), and stylized visual effects (Atmosphere, Waves, Pixelate, Hexagons, Grid, Dot Grid) with tap-to-fullscreen preview and hold-to-compare.
- **Auto-Rotation**: Scheduled rotation from favorites, catalog categories, or a local SAF folder.
- **Community Gallery**: Optional account sign-in to browse, like, submit, and manage community wallpapers.
- **Local Favorites & Downloads**: Offline-first favorites with direct Home, Lock, Both, or system picker apply flows.

## Build Flavors

The project has two product flavors under the `distribution` dimension:

- **`normal`** *(default, GitHub Releases)*: Includes the optional GitHub in-app updater (`REQUEST_INSTALL_PACKAGES`) and optional on-device concept search powered by MediaPipe.
- **`fdroid`** *(F-Droid / FOSS build)*: Excludes the in-app updater, `REQUEST_INSTALL_PACKAGES`, and MediaPipe (`firebase-encoders`, `datatransport`, native JNI library, and runtime model download).

## Getting Started

### Prerequisites

- JDK 21+
- Android SDK with `compileSdk` 36 (`minSdk` 24, `targetSdk` 36)
- Gradle wrapper (included)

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

Release builds read optional signing credentials from environment variables (`RELEASE_KEYSTORE_PATH`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`). When unset, release builds fall back to the debug signing key so anyone can build from source.

## License

This project is licensed under the [MIT License](LICENSE).
