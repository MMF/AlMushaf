#!/usr/bin/env python3
"""Step 2 of the content pipeline: verify the raw datasets and build the app's content.

Outputs
  core/database/src/main/assets/content/quran.db                 Quran text + search index
  core/database/src/main/assets/content/mushaf-hafs_madinah_1422.db   page layout
  core/data/src/main/assets/mushaf/...                            bundled fonts + font catalogue
  content/SOURCES.md, content/manifests/*.sha256                  provenance

Inputs: tools/content-pipeline/sources/ (raw datasets) and downloads/mushaf/ (page fonts).

The tables are created from Room's exported schema JSON, so the databases always match the
entities the app compiles against. The script never alters Quran text: it copies source
strings byte-for-byte and aborts if any verification fails.
"""
import datetime
import gzip
import hashlib
import json
import pathlib
import shutil
import sqlite3
import statistics
import sys

from fontTools.ttLib import TTFont

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent.parent
CACHE = HERE / "sources"
# The page fonts the app downloads on demand; served from the repository (see FONT_BASE_URL).
PAGE_FONTS = ROOT / "downloads/mushaf/hafs_madinah_1422"
SCHEMAS = ROOT / "core/database/schemas"
DB_ASSETS = ROOT / "core/database/src/main/assets/content"
MUSHAF_ASSETS = ROOT / "core/data/src/main/assets/mushaf"
AUDIO_ASSETS = ROOT / "core/audio/src/main/assets/audio"
CONTENT = ROOT / "content"

# Must equal QuranDatabase.VERSION in the app.
QURAN_DB_VERSION = 4
MUSHAF_ID = "hafs_madinah_1422"
PAGES = 604
LINES = 15
# The first juz ships in the APK so reading starts at once, even offline, while the rest downloads.
BUNDLED_FONT_PAGES = list(range(1, 22))
# 2:72: KFGQPC encodes the hamza of "fa-ddara'tum" as a letter (U+0621), Tanzil as a combining
# hamza (U+0654). Same word, different encoding; any other difference aborts the build.
KNOWN_SKELETON_DIFFS = ["2:72"]
# Host: this repository. downloads/ on the main branch is served through raw.githubusercontent.com.
# Change this one line to move host.
FONT_BASE_URL = "https://raw.githubusercontent.com/MMF/AlMushaf/main/downloads/mushaf/hafs_madinah_1422"

sys.path.insert(0, str(HERE))
from normalize import normalize  # noqa: E402
import tajweed  # noqa: E402
import mp3quran  # noqa: E402


def fail(msg: str) -> None:
    sys.exit(f"VERIFICATION FAILED: {msg}")


