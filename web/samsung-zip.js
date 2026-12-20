/**
 * Real client-side Samsung TV Channel ZIP + SQLite Engine (JSZip + sql.js WASM with asm.js fallback).
 * 100% browser-local: files never leave the user's device.
 *
 * Guarantees:
 * - Detects every SQLite database inside the ZIP by header `SQLite format 3` + table `SRV(major, srvName)`.
 * - Reads exact 64-bit `srvId` as TEXT (`CAST(srvId AS TEXT)`) to prevent precision loss above 2^53.
 * - Updates strictly by `WHERE srvId = CAST(? AS INTEGER)` — never touches `srvId` or `SRV_FAV`.
 * - Preserves `metadata.xml` and untouched DB entries byte-identically, no folder entries in output ZIP.
 * - Restores SQLite header bytes 96..99 from original bytes.
 * - Applies Tatweel stretching ONLY at export time.
 * - Re-opens and self-checks every exported DB (row count, srvId->major map, round-trip names, SRV_FAV orphans).
 */
import { classify, swapBytes } from './arabizer.js';
import { stretch } from './tatweel.js';

const SQLITE_HEADER = [0x53, 0x51, 0x4c, 0x69, 0x74, 0x65, 0x20, 0x66, 0x6f, 0x72, 0x6d, 0x61, 0x74, 0x20, 0x33];
const SQLJS_CDN_BASE = 'https://cdnjs.cloudflare.com/ajax/libs/sql.js/1.8.0/';
const JSZIP_CDN = 'https://cdnjs.cloudflare.com/ajax/libs/jszip/3.10.1/jszip.min.js';

let sqlPromise = null;
let jsZipPromise = null;
let sqlModeLabel = 'WASM';

export function getEngineStatusLabel() {
  return sqlModeLabel;
}

function loadScript(src) {
  return new Promise((resolve, reject) => {
    const existing = document.querySelector(`script[data-src="${src}"]`);
    if (existing) {
      if (existing.dataset.loaded === '1') return resolve();
      existing.addEventListener('load', () => resolve());
      existing.addEventListener('error', () => reject(new Error(`تعذر تحميل ${src}`)));
      return;
    }
    const s = document.createElement('script');
    s.src = src;
    s.async = true;
    s.dataset.src = src;
    s.onload = () => {
      s.dataset.loaded = '1';
      resolve();
    };
    s.onerror = () => reject(new Error(`تعذر تحميل ${src}`));
    document.head.appendChild(s);
  });
}

async function ensureJSZip() {
  if (window.JSZip) return window.JSZip;
  if (!jsZipPromise) {
    jsZipPromise = loadScript(JSZIP_CDN).then(() => {
      if (!window.JSZip) throw new Error('تعذر تهيئة مكتبة قراءة ملفات ZIP.');
      return window.JSZip;
    });
  }
  return jsZipPromise;
}

async function ensureSqlJs(onFallbackNotice) {
  if (sqlPromise) return sqlPromise;
  sqlPromise = (async () => {
    try {
      await loadScript(`${SQLJS_CDN_BASE}sql-wasm.js`);
      if (typeof window.initSqlJs !== 'function') throw new Error('initSqlJs missing');
      const SQL = await window.initSqlJs({
        locateFile: (file) => `${SQLJS_CDN_BASE}${file}`,
      });
      sqlModeLabel = 'WASM';
      return SQL;
    } catch {
      sqlModeLabel = 'ASM.JS';
      if (onFallbackNotice) {
        onFallbackNotice('تعذر تحميل محرك SQLite WASM — تم التحويل تلقائيًا إلى وضع التوافق (asm.js).');
      }
      await loadScript(`${SQLJS_CDN_BASE}sql-asm.js`);
      if (typeof window.initSqlJs !== 'function') {
        throw new Error('تعذر تحميل محرك SQLite في المتصفح. تأكد من الاتصال بالإنترنت عند أول فتح.');
      }
      return await window.initSqlJs();
    }
  })();
  return sqlPromise;
}

function isSqliteDatabase(bytes) {
  if (!bytes || bytes.length < 100) return false;
  for (let i = 0; i < SQLITE_HEADER.length; i++) {
    if (bytes[i] !== SQLITE_HEADER[i]) return false;
  }
  return true;
}

