# Architecture

## Modules

```
app                     single activity, navigation, bottom bar
build-logic             Gradle convention plugins (almushaf.android.*, almushaf.hilt, ...)
core/model              pure Kotlin: AyahKey, Surah, PageLayout, preferences, ArabicNormalizer
core/designsystem       tokens, theme, shared components, number and name formatting
core/database           Room: QuranDatabase, MushafDatabase (read-only), UserDatabase
core/datastore          user preferences (DataStore)
core/data               repositories, page-font store and downloader
core/mushaf             page measurer, drawer and the MushafPage composable
feature/onboarding      the tour (opened from Settings; nothing is shown on a first run)
feature/home            continue reading, quick access, offline download
feature/reader          paged mushaf, ayah list, ayah actions
feature/index           surahs, juz, quarters, pages, sajdas, bookmarks, jump
feature/settings        settings, about and sources
tools/content-pipeline  Python: fetch, verify and build the bundled content
```

Dependencies point one way: `feature -> core`, `core:data -> core:database, core:datastore,
core:model`. Features never depend on each other; `app` wires them together through typed
navigation routes that each feature exposes.

Features that need another feature's UI (the reader shows the mini player, the tafsir panel,
the word sheet and the tajweed legend) receive it as composable parameters from `app`.

Inside a feature the layers are packages, not Gradle modules: a `ViewModel` exposes immutable
state as `StateFlow` and takes user intent through plain functions (unidirectional flow);
repositories in `core:data` are the domain/data boundary.

## Data model

Two kinds of database, on purpose.

**Content databases** are built by the pipeline, shipped as assets and never written by the
app. Their Room `version` is bumped together with the pipeline output; Room then replaces the
installed copy (`createFromAsset` + destructive fallback). The pipeline creates the tables
from Room's exported schema JSON, so they cannot drift from the entities.

- `quran.db`
  - `surah(id, name_ar, name_latin, name_en, place, revelation_order, ayah_count, has_basmala, first_ayah_id)`
  - `ayah(id 1..6236, surah, ayah, text_qpc, text_uthmani, text_search, juz, hizb, rub, sajda)`
  - `word(id, ayah_id, position, text_qpc, text_search, meaning_en, translit)`
  - `word_morph(word_id, root, lemma, lemma_search, pos, segments)`
  - `ayah_tajweed(ayah_id, spans)`: rule colour spans over `text_qpc`
  - `ayah_fts` (FTS4 over `ayah.text_search`)
- `mushaf-<id>.db`, one per mushaf
  - `page(page, juz, hizb, rub, surah, first_ayah_id, last_ayah_id)`
  - `line(page, line, type [ayah|surah header|basmala], surah, centered)`
  - `glyph(id, page, line, seq, ayah_id, surah, ayah, position, glyph, text, is_end)`

**The user database** (`user.db`, version 3) is the only one with migrations and the one that
backup covers: `last_read`, `reading_history`, `bookmark_folder`, `bookmark`, `note`,
`highlight`, `audio_download`, `search_history`, `khatmah`, `khatmah_log`, `memo_card`,
`memo_review`, `reminder`.

**The library database** (`library.db`) holds tafsir and translation text fetched on demand:
`text_surah`, `text_entry`, `text_entry_fts`. It can always be downloaded again, so it has no
migrations and is not backed up.

Everything the user creates is keyed on the canonical `(surah, ayah)` in Hafs numbering, never
on a page number, so it survives switching mushaf.

Three text columns exist per ayah for three jobs:

| Column | Encoding | Used for |
|---|---|---|
| `text_qpc` | KFGQPC Hafs Unicode | display with the KFGQPC Hafs font (list view, previews) |
| `text_uthmani` | Tanzil Uthmani, verbatim | copy and share (renders in any app) |
| `text_search` | normalised Tanzil simple-clean | search index |

## Mushaf abstraction

A mushaf is a `MushafDescriptor` (id, riwayah, page count, lines per page, where its layout
lives, whether it has per-page fonts) plus a layout database and a font catalogue.
`MushafRepository` is the only thing the reader talks to:

```kotlin
suspend fun page(id: MushafId, page: Int): PageLayout?   // lines -> words -> glyph + AyahKey
suspend fun pages(id: MushafId): List<PageInfo>
suspend fun pageOfAyah(id: MushafId, ayahId: Int): Int
```

