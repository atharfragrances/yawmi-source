import os
import json, os, re

ROOT = os.environ.get('PROJ', '.') + '/'
OUT = ROOT + 'assets/mushaf/'
os.makedirs(OUT, exist_ok=True)

idx = json.load(open(ROOT + 'assets/quran/index.json', encoding='utf-8'))
suras = idx['sura']          # [name, ayas, type]
pages = idx['page']          # [sura, aya] start of each page
juzs = idx['juz']            # [sura, aya] start of each juz
sajdas = idx.get('sajda', [])  # [sura, aya, type]

verses = [l.rstrip('\n') for l in open(ROOT + 'assets/quran/uthmani.txt', encoding='utf-8')]
assert len(verses) == 6236, len(verses)

start = [0]
for name, ayas, typ in suras:
    start.append(start[-1] + ayas)

def vidx(sura, aya):
    return start[sura - 1] + aya - 1

page_starts = [vidx(s, a) for s, a in pages] + [6236]
juz_set = {}
for j, (s, a) in enumerate(juzs, start=1):
    juz_set[vidx(s, a)] = j
sajda_set = {}
for row in sajdas:
    sajda_set[vidx(row[0], row[1])] = True

AR = '٠١٢٣٤٥٦٧٨٩'
def ar(n):
    return ''.join(AR[int(d)] if d.isdigit() else d for d in str(n))

BISMILLAH = verses[0]  # 1:1

CSS = """
@font-face{font-family:'AmiriQuran';src:url('file:///android_asset/fonts/quran.ttf') format('truetype');}
:root{--bg:#FBF6EC;--paper:#FFFCF3;--gold:#B8912F;--gold-soft:#E7D8B4;--ink:#3B3226;--muted:#8B806B;
  --hl:#F6EDD8;--hl-line:#E7D8B4}
*{margin:0;padding:0;box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{height:100%;background:var(--bg);overflow:hidden}
.page{height:100%;display:flex;flex-direction:column;padding:8px 8px 4px 8px}
.frame{flex:1;position:relative;border:3px double var(--gold);border-radius:12px;background:var(--paper);
  padding:10px 12px;display:flex;flex-direction:column;overflow:hidden}
.frame:after{content:'';position:absolute;left:5px;right:5px;top:5px;bottom:5px;border:1px solid var(--gold-soft);
  border-radius:9px;pointer-events:none}
.hdr{display:flex;justify-content:space-between;align-items:center;font-family:'AmiriQuran';
  font-size:12.5px;color:var(--gold);border-bottom:1px solid var(--gold-soft);padding-bottom:5px;margin-bottom:7px}
.hdr .l{color:var(--gold)}
.txt{flex:1;font-family:'AmiriQuran';color:var(--ink);text-align:justify;text-align-last:center;
  line-height:1.95;font-size:calc(3.1vw + 9px);overflow-y:auto;overflow-x:hidden}
.txt.center{display:flex;flex-direction:column;justify-content:center}
.txt::-webkit-scrollbar{width:0;height:0}
.sura{display:flex;justify-content:space-between;align-items:center;margin:10px 0 6px 0;
  padding:4px 10px;border:1px solid var(--gold);border-radius:8px;background:var(--gold-soft);
  font-size:0.86em;color:var(--gold)}
.sura b{font-weight:normal;color:var(--ink)}
.bism{text-align:center;margin:4px 0 8px 0;color:var(--gold);font-size:0.94em}
.aya{display:inline-block;color:var(--gold);font-size:0.92em;padding:0 1px}
.w{cursor:pointer}
.jmark{display:inline-block;color:var(--gold);font-size:0.8em;border:1px solid var(--gold-soft);border-radius:999px;
  padding:0 7px;margin:0 4px}
.hl{background:var(--hl);box-shadow:inset 0 0 0 2px var(--hl-line);border-radius:6px}
.ftr{text-align:center;font-family:'AmiriQuran';color:var(--gold);font-size:12px;padding-top:3px}
"""

