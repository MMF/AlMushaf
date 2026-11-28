# Video tafsir

Lessons are YouTube playlists on the scholars' own channels. The app lists them through the
YouTube Data API and plays them with YouTube's embedded player.

## What the app does and does not do

- Plays videos only in **YouTube's official IFrame player** (the `android-youtube-player`
  library wraps that player in a WebView). YouTube's controls, logo and advertisements are
  shown as YouTube provides them; speed and quality are changed from the player's own menu.
- **No stream extraction, no downloading, no background or screen-off playback.** The player
  follows the screen's lifecycle and pauses when the app is left or the screen turns off.
- **No picture-in-picture.** YouTube's terms allow playback outside the visible player only for
  what YouTube itself offers; PiP of an embedded player is not clearly permitted, so it is left
  out. Say if you have confirmation that it is allowed and it can be added.
- Rotating the phone fills the screen with the player. The IFrame player's own full-screen
  button is switched off (a documented player parameter) because rotation does the same job.
- Recitation is paused before a video starts.
- A video that its owner does not allow to be embedded shows a message and "Open in YouTube".

## The catalog

`downloads/video/catalog.json` in this repository is the remote copy; the same file is bundled
in the app (`core/data/src/main/assets/video/catalog.json`) for first use and offline. The app
checks the remote copy at most once a day and on pull-to-refresh.

```json
{
  "version": 1,
  "series": [
    {
      "id": "khamis-baqarah",
      "title_ar": "…", "title_en": "…",
      "scholar_ar": "…", "scholar_en": "…",
      "description_ar": "…", "description_en": "…",
      "language": "ar",
      "playlist_id": "PL…",
      "thumbnail": "https://…",
      "sort_order": 1,
      "surah": 2
    }
  ]
}
```

`surah` is optional: set it when the whole series is about one surah. **The catalog is empty**
until the sources in `docs/video-sources.md` are confirmed.

## Lessons

- Fetched with `playlistItems.list` (50 per page, every page followed), stored in Room
  (`video.db`), refreshed at most once a day and on pull-to-refresh, browsable offline.
- Private and deleted videos are left out and the lessons renumbered.
- Position is saved every 5 seconds, on pause and on leaving; a lesson is watched at 90%.
- A lesson is linked to a surah only when its title says "سورة" followed by exactly one
  surah's name, or when the catalog gives the series a surah. Otherwise it has no link.
- Quota: one `playlistItems.list` call costs 1 unit; the default quota is 10,000 units a day
  **shared by every user of the app**. A 200-lesson series costs 4 units per refresh per user.
  If the app becomes widely used, either request more quota or serve the lesson lists as JSON
  from this repository (built by a scheduled job) so that users' phones never call the API.

## Creating the API key

1. Open https://console.cloud.google.com/ and create a project (for example "AlMushaf").
2. **APIs & Services → Library → "YouTube Data API v3" → Enable.**
3. **APIs & Services → Credentials → Create credentials → API key.**
4. Open the key and set **Application restrictions → Android apps → Add**:
   - Package name: `com.almushaf.app`
   - SHA-1 certificate fingerprint: one entry for **each** certificate that signs a build you
     use. Get them with:
     - debug builds: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
     - your release keystore: `keytool -list -v -keystore <your.jks> -alias <alias>`
     - Play Store builds: Play Console → your app → Setup → App signing → "App signing key
       certificate" SHA-1 (Play re-signs the app, so this one is different from your upload key).
5. Set **API restrictions → Restrict key → YouTube Data API v3**.
6. Give the key to the build, outside the repository. Any one of:
   - `local.properties` (already ignored by git): `almushaf.youtubeApiKey=AIza…`
   - `~/.gradle/gradle.properties`: `almushaf.youtubeApiKey=AIza…`
   - environment (CI): `ALMUSHAF_YOUTUBE_API_KEY=AIza…`
7. Rebuild. Without a key the app still builds; series screens then say the build is not set up.

The app sends the package name and certificate fingerprint with each request
(`X-Android-Package`, `X-Android-Cert`), which is how a key restricted to an Android app is
accepted for direct calls. A key in an APK can always be read by someone determined; the
restrictions above are what make a copied key useless outside this app's signature.
