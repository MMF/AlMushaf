#!/usr/bin/env python3
"""Pins every resource the app downloads at the user's request.

  library   tafsir and translation text, one file per work and surah
            -> downloads/library/v1/<work>/<surah>.json.gz (served from the repository)
  timings   verse and word timings, one file per reciter and surah
            -> downloads/audio/timings/v1/<reciter>/<surah>.json.gz (served from the repository)
            mp3quran.net reciters have ayah timings only; theirs are rewritten into the same
            shape (see mp3quran.py), and the length of each surah is noted in
            sources/mp3quran/durations.json for the catalogue
  audio     the recitation files stay on their own host (20+ GB); each is streamed once here
            only to record its size and SHA-256 -> sources/audio_hashes/<reciter>.json

Quran.com responses are stored exactly as served (gzip with a zeroed timestamp, so the bytes are
reproducible). build_packs.py turns the results into the checksum catalogues bundled in the
app. Everything is resumable: files that exist are skipped.

usage: fetch_pins.py [library] [timings] [audio]
"""
import concurrent.futures as cf
import gzip
import hashlib
import json
import pathlib
import sys
import time
import urllib.request

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent.parent
DOWNLOADS = ROOT / "downloads"
SOURCES = HERE / "sources"
API = "https://api.quran.com/api/v4"
AUDIO_API = "https://api.qurancdn.com/api/qdc/audio"
UA = {"User-Agent": "almushaf-content-pipeline/1.0"}
VERSION = "v1"

sys.path.insert(0, str(HERE))
import mp3quran  # noqa: E402

# id -> (kind, Quran.com resource id). Must match LibraryRepository.CATALOGUE in the app.
WORKS = {
    "tafsir-16": ("tafsir", 16), "tafsir-91": ("tafsir", 91), "tafsir-14": ("tafsir", 14),
    "tafsir-15": ("tafsir", 15), "tafsir-90": ("tafsir", 90), "tafsir-94": ("tafsir", 94),
    "tafsir-169": ("tafsir", 169),
    "translation-20": ("translation", 20), "translation-85": ("translation", 85),
    "translation-19": ("translation", 19), "translation-22": ("translation", 22),
    "translation-203": ("translation", 203), "translation-84": ("translation", 84),
}


def fetch(url: str, retries: int = 6) -> bytes:
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120) as r:
                return r.read()
        except Exception as e:  # noqa: BLE001
            if attempt == retries - 1:
                raise RuntimeError(f"failed {url}: {e}") from e
            time.sleep(3 * (attempt + 1))


def store_gz(dest: pathlib.Path, data: bytes) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(".part")
    with open(tmp, "wb") as raw:
        with gzip.GzipFile(filename="", mode="wb", fileobj=raw, mtime=0, compresslevel=9) as gz:
            gz.write(data)
    tmp.rename(dest)


def run(jobs, workers: int, label: str) -> None:
    done = 0
    with cf.ThreadPoolExecutor(max_workers=workers) as ex:
        for f in cf.as_completed([ex.submit(j) for j in jobs]):
            f.result()
            done += 1
            if done % 100 == 0 or done == len(jobs):
                print(f"{label}: {done}/{len(jobs)}", flush=True)


def library() -> None:
    def job(work, kind, rid, surah):
        def go():
            dest = DOWNLOADS / f"library/{VERSION}/{work}/{surah:03d}.json.gz"
            if dest.exists():
                return
            url = (f"{API}/tafsirs/{rid}/by_chapter/{surah}?per_page=300" if kind == "tafsir"
                   else f"{API}/quran/translations/{rid}?chapter_number={surah}")
            data = fetch(url)
            key = "tafsirs" if kind == "tafsir" else "translations"
            parsed = json.loads(data)
            if not parsed.get(key):
                raise RuntimeError(f"{work} surah {surah}: empty response")
            if kind == "tafsir" and parsed.get("pagination", {}).get("next_page"):
                raise RuntimeError(f"{work} surah {surah}: response is paginated")
            store_gz(dest, data)
        return go
    run([job(w, k, r, s) for w, (k, r) in WORKS.items() for s in range(1, 115)], 6, "library")


