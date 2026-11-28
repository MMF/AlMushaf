# Content status

What is in the app, what is not, and what needs the owner's confirmation before release.

## Shipped in the APK

| Content | Source | Licence status |
|---|---|---|
| Quran text (copy/share, verification) | Tanzil Uthmani v1.1 | CC BY 3.0, attribution shown in About |
| Displayed text, page layout, glyph codes | Quran.com API v4 (KFGQPC data) | **Confirm API content terms for redistribution in an app** |
| Madinah Mushaf page fonts (first juz bundled), Uthmanic Hafs font | KFGQPC via verses.quran.foundation | **Confirm KFGQPC licence wording; fonts are used unmodified** |
| Surah-name font | Quran.com | **Licence not stated; confirm or replace** |
| Word-by-word English meanings, transliteration | Quran.com API v4 | **Confirm** |
| Morphology (root, lemma, tags) | quran-morphology, from the Quranic Arabic Corpus | **GPL: confirm it is compatible with how the app is distributed** |
| Tajweed rule positions | Quran.com API v4 | **Confirm**; text itself not shipped |
| Reciter catalogue (13 reciters) | Quran.com audio API | **Confirm** |
| Interface font | IBM Plex Sans Arabic | SIL OFL 1.1 |

## Downloaded at the user's request

| Content | Source | Notes |
|---|---|---|
| Remaining 583 page fonts (about 199 MB) | `content` branch of this repository (temporary host) | Each verified against a SHA-256 recorded at build time; **redistributing the KFGQPC fonts publicly makes confirming their licence more pressing** |
| Recitations (surah MP3s) and timings | quranicaudio.com, Quran.com audio API | No checksums published; **recording rights per reciter to confirm** |
| Tafasir: al-Muyassar, as-Sa'di, Ibn Kathir, at-Tabari, al-Qurtubi, al-Baghawi, Ibn Kathir abridged (English) | Quran.com API v4 | No checksums; **rights per work to confirm** |
| Translations: Saheeh International, Abdel Haleem, Pickthall, Yusuf Ali, Hilali and Khan, Taqi Usmani | Quran.com API v4 | No checksums; **several are under copyright: confirm permission per work** |

Audio, tafsir and translations are fetched directly from third-party servers. Hosting
packs on a server the owner controls would add checksums to everything and remove the
dependence on those APIs staying as they are.

## Not available: stubbed behind interfaces

| Feature | Interface | Why |
|---|---|---|
| Warsh mushaf | `MushafDescriptor` + layout pack | No page-accurate word layout found in the open sources |
| Qira'at variants per word | `QiraatRepository` | No open, verified dataset found |
| I'rab | `IrabRepository` | Only prose books, not word-aligned or licensed |
| Arabic word meanings | `ArabicWordMeanings` | No licensed word-aligned dataset obtained |
| Thematic index | `TopicRepository` | The printed thematic mushaf is under copyright |
| Cloud sync of backups | `CloudSync` | Needs a provider |

## Things to have reviewed by a qualified person

- The 17 tajweed rule explanations (`feature/tajweed/.../strings.xml`), written for this app.
- The tajweed colour overlay: spot-check against a printed tajweed mushaf.
- The 40 ayah-of-the-day references (`DailyAyah`).
- Arabic interface wording throughout.
