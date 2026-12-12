"""يحوّل صفحات المصاحف (SVG جوه zip) لصور PNG مضغوطة جوّه assets التطبيق.

لكل رواية: بننزّل الـzip مرة واحدة، وبعدين بنرسم كل صفحة على عرض ١٢٠٠ بكسل
(كفاية لشاشة موبايل ١٠٨٠ وزيادة)، وبنحوّلها صورة أبيض وأسود بسيطة (PNG8) —
الصفحة بتطلع حوالي ٥٠–٩٥ كيلو وبتبان واضحة.

بيشتغل على دفعات: كل نداء بيخلّص في حدود الوقت المحدد وبيكمّل من حيث وقف
(الصفحات اللي موجودة بتتخطى)، فممكن تكرره لحد ما يخلص.
"""
import os, re, subprocess, sys, time, zipfile, urllib.request

OUT = '/downloads/qdata/mushaf800_tmp'
CACHE = os.environ.get('QDATA', 'qdata')
BASE = 'https://api.quranpedia.net/api-quran-svg/%s.zip'
REWAYAT = [('hafs', 0), ('warsh', 1), ('douri', 2)]
WIDTH = 800
DENSITY = 223          # 345 وحدة × 223/96 ≈ 800 بكسل
BUDGET = float(os.environ.get('BUDGET', '100'))
MAGICK = '/opt/instinct/media/bin/magick'

os.makedirs(OUT, exist_ok=True)


def zip_path(name):
    return os.path.join(CACHE, name + '.zip')


def ensure_zip(name):
    p = zip_path(name)
    if os.path.exists(p) and os.path.getsize(p) > 50 * 1024 * 1024:
        return p
    url = BASE % name
    print('downloading', url, flush=True)
    req = urllib.request.Request(url, headers={'User-Agent': 'Yawmi/1.0'})
    with urllib.request.urlopen(req, timeout=120) as r, open(p, 'wb') as f:
        while True:
            chunk = r.read(1 << 16)
            if not chunk:
                break
            f.write(chunk)
    return p


def main():
    start = time.time()
    total_done = 0
    for name, idx in REWAYAT:
        target_dir = os.path.join(OUT, name)
        os.makedirs(target_dir, exist_ok=True)
        zp = ensure_zip(name)
        z = zipfile.ZipFile(zp)
        pages = sorted(n for n in z.namelist() if n.endswith('.svg'))
        for entry in pages:
            out = os.path.join(target_dir, entry.replace('.svg', '.png'))
            if os.path.exists(out) and os.path.getsize(out) > 3000:
                continue
            if time.time() - start > BUDGET:
                print('budget reached; done this run:', total_done, flush=True)
                return
            tmp_svg = os.path.join('/tmp', 'page_' + name + '_' + entry)
            raw = z.read(entry).decode('utf-8', 'replace')
            raw = re.sub(r'<path[^>]*class="ayahPolygon"[^>]*/>', '', raw)
            raw = re.sub(r'<path[^>]*class="ayahPolygon"[^>]*>.*?</path>', '', raw, flags=re.S)
            with open(tmp_svg, 'w', encoding='utf-8') as f:
                f.write(raw)
            tmp_png = tmp_svg.replace('.svg', '.png')
            subprocess.run([MAGICK, '-background', 'white', '-density', str(DENSITY),
                            tmp_svg, '-resize', '%dx' % WIDTH, '-flatten',
                            '-monochrome', '-type', 'Palette', 'PNG8:' + tmp_png],
                           check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            os.replace(tmp_png, out)
            os.remove(tmp_svg)
            total_done += 1
    print('ALL DONE this run:', total_done, flush=True)


main()