def sha256(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


# ---------------------------------------------------------------- load sources

def load_tanzil(name: str) -> dict:
    out = {}
    for line in (CACHE / "tanzil" / name).read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#"):
            continue
        s, a, t = line.split("|", 2)
        s, a = int(s), int(a)
        # Tanzil prefixes the basmala (4 words) to ayah 1 of every surah except 1 and 9.
        if a == 1 and s not in (1, 9):
            t = " ".join(t.split(" ")[4:])
        out[(s, a)] = t
    return out


def load_pages() -> list:
    """Returns the ayat of each mushaf page, in order.

    The page an ayah is filed under by `verses/by_page` is wrong for 56 ayat, so the page is
    taken from the words themselves (`v2_page`), which is also what the glyph codes refer to.
    """
    verses = []
    for p in range(1, PAGES + 1):
        d = json.loads((CACHE / f"qdc/pages/{p:03d}.json").read_text(encoding="utf-8"))
        verses.extend(d["verses"])
    verses.sort(key=lambda v: v["id"])
    pages = [[] for _ in range(PAGES)]
    last_page = 1
    for v in verses:
        on = {w["v2_page"] for w in v["words"]}
        if len(on) != 1:
            fail(f"{v['verse_key']} spans pages {sorted(on)}")
        page = on.pop()
        if page < last_page:
            fail(f"{v['verse_key']} is on page {page}, before the previous ayah")
        last_page = page
        pages[page - 1].append(v)
    if any(not p for p in pages):
        fail("a page has no ayat")
    return pages


# ---------------------------------------------------------------- verification

def verify_text(pages: list, tanzil: dict, tanzil_simple: dict) -> None:
    seen = 0
    expected_id = 1
    words = 0
    skeleton_diffs = []
    for verses in pages:
        for v in verses:
            if v["id"] != expected_id:
                fail(f"ayah ids not sequential at {v['verse_key']}")
            expected_id += 1
            s, a = map(int, v["verse_key"].split(":"))
            src = tanzil.get((s, a))
            if src is None:
                fail(f"{s}:{a} missing from Tanzil")
            # Letter-for-letter, mark-for-mark identical to Tanzil; only word spacing may differ.
            if v["text_uthmani"].replace(" ", "") != src.replace(" ", ""):
                fail(f"{s}:{a} Uthmani text differs from Tanzil")
            ws = [w for w in v["words"] if w["char_type_name"] == "word"]
            ends = [w for w in v["words"] if w["char_type_name"] == "end"]
            if len(ends) != 1 or v["words"][-1]["char_type_name"] != "end":
                fail(f"{s}:{a} must end with exactly one ayah marker")
            if [w["position"] for w in v["words"]] != list(range(1, len(v["words"]) + 1)):
                fail(f"{s}:{a} word positions not contiguous")
            # The KFGQPC-encoded text (what the app displays) must be made of exactly the
            # per-word strings, and its letters must agree with Tanzil's.
            qpc_words = v["text_qpc_hafs"].replace(chr(0xA0), " ").split(" ")
            # (Spacing around the sajda and rub' al-hizb signs differs between the two fields.)
            if "".join(qpc_words[:-1]) != "".join(w["text_qpc_hafs"] for w in ws).replace(" ", ""):
                fail(f"{s}:{a} KFGQPC words do not join to the KFGQPC ayah text")
            if normalize(" ".join(qpc_words[:-1])).replace(" ", "") != normalize(src).replace(" ", ""):
                skeleton_diffs.append(f"{s}:{a}")
            words += len(ws)
            seen += 1
    if seen != 6236 or len(tanzil) != 6236 or len(tanzil_simple) != 6236:
        fail(f"expected 6236 ayat, got api={seen} tanzil={len(tanzil)}")
    if skeleton_diffs != KNOWN_SKELETON_DIFFS:
        fail(f"KFGQPC letters differ from Tanzil in unexpected ayat: {skeleton_diffs}")
    print(f"text verified against Tanzil: {seen} ayat, {words} words")


# ---------------------------------------------------------------- schema helpers

def create_from_room_schema(db: sqlite3.Connection, schema_dir: str, version: int) -> None:
    schema = json.loads((SCHEMAS / schema_dir / f"{version}.json").read_text())["database"]
    for e in schema["entities"]:
        db.execute(e["createSql"].replace("${TABLE_NAME}", e["tableName"]))
        for i in e.get("indices", []):
            db.execute(i["createSql"].replace("${TABLE_NAME}", e["tableName"]))
    for q in schema["setupQueries"]:
        db.execute(q)
    db.execute(f"PRAGMA user_version = {version}")
    return schema


def fresh_db(path: pathlib.Path) -> sqlite3.Connection:
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        path.unlink()
    return sqlite3.connect(path)


# ---------------------------------------------------------------- quran.db

def build_quran_db(pages: list, tanzil: dict, tanzil_simple: dict) -> pathlib.Path:
    chapters = json.loads((CACHE / "qdc/chapters.json").read_text(encoding="utf-8"))["chapters"]
    if len(chapters) != 114:
        fail("expected 114 surahs")
    path = DB_ASSETS / "quran.db"
    db = fresh_db(path)
    create_from_room_schema(db, "com.mfouad.almushaf.core.database.quran.QuranDatabase", QURAN_DB_VERSION)

    first_ayah = {}
    count = {}
    word_ids = {}
    word_id = 0
    sajdas = 0
    for verses in pages:
        for v in verses:
            s, a = map(int, v["verse_key"].split(":"))
            first_ayah.setdefault(s, v["id"])
            count[s] = count.get(s, 0) + 1
            # The mushaf's own sajda sign in the KFGQPC text is the authority (the API's
            # sajdah_number field lists only 14 of the 15).
            sajda = chr(0x06E9) in v["text_qpc_hafs"]
            sajdas += sajda
            db.execute(
                "INSERT INTO ayah VALUES (?,?,?,?,?,?,?,?,?,?)",
                (v["id"], s, a, v["text_qpc_hafs"], tanzil[(s, a)], normalize(tanzil_simple[(s, a)]),
                 v["juz_number"], v["hizb_number"], v["rub_el_hizb_number"], int(sajda)),
            )
            for w in v["words"]:
                if w["char_type_name"] != "word":
                    continue
                word_id += 1
                word_ids[(s, a, w["position"])] = word_id
                db.execute(
                    "INSERT INTO word VALUES (?,?,?,?,?,?,?)",
                    (word_id, v["id"], w["position"], w["text_qpc_hafs"], normalize(w["text_qpc_hafs"]),
                     (w.get("translation") or {}).get("text") or "",
                     (w.get("transliteration") or {}).get("text") or ""),
                )
    if sajdas != 15:
        fail(f"expected 15 sajdas, got {sajdas}")
    for c in chapters:
        if count[c["id"]] != c["verses_count"]:
            fail(f"surah {c['id']} ayah count mismatch")
        db.execute(
            "INSERT INTO surah VALUES (?,?,?,?,?,?,?,?,?)",
            (c["id"], c["name_arabic"], c["name_simple"], c["translated_name"]["name"],
             0 if c["revelation_place"] == "makkah" else 1, c["revelation_order"],
             c["verses_count"], int(c["bismillah_pre"]), first_ayah[c["id"]]),
        )
    build_morphology(db, word_ids)
    build_glosses(db)
    build_tajweed(db)
    db.execute("INSERT INTO ayah_fts(ayah_fts) VALUES ('rebuild')")
    for row in db.execute("SELECT COUNT(DISTINCT juz), COUNT(DISTINCT hizb), COUNT(DISTINCT rub) FROM ayah"):
        if row != (30, 60, 240):
            fail(f"juz/hizb/rub counts wrong: {row}")
    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"quran.db: {word_id} words")
    return path


# ---------------------------------------------------------------- morphology

def build_morphology(db: sqlite3.Connection, word_ids: dict) -> None:
    """One row per word: root, lemma, part of speech and the word's segments.

    The corpus addresses words as surah:ayah:word, counted exactly as in the layout data;
    the build aborts unless every word of the Quran has an entry and nothing is left over.
    """
    words = {}
    for line in (CACHE / "morphology/quran-morphology.txt").read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        location, form, tag, features = line.split("\t")
        s, a, w, _segment = map(int, location.split(":"))
        words.setdefault((s, a, w), []).append((form, tag, features))
    if set(words) != set(word_ids):
        missing = len(set(word_ids) - set(words))
        extra = len(set(words) - set(word_ids))
        fail(f"morphology does not line up with the text: {missing} words without entry, {extra} unknown")
    for key, segments in words.items():
        root = lemma = None
        pos = segments[0][1]
        # The stem is the segment that is neither prefix nor suffix; it carries root and lemma.
        for form, tag, features in segments:
            parts = features.split("|")
            if "PREF" in parts or "SUFF" in parts:
                continue
            pos = tag
            for part in parts:
                if part.startswith("ROOT:"):
                    root = part[5:]
                elif part.startswith("LEM:"):
                    lemma = part[4:]
        db.execute(
            "INSERT INTO word_morph VALUES (?,?,?,?,?,?)",
            (word_ids[key], root, lemma, normalize(lemma) if lemma else None, pos,
             "\n".join("\t".join(seg) for seg in segments)),
        )
    roots = db.execute("SELECT COUNT(DISTINCT root) FROM word_morph").fetchone()[0]
    print(f"morphology: {len(words)} words, {roots} roots")


# ---------------------------------------------------------------- tajweed

TAJWEED_STATS = {}


