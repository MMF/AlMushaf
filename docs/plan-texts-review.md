# Plan texts (not used)

**Owner's decision, 28 November 2026: do not show any of these.** The plans keep their plain
descriptions. This file is kept as a reference only.

**Nothing in this file is shown in the app.** The plan descriptions in
`core/data/src/main/assets/plans/catalog.json` say only what each plan does. Any statement of
virtue or of timing is kept here until the project owner approves it, with its hadith and
reference.

How these were checked: the references and gradings below were read on 28 November 2026 from
hadithunlocked.com (which shows each scholar's grading), islamqa.info, hadeethenc.com and
binbaz.org.sa. sunnah.com and dorar.net could not be opened by the tool used, so the hadith
numbers have **not** been confirmed against sunnah.com. Al-Albani's gradings are as those sites
report them; his books were not consulted. Please have someone qualified confirm before any of
this is shown.

## Surah al-Kahf on Friday

- **Proposed text (not shown):** "Whoever recites Surah al-Kahf on Friday, light shines for him
  between the two Fridays."
- **Reference:** al-Hakim 3392; al-Bayhaqi, as-Sunan al-Kubra 6078, from Abu Sa'id al-Khudri.
- **Grading: disputed as a statement of the Prophet.** Al-Hakim: sahih chain. Adh-Dhahabi
  rejected it (the narrator Nu'aym has munkar reports). An-Nasa'i and Ibn Hajar: the form
  stopping at the Companion is the sounder one. Reported as sahih by al-Albani (Sahih al-Jami'
  6470, as cited by islamqa 10700). Ibn Baz called a related wording weak while recommending the
  practice because some Companions did it (binbaz.org.sa/fatwas/16775).
- **Recommendation:** if anything is shown, word it as a reported practice, not as a promise.

## Surah al-Mulk

- **Proposed text (not shown):** "A surah of thirty ayat interceded for a man until he was
  forgiven: Tabarak alladhi bi-yadihi al-mulk."
- **Reference:** at-Tirmidhi 2891; Abu Dawud 1400; Ibn Majah 3786, from Abu Hurayrah.
- **Grading:** hasan (at-Tirmidhi; al-Albani; Shu'ayb al-Arna'ut: hasan li-ghayrih). Al-Bukhari
  noted that the narrator's hearing from Abu Hurayrah is not known.
- **On "before sleep":** at-Tirmidhi 2892, from Jabir: the Prophet would not sleep until he had
  recited as-Sajdah and al-Mulk. **Grading disputed:** sahih (al-Albani), weak (Zubair Ali Za'i);
  at-Tirmidhi himself records doubt about the chain. The plan's name says "before sleep"; the
  owner should decide whether that timing rests on enough.

## Ayat al-Kursi

- **Before sleep.** Al-Bukhari 2311 (also 5010), from Abu Hurayrah: one who recites Ayat
  al-Kursi on going to bed has a guardian from Allah and no devil comes near until morning.
  Sahih. (Al-Bukhari relates it in mu'allaq form.)
- **After each prayer.** An-Nasa'i, as-Sunan al-Kubra 9848, from Abu Umamah: nothing keeps one
  who recites it after every obligatory prayer from Paradise but death. Graded sahih or hasan by
  several (al-Albani, Sahih al-Jami' 6464, as cited by islamqa 215945; Ibn Kathir: on
  al-Bukhari's condition), with criticism from others; Ibn Baz: "most likely established"
  (binbaz.org.sa/fatwas/6154). The plan does not include "after prayer"; noted for completeness.

## Al-Ikhlas, al-Falaq, an-Nas

- **Morning and evening, three times.** Abu Dawud 5082; at-Tirmidhi 3575, from Abdullah ibn
  Khubayb: "they will suffice you against everything". Hasan (al-Albani; al-Arna'ut);
  at-Tirmidhi: hasan sahih gharib.
- **Before sleep, three times.** Al-Bukhari 5017 (also 5748), from Aishah: the Prophet, on going
  to bed each night, recited them into his cupped hands and wiped over his body, three times.
  Sahih.
- **Effect on the app:** the catalog's default of three repetitions for these surahs comes from
  these two hadith. The user can change it to once or seven times.

## The last two ayat of al-Baqarah (not in a plan yet)

- Al-Bukhari 5009; Muslim 807, 808, from Abu Mas'ud: "whoever recites the two ayat at the end of
  al-Baqarah in a night, they suffice him." Sahih. Listed in case the owner wants them added to
  the evening set.

## Ramadan khatmah

- **Proposed text (not shown):** "Jibril met the Prophet every night of Ramadan and reviewed the
  Quran with him."
- **Reference:** al-Bukhari 6 (also 3220, 4997), from Ibn Abbas. Agreed upon.
- Al-Bukhari 4998, from Abu Hurayrah: the Quran was reviewed with him once a year, and twice in
  the year he died.

## What I need from you

1. For each plan: approve a text (as proposed, reworded, or none).
2. Decide the al-Mulk "before sleep" and al-Kahf wording given the gradings above.
3. Approved texts go into the catalog as `virtue_ar` / `virtue_en` with a `reference` field; the
   app will then show them on the plan's screen. That field does not exist yet, on purpose.
