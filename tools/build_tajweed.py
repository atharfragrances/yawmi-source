import os
import json, re, os, sys

QD = os.environ.get('QDATA', 'qdata')
OUT = '/downloads/yawmi-build/assets/quran'
os.makedirs(OUT, exist_ok=True)

# ---------- quran text from the tajweed engine (offsets match the annotations)
q = json.load(open(f'{QD}/repo-quran.json', encoding='utf-8'))
texts = []
sura_of = []
aya_of = []
for s in q:
    for a in s['ayahs']:
        texts.append(a['textArabic'])
        sura_of.append(s['id'])
        aya_of.append(a['id'])
print('verses:', len(texts))

ann = json.load(open(f'{QD}/tajweed-annotations.json', encoding='utf-8'))
print('annotation rows:', len(ann))

rules = json.load(open(f'{QD}/tajweed-rules.json', encoding='utf-8'))
cats = rules['categories']
print('categories:', len(cats))

# priority from docs/02-tajweed.md (higher wins). unknown -> sortRank based
PRIORITY = {
    'tafkhim': 1, 'droppedLetter': 2, 'lamShamsiyah': 3, 'qalqalah': 4,
    'idghamGhunnahLight': 5, 'idghamGhunnahHeavy': 6, 'ikhfaaLight': 7, 'ikhfaaHeavy': 7,
    'iqlaab': 8, 'idghamBilaGhunnah': 9, 'generalGhunnah': 10, 'idghamGhunnah': 10,
    'maddNatural': 12, 'maddNaturalMiniature': 13, 'maddSukoon': 17,
    'maddNecessary': 18, 'maddSeparated': 19, 'maddConnected': 20,
    'hamzatWaslSilent': 50, 'finalRaaTafkhim': 52,
}
cat_ids = [c['id'] for c in cats]
idx_of = {cid: i for i, cid in enumerate(cat_ids)}
# any annotation rule not in the catalogue gets appended so nothing is lost
for row in ann:
    for a in row['annotations']:
        if a['rule'] not in idx_of:
            idx_of[a['rule']] = len(cat_ids)
            cat_ids.append(a['rule'])
print('rules used:', len(cat_ids))

def prio(rule, ci):
    if rule in PRIORITY:
        return PRIORITY[rule]
    c = cats[ci] if ci < len(cats) else None
    return 30 + (c['sortRank'] if c else 99)

# ---------- resolve overlaps per UTF-16 unit, highest priority wins
verse_spans = {}
stats = {}
for row in ann:
    s, a = row['surah'], row['ayah']
    vi = None
    key = (s, a)
    verse_spans.setdefault(key, [])
    for an in row['annotations']:
        ci = idx_of[an['rule']]
        verse_spans[key].append((an['start'], an['end'], ci, prio(an['rule'], ci)))

# map (sura, aya) -> verse index
vidx = {}
for i, (s, a) in enumerate(zip(sura_of, aya_of)):
    vidx[(s, a)] = i

packed = []
empty = 0
for i in range(len(texts)):
    s, a = sura_of[i], aya_of[i]
    spans = verse_spans.get((s, a), [])
    n = len(texts[i])
    owner = [None] * n
    best = [-1] * n
    for (st, en, ci, pr) in spans:
        st = max(0, st)
        en = min(n, en)
        for k in range(st, en):
            if pr > best[k]:
                best[k] = pr
                owner[k] = ci
    # merge runs
    out = []
    k = 0
    while k < n:
        if owner[k] is None:
            k += 1
            continue
        j = k
        while j + 1 < n and owner[j + 1] == owner[k]:
            j += 1
        out.append('%d,%d,%d' % (k, j + 1, owner[k]))
        stats[cat_ids[owner[k]]] = stats.get(cat_ids[owner[k]], 0) + 1
        k = j + 1
    if not out:
        empty += 1
    packed.append(';'.join(out))

print('verses with no colour:', empty)
print('span count:', sum(len(p.split(';')) for p in packed if p))

