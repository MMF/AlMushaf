# Decisions

Decisions taken while the owner was away. Each can be revisited.

1. **Application id `com.Quran.Tajweed`** (since 2026-12-11, version 5.0, versionCode 5): the app ships as an update of the owner's existing Play app, an old Xamarin build (versionCode 4). The code namespace and packages stay `com.mfouad.almushaf`. It was `com.mfouad.almushaf` before that, and `com.almushaf.app` until 2026-11-30, when Play Console refused it: that id belongs to another developer. Signed with the existing Play upload key (`keystore/upload.keystore`, alias `upload`).
2. **Toolchain: AGP 9.2.1, Kotlin 2.2.10, Gradle 9.4.1, KSP 2.3.4, compileSdk 37, targetSdk 36,
   minSdk 24.** The combination is already proven on this machine. Target 36 rather than 37
   because behaviour changes of API 37 have not been reviewed. compileSdk 36 was tried on
   2026-12-11 at the owner's request: Compose 1.12 requires 37, so compileSdk stays 37.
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

53. **The bottom bar has a Mushaf button instead of Recitations** (owner's request). It opens
    the reader at the last place read. Recitations is opened from the home screen's quick
    actions. With five items it is the centre one.
54. **The video tafsir section was removed** at the owner's request (it was built in commit
    8d8545a and can be restored from there).
55. **One long press opens one sheet.** A single tap never opens word details (it toggles the
    bars or turns the page at an edge). A long press on a word opens the ayah's sheet with two
    tabs: "Ayah" (the actions) and "Word" (the word's details, with the whole ayah). A long
    press that is not on a word opens the actions alone. This replaces decision 46.
56. **Wide screens (600 dp and more) use a navigation rail** at the side instead of the bottom
    bar, lists keep to 840 dp at most, and the mushaf uses the whole screen (two pages in
    landscape).
57. **Device tests run on the emulator only** (`ANDROID_SERIAL=emulator-5554`). They erase the
    app's data and Gradle uninstalls the app afterwards, so they must never run on a phone in use.
58. **Turning back on a single page is the mirror of turning forward** (owner's request): the
    page in view lifts from its right edge and folds to the left over the previous page. The
    two-page layout still brings the turned leaf back over the spine.
59. **The Home item always pops back to the home screen** at the bottom of the stack.
60. **A different page-turn sound and a haptic tick on manual turns were tried and withdrawn**
    at the owner's request (commit 50ee0ca). The first swish sound stays, with no vibration.
61. **The mirrored backward page turn (decision 58) was withdrawn** at the owner's request.
    Turning back plays the forward turn in reverse again: the previous leaf comes back over.
62. **Comparing two tafsirs side by side was removed from the tafsir panel** at the owner's
    request. One work is shown at a time; the picker still switches between works.
63. **The page-turn sound was removed** at the owner's request, with its setting. Pages turn
    silently. This replaces decisions 45 and 60.
64. **The playback notification shows whenever something is recited**, with pause, next,
    previous and Stop. The service registers its own session (the app drives the player
    directly, so no controller would do it), and the notification permission is asked for the
    first time a recitation starts.
65. **Reciter photographs are bundled only where the licence is clear** (four reciters, from
    Wikimedia Commons; credits in the About screen and `content/SOURCES.md`). The rest show a
    plain figure. Nothing is fetched from the network for pictures.
66. **The home screen shows the ayah of the day**: the same reference as the widget (decision 32),
    with the text from the Quran database. Tapping it opens the mushaf at that ayah.
67. **Settings are grouped into titled cards** under a header with the app's name and version.
    "About the app" holds the privacy policy, sources and references, and the version.
68. **The privacy policy describes what the code does** (no collection; downloads from GitHub and
    quranicaudio.com only). It is shown in the app and kept in `docs/privacy-policy.md`. It is a
    draft, not legal advice.
69. **Tajweed colours are on by default** in the ayah list, with a switch in Settings and in the
    reader's appearance sheet. The mushaf page itself still has no colouring (see
    `docs/research-tajweed-and-warsh.md`).
70. **Five widgets:** continue reading, today's wird, ayah of the day, shortcuts, Hijri date.
71. **The self-test no longer asks to put ayat in order** (owner's request). It asks to complete
    an ayah and what comes next.
72. **In the tafsir panel the ayah folds away while the commentary is scrolled** and returns when
    scrolling back, so a long tafsir gets the height.
73. **The reader's bottom bar is the page slider above the app's main navigation bar.** The
    list/page switch moved to the top bar beside the bookmark and appearance buttons; the
    separate "Index" link is gone because the navigation bar has it.
74. **The "repeat for memorising" dialog and its button in the ayah actions were removed** at the
    owner's request; memorisation will be redesigned later. The player's own repeat settings and
    the engine's repeat support remain (plans use them).
75. **Tajweed colours on the mushaf page use the KFGQPC colour page fonts (QCF V4)** as a second
    font set of the same mushaf (`downloads/mushaf/hafs_madinah_1422_tajweed/`, 604 fonts, 167 MB,
    SHA-256 pinned like the plain set). They use the same glyph codes, so the page layout is
    shared; the pipeline checks that every code of a page is in its colour font. Pages 1 to 3 are
    bundled, the rest download as they are read. If a colour font cannot be had, the plain page
    is shown. Replaces decisions 35 and 69. The licence question of the page fonts (roadmap)
    applies to this set as well.
76. **On dark pages the colour fonts are drawn through a colour matrix** that inverts lightness
    and restores hue (black becomes white, red stays red). The fonts themselves are not modified.
    Colour layers are drawn by Android 10 and later; older versions show these fonts in one colour.
77. **The colour guide's labels were established from data**, not assumed: on sample pages each
    font colour was matched against the app's tajweed annotations (natural, permissible,
    obligatory and necessary madd; qalqalah; ghunnah and ikhfa; letters not pronounced). The
    dark-blue colour matches none of the annotated rules; it is labelled "tafkhim" after the
    usual key of colour-coded mushafs and should be confirmed by someone qualified.
78. **Text hidden for memorising uses the plain page**, since colours would give letters away.
79. **The surah banner is drawn by the app**: a green band with rosettes and leaves and a pale
    cartouche. It is original artwork in the manner of the printed banner, not a copy of it.
80. **The listening library is one tree** (`ListeningLibrary`) used by Android Auto and by car
    mode: continue listening, plans, surahs in groups of twenty, juz in groups of ten, reciters,
    downloads. A request from a car or the assistant is resolved to a library id and played by
    the app's own player, so audio is still verified before it is played (it is downloaded
    first, not streamed).