Adding a mushaf = a new descriptor, a layout database built by the pipeline and a font
catalogue. `AyahNumbering` maps a mushaf's own ayah numbers to canonical keys (identity for
Hafs; Warsh will supply a table).

### Rendering

`PageMeasurer` turns a `PageLayout` into a `MeasuredPage`: the font size is derived from the
column width (`lineWidthEm` from the catalogue), every line gets a row, full lines are made
flush with both edges by distributing the few leftover pixels between words, short lines are
centred, and each word gets a box. `PageDrawer` draws it with `android.graphics` (one
`drawText` per word, so ayah markers can take the accent colour and any ayah or word can be
filled behind). `MushafPage` is the Compose wrapper: tap, long-press, and vertical scrolling
when the viewport is too short for fifteen lines (landscape).

Fonts: each page of the Madinah Mushaf has its own KFGQPC glyph font (604 files, 208 MB in
total). Three are bundled; the rest download on first view, are verified against the SHA-256
in the catalogue, and are cached. Until a page's font arrives the page is drawn with the
bundled KFGQPC Unicode Hafs font on the same line layout, so reading never waits on the
network. A WorkManager job can fetch the whole mushaf for offline use.

## Content pipeline

`tools/content-pipeline/fetch.py` downloads raw sources into `tools/content-pipeline/sources/` and the page fonts into `downloads/` (both committed).
`build_packs.py` verifies them and writes:

- `core/database/src/main/assets/content/quran.db`, `mushaf-hafs_madinah_1422.db`
- `core/data/src/main/assets/mushaf/...`: bundled fonts and the font catalogue (URL, size,
  SHA-256 of every page font)
- `content/SOURCES.md` and `content/manifests/*.sha256`

Checks that abort the build are listed at the end of `content/SOURCES.md`.

## Audio

`PlaybackEngine` (a singleton) owns the ExoPlayer. A surah is one gapless file; the queue runs
from the starting surah to the end of the Quran. A 50 ms tick maps the position onto the
surah's timings to publish "which ayah, which word", and applies the repeat rules at each
ayah's end: repeat the ayah, loop a passage, pause for the listener to recite, stop at the end
of a passage, sleep timer. `PlaybackService` (a `MediaLibraryService`) exposes the engine's
player as a media session: notification, lock screen, headset buttons, and a browsable tree of
reciters and surahs for Android Auto. Next and previous on the session move by ayah.

Where a surah's file does not begin with the basmala, the queue holds an extra item before
the surah: the reciter's al-Fatihah clipped to its first ayah. While that item plays the
engine shows ayah 1 of the surah and ignores positions (they are not the surah's timings).
The catalogue (`audio/reciters.json`) says which surah files lack the basmala and where it is
in al-Fatihah. Reciters from mp3quran.net have ayah timings only: no word is marked.

Downloads are rows in `audio_download` worked through by one WorkManager job that resumes
partial files with HTTP range requests and stores each surah's timings with it.

## Study tools

- Tafsir and translations: `LibraryRepository` fetches a surah of a work from the Quran.com
  API the first time it is needed, cleans the markup and stores it; `LibraryDownloadWorker`
  fetches a whole work.
- Word tools: `WordRepository` joins `word` and `word_morph`; the grammar terms shown are
  generated string resources (`tools/content-pipeline/gen_morphology_terms.py`).
- Tajweed: `TajweedRepository` returns colour spans over the displayed text.
- Search: `SearchRepository` (substring, exact phrase, root, lemma) and
  `LibraryRepository.search` (stored tafsir and translation text).

## Planning

Pure logic lives in `core/model` and is unit-tested: `KhatmahPlanner` (daily portion, catch-up,
streak), `SpacedRepetition` (review intervals), `ReminderSchedule` (next ring time).
Repositories take a `TimeSource` so tests can move the clock. Reminders are set through an
`AlarmScheduler` interface (AlarmManager in the app, a fake in tests).

## Not built: interfaces only

`QiraatRepository`, `IrabRepository`, `ArabicWordMeanings`, `TopicRepository` and `CloudSync`
each have an `Unavailable` implementation. See `docs/content-status.md`.
