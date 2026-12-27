"""Heraldic inlays, drawn as two-pixel strokes so they survive a 16 px slot."""
from .sprites import Sprite,group
from .armory import sides
from content import MOBS
from math import sin,cos,pi

INTAGLIO={
    'thor':       '...x.../##xxx##/#xxxxx#/+#xxx#+/...#.../...x.../...#.../..+++..',
    'loki':       'x.....x/xx...xx/x+xxx+x/xxxxxxx/.#xxx#./..x+x../...#...',
    'hel':        '..xxx../.xx+#x./xxx+.xx/x.x+#.x/xxx+.xx/.xx+#x./..x.x..',
    'tyr':        '...x.../..x+x../..x+x../..x+x../#..x..#/xxxxxxx/...#.../..+x+..',
    'odin':       '..x.#../.x+#x../.xxxxxx/.xx..#./xxxx.../x#xx#../x..x#..',
    'veles':      'x.....x/x..+..x/.x.x.x./..xxx../.x.x.x./..xxx../...x...',
    'mokosh':     '...x.../..x.x../.x.#.x./x.#x#.x/.x.#.x./..x.x../...x.../.x.x.x.',
    'stribog':    '...xxx./..x..+x/.....xx/xxxxxx./......#/xx.xxx./..x..x.',
    'dazhbog':    'x..x..x/.x###x./.#xxx#./x#x+x#x/.#xxx#./.x###x./x..x..x',
    'perun':      '....xx./.xxx+x./xx#xxxx/x#x.x.#/x..x.../..x..../.x.....',
    'fujin':      '.x...x./..#x#../..xxx../.x+x+x./xx.x.xx/xxxxxxx/.#xxx#.',
    'raijin':     '...xxx./..xxx../.xxx.../xxx+xx./...xx../..xx.../.x.....',
    'tsukuyomi':  '..xx.../.xx..+./xx...x./xx..#x#/xx...x./.xxx..x/..xxxx.',
    'susanoo':    '....xx./...x.+x/..xx..x/.xx..#./.x..#../xx..xx./.xxx..x',
    'amaterasu':  'x..x..x/.x.x.x./..xxx../xxx+xxx/..xxx../.x.x.x./x..x..x',
    'anubis':     '..xxx../.x...x./.x...x./..xxx../...x.../xxxxxxx/...x.../...x...',
    'sobek':      '.....##/...xx.x/xxxxxxx/.#.#.#./......./.x.x.x./.xxxxx.',
    'sekhmet':    '..x.x../x.x.x.x/x..#..x/..xxx../.xx+xx./.xxxxx./..x.x..',
    'set':        '...x..x/...x..x/.xxxxxx/xx..#x./x..xx../....x../....xx.',
    'ra':         '..#x#../x.xxx.x/xx#x#xx/xxx#xxx/.xxxxx./..#x#../...x...',
    'ares':       '..xxx../.x+x+x./xxxxxxx/x..x..x/x#.x.#x/xx...xx/.x...x.',
    'athena':     'x.....x/.xxxxx./xx.#.xx/x.x+x.x/xxx.xxx/.xx.xx./..xxx..',
    'poseidon':   '...x.../x..x..x/x..x..x/x..x..x/.xxxxx./...x.../...x...',
    'hades':      '...x.../x..x..x/xx.x.xx/.xxxx#./.#...#./.xxxxx./...x...',
    'zeus':       '..x..xx/.x..xx./x..xx../..xxx../.xx...x/xx...x./x...x..'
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
    e,t,shine=STYLE[g]
    design=INTAGLIO[k]
    size=len(design.split('/'))
    assert all(len(row)==7 for row in design.split('/')),k
    s.tile(design,9,17-size,{i:'ink0' for i in '#x+'},2)
    s.tile(design,9,16-size,{'#':shine+'3','x':shine+'5','+':'snow6'},2)
    return s.finish()
