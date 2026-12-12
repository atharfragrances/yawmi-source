import os
#!/usr/bin/env python3
"""يبني جداول الكتب (التفسير الميسر + الإعراب لكل كلمة) داخل words.db."""
import gzip, json, sqlite3, sys, os

ROOT = os.environ.get('QDATA', 'qdata')
DB = sys.argv[1] if len(sys.argv) > 1 else os.environ.get('WORDS_DB', 'assets/quran/words.db')

db = sqlite3.connect(DB)
db.execute('CREATE TABLE IF NOT EXISTS tafsir (sura INTEGER, aya INTEGER, txt TEXT)')
db.execute('CREATE TABLE IF NOT EXISTS irab (sura INTEGER, aya INTEGER, n INTEGER, txt TEXT)')
db.execute('DELETE FROM tafsir')
db.execute('DELETE FROM irab')

# ---- التفسير الميسر (alquran.cloud ar.muyassar) ----
muy = json.load(open(os.path.join(ROOT, 'muy_full.json')))
rows = []
for s in muy['data']['surahs']:
    sura = s['number']
    for a in s['ayahs']:
        t = (a.get('text') or '').strip()
        if t:
            rows.append((sura, a['numberInSurah'], t))
db.executemany('INSERT INTO tafsir VALUES (?,?,?)', rows)
print('tafsir rows', len(rows))

# ---- إعراب كل كلمة (Quranic Treebank, MIT) ----
syn = json.load(gzip.open(os.path.join(ROOT, 'svc/syntax.json.gz')))['data']
irows = []
for item in syn:
    sura, aya = item['surah'], item['ayah']
    for sent in item['syntax'].get('sentences', []):
        for w in sent.get('words', []):
            parts = []
            for tok in w.get('tokens', []):
                pos = (tok.get('pos') or '').strip()
                rel = (tok.get('rel_ar') or '').strip()
                txt = (tok.get('text') or '').strip()
                if not pos and not rel:
                    continue
                bits = pos
                if rel and rel not in pos:
                    bits = (bits + '، ' + rel).strip('، ')
                parts.append((txt + ' (' + bits + ')').strip() if txt else bits)
            if parts:
                irows.append((sura, aya, w.get('number'), ' · '.join(parts)))
db.executemany('INSERT INTO irab VALUES (?,?,?,?)', irows)
print('irab rows', len(irows))
db.commit()
print('counts', db.execute('select count(*) from tafsir').fetchone()[0],
      db.execute('select count(*) from irab').fetchone()[0])
print('sample tafsir 7:74', db.execute('select txt from tafsir where sura=7 and aya=74').fetchone()[0][:90])
print('sample irab 7:74 w1', db.execute('select txt from irab where sura=7 and aya=74 and n=1').fetchone()[0][:160])
