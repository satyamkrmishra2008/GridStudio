# Grid Studio

Turn a photo into a drawing reference sized for your paper. Grid Studio runs offline on Android 7.0 and later. It has no ads, analytics or account requirement.

**[Download Grid Studio 1.0.2 for Android](https://github.com/satyamkrmishra2008/GridStudio/releases/download/v1.0.2/GridStudio-1.0.2.apk)** · [Release notes](https://github.com/satyamkrmishra2008/GridStudio/releases/tag/v1.0.2) · [Privacy policy](PRIVACY.md)

## Screenshots

<p align="center">
  <img src="docs/screenshots/editor.png" alt="A numbered drawing grid over a mountain landscape" width="24%" />
  <img src="docs/screenshots/crop.png" alt="The A4 crop retains the entire matching image" width="24%" />
  <img src="docs/screenshots/effects.png" alt="Effect thumbnails and strength control" width="24%" />
  <img src="docs/screenshots/palette.png" alt="Photo colours with hex codes and percentages" width="24%" />
</p>

## Grid measurements

Choose a target cell size in millimetres. Grid Studio fits whole rows and columns to the sheet and shows the resulting cell width and height. For example, A4 at a 15 mm target gives 14 columns and 20 rows. Each cell measures 15.00 × 14.85 mm.

Exported PNG files include physical dimensions. For accurate print sizing, use a viewer that respects PNG density, select the matching paper and print at 100% without scaling. Check a test print with a ruler.

## Features

- **Photo input** — Android photo picker (no storage permission on Android 13+)
  and the system camera through `FileProvider`.
- **Crop** — start with the largest area that fits the paper. Pinch to zoom and drag to adjust the crop.
- **Paper and cells** — choose A5 through A0 or custom dimensions, switch orientation and adjust target spacing from 10 to 50 mm.
- **Grid controls** — show/hide the grid, adjustable line weight, 10 colour
  presets, cell numbers on translucent ruler strips over the top and left
  edges, both diagonals in every cell, and radial guides (centre cross plus
  rays to the corners).
- **Effects** — Original plus 11 effects (mono, sepia, invert, warm, cool,
  vintage, punch, fade, posterize, sketch, vignette) with a strength blend.
- **Palette extraction** — deterministic k-means over a downscaled copy of the
  photo; tap a swatch to use it as the grid colour.
- **Pixel colour sampler** — tap anywhere on the canvas to read the exact source
  pixel, then copy the hex or apply it to the grid.
- **Canvas** — pinch zoom, pan, double-tap reset, and a preview drawn by the
  same renderer used for export. On screen the grid stroke stays a thin, fixed
  width while zooming, so it never becomes a thick band; the saved or shared
  image still uses the true millimetre line weight.
- **Save and share** — exports PNG to `Pictures/Grid Studio` through MediaStore
  (or the legacy path on Android 7–9) and shares through a FileProvider cache.
- **Themes** — Material 3 light and dark palettes with a persisted toggle.
- **Recent images** — the last 20 photos are copied into the app's private
  storage, so the newest reopens automatically after a full restart. They live
  in the three-dot overflow menu rather than on the main screen. The Recent
  images sheet supports opening a photo, Select/Cancel multi-select, Delete (n),
  and Clear all; both destructive actions ask for confirmation first.
- **Suggestion & feedback** — the overflow menu opens the phone's email app with
  the dedicated feedback address (`gridstudio.feedback@gmail.com`) already filled in,
  so users can send ideas or report a problem without leaving the app flow.
- **About and privacy** — plain-language in-app sheets.

## Build

Use JDK 17 and Android SDK Platform 36. The included Gradle 8.11.1 wrapper runs Android Gradle plugin 8.10.1. Set `ANDROID_HOME` or configure `sdk.dir` in a local `local.properties` file.

```sh
./gradlew :app:assembleDebug
./gradlew :app:lintRelease :app:assembleRelease :app:bundleRelease
```

On Windows, run `.\gradlew.bat` in place of `./gradlew`. Release builds are unsigned unless a private `keystore.properties` supplies `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Use the project root or pass `-PsigningRoot=/path/to/signing-folder`. Keep the properties and signing key out of Git.

## Verification

The 1.0.2 release was tested on a physical Android 11 phone. The editor restored the selected photo after a cold start. In the A4 test, all 32 interior grid lines were within 0.36 pixels of the calculated positions along the measured scan lines.

Run the standalone geometry and PNG checks with JDK 17 from the repository root.

```sh
src=app/src/main/java/com/satyammishra/gridstudio
javac -encoding UTF-8 -d build "$src/model/PaperSpec.java" "$src/model/GridSettings.java" "$src/io/PrintPng.java" tools/ReleaseChecks.java
java -Djava.awt.headless=true -cp build com.satyammishra.gridstudio.io.ReleaseChecks
```

## Browser preview

Run `node preview/serve.js` and open http://127.0.0.1:8787/ to explore the interface. This separate mockup illustrates the editor. Use the Android app to check crop behavior and print dimensions.

## Project layout

```
app/src/main/java/com/satyammishra/gridstudio/
├── GridStudioApp.java        Application, applies the saved theme
├── MainActivity.java         Editor, picker, camera, save and share
├── CropActivity.java         Portion picker shown after pick/capture
├── EditorViewModel.java      Bitmap pipeline, effect tokens, grid revision
├── Prefs.java                Theme, grid and last-photo preferences
├── model/
│   ├── PaperSpec.java        ISO paper sizes, orientation, custom millimetres
│   └── GridSettings.java     Paper + cell size, derived columns/rows
├── imaging/
│   ├── PaperLayout.java      Page, full-bleed area, label strips and cells
│   ├── GridRenderer.java     One renderer for preview and export
│   ├── EffectsEngine.java    12 pure pixel effects + strength blend
│   └── PaletteEngine.java    Deterministic k-means palette extraction
├── io/
│   ├── ImageStore.java       Decode/EXIF, render, MediaStore, FileProvider
│   ├── PrintPng.java         PNG physical dimensions
│   └── PhotoLibrary.java     Private recents folder (last 20 photos)
└── ui/                       Canvas view, sheets and RecyclerView adapters
```

## Local storage

Grid Studio keeps up to 20 recent images in private storage. New copies use PNG and older JPEG copies remain readable. The working photo is limited to 1920 pixels on its longest edge. Deleting a recent image leaves exported gallery copies intact.

## Licence

Copyright © 2026 Satyam Mishra. All rights reserved.

This repository is made publicly viewable for portfolio and evaluation purposes
only. No permission is granted to copy, reproduce, modify, distribute, publish,
sublicense, sell, or create derivative works from any part of this project
without the author's prior written permission. See [LICENSE](LICENSE) for the
full terms.
