"""Maps tajweed rule annotations onto the verified display text.

The source (Quran.com `text_uthmani_tajweed`) marks the rule for each letter, but its text is
encoded differently from the text the app displays and is not letter-identical to it in a few
hundred ayat. The app therefore never shows that text. Here the two are aligned letter by
letter and only the *rule spans* are carried over, as character ranges of the display text.
Where the texts disagree the rule is simply dropped.
"""
import difflib
import re

# Order must match core/model TajweedRule.
RULES = ["ham_wasl", "slnt", "laam_shamsiyah", "madda_normal", "madda_permissible", "madda_obligatory",
         "madda_necessary", "qalaqah", "ghunnah", "ikhafa", "ikhafa_shafawi", "idgham_ghunnah",
         "idgham_wo_ghunnah", "idgham_shafawi", "idgham_mutajanisayn", "idgham_mutaqaribayn", "iqlab"]
RULE_INDEX = {name: i for i, name in enumerate(RULES)}

_TOKEN = re.compile(r"<tajweed class=([a-z_]+)>|</tajweed>|<span class=end>.*?</span>|<[^>]*>")

_CANON = {0x0622: "ا", 0x0623: "ا", 0x0625: "ا", 0x0671: "ا", 0x0624: "و", 0x0626: "ي",
          0x0649: "ي", 0x06CC: "ي", 0x066E: "ي", 0x0629: "ه"}


def _is_letter(ch: str) -> bool:
    c = ord(ch)
    # Tatweel (U+0640) only carries marks, such as the dagger alef: it stays with the letter before it.
    return (0x0621 <= c <= 0x064A and c != 0x0640) or c in (0x0671, 0x066E, 0x06CC)


def _canon(ch: str) -> str:
    return _CANON.get(ord(ch), ch)


def parse_annotated(html: str):
    """Returns (plain text, rule index or None for each character)."""
    text, rules, current, pos = [], [], None, 0
    for m in _TOKEN.finditer(html):
        for ch in html[pos:m.start()]:
            text.append(ch)
            rules.append(current)
        pos = m.end()
        if m.group(1):
            current = RULE_INDEX.get(m.group(1))
        elif m.group(0) == "</tajweed>":
            current = None
    for ch in html[pos:]:
        text.append(ch)
        rules.append(current)
    return "".join(text), rules


def _clusters(text: str):
    """Splits text into (start, end, canonical letter): a letter with the marks that follow it."""
    out = []
    i = 0
    while i < len(text):
        if _is_letter(text[i]):
            j = i + 1
            while j < len(text) and not _is_letter(text[j]) and text[j] != " ":
                j += 1
            out.append((i, j, _canon(text[i])))
            i = j
        else:
            i += 1
    return out


def map_spans(annotated_html: str, display: str):
    """Returns ([(start, end, rule)] over `display`, rules found, rules carried over)."""
    plain, rules = parse_annotated(annotated_html)
    a = _clusters(plain)
    b = _clusters(display)
    # The rule of a cluster is that of its letter, else of the first annotated mark in it. A rule on
    # a carrier that is not a letter (tatweel + dagger alef) belongs to the letter before it.
    cluster_rule = [None] * len(a)
    for k, (s, e, _) in enumerate(a):
        cluster_rule[k] = next((rules[x] for x in range(s, e) if rules[x] is not None), None)
    found = sum(1 for r in cluster_rule if r is not None)
    matcher = difflib.SequenceMatcher(None, [c[2] for c in a], [c[2] for c in b], autojunk=False)
    mapped = {}
    for tag, i1, i2, j1, j2 in matcher.get_opcodes():
        if tag != "equal":
            continue
        for off in range(i2 - i1):
            r = cluster_rule[i1 + off]
            if r is not None:
                mapped[j1 + off] = r
    spans = []
    for j in sorted(mapped):
        s, e, _ = b[j]
        r = mapped[j]
        if spans and spans[-1][2] == r and spans[-1][1] == s:
            spans[-1] = (spans[-1][0], e, r)
        else:
            spans.append((s, e, r))
    return spans, found, len(mapped)
