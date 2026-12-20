# Temo Channel Arabic — نسخة الويب (GitHub Pages)

هذه النسخة الحقيقية الكاملة من تطبيق **معرّب N5300 (Temo Channel Arabic)** تعمل مباشرة داخل أي متصفح على الهاتف والكمبيوتر بدون تثبيت APK، بينما تبقى نسخة Android الأصلية داخل المجلد `app/` كما هي دون أي حذف أو تغيير.

## خطوات النشر على GitHub Pages

1. ارفع المشروع إلى مستودع (Repository) على GitHub (فرع `main` أو `master`).
2. من إعدادات المستودع افتح **Settings → Pages**.
3. تحت **Build and deployment → Source** اختر **GitHub Actions**.
4. سيعمل ملف `.github/workflows/deploy-pages.yml` تلقائيًا وينشر مجلد `web/` مباشرة على رابط موقعك:
   `https://<username>.github.io/<repo-name>/`

> يمكنك أيضًا تشغيل المجلد محليًا للاختبار بأمر: `python3 -m http.server 8080 -d web`

## الفروق التقنية بين نسخة Android ونسخة المتصفح

| الوظيفة | نسخة Android (`app/`) | نسخة المتصفح (`web/`) |
|---|---|---|
| استيراد ملف القنوات `.zip` | منتقي المستندات | اختيار ملف أو سحب وإفلات (Drag & Drop) |
| محرك SQLite | SQLite الأصلي في أندرويد | `sql.js` (WebAssembly) مع تحويل تلقائي إلى `asm.js` |
| حفظ الملف بعد التعديل | SAF (`CreateDocument`) | تنزيل مباشر للملف `.zip` من المتصفح |
| مشاركة الملف | `FileProvider` + قائمة مشاركة أندرويد | `Web Share API` على الهاتف، وتنزيل مباشر تلقائي على الكمبيوتر |
| حفظ المظهر وقاموس كلماتك | `SharedPreferences` | التخزين المحلي `localStorage` |
| الترجمة المجانية من النت | `OkHttp` مباشر | `fetch`؛ قد يمنع المتصفح بعض طلبات CORS وحينها يعمل القاموس المحلي الموسّع و«قاموس كلماتك» 100% دون إنترنت |
