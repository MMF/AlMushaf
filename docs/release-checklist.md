# Release checklist

What is done in the code, and what only the owner can do, before this goes to a store.

## Done in the code
- R8 shrinking and resource shrinking on for release builds.
- Release signing reads `keystore.properties` (see below); without it the debug key is used.
- All downloaded content is pinned to SHA-256 and refused on mismatch.
- No analytics, ads or crash reporting. Privacy policy in the app and in `docs/privacy-policy.md`.
- Arabic and English throughout, right-to-left layouts, per-app language.
- Tablet layout (navigation rail, two-page mushaf), dark and sepia themes, TalkBack labels.
- 73 unit tests and 198 on-device tests, run on emulators only.

## Needs the owner
1. **A release keystore.** Create one (`keytool -genkeypair -v -keystore almushaf.jks -alias almushaf
   -keyalg RSA -keysize 4096 -validity 10000`), keep it and its passwords safe and backed up,
   and add `keystore.properties` in the project root:
   ```
   storeFile=almushaf.jks
   storePassword=…
   keyAlias=almushaf
   keyPassword=…
   ```
   Both files are ignored by git. The APK in `publish/` today is signed with the **debug** key;
   a store build cannot be installed over it.
2. **Content licences** (see `content/SOURCES.md`, `docs/content-status.md`): the KFGQPC page
   fonts (plain and tajweed) in a public repository, the recitation recordings, the tafsir and
   translation texts, three reciter photographs left out for unclear licences.
3. **Religious review** by someone qualified: tajweed rule texts and the "tafkhim" label, the
   plan texts (`docs/plan-texts-review.md`), the ruqyah list (`docs/content-status.md`), the
   forty daily-ayah references.
4. **Device testing** with the manual checklists in `docs/testing.md`: page curl, tajweed
   colours on Android 9 and older (monochrome there), Android Auto in a car, car mode, Cast,
   widgets on a home screen, reminders after reboot.
5. **Privacy policy:** reviewed; the store address is
   https://mmf.github.io/AlMushaf/store_listing/privacy-policy.html (Arabic:
   `privacy-policy-ar.html` beside it). Switch on GitHub Pages for the repository
   (`store_listing/README.md`) so the address answers.
6. **Store listing:** screenshots, descriptions in both languages, content rating, data-safety
   form (answers follow from the privacy policy: no data collected or shared).
7. **Version:** `versionCode` 7 / `versionName` "7.0" in `app/build.gradle.kts`. The two stay in
   step: every release raises `versionCode` by 1 and sets `versionName` to the same number
   (8 / "8.0", 9 / "9.0"). A small fix release takes the next whole number too, never "7.1".
   **With each release upload its `mapping.txt`**
   (`app/build/outputs/mapping/release/mapping.txt`, rewritten by every release build), so Play
   shows readable crash stack traces. Keep a copy per version.
   Before uploading, read for a minute in the release build on an Android 10 emulator
   (AVD `LowRAM_API_29`): older phones have an older SQLite, and nothing else catches that.
8. **Hosting:** downloads come from this GitHub repository's `main` branch. For real traffic
   move them to a proper file host or CDN and update the base URLs in the pipeline.
9. **Not finished:** Cast needs a registered receiver; the Desktop Head Unit was not run;
   word meanings exist in English only; thematic classification has no dataset.
