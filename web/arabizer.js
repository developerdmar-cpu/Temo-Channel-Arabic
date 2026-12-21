/**
 * Exact JavaScript port of ChannelArabizer.kt & ChannelModels.kt categories/sort modes.
 */
import {
  KNOWN_CHANNELS,
  KNOWN_CHANNELS_COMPACT,
  WORD_DICTIONARY,
  SEGMENT_WORDS,
  ACRONYM_LETTERS,
} from './dictionaries.js';

export const CHANNEL_CATEGORIES = [
  { id: 'ISLAMIC', order: 0, specOrder: 7, arabicLabel: 'دينية إسلامية', shortLabel: 'دينية', color: '#0E8A64', icon: 'mosque', isPrimary: true },
  { id: 'EGYPTIAN_DRAMA', order: 1, specOrder: 1, arabicLabel: 'مسلسلات مصرية', shortLabel: 'مسلسلات', color: '#D47B1A', icon: 'drama', isPrimary: true },
  { id: 'ARABIC_MOVIES', order: 2, specOrder: 2, arabicLabel: 'أفلام عربي', shortLabel: 'أفلام عربي', color: '#C94066', icon: 'arabic_movie', isPrimary: true },
  { id: 'FOREIGN_MOVIES', order: 3, specOrder: 2, arabicLabel: 'أفلام أجنبي', shortLabel: 'أفلام أجنبي', color: '#4A5FD4', icon: 'foreign_movie', isPrimary: true },
  { id: 'NEWS', order: 4, specOrder: 3, arabicLabel: 'أخبار', shortLabel: 'أخبار', color: '#C93838', icon: 'news', isPrimary: true },
  { id: 'SPORTS', order: 5, specOrder: 4, arabicLabel: 'رياضة', shortLabel: 'رياضة', color: '#0A8FA8', icon: 'sports', isPrimary: true },
  { id: 'GENERAL', order: 6, specOrder: 0, arabicLabel: 'عامة', shortLabel: 'عامة', color: '#4F6B7A', icon: 'general', isPrimary: false },
  { id: 'KIDS', order: 7, specOrder: 5, arabicLabel: 'أطفال', shortLabel: 'أطفال', color: '#C29B0C', icon: 'kids', isPrimary: false },
  { id: 'MUSIC', order: 8, specOrder: 6, arabicLabel: 'موسيقى', shortLabel: 'موسيقى', color: '#8B4DC7', icon: 'music', isPrimary: false },
  { id: 'OTHER', order: 9, specOrder: 8, arabicLabel: 'أخرى', shortLabel: 'أخرى', color: '#6B7270', icon: 'other', isPrimary: false },
  { id: 'TEST', order: 10, specOrder: 9, arabicLabel: 'تجريبية', shortLabel: 'تجريبية', color: '#555957', icon: 'test', isPrimary: false },
];

export const CATEGORY_BY_ID = Object.fromEntries(CHANNEL_CATEGORIES.map((c) => [c.id, c]));

export const SORT_MODES = [
  {
    id: 'SMART_N5300',
    titleAr: 'الترتيب الذكي (سامسونج)',
    subtitleAr: 'دينية إسلامية ← مسلسلات مصرية ← أفلام عربي ← أفلام أجنبي ← أخبار ← رياضة ← باقي القنوات',
  },
  {
    id: 'SPEC_CATEGORY',
    titleAr: 'ترتيب حسب النوع القياسي',
    subtitleAr: 'عامة ← مسلسلات ← أفلام ← أخبار ← رياضة ← أطفال ← موسيقى ← دينية ← أخرى ← تجريبية',
  },
  {
    id: 'KEEP_ORIGINAL',
    titleAr: 'سيب الترتيب زي ما هو',
    subtitleAr: 'تعريب الأسماء فقط مع الحفاظ على أرقام القنوات (ومكررات OTA كما هي)',
  },
  {
    id: 'CUSTOM',
    titleAr: 'ترتيب مخصص يدويًا',
    subtitleAr: 'اكتب كل قناة في سطر بالاسم أو الرقم لتتصدر القائمة',
  },
];

