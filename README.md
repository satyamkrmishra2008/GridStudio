# Grid Studio

Grid Studio turns any photo into a drawing reference. Load a picture, shape the
grid until the proportions are easy to read, sample colours straight from the
image, apply a look, then save or share the result.

Built as a native Android app in Java with Material 3. No ads, no analytics, no
trackers and no sign-in. Photos never leave the device.

## Screenshots

<p align="center">
  <img src="docs/screenshots/editor.png" alt="Grid Studio editor with a translucent numbered ruler and fixed-width grid over a photo" width="24%" />
  <img src="docs/screenshots/grid.png" alt="Grid controls for paper size, cell size, line weight and colours" width="24%" />
  <img src="docs/screenshots/recents.png" alt="Recent images sheet with thumbnails, Select, Clear all and Close" width="24%" />
  <img src="docs/screenshots/menu.png" alt="Overflow menu showing Recent images and Suggestion and feedback" width="24%" />
</p>

<p align="center"><sub>Browser preview of the interface; screenshots are illustrative.</sub></p>

## Features

- **Photo input** — Android photo picker (no storage permission on Android 13+)
  and the system camera through `FileProvider`.
- **Portion picker** — after picking or capturing a photo, a fixed crop frame
  shaped like the sheet's drawing area lets you choose exactly how much of the
  picture goes into the grid. Drag the frame to move it, or pinch to zoom and
  pan the photo underneath; the frame itself never changes size or shape. The
  chosen portion becomes the photo saved to Recents.
- **Paper and cells** — pick A5, A4, A3, A2, A1, A0 or a custom sheet in
  portrait or landscape, then choose a cell size in millimetres (10–50 mm).
  The cell count is derived from the real sheet, so A4 with 15 mm cells is
  always 14 × 20 — the same reference you can measure with a ruler.
- **Grid controls** — show/hide the grid, adjustable line weight, 10 colour
  presets, cell numbers on translucent ruler strips over the top and left
  edges, both diagonals in every cell, and radial guides (centre cross plus
  rays to the corners).
- **Effects** — 12 deterministic pixel effects (mono, sepia, invert, warm, cool,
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

## Requirements

- Android Studio Ladybug or newer (AGP 8.7.3)
- JDK 17
- Android SDK Platform 35 and Build-Tools 35.0.0
- minSdk 24, targetSdk 35

## Build

```bash
# Debug
./gradlew :app:assembleDebug

# Release (signed)
./gradlew :app:assembleRelease
```

`local.properties` must point at your SDK:

```properties
sdk.dir=C:/path/to/Android/sdk
```

Release signing is read from `keystore.properties` at the repository root:

```properties
storeFile=keystore/gridstudio-release.jks
storePassword=…
keyAlias=gridstudio
keyPassword=…
```

If the file is missing, the release build still compiles but is unsigned. Keep
both the keystore and the properties file out of version control.

The signed APK is written to `app/build/outputs/apk/release/app-release.apk`.

For Google Play, build an App Bundle instead:

```bash
./gradlew :app:bundleRelease
```

## Live preview

`preview/` contains a dependency-free browser mock of the app that mirrors the
same colours, strings, grid renderer, effects and k-means palette logic. It is
handy for reviewing the UI without an emulator:

```bash
node preview/serve.js
# then open http://127.0.0.1:8787/
```

Saving or sharing in the preview downloads a real PNG.

## Project layout

```
app/src/main/java/com/satyammishra/gridstudio/
├── GridStudioApp.java        Application, applies the saved theme
├── MainActivity.java         Single activity, picker/camera/save/share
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
│   └── PhotoLibrary.java     Private recents folder (last 20 photos)
└── ui/                       Canvas view, sheets and RecyclerView adapters
```

## Design notes

- The activity is configuration-change aware; the ViewModel survives rotation so
  the photo is never decoded twice.
- The picker only grants access to a photo for the current session, so every
  opened photo is copied to `files/recents` (JPEG, 1920 px long edge) before it
  is shown. For a newly picked or captured photo, the copy is the portion chosen
  in the crop step, so Recents and cold-start restore reopen the same view. The
  newest copy is reopened on launch and the folder is pruned to 20 items.
  Deleting individual images or clearing the folder only removes files inside
  `files/recents`; gallery copies are untouched. If the last-photo pointer names
  a deleted file it is cleared as well, so the empty state returns safely.
- The editor draws grid lines with a fixed screen-pixel width derived from the
  line-weight preference, while `ImageStore.render` keeps the physical
  millimetre width. That keeps the on-screen guides hairline-thin at 8× zoom
  without changing cell geometry, measurements or exported output.
- The app has no account or sign-in step. The overflow menu's Suggestion &
  feedback item hands the developer address to the device's email app; nothing
  is sent or collected by the app itself.
- `PaperLayout` is the single source of truth for page geometry. It converts
  millimetres to pixels once, then both the canvas and the export use the same
  full-bleed page rectangle, cell grid and label strips, so on-screen and saved
  output cannot drift apart.
- Number labels sit on translucent ruler strips over the top and left edges of
  the photo, each centred on the cell it names. The strips let the image show
  through. In the editor they are pinned to the visible screen edges and keep a
  small, fixed screen size at every zoom level, so the numbers stay readable
  without growing into a wide band over the artwork. Exported PNGs keep the
  printed strips along the paper edges. The portion picker uses the paper
  aspect, which is why the chosen crop is not trimmed again on the sheet.
- Effects are integer pixel transforms, so output is bit-identical across
  devices and needs no native libraries.
- The palette engine samples at most 96 px wide and runs a fixed 10 iterations,
  keeping extraction well under a second on low-end hardware.

## Licence

Copyright © 2026 Satyam Mishra. All rights reserved.

This repository is made publicly viewable for portfolio and evaluation purposes
only. No permission is granted to copy, reproduce, modify, distribute, publish,
sublicense, sell, or create derivative works from any part of this project
without the author's prior written permission. See [LICENSE](LICENSE) for the
full terms.
