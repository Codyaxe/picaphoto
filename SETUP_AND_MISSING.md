# Setup & Missing Assets Checklist

Current runtime mode: **Full Offline Models & Data Ready** (`MobileCLIP-S1` encoders + BPE tokenizer, `MobileFaceNet` face embedder + ML Kit face detection, `Vosk` offline English ASR, `GeoNames` 34,248-city gazetteer, and Figma UI/sprites/fonts are all bundled; **Demo Mode** is completely off!).

---

## Status Overview

| Component | Status | Location / Notes |
|---|---|---|
| **1. MobileCLIP-S1 Encoders & BPE Tokenizer** | **Done** | `image_encoder_int8.tflite` (22.79 MB), `text_encoder_int8.tflite` (62.26 MB), `clip_vocab.json`, `clip_merges.txt` in `app/src/main/assets/models/` |
| **2. MobileFaceNet Face Embedder** | **Done** | `mobilefacenet.tflite` (3.80 MB, 128-D embeddings) in `app/src/main/assets/models/` + ML Kit Face Detection |
| **3. Vosk Offline Speech Recognition** | **Done** | `app/src/main/assets/models/vosk-model-small-en-us/` (`am/`, `conf/`, `graph/`, `ivector/`) |
| **4. GeoNames City Gazetteer** | **Done** | `app/src/main/assets/geo/cities.bin` (1.15 MB, 34,248 global cities) |
| **5. UI Design, Fonts, Icons & Figma Pica Sprites** | **Done** *(optional expressions pending)* | All 12 Figma screens, 4 `gotham_rounded_*.ttf` fonts, vector icons, and `pica_eyes_open.png` / `pica_eyes_closed.png` / `bg_*.png` are bundled |
| **6. Companion Voice Clips & Offline TTS** | **Optional / Device setup** | Optional `.ogg` clips in `app/src/main/res/raw/` (device offline English TTS pack still required on phone) |
| **7. App Launcher Icon & Release Keystore** | **Missing** | Needed in `app/src/main/res/mipmap-*/` + `AndroidManifest.xml` (`android:icon`) and release `signingConfigs` |
| **8. Local Build Env & Debug APK** | **Done** *(on-device check pending)* | `local.properties` present; `testDebugUnitTest assembleDebug` passes |

---

## Target Folder Structure (`[x]` = Done, `[ ]` = Missing/Optional)

```text
app/src/main/
├── assets/
│   ├── models/
│   │   ├── [x] image_encoder_int8.tflite      # Step 1: MobileCLIP-S1 visual tower (22.79 MB)
│   │   ├── [x] text_encoder_int8.tflite       # Step 1: MobileCLIP-S1 text tower (62.26 MB)
│   │   ├── [x] clip_vocab.json                # Step 1: CLIP BPE token -> ID map (49,408 entries)
│   │   ├── [x] clip_merges.txt                # Step 1: CLIP BPE merge rules
│   │   ├── [x] mobilefacenet.tflite           # Step 2: MobileFaceNet embedder (3.80 MB, 128-D)
│   │   └── [x] vosk-model-small-en-us/        # Step 3: Offline English ASR model (am, conf, graph, ivector)
│   └── geo/
│       └── [x] cities.bin                     # Step 4: GeoNames k-d tree binary (34,248 cities)
└── res/
    ├── [x] font/                              # Gotham Rounded (book, light, medium, bold)
    ├── [x] drawable/                          # 43 vector icons exported from Figma
    ├── drawable-nodpi/
    │   ├── [x] pica_eyes_open.png             # Figma Pica sprite (active via PicaFigmaCompanionSkin)
    │   ├── [x] pica_eyes_closed.png           # Figma Pica blink sprite
    │   ├── [x] bg_header_cherry.png
    │   ├── [x] bg_onboarding.png
    │   ├── [x] sample_lake_dusk.jpg
    │   └── [ ] companion_*.png                # Step 5 (Optional): 6-expression override sprites
    ├── raw/
    │   ├── [x] keep.xml
    │   └── [ ] greet.ogg ... error.ogg        # Step 6 (Optional): Custom recorded voice clips
    └── [ ] mipmap-*/                          # Step 7: App launcher icons (MISSING)
```

---

## Step 1: MobileCLIP Image & Text Encoders + Tokenizer — DONE

All 4 files have been converted from `MobileCLIP-S1` (`datacompdr`, 256×256) using WSL2 (`~/picaphoto-venv`) and verified in LiteRT Python + Gradle packaging:
- [x] `app/src/main/assets/models/image_encoder_int8.tflite` (**22.79 MB**, `[1, 256, 256, 3] float32` → `[1, 512] float32`, `0.9829` cosine similarity vs PyTorch)
- [x] `app/src/main/assets/models/text_encoder_int8.tflite` (**62.26 MB**, `[1, 77] int32` → `[1, 512] float32`, `0.9990–0.9991` cosine similarity vs PyTorch)
- [x] `app/src/main/assets/models/clip_vocab.json` (**49,408 entries**)
- [x] `app/src/main/assets/models/clip_merges.txt`

If you ever need to regenerate them (e.g., to switch to `MobileCLIP-S0`):
```bash
# Inside WSL2 (Debian/Ubuntu)
source ~/picaphoto-venv/bin/activate
cd "/mnt/c/Users/Windows 10/Documents/Coding Projects/PicaPhoto"
python3 tools/convert_mobileclip_to_litert.py \
  --model MobileCLIP-S1 \
  --pretrained datacompdr \
  --image-size 256 \
  --out-dir app/src/main/assets/models
```

---