def reciters() -> list:
    """The bundled catalogue, and the mp3quran.net reciters selected for it but not built into it yet."""
    listed = json.loads((ROOT / "core/audio/src/main/assets/audio/reciters.json").read_text(encoding="utf-8"))["reciters"]
    known = {r["id"] for r in listed}
    for rid, name_en, _, _, server in mp3quran.catalogue():
        if rid not in known:
            listed.append({"id": rid, "nameEn": name_en, "urls": [f"{server}{s:03d}.mp3" for s in range(1, 115)]})
    return listed


def timings() -> None:
    ayah_counts = {c["id"]: c["verses_count"] for c in
                   json.loads((SOURCES / "qdc/chapters.json").read_text(encoding="utf-8"))["chapters"]}
    durations_file = mp3quran.CACHE / "durations.json"
    durations = json.loads(durations_file.read_text()) if durations_file.exists() else {}

    def job(rid, surah):
        def go():
            dest = DOWNLOADS / f"audio/timings/{VERSION}/{rid}/{surah:03d}.json.gz"
            if mp3quran.is_mp3quran(rid):
                if dest.exists() and str(surah) in durations.get(str(rid), {}):
                    return
                data, length = mp3quran.convert_timings(surah, ayah_counts[surah], fetch(mp3quran.timing_url(rid, surah)),
                                                        no_basmala=surah in mp3quran.basmala_missing(rid))
                durations.setdefault(str(rid), {})[str(surah)] = length
                if not dest.exists():
                    store_gz(dest, data)
                return
            if dest.exists():
                return
            data = fetch(f"{AUDIO_API}/reciters/{rid}/audio_files?chapter={surah}&segments=true")
            files = json.loads(data).get("audio_files") or []
            if not files or not files[0].get("verse_timings"):
                raise RuntimeError(f"reciter {rid} surah {surah}: no timings")
            store_gz(dest, data)
        return go
    try:
        run([job(r["id"], s) for r in reciters() for s in range(1, 115)], 6, "timings")
    finally:
        if durations:
            durations_file.write_text(json.dumps(durations, indent=0, sort_keys=True))


def audio() -> None:
    out = SOURCES / "audio_hashes"
    out.mkdir(parents=True, exist_ok=True)

    def hash_url(url: str):
        for attempt in range(6):
            try:
                h = hashlib.sha256()
                size = 0
                with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120) as r:
                    while True:
                        chunk = r.read(1 << 20)
                        if not chunk:
                            break
                        h.update(chunk)
                        size += len(chunk)
                    expected = r.headers.get("Content-Length")
                if expected and int(expected) != size:
                    raise RuntimeError(f"short read {size}/{expected}")
                return h.hexdigest(), size
            except Exception as e:  # noqa: BLE001
                if attempt == 5:
                    raise RuntimeError(f"failed {url}: {e}") from e
                time.sleep(5 * (attempt + 1))

    for r in reciters():
        path = out / f"{r['id']}.json"
        known = json.loads(path.read_text()) if path.exists() else {}
        todo = [s for s in range(1, 115) if str(s) not in known]
        if not todo:
            continue
        with cf.ThreadPoolExecutor(max_workers=6) as ex:
            futures = {ex.submit(hash_url, r["urls"][s - 1]): s for s in todo}
            for n, f in enumerate(cf.as_completed(futures), start=1):
                digest, size = f.result()
                known[str(futures[f])] = {"sha256": digest, "size": size, "url": r["urls"][futures[f] - 1]}
                if n % 20 == 0 or n == len(todo):
                    path.write_text(json.dumps(known, indent=0, sort_keys=True))
        print(f"audio: reciter {r['id']} ({r['nameEn']}) done", flush=True)


if __name__ == "__main__":
    what = sys.argv[1:] or ["library", "timings", "audio"]
    if "library" in what:
        library()
    if "timings" in what:
        timings()
    if "audio" in what:
        audio()
    print("pins complete")
