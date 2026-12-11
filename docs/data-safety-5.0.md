# Play Console Data safety: draft answers for version 5.0

A draft, based on what the code of version 5.0 does (commit tagged `v5.0`). Review before you submit.
The form must describe this version, not the old Xamarin app. If the current listing declares
anything the old app collected (for example ads or analytics), it has to be changed.

## What the app does with data, in short

- **No account, sign-in, ads, analytics or crash reporting.** The project has no Firebase,
  Crashlytics, ads SDK, analytics SDK or crash reporter.
- **Everything the user makes stays on the phone**, in the app's own database and preferences:
  reading position and history, bookmarks, notes, highlights, khatmah progress, reading plans,
  memorization cards, reminders, search history, reading time and settings.
- **The network is used only to download content**, with plain HTTPS GET requests that carry no
  user data, identifiers or custom headers (apart from a `Range` header to resume a download):
  - `raw.githubusercontent.com`: page fonts, tafsir packs and recitation timing files;
  - `download.quranicaudio.com` and `cdn.mp3quran.net`: recitation audio, streamed or downloaded;
  - `audio.qurancdn.com`: word-by-word pronunciation audio.
  These servers see the phone's IP address, as with any download. That is not "collection" by
  the developer in Play's sense. The app keeps none of it, and the developer receives nothing.
- **Text-to-speech** (listening to the tafsir) uses the phone's own speech engine with an offline
  Google voice. The app sends the text nowhere itself.
- **Sharing** (an ayah, an image or the app link) goes through the Android share sheet, only when
  the user chooses to share.

## Answers

### Data collection and security

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | Not asked once the answer above is No. If asked anyway: **Yes**, every request is HTTPS. |
| Do you provide a way for users to request that their data is deleted? | Not asked once the answer above is No. Data lives only on the phone; uninstalling or "Clear storage" removes it. |

With "No", the listing shows **"No data collected"** and **"No data shared with third parties"**.

### Data types

None collected, none shared: location, personal info, financial info, health, messages, photos and
videos, audio files, files and docs, calendar, contacts, app activity, web browsing, app info and
performance, device or other IDs.

## Permissions, and why none of them means data collection

| Permission | Used for | Leaves the phone? |
|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Downloading content; waiting for a network before downloading | No user data |
| `FOREGROUND_SERVICE`, `..._MEDIA_PLAYBACK`, `..._DATA_SYNC`, `WAKE_LOCK` | Playing recitation in the background; downloading audio | No |
| `POST_NOTIFICATIONS` | Playback controls, download progress, reminders, car-mode offer | No |
| `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED` | Reminders at the time the user set, also after a restart | No |
| `BLUETOOTH_CONNECT` (and `BLUETOOTH` up to Android 11) | Car mode: notice when the Bluetooth device the user marked as their car connects | The device's address is stored on the phone only |

## Things I'm unsure about: please check

1. **Google Cast.** Casting uses Google Play services' Cast framework (through `media3-cast`).
   Google's guidance for its own SDKs is what decides whether that needs declaring. Google Play
   services is part of the system, and Cast traffic goes between the phone, the user's TV and
   Google. My reading is that it needs no entry, but check Google's "Data safety" notes for the
   Cast SDK.
2. **Android Auto Backup** is on (`allowBackup="true"`, no rules file). The user's bookmarks, notes
   and settings are then backed up to the user's own Google account by Android. Google says backups
   handled by the system are not "collection" by the app, so no entry is needed, but you may want
   to mention it in the privacy policy.
3. **Text-to-speech engine.** The app picks an offline Google voice, so the text should stay on the
   phone. If that voice is missing, Android may use whatever engine the user installed, which
   could be an online one. That is the user's engine, not the app's, so I don't think it needs
   declaring.
4. **Privacy policy.** `store_listing/privacy-policy.html` and `privacy-policy-ar.html` already name
   `com.Quran.Tajweed`. Check that what they say matches the points above, and that the URL in
   Play Console points to where they are published.
5. **Old app's declarations.** I can't see what the current listing says. If it declared data
   collection for the Xamarin app, this form changes from "collects" to "doesn't collect", which
   Play accepts but shows to users after review.
