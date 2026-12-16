# Testing

| Where | Kind | What it covers |
|---|---|---|
| `core/model` (JVM) | unit | Reading statistics (streaks, week and month, goal) and the reading clock (idle, pause, sleep); Arabic normalisation, search query building and highlighting, HTML cleaning, khatmah planning, spaced repetition, reminder scheduling |
| `core/database` (device) | migration | User database 1 to 2, 2 to 3 and 1 to 3 with data preserved, validated against Room's exported schemas |
| `core/data` (device) | integration | Bundled Quran database (counts, divisions, word alignment); all 604 page layouts; reading position and history; bookmarks, notes, highlights; font download with checksum acceptance and rejection; search (text, exact phrase, filters, root, lemma, references, history); word tools; tafsir library against a mock server; khatmah; memorisation and quiz; backup and restore; tajweed spans |
| `core/mushaf` (device) | integration | Page measuring (flush lines, right-to-left order, centring, spacing, hit-testing, fallback font) and drawing |
| `core/audio` (device) | integration | Timing parsing and lookup; download worker (queue, resume by range, timings stored); reciter catalogue, including where the basmala must be recited |
| `core/reminders` (device) | integration | Scheduling, rescheduling after ring and reboot, enable/disable, Friday rule |
| `app` (device) | Compose UI | First run (opens on Home, nothing asked); reader paging, chrome, ayah actions, notes, list mode, resume; index and jump; search; recitations list; tafsir, word tools, root search, library; khatmah; memorisation review; reminders; memorisation mode; tajweed; backup controls |
| `app` (device) | screenshot | Reader, reader chrome, index (English light, Arabic dark) compared with references; other screens recorded |

Run:

```sh
./gradlew :core:model:test
./gradlew :core:database:connectedDebugAndroidTest :core:data:connectedDebugAndroidTest \
          :core:mushaf:connectedDebugAndroidTest :core:audio:connectedDebugAndroidTest \
          :core:reminders:connectedDebugAndroidTest :app:connectedDebugAndroidTest --max-workers=3
```

Last full run (16 December 2026, Android 17 emulator): 73 unit tests and 198 device tests, all
passing but 9 skipped. Running `connectedDebugAndroidTest`
for every module at once fails at dex merging in modules without tests; name the modules as above.

Not covered by automated tests: actual audio playback and its repeat rules (checked by hand on
the emulator), alarms actually firing, widgets on a launcher, and anything needing a real
network other than the tafsir screenshot.

## Screenshots

`ScreenshotTest.kt` captures screens and compares them with
`app/src/androidTest/assets/goldens/<name>.png` (at most 1% of pixels may differ). Captures
land in `app/build/outputs/connected_android_test_additional_output/`. To record or update
references, run the tests and copy the captures you accept into the goldens folder. They are
tied to the project emulator (Medium Phone, 1080x2400, started with `-gpu host`).

### Tablet

A tablet emulator, `Tablet_10in_API_37` (2560x1600, landscape), is used for the wide layouts:
the navigation rail, the two-page mushaf and lists kept to a reading width. Start it on port
5556 and run the same suite with `ANDROID_SERIAL=emulator-5556`. On a new emulator, run
`adb shell settings put secure immersive_mode_confirmations confirmed` once: otherwise the
system's "Viewing full screen" notice covers the reader the first time and takes focus from
the tests. The reference screenshots are phone-sized, so on the tablet the four compared
screens fail with "size differs"; that is expected.

### Captures for design review

