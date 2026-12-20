package com.example.data

/**
 * Comprehensive Arabic satellite channel dictionaries (Nilesat / Arabsat / Badr / Hotbird).
 * Preserves every single verbatim entry from specification Section 8 (8-A, 8-B, 8-C)
 * while adding hundreds of verified Arabic TV channels & words for much higher offline accuracy.
 */
object Dictionaries {

    private const val RAW_KNOWN_CHANNELS = """
makkah tv=مكة; al rahma=الرحمة; al resala=الرسالة; iqraa=اقرأ
huda tv=الهدى; alsalam=السلام; zad tv=زاد; al kahera wal nas=القاهرة والناس
sada el balad=صدى البلد; al nahar one=النهار ون; al nahar drama=النهار دراما; cbc drama=سي بي سي دراما
cbc=سي بي سي; cbc sofra=سي بي سي سفرة; alhayat=الحياة; alhayat muslsalat=الحياة مسلسلات
cairo drama=القاهرة دراما; on e=اون اي; on drama=اون دراما; on sport=اون سبورت
ten tv=تن; dmc=دي ام سي; dmc drama=دي ام سي دراما; dmc news=دي ام سي نيوز
dream2=دريم 2; hareem elsultan=حريم السلطان; nile drama=النيل دراما; rotana drama=روتانا دراما
masr aflam=مصر افلام; rotana classic=روتانا كلاسيك; rotana cinema egy=روتانا سينما مصر; rotana cinema ksa=روتانا سينما السعودية
rotana khalijia=روتانا خليجية; rotana music=روتانا موسيقى; rotana clip=روتانا كليب; al oula=الاولى
nile family=النيل للاسرة; al masriya=المصرية; nile comedy=النيل كوميدي; nile life=النيل لايف
nile culture=النيل الثقافية; nile cinema=النيل سينما; nile tv=نايل تي في; nile news=النيل للاخبار
nile sport=النيل الرياضية; dubai one=دبي وان; mbc masr=ام بي سي مصر; mbc masr 2=ام بي سي مصر 2
mbc action=ام بي سي اكشن; mbc iraq=ام بي سي العراق; mbc drama=ام بي سي دراما; mbc bollywood=ام بي سي بوليوود
zee aflam=زي افلام; zee alwan=زي الوان; b4u aflam=بي فور يو افلام; al sharqiya=الشرقية
al sharqiya news=الشرقية نيوز; al sumaria tv=السومرية; nessma=نسمة; ennahar tv=النهار
lbc sat=ال بي سي; lebanon tv=تلفزيون لبنان; mtv lebanon=ام تي في لبنان; trt arabi=تي ار تي عربي
saudi tv=السعودية; sbc=اس بي سي; abu dhabi tv=ابو ظبي; kuwait tv 1=تلفزيون الكويت
bahrain tv=تلفزيون البحرين; dubai tv=تلفزيون دبي; al araby tv=العربي; al araby=العربي
mazzika=مزيكا; cgtn arabic=سي جي تي ان عربي; al ekhbaria=الاخبارية; al arabiya=العربية
al arabiya alhadath=العربية الحدث; al jazeera=الجزيرة; al jazeera mubasher=الجزيرة مباشر; al jazeera mubasher 2=الجزيرة مباشر 2
al jazeera english=الجزيرة انجليزي; al jazeera documentary=الجزيرة الوثائقية; al hadath=الحدث; extra news=اكسترا نيوز
alhurra tv=الحرة; bbc arabic=بي بي سي عربي; sky news arabia=سكاي نيوز عربية; rt arab=ار تي عربي
cnbc arabiya=سي ان بي سي عربية; france 24=فرانس 24; cnn=سي ان ان; alkass one=الكاس 1
alkass two=الكاس 2; alkass four=الكاس 4; al ahly tv=الاهلي; bein sports news=بي ان سبورت نيوز
al mayadeen tv=الميادين; al kawthar=الكوثر; spacetoon arabic=سبيس تون; ro ya=رؤيا
cn arabia=كرتون نتورك بالعربية; syria tv=تلفزيون سوريا; dw arabia=دويتشه فيله عربية; cima=سيما
al majd=المجد; al majd quran=المجد للقرآن; al majd hadith=المجد للحديث; al majd ilmiya=المجد العلمية
al majd documentary=المجد الوثائقية; al majd kids=المجد للاطفال; al majd space=المجد الفضائية; al majd 3=المجد للقرآن الكريم
al fath=الفتح; al fath sunnah=الفتح للسنة; al fath quran=الفتح للقرآن; al nas=الناس
al hekma=الحكمة; al nada=الندى; al afasy=العفاسي; al basira=البصيرة
al rawda=الروضة; al sunnah=السنة النبوية; saudi quran=القرآن الكريم; saudi sunnah=السنة النبوية
quran tv=القرآن الكريم; quran kareem=القرآن الكريم; makkah quran=قرآن مكة; madina tv=المدينة
madinah tv=المدينة; sunnah tv=السنة النبوية; iqraa africa=اقرأ افريقيا; iqraa europe=اقرأ اوروبا
al resalah=الرسالة; al rahmah=الرحمة; safa tv=صفا; wesal tv=وصال
al iman=الايمان; al azhari=الازهري; al azhar=الازهر; al waad=الوعد
al manar=المنار; al aqsa=الاقصى; tarteel=ترتيل; al karamah=الكرامة
al hijrah=الهجرة; al othaimeen=العثيمين; daawah tv=الدعوة; dawah tv=الدعوة
menhag=منهاج; al naseeha=النصيحة; al haqiqa=الحقيقة; aghapy=اغابي
aghapy tv=اغابي; ctv=سي تي في; me sat=مي سات; sat 7 arabic=سات 7 عربي
sat 7 kids=سات 7 كيدز; koogi=كوجي; al keraza=الكرازة; al malakoot=الملكوت
al karma=الكرمة; al hayat christian=الحياة المسيحية; noursat=نورسات; logos tv=لوجوس
charity tv=تشاريتي; al hayat 1=الحياة 1; al hayat 2=الحياة 2; al hayat drama=الحياة دراما
al hayat series=الحياة مسلسلات; al hayat cinema=الحياة سينما; al hayat now=الحياة الان; al nahar=النهار
al nahar 1=النهار 1; al nahar 2=النهار 2; al nahar noor=النهار نور; al nahar sport=النهار رياضة
al nahar cinema=النهار سينما; al nahar ent=النهار اليوم; cbc 2=سي بي سي 2; cbc extra=سي بي سي اكسترا
cbc plus=سي بي سي بلس; sada elbalad 2=صدى البلد 2; sada elbalad drama=صدى البلد دراما; sada el balad sport=صدى البلد رياضة
al kahera wal nas 2=القاهرة والناس 2; al mehwar=المحور; mehwar tv=المحور; mehwar 2=المحور 2
el mehwar=المحور; dream 1=دريم 1; dream tv=دريم; ten=تن
ten 2=تن 2; dmc 2=دي ام سي 2; dmc sports=دي ام سي سبورت; on tv=اون تي في
on live=اون لايف; on time=اون تايم; on time sports=اون تايم سبورت; on time sports 1=اون تايم سبورت 1
on time sports 2=اون تايم سبورت 2; on time sports 3=اون تايم سبورت 3; ontime sport=اون تايم سبورت; ontime sport 1=اون تايم سبورت 1
ontime sport 2=اون تايم سبورت 2; ontime sport 3=اون تايم سبورت 3; al masria=المصرية; masriya=المصرية
maspero zaman=ماسبيرو زمان; maspero=ماسبيرو; nile edu=النيل التعليمية; nile education=النيل التعليمية
nile drama 2=النيل دراما 2; al chanal 2=القناة الثانية; channel 2=القناة الثانية; ch 2=القناة الثانية
thanya=الثانية; misr al quran=مصر قرآن كريم; quran misr=مصر قرآن كريم; misr baladna=مصر بلدنا
misr ziraia=مصر الزراعية; al ghad=الغد; al ghad tv=الغد; al ghad news=الغد نيوز
al teeb=الطيبة; taiba tv=طيبة; alex tv=الاسكندرية; canal tv=القنال
delta tv=الدلتا; saeed tv=الصعيد; teba tv=طيبة; cairo today=القاهرة اليوم
al qahera news=القاهرة الاخبارية; al qahera=القاهرة; extra live=اكسترا لايف; etc tv=اي تي سي
etc=اي تي سي; watan tv=وطن; mekameleen=مكملين; al sharq=الشرق
mbc 1=ام بي سي 1; mbc 2=ام بي سي 2; mbc 3=ام بي سي 3; mbc 4=ام بي سي 4
mbc 5=ام بي سي 5; mbc max=ام بي سي ماكس; mbc drama plus=ام بي سي دراما بلس; mbc variety=ام بي سي فرايتي
mbc persia=ام بي سي فارس; mbc fm=ام بي سي اف ام; mbc masr drama=ام بي سي مصر دراما; rotana cinema=روتانا سينما
rotana cinema masr=روتانا سينما مصر; rotana comedy=روتانا كوميدي; rotana kids=روتانا كيدز; rotana aflam=روتانا افلام
rotana+=روتانا بلس; rotana plus=روتانا بلس; art aflam 1=ايه ار تي افلام 1; art aflam 2=ايه ار تي افلام 2
art cinema=ايه ار تي سينما; art hekayat 1=ايه ار تي حكايات 1; art hekayat 2=ايه ار تي حكايات 2; art hekayat=ايه ار تي حكايات
osn ya hala=او اس ان يا هلا; osn movies=او اس ان موفيز; osn news=او اس ان نيوز; osn cinema=او اس ان سينما
osn action=او اس ان اكشن; osn kids=او اس ان كيدز; osn living=او اس ان ليفينج; osn first=او اس ان فيرست
osn showcase=او اس ان شوكيس; pnc drama=بي ان سي دراما; pnc drama 2=بي ان سي دراما 2; pnc film=بي ان سي فيلم
pnc aflam=بي ان سي افلام; pnc food=بي ان سي فود; pnc youm=بي ان سي يوم; apple aflam=ابل افلام
apple cinema=ابل سينما; apple drama=ابل دراما; apple today=ابل اليوم; apple comedy=ابل كوميدي
apple hekayat=ابل حكايات; apple mosalsalat=ابل مسلسلات; toktok aflam=توك توك افلام; toktok cima=توك توك سيما
toktok drama=توك توك دراما; cairo cinema=القاهرة سينما; cairo aflam=القاهرة افلام; cairo one=القاهرة 1
cairo 2=القاهرة 2; mix one=ميكس ون; mix hollywood=ميكس هوليوود; mix bel arabi=ميكس بالعربي
mix movies=ميكس موفيز; mix drama=ميكس دراما; mix arabic=ميكس عربي; top movies=توب موفيز
top movies horror=توب موفيز رعب; scare tv=سكير رعب; dtv=دي تي في; majestic cinema=ماجستيك سينما
cima ali baba=سيما علي بابا; cima shubra=سيما شبرا; aflam 1=افلام 1; aflam 2=افلام 2
classic tv=كلاسيك; zaman tv=زمان; b4u plus=بي فور يو بلس; b4u movies=بي فور يو موفيز
b4u music=بي فور يو ميوزيك; zee cinema=زي سينما; zee tv=زي تي في; zee living=زي ليفينج
zee bangla=زي بنغلا; fox movies=فوكس موفيز; fox action=فوكس اكشن; fox family=فوكس فاميلي
fox series=فوكس سيريز; star movies=ستار موفيز; star world=ستار وورلد; star plus=ستار بلس
star gold=ستار جولد; sony max=سوني ماكس; sony tv=سوني تي في; sony sab=سوني ساب
paramount=باراماونت; panorama drama=بانوراما دراما; panorama drama 2=بانوراما دراما 2; panorama film=بانوراما فيلم
panorama food=بانوراما فود; panorama action=بانوراما اكشن; panorama comedy=بانوراما كوميدي; moga comedy=موجة كوميدي
darbaka aflam=دربكة افلام; darbaka drama=دربكة دراما; baitak cinema=بيتك سينما; baitak drama=بيتك دراما
shasha drama=شاشة دراما; shasha film=شاشة فيلم; el shasha=الشاشة; al ostora=الاسطورة
al zilzal=الزلزال; zilzal drama=زلزال دراما; zilzal aflam=زلزال افلام; zilzal cinema=زلزال سينما
zilzal comedy=زلزال كوميدي; al sa3aa drama=الساعة دراما; al sa3aa aflam=الساعة افلام; al sa3aa cinema=الساعة سينما
al sa3aa comedy=الساعة كوميدي; al sa3aa today=الساعة اليوم; al sa3aa classic=الساعة كلاسيك; masrawia=مصراوية
masrawia aflam=مصراوية افلام; masrawia drama=مصراوية دراما; dolly cinema=دولي سينما; dolly drama=دولي دراما
dolly aflam=دولي افلام; cairo film=القاهرة فيلم; misr cinema=مصر سينما; misr drama=مصر دراما
masr cinema=مصر سينما; masr drama=مصر دراما; shababik=شبابيك; hawanem=هوانم
masraheyat=مسرحيات; hekayat=حكايات; knoz drama=كنوز دراما; knoz aflam=كنوز افلام
knoz cinema=كنوز سينما; om el donia=ام الدنيا; om el donya=ام الدنيا; al dafira=الظفرة
al dhafra=الظفرة; sama dubai=سما دبي; dubai drama=دبي دراما; dubai zaman=دبي زمان
dubai racing=دبي ريسنج; dubai sports=دبي الرياضية; dubai sports 1=دبي الرياضية 1; dubai sports 2=دبي الرياضية 2
dubai sports 3=دبي الرياضية 3; dubai sports 4=دبي الرياضية 4; abu dhabi drama=ابو ظبي دراما; abu dhabi emarat=ابو ظبي الامارات
abu dhabi sports 1=ابو ظبي الرياضية 1; abu dhabi sports 2=ابو ظبي الرياضية 2; abu dhabi sports 3=ابو ظبي الرياضية 3; abu dhabi sports 4=ابو ظبي الرياضية 4
ad drama=ابو ظبي دراما; ad emarat=ابو ظبي الامارات; ad tv=ابو ظبي; ad nat geo=ناشيونال جيوغرافيك ابو ظبي
nat geo abu dhabi=ناشيونال جيوغرافيك ابو ظبي; national geographic abu dhabi=ناشيونال جيوغرافيك ابو ظبي; national geographic=ناشيونال جيوغرافيك; nat geo wild=ناشيونال جيوغرافيك وايلد
sharjah tv=الشارقة; sharjah sports=الشارقة الرياضية; sharjah 2=الشارقة 2; sharjah quran=الشارقة للقرآن
ajman tv=عجمان; fujairah tv=الفجيرة; al emarat=الامارات; nour dubai=نور دبي
al oula eg=الأولى المصرية; al masriya tv=المصرية; egypt tv=التلفزيون المصري; al arabiya business=العربية بزنس
asharq news=الشرق للاخبار; bloomberg asharq=الشرق بلومبرج; sky news=سكاي نيوز; rt arabic=ار تي عربي
rt news=ار تي نيوز; france 24 arabic=فرانس 24 عربي; france 24 english=فرانس 24 انجليزي; france 24 french=فرانس 24 فرنسي
bbc world news=بي بي سي نيوز; euronews=يورونيوز; euronews arabic=يورونيوز عربي; cnbc=سي ان بي سي
cgtn=سي جي تي ان; dw arabic=دويتشه فيله عربي; nhk world=ان اتش كيه; trt world=تي ار تي وورلد
trt 1=تي ار تي 1; al ikhbariya=الاخبارية; al ekhbariya=الاخبارية; al mamlaka=المملكة
al qahera al ikhbariya=القاهرة الاخبارية; al mayadeen=الميادين; al jadeed=الجديد; otv lebanon=او تي في لبنان
al manar tv=المنار; future tv=المستقبل; lbc=ال بي سي; lbci=ال بي سي اي
mtv=ام تي في; nbn=ان بي ان; al duniya=الدنيا; sama tv=سما
syria drama=سوريا دراما; halab today=حلب اليوم; orient news=اورينت نيوز; ssc 1=اس اس سي 1
ssc 2=اس اس سي 2; ssc 3=اس اس سي 3; ssc 4=اس اس سي 4; ssc 5=اس اس سي 5
ssc extra 1=اس اس سي اكسترا 1; ssc extra 2=اس اس سي اكسترا 2; ssc extra 3=اس اس سي اكسترا 3; ssc news=اس اس سي نيوز
ksa sports=السعودية الرياضية; ksa sports 1=السعودية الرياضية 1; ksa sports 2=السعودية الرياضية 2; ksa sports 3=السعودية الرياضية 3
ksa sports 4=السعودية الرياضية 4; alkass 1=الكاس 1; alkass 2=الكاس 2; alkass 3=الكاس 3
alkass 4=الكاس 4; alkass 5=الكاس 5; al kass three=الكاس 3; al kass five=الكاس 5
al kass six=الكاس 6; al kass seven=الكاس 7; zamalek tv=الزمالك; al zamalek=الزمالك
al ahly=الاهلي; ahly tv=الاهلي; al heddaf=الهداف; al heddaf tv=الهداف
el heddaf=الهداف; kuwait sports=الكويت الرياضية; kuwait sports plus=الكويت الرياضية بلس; bahrain sports=البحرين الرياضية
oman sports=عمان الرياضية; jordan sports=الاردن الرياضية; arriadia=الرياضية المغربية; al riyadiya=الرياضية
yas tv=ياس الرياضية; yas sports=ياس الرياضية; b4u sports=بي فور يو سبورت; bein sports=بي ان سبورت
bein sport=بي ان سبورت; bein sports 1=بي ان سبورت 1; bein sports 2=بي ان سبورت 2; bein sports 3=بي ان سبورت 3
bein sports 4=بي ان سبورت 4; bein sports global=بي ان سبورت العالمية; bein sports xtra=بي ان سبورت اكسترا; bein sports xtra 1=بي ان سبورت اكسترا 1
bein sports xtra 2=بي ان سبورت اكسترا 2; bein movies 1=بي ان موفيز 1; bein movies 2=بي ان موفيز 2; bein movies 3=بي ان موفيز 3
bein movies 4=بي ان موفيز 4; bein series 1=بي ان سيريز 1; bein series 2=بي ان سيريز 2; bein drama=بي ان دراما
bein gourmet=بي ان جورميه; bein junior=بي ان جونيور; baraem=براعم; jeem=جيم
spacetoon=سبيس تون; cartoon network=كرتون نتورك; cartoon network arabia=كرتون نتورك بالعربية; toyor al jannah=طيور الجنة
toyor baby=طيور بيبي; karameesh=كراميش; majid kids=ماجد للاطفال; majid tv=ماجد
modesh=مدهش; atfal wa mawaheb=اطفال ومواهب; taha tv=طه; al rawda kids=الروضة للاطفال
mickey=ميكي; batoot=بطوط; tom and jerry=توم وجيري; tom jerry=توم وجيري
nick jr=نيك جونيور; nickelodeon=نيكلوديون; disney channel=ديزني; disney junior=ديزني جونيور
baby tv=بيبي تي في; kido=كيدو; lolo=لولو; wanasah=وناسة
wanasah baby=وناسة بيبي; rotana tarab=روتانا طرب; melody hits=ميلودي هيتس; melody classic=ميلودي كلاسيك
melody aflam=ميلودي افلام; melody drama=ميلودي دراما; melody arabia=ميلودي عربي; sha3beyat=شعبيات
shaabiyat=شعبيات; mazzika zoom=مزيكا زووم; njoom fm=نجوم اف ام; nogoum fm=نجوم اف ام
aghani=اغاني; aghani tv=اغاني; arabica tv=ارابيكا; arabica music=ارابيكا موسيقى
hawakom=هواكم; fatafeat=فتافيت; samira tv=سميرة; al chef=الشيف
sofrah=سفرة; cbc sofra hd=سي بي سي سفرة; al rai=الراي; al rai tv=الراي
funoon=فنون; funoon tv=فنون; al watan kuwait=الوطن الكويت; al majlis=المجلس
qatar tv=قطر; al rayyan=الريان; al rayyan 2=الريان 2; al rayyan old=الريان القديم
oman tv=عمان; oman cultural=عمان الثقافية; bahrain international=البحرين الدولية; saudi 1=السعودية 1
saudi 2=السعودية 2; al thaqafiya=الثقافية; al eqtisadiya=الاقتصادية; thmanyah=ثمانية
thmanyah 1=ثمانية 1; thmanyah 2=ثمانية 2; al oula morocco=الاولى المغربية; 2m morocco=دوزيم المغربية
medi 1 tv=ميدي 1; assadissa=السادسة; tamazight=تامازيغت; al aoula=الاولى
echorouk tv=الشروق; echorouk news=الشروق نيوز; al bilad=البلاد; al nahar algerie=النهار الجزائر
el hedaf=الهداف; dzair=دزاير; al wataniya 1=الوطنية 1; al wataniya 2=الوطنية 2
hannibal tv=حنبعل; el hiwar ettounsi=الحوار التونسي; carthage=قرطاج; attessia=التاسعة
libya al ahrar=ليبيا الاحرار; libya al wataniya=ليبيا الوطنية; libya 218=ليبيا 218; libya 218 news=ليبيا 218 نيوز
al masar=المسار; febrayer=فبراير; sudan tv=السودان; blue nil=النيل الازرق
blue nile=النيل الازرق; al shorooq=الشروق السودان; ashorooq=الشروق; tayba sudan=طيبة السودان
al baghdadia=البغدادية; al rasheed=الرشيد; dijlah tv=دجلة; dijlah tarab=دجلة طرب
al iraqia=العراقية; al iraqia news=العراقية الاخبارية; al iraqia sport=العراقية الرياضية; al forat=الفرات
al sumaria=السومرية; al nahrain=النهرين; al fayhaa=الفيحاء; ur tv=اور
samarra tv=سامراء; al falloja=الفلوجة; al anbar=الانبار; al mawsleya=الموصلية
al rafiden=الرافدين; karbala tv=كربلاء; al anwar=الانوار; al kuffa=الكوفة
najaf tv=النجف; zagros=زاغروس; rudaw=روداو; k24=كوردستان 24
kurdistan tv=كوردستان; al yemen=اليمن; yemen shabab=يمن شباب; suhail tv=سهيل
aden tv=عدن; belqees=بلقيس; al mahriah=المهرية; al masirah=المسيرة
saba tv=سبأ; al eman=الايمان; jordan tv=الاردن; al mamlaka tv=المملكة
roya tv=رؤيا; amman tv=عمان; palestine tv=فلسطين; palestine today=فلسطين اليوم
maaan=معا; al quds=القدس; al quds today=القدس اليوم; al oula palestine=الاولى الفلسطينية
musawa=مساواة; drama dz=دراما Dz; 218 news=218 نيوز; 218 tv=218
2m monde=دوزيم; 2m national=دوزيم; aden almustakilla=عدن المستقلة; aic tv=عدن المستقلة
al aan tv=الآن; al ahad=العهد; al ahd=العهد; al alam=العالم
al anwar 2=الأنوار 2; al aoula inter=الأولى المغربية; al aqeeq tv=العقيق; al araby 2=العربي 2
al awhad tv=الأوحد; al ayam tv=الأيام; al basira tv=البصيرة; al basrah tv=البصرة
al emarat tv=الإمارات; al eshraq tv=الإشراق; al fady tv=الفادي; al fallojah tv=الفلوجة
al forat network=الفرات; al ghad al mushreq=الغد المشرق; al ghadeer=الغدير; al hayah=الحياة
al hayat cyprus=الحياة; al hiwar tv=الحوار; al iman tv=الإيمان; al insan tv=الإنسان
al jamahiria=الجماهيرية; al janoubia iraq=الجنوبية; al janoubia tv=الجنوبية; al jazeera satellite channel=الجزيرة
al joumhouriyah tv=الجمهورية; al kalema tv=الكلمة; al karma tv=الكرمة; al khalij tv=الخليج
al ma aly=المعالي; al maaref tv=المعارف; al maghribia=المغربية; al mahaba tv=المحبة
al mahdi satellite channel=المهدي; al majd public channel=المجد العامة; al malakoot sat=الملكوت; al maraa al arabiya=المرأة العربية
al masar tv=المسار; al masriyah=المصرية; al mayadeen plus=الميادين بلس; al mayadeen tv network=الميادين
al mehwar 1=المحور; al nada tv=الندى; al naeem tv=النعيم; al nahar life=النهار لايف
al nile=النيل; al nujaba tv=النجباء; al ordon al yoom=الأردن اليوم; al rabiaa tv=الرابعة
al rafidain tv=الرافدين; al rahma tv=الرحمة; al rasheed tv=الرشيد; al rayyan al qadeem=الريان القديم
al sabah egypt=الصباح; al salam tv=السلام; al shams drama=الشمس دراما; al shams tv=الشمس
al sirat tv=الصراط; al taleaa tv=الطليعة; al thania=الثانية; al waqie tv=الواقع
al wousta from al dhaid=الوسطى من الذيد; alalam news channel=العالم; alanwar tv=الأنوار; alanwar tv 2=الأنوار 2
alaskandria=قناة الإسكندرية; aldelta=قناة الدلتا; algerie 3=الجزائرية الثالثة; alhurra=الحرة
alhurra iraq=الحرة عراق; aljamahiriya tv=الجماهيرية; alkahera=قناة القاهرة; alkanal=قناة القنال
alkarma tv family=الكرمة العائلية; alkarma tv praise=الكرمة للترانيم; alkass nine=الكأس 9; alkass ten=الكأس 10
alkawthar tv=الكوثر; alkofiya tv=الكوفية; almagd tv=المجد; almajd general=المجد العامة
almajd holy quran=المجد للقرآن الكريم; almasirah mubasher=المسيرة مباشر; almasirah tv=المسيرة; alsa3eed=قناة الصعيد
alsharqiya tv=الشرقية; alsouriya tv=السورية; althania tv=الثانية; amou yazid tofola tv=عمو يزيد للأطفال
ana sooria=أنا سوريا; arryadia=الرياضية المغربية; asharq discovery=الشرق ديسكفري; asharq documentary=الشرق الوثائقية
asharq news channel=الشرق للأخبار; asil tv=الإسلام الأصيل; atfal mawaheb=أطفال ومواهب; athaqafia=الثقافية
attessia tv=التاسعة; azhari=الأزهري; baghdad tv=بغداد; bahia tv=الباهية
baynounah tv=بينونة; beity tv=بيتي; blue nile channel=النيل الأزرق; cairo mosalsalat=القاهرة مسلسلات
canal algerie=كنال ألجيري; carthage plus=قرطاج بلس; cbc egypt=سي بي سي; chada tv=شدى
cima tv=سيما; click aflam=كليك أفلام; dewan=ديوان; diwan tv=ديوان
dolly classic=دولي كلاسيك; dolly mosalsalat=دولي مسلسلات; dua tv=الدعاء; echourouk=الشروق
egypt quran kareem=مصر القرآن الكريم; el adjwaa tv=الأجواء; el barlamaniya=البرلمانية; el bilad tv=البلاد
el hayat=الحياة; el heddaf tv=الهداف; el keraza=الكرازة; el khoulasa cinema=الخلاصة سينما
el khoulasa classic=الخلاصة كلاسيك; el khoulasa drama=الخلاصة دراما; el khoulasa monawaat=الخلاصة منوعات; el moled=المولد
elwatania tv=الوطنية; ertu 1 sat=الأولى; ertu 5 al askandria=قناة الإسكندرية; falastini tv=فلسطيني
falestinona channel=فلسطيننا; hadhramaut tv=حضرموت; hadramout tv=حضرموت; hebron sat=الخليل الفضائية
hekaya tv=حكاية; hona baghdad=هنا بغداد; imam reza tv=الإمام الرضا; iraq 24=عراق 24
iraq future tv=عراق المستقبل; iraqi educational sat=العراقية التعليمية; iraqia entertainment=العراقية المنوعات; iraqia sport=العراقية الرياضية
jawhara tv=جوهرة; jordan=الأردن; jordan sport=الأردن الرياضية; jordan sports channel=الأردن الرياضية
karameesh tv=كراميش; karbala documentary=كربلاء الوثائقية; kassala tv=كسلا; kuwait al arabi=الكويت العربي
kuwait al qurain=القرين; kuwait drama=الكويت دراما; kuwait ethraa=إثراء; kuwait sport plus=الكويت الرياضية بلس
kuwait tv 2=تلفزيون الكويت 2; laayoune tv=العيون; lebda tv=لبدة; libya al hadath=ليبيا الحدث
libya al mostaqbal=ليبيا المستقبل; libya al naga tv=ليبيا النجع; libya almustaqbal=ليبيا المستقبل; libya alyoum=ليبيا اليوم
libya business=ليبيا الاقتصادية; libya drama=ليبيا دراما; libya febrayer=ليبيا فبراير; libya rsmia channel=ليبيا الرسمية
libya sport 1=ليبيا الرياضية 1; majid=ماجد; majid kids tv=ماجد; mar markos tv=مارمرقس
marjaeyat tv arabic=المرجعية; masr om eldonia=مصر أم الدنيا; mbc maser=إم بي سي مصر; mbc maser 2=إم بي سي مصر 2
mbc maser drama=إم بي سي مصر دراما; mbc masr comedy=إم بي سي مصر كوميدي; mbc mood=إم بي سي مود; medi 1 tv arabic=ميدي 1 تيفي
mehwar=المحور; misr el bald=مصر البلد; misr quran kareem=مصر القرآن الكريم; mix=ميكس
mix bel araby=ميكس بالعربي; modern mti=مودرن إم تي آي; nabd syria tv=نبض سوريا; nessma ejdida=نسمة الجديدة
nile sports=النيل الرياضية; nile tv international=نايل تي في; nojoom 1=نجوم; noor dubai=نور دبي
nour koddass=نور القداس; noursat al chabab=نورسات الشباب; noursat kids=نورسات كيدز; oman tv culture=عمان الثقافية
oman tv general=عمان العامة; on sport max=أون سبورت ماكس; on sport plus=أون سبورت بلس; oscar tv=أوسكار
palestine al yawm=فلسطين اليوم; palestine edu=فلسطين التعليمية; palestine mobasher=فلسطين مباشر; palestinian satellite channel=فلسطين الفضائية
prime tv=برايم; qatar 2=قطر 2; qatar tv 2=قطر 2; qatar tv the holy quran=قطر القرآن الكريم
sada el balad plus=صدى البلد بلس; sahar tv=سحر; sahara tv=الصحراء; salam tv=السلام
saout alaqila=صوت العقيلة; saudi ekhbariya=الإخبارية; shabab sport=شباب سبورت; sham tv=الشام
sharjah=الشارقة; sharjah quran tv=الشارقة القرآن الكريم; sharjah sport=الشارقة الرياضية; sharjah sports 2=الشارقة الرياضية 2
sharqiya from kalba=الشرقية من كلباء; sheba tv=سبأ; sout masr=صوت مصر; space toon 1=سبيس تون
sudan now 24=السودان الآن 24; sudan sport=السودان الرياضية; syria news=الإخبارية السورية; teba=قناة طيبة
tele maroc=تيلي ماروك; telvza tv=تلفزة تي في; thamanya 1=ثمانية 1; thamanya 2=ثمانية 2
thamanya 3=ثمانية 3; thaqalayn tv=الثقلين; time hakawi 1=تايم حكاوي 1; time hakawi 2=تايم حكاوي 2
toyor al janah=طيور الجنة; trt arapca=تي آر تي عربي; tunisna=تونسنا; tv6=الجزائرية السادسة
tv7 el maarifa=المعرفة; tv8 edhakira=الذاكرة; wanas tv=ونس; wasat tv=الوسط
watania 1=الوطنية 1; watania 1 tunisia=الوطنية 1; watania 2=الوطنية 2; watania 2 tunisia=الوطنية 2
yas=ياس; yemen today tv=اليمن اليوم; yemen tv=اليمن; zahra tv=زهرة
zamalek sports=الزمالك; zee alwan egypt=زي ألوان; zitouna tv=الزيتونة
"""

