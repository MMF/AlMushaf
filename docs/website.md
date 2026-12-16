# Website

`website/` is the whole site for https://almushaf-app.mfouad.dev: plain HTML and CSS, no build step and no JavaScript.

## Publish on Cloudflare Pages

- By upload: Workers & Pages → Create → Pages → upload the `website` folder.
- From Git: connect the repository, leave the build command empty, and set the output directory to `website`.

Then add `almushaf-app.mfouad.dev` under Custom domains.

`_headers` and `_redirects` are read by Cloudflare Pages and are not served. The security policy allows no scripts, so
Cloudflare features that inject a script (Web Analytics, Rocket Loader) will not run unless the policy is changed.

## Search engines and AI agents

- Keep Cloudflare's AI crawler blocking and managed `robots.txt` off for this domain, or they override `robots.txt`.
- Add the site in Google Search Console and submit `/sitemap.xml`.
- The home and topic pages have a plain-text copy beside them (`index.md`), and `llms.txt` lists them for AI agents.
- `robots.txt` holds only standard lines: Lighthouse marks `Content-Signal` as an error.

## Changing the text

The pages are written by a script, so edit the text there and run it. Changes made directly in the HTML are lost.

```sh
python3 tools/website/rating.py   # about once a month: reads the rating from the Play page
python3 tools/website/build.py
```

- Home pages, questions and shared header and footer: `tools/website/build.py`
- Topic pages: `tools/website/guides.py`
- Surah, Ramadan, al-Kahf and al-Mulk pages: `tools/website/quran_pages.py`
- Reciter biographies and their sources: `tools/website/reciters.py`
- Privacy policy: `store_listing/privacy-policy*.html`
- Design: `website/assets/style.css`, edited directly

Change `UPDATED` in `build.py` when the text changes.

## Pages

| Address | File |
| --- | --- |
| `/` (Arabic) | `index.html` |
| `/en/` | `en/index.html` |
| `/offline/`, `/reciters/`, `/tafsir/`, `/khatmah/`, `/memorise/`, `/tajweed/`, and the same under `/en/` | Topic pages for search engines and readers |
| `/surah/`, `/surah/1/` to `/surah/114/` | Index and one page per surah, same under `/en/` |
| `/ramadan-khatmah/`, `/surah-al-kahf-friday/`, `/surah-al-mulk-before-sleep/` | Occasion pages, same under `/en/` |
| `/reciters/<name>/` | One page per reciter, same under `/en/` |
| `/privacy/`, `/en/privacy/` | Same text as `store_listing/privacy-policy*.html` |

Pictures come from `store_listing/`. The fonts are subsets: a character that is new to the site may be missing from them.

## Quran text and tafsir

Never typed or edited. The generator copies the text from the app's `quran.db`, the pages and juz from the mushaf
database, and at-Tafsir al-Muyassar from `downloads/library/v1/tafsir-16`. It stops when a file does not match the
checksum in `content/SOURCES.md` or in the app's library catalogue. `assets/fonts/hafs.woff2` is the unmodified web
font UthmanicHafs1 Ver18 from verses.quran.foundation.

Where at-Tafsir al-Muyassar has one entry for several ayat, the page shows it once with their numbers.

Virtue texts: see `docs/website-virtue-texts-review.md`. None is shown until the owner approves it.