function scoreBlobEndianness(u8) {
  let le = 0;
  let be = 0;
  for (let i = 0; i + 1 < u8.length; i += 2) {
    const b0 = u8[i];
    const b1 = u8[i + 1];
    if (b0 >= 0x20 && b0 <= 0x7e && b1 === 0) le++;
    if (b0 === 0 && b1 >= 0x20 && b1 <= 0x7e) be++;
  }
  return { le, be };
}

function decodeUtf16Blob(u8, isBigEndian) {
  const len = u8.length - (u8.length % 2);
  let out = '';
  for (let i = 0; i < len; i += 2) {
    const code = isBigEndian ? (u8[i] << 8) | u8[i + 1] : u8[i] | (u8[i + 1] << 8);
    out += String.fromCharCode(code);
  }
  return out;
}

function encodeUtf16Blob(text, isBigEndian) {
  const out = new Uint8Array(text.length * 2);
  for (let i = 0; i < text.length; i++) {
    const code = text.charCodeAt(i);
    if (isBigEndian) {
      out[i * 2] = (code >>> 8) & 0xff;
      out[i * 2 + 1] = code & 0xff;
    } else {
      out[i * 2] = code & 0xff;
      out[i * 2 + 1] = (code >>> 8) & 0xff;
    }
  }
  return out;
}

function extractXmlTag(xml, tag) {
  const rx = new RegExp(`<${tag}>\\s*([^<]+?)\\s*<\\/${tag}>`, 'i');
  const m = rx.exec(xml);
  return m ? m[1].trim() : '';
}

function parseMetadataXml(entries) {
  const meta = entries.find(
    (e) => !e.isDirectory && e.name.split('/').pop().toLowerCase() === 'metadata.xml'
  );
  if (!meta) return { analogCountry: '', digitalCountry: '', seiVersion: '' };
  const xml = new TextDecoder('utf-8').decode(meta.bytes);
  return {
    analogCountry: extractXmlTag(xml, 'ANALOG_COUNTRY'),
    digitalCountry: extractXmlTag(xml, 'DIGITAL_COUNTRY'),
    seiVersion: extractXmlTag(xml, 'SEI_VERSION'),
  };
}

function readTableInfo(db, tableName) {
  const res = db.exec(`PRAGMA table_info(${tableName})`);
  if (!res || !res[0]) return [];
  return res[0].values.map((row) => ({ name: String(row[1]), type: String(row[2] || ''), pk: Number(row[5] || 0) }));
}

function hasTable(db, name) {
  const stmt = db.prepare("SELECT count(*) FROM sqlite_master WHERE type='table' AND name=?");
  try {
    stmt.bind([name]);
    return stmt.step() && Number(stmt.get()[0]) > 0;
  } finally {
    stmt.free();
  }
}

function countRows(db, name) {
  const res = db.exec(`SELECT count(*) FROM ${name}`);
  return res && res[0] && res[0].values[0] ? Number(res[0].values[0][0]) : 0;
}

function hasHiddenRowId(db) {
  try {
    db.exec('SELECT rowid FROM SRV LIMIT 1');
    return true;
  } catch {
    return false;
  }
}

export function ensureZipExtension(name) {
  const trimmed = String(name || '').trim() || 'Channel_list_N5300.zip';
  return trimmed.toLowerCase().endsWith('.zip') ? trimmed : `${trimmed}.zip`;
}

