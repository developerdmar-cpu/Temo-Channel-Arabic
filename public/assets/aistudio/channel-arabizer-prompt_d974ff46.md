# برومبت كامل: صفحة "معرّب قنوات سامسونج"

انسخ كل اللي تحت وادّيه لأداة البرمجة بتاعتك (Claude أو Gemini أو غيره). مكتوب بالإنجليزي عشان الأدوات تفهمه بدقة، وكل نصوص الواجهة بالعربي المصري.

---

## 0. Role and deliverable

You are a senior front-end engineer. Build **one self-contained HTML file** (HTML + CSS + JS inline, no backend, no build step) named `channel-arabizer.html`. It is a mobile-first, RTL, Egyptian-Arabic web tool that:

1. Lets the user upload a Samsung Smart TV **channel-list export** (`Channel_list_<MODEL>-<FW>_<n>.zip`, exported to USB from the TV).
2. Arabizes channel names with **correct Arabic spelling** (never phonetic guesses by default), optionally sorts/renumbers channels, optionally stretches the names with tatweel so they look wide on the TV.
3. Lets the user review/edit every name in a table, then downloads a **new zip that the same TV can import back**.

All processing happens in the browser. Nothing is uploaded anywhere. Do not use localStorage.

## 1. Tech constraints

- Libraries (pin exact versions, load as plain `<script>` tags from cdnjs or jsDelivr):
  - `sql.js` 1.8.0 — use the **asm.js build `sql-asm.js`** (no `.wasm`), because hosted/sandboxed pages often block fetching the wasm file. Call `initSqlJs()` with no `locateFile`.
  - `JSZip` 3.10.1.
- UI: RTL, `lang="ar"`, system font stack, light and dark theme via CSS variables (`prefers-color-scheme` plus `data-theme`), `viewport-fit=cover` with safe-area padding, tap targets ≥ 40px, no horizontal page scroll (the table scrolls inside its own container).
- Build DOM with `textContent`/`createElement` (no `innerHTML` with file data). Wrap all async work in try/catch and show readable Arabic errors in a status line (red for errors).
- Download: build a `Blob` and save it with the original uploaded file name. Use `<a download>` + `URL.createObjectURL`, or the host platform's download API if the page runs in a sandbox that blocks anchors.

## 2. The Samsung channel-list format (hard-won facts — follow exactly)

