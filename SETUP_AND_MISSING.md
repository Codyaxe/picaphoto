# Missing Models, Data, Assets & Step-by-Step Setup

Right now, `app/src/main/assets/` does not exist yet, so Picaphoto runs in **Demo Mode** (deterministic hash vectors, stub speech engine, 12-city Philippine fallback gazetteer, procedural Canvas companion avatar).

This checklist covers **every missing file, model, dataset, and asset** needed for the full production app, in order.

---

## Target Folder Structure (What You Need to Add)

```text
app/src/main/
├── assets/
│   ├── models/
│   │   ├── image_encoder_int8.tflite      # Step 1: MobileCLIP visual tower
│   │   ├── text_encoder_int8.tflite       # Step 1: MobileCLIP text tower
│   │   ├── clip_vocab.json                # Step 1: CLIP BPE token -> ID map
│   │   ├── clip_merges.txt                # Step 1: CLIP BPE merge rules
│   │   ├── mobilefacenet.tflite           # Step 2: Face embedding model
│   │   └── vosk-model-small-en-us/        # Step 3: Offline English ASR model
│   │       ├── am/
│   │       ├── conf/
│   │       ├── graph/
│   │       └── ivector/
│   └── geo/
│       └── cities.bin                     # Step 4: GeoNames k-d tree binary
└── res/
    ├── drawable-nodpi/                    # Step 5: Final character sprites (6 + 1 optional)
    │   ├── companion_idle.png
    │   ├── companion_listening.png
    │   ├── companion_thinking.png
    │   ├── companion_happy.png
    │   ├── companion_not_found.png
    │   ├── companion_error.png
    │   └── companion_mouth_open.png       # optional lip-flap overlay
    ├── raw/                               # Step 6: Optional recorded voice lines (.ogg)
    │   ├── greet.ogg
    │   ├── listening.ogg
    │   ├── searching.ogg
    │   ├── found_many.ogg
    │   ├── found_few.ogg
    │   ├── not_found.ogg
    │   ├── mic_denied.ogg
    │   ├── tts_missing.ogg
    │   └── error.ogg
    └── mipmap-*/                          # Step 7: App launcher icons
```

---

## Step 1: MobileCLIP Image & Text Encoders + Tokenizer (Semantic Search)

**Missing files**:
- `app/src/main/assets/models/image_encoder_int8.tflite`
- `app/src/main/assets/models/text_encoder_int8.tflite`
- `app/src/main/assets/models/clip_vocab.json`
- `app/src/main/assets/models/clip_merges.txt`

**Expected tensor contract** (verified by `LiteRtEncoders.kt`):
- `image_encoder_int8.tflite`: input `[1, 256, 256, 3]` (RGB in `[0, 1]` float32 or quantized int8), output `[1, 512]` L2-normalized embedding.
- `text_encoder_int8.tflite`: input `[1, 77]` int32 CLIP BPE token IDs, output `[1, 512]` L2-normalized embedding.

**How to build them**:
> **Important for Windows**: `litert-torch` (formerly `ai-edge-torch`) only ships Linux `x86_64` wheels and cannot be installed on native Windows Python. Run this step inside **WSL2** (or Linux / Google Colab):

1. Open your WSL2 shell (e.g., `wsl -d Debian` or `wsl -d Ubuntu`) and navigate to the project:
   ```bash
   cd "/mnt/c/Users/<YourUser>/Documents/Coding Projects/PicaPhoto"
   python3 -m venv ~/picaphoto-venv
   source ~/picaphoto-venv/bin/activate
   mkdir -p ~/pip_tmp && TMPDIR=~/pip_tmp pip install --no-cache-dir --extra-index-url https://download.pytorch.org/whl/cpu torch torchvision open-clip-torch litert-torch
   rm -rf ~/pip_tmp
   ```
   *(Using CPU-only PyTorch avoids downloading ~5 GB of CUDA libraries that aren't needed for LiteRT conversion and can fill WSL's small `/tmp` tmpfs.)*
2. Run the included converter script:
   ```bash
   python3 tools/convert_mobileclip_to_litert.py \
     --model MobileCLIP-S1 \
     --pretrained datacompdr \
     --image-size 256 \
     --out-dir app/src/main/assets/models
   ```
   *(Use `--model MobileCLIP-S0` for a smaller/faster model or `--model MobileCLIP-S1` for higher accuracy.)*
3. Confirm all 4 files were written to `app/src/main/assets/models/`.

---

## Step 2: MobileFaceNet Model (Face Embedding for People Clustering)

**What already works**: Bundled ML Kit Face Detection (`com.google.mlkit:face-detection:16.1.7`) is already packaged via Gradle and detects face bounding boxes offline.  
**Missing file**:
- `app/src/main/assets/models/mobilefacenet.tflite`

**Expected tensor contract** (verified by `LiteRtFaceEmbedder` in `LiteRtEncoders.kt`):
- Input `[1, 112, 112, 3]` RGB normalized to `[-1, 1]` via `(pixel - 127.5) / 128.0` (float32 or quantized int8).
- Output `[1, 192]` float32 or int8 embedding (the app L2-normalizes and quantizes to int8 for storage).

