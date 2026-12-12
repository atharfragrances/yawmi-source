# يومي — Yawmi

تطبيق أندرويد عربي لمتابعة الصلوات والقرآن والأذكار، مبني بـ **Views + SQLite** بدون أي
مكتبات خارجية (مفيش AndroidX ولا Gradle). الحزمة `com.atharfragrances.yawmi`،
`minSdk 24`، `targetSdk 35`.

An Arabic Android app for prayer times, Qur'an reading and daily adhkar. Built with plain
framework Views + SQLite — **no AndroidX, no Gradle**. Package `com.atharfragrances.yawmi`,
`minSdk 24`, `targetSdk 35`.

---

## ١) إزاي تبني — Build

المطلوب: **JDK 17** + **Android SDK build-tools 35** + **platform android-35**.
مفيش Gradle: البناء سكربت واحد.

Requirements: JDK 17, Android SDK build-tools 35, platform android-35.

```bash
export JAVA_HOME=/path/to/jdk-17
export BT=$ANDROID_SDK/build-tools/35.0.0
export PLATFORM=$ANDROID_SDK/platforms/android-35/android.jar
bash build.sh
```

`build.sh` بيعمل: `aapt2 compile` → `aapt2 link` → `javac -source 8 -target 8` → `d8` →
`zipalign` → `apksigner`.

`build.sh` runs: aapt2 compile → aapt2 link → javac (source/target 8) → d8 → zipalign → apksigner.

### التوقيع — Signing

الـkeystore **مش في الريبو**. لو عندك ملف التوقيع:

The keystore is **not in the repo**. To sign:

```bash
export KS_PASS_FILE=/secure/ks.pass      # باسورد الـkeystore
export KEY_PASS_FILE=/secure/key.pass    # باسورد المفتاح — لازم ينتهي بسطر جديد
export VC=45 VN=45.0
bash build.sh                            # يطلع yawmi-45.0.apk موقّع
```

بدون `KS_PASS_FILE` السكربت بيطلع APK **غير موقّع**.
Without `KS_PASS_FILE` the script produces an **unsigned** APK.

> `apksigner --ks-pass file:` بيقرا أول سطر بس، و`--key-pass file:` محتاج سطر جديد في الآخر —
> عشان كده السكربت بيستخدم ملفين منفصلين.

---

## ٢) المعمارية — Architecture

```
src/com/atharfragrances/yawmi/
  MainActivity.java      النشاط الوحيد: تابات + مكدّس شاشات (push/pop/replace) + شريط علوي
  Ui.java                مساعدات الواجهة: ألوان، أشكال، أزرار، كروت (RTL)
  App.java / Prefs.java  حالة التطبيق والإعدادات (SharedPreferences)
  Db.java                SQLite: الصلوات، العلامات، الورد، التحديات
  Quran.java             فهرس المصحف (٦٢٣٦ آية / ٦٠٤ صفحة / ١١٤ سورة) + النص العثماني
  Tajweed.java           تلوين أحكام التجويد (١٧ قاعدة)
  QuranWords.java        معاني الكلمات + الصرف + الإعراب + التفسير من words.db
  Books.java             سجل الكتب/المصادر (assets/quran/books.json) + التفعيل والترتيب
  WordTouch.java         التقاط اللمس على الكلمة (قصير/طويل) داخل TextView
  WordSheet.java         شيت الكلمة: تابات المعنى · الإعراب · الصرف
  AyahSheet.java         شيت الآية: أدوات + تفسير + السابق/التالي
  ScreensText.java       صفحة نصية: تجويد + دوسة كلمة + شريط علوي + بحث
  ScreensMushaf.java     صفحات المصحف المصوّرة + التنقّل
  MushafStore / MushafZip / MushafAssets   تخزين وقراءة صفحات المصحف
  ScreensBooks.java      إدارة الكتب (تفعيل · حذف · ترتيب)
  ScreensLicenses.java   المصادر والتراخيص
  ScreensPrayer / ScreensToday / ScreensAlarm / ScreensAudio / ScreensMarks …
  VersePlayer.java       تشغيل آية آية (everyayah.com، ١٥ قارئ)
  Alarm*.java            مواقيت، أذان، منبه فجر بتحدي
  Widget.java            ويدجت الشاشة الرئيسية
```