def _gloss_key(text: str, loose: bool = False) -> str:
    """Folds a word for comparing the book's spelling with the mushaf's (both carry diacritics)."""
    out = []
    for ch in text:
        c = ord(ch)
        if 0x0610 <= c <= 0x061A or 0x064B <= c <= 0x065F or c == 0x0670 or 0x06D6 <= c <= 0x06ED or c == 0x0640 or 0x08D3 <= c <= 0x08FF:
            continue
        if ch in "\u200b\u200c\u200d\u200e\u200f\ufeff":
            continue
        if ch in "أإآٱ":
            ch = "ا"
        elif ch == "ة":
            ch = "ه"
        elif ch in "ىی":
            ch = "ي"
        elif ch == "ؤ":
            ch = "و"
        elif ch == "ئ":
            ch = "ي"
        if not ("\u0621" <= ch <= "\u064a" or ch == " "):
            continue
        out.append(ch)
    key = "".join(out)
    if loose:
        # The mushaf writes some long vowels and hamzas differently from ordinary spelling.
        key = "".join(c for c in key if c not in "اويء")
    return " ".join(key.split())


def build_glosses(db: sqlite3.Connection) -> None:
    """Arabic meanings of difficult words from "السراج في بيان غريب القرآن".

    The text is taken from QuranEnc.com (`arabic_seraj`), unchanged. Where each entry falls in
    the ayah (first word and number of words) comes from Tafsir-Kalimat-DB. An entry is kept
    only if the words at that place in this app's verified text match the entry's own word or
    phrase; otherwise the place is searched for in the ayah, and failing that the entry is left
    out. Nothing is edited to make it fit.
    """
    src = CACHE / "seraj"
    positions = {}
    for row in json.loads((src / "kalimat.json").read_text(encoding="utf-8")):
        if row.get("surah_no") and row.get("word_no"):
            positions.setdefault((row["surah_no"], row["ayah_no"]), []).append(row)
    total = kept = moved = dropped = 0
    gloss_id = 0
    rows = []
    for n in range(1, 115):
        data = json.loads((src / f"quranenc_{n:03d}.json").read_text(encoding="utf-8"))["result"]
        for r in data:
            text = (r.get("translation") or "").strip()
            if not text:
                continue
            surah, ayah = int(r["sura"]), int(r["aya"])
            ayah_id, = db.execute("SELECT id FROM ayah WHERE surah = ? AND ayah = ?", (surah, ayah)).fetchone()
            words = [w for (w,) in db.execute("SELECT text_qpc FROM word WHERE ayah_id = ? ORDER BY position", (ayah_id,))]
            strict = [_gloss_key(w) for w in words]
            loose = [_gloss_key(w, True) for w in words]
            hints = positions.get((surah, ayah), [])
            for line in text.split("\n"):
                if ":" not in line:
                    continue
                phrase, meaning = line.split(":", 1)
                phrase, meaning = phrase.strip(), meaning.strip()
                if not phrase or not meaning:
                    continue
                total += 1
                want_strict, want_loose = _gloss_key(phrase), _gloss_key(phrase, True)
                span = max(1, len(want_strict.split()))

                def matches(start: int, length: int) -> bool:
                    if start < 0 or start + length > len(words):
                        return False
                    return (" ".join(strict[start:start + length]).replace(" ", "") == want_strict.replace(" ", "")
                            or "".join(loose[start:start + length]) == want_loose.replace(" ", ""))

                place = None
                hint = next((h for h in hints if _gloss_key(h["kalima"]) == want_strict), None)
                if hint and matches(hint["word_no"] - 1, hint["span"]):
                    place = (hint["word_no"], hint["span"])
                    kept += 1
                else:
                    # Look for the phrase in the ayah: the same number of words, or one more or fewer
                    # (the mushaf sometimes joins or splits particles).
                    found = [(s, l) for l in (span, span + 1, span - 1) if l >= 1 for s in range(len(words)) if matches(s, l)]
                    if len({f for f in found}) >= 1 and len({f[0] for f in found[:1]}) == 1:
                        place = (found[0][0] + 1, found[0][1])
                        moved += 1
                if place is None:
                    dropped += 1
                    continue
                gloss_id += 1
                rows.append((gloss_id, ayah_id, place[0], place[1], phrase, meaning))
    db.executemany("INSERT INTO word_gloss VALUES (?,?,?,?,?,?)", rows)
    print(f"glosses: {total} entries; {kept} placed as given, {moved} located by search, {dropped} left out")
    if total < 6000 or dropped > total * 0.05:
        fail("too many gloss entries could not be placed")


def build_tajweed(db: sqlite3.Connection) -> None:
    """Stores tajweed rules as colour spans over the display text; see tajweed.py."""
    display = {(s, a): (i, t) for i, s, a, t in db.execute("SELECT id, surah, ayah, text_qpc FROM ayah")}
    found = carried = ayat = 0
    for c in range(1, 115):
        verses = json.loads((CACHE / f"qdc/tajweed/{c:03d}.json").read_text(encoding="utf-8"))["verses"]
        for v in verses:
            s, a = map(int, v["verse_key"].split(":"))
            ayah_id, text = display[(s, a)]
            spans, f, m = tajweed.map_spans(v["text_uthmani_tajweed"], text)
            found += f
            carried += m
            for start, end, _ in spans:
                if not (0 <= start < end <= len(text)):
                    fail(f"tajweed span out of range in {s}:{a}")
            db.execute("INSERT INTO ayah_tajweed VALUES (?,?)", (ayah_id, ",".join(f"{x}:{y}:{r}" for x, y, r in spans)))
            ayat += 1
    if ayat != 6236:
        fail(f"tajweed data covers {ayat} ayat")
    TAJWEED_STATS.update(found=found, carried=carried)
    if carried < 0.97 * found:
        fail(f"only {carried} of {found} tajweed marks could be aligned with the display text")
    print(f"tajweed: {carried} of {found} marked letters carried onto the display text ({100 * carried / found:.2f}%)")


# ---------------------------------------------------------------- mushaf layout