    private const val RAW_WORDS = """
tv=تي في; news=نيوز; drama=دراما; movies=موفيز; movie=موفي; film=فيلم
films=افلام; aflam=افلام; cinema=سينما; sport=سبورت; sports=سبورت; music=ميوزيك
kids=كيدز; junior=جونيور; plus=بلس; max=ماكس; one=ون; two=تو
three=ثري; four=فور; arabic=عربي; arabia=عربية; arab=عرب; egypt=مصر
masr=مصر; nile=النيل; rotana=روتانا; bein=بي ان; gulf=الخليج; saudi=السعودية
kuwait=الكويت; dubai=دبي; abu=ابو; dhabi=ظبي; quran=قرآن; islamic=اسلامي
live=لايف; star=ستار; stars=ستارز; cartoon=كرتون; network=نتورك; discovery=ديسكفري
national=ناشيونال; geographic=جيوغرافيك; euro=يورو; fashion=فاشن; food=فود; health=هيلث
mix=ميكس; channel=تشانل; hits=هيتس; pop=بوب; world=وورلد; global=جلوبال
fox=فوكس; art=ارت; nat=ناشيونال; geo=جيو; cook=كوك; baby=بيبي
family=فاميلي; comedy=كوميدي; action=اكشن; classic=كلاسيك; gold=جولد; series=سيريز
documentary=وثائقية; kitchen=كيتشن; life=لايف; style=ستايل; travel=ترافل; history=هيستوري
animal=انيمال; planet=بلانيت; extra=اكسترا; best=بست; zee=زي; mbc=ام بي سي
cbc=سي بي سي; dmc=دي ام سي; bbc=بي بي سي; libya=ليبيا; iraq=العراق; jordan=الاردن
syria=سوريا; zaman=زمان; yemen=اليمن; iraqia=العراقية; palestine=فلسطين; oman=عمان
mosalsalat=مسلسلات; mosalsalate=مسلسلات; mosalslat=مسلسلات; moslslat=مسلسلات; muslsalat=مسلسلات; muslslat=مسلسلات
mosalsal=مسلسل; hekayat=حكايات; hakayat=حكايات; hikayat=حكايات; hekaya=حكاية; algerie=الجزائر
panorama=بانوراما; yoom=يوم; yawm=يوم; yaum=يوم; yom=يوم; shasha=شاشة
modern=مودرن; moga=موجة; dolly=دولي; misr=مصر; sama=سما; sharjah=الشارقة
asharq=الشرق; sharq=شرق; nour=نور; noor=نور; sunnah=السنة; shababik=شبابيك
sa3aa=ساعة; sa3a=ساعة; alam=عالم; hala=هلا; masirah=مسيرة; basha=باشا
general=العامة; hayat=حياة; hayah=حياة; sada=صدى; darbaka=دربكة; cairo=القاهرة
kahera=القاهرة; qahera=القاهرة; baghdad=بغداد; karbala=كربلاء; ahrar=الاحرار; maroc=المغرب
tunisia=تونس; qatar=قطر; ghad=غد; sat=سات; media=ميديا; imam=الامام
aden=عدن; sham=الشام; shams=شمس; racing=ريسنج; beirut=بيروت; nas=ناس
salam=سلام; balad=بلد; bald=بلد; beladi=بلدي; belody=بلدي; home=هوم
alwan=ألوان; dijlah=دجلة; hadath=حدث; echorouk=الشروق; lana=لنا; sudan=السودان
sawt=صوت; sowt=صوت; sout=صوت; taleaa=الطليعة; dzair=الجزائر; shabab=شباب
thmanyah=ثمانية; alfa=ألفا; omda=العمدة; menhag=منهاج; fath=فتح; africa=أفريقيا
rayyan=الريان; mafia=مافيا; click=كليك; toktok=توك توك; bait=بيت; beit=بيت
bayt=بيت; hollywood=هوليوود; fadjr=الفجر; sahar=سحر; samira=سميرة; heddaf=الهداف
canal=كنال; emarat=الامارات; bahrain=البحرين; babylon=بابل; bilad=بلاد; kalba=كلباء
mekameleen=مكملين; watan=وطن; hurra=حرة; kass=كأس; kunuz=كنوز; knoz=كنوز
konoz=كنوز; malakoot=ملكوت; ayam=ايام; karameesh=كراميش; kurdistan=كوردستان; toyor=طيور
mubasher=مباشر; marina=مارينا; sabah=صباح; karma=كرمة; lualua=لؤلؤة; sahat=ساحات
anwar=أنوار; sahraa=صحراء; sahra=صحراء; majid=ماجد; waha=واحة; rasheed=رشيد
jannah=جنة; etejah=اتجاه; kurd=كورد; keraza=الكرازة; shehab=شهاب; araby=عربي
arabi=عربي; souriya=سورية; thikrayatt=ذكريات; saudia=السعودية; nahrain=النهرين; ahly=اهلي
masryia=مصرية; masriya=مصرية; masria=مصرية; dahab=ذهب; melody=ميلودي; zaeem=زعيم
jazeera=جزيرة; falestinona=فلسطيننا; quraan=قرآن; thania=ثانية; thanya=ثانية; majd=مجد
azhari=الازهري; karamah=كرامة; safa=صفا; basira=بصيرة; nbowa=النبوة; nbawi=النبوي
haj=الحج; wesal=وصال; nada=ندى; ahlu=اهل; haqiqa=الحقيقة; dewan=ديوان
qadeem=قديم; othaimeen=العثيمين; mehwer=محور; taxi=تاكسي; oscar=اوسكار; masrawia=مصراوية
baitak=بيتك; maspero=ماسبيرو; ostora=اسطورة; hindi=هندي; hendi=هندي; njoom=نجوم
adjwaa=أجواء; samarra=سامراء; falloja=الفلوجة; forat=الفرات; hona=هنا; mawsleya=الموصلية
rafiden=الرافدين; anbar=الانبار; mousel=الموصل; salahden=صلاح الدين; mustaqbal=المستقبل; rasmia=رسمية
rsmia=رسمية; waad=وعد; jamahiria=الجماهيرية; febrayer=فبراير; wataniya=وطنية; aoula=الاولى
oula=اولى; numidia=نوميديا; djazairia=الجزائرية; quds=القدس; ajman=عجمان; amman=عمان
ethraa=اثراء; qurain=القرين; rai=الراي; askandria=الاسكندرية; delta=الدلتا; sa3eed=صعيد
saeed=صعيد; saidi=صعيدي; sa3ayda=صعايدة; saayda=صعايدة; teba=طيبة; beity=بيتي
eamar=عمار; zagros=زاغروس; zamalek=الزمالك; masraheyat=مسرحيات; masdar=مصدر; sha3beyat=شعبيات
hawanem=هوانم; hawanim=هوانم; zilzal=زلزال; alaan=الان; almasirah=المسيرة; cima=سيما
syma=سيما; cema=سيما; sofra=سفرة; sofrah=سفرة; tabkh=طبخ; matbakh=مطبخ
chef=شيف; fatafeat=فتافيت; cooking=طبخ; gourmet=جورميه; tasty=تيستي; mobasher=مباشر
direct=مباشر; akhbar=اخبار; ekhbar=اخبار; ekhbaria=اخبارية; ekhbariya=اخبارية; ikhbariya=اخبارية
akhbariya=اخبارية; riyadiya=رياضية; reyadiya=رياضية; ryadiya=رياضية; riadia=رياضية; arriadia=الرياضية
riyadia=رياضية; kora=كورة; koora=كورة; football=كرة القدم; soccer=كرة القدم; match=ماتش
goal=جول; stad=استاد; stadium=استاد; arena=ارينا; league=ليج; cup=كأس
champions=ابطال; champion=بطل; prime=برايم; pro=برو; vip=في اي بي; top=توب
super=سوبر; mega=ميجا; ultra=الترا; mini=ميني; silver=سيلفر; crystal=كريستال
diamond=دايموند; pearl=بيرل; royal=رويال; king=كينج; queen=كوين; prince=برنس
crown=كراون; empire=امباير; legend=ليجند; hero=هيرو; icon=ايكون; epic=ابيك
elite=ايليت; select=سيليكت; apple=ابل; pnc=بي ان سي; b4u=بي فور يو; osn=او اس ان
lbc=ال بي سي; lbci=ال بي سي اي; mtv=ام تي في; otv=او تي في; nbn=ان بي ان; sbc=اس بي سي
ssc=اس اس سي; trt=تي ار تي; cnn=سي ان ان; cnbc=سي ان بي سي; dw=دويتشه فيله; rt=ار تي
sky=سكاي; france=فرانس; euronews=يورونيوز; bloomberg=بلومبرج; reuters=رويترز; nhk=ان اتش كيه
cgtn=سي جي تي ان; sony=سوني; axn=ايه اكس ان; hbo=اتش بي او; amc=ايه ام سي; tcm=تي سي ام
tnt=تي ان تي; syfy=ساي فاي; paramount=باراماونت; universal=يونيفرسال; warner=وارنر; mgm=ام جي ام
horror=رعب; scare=سكير; thriller=اثارة; romance=رومانسي; romansi=رومانسي; bollywood=بوليوود
nollywood=نوليوود; indian=هندي; turkish=تركي; korean=كوري; french=فرنسي; english=انجليزي
german=الماني; spanish=اسباني; italian=ايطالي; russian=روسي; chinese=صيني; kurdish=كردي
persian=فارسي; farsi=فارسي; somali=صومالي; amharic=امهري; swahili=سواحيلي; hausa=هوسا
nahar=النهار; ennahar=النهار; mehwar=المحور; qahira=القاهرة; kahira=القاهرة; baladna=بلدنا
walnas=والناس; elbalad=البلد; albalad=البلد; ontime=اون تايم; dream=دريم; ten=تن
masr1=مصر 1; masr2=مصر 2; aflam1=افلام 1; aflam2=افلام 2; cinema1=سينما 1; cinema2=سينما 2
drama1=دراما 1; drama2=دراما 2; sport1=سبورت 1; sport2=سبورت 2; sport3=سبورت 3; sport4=سبورت 4
drma=دراما; hkayat=حكايات; aflm=افلام; rahma=الرحمة; rahmah=الرحمة; resala=الرسالة
resalah=الرسالة; risala=الرسالة; iqraa=اقرأ; iqra=اقرأ; eqraa=اقرأ; eqra=اقرأ
huda=الهدى; hoda=الهدى; sunna=السنة; koraan=القرآن; koran=القرآن; makkah=مكة
makka=مكة; mecca=مكة; madina=المدينة; madinah=المدينة; medina=المدينة; nabawiya=النبوية
nabawia=النبوية; hadith=الحديث; hadeeth=الحديث; ilmiya=العلمية; tarteel=ترتيل; tafseer=تفسير
athar=اثر; zad=زاد; daawah=الدعوة; dawah=الدعوة; fatawa=فتاوى; iman=الايمان
eman=الايمان; azhar=الازهر; manar=المنار; aqsa=الاقصى; falasteen=فلسطين; filastin=فلسطين
taiba=طيبة; tayba=طيبة; teeba=طيبة; rawda=الروضة; hikma=الحكمة; hekma=الحكمة
bayan=البيان; tawheed=التوحيد; fiqh=فقه; badr=بدر; basaer=بصائر; basair=بصائر
wisal=وصال; aghapy=اغابي; aghabi=اغابي; ctv=سي تي في; koogi=كوجي; noursat=نورسات
logos=لوجوس; charity=تشاريتي; coptic=قبطي; miracle=معجزة; grace=نعمة; hope=امل
faith=ايمان; joy=فرح; peace=سلام; light=نور; truth=الحق; voice=صوت
hawakom=هواكم; arabica=ارابيكا; mazzika=مزيكا; wanasah=وناسة; wanasa=وناسة; aghani=اغاني
aghany=اغاني; tarab=طرب; nogoum=نجوم; shaabiyat=شعبيات; shaabi=شعبي; clips=كليبات
clip=كليب; dj=دي جي; fm=اف ام; radio=راديو; spacetoon=سبيس تون; baraem=براعم
jeem=جيم; taha=طه; modesh=مدهش; atfal=اطفال; atafal=اطفال; mawaheb=مواهب
batoot=بطوط; batot=بطوط; mickey=ميكي; micky=ميكي; disney=ديزني; nickelodeon=نيكلوديون
nick=نيك; anime=انمي; koko=كوكو; lolo=لولو; kido=كيدو; fujairah=الفجيرة
dhafra=الظفرة; dafira=الظفرة; yas=ياس; khalij=الخليج; khaleej=الخليج; khalijia=خليجية
khalijiah=خليجية; khalijiya=خليجية; thakafiya=الثقافية; thaqafiya=الثقافية; eqtisadiya=الاقتصادية; ajyal=اجيال
funoon=فنون; majlis=المجلس; diwan=ديوان; souq=سوق; soq=سوق; market=ماركت
mall=مول; shop=شوب; shopping=تسوق; store=ستور; auto=اوتو; car=كار
cars=كارز; moto=موتو; beauty=بيوتي; jamal=جمال; seha=صحة; saha=صحة
teb=طب; tabib=طبيب; doctor=دكتور; med=ميد; medical=طبي; tech=تيك
digital=ديجيتال; smart=سمارت; business=بزنس; money=ماني; bank=بنك; trade=تجارة
info=انفو; press=برس; agency=وكالة; report=تقرير; daily=يومي; weekly=اسبوعي
today=اليوم; elyoum=اليوم; alyoum=اليوم; elyom=اليوم; alyom=اليوم; elghad=الغد
alghad=الغد; fajar=الفجر; fajr=الفجر; qamar=قمر; kamar=قمر; najm=نجم
negm=نجم; hilal=الهلال; helal=الهلال; amal=امل; binaa=بناء; hiwar=حوار
hewar=حوار; mizan=ميزان; mezan=ميزان; kalam=كلام; dunya=دنيا; donia=دنيا
dunia=دنيا; koun=كون; hayya=هيا; haya=هيا; afasy=العفاسي; minshawi=المنشاوي
husary=الحصري; hosary=الحصري; abdulbasit=عبدالباسط; sudais=السديس; shuraim=الشريم; ajmi=العجمي
qatami=القطامي; sharaawi=الشعراوي; shaarawi=الشعراوي; sharawi=الشعراوي; omar=عمر; khalid=خالد
youssef=يوسف; mansour=منصور; masry=مصري; giza=الجيزة; luxor=الاقصر; aswan=اسوان
sinai=سيناء; matrouh=مطروح; fayoum=الفيوم; qena=قنا; sohag=سوهاج; asyut=اسيوط
minya=المنيا; tanta=طنطا; mansoura=المنصورة; damietta=دمياط; suez=السويس; ismailia=الاسماعيلية
alex=الاسكندرية; upper=الصعيد; said=الصعيد; sa3id=الصعيد; redsea=البحر الاحمر; sharm=شرم الشيخ
masar=المسار; nessma=نسمة; hannibal=حنبعل; attessia=التاسعة; carthage=قرطاج; tounsi=التونسي
bahia=بهية; medi1=ميدي 1; assadissa=السادسة; tamazight=تامازيغت; chada=شذى; morocc=المغرب
morocco=المغرب; algeria=الجزائر; shorooq=الشروق; ashorooq=الشروق; blue=الازرق; kassala=كسلا
baghdadia=البغدادية; sumaria=السومرية; sharqiya=الشرقية; ur=اور; fayhaa=الفيحاء; babil=بابل
kufa=الكوفة; najaf=النجف; rudaw=روداو; saba=سبأ; suhail=سهيل; belqees=بلقيس
mahriah=المهرية; roya=رؤيا; mamlaka=المملكة; maaan=معا; musawa=مساواة; orient=اورينت
halab=حلب; aleppo=حلب; jadeed=الجديد; mayadeen=الميادين; ksa=السعودية; uae=الامارات
dxb=دبي; shj=الشارقة; egy=مصر; egp=مصر; egybest=ايجي بست; wathaeqi=وثائقي
wathaeqiya=وثائقية; doc=وثائقي; science=علوم; nature=طبيعة; green=جرين; eco=ايكو
farm=زراعية; ziraia=الزراعية; edu=التعليمية; education=التعليمية; ta3leemia=التعليمية; taaleemia=التعليمية
culture=الثقافية; thakafa=الثقافة; entertainment=ترفيه; variety=منوعات; show=شو; time=تايم
now=الان; day=يوم; night=نايت; zone=زون; hub=هاب; box=بوكس
house=هاوس; club=كلوب; cafe=كافيه; city=سيتي; land=لاند; space=سبايس
screen=سكرين; vision=فيجن; view=فيو; focus=فوكس; pulse=بالس; trend=ترند
wave=ويف; sound=ساوند; game=جيم; games=جيمز; play=بلاي; fun=فن
magic=ماجيك; heart=هارت; fit=فيت; fitness=فيتنس; gym=جيم; clinic=كلينك
care=كير; glam=جلام; moda=موضة; mode=مود; craft=كرافت; design=ديزاين
decor=ديكور; garden=جاردن; sea=سي; sun=صن; moon=مون; fire=فاير
earth=ايرث; ruby=روبي; first=فيرست; second=ثانية; third=ثالثة; five=فايف
six=سيكس; seven=سيفن; eight=ايت; nine=ناين; alpha=الفا; beta=بيتا
new=نيو; old=اولد; east=الشرق; west=وسط; north=الشمال; south=الجنوب
local=محلية; intl=دولية; international=دولية; masrya=مصرية; arabiyah=العربية; sharia=الشريعة
alhaya=الحياة; alhayat=الحياة; alnahar=النهار; almehwar=المحور; alnas=الناس; almajd=المجد
alfath=الفتح; alrahma=الرحمة; alresala=الرسالة; alhuda=الهدى; alnoor=النور; alnour=النور
alsalam=السلام; almanar=المنار; alaqsa=الاقصى; alquds=القدس; alwatan=الوطن; alshabab=الشباب
alahly=الاهلي; alzamalek=الزمالك; alkass=الكاس; aloula=الاولى; althania=الثانية; alhadath=الحدث
aljazeera=الجزيرة; alarabiya=العربية; almasriya=المصرية; alsharqiya=الشرقية; alsumaria=السومرية; aliraqia=العراقية
albaghdadia=البغدادية; alrasheed=الرشيد; alforat=الفرات; alanbar=الانبار; alrafiden=الرافدين; alrayyan=الريان
alrai=الراي; almayadeen=الميادين; alekhbariya=الاخبارية; alikhbariya=الاخبارية; alaraby=العربي; alhurra=الحرة
alkawthar=الكوثر; elwatania=الوطنية الجزائرية; elhayat=الحياة; el3rosa=العروسة; sukariya=السكرية; majestic=ماجيستك
alatawla=العتاولة; arabiya=العربية; khoulasa=الخلاصة; alatwla=العتاولة; alhwanem=الهوانم; bel=بيل
wal=وال; from=فروم; alsay3da=الصعايدة; saher=ساهر; allayaly=الليالي; almustakilla=المستقلة
hod=هود; almawqef=الموقف; eutelsat=يوتلسات; maspiro=ماسبيرو; ardhia=أرضية; albernameg=البرنامج
althaqafy=الثقافي; albernmeg=البرنامج; alouroby=الأوروبي; elriada=الرياضة; kareem=كريم; sonnah=السنة
kawthar=الكوثر; alnabowe=النبوي; kingdom=المملكة; ali=علي; pal=فلسطين; hadramaut=حضرموت
elkholasa=الخلاصة; elfadjer=الفجر; elkhoulasa=الخلاصة; aliraqi=العراقي; layali=ليالي; lhayah=الحياه
laan=الآن; mubashar=مباشر; al24=الجزائر 24; abtal=أبطال; alealam=العالم; ghadeer=الغدير
algerian=الجزائرية; 4kids=أربعة كيدز; zaytoona=الزيتونة; wanasat=وناسة; aljanah=الجنة; kartoon=كرتون
yaman=اليمن; cookies=كوكيز; india=الهند; nawader=نوادر; egyptian=المصرية; zera3eya=الزراعية
alkanal=القنال; mahrousa=المحروسة; inter=إنتر; saeedah=السعيدة; lhayat=الحياة; speda=سبيدة
payam=بيام; bangawaz=بانجواز; mta3=إم تي إيه 3; mti=إم تي آي; joumhouriya=الجمهورية; wousta=الوسطى
dhaid=الذيد; syriac=السريانية; wanas=وناس; hedaya=الهداية; etlbw=إي تي إل بي دبليو; ons=أُنس
daewa=دعوة; future=المستقبل; alhawyah=الهوية; qanat9=قناة 9; mdeeh=مادح; alistiqama=الاستقامة
rabiaa=الرابعة; ahad=الأحد; nojaba=النجباء; watania=الوطنية; eldjazair=الجزائر; zahra=الزهراء
reef=ريف; almasrawya=المصرية; elmoled=المولد; saout=الصوت; alaqila=العقيلة; alwaqie=الواقع
awhad=أوحد; alawla=الأولى; falastini=الفلسطيني; albaghdadiya=البغدادية; jumhuria=الجمهورية; riyad=رياض
salihin=الصالحين; mustakila=المستقلة; m24=إم 24; ganob=الجنوب; etihad=الاتحاد; eshraq=إشراق
naba=نبأ; turkey=تركيا; oyoun=عيون; hadramout=حضرموت; dafra=الظفرة; mashhad=مشهد
al3ylh=العيلة; alhara=الحارة; altahoona=الطاحونة; dawaar=الدوار; altamselia=التمثيلية; ostoura=أسطورة
madah=مداح; als3yda=الصعايدة; madeeh=مادح; hikayh=حكاية; mosr3a=المصارعه; cleopatra=كليوباترا
anewz=إيه نيوز; fishing=الصيد; elmaarifa=المعرفة; edhakira=الذاكرة; barlamaniya=البرلمانية; tchad=تشاد
sirat=السيرة; eripm=إيريبم; alitra=العترة; maser=مصر; chebab=الشباب; turkmeneli=تركمان إيلي
afaq=آفاق; angel=الملاك; baynounah=بينونة; biz=بيز; youm=يوم; alhujja=الحجة
ana=أنا; sooria=سوريا; ahvaz=الأهواز; atv=إيه تي في; aladalah=العدالة; shashat=شاشات
baneen=بنين; river=النهر; alzrga=الزرقاء; aldawla=الدولة; ahwas=الأحواز; state=الدولة
suboro=سبورو; alfarkadain=الفرقدين; marjaeyoun=المرجعيون; awazna1=أوازنا 1; alwesam=الوسام; hagere=هاجري
hamasien=الحماسيين; television=التلفزيون; makan=مكان; zarok=زاروك; alassema=العاصمة; safwa=الصفوة
hogan=هوجان; sheba=سبأ; awdeh=عودة; wedo=ويدو; outdoor=الخارجية; wild=وايلد
ayozat=أيوزات; strongman=سترونج مان; allahdah=الحدث; asil=أصيل; waar=وعّار; alashraf=الأشراف
mahdi=المهدي; marjaeyat=المرجعيات; aqila=عقيلة; massaya=مسايا; shaaer=شاعر; aghile=أغيل
talebin=الطالبين; rowaduna=روادنا; sandian=سانديان; aljawadain=الجوادين; athan=أذان; tulkarem=طولكرم
alkawther=الكوثر; kanon=كانون; shamalia=الشمالية; khartoum=الخرطوم; bawadi=البوادي; hebron=الخليل
alkofiya=الكوفيه
"""

