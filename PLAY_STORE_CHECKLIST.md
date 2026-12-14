# Google Play checklist — Grid Studio

Use this list before the first upload. Items marked **done** are already handled
in the project.

## Build and signing

- [x] `applicationId` is `com.satyammishra.gridstudio`
- [x] `versionCode 1`, `versionName "1.0.0"`
- [x] `minSdk 24`, `targetSdk 35`, `compileSdk 35`
- [x] Release build is minified (R8) and resource-shrunk
- [x] Signed with a dedicated 4096-bit RSA key (V2 + V3 signatures)
- [ ] Back up `keystore/gridstudio-release.jks` and `keystore.properties`
      somewhere safe and offline. Losing them means you cannot update the app.
- [ ] Build an Android App Bundle for Play: `./gradlew :app:bundleRelease`
      (Play requires AAB, not APK)

## Store listing

- [ ] App name: **Grid Studio**
- [ ] Short description (80 characters max)
- [ ] Full description (4000 characters max)
- [ ] At least 2 phone screenshots (16:9 or 9:16, min 320 px)
- [ ] Feature graphic 1024 × 500
- [ ] App icon 512 × 512 (export from `mipmap-xxxhdpi/ic_launcher.png`)
- [ ] Category: Art & Design (or Photography)
- [ ] Contact email address
- [ ] Privacy policy URL — host `PRIVACY.md` as a public web page

## Data safety form

- [ ] "Does your app collect or share any required user data types?" → **No**
      (photos are processed and stored on-device only)
- [ ] The app requests no network permission; photos are processed on-device
      and never transmitted
- [ ] No data is shared with third parties by the developer
- [ ] Recent photos are stored privately on-device and can be cleared in-app
- [ ] Suggestion & feedback opens the user's own email app; the app itself sends
      nothing and stores no contact details

## Content and policy

- [ ] Content rating questionnaire completed
- [ ] Target audience: 13+ (general creative tool)
- [ ] No ads declaration (app contains no ad SDK)
- [ ] No in-app purchases
- [ ] News app declaration: not a news app
- [ ] COVID-19 contact tracing declaration: not applicable
- [ ] Government app declaration: not applicable

## Permissions review

- [x] `WRITE_EXTERNAL_STORAGE` is limited to `maxSdkVersion="28"` and is used
      only to save exported PNGs on Android 7–9
- [x] No `INTERNET`, biometric, `READ_MEDIA_IMAGES`, `CAMERA`, location, contacts
      or sensor permissions. The platform reports an *implied*
      `READ_EXTERNAL_STORAGE` (maxSdk 28) because of `WRITE_EXTERNAL_STORAGE`;
      it is not declared separately and applies only to Android 7–9.
- [x] Photo picker handles image selection without broad storage access
- [x] Camera capture uses the system intent and a scoped FileProvider

## Technical checks

- [ ] Install the signed APK on a physical Android 14/15 device
- [ ] Verify `apksigner verify --print-certs` shows the expected certificate
- [ ] Test: pick photo, choose paper size and cell size, rotate device, change
      grid, apply effect, sample colour, save, share, toggle theme
- [ ] Test: after picking or capturing a photo, the portion picker appears; drag
      the fixed frame, pinch-zoom and pan the photo, cancel and confirm, and
      check the grid shows exactly the chosen region (no extra trimming). The
      frame must keep the paper's shape while the photo zooms, not resize.
- [ ] Test: the chosen portion, not the full photo, is what appears in Recents
      and what reopens after a cold start
- [ ] Test: open a photo, force-stop the app, relaunch — the photo reopens
- [ ] Test: three-dot → Recent images opens the sheet; Select toggles multi-select,
      tap and long-press select photos, Delete (n) and Clear all both show a
      confirmation dialog before removing anything
- [ ] Test: deleting one recent image and clearing all leave gallery copies alone,
      refresh the empty state, and do not restore the deleted photo after restart
- [ ] Test: pinch-zoom the canvas up to 8× — grid lines stay thin and fixed while
      cell positions and numbers keep their correct paper measurements
- [ ] Test: three-dot → Suggestion & feedback opens the email app addressed to
      gridstudio.feedback@gmail.com with a subject and body; cancel returns
- [ ] Verify no Account or Sign in entry appears anywhere in the app
- [ ] Verify A4 + 15 mm shows 14 × 20 cells with one number per row and column
- [ ] Verify Diagonal shows an X in every cell and Radial shows the centre cross
      plus corner rays, in both the preview and the exported PNG
- [ ] Verify numbers sit on translucent top/left ruler strips over the photo, stay
      readable while panning, keep the same small band size at 8× zoom instead of
      growing over the artwork, and appear at the paper edges in the exported PNG
- [ ] Test on Android 7 (API 24) or an emulator for the legacy save path
- [ ] Confirm the exported PNG matches the on-screen preview
- [ ] Check TalkBack labels on the toolbar, canvas and bottom actions

## Release track

- [ ] Create the app in Play Console
- [ ] Upload the AAB to Internal testing first
- [ ] Run a closed test with at least the required number of testers if the
      account is a new personal developer account
- [ ] Promote to Production after the test period
