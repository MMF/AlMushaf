# slug -> lang -> (menu label, title, description, h1, lead, screenshot, alt, body, questions)
# body: ('h',text) ('p',text) ('ul',[..]) ('ol',[..]) ('t',[head],[rows])
G={}
G['offline']={
'ar':('القرآن بدون إنترنت','القرآن الكريم كامل بدون نت لأندرويد | المصحف','تطبيق القرآن الكريم كاملًا بدون إنترنت: حمّل صفحات مصحف المدينة والتلاوات والتفاسير مرة واحدة، ثم اقرأ واستمع في أي مكان. مجاني وبلا إعلانات.',
'القرآن الكريم كاملًا بدون إنترنت','نص القرآن كله داخل تطبيق المصحف منذ تثبيته. وما تنزّله بعد ذلك من صفحات وتلاوات وتفاسير يبقى على جهازك ويعمل دون اتصال.','reader','صفحة من سورة البقرة في تطبيق المصحف',[
('h','ما الذي يعمل دون اتصال؟'),
('t',['المحتوى','بعد التثبيت مباشرة','بعد التنزيل'],[
 ['نص القرآن الكريم كاملًا','يعمل',''],['صفحات الجزء الأول بخط مصحف المدينة','تعمل',''],['بقية الصفحات بخط مصحف المدينة','تظهر بخط عثماني بديل','تعمل'],['البحث في القرآن بالكلمة والجذر','يعمل',''],['معاني الكلمات وجذورها','تعمل',''],['التلاوات','تحتاج إلى اتصال','تعمل'],['التفاسير والترجمات','تحتاج إلى اتصال','تعمل']]),
('h','كيف تحمّل المصحف كاملًا؟'),
('ol',['ثبّت تطبيق المصحف من Google Play وافتحه.','في الشاشة الرئيسية اختر «تحميل المصحف»، ويظهر لك الحجم قبل أن تبدأ.','اترك التنزيل يكتمل، ويمكنك إيقافه مؤقتًا ثم متابعته.']),
('p','حجم صفحات المصحف كاملة نحو ٢٠٠ ميغابايت، فالأفضل أن تنزّلها عبر شبكة Wi-Fi. وإن لم تنزّلها دفعة واحدة، حُفظت كل صفحة تفتحها على جهازك وأنت تقرأ.'),
('h','الاستماع إلى القرآن بدون نت'),
('p','افتح صفحة القارئ ونزّل سورة واحدة، أو جزءًا، أو المصحف كاملًا بصوته. ترى المساحة التي تشغلها التلاوات على جهازك، وتحذف ما لا تحتاج إليه متى شئت.'),
('h','متى تحتاج إلى ذلك؟'),
('p','في السفر والطائرة، وفي الأماكن ضعيفة التغطية، وحين تريد أن تقرأ وردك والإنترنت مغلق حتى لا تشغلك الإشعارات. وهو يوفّر باقة الإنترنت لمن يستمع كل يوم، لأن التلاوة تُنزَّل مرة واحدة.')],
[('هل أستطيع قراءة القرآن كاملًا دون أي تنزيل؟','نعم. نص القرآن كله داخل التطبيق. تظهر الصفحات التي لم تُنزَّل بخط عثماني بديل على توزيع السطور نفسه، ثم تظهر بخط مصحف المدينة بعد تنزيلها.'),
('كم مساحة المصحف كاملًا؟','نحو ٢٠٠ ميغابايت لصفحات المصحف. أما التلاوات فتختلف مساحتها من قارئ إلى آخر، ويظهر حجمها قبل التنزيل.'),
('هل يرسل التطبيق بياناتي حين يتصل؟','لا. يتصل التطبيق لتنزيل ما تطلبه فقط. لا حسابات فيه ولا إعلانات ولا أدوات تحليل.')]),
'en':('Quran offline','Offline Quran app for Android, full mushaf | AlMushaf','Read the whole Quran offline on Android. Download the Madinah Mushaf pages, recitations and tafsir once, then read and listen anywhere. Free, with no ads.',
'Read the whole Quran offline','The complete text of the Quran is inside AlMushaf from the moment you install it. The pages, recitations and tafsir you download stay on your device and work without a connection.','reader','A page of Surah Al-Baqarah in AlMushaf',[
('h','What works without a connection?'),
('t',['Content','Straight after installing','Once downloaded'],[
 ['The complete Quran text','Works',''],['Juz 1 in the Madinah Mushaf page fonts','Works',''],['The other pages in those fonts','Shown in a substitute Uthmanic font','Works'],['Searching the Quran by word and root','Works',''],['Word meanings and roots','Works',''],['Recitations','Needs a connection','Works'],['Tafsir and translations','Needs a connection','Works']]),
('h','How to download the whole mushaf'),
('ol',['Install AlMushaf from Google Play and open it.','On the home screen, choose “Download mushaf”. You see the size before you start.','Let the download finish. You can pause it and carry on later.']),
('p','All the pages together take about 200 MB, so Wi-Fi is best. If you would rather not download everything at once, each page you open is saved on your device as you read.'),
('h','Listen to the Quran offline'),
('p','Open a reciter and download one surah, a juz, or the whole Quran in that recitation. The app shows how much space your recitations use, and you can delete any of them when you like.'),
('h','When it helps'),
('p','On a flight, where the signal is weak, or when you want to read your portion with the internet off so that nothing interrupts you. It also saves mobile data if you listen every day, because each recitation is downloaded only once.')],
[('Can I read the whole Quran without downloading anything?','Yes. The complete text is inside the app. Pages you have not downloaded are shown in a substitute Uthmanic font with the same lines, and appear in the Madinah Mushaf font once downloaded.'),
('How much space does the full mushaf need?','About 200 MB for the mushaf pages. Recitations differ from one reciter to another, and the size is shown before you download.'),
('Does the app send my data when it connects?','No. It connects only to download what you ask for. It has no accounts, ads or analytics.')])}

