"""Reciters taken from mp3quran.net, for those the Quran.com audio API does not carry.

mp3quran.net publishes one file per surah and, for some recitations ("moshaf"), the time at
which each ayah starts and ends. It has no word timings, so these reciters highlight the ayah
being recited but not the word.

Only the recitations listed in SELECTED are offered. To add one, put its moshaf id here (see
sources/mp3quran/reads.json for those that have ayah timings), then run fetch.py,
fetch_pins.py timings audio, and build_packs.py.
"""
import json
import pathlib

HERE = pathlib.Path(__file__).resolve().parent
CACHE = HERE / "sources/mp3quran"
API = "https://www.mp3quran.net/api/v3"
# Ids in the app's catalogue: Quran.com ids are below 1000, mp3quran moshaf ids are offset by this.
ID_OFFSET = 1000

# moshaf id -> (English name, style). Arabic names come from the source. All are Hafs.
SELECTED = {
    30: ("Saad al-Ghamdi", "Murattal"),
    133: ("Maher al-Muaiqly", "Mujawwad"),
    109: ("Muhammad Ayyub", "Murattal"),
    106: ("Muhammad al-Tablawi", "Murattal"),
    76: ("Ali Jaber", "Murattal"),
    81: ("Fares Abbad", "Murattal"),
    43: ("Salah al-Budair", "Murattal"),
    181: ("Jamaan al-Osaimi", "Murattal"),
}
# Surah files that do not open with the basmala (moshaf id -> surahs), as basmala_probe.py found
# by comparing the sound with the reciter's own basmala; its figures are in sources/mp3quran/
# basmala/. The app recites the basmala of the reciter's al-Fatihah before these.
BASMALA_MISSING = {76: [19], 43: [42]}
# Every surah file of a selected recitation must open with the basmala (see docs/content-status.md
# for how that was checked): at least this much is recited before ayah 1, except in al-Fatihah,
# whose first ayah is the basmala, and at-Tawbah, which has none.
MIN_OPENING_MS = 2500


def is_mp3quran(reciter_id: int) -> bool:
    return reciter_id >= ID_OFFSET


def moshaf_id(reciter_id: int) -> int:
    return reciter_id - ID_OFFSET


def timing_url(reciter_id: int, surah: int) -> str:
    return f"{API}/ayat_timing?surah={surah}&read={moshaf_id(reciter_id)}"


def basmala_missing(reciter_id: int) -> list:
    return BASMALA_MISSING.get(moshaf_id(reciter_id), [])


def convert_timings(surah: int, ayah_count: int, raw: bytes, no_basmala: bool = False) -> tuple:
    """Turns mp3quran's ayah timings into the shape the app reads (that of the Quran.com audio API).

    Returns the JSON bytes and the length of the recitation in milliseconds. The source's entry
    for "ayah 0", where there is one, is the opening (isti'adha, basmala) and is left out: the
    opening is simply what comes before ayah 1. Anything but exactly one increasing span per
    ayah is refused, and so is a surah whose file does not leave room for the basmala.
    """
    rows = [r for r in json.loads(raw) if int(r["ayah"]) > 0]
    rows.sort(key=lambda r: int(r["ayah"]))
    if [int(r["ayah"]) for r in rows] != list(range(1, ayah_count + 1)):
        raise ValueError(f"surah {surah}: expected ayat 1..{ayah_count}, got {len(rows)} entries")
    spans = [(int(r["start_time"]), int(r["end_time"])) for r in rows]
    if surah not in (1, 9) and not no_basmala and spans[0][0] < MIN_OPENING_MS:
        raise ValueError(f"surah {surah}: ayah 1 starts at {spans[0][0]} ms, too early for a basmala before it")
    previous_end = 0
    for n, (start, end) in enumerate(spans, start=1):
        if not (previous_end <= start < end):
            raise ValueError(f"surah {surah} ayah {n}: span {start}..{end} after {previous_end}")
        previous_end = end
    verse_timings = [{"verse_key": f"{surah}:{n}", "timestamp_from": start, "timestamp_to": end, "segments": []}
                     for n, (start, end) in enumerate(spans, start=1)]
    body = {"audio_files": [{"chapter_id": surah, "verse_timings": verse_timings}]}
    return json.dumps(body, separators=(",", ":")).encode("utf-8"), previous_end


def catalogue() -> list:
    """The selected recitations as (reciter id, English name, Arabic name, style, server URL)."""
    arabic = json.loads((CACHE / "reciters_ar.json").read_text(encoding="utf-8"))["reciters"]
    timed = {r["id"]: r for r in json.loads((CACHE / "reads.json").read_text(encoding="utf-8"))}
    found = {}
    for reciter in arabic:
        for moshaf in reciter["moshaf"]:
            if moshaf["id"] in SELECTED:
                found[moshaf["id"]] = (reciter, moshaf)
    out = []
    for mid, (name_en, style) in SELECTED.items():
        if mid not in found or mid not in timed:
            raise ValueError(f"mp3quran moshaf {mid} ({name_en}) is not in the source any more")
        reciter, moshaf = found[mid]
        server = moshaf["server"]
        surahs = [int(s) for s in moshaf["surah_list"].split(",")]
        if sorted(surahs) != list(range(1, 115)) or timed[mid]["soar_count"] != 114:
            raise ValueError(f"mp3quran moshaf {mid} ({name_en}) is not a complete recitation with timings")
        if not server.startswith("https://") or timed[mid]["folder_url"] != server:
            raise ValueError(f"mp3quran moshaf {mid} ({name_en}): unexpected server {server}")
        out.append((ID_OFFSET + mid, name_en, reciter["name"].strip(), style, server))
    return out