    val KNOWN_CHANNELS: Map<String, String> = parsePairs(RAW_KNOWN_CHANNELS)
    val KNOWN_CHANNELS_COMPACT: Map<String, String> = KNOWN_CHANNELS.entries
        .associate { (k, v) -> k.replace(" ", "") to v }
    val WORD_DICTIONARY: Map<String, String> = parsePairs(RAW_WORDS)

    // Pre-sorted word keys for fast longest-match compound segmentation (min length 3)
    internal val SEGMENT_WORDS: List<String> = WORD_DICTIONARY
        .filter { (k, v) -> k.length >= 3 && v.isNotEmpty() }
        .keys
        .sortedByDescending { it.length }

    val ACRONYM_LETTERS: Map<Char, String> = mapOf(
        'A' to "ايه",
        'B' to "بي",
        'C' to "سي",
        'D' to "دي",
        'E' to "اي",
        'F' to "اف",
        'G' to "جي",
        'H' to "اتش",
        'I' to "اي",
        'J' to "جي",
        'K' to "كيه",
        'L' to "ال",
        'M' to "ام",
        'N' to "ان",
        'O' to "او",
        'P' to "بي",
        'Q' to "كيو",
        'R' to "ار",
        'S' to "اس",
        'T' to "تي",
        'U' to "يو",
        'V' to "في",
        'W' to "دبليو",
        'X' to "اكس",
        'Y' to "واي",
        'Z' to "زد",
    )

    private fun parsePairs(raw: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        raw.replace('\n', ';')
            .split(';')
            .forEach { part ->
                val p = part.trim()
                val idx = p.indexOf('=')
                if (idx > 0) {
                    val key = p.substring(0, idx).trim().lowercase()
                    val value = p.substring(idx + 1).trim()
                    if (key.isNotEmpty()) {
                        if (value.isNotEmpty()) {
                            map[key] = value
                        } else {
                            map.remove(key)
                        }
                    }
                }
            }
        return map
    }
}
