# Picaphoto Companion Voice Lines

Record voice clips for the companion character and place them in `app/src/main/res/raw/` using the exact filenames below.

## Recording Specifications
- **Format**: Ogg Vorbis (`.ogg`) or Opus-in-Ogg, mono, 44.1 kHz or 48 kHz, normalized to `-16 LUFS` / `-1 dBTP`.
- **Naming**: Lowercase ASCII matching the exact ID below (`res/raw/<id>.ogg`).
- **Fallback behavior**: Any missing `.ogg` clip automatically displays the script in the speech bubble and speaks it via Android's **offline** `TextToSpeech` voice (if enabled in Settings and an offline voice pack is installed on the device). The speech bubble is always displayed.
- **Note on dynamic lines (`found_many`, `found_few`)**: When a recorded `.ogg` clip is present, the clip plays while the speech bubble displays the exact photo count (and matched person/place). When no clip is present, offline TTS reads the full dynamic text including counts and names.

## Voice Line Catalog

| Line ID | Resource Path | String Key | Script Text |
| --- | --- | --- | --- |
| `greet` | `app/src/main/res/raw/greet.ogg` | `voice_greet` | "Hi! Tell me what photo you want to find." |
| `listening` | `app/src/main/res/raw/listening.ogg` | `voice_listening` | "I am listening! Go ahead." |
| `searching` | `app/src/main/res/raw/searching.ogg` | `voice_searching` | "Looking through your memories…" |
| `found_many` | `app/src/main/res/raw/found_many.ogg` | `voice_found_many` | "Found %1$d matching photos!" *(Record a general line such as "I found lots of matching photos!")* |
| `found_few` | `app/src/main/res/raw/found_few.ogg` | `voice_found_few` | "Here are %1$d photos I found." *(Record a general line such as "Here are the photos I found!")* |
| `not_found` | `app/src/main/res/raw/not_found.ogg` | `voice_not_found` | "Hmm, I could not find any matching photos." |
| `mic_denied` | `app/src/main/res/raw/mic_denied.ogg` | `voice_mic_denied` | "Microphone is off, so feel free to type your search." |
| `tts_missing` | `app/src/main/res/raw/tts_missing.ogg` | `voice_tts_missing` | "Offline voice is unavailable, so I will reply here in text." |
| `error` | `app/src/main/res/raw/error.ogg` | `voice_error` | "Oops, something went wrong. Want to try again?" |

All IDs are protected from R8 resource shrinking via `app/src/main/res/raw/keep.xml`.
