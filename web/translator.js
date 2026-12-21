/**
 * 100% FREE, NO-API-KEY, NO-FIREBASE trusted Arabic TV channel name resolver.
 * Sends ONLY plain-text channel names (never the ZIP or SQLite database).
 *
 * Trusted Lookup Priority (all official CORS-enabled public APIs):
 * 1. English Wikipedia → official human-verified Arabic Wikipedia sitelink (`langlinks=ar`).
 * 2. Wikidata verified entity search (`wbsearchentities`, strictly filtered to TV/broadcast entities).
 * 3. Arabic Wikipedia direct TV channel search (title similarity + TV hint check).
 * 4. Optional fallback (`allowMachineFallback = true`, OFF by default): Google Translate `gtx` / MyMemory.
 */
const ARABIC_RX = /[\u0600-\u06FF]/;
const NOISE_SUFFIX_RX = /\s*\b(FHD|UHD|4K|HEVC|MPEG4?|H26[45]|AC3|MP4|DOLBY|HD|SD|SAT|FEED|DVB|FTA)\b\s*/gi;
const TV_DESC_EN_RX = /\b(television|tv|channel|network|broadcaster|broadcasting|satellite|station|news|sports?|movies?|drama|media|cable|arab|arabic|egyptian|saudi|qatari|emirati|kuwaiti|iraqi|syrian|lebanese|jordanian|moroccan|algerian|tunisian|libyan|sudanese|yemeni|palestinian)\b/i;
const TV_DESC_AR_RX = /(تلفزيون|تلفاز|قناة|فضائية|بث|شبكة|إخبارية|رياضية|دراما|أفلام|منوعات|دينية|عربية|مصرية|سعودية|قطرية|إماراتية|كويتية|عراقية|سورية|لبنانية|أردنية|مغربية|جزائرية|تونسية|ليبية|سودانية|يمنية|فلسطينية)/;
const DISAMBIG_STRIP_RX = /\s*\([^)]*(?:قناة|تلفاز|تلفزيون|توضيح|شبكة|محطة|برنامج|tv|channel|network|satellite)[^)]*\)\s*/gi;
const LEADING_CHANNEL_RX = /^(?:قناة|تلفزيون|فضائية)\s+/;
const GENERIC_BAD_AR = new Set([
  'ثعلب', 'حلم', 'فعل', 'واحد', 'اثنان', 'ثلاثة', 'نجم', 'نجمة', 'أعلى', 'شمس', 'حياة',
  'كوكب', 'مباشر', 'إضافي', 'أفضل', 'جديد', 'قديم', 'قناة', 'تلفزيون', 'صوت', 'صورة',
]);

