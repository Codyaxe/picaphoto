# Picaphoto Design & Art Handoff Guide

This project separates **visual design** and **companion character art** from all ViewModel, ML, Room, and voice logic so you can replace the mockup without touching business logic.

---

## 1. Screens & Stateless Composables

| Screen | File | Public & Sub-Composables | Previews |
| --- | --- | --- | --- |
| Onboarding / Permissions | `ui/screens/OnboardingScreen.kt` | `OnboardingScreen`, `PermissionExplanationCard` | `OnboardingLightPreview`, `OnboardingDarkPreview` |
| Indexing Status | `ui/screens/IndexingScreen.kt` | `IndexingScreen`, `IndexingProgressCard`, `ChargingOnlyCard` | `IndexingLightPreview`, `IndexingDarkPreview` |
| Search (Home) | `ui/screens/SearchScreen.kt` | `SearchScreen`, `SearchPermissionBanners`, `SearchInputBar`, `SearchResultsArea`, `EditTranscriptDialog` | `SearchLightPreview`, `SearchDarkPreview` |
| Photo Viewer | `ui/screens/PhotoViewerScreen.kt` | `PhotoViewerScreen`, `PhotoMetadataSheet`, `MetadataRow` | `PhotoViewerLightPreview`, `PhotoViewerDarkPreview` |
| People | `ui/screens/PeopleScreen.kt` | `PeopleScreen`, `FaceGroupCard`, `RenameGroupDialog`, `MergeGroupDialog`, `SplitFacesDialog` | `PeopleLightPreview`, `PeopleDarkPreview` |
| Settings | `ui/screens/SettingsScreen.kt` | `SettingsScreen`, `SettingsSectionTitle`, `SettingsCard`, `SettingsToggleRow`, `SettingsActionRow`, `DebugPerfPanel` | `SettingsLightPreview`, `SettingsDarkPreview` |
| Shared Components | `ui/components/CommonComponents.kt` | `CompanionBannerCard`, `StatusBanner`, `EmptyStateCard`, `PhotoTile`, `PermissionStatusPill` | Used across previews |

---

## 2. Design Tokens (`ui/design/DesignTokens.kt` & `Theme.kt`)

| Token Group | Tokens | Where Used |
| --- | --- | --- |
| `LightColors` / `DarkColors` | `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`, `onSecondary`, `secondaryContainer`, `tertiary`, `background`, `surface`, `surfaceVariant`, `surfaceContainerLow/Default/High`, `outline`, `outlineVariant`, `error`, `errorContainer`, `warningContainer`, `successContainer` | Mapped in `Theme.kt` (`LightColorScheme`, `DarkColorScheme`, `LocalExtendedColors`). Used across all screens, cards, banners, chips, and buttons. |
| `CompanionPalette` | `auraLight/Dark`, `hairBase/Highlight/Shadow`, `skinBase/Shadow`, `blush`, `eyeSclera/Iris/Pupil/Sparkle`, `mouthStroke/Interior`, `ribbon`, `outline` | Used exclusively by `MockupCompanionSkin`. |
| `Spacing` | `none (0dp)`, `hairline (1dp)`, `xxs (2dp)`, `xs (4dp)`, `sm (8dp)`, `md (12dp)`, `lg (16dp)`, `xl (24dp)`, `xxl (32dp)` | All padding, spacers, and grid/column arrangement gaps. |
| `Radii` & `AppShapes` | `xs (6dp)`, `sm (10dp)`, `md (16dp)`, `lg (22dp)`, `xl (28dp)`, `PillShape (CircleShape)` | Cards, text fields, photo tiles, speech bubbles, pills, progress track. |
| `Elevation` | `none (0dp)`, `low (2dp)`, `medium (4dp)`, `high (8dp)` | Companion card, push-to-talk mic button. |
| `IconSize` | `sm (16dp)`, `md (24dp)`, `lg (32dp)`, `xl (48dp)` | Status banners, cards, buttons, empty states. |
| `ComponentSize` | `companionCompact (76dp)`, `companionLarge (112dp)`, `micButton (56dp)`, `gridMinCell (112dp)`, `peopleGridMinCell (148dp)`, `faceThumb (72dp)`, `progressHeight (10dp)`, `borderThin (1dp)`, `borderMedium (2dp)` | Avatar containers, mic FAB, adaptive grids, face group avatars, progress bar. |
| `Motion` | `fastMs (150)`, `normalMs (280)`, `slowMs (450)`, `bobCycleMs (2600)`, `blinkCycleMs (3800)`, `blinkHoldMs (140)`, `standardEasing` | `MockupCompanionSkin` bob/blink animations and `SpriteCompanionSkin` expression crossfade. |
| `AppTypography` | `headlineMedium`, `headlineSmall`, `titleLarge/Medium/Small`, `bodyLarge/Medium/Small`, `labelLarge/Medium/Small` | All text styles via `MaterialTheme.typography`. |

---

## 3. Icon Slots (`ui/design/AppIcons.kt`)

Screens never import Material icons directly. Replace any slot in `AppIcons`:

`Search`, `Back`, `Close`, `Mic`, `MicOff`, `PhotoLibrary`, `LocationOn`, `LocationOff`, `Calendar`, `People`, `Face`, `Settings`, `Indexing`, `Pause`, `Play`, `Refresh`, `Charging`, `Edit`, `Merge`, `Split`, `Delete`, `VolumeOn`, `VolumeOff`, `Info`, `Warning`, `Check`, `Sparkle`, `Debug`.

---

## 4. String Keys (`app/src/main/res/values/strings.xml`)