مفيش Dependency Injection ولا مكتبات: كل شاشة دالة بتبني `View` بالكود، والألوان من `Ui`.

No DI, no libraries: every screen is a function that builds a `View` in code; colors live in `Ui`.

---

## ٣) البيانات — Data pipeline

الملفات الكبيرة مش في الريبو (>١٧٠ ميجا). التفاصيل الكاملة في `assets/README.md`.

The big assets are not in the repo (>170 MB). Full details in `assets/README.md`.

```bash
bash tools/fetch_assets.sh          # SVG المصاحف + التفسير الميسر
python3 tools/build_words_db.py     # word / ayah / mean
python3 tools/build_books.py        # tafsir / irab
python3 tools/gen_mushaf.py
python3 tools/bundle_pages.py       # SVG → PNG ١٢٠٠ بكسل
```

---

## ٤) المصادر والتراخيص — Sources & licenses

| المصدر | الاستخدام | الترخيص |
|---|---|---|
| نص المصحف — مشروع تنزيل (tanzil.net) | نص عثماني | استخدام حر مع عدم التعديل |
| Quranic Arabic Corpus (corpus.quran.com) | الصرف والجذور | **GNU GPL** — النسبة مطلوبة |
| Quranic Treebank (github.com/NoorBayan/Quranic) | الإعراب لكل كلمة | **MIT** |
| إعراب القرآن — ابن النحاس | إعراب الآية | تراث |
| السراج في بيان غريب القرآن — الخضيري | معاني الكلمات | توزيع مع النسبة (quranpedia) |
| التفسير الميسر — مجمع الملك فهد | تفسير الآية | توزيع مجاني مع نسبة العمل للمجمع |
| صفحات المصحف — quranpedia.net | حفص/ورش/الدوري | توزيع مع النسبة |
| خط Cairo · Amiri Quran | الواجهة والنص | SIL OFL 1.1 |
| أذان (٣ تسجيلات) | الأذان | CC0 — Wikimedia Commons |

كل ده مكتوب جوّه التطبيق في شاشة «المصادر والتراخيص».

---

## ٥) إيه اللي فاضل — What's left

- [x] التابات الخمسة: الصلوات · القرآن · الأذكار · المنبهات · الإعدادات
- [x] أذكار (٢٦٧ ذكر / ١٣ قسم) + مفضلة + عدّاد
- [x] منبهات + منبه فجر بتحدي
- [x] ٣ مصاحف داخل التطبيق (حفص/ورش/الدوري) بدون إنترنت
- [x] تجويد ملوّن + تشغيل آية آية
- [x] شيت الكلمة (معنى/إعراب/صرف) + شيت الآية (تفسير + أدوات + تنقّل)
- [x] إدارة الكتب (تفعيل/حذف/ترتيب) + المصادر والتراخيص
- [ ] **اختبار على جهاز حقيقي** — المشروع اتبنى واتوقّع، لكن مفيش جهاز/محاكي في بيئة التطوير،
      فالتشغيل الفعلي لسه محتاج يتأكد (خصوصاً اللمس على الكلمات والشرائح السفلية).
- [ ] الترجمة الإنجليزية داخل التطبيق (البيانات متاحة، محتاج واجهة).
- [ ] أسباب النزول والبلاغة والمتشابهات — مفيش نص بترخيص واضح، متعمّدش ضمّها.

> **Known gap**: the app builds and signs cleanly, but no physical device or emulator was
> available during development. Real-device testing (especially word-tap gestures and the
> bottom sheets) is the first thing a new developer should do.

---

## ٦) بنية المجلدات — Layout

```
AndroidManifest.xml
build.sh                 سكربت البناء والتوقيع
src/                     كل الكود (Java، بدون مكتبات)
res/                     أيقونات، ثيم، قيم
assets/                  الخطوط، الأذكار، بيانات القرآن (شوف assets/README.md)
tools/                   سكربتات توليد البيانات (Python 3)
VISION.md                رؤية المنتج (لمالك المشروع)
STATE.md                 سجل حالة الشغل
```
