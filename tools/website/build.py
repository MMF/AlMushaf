"""Writes the HTML, plain-text copies, sitemap, robots, llms.txt, _headers and _redirects of website/.

The home page text is in T below, the topic pages in guides.py, the surah, occasion and reciter pages in
quran_pages.py and reciters.py, the privacy text in store_listing/, the Play rating in rating.json.
Run: python3 tools/website/build.py
"""
import json,re,html,os,sys
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from guides import G,H
import quran_pages
SITE='https://almushaf-app.mfouad.dev'; PLAY='https://play.google.com/store/apps/details?id=com.Quran.Tajweed'; MAIL='almushaf.app@gmail.com'; REPO='https://github.com/MMF/AlMushaf'
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))+'/'; W=ROOT+'website/'
UPDATED='2026-12-16'  # change when the text changes: it goes into sitemap.xml
ICON='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3v12m-5-5 5 5 5-5M5 20h14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>'
T={
'ar':dict(dir='rtl',path='/',other='/en/',oname='English',olang='en',priv='/privacy/',name='المصحف',locale='ar_AR',
 title='المصحف: تطبيق القرآن الكريم لأندرويد بلا إعلانات',
 desc='اقرأ مصحف المدينة صفحةً بصفحة كما طُبع، واستمع إلى ١٨ قارئًا، وافتح التفسير ومعاني الكلمات، وتابع ختمتك ووردك. تطبيق مجاني لأندرويد، بلا إعلانات ولا حسابات.',
 skip='انتقل إلى المحتوى',nav=[('read','القراءة'),('listen','الاستماع'),('understand','الفهم'),('keep','المداومة'),('questions','أسئلة')],navl='أقسام الصفحة',
 get='التثبيت من Google Play',gets='تثبيت',h1='مصحف المدينة، صفحةً بصفحة',
 lead='اقرأ القرآن الكريم على هاتفك كما تعرفه في المصحف المطبوع، واستمع إليه، وافهمه، وداوم على وردك.',terms='مجاني، بلا إعلانات، لأندرويد',
 a_home='الشاشة الرئيسية لتطبيق المصحف: متابعة القراءة من سورة البقرة، وورد اليوم، والختمة',a_reader='صفحة من مصحف المدينة في سورة البقرة كما تظهر في التطبيق',
 ph='اختر لون ورقتك',pl='٦٠٤ صفحات برواية حفص عن عاصم، سطرًا بسطر بخطوط مجمع الملك فهد. الصفحة وحدها أمامك، وما سواها يختفي وأنت تقرأ.',
 leg='لون الصفحة',sw=['أبيض','كريمي','بني فاتح','أخضر','أزرق','داكن','أسود'],a_page='الصفحة الثالثة من مصحف المدينة، سورة البقرة',
 read=[('يعيدك إلى موضعك','لمسة واحدة تفتح الصفحة التي توقفت عندها.'),('صفحةً أو آيةً آية','اعرض الصفحة كما طُبعت، أو الآيات متتابعة بالحجم الذي يريحك.'),('علامات وملاحظات','علامات بألوان ومجلدات، وتظليل، وملاحظات على الآيات.'),('شارك آية','نصًّا أو صورة.')],
 lh='استمع والصفحة تتابع القارئ',ll='تُظلَّل الآية وهي تُتلى، وتنقلب الصفحة مع القارئ. كرّر آية لتحفظها، أو اترك وقفة بعدها لتردّدها.',a_player='مشغّل التلاوة: سورة يس بصوت محمد صديق المنشاوي',
 listen=[('حمّل واستمع دون اتصال','سورةً سورة، أو المصحف كاملًا.'),('سرعة ومؤقّت نوم','اضبط سرعة التلاوة، ودعها تتوقف وحدها.')],rl='القرّاء',
 uh='المس الكلمة لتفهمها',ul='معناها وجذرها وصيغتها وأين وردت في القرآن، ثم افتح تفسير الآية دون أن تغادر الصفحة.',a_search='نتائج البحث عن كلمة الصابرين في القرآن: وردت في ١٤ آية',
 under=[('ستة تفاسير عربية','الميسّر، والسعدي، وابن كثير، والطبري، والقرطبي، والبغوي.'),('بحث بالكلمة أو الجذر','أو بالعبارة، أو برقم الآية.'),('ألوان التجويد','مع درس لكل حكم وأمثلة من القرآن.'),('ترجمات بالإنجليزية','لمعاني القرآن الكريم.')],
 kh='ورد صغير كل يوم، وختمة تكتمل',kl='حدّد المدة التي تريد أن تختم فيها، ويصلك نصيب كل يوم.',a_stats='إحصاءات القراءة: ١٤ دقيقة اليوم و٧ أيام متتالية',
 keep=[('خطط جاهزة','الكهف يوم الجمعة، والملك قبل النوم، وآية الكرسي والمعوذات، وختمة رمضان.'),('مراجعة الحفظ','يذكّرك بما حفظت على فترات متباعدة.'),('إحصاءات وهدف يومي','كم قرأت اليوم، وكم يومًا داومت.'),('تنبيهات','في الأوقات التي تختارها أنت.')],
 dh='على الهاتف واللوحي وفي السيارة',a_tab='صفحتان متقابلتان من المصحف على جهاز لوحي',
 dev=[('الجهاز اللوحي','صفحتان متقابلتان كالمصحف المفتوح.'),('السيارة','أزرار كبيرة في وضع السيارة، ودعم Android Auto.'),('التلفاز','بث التلاوة إلى الأجهزة التي تدعم Google Cast.'),('الشاشة الرئيسية','أدوات لمتابعة القراءة، والورد، وآية اليوم، والتاريخ الهجري.')],
 vh='لا إعلانات، ولا حسابات، ولا نجمع عنك شيئًا',vp='علاماتك وملاحظاتك وختماتك تبقى على جهازك. يستخدم التطبيق الإنترنت فقط لتنزيل ما تطلبه من صفحات وتلاوات وتفاسير.',vl='اقرأ سياسة الخصوصية',
 qh='أسئلة شائعة',
 qa=[('هل التطبيق مجاني؟','نعم، مجاني بالكامل، بلا إعلانات ولا مشتريات داخل التطبيق ولا اشتراك.'),
 ('أي مصحف يعرض؟','مصحف المدينة النبوية برواية حفص عن عاصم، في ٦٠٤ صفحات، بخطوط مجمع الملك فهد لطباعة المصحف الشريف.'),
 ('هل يعمل دون اتصال بالإنترنت؟','نعم. الجزء الأول موجود في التطبيق، وتنزّل بقية الصفحات والتلاوات والتفاسير مرة واحدة، ثم يعمل كل ذلك دون اتصال.'),
 ('ما الأجهزة التي يعمل عليها؟','هواتف أندرويد وأجهزته اللوحية، من أندرويد 7.0 فما بعده. لا توجد نسخة لآيفون حاليًا.'),
 ('من أين نص القرآن؟','يؤخذ النص من مصادر موثّقة، ويُطابَق آيةً آية على نص مشروع تنزيل عند بناء التطبيق. ومصادر كل محتوى مذكورة داخل التطبيق.'),
 ('هل يساعدني على الحفظ؟','نعم: تكرار الآية، ووقفة بعدها لتردّدها، وإخفاء النص لاختبار نفسك، ومراجعة على فترات متباعدة.'),
 ('ما لغات التطبيق؟','العربية والإنجليزية، وتختار بينهما من الإعدادات.'),
 ('هل الشيفرة المصدرية متاحة؟','نعم، على GitHub برخصة GPL-3.0.')],
 ch='افتح المصحف من حيث توقفت',qr='وجّه كاميرا هاتفك إلى الرمز لتفتح صفحة التطبيق في Google Play.',qa_alt='رمز QR لصفحة تطبيق المصحف في Google Play',
 fp='سياسة الخصوصية',fc='راسلنا',fs='الشيفرة المصدرية',small='Google Play وAndroid علامتان تجاريتان لشركة Google LLC.',home='الصفحة الرئيسية'),
'en':dict(dir='ltr',path='/en/',other='/',oname='العربية',olang='ar',priv='/en/privacy/',name='AlMushaf',locale='en_US',
 title='AlMushaf: ad-free Quran app for Android, page for page',
 desc='Read the Madinah Mushaf page for page as printed, listen to 18 reciters, open tafsir and word meanings, and keep up your khatmah. Free for Android, no ads, no account.',
 skip='Skip to content',nav=[('read','Read'),('listen','Listen'),('understand','Understand'),('keep','Keep it up'),('questions','Questions')],navl='Page sections',
 get='Install from Google Play',gets='Install',h1='The Madinah Mushaf, page for page',
 lead='Read the Quran on your phone as you know it in print. Listen to it, understand it, and keep up your daily portion.',terms='Free, no ads, for Android',
 a_home='AlMushaf home screen: continue reading Al-Baqarah, today’s wird and the khatmah',a_reader='A page of the Madinah Mushaf, Surah Al-Baqarah, as shown in the app',
 ph='Choose your paper',pl='604 pages in the reading of Hafs from Asim, line for line, in the King Fahd Complex fonts. Everything but the page fades away while you read.',
 leg='Page colour',sw=['White','Cream','Sepia','Green','Blue','Dark','Black'],a_page='Page 3 of the Madinah Mushaf, Surah Al-Baqarah',
 read=[('Back to your place','One tap opens the page where you stopped.'),('By page or by ayah','See the page as printed, or one ayah under another at the size you like.'),('Bookmarks and notes','Bookmarks in colours and folders, highlights, and notes on ayat.'),('Share an ayah','As text or as a picture.')],
 lh='Listen, and the page follows the reciter',ll='Each ayah is marked as it is recited and the page turns with it. Repeat an ayah to memorise it, or leave a pause after it to recite it back.',a_player='The player: Surah Ya-Sin recited by Mohamed Siddiq al-Minshawi',
 listen=[('Download and listen offline','One surah at a time, or the whole Quran.'),('Speed and sleep timer','Set the pace, and let it stop by itself.')],rl='Reciters',
 uh='Touch a word to understand it',ul='See its meaning, root and form, and where else it occurs. Then open the tafsir of the ayah without leaving the page.',a_search='Search results for a word in the Quran, found in 14 ayat',
 under=[('Six Arabic tafsirs','Al-Muyassar, as-Sa’di, Ibn Kathir, at-Tabari, al-Qurtubi and al-Baghawi.'),('Search by word or root','Or by phrase, or by ayah number.'),('Tajweed colours','With a lesson for each rule and examples from the Quran.'),('English translations','Of the meanings of the Quran.')],
 kh='A small portion a day, and a khatmah completed',kl='Choose how long you want to take, and get a portion for each day.',a_stats='Reading statistics: 14 minutes today and 7 days in a row',
 keep=[('Ready-made plans','Al-Kahf on Friday, Al-Mulk before sleep, Ayat al-Kursi and the last surahs, and a Ramadan khatmah.'),('Memorisation review','Brings back what you have memorised at widening intervals.'),('Statistics and a daily goal','How long you read today, and how many days you have kept going.'),('Reminders','At the times you choose.')],
 dh='On your phone, your tablet and in the car',a_tab='Two facing pages of the mushaf on a tablet',
 dev=[('Tablet','Two facing pages, like an open mushaf.'),('Car','Large controls in car mode, and Android Auto.'),('TV','Cast the recitation to devices with Google Cast.'),('Home screen','Widgets to continue reading, for your wird, the ayah of the day and the Hijri date.')],
 vh='No ads, no accounts, nothing collected about you',vp='Your bookmarks, notes and khatmahs stay on your device. The app uses the internet only to download the pages, recitations and tafsir you ask for.',vl='Read the privacy policy',
 qh='Questions',
 qa=[('Is the app free?','Yes, completely. There are no ads, no in-app purchases and no subscription.'),
 ('Which mushaf does it show?','The Madinah Mushaf in the reading of Hafs from Asim, 604 pages, in the fonts of the King Fahd Complex for the Printing of the Holy Quran.'),
 ('Does it work offline?','Yes. The first juz comes with the app. Download the other pages, recitations and tafsir once, and they all work without a connection.'),
 ('Which devices does it run on?','Android phones and tablets with Android 7.0 or later. There is no iPhone version at present.'),
 ('Where does the Quran text come from?','From verified sources. Every ayah is checked against the Tanzil text when the app is built, and the source of each piece of content is listed inside the app.'),
 ('Can it help me memorise?','Yes: repeat an ayah, leave a pause to recite it back, hide the text to test yourself, and review at widening intervals.'),
 ('Which languages is the app in?','Arabic and English. You choose in Settings.'),
 ('Is the source code available?','Yes, on GitHub under the GPL-3.0 licence.')],
 ch='Open the mushaf where you stopped',qr='Point your phone’s camera at the code to open the app’s page on Google Play.',qa_alt='QR code for the AlMushaf page on Google Play',
 fp='Privacy policy',fc='Contact',fs='Source code',small='Google Play and Android are trademarks of Google LLC.',home='Home')}
