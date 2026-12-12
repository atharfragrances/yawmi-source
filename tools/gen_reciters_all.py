# -*- coding: utf-8 -*-
import json, io, re, unicodedata

cur = json.load(io.open('/downloads/yawmi2/assets/audio/reciters.json', encoding='utf-8'))
existing = cur['reciters']
live = json.load(io.open('/downloads/dl/reciters_live.json', encoding='utf-8'))['reciters']

bases = set(x['base'] for x in existing if x.get('base'))
ids = set(x['id'] for x in existing)

def slug(base):
    m = re.search(r'/audio/([^/]+)/', base)
    return m.group(1) if m else 'reciter'

added = 0
for r in live:
    moshafs = r.get('moshaf') or []
    if not moshafs:
        continue
    pick = None
    for m in moshafs:
        if 'حفص' in (m.get('name') or ''):
            pick = m
            break
    if pick is None:
        pick = moshafs[0]
    base = pick.get('server') or ''
    if not base or base in bases:
        continue
    surahs = [int(x) for x in (pick.get('surah_list') or '').split(',') if x.strip().isdigit()]
    if not surahs:
        continue
    rid = slug(base)
    if rid in ids:
        rid = rid + '-mq'
    ids.add(rid)
    bases.add(base)
    existing.append({
        "id": rid,
        "name": r.get('name', '').strip(),
        "name_en": "",
        "rewaya": (pick.get('name') or '').strip(),
        "source": "MP3Quran.net",
        "source_url": "https://mp3quran.net",
        "downloadable": True,
        "base": base,
        "template": "{surah3}.mp3",
        "template_64k": "",
        "surahs": surahs,
        "moshaf": pick.get('id', 0)
    })
    added += 1

existing.sort(key=lambda x: x.get('name', ''))
cur['reciters'] = existing
cur['note'] = 'كل قراء mp3quran (245) + قراء Way2Quran المتفق عليهم. الأصوات مش جوه التطبيق.'
json.dump(cur, io.open('/downloads/yawmi2/assets/audio/reciters.json', 'w', encoding='utf-8'),
          ensure_ascii=False, indent=1)
print('added', added, 'total', len(existing))
print('with moshaf:', sum(1 for x in existing if x.get('moshaf')))
