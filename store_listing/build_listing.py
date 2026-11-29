#!/usr/bin/env python3
"""Builds the store listing pictures from the raw screen captures in raw/.

Each picture is a small HTML page (the app's brown with its star lattice, a caption in the
app's own fonts, and the capture) photographed by headless Chrome, which shapes Arabic
properly. Run from anywhere:  python3 store_listing/build_listing.py

The raw captures come from StoreCaptures.kt (see docs/testing.md); copy the new ones into
raw/phone and raw/tablet and run this again.
"""
import math
import pathlib
import subprocess
import tempfile

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
FONTS = ROOT / "core/designsystem/src/main/res/font"
BOOK = ROOT / "app/src/main/res/drawable-nodpi/ic_launcher_photo.png"

CAPTIONS = {
    "home": {
        "ar": ("مصحفك حيث توقفت", "موضع قراءتك ووِردك اليومي وختمتك في شاشة واحدة"),
        "en": ("Pick up where you stopped", "Your place, today’s wird and your khatmah on one screen"),
    },
    "reader": {
        "ar": ("الصفحة كما في المطبوع", "مصحف المدينة النبوية، سطرًا بسطر"),
        "en": ("The page as printed", "The Madinah Mushaf, line for line"),
    },
    "index": {
        "ar": ("إلى أي موضع بلمسة", "السور والأجزاء والأحزاب والصفحات وعلاماتك"),
        "en": ("Find any place", "Surahs, juz, hizb, pages and your bookmarks"),
    },
    "player": {
        "ar": ("استمع وتابع", "تلاوات، وتكرار، وسرعة، ومؤقّت للنوم"),
        "en": ("Listen and follow", "Reciters, repeat, speed and a sleep timer"),
    },
    "stats": {
        "ar": ("اعرف كم تقرأ", "وقت قراءتك كل يوم، وهدف يومي تختاره"),
        "en": ("See how much you read", "Reading time each day, and a goal you set"),
    },
    "search": {
        "ar": ("ابحث في القرآن", "بالكلمة أو الجذر أو رقم الآية"),
        "en": ("Search the Quran", "By word, root or reference"),
    },
    "night": {
        "ar": ("للقراءة ليلًا", "ألوان للصفحة تريح العين"),
        "en": ("For reading at night", "Page colours that are easy on the eyes"),
    },
}
ORDER = ["home", "reader", "index", "player", "search", "stats", "night"]

FEATURE = {
    "ar": ("المصحف", "قراءة وتلاوة وتفسير، بلا إعلانات"),
    "en": ("AlMushaf", "Read, listen and understand. No ads."),
}


def lattice(cell: int, color: str) -> str:
    """The app's star-and-cross lattice as an SVG background: one eight-point star per cell."""
    r = cell / 2
    pts = []
    for i in range(16):
        radius = r if i % 2 == 0 else r * 0.7654
        a = -math.pi / 2 + i * math.pi / 8
        pts.append(f"{r + radius * math.cos(a):.2f},{r + radius * math.sin(a):.2f}")
    svg = (
        f"<svg xmlns='http://www.w3.org/2000/svg' width='{cell}' height='{cell}'>"
        f"<polygon points='{' '.join(pts)}' fill='none' stroke='{color}' stroke-width='1.6'/></svg>"
    )
    return "url(\"data:image/svg+xml;utf8," + svg.replace("#", "%23") + "\")"


BASE_CSS = f"""
@font-face {{ font-family: Kufi; src: url('file://{FONTS}/reem_kufi.ttf'); font-weight: 400 700; }}
@font-face {{ font-family: Plex; src: url('file://{FONTS}/ibm_plex_sans_arabic_regular.ttf'); font-weight: 400; }}
@font-face {{ font-family: Plex; src: url('file://{FONTS}/ibm_plex_sans_arabic_medium.ttf'); font-weight: 500; }}
@font-face {{ font-family: Plex; src: url('file://{FONTS}/ibm_plex_sans_arabic_semibold.ttf'); font-weight: 600; }}
* {{ box-sizing: border-box; margin: 0; padding: 0; }}
html, body {{ width: 100%; height: 100%; overflow: hidden; }}
body {{
  background: {lattice(96, 'rgba(233,217,176,0.15)')} -48px -48px, linear-gradient(180deg, #664C37, #33251D);
  color: #FBF7EE; font-family: Plex, sans-serif;
}}
/* Captions are in the text face: at a glance in a store it reads more easily than the Kufi. */
h1 {{ font-family: Plex, sans-serif; font-weight: 600; color: #FBF7EE; }}
p {{ color: #E0CDB6; font-weight: 400; }}
.shot {{ display: block; border-radius: 40px; border: 3px solid rgba(233,217,176,0.55); box-shadow: 0 30px 60px rgba(0,0,0,0.35); }}
"""