G['reciters']={
'ar':('الاستماع والقرّاء','الاستماع إلى القرآن بصوت ١٨ قارئًا بدون إعلانات | المصحف','استمع إلى القرآن الكريم بصوت العفاسي والحصري والمنشاوي والسديس وعبد الباسط وغيرهم، وحمّل التلاوات للاستماع بدون نت. تطبيق مجاني بلا إعلانات.',
'استمع إلى القرآن الكريم بصوت ١٨ قارئًا','تلاوات كاملة برواية حفص عن عاصم، مرتّلة ومجوّدة ومعلّمة. الصفحة تتابع القارئ، والآية المتلوّة مظلّلة أمامك.','player','مشغّل التلاوة: سورة يس بصوت محمد صديق المنشاوي',[
('h','القرّاء في تطبيق المصحف'),('RECITERS',),
('h','أي تلاوة تناسبك؟'),
('ul',['للورد اليومي: التلاوة المرتّلة، وهي متوفرة لمعظم القرّاء.','للاستماع المتأنّي: التلاوة المجوّدة لعبد الباسط عبد الصمد.','لتصحيح التلاوة: المصحف المعلّم لمحمود خليل الحصري.','للأطفال: تلاوة محمد صديق المنشاوي مع ترديد الأطفال.']),
('h','أثناء الاستماع'),
('ul',['تنقلب الصفحة وحدها مع القارئ، ويمكنك إيقاف المتابعة.','خمس سرعات للتلاوة، من ‎0.75 إلى الضعف.','تكرار كل آية مرات تحددها، أو حتى توقفه.','وقفة بعد كل آية بطولها، لتردّدها.','مؤقّت نوم بعد ١٥ أو ٣٠ أو ٦٠ دقيقة.']),
('h','في السيارة وعلى التلفاز'),
('p','لوضع السيارة أزرار كبيرة سهلة اللمس، ويعمل التطبيق مع Android Auto. ويمكنك بث التلاوة إلى Chromecast أو Google TV لتظهر الآية أو صفحة المصحف على الشاشة الكبيرة.'),
('h','تحميل التلاوات'),
('p','نزّل سورة أو جزءًا أو المصحف كاملًا بصوت القارئ الذي تختاره، ثم استمع دون اتصال بالإنترنت.')],
[('هل يمكن الاستماع والشاشة مغلقة؟','نعم، تستمر التلاوة والشاشة مغلقة، وتتحكم فيها من الإشعار.'),
('هل توجد روايات غير حفص؟','التلاوات المتوفرة حاليًا كلها برواية حفص عن عاصم.'),
('هل تقطع الإعلانات التلاوة؟','لا. لا توجد في التطبيق أي إعلانات.')]),
'en':('Listening and reciters','Quran audio app with 18 reciters, no ads | AlMushaf','Listen to the Quran by Mishari al-Afasy, al-Husary, al-Minshawi, as-Sudais, Abdul Basit and others, and download for offline listening. Free Android app, no ads.',
'Listen to the Quran by 18 reciters','Complete recitations of Hafs from Asim in murattal, mujawwad and teaching styles. The page follows the reciter and the ayah being recited is marked.','player','The player: Surah Ya-Sin recited by Mohamed Siddiq al-Minshawi',[
('h','The reciters in AlMushaf'),('RECITERS',),
('h','Which recitation should you choose?'),
('ul',['For your daily portion: a murattal recitation, available from most of the reciters.','For slow, attentive listening: the mujawwad recitation of Abdul Basit Abdus-Samad.','To correct your own recitation: the muallim (teaching) recitation of Mahmoud Khalil al-Husary.','For children: Mohamed Siddiq al-Minshawi with children repeating after him.']),
('h','While you listen'),
('ul',['The page turns by itself with the reciter. You can switch this off.','Five speeds, from 0.75 to double.','Repeat each ayah a set number of times, or until you stop it.','A pause after each ayah, as long as the ayah itself, so you can recite it back.','A sleep timer of 15, 30 or 60 minutes.']),
('h','In the car and on TV'),
('p','Car mode has large controls that are easy to hit, and the app works with Android Auto. You can also cast to a Chromecast or Google TV and show the ayah or the mushaf page on the big screen.'),
('h','Download recitations'),
('p','Download a surah, a juz or the whole Quran by the reciter you choose, then listen without a connection.')],
[('Can I listen with the screen off?','Yes. The recitation carries on with the screen off, and you control it from the notification.'),
('Are there readings other than Hafs?','All the recitations available at present are Hafs from Asim.'),
('Do ads interrupt the recitation?','No. There are no ads anywhere in the app.')])}

