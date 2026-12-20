/**
 * Exact JavaScript port of TatweelStretcher.kt
 * Applies tatweel (ـ U+0640) stretching to Arabic names ONLY at export time.
 */
export const TATWEEL = '\u0640';

const NON_JOINING = new Set(['ا', 'أ', 'إ', 'آ', 'د', 'ذ', 'ر', 'ز', 'و', 'ؤ', 'ة', 'ء', 'ى']);
const ALEFS = new Set(['ا', 'أ', 'إ', 'آ']);

function isArabicLetter(ch) {
  const code = ch.charCodeAt(0);
  return (code >= 0x0621 && code <= 0x063A) || (code >= 0x0641 && code <= 0x064A);
}

export const TATWEEL_LEVELS = [
  { level: 0, labelAr: 'عادي' },
  { level: 1, labelAr: 'مط خفيف' },
  { level: 2, labelAr: 'متوسط' },
  { level: 3, labelAr: 'عريض جدًا' },
];

export function stretch(text, level) {
  const clamped = Math.max(0, Math.min(3, Number(level) || 0));
  if (!text || clamped === 0 || text.length < 2) return text || '';
  const kashida = TATWEEL.repeat(clamped);
  let out = '';
  for (let i = 0; i < text.length; i++) {
    const ch = text[i];
    out += ch;
    if (i + 1 < text.length) {
      const next = text[i + 1];
      const canJoin =
        isArabicLetter(ch) &&
        isArabicLetter(next) &&
        !NON_JOINING.has(ch) &&
        !(ch === 'ل' && ALEFS.has(next));
      if (canJoin) out += kashida;
    }
  }
  return out;
}
