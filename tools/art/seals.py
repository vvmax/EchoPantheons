"""Heraldic inlays, drawn as two-pixel strokes so they survive a 16 px slot."""
from .sprites import Sprite,group
from content import MOBS
from math import sin,cos,pi

# The outer die identifies the pantheon. Within a die the mark belongs to
# the god. The two enamels come from their own costume and weapon.
INTAGLIO={
    'thor':       ('storm',   'gilt',    '..wx.../.xwwx../.xxbwx./..axwwx/.ab.xx./bb...../a......'),
    'loki':       ('jade',    'jade',    'x.....x/xx...xx/.xwwwx./x.xwx.x/wx.x.xw/..wxw../...x...'),
    'hel':        ('ice',     'spirit',  '..wba../.wxwba./x..x..b/x..x..a/.xx.aa./..xwb../..x.b..'),
    'tyr':        ('steel',   'gilt',    '...w.../..www../..xwx../...w.../ab.w.ba/.aabaa./...x...'),
    'odin':       ('ice',     'gilt',    '...xww./..x.axb/.xxx.../.xwwx../xxxx.../x..b.../..aaa..'),
    'veles':      ('leaf',    'bronze',  'b.....b/a.....a/.awwxa./.w...w./.xbxbx./..xwx../..bbb..'),
    'mokosh':     ('linen',   'scarlet', '...x.../..xbx../.x.a.x./x.bab.x/.x.a.x./.xbbxx./..a.a..'),
    'stribog':    ('jade',    'ice',     '....ww./...x..w/......x/wwxxxx./......./bbaaab./.....a.'),
    'dazhbog':    ('sun',     'ember',   'a..a..a/..xxx../.xwwwx./axwbwxa/.xwwwx./..xxx../a..a..a'),
    'perun':      ('ice',     'sun',     '....a../..bbxx./xxb.xwx/xaa.xwx/.a...x./b....../a......'),
    'fujin':      ('leaf',    'linen',   '.a...a./..abb../..xxx../.ww.xw./xx.x.x./xwxxx.x/.xxxx..'),
    'raijin':     ('sun',     'ember',   '...bwx./..wwx../.wwx.../xxwwax./...xx../..xa.../.a.....'),
    'tsukuyomi':  ('pearl',   'gilt',    '..xx.../.ww..b./.w..aba/xw...b./xww...x/.wwxxx./..xxx..'),
    'susanoo':    ('steel',   'ice',     '......w/.....ww/....ww./.a.ww../..ax.../.xa.a../a......'),
    'amaterasu':  ('sun',     'gilt',    'a..a..a/.a.x.a./..wxw../xxxbxxx/..wxw../.a.x.a./a..a..a'),
    'anubis':     ('sun',     'jade',    '..bxb../.x...x./.x...x./..xxx../...x.../wwwawww/...x...'),
    'sobek':      ('jade',    'sun',     '....xxx/...x.bx/wwxxxxx/.a.a.a./......./.x.x.x./.xxxxx.'),
    'sekhmet':    ('linen',   'ember',   '..b.b../b.x.x.b/x.....x/..xxx../.xxaxx./.wwxww./..x.x..'),
    'set':        ('coral',   'ember',   'x.....x/xx...xx/.wx.xx./..xax../..x.aa./..xa.x./...xx..'),
    'ra':         ('sun',     'ember',   '..bbb../x.bab.x/xxbbbxx/xxxxxxx/.wxxxw./..xwx../...x...'),
    'ares':       ('gilt',    'scarlet', '.....bw/....bww/x..abb./.xab.../.bx..x./.b.x.x./a...xx.'),
    'athena':     ('steel',   'sun',     'x.....x/.wwwww./x.aaa.x/xax.xax/.w.a.w./..wxw../..xxx..'),
    'poseidon':   ('ice',     'jade',    '...w.../x..x..x/x..x..x/x..x..x/.wxwxw./...x.../...a...'),
    'hades':      ('spirit',  'violet',  '..xwx../.wwxwx./.xxxxxx/x....../x..bb../xw.x.../xx.xx..'),
    'zeus':       ('sun',     'ice',     '....wwx/..awwx./..wwx../.xxxxx./...xx../.xx.a../xx.....'),
}
CHIEFS=('odin','perun','amaterasu','ra','zeus')
STYLE=(
    ('steel','ocean','storm'),('bronze','pine','jade'),('gilt','wine','blush'),
    ('gilt','ocean','sun'),('bronze','indigo','sun'))
