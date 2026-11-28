# AlMushaf Cast receiver

> **Not in use.** The app currently casts through Google's Default Media Receiver, which needs
> no registration or fee: the TV plays the recitation and shows the surah, reciter and a
> picture. This folder is the optional custom receiver that would also show the ayah or the
> mushaf page on the TV. Follow the steps below only if you want that.

The page a Chromecast or Google TV loads when the app casts. It is a static site: three files
and two fonts, no build step.

## What you need to do

1. **Host this folder over HTTPS.** Any static host works. With GitHub Pages: repository
   Settings → Pages → Source "Deploy from a branch" → branch `main`, folder `/ (root)`; the
   receiver is then at `https://<user>.github.io/AlMushaf/cast-receiver/`. (Pages serves only
   public repositories on the free plan.)
2. **Register as a Cast developer** at https://cast.google.com/publish (one-time fee of 5 USD,
   paid to Google).
3. **Add an application:** "Add New Application" → **Custom Receiver** → name `AlMushaf` →
   Receiver Application URL = the HTTPS address from step 1. You get an **Application ID**
   (eight characters, e.g. `A1B2C3D4`).
4. **Register your test devices:** in the same console, "Add New Device" with the serial
   number of each Chromecast or TV. Until the application is published, only registered
   devices can open it. Restart the device about fifteen minutes after registering.
5. **Put the id in the app's configuration:** in `gradle.properties` set
   `almushaf.castAppId=A1B2C3D4` and rebuild. With the id empty the app builds without
   casting and shows no Cast button.
6. **Publish** the application in the Cast console when you are ready for every device to
   reach it.

## How it works

- The phone drives everything over the custom channel `urn:x-cast:com.almushaf.app`:
  `ayah` (the words of the ayah being recited, which word is current, translation), `page`
  (the glyph codes of every line of the mushaf page and the font to draw them with),
  `highlight`, `mode`, and `pins`.
- **This receiver contains no Quran text.** Words, glyph codes and the basmala arrive from the
  phone's verified database.
- **Nothing is used unverified.** Recitation files and page fonts are downloaded by the TV and
  compared with the SHA-256 the phone sent (`pins`, `fontSha256`); on a mismatch the file is
  refused and a notice is shown. Verifying means holding the whole file in memory, so very
  long surahs may be more than a small Chromecast can take: test al-Baqarah on your device.
- Audio plays on the TV through the Cast media player; the phone's play/pause, next/previous,
  notification and lock-screen controls act on it.

## Fonts

`fonts/UthmanicHafs1Ver18.ttf` (KFGQPC) and `fonts/sura_names_v1.ttf` are copies of the fonts
the app bundles. Page fonts are loaded from the app's `downloads/` folder. The licence notes in
`docs/content-status.md` apply here too.

## Not verified

This receiver has not been run on a Cast device: that needs the registration above. Check
especially: the LOAD interceptor's verified playback, memory use on long surahs, and line
justification in page mode against the phone.