1. The zip contains several **SQLite databases with NO file extension** (e.g. `dvbs` satellite, `dvbt` terrestrial, `dvbc` cable, `dvb_analog`, `sat`) plus `metadata.xml` (`ANALOG_COUNTRY`, `DIGITAL_COUNTRY`, `SEI_VERSION`). Names and counts vary by model/firmware. **Never hardcode `dvbs`.** Detect a channel DB by: first 15 bytes == `SQLite format 3`, and `PRAGMA table_info(SRV)` contains columns `major` and `srvName`. Ignore everything else (`sat` is the satellite catalog; do not touch it). Never modify `metadata.xml`.
2. `SRV` columns that matter: `srvId` (INTEGER primary key), `major` (the channel number shown on the TV), `minor` (65534), `srvName`, `srvType`, `hidden`, `elim`, `modifiedByUser` (**may not exist in every version — check with `PRAGMA table_info`**). Tables `SRV_FAV` (favorite lists, 100+ rows possible) reference `srvId`. **Never change `srvId`.**
3. **`srvId` values exceed 2^53** (about 8.1e18). JavaScript numbers lose precision. Always read it as `CAST(srvId AS TEXT)` and update with `WHERE srvId = CAST(? AS INTEGER)` binding the string.
4. **`major` is NOT unique.** Hidden placeholder rows (e.g. `OTA`, `OTA 1`, `OTA 2`, srvType 12, hidden=1) can share a `major` with real channels (seen: 584, 588, 590). Never identify rows by `major`, never use `COUNT(DISTINCT major)` as a check, never use a "major + 100000" trick.
5. **Name encoding quirk:** the DB is declared UTF-16LE, but `srvName` is stored with each 16-bit unit **byte-swapped** (big-endian). Reading it yields CJK-looking garbage such as `䄀氀` for `Al`. Fix by swapping the two bytes of every UTF-16 code unit: `swap(s) = for each char c: ((c & 255) << 8) | (c >> 8)`. The swap is its own inverse. **Detect per database**: sample up to 40 names, count plain ASCII chars (1..127) versus swapped-ASCII chars (code > 255 and low byte 0); `swap = swappedCount > plainCount`. Apply the same swap when writing. Empty names (analog DB) are fine. Only BMP characters are used (Arabic U+0600–06FF is safe; never produce surrogate halves).
6. The DBs are in **WAL mode** (header read/write version = 2), page size 512, SQLite 3.18 stamp. Before `db.export()` run `PRAGMA wal_checkpoint(TRUNCATE)` in a try/catch. After exporting, **copy bytes 96–99 (the "SQLite version number" stamp) from the original file back into the output** so the TV's old SQLite does not see a newer-version stamp.
7. The TV validates the import itself (model family + firmware + structure). The app can never guarantee acceptance. Tell the user: always export the list from **their own TV**, edit it, and import it back into the **same TV**. A list from another model/firmware can be refused even when unmodified.
8. **Cross-firmware lists:** real exports from different firmware (e.g. `...-1290_4.zip` and `...-1400_2.zip`, same model code) were compared and are **structurally identical** (same tables/columns, same `user_version` 4653499, same `SEI_VERSION` 71, same country values). The only visible difference is the zip **file name**. So the page must offer an **editable output file name** (default = uploaded name, always forced to end with `.zip`) so the user can name the file exactly like the target TV's own export (the user exports a list from their TV to USB and copies that exact name). Do not edit `metadata.xml`; just display its values for information.
9. Repack the zip: keep the same entry names and order, no directory entries, DEFLATE, change **only** the DBs that were actually modified (leave every other entry byte-identical), save under the file name from the editable field (default: the original name; the TV expects the `Channel_list_…zip` pattern). If the zip library allows, mimic the original (MS-DOS/FAT platform, no extra fields, 1980 date).

## 3. Core logic

### 3.1 Reading
For every channel DB: `SELECT major, srvName, CAST(srvId AS TEXT) FROM SRV ORDER BY major, srvId`. Keep rows as `{d: dbIndex, id, old: major, nw: major, en: decodedName, ar: decodedName}`. If no DB is found, show an error that lists the zip's file names.

### 3.2 Arabizing — correctness first
Process rows in order, only rows still equal to their original name (so re-running never overwrites manual edits). Skip names matching `/\b(test|spare|feed|promo|ota|data|radio)\b/i`.

1. **Known channels** (exact dictionary, section 8-A). Normalize: lowercase, non-alphanumerics → space, collapse spaces, then strip a trailing ` hd` / ` sd`. Also regex families: `bein sports (max )?hd ?N` → `بي ان سبورت [ماكس ]N`; `mbc N` → `ام بي سي N`; `ad sports? N` → `ابو ظبي الرياضية N`; `ksa sports? N` → `السعودية الرياضية N`. A dictionary-matched Arabic name is used only once per file (HD and SD duplicates keep the second one in English).
2. **Auto mode** (for everything else), spelling from the **word dictionary** (section 8-B) — never phonetic:
   - split camelCase (`AlHayat` → `Al Hayat`), split on non-alphanumerics; drop tokens `hd sd uhd 4k the ch for of`.
   - tokens `al` / `el` set a prefix: the next resolved word gets `ال` unless it already starts with `ال`.
   - lookup order: user dictionary → word dictionary → fused prefix (`alyoom`: strip `al`/`el` when the remainder has ≥ 3 letters and is in a dictionary → `ال` + word) → letters+one digit (`majd3` → word + space + digit) → pure digits kept as is → all-caps acronyms of 2–3 letters (or 4 letters with no vowel) spelled by Arabic letter names (section 8-C) → otherwise **unknown**.
   - **If any token is unknown the whole name stays in English** (no mixed names) and the unknown word is counted.
   - Optional checkbox (default OFF): phonetic fallback for unknown words, labeled as likely to misspell.