export function cleanForLookup(name) {
  const c = String(name || '')
    .replace(/[_/|]+/g, ' ')
    .replace(NOISE_SUFFIX_RX, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  return c || String(name || '').trim();
}

function normTokenSet(str) {
  return new Set(
    String(str || '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, ' ')
      .split(' ')
      .filter((t) => t.length >= 2 && t !== 'tv' && t !== 'channel' && t !== 'the' && t !== 'satellite' && t !== 'network')
  );
}

function isTitleRelevant(queryClean, candidateTitle) {
  const qNorm = queryClean.toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
  const cNorm = String(candidateTitle || '')
    .replace(/\([^)]*\)/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim();
  if (!qNorm || !cNorm) return false;
  if (cNorm === qNorm || cNorm.replace(/\s+/g, '') === qNorm.replace(/\s+/g, '')) return true;

  const qTokens = normTokenSet(qNorm);
  const cTokens = normTokenSet(cNorm);
  if (qTokens.size === 0 || cTokens.size === 0) return false;

  let overlap = 0;
  for (const t of qTokens) {
    if (cTokens.has(t)) overlap++;
  }
  const ratio = overlap / qTokens.size;
  return ratio >= 0.65;
}

export function sanitizeChannelArabic(raw, allowGeneric = false) {
  if (!raw) return null;
  let cleaned = String(raw)
    .replace(/\u200B|\uFEFF/g, '')
    .replace(DISAMBIG_STRIP_RX, ' ')
    .replace(/^["'«»]+|["'«»]+$/g, '')
    .replace(LEADING_CHANNEL_RX, '')
    .replace(/\s*\([^)]*\)\s*/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  if (!cleaned || cleaned.length > 48 || !ARABIC_RX.test(cleaned)) return null;
  if (cleaned.split(' ').length > 6) return null;
  if (/[.،؛?!:"]/.test(cleaned)) return null;
  if (!allowGeneric && GENERIC_BAD_AR.has(cleaned)) return null;
  return cleaned;
}

async function fetchJsonWithTimeout(url, timeoutMs = 10000) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const resp = await fetch(url, { signal: ctrl.signal });
    if (!resp.ok) return null;
    return await resp.json();
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

async function lookupViaEnWikipedia(queryClean) {
  const searchQuery = `${queryClean} TV channel`;
  const url = `https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=${encodeURIComponent(searchQuery)}&gsrlimit=4&prop=langlinks|description&lllang=ar&lllimit=1&format=json&origin=*`;
  const json = await fetchJsonWithTimeout(url, 9500);
  const pages = json?.query?.pages;
  if (!pages) return null;

  const list = Object.values(pages).sort((a, b) => (a.index || 99) - (b.index || 99));
  for (const page of list) {
    const arLink = page?.langlinks?.[0]?.['*'];
    if (!arLink) continue;
    const desc = String(page.description || '');
    const title = String(page.title || '');
    const isTv = TV_DESC_EN_RX.test(desc) || /\b(tv|channel|television|network)\b/i.test(title);
    if (!isTv) continue;
    if (!isTitleRelevant(queryClean, title)) continue;
    const cleaned = sanitizeChannelArabic(arLink, true);
    if (cleaned) return { name: cleaned, source: 'ويكيبيديا' };
  }
  return null;
}

async function lookupViaWikidata(queryClean) {
  const url = `https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${encodeURIComponent(queryClean)}&language=en&uselang=ar&type=item&limit=5&format=json&origin=*`;
  const json = await fetchJsonWithTimeout(url, 9500);
  const items = Array.isArray(json?.search) ? json.search : [];
  for (const item of items) {
    const desc = String(item.description || '');
    const arLabel = String(item.label || '');
    const enMatch = String(item.match?.text || item.label || '');
    const isTv = TV_DESC_AR_RX.test(desc) || TV_DESC_EN_RX.test(desc);
    if (!isTv) continue;
    if (!ARABIC_RX.test(arLabel)) continue;
    if (enMatch && !ARABIC_RX.test(enMatch) && !isTitleRelevant(queryClean, enMatch)) continue;
    const cleaned = sanitizeChannelArabic(arLabel, true);
    if (cleaned) return { name: cleaned, source: 'ويكي بيانات' };
  }
  return null;
}

async function lookupViaArWikipedia(queryClean) {
  const q = `قناة ${queryClean}`;
  const url = `https://ar.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encodeURIComponent(q)}&srlimit=3&format=json&origin=*`;
  const json = await fetchJsonWithTimeout(url, 9500);
  const hits = Array.isArray(json?.query?.search) ? json.query.search : [];
  for (const hit of hits) {
    const title = String(hit.title || '');
    const snippet = String(hit.snippet || '');
    const isTv = TV_DESC_AR_RX.test(title) || TV_DESC_AR_RX.test(snippet);
    if (!isTv) continue;
    const cleaned = sanitizeChannelArabic(title, false);
    if (!cleaned) continue;
    // Require exact-ish channel hint inside snippet mentioning the English name
    const lowSnip = snippet.toLowerCase();
    const firstWord = queryClean.toLowerCase().split(' ').find((w) => w.length >= 3);
    if (firstWord && !lowSnip.includes(firstWord) && !title.toLowerCase().includes(firstWord)) continue;
    return { name: cleaned, source: 'ويكيبيديا عربي' };
  }
  return null;
}

async function callGoogleTranslateGtx(lines) {
  const joined = lines.join('\n');
  const url = `https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=${encodeURIComponent(joined)}`;
  const json = await fetchJsonWithTimeout(url, 15000);
  const sentences = Array.isArray(json) ? json[0] : null;
  if (!Array.isArray(sentences)) return null;
  const merged = sentences.map((seg) => (Array.isArray(seg) ? seg[0] || '' : '')).join('');
  const parts = merged.split('\n');
  return parts.length === lines.length ? parts : null;
}

async function callMyMemory(query) {
  const url = `https://api.mymemory.translated.net/get?q=${encodeURIComponent(query)}&langpair=en|ar`;
  const json = await fetchJsonWithTimeout(url, 10000);
  const text = json?.responseData?.translatedText || '';
  if (!text || text.startsWith('MYMEMORY WARNING')) return null;
  return text;
}

async function resolveOneTrusted(queryClean) {
  // 1. Official English Wikipedia -> Arabic Wikipedia sitelink
  const enWiki = await lookupViaEnWikipedia(queryClean);
  if (enWiki) return enWiki;

  // 2. Official Wikidata verified TV entity
  const wd = await lookupViaWikidata(queryClean);
  if (wd) return wd;

  // 3. Arabic Wikipedia direct TV search
  const arWiki = await lookupViaArWikipedia(queryClean);
  if (arWiki) return arWiki;

  return null;
}

async function mapWithConcurrency(items, limit, worker) {
  const results = new Array(items.length);
  let cursor = 0;
  const runners = Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (cursor < items.length) {
      const idx = cursor++;
      results[idx] = await worker(items[idx], idx);
    }
  });
  await Promise.all(runners);
  return results;
}

/**
 * Resolves a batch of English channel names using trusted encyclopedic broadcast sources first.
 * Returns `{ results, sources, trustedCount, fallbackCount }`.
 */
export async function translateBatchDetailed(names, options = {}) {
  const { allowMachineFallback = false } = options;
  if (!names || names.length === 0) {
    return { results: {}, sources: {}, trustedCount: 0, fallbackCount: 0 };
  }

  const cleanedInputs = names.map(cleanForLookup);
  const results = {};
  const sources = {};
  let trustedCount = 0;
  let fallbackCount = 0;

  // Tiers 1-3: Trusted Wikipedia / Wikidata lookup with polite concurrency
  const trustedHits = await mapWithConcurrency(cleanedInputs, 4, (cleaned) => resolveOneTrusted(cleaned));
  const missedIndices = [];

  names.forEach((orig, idx) => {
    const hit = trustedHits[idx];
    if (hit && hit.name) {
      results[orig] = hit.name;
      sources[orig] = hit.source;
      trustedCount++;
    } else {
      missedIndices.push(idx);
    }
  });

  // Optional Tier 4: Strict sanitized machine translation fallback (OFF by default)
  if (allowMachineFallback && missedIndices.length > 0) {
    const missNames = missedIndices.map((i) => names[i]);
    const missClean = missedIndices.map((i) => cleanedInputs[i]);
    let gtxParts = null;
    try {
      gtxParts = await callGoogleTranslateGtx(missClean);
    } catch {
      gtxParts = null;
    }

    if (gtxParts && gtxParts.length === missNames.length) {
      missNames.forEach((orig, i) => {
        const tr = sanitizeChannelArabic(gtxParts[i], false);
        if (tr) {
          results[orig] = tr;
          sources[orig] = 'ترجمة مساعدة';
          fallbackCount++;
        }
      });
    } else {
      for (let i = 0; i < missNames.length; i++) {
        const mm = await callMyMemory(missClean[i]);
        const tr = sanitizeChannelArabic(mm, false);
        if (tr) {
          results[missNames[i]] = tr;
          sources[missNames[i]] = 'ترجمة مساعدة';
          fallbackCount++;
        }
      }
    }
  }

  return { results, sources, trustedCount, fallbackCount };
}

export async function translateBatchOnline(names, options = {}) {
  const { results } = await translateBatchDetailed(names, options);
  return results;
}
