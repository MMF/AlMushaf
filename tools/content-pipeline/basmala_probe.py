"""Does each surah file of an mp3quran.net recitation open with the basmala?

The timings say when ayah 1 starts but not what is recited before it. This measures it: the
reciter's own basmala (ayah 1 of his al-Fatihah) is searched for in the opening of every other
surah file by comparing the sound itself (MFCC features, subsequence dynamic time warping).
As a yardstick the same search is run where the basmala cannot be: from ayah 2 onwards. A file
"has" the basmala when its opening matches clearly better than any such stretch does.

    python3 basmala_probe.py <cache dir> <moshaf id> [<moshaf id> ...]

Writes sources/mp3quran/basmala/<moshaf id>.json for each recitation: the surahs whose files
lack the basmala, where the basmala is in al-Fatihah, and the figures behind the decision.
Needs ffmpeg and numpy. Openings (the first 45 seconds of each file) are kept in the cache dir.
"""
import concurrent.futures as cf
import json
import pathlib
import subprocess
import sys

import numpy as np

import fetch_pins
import mp3quran

RATE = 16000
HOP = 160          # 10 ms
WIN = 400          # 25 ms
OPENING_S = 45
OUT = mp3quran.CACHE / "basmala"


def opening(cache: pathlib.Path, server: str, mid: int, surah: int) -> np.ndarray:
    f = cache / f"{mid}_{surah:03d}.s16"
    if not f.exists() or f.stat().st_size == 0:
        url = f"{server}{surah:03d}.mp3"
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-t", str(OPENING_S), "-i", url, "-ac", "1", "-ar", str(RATE),
                        "-f", "s16le", str(f)], check=True)
    return np.frombuffer(f.read_bytes(), dtype="<i2").astype(np.float32) / 32768.0