## Step 2: MobileFaceNet Model (Face Embedding for People Clustering) — DONE

**Done**:
- [x] Bundled ML Kit Face Detection (`com.google.mlkit:face-detection:16.1.7`) packaged via Gradle.
- [x] `app/src/main/assets/models/mobilefacenet.tflite` (**3.80 MB**, Qualcomm AI Hub float32 dual-input NCHW `[1, 3, 112, 112]` RGB `[0, 1]` → `[2, 128]` embeddings; `LiteRtFaceEmbedder` auto-detects NCHW/multi-input layout and normalizes embeddings to 128-D `int8`).

---

## Step 3: Vosk Offline Speech Recognition Model (Voice Search) — DONE

**Done**:
- [x] `app/src/main/assets/models/vosk-model-small-en-us/` contains `am/`, `conf/`, `graph/`, `ivector/`, and `README` directly at root (`VoskSpeechRecognizerEngine` extracts this tree to internal storage on first mic use).

---

## Step 4: GeoNames Global City Dataset (`cities.bin`) — DONE

**Done**:
- [x] Built [app/src/main/assets/geo/cities.bin](app/src/main/assets/geo/cities.bin) using `tools/build_gazetteer.py` (**1,181.8 KB** / **34,248 cities** with admin region names from `admin1CodesASCII.txt`; loaded by `OfflineGeocoder.kt` into a 3D spherical k-d tree). GeoNames CC BY 4.0 attribution is included in Settings → About.

---

## Step 5: Companion Character Art, Fonts & UI Design — DONE (Optional sprites remaining)

**Done**:
- [x] All 12 Figma screens implemented in Jetpack Compose (`Onboarding`, `Home`, `Photos`, `Album`, `Chat Mode`, `Expanded Chat Mode`, `Search Result`, `See All Search Result`, `Voice Search`, `Photo View`, `Camera`, `Settings`) + `Indexing` + `People`.
- [x] Design tokens (`DesignTokens.kt`), 43 vector icons (`AppIcons.kt` / `res/drawable/*.xml`), and Gotham Rounded font family (`res/font/gotham_rounded_{book,light,medium,bold}.ttf`).
- [x] Figma Pica character sprites (`res/drawable-nodpi/pica_eyes_open.png`, `pica_eyes_closed.png`) and headers/backgrounds (`bg_header_cherry.png`, `bg_onboarding.png`, `sample_lake_dusk.jpg`), wired through `PicaFigmaCompanionSkin` in `CompanionSkinProvider.kt`.

**Optional (only if replacing Figma open/closed-eye blinking with 6 separate mood sprites)**:
- [ ] Drop all 6 into `app/src/main/res/drawable-nodpi/` (`companion_idle.png`, `companion_listening.png`, `companion_thinking.png`, `companion_happy.png`, `companion_not_found.png`, `companion_error.png`, plus optional `companion_mouth_open.png`). `CompanionSkinProvider` auto-switches to `SpriteCompanionSkin` when all 6 exist.

---

## Step 6: Companion Voice Recordings & Offline TTS Data — OPTIONAL / DEVICE SETUP

**Current state**: Uses speech bubble + Android's built-in offline `TextToSpeech` voice (`res/raw/` only contains `keep.xml`).

1. **Optional Custom Voice Clips** (`app/src/main/res/raw/`):
   - [ ] Record `.ogg` (Ogg Vorbis or Opus, mono, normalized to `-16 LUFS`) for any or all of the 9 IDs in [VOICE_LINES.md](VOICE_LINES.md):
     `greet.ogg`, `listening.ogg`, `searching.ogg`, `found_many.ogg`, `found_few.ogg`, `not_found.ogg`, `mic_denied.ogg`, `tts_missing.ogg`, `error.ogg`.
2. **Device Offline TTS Pack** (needed on-device to speak dynamic names like *"Found 4 photos with Ana in Boracay"*):
   - [ ] On the Android phone: **Settings → System → Languages & input → Text-to-speech output → Speech Services by Google → Install voice data → English** (offline voice).

---

## Step 7: App Launcher Icon & Release Signing — MISSING

1. **Launcher Icon** (`app/src/main/res/mipmap-*`):
   - [ ] Right-click `app/src/main/res` in Android Studio → **New → Image Asset** → generate `ic_launcher` and `ic_launcher_round`.
   - [ ] Add `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"` inside `<application>` in `app/src/main/AndroidManifest.xml`.
2. **Release Keystore** (only needed when distributing signed `.apk`/`.aab` builds):
   - [ ] Generate a `.jks`/`.keystore` outside version control (`*.jks` and `*.keystore` are already gitignored).
   - [ ] Add a `signingConfigs` block in `app/build.gradle.kts` pointing to your keystore credentials.

---

## Step 8: Local Build Env & On-Device Verification — PARTIAL

- [x] `local.properties` configured (`sdk.dir`).
- [x] Unit tests & debug APK build pass with `MobileCLIP-S1` bundled (`.\gradlew.bat testDebugUnitTest assembleDebug`).
- [ ] Run on a real Android device (with sample photos containing EXIF GPS + faces) and run instrumented tests:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
  $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
  .\gradlew.bat testDebugUnitTest assembleDebug connectedDebugAndroidTest
  ```
- [ ] Check **Settings → Version (long-press)** on the phone after adding Steps 2–4 so every row in the debug panel shows `Asset`:
  `Image: Asset | Text: Asset | Face: Asset | Vosk: Asset | Geo: Asset`.
- [ ] Confirm the **Demo mode** banner in Settings and chip on Search disappear once all models/data are added.
