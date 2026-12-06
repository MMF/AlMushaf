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
| Reciter catalogue (21 reciters) | Quran.com audio API (13), mp3quran.net API (8) | **Confirm** |
| Interface font | IBM Plex Sans Arabic | SIL OFL 1.1 |
| Title font | Reem Kufi (variable), from the Google Fonts repository | SIL OFL 1.1; licence text in `content/licenses/ReemKufi-OFL.txt`. Reserved font name "Josefin Sans" is not used |

## Downloaded at the user's request

| Content | Source | Notes |
|---|---|---|
| Remaining 583 page fonts (about 199 MB) | `downloads/` in this repository | Each verified against a SHA-256 recorded at build time; **redistributing the KFGQPC fonts publicly makes confirming their licence more pressing** |
| Recitations (surah MP3s) and timings | quranicaudio.com and the Quran.com audio API; cdn.mp3quran.net and the mp3quran.net API (ayah timings only) | No checksums published; **recording rights per reciter to confirm** |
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

## Ruqyah plan: list approved by the owner on 28 November 2026

The plan exists in the catalog (`plans/catalog.json`, id `ruqyah`) with **no ayat and
`approved: false`**, so it is not shown anywhere. I did not compose a list. The proposal below
is taken from Sheikh Abdul-Aziz Ibn Baz's fatwas on his official site (read 28 November 2026).
Both fatwas are about treating sihr, not a general-purpose list.

Source 1: "العلاج لمن به صرف أو عطف أو سحر", Majmu' Fatawa 8/144,
https://binbaz.org.sa/fatwas/2096 . The page lists, in this order:

1. al-Fatihah (surah 1)
2. Ayat al-Kursi (2:255)
3. al-A'raf 7:106–122
4. Yunus 10:79–82
5. Ta-Ha 20:65–69
6. al-Kafirun (surah 109)
7. al-Ikhlas, al-Falaq, an-Nas (112, 113, 114), three times each

followed by two supplications that are not Quran (not included: the plan is recitation only).

Source 2: "الدواء الشرعي للسحر", Majmu' Fatawa 6/368, https://binbaz.org.sa/fatwas/1694 .
The same list, except that the ayat of al-A'raf are **7:117–119**.

Surah numbers for the named surahs were identified by me; the ayah ranges are printed on the
pages.

**Decisions needed:**

1. Accept this source and list, or name another (the Permanent Committee and Ibn Uthaymeen were
   not searched).
2. al-A'raf 7:106–122 (source 1) or 7:117–119 (source 2).
3. Whether a list given for sihr should be offered under the general title "الرقية الشرعية".

On confirmation the segments go into the catalog and `approved` becomes true; no code changes.

**Outcome:** the owner accepted the Ibn Baz list. The catalog uses source 1 as written (the
numbered list, with al-A'raf 7:106–122, which contains the 117–119 of source 2), the three last
surahs three times each, and offers a repeat-the-whole-set switch. The two supplications are not
included: the plan is Quran recitation only. To use 7:117–119 instead, change one line of
`plans/catalog.json`.

**Changed on 29 November 2026 at the owner's request:** al-A'raf is now 7:117–119, as in source 2
(Majmu' Fatawa 6/368). The rest of the list is unchanged.

## The basmala in the recitation files

A surah recited from its beginning must open with the basmala (decision 128), so the pipeline
records for each reciter which surah files contain it. This is what was found on 6 December
2026 and how. **Nobody listened to the files**: the findings rest on the timings and on
measuring where there is sound, and should be confirmed by ear before release.

| Reciters | Finding | Evidence |
|---|---|---|
| Quran.com ids 2, 3, 4, 5, 6, 7, 9, 10, 12, 161, 168 | No file has the basmala | In every surah the first word of ayah 1 starts at the very beginning of the file (al-Ikhlas by al-Afasy is 13 seconds in all) |
| Abdul Basit, mujawwad (1) | No file has the basmala | Up to 5 seconds pass before the first word, but that stretch is silence (ffmpeg `silencedetect`, first 14 seconds of each file) |
| Yasser ad-Dussary (97) | Surahs 2 to 78 have it, 79 to 114 do not | About 3.1 s of recitation before ayah 1 in surahs 2 to 78, the length of his basmala in al-Fatihah (2.8 s); about 7.2 s where the isti'adha (3.7 s, as before at-Tawbah) comes first; nothing from surah 79 on. **Inferred, the least certain of these** |
| mp3quran.net: al-Ghamdi, al-Muaiqly, Ayyub, at-Tablawi | Every file has it | At least 3.6 s of recitation before ayah 1 in every surah but at-Tawbah. For al-Muaiqly and Ayyub the at-Tawbah file has no opening at all, so the opening elsewhere is the basmala; for al-Ghamdi and at-Tablawi at-Tawbah opens with about 3.7 s (taken to be the isti'adha), so theirs is **inferred** |

| mp3quran.net: Ali Jaber, Fares Abbad, Salah al-Budair, Jamaan al-Osaimi (added 7 December 2026) | Every file has it, but Maryam by Ali Jaber and ash-Shura by al-Budair | `basmala_probe.py`: the reciter's own basmala (ayah 1 of his al-Fatihah) is searched for in the opening of each file by comparing the sound; the two exceptions have nothing before ayah 1 and no match. **Measured, not listened to** |

`basmala_probe.py` was run over nineteen recitations on 6 and 7 December 2026 (figures in
`sources/mp3quran/basmala/`). It decides a file only when the sound matches the reciter's
basmala clearly, or the length of what precedes ayah 1 leaves no doubt; a recitation with any
undecided file is not offered. Left out on that ground: Ahmad al-Ajmi, Nasser al-Qatami (one
file undecided, an-Naba), Idrees Abkar, Bandar Baleela, Khalid al-Jalil, Salah Bukhatir,
Raad al-Kurdi, Mahmoud al-Banna, Mustafa Ismail, Abdulmohsen al-Qasim, Mansour as-Salimi and
Khalid al-Qahtani; Nabil ar-Rifai could not be read. The comparison does not work for every
voice (it finds almost nothing for Saad al-Ghamdi, whose files are known by their lengths),
so "undecided" does not mean the basmala is missing. Listening to the first seconds of each
file would settle these. Abdullah Basfar, Abdullah al-Juhani and Ali al-Hudhaify have faulty
timings.
