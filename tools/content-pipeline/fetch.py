#!/usr/bin/env python3
"""Step 1 of the content pipeline: download raw source datasets into sources/ (and page fonts into downloads/).

Nothing here edits content. Files are stored byte-for-byte as served, and
build_packs.py records their SHA-256 in content/SOURCES.md.
"""
import concurrent.futures as cf
import json
import pathlib
import sys
import time
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
import mp3quran  # noqa: E402
CACHE = ROOT / "sources"
# Files the app downloads on demand live in the repository itself, under downloads/.
PAGE_FONTS = ROOT.parent.parent / "downloads/mushaf/hafs_madinah_1422"
API = "https://api.quran.com/api/v4"
FONT_BASE = "https://verses.quran.foundation/fonts/quran/hafs"
UA = {"User-Agent": "almushaf-content-pipeline/1.0"}

WORD_FIELDS = "code_v2,text_qpc_hafs,text_uthmani,line_number,v2_page,char_type_name,position"
VERSE_FIELDS = "text_uthmani,text_qpc_hafs,text_imlaei_simple,juz_number,hizb_number,rub_el_hizb_number,sajdah_number,page_number"


def get(url: str, dest: pathlib.Path, retries: int = 5) -> None:
    if dest.exists() and dest.stat().st_size > 0:
        return
    dest.parent.mkdir(parents=True, exist_ok=True)
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=60) as r:
                data = r.read()
            tmp = dest.with_suffix(dest.suffix + ".part")
            tmp.write_bytes(data)
            tmp.rename(dest)
            return
        except Exception as e:  # noqa: BLE001
            if attempt == retries - 1:
                raise RuntimeError(f"failed {url}: {e}") from e
            time.sleep(2 * (attempt + 1))


def main() -> None:
    jobs = []
    jobs.append((f"{API}/chapters?language=en", CACHE / "qdc/chapters.json"))
    jobs.append((f"{API}/juzs", CACHE / "qdc/juzs.json"))
    for p in range(1, 605):
        jobs.append((
            f"{API}/verses/by_page/{p}?words=true&mushaf=1&per_page=50"
            f"&word_fields={WORD_FIELDS}&fields={VERSE_FIELDS}",
            CACHE / f"qdc/pages/{p:03d}.json",
        ))
        jobs.append((f"{FONT_BASE}/v2/ttf/p{p}.ttf", PAGE_FONTS / f"p{p}.ttf"))
    jobs.append((f"{FONT_BASE}/uthmanic_hafs/UthmanicHafs1Ver18.ttf", CACHE / "fonts/UthmanicHafs1Ver18.ttf"))
    jobs.append((
        "https://verses.quran.foundation/fonts/quran/surah-names/v1/sura_names.ttf",
        CACHE / "fonts/surah_names/sura_names_v1.ttf",
    ))
    jobs.append((
        "https://tanzil.net/pub/download/index.php?marks=true&sajdah=true&rub=true&tatweel=true"
        "&quranType=uthmani&outType=txt-2&agree=true",
        CACHE / "tanzil/quran-uthmani.txt",
    ))
    jobs.append((
        "https://tanzil.net/pub/download/index.php?quranType=simple-clean&outType=txt-2&agree=true",
        CACHE / "tanzil/quran-simple-clean.txt",
    ))
    # Tajweed: the Uthmani text annotated with the rule that applies to each letter.
    for c in range(1, 115):
        jobs.append((f"{API}/quran/verses/uthmani_tajweed?chapter_number={c}", CACHE / f"qdc/tajweed/{c:03d}.json"))
    # Morphology: the Quranic Arabic Corpus as revised by the quran-morphology project.
    MORPH = "https://raw.githubusercontent.com/mustafa0x/quran-morphology/master"
    for name in ("quran-morphology.txt", "morphology-terms-ar.json", "README.md"):
        jobs.append((f"{MORPH}/{name}", CACHE / f"morphology/{name}"))
    # Recitations: the reciter list (English and Arabic names) and each reciter's surah files.
    AUDIO = "https://api.qurancdn.com/api/qdc/audio"
    get(f"{AUDIO}/reciters?locale=en", CACHE / "qdc/audio/reciters_en.json")
    get(f"{AUDIO}/reciters?locale=ar", CACHE / "qdc/audio/reciters_ar.json")
    for r in json.loads((CACHE / "qdc/audio/reciters_en.json").read_text())["reciters"]:
        jobs.append((f"{AUDIO}/reciters/{r['id']}/audio_files", CACHE / f"qdc/audio/files_{r['id']}.json"))
    # More reciters, from mp3quran.net: its reciter list and the recitations that have ayah timings.
    jobs.append((f"{mp3quran.API}/reciters?language=ar", mp3quran.CACHE / "reciters_ar.json"))
    jobs.append((f"{mp3quran.API}/ayat_timing/reads", mp3quran.CACHE / "reads.json"))
    done = 0
    with cf.ThreadPoolExecutor(max_workers=6) as ex:
        futs = [ex.submit(get, u, d) for u, d in jobs]
        for f in cf.as_completed(futs):
            f.result()
            done += 1
            if done % 100 == 0:
                print(f"{done}/{len(jobs)}", flush=True)
    for p in range(1, 605):
        d = json.loads((CACHE / f"qdc/pages/{p:03d}.json").read_text())
        if d["pagination"]["next_page"] is not None:
            sys.exit(f"page {p} is paginated; raise per_page")
    print("fetch complete")


if __name__ == "__main__":
    main()
