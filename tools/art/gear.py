"""Wearable equipment seen in the inventory. Use the same materials on the player."""
from .sprites import Sprite, group

# cuirass, trim, padding, secondary material, enamel
DYES = {
    'norse':    ('steel','gilt','hide','snow','storm'),
    'slavic':   ('pine','bronze','linen','bark','leaf'),
    'japanese': ('wine','gilt','indigo','pitch','scarlet'),
    'egyptian': ('linen','gilt','ghost','pearl','jade'),
    'greek':    ('bronze','gilt','wine','snow','verdigris'),
}

def keys(k):
    return ' '.join(n+'_'+k for n in DYES)

def reflect(pts,right):
    return tuple(31-t if right and i%2==0 else t for i,t in enumerate(pts))

def feathers(s,x,y,t='steel'):
    for right in (False,True):
        for j in range(3):
            i=j*3;v=j*2
            s.poly(t+'1',*reflect((x+7,y+i+2,x+7,y+i+7,x+v+2,y+i+5,x+v,y+i-1),right))
            s.poly(t+('3' if right else '4'),*reflect((x+7,y+i+2,x+6,y+i+5,x+v+2,y+i+3,x+v,y+i-1),right))
            s.line(t+('5' if right else '6'),*reflect((x+v,y+i-1,x+v+3,y+i+1,x+6,y+i+2),right))

def dome(s,t,x=6,y=6):
    s.round(t+'1',x,y,31-x,y+18)
    s.round(t+'3',x,y,28-x,y+14)
    s.poly(t+'4',x+2,y+7,x+3,y+4,13,y+1,17,y+1,11,y+8)
    s.line(t+'6',x+1,y+6,x+4,y+2,13,y+1)
    s.line(t+'2',18,y+1,21,y+5,22,y+9,w=2)