3. **User dictionary** textarea (`english=عربي`, one per line, case-insensitive, highest priority). After each "apply", append the top 60 unknown words (≥ 3 letters, not already present) as `word=` lines so the user only fills the Arabic spelling and presses apply again. Show how many unknown words remain.

Spelling examples that MUST come out right: `MOSALSALAT/MOSALSLAT/MUSLSLAT → مسلسلات`, `HEKAYAT/HAKAYAT → حكايات`, `Balad/ElBalad → البلد`, `ALSA3EED → الصعيد`, `Sa3ayda → صعايدة`, `Hawanem → هوانم`, `AL ALAM → العالم`.

### 3.2b Optional AI translation of the remaining names
After the dictionary pass, offer a button «ترجم الباقي بالذكاء الاصطناعي» (shown only when an LLM is available) that sends **only the still-unchanged channel names** (unique, batches of ~70, never the files) to an LLM and asks for a **JSON object `{exact input name: Arabic name}`** with correct Arabic spelling: known channels → their common Arabic name; Arabizi words (digits 3=ع, 7=ح…) → proper spelling; common English words → translated or the usual Arabic writing; ignore HD/SD; keep numbers; return an empty string when unsure. Accept only non-empty values that contain Arabic letters. Never overwrite names the user edited or the dictionary translated; user dictionary > manual edits > dictionary > AI. Show progress, keep partial results on errors, and tell the user to review (AI output can be wrong).

### 3.3 Sorting
Per database, assign new `major` = 1..N:
- **keep**: leave numbers untouched (duplicates of hidden rows stay as they were).
- **by category**, stable by old number inside a category: `عامة، مسلسلات، أفلام، أخبار، رياضة، أطفال، موسيقى، دينية، أخرى، تجريبية` (test/spare/hidden last). The category regexes are in section 8-D; "عامة" = rows matched by the known-channel dictionary, "أخرى" = the rest.
- **custom order** (textarea, one entry per line: Arabic name, English name, or old channel number): all rows matching a line (HD and SD together) take the next numbers in line order; unmatched rows follow in old order; show the lines that matched nothing.
Warn the user that renumbering changes the numbers they know.

### 3.4 Wide names (tatweel)
Select: عادي / مط خفيف (1) / متوسط (2) / عريض جدًا (3), with a live preview of `الجزيرة مباشر`. Apply **only at export**; the table keeps the plain names. Insert `ـ` (U+0640) × level after an Arabic letter when the next char is an Arabic letter, except after non-joining letters `ا أ إ آ د ذ ر ز و ؤ ة ء ى`, and never between `ل` and an alef (keeps the lam-alef ligature). Warn: it stretches letters, it does not change the TV font or weight, and it may hurt voice-search matching.

### 3.5 Export and self-check (mandatory)
For each DB: open a **fresh copy of the original bytes**; for every row `UPDATE SRV SET major=?, srvName=?[, modifiedByUser=1] WHERE srvId=CAST(? AS INTEGER)` (swap the name if the DB needs it; skip `srvName` when unchanged; add `modifiedByUser` only if the column exists); checkpoint; export; restore header bytes 96–99; **re-open the result and verify**: row count unchanged, and for every row `CAST(srvId AS TEXT) → major` equals the expected number, and names round-trip. If any check fails, show the Arabic error with the DB name and **do not download**. Then replace only those entries in the zip and save.

## 4. UI (three cards)
1. **ارفع الملف**: file input (`.zip`), status line, library-loading state, clear errors.
2. **اختار التعديل**: checkbox تعريب المشهورة (on); checkbox تعريب الباقي بالإملاء الصح (on); checkbox نطق تقريبي (off); ترتيب (يفضل / حسب النوع / مخصص + textarea); شكل الاسم (مط); قاموس كلماتك textarea; زرار «طبّق»; chips showing counts per category.
3. **راجع ونزّل**: search box (matches name/number), table of the first 200 matches (new number, old number — with the DB name when several DBs exist — and an editable name input), a note about the 200 limit, and the «نزّل الملف الجديد» button. An editable file-name field with a hint ("if the TV refuses the file, use exactly the name your TV gives its own export"). A short reminder: keep a copy of the original file.

