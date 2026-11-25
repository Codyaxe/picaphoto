# Picaphoto

**Picaphoto** is a 100% offline, AI-assisted Android photo search app with an original anime-style voice companion. All indexing, semantic retrieval, reverse geocoding, face grouping, speech recognition, and voice synthesis run on-device — even in airplane mode.

## Features

### 1. Offline AI Companion & Conversational Search
- **Home Companion**: Pica greets you by your custom display name (when set) with a responsive pointing speech bubble (`Hello! I'm Pica, your offline AI Companion`), animated blink/mouth expressions, and recent photo previews.
- **Pica AI Chat Mode**: Expandable and swipeable conversational search drawer that adapts cleanly to the on-screen keyboard (`imePadding` + auto-scroll), supports typing with an inline **Send** button (`ImeAction.Send`), and presents photo result bubbles with a **See All** expansion drawer.
- **Natural Query Parsing & Semantic Search**: Combines offline **MobileCLIP** (`image_encoder_int8.tflite` + `text_encoder_int8.tflite`) vector similarity with on-device date-range parsing (`yesterday`, months, years), place/city matching, and named person filtering.
- **Offline Push-to-Talk Voice Search**: Powered by bundled **Vosk** (`vosk-model-small-en-us`) streamed strictly in RAM; accumulates multi-segment transcripts, supports **Auto-Send** after a brief pause or manual **Send** / **Cancel** buttons, and pairs with companion audio/TTS voice replies.
- **See All Results Overlay**: Full-screen swipe-down drawer with **Sort**, **Filter** (with-place toggle), and **View** (2/3/4 column grid) organizer controls.

### 2. Gallery, Albums, Places, GIFs & Videos
- **Unified Organizer (`Sort / Filter / View`)**: Swipeable bottom organizer sheet supporting sorting by Date or Name (Ascending/Descending), filtering by Place, Date range / Year, or Named People, and switching between 2-, 3-, and 4-column grids.
- **DCIM Folder-Based Albums & Custom Albums**: Automatically groups photos by their DCIM subfolder / MediaStore bucket (`Camera`, `Screenshots`, etc.) while supporting creating, renaming, deleting local index entries, and multi-select moving of photos into custom albums stored in Room.
- **Media Categories**:
  - **All Photos & Dates**: Grouped cleanly by year or alphabetical section.
  - **Places**: Reverse-geocodes photo GPS EXIF coordinates offline against the bundled GeoNames `cities.bin` gazetteer (`ACCESS_MEDIA_LOCATION`).
  - **GIFs**: Detects animated GIFs (`image/gif`), tags grid tiles with a `GIF` badge, shows a dedicated empty state when none are present, and plays animated GIFs in the viewer.
  - **Videos**: Queries `MediaStore.Video.Media` (`READ_MEDIA_VIDEO`), renders cached video frame thumbnails with duration badges, shows a dedicated empty state / permission prompt when needed, and plays videos in-app.
- **Swipeable Category Drawers**: All category drawers (Photos, Places, Albums, Dates, GIFs, Videos, People, Settings) support dragging down from the top header/chevron pill or tapping the downward chevron to return Home.

### 3. On-Device AI People & Face Grouping
- **Face Detection & Clustering**: Detects faces using bundled Google ML Kit Face Detection, computes face embeddings with **MobileFaceNet** (`mobilefacenet.tflite`), and clusters faces locally with DBSCAN without uploading anything or performing identity recognition.
- **Pinpointed Circular Face Portraits**: Crop circles around each detected face bounding box (`bbox`) so People tiles and detected-face strips frame faces cleanly.
- **Full-Screen Person Detail & Management**: Tapping a person opens a dedicated full-screen child view with a top-left Back button, a horizontally scrollable **Detected faces** strip, a 3-column **Photos** grid scoped to that person, and tools to **Rename**, **Merge** groups, **Split** individual faces out, or **Delete all face data**.

### 4. Photo & Video Viewer
- **Scoped Prev/Next Navigation**: Left/right arrows step strictly through the active collection (See All search results, Album, Category, or Person gallery) rather than jumping outside it.
- **Pinch-to-Zoom & Pan**: Pinch up to `5×`, double-tap to toggle `1× ↔ 2.5×`, drag to pan when zoomed, and tap the live zoom pill to reset.
- **In-App Playback & Metadata Sheet**: Plays animated GIFs and videos inside the viewer, shares media (`image/*` or `video/*`), inspects date/location/detected-people tags, and removes items from the local search index.

