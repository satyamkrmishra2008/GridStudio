# Privacy Policy — Grid Studio

**Last updated: 14 December 2026**

Grid Studio is a photo grid and drawing-reference tool for Android. This policy
describes exactly what the app does with your data. It is short because the app
does very little.

## Summary

Grid Studio processes your photos entirely on your device. It has no analytics,
no advertising, no trackers and no sign-in, and your photos are never uploaded
anywhere.

## What the app accesses

| Data | Why | Where it goes |
| --- | --- | --- |
| Photos you choose | To display the photo and draw a grid over it | Copied into private app storage so it can reopen later |
| Photos you take with the camera | Same as above | Copied into private app storage |
| Recent photos (last 20) | To reopen your last photo and offer a Recent list | Private app storage (`files/recents`), removable from Recent images |
| Grid and theme preferences | To remember your settings | Private app storage (`SharedPreferences`) |
| Images you save | To write the exported PNG to your gallery | `Pictures/Grid Studio` in your own storage |
| Images you share | To hand a PNG to the app you choose | A temporary cache file, readable only by the receiving app |

## What the app does not do

- It does not upload your photos, grid settings or device information anywhere.
- It does not contain advertising, analytics, crash-reporting or attribution SDKs.
- It does not read your photo library in the background. On Android 13 and newer
  the system photo picker hands the app only the single image you select.
- It does not track you across apps or build an advertising profile.
- It does not use the network. The app has no internet permission.

## Permissions

- **Camera** — requested only through the system camera intent, which does not
  require the `CAMERA` permission. No camera access happens without your action.
- **Write external storage** — requested only on Android 7–9 (API 24–28), where
  saving to the public Pictures folder requires it. Android 10 and newer use
  MediaStore and need no storage permission.

## Data retention

- The last 20 photos you use are kept as private copies in `files/recents` so the
  app can reopen the newest one after a restart. Older copies are pruned
  automatically, and you can clear all of them at any time from **Recent images
  → Clear all**.
- Photos are otherwise held in memory only while the editor is open.
- Shared files live in the app cache and are cleaned up by Android.
- Saved PNGs belong to you and remain in your gallery until you delete them.
- Clearing the app's storage in system settings removes everything else.

## Suggestion & feedback

The overflow menu's **Suggestion & feedback** item opens your own email app with
the developer address filled in. Nothing is sent automatically; you review and
send the message yourself. The app does not store the address or any message.

## Children

Grid Studio is a general-purpose creative tool and is not directed at children.
It collects no personal data from anyone.

## Changes

If this policy changes, the updated version will ship with the app and the date
above will change.

## Contact

Questions about privacy can be sent to the developer, Satyam Mishra, at
gridstudio.feedback@gmail.com.