def line_width(font: TTFont, codes: list) -> int:
    cmap = font.getBestCmap()
    hmtx = font["hmtx"]
    total = 0
    for code in codes:
        for ch in code.replace(" ", ""):
            glyph = cmap.get(ord(ch))
            if glyph is None:
                fail(f"glyph U+{ord(ch):04X} missing from page font")
            total += hmtx[glyph][0]
    return total


LINE_FIXES = []
WIDE_LINES = []


def fix_line_breaks(page: int, font: TTFont, lines: dict) -> None:
    """Repairs line breaks that the source data places one word off.

    Every full line of a page has the same printed width, and the page font records it. In
    five places the source assigns a word to the neighbouring line, which shows up as one
    line that is too wide next to one that is too short by the same amount. Such a word is
    moved across the break only when both lines then match the page's line width; anything
    else aborts the build. Only the line number changes, never text or order.
    """
    def width(l: int) -> int:
        return line_width(font, [w["code_v2"] for _, w in lines[l]])

    median = statistics.median(width(l) for l in lines)
    for l in sorted(lines):
        if width(l) <= 1.03 * median:
            continue
        moved = None
        for other, take_last in ((l + 1, True), (l - 1, False)):
            if other not in lines or width(other) >= 0.97 * median:
                continue
            v, w = lines[l][-1] if take_last else lines[l][0]
            w_width = line_width(font, [w["code_v2"]])
            if abs(width(l) - w_width - median) < 0.03 * median and \
                    abs(width(other) + w_width - median) < 0.03 * median:
                if take_last:
                    lines[other].insert(0, lines[l].pop())
                else:
                    lines[other].append(lines[l].pop(0))
                w["line_number"] = other
                moved = (v["verse_key"], w["position"], l, other)
                break
        if moved is not None:
            LINE_FIXES.append((page,) + moved)
        elif width(l) > 1.06 * median:
            fail(f"page {page} line {l} is too wide and cannot be explained")
        else:
            # Slightly wide in the font itself; the renderer condenses it to the column.
            WIDE_LINES.append((page, l, width(l) / median))


def build_mushaf_db(pages: list) -> pathlib.Path:
    chapters = json.loads((CACHE / "qdc/chapters.json").read_text(encoding="utf-8"))["chapters"]
    has_basmala = {c["id"]: c["bismillah_pre"] for c in chapters}
    path = DB_ASSETS / f"mushaf-{MUSHAF_ID}.db"
    db = fresh_db(path)
    create_from_room_schema(db, "com.mfouad.almushaf.core.database.mushaf.MushafDatabase", 1)

    # line -> list of word dicts, per page
    page_lines = []
    surah_start = {}  # surah -> (page, line) of its first word
    for p, verses in enumerate(pages, start=1):
        lines = {}
        for v in verses:
            s, a = map(int, v["verse_key"].split(":"))
            for w in v["words"]:
                lines.setdefault(w["line_number"], []).append((v, w))
                if a == 1 and w["position"] == 1:
                    surah_start[s] = (p, w["line_number"])
        if not lines or max(lines) > LINES or min(lines) < 1:
            fail(f"page {p} has invalid line numbers")
        page_lines.append(lines)

    # Lines without words are surah headers and basmalas; place them before each surah start.
    special = {}  # (page, line) -> (type, surah)

    def place(page: int, line: int, kind: int, surah: int) -> tuple:
        if line < 1:
            page, line = page - 1, LINES
        if (page, line) in special or line in page_lines[page - 1]:
            fail(f"cannot place header/basmala of surah {surah} at page {page} line {line}")
        special[(page, line)] = (kind, surah)
        return page, line

    for s in range(1, 115):
        p, l = surah_start[s]
        if has_basmala[s]:
            p, l = place(p, l - 1, 2, s)
        place(p, l - 1, 1, s)

    headers = sum(1 for k in special.values() if k[0] == 1)
    basmalas = sum(1 for k in special.values() if k[0] == 2)
    if headers != 114 or basmalas != 112:
        fail(f"expected 114 headers / 112 basmalas, got {headers}/{basmalas}")

    glyph_id = 0
    full_widths = []
    ratios = []
    for p in range(1, PAGES + 1):
        lines = page_lines[p - 1]
        font = TTFont(PAGE_FONTS / f"p{p}.ttf")
        if p > 2:
            fix_line_breaks(p, font, lines)
        widths = {l: line_width(font, [w["code_v2"] for _, w in ws]) for l, ws in lines.items()}
        widest = max(widths.values())
        typical = statistics.median(widths.values())
        full_widths.extend(w / font["head"].unitsPerEm for w in widths.values() if w >= 0.9 * typical)
        ratios.extend(w / widest for w in widths.values())
        short_page = p in (1, 2)
        for l in range(1, LINES + 1):
            if l in lines:
                centered = short_page or widths[l] < 0.9 * typical
                first_v = lines[l][0][0]
                db.execute("INSERT INTO line VALUES (?,?,?,?,?)",
                           (p, l, 0, int(first_v["verse_key"].split(":")[0]), int(centered)))
            elif (p, l) in special:
                kind, s = special[(p, l)]
                db.execute("INSERT INTO line VALUES (?,?,?,?,?)", (p, l, kind, s, 1))
            elif not (short_page and l > 8):
                fail(f"page {p} line {l} is empty and unexplained")
        seq = 0
        ordered = sorted(
            ((v, w) for ws in lines.values() for v, w in ws),
            key=lambda vw: (vw[0]["id"], vw[1]["position"]),
        )
        last_line = 0
        for v, w in ordered:
            if w["line_number"] < last_line:
                fail(f"page {p}: words are not in line order")
            last_line = w["line_number"]
            glyph_id += 1
            seq += 1
            s, a = map(int, v["verse_key"].split(":"))
            db.execute(
                "INSERT INTO glyph VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                (glyph_id, p, w["line_number"], seq, v["id"], s, a, w["position"],
                 # A rub' al-hizb sign is delivered as "sign word"; the page fonts have no
                 # space glyph, so the two glyphs are stored adjacent.
                 w["code_v2"].replace(" ", ""), w["text_qpc_hafs"], int(w["char_type_name"] == "end")),
            )
        first, last = pages[p - 1][0], pages[p - 1][-1]
        db.execute(
            "INSERT INTO page VALUES (?,?,?,?,?,?,?)",
            (p, first["juz_number"], first["hizb_number"], first["rub_el_hizb_number"],
             int(first["verse_key"].split(":")[0]), first["id"], last["id"]),
        )
    hist = [sum(1 for r in ratios if lo <= r < lo + 0.05) for lo in (i * 0.05 for i in range(21))]
    print("line width / widest line on page, 5% buckets:", hist)
    full_widths.sort()
    reference_em = full_widths[int(len(full_widths) * 0.95)]
    if glyph_id != 77429 + 6236:
        fail(f"unexpected glyph count {glyph_id}")
    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"mushaf-{MUSHAF_ID}.db: {glyph_id} glyphs, {len(special)} header/basmala lines, "
          f"widest line {reference_em:.3f} em")
    return path, reference_em