### 5. Built-In Camera2 Viewfinder
- **Self-Contained In-App Camera**: Live `TextureView` preview powered by Camera2 (never redirects to an external camera app) with front/back camera switching, aspect ratio cycling (`3:4`, `4:3`, `1:1`), composition grid toggle, shutter flash animation, and direct MediaStore JPEG capture with automatic background indexing.

### 6. Personalization, Settings & Privacy
- **Personal Settings**: Customize your **Display Name** (personalizes Pica's greeting), choose **App Theme** (`System`, `Light`, or `Dark`, with dark-mode fade-to-black transitions), and toggle **Companion Voice** and **Auto-Send after speaking**.
- **Privacy & Permissions**: Dedicated management for **Photo Gallery**, **Video Library**, **Location Metadata**, **Microphone**, and **Camera** permissions, plus automatic fallback to Android System App Settings (**Open App Permissions**) if the OS suppresses a denied permission dialog.
- **Gallery Indexing & Debug Controls**: WorkManager background scanner with live progress, speed (`photos/s`), Pause/Resume, **Scan Now**, **Index only while charging**, Re-index / Delete all local data actions, and a hidden performance telemetry panel (long-press About).

## Key Properties

- **Offline by construction**: No `INTERNET` or `ACCESS_NETWORK_STATE` permissions in the merged manifest (explicitly stripped via `tools:node="remove"`), no analytics, no Firebase, no Play Services model downloads.
- **Privacy first**: Audio is streamed in RAM only and never written to storage. Photo paths, face vectors, and voice transcripts are never logged. Face grouping is on-device clustering only (no identity recognition); all names are user-given.
- **Bundled offline AI + graceful fallback**: Full MobileCLIP (`image_encoder_int8.tflite`, `text_encoder_int8.tflite`), MobileFaceNet (`mobilefacenet.tflite`), Vosk (`vosk-model-small-en-us`), and GeoNames (`cities.bin`) assets are bundled in `app/src/main/assets/`. If model assets are ever omitted in a custom build, deterministic fallback encoders activate automatically.
- **Zero-logic design & character swaps**: See [DESIGN_HANDOFF.md](DESIGN_HANDOFF.md) and [VOICE_LINES.md](VOICE_LINES.md).
- **What is missing & full setup checklist**: See [SETUP_AND_MISSING.md](SETUP_AND_MISSING.md).

## Setup & Building

### 1. Prerequisites

- **JDK 17** (required by AGP 8.13.2 / Gradle 8.13)
- **Android SDK** with `compileSdk = 36` (`android-36`), Build-Tools `35.0.0+`, and `minSdk = 29`
- **Android Studio** (Meerkat / Narwhal or newer) or Gradle CLI (`./gradlew`)
- **Python 3.10+** (only needed if converting MobileCLIP weights or building the GeoNames gazetteer)

### 2. Environment Configuration

1. **Android SDK (`local.properties`)**:
   - Opening the project in Android Studio generates `local.properties` automatically.
   - For CLI builds, copy `local.properties.example` to `local.properties` and set `sdk.dir` to your Android SDK path.
2. **Shell / Tooling Environment (`.env`)**:
   - Copy `.env.example` to `.env` and fill in `JAVA_HOME`, `ANDROID_HOME`, and (if generating assets) your GeoNames paths.
   - Both `local.properties` and `.env` are ignored by `.gitignore`.
   - Picaphoto uses **no cloud API keys** and declares **no network permissions**.

### 3. Build & Test

1. Open the project root in **Android Studio** and let Gradle sync via `gradle/libs.versions.toml`, or run from the terminal:
   - **PowerShell (Windows)**:
     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
     $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
     .\gradlew.bat testDebugUnitTest assembleDebug
     ```
   - **Bash (macOS / Linux)**:
     ```bash
     export JAVA_HOME=/path/to/jdk-17
     export ANDROID_HOME=/path/to/Android/Sdk
     ./gradlew testDebugUnitTest assembleDebug
     ```
2. Build the signed, R8-minified **Release APK** (`app/build/outputs/apk/release/app-release.apk`, requires `signing.properties` + keystore):
   - **PowerShell (Windows)**:
     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
     $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
     .\gradlew.bat assembleRelease --no-daemon
     ```
   - **Bash (macOS / Linux)**:
     ```bash
     export JAVA_HOME=/path/to/jdk-17
     export ANDROID_HOME=/path/to/Android/Sdk
     ./gradlew assembleRelease --no-daemon
     ```
   *(Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`)*
3. Run the instrumented Room test on an emulator or device: `./gradlew connectedDebugAndroidTest`

### 4. Install & Run on Phone or Emulator

#### Option A: Physical Android Phone (USB)

1. Enable **Developer options → USB debugging** on your phone and connect it via USB.
2. Install and launch the debug APK:
   ```powershell
   $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
   & $adb install -r "app\build\outputs\apk\debug\app-debug.apk"
   & $adb shell am start -n com.picaphoto/.MainActivity
   ```

#### Option B: Android Emulator (`Medium_Phone_API_37.0`)

1. Start the emulator from **your own terminal** (or Android Studio **Device Manager**):
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone_API_37.0
   ```
   > **Windows port exclusion fix**: If launching fails with `ERROR | It seems too many emulator instances are running on this machine`, Windows Hyper-V/WinNAT has reserved ports `5554–5584` (check with `netsh interface ipv4 show excludedportrange protocol=tcp`). Either launch on a free port pair:
   >
   > ```powershell
   > & "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone_API_37.0 -ports 5850,5851
   > ```
   >
   > Or permanently move Windows' dynamic port range in an **Administrator** PowerShell (then reboot):
   >
   > ```powershell
   > netsh int ipv4 set dynamicport tcp start=49152 num=16384
   > ```
2. Once booted to the Android home screen, install and launch PicaPhoto:
   ```powershell
   $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
   & $adb -s emulator-5850 shell am force-stop com.picaphoto
   & $adb -s emulator-5850 install -r "app\build\outputs\apk\debug\app-debug.apk"
   & $adb -s emulator-5850 shell am start -W -n com.picaphoto/.MainActivity
   ```
   _(If using default ports `5554`, omit `-s emulator-5850`.)_

## Expected Model & Asset Paths

Place binary assets under `app/src/main/assets/` (already configured with `noCompress` in `app/build.gradle.kts`):

| Asset Path                                      | Expected Input Tensor                                                       | Expected Output Tensor              | How to Obtain                                                           |
| ----------------------------------------------- | --------------------------------------------------------------------------- | ----------------------------------- | ----------------------------------------------------------------------- |
| `assets/models/image_encoder_int8.tflite`       | `[1, 256, 256, 3]` float32/int8 RGB                                         | `[1, 512]` float32/int8 normalized  | Run `tools/convert_mobileclip_to_litert.py`                             |
| `assets/models/text_encoder_int8.tflite`        | `[1, 77]` int32 CLIP BPE IDs                                                | `[1, 512]` float32/int8 normalized  | Run `tools/convert_mobileclip_to_litert.py`                             |
| `assets/models/clip_vocab.json`                 | JSON token->id map                                                          | —                                   | Exported by `tools/convert_mobileclip_to_litert.py`                     |
| `assets/models/clip_merges.txt`                 | BPE merge pairs                                                             | —                                   | Exported by `tools/convert_mobileclip_to_litert.py`                     |
| `assets/models/mobilefacenet.tflite`            | `[1, 112, 112, 3]` NHWC or `[1, 3, 112, 112]` NCHW                          | `[1, 192]` or `[2, 128]` normalized | Export MobileFaceNet to TFLite/LiteRT                                   |
| `assets/models/vosk-model-small-en-us/`         | Extracted Vosk small-en-us directory (`am/`, `conf/`, `graph/`, `ivector/`) | —                                   | Download `vosk-model-small-en-us-0.15` from Alpha Cephei and unzip here |
| `assets/geo/cities.bin`                         | Compact `PGEO` binary gazetteer                                             | —                                   | Run `tools/build_gazetteer.py` on GeoNames `cities15000.txt`            |
| `res/raw/<id>.ogg`                              | Companion voice lines (`greet`..`error`)                                    | —                                   | Bundled (`9` clips; see `VOICE_LINES.md`)                               |
| `res/drawable-nodpi/companion_*.png` (optional) | Companion sprites                                                           | —                                   | See `DESIGN_HANDOFF.md`                                                 |

## Attribution & Licenses

- **GeoNames** (`cities15000`): Licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- **MobileCLIP**: Apple Sample Code License.
- **MobileFaceNet**: MIT License.
- **Vosk**: Apache License 2.0.
- **LiteRT**: Apache License 2.0.
- **Bundled ML Kit Face Detection**: Google ML Kit Terms of Service.