export async function loadSamsungZipFile(file, onFallbackNotice) {
  const JSZip = await ensureJSZip();
  const SQL = await ensureSqlJs(onFallbackNotice);

  const fileName = file.name || 'Channel_list_N5300.zip';
  const buf = await file.arrayBuffer();
  if (!buf || buf.byteLength === 0) {
    throw new Error('الملف المختار فارغ (0 بايت).');
  }

  let zip;
  try {
    zip = await JSZip.loadAsync(buf);
  } catch {
    throw new Error('الملف المختار ليس ملف ZIP صالح لقنوات سامسونج.');
  }

  const zipEntries = [];
  for (const entryName of Object.keys(zip.files)) {
    const zf = zip.files[entryName];
    if (zf.dir) {
      zipEntries.push({ name: entryName, bytes: new Uint8Array(0), isDirectory: true });
    } else {
      const data = await zf.async('uint8array');
      zipEntries.push({ name: entryName, bytes: data, isDirectory: false });
    }
  }

  if (zipEntries.length === 0) {
    throw new Error('الملف المختار فارغ.');
  }

  const metadataInfo = parseMetadataXml(zipEntries);
  const databases = [];
  const channels = [];

  for (const zipEntry of zipEntries) {
    if (zipEntry.isDirectory) continue;
    const bytes = zipEntry.bytes;
    if (!isSqliteDatabase(bytes)) continue;

    let db = null;
    try {
      db = new SQL.Database(bytes.slice());
      const cols = readTableInfo(db, 'SRV');
      const colNames = new Set(cols.map((c) => c.name));
      if (!colNames.has('major') || !colNames.has('srvName')) continue;

      const hasSrvId = colNames.has('srvId');
      const hasModifiedByUser = colNames.has('modifiedByUser');
      const hasSrvFavTable = hasTable(db, 'SRV_FAV');
      const favRowCount = hasSrvFavTable ? countRows(db, 'SRV_FAV') : 0;
      const rowIdCol = hasSrvId ? 'srvId' : hasHiddenRowId(db) ? 'rowid' : '';

      const querySql = hasSrvId
        ? 'SELECT major, srvName, CAST(srvId AS TEXT) FROM SRV ORDER BY major, srvId'
        : rowIdCol === 'rowid'
          ? 'SELECT major, srvName, CAST(rowid AS TEXT) FROM SRV ORDER BY major, rowid'
          : "SELECT major, srvName, '' FROM SRV ORDER BY major";

      const res = db.exec(querySql);
      if (!res || !res[0] || res[0].values.length === 0) continue;

      const rawRows = [];
      let blobCount = 0;
      let strCount = 0;
      let leScore = 0;
      let beScore = 0;
      let nullMajorCount = 0;

      res[0].values.forEach((row, seq) => {
        const isNullMajor = row[0] === null || row[0] === undefined;
        if (isNullMajor) nullMajorCount++;
        const major = isNullMajor ? 0 : Number(row[0]);
        const srvIdText = row[2] === null || row[2] === undefined ? String(seq) : String(row[2]);
        const val = row[1];

        if (val instanceof Uint8Array) {
          blobCount++;
          const scores = scoreBlobEndianness(val);
          leScore += scores.le;
          beScore += scores.be;
          rawRows.push({ srvIdText, major, textValue: null, blobValue: val });
        } else {
          strCount++;
          rawRows.push({ srvIdText, major, textValue: val == null ? '' : String(val), blobValue: null });
        }
      });

      const isBlobSrvName = blobCount > strCount;
      const blobEncodingIsBigEndian = beScore > leScore;
      const distinctOriginalMajors = new Set(rawRows.map((r) => r.major)).size;

      // Detect UTF-16 byte-swapped srvName (40-row sample)
      let plainChars = 0;
      let swappedChars = 0;
      for (const r of rawRows.slice(0, 40)) {
        const sample = r.blobValue ? decodeUtf16Blob(r.blobValue, blobEncodingIsBigEndian) : r.textValue;
        for (let i = 0; i < sample.length; i++) {
          const c = sample.charCodeAt(i);
          if (c >= 1 && c <= 127) plainChars++;
          else if (c > 255 && (c & 0xff) === 0) swappedChars++;
        }
      }
      const isByteSwapped = swappedChars > plainChars;

      const dbIndex = databases.length;
      const dbShortName = zipEntry.name.split('/').pop();
      databases.push({
        index: dbIndex,
        entryPath: zipEntry.name,
        rawBytes: bytes,
        isByteSwapped,
        hasSrvIdColumn: hasSrvId,
        hasModifiedByUser,
        hasSrvFavTable,
        favRowCount,
        isBlobSrvName,
        blobEncodingIsBigEndian,
        channelCount: rawRows.length,
        distinctOriginalMajors,
        rowIdColumn: rowIdCol,
        hasNullOriginalMajors: nullMajorCount > 0,
        hasDuplicateOriginalMajors: distinctOriginalMajors !== rawRows.length,
      });

      rawRows.forEach((row, rowIdx) => {
        const rawText = row.blobValue ? decodeUtf16Blob(row.blobValue, blobEncodingIsBigEndian) : row.textValue;
        const decodedName = (isByteSwapped ? swapBytes(rawText) : rawText).replace(/\u0000+$/, '');
        const category = classify(decodedName, decodedName, false);
        channels.push({
          id: `${dbIndex}_${row.srvIdText}_${rowIdx}`,
          dbIndex,
          dbName: dbShortName,
          srvIdText: row.srvIdText,
          oldMajor: row.major,
          newMajor: row.major,
          englishName: decodedName,
          arabicName: decodedName,
          category,
          matchedKnownDict: false,
          isAiTranslated: false,
          isManualCategory: false,
          isManualName: false,
        });
      });
    } catch {
      // Skip non-channel SQLite DBs (e.g., `sat`)
    } finally {
      if (db) db.close();
    }
  }

  if (channels.length === 0) {
    const names = zipEntries.map((e) => e.name).join('، ');
    throw new Error(`مالقيتش قنوات جوه الملف. الملفات اللي جواه: ${names}`);
  }

  return {
    fileName,
    databases,
    zipEntries,
    channels,
    metadataInfo,
    totalFavRows: databases.reduce((sum, d) => sum + d.favRowCount, 0),
  };
}

