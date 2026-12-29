# Ayra

Android voice assistant (Kotlin + Jetpack Compose).

## What it is
- Offline wake word (`hey jarvis` / `ok jarvis` / `jarvis`) via Vosk
- Real-time voice conversation via Gemini Live (`gemini-3.1-flash-live-preview`)
- Animated orb UI (standby/listening/thinking/speaking)
- 8 built-in voices (default: Kore)
- Name and language settings (auto / English / বাংলা) injected into the live prompt; speaks Bengali and English
- Live captions (input + output transcription) and a reviewable transcript history (last 100 lines)
- Per-tool permission switches (screen control, type text, open app, open url, call contact) and an in-memory audit log viewer
- Phone-control tools via AccessibilityService (inspect/tap/type/scroll/press) plus direct tools (open app/url, media, volume, flashlight, alarm, timer, call, set voice)
- Safety guards: blocked finance/credential apps, sensitive-field blocking, risky-action confirmation, 25-step budget, 5s tool timeout, in-memory audit log

## Build
Open in Android Studio / build with Gradle:

```bash
./gradlew assembleDebug
```

Requires Android SDK (`minSdk 26`, `targetSdk 34`) and a Gemini API key configured in the app settings.

## Notes
- `local.properties` is intentionally ignored (machine-specific SDK path).
- Gemini API key is stored on-device using EncryptedSharedPreferences.