def _mel_filters(n_fft: int, n_mels: int = 26) -> np.ndarray:
    def mel(f): return 2595 * np.log10(1 + f / 700)
    def hz(m): return 700 * (10 ** (m / 2595) - 1)
    points = hz(np.linspace(mel(100), mel(RATE / 2), n_mels + 2))
    bins = np.floor((n_fft + 1) * points / RATE).astype(int)
    fb = np.zeros((n_mels, n_fft // 2 + 1), dtype=np.float32)
    for m in range(1, n_mels + 1):
        a, b, c = bins[m - 1], bins[m], bins[m + 1]
        fb[m - 1, a:b] = (np.arange(a, b) - a) / max(b - a, 1)
        fb[m - 1, b:c] = (c - np.arange(b, c)) / max(c - b, 1)
    return fb


_FB = _mel_filters(512)
_DCT = np.cos(np.pi / 26 * (np.arange(26) + 0.5)[None, :] * np.arange(1, 13)[:, None]).astype(np.float32)


def mfcc(x: np.ndarray) -> np.ndarray:
    """12 cepstral coefficients per 10 ms, unit length, the mean of the stretch taken out."""
    if len(x) < WIN:
        return np.zeros((0, 12), dtype=np.float32)
    x = np.append(x[0], x[1:] - 0.97 * x[:-1])
    n = 1 + (len(x) - WIN) // HOP
    idx = np.arange(WIN)[None, :] + HOP * np.arange(n)[:, None]
    spec = np.abs(np.fft.rfft(x[idx] * np.hamming(WIN), 512)) ** 2
    c = np.log(spec @ _FB.T + 1e-8) @ _DCT.T
    c -= c.mean(axis=0, keepdims=True)
    return c / (np.linalg.norm(c, axis=1, keepdims=True) + 1e-8)


def search(ref: np.ndarray, hay: np.ndarray):
    """Best place for [ref] inside [hay]: (cost per frame, 0 = identical; end frame in hay)."""
    n, m = len(ref), len(hay)
    if n == 0 or m < n // 2:
        return 9.0, 0
    d = 1.0 - ref @ hay.T                      # cosine distance, n x m
    big = np.float32(1e9)
    prev2 = np.full(m, big, dtype=np.float32)
    prev = d[0].copy()                          # may start anywhere
    for i in range(1, n):
        cur = np.full(m, big, dtype=np.float32)
        cur[1:] = prev[:-1]                                    # one step in both
        cur[2:] = np.minimum(cur[2:], prev[:-2])               # the file runs faster
        if i >= 2:
            cur[1:] = np.minimum(cur[1:], prev2[:-1] + d[i - 1, 1:])   # the file runs slower
        cur += d[i]
        prev2, prev = prev, cur
    j = int(np.argmin(prev))
    return float(prev[j]) / n, j


def probe(cache: pathlib.Path, mid: int) -> dict:
    rid = mp3quran.ID_OFFSET + mid
    reads = {r["id"]: r for r in json.loads((mp3quran.CACHE / "reads.json").read_text(encoding="utf-8"))}
    server = reads[mid]["folder_url"]
    timing = {}
    for s in range(1, 115):
        f = cache / f"t_{mid}_{s}.json"
        if not f.exists():
            f.write_bytes(fetch_pins.fetch(mp3quran.timing_url(rid, s)))
        rows = sorted((r for r in json.loads(f.read_text()) if int(r["ayah"]) > 0), key=lambda r: int(r["ayah"]))
        timing[s] = [(int(r["start_time"]), int(r["end_time"])) for r in rows]
    with cf.ThreadPoolExecutor(8) as ex:
        audio = dict(zip(range(1, 115), ex.map(lambda s: opening(cache, server, mid, s), range(1, 115))))

    b_from, b_to = timing[1][0]
    ref = mfcc(audio[1][b_from * RATE // 1000: b_to * RATE // 1000])
    b_len = (b_to - b_from) / 1000
    fr = lambda seconds: int(seconds * 100)

    rows, controls = {}, []
    for s in range(2, 115):
        feats = mfcc(audio[s])
        lead = timing[s][0][0] / 1000
        # The opening: up to where ayah 1 is said to start, with room for a basmala that the
        # timings count as part of ayah 1.
        cost, end = search(ref, feats[: fr(lead + b_len * 1.6 + 2)])
        rows[s] = {"lead": round(lead, 2), "cost": round(cost, 4), "ends": round(end / 100, 2)}
        # The yardstick: the same search from ayah 2 on, where there is no basmala.
        if len(timing[s]) > 1 and s != 27:
            a2 = timing[s][1][0] / 1000
            stretch = feats[fr(a2): fr(a2 + b_len * 1.6 + 6)]
            if len(stretch) >= len(ref):
                controls.append(search(ref, stretch)[0])
    controls.sort()
    floor = controls[0] if controls else 9.0          # the best match found where there is no basmala
    threshold = floor * 0.9
    tawbah_lead = timing[9][0][0] / 1000              # what is recited before at-Tawbah is the isti'adha
    heard = [s for s, r in rows.items() if s != 9 and r["cost"] < threshold]
    trusted = len(heard) >= 10                        # the comparison demonstrably finds this reciter's basmala
    has, missing, unsure = [], [], []
    for s, r in rows.items():
        if s == 9:
            continue
        lead = r["lead"]
        by_length = lead >= 2.5 and (tawbah_lead < 1.5 or lead >= tawbah_lead + 2.5)
        if r["cost"] < threshold or by_length:
            has.append(s)
        elif trusted and lead < 2.0:
            missing.append(s)                         # nothing before ayah 1, and no basmala inside it either
        else:
            unsure.append(s)
    return {
        "moshaf": mid, "basmala": [b_from, b_to], "basmalaMissing": missing, "unsure": unsure, "has": len(has),
        "heard": len(heard), "trusted": trusted, "tawbah_lead": tawbah_lead,
        "threshold": round(threshold, 4), "control_median": round(controls[len(controls) // 2], 4) if controls else None,
        "tawbah": rows.get(9), "surahs": rows,
    }


if __name__ == "__main__":
    cache = pathlib.Path(sys.argv[1])
    cache.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    for mid in map(int, sys.argv[2:]):
        try:
            r = probe(cache, mid)
        except Exception as e:  # a recitation that cannot be read is reported and skipped
            print(mid, "FAILED", repr(e)[:200])
            continue
        (OUT / f"{mid}.json").write_text(json.dumps(r, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
        print(f"{mid}: has {r['has']} (heard {r['heard']}) missing {len(r['basmalaMissing'])} unsure {len(r['unsure'])} {r['unsure'][:12]}"
              f" | threshold {r['threshold']} tawbah lead {r['tawbah_lead']} cost {r['tawbah']['cost']}", flush=True)
