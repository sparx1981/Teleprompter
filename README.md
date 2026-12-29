# Teleprompter — Polymorphic Studios

Version 1.5.4

Refined library, editor, onboarding, settings and reader layouts. Window-width-based library columns and reader panels, persistent live settings preview, accessible native buttons, compact action menus and keyboard-aware editing. See [DESIGN.md](DESIGN.md).

Reader controls can automatically hide WPM buttons in word-follow mode (on by default, configurable per script under Pacing and for new scripts in setup). Fixed speed and pause-on-silence keep WPM controls, including when recognition falls back to fixed speed. Recording mode explains video and microphone capture, how to start and stop, and where takes are saved before requesting permissions.

Native Android autocue for phones and tablets (Android 7.0 / API 24 or newer). No account, subscription, analytics or network connection is required for locally stored scripts.

## Features

- Automatic branded launch screen with three sideways-scrolling typographic waveforms, mint introduction progress, adaptive phone/tablet layout and the “Created by Polymorphic Studios” credit. Respects disabled system animations on Android 8+.
- First-run, skippable setup walkthrough (also opens from **New script defaults** in the script library). Solo users choose pacing, display and review; multi-speaker users additionally create a named cast of 2–12 people, choose a practice role or all speakers, select/preview each installed offline voice, and assign application spoken parts (None, All, Specific parts). The final step offers an optional short test using the actual reader, with a return to the walkthrough to adjust settings. Both paths set pace, WPM, text size, countdown, mirroring, alignment and theme. Settings are copied into new and imported scripts, with a cast template available from **+ New**. Existing scripts retain independent settings, cast suggestions and progress. The walkthrough test uses a temporary script; only the untouched factory sample can be personalised on first launch. Open **Script settings** in an individual script to customise it.

- Script library: all/favourites/rehearsed filters, visible speaker names, create, edit, paste, search, add/remove favourites (existing pins migrate automatically), duplicate, delete, share and export as TXT. Changes auto-save; settings and reading position are per script.
- Import TXT, Markdown, DOCX, HTML and public HTTPS document links (including publicly accessible Google Docs export links). Android's document picker supports locally available cloud-provider files. Linked scripts store a remote text fingerprint and are checked before rehearsal or camera/floating entry; updates or verification failures require explicit user choice. Local changes are never silently overwritten. PDF text extraction is available on Android 15+ for PDFs containing selectable text. Imports have a 5 MB source limit and a 300,000-character script limit.
- Reader: adjustable 40–300 words/minute, text size, width, line spacing, reading guide, countdown, horizontal mirror, vertical flip, centre alignment, loop and three contrast themes. Touch to play/pause, drag to seek, scrub progress and move between paragraphs. Full-screen mode and landscape control panel. Tablet library uses two columns when space permits.
- Hardware control: space/enter/media play-pause toggles; volume and left/right keys adjust pace; up/down and page keys move by lines. Bluetooth keyboards and remotes that emit these keys can be used.
- Rehearsal: estimated duration, elapsed time, progress, completion count and most recent elapsed time saved per script. Optional **voice activity** mode pauses on silence; it uses microphone energy on-device. **Offline word-follow** uses a bundled English Vosk recognizer, highlights the next word and advances only on matched spoken words. It has a bounded skip/recovery window, and does not require an API key, account, internet or model download at runtime.
- Rich-text editor: select a range for bold, italic, underline, highlight, amber/mint text, larger headings or clear formatting. Formatting persists locally and appears in the reader. Insert visual and manual/timed pause cues. Markdown/Word/HTML imports are still plain text; TXT share/export does not preserve formatting.
- Dialogue: use line-leading `[SPEAKER: Alex]` or `Alex: dialogue` (conventional labels require two distinct speakers). Script settings are organised into Pacing, Display, Rig and Speakers tabs. In Speakers, choose None, All or Specific parts; Specific starts with every named speaker assigned to the app, and unchecked speakers remain human-readable. With None, choose which human lines to show and optionally show other speakers as visual context. All and Specific parts override that human-only focus. Optional speaker photos remain private and are shown only when assigned. Display offers standard theme, names only, dialogue only, or names and dialogue colours. WPM adjustments show the current and next values; word-follow disables fixed-WPM adjustments. Spoken partners use installed English Android text-to-speech voices that do not require a network connection. Choose a voice per role and preview it. Lower and higher pitch profiles are available; accent and quality labels use engine-reported metadata; users can confirm a gender label after previewing. Android does not expose standard gender metadata. The eight bundled Studio HQ voices appear first in the voice picker; automatic selection prefers Studio voices and installed device voices remain available as fallbacks. Eight British and American voices and their actual preview samples are included in the APK. No separate download is required. The model is prepared in private storage on first synthesis. Optional **Prepare Studio dialogue** pre-generates unique Studio passages assigned to the app before rehearsal; audio is cached locally (up to 64 MiB) and reused when still present. The button is hidden if no Studio passages are assigned. Rare names, acronyms or numbers absent from the English lexicon fall back to Android TTS with a message.
- Voice and dialogue are designed for rehearsal. A partner's turn stops recognition, plays the line and resumes afterwards, avoiding recognizer feedback. In-app recording now supports silence and word-follow pacing using a single AudioRecord shared with the soundtrack; video-only capture is combined with the AAC soundtrack after a take. Floating mode remains fixed-speed, because another application may own the microphone. Synthetic partner playback remains rehearsal-only.
- Capture: front-camera preference, native MP4 recording with microphone, 1080p if the device advertises that profile, and transparent text overlay that is not burned into the video. Android 10+ publishes takes to Movies/Teleprompter in the system gallery; older devices save to app-specific movie storage.
- Floating prompt: draggable/resizable foreground overlay over compatible camera or streaming apps. Android overlay permission is required; some apps prevent overlays. Voice activity pacing is disabled while recording or floating, to avoid microphone conflicts.