const BEIN_REGEX = /^bein sports (max )?hd ?(\d+)$/;
const BEIN_SIMPLE_REGEX = /^bein sports (max )?(\d+)$/;
const HD_SD_SUFFIX_REGEX = / (hd|sd|fhd|uhd|4k|hevc|mpeg4?|h26[45]|ac3|mp4|dolby|tv|sat)$/;
const HD_SD_ONLY_REGEX = / (hd|sd|fhd|uhd|4k|hevc|mpeg4?|h26[45]|ac3|mp4|dolby)$/;
const MBC_NUM_REGEX = /^mbc (\d)$/;
const AD_SPORT_REGEX = /^ad sports? (\d)$/;
const KSA_SPORT_REGEX = /^ksa sports? (\d)$/;

const SKIP_ARABIZE_RX = /(?:^|[^a-z0-9])(test|spare|feed|promo|ota|data|radio)(?:$|[^a-z0-9])/i;
const DROP_TOKENS = new Set(['hd', 'sd', 'fhd', 'uhd', '4k', 'hevc', 'mpeg', 'mpeg4', 'h265', 'h264', 'ac3', 'mp4', 'dolby', 'the', 'ch', 'for', 'of']);
const VOWELS = new Set(['a', 'e', 'i', 'o', 'u', 'y']);
const ARABIC_CHAR_REGEX = /[\u0600-\u06FF]/;
const CAMEL_SPLIT_1 = /([a-z])([A-Z])/g;
const CAMEL_SPLIT_2 = /([A-Z]+)([A-Z][a-z])/g;
const NON_ALNUM_REGEX = /[^a-zA-Z0-9]+/;
const LETTERS_PLUS_DIGIT_REGEX = /^([a-zA-Z]+)(\d)$/;
const PURE_DIGITS_REGEX = /^\d+$/;

const TEST_RX = /(?:^|[^a-z0-9])(test|spare|feed|promo|ota|data|radio|service|demo|blank|unnamed|null)(?:$|[^a-z0-9])/;
const ISLAMIC_RX = /\b(quran|quraan|alquran|iqraa|iqra|huda|hoda|rahma|alrahma|resala|resalah|alresala|makkah|mecca|madina|madinah|alsalam|salam|sunnah|sunna|karamah|islam|islamic|imam|majd|almajd|magd|almagd|alnas|hekma|rawda|alfath|fath|basira|basirah|afasy|alafasy|nada|kawthar|safa|wesal|waad|iman|eman|azhari|azhar|tarteel|daawah|dawah|zad|nbowa|nbawi|haj|othaimeen|malakoot|keraza|fadjr|menhag)\b|قرآن|قران|اقرأ|إقرأ|الهدى|الرحمة|الرسالة|مكة|المدينة|السلام|السنة|إسلام|اسلام|المجد|الناس|الحكمة|الفتح|العفاسي|الندى|الكوثر|صفا|وصال|الوعد|الإيمان|الازهري|كرامة|الامام|زاد|الحج|النبوية|النبوي|العثيمين/;
const EGYPTIAN_DRAMA_RX = /(drama|mosalsal|mosalsalat|mosalsalate|mosalslat|moslslat|muslsalat|muslslat|hakayat|hekayat|hikayat|hekaya|hareem|masraheyat|sa3aa|sa3a|hawanem|hawanim|zilzal|ostora|maspero|moga ?comedy|nile ?comedy|darbaka|series)|دراما|مسلسلات|مسلسل|حكايات|حكاية|حريم|مسرحيات|ساعة|هوانم|زلزال|اسطورة|ماسبيرو|كوميدي/;
const FOREIGN_MOVIES_RX = /(mbc ?2|mbc ?max|mbc ?action|mbc ?bollywood|mbc ?variety|dubai ?one|zee ?aflam|zee ?cinema|b4u ?aflam|b4u ?plus|b4u ?movies|fox ?movies|fox ?action|fox ?family|top ?movies|mix ?hollywood|mix ?one|mix ?movies|\bmix\b|one ?movies|scare|horror|star ?movies|osn ?movies|paramount|hollywood|bollywood|action|axn|hbo|syfy|amc|\btcm\b|tnt|movie|movies|majestic|cinemax|thriller|oscar|hindi|hendi)|ام بي سي 2|ام بي سي ماكس|ام بي سي اكشن|ام بي سي بوليوود|دبي وان|زي افلام|بي فور يو|فوكس موفيز|فوكس اكشن|توب موفيز|ميكس هوليوود|هوليوود|بوليوود|اكشن|أكشن|رعب|ماجستيك|موفيز|اوسكار|هندي/;
const ARABIC_MOVIES_RX = /(aflam|cinema|cima|film|films|classic|zaman|toktok|egybest|baitak)|افلام|أفلام|سينما|كلاسيك|سيما|فيلم|زمان|توك توك|بيتك/;
const NEWS_RX = /news|jazeera|arabiya|hadath|ekhbaria|ekhbariya|asharq|bbc|cnn|france ?24|rt ?arab|cnbc|alhurra|hurra|mayadeen|akhbar|ghad|dw ?arabia|cgtn|alam|mubasher|mekameleen|echorouk|ahrar|haqiqa|masirah|alaan|الاخبارية|الجزيرة|العربية|الحدث|الحرة|نيوز|الميادين|الغد|الشرق|العالم|مباشر|مكملين|الشروق|الاحرار|الحقيقة|المسيرة|الان|اخبار|أخبار/;
const SPORTS_RX = /sport|sports|bein|kass|ahly|zamalek|racing|heddaf|ssc|ontime|on ?time|football|soccer|eurosport|wwe|kora|koora|رياض|سبورت|الاهلي|الأهلي|الزمالك|الكاس|كأس|الهداف|اون تايم|بي ان|ريسنج|كورة/;
const KIDS_RX = /kids|toon|baby|cartoon|cn ?arabia|spacetoon|mbc ?3|toyor|karameesh|jannah|junior|majid|سبيس|كرتون|كيدز|اطفال|أطفال|طيور|كراميش|جونيور|ماجد/;
const MUSIC_RX = /music|clip|mazzika|melody|sha3beyat|njoom|hits|pop|موسيق|ميوزيك|كليب|مزيكا|ميلودي|شعبيات|نجوم|هيتس|بوب/;