## 5. Bugs that already happened — they must NOT come back
- "Failed" on a valid file because duplicate `major` values (hidden OTA rows) broke a distinct-count check → identify rows by `srvId`.
- Garbled names (`䄀氀…`) → per-DB byte swap.
- Wrong updates for ids above 2^53 → text ids + `CAST`.
- Page stuck loading because wasm could not be fetched → asm.js build.
- Misspelled Arabic from phonetic transliteration (موسالسالات، الهوانيم، البالد) → dictionary-only spelling, unknowns stay English.
- Assuming the DB is named `dvbs` → detect by header and `SRV` columns (files with `dvbt`, `dvb_analog`, extra DBs exist).
- Failing when `modifiedByUser` is missing.
- Rewriting `srvId` or `SRV_FAV` (favorites must stay linked).
- Claiming the TV will accept the file → never promise it.

## 5b. The real failing case: `Channel_list_T-KTSNUABC-1400_2.zip` (must work)
An earlier implementation displayed "فشل" when saving this exact file. `dvbs` has 662 services but only 658 distinct `major` values (hidden `OTA` 584, `OTA 2` 588, `OTA 1` 590 collide with real channels), 171 `SRV_FAV` rows, plus `dvbt` (11 services), `dvb_analog` (1 service, empty name), `sat`, `metadata.xml`. The failure came from a `COUNT(DISTINCT major)` check; row updates keyed on `major` are wrong too. Required: load, export with and without renumbering, and pass a self-check based on the exact `srvId → major` map (ids as text). Favorites must still join.

## 6. Acceptance tests (write them as assertions in a hidden dev panel or console)
Pure-function checks:
- `arab("MBC Masr") = "ام بي سي مصر"`; `arab("beIN SPORTS HD2") = "بي ان سبورت 2"`; `arab("AD Sport 1 HD") = "ابو ظبي الرياضية 1"`
- `auto("AL SA3AA DRAMA") = "الساعة دراما"`; `auto("Sada ElBalad Drama") = "صدى البلد دراما"`; `auto("ZILZAL MOSALSALAT") = "زلزال مسلسلات"`; `auto("AL ALAM") = "العالم"`; `auto("Al-Majd3") = "المجد 3"`
- `stretch("الجزيرة",1) = "الـجـزيـرة"`; `stretch("الجزيرة",2) = "الــجــزيــرة"`
- `swap("䄀氀") = "Al"`; `swap(swap(x)) = x`

File-level checks (build tiny fixtures or use real exports):
- **Export A** (older firmware): one `dvbs` with 1174 channels numbered 1–1174 (210 named `Test…`, 3 hidden `OTA`), plus `sat`, `dvb_analog`.
- **Export B** (newer firmware): `dvbs` 662 rows with duplicate majors 584/588/590 and 171 `SRV_FAV` rows, `dvbt` with 11 channels, `dvb_analog` with one empty name.
- Round trip with "no changes" must produce DBs whose rows are identical (same names, majors, ids) and `SRV_FAV` still joins every row to an existing `SRV`.
- Renumber by category: every `srvId → new major` matches the plan; favorites untouched.
- Apply twice: manual edits are not overwritten.
- Non-channel zip: friendly error listing the zip contents.

## 7. Things to tell the user honestly (put them in the UI/notes)
- The TV decides whether to accept the file; test with the original export first.
- The page cannot change the TV's font, weight, color or size. A genuinely designed channel list needs a TV app (e.g. a Tizen app with its own fonts).
- Names are stored as text only; very long stretched names may be truncated by the TV.
- Words missing from the dictionary stay English until the user adds them.

## 8. Data (copy verbatim)

### 8-A Known channels — `english key = Arabic` (keys already normalized, no HD/SD)
```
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
```

