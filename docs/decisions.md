# Decisions

Decisions taken while the owner was away. Each can be revisited.

1. **Application id `com.almushaf.app`** (confirmed by the owner). The code namespace stays `com.mfouad.almushaf`.
2. **Toolchain: AGP 9.2.1, Kotlin 2.2.10, Gradle 9.4.1, KSP 2.3.4, compileSdk 37, targetSdk 36,
   minSdk 24.** The combination is already proven on this machine. Target 36 rather than 37
   because behaviour changes of API 37 have not been reviewed.
3. **Page-accurate rendering with the 604 KFGQPC page fonts**, drawn on a canvas from per-word
   glyph codes. Identical to print, every word addressable. Fonts total 208 MB, so three are
   bundled and the rest download on demand (see 4).
4. **Content hosted in the repository itself** (owner's decision). The 604 page fonts are in
   `downloads/` on the main branch and are served through raw.githubusercontent.com; each
   download is verified against a SHA-256 recorded by the pipeline. The first juz (pages 1 to
   21, 8.7 MB) is bundled in the APK. Raw GitHub is not a CDN and is rate-limited, so a proper
   host is still worth having before a wide release; moving is a one-line change of the
   catalogue's base URL. The raw datasets are kept in `tools/content-pipeline/sources/`, so the
   content can be rebuilt without the network. Audio, tafsir and translations still come
   straight from their sources.
5. **Unicode fallback.** A page whose font is not on the device yet is drawn with the bundled
   KFGQPC Unicode font on the same line breaks, then redrawn when the page font arrives.
6. **Content pipeline in Python** rather than a JVM CLI: a few hundred lines with fontTools and
   sqlite3, nothing to compile.
7. **Tables come from Room's schema JSON**, so the prebuilt databases cannot drift from the code.
8. **Text sources.** Displayed text is KFGQPC's own encoding; copy/share text is Tanzil's
   Uthmani text verbatim; the search index is built from Tanzil simple-clean. The Quran.com
   word-level `text_uthmani` does not match Tanzil and is not shipped.
9. **Sajdas come from the sajda sign in the KFGQPC text** (15), because the API's
   `sajdah_number` lists only 14.
10. **Page membership comes from the words** (`v2_page`), because `verses/by_page` files 56 ayat
    under the wrong page.
11. **Five line-break corrections**, each proven by the page font's own line widths; listed in
    `content/SOURCES.md`.
12. **Arabic-Indic digits in the Arabic interface**, forced, since the platform default for a
    bare `ar` locale differs between Android versions.
13. **Onboarding has two steps for now** (language, mushaf). The optional reminder step joins
    with reminders in phase 4.
14. **Features are single Gradle modules** with layers as packages, to keep the build fast.
15. **Screenshot tests run on the device** and compare against images recorded on the project
    emulator; no extra screenshot library.
16. **Distribution: Play Store and open source** (owner's decision). The source code is under GPL-3.0, which is compatible with the GPL morphology data. Content keeps the terms of its sources.

## Phase 2: audio and search

17. **One gapless file per surah** (Quran.com audio API), not one file per ayah: no gaps between
    ayat, and the same API supplies verse and word timings. Ayah and word highlighting come from
    mapping the playback position onto those timings.
18. **The player is a singleton engine**; the media service only hosts its session. The UI reads
    the engine's state directly, since both live in one process.
19. **Timings are fetched per surah on first use** and stored beside the audio. They are not
    bundled (about 3 MB per reciter).
20. **Audio downloads have no checksum** because the source publishes none; a download counts as
    complete only when its length matches the server's.
21. **Search is substring matching by default.** Arabic attaches particles to words (بالرحمن),
    which whole-word matching misses. "Exact phrase" uses the full-text index.
22. **Highlighting compares consonant skeletons**, because the mushaf's spelling differs from
    everyday spelling (الصلوة / الصلاة).

## Phase 3: tafsir, translations, word tools

23. **Tafsir and translations are read online first** and cached per surah; a whole work can be
    downloaded. Without a content host there are no checksums for these texts.
24. **Markup is stripped, wording is not touched**: footnote markers and HTML tags are removed.
25. **Word tools open from the ayah sheet** (long-press, then tap a word) rather than by tapping a
    word on the page, so a single tap keeps toggling the chrome instantly.
26. **Word positions always come from the word data**, never from splitting the ayah text: in
    seven ayat the two disagree.
27. **Morphological tags are shown, not i'rab.** The screen says so.
28. **The default tafsir or translation is the last one chosen** in the tafsir panel.

## Phase 4: memorisation, khatmat, reminders, widgets

29. **Falling behind in a khatmah spreads the missed pages over the remaining days** rather than
    demanding them at once.
30. **Memorisation passages are the ayat of a surah on one page.** Scheduling follows SM-2 with
    first intervals of 1 and 3 days, a 120-day ceiling, and "solid" from 21 days.
31. **Reminders use exact alarms when allowed and inexact ones otherwise**, and are set again
    after reboot, app update and clock changes.
32. **The ayah-of-the-day widget cycles through 40 references chosen here** (short, self-contained
    ayat). Only the references are editorial; the text comes from the database. Change the list
    in `DailyAyah` freely.
33. **No dua of khatmah text** is included: it needs a cited source.

## Phase 5: tajweed, backup

34. **Tajweed colours are overlaid on the verified text.** The source's tajweed-annotated text
    differs from the verified text in 304 ayat, so it is never displayed; only the rule positions
    are carried over, after letter-by-letter alignment in the pipeline.
35. **Tajweed colouring is offered in the ayah list only** (see roadmap).
36. **Rule explanations were written for this app** in both languages, as short definitions of
    the standard rules. They should be reviewed by someone qualified in tajweed.
37. **Backups are plain JSON** and restoring replaces the user's data in one transaction.

## Settings, pinned downloads

38. **Every downloaded resource is pinned.** Tafsir, translations and recitation timings are
    served from this repository under `downloads/…/v1/`; recitation audio stays on its original
    host. The app ships the SHA-256 (and, for audio, the size) of every file in
    `library/catalog.json` and `audio/pins.json`. A file that does not match is discarded and the
    feature reports an error: nothing unverified is shown or played.
39. **Recitation is played from verified files only.** A surah is downloaded and checked before
    its first play, so the first play of a surah waits for the download and nothing is streamed.
    This is the cost of "fail closed"; the alternative (streaming unverified audio) was rejected.
40. **A reciter appears only when all 114 of its files are pinned.**
41. **The night schedule switches the theme by clock time** (default 20:00–06:00) and only
    applies when the theme is set to follow it.

## Feature round: name, page turn, Cast, auto-scroll, word sheet, share image

42. **Arabic is the language of a first run**, whatever the device language. A language already
    chosen is never overridden.
43. **Muhammad Siddiq al-Minshawi (murattal) is the reciter of a fresh install.** An existing
    install keeps its reciter, including the previous default.
44. **The page curl is drawn by the app** (fold line, mirrored back of the leaf, shadows); no
    library. It falls back to Slide when the system setting "remove animations" is on. On a
    two-page layout the whole leaf turns and its back shows the next spread.
45. **The page-turn sound is original:** synthesised by `tools/sounds/make_page_turn.py`, so it
    has no licence to track. It plays through the system-sounds stream (so it follows the
    ringer mode), is silent while recitation plays, and has its own switch.
46. **A tap on a word opens the word sheet; a tap on empty space toggles the bars; the page
    edges turn the page; a long press opens the ayah's actions.** The word chips that used to
    be in the ayah actions are gone.
47. **Thematic classification stays behind `TopicRepository`.** No dataset with a clear licence
    was found, so the section is hidden. Nothing is generated.
48. **Auto-scroll has 15 speeds** from 5 to 90 dp per second, evenly spaced by ratio. A touch
    pauses it and it resumes 1.5 s after the finger lifts. It stops at the end of a surah and
    offers to continue.
49. **The share image is drawn from the page's glyphs**: the same glyph codes and page fonts as
    the mushaf page, laid out again to the image's width. Words are never split and an ayah's
    end marker never starts a line. If a page font cannot be obtained the image uses the
    verified Unicode text with the KFGQPC font, as the page does. At most 12 ayat per image.
50. **Sharing opens the image preview**; "As text" is in its top bar.
51. **Cast uses a custom web receiver** (`cast-receiver/`). The receiver holds no Quran text:
    words and glyph codes arrive from the phone. The TV downloads recitation and page fonts
    itself and checks each against the SHA-256 the phone sent before using it.
52. **The Cast receiver id is build configuration** (`almushaf.castAppId` in
    `gradle.properties`). Empty means the app builds without a Cast button.

## Video tafsir

53. **Playlist IDs are never guessed.** Candidates are listed in `docs/video-sources.md` and the
    catalog stays empty until they are confirmed.
54. **Video is played only by YouTube's IFrame player**, with its controls, branding and ads.
    No background playback, no downloads, no picture-in-picture (see `docs/video-tafsir.md`).
55. **Watch progress and cached lesson lists share one database** (`video.db`). Because it holds
    progress it is never cleared on upgrade; schema changes need migrations.
56. **The remote catalog is not checksum-pinned**, unlike Quran content: it is a list of links
    that is meant to change without an app update. It contains no Quran text.
57. **Video tafsir is a sixth item in the bottom bar.** Material guidance is three to five; the
    request asked for it in the main navigation. Say if another item should give way.
58. **Lesson search matches every word of the query against the title**; a number also finds
    the lesson with that number.
59. **The bottom bar has a Mushaf button instead of Recitations** (owner's request). It opens
    the reader at the last place read. Recitations is opened from the home screen's quick
    actions. With six items there is no exact centre: Mushaf is third, beside the middle.