def frame(s,g,chief):
    e,t,jewel=STYLE[g]
    if chief:
        for i in (-1,1):
            s.poly(e+'2',16+i*9,13,16+i*14,7,16+i*13,18,16+i*10,22)
            s.line(e+'5',16+i*10,12,16+i*14,7)
        s.poly(t+'3',8,20,23,20,25,30,17,26,15,28,8,30)
        s.line(e+'4',9,23,9,29,15,25,22,28,22,21)
    if g==0:
        s.poly('iron1',4,9,11,4,20,4,27,9,27,22,16,29,4,22)
        s.poly('steel3',4,8,11,3,20,3,26,8,26,21,15,27,4,21)
        s.poly('ocean1',6,10,12,5,20,5,24,10,24,19,15,25,6,19)
        s.line('steel6',4,18,4,8,11,3,19,3)
        s.line('steel4',6,22,15,27,25,21)
        s.line('ice4',6,10,12,5,19,5)
        for x,y in [(5,11),(25,11),(5,18),(25,18),(15,26)]:s.xy('ice6',x,y,x+1,y)
    elif g==1:
        s.poly('bark1',3,13,7,5,11,5,16,2,20,5,24,5,28,13,26,22,16,28,6,22)
        s.poly('bark3',5,9,15,3,26,8,27,15,24,22,15,27,5,20)
        s.poly('pine1',7,9,16,5,24,9,24,20,15,25,6,19)
        s.line('bronze5',4,14,6,8,15,3,25,7,w=2)
        s.line('bronze4',6,21,15,26,24,21)
        for i in (-1,1):
            for y in (11,17,22):
                x=16+i*(11 if y!=22 else 9)
                s.line('pine4',x,y,x+i*2,y-4,w=3)
                s.line('leaf5',x,y,x+i*2,y-4)
    elif g==2:
        s.poly('wine2',3,15,6,10,5,5,11,5,15,2,20,5,26,5,25,10,28,15,25,20,26,25,21,24,15,28,10,24,5,25,6,20)
        s.box('scarlet4',5,5,25,24)
        s.line('gilt4',4,15,15,3,27,15,15,27,4,15,w=2)
        s.rim(15,15,11,'bronze','wine1',w=1)
        s.xy('gilt6',6,6,7,6,24,6,5,23,24,23)
        s.line('blush5',6,10,10,6)
    elif g==3:
        s.poly('bronze2',5,4,26,4,26,21,16,28,5,21)
        s.poly('gilt4',4,4,25,4,25,20,15,27,4,20)
        s.poly('ocean1',7,7,23,7,23,20,15,24,7,20)
        s.line('gilt6',4,19,4,4,25,4)
        s.line('ice4',6,6,24,6)
        for i in (0,19):
            for y in range(10,21,4):s.box('verdigris4',5+i,y,6+i,y+1)
        s.line('gilt3',4,20,15,27,25,20)
        s.line('gilt6',6,21,15,26)
    else:
        s.rim(15,15,13,'bronze','indigo1')
        s.rim(15,15,10,'gilt',w=1)
        for i in (-1,1):
            for n in range(4):
                a=.53+.42*n
                x=15+round(i*sin(a)*12);y=15+round(cos(a)*12)
                s.line('gilt2',x,y,x+2*i,y-3,w=3)
                s.line('gilt5',x,y,x+2*i,y-3)
    if chief:
        s.gem(16,5,4,jewel,'gilt')
        s.xy('sun6',16,4,15,5)
        s.gem(16,25,3,jewel,'gilt')

@group(' '.join(k+'_seal' for k in INTAGLIO))
def seal(key):
    k=key[:-5];s=Sprite()
    g=int(MOBS[k][2]);chief=k in CHIEFS
    frame(s,g,chief)
    enamel,accent,pattern=INTAGLIO[k]
    inks={'x':(enamel,4), 'w':(enamel,5), 'a':(accent,4), 'b':(accent,5)}
    rows=pattern.split('/')
    assert len(rows)==7 and all(len(row)==7 for row in rows),k
    # Keep every stroke two texels across. The shifted impression and
    # bevel add relief at full size without breaking thin strokes at half.
    s.tile(pattern,9,10,{i:'ink0' for i in inks},2)
    for j,row in enumerate(rows):
        for i,v in enumerate(row):
            if v=='.':continue
            t,level=inks[v]
            x,y=9+2*i,9+2*j
            s.box(t+str(level),x,y,x+1,y+1)
            if j==0 or rows[j-1][i]!=v:
                s.line(t+str(level+1),x,y,x+1,y)
            if i==0 or row[i-1]!=v:
                s.xy(t+str(level+1),x,y)
            if level==5 and (j==6 or rows[j+1][i]!=v) and (i==6 or row[i+1]!=v):
                s.xy(t+'4',x+1,y+1)
    return s.finish()
