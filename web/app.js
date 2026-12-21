import {
  CHANNEL_CATEGORIES,
  CATEGORY_BY_ID,
  SORT_MODES,
  arabizeKnown,
  autoArabize,
  classify,
  mergeUnknownWordsIntoDictText,
  parseUserDictionaryText,
  processChannels,
  shouldSkipName,
} from './arabizer.js';
import { KNOWN_CHANNELS, WORD_DICTIONARY } from './dictionaries.js';
import {
  downloadZipBytes,
  ensureZipExtension,
  exportSamsungZipBytes,
  getEngineStatusLabel,
  loadSamsungZipFile,
  shareOrDownloadZipBytes,
} from './samsung-zip.js';
import { runSelfTests } from './self-test.js';
import { TATWEEL_LEVELS, stretch } from './tatweel.js';
import { translateBatchDetailed } from './translator.js';

const STORAGE_THEME = 'temo_n5300_theme';
const STORAGE_ACCENT = 'temo_samsung_accent';
const STORAGE_BG = 'temo_samsung_bg';
const STORAGE_MACHINE_FALLBACK = 'temo_samsung_machine_fallback';
const STORAGE_USER_DICT = 'temo_n5300_user_dict';

const WALLPAPERS = [
  { id: 'emerald', label: 'موج زمردي', preview: './assets/bg-emerald.jpg' },
  { id: 'sapphire', label: 'شفق أزرق', preview: './assets/bg-sapphire.jpg' },
  { id: 'violet', label: 'كون بنفسجي', preview: './assets/bg-violet.jpg' },
  { id: 'amber', label: 'حرير ذهبي', preview: './assets/bg-amber.jpg' },
  { id: 'glacier', label: 'كريستال جليدي', preview: './assets/bg-glacier.jpg' },
  { id: 'classic', label: 'شاشة كلاسيكية', preview: './assets/hero-banner.jpg' },
  { id: 'none', label: 'بدون صورة', preview: '' },
];

const ACCENTS = [
  { id: 'emerald', label: 'زمردي', color: '#39C6AA' },
  { id: 'sapphire', label: 'أزرق سماوي', color: '#38BDF8' },
  { id: 'violet', label: 'بنفسجي ملكي', color: '#A78BFA' },
  { id: 'amber', label: 'ذهبي عنبري', color: '#F0BC58' },
  { id: 'rose', label: 'مرجاني وردي', color: '#FB7185' },
  { id: 'cyan', label: 'فيروزي جليدي', color: '#2DD4BF' },
];

const state = {
  activeTab: 'HOME',
  themeMode: localStorage.getItem(STORAGE_THEME) || 'DARK',
  accentColor: localStorage.getItem(STORAGE_ACCENT) || 'emerald',
  wallpaper: localStorage.getItem(STORAGE_BG) || 'emerald',
  allowMachineFallback: localStorage.getItem(STORAGE_MACHINE_FALLBACK) === '1',
  isLoading: false,
  isExporting: false,
  isTranslating: false,
  translateProgressText: '',
  loadedPackage: null,
  channels: [],
  enableKnownArabization: true,
  enableAutoSpelling: true,
  allowPhoneticFallback: false,
  sortMode: 'SMART_N5300',
  customOrderText: '',
  tatweelLevel: 0,
  outputFileName: '',
  userDictText: localStorage.getItem(STORAGE_USER_DICT) || '',
  remainingUnknownWords: 0,
  unmatchedCustomLines: [],
  hasAppliedOnce: false,
  searchQuery: '',
  selectedCategory: null,
  onlyModified: false,
  selectionMode: false,
  selectedIds: new Set(),
  selfTestResults: [],
  guideTestInput: '',
  errorBanner: null,
  successBanner: null,
  editingChannelId: null,
  bulkDialog: null, // null | 'MOVE' | 'CATEGORY'
};

const KNOWN_COUNT = Object.keys(KNOWN_CHANNELS).length;
const WORD_COUNT = Object.keys(WORD_DICTIONARY).length;

const $home = document.getElementById('tab-home');
const $channels = document.getElementById('tab-channels');
const $guide = document.getElementById('tab-guide');
const $modalRoot = document.getElementById('modal-root');
const $toast = document.getElementById('toast');
const $fileInput = document.getElementById('zip-file-input');
const $navBadge = document.getElementById('nav-channel-badge');

let toastTimer = null;

function esc(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function showToast(text, isError = false) {
  $toast.textContent = text;
  $toast.className = `toast${isError ? ' error' : ''}`;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => $toast.classList.add('hidden'), 4200);
}

function applyTheme() {
  const root = document.documentElement;
  if (state.themeMode === 'SYSTEM') {
    root.removeAttribute('data-theme');
  } else {
    root.setAttribute('data-theme', state.themeMode.toLowerCase());
  }
  root.setAttribute('data-accent', state.accentColor || 'emerald');
  root.setAttribute('data-bg', state.wallpaper || 'emerald');
}

function getNormalizedOutputName() {
  const base = state.outputFileName.trim() || state.loadedPackage?.fileName || 'Channel_list_Samsung.zip';
  return ensureZipExtension(base);
}

function getRemainingUntranslated() {
  return state.channels.filter(
    (c) => !c.isManualName && !c.matchedKnownDict && c.arabicName === c.englishName && !shouldSkipName(c.englishName)
  );
}

function getCategoryCounts() {
  const map = {};
  for (const ch of state.channels) {
    map[ch.category] = (map[ch.category] || 0) + 1;
  }
  return map;
}

function cmpStr(a, b) {
  return a < b ? -1 : a > b ? 1 : 0;
}

function getFilteredChannels() {
  const q = state.searchQuery.trim().toLowerCase();
  return state.channels
    .filter((ch) => {
      if (state.selectedCategory && ch.category !== state.selectedCategory) return false;
      if (state.onlyModified && ch.arabicName === ch.englishName) return false;
      if (!q) return true;
      return (
        ch.arabicName.toLowerCase().includes(q) ||
        ch.englishName.toLowerCase().includes(q) ||
        String(ch.oldMajor).includes(q) ||
        String(ch.newMajor).includes(q)
      );
    })
    .sort((a, b) => a.dbIndex - b.dbIndex || a.newMajor - b.newMajor || cmpStr(a.srvIdText, b.srvIdText));
}

function updateNavUI() {
  document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.tab === state.activeTab);
  });
  const count = state.channels.length;
  if (count > 0) {
    $navBadge.textContent = count > 999 ? `${Math.floor(count / 1000)}k+` : String(count);
    $navBadge.classList.remove('hidden');
  } else {
    $navBadge.classList.add('hidden');
  }
  $home.classList.toggle('hidden', state.activeTab !== 'HOME');
  $channels.classList.toggle('hidden', state.activeTab !== 'CHANNELS');
  $guide.classList.toggle('hidden', state.activeTab !== 'GUIDE');
}

function setTab(tab) {
  state.activeTab = tab;
  updateNavUI();
  renderCurrentTab();
  window.scrollTo({ top: 0, behavior: 'instant' });
}

function renderAll() {
  applyTheme();
  updateNavUI();
  renderHome();
  renderChannels();
  renderGuide();
  renderModal();
}

function renderCurrentTab() {
  if (state.activeTab === 'HOME') renderHome();
  else if (state.activeTab === 'CHANNELS') renderChannels();
  else if (state.activeTab === 'GUIDE') renderGuide();
}

async function handleImportFile(file) {
  if (!file) return;
  state.isLoading = true;
  state.errorBanner = null;
  state.successBanner = null;
  state.selectionMode = false;
  state.selectedIds.clear();
  renderHome();

  try {
    const pkg = await loadSamsungZipFile(file, (notice) => showToast(notice, false));
    state.loadedPackage = pkg;
    state.channels = pkg.channels;
    state.outputFileName = pkg.fileName;
    state.remainingUnknownWords = 0;
    state.unmatchedCustomLines = [];
    state.searchQuery = '';
    state.selectedCategory = null;
    state.onlyModified = false;

    const dbSummary = pkg.databases.map((d) => `${d.entryPath.split('/').pop()}: ${d.channelCount}`).join(' + ');
    const favNote = pkg.totalFavRows > 0 ? ` • المفضلة: ${pkg.totalFavRows}` : '';
    const msg = `تمت قراءة ${pkg.channels.length} قناة (${dbSummary})${favNote} — المحرك: ${getEngineStatusLabel()}.`;
    state.successBanner = msg;
    showToast(msg);
  } catch (err) {
    const msg = err?.message || 'تعذرت قراءة ملف القنوات.';
    state.errorBanner = msg;
    showToast(msg, true);
  } finally {
    state.isLoading = false;
    renderAll();
  }
}