# ---------------------------------------------------------------- fonts

def build_fonts(reference_em: float) -> dict:
    out = MUSHAF_ASSETS / MUSHAF_ID
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    pages = []
    total = 0
    for p in range(1, PAGES + 1):
        f = PAGE_FONTS / f"p{p}.ttf"
        size = f.stat().st_size
        total += size
        pages.append({"page": p, "size": size, "sha256": sha256(f)})
        if p in BUNDLED_FONT_PAGES:
            shutil.copyfile(f, out / f"p{p}.ttf")
    catalog = {
        "mushaf": MUSHAF_ID,
        "version": 1,
        "baseUrl": FONT_BASE_URL,
        "filePattern": "p{page}.ttf",
        "totalSize": total,
        # Width of a full text line in ems (95th percentile over the mushaf). The renderer sizes
        # the font so this fills the text column; shorter lines are justified, the few wider
        # ones condensed by a percent or two.
        "lineWidthEm": round(reference_em, 4),
        "bundledPages": BUNDLED_FONT_PAGES,
        "pages": pages,
    }
    (out / "fonts.json").write_text(json.dumps(catalog, separators=(",", ":")))
    shutil.copyfile(CACHE / "fonts/UthmanicHafs1Ver18.ttf", MUSHAF_ASSETS / "UthmanicHafs1Ver18.ttf")
    shutil.copyfile(CACHE / "fonts/surah_names/sura_names_v1.ttf", MUSHAF_ASSETS / "sura_names_v1.ttf")
    print(f"fonts: {len(pages)} page fonts, {total / 1e6:.1f} MB total, {len(BUNDLED_FONT_PAGES)} bundled")
    return catalog


def build_tajweed_fonts(mushaf_db: pathlib.Path) -> None:
    """Catalogues the colour (tajweed) page fonts as a second font set of the same mushaf.

    They use the same glyph codes as the plain page fonts, so the page layout is shared. Each
    font is checked to contain every code of its page; a page that fails is left out of the
    catalogue and the app shows the plain page for it. The line width is measured again
    because these fonts have different advance widths.
    """
    src = ROOT / "downloads/mushaf" / (MUSHAF_ID + "_tajweed")
    out = MUSHAF_ASSETS / (MUSHAF_ID + "_tajweed")
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    db = sqlite3.connect(mushaf_db)
    pages = []
    widths = []
    total = 0
    skipped = []
    for p in range(1, PAGES + 1):
        f = src / f"p{p}.ttf"
        if not f.exists():
            skipped.append(p)
            continue
        font = TTFont(f)
        cmap = font.getBestCmap()
        hmtx = font["hmtx"]
        upm = font["head"].unitsPerEm
        lines = {}
        ok = True
        for line, glyph in db.execute("SELECT line, glyph FROM glyph WHERE page = ? ORDER BY line, seq", (p,)):
            for ch in glyph.replace(" ", ""):
                g = cmap.get(ord(ch))
                if g is None:
                    ok = False
                    break
                lines[line] = lines.get(line, 0) + hmtx[g][0]
            if not ok:
                break
        if not ok or "COLR" not in font:
            skipped.append(p)
            continue
        # Full lines only, judged page by page as for the plain set.
        typical = max(lines.values())
        widths += [w / upm for w in lines.values() if w >= 0.9 * typical]
        size = f.stat().st_size
        total += size
        pages.append({"page": p, "size": size, "sha256": sha256(f)})
        if p in TAJWEED_BUNDLED_PAGES:
            shutil.copyfile(f, out / f"p{p}.ttf")
    widths.sort()
    reference = widths[int(len(widths) * 0.95)]
    catalog = {
        "mushaf": MUSHAF_ID + "_tajweed",
        "version": 1,
        "baseUrl": FONT_BASE_URL + "_tajweed",
        "filePattern": "p{page}.ttf",
        "totalSize": total,
        "lineWidthEm": round(reference, 4),
        "bundledPages": [p for p in TAJWEED_BUNDLED_PAGES if any(e["page"] == p for e in pages)],
        "pages": pages,
    }
    (out / "fonts.json").write_text(json.dumps(catalog, separators=(",", ":")))
    print(f"tajweed fonts: {len(pages)} pages, {total / 1e6:.1f} MB, line width {reference:.4f} em, skipped {skipped}")


TAJWEED_BUNDLED_PAGES = [1, 2, 3]


# ---------------------------------------------------------------- recitations

# Quran.com surah files do not begin with the basmala, with these exceptions (reciter id ->
# surahs whose file does begin with it). The app recites the reciter's own basmala, the first
# ayah of his al-Fatihah, before every other surah. How this was established is in
# docs/content-status.md; a recitation added later must be checked the same way.
QDC_BASMALA_IN_FILE = {97: set(range(2, 79)) - {9}}


