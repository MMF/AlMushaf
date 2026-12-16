# -*- coding: utf-8 -*-
"""Surah, occasion and reciter pages. Called by build.py, which passes its own names in as `b`.

No Quran text or tafsir is written here. Both are copied from the app's own verified files, and the
build stops when a file does not match the checksum recorded for it.
"""
import gzip, hashlib, json, re, sqlite3
from reciters import R

SURAH = {}      # number -> dict of facts
AYAT = {}       # surah -> [text of each ayah, as the app shows it]
TAFSIR = {}     # surah -> [(first ayah, last ayah, html)]
PAGES = []      # (page, first ayah id, last ayah id)
IDS = {}        # ayah id -> (surah, ayah)
JUZ = {}        # juz -> (first ayah id, last ayah id)
# The source's titles, in the spelling people read and search for. Titles only: never the Quran text.
SPELLING = {'ابراهيم': 'إبراهيم', 'الانسان': 'الإنسان', 'الإنفطار': 'الانفطار', 'الإنشقاق': 'الانشقاق', 'سبإ': 'سبأ', 'النبإ': 'النبأ'}
TAFSIR_PACK = 'tafsir-16'  # at-Tafsir al-Muyassar, King Fahd Complex (LibraryRepository.kt)


def load(root):
    sources = open(root + 'content/SOURCES.md', encoding='utf-8').read()

    def checked(path):
        want = re.search(re.escape(path) + r'`: `([0-9a-f]{64})`', sources).group(1)
        got = hashlib.sha256(open(root + path, 'rb').read()).hexdigest()
        assert got == want, f'{path} does not match content/SOURCES.md'
        return sqlite3.connect(f'file:{root}{path}?mode=ro', uri=True)

    quran = checked('core/database/src/main/assets/content/quran.db')
    mushaf = checked('core/database/src/main/assets/content/mushaf-hafs_madinah_1422.db')
    PAGES.extend(mushaf.execute('select page, first_ayah_id, last_ayah_id from page order by page'))
    assert len(PAGES) == 604
    for n, ar, latin, en, place, count, basmala, first in quran.execute(
            'select id, name_ar, name_latin, name_en, place, ayah_count, has_basmala, first_ayah_id from surah order by id'):
        last = first + count - 1
        SURAH[n] = dict(n=n, ar=SPELLING.get(ar, ar), latin=latin.replace("'", '’'), en=en, madani=place == 1, count=count, basmala=bool(basmala),
                        pages=(page_of(first), page_of(last)),
                        juz=[j for (j,) in quran.execute('select distinct juz from ayah where surah=? order by juz', (n,))])
        AYAT[n] = []
    for i, s, a, text, juz in quran.execute('select id, surah, ayah, text_qpc, juz from ayah order by id'):
        AYAT[s].append(text)
        assert len(AYAT[s]) == a
        IDS[i] = (s, a)
        JUZ[juz] = (JUZ.get(juz, (i, i))[0], i)
    assert len(IDS) == 6236 and len(SURAH) == 114 and len(JUZ) == 30

    pins = json.load(open(root + 'core/data/src/main/assets/library/catalog.json'))['works'][TAFSIR_PACK]
    for n in SURAH:
        raw = gzip.decompress(open(f'{root}downloads/library/v1/{TAFSIR_PACK}/{n:03d}.json.gz', 'rb').read())
        file_bytes = open(f'{root}downloads/library/v1/{TAFSIR_PACK}/{n:03d}.json.gz', 'rb').read()
        assert pins[n - 1] in (hashlib.sha256(raw).hexdigest(), hashlib.sha256(file_bytes).hexdigest()), f'tafsir {n}'
        have = {int(t['verse_key'].split(':')[1]): clean(t['text']) for t in json.loads(raw)['tafsirs']}
        have = {a: t for a, t in have.items() if t}
        starts = sorted(have)
        assert starts[0] == 1
        # An ayah without its own entry is explained together with the one before it, as in the app.
        TAFSIR[n] = [(a, (starts + [SURAH[n]['count'] + 1])[i + 1] - 1, have[a]) for i, a in enumerate(starts)]


def clean(s):
    """Takes the source's colour tags off, like TextCleaner.kt. The wording is not touched."""
    return re.sub(r'[ \t ]+', ' ', re.sub(r'<[^>]+>', '', s)).strip()


def page_of(ayah_id):
    return next(p for p, a, z in PAGES if a <= ayah_id <= z)


def basmala():
    """The first ayah of al-Fatihah, without its number."""
    return re.sub('[  ][٠-٩]+$', '', AYAT[1][0])