HL_JS = """<script>
window.YW = window.YW || {};
window.YW.word = function(s,a,n){ if (window.AndroidWords) { window.AndroidWords.onWord(s,a,n); } };
window.YW.ayah = function(s,a){ if (window.AndroidWords) { window.AndroidWords.onAyah(s,a); } };
// tap = play the ayah, long press = word info
(function(){
  var timer=null, moved=false, sx=0, sy=0, held=null;
  function clear(){ if(timer){clearTimeout(timer);timer=null;} }
  document.addEventListener('touchstart',function(e){
    var w=e.target.closest('.w'); if(!w){return;}
    moved=false; var t=e.touches[0]; sx=t.clientX; sy=t.clientY; held=w;
    clear();
    timer=setTimeout(function(){ timer=null;
      var parts=w.getAttribute('data-w').split(',');
      window.YW.word(parseInt(parts[0],10),parseInt(parts[1],10),parseInt(parts[2],10));
      held=null;
    },450);
  },{passive:true});
  document.addEventListener('touchmove',function(e){
    if(!held){return;} var t=e.touches[0];
    if(Math.abs(t.clientX-sx)>12||Math.abs(t.clientY-sy)>12){ moved=true; clear(); }
  },{passive:true});
  document.addEventListener('touchend',function(e){
    if(!held){ clear(); return; }
    var longPress = (timer===null);
    clear();
    if(!moved && !longPress){
      var parts=held.getAttribute('data-w').split(',');
      window.YW.word(parseInt(parts[0],10),parseInt(parts[1],10),parseInt(parts[2],10));
    }
    held=null;
  },{passive:true});
})();
// tap on the ayah number or on empty page space = ayah bar
(function(){
  function nearestAyah(y){
    var vs=document.querySelectorAll('.v'); var best=null,bd=1e9;
    for(var i=0;i<vs.length;i++){
      var r=vs[i].getBoundingClientRect();
      var d=(y<r.top)?(r.top-y):((y>r.bottom)?(y-r.bottom):0);
      if(d<bd){bd=d;best=vs[i];}
    }
    return best;
  }
  function open(el){
    if(!el){return;}
    var m=/^v(\d+)_(\d+)$/.exec(el.id||'');
    if(m){ window.YW.ayah(parseInt(m[1],10),parseInt(m[2],10)); }
  }
  document.addEventListener('touchend',function(e){
    var t=e.target;
    if(!t||!t.closest){return;}
    if(t.closest('.w')){return;}
    var box=t.closest('.txt'); if(!box){return;}
    var num=t.closest('.aya');
    if(num){ open(num.closest('.v')); return; }
    var y=(e.changedTouches&&e.changedTouches[0])?e.changedTouches[0].clientY:0;
    open(nearestAyah(y));
  },{passive:true});
})();
window.hl=function(s,a){var e=document.querySelectorAll('.hl');for(var i=0;i<e.length;i++){e[i].classList.remove('hl');}
var t=document.getElementById('v'+s+'_'+a);if(t){t.classList.add('hl');}};
function contentH(box){
  var first=box.firstElementChild;
  var last=box.lastElementChild;
  if(first&&last){
    var c=(last.offsetTop+last.offsetHeight)-first.offsetTop;
    if(c>10){return c;}
  }
  return box.scrollHeight;
}
function fitPage(){
  var box=document.querySelector('.txt');
  if(!box){return;}
  box.style.display='block';
  box.style.overflow='auto';
  var avail=box.clientHeight;
  if(avail<60){return;}
  var lo=11, hi=40, best=11;
  for(var i=0;i<12;i++){
    var mid=(lo+hi)/2;
    box.style.fontSize=mid+'px';
    box.style.lineHeight='1.95';
    if(contentH(box)<=avail*0.88){best=mid;lo=mid;}else{hi=mid;}
  }
  box.style.fontSize=best.toFixed(1)+'px';
  box.style.lineHeight='1.95';
  box.style.lineHeight='1.95';
  box.style.overflow='hidden';
}
function scheduleFit(){
  setTimeout(fitPage,40);
  setTimeout(fitPage,300);
  setTimeout(fitPage,800);
}
if(document.fonts&&document.fonts.ready){document.fonts.ready.then(scheduleFit);}
window.addEventListener('load',scheduleFit);
window.addEventListener('resize',function(){setTimeout(fitPage,150);});
</script>"""


def page_html(page_no):
    a = page_starts[page_no - 1]
    b = page_starts[page_no]
    parts = []
    first_sura = None
    for v in range(a, b):
        sura = 1
        for i in range(114):
            if start[i] <= v < start[i + 1]:
                sura = i + 1
                break
        aya = v - start[sura - 1] + 1
        if first_sura is None:
            first_sura = sura
        if v in juz_set:
            parts.append('<span class="jmark">۞ الجزء %s</span>' % ar(juz_set[v]))
        text = verses[v]
        if aya == 1:
            name, ayas, typ = suras[sura - 1]
            kind = 'مكية' if typ == 'Meccan' else 'مدنية'
            parts.append('<div class="sura"><b>سورة %s</b><span>%s · %s آية</span></div>'
                         % (name, kind, ar(ayas)))
            if sura not in (1, 9):
                if text.startswith(BISMILLAH):
                    text = text[len(BISMILLAH):].strip()
                parts.append('<div class="bism">%s</div>' % BISMILLAH)
        if v in sajda_set:
            text = text + ' ۩'
        words = text.split(' ')
        html_words = []
        for wi, wd in enumerate(words):
            if not wd:
                continue
            html_words.append('<span class="w" data-w="%d,%d,%d">%s</span>'
                              % (sura, aya, wi + 1, wd))
        parts.append('<span class="v" id="v%d_%d">%s<span class="aya">﴿%s﴾</span></span> '
                     % (sura, aya, ' '.join(html_words), ar(aya)))

    juz_no = 1
    for j, sv in enumerate([vidx(s, a2) for s, a2 in juzs], start=1):
        if sv <= a:
            juz_no = j
    sura_name = suras[first_sura - 1][0]
    return """<!DOCTYPE html>
<html dir="rtl" lang="ar"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
<style>%s</style></head><body><div class="page"><div class="frame">
<div class="hdr"><span class="l">سورة %s</span><span>الجزء %s</span></div>
<div class="txt">%s</div></div>%s
<div class="ftr">%s</div></div></body></html>""" % (CSS, sura_name, ar(juz_no), ''.join(parts), HL_JS, ar(page_no))

total = 0
for p in range(1, 605):
    html = page_html(p)
    path = OUT + 'p%03d.html' % p
    with open(path, 'w', encoding='utf-8') as f:
        f.write(html)
    total += len(html.encode('utf-8'))
print('pages:', 604, 'total MB: %.1f' % (total / 1048576.0))
print('sample page 1 size:', os.path.getsize(OUT + 'p001.html'))
print('sample page 2 size:', os.path.getsize(OUT + 'p002.html'))
print('sample page 604 size:', os.path.getsize(OUT + 'p604.html'))