@group(keys('helmet'))
def helmet(k):
    s=Sprite()
    n=k.split('_')[0]
    if n=='norse':
        dome(s,'steel',5,4)
        s.box('iron0',5,13,26,23)
        for right in (False,True):
            s.poly('steel2',*reflect((5,15,12,17,12,23,9,28,5,26),right))
            s.line('steel4',*reflect((6,16,6,25,9,26,11,22),right))
            s.line('ice4',*reflect((10,20,10,23,8,25),right))
        s.box('gilt1',5,12,26,16)
        s.line('gilt5',6,13,25,13)
        s.line('gilt3',6,14,25,14)
        s.poly('steel1',13,17,13,5,15,3,18,5,18,17,16,24,15,24)
        s.line('steel5',14,5,14,18,15,22)
        s.line('steel3',16,5,16,21,w=2)
        s.gem(16,12,5,'ice')
        feathers(s,1,6,'snow')
        s.xy('gilt5',8,16,23,16)
    elif n=='slavic':
        s.poly('pine1',5,13,13,7,15,2,17,2,19,7,26,13,26,25,20,29,9,29,5,24)
        s.poly('pine3',6,14,13,8,14,7,15,9,12,13,12,16,7,23)
        s.poly('pine4',6,14,12,9,9,14)
        s.line('bronze2',14,5,14,13,18,13,18,6,w=2)
        s.line('bronze5',15,3,15,13,17,13)
        s.gem(16,5,3,'leaf','bronze')
        s.box('ink1',10,14,21,24)
        s.line('linen4',7,18,7,23,12,27,19,26,24,22,24,16,w=3)
        s.line('linen6',7,17,7,22,12,26,18,25)
        s.line('wine3',6,21,9,23,8,25,14,26,15,28,17,26,20,27,24,23)
        s.line('fur2',4,17,8,13,15,12,22,13,27,17,w=6)
        for x,y in ((3,15),(6,13),(9,12),(12,11),(18,11),(21,12),(24,13),(26,15)):
            s.line('fur4',x,y+3,x+1,y,x+2,y,w=2);s.xy('fur6',x+1,y,x,y+1)
        s.gem(16,13,5,'jade','bronze')
    elif n=='japanese':
        dome(s,'pitch',6,5)
        for x in (11,15,19):s.line('wine4',x,6,x,11,w=2)
        s.box('ink1',6,13,25,24)
        for right in (False,True):
            for i in range(2,-1,-1):
                y=15+i*4
                s.poly('wine1',*reflect((6-i,y,11,y,11,y+5,2,y+5),right))
                s.line('wine4',*reflect((6-i,y,11,y,11,y+3,4-i,y+3),right))
                s.line('wine3',*reflect((5-i,y+1,10,y+1),right),w=2)
                s.xy('gilt5',*reflect((6,y+1,9,y+1),right))
            s.line('gilt3',*reflect((14,14,6,11,2,4,4,11,11,16),right),w=2)
            s.line('gilt6',*reflect((2,4,6,10,14,13),right))
        s.poly('wine2',5,14,11,13,16,14,21,13,26,14,23,17,18,16,16,19,12,16,6,17)
        s.line('scarlet5',6,14,14,15,16,17,18,15,25,14)
        s.rim(16,12,4,'gilt','scarlet3')
        s.xy('sun6',15,11,16,11,15,12)
        s.poly('scarlet2',10,21,13,19,16,21,19,19,21,21,20,26,16,29,12,26)
        s.line('scarlet4',10,22,14,21,16,22,19,21,21,22)
        s.line('pitch0',13,24,18,24,w=2);s.xy('bone6',13,23,13,24,18,23,18,24)
    elif n=='egyptian':
        s.poly('gilt2',2,14,6,6,11,5,20,5,25,6,29,14,25,21,27,29,20,29,18,23,12,23,11,29,4,29,6,21)
        for i in range(3):
            s.line('ghost2',6-i*2,7+3*i,25+i*2,7+3*i,w=2)
            s.line('ghost4',6-i*2,7+3*i,12,7+3*i)
            s.line('sun4',5-i*2,9+3*i,24+i*2,9+3*i)
        for i in range(4):
            y=17+i*3
            x=[4,6,5,5][i]
            s.line('ghost2',x,y,31-x,y,w=2)
            s.line('ghost3',x,y,10,y)
            s.line('gilt5',x,y+2,12,y+2)
        s.box('ocean0',10,14,21,24)
        s.line('gilt4',10,20,10,13,21,13,21,20,w=2)
        s.poly('gilt3',14,13,11,7,13,3,18,2,20,6,17,13)
        s.line('sun6',14,11,12,7,14,3,18,3)
        s.gem(16,7,4,'jade')
        s.line('sun4',15,8,15,13)
        s.line('gilt2',15,23,16,27,17,28,w=3)
        s.xy('sun5',15,23,16,25,17,27)
    else:
        s.poly('wine2',3,10,5,4,12,1,21,2,27,6,28,14,25,18,21,10,14,9,8,13)
        s.poly('scarlet4',3,9,5,4,12,1,19,2,25,5,23,9,15,6,9,8)
        s.line('scarlet6',4,7,6,4,12,2,18,2)
        for i in range(5):s.line('wine3',6+4*i,5 if i!=2 else 3,10+i*3,9)
        s.box('gilt2',12,6,18,10)
        dome(s,'bronze',5,8)
        s.box('ink1',5,16,24,24)
        s.poly('bronze3',4,16,8,13,22,13,26,17,25,24,19,29,17,28,17,21,21,19,21,17,16,19,13,25,11,25,10,19,6,17,7,20,9,21,9,27,6,25)
        s.poly('bronze5',4,16,8,12,16,12,13,16,12,23,10,17)
        s.line('gilt6',4,16,10,17,12,23)
        s.line('bronze6',13,16,17,15,23,15)
        s.line('bronze1',14,16,21,16,22,19,18,22,18,26)
        s.line('bronze5',17,22,17,28,21,25)
        s.line('verdigris3',25,17,23,21,24,21,22,24,w=2)
        s.xy('verdigris5',25,17,23,21)
    return s.finish()

