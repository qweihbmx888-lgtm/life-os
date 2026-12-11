# Nova Player — Replit Agent Instructions

## Product scope
- This branch contains a native Android Kotlin/Jetpack Compose local audio/video player prototype using AndroidX Media3.
- Preserve the current implementation unless a requested change requires otherwise.
- Do not claim this is a complete or exact Lark Player clone.
- Use original branding and assets; do not copy proprietary logos or protected artwork.

## Android behavior
- Inspect Gradle, manifest, permissions, MediaStore queries, and player lifecycle before editing.
- Use stable MediaStore IDs and content URIs. Handle empty libraries, deleted files, missing metadata, and permission denial.
- Handle Android API-level media permissions explicitly; audio and video access are not interchangeable.
- Treat foreground/background playback, MediaSession, notifications, audio focus, queues, playlists, shuffle, and repeat as distinct features requiring real implementation and tests.
- Never show fake library entries or simulate playback success.
- Every visible tab and control must work or be clearly marked unavailable.

## Visual quality
- Build a premium, clean, mobile-first interface with coherent typography, spacing, contrast, and touch targets.
- Support RTL and LTR intentionally if localization is introduced.
- Do not redesign unrelated screens during a focused bug fix.

## Completion gate
- Run the actual Gradle build and inspect its result. Confirm the APK exists and is downloadable before sharing it.
- Test permissions, playback, seeking, backgrounding, audio interruptions, and failure states on a device/emulator when available.
- Distinguish CI build success from physical-device installation testing. Never claim device testing unless performed.
- Report the exact build result, artifact path, tests run, tests not run, and known limitations.
- Never claim an APK works until the required checks pass.


## Project skills
- Reusable project skills are stored in `/.agents/skills/<skill-name>/SKILL.md`.
- Before a task, read the descriptions in the relevant skill files and use only those that match the requested work.
- For substantial changes, combine architecture, Android media engineering, Android release QA, security, and independent review skills as appropriate.
- Do not claim a skill was loaded unless you actually inspected its file.