G['tafsir']={
'ar':('التفسير ومعاني الكلمات','تفسير القرآن ومعاني الكلمات في تطبيق واحد | المصحف','ستة تفاسير في تطبيق المصحف: الميسّر والسعدي وابن كثير والطبري والقرطبي والبغوي، مع معاني كلمات القرآن وجذورها والبحث فيها. مجاني وبلا إعلانات.',
'تفسير القرآن الكريم ومعاني كلماته','المس الآية لتقرأ تفسيرها، أو المس الكلمة لتعرف معناها وجذرها، وأنت في مكانك من المصحف.','search','نتائج البحث عن كلمة في القرآن الكريم',[
('h','التفاسير المتوفرة، ومتى تختار كلًّا منها'),
('t',['التفسير','يناسبك حين تريد'],[
 ['التفسير الميسّر','معنى الآية في عبارة قصيرة واضحة، وهو بداية جيدة'],['تفسير السعدي','شرحًا سهلًا يبيّن المعنى والهداية'],['تفسير ابن كثير','تفسير الآية بالقرآن والحديث وأقوال السلف'],['تفسير الطبري','الروايات وأقوال المفسّرين الأوائل بتوسّع'],['تفسير القرطبي','أحكام الآيات الفقهية'],['تفسير البغوي','تفسيرًا متوسط الطول يعتمد على المأثور']]),
('p','يمكنك أن تقارن بين تفسيرين للآية الواحدة، وأن تكبّر الخط، وأن تستمع إلى التفسير بصوت هاتفك. وتستطيع تنزيل التفسير كاملًا لتقرأه دون اتصال.'),
('h','معاني كلمات القرآن'),
('p','حين تلمس كلمة ترى معناها، وجذرها، وصيغتها، وأجزاءها، وسائر المواضع التي ورد فيها الجذر نفسه. ومعاني الكلمات الغريبة من كتاب «السراج في بيان غريب القرآن».'),
('h','البحث في القرآن الكريم'),
('ul',['بالكلمة، ولا تحتاج إلى كتابة التشكيل.','بالعبارة كما هي.','بالجذر، فتظهر لك كل الكلمات المشتقة منه.','باسم السورة ورقم الآية، مثل «البقرة ٢٥٥».','بالصوت، فتنطق كلمة أو جزءًا من آية.']),
('p','ويمكنك أن تحصر البحث في سورة أو جزء، وأن تبحث في التفاسير والترجمات التي قرأتها أو نزّلتها.'),
('h','ترجمات المعاني'),
('p','يعرض التطبيق أيضًا ترجمات لمعاني القرآن الكريم بالإنجليزية، ويمكنك إظهار الترجمة تحت كل آية.')],
[('أي تفسير أبدأ به؟','التفسير الميسّر: عبارته قصيرة وواضحة، ويمكنك الانتقال إلى غيره من نافذة التفسير نفسها.'),
('هل يعمل التفسير بدون إنترنت؟','نعم، بعد تنزيل التفسير الذي تختاره.'),
('هل يعرض التطبيق إعراب القرآن؟','يعرض صيغة الكلمة وأجزاءها من الناحية الصرفية، وليس إعرابًا كاملًا للآية.')]),
'en':('Tafsir and word meanings','Quran app with tafsir and word meanings | AlMushaf','Open six classic Arabic tafsirs beside any ayah, tap a word for its meaning and root, read English translations, and search the Quran by root. Free, no ads.',
'Quran tafsir and word meanings beside the page','Tap an ayah to read its tafsir, or a word to see its meaning and root, without losing your place in the mushaf.','search','Search results for a word in the Quran',[
('h','The tafsirs, and when to choose each one'),
('p','These six works are in Arabic:'),
('t',['Tafsir','Choose it for'],[
 ['Al-Muyassar','The meaning of an ayah in a short, clear statement; a good place to start'],['As-Sa’di','An easy explanation of the meaning and its guidance'],['Ibn Kathir','Explanation through the Quran, hadith and the early generations'],['At-Tabari','Narrations and early opinions at length'],['Al-Qurtubi','The legal rulings drawn from ayat'],['Al-Baghawi','A medium-length tafsir based on narrations']]),
('p','You can compare two works on the same ayah, enlarge the text, and listen to the tafsir in your phone’s own voice. Download a whole work to read it offline.'),
('h','Quran word meanings'),
('p','Touch a word to see its meaning in English, its pronunciation, root, form and parts, and the other places in the Quran where the same root appears.'),
('h','Search the Quran'),
('ul',['By word, with no need to type diacritics.','By exact phrase.','By root, to find every word derived from it.','By reference, such as 2:255 or “Al-Baqarah 255”.','By voice: say a word or part of an ayah.']),
('p','You can limit a search to one surah or juz, and search the tafsirs and translations you have read or downloaded.'),
('h','English translations'),
('p','Several English translations of the meanings of the Quran are available, and you can show a translation under each ayah.')],
[('Which tafsir should I start with?','Al-Muyassar, if you read Arabic: it is short and clear. If you do not, begin with an English translation.'),
('Does tafsir work offline?','Yes, once you have downloaded the work you want.'),
('Does the app give a full grammatical analysis?','It shows the form and parts of each word. It is not a complete i’rab of the ayah.')])}