def mail(s,x,y,t,h=4,w=5):
    for i in range(h):
        for j in range(w):
            a=x+3*j+i%2;b=y+3*i
            s.line(t+'1',a,b,a,b+1,a+1,b+2,a+2,b+1,a+2,b)
            s.xy(t+'4',a+1,b,a+1,b+1)
            if (i+j)%3==1:s.xy(t+'5',a+1,b)

def stitching(s,x,y,w,color='wine'):
    for a in range(x,x+w-2,4):
        s.line(color+'3',a,y+1,a+1,y,a+2,y+1,a+1,y+2,a,y+1)
        s.xy(color+'5',a+1,y)

def sun_collar(s):
    for i in range(10):
        y=9+i
        s.line(('gilt5','ghost3','ghost2','gilt4','jade3','jade2','gilt5','ghost2','gilt4','gilt1')[i],
               5,y-3,9,y+1,13,y+3,18,y+3,22,y+1,26,y-3)
    for x,y in ((7,9),(10,11),(13,13),(18,13),(21,11),(24,9)):
        d=1 if x<16 else -1
        s.line('sun4',x,y,x-2*d,y+4)
    s.gem(16,18,4,'jade')

def lamella(s,x,y,a,lit):
    s.box('wine1',x,y,a,y+4)
    s.box('scarlet3' if lit else 'wine2',x+1,y+1,a-1,y+3)
    s.line('scarlet5' if lit else 'wine4',x+1,y+1,a-1,y+1)
    for j in range(x+2,a,3):
        s.line('pitch0',j,y+2,j,y+3);s.xy('gilt5',j,y+2)