function handleApplyProcessing(navigateToChannels = true) {
  if (state.channels.length === 0) return;
  const userDictMap = parseUserDictionaryText(state.userDictText);
  const res = processChannels({
    channels: state.channels,
    enableKnownArabization: state.enableKnownArabization,
    enableAutoSpelling: state.enableAutoSpelling,
    allowPhoneticFallback: state.allowPhoneticFallback,
    sortMode: state.sortMode,
    customOrderText: state.customOrderText,
    userDictMap,
  });

  if (state.enableAutoSpelling && !state.allowPhoneticFallback) {
    state.userDictText = mergeUnknownWordsIntoDictText(state.userDictText, res.unknownWordCounts, 60);
    localStorage.setItem(STORAGE_USER_DICT, state.userDictText);
  }

  state.channels = res.channels;
  state.remainingUnknownWords = Object.keys(res.unknownWordCounts).length;
  state.unmatchedCustomLines = res.unmatchedCustomLines;
  state.selectionMode = false;
  state.selectedIds.clear();

  const totalRenamed = state.channels.filter((c) => c.arabicName !== c.englishName).length;
  const msg = `اتعرّب ${res.newlyArabizedCount} قناة جديدة (مشهورة: ${res.knownMatchedCount}، إملاء تلقائي: ${res.autoMatchedCount}، إجمالي: ${totalRenamed})${
    state.remainingUnknownWords > 0
      ? ` • باقي ${state.remainingUnknownWords} كلمة غير معروفة أضفناها في قاموس كلماتك.`
      : '.'
  }`;
  state.errorBanner = null;
  state.successBanner = msg;
  showToast(msg);
  if (navigateToChannels) {
    state.activeTab = 'CHANNELS';
  }
  renderAll();
}

async function handleFreeOnlineTranslate() {
  if (state.isTranslating || state.channels.length === 0) return;
  const remainingUnique = [...new Set(getRemainingUntranslated().map((c) => c.englishName))];
  if (remainingUnique.length === 0) {
    showToast('كل القنوات القابلة للترجمة متعربة بالفعل.');
    return;
  }

  state.isTranslating = true;
  state.errorBanner = null;
  let processed = 0;
  let trustedTotal = 0;
  let fallbackTotal = 0;
  let batchErr = null;
  const total = remainingUnique.length;
  state.translateProgressText = `جاري البحث في ويكيبيديا وويكي بيانات 0 من ${total}...`;
  renderCurrentTab();

  const BATCH = 12;
  try {
    for (let i = 0; i < total; i += BATCH) {
      const batch = remainingUnique.slice(i, i + BATCH);
      let resp;
      try {
        resp = await translateBatchDetailed(batch, {
          allowMachineFallback: state.allowMachineFallback,
        });
      } catch (err) {
        batchErr = err?.message || 'توقف البحث بسبب خطأ في الاتصال.';
        break;
      }
      processed += batch.length;
      const map = resp?.results || {};
      const sources = resp?.sources || {};
      if (Object.keys(map).length > 0) {
        state.channels = state.channels.map((ch) => {
          const tr = map[ch.englishName];
          if (tr && !ch.isManualName && !ch.matchedKnownDict && ch.arabicName === ch.englishName) {
            if (sources[ch.englishName] === 'ترجمة مساعدة') fallbackTotal++;
            else trustedTotal++;
            return {
              ...ch,
              arabicName: tr,
              isAiTranslated: true,
              category: ch.isManualCategory ? ch.category : classify(ch.englishName, tr, false),
            };
          }
          return ch;
        });
      }
      state.translateProgressText = `جاري التحقق من الأسماء الرسمية ${processed} من ${total}...`;
      renderCurrentTab();
    }
  } finally {
    state.isTranslating = false;
    state.translateProgressText = '';
    const totalAccepted = trustedTotal + fallbackTotal;
    let summary;
    if (batchErr) {
      summary = `${batchErr}${totalAccepted > 0 ? ` — تم الاحتفاظ بـ ${totalAccepted} قناة.` : ''}`;
    } else if (totalAccepted === 0) {
      summary = 'لم يتم العثور على أسماء عربية رسمية إضافية في المصادر الموثوقة (ويكيبيديا / ويكي بيانات). يمكنك إضافتها في «قاموس كلماتك» أو تفعيل الترجمة المساعدة من الإعدادات.';
    } else {
      summary = `تم جلب ${trustedTotal} اسم موثوق من ويكيبيديا/ويكي بيانات${fallbackTotal > 0 ? ` و${fallbackTotal} عبر الترجمة المساعدة` : ''}. راجع الأسماء قبل الحفظ.`;
    }
    if (batchErr) state.errorBanner = summary;
    else state.successBanner = summary;
    showToast(summary, Boolean(batchErr && totalAccepted === 0));
    renderAll();
  }
}

async function handleExport(mode = 'download') {
  if (!state.loadedPackage || state.isExporting) return;
  state.isExporting = true;
  state.errorBanner = null;
  renderCurrentTab();
  try {
    const bytes = await exportSamsungZipBytes(
      state.loadedPackage,
      state.channels,
      state.tatweelLevel,
      (notice) => showToast(notice, false)
    );
    const name = getNormalizedOutputName();
    if (mode === 'share') {
      const outcome = await shareOrDownloadZipBytes(bytes, name);
      const msg = outcome === 'shared'
        ? `تمت مشاركة ${name} بنجاح.`
        : `تم تنزيل ${name} بنجاح (المشاركة المباشرة غير مدعومة في هذا المتصفح).`;
      state.successBanner = msg;
      showToast(msg);
    } else {
      downloadZipBytes(bytes, name);
      const kb = Math.max(1, Math.round(bytes.length / 1024));
      const msg = `تم التحقق وتنزيل الملف بنجاح (${name} • ${kb} كيلوبايت). صدّر دائمًا من نفس التلفزيون واستورد له.`;
      state.successBanner = msg;
      showToast(msg);
    }
  } catch (err) {
    if (err?.name === 'AbortError') return;
    const msg = err?.message || 'حدث خطأ أثناء فحص وتجهيز الملف الجديد.';
    state.errorBanner = msg;
    showToast(msg, true);
  } finally {
    state.isExporting = false;
    renderAll();
  }
}

function moveChannelsToPosition(targetIds, targetPos1Based) {
  const byDb = new Map();
  for (const ch of state.channels) {
    if (!byDb.has(ch.dbIndex)) byDb.set(ch.dbIndex, []);
    byDb.get(ch.dbIndex).push(ch);
  }
  const map = new Map();
  for (const [, listRaw] of byDb.entries()) {
    const sorted = [...listRaw].sort((a, b) => a.newMajor - b.newMajor || cmpStr(a.srvIdText, b.srvIdText));
    const moving = sorted.filter((c) => targetIds.has(c.id));
    if (moving.length === 0) {
      sorted.forEach((c, idx) => map.set(c.id, { ...c, newMajor: idx + 1 }));
      continue;
    }
    const staying = sorted.filter((c) => !targetIds.has(c.id));
    const insertIdx = Math.max(0, Math.min(staying.length, targetPos1Based - 1));
    staying.splice(insertIdx, 0, ...moving);
    staying.forEach((c, idx) => map.set(c.id, { ...c, newMajor: idx + 1 }));
  }
  state.channels = state.channels
    .map((c) => map.get(c.id) || c)
    .sort((a, b) => a.dbIndex - b.dbIndex || a.newMajor - b.newMajor || cmpStr(a.srvIdText, b.srvIdText));
}

function shiftChannels(targetIds, direction) {
  const byDb = new Map();
  for (const ch of state.channels) {
    if (!byDb.has(ch.dbIndex)) byDb.set(ch.dbIndex, []);
    byDb.get(ch.dbIndex).push(ch);
  }
  const map = new Map();
  for (const [, listRaw] of byDb.entries()) {
    const list = [...listRaw].sort((a, b) => a.newMajor - b.newMajor || cmpStr(a.srvIdText, b.srvIdText));
    if (direction < 0) {
      for (let i = 1; i < list.length; i++) {
        if (targetIds.has(list[i].id) && !targetIds.has(list[i - 1].id)) {
          [list[i], list[i - 1]] = [list[i - 1], list[i]];
        }
      }
    } else {
      for (let i = list.length - 2; i >= 0; i--) {
        if (targetIds.has(list[i].id) && !targetIds.has(list[i + 1].id)) {
          [list[i], list[i + 1]] = [list[i + 1], list[i]];
        }
      }
    }
    list.forEach((c, idx) => map.set(c.id, { ...c, newMajor: idx + 1 }));
  }
  state.channels = state.channels
    .map((c) => map.get(c.id) || c)
    .sort((a, b) => a.dbIndex - b.dbIndex || a.newMajor - b.newMajor || cmpStr(a.srvIdText, b.srvIdText));
}

