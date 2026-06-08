# COBUILD Dictionary (Android)

Native Android client for the Collins COBUILD English Dictionary, talking to the
same Cloudflare-hosted data as the web app at
[`../cobuild`](../cobuild):

- Data ZIPs:  `https://cobuild.kejun.org/data/cobuild_{dictionary,thesaurus,usage,grammar,wordbank}.zip`
- Audio MP3s: `https://cobuild-audio.kejun.org/{LETTER}/{word}.mp3`

## Behaviour

- The 5 dictionary ZIPs ship **bundled inside the APK** (`app/src/main/assets/`),
  so first launch works fully offline — no network required.
- On first open of each tab the bundled ZIP is decompressed once into
  `filesDir/cobuild/<tab>.json`. Subsequent launches read straight from cache
  (instant).
- If the bundled asset is ever missing (e.g. removed from a custom build), the
  repo transparently falls back to downloading from
  `https://cobuild.kejun.org/data/`.
- **Audio** (~565 MB across 71 k MP3s) is too large to bundle, so individual
  pronunciations stream on demand from `https://cobuild-audio.kejun.org`. The
  HTTP layer caches them; once played a clip plays instantly again.
- Search is in-memory (`prefix-then-contains`, sorted by COBUILD frequency).
- Tap any entry to open a full-screen sheet with all senses, examples, synonyms
  and antonyms. If the entry has audio (◀)) tap the play icon to stream the
  pronunciation via `MediaPlayer`.

## Tech

Kotlin · Jetpack Compose Material 3 · OkHttp · kotlinx.serialization · Java's
built-in `ZipInputStream` for decompression · `MediaPlayer` for audio.

| Module | Lines | Purpose |
|---|---:|---|
| `DictModels.kt` | ~100 | Mirrors the TS types (`DictEntry`, `Sense`, …) |
| `PartsOfSpeechSerializer.kt` | 30 | Accepts string OR list for `parts_of_speech` |
| `DictRepo.kt` | 160 | Download + cache + decompress + parse + search |
| `DictViewModel.kt` | 100 | UI state, audio playback |
| `MainActivity.kt` | 280 | Compose UI: tab row, search, results, entry sheet |

## Build & install

```powershell
cd cobuild-android
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

`minSdk 24`, `targetSdk 34`. No special permissions beyond `INTERNET`.

## Data scale

| Tab | ZIP size | Decompressed JSON |
|---|---:|---:|
| Dictionary | 6.1 MB | ~28 MB |
| Thesaurus | 0.95 MB | ~4 MB |
| Usage | 0.6 MB | ~2 MB |
| Grammar | 0.35 MB | ~1.5 MB |
| Wordbank | 10.4 MB | ~38 MB |

Each parsed list lives in RAM only while its tab is active — switching tabs
keeps the entries (modest memory cost). If memory pressure becomes an issue on
low-end devices, swap the `List<DictEntry>` in `DictRepo` for a SQLite FTS5
index — straightforward extension.