@group(keys('chestplate'))
def chest(k):
    s=Sprite()
    n=k.split('_')[0]
    t,r,p,q,g=DYES[n]
    s.poly(t+'1',3,6,9,4,12,8,19,8,22,4,28,6,30,14,24,16,24,25,19,28,12,28,7,25,7,16,1,14)
    s.poly(t+'3',5,6,9,4,12,9,20,9,23,5,26,6,22,17,20,26,12,26,8,24,9,17)
    s.poly(t+'4',6,7,9,5,11,10,16,11,11,17,8,15)
    s.line(t+'2',17,12,21,12,21,23,18,26,w=2)
    s.line(t+'5',9,16,12,17,16,16,21,17)
    for j in (20,23):s.line(t+'1',8,j-1,13,j,18,j,22,j-1)
    if n=='norse':
        mail(s,8,16,'iron',3,5)
        s.line('hide1',7,23,22,10,w=5);s.line('hide4',7,22,22,9,w=3)
        s.line('hide6',8,20,20,10)
        s.line('hide1',8,23,23,23,w=4);s.gem(15,23,3,'ice')
        for right in (False,True):
            s.poly('steel2',*reflect((2,7,8,5,10,10,7,16,1,14),right))
            s.line('steel4',*reflect((3,8,7,10,6,14,2,12),right),w=2)
            s.line('ice4',*reflect((3,11,6,12),right))
            for x,y in ((8,4),(5,5),(3,7),(9,8),(12,10)):
                s.poly('snow2',*reflect((x-2,y,x+2,y-1,x+2,y+3,x,y+5,x-2,y+3),right))
                s.line('snow5' if right else 'snow6',*reflect((x-2,y+2,x-1,y,x+2,y-1),right),w=2)
        s.gem(16,13,5,'ice')
    elif n=='slavic':
        s.line('linen5',5,6,10,8,14,14,15,20,w=5)
        s.line('wine3',6,5,11,9,15,13,15,19)
        s.xy('wine4',8,9,11,12,17,15,13,17)
        s.line('linen4',26,5,21,9,16,13,w=3)
        for right in (False,True):
            for i in (2,1,0):
                a=3-i;y=6+3*i
                s.poly('bark3',*reflect((a,y,a+4,y-2,a+6,y,a+5,y+5,a,y+3),right),edge='bark0')
                s.line('bronze4',*reflect((a,y,a+4,y-2,a+5,y),right))
                s.xy('linen6',*reflect((a+2,y+1),right))
        s.gem(16,13,4,'leaf','bronze')
        s.line('linen4',8,22,23,22,w=4);stitching(s,8,21,16)
        s.line('pine4',11,24,8,29,w=2)
        s.line('leaf5',10,24,9,27)
    elif n=='japanese':
        s.box('pitch1',7,10,24,25)
        for i in range(3):lamella(s,7,11+4*i,24,i<2)
        for right in (False,True):
            for i in (2,1,0):
                a=3-i;y=5+i*4
                lamella(s,31-a-7 if right else a,y,31-a if right else a+7,not right or not i)
            s.line('indigo2',*reflect((10,5,13,8,14,13),right),w=3)
            s.line('indigo5',*reflect((9,5,12,8,13,13),right))
        s.rim(16,12,4,'gilt','scarlet2')
        s.line('pitch1',8,24,23,24,w=4)
        s.line('indigo4',8,23,23,25);s.line('indigo5',8,25,23,23)
        s.gem(16,24,3,'scarlet')
    elif n=='egyptian':
        s.poly('pearl5',4,6,9,5,12,8,17,9,22,4,27,6,22,16,21,24,13,26,8,24,9,17)
        for y in (16,19,22):s.line('linen4',8,y+2,21,y)
        for x in (4,26):s.line('gilt4',x,8,x,14,w=4)
        sun_collar(s)
        s.line('gilt3',8,24,23,24,w=4)
        s.line('sun5',8,23,21,23)
        s.gem(16,24,3,'ghost')
    else:
        s.line('bronze5',10,20,14,21,16,20,21,20)
        s.line('bronze5',10,23,14,24,16,23,20,23)
        s.line('bronze1',16,13,16,25)
        for right in (False,True):
            s.line('gilt4',*reflect((6,6,11,9,14,10),right),w=3)
            s.line('gilt6',*reflect((7,6,11,8,14,9),right))
            s.line('wine3',*reflect((3,6,10,5,9,9,2,13),right),w=4)
            s.line('scarlet5',*reflect((3,6,8,4),right))
            s.rim(24 if right else 7,9,4,'bronze','jade2')
        s.line('wine2',9,24,23,24,w=3)
        s.line('gilt5',8,25,13,26,18,26,23,25)
        s.gem(16,11,3,'verdigris')
    return s.finish()

@group(keys('leggings'))
def leggings(k):
    s=Sprite()
    n=k.split('_')[0]
    t,r,p,q,g=DYES[n]
    fabric={'norse':'hide','slavic':'pine','japanese':'pitch','egyptian':'pearl','greek':'wine'}[n]
    for right in (False,True):
        x=17 if right else 5
        s.poly(fabric+'1',x,9,x+9,9,x+9,25,x+7,27,x,27)
        s.box(fabric+('2' if right else '3'),x+1,12,x+6,25)
        s.line(fabric+'4',x+2,15,x+2,24)
        s.line(r+'3',x,24,x+8,24)
        s.line(r+'5',x,24,x+3,24)
        if n=='norse':
            mail(s,x,11,'steel',3,3)
            s.poly('steel3',x,19,x+4,17,x+9,19,x+7,22,x+1,22)
            s.line('steel5',x,19,x+4,17,x+8,18)
            s.line('storm4',x+3,20,x+4,19,x+5,20)
        elif n=='slavic':
            s.box('linen4',x,15,x+9,20)
            s.line('linen6',x,15,x+8,15)
            stitching(s,x+1,17,8)
            s.line('bark3',*reflect((6,11,3,16,6,17),right),w=4)
            s.line('bronze5',*reflect((6,11,4,16),right))
        elif n=='japanese':
            for j in (0,1,2):lamella(s,x+(-j if not right else 0),9+4*j,x+9+(j if right else 0),not right)
        elif n=='egyptian':
            for i in range(3):
                a=x+3*i
                s.line('linen3',a,12,a,23);s.line('linen6',a+1,13,a+1,23)
            s.line('ghost2',x,22,x+8,22,w=2)
        else:
            for i in range(3):
                a=x+3*i
                s.line('bronze1',a,10,a+1,20,w=3)
                s.line('bronze4',a,10,a+1,19)
                s.xy('gilt6',a,12,a+1,18)
            s.line('wine4',x,21,x+8,21,w=2)
    s.box(p+'1',5,4,26,12)
    s.box(p+'3',5,5,26,10)
    s.line(r+'5',5,4,26,4)
    s.line(r+'3',5,10,26,10)
    for x in (7,10,21,24):s.xy(r+'6',x,7)
    if n=='egyptian':
        s.poly('ghost2',11,9,20,9,19,19,16,23,12,19)
        s.line('gilt4',11,10,12,18,16,23,19,19,20,10)
        s.line('sun5',15,11,15,20)
    if n=='slavic':
        s.line('wine3',15,10,15,17,12,22,w=3);s.line('wine5',14,11,14,17,12,21)
    s.gem(16,8,5,g,r)
    return s.finish()

