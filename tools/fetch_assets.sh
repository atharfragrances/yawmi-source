#!/bin/bash
# يجيب كل الملفات المصدرية اللي مش في الريبو (حجمها كبير) عشان تولّد منها الأصول.
# Downloads the large source data that is not committed to the repo.
set -euo pipefail
cd "$(dirname "$0")/.."
QDATA=${QDATA:-qdata}
mkdir -p "$QDATA"

echo "== 1/3 صفحات المصحف SVG (حفص · ورش · الدوري)"
for r in hafs warsh douri; do
  if [ ! -f "$QDATA/$r.zip" ]; then
    curl -L --fail -o "$QDATA/$r.zip" "https://api.quranpedia.net/api-quran-svg/$r.zip"
  fi
done

echo "== 2/3 التفسير الميسر (كل الآيات) من alquran.cloud"
if [ ! -f "$QDATA/muy_full.json" ]; then
  curl -L --fail -o "$QDATA/muy_full.json" "https://api.alquran.cloud/v1/quran/ar.muyassar"
fi

echo "== 3/3 بيانات الموسوعة القرآنية (تحليل صرفي · إعراب · معاني)"
cat <<'NOTE'
  نزّل حزمة الخدمات من quranpedia وفك ضغطها في qdata/svc:
    - services-all.zip  → qdata/svc/*.json.gz   (morphology · syntax · meanings · e3rab · tafsir …)
    - e3rab_books-all.zip → qdata/e3rab/
  السكربتات بتقرأ: qdata/svc/morphology.json.gz · syntax.json.gz · meanings.json.gz · e3rab.json.gz
NOTE

echo "تم. الخطوة اللي بعدها:"
echo "  python3 tools/build_words_db.py && python3 tools/build_books.py"
echo "  python3 tools/gen_mushaf.py && python3 tools/bundle_pages.py"
