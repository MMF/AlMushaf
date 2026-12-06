# Store listing

Everything for the app's page on Google Play, in Arabic and English, for phones and tablets.
Generated on 29 November 2026 from the `redesign` branch.

## What is here

| Path | What | Play Console field |
|---|---|---|
| `ar/title.txt`, `en/title.txt` | App name (27 and 22 characters; limit 30) | App name |
| `ar/short-description.txt`, `en/short-description.txt` | One line (73 and 74 characters; limit 80) | Short description |
| `ar/full-description.txt`, `en/full-description.txt` | The full text (about 1,800 and 2,300 characters; limit 4,000) | Full description |
| `ar/release-notes.txt`, `en/release-notes.txt` | Notes for the first release (limit 500) | Release notes |
| `ar/phone/`, `en/phone/` | 7 phone screenshots each, 1080x1920 | Phone screenshots (2 to 8) |
| `ar/tablet/`, `en/tablet/` | 7 tablet screenshots each, 1920x1200 | 7-inch and 10-inch tablet screenshots (the same set serves both) |
| `ar/feature-graphic.png`, `en/feature-graphic.png` | 1024x500 | Feature graphic |
| `graphics/icon-512.png` | 512x512, the launcher icon | App icon |
| `privacy-policy.html`, `privacy-policy-ar.html` | The privacy policy | Privacy policy URL (see below) |
| `raw/phone/`, `raw/tablet/` | The plain captures the screenshots are made from | not uploaded |
| `build_listing.py` | Builds every picture from `raw/` | not uploaded |

Set Arabic as the default language of the listing and add English (United States) as a
translation; upload each language's own texts, screenshots and feature graphic.

The screenshots, in order: home, the page, index, player, search, statistics, night.

## Other fields

| Field | Value |
|---|---|
| App category | Books & Reference |
| Tags | Quran, Islam, Reading |
| Contains ads | No |
| In-app purchases | No |
| Price | Free |
| Target age | 13 and over is the simplest declaration. The app has nothing unsuitable for children, but declaring children as a target audience brings the Families policy requirements with it |
| Content rating questionnaire | Category "Reference, News, or Educational"; answer No to violence, sexuality, language, controlled substances, gambling, user-generated content, sharing of location and digital purchases. Expected rating: Everyone / PEGI 3 |
| Privacy policy URL | `https://github.com/MMF/AlMushaf/blob/main/docs/privacy-policy.md` (Arabic: `https://github.com/MMF/AlMushaf/blob/main/docs/privacy-policy-ar.md`). These are the policy as GitHub shows it; they need no GitHub Pages. The English address answers today with the text of 28 November; both show the current text once the `redesign` branch is merged into `main` |
| Contact email | `almushaf.app@gmail.com` (given by the owner, 29 November 2026). It is shown publicly on the store page, and users' mail goes there |
| Build to upload | `publish/AlMushaf-0.1.0.aab` (version 0.1.0, code 2, signed with the release key) |
| Website | Optional; the repository address can be used |

## Data safety form

The answers follow from the privacy policy.

| Question | Answer |
|---|---|
| Does the app collect or share any of the required user data types? | No |
| Is all user data encrypted in transit? | Not applicable: no user data is sent. Downloads of content use HTTPS |
| Can users request that their data is deleted? | Not applicable: nothing is held off the device. In the app, statistics and reading history can be cleared, and uninstalling removes everything |

Notes for whoever fills the form: the app has no accounts, analytics, advertising or crash
reporting. It downloads mushaf pages, tafsir, translations and recitations from GitHub,
quranicaudio.com and mp3quran.net at the user's request. Those requests carry no user data beyond what any
download does (the IP address seen by the server).

## Before uploading

- Read both descriptions once. They list what the app does today and state no religious
  ruling or virtue; the tafsir and translation names are as the app shows them.
- The descriptions name the tafsir and translation works and the recitations. The rights to
  distribute them are recorded as confirmed by the owner (docs/decisions.md, 108).
- The build to upload is `publish/AlMushaf-0.1.0.aab`, made with
  `./gradlew :app:bundleRelease` and signed with the release key. Raise `versionCode` in
  `app/build.gradle.kts` before building any later upload.

## Rebuilding the pictures

```sh
# 1. Record the screens (phone emulator, then the tablet emulator on port 5556):
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.captures=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.mfouad.almushaf.StoreCapturesEnglish,com.mfouad.almushaf.StoreNightCapturesEnglish,com.mfouad.almushaf.StoreCapturesArabic,com.mfouad.almushaf.StoreNightCapturesArabic
# 2. Copy the store_*.png captures into raw/phone and raw/tablet as <screen>-<ar|en>.png.
# 3. Frame them (needs Google Chrome and Python with Pillow):
python3 store_listing/build_listing.py
```

The privacy policy exists in four files with the same text as the app shows under Settings →
Privacy policy: `docs/privacy-policy.md` and `docs/privacy-policy-ar.md` (the addresses given
to the store) and the two HTML pages here. Change all of them, and the app's strings, together.