G['khatmah']={
'ar':('ختم القرآن والورد اليومي','ختم القرآن: جدول ورد يومي وخطة ختمة | المصحف','كم صفحة تقرأ لتختم القرآن في شهر؟ جدول لختمة في ٧ أيام إلى سنة، وتطبيق مجاني يقسم لك الورد اليومي ويذكّرك به ويتابع ختمتك.',
'اختم القرآن بورد يومي يناسبك','مصحف المدينة ٦٠٤ صفحات. اختر المدة، واعرف نصيب كل يوم، ودع تطبيق المصحف يتابعه معك.','stats','إحصاءات القراءة في تطبيق المصحف',[
('h','جدول ختم القرآن: كم صفحة في اليوم؟'),
('t',['مدة الختمة','في اليوم تقريبًا','بعد كل صلاة تقريبًا'],[
 ['٧ أيام','٨٧ صفحة','١٨ صفحة'],['١٠ أيام','٦١ صفحة','١٣ صفحة'],['١٥ يومًا','٤١ صفحة','٩ صفحات'],['٣٠ يومًا','٢١ صفحة','٥ صفحات'],['٦٠ يومًا','١١ صفحة','٣ صفحات'],['٩٠ يومًا','٧ صفحات','صفحتان'],['سنة','صفحتان','']]),
('p','الأرقام مقرّبة إلى أعلى، على أساس ٦٠٤ صفحات وخمس صلوات في اليوم. ومن قرأ جزءًا كل يوم ختم في ثلاثين يومًا، والجزء نحو ٢٠ صفحة: أربع صفحات بعد كل صلاة.'),
('h','كيف يساعدك التطبيق؟'),
('ol',['أنشئ ختمة، وحدّد عدد الأيام، أو عدد الصفحات أو الأجزاء في اليوم.','يحسب التطبيق ورد كل يوم، ويعرضه في الشاشة الرئيسية وفي أداة على شاشة هاتفك.','اختر وقت التذكير.','إن فاتك يوم، وُزّع الباقي على الأيام التي بقيت.']),
('h','ختمة رمضان'),
('p','في التطبيق خطة جاهزة لشهر رمضان: ختمة بجزء كل يوم، أو ختمتان، أو الوتيرة التي تختارها. تبدأ الخطة بحسب تقويم أم القرى، ولك أن تقدّمها أو تؤخّرها يومًا بحسب رؤية الهلال في بلدك.'),
('h','خطط جاهزة أخرى'),
('ul',['سورة الكهف يوم الجمعة، قراءةً أو استماعًا.','سورة الملك قبل النوم، بشاشة خافتة، وتتوقف التلاوة عند نهاية السورة.','آية الكرسي وسور الإخلاص والفلق والناس.','آيات الرقية الشرعية وسورها متتابعة.']),
('h','للمداومة'),
('p','ضع هدفًا يوميًا بالدقائق، وتابع كم قرأت كل يوم، وكم يومًا داومت دون انقطاع. وإن كنت في بداية الطريق فابدأ بصفحتين في اليوم، ثم زد حين تعتاد.')],
[('كم صفحة أقرأ يوميًا لأختم القرآن في شهر؟','نحو ٢٠ صفحة في اليوم، أي جزء واحد، أو أربع صفحات بعد كل صلاة.'),
('ماذا لو تأخرت عن وردي؟','يوزّع التطبيق الصفحات الباقية على الأيام التي بقيت من ختمتك.'),
('هل يمكن أن أتابع أكثر من ختمة؟','نعم، ويمكنك تسمية كل ختمة لتميّزها.')]),
'en':('Khatmah planner','Khatmah planner: finish the Quran in 30 days | AlMushaf','How many pages a day to finish the Quran? See the table for 7 days to a year, then let this free app divide your khatmah, remind you and keep track.',
'Plan a khatmah and finish the Quran','The Madinah Mushaf has 604 pages. Choose how long to take, see your portion for each day, and let AlMushaf keep track.','stats','Reading statistics in AlMushaf',[
('h','How many pages a day to finish the Quran?'),
('t',['Finish in','Pages a day, about','After each prayer, about'],[
 ['7 days','87','18'],['10 days','61','13'],['15 days','41','9'],['30 days','21','5'],['60 days','11','3'],['90 days','7','2'],['1 year','2','']]),
('p','The figures are rounded up, from 604 pages and five prayers a day. Reading one juz a day completes the Quran in thirty days. A juz is about 20 pages, which is four pages after each prayer.'),
('h','How the app helps'),
('ol',['Start a khatmah and set the number of days, or the pages or juz you want to read a day.','The app works out each day’s portion and shows it on its home screen and in a widget on your phone.','Choose a time for your reminder.','If you miss a day, what is left is spread over the days that remain.']),
('h','A Ramadan khatmah'),
('p','A ready-made plan covers Ramadan: one khatmah at a juz a day, two khatmahs, or a pace you choose. It starts by the Umm al-Qura calendar, and you can move it a day earlier or later to match your local moon sighting.'),
('h','Other ready-made plans'),
('ul',['Surah al-Kahf on Friday, to read or listen to.','Surah al-Mulk before sleep, with a dimmed screen; the recitation stops at the end of the surah.','Ayat al-Kursi, al-Ikhlas, al-Falaq and an-Nas.','The ayat and surahs of ruqyah, one after another.']),
('h','Keeping it up'),
('p','Set a daily goal in minutes, see how long you read each day, and how many days you have read in a row. If you are just starting, try two pages a day and add more once it becomes a habit.')],
[('How many pages a day to finish the Quran in a month?','About 20 pages a day, which is one juz, or four pages after each prayer.'),
('What if I fall behind?','The app spreads the remaining pages over the days left in your khatmah.'),
('Can I follow more than one khatmah?','Yes, and you can name each one to tell them apart.')])}

