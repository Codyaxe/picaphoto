# Remaining Missing & Optional Items

All required offline AI models, tokenizer files, Vosk speech model, GeoNames city gazetteer, bundled companion `.ogg` voice lines, Figma UI screens, fonts, icons, and local debug build setup are complete. Only the items below remain.

---

## Target Folders (Remaining Only)

```text
app/src/main/res/
├── drawable-nodpi/
│   └── [ ] companion_*.png          # Optional: 6 expression override sprites
├── raw/
│   └── [x] greet.ogg ... error.ogg  # Bundled: all 9 companion voice clips
└── mipmap-*/                        # Bundled: Pica round launcher icons (ic_launcher)
```

---

## 1. App Launcher Icon & Release Signing

1. **Launcher Icon** (`app/src/main/res/mipmap-*/`):
   - [x] Generated `ic_launcher` and `ic_launcher_round` (Pica face in round violet-gradient circle) across `mdpi`–`xxxhdpi` + `mipmap-anydpi-v26`.
   - [x] Added `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"` inside `<application>` in [AndroidManifest.xml](app/src/main/AndroidManifest.xml).
2. **Release Keystore** (only needed when distributing signed `.apk`/`.aab` builds):
   - [ ] Generate a `.jks`/`.keystore` outside version control (`*.jks` and `*.keystore` are gitignored).
   - [ ] Add a `signingConfigs` block in [app/build.gradle.kts](app/build.gradle.kts) pointing to your keystore credentials.

---

## 2. Optional Companion Expressions, Voice Clips & Phone TTS

1. **6-Expression Character Sprites** _(optional — Figma `pica_eyes_open` / `pica_eyes_closed` are active by default)_:
   - [ ] Drop all 6 (`512 × 512 px` transparent PNG) into `app/src/main/res/drawable-nodpi/`:
         `companion_idle.png`, `companion_listening.png`, `companion_thinking.png`, `companion_happy.png`, `companion_not_found.png`, `companion_error.png` (+ optional `companion_mouth_open.png`).
2. **Custom Voice Clips** _(bundled in `app/src/main/res/raw/`)_:
   - [x] Added all 9 `.ogg` clips in `app/src/main/res/raw/` matching [VOICE_LINES.md](VOICE_LINES.md) (`greet.ogg`, `listening.ogg`, `searching.ogg`, `found_many.ogg`, `found_few.ogg`, `not_found.ogg`, `mic_denied.ogg`, `tts_missing.ogg`, `error.ogg`).
3. **Device Offline TTS Pack** _(phone setting to speak dynamic names)_:
   - [ ] On the Android phone: **Settings → System → Languages & input → Text-to-speech output → Speech Services by Google → Install voice data → English**.

---

## 3. On-Device Verification

- [ ] Install on a real Android phone (with sample photos containing EXIF GPS + faces) and run instrumented tests:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
  $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
  .\gradlew.bat connectedDebugAndroidTest
  ```
- [ ] Long-press **Settings → Version** on the device and verify every asset row shows `Asset`:
      `Image: Asset | Text: Asset | Face: Asset | Vosk: Asset | Geo: Asset`.
- [ ] Confirm no **Demo mode** banner appears in Settings or chip on Search.