81. **Ready-made plans are data** (`plans/catalog.json`): id, kind, rhythm, titles, description,
    segments (surah or ayah range with a repeat count), reminder times, sleep mode, loop option,
    approval flag. Adding a plan to the file adds it to the home screen, reminders, the car
    library and car mode with no code.
82. **Plan descriptions make no claims of virtue.** Hadith texts and references are kept in
    `docs/plan-texts-review.md` and are not shown until approved.
83. **The ruqyah plan is in the catalog without ayat and unapproved**, so it is hidden. Its list
    is proposed from a named source in `docs/content-status.md`.
84. **Ramadan starts on 1 Ramadan of the Umm al-Qura calendar** as the platform's calendar data
    (ICU) gives it, shifted by -1, 0 or +1 day at the user's choice. Enabled before Ramadan, the
    khatmah starts on the first day; enabled during it, it starts today and the remaining days
    are the goal (so the daily portion grows: that is the catch-up). "Two khatmat" gives each
    half of the days; the second is started when the first is finished.
85. **A recitation plan is done for the day** when its playlist was heard to the end, or when
    every page holding its ayat was shown in the reader that day. Listening on a day it is not
    due is still recorded. A streak counts consecutive due days and is not broken by today
    still being open.
86. **Plan reminders are ordinary reminders** (type PLAN), so they survive reboot and Doze like
    the others; they stay silent when the plan is paused, removed, or already done that day.
    They are left out of backups and rebuilt from the plan's state.