G['memorise']={
'ar':('حفظ القرآن','برنامج حفظ القرآن ومراجعته بالتكرار | المصحف','احفظ القرآن الكريم بتكرار الآية وإخفاء النص، وراجع ما حفظت في مواعيد متباعدة، واختبر نفسك. تطبيق مجاني لأندرويد، بلا إعلانات.',
'احفظ القرآن وراجع ما حفظت','كرّر الآية مع القارئ، ثم أخفِ النص وسمّع لنفسك، ودع التطبيق يعيد إليك ما حفظت قبل أن تنساه.','player','مشغّل التلاوة وفيه خيارات تكرار الآية',[
('h','طريقة للحفظ خطوة بخطوة'),
('ol',['اختر مقطعًا قصيرًا، ثلاث آيات أو خمسًا، واستمع إليه مرة وأنت تنظر إلى الصفحة.','كرّر كل آية مع القارئ، واترك وقفة بعدها لتردّدها.','كرّر المقطع كله حتى تتصل الآيات في ذهنك.','فعّل وضع الحفظ ليختفي النص، وسمّع من ذاكرتك، والمس الآية لتكشفها عند الحاجة.','أضف السورة إلى خطة الحفظ لتعود إليك للمراجعة.']),
('h','التكرار كما تريده'),
('ul',['حدّد بداية المقطع ونهايته.','حدّد عدد مرات تكرار كل آية، وعدد مرات تكرار المقطع كله.','اترك وقفة بطول الآية لتقرأها بعد القارئ.','أبطئ التلاوة إن احتجت، أو اختر المصحف المعلّم لمحمود خليل الحصري.']),
('h','المراجعة المتباعدة'),
('p','تصبح كل صفحة في خطتك مقطعًا للمراجعة. بعد أن تسمّعه تحدد كيف كان حفظك: نسيت، أو صعب، أو جيد، أو سهل. فيعود إليك المقطع الذي نسيته قريبًا، ويتباعد موعد ما أتقنته. وبذلك تصرف وقتك فيما يحتاج إلى مراجعة.'),
('h','اختبر حفظك'),
('ul',['أكمل الآية.','ما الآية التالية؟','رتّب الآيات.','اختبار بآية من أي موضع في القرآن، تكشف ما قبلها وما بعدها.']),
('h','تابع تقدّمك'),
('p','يعرض التطبيق ما أتقنته من كل سورة وجزء، والمقاطع التي تحتاج إلى عمل أكثر. ويمكنك ضبط تذكير يومي للمراجعة، وحفظ خطتك في ملف احتياطي.'),
('p','والتطبيق معين على الحفظ، ولا يغني عن القراءة على معلّم متقن يصحّح لك التلاوة.')],
[('ما أفضل طريقة لتثبيت الحفظ؟','المراجعة المنتظمة على فترات متباعدة، مع التسميع من الذاكرة لا القراءة من المصحف فقط. وخطة الحفظ في التطبيق مبنية على ذلك.'),
('هل يناسب الأطفال؟','فيه تلاوة لمحمد صديق المنشاوي يردّد فيها الأطفال بعده، وتكرار ووقفات تساعد على الترديد.'),
('هل يصحّح التطبيق تلاوتي؟','لا. تسمّع لنفسك ثم تكشف النص لتتحقق.')]),
'en':('Memorising the Quran','Quran memorisation app with spaced review | AlMushaf','Memorise the Quran with ayah repetition, hidden text and self-tests, and review what you know at growing intervals. Free hifz app for Android, with no ads.',
'Memorise the Quran, and keep what you memorise','Repeat an ayah with the reciter, hide the text and recite from memory, then let the app bring it back before you forget.','player','The player, with options to repeat each ayah',[
('h','A step-by-step way to memorise'),
('ol',['Choose a short passage of three to five ayat and listen once while looking at the page.','Repeat each ayah with the reciter, with a pause after it to recite it back.','Repeat the whole passage until the ayat join up in your mind.','Turn on memorisation mode to hide the text, recite from memory, and tap an ayah to uncover it when you need to.','Add the surah to your memorisation plan so it comes back for review.']),
('h','Repetition the way you want it'),
('ul',['Set where the passage starts and ends.','Set how many times to repeat each ayah, and the whole passage.','Leave a pause as long as the ayah to recite after the reciter.','Slow the recitation down, or choose the teaching recitation of Mahmoud Khalil al-Husary.']),
('h','Spaced review'),
('p','Each page in your plan becomes a passage to review. After reciting it, you say how well you recalled it: forgot, hard, good or easy. A passage you forgot returns soon, and one you know well returns later. Your time goes to what needs it.'),
('h','Test yourself'),
('ul',['Complete the ayah.','Say what comes next.','Put the ayat in order.','Take an ayah from anywhere in the Quran and recall what is before and after it.']),
('h','See your progress'),
('p','The app shows what you hold firmly in each surah and juz, and the passages that need more work. You can set a daily reminder to review and save your plan in a backup file.'),
('p','The app is an aid. It does not replace reciting to a qualified teacher who can correct you.')],
[('What is the best way to retain what I memorise?','Regular review at growing intervals, reciting from memory instead of only reading. The app’s memorisation plan works this way.'),
('Is it suitable for children?','It includes a recitation by Mohamed Siddiq al-Minshawi with children repeating after him, as well as repetition and pauses for reciting back.'),
('Does the app correct my recitation?','No. You recite to yourself, then uncover the text to check.')])}