**How to add it**:
1. Export or convert a pre-trained MobileFaceNet model (112×112 RGB input, 192-D embedding output) to `.tflite`.
   - Note: If your MobileFaceNet outputs 128-D or 512-D instead of 192-D, `LiteRtFaceEmbedder` reads the output tensor dimension dynamically (`outputShape.last()`), and `FaceClusterer` works with any consistent dimension — just clear old DB face data (`Settings → Delete all local data`) when switching models.
2. Save the file at `app/src/main/assets/models/mobilefacenet.tflite`.

---

## Step 3: Vosk Offline Speech Recognition Model (Voice Search)

**Missing folder**:
- `app/src/main/assets/models/vosk-model-small-en-us/`

**How to add it**:
1. Download `vosk-model-small-en-us-0.15.zip` (~40 MB) from `https://alphacephei.com/vosk/models`.
2. Extract it so `am/`, `conf/`, `graph/`, and `ivector/` sit **directly** inside `app/src/main/assets/models/vosk-model-small-en-us/` (do not leave an extra nested `-0.15` directory).
3. `VoskSpeechRecognizerEngine` expects 16 kHz mono PCM from `AudioRecord` and extracts this folder to internal storage once on first mic use.

---

## Step 4: GeoNames Global City Dataset (`cities.bin`)

**Current state**: `OfflineGeocoder.kt` falls back to 12 built-in Philippine cities.  
**Missing file**:
- `app/src/main/assets/geo/cities.bin`

**How to build it**:
1. Download from GeoNames (`https://download.geonames.org/export/dump/`):
   - `cities15000.zip` (unzip to get `cities15000.txt`)
   - `admin1CodesASCII.txt` (for state/province names)
2. Run the included builder script:
   ```powershell
   python tools\build_gazetteer.py `
     --cities path\to\cities15000.txt `
     --admin1 path\to\admin1CodesASCII.txt `
     --out app\src\main\assets\geo\cities.bin
   ```
3. Verify `app/src/main/assets/geo/cities.bin` exists (~1–2 MB). Keep the GeoNames CC BY 4.0 attribution (already included in Settings → About).

---

## Step 5: Final Companion Character Art & UI Theme

**Current state**: `MockupCompanionSkin` draws a procedural anime avatar with Compose `Canvas`, and `DesignTokens.kt` uses a soft pastel lavender/rose/mint Material 3 mockup theme.

1. **Character Sprites** (drop into `app/src/main/res/drawable-nodpi/`):
   - Required (all 6 must be present for `CompanionSkinProvider` to auto-switch to `SpriteCompanionSkin`):
     - `companion_idle.png`
     - `companion_listening.png`
     - `companion_thinking.png`
     - `companion_happy.png`
     - `companion_not_found.png`
     - `companion_error.png`
   - Optional lip-flap overlay:
     - `companion_mouth_open.png`
   - Specs: `512 × 512 px` PNG or lossless WebP, transparent background, bottom-center aligned, consistent head position across all 6 files.
2. **Final UI Design Tokens**:
   - Edit `app/src/main/java/com/picaphoto/ui/design/DesignTokens.kt` (colors, typography, shapes, spacing) and `AppIcons.kt` (icons).
   - Full slot/token reference is in [DESIGN_HANDOFF.md](DESIGN_HANDOFF.md).

---

## Step 6: Companion Voice Recordings & Offline TTS Data

**Current state**: Uses speech bubble + Android's built-in offline `TextToSpeech` voice.

1. **Optional Custom Voice Clips** (`app/src/main/res/raw/`):
   - Record `.ogg` (Ogg Vorbis or Opus, mono, normalized to `-16 LUFS`) for any or all of the 9 IDs in [VOICE_LINES.md](VOICE_LINES.md):
     `greet.ogg`, `listening.ogg`, `searching.ogg`, `found_many.ogg`, `found_few.ogg`, `not_found.ogg`, `mic_denied.ogg`, `tts_missing.ogg`, `error.ogg`.
2. **Device Offline TTS Pack** (needed on-device to speak dynamic names like *"Found 4 photos with Ana in Boracay"*):
   - On the Android phone: **Settings → System → Languages & input → Text-to-speech output → Speech Services by Google → Install voice data → English** (offline voice).

---

## Step 7: App Launcher Icon & Release Signing

1. **Launcher Icon** (`app/src/main/res/mipmap-*`):
   - Right-click `app/src/main/res` in Android Studio → **New → Image Asset** → generate `ic_launcher` and `ic_launcher_round`.
   - Add `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"` inside `<application>` in `app/src/main/AndroidManifest.xml`.
2. **Release Keystore** (only needed when distributing signed `.apk`/`.aab` builds):
   - Generate a `.jks`/`.keystore` outside version control (`*.jks` and `*.keystore` are already gitignored).
   - Add a `signingConfigs` block in `app/build.gradle.kts` pointing to your keystore credentials.

---

## Step 8: Local Build Env & Verification

1. Copy `local.properties.example` → `local.properties` and set `sdk.dir`.
2. Rebuild and install on a real device (with sample photos containing EXIF GPS + faces):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
   $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
   .\gradlew.bat testDebugUnitTest assembleDebug connectedDebugAndroidTest
   ```
3. Check **Settings → Version (long-press)** on the phone to verify every row in the debug panel switches from `Fallback` to `Asset`:
   `Image: Asset | Text: Asset | Face: Asset | Vosk: Asset | Geo: Asset`.
4. Confirm the **Demo mode** banner in Settings and chip on Search are gone.
