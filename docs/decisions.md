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