G['tajweed']={
'ar':('التجويد الملوّن','مصحف التجويد الملوّن مع شرح الأحكام | المصحف','مصحف التجويد الملوّن على هاتفك: ألوان للمدود والغنّة والقلقلة والتفخيم، والمس الحرف لتقرأ شرح الحكم. مع ملخص لأحكام النون الساكنة والمدود.',
'مصحف التجويد الملوّن مع شرح كل حكم','تلوّن الصفحة حروفها بحسب أحكام التلاوة. المس الحرف الملوّن لتعرف الحكم وتقرأ شرحه.','reader','صفحة من مصحف المدينة في تطبيق المصحف',[
('h','ماذا تعني الألوان؟'),
('p','في التطبيق دليل للألوان يوضّح هذه المجموعات:'),
('ul',['المد الطبيعي: حركتان.','المد الجائز: ٢ أو ٤ أو ٦ حركات.','المد الواجب: ٤ أو ٥ حركات.','المد اللازم: ٦ حركات.','الغنّة والإخفاء.','ما لا يُنطق، كهمزة الوصل والحرف المدغم.','القلقلة.','التفخيم.']),
('p','تُفعّل الألوان من إعدادات القراءة، وتعمل في صفحة المصحف وفي عرض الآيات المتتابعة. ويمكنك إيقافها متى شئت لتعود الصفحة بحبر واحد.'),
('h','أحكام النون الساكنة والتنوين'),
('t',['الحكم','الحروف التي تأتي بعدها','كيف تُقرأ'],[
 ['الإظهار','ء هـ ع ح غ خ','تُنطق النون واضحة بلا غنّة زائدة'],['الإدغام بغنّة','ي ن م و','تدخل النون في الحرف التالي مع غنّة'],['الإدغام بغير غنّة','ل ر','تدخل النون في الحرف التالي بلا غنّة'],['الإقلاب','ب','تُقلب النون ميمًا مخفاة مع الغنّة'],['الإخفاء الحقيقي','بقية الحروف، وهي ١٥ حرفًا','بين الإظهار والإدغام مع الغنّة']]),
('h','أحكام الميم الساكنة'),
('ul',['الإخفاء الشفوي: إذا جاءت بعدها الباء.','الإدغام الشفوي: إذا جاءت بعدها ميم.','الإظهار الشفوي: مع بقية الحروف.']),
('h','القلقلة'),
('p','حروفها خمسة: ق ط ب ج د. إذا سكن واحد منها خرج صوته بنبرة خفيفة.'),
('h','كيف تتعلّم من المصحف الملوّن؟'),
('ol',['ابدأ بحكم واحد، كالغنّة، وتتبّع لونه في صفحة واحدة.','المس الحرف واقرأ شرحه وأمثلته.','استمع إلى الآية من المصحف المعلّم للحصري، ثم ردّدها.','انتقل إلى الحكم التالي حين تعتاد الأول.']),
('p','والتجويد يُؤخذ بالتلقّي، فاجعل الألوان معينة لك مع القراءة على معلّم.')],
[('كيف أُظهر ألوان التجويد؟','افتح إعدادات القراءة وأنت في المصحف، وفعّل «ألوان التجويد».'),
('هل يمكن إخفاء الألوان؟','نعم، في أي وقت، ويعود النص بلون واحد.'),
('هل يعمل المصحف الملوّن بدون إنترنت؟','نعم للصفحات التي نُزّلت بالألوان. وتُنزَّل الصفحة الملوّنة حين تفتحها.')]),
'en':('Colour-coded tajweed','Tajweed Quran app: colour-coded with rules | AlMushaf','Read a colour-coded tajweed Quran and tap any coloured letter to learn its rule. Includes a short guide to noon sakinah, madd and qalqalah. Free, no ads.',
'Colour-coded tajweed, with every rule explained','The page colours its letters by the rules of recitation. Tap a coloured letter to see the rule and read about it.','reader','A page of the Madinah Mushaf in AlMushaf',[
('h','What the colours mean'),
('p','A colour guide in the app covers these groups:'),
('ul',['Natural madd: 2 counts.','Permissible madd: 2, 4 or 6 counts.','Obligatory madd: 4 or 5 counts.','Necessary madd: 6 counts.','Ghunnah and ikhfa.','Letters that are not pronounced, such as hamzat al-wasl and a merged letter.','Qalqalah.','Tafkhim, the heavy letters.']),
('p','Turn the colours on in the reading settings. They work on the mushaf page and in the ayah-by-ayah view, and you can turn them off at any time to return to plain ink.'),
('h','Rules of noon sakinah and tanween'),
('t',['Rule','When followed by','How it is read'],[
 ['Izhar','ء هـ ع ح غ خ','The noon is pronounced clearly, without extra ghunnah'],['Idgham with ghunnah','ي ن م و','The noon merges into the next letter with ghunnah'],['Idgham without ghunnah','ل ر','The noon merges into the next letter without ghunnah'],['Iqlab','ب','The noon changes to a hidden meem with ghunnah'],['Ikhfa','The other 15 letters','Between izhar and idgham, with ghunnah']]),
('h','Rules of meem sakinah'),
('ul',['Ikhfa shafawi: when followed by baa.','Idgham shafawi: when followed by meem.','Izhar shafawi: with all the other letters.']),
('h','Qalqalah'),
('p','It has five letters: ق ط ب ج د. When one of them carries a sukoon, its sound is released with a slight echo.'),
('h','How to learn from a coloured mushaf'),
('ol',['Start with one rule, such as ghunnah, and follow its colour through a single page.','Tap the letter and read the explanation and examples.','Listen to the ayah in al-Husary’s teaching recitation, then repeat it.','Move on to the next rule once the first feels natural.']),
('p','Tajweed is learned by hearing and reciting, so let the colours support your lessons with a teacher.')],
[('How do I show the tajweed colours?','Open the reading settings while you are in the mushaf and turn on “Tajweed colours”.'),
('Can I hide the colours?','Yes, at any time. The text returns to one colour.'),
('Does the coloured mushaf work offline?','Yes, for pages that have been downloaded in colour. A coloured page is downloaded when you open it.')])}

H={
'ar':dict(h='تطبيق القرآن الكريم لمن يريد أن يقرأ بهدوء',p=['«المصحف» تطبيق مجاني لأندرويد لقراءة القرآن الكريم كاملًا برواية حفص عن عاصم، كما هو في مصحف المدينة النبوية. تقرأ فيه الصفحة كما طُبعت، وتستمع إلى التلاوة، وتفتح تفسير الآية ومعاني كلماتها من المكان نفسه.','يعمل دون إنترنت بعد تنزيل ما تحتاج إليه، ولا يعرض إعلانات، ولا يطلب منك حسابًا. وهذه الصفحات تشرح ما فيه بالتفصيل:'],crumb='المصحف',more='اقرأ أيضًا',qa='أسئلة شائعة'),
'en':dict(h='A Quran app for reading in peace',p=['AlMushaf is a free Android app for reading the complete Quran in the reading of Hafs from Asim, as it appears in the Madinah Mushaf. Read the page as printed, listen to the recitation, and open the tafsir and word meanings from the same place.','It works offline once you have downloaded what you need, shows no ads and asks for no account. These pages explain what it does in detail:'],crumb='AlMushaf',more='Read next',qa='Questions')}