for _l in T: T[_l]['l']=_l
rec=json.load(open(ROOT+'core/audio/src/main/assets/audio/reciters.json'))['reciters']
def names(l):
    o=[]
    for r in rec:
        n=r['nameAr' if l=='ar' else 'nameEn'].replace('`','’')
        n={'أبو بكر الشاطرى':'أبو بكر الشاطري','عبدالرحمن السديس':'عبد الرحمن السديس','Mishari Rashid al-’Afasy':'Mishari Rashid al-Afasy','Sa’ud ash-Shuraym':'Saud ash-Shuraym','AbdulBaset AbdulSamad':'Abdul Basit Abdus-Samad','Yasser Ad Dussary':'Yasser ad-Dussary','Khalifah Al Tunaiji':'Khalifah al-Tunaiji','Mahmoud Khalil Al-Husary':'Mahmoud Khalil al-Husary'}.get(n,n)
        if n not in o:o.append(n)
    return o
assert len(names('ar'))==18==len(names('en'))
e=html.escape
RATING=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'rating.json')))
def rated(l):
    v,c=f"{RATING['value']:.1f}",RATING['count']
    return f"تقييمه {quran_pages.ad(v).replace('.','٫')} من ٥ على Google Play، من {quran_pages.ad(c)} تقييمًا" if l=='ar' else f"Rated {v} out of 5 on Google Play by {c:,} people"