### 8-B Word dictionary — `word = Arabic` (lowercase keys; later entries override earlier ones)
```
tv=تي في; news=نيوز; drama=دراما; movies=موفيز; movie=موفي; film=فيلم
films=افلام; aflam=افلام; cinema=سينما; sport=سبورت; sports=سبورت; music=ميوزيك
kids=كيدز; junior=جونيور; plus=بلس; max=ماكس; one=ون; two=تو
three=ثري; four=فور; arabic=عربي; arabia=عربية; arab=عرب; egypt=مصر
masr=مصر; nile=النيل; rotana=روتانا; bein=بي ان; gulf=الخليج; saudi=السعودية
kuwait=الكويت; dubai=دبي; abu=ابو; dhabi=ظبي; quran=القرآن; islamic=اسلامي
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
jazeera=جزيرة; falestinona=فلسطيننا; quraan=قرآن; quran=قرآن; thania=ثانية; thanya=ثانية
majd=مجد; azhari=الازهري; karamah=كرامة; safa=صفا; basira=بصيرة; nbowa=النبوة
nbawi=النبوي; haj=الحج; wesal=وصال; nada=ندى; ahlu=اهل; haqiqa=الحقيقة
dewan=ديوان; qadeem=قديم; othaimeen=العثيمين; mehwer=محور; taxi=تاكسي; oscar=اوسكار
masrawia=مصراوية; baitak=بيتك; maspero=ماسبيرو; ostora=اسطورة; hindi=هندي; hendi=هندي
njoom=نجوم; adjwaa=أجواء; samarra=سامراء; falloja=الفلوجة; forat=الفرات; hona=هنا
mawsleya=الموصلية; rafiden=الرافدين; anbar=الانبار; mousel=الموصل; salahden=صلاح الدين; mustaqbal=المستقبل
rasmia=رسمية; rsmia=رسمية; waad=وعد; jamahiria=الجماهيرية; febrayer=فبراير; wataniya=وطنية
aoula=الاولى; oula=اولى; numidia=نوميديا; djazairia=الجزائرية; quds=القدس; ajman=عجمان
amman=عمان; ethraa=اثراء; qurain=القرين; rai=الراي; askandria=الاسكندرية; delta=الدلتا
sa3eed=صعيد; saeed=صعيد; saidi=صعيدي; sa3ayda=صعايدة; saayda=صعايدة; teba=طيبة
beity=بيتي; eamar=عمار; zagros=زاغروس; zamalek=الزمالك; masraheyat=مسرحيات; masdar=مصدر
sha3beyat=شعبيات; hawanem=هوانم; hawanim=هوانم; zilzal=زلزال; alaan=الان; almasirah=المسيرة
```

### 8-C Letter names for spelled acronyms
`A=ايه B=بي C=سي D=دي E=اي F=اف G=جي H=اتش I=اي J=جي K=كيه L=ال M=ام N=ان O=او P=بي Q=كيو R=ار S=اس T=تي U=يو V=في W=دبليو X=اكس Y=واي Z=زد`

### 8-D Categories (JavaScript, first match wins; test the lowercase `english + " " + arabic`)
```js
const CATS=["عامة","مسلسلات","أفلام","أخبار","رياضة","أطفال","موسيقى","دينية","أخرى","تجريبية"];
const RX=[["تجريبية",/\b(test|spare|feed|promo|ota|data|radio)\b/],["أخبار",/news|jazeera|arabiya|hadath|ekhbaria|bbc|cnn|france 24|rt arab|cnbc|alhurra|mayadeen|akhbar|الاخبارية|الجزيرة|العربية|الحدث|الحرة|نيوز/],["رياضة",/sport|bein|kass|ahly|zamalek|racing|رياض|سبورت|الاهلي|الكاس/],["أطفال",/kids|toon|baby|cartoon|cn arabia|سبيس|كرتون/],["موسيقى",/music|clip|mazzika|melody|موسيق|كليب|مزيكا/],["مسلسلات",/drama|mosalsal|muslsalat|hakayat|hekayat|hareem|دراما|مسلسلات|حريم/],["أفلام",/aflam|cinema|cima|film|movie|classic|bollywood|افلام|سينما|كلاسيك|سيما/],["دينية",/quran|iqraa|huda|rahma|resala|makkah|salam|sunnah|karamah|islam|imam|اقرأ|الهدى|الرحمة|الرسالة|مكة|السلام|زاد/]];
function cat(r){ const t=(r.en+" "+r.ar).toLowerCase(); for(const [c,x] of RX) if(x.test(t)) return c; return r.k ? "عامة" : "أخرى"; }
```

---
End of prompt. Deliver the single HTML file, then list what you verified against section 6.