rules_out = []
AR = {
 'lamShamsiyah': ('لَامٌ شَمسِيَّة', 'لَام «ال» التعريف بتتخفى وبيدغم فيها الحرف الشمسي اللي بعدها، فتنطق الحرف مشدد من غير لام.'),
 'droppedLetter': ('حَرفٌ مَكتُوبٌ غَيرُ مَنطُوق', 'حرف مكتوب في الرسم العثماني بس مبيتنطقش في التلاوة.'),
 'hamzatWaslSilent': ('هَمزَةُ الوَصل', 'همزة الوصل: تنطق لو بدأت الكلام بيها، وتسقط لو وصلت الكلام اللي قبلها.'),
 'idghamBilaGhunnah': ('إدغامٌ بِغَيرِ غُنَّة', 'النون الساكنة أو التنوين تدغم في اللام أو الراء من غير غنة.'),
 'idghamGhunnah': ('إدغامٌ بِغُنَّة', 'النون الساكنة أو التنوين تدغم في (ي ن م و) مع غنة بمقدار حركتين.'),
 'generalGhunnah': ('غُنَّة', 'غنة بمقدار حركتين على النون أو الميم المشددة.'),
 'ikhfaaLight': ('إخفاءٌ حَقيقِي', 'النون الساكنة أو التنوين تخفى قبل حروف الإخفاء مع غنة بمقدار حركتين.'),
 'ikhfaaHeavy': ('إخفاءٌ مُستَعلى', 'إخفاء النون أو التنوين قبل حروف الإخفاء المستعلية (ص ض ط ظ ق) مع غنة.'),
 'iqlaab': ('إقلاب', 'النون الساكنة أو التنوين تقلب ميماً مخفاة مع غنة قبل الباء.'),
 'qalqalah': ('قَلقَلَة', 'اضطراب صوت الحرف عند سكونه في (ق ط ب ج د).'),
 'tafkhim': ('تَفخِيم', 'ترقيق وتفخيم الحرف المستعلي أو الراء حسب موضعها.'),
 'maddNatural': ('مَدٌّ طَبِيعِي', 'مد بمقدار حركتين على حرف المد أو اللين من غير همز ولا سكون.'),
 'maddNaturalMiniature': ('مَدٌّ طَبِيعِي (ألف خَنجَرِيَّة)', 'مد حركتين على الألف الخنجرية أو الواو والياء الصغيرتين.'),
 'maddSukoon': ('مَدٌّ عَارِضٌ لِلسُّكُون', 'مد بمقدار حركتين أو أربع أو ست عند الوقف على آخر الكلمة.'),
 'maddSeparated': ('مَدٌّ مُنفَصِل', 'حرف مد في آخر الكلمة وهمزة في أول الكلمة اللي بعدها، يمد ٤ أو ٥ حركات.'),
 'maddConnected': ('مَدٌّ مُتَّصِل', 'حرف مد وهمزة في نفس الكلمة، يمد ٤ أو ٥ حركات.'),
 'maddNecessary': ('مَدٌّ لَازِم', 'مد لازم بمقدار ست حركات لوجود سكون أصلي أو تشديد بعد حرف المد.'),
}
for i, cid in enumerate(cat_ids):
    c = cats[i] if i < len(cats) else None
    ar_title, ar_desc = AR.get(cid, (cid, ''))
    rules_out.append({
        'id': cid,
        'ar': ar_title,
        'en': (c['englishTitle'] if c else cid),
        'color': (c['colorHex'] if c else '#B4B4B4'),
        'desc': ar_desc,
        'section': (c['section'] if c else 'other'),
    })

data = {'rules': rules_out, 'verses': packed}
path = f'{OUT}/tajweed.json'
json.dump(data, open(path, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('tajweed.json MB: %.2f' % (os.path.getsize(path) / 1048576.0))

# ---------- text file (same order/offsets as the annotations)
with open(f'{OUT}/tajweed_text.txt', 'w', encoding='utf-8') as f:
    for t in texts:
        f.write(t.replace('\n', ' ') + '\n')
print('tajweed_text.txt MB: %.2f' % (os.path.getsize(f'{OUT}/tajweed_text.txt') / 1048576.0))

# ---------- word alignment check
def norm(s):
    out = []
    for ch in s:
        o = ord(ch)
        if o == 0x0640:
            continue
        if 0x0610 <= o <= 0x061A or 0x064B <= o <= 0x065F or o == 0x0670 or 0x06D6 <= o <= 0x06ED:
            continue
        if 0x08D3 <= o <= 0x08FF or o == 0x0656 or o == 0x0657 or o == 0x0658:
            continue
        if ch in 'أإآٱ':
            ch = 'ا'
        elif ch == 'ى':
            ch = 'ي'
        elif ch == 'ة':
            ch = 'ه'
        elif ch == 'ؤ':
            ch = 'و'
        elif ch == 'ئ':
            ch = 'ي'
        out.append(ch)
    return ''.join(out)

import gzip
mor = json.load(gzip.open(f'{QD}/svc/morphology.json.gz', 'rt', encoding='utf-8'))['data']
by = {}
for e in mor:
    by[(e['surah'], e['ayah'])] = e['morphology']['words']

ok = 0
miss = 0
misses = []
for i, t in enumerate(texts):
    nt = norm(t)
    words = by.get((sura_of[i], aya_of[i])) or []
    pos = 0
    for w in words:
        nw = norm(w.get('text', ''))
        if not nw:
            continue
        k = nt.find(nw, pos)
        if k < 0:
            miss += 1
            if len(misses) < 12:
                misses.append((sura_of[i], aya_of[i], w.get('text'), t))
            continue
        ok += 1
        pos = k + len(nw)
print('word align ok:', ok, 'miss:', miss, '%.2f%%' % (100.0 * ok / max(1, ok + miss)))
for m in misses:
    print('  MISS', m)
