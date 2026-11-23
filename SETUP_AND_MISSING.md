# Remaining Optional Items & Physical Device Checks

All required offline AI models, tokenizer files, Vosk speech model, GeoNames city gazetteer, bundled companion `.ogg` voice lines, Pica round launcher icons, Figma UI screens, fonts, icons, release signing, and signed release APK (`app/build/outputs/apk/release/app-release.apk`) are complete. Only the optional items and physical-device checks below remain.

---

## 1. Optional Companion Expressions & Phone TTS

1. **6-Expression Character Sprites** _(optional — Figma `pica_eyes_open` / `pica_eyes_closed` are active by default)_:
   - [ ] Drop all 6 (`512 × 512 px` transparent PNG) into `app/src/main/res/drawable-nodpi/`:
         `companion_idle.png`, `companion_listening.png`, `companion_thinking.png`, `companion_happy.png`, `companion_not_found.png`, `companion_error.png` (+ optional `companion_mouth_open.png`).
2. **Device Offline TTS Pack** _(optional phone setting to speak dynamic names)_:
   - [ ] On the Android phone: **Settings → System → Languages & input → Text-to-speech output → Speech Services by Google → Install voice data → English**.

---

## 2. Physical Device Verification

- [ ] Install on a real Android phone (with sample photos containing EXIF GPS + faces) and run instrumented tests:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
  $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
  .\gradlew.bat connectedDebugAndroidTest
  ```
- [ ] Long-press **Settings → Version** on the device and verify every asset row shows `Asset`:
      `Image: Asset | Text: Asset | Face: Asset | Vosk: Asset | Geo: Asset`.