/* ==================== RENDER HOME ==================== */
function renderHome() {
  const pkg = state.loadedPackage;
  const total = state.channels.length;
  const renamed = state.channels.filter((c) => c.arabicName !== c.englishName).length;
  const isSwapped = pkg ? pkg.databases.some((d) => d.isByteSwapped) : false;
  const remainingCount = getRemainingUntranslated().length;
  const counts = getCategoryCounts();
  const primaryCats = CHANNEL_CATEGORIES.filter((c) => c.isPrimary);

  const step1State = pkg ? 'done' : 'active';
  const step2State = !pkg ? '' : renamed > 0 ? 'done' : 'active';
  const step3State = pkg && renamed > 0 ? 'active' : '';

  let html = `
    <div class="hero-card" id="hero-drop-zone">
      <div class="hero-scrim">
        <div class="hero-top-row">
          <span class="chip-model">📺 جميع شاشات سامسونج</span>
          <span class="dev-badge">&lt;/&gt; Developer Temo © 2026</span>
        </div>
        <div>
          <h1 class="hero-title">معرّب سامسونج</h1>
          <p class="hero-desc">استورد ملف القنوات (.zip) من أي شاشة سامسونج ذكية لتعريب جميع الأسماء وترتيبها تلقائيًا بتصميم زجاجي سريع وآمن — ملفاتك لا تغادر جهازك أبدًا.</p>
        </div>
        <button type="button" class="btn btn-hero" id="btn-import-hero" ${state.isLoading || state.isExporting ? 'disabled' : ''}>
          ${state.isLoading ? '<span class="spinner"></span> جاري القراءة...' : pkg ? '⬆️ اختيار ملف آخر' : '⬆️ استيراد ملف القنوات (.zip)'}
        </button>
        <div class="drop-hint">أو اسحب ملف القنوات .zip وأفلته هنا مباشرة</div>
      </div>
    </div>

    <div class="workflow-bar" aria-label="خطوات العمل">
      <div class="wf-step ${step1State}">
        <span class="wf-dot">${pkg ? '✓' : '1'}</span>
        <span>استيراد الملف</span>
      </div>
      <div class="wf-step ${step2State}">
        <span class="wf-dot">${step2State === 'done' ? '✓' : '2'}</span>
        <span>تعريب وترتيب</span>
      </div>
      <div class="wf-step ${step3State}">
        <span class="wf-dot">3</span>
        <span>حفظ للفلاشة</span>
      </div>
    </div>
  `;

  if (state.errorBanner) {
    html += `
      <div class="status-banner error">
        <span>⚠️ ${esc(state.errorBanner)}</span>
        <button type="button" class="icon-btn" id="btn-dismiss-banner" aria-label="إغلاق">✕</button>
      </div>
    `;
  } else if (state.successBanner) {
    html += `
      <div class="status-banner success">
        <span>✅ ${esc(state.successBanner)}</span>
        <button type="button" class="icon-btn" id="btn-dismiss-banner" aria-label="إغلاق">✕</button>
      </div>
    `;
  }

  if (!pkg) {
    html += `
      <div class="card">
        <h2 class="card-title">الترتيب الذكي لجميع شاشات سامسونج</h2>
        <p class="card-subtitle">يدعم ملفات القنوات المصدّرة عبر USB من جميع موديلات سامسونج الذكية (Tizen / QLED / Crystal UHD / Series J–D) بهذا التسلسل التلقائي:</p>
        <div style="display:flex;flex-direction:column;gap:8px;">
          ${primaryCats
            .map(
              (c, idx) => `
            <div class="order-row" style="background:${c.color}18;border-color:${c.color}40;">
              <span class="order-num" style="background:${c.color};">${idx + 1}</span>
              <span>${esc(c.arabicLabel)}</span>
            </div>`
            )
            .join('')}
        </div>
        <p class="hint-text">يليها تلقائيًا: عامة ← أطفال ← موسيقى ← أخرى ← تجريبية (في الآخر).</p>
      </div>
      ${renderBackupWarning()}
    `;
  } else {
    const hasDup = pkg.databases.some((d) => d.hasDuplicateOriginalMajors);
    const meta = pkg.metadataInfo;
    const hasMeta = meta.seiVersion || meta.analogCountry || meta.digitalCountry;
    const metaParts = [];
    if (meta.seiVersion) metaParts.push(`SEI=${meta.seiVersion}`);
    if (meta.analogCountry) metaParts.push(`ANALOG=${meta.analogCountry}`);
    if (meta.digitalCountry) metaParts.push(`DIGITAL=${meta.digitalCountry}`);

    html += `
      <div class="card">
        <div class="file-summary-head">
          <div class="file-icon-box">🗜️</div>
          <div class="file-info">
            <div class="file-name ltr">${esc(pkg.fileName)}</div>
            <div class="card-subtitle">تمت قراءة القائمة الكاملة بنجاح</div>
          </div>
          <button type="button" class="btn btn-tonal" id="btn-open-all">عرض الكل</button>
        </div>
        <div class="stats-grid">
          <div class="stat-pill primary">
            <div class="stat-val mono">${total}</div>
            <div class="stat-lbl">إجمالي القنوات</div>
          </div>
          <div class="stat-pill secondary">
            <div class="stat-val mono">${renamed}</div>
            <div class="stat-lbl">معرّبة</div>
          </div>
          <div class="stat-pill tertiary">
            <div class="stat-val mono">${isSwapped ? 'مقلوب' : pkg.databases.length}</div>
            <div class="stat-lbl">${isSwapped ? 'ترميز UTF-16' : 'قواعد بيانات'}</div>
          </div>
        </div>
        ${
          pkg.totalFavRows > 0 || hasMeta || hasDup
            ? `
          <div class="meta-box">
            ${pkg.totalFavRows > 0 ? `<div>❤️ قوائم المفضلة (SRV_FAV): <strong>${pkg.totalFavRows}</strong> — محفوظة كما هي</div>` : ''}
            ${hasMeta ? `<div class="mono ltr" style="color:var(--muted);">metadata.xml (read-only): ${esc(metaParts.join(' • '))}</div>` : ''}
            ${hasDup ? `<div style="color:var(--primary);">ملاحظة: الملف يحتوي أرقام قنوات مكررة (مثل OTA) ويتم التعامل مع كل قناة بمعرّفها الفريد srvId بأمان.</div>` : ''}
          </div>`
            : ''
        }
      </div>

      <div class="card">
        <div class="card-title-row">
          <span style="color:var(--primary);font-size:18px;">⚙️</span>
          <h2 class="card-title">إعدادات التعريب والترتيب</h2>
        </div>

        <label class="switch-row">
          <div class="switch-text">
            <div class="switch-title">تعريب أسماء القنوات المشهورة تلقائيًا</div>
            <div class="switch-desc">قاموس مدمج (${KNOWN_COUNT} قناة) بإملاء عربي صحيح</div>
          </div>
          <input type="checkbox" class="switch-input" id="sw-known" ${state.enableKnownArabization ? 'checked' : ''} />
        </label>

        <label class="switch-row accent">
          <div class="switch-text">
            <div class="switch-title">تعريب الكلمات من القاموس فقط (بدون تخمين)</div>
            <div class="switch-desc">يشمل فك الأسماء الملتصقة (${WORD_COUNT} كلمة). الكلمات المجهولة تنزل في «قاموس كلماتك».</div>
          </div>
          <input type="checkbox" class="switch-input" id="sw-auto" ${state.enableAutoSpelling ? 'checked' : ''} />
        </label>

        ${
          state.enableAutoSpelling
            ? `
          <label class="switch-row ${state.allowPhoneticFallback ? 'warn' : ''}">
            <div class="switch-text">
              <div class="switch-title">نطق تقريبي للكلمات المجهولة (اختياري)</div>
              <div class="switch-desc">مغلق افتراضيًا: قد ينتج إملاء غير دقيق للأسماء غير الموجودة في القاموس</div>
            </div>
            <input type="checkbox" class="switch-input" id="sw-phonetic" ${state.allowPhoneticFallback ? 'checked' : ''} />
          </label>`
            : ''
        }

        <div style="display:flex;flex-direction:column;gap:8px;">
          <div class="field-label">نظام الترتيب وإعادة الترقيم:</div>
          ${SORT_MODES.map(
            (m) => `
            <label class="radio-card ${state.sortMode === m.id ? 'selected' : ''}">
              <input type="radio" name="sort-mode" value="${m.id}" ${state.sortMode === m.id ? 'checked' : ''} />
              <div style="flex:1;min-width:0;">
                <div class="radio-title">${esc(m.titleAr)}</div>
                <div class="radio-sub">${esc(m.subtitleAr)}</div>
                ${
                  m.id === 'SMART_N5300' && state.sortMode === 'SMART_N5300'
                    ? `<div class="sequence-strip">${primaryCats
                        .map(
                          (c, idx) =>
                            `<span class="seq-pill" style="color:${c.color};background:${c.color}1C;border-color:${c.color}55;">${idx + 1}. ${esc(c.shortLabel)}</span>`
                        )
                        .join('')}</div>`
                    : ''
                }
              </div>
            </label>`
          ).join('')}
        </div>

        ${
          state.sortMode === 'CUSTOM'
            ? `
          <div>
            <label class="field-label" for="ta-custom-order">اكتب كل قناة في سطر (اسم عربي / إنجليزي / رقم):</label>
            <textarea id="ta-custom-order" class="field-textarea" placeholder="المجد للقرآن&#10;الحياة دراما&#10;روتانا سينما&#10;MBC 2&#10;الجزيرة&#10;205">${esc(state.customOrderText)}</textarea>
          </div>`
            : ''
        }

        <div style="display:flex;flex-direction:column;gap:6px;">
          <div class="field-label">
            <label for="ta-user-dict">📚 قاموس كلماتك (كلمة=الإملاء الصح)</label>
            ${
              state.remainingUnknownWords > 0
                ? `<span class="cat-badge" style="background:var(--secondary-container);color:var(--on-secondary-container);border-color:var(--secondary);">${state.remainingUnknownWords} مجهولة</span>`
                : ''
            }
          </div>
          <textarea id="ta-user-dict" class="field-textarea" placeholder="مثال:&#10;myword=كلمتي&#10;my channel=قناتي المفضلة">${esc(state.userDictText)}</textarea>
          <span class="hint-text">بعد الضغط على «طبّق»، بتنزل الكلمات غير المعروفة تلقائيًا كسطور <span class="mono ltr">word=</span> علشان تكملها وتضغط «طبّق» تاني.</span>
        </div>

        <button type="button" class="btn btn-primary" id="btn-apply" style="width:100%;min-height:52px;" ${state.isLoading || state.isExporting || state.isTranslating ? 'disabled' : ''}>
          ✨ طبّق التعريب والترتيب
        </button>

        <div class="ai-box">
          <button type="button" class="btn btn-tertiary" id="btn-translate-online" style="width:100%;" ${state.isTranslating || state.isLoading || state.isExporting || remainingCount === 0 ? 'disabled' : ''}>
            ${
              state.isTranslating
                ? `<span class="spinner"></span> ${esc(state.translateProgressText || 'جاري التحقق من المصادر الموثوقة...')}`
                : `🌐 جلب الأسماء الرسمية من النت (${remainingCount})`
            }
          </button>
          <span class="hint-text">يستخدم مصادر موثوقة أولًا: <strong>ويكيبيديا</strong> و<strong>ويكي بيانات</strong> لجلب الاسم العربي الرسمي الصحيح للقناة بدون أخطاء أو ترجمة حرفية (بدون Firebase أو مفتاح API).</span>
        </div>
      </div>

      ${
        state.unmatchedCustomLines.length > 0
          ? `
        <div class="card" style="background:var(--secondary-container);border-color:var(--secondary);color:var(--on-secondary-container);">
          <strong>أسماء لم يُعثر عليها في الترتيب المخصص:</strong>
          <div style="font-size:13px;">${esc(state.unmatchedCustomLines.join('، '))}</div>
        </div>`
          : ''
      }

      <div class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <h2 class="card-title">توزيع القنوات حسب النوع</h2>
          <span class="mono" style="color:var(--primary);font-size:13px;font-weight:700;">${total} قناة</span>
        </div>
        <p class="card-subtitle">اضغط على أي قسم لفتح قنواته مباشرة والتعديل عليها:</p>
        <div class="flow-chips">
          ${CHANNEL_CATEGORIES.filter((c) => counts[c.id] > 0)
            .map(
              (c) => `
            <button type="button" class="cat-chip-btn" data-jump-cat="${c.id}" style="background:${c.color}1C;border-color:${c.color}55;">
              <span>${esc(c.arabicLabel)}</span>
              <span class="cat-count-pill" style="background:${c.color};">${counts[c.id]}</span>
            </button>`
            )
            .join('')}
        </div>
      </div>

      <div class="card">
        <div>
          <h2 class="card-title">تكبير وتمديد عرض الخط (تطويل الحروف)</h2>
          <p class="card-subtitle">يُطبّق عند التصدير فقط — لا يغيّر نوع أو حجم أو لون خط التلفزيون</p>
        </div>
        <div class="segmented">
          ${TATWEEL_LEVELS.map(
            (t) =>
              `<button type="button" class="seg-btn ${state.tatweelLevel === t.level ? 'active' : ''}" data-tatweel="${t.level}">${esc(t.labelAr)}</button>`
          ).join('')}
        </div>
        <div class="preview-box">
          <div class="hint-text">معاينة مباشرة:</div>
          <div class="preview-value">${esc(stretch('الجزيرة مباشر', state.tatweelLevel))}</div>
        </div>
        ${
          state.tatweelLevel > 0
            ? `<div class="hint-text" style="color:var(--secondary);">تنبيه: مدّ الحروف (ـ) قد يؤثر على البحث الصوتي أو يقصّ الأسماء الطويلة على شاشة التلفزيون.</div>`
            : ''
        }
      </div>

      <div class="card card-export">
        <div>
          <h2 class="card-title">✅ جاهز للتصدير إلى فلاشة USB</h2>
          <p class="card-subtitle">يتم التحقق من كل قناة وSRV_FAV قبل التنزيل لمنع أي ملف 0 بايت.</p>
        </div>
        <div>
          <label class="field-label" for="inp-out-name">اسم ملف التصدير (.zip):</label>
          <input type="text" id="inp-out-name" class="field-input mono ltr" value="${esc(state.outputFileName)}" />
          <div class="hint-text" style="margin-top:4px;">سيُحفظ باسم: <strong class="mono ltr">${esc(getNormalizedOutputName())}</strong> — لو التلفزيون رفض الملف، صدّر القائمة من نفس التلفزيون وعدّلها ثم استوردها له (اختلاف رقم السوفتوير مثل 1290 و1400 يمنع القبول).</div>
        </div>
        <div class="btn-row">
          <button type="button" class="btn btn-primary flex-1" id="btn-export-download" ${state.isExporting || state.isLoading || state.isTranslating ? 'disabled' : ''}>
            ${state.isExporting ? '<span class="spinner"></span> جاري الفحص...' : '⬇️ تنزيل الملف'}
          </button>
          <button type="button" class="btn btn-outline" id="btn-export-share" ${state.isExporting || state.isLoading || state.isTranslating ? 'disabled' : ''}>
            📤 مشاركة
          </button>
        </div>
      </div>

      ${renderBackupWarning()}
    `;
  }

  $home.innerHTML = html;

  // Bind events
  const hero = document.getElementById('hero-drop-zone');
  hero?.addEventListener('dragover', (e) => { e.preventDefault(); hero.classList.add('dragover'); });
  hero?.addEventListener('dragleave', () => hero.classList.remove('dragover'));
  hero?.addEventListener('drop', (e) => {
    e.preventDefault();
    hero.classList.remove('dragover');
    const f = e.dataTransfer?.files?.[0];
    if (f) handleImportFile(f);
  });

  document.getElementById('btn-import-hero')?.addEventListener('click', () => $fileInput.click());
  document.getElementById('btn-dismiss-banner')?.addEventListener('click', () => {
    state.errorBanner = null;
    state.successBanner = null;
    renderHome();
  });
  document.getElementById('btn-open-all')?.addEventListener('click', () => {
    state.selectedCategory = null;
    setTab('CHANNELS');
  });
  document.getElementById('sw-known')?.addEventListener('change', (e) => { state.enableKnownArabization = e.target.checked; });
  document.getElementById('sw-auto')?.addEventListener('change', (e) => { state.enableAutoSpelling = e.target.checked; renderHome(); });
  document.getElementById('sw-phonetic')?.addEventListener('change', (e) => { state.allowPhoneticFallback = e.target.checked; renderHome(); });
  document.querySelectorAll('input[name="sort-mode"]').forEach((r) => {
    r.addEventListener('change', (e) => { state.sortMode = e.target.value; renderHome(); });
  });
  document.getElementById('ta-custom-order')?.addEventListener('input', (e) => { state.customOrderText = e.target.value; });
  document.getElementById('ta-user-dict')?.addEventListener('input', (e) => {
    state.userDictText = e.target.value;
    localStorage.setItem(STORAGE_USER_DICT, state.userDictText);
  });
  document.getElementById('btn-apply')?.addEventListener('click', () => handleApplyProcessing(true));
  document.getElementById('btn-translate-online')?.addEventListener('click', handleFreeOnlineTranslate);
  document.querySelectorAll('[data-jump-cat]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.selectedCategory = btn.dataset.jumpCat;
      setTab('CHANNELS');
    });
  });
  document.querySelectorAll('[data-tatweel]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.tatweelLevel = Number(btn.dataset.tatweel);
      renderHome();
    });
  });
  document.getElementById('inp-out-name')?.addEventListener('input', (e) => { state.outputFileName = e.target.value; });
  document.getElementById('btn-export-download')?.addEventListener('click', () => handleExport('download'));
  document.getElementById('btn-export-share')?.addEventListener('click', () => handleExport('share'));
}