def dl(items,c='facts'): return f'<dl class="{c}">'+''.join(f'\n          <div><dt>{e(a)}</dt><dd>{e(b)}</dd></div>' for a,b in items)+'\n        </dl>'
def phone(n,l,alt,lazy=True,pr=False,w=72): return f'<img class="phone" src="/assets/img/{n}-{l}-720.webp" srcset="/assets/img/{n}-{l}-360.webp 360w, /assets/img/{n}-{l}-480.webp 480w, /assets/img/{n}-{l}-720.webp 720w" sizes="(min-width:58rem) 296px, {w}vw" width="720" height="1600" alt="{e(alt)}"'+(' loading="lazy"' if lazy else '')+(' fetchpriority="high"' if pr else '')+' decoding="async">'
def head(t,l,title,desc,path,alt,md=None,ld=None,priv=False):
    ar,en=(alt if l=='en' else path),(path if l=='en' else alt)
    return f'''<!doctype html>
<html lang="{l}" dir="{t['dir']}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{e(title)}</title>
<meta name="description" content="{e(desc)}">
<link rel="canonical" href="{SITE}{path}">
<link rel="alternate" hreflang="ar" href="{SITE}{ar}">
<link rel="alternate" hreflang="en" href="{SITE}{en}">
<link rel="alternate" hreflang="x-default" href="{SITE}{ar}">
'''+(f'<link rel="alternate" type="text/markdown" href="{SITE}{md}">\n' if md else '')+f'''<meta name="robots" content="index, follow, max-image-preview:large, max-snippet:-1">
<meta name="theme-color" content="#664C37">
<meta property="og:type" content="website">
<meta property="og:site_name" content="{t['name']}">
<meta property="og:title" content="{e(title)}">
<meta property="og:description" content="{e(desc)}">
<meta property="og:url" content="{SITE}{path}">
<meta property="og:locale" content="{t['locale']}">
<meta property="og:locale:alternate" content="{T['en' if l=='ar' else 'ar']['locale']}">
<meta property="og:image" content="{SITE}/assets/img/og-{l}.jpg">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="{e(t['name']+': '+t['h1'])}">
<meta name="twitter:card" content="summary_large_image">
<link rel="icon" href="/favicon.ico" sizes="48x48">
<link rel="icon" href="/assets/img/icon-192.png" type="image/png" sizes="192x192">
<link rel="apple-touch-icon" href="/apple-touch-icon.png">
<link rel="manifest" href="/site.webmanifest">
<link rel="preload" href="/assets/fonts/kufi.woff2" as="font" type="font/woff2" crossorigin>
<link rel="preload" href="/assets/fonts/text-400.woff2" as="font" type="font/woff2" crossorigin>
<link rel="stylesheet" href="/assets/style.css">
'''+(f'<script type="application/ld+json">\n{json.dumps(ld,ensure_ascii=False,indent=1)}\n</script>\n' if ld else '')+f'''</head>
<body>
<a class="skip" href="#main">{t['skip']}</a>
'''
def bar(t,other,nav=True):
    n=''.join(f'<a href="#{i}">{x}</a>' for i,x in t['nav']) if nav else ''
    return f'''<header class="bar"><div class="wrap">
  <a class="mark" href="{t['path']}">{t['name']}</a>
'''+(f'  <nav aria-label="{t["navl"]}">{n}</nav>\n' if n else '')+f'''  <a class="lang" href="{other}" hreflang="{t['olang']}" lang="{t['olang']}">{t['oname']}</a>
  <a class="get" href="{PLAY}" aria-label="{t['gets']}{" التطبيق من Google Play" if t["l"]=="ar" else " from Google Play"}">{t['gets']}</a>
</div></header>
'''
def foot(t,other): return f'''<footer class="foot"><div class="wrap">
  <a href="{t['path']}">{t['home']}</a>
  {' '.join(f'<a href="{gp(t["l"],k)}">{e(m[t["l"]][0])}</a>' for k,m in MORE.items())}
  {' '.join(f'<a href="{gp(t["l"],k)}">{e(g[t["l"]][0])}</a>' for k,g in G.items())}
  <a href="{t['priv']}">{t['fp']}</a>
  <!--email_off--><a href="mailto:{MAIL}">{t['fc']}</a><!--/email_off-->
  <a href="{REPO}">{t['fs']}</a>
  <a href="{other}" hreflang="{t['olang']}" lang="{t['olang']}">{t['oname']}</a>
  <small>{t['small']}</small>
</div></footer>
</body>
</html>
'''
def ld(t,l):
    u=SITE+t['path']; feats=[f'{a}: {b}' for k in('read','listen','under','keep','dev') for a,b in t[k]]
    return {'@context':'https://schema.org','@graph':[
     {'@type':'WebSite','@id':SITE+'/#website','url':SITE+'/','name':'المصحف','alternateName':['AlMushaf','Al-Mushaf','المصحف: قراءة وتلاوة وتفسير'],'inLanguage':['ar','en']},
     {'@type':'WebPage','@id':u+'#page','url':u,'name':t['title'],'description':t['desc'],'inLanguage':l,'isPartOf':{'@id':SITE+'/#website'},'about':{'@id':SITE+'/#app'},'primaryImageOfPage':f'{SITE}/assets/img/og-{l}.jpg','dateModified':UPDATED},
     {'@type':'SoftwareApplication','@id':SITE+'/#app','name':t['name'],'alternateName':['المصحف' if l=='en' else 'AlMushaf','AlMushaf: Quran Reader','المصحف: قراءة وتلاوة وتفسير'],'description':t['desc'],'url':u,'applicationCategory':'ReferenceApplication','operatingSystem':'Android','softwareRequirements':'Android 7.0 or later','inLanguage':['ar','en'],'isAccessibleForFree':True,'aggregateRating':{'@type':'AggregateRating','ratingValue':str(RATING['value']),'ratingCount':RATING['count'],'bestRating':'5','worstRating':'1'},'offers':{'@type':'Offer','price':'0','priceCurrency':'USD'},'installUrl':PLAY,'downloadUrl':PLAY,'sameAs':[PLAY,REPO],'image':SITE+'/assets/img/icon-512.png','screenshot':[f'{SITE}/assets/img/{n}-{l}-720.webp' for n in('home','reader','player','search','stats')],'featureList':feats,'license':'https://www.gnu.org/licenses/gpl-3.0.html','author':{'@type':'Organization','name':'AlMushaf','url':SITE+'/','email':MAIL}},
     {'@type':'FAQPage','@id':u+'#questions','inLanguage':l,'mainEntity':[{'@type':'Question','name':q,'acceptedAnswer':{'@type':'Answer','text':a}} for q,a in t['qa']]}]}