def basmala_fields(reciter_id: int) -> dict:
    """Where the basmala is in a Quran.com reciter's al-Fatihah, and which surah files lack it."""
    timings_dir = ROOT / f"downloads/audio/timings/{PIN_VERSION}/{reciter_id}"

    def first_ayah(surah: int) -> dict:
        path = timings_dir / f"{surah:03d}.json.gz"
        if not path.exists():
            fail(f"timings of reciter {reciter_id} are incomplete; run fetch_pins.py timings")
        verses = json.loads(gzip.decompress(path.read_bytes()))["audio_files"][0]["verse_timings"]
        return next(v for v in verses if v["verse_key"] == f"{surah}:1")

    in_file = QDC_BASMALA_IN_FILE.get(reciter_id, set())
    for surah in sorted(in_file):
        ayah = first_ayah(surah)
        words = [seg for seg in ayah["segments"] if len(seg) >= 3]
        starts = int(words[0][1]) if words else int(ayah["timestamp_from"])
        if starts < mp3quran.MIN_OPENING_MS:
            fail(f"reciter {reciter_id} surah {surah}: said to open with the basmala, but ayah 1 starts at {starts} ms")
    basmala = first_ayah(1)
    clip = [int(basmala["timestamp_from"]), int(basmala["timestamp_to"])]
    if not 0 <= clip[0] < clip[1] <= 30_000:
        fail(f"reciter {reciter_id}: implausible basmala {clip}")
    return {"basmala": clip, "basmalaMissing": [s for s in range(2, 115) if s != 9 and s not in in_file]}


def mp3quran_basmala_fields(reciter_id: int) -> dict:
    """For an mp3quran.net reciter some of whose files lack the basmala: where it is in his al-Fatihah."""
    missing = mp3quran.basmala_missing(reciter_id)
    if not missing:
        return {}
    timing = ROOT / f"downloads/audio/timings/{PIN_VERSION}/{reciter_id}/001.json.gz"
    first = json.loads(gzip.decompress(timing.read_bytes()))["audio_files"][0]["verse_timings"][0]
    clip = [int(first["timestamp_from"]), int(first["timestamp_to"])]
    if not (0 <= clip[0] < clip[1] <= 30_000):
        fail(f"reciter {reciter_id}: implausible basmala {clip}")
    return {"basmala": clip, "basmalaMissing": missing}


def build_reciters() -> pathlib.Path:
    """Bundles the reciter catalogue: names, style and the URL, size and length of every surah file."""
    en = json.loads((CACHE / "qdc/audio/reciters_en.json").read_text(encoding="utf-8"))["reciters"]
    ar = {r["id"]: r for r in json.loads((CACHE / "qdc/audio/reciters_ar.json").read_text(encoding="utf-8"))["reciters"]}
    # Photographs with a clear licence, bundled as small squares (see sources/reciters/images.json).
    photos = json.loads((ROOT / "tools/content-pipeline/sources/reciters/images.json").read_text(encoding="utf-8"))["photos"]
    photo_of = {}
    photo_dir = AUDIO_ASSETS.parent / "reciters"
    photo_dir.mkdir(parents=True, exist_ok=True)
    for ph in photos:
        shutil.copyfile(ROOT / "tools/content-pipeline/sources/reciters" / ph["file"], photo_dir / ph["file"])
        for rid in ph["reciter_ids"]:
            photo_of[rid] = "reciters/" + ph["file"]
    reciters = []
    for r in sorted(en, key=lambda r: r["name"]):
        files = json.loads((CACHE / f"qdc/audio/files_{r['id']}.json").read_text(encoding="utf-8"))["audio_files"]
        files = [f for f in files if f.get("chapter_id")]
        files.sort(key=lambda f: f["chapter_id"])
        if [f["chapter_id"] for f in files] != list(range(1, 115)):
            print(f"  skipping reciter {r['id']} ({r['name']}): incomplete set of surahs")
            continue
        if any(not (f["audio_url"] or "").startswith("https://") or f["format"] != "mp3" for f in files):
            print(f"  skipping reciter {r['id']} ({r['name']}): not plain https mp3 files")
            continue
        reciters.append({
            "id": r["id"],
            "nameEn": r["translated_name"]["name"],
            "nameAr": ar[r["id"]]["translated_name"]["name"],
            "style": r["style"]["name"],
            "riwayah": r["qirat"]["name"],
            "urls": [f["audio_url"] for f in files],
            # 0 = size or length not published for this file.
            "sizes": [int(f["file_size"] or 0) for f in files],
            "durationsMs": [int(f["duration"] or 0) for f in files],
            "image": photo_of.get(r["id"]),
            **basmala_fields(r["id"]),
        })
    # Reciters from mp3quran.net: ayah timings only. Sizes come from the pinned hashes; the
    # length of a surah is the end of its last ayah, known once fetch_pins.py has the timings.
    # Their surah files open with the basmala themselves (mp3quran.MIN_OPENING_MS), but for the
    # few listed in mp3quran.BASMALA_MISSING: before those the basmala of al-Fatihah is recited.
    durations_file = mp3quran.CACHE / "durations.json"
    durations = json.loads(durations_file.read_text()) if durations_file.exists() else {}
    for rid, name_en, name_ar, style, server in mp3quran.catalogue():
        reciters.append({
            "id": rid,
            "nameEn": name_en,
            "nameAr": name_ar,
            "style": style,
            "riwayah": "Hafs",
            "urls": [f"{server}{s:03d}.mp3" for s in range(1, 115)],
            "sizes": [0] * 114,
            "durationsMs": [int(durations.get(str(rid), {}).get(str(s), 0)) for s in range(1, 115)],
            "image": photo_of.get(rid),
            **mp3quran_basmala_fields(rid),
        })
    reciters.sort(key=lambda r: r["nameEn"])
    out = AUDIO_ASSETS / "reciters.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"version": 1, "reciters": reciters}, ensure_ascii=False, separators=(",", ":")),
                   encoding="utf-8")
    print(f"reciters: {len(reciters)}")
    return out


# ---------------------------------------------------------------- pinned downloads

PIN_VERSION = "v1"
REPO_RAW = "https://raw.githubusercontent.com/MMF/AlMushaf/main/downloads"