## Build

Open in Android Studio or install Android SDK platform 35 and use Gradle 8.9 with JDK 17:

```sh
gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. The provided sideload APK is debug-signed; a Play Store release needs a production signing strategy, store policy review and device testing. Do not commit signing keys.

## Validation

Thirty-nine JVM tests cover word counts and estimates, settings serialization, range clamping, Unicode decoding, DOCX paragraph extraction, import size limits, cue exclusion, speech matching, speaker/role filtering, onboarding branch selection, cast validation, preference round trips, role/voice mapping, and template creation. The initial APK was compiled and packaged against Android SDK 35 with D8, zipaligned and signature-verified. Physical-device / emulator interaction testing is still required, especially recording, overlay permissions, audio activity and tablet layouts.

## Scope

This initial implementation focuses on autocue and capture rather than full video editing. There is no AI-generated script, automatic captioning, OCR for scanned PDFs, automatic background cloud synchronisation, legacy DOC/RTF import, or imported-document formatting preservation. English word-follow accuracy varies with accent, noise, pronunciation and microphone, and requires real-device validation. Bundled Studio voices supplement Android voices. Phone performance, pronunciation, naturalness and A/V sync need physical-device validation before store distribution. The camera integration uses the platform's legacy camera API for broad compatibility; hardware/codec behaviour varies by device. The floating overlay uses a user-initiated special-use foreground service; Play distribution requires the appropriate declaration and review.

## Offline AI and third-party components

The Gradle build fetches and verifies the pinned Sherpa-ONNX 2.0.4 runtime. The build task downloads the official 40 MB Vosk small English model and checks its pinned SHA-256 before packaging it as an APK asset. Runtime speech uses the bundled model extracted to private storage. See the packaged third-party notices and licences. A complete native dependency notice review is required before Play distribution. No VoiceStudio source or non-commercial weights are incorporated.

## Walkthrough device QA checklist

- Clean install: branded splash → solo setup (4 steps) → finish; create a new script and confirm defaults.
- Upgrade from 1.1.0: onboarding appears once; confirm existing titles, text, progress and settings remain unchanged.
- Multi-speaker setup (6 steps): add 2–12 speakers, reject empty or duplicate names, choose own role or all; confirm voice assignments, test the real reader, return to adjust or skip the test and finish.
- Create a cast template and fill in dialogue. Confirm imported dialogue matches the chosen role by name; unmatched names remain all-speaker mode.
- Back, skip, cancel, rotate, interrupt and relaunch the walkthrough; ensure unfinished initial setup is restored and existing defaults are not changed by cancel.
- With a device lacking downloaded English TTS voices, confirm the setup can still proceed; install an offline voice, preview and save.
- Reopen Setup and change defaults; verify only newly created scripts inherit the changes.
- Verify all controls in phone portrait, phone landscape, tablet portrait and tablet landscape, including large accessibility text.

Physical device execution remains necessary. Verify All (audio-only), Specific (mixed human/device), None, interruption and resume, and the four settings tabs on small and large screens.

## 1.5.5 — presentation and rehearsal refinement

- Library cards provide separate **Present** and **Rehearse** actions, independent resume positions, direct favourites, and rehearsal progress. Live presentation always shows all speakers’ lines, disables app-spoken dialogue and does not count as a rehearsal.
- Editor includes text/format undo and redo within the editing session, reading preview and mode selection. Settings are saved per script; default setup still affects new/imported scripts only.
- Linked document checks can be skipped to use the saved copy. Replacing a changed version creates a local, unlinked backup and shows a first-difference excerpt before replacement.
- The reader gates Play on speech initialisation, identifies fixed-speed fallback, and offers retry, skip or pause when a partner voice fails. Live presentation has fewer controls; recording retains its Stop & save control.
- Basic recording includes a persistent REC timer, saving state and latest-take playback. There is no recording library or editing studio. On Android 10+, saved videos normally appear in Movies/Teleprompter.
- Script settings preview real text and rig mirroring; voice picker presents Studio options first, with preview and device-only voice labels. Twelve cast colours are distinct within a script. The walkthrough test reports observed progress, speech matching/detection, and partner playback rather than claiming untested capabilities.
- Floating prompt controls have larger touch targets and the window is constrained to screen bounds on move, resize and rotation. Repeat launches use a shorter branded splash.

Validation: 67 JVM tests passed; Android lint reported no issues (errors checked). ARM64 development APK compiled, zipaligned, and signature-verified: 188,794,809 bytes. Both offline model assets and Studio samples remain bundled. Physical Android phone/tablet interaction, speech recognition, camera/audio synchronisation, overlay placement and TalkBack remain to be validated on hardware. The APK is debug-signed, not a Play Store release bundle.

## 1.5.6 — Settings redesign

Script settings are now a full-screen category experience on phones, with persistent category navigation on expanded Android windows. The five sections are Pacing, Appearance, Speakers & rehearsal, Display & hardware, and Advanced. Settings autosave to the current script, while optional reading presets and new-script defaults explicitly exclude script content, progress and speaker assignments.

- Pacing explains the three modes, conditionally reveals fallback speed, supports exact numerical input and provides a time-limited local microphone/recognition test. Existing positions are retained; reader sessions save character anchors for unchanged rendered text.
- Appearance previews presentation, rehearsal and recording, with real-script representative speaker passages, expanded preview, visual theme swatches, fonts, reading guide options and immediate speaker-photo refresh. Recording uses light text for dark overlays.
- Rehearsal scenarios separate human dialogue, a single practice role and Studio partners. Advanced None/All/Specific assignments remain available. Previous role and assignment choices are retained. Each speaker card shows dialogue counts, photo, colour, voice and assignment; renaming remaps tags and formatting, and removing assigned dialogue creates a backup.
- The Studio voice picker offers selectable accent/gender filters and separate per-voice preview. Other device voices are collapsed by default. Rehearsal audio preparation reports actual cached passage counts. Audio preparation, previews and speech recognition remain local.
- Hardware settings contain mirror/flip preview, rehearsal looping, conditional controls, and optional remote-key handling and testing. Reset to defaults, Save as defaults and built-in/custom reading presets are available under Advanced.
- The 200 MB ARM64 APK target remains unchanged, with the same bundled speech and Studio assets. Voice-follow uses the existing English offline model. No cloud API, billing or payment flow has been introduced.

Native physical-device testing is still required: compact and expanded Android windows, large fonts, TalkBack, microphone permission and recognition, recording contrast, photo previews and remote buttons.

## 1.5.7 — Rehearsal insights, memorisation and shared scripts

- **Rehearsal insights** (script menu or rehearsal summary) saves up to 30 local sessions per script. Review active reader time, progress, completed passes, manual pauses, cue time and, when available, distinct recognised script words and matched words per minute including pauses. Scrolled text is not proof of speech; these are observations, not pronunciation or delivery grades. Sessions identify the script revision used.
- **Memorise** (script menu or editor's reading choices) hides 25%, 50% or 100% of human-spoken words with a Reveal/Hide control. Speaker labels and app-spoken partner dialogue remain visible. It starts at the beginning and does not overwrite the normal presentation or rehearsal position.
- **Document sync** (script menu or Import file → Open shared TXT) optionally links a UTF-8 or BOM-marked UTF-16 plain-text document via Android's document picker. Open a shared file from a compatible cloud provider or create one and link it. Check for changes manually or before reading; publish explicitly. Simultaneous changes are flagged, and replacing local or shared text preserves a local revision backup. Offline reading continues with the saved copy. Cloud propagation and cross-device availability depend on the provider; each device links the same document independently. Public web/Google Docs imports remain read-only linked snapshots, not native Google Docs editing.
- No account, API key, cloud speech service or new model download is required for rehearsal or memorisation. Shared file access requires the user's chosen provider and its permissions.

Validation: 84 JVM tests passed, including new metrics, masking, revision and conflict-handling tests. ARM64 debug APK signed and verified, 188,827,577 bytes; the bundled offline speech and Studio voices remain. Physical device and cloud-provider integration tests are still needed.

## 1.6.0 — Stage readiness and rehearsal workflow

- Shared per-script reader appearance with optional Present, Rehearse and Record overrides; pinned preview, separate preview context, restore shared and undo changes since opening settings. Global defaults remain shared and affect only future scripts.
- Optional presentation readiness summary (permission, pacing and document status), explicit fresh start or resume, and a searchable section picker that pauses the reader before jumping. Offline word follow can recover using a unique exact five-word final phrase within a bounded lookahead; ambiguous phrases never trigger the distant recovery rule.
- Local recording history migrates the previous latest take; play, compare sequentially, label, export a copy, remove history entries or confirm video deletion. Android may deny deletion of unavailable or externally managed files.
- Cleaner cards, debounced search, cached dialogue parsing and batches of 40 matching scripts; editor section search, aligned rehearsal speaker preferences, distinct import descriptions, individual walkthrough test statuses, and next-practice recommendations based on observed session data.
- Adaptive appearance and voice controls retain graphite/indigo, system/dark/light themes, Polymorphic Studios attribution and bundled offline voice/speech assets. Native device visual QA, camera/microphone, deletion and export verification remain release checks.

## 1.5.9 — Quick pacing and voice discovery

- Tap the pacing mode in the reader to switch between fixed speed, pause during silence, and offline word follow. Playback pauses until Play is pressed; recording/saving locks mode changes. The selected mode is per script, and temporary fixed-speed fallbacks are labelled with recovery options.
- Studio and Device voice tabs, combined gender/accent filters, selected-category opening, inline preview feedback and Android voice installation. Missing named device voices require an explicit replacement instead of silently switching speakers.
- Clearer reading estimates, rehearsal grouping, audio preparation counts and task-specific help. Pacing changes preserve position and split measured sessions to avoid mixing pacing modes. Partial-start sessions are excluded from comparative charts.
- Existing offline models, Polymorphic Studios branding, themes and app asset sizes are unchanged. No new neural engine investigation.

## 1.5.8 — Graphite & Indigo and rehearsal workflows

All 20 source-review recommendations have been addressed in the revised workflows:
- **Library:** unified Import script screen (file, link, shared plain-text document, paste); accessible settings, favourite and overflow icons; compact practice-history link is always visible; partial measured sessions are included in Rehearsed; clear search/show all actions.
- **Practice workspace:** direct presentation remains separate. Rehearse opens reading, memorisation, insights and recording; partial rehearsals have quick resume and a separate start-from-beginning action. History is accessible before the first rehearsal. Memorisation levels show examples.
- **Insights:** latest position/time/matched pace, measured sessions and completed passes, trend of up to eight comparable completed word-follow sessions for the current script revision and memorisation level, expandable detailed history.
- **Global settings:** follow system, dark or light application appearance; direct default pacing, reading appearance, rig settings, cast/voices and presets, plus optional walkthrough and help. Defaults affect new/imported scripts only. Each existing script retains its preferences and reading theme.
- **Design:** unified graphite/indigo tokens, accessible text and interactive boundary contrast, 48dp minimum control targets, larger playback/recording actions, status-aware disabled/focus/selected states, revised splash and launcher icon. Compact controls adapt to narrow windows and font scale; record stop remains available independently of secondary scrolling. WPM changes update the pace indicator without repeated toast messages.
- **Preserved:** offline speech recognition, bundled Studio voices, local history, document conflict and revision safeguards, Polymorphic Studios attribution and the 200 MB ARM64 APK target.

Validation: 90 JVM tests passed (84 previous + 6 added for themes, contrast, font-responsive layout, comparable trends and isolated future defaults); Android lint error check passed. Native phone/tablet rendering, TalkBack, real microphone/recording and cloud-provider interactions still need hardware testing. The APK is debug-signed for testing, not a Play Store release bundle.