87. **Car mode cannot open by itself when the car connects**: Android does not let an app start
    a screen from the background. A notification offers it with one tap.
88. **Sleep mode is car mode with the screen dimmed**; the plan's playlist stops by itself at the
    end of the surah.
89. **Opening the reader from a plan is done directly in the tap handler.** Doing it from a
    coroutine left a navigation entry half-created and crashed when the activity closed.
90. **Splash screen:** the app's emblem on its green, through the platform splash screen API
    (androidx core-splashscreen), leaving with a short fade. No name is drawn under the emblem:
    the platform allows only an image there, and none has been designed.
91. **The surah-name frame is a picture supplied by the owner** (`core/mushaf/src/main/assets/mushaf/
    surah_banner.webp`; the file as received is kept in `tools/content-pipeline/sources/artwork/`).
    Its ornamented ends keep their proportions and only the plain middle stretches, so it fits
    every page width. On dark pages it goes through the same colour matrix as the tajweed fonts.
    The drawn banner of decision 79 remains as the fallback. Where the picture comes from and
    its licence are for the owner to record before release.
92. **The app icon and splash emblem are a photograph of an open mushaf supplied by the owner**
    (`drawable-nodpi/ic_launcher_photo.png`, cut out of `tools/content-pipeline/sources/artwork/
    app_icon_source.webp` and set on the app's green). The themed (monochrome) icon keeps the
    drawn emblem. The photograph's origin and the right to use it as an icon must be confirmed
    before a store release: an earlier copy carried a retailer's logo.
93. **Tajweed colours are off by default** (owner's request), on the page and in the ayah list.
    The switch is in the reader's appearance sheet and in Settings. Someone who had never
    touched the switch sees the plain page after updating.
94. **The page slider was removed from the reader's bottom bar** (owner's request). The bar is
    now the app's navigation bar alone; a page is reached from the index or "Go to".
95. **The reader's bars hide themselves after ten seconds without activity.** Turning the page,
    switching between page and list, or opening a sheet restarts the count; they do not hide
    while a sheet is open.
96. **Every reciter has a portrait**, taken from pictures found online (quran.com, assabile.com,
    Wikipedia), at the owner's instruction and without checking licences. The credits were
    removed from the app's sources screen and from `content/SOURCES.md`; where each picture came
    from is recorded only in `tools/content-pipeline/sources/reciters/images.json`. This replaces
    decision 65 and is a known risk for a store release.
97. **Owner's decisions, 28 November 2026:** the page fonts (plain and tajweed) stay in this
    repository's `downloads/` folder and are served from it; the owner has the right to use the
    app-icon photograph; the reciter portraits are accepted as they are; the surah-name frame
    picture is fine to use.
98. **Owner's decisions, continued:** the ruqyah plan is live with Ibn Baz's list (Majmu' Fatawa
    8/144; see `docs/content-status.md`), replacing decision 83. No virtue or timing texts are
    shown for any plan (`docs/plan-texts-review.md` is reference only). The "tafkhim" label, the
    tajweed lesson texts and the daily-ayah references are accepted as they are.
99. **Cast uses Google's Default Media Receiver** (owner's decision): no registration, no fee.
    The Cast button is always offered where Play services are present. The TV plays the
    recitation and shows the surah, reciter and picture; it does not show the ayah or the page,
    and the phone's TV-display controls are hidden. With this receiver the TV fetches the audio
    itself, so **cast audio is not checksum-verified** (the default receiver cannot do it); on
    the phone audio is still verified. The custom receiver in `cast-receiver/` stays available:
    setting `almushaf.castAppId` switches to it. Replaces decisions 51 and 52.