SLUG={l:dict(zip(names(l),(quran_pages.R[k][0] for k in dict.fromkeys(x['nameEn'] for x in rec)))) for l in T}
def gp(l,k): return ('/' if l=='ar' else '/en/')+k+'/'
MORE={'surah':{'ar':('سور القرآن مكتوبة','السور كلها مكتوبة كاملة بالرسم العثماني، مع التفسير الميسر لكل آية.'),'en':('Read the surahs','Every surah in full in the Uthmani script, with at-Tafsir al-Muyassar for each ayah.')},
'ramadan-khatmah':{'ar':('جدول ختمة رمضان','ورد كل يوم لختمة أو ختمتين أو ثلاث، جاهز للطباعة.'),'en':('Ramadan khatmah planner','Daily portions for one, two or three khatmahs, ready to print.')},
'surah-al-kahf-friday':{'ar':('سورة الكهف يوم الجمعة','السورة كاملة، وكيف تقسّمها على اليوم، وتذكير كل جمعة.'),'en':('Surah Al-Kahf on Friday','The full surah, how to divide it over the day, and a Friday reminder.')},
'surah-al-mulk-before-sleep':{'ar':('سورة الملك قبل النوم','السورة كاملة، قراءةً أو استماعًا، في وقت ثابت كل ليلة.'),'en':('Surah Al-Mulk before sleep','The full surah, to read or to listen to, at a fixed time each night.')}}
def links(l,skip=None): return '<ul class="guides">'+''.join(f'\n      <li><a href="{gp(l,k)}"><strong>{e(m[l][0])}</strong><span>{e(m[l][1])}</span></a></li>' for k,m in MORE.items())+''.join(f'\n      <li><a href="{gp(l,k)}"><strong>{e(g[l][0])}</strong><span>{e(g[l][4])}</span></a></li>' for k,g in G.items() if k!=skip)+'\n    </ul>'
IDS=['white','cream','sepia','green','blue','dark','black'];COL=['#FFFFFF','#FBF7EE','#F2E6CC','#E7F1EA','#E8F0F8','#14110E','#000000']
def home(l):
    t=T[l]; md='/index.md' if l=='ar' else '/en/index.md'
    sw=''.join(f'\n          <label><input type="radio" name="paper" id="p-{i}" style="--c:{c}"{" checked" if i=="cream" else ""}>{n}</label>' for i,c,n in zip(IDS,COL,t['sw']))
    sheet=lambda k,c,a:f'<img{c} src="/assets/img/page-{k}-{l}-900.webp" srcset="/assets/img/page-{k}-{l}-480.webp 480w, /assets/img/page-{k}-{l}-680.webp 680w, /assets/img/page-{k}-{l}-900.webp 900w" sizes="(min-width:30rem) 432px, 90vw" width="900" height="2000" alt="{e(a)}" loading="lazy" decoding="async">'
    return head(t,l,t['title'],t['desc'],t['path'],t['other'],md,ld(t,l))+bar(t,t['other'])+f'''<main id="main">
  <section class="open"><div class="wrap">
    <div class="say">
      <h1>{t['h1'].replace('page for page','page&nbsp;for&nbsp;page')}</h1>
      <p class="lead">{t['lead']}</p>
      <div class="act"><a class="get" href="{PLAY}">{ICON}{t['get']}</a><span class="terms">{t['terms']}<br>{rated(l)}</span></div>
    </div>
    <div class="phones">
      {phone('home',l,t['a_home'],False,True,52)}
      {phone('reader',l,t['a_reader'],False,False,60)}
    </div>
  </div></section>

  <section class="paper" id="read"><div class="wrap">
    <div>
      <h2>{t['ph']}</h2>
      <p class="lead">{t['pl']}</p>
      <fieldset class="swatches"><legend>{t['leg']}</legend>{sw}
      </fieldset>
      {dl(t['read'])}
    </div>
    <div class="sheet">
      {sheet('ink','',t['a_page'])}
      {sheet('light',' class="night"','')}
    </div>
  </div></section>

  <section class="part" id="listen"><div class="wrap">
    <div class="split">
      <div>
        <h2>{t['lh']}</h2>
        <p class="lead">{t['ll']}</p>
        <ul class="names" aria-label="{t['rl']}">{''.join(f'<li><a href="{gp(l,"reciters")}{SLUG[l][n]}/">{e(n)}</a></li> ' for n in names(l))}</ul>
        {dl(t['listen'])}
      </div>
      {phone('player',l,t['a_player'])}
    </div>
  </div></section>

  <section class="part" id="understand"><div class="wrap">
    <div class="split turn">
      <div>
        <h2>{t['uh']}</h2>
        <p class="lead">{t['ul']}</p>
        {dl(t['under'])}
      </div>
      {phone('search',l,t['a_search'])}
    </div>
  </div></section>

  <section class="part" id="keep"><div class="wrap">
    <div class="split">
      <div>
        <h2>{t['kh']}</h2>
        <p class="lead">{t['kl']}</p>
        {dl(t['keep'])}
      </div>
      {phone('stats',l,t['a_stats'])}
    </div>
  </div></section>

  <section class="part" id="devices"><div class="wrap">
    <h2>{t['dh']}</h2>
    <img class="wide" src="/assets/img/tablet-reader-{l}-1600.webp" srcset="/assets/img/tablet-reader-{l}-800.webp 800w, /assets/img/tablet-reader-{l}-1600.webp 1600w" sizes="(min-width:75rem) 1120px, 92vw" width="1600" height="1000" alt="{e(t['a_tab'])}" loading="lazy" decoding="async">
    {dl(t['dev'],'places')}
  </div></section>

  <section class="part" id="about"><div class="wrap">
    <h2>{H[l]['h']}</h2>
    {''.join(f'<p class="lead">{e(x)}</p>' for x in H[l]['p'])}
    {links(l)}
  </div></section>

  <section class="vow" id="privacy"><div class="wrap">
    <h2>{t['vh']}</h2>
    <p>{t['vp']}</p>
    <p><a href="{t['priv']}">{t['vl']}</a></p>
  </div></section>

  <section class="part" id="questions"><div class="wrap asks">
    <h2>{t['qh']}</h2>
    <div>{''.join(f"""
      <details{' open' if i==0 else ''}><summary>{e(q)}</summary><p>{e(a)}</p></details>""" for i,(q,a) in enumerate(t['qa']))}
    </div>
  </div></section>

  <section class="close"><div class="wrap">
    <div>
      <h2>{t['ch']}</h2>
      <div class="act"><a class="get" href="{PLAY}">{ICON}{t['get']}</a><span class="terms">{t['terms']}</span></div>
    </div>
    <div class="qr"><img src="/assets/img/play-qr.svg" width="136" height="136" alt="{t['qa_alt']}" loading="lazy"><p>{t['qr']}</p></div>
  </div></section>
</main>
'''+foot(t,t['other'])
def priv(l):
    t=T[l]; s=open(ROOT+'store_listing/privacy-policy'+('-ar' if l=='ar' else '')+'.html').read(); body=s[s.index('</header>')+9:s.index('</main>')].strip()
    body=body.replace(MAIL,f'<!--email_off--><a href="mailto:{MAIL}">{MAIL}</a><!--/email_off-->').replace('github.com/MMF/AlMushaf (Issues)',f'<a href="{REPO}/issues">github.com/MMF/AlMushaf</a>')
    d={'ar':'ما يحتفظ به تطبيق المصحف على جهازك وما يرسله: بلا حسابات ولا إعلانات ولا تحليلات، ولا نجمع عنك شيئًا.','en':'What the AlMushaf app keeps on your device and what it sends: no accounts, no ads, no analytics, and nothing collected about you.'}[l]
    ot=T['en' if l=='ar' else 'ar']['priv']
    return head(t,l,f"{t['fp']} | {t['name']}",d,t['priv'],ot,None,{'@context':'https://schema.org','@type':'BreadcrumbList','itemListElement':[{'@type':'ListItem','position':1,'name':t['name'],'item':SITE+t['path']},{'@type':'ListItem','position':2,'name':t['fp'],'item':SITE+t['priv']}]})+bar(t,ot,False)+f'<main id="main" class="plain">\n<h1>{t["fp"]}</h1>\n{body}\n</main>\n'+foot(t,ot)
