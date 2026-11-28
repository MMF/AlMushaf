# AlMushaf (المصحف)

A native Android Quran reader: Kotlin, Jetpack Compose, Material 3. Page-accurate Madinah
Mushaf, no ads, no tracking, offline once content is on the device.

**The Quranic text is never typed or edited in this repository.** It is copied from verified
datasets by `tools/content-pipeline`, which aborts unless every ayah matches Tanzil. See
`content/SOURCES.md`.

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