100. **Recitation streams at once** (owner's decision, replacing decision 39): a surah already
     downloaded plays from the device; anything else is streamed from its host without waiting.
     A streamed surah is not checksum-verified; downloads still are. Nothing is downloaded in the
     background while listening.
101. **The splash shows "المصحف" under the emblem** on Android 12 and later (the platform has no
     place for it on older versions). The word is set in the app's own typeface.
102. **The Mushaf item of the navigation bar shows the book photograph** instead of a symbol.
103. **Release signing key created** (`secrets/almushaf-release.jks`, RSA 4096, valid to 2056) with
     `keystore.properties` in the project root; both are ignored by git. Release builds are signed
     with it from now on. Losing the key or its password means no update can ever be installed
     over a released build, so it must be backed up outside this computer.
104. **Owner's decisions, continued:** memorisation, Warsh and thematic classification are set
     aside for now; the long-press sheet keeps the menu first; the two-page leaf turn is right as
     it is; the `content` branch question is closed (the default branch is now `main`).
105. **The auto-scroll control sits just above the reader's bottom bar** in the ayah view and
     shows and hides with the bars. When scrolling stops at the end of a surah the bars return
     so "continue" can be seen. The mushaf page does not scroll, so it has no such control.
106. **Pinching with two fingers changes the text size in the ayah view** (0.7 to 2 times), saved
     when the fingers lift; it is the same setting as the font-size slider. The mushaf page keeps
     its fixed layout and does not zoom.
107. **Arabic word meanings come from "السراج في بيان غريب القرآن"** (owner's choice). The text is
     QuranEnc.com's `arabic_seraj`, unchanged and credited in the sources screen, as its terms
     require. Each entry's place in the ayah comes from Tafsir-Kalimat-DB and is kept only when
     the words at that place in the app's verified text match the entry's own phrase: of 6,109
     entries, 6,070 were placed as given, 10 were located by search, and 29 are left out. The
     book explains difficult words and phrases only (about 8,400 of 77,429 words), so most words
     show the English gloss alone. Shown in the word sheet as a section, with a gold dot under
     the words that have one.
108. **Owner's decisions, continued (29 November 2026):** downloads stay hosted in this GitHub
     repository; rights to the recitations, tafsir and translations are confirmed by the owner;
     the privacy policy is reviewed and published as HTML in `store_listing/` (English and
     Arabic); the signing key has been backed up by the owner.
109. **The ruqyah plan recites al-A'raf 7:117–119** (owner's choice between Ibn Baz's two lists),
     not 106–122. The `content` branch has been deleted by the owner.
110. **Visual and motion redesign, step 1 (owner's brief, 29 November 2026): "a modern illuminated
     manuscript".** The design system was rebuilt in `core/designsystem` (colour tokens for Paper,
     Night and Sepia, a two-family type scale, ornaments and icons drawn in code, motion tokens,
     shared-element helpers; see `docs/design-system.md`) and three screens were redrawn on it:
     Home, Index and the audio player. The rest follow screen by screen after the owner approves
     this step. Work is on the `redesign` branch.
111. **Titles are set in Reem Kufi** (SIL OFL 1.1), text stays in IBM Plex Sans Arabic. A Kufic
     display face was chosen over a Naskh or Ruqaa one because early Quran headings were Kufic and
     it sits well beside geometric ornament. Surah names keep the surah-name glyph font.
112. **The navigation bar's mushaf item is a drawn icon on an emerald seal**, not the photograph of
     decision 102, because the brief asks for one drawn icon set and no pictures. The app icon and
     splash still use the photograph of decision 92 until their turn in the rollout.
113. **The player is a full screen that the mini player grows into**, not a bottom sheet, and now
     has the transport (previous, play/pause, next), progress through the surah with a tick where
     each ayah begins, and the surah's name. Every option of the old sheet is kept, with the same
     test tags. Its artwork is a drawn medallion and it shows no portrait; the reciter list in the
     player is text only. Portraits elsewhere (decision 96) are untouched for now. Progress is
     shown, not dragged: seeking by dragging would be a new feature.
114. **The home screen's memorisation card became a tile of the quick-action grid** (three across,
     two down), with the number of reviews due as a badge; what the card said is read by TalkBack
     as the tile's state. A khatmah card was added under the wird card: the wird ring now shows
     today's portion and the khatmah card shows the whole.
115. **The index lists surahs under sticky juz headings** (the juz each surah begins in) and has a
     fast scroller. In Arabic the surah's name is shown in calligraphy only, with the plain name
     as its accessibility label; in English the plain name leads and the calligraphy follows.
116. **Opened to resume reading, the reader grows out of the page miniature on the home screen**
     (a shared element); opened at a chosen page or ayah it fades in as before. The miniature is
     the real page drawn small with the page's own font when it is on the device.
117. **Predictive back is switched on** (`android:enableOnBackInvokedCallback`).
118. **Reading themes were retuned to the new palette** (`PagePalette`): colours only. Page glyphs,
     layout and text are unchanged. The reference screenshots are not yet re-recorded; that waits
     for the owner's approval of the design.
119. **Reading statistics** (owner's request, 29 November 2026). The app records how long the
     mushaf is open and in use each day, and which pages were rested on, and shows it on a
     statistics screen opened from a card on the home screen: today against a daily goal, days
     in a row, a bar for each of the last 7 or 30 days, and totals. What counts:
     - Time is counted only while the reader is in front, in ten-second steps, and stops after
       five minutes without a touch, a page turn or a scroll. Following a recitation with
       "follow the recitation" on counts as reading without a touch.
     - A page counts once it has been open for twenty seconds; a page counts once a day.
     - A day counts towards "days in a row" from one minute of reading. Today not yet read does
       not break the run.
     - Listening without the mushaf open, and time in tafsir or memorisation screens, is not
       counted.
     The daily goal is the reader's own choice (none, 5 to 60 minutes; 10 by default). The
     screen's words report what happened and nothing more: no statement of virtue or reward is
     shown, in keeping with decision 98. Everything is in the user database on the device
     (version 5, tables `reading_time` and `reading_page`), is included in the backup file, and
     can be cleared from the screen. A backup made before this version leaves the statistics on
     the device as they are. The privacy policy names it. Calculation is in
     `core/model/ReadingStats.kt`, with unit tests.
120. **The primary colour is the brown of the surah-name frame, not emerald** (owner's request,
     29 November 2026). The values were measured from the frame picture: `#664C37` (primary in
     Paper and Sepia), `#281D18` (its outline; the deep tone), `#CCA077` (its tan field; primary
     in Night). The hero card, medallion, play button, selection fills and the page's selection
     tint follow. Gold accents, backgrounds and text are unchanged, so Night keeps the slightly
     green darks of the original brief. The app icon and splash still carry the old green.
121. **Brown everywhere, no green left** (owner, 29 November 2026: "reflect in all screens").
     Following decision 120: the Night theme's backgrounds, surfaces and dividers, which were
     slightly green in the original brief, are now warm (`#14110E`, `#1D1915`, `#28211B`), and
     the grey-green text tones of Paper and Night are warm neutrals. Colours that were written
     into screens instead of read from the tokens were moved onto them: the settings header, car
     mode, the home-screen widgets, the artwork shown by the system's media controls, the splash
     background, the hosted privacy pages and the Cast receiver. Two greens remain on purpose,
     because the reader chooses them: the "green tint" page background and the green bookmark
     colour.
122. **Owner's requests, 29 November 2026 (afternoon):**
     - The Friday reminder is called "سورة الكهف" ("Surat al-Kahf"), not "كهف الجمعة".
     - **The splash screen stays for two seconds** on a cold start, whatever the device's speed.
       Rotating the screen or returning from the background does not show it again.
     - **The launcher icon is the mushaf on a white square with rounded corners**, drawn inside
       the icon on the app's brown, because the outer shape of an icon (circle, squircle) is
       the launcher's choice and cannot be set by the app. The picture is generated from the
       owner's photograph (`ic_launcher_tile.png`). Replaces the white background of decision 92.
     - **A welcome journey** of five pages (welcome, reading, understanding, listening, keeping
       it up) is shown once, after the first-run choices of language, mushaf and reminder, and
       before the first page. It can be skipped from any page, and Settings → "جولة في
       التطبيق" shows it again. It comes after the language step so that it is read in the
       language just chosen. Every line names something the app does today; it states no virtue.
       Someone who already finished the first-run choices before this version is not shown it
       unasked.
     - **Reminders:** a bare "plan" reminder is no longer offered on the reminders screen (it
       appeared under the review label); plan reminders are set on each plan's own screen.
123. **The launcher icon is the mushaf, large, on an all-white background** (owner, 29 November
     2026, after seeing the white square on brown of decision 122 on the phone). The book is 58
     of the icon's 108 units wide, against about 44 inside the square. The launcher still
     chooses the outer shape.
124. **The splash is drawn by the app** (owner, 29 November 2026: the flat brown was too solid).
     The system's splash screen can show only a flat colour and an icon, so it is reduced to
     the app's brown for the instant before the first frame, and the app then draws its own for
     two seconds, counted from when it is first drawn: the brown field with the star-and-cross
     lattice of the home card, the mushaf rising 18dp into the centre as it fades in, and the
     app's name below. It is shown from a cold start only. Replaces the two-second hold of
     decision 122 and the system splash icon and wordmark of decisions 90 and 101.
125. **The bottom navigation bar was redrawn** (owner's brief, 29 November 2026; `MainNavBar.kt`).
     The mushaf button is raised a third above the bar and seated in a rise of the bar's own
     edge, with the hairline following the curve and a very soft shadow above it. A thin gold
     ring around the button shows today's wird (pale track; a darker arc from the top,
     clockwise, moving when progress changes; the track alone when no khatmah is running). The
     button has its label on the line of the others. A tap opens the last place read; a long
     press offers last read, bookmarks and go to page. The open section has a filled icon and
     a bolder label, and its pill slides between sections. TalkBack reads the button as
     "المصحف، متابعة القراءة" with the wird as a percentage. The bar is laid out at its flat
     height and the rise is drawn above it, so nothing around it may clip: the reader's bars now
     slide in rather than grow. Tablets keep the side rail on the main screens; the bar appears
     there inside the reader. Replaces the seal of decision 112.
126. **Rollout of the redesign, first pass** (owner: "go ahead", 29 November 2026).
     - Every screen now uses the app's own icons; no Material icon is left in the app. Thirty-odd
       icons were added to `AppIcons` for it.
     - Every chip is the app's pill (`AppFilterChip`, `AppAssistChip`).
     - Settings and Recitations have the large header of Home and Index.
     - The reader's top bar is translucent, the page bookmark drops in as a ribbon with a light
       haptic, and **the page slider is back**, with a mark where each juz begins, the page and
       juz shown while dragging, and a tick as the handle crosses a juz. This reverses decision
       94, as the redesign brief asked.
     - Downloads has an empty state; completing a khatmah shows the medallion with one haptic.
     - Titles on inner screens stay in the Kufi face (owner's choice).
     - On the home card the surah's name is in the mushaf's calligraphy in Arabic, as in the
       index (owner's request).
     - The privacy policy's Contact section gives `almushaf.app@gmail.com` beside the
       repository's issues page, in the app and in every copy of the policy.
     Not yet redrawn: the ayah action sheet and word sheet, search, tafsir, plans, memorisation
     and onboarding beyond their new colours, icons and chips; loading skeletons; the index row
     growing into its page; the ayah highlight fading in; the celebration on finishing a wird.
127. **Four more reciters, from mp3quran.net** (owner's request, 6 December 2026): Saad
     al-Ghamdi, Maher al-Muaiqly (the source's "mujawwad" recording, the only one of his with
     timings), Muhammad Ayyub and Muhammad al-Tablawi. The Quran.com audio API has none of
     them. Their ids in the catalogue are the source's recitation id plus 1000. mp3quran.net
     gives the time of each ayah but not of each word, so with these reciters the ayah being
     recited is marked and the word is not. The audio stays on cdn.mp3quran.net and is pinned
     by SHA-256 like the rest; the ayah timings are rewritten into the shape of the Quran.com
     timings and served from `downloads/`. They have no portraits yet. Twelve other reciters
     were looked at and left out: three for faulty timings (a missing or empty ayah), nine
     because their files do not clearly open every surah with the basmala (see 128).
     `tools/content-pipeline/mp3quran.py` holds the list.
128. **A surah recited from its beginning opens with the basmala**, except at-Tawbah, and
     al-Fatihah whose first ayah it is (owner's instruction, 6 December 2026). The Quran.com
     surah files start at ayah 1 without it, so until now the app recited surahs without the
     basmala. Now the reciter's own basmala, the first ayah of his al-Fatihah cut out of that
     file, is played before the surah. It is played when a surah is started at ayah 1, when
     recitation runs on into the next surah, when the listener moves to a surah's first ayah,
     and each time a repeated passage that begins a surah starts again. It is not repeated
     when ayah 1 alone is repeated, nor when stepping back to ayah 1 with "previous". The
     catalogue says for each reciter which surah files lack it (`basmalaMissing`) and where it
     is in his al-Fatihah (`basmala`); how that was established is in `docs/content-status.md`.
     Downloading a surah that needs it downloads al-Fatihah too, so it also works offline; if
     the basmala cannot be fetched, the surah is recited without it rather than not at all.
     **Not on a Cast device**: the receiver cannot play part of a file.
129. **Nothing is asked on a first run** (owner's instruction, 6 December 2026). After the
     splash the app opens on Home, in Arabic, with the light theme and a white mushaf page.
     The language, mushaf and reminder steps are gone, and with them the offer to download the
     whole mushaf and to set a reminder at once; all of these are in Settings. The tour is no
     longer shown by itself; it stays in Settings for whoever wants it. The theme no longer
     follows the device unless "system" is chosen. This replaces decision 13 and the first-run
     parts of decisions 42 and 122 (the welcome journey).
130. **The bar's fourth section is Tools, not Search** (owner's instruction, 6 December 2026).
     Tools is a grid of tiles, an icon on a medallion with its name beneath: Search,
     Memorisation, Memorisation test, Recitations, Listening, Khatmah, Reading statistics, Tajweed rules
     (moved here from Settings on 7 December 2026), Reminders (also still in Settings) and
     Share the app (the system's share sheet with the app's address on Google Play).
     Search and Recitations keep the bar and mark Tools as the section one is in.
131. **Search finds an ayah by its number in a surah.** Besides "2:255", a surah's name with a
     number ("البقرة ٢٥٥", "سورة الكهف آية ١٠", "Yusuf 4") is a reference, and so is a number
     alone when the search is limited to one surah. `SearchQuery.reference`.
132. **Listening** (Tools): from a surah and ayah to a surah and ayah, each ayah repeated a
     chosen number of times and the whole passage a chosen number of times, with the reciter
     last chosen anywhere in the app (changing him here changes the default). It plays as a
     one-passage playlist. For this a repeated passage may now span surahs: the count of
     passes survives the engine's own restarts (queue ran out, or the passage begins in a
     surah no longer queued). A passage set earlier is dropped when something outside it is
     played; before, playing another surah after a repeat could stop at once.
133. **Memorisation test on the page** (Tools). One ayah, picked at random from the whole Quran
     or from a chosen surah, is shown where it stands on its mushaf page and the rest of the
     page is hidden. A touch on a hidden ayah uncovers that very ayah (at first a touch
     uncovered the neighbour of what was shown, which read as the wrong ayah being pressed);
     two buttons uncover the ayah after and before what is shown, and the page follows onto
     the next or previous page. Nothing is scored or stored. The page is drawn whole, narrower where
     the screen is short, so the ayah is where it is in the mushaf.
134. **A backup goes to a file and comes back from one**, through the system's file chooser.
     (A Google Drive choice was added on 6 December 2026 and removed the next day at the
     owner's instruction.)
135. **A long press on a word opens the word's own sheet** (owner's design, 6 December 2026),
     in place of the "Ayah / Word" tabs. From the top: a brown header with the surah, ayah and
     juz and the ayah's share, bookmark and note on white discs; the whole ayah on one line that
     scrolls sideways only, the English meaning under each word, the pressed word marked and
     any other selectable; a box of fixed height that starts at once with the tabs (the word is not shown a second
     time): Meaning (the Arabic explanation first where there is one, the English under it,
     then the "Hear the word" button), Morphology (root and its occurrences), Form (dictionary form, verb
     pattern, pronunciation) and Parts; and, always in view, Tafsir (the tafsir panel as it
     was) and "Listen to the ayah" (that ayah alone; the sheet stays open). Both buttons are filled. The
     ayah's other actions (highlight, copy, recite from here) are no longer reachable from
     this sheet (owner's instruction): a long press on the ayah's number, or beside the ayah
     in the list, opens the ayah's sheet.
136. **Word audio** is streamed from Quran.com's word-by-word recordings,
     `https://audio.qurancdn.com/wbw/SSS_AAA_WWW.mp3`. It is not stored and not pinned by
     hash, unlike downloaded content. A recitation in progress gives way for the word and
     resumes. The privacy texts name the address.
137. **The tafsir panel has the word sheet's brown header** (owner's instruction, 6 December
     2026): surah, ayah and juz, and on it only the steps to the previous and next ayah (and
     Close where the panel is a side pane). The header is shared: `SheetHeader`.
138. **Memorising and the ayah list last only while the mushaf is open** (owner's instruction,
     6 December 2026). Leaving the reader for another screen, or putting the app away, turns
     hidden text off and returns to the page view, so the mushaf is the plain page the next
     time it is opened. Turning the device does not count as leaving.
139. **The mushaf page can be given a border** (owner's instruction, 6 December 2026): a
     switch in the reader's background sheet, off unless turned on. The border is drawn, not
     a picture, in the colours of the surah-name frame (ochre band, dark rules, grey lozenges);
     the text is moved in to make room for it. Page view only.
140. **Portraits for the four mp3quran.net reciters** (owner's instruction, 6 December 2026),
     found as those of decision 96 were; sources in `sources/reciters/images.json`.
141. **A section of the navigation bar always opens on its first screen** (owner's
     instruction, 7 December 2026). The stack inside a section is no longer saved and
     restored when moving between sections: Tools shows the tools, not the tool left open.
142. **A page waits for its own font rather than flashing the plain one** (owner's report,
     7 December 2026). A page whose font is not on the device is left empty for up to 2.5
     seconds while the font comes; only after that is it shown in the plain font, to change
     when the font arrives. Fonts are fetched for eight pages ahead and two behind, four at a
     time.
143. **A light tick is felt as a page turns** (owner's instruction, 7 December 2026), by hand
     or when the page follows a recitation; not on a jump made from the index or the slider's
     first placement.
144. **Four more reciters from mp3quran.net** (owner's instruction, 7 December 2026: more
     reciters are welcome even without word following): Ali Jaber, Fares Abbad, Salah
     al-Budair and Jamaan al-Osaimi. Only recitations whose every file could be decided for
     the basmala were taken (`docs/content-status.md`). They highlight the ayah, not the word.
145. **Backup is to a file only; Reminders and the tajweed rules are tiles of Tools; Listen
     in the word sheet closes the sheet** (owner's instructions, 7 December 2026).
146. **Edge to edge stays on androidx `enableEdgeToEdge()`** (owner's decision, December 2026).
     Play's notice "deprecated APIs for edge-to-edge" (`mb1.Q`, `nb1.Q`, `pb1.Q`) comes from
     androidx.activity's own code (`EdgeToEdgeApi23/26/29.setUp`, activity 1.11.0), not ours.
     The short names change with every build: in 7.0 they are `pb1.J`, `qb1.J`, `sb1.J`.
     Versions up to 1.14.0-alpha03 still make those calls: recheck when a new one ships.
147. **Lists scroll behind the gesture handle; three-button navigation gets a veil** in the
     page's colour, so the system's buttons stay readable over passing content. Home, whose
     title scrolls away too, has the same veil behind the status bar.
148. **SQL stays within what Android 7 ships (SQLite 3.9)**: no `ON CONFLICT ... DO UPDATE`, window
     functions or `RETURNING`, and lists in groups of at most 999. Version 5.0 crashed on
     Android 10 and older after ten seconds of reading because of one such statement; the
     compiler does not catch this.