export async function exportSamsungZipBytes(loaded, editedChannels, tatweelLevel = 0, onFallbackNotice) {
  const JSZip = await ensureJSZip();
  const SQL = await ensureSqlJs(onFallbackNotice);

  const updatedDbMap = new Map();

  for (const dbMeta of loaded.databases) {
    const dbChannels = editedChannels.filter((c) => c.dbIndex === dbMeta.index);
    if (dbChannels.length === 0) continue;

    const anyChanged = dbChannels.some((c) => c.newMajor !== c.oldMajor || c.arabicName !== c.englishName);
    const hasExportStretch = tatweelLevel > 0 && dbChannels.some((c) => c.arabicName !== c.englishName);
    if (!anyChanged && !hasExportStretch) continue;

    const expectedMajor = new Map();
    const expectedName = new Map();
    for (const ch of dbChannels) {
      const finalName = ch.arabicName !== ch.englishName && tatweelLevel > 0
        ? stretch(ch.arabicName, tatweelLevel)
        : ch.arabicName;
      expectedMajor.set(ch.srvIdText, ch.newMajor);
      expectedName.set(ch.srvIdText, finalName);
    }

    const keyCol = dbMeta.hasSrvIdColumn ? 'srvId' : dbMeta.rowIdColumn === 'rowid' ? 'rowid' : '';
    if (!keyCol) {
      throw new Error(`قاعدة البيانات (${dbMeta.entryPath}) لا تحتوي على عمود srvId أو rowid.`);
    }

    const whereClause = `WHERE ${keyCol} = CAST(? AS INTEGER)`;
    const updateWithNameSql = dbMeta.hasModifiedByUser
      ? `UPDATE SRV SET major = ?, srvName = ?, modifiedByUser = 1 ${whereClause}`
      : `UPDATE SRV SET major = ?, srvName = ? ${whereClause}`;
    const updateMajorOnlySql = `UPDATE SRV SET major = ? ${whereClause}`;

    // Always start from a FRESH copy of the original DB bytes
    const db = new SQL.Database(dbMeta.rawBytes.slice());
    let outBytes;
    try {
      db.run('BEGIN TRANSACTION');
      const stmtName = db.prepare(updateWithNameSql);
      const stmtMajor = db.prepare(updateMajorOnlySql);
      try {
        for (const ch of dbChannels) {
          const finalName = expectedName.get(ch.srvIdText);
          if (finalName !== ch.englishName) {
            const encoded = dbMeta.isByteSwapped ? swapBytes(finalName) : finalName;
            const boundName = dbMeta.isBlobSrvName
              ? encodeUtf16Blob(encoded, dbMeta.blobEncodingIsBigEndian)
              : encoded;
            stmtName.run([ch.newMajor, boundName, ch.srvIdText]);
          } else if (ch.newMajor !== ch.oldMajor) {
            stmtMajor.run([ch.newMajor, ch.srvIdText]);
          }
        }
      } finally {
        stmtName.free();
        stmtMajor.free();
      }
      db.run('COMMIT');
      outBytes = db.export();
    } finally {
      db.close();
    }

    if (!outBytes || outBytes.length < 100) {
      throw new Error(`فشل كتابة الملف (${dbMeta.entryPath}): الناتج فارغ.`);
    }

    // Restore SQLite header bytes 96..99 (version stamp) from original bytes
    if (dbMeta.rawBytes.length >= 100 && outBytes.length >= 100) {
      outBytes.set(dbMeta.rawBytes.slice(96, 100), 96);
    }

    // Mandatory Self-Check: reopen and verify EXACT srvId->major map, round-trip names, and SRV_FAV
    verifyExportedDb(SQL, dbMeta, outBytes, expectedMajor, expectedName);
    updatedDbMap.set(dbMeta.entryPath, outBytes);
  }

  // Rebuild ZIP preserving exact entry names/order, DEFLATE, NO folder entries
  const outZip = new JSZip();
  for (const rawEntry of loaded.zipEntries) {
    if (rawEntry.isDirectory) continue;
    const data = updatedDbMap.get(rawEntry.name) || rawEntry.bytes;
    outZip.file(rawEntry.name, data, { compression: 'DEFLATE' });
  }

  const finalBytes = await outZip.generateAsync({ type: 'uint8array', compression: 'DEFLATE' });
  if (!finalBytes || finalBytes.length < 100) {
    throw new Error('تعذر إنشاء ملف ZIP صالح للتصدير.');
  }
  return finalBytes;
}