@group(keys('boots'))
def boots(k):
    s=Sprite()
    n=k.split('_')[0]
    t,r,p,q,g=DYES[n]
    if n=='greek': p='hide'
    if n=='egyptian':p='linen'
    for i in (0,1):
        a,b=((12,4),(1,8))[i]
        def line(col,*points,w=1):
            s.line(col,*[v+(b if j%2 else a) for j,v in enumerate(points)],w=w)
        s.poly(p+'1',a+6,b+1,a+16,b+1,a+15,b+20,a,b+20,a,b+16,a+6,b+12)
        s.box(p+'3',a+7,b+2,a+13,b+17)
        line(p+'4',1,16,7,12,8,5,w=2)
        line('ink0',0,20,15,20,w=2)
        line(r+'3',0,18,11,18,14,17)
        if n=='norse':
            line('steel3',1,16,5,14,8,17,w=3)
            line('steel5',0,16,5,14)
            line('steel2',6,11,14,11,w=3)
            for x in (6,9,12,15):
                line('snow3',x,1,x,5,w=3);line('snow6',x-1,4,x,1,x+1,1)
            line('storm4',8,10,11,10)
        elif n=='slavic':
            line('pine3',7,1,7,11,14,13,16,1,w=3)
            line('pine5',6,1,6,8);line('linen5',5,3,16,3,w=5)
            stitching(s,a+5,b+2,12)
            line('bark2',1,17,6,14,11,17,w=3)
            line('bark5',0,16,6,13)
            line('pine4',6,11,12,14,w=2)
        elif n=='japanese':
            for j in range(3):lamella(s,a+5,b+4*j,a+17,i)
            line('pitch2',1,16,6,14,12,15,w=3)
            line('indigo4',7,13,11,17,w=2)
            line('indigo5',10,13,13,16)
        elif n=='egyptian':
            for j in range(3):
                y=4*j
                line('gilt4',6,y,16,y,w=2);line('sun6',6,y,9,y)
                line('ghost3',7,y+2,15,y+2,w=2)
            line('linen6',7,11,15,15,w=2)
            line('gilt3',1,16,5,13,8,17,w=3)
            s.gem(a+9,b+7,3,'jade')
        else:
            line('bronze2',7,1,7,12,11,10,15,12,15,1,w=4)
            line('bronze4',8,3,8,11,11,9,14,9,14,4,w=3)
            line('bronze6',6,11,7,2,13,2)
            line('wine3',8,13,5,17,w=2)
            line('wine4',4,13,8,17,w=2)
            line('verdigris4',11,4,10,7,12,6)
    return s.finish()

