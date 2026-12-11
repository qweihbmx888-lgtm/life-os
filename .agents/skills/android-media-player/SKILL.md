---
name: android-media-player
description: Use for native Android audio/video libraries, MediaStore, AndroidX Media3 playback, playlists, background playback, audio focus, and system media controls.
---
# Android Media Player
- Use Android APIs and AndroidX Media3 where suitable; inspect existing dependency versions before changing them.
- Query local media through MediaStore using stable IDs and content URIs; handle empty libraries, deleted files, duplicates, and missing metadata.
- Request only necessary media permissions and handle Android API changes explicitly. Audio and video access are separate concerns.
- Manage player lifecycle, audio focus, noisy-audio events, playback errors, seek, queue, repeat, and shuffle coherently.
- Background playback requires correct foreground media service, MediaSession, notification, manifest declarations, and lifecycle handling.
- Verify screen-off playback, headset/Bluetooth controls, app backgrounding, interruptions, rotation, and process recreation.
- Use original branding/assets; do not copy proprietary logos or protected artwork.
- Every visible tab and control must work or be clearly marked unavailable.