def build_pins(reciter_ids: list) -> list:
    """Checksum catalogues for everything the app downloads besides page fonts.

    Tafsir, translation and timing files are served from downloads/ in the repository; the
    recitation audio stays on its own host. The app refuses any file whose SHA-256 is not the
    one recorded here.
    """
    outputs = []
    library_dir = ROOT / f"downloads/library/{PIN_VERSION}"
    works = {}
    for work in sorted(p.name for p in library_dir.iterdir() if p.is_dir()):
        files = [library_dir / work / f"{s:03d}.json.gz" for s in range(1, 115)]
        if not all(f.exists() for f in files):
            fail(f"library work {work} is incomplete; run fetch_pins.py library")
        works[work] = [sha256(f) for f in files]
    out = ROOT / "core/data/src/main/assets/library/catalog.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"version": PIN_VERSION, "baseUrl": f"{REPO_RAW}/library/{PIN_VERSION}", "works": works},
                              separators=(",", ":")))
    outputs.append(out)
    print(f"library pins: {len(works)} works")

    timings_dir = ROOT / f"downloads/audio/timings/{PIN_VERSION}"
    timings, audio = {}, {}
    for rid in reciter_ids:
        files = [timings_dir / str(rid) / f"{s:03d}.json.gz" for s in range(1, 115)]
        if not all(f.exists() for f in files):
            fail(f"timings of reciter {rid} are incomplete; run fetch_pins.py timings")
        timings[str(rid)] = [sha256(f) for f in files]
        hashes_file = CACHE / f"audio_hashes/{rid}.json"
        hashes = json.loads(hashes_file.read_text()) if hashes_file.exists() else {}
        if len(hashes) == 114:
            audio[str(rid)] = [{"sha256": hashes[str(s)]["sha256"], "size": hashes[str(s)]["size"]} for s in range(1, 115)]
    out = AUDIO_ASSETS / "pins.json"
    out.write_text(json.dumps({"version": PIN_VERSION, "timingsBaseUrl": f"{REPO_RAW}/audio/timings/{PIN_VERSION}",
                               "timings": timings, "audio": audio}, separators=(",", ":")))
    outputs.append(out)
    print(f"audio pins: timings for {len(timings)} reciters, audio hashes for {len(audio)} reciters")
    return outputs


# ---------------------------------------------------------------- provenance

def manifest(name: str, files: list) -> str:
    """Writes a sha256 manifest for a multi-file dataset and returns the manifest's own hash."""
    (CONTENT / "manifests").mkdir(parents=True, exist_ok=True)
    path = CONTENT / "manifests" / f"{name}.sha256"
    def shown(f: pathlib.Path) -> str:
        return str(f.relative_to(CACHE)) if CACHE in f.parents else str(f.relative_to(ROOT))

    path.write_text("".join(f"{sha256(f)}  {shown(f)}\n" for f in files))
    return sha256(path)