# Folded storm steel, oak scales, laced lamellae, a winged collar and a
# round laurel boss. The outline also distinguishes them at 16 pixels.
PLATE_INLAYS = {
    'norse': (2, 3, {
        'A':'gilt2', 'B':'gilt4', 'C':'gilt6', 'D':'ice1', 'E':'ice6',
        'F':'steel0', 'G':'steel1', 'H':'steel2', 'I':'steel3', 'J':'steel4',
        'K':'steel5', 'L':'steel6', 'M':'storm0', 'N':'storm1', 'P':'storm2',
        'Q':'storm3', 'R':'storm4', 'S':'storm5', 'T':'storm6',
    }, (
        '...S............LK..........',
        '...S..........LLKKINK.......',
        '...S........LLKKINRNIKK.....',
        '.RRTTR....LLKKINRTNIIJJJ....',
        '...S...CCFKKINRTTRNIIIJJ....',
        '...S..LBBAINRTSRRNIIIJJJJ...',
        '...S.LKFFFNTSSRRRNNRRRRNJF..',
        '....JLIIIRSSDRRRRRRRTRNJJJ..',
        '....LIIISSDRRRRRRRTTNJJKKGF.',
        '...LKISSDRRRPRRRETCCFKKIIHH.',
        '..JKITRRRRPPNNEERRBBAIIHHHH.',
        '..HJRRRNNPMMNERRJKFFFHHHHHJF',
        '..FNNNIMMMMMERRKKIIHHHHHJFFF',
        '..LFHLLMMMJJRKKIIHHHHHIFFFF.',
        '.JKFIHGLMLLKKIIHHHHHIFFFFH..',
        '.HJJFIHHGGGGGHHHHHIFFFFHHSF.',
        '.FHLFFIKHHHHHHHHIFFFFHHJFSF.',
        '.LFHLFFIIIKHHHIFFFFHHIFQQTQQ',
        'JKFIHFFFFFIIIFFFFHHIFFFFHS..',
        'HJJFIHHFFFFFFFFHHIFFFFHHJS..',
        'FHLFFIKHHHHFFHHIFFFFHHJFFF..',
        '.FHLFFIIIKHHHIFFFFHHIFFFF...',
        '.FIHFFFFFIIIFFFFHHIFFFF.....',
        '..FIHHFFFFFFFFHHIFFFF.......',
        '..FFIKHHHHFFHHIFFFF.........',
        '...FFIIIKHHHIFFFF...........',
        '...FFFFFFFFFFFF.............',
        '............................',
        '.........FF.................',
    )),
    'slavic': (2, 2, {
        'A':'bark1', 'B':'bark2', 'C':'bark3', 'D':'bark6', 'E':'bronze1',
        'F':'bronze4', 'G':'bronze5', 'H':'bronze6', 'I':'hide0', 'J':'jade4',
        'K':'jade6', 'L':'leaf3', 'M':'leaf4', 'N':'leaf5', 'P':'leaf6',
        'Q':'pine1', 'R':'pine4', 'S':'wine3', 'T':'wine5',
    }, (
        '................HHE.........',
        '..............HHFFHHFE......',
        '............HHFFRRRFHHFE....',
        '..........FHFFRRRRRQQFFE....',
        '.........GEFRNRRRRRQQFFE....',
        '.......GGCEFFRNRRRRQQFF.....',
        '....GNGDCAFEFRRNLRPQQFE.....',
        '..GGCNCDCAFEFFRRNPRQFFEEE...',
        'GGDMMPMMCAFEEFQRNPRQFFFFFFFE',
        'FCDCANCDCEEFFFQRPLRRRRNRQFFE',
        'FCDCANCDEFFQRRRRPLRRNNRQFFFE',
        'FCDCAFCDEFFQRNRRRNNNRRQQFFEE',
        'FCDCAFCCEEFFRRNRRNRRQQQFFFE.',
        'FCDCAFCBCEFFQQRNNNRQQQFFFEE.',
        'FCCDCACFBEFFFFFQRNNRRFFEEEE.',
        'FCBCCCACFEEEFFFMRNLNNNQFEE..',
        'ACFBCCCACFEGEEFQMNLRMQQFFE..',
        '.AIIBCCCEEGGGEFQMNMMRQQIIEE.',
        '..ITIIEEGGGQGGGEQMLRIIIIIE..',
        '...STTEGGQQQQGGGENIIITTSIE..',
        '...ISSGGQJKKQQGGEIITTSSIE...',
        '...IIIGGQJJJQGGGETTSSIIIE...',
        '...IIIEGQQQQQGGETSSIIIIE....',
        '....IIEGGGQQGGGESIIIIEE.....',
        '....IIEEGGGGGGEIIIIIEE......',
        '.....IIEEEGGEEIIIIEE........',
        '.......IIEEEEIII............',
        '.........IIEI...............',
    )),
    'japanese': (2, 2, {
        'A':'gilt2', 'B':'gilt3', 'C':'gilt4', 'D':'gilt5', 'E':'gilt6',
        'F':'indigo4', 'G':'indigo6', 'H':'pitch1', 'I':'scarlet4', 'J':'scarlet5',
        'K':'scarlet6', 'L':'sun6', 'M':'wine0', 'N':'wine1', 'P':'wine2',
    }, (
        '.............E..........HH..',
        '.EEHH.......ECE......HHEEH..',
        'PBBEEEEHHHHECJCE.HHHEEEBBH..',
        'PHHBBBBEENECLLJCNEEEHBBHHH..',
        'KKCHHHHBNECCLLJCCNBBBHHHIP..',
        'IIADDAINECCJLLJJCCNHHDDAPH..',
        'PIMGMIJJNCCCJJJCCNJIMGMIPH..',
        'MIMFMIKKANCCCJCCNAIIMFMPDH..',
        'PDMFMIIIMGNNCCCNMIIIMFMDMHP.',
        'MMMMFPIIMFMINCNFMIIPMMFMHHP.',
        '.PMMGDDDMFMDDNMFMDDDMMGHIIP.',
        '.KMMFMMMMMFMMMMMFMMMMMFJJIP.',
        '.IMADDAHMMGHHHMMGHHHMADDAPH.',
        '.PIMGMIJMMFJJJMMFJJJIMGMIPH.',
        '.MIMFMIKMADDAKMADDAIIMFMPDH.',
        '.PDMFMIIIMGMIIIMGMIIIMFMDMHP',
        '.MMMMFPIIMFMIIIMFMIIPMMFMHHP',
        '..PMMGDDDMFMDDDMFMDDDMMGHIIP',
        '..KMMFMMMMMFMMMMMFMMMMMFJJIP',
        '..IMDEDJHMMGHHHMMGHHHMDEDIPH',
        '..PIIIIIJMMFJJJMMFJJJIIIIIPH',
        '..MIIIIIKMDEDKKMDEDIIIIIIPDH',
        '..PCDIIIIIIIIIIIIIIIICIPDDMH',
        '..MCPDDPIIIIIIIIIIIIICDDMMHH',
        '...LEEEDDDDDDDDDDDDDDLEEEHH.',
        '...C.HHMMMMMMMMMMMMMMCHHHH..',
        '...C...HHHHHHHHHHHHHHCHH....',
        '........HHHHHHHH............',
    )),
    'egyptian': (2, 4, {
        'A':'bronze1', 'B':'ember2', 'C':'ember4', 'D':'ghost3', 'E':'ghost5',
        'F':'gilt1', 'G':'gilt3', 'H':'gilt4', 'I':'gilt5', 'J':'gilt6',
        'K':'jade3', 'L':'jade6', 'M':'ocean1', 'N':'ocean4', 'P':'sun4',
        'Q':'sun5', 'R':'sun6', 'S':'verdigris2', 'T':'wine0',
    }, (
        '..........TIIIIII...........',
        'IJ.......TIIIIIIII........JI',
        'IIJJII...TIQRQQCBIT...IIJJII',
        'GIIIJJJITIIQRQQCBIITIJJJIIIG',
        'IMGGIIIJTIICCCCCBIITJIIIGGMI',
        'GIDDGGGGTIICCCCCBIITGGGGDDMI',
        'GIMEEDMMTIIBBBBBBITGMMDEEMIG',
        'GIIMHEEFTTIIIIIIIITHDEEHDMIG',
        'AGIMDHDFRTTIIIIIITHHFDHDMIGA',
        '.GIHHHJFRHTTTIITTMHHFJHHHIG.',
        '.GGIMHHFRHMTTTTTMMHHFHHMIGG.',
        '.AGGIMHFRHMKKKKKKMHHFHMMGGA.',
        '..AAGMNFRHMKKKKKKMHHFNMGAA..',
        '....AGQFFRMPRRPPPMHHFQGA....',
        '....AGGQFRHMLKKKSMHFQGGA....',
        '....AGGMFRHMKLKKSHHFMMGA....',
        '....AGGMFRHMKLKSMHHFMGGA....',
        '....AGGGFRHMKLKSMHHFGGGA....',
        '.....AAJFRHMMKKKMHHFJAA.....',
        '.......AFHRHMKKMMHHFG.......',
        '....J...FFHRMMMMHHFGA.......',
        '....J...AFFRHMHHHFGA........',
        '..IIRII..AFHRHHHFFA.........',
        '....J......FHRHFF...........',
        '....J........HFF............',
        '..............F.............',
    )),
    'greek': (2, 2, {
        'A':'bronze1', 'B':'bronze2', 'C':'bronze3', 'D':'bronze4', 'E':'bronze5',
        'F':'bronze6', 'G':'gilt4', 'H':'gilt5', 'I':'gilt6', 'J':'jade6',
        'K':'sun5', 'L':'sun6', 'M':'verdigris1', 'N':'verdigris2', 'P':'verdigris4',
        'Q':'verdigris5', 'R':'verdigris6', 'S':'wine1', 'T':'wine3',
    }, (
        '............DIID............',
        '..........DIIEEIIIID..K.....',
        '........DIIEEEEEEEEIIDK.....',
        '......DIIEEEAAAAAEEEIILLII..',
        '....DIIEEAAAIIIIEAAAEEKDD...',
        '...ADIEEAIIICCEEIIIEABKBDA..',
        '...DIEEIMMNNEENQNMMFBAABBDA.',
        '..ADIFINJMMMENMMQJMBFBBABBDA',
        '.ADICAIMPJPMEQQJJQMCCCCSCBBA',
        '.ADCAIEMPPJMNMJQQMNNNCCHFSBS',
        'ADIIIGAEPPJPQJQQQMPMMMMHFSSS',
        'ADEGGGAEMPPPHQQQMPMJJMMHFTTS',
        'AEEGGGAEEMPPHQMNMJJPPMSHFTTS',
        'AEBAAAAEEMMMMHPPPPPPMMSHFTTS',
        'ADEBBEFFFBMMPHPPPPPMMNSHFTTS',
        'ADDEEIBBBMPRMMHHPMMMMMSFTTSS',
        '.AADFBEEEMMPRRPMHHMMMMHFTTSS',
        '...ADFBEEEMPPPRPMMHHHNHFTTS.',
        '...AAFBEEEMMPPPPMMMMMHFTTSS.',
        '...SADFBEEEMMMPPPMMDNHFTSSS.',
        '....ADFBEEEDAMMMCCBDSHTSSS..',
        '....ASDFBBDCCAACCBBSHSSSS.A.',
        '....AASSFFBBCCCBBAAHSSS.....',
        '.....ADHSSFCBBBSSBSSSSA.....',
        '.....AADHHSSSSSBHHDAAAA.....',
        '......AAADHHDDHHDAAAA.......',
        '........AAADHHAAAAASS.......',
        '..........AAAAAA............',
    )),
}

@group(' '.join('charged_plate_'+n for n in DYES))
def plate(k):
    x,y,palette,rows=PLATE_INLAYS[k.split('_')[-1]]
    s=Sprite()
    s.tile('/'.join(rows),x,y,palette)
    return s.finish()
