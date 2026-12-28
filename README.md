# Teleprompter — Polymorphic Studios

Native Android autocue for phones and tablets (Android 7.0 / API 24 or newer). No account, subscription, analytics or network connection is required for locally stored scripts.

## Features

- Script library: create, edit, paste, search, pin, duplicate, delete, share and export as TXT. Changes auto-save; settings and reading position are per script.
- Import TXT, Markdown, DOCX, HTML and public HTTPS document links (including publicly accessible Google Docs export links). Android's document picker supports locally available cloud-provider files. Linked scripts can be explicitly re-imported. PDF text extraction is available on Android 15+ for PDFs containing selectable text. Imports have a 5 MB source limit and a 300,000-character script limit.
- Reader: adjustable 40–300 words/minute, text size, width, line spacing, reading guide, countdown, horizontal mirror, vertical flip, centre alignment, loop and three contrast themes. Touch to play/pause, drag to seek, scrub progress and move between paragraphs. Full-screen mode and landscape control panel. Tablet library uses two columns when space permits.
- Hardware control: space/enter/media play-pause toggles; volume and left/right keys adjust pace; up/down and page keys move by lines. Bluetooth keyboards and remotes that emit these keys can be used.
- Rehearsal: estimated duration, elapsed time, progress, completion count and most recent elapsed time saved per script. Optional **voice activity** mode pauses on silence; it uses microphone energy on-device, not speech recognition or word matching.
- Capture: front-camera preference, native MP4 recording with microphone, 1080p if the device advertises that profile, and transparent text overlay that is not burned into the video. Android 10+ publishes takes to Movies/Teleprompter in the system gallery; older devices save to app-specific movie storage.
- Floating prompt: draggable/resizable foreground overlay over compatible camera or streaming apps. Android overlay permission is required; some apps prevent overlays. Voice activity pacing is disabled while recording or floating, to avoid microphone conflicts.

## Build

Open in Android Studio or install Android SDK platform 35 and use Gradle 8.9 with JDK 17:

```sh
gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. The provided sideload APK is debug-signed; a Play Store release needs a production signing strategy, store policy review and device testing. Do not commit signing keys.

## Validation

Six JVM tests cover word counts and estimates, settings serialization, range clamping, Unicode decoding, DOCX paragraph extraction and import size limits. The initial APK was compiled and packaged against Android SDK 35 with D8, zipaligned and signature-verified. Physical-device / emulator interaction testing is still required, especially recording, overlay permissions, audio activity and tablet layouts.

## Scope

This initial implementation focuses on autocue and capture rather than full video editing. There is no AI-generated script, automatic captioning, speech-to-word tracking, OCR for scanned PDFs, automatic cloud synchronisation, legacy DOC/RTF import, or rich-text formatting preservation. The camera integration uses the platform's legacy camera API for broad compatibility; hardware/codec behaviour varies by device. The floating overlay uses a user-initiated special-use foreground service; Play distribution requires the appropriate declaration and review.