function verifyExportedDb(SQL, dbMeta, outBytes, expectedMajor, expectedName) {
  const verifyDb = new SQL.Database(outBytes.slice());
  try {
    const keyExpr = dbMeta.hasSrvIdColumn ? 'CAST(srvId AS TEXT)' : 'CAST(rowid AS TEXT)';
    const res = verifyDb.exec(`SELECT ${keyExpr}, major, srvName FROM SRV`);
    const rows = res && res[0] ? res[0].values : [];

    if (rows.length !== expectedMajor.size) {
      throw new Error(`فشل فحص عدد القنوات في (${dbMeta.entryPath}): ${rows.length} بدل ${expectedMajor.size}.`);
    }

    for (const r of rows) {
      const idText = String(r[0]);
      const actualMajor = r[1] === null || r[1] === undefined ? 0 : Number(r[1]);
      if (!expectedMajor.has(idText)) {
        throw new Error(`فشل فحص (${dbMeta.entryPath}): قناة غير متوقعة (${idText}).`);
      }
      if (actualMajor !== expectedMajor.get(idText)) {
        throw new Error(`فشل فحص الترقيم في (${dbMeta.entryPath}): القناة ${idText} أصبحت ${actualMajor} بدل ${expectedMajor.get(idText)}.`);
      }
      const rawVal = r[2];
      const rawName = rawVal instanceof Uint8Array
        ? decodeUtf16Blob(rawVal, dbMeta.blobEncodingIsBigEndian)
        : rawVal == null ? '' : String(rawVal);
      const decoded = (dbMeta.isByteSwapped ? swapBytes(rawName) : rawName).replace(/\u0000+$/, '');
      const expName = expectedName.get(idText) || '';
      if (decoded !== expName) {
        throw new Error(`فشل فحص الاسم في (${dbMeta.entryPath}): تم حفظ '${decoded}' بدل '${expName}'.`);
      }
    }

    if (dbMeta.hasSrvFavTable && dbMeta.hasSrvIdColumn) {
      const favCols = new Set(readTableInfo(verifyDb, 'SRV_FAV').map((c) => c.name));
      if (favCols.has('srvId')) {
        const orphanRes = verifyDb.exec(
          'SELECT count(*) FROM SRV_FAV f LEFT JOIN SRV s ON f.srvId = s.srvId WHERE s.srvId IS NULL'
        );
        const orphans = orphanRes && orphanRes[0] && orphanRes[0].values[0] ? Number(orphanRes[0].values[0][0]) : 0;
        if (orphans > 0) {
          throw new Error(`فشل فحص المفضلة في (${dbMeta.entryPath}): ${orphans} قناة مفضلة غير مرتبطة.`);
        }
      }
    }
  } finally {
    verifyDb.close();
  }
}

export function downloadZipBytes(bytes, fileName) {
  const safeName = ensureZipExtension(fileName);
  const blob = new Blob([bytes], { type: 'application/zip' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = safeName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}

export async function shareOrDownloadZipBytes(bytes, fileName) {
  const safeName = ensureZipExtension(fileName);
  const file = new File([bytes], safeName, { type: 'application/zip' });
  if (navigator.canShare && navigator.canShare({ files: [file] })) {
    await navigator.share({
      title: safeName,
      text: 'ملف قنوات سامسونج N5300 بعد التعريب والترتيب',
      files: [file],
    });
    return 'shared';
  }
  downloadZipBytes(bytes, safeName);
  return 'downloaded';
}
