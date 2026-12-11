---
name: android-release-qa
description: Use for Android Gradle builds, permissions, CI pipelines, APK artifact verification, device checks, and release readiness.
---
# Android Release QA
- Inspect Gradle wrapper, Android Gradle Plugin, Kotlin, SDK levels, manifest, and CI workflow before editing.
- Reproduce failures from logs and fix the actual first cause; do not guess.
- Run the exact build and relevant unit/lint tests, then inspect their results.
- Confirm the APK exists, is non-empty, has expected package/version, and is downloadable. A ZIP artifact is not an installable APK.
- Distinguish CI build success from emulator or real-device testing. Never claim a phone install unless performed.
- Test permission grant/denial/limited access and supported Android API levels.
- Keep debug/release signing separate and do not publish without authorization.
- Handoff exact artifact, commit, build result, tests run/not run, and known limitations.