function renderBackupWarning() {
  return `
    <div class="card card-warning">
      <span style="font-size:18px;flex-shrink:0;">⚠️</span>
      <span class="hint-text" style="font-size:12.5px;">تنبيه مهم: صدّر الملف دائمًا من نفس التلفزيون واستورده لنفس التلفزيون، واحتفظ بنسخة احتياطية من الملف الأصلي. لا نضمن قبول كل إصدارات سامسونج للملف المعدّل.</span>
    </div>
  `;
}

/* ==================== RENDER CHANNELS ==================== */
function renderChannels() {
  if (!state.loadedPackage) {
    $channels.innerHTML = `
      <div class="card empty-state">
        <div class="empty-icon">📺</div>
        <h2 class="card-title">لا توجد قنوات محمّلة بعد</h2>
        <p class="card-subtitle">استورد ملف القنوات (.zip) من جهازك ليتم عرض القائمة الكاملة هنا مهما كان عدد القنوات.</p>
        <button type="button" class="btn btn-primary" id="btn-empty-import">⬆️ استيراد ملف القنوات (.zip)</button>
      </div>
    `;
    document.getElementById('btn-empty-import')?.addEventListener('click', () => $fileInput.click());
    return;
  }

  const filtered = getFilteredChannels();
  const counts = getCategoryCounts();
  const renamedCount = state.channels.filter((c) => c.arabicName !== c.englishName).length;
  const remainingCount = getRemainingUntranslated().length;
  const showDbName = state.loadedPackage.databases.length > 1;

  $channels.innerHTML = `
    <div class="channels-sticky">
      <div class="channels-header">
        <div>
          <h2>القائمة الكاملة للقنوات</h2>
          <div class="hint-text mono" style="color:var(--primary);">معروض ${filtered.length} من أصل ${state.channels.length} قناة</div>
        </div>
        <div class="header-actions">
          <button type="button" class="icon-btn ${state.selectionMode ? 'active' : ''}" id="btn-toggle-sel" title="تحديد متعدد">☑️</button>
          <button type="button" class="icon-btn" id="btn-ch-share" title="مشاركة الملف" ${state.isExporting ? 'disabled' : ''}>📤</button>
          <button type="button" class="icon-btn primary" id="btn-ch-export" title="تنزيل الملف" ${state.isExporting ? 'disabled' : ''}>⬇️</button>
        </div>
      </div>

      ${
        state.selectionMode
          ? `
        <div class="bulk-bar">
          <div class="bulk-top">
            <strong>المحدد: ${state.selectedIds.size} قناة</strong>
            <div style="display:flex;align-items:center;gap:4px;">
              <button type="button" class="btn btn-text" id="btn-sel-all">تحديد المعروض</button>
              <button type="button" class="icon-btn" id="btn-sel-exit" style="width:36px;height:36px;">✕</button>
            </div>
          </div>
          <div class="bulk-actions">
            <button type="button" class="btn btn-tonal" id="btn-bulk-top" ${state.selectedIds.size === 0 ? 'disabled' : ''}>⬆️ للأول</button>
            <button type="button" class="btn btn-tonal" id="btn-bulk-move" ${state.selectedIds.size === 0 ? 'disabled' : ''}>↔️ لرقم...</button>
            <button type="button" class="btn btn-tonal" id="btn-bulk-up" ${state.selectedIds.size === 0 ? 'disabled' : ''}>↑ تقديم</button>
            <button type="button" class="btn btn-tonal" id="btn-bulk-down" ${state.selectedIds.size === 0 ? 'disabled' : ''}>↓ تأخير</button>
            <button type="button" class="btn btn-tonal" id="btn-bulk-cat" ${state.selectedIds.size === 0 ? 'disabled' : ''}>🏷️ القسم</button>
          </div>
        </div>`
          : ''
      }

      <input type="search" id="inp-search" class="field-input" placeholder="🔍 ابحث بالاسم العربي أو الإنجليزي أو الرقم..." value="${esc(state.searchQuery)}" />

      <div class="filter-scroll">
        <button type="button" class="filter-chip ${!state.selectedCategory ? 'active' : ''}" data-filter-cat="">الكل (${state.channels.length})</button>
        <button type="button" class="filter-chip ${state.onlyModified ? 'active' : ''}" id="btn-filter-mod">✨ المعرّبة (${renamedCount})</button>
        ${CHANNEL_CATEGORIES.filter((c) => counts[c.id] > 0)
          .map(
            (c) =>
              `<button type="button" class="filter-chip ${state.selectedCategory === c.id ? 'active' : ''}" data-filter-cat="${c.id}" style="${
                state.selectedCategory === c.id ? `background:${c.color}28;border-color:${c.color};color:${c.color};` : ''
              }">${esc(c.arabicLabel)} (${counts[c.id]})</button>`
          )
          .join('')}
      </div>

      ${
        state.isTranslating || remainingCount > 0
          ? `
        <div class="ai-box" style="flex-direction:row;align-items:center;justify-content:space-between;padding:7px 12px;">
          <span class="hint-text" style="color:var(--on-tertiary-container);">${
            state.isTranslating ? esc(state.translateProgressText || 'جاري البحث الموثوق...') : `باقي ${remainingCount} قناة غير معرّبة`
          }</span>
          <button type="button" class="btn btn-text" id="btn-ch-translate" ${state.isTranslating || state.isExporting ? 'disabled' : ''}>
            ${state.isTranslating ? 'جاري...' : '🌐 جلب موثوق'}
          </button>
        </div>`
          : ''
      }
    </div>

    <div class="channel-list" id="channel-list-rows">
      ${
        filtered.length === 0
          ? `<div class="card" style="text-align:center;color:var(--muted);">لا توجد قنوات تطابق البحث أو التصفية الحالية.</div>`
          : filtered
              .map((ch) => {
                const cat = CATEGORY_BY_ID[ch.category];
                const isRen = ch.arabicName !== ch.englishName;
                const isSel = state.selectedIds.has(ch.id);
                return `
              <div class="channel-row ${isRen ? 'renamed' : ''} ${isSel ? 'selected' : ''}" data-ch-id="${esc(ch.id)}">
                ${state.selectionMode ? `<input type="checkbox" class="ch-check" ${isSel ? 'checked' : ''} aria-label="تحديد القناة" />` : ''}
                <div class="ch-num-box">
                  <div class="ch-num-new">${ch.newMajor}</div>
                  ${
                    ch.oldMajor !== ch.newMajor
                      ? `<div class="ch-num-old">←${ch.oldMajor}</div>`
                      : showDbName
                        ? `<div class="ch-num-old">${esc(ch.dbName.slice(0, 6))}</div>`
                        : ''
                  }
                </div>
                <div class="ch-body">
                  <div class="ch-ar">${esc(ch.arabicName || '(بدون اسم)')}</div>
                  <div class="ch-meta">
                    <span class="cat-badge" style="color:${cat.color};background:${cat.color}1C;border-color:${cat.color}4A;">${esc(cat.shortLabel)}</span>
                    ${ch.isAiTranslated ? `<span class="net-badge">نت</span>` : ''}
                    ${isRen ? `<span class="ch-en">${esc(ch.englishName)}</span>` : ''}
                  </div>
                </div>
                ${
                  !state.selectionMode
                    ? `
                  <button type="button" class="icon-btn" data-quick-up="${esc(ch.id)}" title="تقديم خطوة" style="color:var(--primary);width:40px;height:40px;">↑</button>
                  <button type="button" class="icon-btn" data-edit-ch="${esc(ch.id)}" title="تعديل" style="width:40px;height:40px;">✎</button>`
                    : ''
                }
              </div>`;
              })
              .join('')
      }
    </div>
  `;

  document.getElementById('btn-toggle-sel')?.addEventListener('click', () => {
    state.selectionMode = !state.selectionMode;
    if (!state.selectionMode) state.selectedIds.clear();
    renderChannels();
  });
  document.getElementById('btn-sel-exit')?.addEventListener('click', () => {
    state.selectionMode = false;
    state.selectedIds.clear();
    renderChannels();
  });
  document.getElementById('btn-sel-all')?.addEventListener('click', () => {
    const ids = filtered.map((c) => c.id);
    const allSel = ids.length > 0 && ids.every((id) => state.selectedIds.has(id));
    if (allSel) ids.forEach((id) => state.selectedIds.delete(id));
    else ids.forEach((id) => state.selectedIds.add(id));
    renderChannels();
  });
  document.getElementById('btn-bulk-top')?.addEventListener('click', () => {
    moveChannelsToPosition(state.selectedIds, 1);
    showToast(`تم نقل ${state.selectedIds.size} قناة إلى بداية القائمة.`);
    renderChannels();
  });
  document.getElementById('btn-bulk-move')?.addEventListener('click', () => { state.bulkDialog = 'MOVE'; renderModal(); });
  document.getElementById('btn-bulk-up')?.addEventListener('click', () => { shiftChannels(state.selectedIds, -1); renderChannels(); });
  document.getElementById('btn-bulk-down')?.addEventListener('click', () => { shiftChannels(state.selectedIds, +1); renderChannels(); });
  document.getElementById('btn-bulk-cat')?.addEventListener('click', () => { state.bulkDialog = 'CATEGORY'; renderModal(); });
  document.getElementById('btn-ch-share')?.addEventListener('click', () => handleExport('share'));
  document.getElementById('btn-ch-export')?.addEventListener('click', () => handleExport('download'));
  document.getElementById('btn-ch-translate')?.addEventListener('click', handleFreeOnlineTranslate);
  document.getElementById('btn-filter-mod')?.addEventListener('click', () => { state.onlyModified = !state.onlyModified; renderChannels(); });
  document.querySelectorAll('[data-filter-cat]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const id = btn.dataset.filterCat || null;
      state.selectedCategory = id && state.selectedCategory === id ? null : id;
      renderChannels();
    });
  });

  const searchInp = document.getElementById('inp-search');
  searchInp?.addEventListener('input', (e) => {
    state.searchQuery = e.target.value;
    const pos = e.target.selectionStart;
    renderChannels();
    const again = document.getElementById('inp-search');
    if (again) {
      again.focus();
      try { again.setSelectionRange(pos, pos); } catch {}
    }
  });

  document.getElementById('channel-list-rows')?.addEventListener('click', (e) => {
    const upBtn = e.target.closest('[data-quick-up]');
    if (upBtn) {
      e.stopPropagation();
      shiftChannels(new Set([upBtn.dataset.quickUp]), -1);
      renderChannels();
      return;
    }
    const editBtn = e.target.closest('[data-edit-ch]');
    if (editBtn) {
      e.stopPropagation();
      state.editingChannelId = editBtn.dataset.editCh;
      renderModal();
      return;
    }
    const row = e.target.closest('[data-ch-id]');
    if (!row) return;
    const id = row.dataset.chId;
    if (state.selectionMode) {
      if (state.selectedIds.has(id)) state.selectedIds.delete(id);
      else state.selectedIds.add(id);
      renderChannels();
    } else {
      state.editingChannelId = id;
      renderModal();
    }
  });
}

/* ==================== RENDER GUIDE ==================== */
function renderGuide() {
  const userDictMap = parseUserDictionaryText(state.userDictText);
  const userDictCount = Object.keys(userDictMap).length;
  const passed = state.selfTestResults.filter((t) => t.passed).length;

  let liveHtml = '';
  if (state.guideTestInput.trim()) {
    const known = arabizeKnown(state.guideTestInput, userDictMap);
    let arText = null;
    let srcLabel = '';
    let unknowns = [];
    if (known) {
      arText = stretch(known, state.tatweelLevel);
      srcLabel = 'قاموس القنوات المشهورة';
    } else {
      const auto = autoArabize(state.guideTestInput, userDictMap, state.allowPhoneticFallback);
      arText = auto.arabicName ? stretch(auto.arabicName, state.tatweelLevel) : null;
      srcLabel = auto.arabicName ? 'إملاء القاموس التلقائي' : 'كلمات غير معروفة (بدون تخمين)';
      unknowns = auto.unknownWords;
    }
    const cat = CATEGORY_BY_ID[classify(state.guideTestInput, arText || state.guideTestInput, Boolean(known))];
    liveHtml = `
      <div class="preview-box" style="display:flex;flex-direction:column;gap:4px;">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
          <strong>${esc(arText || 'لم يتم التعريب (كلمات مجهولة)')}</strong>
          <span class="cat-badge" style="color:${cat.color};background:${cat.color}1C;border-color:${cat.color}4A;">${esc(cat.shortLabel)}</span>
        </div>
        <div class="hint-text">${esc(unknowns.length ? `${srcLabel}: ${unknowns.join('، ')}` : srcLabel)}</div>
      </div>
    `;
  }

  $guide.innerHTML = `
    <div class="sig-card">
      <div class="sig-top">
        <div class="sig-brand">
          <div class="sig-icon">&lt;/&gt;</div>
          <div class="ltr">
            <div style="font-size:10.5px;color:#8FB8AF;font-family:'JetBrains Mono',monospace;">DEVELOPED BY • © 2026</div>
            <div style="font-size:22px;font-weight:800;color:#FFE1A6;font-family:'JetBrains Mono',monospace;">Developer Temo</div>
          </div>
        </div>
        <span class="chip-model">📺 جميع شاشات سامسونج</span>
      </div>
      <div style="font-size:13.5px;color:#E5F0EE;line-height:1.65;">
        <strong>معرّب سامسونج</strong> أداة شاملة لتعريب وترتيب وتعديل ملفات قنوات <strong>جميع تلفزيونات سامسونج الذكية</strong> المصدّرة عبر فلاشة USB، بواجهة زجاجية عصرية <strong>Glass UI 2026</strong> ومعالجة محلية بالكامل تحافظ على معرّفات <span class="mono">srvId</span> وقوائم المفضلة <span class="mono">SRV_FAV</span>.
      </div>
      <div class="sig-pills">
        <span class="sig-pill" style="color:#B5FAEA;">قنوات: ${KNOWN_COUNT}</span>
        <span class="sig-pill" style="color:#B5FAEA;">كلمات: ${WORD_COUNT}</span>
        <span class="sig-pill" style="color:#FFE1A6;">كلماتك: ${userDictCount}</span>
        <span class="sig-pill" style="color:#C6ECFF;">إصدار 2026</span>
      </div>
    </div>

    <div class="card">
      <div>
        <h2 class="card-title">🎨 إعدادات المظهر الزجاجي (Glass UI 2026)</h2>
        <p class="card-subtitle">اختر الوضع، صورة الخلفية، واللون المفضل — تُحفظ اختياراتك تلقائيًا.</p>
      </div>

      <div class="field-label">وضع الإضاءة:</div>
      <div class="segmented">
        ${[
          ['SYSTEM', 'تلقائي'],
          ['DARK', 'داكن'],
          ['LIGHT', 'فاتح'],
        ]
          .map(([id, label]) => `<button type="button" class="seg-btn ${state.themeMode === id ? 'active' : ''}" data-theme-set="${id}">${label}</button>`)
          .join('')}
      </div>

      <div class="field-label">صور الخلفية (6 أشكال + سادة):</div>
      <div class="wallpaper-grid">
        ${WALLPAPERS.map((wp) => {
          const active = state.wallpaper === wp.id;
          const style = wp.preview
            ? `background-image:url('${wp.preview}');`
            : `background-image:linear-gradient(135deg,#0d1f1c,#192b33);`;
          return `
            <button type="button" class="wp-card ${active ? 'active' : ''}" data-wp-set="${wp.id}" style="${style}" aria-label="${esc(wp.label)}">
              ${active ? '<span class="wp-check">✓</span>' : ''}
              <span class="wp-label">${esc(wp.label)}</span>
            </button>`;
        }).join('')}
      </div>

      <div class="field-label">لون الأزرار والتمييز:</div>
      <div class="accent-grid">
        ${ACCENTS.map(
          (ac) => `
          <button type="button" class="accent-chip ${state.accentColor === ac.id ? 'active' : ''}" data-accent-set="${ac.id}">
            <span class="accent-dot" style="background:${ac.color};"></span>
            <span>${esc(ac.label)}</span>
          </button>`
        ).join('')}
      </div>

      <label class="switch-row" style="margin-top:4px;">
        <div class="switch-text">
          <div class="switch-title">استخدام ترجمة مساعدة للقنوات غير الموجودة بالمصادر الرسمية</div>
          <div class="switch-desc">مغلق افتراضيًا: يعتمد البحث على <strong>ويكيبيديا وويكي بيانات</strong> فقط لتجنب الترجمة الحرفية الخاطئة.</div>
        </div>
        <input type="checkbox" class="switch-input" id="sw-machine-fallback" ${state.allowMachineFallback ? 'checked' : ''} />
      </label>
    </div>

    <div class="card">
      <div>
        <h2 class="card-title">ℹ️ نبذة عن التطبيق والحقوق</h2>
        <p class="card-subtitle">معلومات الإصدار والتوافق والمطوّر</p>
      </div>
      <div style="font-size:13.5px;line-height:1.7;">
        تطبيق <strong>معرّب سامسونج (Temo Channel Arabic)</strong> صُمِّم لخدمة مستخدمي شاشات سامسونج العرب بتنظيم قوائم القنوات وتعريب أسمائها بقاموس موثّق ومحدَّث، مع إمكانية التعديل اليدوي وإعادة الترقيم والبحث عن الأسماء الرسمية عبر مصادر موثوقة بدون أي سيرفر خارجي أو مفاتيح API.
      </div>
      <div class="about-grid">
        <div class="about-tile">
          <div class="about-tile-label">المطوّر</div>
          <div class="about-tile-val mono ltr" style="color:var(--secondary);">Developer Temo</div>
        </div>
        <div class="about-tile">
          <div class="about-tile-label">سنة الإنشاء والحقوق</div>
          <div class="about-tile-val mono">© 2026</div>
        </div>
        <div class="about-tile">
          <div class="about-tile-label">التوافق</div>
          <div class="about-tile-val">جميع شاشات سامسونج</div>
        </div>
        <div class="about-tile">
          <div class="about-tile-label">الخصوصية</div>
          <div class="about-tile-val">معالجة محلية 100%</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div>
        <h2 class="card-title">📖 تجربة القاموس وقاموس كلماتك</h2>
        <p class="card-subtitle">${KNOWN_COUNT} قناة مشهورة • ${WORD_COUNT} كلمة • ${userDictCount} من إضافاتك</p>
      </div>
      <input type="text" id="inp-guide-test" class="field-input" placeholder="مثال: MBC Masr أو AL SA3AA DRAMA أو ROTANACINEMA" value="${esc(state.guideTestInput)}" />
      <div id="guide-live-preview">${liveHtml}</div>
      <label class="field-label" for="ta-guide-dict">قاموس كلماتك (سطر لكل كلمة: word=عربي):</label>
      <textarea id="ta-guide-dict" class="field-textarea" placeholder="myword=كلمتي&#10;my channel=قناتي">${esc(state.userDictText)}</textarea>
    </div>

    <div class="card">
      <div>
        <h2 class="card-title">✅ الفحص الذاتي للمحرك</h2>
        <p class="card-subtitle">${
          state.selfTestResults.length === 0
            ? 'يتحقق من 12 اختبارًا للقاموس والتهجئة والتطويل وترميز UTF-16.'
            : `نجح ${passed} من أصل ${state.selfTestResults.length} اختبارًا.`
        }</p>
      </div>
      <button type="button" class="btn btn-primary" id="btn-run-tests">▶️ تشغيل الفحص الذاتي (12 اختبار)</button>
      ${
        state.selfTestResults.length > 0
          ? `<div style="display:flex;flex-direction:column;gap:6px;">${state.selfTestResults
              .map(
                (t) => `
              <div class="selftest-row ${t.passed ? 'pass' : 'fail'}">
                <span>${t.passed ? '✅' : '❌'}</span>
                <div style="flex:1;min-width:0;">
                  <div class="mono ltr" style="font-weight:700;">${esc(t.name)}</div>
                  <div class="hint-text">${t.passed ? `النتيجة: ${esc(t.actual)}` : `المتوقع: ${esc(t.expected)} • الفعلي: ${esc(t.actual)}`}</div>
                </div>
              </div>`
              )
              .join('')}</div>`
          : ''
      }
    </div>

    <div class="card">
      <h2 class="card-title">🔌 خطوات التشغيل على جميع شاشات سامسونج</h2>
      <div class="step-row">
        <span class="step-num">1</span>
        <div><strong>تصدير القنوات من نفس التلفزيون</strong><div class="hint-text">وصّل فلاشة USB بالتلفزيون ← الإعدادات ← البث ← إعدادات الخبير ← نقل قائمة القنوات ← تصدير إلى USB.</div></div>
      </div>
      <div class="step-row">
        <span class="step-num">2</span>
        <div><strong>استيراد وتعديل الملف في المتصفح</strong><div class="hint-text">افتح ملف (.zip) هنا، واضغط «طبّق التعريب والترتيب». تبقى قوائم المفضلة SRV_FAV ومعرّفات srvId كما هي.</div></div>
      </div>
      <div class="step-row">
        <span class="step-num">3</span>
        <div><strong>استيراد الملف الجديد</strong><div class="hint-text">انقل الملف المُنزَّل للفلاشة، وصّلها بنفس التلفزيون ← نقل قائمة القنوات ← استيراد من USB، ثم أعد تشغيل التلفزيون.</div></div>
      </div>
    </div>

    <div class="card">
      <h2 class="card-title">📱 الفروق التقنية بين نسخة Android ونسخة المتصفح</h2>
      <table class="diff-table">
        <thead>
          <tr><th>الوظيفة</th><th>نسخة Android</th><th>نسخة المتصفح (البديل)</th></tr>
        </thead>
        <tbody>
          <tr><td>حفظ الملف الجديد</td><td>منتقي الملفات (SAF)</td><td>تنزيل مباشر للملف (.zip) من المتصفح</td></tr>
          <tr><td>مشاركة الملف</td><td>FileProvider + قائمة مشاركة أندرويد</td><td>Web Share API (على الهاتف) أو تنزيل مباشر على الكمبيوتر</td></tr>
          <tr><td>محرك SQLite</td><td>SQLite الأصلي داخل أندرويد</td><td>sql.js (WebAssembly) مع تحويل تلقائي إلى asm.js عند الحاجة</td></tr>
          <tr><td>حفظ الإعدادات والمظهر</td><td>SharedPreferences</td><td>تخزين المتصفح المحلي (localStorage)</td></tr>
          <tr><td>البحث الرسمي عن القنوات</td><td>اتصال مباشر (OkHttp) بويكيبيديا/ويكي بيانات</td><td>Fetch مباشر بـ CORS مفتوح من ويكيبيديا وويكي بيانات</td></tr>
        </tbody>
      </table>
    </div>

    <div class="card card-warning" style="flex-direction:column;gap:6px;">
      <strong>ملاحظات صريحة حول تلفزيون سامسونج والخصوصية</strong>
      <div class="hint-text">• لا يمكن تغيير نوع أو حجم أو وزن أو لون الخط داخل قوائم سامسونج؛ التطويل (ـ) يمد الحروف فقط وقد يؤثر على البحث الصوتي أو يقصّ الأسماء الطويلة.</div>
      <div class="hint-text">• صدّر الملف دائمًا من نفس التلفزيون واستورده له (اختلاف رقم السوفتوير مثل 1290 و1400 يمنع القبول)، واحتفظ بنسخة احتياطية.</div>
      <div class="hint-text">• الخصوصية: التطبيق بدون Firebase وبدون أي مفتاح API. جميع الحقوق محفوظة © 2026 — <strong>Developer Temo</strong>.</div>
    </div>
  `;

  document.querySelectorAll('[data-theme-set]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.themeMode = btn.dataset.themeSet;
      localStorage.setItem(STORAGE_THEME, state.themeMode);
      applyTheme();
      renderGuide();
    });
  });

  document.querySelectorAll('[data-wp-set]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.wallpaper = btn.dataset.wpSet;
      localStorage.setItem(STORAGE_BG, state.wallpaper);
      applyTheme();
      renderGuide();
    });
  });

  document.querySelectorAll('[data-accent-set]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.accentColor = btn.dataset.accentSet;
      localStorage.setItem(STORAGE_ACCENT, state.accentColor);
      applyTheme();
      renderGuide();
    });
  });

  document.getElementById('sw-machine-fallback')?.addEventListener('change', (e) => {
    state.allowMachineFallback = e.target.checked;
    localStorage.setItem(STORAGE_MACHINE_FALLBACK, state.allowMachineFallback ? '1' : '0');
  });

  document.getElementById('inp-guide-test')?.addEventListener('input', (e) => {
    state.guideTestInput = e.target.value;
    const pos = e.target.selectionStart;
    renderGuide();
    const again = document.getElementById('inp-guide-test');
    if (again) { again.focus(); try { again.setSelectionRange(pos, pos); } catch {} }
  });

  document.getElementById('ta-guide-dict')?.addEventListener('input', (e) => {
    state.userDictText = e.target.value;
    localStorage.setItem(STORAGE_USER_DICT, state.userDictText);
  });

  document.getElementById('btn-run-tests')?.addEventListener('click', () => {
    state.selfTestResults = runSelfTests();
    renderGuide();
  });
}

/* ==================== MODALS ==================== */
function renderModal() {
  if (state.editingChannelId) {
    const ch = state.channels.find((c) => c.id === state.editingChannelId);
    if (!ch) { state.editingChannelId = null; $modalRoot.innerHTML = ''; return; }
    $modalRoot.innerHTML = `
      <div class="modal-backdrop" id="modal-bg">
        <div class="modal-sheet" role="dialog" aria-modal="true">
          <div class="modal-head">
            <div>
              <h3>تعديل ونقل القناة</h3>
              <div class="hint-text mono">جديد: ${ch.newMajor} ← أصلي: ${ch.oldMajor}</div>
            </div>
            <div style="display:flex;gap:4px;">
              <button type="button" class="icon-btn" id="m-top" title="للأول">⇈</button>
              <button type="button" class="icon-btn" id="m-up" title="تقديم">↑</button>
              <button type="button" class="icon-btn" id="m-down" title="تأخير">↓</button>
              <button type="button" class="icon-btn" id="m-close" title="إغلاق">✕</button>
            </div>
          </div>

          <div class="btn-row" style="background:color-mix(in srgb, var(--primary-container) 38%, transparent);padding:8px 10px;border-radius:13px;">
            <input type="number" id="m-pos" class="field-input flex-1 mono" min="1" max="${state.channels.length}" value="${ch.newMajor}" />
            <button type="button" class="btn btn-tonal" id="m-move-pos">نقل للرقم</button>
          </div>

          <div class="meta-box" style="flex-direction:row;justify-content:space-between;align-items:center;">
            <span class="hint-text">الاسم الأصلي:</span>
            <strong class="ltr">${esc(ch.englishName)}</strong>
          </div>

          <div>
            <label class="field-label" for="m-name">الاسم المعروض على التلفزيون:</label>
            <input type="text" id="m-name" class="field-input" value="${esc(ch.arabicName)}" />
          </div>

          <div>
            <div class="field-label" style="margin-bottom:6px;">تصنيف القناة:</div>
            <div class="filter-scroll" id="m-cats">
              ${CHANNEL_CATEGORIES.map(
                (c) => `<button type="button" class="filter-chip ${ch.category === c.id ? 'active' : ''}" data-m-cat="${c.id}" style="${
                  ch.category === c.id ? `background:${c.color}28;border-color:${c.color};color:${c.color};` : ''
                }">${esc(c.arabicLabel)}</button>`
              ).join('')}
            </div>
          </div>

          <div class="btn-row">
            <button type="button" class="btn btn-outline" id="m-reset">الأصلي</button>
            <button type="button" class="btn btn-primary flex-1" id="m-save">حفظ التعديل</button>
          </div>
        </div>
      </div>
    `;

    let pendingCat = ch.category;
    document.getElementById('modal-bg')?.addEventListener('click', (e) => {
      if (e.target.id === 'modal-bg') { state.editingChannelId = null; renderModal(); }
    });
    document.getElementById('m-close')?.addEventListener('click', () => { state.editingChannelId = null; renderModal(); });
    document.getElementById('m-top')?.addEventListener('click', () => { moveChannelsToPosition(new Set([ch.id]), 1); renderChannels(); renderModal(); });
    document.getElementById('m-up')?.addEventListener('click', () => { shiftChannels(new Set([ch.id]), -1); renderChannels(); renderModal(); });
    document.getElementById('m-down')?.addEventListener('click', () => { shiftChannels(new Set([ch.id]), +1); renderChannels(); renderModal(); });
    document.getElementById('m-move-pos')?.addEventListener('click', () => {
      const p = parseInt(document.getElementById('m-pos').value, 10);
      if (p >= 1) { moveChannelsToPosition(new Set([ch.id]), p); renderChannels(); renderModal(); }
    });
    document.querySelectorAll('[data-m-cat]').forEach((btn) => {
      btn.addEventListener('click', () => {
        pendingCat = btn.dataset.mCat;
        document.querySelectorAll('[data-m-cat]').forEach((b) => {
          const cat = CATEGORY_BY_ID[b.dataset.mCat];
          const active = b.dataset.mCat === pendingCat;
          b.classList.toggle('active', active);
          b.style.background = active ? `${cat.color}28` : '';
          b.style.borderColor = active ? cat.color : '';
          b.style.color = active ? cat.color : '';
        });
      });
    });
    document.getElementById('m-reset')?.addEventListener('click', () => {
      state.channels = state.channels.map((item) =>
        item.id === ch.id
          ? {
              ...item,
              arabicName: item.englishName,
              isManualName: false,
              matchedKnownDict: false,
              isAiTranslated: false,
              category: item.isManualCategory ? item.category : classify(item.englishName, item.englishName, false),
            }
          : item
      );
      renderChannels();
      renderModal();
    });
    document.getElementById('m-save')?.addEventListener('click', () => {
      const nameVal = document.getElementById('m-name').value.trim();
      if (!nameVal) return;
      state.channels = state.channels.map((item) =>
        item.id === ch.id
          ? {
              ...item,
              arabicName: nameVal,
              category: pendingCat,
              isManualName: nameVal !== item.englishName || item.isManualName,
              isManualCategory: pendingCat !== item.category || item.isManualCategory,
            }
          : item
      );
      state.editingChannelId = null;
      renderAll();
    });
    return;
  }

  if (state.bulkDialog === 'MOVE') {
    $modalRoot.innerHTML = `
      <div class="modal-backdrop" id="modal-bg">
        <div class="modal-sheet" role="dialog" aria-modal="true">
          <div class="modal-head">
            <h3>نقل ${state.selectedIds.size} قناة معًا</h3>
            <button type="button" class="icon-btn" id="m-close">✕</button>
          </div>
          <p class="card-subtitle">اكتب رقم الموضع (من 1 إلى ${state.channels.length}):</p>
          <input type="number" id="b-pos" class="field-input mono" min="1" max="${state.channels.length}" value="1" />
          <div class="btn-row">
            <button type="button" class="btn btn-outline" id="b-cancel">إلغاء</button>
            <button type="button" class="btn btn-primary flex-1" id="b-confirm">نقل الآن</button>
          </div>
        </div>
      </div>
    `;
    const close = () => { state.bulkDialog = null; renderModal(); };
    document.getElementById('modal-bg')?.addEventListener('click', (e) => { if (e.target.id === 'modal-bg') close(); });
    document.getElementById('m-close')?.addEventListener('click', close);
    document.getElementById('b-cancel')?.addEventListener('click', close);
    document.getElementById('b-confirm')?.addEventListener('click', () => {
      const p = parseInt(document.getElementById('b-pos').value, 10);
      if (p >= 1) {
        moveChannelsToPosition(state.selectedIds, p);
        showToast(`تم نقل ${state.selectedIds.size} قناة إلى الموضع رقم ${p}.`);
        state.bulkDialog = null;
        renderAll();
      }
    });
    return;
  }

  if (state.bulkDialog === 'CATEGORY') {
    $modalRoot.innerHTML = `
      <div class="modal-backdrop" id="modal-bg">
        <div class="modal-sheet" role="dialog" aria-modal="true">
          <div class="modal-head">
            <h3>تغيير قسم ${state.selectedIds.size} قناة</h3>
            <button type="button" class="icon-btn" id="m-close">✕</button>
          </div>
          <div style="display:flex;flex-direction:column;gap:6px;">
            ${CHANNEL_CATEGORIES.map(
              (c) => `
              <button type="button" class="order-row" data-b-cat="${c.id}" style="background:${c.color}18;border-color:${c.color}4A;color:var(--fg);cursor:pointer;font-family:inherit;width:100%;">
                ${esc(c.arabicLabel)}
              </button>`
            ).join('')}
          </div>
        </div>
      </div>
    `;
    const close = () => { state.bulkDialog = null; renderModal(); };
    document.getElementById('modal-bg')?.addEventListener('click', (e) => { if (e.target.id === 'modal-bg') close(); });
    document.getElementById('m-close')?.addEventListener('click', close);
    document.querySelectorAll('[data-b-cat]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const catId = btn.dataset.bCat;
        state.channels = state.channels.map((ch) =>
          state.selectedIds.has(ch.id) ? { ...ch, category: catId, isManualCategory: true } : ch
        );
        showToast(`تم نقل ${state.selectedIds.size} قناة إلى قسم «${CATEGORY_BY_ID[catId].arabicLabel}».`);
        state.bulkDialog = null;
        renderAll();
      });
    });
    return;
  }

  $modalRoot.innerHTML = '';
}

/* ==================== INIT ==================== */
document.querySelectorAll('.nav-item').forEach((btn) => {
  btn.addEventListener('click', () => setTab(btn.dataset.tab));
});

$fileInput.addEventListener('change', (e) => {
  const f = e.target.files?.[0];
  e.target.value = '';
  if (f) handleImportFile(f);
});

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  });
}

renderAll();
