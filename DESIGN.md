# Teleprompter design

## Purpose

Operate-mode Android tool for confident delivery. Prioritise the live script and the solo speaker, then make dialogue, rehearsal and recording accessible without crowding the stage. Preserve the Polymorphic Studios dark/mint visual identity, offline features and existing script data.

## Hierarchy and tokens

- Background #111A21, raised surface #202C35, outline #35454E, foreground #F3F6F8, muted #A8B5C3, primary #83DFCF with dark foreground. Use mint for primary action, selection and live status, not every metadata label.
- Android system sans. Library title 26sp, section 18–20sp, card title 19sp, controls 14sp, metadata 12–13sp. Reading type remains user-configurable.
- Window margins 12/16/24dp; 8dp adjacent actions; 16dp section rhythm; 48dp minimum interactive targets. Native Button ripple and focus outline; text buttons for secondary actions. Card shape 13dp.
- Do not replace the stage with controls. Keep playback primary, progress visible, and conditional WPM controls. Record mode prioritises the record action. Less frequent tools live in labelled popup menus.

## Layout rules

- Library: scrollable search, import, filters and cards; one column below 680dp, two at 680dp, three at 1080dp. Search and import share a row from 720dp; content capped at 1240dp. Empty states reflect the active filter.
- Editor: title, format tools and text before footer. Footer has More (Share/Record), Settings and Start prompter. Text measure constrained to 880dp. Footer yields to IME; entry is preserved when rotating.
- Reader: portrait controls below stage; side controls in expanded windows or short wide windows. Side controls scroll, stage stays weighted. Full screen removes controls. Voice status separate from progress; fixed WPM time-left not shown in word-follow. Tools contains floating widget and conditional Studio preparation.
- Settings: horizontally scrollable tabs, grouping by task, preview stays visible beside scrollable controls on wide/short windows and above them in compact windows. Photos follow speaker assignments.
- Onboarding: bounded width, scrollable questions, native selection indicators, flexible label heights, anchored navigation.

## Verification

Window rules are tested in JVM tests. Native render, TalkBack, font scaling, IME, rotation and camera/recording need verification on actual Android phone and tablet; no screenshots are claimed from a desktop simulation.

## 1.5.5 mode separation

The primary audience is a solo presenter on a phone or tablet. Present is the primary library action; Rehearse is the separate secondary action for dialogue, rehearsal roles and app voices. Two independent progress values preserve positions. Recording is deliberately basic: camera preview, visible recording state, stop/save and latest-take review; no editing studio. Preserve the existing dark/mint brand and offline speech/Studio assets.

When using linked documents, do not silently replace local work. Show the first changed excerpt, give an offline saved-copy option, and preserve an unlinked backup before accepting remote text. Settings autosave and explain script-level scope. Onboarding test reports actual observations. Real-device acceptance remains required for reader, camera, speech, floating overlay and accessibility.

## 1.5.6 settings

Dedicated full-screen category navigation replaces the script-settings dialog. Compact windows show a category index and one scrollable page; expanded windows retain a scrollable rail beside the selected page. Done is anchored at the bottom. Five categories are Pacing, Appearance, Speakers & rehearsal, Display & hardware, Advanced. Reading modes and input readiness are explicit; settings that do not apply remain hidden or labelled. Speaker cards co-locate role, voice, preview, photo and colour. Settings autosave per script; reading presets and future-script defaults never transfer script text, links, progress or cast. Preview is read-only, supports three contexts and representative speaker passages. Use native default fonts and touch targets, visual theme samples, mint selected states, and no third-party branding in UX copy.

## 1.5.7 rehearsal and shared-file workflows

Keep the solo-presenter path unchanged. Rehearsal insights and memorisation belong to rehearsal, not live presentation or recording. Observed matched words are not equivalent to scrolled words, and neither represents pronunciation accuracy. Memorisation changes only the rendered text, preserving cue labels, dialogue attribution and the original script. Use an explicit reveal control and independent starting position. Insights are local and limited to 30 sessions per script. Shared-file sync is optional, provider-backed and user-driven: expose the saved copy, detect local/remote divergence, never silently overwrite, and preserve revision backups. No account or network dependency is introduced into offline reading.
