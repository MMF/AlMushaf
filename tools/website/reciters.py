# -*- coding: utf-8 -*-
"""Reciter pages: a short biography, only with facts found in the cited source (read 16 December 2026).

Key: nameEn in the app's reciters.json -> (page address, Arabic, English), each (biography, source name, source link).
Where sources disagree (a birth date, a nationality), the point is left out.
"""
W_AR = 'ويكيبيديا العربية'
W_EN = 'Wikipedia'
A = 'https://ar.wikipedia.org/wiki/'
E = 'https://en.wikipedia.org/wiki/'
W_AR_EN = 'Arabic Wikipedia'

R = {
    'AbdulBaset AbdulSamad': ('abdul-basit',
        ('قارئ مصري (1927–1988). دخل الإذاعة المصرية سنة 1951، وعُيّن قارئًا لمسجد الإمام الشافعي سنة 1952، ثم لمسجد الإمام الحسين سنة 1958. وكان أول نقيب لقرّاء مصر سنة 1984.', W_AR, A + 'عبد_الباسط_عبد_الصمد'),
        ('An Egyptian reciter (1927–1988). He joined Egyptian Radio in 1951, recited at the Imam al-Shafi’i and al-Hussein mosques in Cairo, and in 1984 became the first president of Egypt’s syndicate of Quran reciters.', W_EN, E + "Abdul_Basit_'Abd_us-Samad")),
    'Abdur-Rahman as-Sudais': ('as-sudais',
        ('إمام وخطيب المسجد الحرام في مكة المكرمة، ورئيس الشؤون الدينية في المسجد الحرام والمسجد النبوي. عُيّن إمامًا للحرم المكي سنة 1404هـ.', W_AR, A + 'عبد_الرحمن_السديس'),
        ('Chief imam of the Grand Mosque in Makkah. In 2005 the Dubai International Holy Quran Award named him its Islamic Personality of the Year.', W_EN, E + 'Abdul-Rahman_Al-Sudais')),
    'Abu Bakr al-Shatri': ('abu-bakr-al-shatri',
        ('قارئ للقرآن الكريم من مواليد 1970، يقيم في جدة.', W_AR, A + 'أبو_بكر_الشاطري'),
        ('A Quran reciter and imam, born in 1970.', W_EN, E + 'Abu_Bakr_ash-Shatry')),
    'Ali Jaber': ('ali-jaber',
        ('إمام الحرم المكي بين سنتي 1401 و1409هـ على فترتين، ومدرّس الفقه المقارن في جامعة الملك عبد العزيز بجدة. توفي سنة 1426هـ (2005م).', W_AR, A + 'علي_عبد_الله_جابر'),
        ('An imam of the Grand Mosque in Makkah and a lecturer in comparative jurisprudence at King Abdulaziz University in Jeddah. He died in 2005.', W_EN, E + 'Ali_Abdullah_Jaber')),
    'Fares Abbad': ('fares-abbad',
        ('قارئ يمني من مواليد 1980، تخرّج من حلقات التحفيظ في مسجد بلال بن رباح بصنعاء.', W_AR, A + 'فارس_عباد'),
        ('A Yemeni reciter, born in 1980, who learned the Quran in the study circles of the Bilal ibn Rabah mosque in Sanaa.', W_AR_EN, A + 'فارس_عباد')),
    'Hani ar-Rifai': ('hani-ar-rifai',
        ('إمام وخطيب جامع العناني في جدة، ولد فيها سنة 1974، وتخرّج في الدراسات الإسلامية من جامعة الملك عبد العزيز. سجّل المصحف المرتّل كاملًا برواية حفص عن عاصم مرتين.', 'صحيفة الوطن', 'https://www.alwatan.com.sa/article/1009033'),
        ('Imam of the al-Anani mosque in Jeddah, where he was born in 1974. He graduated in Islamic studies from King Abdulaziz University and has recorded the complete murattal Quran twice.', 'Al-Watan newspaper (in Arabic)', 'https://www.alwatan.com.sa/article/1009033')),
    'Jamaan al-Osaimi': ('jamaan-al-osaimi',
        ('قارئ وإمام جامع الملك فهد بحي المعذر في الرياض، مجاز بروايتي شعبة وحفص عن عاصم.', W_AR, A + 'جمعان_حمود_العصيمي'),
        ('A reciter and the imam of the King Fahd mosque in al-Maathar, Riyadh, with an ijazah in both narrations from Asim: Shu’bah and Hafs.', W_AR_EN, A + 'جمعان_حمود_العصيمي')),
    'Khalifah Al Tunaiji': ('khalifah-al-tunaiji',
        ('قارئ إماراتي، حفظ القرآن في مركز الذيد لتحفيظ القرآن الكريم وعمره 13 سنة. أُجيز في رواية حفص عن عاصم، وشارك في تحكيم مسابقات قرآنية محلية ودولية، وهو مهندس مدني.', 'موقع مداد', 'https://midad.com/scholar/666'),
        ('An Emirati reciter who memorised the Quran at thirteen in the al-Dhaid centre. He holds an ijazah in Hafs from Asim, has judged local and international Quran competitions, and is a civil engineer.', 'Midad (in Arabic)', 'https://midad.com/scholar/666')),
    'Maher al-Muaiqly': ('maher-al-muaiqly',
        ('إمام وخطيب المسجد الحرام في مكة المكرمة، حاصل على الدكتوراه من جامعة أم القرى. ألقى خطبة عرفة لعام 1445هـ (2024م).', W_AR, A + 'ماهر_المعيقلي'),
        ('An imam and preacher of the Grand Mosque in Makkah. He delivered the Hajj sermon in 2024.', W_EN, E + "Maher_al-Mu'aiqly")),
    'Mahmoud Khalil Al-Husary': ('mahmoud-khalil-al-husary',
        ('قارئ مصري (1917–1980)، وشيخ عموم المقارئ المصرية الأسبق. أجاد القراءات العشر، وله مصاحف مسجّلة بروايات مختلفة.', W_AR, A + 'محمود_خليل_الحصري'),
        ('An Egyptian reciter and scholar of the readings (1917–1980). He was the first to record the complete Quran in the murattal style and is known for his teaching of tajweed.', W_EN, E + 'Mahmoud_Khalil_Al-Hussary')),
    'Mishari Rashid al-`Afasy': ('mishari-al-afasy',
        ('إمام المسجد الكبير في الكويت، وخطيب في وزارة الأوقاف والشؤون الإسلامية، وله إصدارات قرآنية كثيرة.', W_AR, A + 'مشاري_العفاسي'),
        ('A Kuwaiti reciter and imam. He studied at the College of the Holy Quran in the Islamic University of Madinah, specialising in the ten readings and tafsir.', W_EN, E + 'Mishari_bin_Rashid_Alafasy')),
    'Mohamed Siddiq al-Minshawi': ('mohamed-siddiq-al-minshawi',
        ('قارئ مصري (1920–1969)، قرأ في الإذاعة المصرية، وسجّل المصحف المرتّل برواية حفص عن عاصم.', W_AR, A + 'محمد_صديق_المنشاوي'),
        ('An Egyptian reciter (1920–1969), appointed to Egyptian Radio in 1953 and known for the emotion in his recitation.', W_EN, E + 'Muhammad_Siddiq_Al-Minshawi')),
    'Muhammad Ayyub': ('muhammad-ayyub',
        ('إمام المسجد النبوي بين سنتي 1410 و1417هـ، ثم في رمضان 1436هـ. ولد بمكة المكرمة سنة 1372هـ، ونال الدكتوراه سنة 1408هـ، وتوفي سنة 1437هـ (2016م).', W_AR, A + 'محمد_أيوب'),
        ('An imam of the Prophet’s Mosque in Madinah between 1990 and 1997, and again in 2015. He taught tafsir at the Islamic University of Madinah and sat on the scholarly committee of the King Fahd Complex. He died in 2016.', W_EN, E + 'Muhammad_Ayyub')),
    'Muhammad al-Tablawi': ('muhammad-al-tablawi',
        ('قارئ مصري (1934–2020) من مواليد مركز تلا بمحافظة المنوفية.', W_AR, A + 'محمد_محمود_الطبلاوي'),
        ('An Egyptian reciter (1934–2020) who headed the Egyptian syndicate of Quran reciters and judged international Quran competitions.', W_EN, E + 'Mohamed_Mahmoud_al-Tablawi')),
    'Sa`ud ash-Shuraym': ('saud-ash-shuraym',
        ('إمام وخطيب المسجد الحرام من سنة 1412 إلى 1444هـ، وعميد كلية الدراسات القضائية والأنظمة في جامعة أم القرى سابقًا.', W_AR, A + 'سعود_الشريم'),
        ('A former imam and Friday preacher of the Grand Mosque in Makkah, with a doctorate in Islamic jurisprudence from Umm al-Qura University.', W_EN, E + 'Saud_Al-Shuraim')),
    'Saad al-Ghamdi': ('saad-al-ghamdi',
        ('إمام وقارئ للقرآن الكريم من المنطقة الشرقية في السعودية.', W_AR, A + 'سعد_الغامدي'),
        ('A Quran reciter who has led prayers as a guest imam in the Prophet’s Mosque and served as an imam to Muslim communities in several countries.', W_EN, E + 'Saad_al_Ghamdi')),
    'Salah al-Budair': ('salah-al-budair',
        ('إمام وخطيب المسجد النبوي، ولد سنة 1390هـ (1970م) في الهفوف بمحافظة الأحساء.', W_AR, A + 'صلاح_البدير'),
        ('An imam of the Prophet’s Mosque in Madinah. He led the Tarawih prayers in the Grand Mosque in Makkah from 2005 to 2006.', W_EN, E + 'Salah_Al_Budair')),
    'Yasser Ad Dussary': ('yasser-ad-dussary',
        ('إمام وخطيب المسجد الحرام، من مواليد محافظة الخرج سنة 1980، وأحد أئمة الحرم المكي منذ سنة 2019.', W_AR, A + 'ياسر_الدوسري'),
        ('One of the imams of the Grand Mosque in Makkah since 2019. He led the Ramadan night prayers there from 2015, and was an imam in Riyadh before that.', W_EN, E + 'Yasir_al-Dawsari')),
}