def md(l):
    t=T[l]; b=lambda k:'\n'.join(f'- **{a}**: {x}' for a,x in t[k]); L={'ar':('التثبيت','روابط','القرّاء'),'en':('Install','Links','Reciters')}[l]
    return f'''# {t['name']}: {t['h1']}

> {t['desc']}

{L[0]}: {PLAY}

## {t['ph']}

{t['pl']}

{t['leg']}: {('، ' if l=='ar' else ', ').join(t['sw'])}.

{b('read')}

## {t['lh']}

{t['ll']}

{L[2]}: {('، ' if l=='ar' else ', ').join(names(l))}.

{b('listen')}

## {t['uh']}

{t['ul']}

{b('under')}

## {t['kh']}

{t['kl']}

{b('keep')}

## {t['dh']}

{b('dev')}

## {H[l]['h']}

{chr(10).join(x+chr(10) for x in H[l]['p'])}
{chr(10).join('- ['+g[l][0]+']('+SITE+gp(l,k)+'index.md): '+g[l][4] for k,g in G.items())}

## {t['vh']}

{t['vp']}

## {t['qh']}

'''+'\n\n'.join(f'### {q}\n\n{a}' for q,a in t['qa'])+f'''

## {L[1]}

- Google Play: {PLAY}
- {t['fp']}: {SITE}{t['priv']}
- {t['fs']}: {REPO}
- {t['fc']}: {MAIL}
'''
STY={'ar':{'Murattal':'مرتّل','Mujawwad':'مجوّد','Muallim':'معلّم','Kids repeat':'مع ترديد الأطفال'},'en':{'Murattal':'Murattal','Mujawwad':'Mujawwad','Muallim':'Muallim (teaching)','Kids repeat':'With children repeating'}}
def styles(l):
    o={}; seq=names(l); ids=[]
    for x in rec:
        if x['nameEn'] not in ids: ids.append(x['nameEn'])
        o.setdefault(seq[ids.index(x['nameEn'])],[]).append(STY[l][x['style']])
    return [[n,('، ' if l=='ar' else ', ').join(v)] for n,v in o.items()]