`RedesignCaptures.kt` records Home, Index and the player with some reading behind them, in Paper
and Night. It is skipped in a normal run because the player needs a real recitation from the
network. To record:

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.captures=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.mfouad.almushaf.RedesignCapturesPaperEnglish,com.mfouad.almushaf.RedesignCapturesNightArabic,com.mfouad.almushaf.RedesignCapturesPaperArabic
```

The first class to run after a fresh install comes out in English whatever language it asks
for (the per-app language set before the first activity does not take), so the English class
is listed first. The pictures land with the other captures; the accepted ones are kept in
`docs/redesign/`.

## Room migrations

Schemas are exported to `core/database/schemas` and added to the test assets. Every change to
the user database adds a `Migration` to `UserMigrations` (generated from Room's own create
statements) and a `MigrationTestHelper` test. The content and library databases have no
migrations: they are replaced, not migrated.

## Manual checklist: things automated tests cannot judge

Run these on a real phone (and a real TV for Cast) before a release.

### The basmala in recitation (decision 128)
- [ ] Play al-Baqarah from ayah 1 with al-Minshawi: the basmala is heard first, in his voice, then "الم" with no gap or click.
- [ ] Let a short surah run into the next (al-Falaq into an-Nas): the basmala is heard between them, once.
- [ ] Play at-Tawbah from ayah 1, and let al-Anfal run into it: no basmala. Play al-Fatihah: the basmala once, as its first ayah.
- [ ] Play from the middle of a surah: no basmala. Repeat ayah 1 three times: the basmala once, before the first.
- [ ] Yasser ad-Dussary: al-Baqarah and an-Naba open with the basmala once (it is in his files), and so do an-Nazi'at and an-Nas (added by the app). **If any surah has it twice or not at all, correct `QDC_BASMALA_IN_FILE` in the pipeline.**
- [ ] Saad al-Ghamdi, Maher al-Muaiqly, Muhammad Ayyub, Muhammad al-Tablawi: several surahs each open with the basmala, once; the ayah (not the word) is marked as it is recited.
- [ ] Download one surah of a Quran.com reciter, go offline and play it: the basmala is still heard (al-Fatihah was downloaded with it).

### Page curl
- [ ] Drag a page slowly: the paper bends under the finger, the back is darker, a soft shadow follows the fold.
- [ ] The next page is reached by dragging from the left edge towards the right (right-to-left book).
- [ ] A fast fling completes the turn; a slow drag released before halfway falls back; past halfway it completes.
- [ ] Tap the left edge: next page with the same animation. Tap the right edge: previous page.
- [ ] No dropped frames while dragging on a mid-range phone (Developer options → Profile HWUI rendering).
- [ ] Settings → Page turn: Slide and None behave as named.
- [ ] System setting "Remove animations" on: the reader uses Slide.
- [ ] Tablet or unfolded phone in landscape: two pages show, the whole leaf turns, and its back shows the next pages.
- [ ] Dark page background: the back of the leaf and shadows still look like paper.

### Word sheet and taps
- [ ] Tap a word on the page: the sheet opens on the whole ayah with that word highlighted.
- [ ] Tap another word in the sheet: highlight and details move, the sheet stays open.
- [ ] Tap between lines or in the margins: bars toggle. Long press: ayah actions.
- [ ] The same in the ayah list, including with tajweed colours on.

### Auto-scroll (ayah list)
- [ ] Scrolling is smooth at the slowest and fastest of the 15 levels; the level shows and is remembered.
- [ ] Touch pauses; lifting resumes after a moment; scrolling by hand works while paused.
- [ ] The screen stays on while scrolling and may sleep again when paused or stopped.
- [ ] It stops at the end of the surah and offers to continue.
- [ ] "Follow recitation" keeps the recited ayah in view.
- [ ] Leave and return: the last-read position is where scrolling had reached.

### Share as image
- [ ] The image matches the mushaf page's script for several ayat, including a long one (2:282 is limited by the 12-ayah cap; try 2:255).
- [ ] Each background and size; the translation line; a range crossing a page boundary.
- [ ] Share to a messaging app; Save to gallery shows the image in Pictures/AlMushaf.

### Cast (needs the registration in `cast-receiver/README.md`)
- [ ] The Cast button appears in the reader and the player once an id is configured.
- [ ] Ayah mode: large ayah, surah and number, reciter, progress; the word highlight follows the audio.
- [ ] Page mode: the page matches the phone; highlight follows; turning pages on the phone turns the TV.
- [ ] Phone remote: play/pause, next/previous ayah, reciter, mode, translation on/off.
- [ ] Notification and lock-screen controls act on the TV.
- [ ] Reading with no audio: the page shows on the TV.
- [ ] Wi-Fi drop and return; app in background; ending the session returns audio to the phone at the same ayah.
- [ ] A long surah (al-Baqarah) plays: the receiver verifies the file in memory and may fail on small devices.


## Android Auto

**Not tested with the Desktop Head Unit.** The DHU is not installed in this SDK
(`extras/google/auto` is missing) and running it needs Android Auto's developer mode enabled by
hand on a phone. What was tested instead: `CarLibraryTest` connects a media browser to the
playback service, exactly as Android Auto does, and walks the tree, searches, asks for a surah
by id and by spoken request, starts a plan, and sends the custom actions.

To run the DHU yourself:
1. Android Studio → SDK Manager → SDK Tools → "Android Auto Desktop Head Unit Emulator".
2. On the phone: Android Auto settings → tap "Version" ten times → developer settings →
   "Unknown sources" on; then the ⋮ menu → "Start head unit server".
3. `adb forward tcp:5277 tcp:5277`, then run `~/Library/Android/sdk/extras/google/auto/desktop-head-unit`.

### Checklist for a real car (or the DHU)
- [ ] The app appears in the car's media sources with its icon.
- [ ] Root shows, in order: Continue listening (after something was played), Ready-made plans,
      Surahs, Juz, Reciters, Downloads. No list is cut short by the car.
- [ ] Surahs → a group → a surah: it starts within a few seconds on a connection, at once when downloaded.
- [ ] Now playing: surah name, reciter, ayah range for a plan or juz, and a picture.
- [ ] Next / previous move by one ayah. The extra buttons: repeat (icon changes), previous surah,
      next surah, change reciter, stop.
- [ ] Voice: "Play Surah al-Kahf", "شغّل سورة الكهف", "Play Surah Yaseen by Sudais", "Play Juz 30".
- [ ] "Continue listening" resumes the ayah where it stopped, also after the car was switched off.
- [ ] A phone call: recitation pauses and resumes. A navigation prompt: it ducks or pauses and comes back.
- [ ] Unplug and plug in again: playback state is right and nothing plays from the phone speaker by surprise.
- [ ] No connection: the "No internet connection" entry shows at the top; Downloads still plays.
- [ ] A plan (Ayat al-Kursi and the three surahs): each short surah repeats three times, then it stops.
- [ ] Nothing on the car screen needs reading while driving: titles are short and not truncated.

## Car mode on the phone
- [ ] Opens from the player sheet ("Car mode"); play/pause, previous and next are easy to hit without looking.
- [ ] Swipe left/right changes surah. "Choose" shows the same lists as the car. "Exit" leaves.
- [ ] Portrait and landscape both lay out well; the screen stays on.
- [ ] Settings → Car: choose your car's Bluetooth device; when it connects, a notification offers car mode.
- [ ] Sleep mode (al-Mulk plan → Listen): screen is dim, recitation stops at the end of the surah.

## Ready-made plans
- [ ] Each plan starts with one tap from the home screen; Read opens the right page; Listen plays the right ayat.
- [ ] Reminders ring at the chosen times, after a reboot too, and not when the plan was already done that day.
- [ ] al-Kahf: marked done after reading all its pages on a Friday, or after listening to the end.
- [ ] Pause and remove keep the history; starting again continues it.
- [ ] Ramadan: the dates shown match your calendar; the one-day adjustment moves them.
