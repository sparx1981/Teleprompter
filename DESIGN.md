# Teleprompter design — Graphite & Indigo

## Purpose and direction
Operate-mode Android tool for confident delivery. The solo presenter owns the primary path: select a script and Present immediately. Rehearsal, memorisation, recording and history live in a distinct practice workspace. Retain local/offline processing, script revision safeguards and Polymorphic Studios attribution. Physical usage ranges from a dim stage to a bright tablet workspace, so app appearance follows the system unless Dark or Light is selected. Reading theme is separately controlled per script.

## Colour system
The source of truth is AppPalette.java; native Android light/dark style resources match its accent and background.

| Role | Dark | Light |
|---|---|---|
| Background | #101318 | #F5F6FA |
| Panel | #1C222C | #FFFFFF |
| Primary ink | #F4F5F9 | #191D28 |
| Secondary ink | #A9B3C3 | #535E70 |
| Indigo accent | #878DF5 | #4449A8 |
| On accent | #101318 | #FFFFFF |
| Interactive outline | #657487 | #788292 |
| Decorative line | #343E4C | #D9DDE7 |
| Selected surface | #292E4B | #E8E9FF |
| Warning | #F4BD68 | #8C5200 |
| Recording/error | #FF747C | #B12635 |

Primary and secondary text exceed 4.5:1 on their intended surfaces. Interactive outlines exceed 3:1. Selected filters use indigo tint/outline rather than a second filled primary. Avoid colour-only status. Reader colours white/amber/cream remain independent of chrome; user-defined rich formatting retains its stored semantics. The editor uses more readable variants of explicit rich-text colours in light mode. Splash uses the theme palette, sideways text wave animation, creation attribution, and reduced-motion preference. Launcher icon matches indigo.

## Type, layout and controls
Android system sans; title 24–26sp, sections 18–20sp, script title 19sp, actions 14sp, labels 12–14sp. Minimum target 48dp; primary reader/record actions 56dp. Icon utilities 48dp with 24dp artwork and explicit accessibility labels. Gap 8dp, section rhythm 16dp, panel corners 13dp. Use raised panels and clear outline for controls, subtle divider for non-interactive surfaces. State-aware background and text colours, keyboard focus, ripple, disabled/loading states. Recording stop is red with a text label. Avoid duplicate navigation.

Library one/two/three-column layout responds to effective width at larger font scales. Header contains attribution and settings; New script and Import script share a row where space permits. Search, filters, cards with Present, Rehearse, practice history and Edit. Quick resume is visible for partially read scripts. On a narrow screen or large font, key action groups stack; compact reader secondary controls scroll while Play/Reveal and recording Stop stay reachable. Expanded Android windows retain a side reader panel and adaptive per-script settings navigation; large font prefers compact settings navigation.

## Task flows
- Import: file, public link, shared plain-text document, or paste text. Provider-backed shared document access is optional; native Google Docs links are read-only imports.
- Rehearse: practise reading from the beginning, resume an incomplete rehearsal, memorise with three levels, insights, record and review a take. Back returns to the practice workspace. Present remains direct and uses all human lines. Memorisation starts independently and never changes regular reading progress.
- Insights: latest session first, local measured-session count and completed passes, comparable completed word-follow sessions only when the script revision and memorisation level match, expandable details; no accuracy/fluency score.
- Settings: application theme, direct default pacing/appearance/hardware, speaker preferences, reusable reading presets, optional setup walkthrough and help/about. Defaults apply only to future scripts; per-script settings remain autosaved. Speaker rehearsal audio preparation remains with speakers. Settings use preview of real or example text.
- Editor autosaves text; Done returns to library. Reading mode selection leads directly to Present or the rehearsal workspace. Do not silently overwrite linked scripts; preserve revision backups and explicit publish.
- Reader pace is a 48dp interactive selector with a chevron. Changing mode pauses until Play, preserves the current script anchor, and is locked during recording or saving. Temporary fallback is explicitly labelled and recoverable. Remove duplicate Tools items when direct navigation is visible.

## Voice chooser and recovery
Studio voices and Device voices are always visible as two categories. Studio remains recommended, Android voices are offline-only and identified with user-confirmed gender or Unlabelled. Combined filters, selected-category opening, inline preview status, persistent row focus and explicit device voice replacement. A named device voice cannot silently default to another. Device settings are available through Install more voices; refresh after installation. 

## Verification
Automated layout, contrast, preference isolation, comparable-session criteria and prior regression tests. Native visual inspection and interaction on actual phone/tablet, TalkBack, large fonts, microphone and recording, and document-provider testing remain required; no device/emulator available in build environment. No new raster assets or model downloads are introduced.