def write_sources(outputs: list) -> None:
    today = datetime.date.today().isoformat()
    page_json = sorted((CACHE / "qdc/pages").glob("*.json"))
    fonts = sorted(PAGE_FONTS.glob("p*.ttf"), key=lambda f: int(f.stem[1:]))
    rows = [
        ("Quran text, Uthmani (verification reference and copy/share text)",
         "Tanzil Project, tanzil.net", "Uthmani v1.1",
         "CC BY 3.0; verbatim copies only, attribution and link to tanzil.net required",
         sha256(CACHE / "tanzil/quran-uthmani.txt"), "tanzil/quran-uthmani.txt"),
        ("Quran text, simple clean (search index input)",
         "Tanzil Project, tanzil.net", "Simple Clean v1.1",
         "CC BY 3.0; same terms",
         sha256(CACHE / "tanzil/quran-simple-clean.txt"), "tanzil/quran-simple-clean.txt"),
        ("Page layout, per-word glyph codes, KFGQPC-encoded text, juz/hizb/rub/sajda",
         "Quran.com API v4 (Quran Foundation), `verses/by_page?mushaf=1`", f"retrieved {today}",
         "Quran Foundation content API terms; text and glyph codes originate from KFGQPC. "
         "**To confirm before release.**",
         manifest("qdc_pages", page_json), "manifests/qdc_pages.sha256 (604 files)"),
        ("Surah names and metadata",
         "Quran.com API v4, `chapters`", f"retrieved {today}",
         "Quran Foundation content API terms. **To confirm before release.**",
         sha256(CACHE / "qdc/chapters.json"), "qdc/chapters.json"),
        ("Madinah Mushaf page fonts (QCF V2, 604 fonts)",
         "King Fahd Glorious Quran Printing Complex, served by verses.quran.foundation",
         "QCF V2 (Madinah Mushaf 1421-1422H)",
         "KFGQPC font licence: free to use and distribute, no modification, no sale. "
         "**Wording to confirm before release.**",
         manifest("qcf_v2_fonts", fonts), "downloads/mushaf/hafs_madinah_1422 (604 files; manifests/qcf_v2_fonts.sha256)"),
        ("KFGQPC Uthmanic Hafs font",
         "King Fahd Glorious Quran Printing Complex, served by verses.quran.foundation",
         "UthmanicHafs1 Ver18",
         "KFGQPC font licence, as above. **Wording to confirm before release.**",
         sha256(CACHE / "fonts/UthmanicHafs1Ver18.ttf"), "fonts/UthmanicHafs1Ver18.ttf"),
        ("Surah name calligraphy font (one glyph per surah name)",
         "Quran.com / Quran Foundation, served by verses.quran.foundation", "sura_names v1",
         "Licence not stated by the source. **To confirm before release.**",
         sha256(CACHE / "fonts/surah_names/sura_names_v1.ttf"), "fonts/surah_names/sura_names_v1.ttf"),
    ]
    rows.append((
        "Morphology: root, lemma, part of speech and grammatical features of every word",
        "quran-morphology (github.com/mustafa0x/quran-morphology), a revision of the "
        "Quranic Arabic Corpus morphology v0.4 (corpus.quran.com)", f"master, retrieved {today}",
        "The Quranic Arabic Corpus is distributed under the GNU GPL with attribution to "
        "corpus.quran.com. **Confirm compatibility with how the app is distributed.**",
        sha256(CACHE / "morphology/quran-morphology.txt"), "morphology/quran-morphology.txt"))
    rows.append((
        "Word-by-word English meanings and transliteration",
        "Quran.com API v4 (word `translation` and `transliteration` fields)", f"retrieved {today}",
        "Quran Foundation content API terms. **To confirm before release.**",
        manifest("qdc_pages_words", sorted((CACHE / "qdc/pages").glob("*.json"))), "manifests/qdc_pages_words.sha256"))
    rows.append((
        "Tajweed rule annotations (which rule applies to each letter)",
        "Quran.com API v4, `quran/verses/uthmani_tajweed`", f"retrieved {today}",
        "Quran Foundation content API terms. **To confirm before release.** Only the rule positions are used; "
        "the annotated text itself is not shipped because it is not letter-identical to the verified text.",
        manifest("qdc_tajweed", sorted((CACHE / "qdc/tajweed").glob("*.json"))), "manifests/qdc_tajweed.sha256 (114 files)"))
    audio_files = sorted((CACHE / "qdc/audio").glob("*.json"))
    rows.append((
        "Recitations: reciter list, surah audio URLs, verse and word timings",
        "Quran.com audio API (api.qurancdn.com), audio hosted by quranicaudio.com", f"retrieved {today}",
        "Catalogue bundled; audio and timings are streamed or downloaded at the user's request. "
        "Recording rights belong to each reciter or publisher. **To confirm before release.**",
        manifest("qdc_audio_catalogue", audio_files), f"manifests/qdc_audio_catalogue.sha256 ({len(audio_files)} files)"))
    mp3quran_files = [mp3quran.CACHE / "reciters_ar.json", mp3quran.CACHE / "reads.json"]
    rows.append((
        f"Recitations: {len(mp3quran.SELECTED)} more reciters, surah audio URLs, ayah timings (no word timings)",
        "mp3quran.net API v3 (www.mp3quran.net/api/v3), audio hosted by cdn.mp3quran.net", f"retrieved {today}",
        "Catalogue bundled; audio is streamed or downloaded at the user's request, and the ayah timings are "
        "served from this repository in the shape of the Quran.com timings. Recording rights belong to each "
        "reciter or publisher. **To confirm before release.**",
        manifest("mp3quran_audio_catalogue", mp3quran_files), "manifests/mp3quran_audio_catalogue.sha256 (2 files)"))
    out = ["# Content sources", "",
           "Generated by `tools/content-pipeline/build_packs.py`. Do not edit by hand.", "",
           "Every dataset the app ships or downloads is listed here with its origin, version, licence "
           "and SHA-256. Quran text is never typed or edited: it is copied byte-for-byte from these "
           "sources, and the build aborts unless every ayah matches Tanzil's verified text.", "",
           "## Datasets", ""]
    for what, src, ver, lic, digest, file in rows:
        out += [f"### {what}", "", f"- Source: {src}", f"- Version: {ver}", f"- Licence: {lic}",
                f"- File: `{file}`", f"- SHA-256: `{digest}`", ""]
    out += ["## Layout corrections", "",
            "The source places these words one line off (the line is wider than the page's line "
            "width by exactly that word, and the neighbouring line is short by the same amount). "
            "The pipeline moves each to the neighbouring line; text and order are untouched.", ""]
    for page, key, pos, src_line, dst_line in LINE_FIXES:
        out.append(f"- Page {page}: {key} word {pos}, line {src_line} -> line {dst_line}")
    for page, line, ratio in WIDE_LINES:
        out.append(f"- Page {page} line {line} is {ratio:.3f}x the page's line width in the font itself; "
                   "left as is and condensed at render time.")
    out += ["", "## Built artefacts", ""]
    for path in outputs:
        out.append(f"- `{path.relative_to(ROOT)}`: `{sha256(path)}`")
    out += ["", "## Verification performed on every build", "",
            "- All 6,236 ayat of the Quran.com Uthmani text are identical to Tanzil Uthmani v1.1 "
            "letter for letter and mark for mark (only word spacing differs in 110 ayat).",
            "- The KFGQPC-encoded text shown in the app is made of exactly its per-word strings, and "
            "its letters agree with Tanzil in every ayah (one documented encoding difference, 2:72).",
            "- The Quran.com word-level `text_uthmani` field does not match Tanzil and is not shipped.",
            "- 114 surahs, 6,236 ayat, 77,429 words, 30 juz, 60 hizb, 240 quarters, 15 sajdas.",
            "- Every one of the 604 pages has all of its lines accounted for: ayah text, "
            "114 surah headers and 112 basmalas.",
            "- Every glyph code used on a page exists in that page's font.",
            "- The morphology has an entry for each of the 77,429 words and none besides.",
            f"- Tajweed: {TAJWEED_STATS.get('carried', 0):,} of {TAJWEED_STATS.get('found', 0):,} annotated letters were aligned with "
            "the display text and carried over as colour spans; the rest were dropped rather than guessed.",
            "- Pinned downloads: every tafsir, translation and timing file in `downloads/` and every recitation "
            "file whose hash has been recorded is listed with its SHA-256 in the catalogues bundled in the app "
            "(`library/catalog.json`, `audio/pins.json`); the app refuses anything that does not match.",
            "- No ayah spans two pages, and pages are in ayah order. (The page each ayah is filed "
            "under by `verses/by_page` is wrong for 56 ayat; the per-word `v2_page` is used instead.)",
            "", "## Not yet sourced", "",
            "See `docs/content-status.md` for datasets that are missing or whose licence is unclear.", ""]
    CONTENT.mkdir(exist_ok=True)
    (CONTENT / "SOURCES.md").write_text("\n".join(out), encoding="utf-8")


def main() -> None:
    tanzil = load_tanzil("quran-uthmani.txt")
    tanzil_simple = load_tanzil("quran-simple-clean.txt")
    pages = load_pages()
    verify_text(pages, tanzil, tanzil_simple)
    quran = build_quran_db(pages, tanzil, tanzil_simple)
    mushaf, reference_em = build_mushaf_db(pages)
    build_fonts(reference_em)
    build_tajweed_fonts(mushaf)
    reciters = build_reciters()
    reciter_ids = [r["id"] for r in json.loads(reciters.read_text(encoding="utf-8"))["reciters"]]
    pins = build_pins(reciter_ids)
    write_sources([quran, mushaf, MUSHAF_ASSETS / MUSHAF_ID / "fonts.json", reciters] + pins)
    print("done")


if __name__ == "__main__":
    main()