def shoot(html: str, width: int, height: int, out: pathlib.Path) -> None:
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile("w", suffix=".html", delete=False, encoding="utf-8") as f:
        f.write(html)
        page = f.name
    subprocess.run(
        [CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
         f"--window-size={width},{height}", "--allow-file-access-from-files", "--virtual-time-budget=4000",
         f"--screenshot={out}", f"file://{page}"],
        check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    )
    pathlib.Path(page).unlink()


def phone(screen: str, lang: str) -> str:
    title, sub = CAPTIONS[screen][lang]
    direction = "rtl" if lang == "ar" else "ltr"
    return f"""<!doctype html><html lang="{lang}" dir="{direction}"><head><meta charset="utf-8"><style>{BASE_CSS}
    body {{ display: flex; flex-direction: column; align-items: center; }}
    .text {{ height: 330px; width: 100%; padding: 76px 70px 0; text-align: center; }}
    h1 {{ font-size: 68px; line-height: 1.3; }}
    p {{ font-size: 38px; line-height: 1.5; margin-top: 10px; }}
    .shot {{ height: 1530px; }}
    </style></head><body><div class="text"><h1>{title}</h1><p>{sub}</p></div>
    <img class="shot" src="file://{HERE}/raw/phone/{screen}-{lang}.png"></body></html>"""


def tablet(screen: str, lang: str) -> str:
    title, sub = CAPTIONS[screen][lang]
    direction = "rtl" if lang == "ar" else "ltr"
    return f"""<!doctype html><html lang="{lang}" dir="{direction}"><head><meta charset="utf-8"><style>{BASE_CSS}
    body {{ display: flex; flex-direction: column; align-items: center; }}
    .text {{ height: 250px; width: 100%; padding: 50px 90px 0; text-align: center; }}
    h1 {{ font-size: 60px; line-height: 1.3; }}
    p {{ font-size: 32px; line-height: 1.5; margin-top: 6px; }}
    .shot {{ width: 1440px; border-radius: 28px; }}
    </style></head><body><div class="text"><h1>{title}</h1><p>{sub}</p></div>
    <img class="shot" src="file://{HERE}/raw/tablet/{screen}-{lang}.png"></body></html>"""


def feature(lang: str) -> str:
    title, sub = FEATURE[lang]
    direction = "rtl" if lang == "ar" else "ltr"
    return f"""<!doctype html><html lang="{lang}" dir="{direction}"><head><meta charset="utf-8"><style>{BASE_CSS}
    body {{ display: flex; align-items: center; justify-content: space-between; padding: 0 70px; }}
    h1 {{ font-family: Kufi, sans-serif; font-size: 104px; line-height: 1.2; }}
    p {{ font-size: 34px; margin-top: 8px; }}
    img {{ width: 400px; filter: drop-shadow(0 18px 30px rgba(0,0,0,0.35)); }}
    </style></head><body><div><h1>{title}</h1><p>{sub}</p></div><img src="file://{BOOK}"></body></html>"""


def icon() -> None:
    from PIL import Image
    photo = Image.open(BOOK).convert("RGBA")
    book = photo.crop(photo.getbbox())
    size = 512
    width = int(size * 58 / 72)  # as in the launcher icon: 58 of the 72 visible units
    book = book.resize((width, int(book.height * width / book.width)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (255, 255, 255, 255))
    canvas.alpha_composite(book, ((size - book.width) // 2, (size - book.height) // 2))
    (HERE / "graphics").mkdir(exist_ok=True)
    canvas.convert("RGB").save(HERE / "graphics/icon-512.png", optimize=True)


def main() -> None:
    for lang in ("ar", "en"):
        for i, screen in enumerate(ORDER, start=1):
            shoot(phone(screen, lang), 1080, 1920, HERE / lang / "phone" / f"{i:02d}-{screen}.png")
            shoot(tablet(screen, lang), 1920, 1200, HERE / lang / "tablet" / f"{i:02d}-{screen}.png")
        shoot(feature(lang), 1024, 500, HERE / lang / "feature-graphic.png")
    icon()


if __name__ == "__main__":
    main()
