# Testing

| Where | Kind | What it covers |
|---|---|---|
| `core/model` (JVM) | unit | Arabic normalisation, search query building and highlighting, HTML cleaning, khatmah planning, spaced repetition, reminder scheduling |
| `core/database` (device) | migration | User database 1 to 2, 2 to 3 and 1 to 3 with data preserved, validated against Room's exported schemas |
| `core/data` (device) | integration | Bundled Quran database (counts, divisions, word alignment); all 604 page layouts; reading position and history; bookmarks, notes, highlights; font download with checksum acceptance and rejection; search (text, exact phrase, filters, root, lemma, references, history); word tools; tafsir library against a mock server; khatmah; memorisation and quiz; backup and restore; tajweed spans |
| `core/mushaf` (device) | integration | Page measuring (flush lines, right-to-left order, centring, spacing, hit-testing, fallback font) and drawing |
| `core/audio` (device) | integration | Timing parsing and lookup; download worker (queue, resume by range, timings stored); reciter catalogue |
| `core/reminders` (device) | integration | Scheduling, rescheduling after ring and reboot, enable/disable, Friday rule |
| `app` (device) | Compose UI | Onboarding; reader paging, chrome, ayah actions, notes, list mode, resume; index and jump; search; recitations list; tafsir, word tools, root search, library; khatmah; memorisation review; reminders; memorisation mode; tajweed; backup controls |
| `app` (device) | screenshot | Reader, reader chrome, index (English light, Arabic dark), onboarding compared with references; other screens recorded |

Run:

```sh
./gradlew :core:model:test
./gradlew :core:database:connectedDebugAndroidTest :core:data:connectedDebugAndroidTest \
          :core:mushaf:connectedDebugAndroidTest :core:audio:connectedDebugAndroidTest \
          :core:reminders:connectedDebugAndroidTest :app:connectedDebugAndroidTest --max-workers=3
```

Last full run: 31 unit tests and 121 device tests, all passing. Running `connectedDebugAndroidTest`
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

## Room migrations

Schemas are exported to `core/database/schemas` and added to the test assets. Every change to
the user database adds a `Migration` to `UserMigrations` (generated from Room's own create
statements) and a `MigrationTestHelper` test. The content and library databases have no
migrations: they are replaced, not migrated.
