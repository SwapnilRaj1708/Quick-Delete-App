# SwipeDeleteGallery (Android)

Minimal, modern gallery focused on **fast review + safe “delete” queue**.

### What it does
- **Timeline + Folders**: reads photos/videos via `MediaStore` (like a normal gallery)
- **Sort + Filter**: newest/oldest/largest + images/videos toggles (work together)
- **Nice scrolling**: shows the **current date** overlay while you scroll
- **Viewer**: fast swipe, **instant** left/right arrow jumps, pinch-to-zoom images, plays videos
- **Queue instead of delete**: “Queue” moves the item into a pending list
- **Deferred move**: queued items are moved into `DELETED <folder>` when:
  - you swipe through **10 more** items in the viewer, or
  - you leave the viewer, or
  - the app is backgrounded/killed (best-effort)

### Permissions note (Android reality)
Reading media is straightforward. **Moving media** is restricted on Android 11+:
- If you enable **All Files Access** (`MANAGE_EXTERNAL_STORAGE`), the app can move queued items **in the background**.
- Otherwise, Android will show a **one-time approval prompt** (system dialog) to allow moving the queued items.

### How to open
This repo contains a normal Gradle/Android project (no Gradle wrapper JAR committed here).
- Open the repo in **Android Studio**
- Let it **sync Gradle** / generate the wrapper locally if prompted
- Run on a device (recommended) or emulator