- **App / Nav / Actions**: `app_name`, `nav_search`, `nav_indexing`, `nav_people`, `nav_settings`, `action_back`, `action_cancel`, `action_save`, `action_delete`, `action_confirm`, `action_skip`, `action_continue`, `action_grant`, `action_retry`, `action_clear`, `action_close`
- **Onboarding**: `onboarding_title`, `onboarding_subtitle`, `perm_photos_title`, `perm_photos_desc`, `perm_photos_partial`, `perm_location_title`, `perm_location_desc`, `perm_mic_title`, `perm_mic_desc`, `perm_status_granted`, `perm_status_partial`, `perm_status_denied`, `onboarding_start_button`, `onboarding_request_photos`, `onboarding_request_location`, `onboarding_request_mic`
- **Search**: `search_placeholder`, `search_submit_cd`, `search_clear_cd`, `search_mic_cd`, `search_mic_hold_hint`, `search_mic_listening`, `search_mic_disabled_banner`, `search_location_disabled_banner`, `search_partial_access_banner`, `search_demo_chip`, `search_transcript_label`, `search_transcript_edit_title`, `search_results_count`, `search_empty_title`, `search_empty_body`, `search_no_results_title`, `search_no_results_body`, `search_no_photos_indexed`, `search_permission_revoked`, `search_photo_cd`
- **Indexing**: `indexing_title`, `indexing_status_running`, `indexing_status_paused`, `indexing_status_idle`, `indexing_status_waiting_charge`, `indexing_progress_counts`, `indexing_rate_format`, `indexing_last_scan`, `indexing_never_scanned`, `indexing_pause`, `indexing_resume`, `indexing_scan_now`, `indexing_charging_only`, `indexing_charging_only_desc`, `indexing_zero_photos`
- **Photo Viewer**: `viewer_title`, `viewer_date_label`, `viewer_place_label`, `viewer_people_label`, `viewer_unknown_date`, `viewer_unknown_place`, `viewer_place_disabled`, `viewer_no_people`, `viewer_unnamed_person`, `viewer_not_found`
- **People**: `people_title`, `people_disclaimer`, `people_empty_title`, `people_empty_body`, `people_face_count`, `people_rename`, `people_merge`, `people_split`, `people_delete_all`, `people_rename_title`, `people_rename_hint`, `people_merge_title`, `people_merge_desc`, `people_split_title`, `people_split_action`, `people_delete_all_title`, `people_delete_all_body`, `people_face_item`
- **Settings**: `settings_title`, `settings_demo_banner_title`, `settings_demo_banner_body`, `settings_section_indexing`, `settings_reindex`, `settings_reindex_desc`, `settings_section_companion`, `settings_voice_enabled`, `settings_voice_enabled_desc`, `settings_section_privacy`, `settings_delete_all`, `settings_delete_all_desc`, `settings_delete_confirm_title`, `settings_delete_confirm_body`, `settings_permissions_revisit`, `settings_section_about`, `settings_version_format`, `settings_attribution_geonames`, `settings_attribution_models`, `settings_debug_title`, `settings_debug_search`, `settings_debug_index`, `settings_debug_transcript`, `settings_debug_voice`, `settings_debug_models`, `settings_debug_real`, `settings_debug_fake`
- **Companion**: `voice_greet`, `voice_listening`, `voice_searching`, `voice_found_many`, `voice_found_few`, `voice_not_found`, `voice_mic_denied`, `voice_tts_missing`, `voice_error`, `companion_avatar_cd`

---

## 5. Companion Art Swap Specs (Zero Code Changes)

`CompanionSkinProvider` automatically detects your sprites at startup.

1. Place **all six** required files into `app/src/main/res/drawable-nodpi/` (PNG or lossless WebP):
   - `companion_idle.png` (or `.webp`)
   - `companion_listening.png`
   - `companion_thinking.png`
   - `companion_happy.png`
   - `companion_not_found.png`
   - `companion_error.png`
2. Optional lip-flap overlay (same canvas dimensions as the 6 base sprites):
   - `companion_mouth_open.png` — transparent everywhere except the open mouth, rendered on top with alpha driven by `mouthOpen (0..1)`.
3. **Recommended specifications**:
   - **Canvas size**: `512 × 512 px` (square, 1:1 aspect ratio) for crisp rendering on xxhdpi/xxxhdpi screens.
   - **Background**: Fully transparent (alpha channel).
   - **Anchor / Alignment**: `Alignment.BottomCenter` (`ContentScale.Fit`). Keep the character's head/face centered horizontally, shoulders resting on the bottom edge, and leave ~8% breathing room at the top so hair/accessories never clip.
   - **Consistency**: Keep head position and scale identical across all 6 files so the `Crossfade` transition looks seamless.

---

## 6. Steps to Replace the Mockup UI With Your Final Design

1. **Colors, Typography, Shapes, Spacing**: Edit only `app/src/main/java/com/picaphoto/ui/design/DesignTokens.kt` (and add custom font files under `res/font/` if desired, referenced in `DesignTokens.AppTypography`).
2. **Icons**: Swap any vector or drawable mapping in `app/src/main/java/com/picaphoto/ui/design/AppIcons.kt`.
3. **Copy**: Edit `app/src/main/res/values/strings.xml`.
4. **Companion Sprites**: Drop the 6 (+ optional 1) sprite files into `app/src/main/res/drawable-nodpi/`.
5. **Voice Clips**: Drop `.ogg` clips into `app/src/main/res/raw/` (see `VOICE_LINES.md`).
6. **Layout Tweaks (optional)**: Adjust stateless composables in `ui/screens/` and `ui/components/` while keeping their state/callback signatures intact; verify instantly via the Light and Dark `@Preview` annotations in Android Studio.
