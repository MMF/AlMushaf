#!/usr/bin/env python3
"""Builds the Arabic promotional video from the screen recordings in raw/promo/.

Each scene is a recording of the app (made by hand with adb screenrecord while PromoSeed.kt
holds the app open in Arabic with sample data) placed in a rounded frame on the app's brown,
beside a caption photographed by headless Chrome as in build_listing.py. The video has no
sound. Run from anywhere:  python3 store_listing/build_promo.py
"""
import pathlib
import subprocess
import tempfile

from build_listing import BASE_CSS, BOOK, HERE, shoot

W, H, FPS = 1920, 1080, 30
PHONE_W, PHONE_H, PHONE_X, PHONE_Y = 446, 990, 250, 45
RADIUS = 34
FADE = 0.35
BROWN = "0x33251D"

# (recording, start in the recording, seconds on screen, title, line under it)
SCENES = [
    ("home", 0.5, 7.5, "مصحفك حيث توقفت", "موضع قراءتك ووِردك اليومي وختمتك في شاشة واحدة"),
    ("reader", 1.5, 9.0, "الصفحة كما في المطبوع", "مصحف المدينة النبوية، سطرًا بسطر"),
    ("tafsir", 0.0, 8.5, "التفسير عند كل آية", "تفاسير عربية وترجمات لمعاني القرآن"),
    ("listen", 2.5, 10.0, "استمع وتابع", "الصفحة تتابع القارئ كلمةً بكلمة"),
    ("player", 1.5, 10.0, "تلاوات لعدد من القرّاء", "تكرار، وسرعة، ومؤقّت للنوم"),
    ("index", 1.5, 8.0, "إلى أي موضع بلمسة", "السور والأجزاء والأحزاب والصفحات"),
    ("stats", 1.5, 9.0, "اعرف كم تقرأ", "وقت قراءتك كل يوم، وهدف يومي تختاره"),
    ("colors", 0.5, 12.0, "للقراءة ليلًا ونهارًا", "ألوان للصفحة تريح العين، وألوان التجويد"),
]
INTRO = (3.5, "المصحف", "قراءة وتلاوة وتفسير، بلا إعلانات")
OUTRO = (4.5, "المصحف", "بلا إعلانات · بلا حسابات · لا يجمع عنك شيئًا")


def caption_page(title: str, sub: str) -> str:
    """The background of a scene: the caption on the right, room for the phone on the left."""
    return f"""<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><style>{BASE_CSS}
    .text {{ position: absolute; right: 130px; width: 960px; top: 50%; transform: translateY(-50%); }}
    h1 {{ font-size: 92px; line-height: 1.35; }}
    p {{ font-size: 46px; line-height: 1.6; margin-top: 18px; }}
    .rule {{ width: 120px; height: 5px; background: #C9A45C; border-radius: 3px; margin-top: 34px; }}
    </style></head><body><div class="text"><h1>{title}</h1><p>{sub}</p><div class="rule"></div></div></body></html>"""


def card_page(title: str, sub: str) -> str:
    """The opening and closing cards: the book, the name in Kufi and one line."""
    return f"""<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><style>{BASE_CSS}
    body {{ display: flex; flex-direction: column; align-items: center; justify-content: center; }}
    img {{ width: 330px; filter: drop-shadow(0 18px 30px rgba(0,0,0,0.35)); }}
    h1 {{ font-family: Kufi, sans-serif; font-size: 150px; line-height: 1.25; margin-top: 10px; }}
    p {{ font-size: 50px; margin-top: 6px; }}
    </style></head><body><img src="file://{BOOK}"><h1>{title}</h1><p>{sub}</p></body></html>"""


def frame_page(mask: bool) -> str:
    """The phone's rounded shape: white on black as a mask, or the gold edge alone."""
    if mask:
        style = "background:#000;} div{background:#fff;"
    else:
        style = "background:transparent;} div{border:3px solid rgba(233,217,176,0.75);"
    return f"""<!doctype html><html><head><style>*{{margin:0}} html,body{{width:100%;height:100%;{style}
    width:{PHONE_W}px;height:{PHONE_H}px;border-radius:{RADIUS}px;box-sizing:border-box}}</style></head>
    <body><div></div></body></html>"""


def ffmpeg(*args: str) -> None:
    subprocess.run(["ffmpeg", "-v", "error", "-y", *args], check=True)


ENCODE = ["-r", str(FPS), "-c:v", "libx264", "-crf", "18", "-pix_fmt", "yuv420p", "-an"]


def fades(seconds: float) -> str:
    return (f"fade=t=in:st=0:d={FADE}:color={BROWN},"
            f"fade=t=out:st={seconds - FADE:.2f}:d={FADE}:color={BROWN}")


def main() -> None:
    out = HERE / "ar" / "promo-video.mp4"
    with tempfile.TemporaryDirectory() as tmp:
        work = pathlib.Path(tmp)
        mask, edge = work / "mask.png", work / "edge.png"
        shoot(frame_page(True), PHONE_W, PHONE_H, mask)
        # Chrome's screenshot has no transparency, so the edge is keyed out of a flat colour.
        shoot(frame_page(False).replace("transparent", "#00ff00"), PHONE_W, PHONE_H, edge)
        parts = []

        def card(name: str, spec: tuple) -> None:
            seconds, title, sub = spec
            png, mp4 = work / f"{name}.png", work / f"{name}.mp4"
            shoot(card_page(title, sub), W, H, png)
            ffmpeg("-loop", "1", "-t", str(seconds), "-i", str(png), "-vf", fades(seconds), *ENCODE, str(mp4))
            parts.append(mp4)

        card("intro", INTRO)
        for name, start, seconds, title, sub in SCENES:
            png, mp4 = work / f"{name}.png", work / f"{name}.mp4"
            shoot(caption_page(title, sub), W, H, png)
            graph = (
                # The recorder stops writing when the screen stops changing: hold the last frame.
                f"[1:v]fps={FPS},scale={PHONE_W}:{PHONE_H}:flags=lanczos,tpad=stop_mode=clone:stop_duration=30,"
                f"trim=duration={seconds},setpts=PTS-STARTPTS,format=rgba[v];"
                f"[2:v]format=gray[m];[v][m]alphamerge[phone];"
                f"[3:v]colorkey=0x00ff00:0.35:0.1[edge];"
                f"[0:v][phone]overlay={PHONE_X}:{PHONE_Y}[a];[a][edge]overlay={PHONE_X}:{PHONE_Y},{fades(seconds)}[o]"
            )
            ffmpeg("-loop", "1", "-t", str(seconds), "-i", str(png),
                   "-ss", str(start), "-i", str(HERE / "raw/promo" / f"{name}.mp4"),
                   "-loop", "1", "-t", str(seconds), "-i", str(mask),
                   "-loop", "1", "-t", str(seconds), "-i", str(edge),
                   "-filter_complex", graph, "-map", "[o]", "-t", str(seconds), *ENCODE, str(mp4))
            parts.append(mp4)
        card("outro", OUTRO)

        listing = work / "parts.txt"
        listing.write_text("".join(f"file '{p}'\n" for p in parts))
        ffmpeg("-f", "concat", "-safe", "0", "-i", str(listing), "-c", "copy", "-movflags", "+faststart", str(out))
    print(out)


if __name__ == "__main__":
    main()
