import os
"""يبني assets/quran/words.db من ملفات «الموسوعة القرآنية» الرسمية.

المصادر (بيانات مرقّمة الإصدارات من quranpedia.net/dumps، إصدار 2026-12-01):
  services-all.zip  → morphology.json.gz (التحليل الصرفي، أصله Quranic Arabic Corpus)
                      meanings.json.gz   (معاني الكلمات من كتب غريب القرآن)
  e3rab_books-all.zip → e3rab-book-318.json.gz (إعراب القرآن لابن النحاس)

الترخيص: الاستخدام داخل التطبيقات مجاني، والإسناد مطلوب عند إعادة النشر كقاعدة بيانات.
"""
import gzip, json, os, re, sqlite3, sys

QD = os.environ.get('QDATA', 'qdata')
OUT = os.environ.get('WORDS_DB', 'assets/quran/words.db')
TEXT = '/downloads/yawmi-build/assets/quran/tajweed_text.txt'

if os.path.exists(OUT):
    os.remove(OUT)
con = sqlite3.connect(OUT)
cur = con.cursor()
cur.execute('CREATE TABLE word (sura INTEGER, aya INTEGER, n INTEGER, form TEXT, root TEXT,'
            ' pos TEXT, descr TEXT, tr TEXT, lemma TEXT, infl TEXT, st INTEGER, en INTEGER)')
cur.execute('CREATE TABLE ayah (sura INTEGER, aya INTEGER, e3rab TEXT)')
cur.execute('CREATE TABLE mean (sura INTEGER, aya INTEGER, txt TEXT, mean TEXT)')

TAG = re.compile(r'<[^>]+>')
SP = re.compile(r'[ \t\r\n]+')


def clean(s):
    if not s:
        return ''
    s = s.replace('<br />', ' ').replace('<br/>', ' ').replace('<br>', ' ')
    s = TAG.sub(' ', s)
    s = s.replace('&nbsp;', ' ').replace('&amp;', '&').replace('&lt;', '<').replace('&gt;', '>')
    return SP.sub(' ', s).strip()


def norm(s):
    out = []
    for ch in s:
        o = ord(ch)
        if o == 0x0640:
            continue
        if (0x0610 <= o <= 0x061A) or (0x064B <= o <= 0x065F) or o == 0x0670 or (0x06D6 <= o <= 0x06ED):
            continue
        if (0x08D3 <= o <= 0x08FF) or o in (0x0656, 0x0657, 0x0658):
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


texts = [l.rstrip('\n') for l in open(TEXT, encoding='utf-8')]
assert len(texts) == 6236, len(texts)

# ---- نصوص المصحف في نفس ترتيب مجلدات/آيات المصحف
q = json.load(open(f'{QD}/repo-quran.json', encoding='utf-8'))
order = []
for s in q:
    for a in s['ayahs']:
        order.append((s['id'], a['id']))
assert len(order) == 6236
text_of = {}
for i, key in enumerate(order):
    text_of[key] = texts[i]

# ---- التحليل الصرفي + مواضع الكلمات في النص
mor = json.load(gzip.open(f'{QD}/svc/morphology.json.gz', 'rt', encoding='utf-8'))['data']
rows = []
placed = 0
unplaced = 0
for e in mor:
    s, a = e['surah'], e['ayah']
    text = text_of.get((s, a), '')
    nt = norm(text)
    pos_scan = 0
    for w in e['morphology']['words']:
        n = w.get('number', 0)
        form = w.get('text', '')
        segs = w.get('segments') or []
        root = ''
        poses = []
        descs = []
        infl = ''
        lemma = ''
        for sg in segs:
            if not root and sg.get('root'):
                root = sg['root']
            if sg.get('pos'):
                poses.append(sg['pos'])
            if sg.get('description'):
                descs.append(sg['description'])
            if not infl and sg.get('inflection'):
                infl = sg['inflection']
            if not lemma and sg.get('lemma'):
                lemma = sg['lemma']
        st = -1
        en = -1
        nw = norm(form)
        if nw:
            k = nt.find(nw, pos_scan)
            if k >= 0:
                st, en = k, k + len(nw)
                pos_scan = en
                placed += 1
            else:
                unplaced += 1
        rows.append((s, a, n, form, root, ' + '.join(dict.fromkeys(poses))[:120],
                     ' / '.join(dict.fromkeys(descs))[:200], (w.get('translation') or '')[:200],
                     lemma, infl, st, en))
cur.executemany('INSERT INTO word VALUES (?,?,?,?,?,?,?,?,?,?,?,?)', rows)
print('words:', len(rows), 'placed:', placed, 'unplaced:', unplaced)

# ---- الإعراب (ابن النحاس)
book = json.load(gzip.open(f'{QD}/e3rab/e3rab-book-318.json.gz', 'rt', encoding='utf-8'))
erows = []
for e in book['ayahs']:
    text = clean(' '.join(c.get('text', '') for c in e.get('content', [])))
    if len(text) > 2600:
        text = text[:2600].rsplit(' ', 1)[0] + ' …'
    if text:
        erows.append((e['surah'], e['ayah'], text))
cur.executemany('INSERT INTO ayah VALUES (?,?,?)', erows)
print('e3rab ayahs:', len(erows))

# ---- معاني الكلمات
me = json.load(gzip.open(f'{QD}/svc/meanings.json.gz', 'rt', encoding='utf-8'))['data']
mrows = []
seen = set()
for e in me:
    s, a = e['surah'], e['ayah']
    for book_m in e.get('meanings', []):
        for w in book_m.get('words', []):
            t = clean(w.get('text', ''))
            m = clean(w.get('meaning', ''))
            if not t or not m:
                continue
            key = (s, a, t)
            if key in seen:
                continue
            seen.add(key)
            mrows.append((s, a, t[:80], m[:400]))
cur.executemany('INSERT INTO mean VALUES (?,?,?,?)', mrows)
print('meaning rows:', len(mrows))

cur.execute('CREATE INDEX iw ON word (sura, aya)')
cur.execute('CREATE INDEX ia ON ayah (sura, aya)')
cur.execute('CREATE INDEX im ON mean (sura, aya)')
con.commit()
con.execute('VACUUM')
con.close()
print('db MB: %.1f' % (os.path.getsize(OUT) / 1048576.0))
