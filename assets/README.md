# الأصول الكبيرة — Large assets

الملفات الكبيرة **مش في الريبو** عشان حجمها. فيه سكربت `tools/fetch_assets.sh` بيجيب
المصادر، وسكربتات `tools/` بتولّد الأصول اللي التطبيق بيقراها.

The large files are **not committed**. `tools/fetch_assets.sh` downloads the sources and the
scripts in `tools/` generate what the app reads.

## اللي موجود في الريبو — committed

| المسار | الوصف |
|---|---|
| `assets/fonts/` | Cairo (OFL) · Amiri Quran (OFL) · Warsh |
| `assets/quran/index.json` | فهرس: السور، بدايات الصفحات (٦٠٤)، الأجزاء، السجدات |
| `assets/quran/uthmani.txt` | نص المصحف العثماني، ٦٢٣٦ سطر (سطر لكل آية) |
| `assets/quran/tajweed.json` | مواضع أحكام التجويد (١١٣٬٦١١ موضع) |
| `assets/quran/tajweed_text.txt` | نفس النص اللي المواضع محسوبة عليه |
| `assets/quran/books.json` | سجل الكتب/المصادر: الاسم، المؤلف، المصدر، الترخيص، مفعّل؟ |
| `assets/quran/words.schema.sql` | سكيما قاعدة الكلمات كاملة (مرجع) |
| `assets/adhkar/adhkar.json` | ٢٦٧ ذكر على ١٣ قسم |
| `assets/audio/reciters.json` | ٢٦٣ قارئ + ١٥ قارئ للآيات |

## اللي بيتولّد — generated

| الأصل | الحجم | الأمر |
|---|---|---|
| `assets/quran/words.db` | ~٤٣ ميجا | `python3 tools/build_words_db.py && python3 tools/build_books.py` |
| `assets/mushaf/hafs/001..604.png` | ~٧٣ كيلو/صفحة | `python3 tools/gen_mushaf.py && python3 tools/bundle_pages.py` |
| `assets/mushaf/warsh/…` · `assets/mushaf/douri/…` | نفسه | نفس الأمر لكل رواية |

### خطوات كاملة من الصفر

```bash
bash tools/fetch_assets.sh          # بينزّل SVG المصاحف + التفسير الميسر
python3 tools/build_words_db.py     # word / ayah / mean
python3 tools/build_books.py        # tafsir / irab  (محتاج qdata/muy_full.json + qdata/svc/syntax.json.gz)
python3 tools/gen_mushaf.py         # يقرا qdata/<riwaya>.zip ويكتب SVG مرتّب
python3 tools/bundle_pages.py       # يحوّل SVG → PNG ١٢٠٠ بكسل
```

## ملاحظات فنية — Notes

1. **صفحات ورش والدوري** فيها مسارات `<path class="ayahPolygon">` شفافة (مناطق لمس في الأصل)
   بتطلع بقع سودا وقت التحويل — `bundle_pages.py` بيشيلها قبل الرسم. لو غيّرت المحوّل، شيلها.
2. **أفضل صيغة اتجربت**: تحويل SVG بعرض ١٢٠٠ بكسل (`-density ≈334`) ثم
   `-monochrome -type Palette PNG8` ≈ ٧٣ كيلو للصفحة. WebP q80 طلع ~١٥٠ كيلو (أكبر)،
   و١٦ لون طلع ~٢٠٠ كيلو.
3. **قاعدة الكلمات**: `tools/build_words_db.py` بيولّد الأعمدة الأساسية
   (`form · root · pos · descr`)، والأعمدة الإضافية (`tr · lemma · infl · st · en`) بتتولد
   من نسخة المحلل الصرفي الكاملة. السكيما الرسمية في `words.schema.sql` — التطبيق بيقرا
   الأعمدة دي وبيعتبرها فاضية لو مش موجودة.
4. **تفسير الميسر** بيتجاب من `api.alquran.cloud/v1/quran/ar.muyassar` (٦٢٣٦ آية، نص كامل).
5. **إعراب الكلمة** بيتجاب من `qdata/svc/syntax.json.gz` (Quranic Treebank، MIT).