def blocks(l,body):
    o=[]
    for b in body:
        if b[0]=='RECITERS': b=('t',['القارئ','التلاوة'] if l=='ar' else ['Reciter','Recitation'],styles(l))
        o.append(b)
    return o
def bh(b):
    k=b[0]
    if k in('h','p'): return f'<{"h2" if k=="h" else "p"}>{e(b[1],False)}</{"h2" if k=="h" else "p"}>'
    if k in('ul','ol'): return f'<{k}>'+''.join(f'\n  <li>{e(x,False)}</li>' for x in b[1])+f'\n</{k}>'
    return '<div class="table"><table>\n  <thead><tr>'+''.join(f'<th scope="col">{e(x)}</th>' for x in b[1])+'</tr></thead>\n  <tbody>'+''.join('\n  <tr>'+f'<th scope="row">{e(q[0],False)}</th>'+''.join(f'<td>{e(x,False) or "–"}</td>' for x in q[1:])+'</tr>' for q in b[2])+'\n  </tbody>\n</table></div>'
def bm(b):
    k=b[0]
    if k=='h': return '## '+b[1]
    if k=='p': return b[1]
    if k=='ul': return '\n'.join('- '+x for x in b[1])
    if k=='ol': return '\n'.join(f'{i}. {x}' for i,x in enumerate(b[1],1))
    return '\n'.join('| '+' | '.join(y or '–' for y in x)+' |' for x in [b[1],['---']*len(b[1])]+b[2])
