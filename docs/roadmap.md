# Roadmap

| Phase | Scope | Status |
|---|---|---|
| 1 | Design system, reader (Hafs 1422), index, last read, bookmarks/notes/highlights, themes, language | Built and tested |
| 2 | Audio with download and ayah highlighting, search | Built and tested |
| 3 | Tafsir and translations, word tools, word tracking | Built and tested; Arabic word meanings, i'rab and qira'at await datasets |
| 4 | Memorisation, khatmat, reminders, widgets | Built and tested; recording your own recitation not started |
| 5 | Tajweed, backup | Built and tested |
| 5 | Warsh mushaf, thematic Quran, qira'at, cloud sync | Interfaces only: no verified dataset (see content-status.md) |

## Not done, by requirement

| Requirement | State | Why |
|---|---|---|
| Warsh mushaf | Not started | No page-accurate word layout found; the reader architecture takes a second mushaf without changes |
| Tajweed colours on the mushaf page | List view only | Page fonts are one glyph per word, so letters cannot be coloured; KFGQPC colour fonts would be needed |
| Thematic Quran | Interface (`TopicRepository`) | The thematic mushaf is under copyright |
| Qira'at per word | Interface (`QiraatRepository`) | No open verified dataset |
| I'rab | Interface (`IrabRepository`); morphological tags are shown instead | Only prose books exist |
| Arabic word meanings | Interface (`ArabicWordMeanings`); English meanings are shown | No licensed dataset obtained |
| Dua of khatmah | A short congratulation only | The text of a dua must come from a cited source |
| Record own recitation | Not started | Marked as an optional later phase |
| Cloud sync | Interface (`CloudSync`) | Needs a provider chosen by the owner |
| Night-mode schedule | Not started | Theme follows the system or a manual choice |
| Default tafsir picker in Settings | Set from the tafsir panel instead | The last tafsir chosen becomes the default |
| Screenshot tests for every screen | Reader, index, onboarding compared; others recorded | Screens showing dates or network text are not compared |

## Waiting on the owner

- **Video tafsir series:** confirm the candidates in `docs/video-sources.md`; then they go into
  `downloads/video/catalog.json` and the bundled copy. Create the YouTube API key
  (`docs/video-tafsir.md`).
- **Cast:** host `cast-receiver/`, register it, set `almushaf.castAppId` (`cast-receiver/README.md`).
- **Page fonts in a public repository:** Quran Foundation's developer terms do not allow
  redistributing the fonts publicly. Decide: make the repository private and host the fonts
  elsewhere, or obtain permission.
- **Tajweed on the page and a Warsh mushaf:** options in `docs/research-tajweed-and-warsh.md`.
- **Thematic classification:** no dataset with a clear licence; the interface is in place.