export function swapBytes(s) {
  if (!s) return '';
  let out = '';
  for (let i = 0; i < s.length; i++) {
    const c = s.charCodeAt(i);
    out += String.fromCharCode(((c & 0xff) << 8) | (c >>> 8));
  }
  return out;
}

export function normalize(name) {
  return String(name || '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim();
}

export function shouldSkipName(name) {
  const trimmed = String(name || '').trim();
  if (!trimmed) return true;
  return SKIP_ARABIZE_RX.test(trimmed);
}

export function hasArabic(text) {
  return ARABIC_CHAR_REGEX.test(String(text || ''));
}

export function arabizeKnown(name, userDict = {}) {
  const rawNorm = normalize(name);
  if (!rawNorm) return null;

  if (userDict[rawNorm]) return userDict[rawNorm];

  let m = BEIN_REGEX.exec(rawNorm);
  if (m) {
    const mid = m[1] ? 'ماكس ' : '';
    return `بي ان سبورت ${mid}${m[2]}`;
  }

  const stripped = rawNorm.replace(HD_SD_ONLY_REGEX, '').trim();
  const strippedExtra = rawNorm.replace(HD_SD_SUFFIX_REGEX, '').trim();

  if (userDict[stripped]) return userDict[stripped];
  if (userDict[strippedExtra]) return userDict[strippedExtra];

  m = BEIN_SIMPLE_REGEX.exec(stripped);
  if (m) {
    const mid = m[1] ? 'ماكس ' : '';
    return `بي ان سبورت ${mid}${m[2]}`;
  }
  m = MBC_NUM_REGEX.exec(stripped);
  if (m) return `ام بي سي ${m[1]}`;
  m = AD_SPORT_REGEX.exec(stripped);
  if (m) return `ابو ظبي الرياضية ${m[1]}`;
  m = KSA_SPORT_REGEX.exec(stripped);
  if (m) return `السعودية الرياضية ${m[1]}`;

  return (
    KNOWN_CHANNELS[rawNorm] ||
    KNOWN_CHANNELS[stripped] ||
    KNOWN_CHANNELS[strippedExtra] ||
    KNOWN_CHANNELS_COMPACT[rawNorm.replace(/ /g, '')] ||
    KNOWN_CHANNELS_COMPACT[stripped.replace(/ /g, '')] ||
    KNOWN_CHANNELS_COMPACT[strippedExtra.replace(/ /g, '')] ||
    null
  );
}

function transliterateLatinToArabic(raw) {
  const s = raw.toLowerCase();
  let sb = '';
  let i = 0;
  while (i < s.length) {
    const rem = s.slice(i);
    if (rem.startsWith('tion')) { sb += 'شن'; i += 4; continue; }
    if (rem.startsWith('sh')) { sb += 'ش'; i += 2; continue; }
    if (rem.startsWith('ch')) { sb += 'تش'; i += 2; continue; }
    if (rem.startsWith('th')) { sb += 'ث'; i += 2; continue; }
    if (rem.startsWith('ph')) { sb += 'ف'; i += 2; continue; }
    if (rem.startsWith('gh')) { sb += 'غ'; i += 2; continue; }
    if (rem.startsWith('kh')) { sb += 'خ'; i += 2; continue; }
    if (rem.startsWith('ee') || rem.startsWith('ea')) { sb += 'ي'; i += 2; continue; }
    if (rem.startsWith('oo') || rem.startsWith('ou')) { sb += 'و'; i += 2; continue; }
    if (rem.startsWith('qu')) { sb += 'كو'; i += 2; continue; }
    const ch = s[i];
    switch (ch) {
      case 'a': sb += 'ا'; break;
      case 'b': sb += 'ب'; break;
      case 'c': sb += i + 1 < s.length && 'eiy'.includes(s[i + 1]) ? 'س' : 'ك'; break;
      case 'd': sb += 'د'; break;
      case 'e': sb += i === 0 ? 'اي' : i === s.length - 1 ? '' : 'ي'; break;
      case 'f': sb += 'ف'; break;
      case 'g': sb += 'ج'; break;
      case 'h': sb += 'ه'; break;
      case 'i': sb += 'ي'; break;
      case 'j': sb += 'ج'; break;
      case 'k': sb += 'ك'; break;
      case 'l': sb += 'ل'; break;
      case 'm': sb += 'م'; break;
      case 'n': sb += 'ن'; break;
      case 'o': sb += 'و'; break;
      case 'p': sb += 'ب'; break;
      case 'q': sb += 'ق'; break;
      case 'r': sb += 'ر'; break;
      case 's': sb += 'س'; break;
      case 't': sb += 'ت'; break;
      case 'u': sb += 'و'; break;
      case 'v': sb += 'ف'; break;
      case 'w': sb += 'و'; break;
      case 'x': sb += 'كس'; break;
      case 'y': sb += 'ي'; break;
      case 'z': sb += 'ز'; break;
      case '3': sb += 'ع'; break;
      case '7': sb += 'ح'; break;
      default:
        if (ch >= '0' && ch <= '9') sb += ch;
        break;
    }
    i++;
  }
  return sb;
}

function segmentCompoundWord(lower, userDict) {
  const n = lower.length;
  const best = new Array(n + 1).fill(null);
  best[0] = [];

  for (let i = 0; i < n; i++) {
    const prev = best[i];
    if (!prev) continue;
    const ch = lower[i];
    if (ch >= '0' && ch <= '9') {
      const cand = prev.concat(ch);
      if (!best[i + 1] || cand.length < best[i + 1].length) {
        best[i + 1] = cand;
      }
    }
    for (let w = 0; w < SEGMENT_WORDS.length; w++) {
      const word = SEGMENT_WORDS[w];
      const end = i + word.length;
      if (end <= n && lower.startsWith(word, i)) {
        const ar = userDict[word] || WORD_DICTIONARY[word];
        if (!ar) continue;
        const cand = prev.concat(ar);
        if (!best[end] || cand.length < best[end].length) {
          best[end] = cand;
        }
      }
    }
    if (i + 5 <= n && (lower.startsWith('al', i) || lower.startsWith('el', i))) {
      const start = i + 2;
      for (let w = 0; w < SEGMENT_WORDS.length; w++) {
        const word = SEGMENT_WORDS[w];
        const end = start + word.length;
        if (end <= n && lower.startsWith(word, start)) {
          const ar = userDict[word] || WORD_DICTIONARY[word];
          if (!ar) continue;
          const prefixed = ar.startsWith('ال') ? ar : `ال${ar}`;
          const cand = prev.concat(prefixed);
          if (!best[end] || cand.length < best[end].length) {
            best[end] = cand;
          }
        }
      }
    }
  }
  const parts = best[n];
  if (!parts || parts.length < 2 || parts.length > 5) return null;
  return parts.join(' ');
}

function resolveToken(rawTok, lower, userDict, allowPhoneticFallback) {
  if (userDict[lower]) return userDict[lower];
  if (WORD_DICTIONARY[lower]) return WORD_DICTIONARY[lower];

  if ((lower.startsWith('al') || lower.startsWith('el')) && lower.length >= 5) {
    const rem = lower.slice(2);
    const base = userDict[rem] || WORD_DICTIONARY[rem];
    if (base) return base.startsWith('ال') ? base : `ال${base}`;
  }

  const ld = LETTERS_PLUS_DIGIT_REGEX.exec(lower);
  if (ld) {
    const wordPart = ld[1];
    const digitPart = ld[2];
    let wordAr = userDict[wordPart] || WORD_DICTIONARY[wordPart] || null;
    if (!wordAr && (wordPart.startsWith('al') || wordPart.startsWith('el')) && wordPart.length >= 5) {
      const rem = wordPart.slice(2);
      const b = userDict[rem] || WORD_DICTIONARY[rem];
      if (b) wordAr = b.startsWith('ال') ? b : `ال${b}`;
    }
    if (wordAr) return `${wordAr} ${digitPart}`;
  }

  if (PURE_DIGITS_REGEX.test(lower)) return lower;

  const isAllUpper = /^[A-Z]+$/.test(rawTok);
  const hasNoVowel = ![...lower].some((ch) => VOWELS.has(ch));
  if (isAllUpper && (rawTok.length === 2 || rawTok.length === 3 || (rawTok.length === 4 && hasNoVowel))) {
    const spelled = [...rawTok].map((ch) => ACRONYM_LETTERS[ch]).filter(Boolean);
    if (spelled.length === rawTok.length) return spelled.join(' ');
  }

  if (lower.length >= 6 && /^[a-z0-9]+$/.test(lower)) {
    const seg = segmentCompoundWord(lower, userDict);
    if (seg) return seg;
  }

  if (allowPhoneticFallback && /[a-z]/.test(lower)) {
    const ph = transliterateLatinToArabic(lower);
    if (ph) return ph;
  }

  return null;
}

export function autoArabize(name, userDict = {}, allowPhoneticFallback = false) {
  if (!name || !String(name).trim()) return { arabicName: null, unknownWords: [] };
  if (ARABIC_CHAR_REGEX.test(name)) return { arabicName: null, unknownWords: [] };

  const camelSplit = name.replace(CAMEL_SPLIT_2, '$1 $2').replace(CAMEL_SPLIT_1, '$1 $2');
  const rawTokens = camelSplit.split(NON_ALNUM_REGEX).filter(Boolean);

  const out = [];
  const unknowns = [];
  let prefixAl = false;
  let hasAnyArabic = false;

  for (const rawTok of rawTokens) {
    const lower = rawTok.toLowerCase();
    if (DROP_TOKENS.has(lower)) continue;
    if (lower === 'al' || lower === 'el') {
      prefixAl = true;
      continue;
    }

    const resolved = resolveToken(rawTok, lower, userDict, allowPhoneticFallback);
    if (!resolved) {
      unknowns.push(lower);
      continue;
    }

    let withPrefix = resolved;
    if (prefixAl) {
      prefixAl = false;
      withPrefix = resolved.startsWith('ال') || /^\d/.test(resolved) ? resolved : `ال${resolved}`;
    }

    if (ARABIC_CHAR_REGEX.test(withPrefix)) hasAnyArabic = true;
    out.push(withPrefix);
  }

  if (unknowns.length > 0 || !hasAnyArabic || out.length === 0) {
    return { arabicName: null, unknownWords: unknowns };
  }

  return {
    arabicName: out.join(' ').replace(/\s+/g, ' ').trim(),
    unknownWords: [],
  };
}

export function classify(englishName, arabicName, matchedKnownDict = false) {
  const combined = `${englishName} ${arabicName}`.toLowerCase();
  if (TEST_RX.test(combined)) return 'TEST';
  if (ISLAMIC_RX.test(combined)) return 'ISLAMIC';
  if (EGYPTIAN_DRAMA_RX.test(combined)) return 'EGYPTIAN_DRAMA';
  if (FOREIGN_MOVIES_RX.test(combined)) return 'FOREIGN_MOVIES';
  if (ARABIC_MOVIES_RX.test(combined)) return 'ARABIC_MOVIES';
  if (NEWS_RX.test(combined)) return 'NEWS';
  if (SPORTS_RX.test(combined)) return 'SPORTS';
  if (KIDS_RX.test(combined)) return 'KIDS';
  if (MUSIC_RX.test(combined)) return 'MUSIC';
  if (matchedKnownDict || arabicName !== englishName) return 'GENERAL';
  return 'OTHER';
}

export function parseUserDictionaryText(text) {
  const map = {};
  String(text || '')
    .split('\n')
    .forEach((line) => {
      const idx = line.indexOf('=');
      if (idx > 0) {
        const key = line.slice(0, idx).trim().toLowerCase();
        const val = line.slice(idx + 1).trim();
        if (key && val) map[key] = val;
      }
    });
  return map;
}

export function mergeUnknownWordsIntoDictText(currentText, unknownCounts, limit = 60) {
  const existingKeys = new Set();
  String(currentText || '')
    .split('\n')
    .forEach((line) => {
      const idx = line.indexOf('=');
      if (idx > 0) existingKeys.add(line.slice(0, idx).trim().toLowerCase());
    });

  const topNew = Object.entries(unknownCounts || {})
    .filter(([word]) => word.length >= 3 && /[a-z]/.test(word) && !existingKeys.has(word))
    .sort((a, b) => b[1] - a[1])
    .slice(0, limit)
    .map(([word]) => `${word}=`);

  if (topNew.length === 0) return currentText || '';
  const trimmed = String(currentText || '').trimEnd();
  return trimmed ? `${trimmed}\n${topNew.join('\n')}` : topNew.join('\n');
}

function cmpStr(a, b) {
  return a < b ? -1 : a > b ? 1 : 0;
}

export function processChannels({
  channels,
  enableKnownArabization,
  enableAutoSpelling,
  allowPhoneticFallback,
  sortMode,
  customOrderText,
  userDictMap,
}) {
  const working = channels.map((c) => ({ ...c }));
  const usedKnownNames = new Set(working.map((c) => c.arabicName));
  const unknownCounts = {};
  let newlyArabizedCount = 0;
  let knownMatchedCount = 0;
  let autoMatchedCount = 0;

  for (let i = 0; i < working.length; i++) {
    const item = working[i];
    if (item.isManualName || item.arabicName !== item.englishName) continue;
    if (shouldSkipName(item.englishName)) continue;

    let matchedKnown = false;
    let candidate = null;

    if (enableKnownArabization) {
      const known = arabizeKnown(item.englishName, userDictMap);
      if (known && !usedKnownNames.has(known)) {
        candidate = known;
        matchedKnown = true;
        usedKnownNames.add(known);
        knownMatchedCount++;
      }
    }

    if (!candidate && enableAutoSpelling) {
      const autoRes = autoArabize(item.englishName, userDictMap, allowPhoneticFallback);
      if (autoRes.arabicName) {
        candidate = autoRes.arabicName;
        autoMatchedCount++;
      } else {
        for (const w of autoRes.unknownWords) {
          unknownCounts[w] = (unknownCounts[w] || 0) + 1;
        }
      }
    }

    if (candidate) {
      const newCat = item.isManualCategory
        ? item.category
        : classify(item.englishName, candidate, matchedKnown);
      working[i] = {
        ...item,
        arabicName: candidate,
        matchedKnownDict: matchedKnown,
        isAiTranslated: false,
        category: newCat,
      };
      newlyArabizedCount++;
    }
  }

  for (let i = 0; i < working.length; i++) {
    const item = working[i];
    if (!item.isManualCategory) {
      item.category = classify(item.englishName, item.arabicName, item.matchedKnownDict);
    }
  }

  const byDb = new Map();
  for (const ch of working) {
    if (!byDb.has(ch.dbIndex)) byDb.set(ch.dbIndex, []);
    byDb.get(ch.dbIndex).push(ch);
  }
  const dbIndices = [...byDb.keys()].sort((a, b) => a - b);
  const sortedResult = [];
  const unmatchedCustomLines = [];

  if (sortMode === 'SMART_N5300') {
    for (const dbIdx of dbIndices) {
      const list = byDb.get(dbIdx).sort(
        (a, b) =>
          CATEGORY_BY_ID[a.category].order - CATEGORY_BY_ID[b.category].order ||
          a.oldMajor - b.oldMajor ||
          cmpStr(a.srvIdText, b.srvIdText)
      );
      list.forEach((ch, idx) => sortedResult.push({ ...ch, newMajor: idx + 1 }));
    }
  } else if (sortMode === 'SPEC_CATEGORY') {
    for (const dbIdx of dbIndices) {
      const list = byDb.get(dbIdx).sort(
        (a, b) =>
          CATEGORY_BY_ID[a.category].specOrder - CATEGORY_BY_ID[b.category].specOrder ||
          a.oldMajor - b.oldMajor ||
          cmpStr(a.srvIdText, b.srvIdText)
      );
      list.forEach((ch, idx) => sortedResult.push({ ...ch, newMajor: idx + 1 }));
    }
  } else if (sortMode === 'KEEP_ORIGINAL') {
    for (const dbIdx of dbIndices) {
      const list = byDb.get(dbIdx).sort(
        (a, b) => a.oldMajor - b.oldMajor || cmpStr(a.srvIdText, b.srvIdText)
      );
      list.forEach((ch) => sortedResult.push({ ...ch, newMajor: ch.oldMajor }));
    }
  } else if (sortMode === 'CUSTOM') {
    const lines = String(customOrderText || '')
      .split('\n')
      .map((s) => s.trim())
      .filter(Boolean);
    const posMap = new Map();
    const hitIdx = new Set();

    lines.forEach((line, lineIdx) => {
      const kl = line.toLowerCase();
      const kn = normalize(line).replace(HD_SD_SUFFIX_REGEX, '').trim();
      const isNum = /^\d+$/.test(kl);
      const numTarget = isNum ? parseInt(kl, 10) : null;

      for (const ch of working) {
        if (posMap.has(ch.id)) continue;
        const matches = isNum
          ? ch.oldMajor === numTarget
          : ch.arabicName.toLowerCase() === kl ||
            ch.englishName.toLowerCase() === kl ||
            (kn && normalize(ch.englishName).replace(HD_SD_SUFFIX_REGEX, '').trim() === kn);
        if (matches) {
          posMap.set(ch.id, lineIdx);
          hitIdx.add(lineIdx);
        }
      }
    });

    lines.forEach((line, idx) => {
      if (!hitIdx.has(idx)) unmatchedCustomLines.push(line);
    });

    for (const dbIdx of dbIndices) {
      const list = byDb.get(dbIdx).sort((a, b) => {
        const pa = posMap.has(a.id) ? posMap.get(a.id) : Number.MAX_SAFE_INTEGER;
        const pb = posMap.has(b.id) ? posMap.get(b.id) : Number.MAX_SAFE_INTEGER;
        return pa - pb || a.oldMajor - b.oldMajor || cmpStr(a.srvIdText, b.srvIdText);
      });
      list.forEach((ch, idx) => sortedResult.push({ ...ch, newMajor: idx + 1 }));
    }
  }

  return {
    channels: sortedResult,
    newlyArabizedCount,
    knownMatchedCount,
    autoMatchedCount,
    unknownWordCounts: unknownCounts,
    unmatchedCustomLines,
  };
}
