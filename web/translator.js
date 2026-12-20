/**
 * 100% FREE, NO-API-KEY, NO-FIREBASE online Arabic translator for remaining channel names.
 * Sends ONLY plain-text channel names (never the ZIP or SQLite database).
 */
const ARABIC_RX = /[\u0600-\u06FF]/;
const NOISE_SUFFIX_RX = /\s*\b(FHD|UHD|4K|HEVC|MPEG4?|H26[45]|AC3|MP4)\b\s*/gi;

function cleanForLookup(name) {
  const c = String(name || '').replace(NOISE_SUFFIX_RX, ' ').replace(/\s+/g, ' ').trim();
  return c || String(name || '').trim();
}

function sanitizeResult(raw) {
  if (!raw) return null;
  const cleaned = String(raw)
    .replace(/\u200B|\uFEFF/g, '')
    .replace(/^["'«»]+|["'«»]+$/g, '')
    .replace(/\s+/g, ' ')
    .trim();
  if (!cleaned || cleaned.length > 64 || !ARABIC_RX.test(cleaned)) return null;
  return cleaned;
}

async function callGoogleTranslateGtx(lines) {
  const joined = lines.join('\n');
  const url = `https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=${encodeURIComponent(joined)}`;
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), 18000);
  try {
    const resp = await fetch(url, { signal: ctrl.signal });
    if (!resp.ok) return null;
    const root = await resp.json();
    const sentences = Array.isArray(root) ? root[0] : null;
    if (!Array.isArray(sentences)) return null;
    const merged = sentences.map((seg) => (Array.isArray(seg) ? seg[0] || '' : '')).join('');
    const parts = merged.split('\n');
    return parts.length === lines.length ? parts : null;
  } finally {
    clearTimeout(timer);
  }
}

async function callMyMemory(query) {
  const url = `https://api.mymemory.translated.net/get?q=${encodeURIComponent(query)}&langpair=en|ar`;
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), 12000);
  try {
    const resp = await fetch(url, { signal: ctrl.signal });
    if (!resp.ok) return null;
    const json = await resp.json();
    const text = json?.responseData?.translatedText || '';
    if (!text || text.startsWith('MYMEMORY WARNING')) return null;
    return text;
  } finally {
    clearTimeout(timer);
  }
}

export async function translateBatchOnline(names) {
  if (!names || names.length === 0) return {};
  const cleanedInputs = names.map(cleanForLookup);
  const results = {};

  let gtxParts = null;
  try {
    gtxParts = await callGoogleTranslateGtx(cleanedInputs);
  } catch {
    gtxParts = null;
  }

  if (gtxParts && gtxParts.length === names.length) {
    names.forEach((orig, idx) => {
      const tr = sanitizeResult(gtxParts[idx]);
      if (tr) results[orig] = tr;
    });
  } else {
    for (let i = 0; i < names.length; i++) {
      try {
        const mm = await callMyMemory(cleanedInputs[i]);
        const tr = sanitizeResult(mm);
        if (tr) results[names[i]] = tr;
      } catch {
        // continue gracefully
      }
    }
  }

  if (Object.keys(results).length === 0 && gtxParts === null) {
    throw new Error('تعذر الاتصال بخدمة الترجمة المجانية من المتصفح (قد يمنع المتصفح الاتصال CORS أو لا يوجد إنترنت). يمكنك استخدام القاموس الموسّع أو «قاموس كلماتك» مباشرة.');
  }

  return results;
}
