import os
import gzip, json, os, re, sqlite3

OUT = os.environ.get('WORDS_DB', 'assets/quran/words.db')
if os.path.exists(OUT):
    os.remove(OUT)
con = sqlite3.connect(OUT)
cur = con.cursor()
cur.execute('CREATE TABLE word (sura INTEGER, aya INTEGER, n INTEGER, form TEXT, root TEXT, pos TEXT, descr TEXT, tr TEXT, lemma TEXT, infl TEXT, st INTEGER, en INTEGER)')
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

# ---- morphology -> word rows
mor = json.load(gzip.open('/downloads/qp/morphology.json.gz', 'rt', encoding='utf-8'))['data']
rows = []
for e in mor:
    s, a = e['surah'], e['ayah']
    for w in e['morphology']['words']:
        segs = w.get('segments') or []
        root = ''
        poses = []
        descs = []
        for sg in segs:
            if not root and sg.get('root'):
                root = sg['root']
            if sg.get('pos'):
                poses.append(sg['pos'])
            if sg.get('description'):
                descs.append(sg['description'])
        rows.append((s, a, w.get('number', 0), w.get('text', ''), root,
                     ' + '.join(dict.fromkeys(poses))[:120],
                     ' / '.join(dict.fromkeys(descs))[:150]))
cur.executemany('INSERT INTO word VALUES (?,?,?,?,?,?,?)', rows)
print('words:', len(rows))

# ---- e3rab (Ibn al-Nahhas)
book = json.load(gzip.open('/downloads/qp/e3rab-book-318.json.gz', 'rt', encoding='utf-8'))
erows = []
for e in book['ayahs']:
    text = clean(' '.join(c.get('text', '') for c in e.get('content', [])))
    if len(text) > 2600:
        text = text[:2600].rsplit(' ', 1)[0] + ' …'
    if text:
        erows.append((e['surah'], e['ayah'], text))
cur.executemany('INSERT INTO ayah VALUES (?,?,?)', erows)
print('e3rab ayahs:', len(erows))

# ---- meanings
me = json.load(gzip.open('/downloads/qp/meanings.json.gz', 'rt', encoding='utf-8'))['data']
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
