<div align="center">

# 📸 Picaphoto

### 100% offline, AI-assisted photo search, with a voice companion named Pica

Indexing, semantic search, reverse geocoding, face grouping, speech recognition, and voice synthesis all run **on-device**, even in airplane mode.

<br>

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-29-blue)
![compileSdk](https://img.shields.io/badge/compileSdk-36-blue)
![JDK](https://img.shields.io/badge/JDK-17-orange)
![Offline](https://img.shields.io/badge/network-none-success)
![Cloud keys](https://img.shields.io/badge/cloud%20API%20keys-none-success)

[**Features**](#-features) ·
[**Key properties**](#-key-properties) ·
[**Setup & building**](#-setup--building) ·
[**Model assets**](#-expected-model--asset-paths) ·
[**Licenses**](#-attribution--licenses)

</div>

---

## 📖 Overview

**Picaphoto** is an Android photo search app with an original anime-style voice companion. Ask for photos in plain language, talk to it with push-to-talk, browse by place, album, or person, and none of your photos, faces, or voice ever leave the phone.

| Capability               | Powered by                                                            |
| :----------------------- | :-------------------------------------------------------------------- |
| 🔎 Semantic photo search | MobileCLIP (`image_encoder_int8.tflite` + `text_encoder_int8.tflite`) |
| 🗣️ Voice search          | Vosk (`vosk-model-small-en-us`), streamed in RAM only                 |
| 📍 Reverse geocoding     | Bundled GeoNames `cities.bin` gazetteer                               |
| 🧑 Face grouping         | ML Kit Face Detection + MobileFaceNet + DBSCAN                        |
| 🎙️ Companion replies     | Bundled voice clips and on-device TTS                                 |

---

## ✨ Features

### 1. 💬 Offline AI companion & conversational search

- **Home Companion:** Pica greets you by your custom display name (when set) with a responsive pointing speech bubble (`Hello! I'm Pica, your offline AI Companion`), animated blink/mouth expressions, and recent photo previews.
- **Pica AI Chat Mode:** an expandable, swipeable conversational search drawer that adapts cleanly to the on-screen keyboard (`imePadding` + auto-scroll). It supports typing with an inline **Send** button (`ImeAction.Send`) and presents photo result bubbles with a **See All** expansion drawer.
- **Natural query parsing & semantic search:** combines offline **MobileCLIP** vector similarity with on-device date-range parsing (`yesterday`, months, years), place/city matching, and named person filtering.
- **Offline push-to-talk voice search:** powered by bundled **Vosk** (`vosk-model-small-en-us`), streamed strictly in RAM. It accumulates multi-segment transcripts, supports **Auto-Send** after a brief pause or manual **Send** / **Cancel** buttons, and pairs with companion audio/TTS voice replies.
- **See All results overlay:** a full-screen swipe-down drawer with **Sort**, **Filter** (with-place toggle), and **View** (2/3/4 column grid) organizer controls.

### 2. 🖼️ Gallery, albums, places, GIFs & videos

- **Unified organizer (`Sort / Filter / View`):** a swipeable bottom sheet that supports:
  - sorting by Date or Name (Ascending/Descending)
  - filtering by Place, Date range / Year, or Named People
  - switching between 2-, 3-, and 4-column grids
- **DCIM folder-based albums & custom albums:** automatically groups photos by their DCIM subfolder / MediaStore bucket (`Camera`, `Screenshots`, etc.). You can also create, rename, and delete local index entries, and multi-select photos to move into custom albums stored in Room.
- **Swipeable category drawers:** every category drawer (Photos, Places, Albums, Dates, GIFs, Videos, People, Settings) can be dragged down from the top header/chevron pill, or dismissed by tapping the downward chevron, to return Home.

#### Media categories

| Category               | What it does                                                                                                                                                                                               |
| :--------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **All Photos & Dates** | Grouped cleanly by year or alphabetical section.                                                                                                                                                           |
| **Places**             | Reverse-geocodes photo GPS EXIF coordinates offline against the bundled GeoNames `cities.bin` gazetteer (`ACCESS_MEDIA_LOCATION`).                                                                         |
| **GIFs**               | Detects animated GIFs (`image/gif`), tags grid tiles with a `GIF` badge, shows a dedicated empty state when none are present, and plays animated GIFs in the viewer.                                       |
| **Videos**             | Queries `MediaStore.Video.Media` (`READ_MEDIA_VIDEO`), renders cached video frame thumbnails with duration badges, shows a dedicated empty state / permission prompt when needed, and plays videos in-app. |

### 3. 🧑‍🤝‍🧑 On-device AI people & face grouping

- **Face detection & clustering:** detects faces using bundled Google ML Kit Face Detection, computes face embeddings with **MobileFaceNet** (`mobilefacenet.tflite`), and clusters faces locally with DBSCAN. Nothing is uploaded, and no identity recognition is performed.
- **Pinpointed circular face portraits:** crop circles around each detected face bounding box (`bbox`), so People tiles and detected-face strips frame faces cleanly.
- **Full-screen person detail & management:** tapping a person opens a dedicated full-screen child view with:
  - a top-left Back button
  - a horizontally scrollable **Detected faces** strip
  - a 3-column **Photos** grid scoped to that person
  - tools to **Rename**, **Merge** groups, **Split** individual faces out, or **Delete all face data**

### 4. 🔍 Photo & video viewer

- **Scoped prev/next navigation:** left/right arrows step strictly through the active collection (See All search results, Album, Category, or Person gallery) rather than jumping outside it.
- **Pinch-to-zoom & pan:** pinch up to `5×`, double-tap to toggle `1× ↔ 2.5×`, drag to pan when zoomed, and tap the live zoom pill to reset.
- **In-app playback & metadata sheet:** plays animated GIFs and videos inside the viewer, shares media (`image/*` or `video/*`), inspects date/location/detected-people tags, and removes items from the local search index.

### 5. 📷 Built-in Camera2 viewfinder

A self-contained in-app camera that never redirects to an external camera app:

- Live `TextureView` preview powered by Camera2
- Front/back camera switching
- Aspect ratio cycling (`3:4`, `4:3`, `1:1`)
- Composition grid toggle and shutter flash animation
- Direct MediaStore JPEG capture with automatic background indexing

### 6. ⚙️ Personalization, settings & privacy

| Area                         | Options                                                                                                                                                                                                                                                 |
| :--------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Personal settings**        | **Display Name** (personalizes Pica's greeting); **App Theme** (`System`, `Light`, or `Dark`, with dark-mode fade-to-black transitions); **Companion Voice** and **Auto-Send after speaking** toggles                                                   |
| **Privacy & permissions**    | Dedicated management for **Photo Gallery**, **Video Library**, **Location Metadata**, **Microphone**, and **Camera**, plus automatic fallback to Android System App Settings (**Open App Permissions**) if the OS suppresses a denied permission dialog |
| **Gallery indexing & debug** | WorkManager background scanner with live progress, speed (`photos/s`), Pause/Resume, **Scan Now**, **Index only while charging**, Re-index / Delete all local data actions, and a hidden performance telemetry panel (long-press About)                 |

---

## 🔒 Key properties

| Property                                   | Details                                                                                                                                                                                                                                                                                                                                   |
| :----------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Offline by construction**                | No `INTERNET` or `ACCESS_NETWORK_STATE` permissions in the merged manifest (explicitly stripped via `tools:node="remove"`), no analytics, no Firebase, no Play Services model downloads.                                                                                                                                                  |
| **Privacy first**                          | Audio is streamed in RAM only and never written to storage. Photo paths, face vectors, and voice transcripts are never logged. Face grouping is on-device clustering only (no identity recognition); all names are user-given.                                                                                                            |
| **Bundled offline AI + graceful fallback** | Full MobileCLIP (`image_encoder_int8.tflite`, `text_encoder_int8.tflite`), MobileFaceNet (`mobilefacenet.tflite`), Vosk (`vosk-model-small-en-us`), and GeoNames (`cities.bin`) assets are bundled in `app/src/main/assets/`. If model assets are ever omitted in a custom build, deterministic fallback encoders activate automatically. |
| **Zero-logic design & character swaps**    | See [DESIGN_HANDOFF.md](DESIGN_HANDOFF.md) and [VOICE_LINES.md](VOICE_LINES.md).                                                                                                                                                                                                                                                          |
| **What is missing & full setup checklist** | See [SETUP_AND_MISSING.md](SETUP_AND_MISSING.md).                                                                                                                                                                                                                                                                                         |

---

## 🛠️ Setup & building

### 1. Prerequisites

| Requirement     | Version / notes                                                                           |
| :-------------- | :---------------------------------------------------------------------------------------- |
| **JDK**         | 17 (required by AGP 8.13.2 / Gradle 8.13)                                                 |
| **Android SDK** | `compileSdk = 36` (`android-36`), Build-Tools `35.0.0+`, `minSdk = 29`                    |
| **IDE / CLI**   | Android Studio (Meerkat / Narwhal or newer) or Gradle CLI (`./gradlew`)                   |
| **Python**      | 3.10+ _(only needed if converting MobileCLIP weights or building the GeoNames gazetteer)_ |

### 2. Environment configuration

**Android SDK (`local.properties`)**

- Opening the project in Android Studio generates `local.properties` automatically.
- For CLI builds, copy `local.properties.example` to `local.properties` and set `sdk.dir` to your Android SDK path.

**Shell / tooling environment (`.env`)**

- Copy `.env.example` to `.env` and fill in `JAVA_HOME`, `ANDROID_HOME`, and (if generating assets) your GeoNames paths.
- Both `local.properties` and `.env` are ignored by `.gitignore`.

> [!NOTE]
> Picaphoto uses **no cloud API keys** and declares **no network permissions**.

### 3. Build & test

Open the project root in **Android Studio** and let Gradle sync via `gradle/libs.versions.toml`, or run from the terminal.

#### Debug build + unit tests

<details open>
<summary><b>PowerShell (Windows)</b></summary>

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleDebug
```

</details>

<details>
<summary><b>Bash (macOS / Linux)</b></summary>

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/Android/Sdk
./gradlew testDebugUnitTest assembleDebug
```

</details>

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

#### Release build

Builds the signed, R8-minified **Release APK** at `app/build/outputs/apk/release/app-release.apk`.

> [!IMPORTANT]
> Release builds require a `signing.properties` file and a keystore.

<details open>
<summary><b>PowerShell (Windows)</b></summary>

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleRelease --no-daemon
```

</details>

<details>
<summary><b>Bash (macOS / Linux)</b></summary>

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/Android/Sdk
./gradlew assembleRelease --no-daemon
```

</details>

#### Instrumented tests

Run the instrumented Room test on an emulator or device:

```bash
./gradlew connectedDebugAndroidTest
```

### 4. Install & run

#### Option A: Physical Android phone (USB)

1. Enable **Developer options → USB debugging** on your phone and connect it via USB.
2. Install and launch the debug APK:

   ```powershell
   $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
   & $adb install -r "app\build\outputs\apk\debug\app-debug.apk"
   & $adb shell am start -n com.picaphoto/.MainActivity
   ```

#### Option B: Android emulator (`Medium_Phone_API_37.0`)

1. Start the emulator from **your own terminal** (or Android Studio **Device Manager**):

   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone_API_37.0
   ```

   <details>
   <summary><b>Windows port exclusion fix</b></summary>

   <br>

   If launching fails with `ERROR | It seems too many emulator instances are running on this machine`, Windows Hyper-V/WinNAT has reserved ports `5554-5584`. Check with:

   ```powershell
   netsh interface ipv4 show excludedportrange protocol=tcp
   ```

   Then either launch on a free port pair:

   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone_API_37.0 -ports 5850,5851
   ```

   Or permanently move Windows' dynamic port range in an **Administrator** PowerShell (then reboot):

   ```powershell
   netsh int ipv4 set dynamicport tcp start=49152 num=16384
   ```

   </details>

2. Once booted to the Android home screen, install and launch PicaPhoto:

   ```powershell
   $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
   & $adb -s emulator-5850 shell am force-stop com.picaphoto
   & $adb -s emulator-5850 install -r "app\build\outputs\apk\debug\app-debug.apk"
   & $adb -s emulator-5850 shell am start -W -n com.picaphoto/.MainActivity
   ```

   $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
   & $adb shell am force-stop com.picaphoto
   & $adb install -r "app\build\outputs\apk\debug\app-debug.apk"
   & $adb shell am start -W -n com.picaphoto/.MainActivity

> [!TIP]
> If you are using the default ports (`5554`), omit `-s emulator-5850`.

---

## 📦 Expected model & asset paths

Place binary assets under `app/src/main/assets/` (already configured with `noCompress` in `app/build.gradle.kts`).

| Asset path                                        | Expected input                                                              | Expected output                     | How to obtain                                                           |
| :------------------------------------------------ | :-------------------------------------------------------------------------- | :---------------------------------- | :---------------------------------------------------------------------- |
| `assets/models/image_encoder_int8.tflite`         | `[1, 256, 256, 3]` float32/int8 RGB                                         | `[1, 512]` float32/int8 normalized  | Run `tools/convert_mobileclip_to_litert.py`                             |
| `assets/models/text_encoder_int8.tflite`          | `[1, 77]` int32 CLIP BPE IDs                                                | `[1, 512]` float32/int8 normalized  | Run `tools/convert_mobileclip_to_litert.py`                             |
| `assets/models/clip_vocab.json`                   | JSON token-to-id map                                                        | n/a                                 | Exported by `tools/convert_mobileclip_to_litert.py`                     |
| `assets/models/clip_merges.txt`                   | BPE merge pairs                                                             | n/a                                 | Exported by `tools/convert_mobileclip_to_litert.py`                     |
| `assets/models/mobilefacenet.tflite`              | `[1, 112, 112, 3]` NHWC or `[1, 3, 112, 112]` NCHW                          | `[1, 192]` or `[2, 128]` normalized | Export MobileFaceNet to TFLite/LiteRT                                   |
| `assets/models/vosk-model-small-en-us/`           | Extracted Vosk small-en-us directory (`am/`, `conf/`, `graph/`, `ivector/`) | n/a                                 | Download `vosk-model-small-en-us-0.15` from Alpha Cephei and unzip here |
| `assets/geo/cities.bin`                           | Compact `PGEO` binary gazetteer                                             | n/a                                 | Run `tools/build_gazetteer.py` on GeoNames `cities15000.txt`            |
| `res/raw/<id>.ogg`                                | Companion voice lines (`greet`..`error`)                                    | n/a                                 | Bundled (`9` clips; see `VOICE_LINES.md`)                               |
| `res/drawable-nodpi/companion_*.png` _(optional)_ | Companion sprites                                                           | n/a                                 | See `DESIGN_HANDOFF.md`                                                 |

---

## 📜 Attribution & licenses

| Component                         | License                                                   |
| :-------------------------------- | :-------------------------------------------------------- |
| **GeoNames** (`cities15000`)      | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| **MobileCLIP**                    | Apple Sample Code License                                 |
| **MobileFaceNet**                 | MIT License                                               |
| **Vosk**                          | Apache License 2.0                                        |
| **LiteRT**                        | Apache License 2.0                                        |
| **Bundled ML Kit Face Detection** | Google ML Kit Terms of Service                            |