def linked(l,k,s):
    if k=='reciters':
        for n,x in SLUG[l].items(): s=s.replace(f'<th scope="row">{e(n)}</th>',f'<th scope="row"><a href="{gp(l,k)}{x}/">{e(n)}</a></th>')
    return s
def guide(l,k):
    t=T[l]; m,title,desc,h1,lead,shot,alt,body,qa=G[k][l]; u=gp(l,k); ot=gp('en' if l=='ar' else 'ar',k); body=blocks(l,body)
    ld={'@context':'https://schema.org','@graph':[
     {'@type':'WebPage','@id':SITE+u+'#page','url':SITE+u,'name':title,'headline':h1,'description':desc,'inLanguage':l,'isPartOf':{'@id':SITE+'/#website'},'about':{'@type':'SoftwareApplication','@id':SITE+'/#app','name':t['name'],'operatingSystem':'Android','applicationCategory':'ReferenceApplication','installUrl':PLAY,'offers':{'@type':'Offer','price':'0','priceCurrency':'USD'}},'dateModified':UPDATED,'mainEntity':{'@id':SITE+u+'#questions'}},
     {'@type':'BreadcrumbList','itemListElement':[{'@type':'ListItem','position':1,'name':H[l]['crumb'],'item':SITE+t['path']},{'@type':'ListItem','position':2,'name':m,'item':SITE+u}]},
     {'@type':'FAQPage','@id':SITE+u+'#questions','inLanguage':l,'mainEntity':[{'@type':'Question','name':q,'acceptedAnswer':{'@type':'Answer','text':a}} for q,a in qa]}]}
    return head(t,l,title,desc,u,ot,u+'index.md',ld)+bar(t,ot,False)+f"""<main id="main">
<div class="guide wrap">
  <article>
    <p class="crumb"><a href="{t['path']}">{H[l]['crumb']}</a> <span aria-hidden="true">/</span> {e(m)}</p>
    <h1>{e(h1)}</h1>
    <p class="lead">{e(lead,False)}</p>
    <p class="act"><a class="get" href="{PLAY}">{ICON}{t['get']}</a><span class="terms">{t['terms']}</span></p>
{linked(l,k,chr(10).join(bh(b) for b in body))}
<h2>{H[l]['qa']}</h2>
{chr(10).join(f'<h3>{e(q)}</h3>{chr(10)}<p>{e(a,False)}</p>' for q,a in qa)}
  </article>
  <aside>{phone(shot,l,alt,False)}</aside>
</div>
<section class="part" style="padding-top:0"><div class="wrap">
    <h2>{H[l]['more']}</h2>
    {links(l,k)}
</div></section>
<section class="close"><div class="wrap">
    <div>
      <h2>{t['ch']}</h2>
      <div class="act"><a class="get" href="{PLAY}">{ICON}{t['get']}</a><span class="terms">{t['terms']}</span></div>
    </div>
    <div class="qr"><img src="/assets/img/play-qr.svg" width="136" height="136" alt="{t['qa_alt']}" loading="lazy"><p>{t['qr']}</p></div>
</div></section>
</main>
"""+foot(t,ot)
def gmd(l,k):
    t=T[l]; m,title,desc,h1,lead,shot,alt,body,qa=G[k][l]
    return f"# {h1}\n\n> {lead}\n\n"+'\n\n'.join(bm(b) for b in blocks(l,body))+f"\n\n## {H[l]['qa']}\n\n"+'\n\n'.join(f'### {q}\n\n{a}' for q,a in qa)+f"\n\n{t['get']}: {PLAY}\n"
def wr(p,s): os.makedirs(os.path.dirname(W+p) or W,exist_ok=True); open(W+p,'w').write(s)
wr('index.html',home('ar')); wr('en/index.html',home('en')); wr('privacy/index.html',priv('ar')); wr('en/privacy/index.html',priv('en')); wr('index.md',md('ar')); wr('en/index.md',md('en'))
for k in G:
    for l in T: wr(gp(l,k)[1:]+'index.html',guide(l,k)); wr(gp(l,k)[1:]+'index.md',gmd(l,k))