def ad(x):
    return str(x).translate(str.maketrans('0123456789', '٠١٢٣٤٥٦٧٨٩'))


def build(b):
    e, T, SITE, PLAY, ICON, wr, head, bar, foot, UPDATED = (b[k] for k in ('e', 'T', 'SITE', 'PLAY', 'ICON', 'wr', 'head', 'bar', 'foot', 'UPDATED'))
    load(b['ROOT'])
    pairs = []

    def num(l, x):
        return ad(x) if l == 'ar' else str(x)

    def path(l, p):
        return ('/' if l == 'ar' else '/en/') + p

    def other(l):
        return 'en' if l == 'ar' else 'ar'

    def span(l, a, z):
        return num(l, a) if a == z else f'{num(l, a)}–{num(l, z)}'

    def name(l, n):
        return SURAH[n]['ar'] if l == 'ar' else SURAH[n]['latin']

    def app():
        return {'@type': 'SoftwareApplication', '@id': SITE + '/#app', 'name': 'المصحف', 'alternateName': 'AlMushaf',
                'operatingSystem': 'Android', 'applicationCategory': 'ReferenceApplication', 'downloadUrl': PLAY,
                'offers': {'@type': 'Offer', 'price': '0', 'priceCurrency': 'USD'}}

    def ld(l, p, title, desc, crumbs, extra=None, qa=None):
        u = SITE + path(l, p)
        page = {'@type': 'WebPage', '@id': u + '#page', 'url': u, 'name': title, 'description': desc, 'inLanguage': l,
                'isPartOf': {'@id': SITE + '/#website'}, 'dateModified': UPDATED}
        page.update(extra or {})
        graph = [page, {'@type': 'BreadcrumbList', 'itemListElement': [
            {'@type': 'ListItem', 'position': i, 'name': n, 'item': SITE + path(l, q)} for i, (n, q) in enumerate(crumbs, 1)]}]
        if qa:
            graph.append({'@type': 'FAQPage', '@id': u + '#questions', 'inLanguage': l, 'mainEntity': [
                {'@type': 'Question', 'name': q, 'acceptedAnswer': {'@type': 'Answer', 'text': a}} for q, a in qa]})
        return {'@context': 'https://schema.org', '@graph': graph}

    def page(l, p, title, desc, crumbs, body, extra=None, qa=None, quran=False):
        t = T[l]
        ot = path(other(l), p)
        out = head(t, l, title, desc, path(l, p), ot, None, ld(l, p, title, desc, crumbs, extra, qa))
        if quran:  # the Quran font is what this page paints first
            out = out.replace('<link rel="preload" href="/assets/fonts/text-400.woff2"', '<link rel="preload" href="/assets/fonts/hafs.woff2"')
        trail = ' <span aria-hidden="true">/</span> '.join(
            f'<a href="{path(l, q)}">{e(n)}</a>' if i < len(crumbs) - 1 else e(n) for i, (n, q) in enumerate(crumbs))
        out += bar(t, ot, False) + f'<main id="main">\n<div class="wrap sheetless">\n<p class="crumb">{trail}</p>\n{body}\n</div>\n{closing(l)}</main>\n' + foot(t, ot)
        wr(path(l, p)[1:] + 'index.html', out)
        if l == 'ar':
            pairs.append(p)

    def closing(l):
        t = T[l]
        return f'''<section class="close"><div class="wrap">
    <div>
      <h2>{t['ch']}</h2>
      <div class="act"><a class="get" href="{PLAY}">{ICON}{t['get']}</a><span class="terms">{t['terms']}</span></div>
    </div>
    <div class="qr"><img src="/assets/img/play-qr.svg" width="136" height="136" alt="{t['qa_alt']}" loading="lazy"><p>{t['qr']}</p></div>
</div></section>
'''

    def facts(rows):
        return '<dl class="strip">' + ''.join(f'<div><dt>{e(a)}</dt><dd>{e(d)}</dd></div>' for a, d in rows) + '</dl>'

    def table(cols, rows, cls=''):
        return f'<div class="table"><table{cls}>\n  <thead><tr>' + ''.join(f'<th scope="col">{e(c)}</th>' for c in cols) + '</tr></thead>\n  <tbody>' + ''.join(
            '\n  <tr>' + f'<th scope="row">{r[0]}</th>' + ''.join(f'<td>{c}</td>' for c in r[1:]) + '</tr>' for r in rows) + '\n  </tbody>\n</table></div>'

    def faq(l, qa):
        return f'<h2>{"أسئلة شائعة" if l == "ar" else "Questions"}</h2>\n' + '\n'.join(f'<h3>{e(q)}</h3>\n<p>{e(a)}</p>' for q, a in qa)

    def buttons(l, n=None):
        ar = l == 'ar'
        s = '' if n is None else (f' سورة {SURAH[n]["ar"]}' if ar else f' Surah {SURAH[n]["latin"]}')
        read, listen = ('اقرأها في التطبيق', 'استمع إليها') if ar else ('Read it in the app', 'Listen')
        hint = 'في تطبيق المصحف على Google Play' if ar else 'in AlMushaf on Google Play'
        return f'<p class="act"><a class="get" href="{PLAY}" aria-label="{read}:{s} {hint}">{read}</a><a class="get line" href="{PLAY}" aria-label="{listen}:{s} {hint}">{listen}</a></p>'

    # ---- surahs ------------------------------------------------------------------------------
    home = {'ar': ('المصحف', ''), 'en': ('AlMushaf', '')}
    surahs = {'ar': ('سور القرآن الكريم', 'surah/'), 'en': ('Surahs of the Quran', 'surah/')}
    occasion = {18: 'surah-al-kahf-friday/', 67: 'surah-al-mulk-before-sleep/'}
    credit = {
        'ar': 'نص القرآن الكريم برواية حفص عن عاصم بالرسم العثماني وبخط مجمع الملك فهد لطباعة المصحف الشريف، من <a href="https://quran.com">Quran.com</a>، ومُطابَق آيةً آية على نص <a href="https://tanzil.net">مشروع تنزيل</a>. التفسير: «التفسير الميسر»، مجمع الملك فهد لطباعة المصحف الشريف، من Quran.com. الأجزاء والصفحات بحسب مصحف المدينة النبوية.',
        'en': 'Quran text in the reading of Hafs from Asim, in the Uthmani script and font of the King Fahd Complex, from <a href="https://quran.com">Quran.com</a>, checked ayah by ayah against the <a href="https://tanzil.net">Tanzil Project</a> text. Tafsir: at-Tafsir al-Muyassar, King Fahd Complex for the Printing of the Holy Quran, from Quran.com. Juz and page numbers follow the Madinah Mushaf.'}

    def place(l, s):
        return (('مدنية' if s['madani'] else 'مكية') if l == 'ar' else ('Madani' if s['madani'] else 'Makki'))

    def surah_page(l, n):
        ar, s = l == 'ar', SURAH[n]
        p = f'surah/{n}/'
        pg, jz = span(l, *s['pages']), span(l, s['juz'][0], s['juz'][-1])
        if ar:
            title = f'سورة {s["ar"]} مكتوبة كاملة | المصحف'
            desc = f'سورة {s["ar"]} مكتوبة كاملة بالرسم العثماني مع التفسير الميسر لكل آية. سورة {place(l, s)}، عدد آياتها {ad(s["count"])}، في الجزء {jz}، صفحة {pg} من مصحف المدينة.'
            h1 = f'سورة {s["ar"]}'
            rows = [('النزول', place(l, s)), ('عدد الآيات', ad(s['count'])), ('الجزء', jz), ('الصفحة', pg), ('ترتيبها في المصحف', ad(n))]
        else:
            title = f'Surah {s["latin"]} in Arabic, full text | AlMushaf'
            desc = f'Read Surah {s["latin"]} ({s["en"]}) in full in Uthmani Arabic, with at-Tafsir al-Muyassar for each ayah. {place(l, s)}, {s["count"]} ayat, juz {jz}, page {pg} of the Madinah Mushaf.'
            h1 = f'Surah {s["latin"]}'
            rows = [('Meaning', s['en']), ('Revealed', place(l, s)), ('Ayat', str(s['count'])), ('Juz', jz), ('Page', pg), ('Number', str(n))]
        groups = {z: (a, z, text) for a, z, text in TAFSIR[n]}
        out = []
        for i, text in enumerate(AYAT[n], 1):
            block = f'<div class="ayah" id="a{i}"><p class="q" lang="ar" dir="rtl">{text} </p>'
            if i in groups:
                a, z, tafsir = groups[i]
                label = (f'تفسير الآية {ad(z)}' if a == z else f'تفسير الآيتين {ad(a)} و{ad(z)}' if z == a + 1 else f'تفسير الآيات {span(l, a, z)}') if ar else (f'Tafsir, ayah {z}' if a == z else f'Tafsir, ayat {a}–{z}')
                attr = '' if ar else ' lang="ar" dir="rtl"'
                block += f'<details><summary>{label}</summary><p{attr}>{e(tafsir, False)}</p></details>'
            out.append(block + '</div>')
        nav = ''
        for k, cls, word in ((n - 1, 'prev', 'السورة السابقة' if ar else 'Previous surah'), (n + 1, 'next', 'السورة التالية' if ar else 'Next surah')):
            if k in SURAH:
                nav += f'<a class="{cls}" rel="{cls}" href="{path(l, f"surah/{k}/")}"><span>{word}</span><strong>{e(("سورة " if ar else "Surah ") + name(l, k))}</strong></a>'
        more = ''
        if n in occasion:
            word = {18: ('سورة الكهف يوم الجمعة: خطة للقراءة والتذكير', 'Surah Al-Kahf on Friday: a reading plan and reminder'), 67: ('سورة الملك قبل النوم: خطة للقراءة والاستماع', 'Surah Al-Mulk before sleep: a plan to read or listen')}[n][0 if ar else 1]
            more = f'<p class="also"><a href="{path(l, occasion[n])}">{word}</a></p>'
        views = ('طريقة العرض', 'مع التفسير', 'النص متصلًا') if ar else ('View', 'With tafsir', 'Continuous text')
        note = '' if ar else '<p class="lead">The tafsir is in Arabic. Open it under any ayah.</p>'
        body = f'''<h1>{e(h1)}{' <span class="vh">مكتوبة كاملة</span>' if ar else ''}</h1>
{facts(rows)}
{note}{buttons(l, n)}
<article class="surah">
<fieldset class="views"><legend class="vh">{views[0]}</legend><label><input type="radio" name="view" id="v-tafsir" checked>{views[1]}</label><label><input type="radio" name="view" id="v-text">{views[2]}</label></fieldset>
{f'<p class="q basmala" lang="ar" dir="rtl">{basmala()}</p>' if s['basmala'] else ''}
<div class="ayat">
{chr(10).join(out)}
</div>
</article>
{buttons(l, n)}
{more}
<nav class="turn" aria-label="{'السورة السابقة والتالية' if ar else 'Previous and next surah'}">{nav}</nav>
<p class="credit">{credit[l]}</p>'''
        page(l, p, title, desc, [home[l], surahs[l], (h1, p)], body, quran=True,
             extra={'about': {'@type': 'CreativeWork', 'name': h1, 'isPartOf': {'@type': 'Book', 'name': 'القرآن الكريم' if ar else 'The Quran'}, 'position': n},
                    'citation': ['https://tanzil.net', 'https://quran.com']})

    def surah_index(l):
        ar = l == 'ar'
        title = 'سور القرآن الكريم مكتوبة كاملة: ١١٤ سورة | المصحف' if ar else 'All 114 surahs of the Quran in Arabic | AlMushaf'
        desc = ('فهرس سور القرآن الكريم مكتوبة كاملة بالرسم العثماني مع التفسير الميسر: عدد آيات كل سورة، وهل هي مكية أم مدنية، ورقم صفحتها في مصحف المدينة.' if ar else
                'Every surah of the Quran in full Uthmani Arabic text with at-Tafsir al-Muyassar: number of ayat, Makki or Madani, and page in the Madinah Mushaf.')
        items = ''.join(
            f'\n<li><a href="{path(l, f"surah/{n}/")}"><b>{num(l, n)}</b><span><strong>{e(("سورة " if ar else "") + name(l, n))}</strong>'
            f'<small>{place(l, s)}{"، آياتها " if ar else ", "}{num(l, s["count"])}{"، صفحة " if ar else " ayat, page "}{num(l, s["pages"][0])}</small></span></a></li>'
            for n, s in SURAH.items())
        body = f'''<h1>{surahs[l][0]}</h1>
<p class="lead">{'كل سورة مكتوبة كاملة بالرسم العثماني، ومع كل آية تفسيرها من «التفسير الميسر».' if ar else 'Every surah in full in the Uthmani script, with at-Tafsir al-Muyassar (in Arabic) for each ayah.'}</p>
<ol class="index">{items}
</ol>
<p class="credit">{credit[l]}</p>'''
        page(l, 'surah/', title, desc, [home[l], surahs[l]], body, extra={'@type': 'CollectionPage'})

    for l in T:
        surah_index(l)
        for n in SURAH:
            surah_page(l, n)

    # ---- Ramadan khatmah ---------------------------------------------------------------------
    def where(l, i):
        s, a = IDS[i]
        return f'<a href="{path(l, f"surah/{s}/")}#a{a}">{e(name(l, s))} {num(l, a)}</a>'

    def portions(l, times):
        rows = []
        for day in range(1, 31):
            first = (day - 1) * times
            js = [(first + k) % 30 + 1 for k in range(times)]
            a, z = JUZ[js[0]][0], JUZ[js[-1]][1]
            rows.append([num(l, day), span(l, js[0], js[-1]), span(l, page_of(a), page_of(z)), where(l, a), where(l, z), '<i class="box"></i>'])
        return rows

    for l in T:
        ar = l == 'ar'
        p = 'ramadan-khatmah/'
        h1 = 'جدول ختم القرآن في رمضان' if ar else 'Ramadan Quran khatmah planner'
        title = 'جدول ختم القرآن في رمضان للطباعة: ختمة وختمتان وثلاث' if ar else 'Ramadan khatmah planner: 1, 2 or 3 khatmahs, printable'
        desc = ('جدول يومي لختم القرآن في رمضان مرة أو مرتين أو ثلاثًا: الجزء والصفحات وبداية كل ورد ونهايته في مصحف المدينة، جاهز للطباعة.' if ar else
                'Daily tables to finish the Quran once, twice or three times in Ramadan: juz, pages and the first and last ayah of each portion. Ready to print.')
        lead = ('اختر عدد الختمات، واعرف ورد كل يوم من مصحف المدينة: الجزء والصفحات، ومن أين تبدأ وأين تقف.' if ar else
                'Choose how many times to finish the Quran and see each day’s portion in the Madinah Mushaf: the juz, the pages, where to start and where to stop.')
        opts = ('ختمة واحدة', 'ختمتان', 'ثلاث ختمات') if ar else ('One khatmah', 'Two khatmahs', 'Three khatmahs')
        daily = (('جزء كل يوم: نحو ٢٠ صفحة، أو ٤ صفحات بعد كل صلاة.', 'جزآن كل يوم: نحو ٤٠ صفحة، أو ٨ صفحات بعد كل صلاة.', 'ثلاثة أجزاء كل يوم: نحو ٦٠ صفحة، أو ١٢ صفحة بعد كل صلاة.') if ar else
                 ('One juz a day: about 20 pages, or 4 after each prayer.', 'Two juz a day: about 40 pages, or 8 after each prayer.', 'Three juz a day: about 60 pages, or 12 after each prayer.'))
        cols = ('اليوم', 'الجزء', 'الصفحات', 'من', 'إلى', 'تم') if ar else ('Day', 'Juz', 'Pages', 'From', 'To', 'Done')
        tables = ''.join(f'<section class="plan" id="plan-{k}"><h2>{opts[k - 1]}</h2>\n<p>{daily[k - 1]}</p>\n{table(cols, portions(l, k))}</section>\n' for k in (1, 2, 3))
        picks = ''.join(f'<label><input type="radio" name="plan" id="k{k}"{" checked" if k == 1 else ""}>{opts[k - 1]}</label>' for k in (1, 2, 3))
        qa = ([('كم صفحة أقرأ يوميًا لأختم القرآن في رمضان؟', 'نحو ٢٠ صفحة، وهي جزء واحد، أي ٤ صفحات بعد كل صلاة من الصلوات الخمس.'),
               ('ماذا أفعل إن كان رمضان ٢٩ يومًا؟', 'اجمع ورد اليومين الأخيرين، أو زد صفحة واحدة على وردك كل يوم فتنتهي قبل آخر الشهر.'),
               ('متى يبدأ رمضان ١٤٤٨؟', 'يوافق أول رمضان ١٤٤٨ يوم الاثنين ٨ فبراير ٢٠٢٧ بحسب تقويم أم القرى، وهو فيه ٢٩ يومًا. والمعتمد في بلدك هو إعلان الرؤية.'),
               ('كيف أطبع الجدول؟', 'اختر عدد الختمات ثم اطبع الصفحة من المتصفح، فيُطبع الجدول الذي اخترته وحده.')] if ar else
              [('How many pages a day to finish the Quran in Ramadan?', 'About 20 pages, which is one juz, or 4 pages after each of the five prayers.'),
               ('What if Ramadan has 29 days?', 'Read the last two portions together, or add one page to each day and finish before the month ends.'),
               ('When does Ramadan 1448 begin?', 'By the Umm al-Qura calendar, 1 Ramadan 1448 falls on Monday 8 February 2027 and the month has 29 days. Follow the announcement of the moon sighting where you live.'),
               ('How do I print the table?', 'Choose the number of khatmahs, then print the page from your browser. Only the table you chose is printed.')])
        app_text = ('في تطبيق المصحف خطة جاهزة لرمضان: ختمة أو ختمتان أو الوتيرة التي تختارها. يعرض لك ورد اليوم، ويذكّرك في الوقت الذي تحدده، ويمكنك أن تقدّم بداية الشهر أو تؤخّرها يومًا بحسب الرؤية.' if ar else
                    'AlMushaf has a ready-made Ramadan plan: one khatmah, two, or a pace you choose. It shows each day’s portion, reminds you at the time you set, and lets you move the start of the month a day earlier or later to match the moon sighting.')
        body = f'''<h1>{h1}</h1>
<p class="lead noprint">{lead}</p>
<fieldset class="views noprint"><legend class="vh">{'عدد الختمات' if ar else 'Number of khatmahs'}</legend>{picks}</fieldset>
{tables}<p class="small">{'الأجزاء والصفحات بحسب مصحف المدينة النبوية (٦٠٤ صفحات). تبدأ بعض الأجزاء في وسط الصفحة، فتظهر الصفحة في وردين.' if ar else 'Juz and pages follow the Madinah Mushaf (604 pages). A few juz begin in the middle of a page, so that page appears in two portions.'}</p>
<div class="noprint">
<h2>{'الخطة في تطبيق المصحف' if ar else 'The plan in the app'}</h2>
<p>{app_text}</p>
<p class="act"><a class="get" href="{PLAY}">{ICON}{T[l]['get']}</a></p>
{faq(l, qa)}
<p class="also"><a href="{path(l, 'khatmah/')}">{'جدول ختم القرآن في أي مدة، من أسبوع إلى سنة' if ar else 'Khatmah tables for any length of time, from a week to a year'}</a></p>
</div>'''
        page(l, p, title, desc, [home[l], (h1, p)], body, qa=qa)

    # ---- al-Kahf on Friday, al-Mulk before sleep ---------------------------------------------
    def sittings(l, n, parts):
        """Splits a surah at page ends, as evenly as its pages allow."""
        s = SURAH[n]
        p0, p1 = s['pages']
        total = p1 - p0 + 1
        rows, start = [], p0
        ids = [i for i, (x, _) in IDS.items() if x == n]
        for k in range(parts):
            end = p0 + round(total * (k + 1) / parts) - 1
            a = max(PAGES[start - 1][1], ids[0])
            z = min(PAGES[end - 1][2], ids[-1])
            rows.append([num(l, k + 1), span(l, start, end), where(l, a), where(l, z)])
            start = end + 1
        return rows

    texts = {
        18: {'ar': dict(h1='سورة الكهف يوم الجمعة', title='سورة الكهف يوم الجمعة: مكتوبة كاملة مع تذكير | المصحف',
                        desc='اقرأ سورة الكهف يوم الجمعة كاملة، أو قسّمها على اليوم: عدد صفحاتها وآياتها وجدول لقراءتها في جلستين أو أربع، مع تذكير كل جمعة.',
                        lead='سورة الكهف ١١٠ آيات في ١٢ صفحة من مصحف المدينة. اقرأها مرة واحدة، أو قسّمها على ساعات الجمعة.',
                        read='اقرأ سورة الكهف مكتوبة كاملة', split='كيف تقسّم سورة الكهف على اليوم؟', parts=[(2, 'في جلستين'), (4, 'في أربع جلسات')],
                        app='في تطبيق المصحف', steps=['افتح «خطط جاهزة» وابدأ خطة «سورة الكهف يوم الجمعة».', 'اختر وقت التذكير، ويمكنك إضافة أكثر من وقت.', 'اضغط على التذكير لتفتح السورة، ثم اقرأها أو استمع إليها.', 'يسجّل التطبيق الأسابيع التي أتممتها.'],
                        qa=[('كم عدد صفحات سورة الكهف؟', '١٢ صفحة في مصحف المدينة، من الصفحة ٢٩٣ إلى ٣٠٤.'), ('كم آية في سورة الكهف؟', '١١٠ آيات، وهي سورة مكية في الجزأين ١٥ و١٦.'), ('هل يمكنني الاستماع إليها بدلًا من القراءة؟', 'نعم، تتيح لك الخطة في التطبيق أن تقرأ السورة أو تستمع إليها بصوت القارئ الذي تختاره.')]),
             'en': dict(h1='Surah Al-Kahf on Friday', title='Surah Al-Kahf on Friday: full text and reminder | AlMushaf',
                        desc='Read Surah Al-Kahf on Friday in one sitting or spread it over the day: pages, ayat and tables for two or four sittings, with a reminder every Friday.',
                        lead='Surah Al-Kahf has 110 ayat on 12 pages of the Madinah Mushaf. Read it in one go, or spread it over your Friday.',
                        read='Read Surah Al-Kahf in full', split='How to divide Surah Al-Kahf over the day', parts=[(2, 'In two sittings'), (4, 'In four sittings')],
                        app='In the app', steps=['Open “Ready-made plans” and start “Surah al-Kahf on Friday”.', 'Choose a time for the reminder. You can add more than one.', 'Tap the reminder to open the surah, then read it or listen to it.', 'The app keeps a record of the weeks you completed.'],
                        qa=[('How many pages is Surah Al-Kahf?', '12 pages in the Madinah Mushaf, from page 293 to 304.'), ('How many ayat are in Surah Al-Kahf?', '110. It is a Makki surah in juz 15 and 16.'), ('Can I listen to it instead of reading?', 'Yes. The plan in the app lets you read the surah or listen to it by the reciter you choose.')])},
        67: {'ar': dict(h1='سورة الملك قبل النوم', title='سورة الملك قبل النوم: مكتوبة كاملة مع تذكير | المصحف',
                        desc='اقرأ سورة الملك قبل النوم أو استمع إليها: ٣٠ آية في ٣ صفحات، مع تذكير كل ليلة وشاشة خافتة وتلاوة تتوقف عند نهاية السورة.',
                        lead='سورة الملك ٣٠ آية في ٣ صفحات من مصحف المدينة. اجعلها في وقت ثابت كل ليلة، قراءةً أو استماعًا.',
                        read='اقرأ سورة الملك مكتوبة كاملة', split='صفحات سورة الملك', parts=[(3, '')],
                        app='في تطبيق المصحف', steps=['افتح «خطط جاهزة» وابدأ خطة «سورة الملك قبل النوم».', 'اختر وقت التذكير كل ليلة.', 'اقرأ السورة والشاشة خافتة، أو استمع إليها.', 'تتوقف التلاوة وحدها عند نهاية السورة.'],
                        qa=[('كم آية في سورة الملك؟', '٣٠ آية، وهي سورة مكية في أول الجزء ٢٩.'), ('كم صفحة سورة الملك؟', '٣ صفحات في مصحف المدينة، من الصفحة ٥٦٢ إلى ٥٦٤.'), ('هل تتوقف التلاوة بعد انتهاء السورة؟', 'نعم، تتوقف في هذه الخطة عند نهاية السورة.')]),
             'en': dict(h1='Surah Al-Mulk before sleep', title='Surah Al-Mulk before sleep: full text, reminder | AlMushaf',
                        desc='Read or listen to Surah Al-Mulk before sleep: 30 ayat on 3 pages, with a nightly reminder, a dimmed screen and a recitation that stops at the end.',
                        lead='Surah Al-Mulk has 30 ayat on 3 pages of the Madinah Mushaf. Give it a fixed time each night, to read or to listen.',
                        read='Read Surah Al-Mulk in full', split='The pages of Surah Al-Mulk', parts=[(3, '')],
                        app='In the app', steps=['Open “Ready-made plans” and start “Surah al-Mulk before sleep”.', 'Choose a time for the nightly reminder.', 'Read the surah with a dimmed screen, or listen to it.', 'The recitation stops by itself at the end of the surah.'],
                        qa=[('How many ayat are in Surah Al-Mulk?', '30. It is a Makki surah at the start of juz 29.'), ('How many pages is Surah Al-Mulk?', '3 pages in the Madinah Mushaf, from page 562 to 564.'), ('Does the recitation stop after the surah?', 'Yes. In this plan it stops at the end of the surah.')])}}
    # The numbers written in the sentences above, checked against the data.
    assert SURAH[18]['pages'] == (293, 304) and SURAH[18]['count'] == 110 and SURAH[18]['juz'] == [15, 16] and not SURAH[18]['madani']
    assert SURAH[67]['pages'] == (562, 564) and SURAH[67]['count'] == 30 and SURAH[67]['juz'] == [29] and not SURAH[67]['madani']
    for n, both in texts.items():
        for l, x in both.items():
            ar = l == 'ar'
            cols = ('الجلسة' if n == 18 else 'الصفحة', 'الصفحات' if n == 18 else 'رقمها', 'من', 'إلى') if ar else ('Sitting' if n == 18 else 'Page', 'Pages' if n == 18 else 'Number', 'From', 'To')
            tables = ''.join((f'<h3>{w}</h3>\n' if w else '') + table(cols, sittings(l, n, k)) for k, w in x['parts'])
            body = f'''<h1>{x['h1']}</h1>
<p class="lead">{x['lead']}</p>
<p class="act"><a class="get" href="{path(l, f'surah/{n}/')}">{x['read']}</a></p>
<h2>{x['split']}</h2>
{tables}
<h2>{x['app']}</h2>
<ol>{''.join(f'<li>{i}</li>' for i in x['steps'])}</ol>
<p class="act"><a class="get" href="{PLAY}">{ICON}{T[l]['get']}</a></p>
{faq(l, x['qa'])}'''
            page(l, occasion[n], x['title'], x['desc'], [home[l], (x['h1'], occasion[n])], body, qa=x['qa'])

    # ---- reciters ----------------------------------------------------------------------------
    shown = {l: dict(b['styles'](l)) for l in T}
    order = []
    for r in b['rec']:
        if r['nameEn'] not in order:
            order.append(r['nameEn'])
    assert set(order) == set(R), set(order) ^ set(R)
    links = {l: dict(zip(b['names'](l), (R[k][0] for k in order))) for l in T}
    crumb = {'ar': ('القرّاء', 'reciters/'), 'en': ('Reciters', 'reciters/')}
    for l in T:
        ar = l == 'ar'
        for who, slug in links[l].items():
            key = next(k for k in order if R[k][0] == slug)
            bio, src, url = R[key][1 if ar else 2]
            if ar:
                bio = ad(bio)
            p = f'reciters/{slug}/'
            style = shown[l][who]
            title = f'القارئ {who}: استمع إلى القرآن بصوته | المصحف' if ar else f'{who}: Quran recitation | AlMushaf'
            desc = (f'استمع إلى القرآن الكريم كاملًا بصوت القارئ {who} في تطبيق المصحف، برواية حفص عن عاصم ({style})، وحمّل التلاوة للاستماع دون إنترنت.' if ar else
                    f'Listen to the complete Quran recited by {who} in AlMushaf, in Hafs from Asim ({style.lower()}), and download it to listen offline.')
            kahf = path(l, 'surah/18/')
            body = f'''<h1>{e(who)}</h1>
<p class="lead">{e(bio, False)}</p>
<p class="small">{'المصدر' if ar else 'Source'}: <a href="{e(url)}" rel="nofollow">{e(src)}</a></p>
{facts([('التلاوة في التطبيق' if ar else 'Recitation in the app', style), ('الرواية' if ar else 'Reading', 'حفص عن عاصم' if ar else 'Hafs from Asim'), ('السور' if ar else 'Surahs', num(l, 114))])}
<p class="act"><a class="get" href="{PLAY}">{'استمع في التطبيق' if ar else 'Listen in the app'}</a></p>
<h2>{f'الاستماع إلى {e(who)} في تطبيق المصحف' if ar else f'Listening to {e(who)} in AlMushaf'}</h2>
<ul>{''.join(f'<li>{i}</li>' for i in (['الصفحة تتابع القارئ، والآية المتلوّة مظلّلة.', 'حمّل سورة أو جزءًا أو المصحف كاملًا، واستمع دون اتصال.', 'كرّر الآية للحفظ، أو اترك وقفة بعدها لتردّدها.', 'اضبط السرعة ومؤقّت النوم، أو استخدم وضع السيارة.'] if ar else ['The page follows the reciter and marks the ayah being recited.', 'Download a surah, a juz or the whole Quran and listen offline.', 'Repeat an ayah to memorise it, or leave a pause to recite it back.', 'Set the speed and a sleep timer, or use car mode.']))}</ul>
<p>{f'لا توجد تلاوات على هذا الموقع؛ الاستماع داخل التطبيق. ويمكنك هنا <a href="{path(l, "surah/")}">قراءة السور مكتوبة كاملة</a>.' if ar else f'There is no audio on this site; you listen in the app. Here you can <a href="{path(l, "surah/")}">read every surah in full</a>.'}</p>
<h2>{'قرّاء آخرون' if ar else 'Other reciters'}</h2>
<ul class="names small-names">{' '.join(f'<li><a href="{path(l, f"reciters/{s}/")}">{e(w)}</a></li>' for w, s in links[l].items() if s != slug)}</ul>'''
            page(l, p, title, desc, [home[l], crumb[l], (who, p)], body,
                 extra={'@type': 'ProfilePage', 'mainEntity': {'@type': 'Person', 'name': who, 'description': bio, 'sameAs': url}})
    return pairs, links
