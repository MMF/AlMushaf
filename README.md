# AlMushaf (المصحف)

A native Android Quran reader: Kotlin, Jetpack Compose, Material 3. Page-accurate Madinah
Mushaf, no ads, no tracking, offline once content is on the device.

**The Quranic text is never typed or edited in this repository.** It is copied from verified
datasets by `tools/content-pipeline`, which aborts unless every ayah matches Tanzil. See
`content/SOURCES.md`.

## Screenshots

| Home | The page | Index | Player |
|:-:|:-:|:-:|:-:|
| <img src="store_listing/en/phone/01-home.png" width="200"> | <img src="store_listing/en/phone/02-reader.png" width="200"> | <img src="store_listing/en/phone/03-index.png" width="200"> | <img src="store_listing/en/phone/04-player.png" width="200"> |
| **Search** | **Statistics** | **Night** | **Arabic** |
| <img src="store_listing/en/phone/05-search.png" width="200"> | <img src="store_listing/en/phone/06-stats.png" width="200"> | <img src="store_listing/en/phone/07-night.png" width="200"> | <img src="store_listing/ar/phone/01-home.png" width="200"> |

On tablets:

<img src="store_listing/en/tablet/02-reader.png" width="420"> <img src="store_listing/en/tablet/04-player.png" width="420">

## Features

**Read**
- The Madinah Mushaf (Hafs from Asim, 604 pages), page for page and line for line, in the King Fahd Complex fonts
- The page as printed, or one ayah under another with the text as large as you like
- Page colours: white, cream, sepia, green, dark and black
- Remembers your place and returns you to it in one tap
- Index of surahs, juz, hizb, quarters, pages and sajdas
- Bookmarks in colours and folders, highlights, and notes on ayat
- Share an ayah as text or as a picture

**Listen**
- Recitations by a range of reciters: murattal, mujawwad and teaching styles
- The page follows the reciter, and the ayah being recited is marked
- Repeat an ayah, or leave a pause after each to recite it back
- Recitation speed and a sleep timer
- Download recitations to listen offline
- Car mode with large controls, Android Auto, and casting to a TV

**Understand**
- Arabic tafsir: al-Muyassar, as-Sa'di, Ibn Kathir, at-Tabari, al-Qurtubi, al-Baghawi, and listening to tafsir
- Translations of the meanings in English
- Tap a word for its meaning, root, form and where else it occurs
- Tajweed colours, with a lesson for each rule
- Search by word, phrase, root or reference

**Keep it up**
- Plan a khatmah over the time you choose and get a portion for each day
- Ready-made plans: Surah al-Kahf on Friday, Surah al-Mulk before sleep, Ayat al-Kursi and the last three surahs, and more
- Reminders at the times you choose
- Reading statistics: time read each day, a daily goal, and days in a row
- Memorisation review with spaced repetition
- Home-screen widgets

**Privacy**
- No advertising, no accounts, no analytics
- Everything you create stays on the device and can be backed up to a file
- The internet is used only to download the pages, tafsir and recitations you ask for

In Arabic and English, on phones and tablets, in light and dark.

## Build and run

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Tests

```sh
./gradlew :core:model:test             # JVM unit tests
# Device tests (start the emulator with -gpu host). Name the modules: running every module's
# connected tests at once fails while merging dex files for modules that have no tests.
./gradlew :core:database:connectedDebugAndroidTest :core:data:connectedDebugAndroidTest \
          :core:mushaf:connectedDebugAndroidTest :core:audio:connectedDebugAndroidTest \
          :core:reminders:connectedDebugAndroidTest :app:connectedDebugAndroidTest --max-workers=3
```

## Rebuilding the content

```sh
pip install -r tools/content-pipeline/requirements.txt
python3 tools/content-pipeline/fetch.py        # only needed to refresh sources/ and downloads/
python3 tools/content-pipeline/build_packs.py  # verify, build databases, write content/SOURCES.md
```

## Layout

```
app/ core/ feature/ build-logic/   the Android app
tools/content-pipeline/            scripts that verify sources and build the bundled content
tools/content-pipeline/sources/    the raw datasets, exactly as downloaded
downloads/                         files the app fetches on demand (the 604 mushaf page fonts)
content/                           SOURCES.md and checksum manifests
docs/                              architecture, decisions, content status, testing
```

The app downloads page fonts beyond the first juz from `downloads/` in this repository and
verifies each by SHA-256 before use.

## Documentation

- `docs/architecture.md`: modules, data model, mushaf abstraction, content pipeline
- `docs/design-system.md`: colour, type, spacing, components, motion
- `docs/decisions.md`: decisions taken and why
- `docs/content-status.md`: what is sourced, what is missing, licences to confirm
- `docs/testing.md`: what is tested and how screenshots are recorded
- `docs/roadmap.md`: phases and their status

## Licence

The app's source code is licensed under the GNU General Public License v3.0; see `LICENSE`.

The Quran text, fonts, recitations, tafasir, translations and other datasets are not covered
by that licence: each belongs to its source and keeps its own terms. See `content/SOURCES.md`
and `docs/content-status.md`.