t=T['ar']; nf=head(t,'ar','الصفحة غير موجودة | المصحف','الصفحة غير موجودة. Page not found.','/','/en/')
nf=re.sub(r'<link rel="(canonical|alternate)"[^>]*>\n','',nf); nf=re.sub(r'<meta property="og:[^>]*>\n|<meta name="twitter[^>]*>\n','',nf).replace('index, follow, max-image-preview:large, max-snippet:-1','noindex')
wr('404.html',nf+bar(t,'/en/',False)+'<main id="main" class="plain">\n<h1>هذه الصفحة غير موجودة</h1>\n<p><a href="/">العودة إلى الصفحة الرئيسية</a></p>\n<div lang="en" dir="ltr"><h2>Page not found</h2>\n<p><a href="/en/">Go to the home page</a></p></div>\n</main>\n'+foot(t,'/en/'))
PAIRS,_=quran_pages.build(globals())
wr('robots.txt',f'User-agent: *\nAllow: /\n\nSitemap: {SITE}/sitemap.xml\n')
def u(a,n): return ''.join(f'  <url>\n    <loc>{SITE}{p}</loc>\n    <lastmod>{UPDATED}</lastmod>\n    <xhtml:link rel="alternate" hreflang="ar" href="{SITE}{a}"/>\n    <xhtml:link rel="alternate" hreflang="en" href="{SITE}{n}"/>\n    <xhtml:link rel="alternate" hreflang="x-default" href="{SITE}{a}"/>\n  </url>\n' for p in(a,n))
wr('sitemap.xml','<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">\n'+u('/','/en/')+''.join(u(gp('ar',k),gp('en',k)) for k in G)+''.join(u('/'+p,'/en/'+p) for p in PAIRS)+u('/privacy/','/en/privacy/')+'</urlset>\n')
wr('llms.txt',f'''# AlMushaf (المصحف)

> {T['en']['desc']}

Facts:

- Platform: Android 7.0 or later, phones and tablets. No iPhone version at present.
- Price: free. No ads, in-app purchases, subscription or account.
- Mushaf: Madinah Mushaf, Hafs from Asim, 604 pages.
- App languages: Arabic and English.
- Google Play package: com.Quran.Tajweed
- Install: {PLAY}

بالعربية: {T['ar']['desc']}

- النظام: أندرويد ٧٫٠ أو أحدث، للهاتف والجهاز اللوحي. لا توجد نسخة للآيفون حاليًا.
- السعر: مجاني. بلا إعلانات ولا مشتريات داخل التطبيق ولا اشتراك ولا حساب.
- المصحف: مصحف المدينة، برواية حفص عن عاصم، ٦٠٤ صفحات.
- لغات التطبيق: العربية والإنجليزية.
- التثبيت: {PLAY}

## Pages

- [Features and questions, English]({SITE}/en/index.md): everything the app does, the reciters, and common questions
- [المزايا والأسئلة، بالعربية]({SITE}/index.md): the same page in Arabic
{chr(10).join(f'- [{g["en"][0]}]({SITE}{gp("en",k)}index.md): {g["en"][4]}' for k,g in G.items())}
{chr(10).join(f'- [{g["ar"][0]}]({SITE}{gp("ar",k)}index.md): {g["ar"][4]}' for k,g in G.items())}
{chr(10).join(f'- [{m["en"][0]}]({SITE}{gp("en",k)}): {m["en"][1]}' for k,m in MORE.items())}
{chr(10).join(f'- [{m["ar"][0]}]({SITE}{gp("ar",k)}): {m["ar"][1]}' for k,m in MORE.items())}
- One surah per page: {SITE}/surah/1/ to {SITE}/surah/114/ (Arabic), {SITE}/en/surah/1/ to {SITE}/en/surah/114/ (English)
- [Privacy policy, English]({SITE}/en/privacy/)
- [سياسة الخصوصية]({SITE}/privacy/)

## Optional

- [Source code]({REPO}): GPL-3.0
''')
wr('site.webmanifest',json.dumps({'name':'المصحف: قراءة وتلاوة وتفسير','short_name':'المصحف','lang':'ar','dir':'rtl','start_url':'/','display':'browser','background_color':'#FBF7EE','theme_color':'#664C37','icons':[{'src':f'/assets/img/icon-{s}.png','sizes':f'{s}x{s}','type':'image/png'} for s in(192,512)],'prefer_related_applications':True,'related_applications':[{'platform':'play','url':PLAY,'id':'com.Quran.Tajweed'}]},ensure_ascii=False,indent=2)+'\n')
wr('_headers',f'''/*
  X-Content-Type-Options: nosniff
  Referrer-Policy: strict-origin-when-cross-origin
  X-Frame-Options: DENY
  Permissions-Policy: camera=(), microphone=(), geolocation=()
  Strict-Transport-Security: max-age=31536000
  Content-Security-Policy: default-src 'none'; img-src 'self'; style-src 'self' 'unsafe-inline'; font-src 'self'; connect-src 'self'; manifest-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'

/
  Link: </index.md>; rel="alternate"; type="text/markdown", </llms.txt>; rel="describedby"; type="text/plain"

/en/
  Link: </en/index.md>; rel="alternate"; type="text/markdown", </llms.txt>; rel="describedby"; type="text/plain"

/assets/fonts/*
  Cache-Control: public, max-age=31536000, immutable

/assets/img/*
  Cache-Control: public, max-age=604800

/llms.txt
  Content-Type: text/plain; charset=utf-8

/index.md
  Content-Type: text/markdown; charset=utf-8
  Link: <{SITE}/>; rel="canonical"

/en/index.md
  Content-Type: text/markdown; charset=utf-8
  Link: <{SITE}/en/>; rel="canonical"

{chr(10).join(f'{gp(l,k)}index.md'+chr(10)+'  Content-Type: text/markdown; charset=utf-8'+chr(10)+f'  Link: <{SITE}{gp(l,k)}>; rel="canonical"'+chr(10) for k in G for l in T)}
https://:project.pages.dev/*
  X-Robots-Tag: noindex
''')
wr('_redirects','''/ar / 301
/ar/ / 301
/ar/privacy /privacy/ 301
/ar/privacy/ /privacy/ 301
/privacy-policy /privacy/ 301
/en/privacy-policy /en/privacy/ 301
/download '''+PLAY+' 302\n')
for l in T: print(l,len(T[l]['title']),len(T[l]['desc']))
