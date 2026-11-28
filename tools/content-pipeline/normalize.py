"""Search-key normalisation. Must stay in step with core/model ArabicNormalizer.kt."""
import re

_DROP = (
    [(0x0610, 0x061A), (0x064B, 0x065F), (0x0670, 0x0670), (0x06D6, 0x06ED),
     (0x0640, 0x0640), (0x08D3, 0x08FF)]
)
_DROP_SINGLE = {0x200B, 0x200C, 0x200D, 0x200E, 0x200F, 0xFEFF}
_MAP = {
    0x0622: "ا", 0x0623: "ا", 0x0625: "ا", 0x0671: "ا",
    0x0624: "و", 0x0626: "ي", 0x0629: "ه",
    0x0649: "ي", 0x06CC: "ي", 0x06A9: "ك",
}


def normalize(text: str) -> str:
    out = []
    for ch in text:
        c = ord(ch)
        if c in _DROP_SINGLE or any(lo <= c <= hi for lo, hi in _DROP):
            continue
        out.append(_MAP.get(c, ch.lower()))
    return re.sub(r"\s+", " ", "".join(out).strip())
