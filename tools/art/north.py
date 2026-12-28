"""The northern school. Build each character around a different action line."""
from .geometry import Body
from .armory import sides, stamp, mjolnir, rivet
from .pigments import emblem, color

def thor():
    m=Body('thor',48)
    b=m.box
    C=m.bone('chest',(0,18,0),'root',(5,7,-4))
    H=m.bone('head',(0,36,2.1),C,(-8,-9,4))
    # Planted feet with an open, staggered stance and overlapping iron greaves.
    for s,side in sides():
        x=4.4*s
        leg=m.bone(side+'_leg',(x,17,0),'root',(-s*12,6*s,s*10))
        knee=m.bone(side+'_knee',(x,9.7,.6),leg,(7,0,-s*6))
        b(leg,(x,13.8,0),(6.1,8.5,6.6),'ocean',bottom=.83)
        b(leg,(x,11,0),(6,2.6,6),'umber',style='leather')
        b(knee,(x,6.2,.25),(5.4,8.4,6.1),'hide',bottom=.84)
        b(knee,(x,6.2,2.75),(4.1,5,1.9),'iron',bottom=.83,style='rim')
        b(knee,(x,8.7,.3),(6.1,2.3,6.8),'pitch')
        b(knee,(x,9.6,3.3),(4.83,4.2,1.9),'steel',bottom=.75,
          painted=stamp('x.....x/.x...x./..x.x../...x...'))
        b(knee,(x,8.15,3.9),(3.1,1.3,1.26),'gilt',bottom=.67)
        b(knee,(x,3.1,.4),(5.7,1.6,6.7),'bronze')
        ankle=(x,2.1,.15)
        m.sole(knee,ankle,(0,2.1,1.05),(6.55,3.91,9),'pitch',yaw=10*s,top=.89)
        m.sole(knee,ankle,(0,.56,1.03),(6.74,1.13,9.2),'ink',yaw=10*s)
        m.sole(knee,ankle,(0,2.1,4.01),(6.4,2.53,3.65),'iron',yaw=10*s,top=.9)
    b('root',(0,17.4,0),(12,5,8),'ink')
    # Red split tunic below a broad waist, separate tails behind the knees.
    for s,side in sides():
        b('root',(s*5.99,15.8,0),(4.45,7.1,8.23),'ocean',(2,0,s*13),bottom=(1,1.12))
        b('root',(s*6.58,13,0),(4.68,1.2,9.3),'copper',(2,0,s*13))
        b('root',(s*3.1,15.9,4.5),(6,7.1,1.1),'hide',(-9,0,s*10),bottom=(.89,1),style='leather')
    b('root',(-1,13.8,5.25),(5.4,10.6,.88),'wine',(-10,0,-8),bottom=(.86,1),
      painted=stamp('x......x/x......x/x......x/x..xx..x/x.x..x.x/xx.##.xx/x...#..x/x.+..+.x/x..++..x/xx....xx/.xxxxxx.',center=(.5,.62)))
    b('root',(-1.85,9,6.16),(4.86,1,.95),'bronze',(-10,0,-8))
    # Taper the trunk but keep planar, readable forms for the cloth, belts and straps.
    b(C,(0,26,0),(16,15,10.5),'ocean',bottom=(.7,.78),style='woven')
    b(C,(0,31,.05),(18.1,8.9,11.44),'iron',bottom=(.85,.89),style='panel')
    for s,_ in sides():
        b(C,(4.45*s,29,5.2),(7.7,7.2,1.65),'pitch',(6,9*s,0),bottom=(.88,.8),style='rivet')
        b(C,(5.22*s,30.2,5.9),(2.8,12.5,1.14),'umber',(7,0,-s*26),style='leather')
        for h in (24.4,26.8):
            b(C,(s*4.28,h,5.01),(5.75,1.95,1.3),'iron',(4,s*8,-s*7))
    b(C,(0,21,0),(14.6,4.6,10.58),'hide',style='leather')
    for h in (19.15,22.78):b(C,(0,h,.02),(14.9,.66,10.79),'bronze')
    b(C,(0,21,5.57),(6.23,4.83,1.24),'gilt',style='rim')
    b(C,(0,21,6.28),(4.8,3.42,.61),'pitch',painted=stamp('xo....ox/.xo..ox./..x..x../.ox..xo./ox....xo'))
    b(C,(0,21,6.81),(1.22,2.33,.75),'bronze')
    # Back silhouette, pelts over a burgundy travelling cloak.
    cape=m.bone('cloak',(0,34,-4.8),C,(13,0,2))
    b(cape,(.86,23,-4.9),(18.1,24.4,1.65),'wine',top=(.82,1),bottom=(1.15,1),style='sash')
    for i in range(-2,3):
        length=19+[1,5,7,4,0][i+2]
        x=i*4.25+.8
        b(cape,(x,34-length/2,-5.7),(4.62,length,1.1),'wine',(3,5*i,i*3),bottom=(1.1,1),v=1 if i%2 else 0)
        b(cape,(x+i*.63,34-length+.85,-6.25),(5,1.5,1.34),'bronze',(3,5*i,i*3))
    b(C,(0,35,-1),(20.5,4.8,12),'wolf',style='pelt')
    for s,side in sides():
        for i in range(3):
            b(C,(s*(6+i*1.65),34.45+.76*i,2.1-i*2.6),(5,5.5,4.5),'fur',
              (21,0,-s*(20+i*11)),bottom=(.58,.65),style='pelt',v=i%2)
        b(C,(s*5.35,34.38,4.85),(5.6,4.5,4.76),'wolf',(0,0,-s*22),bottom=.8,style='pelt',v=1)
    # Right hand carries the weight. The off arm is bent and protected by a ram's head.
    for s,side in sides():
        x=s*11.2
        hand=s<0
        arm=m.bone(side+'_arm',(x,33,0),C,((4 if hand else -9),s*11,s*(28 if hand else 23)))
        elbow=m.bone(side+'_elbow',(x,25,0),arm,((-46 if hand else -43),-s*14,-s*7))
        b(arm,(x,29.3,0),(6.35,9.35,7.08),'skin',bottom=.86,style='skin')
        b(arm,(x,31,0),(7.2,2.35,7.7),'hide',style='leather')
        b(arm,(x,27.3,.24),(6.2,1.43,6.91),'gilt')
        b(arm,(x,26,0),(5.82,1.01,6.22),'pitch')
        b(elbow,(x,21.32,.09),(6.26,8.38,6.9),'iron',top=1.13,bottom=.9,style='armor',
          painted=stamp('....o..../...o*o.../..o*!*o../.o**!**o./..o*!*o../...o*o.../....o....'))
        for h,w,mat in [(24.6,7.81,'steel'),(23.4,7.33,'gilt'),(18.9,6.48,'gilt'),(17.7,6.8,'pitch')]:
            b(elbow,(x,h,0),(w,1.19,w+.38),mat)
        b(elbow,(x,15.1,.27),(5.35,5.38,5.81),'umber',style='leather')
        b(elbow,(x+.06*s,15.73,2.29),(5.42,3.32,2.36),'hide',bottom=.87,style='leather')
        b(elbow,(x-2.37*s,15.39,.9),(1.72,3.64,3.28),'hide',(-25,0,s*10))
        for i in range(3):
            b(elbow,(x+s*(1.9-i*1.58),14.9,3.12),(1.46,2.59,1.37),'bronze',(-12,0,0),bottom=.84)
        if hand:
            b(arm,(x,33.48,.14),(9.19,5.91,9.88),'pitch',top=.8,style='rivet')
            b(arm,(x,34.65,.18),(8.44,4.64,9.6),'iron',top=.72,style='panel')
            b(arm,(x,31.31,.04),(9.27,1.25,10.08),'copper')
            b(arm,(x,33.62,5.1),(4.43,4.21,.93),'iron',painted=stamp('...**../..*!.../.*!.../.*!!**./...!*../..**.../.*.....'))
            # The head sits nine author units below the pivot.
            wp=m.bone('hammer',(x,15.25,1.5),elbow,(7,2,2))
            mjolnir(m,wp,(x,12.41,1.5),1.12)
        else:
            b(arm,(x,34,-.35),(10.7,7.5,10.8),'iron',top=.8,style='rivet')
            b(arm,(x,31,-.23),(11.3,1.8,11.23),'gilt',bottom=.91)
            b(arm,(x,35.42,-.22),(9.65,5.3,10.7),'fur',top=.81,style='pelt',v=1)
            b(arm,(x,34.18,5.24),(6.48,5.58,3.69),'bone',bottom=.64,
              painted=stamp('......../o......o/###..###/#**##**#/.#s##s#./..o..o..'))
            b(arm,(x,31.54,6.11),(2.95,3.8,2.03),'bone',bottom=.71)
            for r in (-1,1):
                m.link(arm,[(x+r*2,35.2,4.8,2.2,2.2),(x+4.4*r,37,5.36,2.22,2.35),
                    (x+5.86*r,35,6.26,1.67,1.72),(x+4.9*r,33,7.44,.55,.72)],'bronze')
    # A squared face in shadow beneath a copper brow. The eyes are painted pixels.
    face=emblem('dddddddddddddd/dddddddddddddd/bddddddddddddb/bbbbddddddbbbb/kkkkbddddbkkkk/ktttkbbbkttttk/'
           'k*!*kkkkkk*!*k/s**sbsbbbs**ss/ssbssabbaassss/saasaaabbaasas/aaaasabbasaaaa/bbbbbbbbbbbbbb',
           {'d':('rust',1),'b':('skin',1),'k':('ink',0),'t':('storm',1),'*':('storm',4),'!':('storm',6),
            's':('skin',3),'a':('skin',4)})
    b(H,(0,40.86,3.23),(8.94,8.65,8.53),'skin',style='skin',painted=face)
    b(H,(0,40.18,7.83),(1.54,2.29,1.34),'skin',top=.73,style='skin',v=1)
    b(H,(0,42.71,.12),(10.48,9.49,7.97),'rust',top=.89,style='hair',v=-1)
    # Windswept mane and two plaited tresses. Golden rings break up the warm mass.
    b(H,(0,45.68,3.52),(10.45,4.1,9.14),'rust',(-10,0,0),top=(.78,.82))
    b(H,(-1.36,47.41,1.21),(4.7,3.54,8.82),'rust',(-22,7,0),top=.67,v=1)
    for i in range(3):
        b(H,(-3.52+i*3.71,46.6,4.01-i*.72),(2.72,3.22,8.72),'rust',(-10-i*7,-i*6,-12),top=.52,v=1 if i==0 else 0)
    b(H,(0,44.22,3.54),(10.71,2.08,9.26),'pitch')
    b(H,(0,44.68,3.68),(10.87,.71,9.19),'gilt')
    rivet(m,H,(0,44.59,8.3),2.46,'gilt','ice')
    b(H,(0,36.16,6.94),(8.05,6.39,4.05),'rust',(-7,0,0),bottom=(.7,.8))
    for s,side in sides():
        b(H,(s*2.27,42.35,7.81),(3.84,.85,1.13),'rust',(2,0,s*15),v=-1)
        b(H,(s*4.49,40.69,5.63),(2.03,7.07,3.78),'rust',(-8,0,s*7),bottom=(.67,.9))
        b(H,(s*5.11,41.28,1.9),(2.41,8.38,6.45),'rust',(22,0,-s*7),bottom=(.81,.65))
        b(H,(s*3.67,38,-1.15),(3.14,10.43,3.68),'rust',(22,0,s*8),bottom=.63)
        b(H,(s*2.08,38.39,8.76),(4.35,1.81,2.73),'rust',(-11,0,-s*24),v=1)
        b(H,(s*2.08,34.83,8.27),(3.23,6.62,3.33),'rust',(-10,0,-s*4),bottom=(.74,.81))
        for i in range(3):
            b(H,(s*(1.9+.3*(i%2)),36.94-i*1.72,9.66+i*.28),
              (2.68-i*.12,1.58,1.21),'rust',(-8,0,s*(32 if i%2 else -32)),bottom=.83,v=i%2)
        b(H,(s*1.83,31.72,8.8),(2.79,1.63,2.87),'gilt')
        b(H,(s*1.87,30.05,9.16),(2.38,2.53,2.8),'rust',(-12,0,s*6),bottom=.58)
    return m

from .details import arm,steps,fist,hair,face,links,rim,ribbon,wing,crest,feather,star
from math import sin,cos,pi,radians

def loki():
    m=Body('loki',48,1.8);b=m.box
    C=m.bone('chest',(0,20,0),'root',(14,-29,-7))
    H=m.bone('head',(0,35,0),C,(-12,33,1))
    for s,side in sides():
        steps(m,s,(s*2.35,20,0),10.85,(-30 if s>0 else 8,14*s,s*15,31 if s>0 else 9),
              4.25,'ink','umber','copper',lacing=True)
    b('root',(0,19.5,0),(9.63,6.27,6.71),'ink',top=.81)
    b(C,(0,27.1,0),(10.61,14.4,6.97),'pine',bottom=(.67,.85))
    # A scarf in a gale, its amber lining visible as the tip turns back.
    cloak=m.bone('cloak',(0,34.4,-3.14),C,(21,13,-13))
    b(cloak,(.45,25,-3.1),(14.7,18.9,1.22),'linen',(0,0,-1),bottom=(1.34,.83))
    b(cloak,(.45,25,-3.7),(15,19.7,1.21),'pine',bottom=(1.42,.9))
    for i,angle in enumerate((-33,-15,4,27)):
        ribbon(m,cloak,(-5+i*4.1,25,-4.75),14+i*1.83,6.51,'pine',angle,hem='bronze',twist=(i-1)*11)
    for s in (-1,1):
        m.link(cloak,[(s*4,33,-3,3,1.4),(s*10,30,-5.7,3.8,1.33),
                      (s*14.1,25,-9,3.42,1.09),(s*19,24,-12,.34,.58)],'pine')
    # Collar and triangular opening at the throat.
    b(C,(0,31,3.46),(6.4,7,.81),'umber',bottom=(.2,.9),style='leather')
    for s in (-1,1):
        m.beam(C,(s*.64,26.83,3.9),(s*4.02,34.26,3.28),1,1,'gilt')
        b(C,(s*5.4,34.87,.32),(5.27,7.44,7.76),'pine',(0,0,-s*44),bottom=(.69,.75))
        b(C,(s*5.65,35.18,.34),(4.92,7.3,8.1),'linen',(0,0,-s*44),bottom=(.63,.69))
        b(C,(s*6.66,34.13,.53),(3.36,8.5,8.13),'pine',(0,0,-s*44),bottom=.78)
    b(C,(0,34,2),(11,3,5.87),'wine',(0,0,9),style='sash')
    b(C,(.91,32.71,3.57),(9.7,2.4,3.4),'pine',(0,0,-7),style='sash')
    b(C,(-3.55,32.63,5.31),(3.86,3.86,.47),'pitch',(0,0,45))
    clasp=m.bone('true_pin',(-3.55,32.63,5.34),C)
    # The green diamond and its split gold setting pin both ends of the
    # scarf. A copy wears an empty socket even if shadows are disabled.
    rivet(m,clasp,(-3.55,32.63,5.83),4.17,'gilt','jade')
    for s in (-1,1):
        m.beam(clasp,(-3.55+s*2.7,32.57,6.53),(-3.55+s*.89,30.77,6.53),.53,.56,'jade')
    knot=m.bone('true_back',(0,30.42,-5.11),cloak)
    b(knot,(0,30.42,-5.11),(4.25,4.25,1.14),'gilt',(0,0,45))
    b(knot,(0,30.42,-5.86),(2.83,2.83,.77),'jade',(0,0,45))
    # Loaded cross-belt with a different token at each end.
    b(C,(0,21.21,0),(9.62,3.45,7.08),'hide',(0,0,13),style='leather')
    b(C,(0,21.15,3.65),(3.64,3.1,1.16),'bronze',(0,0,13),style='rivet')
    b(C,(-4.83,19.48,1),(3.28,4.87,4),'bark',(0,21,-4),style='leather')
    b(C,(-4.76,20.86,1.05),(3.65,2.01,4.3),'hide',(0,21,-4))
    rivet(m,C,(-4.55,20.32,3.29),1.31)
    for j in range(2):
        token=links(m,C,(3.36+j,21.23,3.43),3+j,1.17,'bronze',.22,.19)
        rivet(m,C,token,2.18,'gilt','jade' if j else 'ember')
    # Back-swept knife and the offered hand with a suspended false coin.
    a,e,w=arm(m,-1,C,(-6.02,32.16,.13),(7,6.1),(12,39,-45),(-25,22,-9),3.61,'pitch','umber','bronze')
    x,y,z=fist(m,e,w,3.42,'hide','copper')
    for B in (m.bone('knife',(x,y,z),e,(18,-28,-53)),m.bone('loosed',(0,8,0))):
        x,y,z=m.bones[B][1]
        b(B,(x,y-.35,z),(1.38,6.9,1.29),'pitch')
        b(B,(x,y-3.23,z),(5.68,1.03,1.6),'gilt')
        b(B,(x+.64,y-7.7,z),(2.68,8.34,.84),'steel',(0,0,8),bottom=(.49,.62),style='rim')
        b(B,(x+1.92,y-12.72,z),(1.34,3,.75),'jade',(0,0,29),bottom=(.13,.51))
        rivet(m,B,(x,y-3.24,z+.72),1.68,'bronze','jade')
    a,e,w=arm(m,1,C,(6.22,32,.43),(6.99,6.22),(-25,10,26),(-79,15,7),3.58,'pine','pitch','gilt')
    x,y,z=fist(m,e,w,3.3,'hide',s=1,open=True)
    coin=m.bone('coin',(x,y-.54,z+4.3),e,(0,18,0))
    b(coin,(x,y-.54,z+4.3),(4.36,4.36,1.26),'gilt',(71,7,23),
      painted=stamp('..###../.#***#./#*!!!*#/#*!*!*#/#*!!!*#/.#***#./..###..'))
    # The hood descends over one eye. A long copper-tipped hood knot reads in profile.
    face(m,H,(0,39.7,1.4),(8.2,8.68,7.76),'fair','rust','jade',style='wary',lip='wine')
    hair(m,H,(0,39.7,1.4),(8.25,8.7,7.98),'rust',10,curl=6)
    b(H,(0,41.72,-1.7),(11.3,11.02,9.3),'pine',top=.81)
    b(H,(0,44.91,1.8),(10.63,4.38,10.11),'pine',(-4,0,0),top=(.73,.8))
    b(H,(0,43.82,5.71),(8.69,2.08,3.31),'moss',(6,0,-13),top=(.87,.81))
    for s,side in sides():
        b(H,(s*4.63,40.39,3.38),(2.33,9.45,6.65),'pine',(5,0,s*13),bottom=(.76,.86))
        b(H,(s*4.04,43.48,6.75),(1.1,5.65,1.37),'bronze',(5,0,s*43))
    b(H,(2.43,40.49,5.51),(2.02,8.09,1.63),'rust',(-10,0,-12),bottom=.46)
    b(H,(2.72,37,6.04),(1.46,1.41,1.56),'gilt')
    # Gold fox ears bend back over the mantle, an orange scarf catches the turn.
    for s,side in sides():
        b(H,(s*4.77,46.6,1.35),(4.45,7.99,4.72),'pine',(29,0,-s*28),top=(.14,.28))
        b(H,(s*4.74,46.96,2.77),(2.81,6.17,2.35),'bronze',(29,0,-s*28),top=(.13,.14))
        b(H,(s*4.72,47.02,3.01),(1.99,5.64,2.73),'rust',(29,0,-s*28),top=(.15,.12))
    rivet(m,H,(.2,44.1,7.7),2.71,'gilt','jade')
    b(H,(-2.21,39.2,5.41),(1.87,.47,.23),'rust',(0,0,-18))
    b(H,(-4,39.66,6.1),(1.5,8.64,1.4),'rust',(0,0,7),bottom=(.67,.67))
    m.link(cloak,[(1,35,-4,1.77,3), (12,34,-8,2.74,1.6),(19,35,-8,2,1.45),(26,32,-10,.6,.87)],'scarlet')
    m.group('wanderer')
    from .changes import trickster
    trickster(m)
    return m

from .armory import hel_staff, oath_blade, gungnir

def hel():
    m=Body('hel',48,1.88)
    b=m.box
    C=m.bone('chest',(0,22,0),'root',(1,12,4))
    H=m.bone('head',(0,35,0),C,(-5,-16,-11))
    # A two-toned funeral train. Frost grows up the hem on the dead side.
    b('root',(0,12,-.7),(12.47,20.67,9.78),'ink',top=(.62,.75),bottom=(1.34,1.42))
    for j in range(10):
        a=j*36+18;r=radians(a);s=1 if a<180 else -1
        cloth='frost' if s<0 else 'violet'
        hem='ice' if s<0 else 'pearl'
        length=20 if j in (0,9) else 21+(j%3)*.52
        P=m.bone(('train_'+str(j)),(sin(r)*4.56,22,cos(r)*3.49),'root',(-15 if j in (0,9) else -19,a,0))
        q=tuple(m.bones[P][1])
        x,y,z=q
        b(P,(x,y-.5*length,z),(4.28,length,1.27),cloth,top=(.7,.7),bottom=(1.58,1),v=-1,
          painted=stamp('....o..../...o.o.../..o.o.o../.o..x..o./o..x.x..o/.ox...xo./..o.x.o../...oxo.../....o....',
                        hem,'storm',center=(.5,.75)))
        b(P,(x,y-length+.62,z+.14),(6.74,1.19,1.52),hem)
        if s<0:b(P,(x+1.49,y-length+1.9,z+.96),(1.83,6.52 if j%2 else 4.33,1.3),'ice',(0,0,-13),top=.15,bottom=.32)
    b(C,(0,28.66,0),(9.48,13.43,6.28),'ink',bottom=(.67,.88),style='woven')
    for s,side in sides():
        color='ice' if s<0 else 'pearl'
        b(C,(s*3.79,31.11,.12),(3.84,8.52,6.25),'frost' if s<0 else 'violet',
          (0,0,-s*18),bottom=(.66,.68),style='woven',v=-1)
        m.beam(C,(s*.3,23.36,3.05),(s*4.74,34.77,3.2),.86,1.12,color)
        for i in range(3):
            m.beam(C,(0,27.17+i*1.94,3.27),(s*(3.25+i*.51),28.32+i*1.86,3.49),.69,.75,color,top=.41)
        b(C,(s*5.82,34.57,0),(4.59,2.88,7.09),color,(0,0,s*13),top=(.64,.8))
        b(C,(s*5.82,33.41,0),(5,1.81,7.6),'pitch',(0,0,s*13))
        # Black feathers on the live side, pale bony spikes on the other.
        for i in range(4):
            mat=('bone' if i%2 else 'ice') if s<0 else ('ink' if i%2 else 'pitch')
            m.beam(C,(s*5,34,-1.7),(s*(6+i*1.3),39.91-i*1.31,-3),
                   2.67,1.85,mat,top=(.23,.52))
    b(C,(0,22.69,0),(8.44,2.81,6.96),'pitch',style='rivet')
    b(C,(0,22.72,3.59),(3.15,3.33,1.37),'pearl',(0,0,45))
    b(C,(0,22.82,4.35),(2.47,2.54,.57),'ink',painted=stamp('.**./.**./..*./..*.'))
    b(C,(0,33.51,3.69),(4.1,4.36,1.5),'steel',(0,0,45))
    b(C,(0,33.55,4.33),(3.34,3.56,1.1),'pitch',painted=stamp('..**../.*!!*./.*!!*./..**../..**../.****.'))
    # A sheer silhouette in cloth strips; the center of the mantle stays dark.
    veil=m.bone('cloak',(0,38,-3.3),C,(14,0,0))
    b(veil,(0,24,-3.65),(15.4,29.61,1.53),'ink',top=(.73,.92),bottom=(1.44,1),style='woven')
    for s in (-1,1):
        for i in range(3):
            ribbon(m,veil,(s*(3.6+i*1.41),37,-4.5),33-i*4,4.8,'pitch' if s<0 else 'violet',
                   s*(5+i*11),hem='pearl',lean=-i*.56,twist=s*15)
    for s,side in sides():
        for i in range(5):
            feather(m,veil,(s*4.82,36.55,-4),(s*(7+i*2.39),20+i*3.71,-6),3.6,
                    'pitch' if s>0 else 'frost',v=-1,light='ice' if s<0 else 'pearl')
    # Skeletal arm and suspended key versus a covered living arm and carved stave.
    A,E,p=arm(m,-1,C,(-6.31,33.24,0),(6.97,6.02),(-14,-16,-41),(-43,-14,-13),2.61,'undead',None)
    x,y,z=p
    for s in (-1,1):
        b(E,(x+s*.76,y+2.89,z),(1,6.84,1.31),'bone',(0,0,-s*6),bottom=.78)
    b(E,(x,y+.42,z),(3.13,1.71,3.49),'ice')
    b(E,(x,y-1.42,z),(2.93,2.26,3.57),'frost')
    for i in range(4):
        b(E,(x+.17,y-3.57,z-1.36+i*.89),(1.73,2.68,.7),'bone',(13-i*7,0,10),bottom=.57)
        b(E,(x+.54,y-5.22,z-1.54+i*.99),(1.15,1.44,.62),'ice',(13-i*7,0,29),bottom=.24)
    hand=m.grip(E,(x,y-3,z),(0,0,0),'key')
    end=links(m,hand,(x,y-3,z),5,1.26,'steel',-.12,.15)
    star(m,hand,end,3.12,'bone','storm')
    A,E,p=arm(m,1,C,(6.4,33.16,0),(7.81,6.37),(4,8,41),(-77,0,0),3.29,'violet','pitch','pearl',cuff=1.23)
    ribbon(m,A,(7.1,32,-1),17,4.61,'violet',-4,hem='pearl')
    grip=fist(m,E,p,3.12,'pale',s=1)
    w=m.grip(E,grip,(2,0,-2))
    hel_staff(m,w,grip,.92)
    face(m,H,(0,39.86,.53),(8.28,8.69,7.66),'pale','pitch','storm',style='split',lip='wine')
    hair(m,H,(0,39.86,.53),(8.28,8.69,7.66),'ink',18,curl=9)
    b(H,(-3.64,39.88,3.75),(1.82,9.12,2.27),'snow',(0,0,-1),bottom=(.53,.61),style='hair')
    b(H,(4.32,36.73,3.77),(1.85,13.07,2.43),'pitch',(-9,0,4),bottom=(.65,.79),style='hair')
    b(H,(-1.9,39.18,4.52),(3.75,6.67,.46),'frost',painted=emblem(
        'dddkkk/dddddd/kkkkkk/kkmmmk/kk!mkd/kkkddk/dddddk/ddkkdk/tttddk/dtdtdk/tdtdtd',
        {'k':('ink',0),'d':('frost',3),'m':('storm',4),'!':('storm',6),'t':('bone',5)}))
    # Tall ice needles and the split diadem.
    b(H,(0,43.89,.51),(10.58,2.71,9.41),'pitch',top=(1.06,1))
    b(H,(0,43.28,.68),(10.84,.64,9.63),'pearl')
    for j in range(-2,3):
        length=8.82-abs(j)*1.95
        b(H,(j*2.33,43.58+length*.42,4.69-abs(j)*.42),(2.36,length,1.61),
          'ice' if j<=0 else 'pearl',(-7,0,-j*11),top=(.14,.42))
    rivet(m,H,(0,43.79,5.55),2.95,'steel','storm')
    from .start_north import threshold
    threshold(m)
    return m

def tyr():
    m=Body('tyr',48,1.77);b=m.box
    C=m.bone('chest',(0,20,0),'root',(3,-21,-1))
    H=m.bone('head',(0,36,0),C,(-5,23,1))
    for s,side in sides():
        steps(m,s,(s*3.59,19.5,0),10.57,(-11*s-6,9*s,12*s,18 if s>0 else 8),
              5.85,'pitch','iron','bronze','steel',toe=7*s)
        b('root',(s*5.49,17.41,0),(3.25,8.12,8.57),'iron',(1,0,s*15),bottom=(1.15,1.01),style='rivet')
        for h in (16.15,18.55):
            b('root',(s*5.7,h,0),(3.61,.68,8.89),'steel',(1,0,s*15))
    b('root',(0,18,0),(11.03,5.47,7.88),'ink')
    # Split, blue-black oath cloth and copper bindings.
    for s,side in sides():
        ribbon(m,'root',(s*2.08,19.1,4.52),11.36 if s>0 else 8.86,4.02,'wine',s*7,hem='gilt')
    b(C,(0,27,0),(13.28,15.77,9.42),'pitch',bottom=(.76,.81))
    b(C,(0,30,0),(15.47,11.67,10.36),'steel',bottom=(.75,.88),style='panel',
      painted=stamp('.......x......./......xox....../.....xxoxx...../....xx.o.xx..../...xx..o..xx.../..x....o....x../.......x......./.......x......./.......x......./.......x......./.......x.......',
                    'bronze',center=(.5,.57)))
    for s,side in sides():
        b(C,(s*4.68,29.3,4.96),(2.18,12.25,1.11),'iron',(0,0,-s*18),style='rivet')
        m.beam(C,(s*4.14,25.09,5.53),(s*6.96,34.49,5.28),.75,.79,'bronze')
        b(C,(s*4.65,33.89,5.03),(2.13,3.98,1.17),'hide',(0,0,-s*18),style='leather')
        rivet(m,C,(s*4.93,34.19,5.77),1.25,'bronze','steel',0)
    for i,mat in enumerate(('iron','steel','iron')):
        b(C,(0,22+i*1.91,0),(11.9+i*.65,2.4,9.68+i*.19),mat,top=(.96,.98),style='rim')
    b(C,(0,20.36,0),(12.47,3.1,9.7),'umber',style='leather')
    b(C,(0,20.36,4.99),(4.5,3.4,1.02),'bronze',style='panel',painted=stamp('..x../.xox./x.o.x/..x../..x..'))
    # Red pennant on the back of a tall gorget.
    cape=m.bone('cloak',(0,35,-4.55),C,(12,0,-8))
    b(cape,(-3,24.5,-4.55),(9.22,21,1.41),'scarlet',bottom=(.83,1))
    b(cape,(-3,13.27,-4.55),(7.7,3.35,1.41),'gilt',bottom=(.11,.88))
    b(cape,(-3,25.67,-5.27),(7.56,16.9,.45),'wine',
      painted={'back':stamp('....X..../...xXx.../..x.X.x../.x..X..x./x...X...x/....X..../....X..../....X..../....X..../....X..../....X....',center=(.5,.6))})
    b(C,(0,36,0),(10.02,3.26,9.55),'wine',top=(.85,.85),style='woven')
    # His right hand has been sacrificed. Weight of the oath remains as a broken chain.
    A=m.bone('right_arm',(-9.01,33.59,0),C,(-10,27,-15))
    b(A,(-9.01,29,0),(5.69,10.32,6.37),'pitch',bottom=.9)
    b(A,(-9.01,25.95,0),(5.83,4.73,6.43),'hide',bottom=.8,style='leather')
    b(A,(-9.01,23.89,0),(4.99,2.18,5.67),'steel',bottom=.65)
    b(A,(-9.01,26.06,0),(6,.8,6.5),'gilt')
    b(A,(-9.01,34.96,0),(10.42,6.11,11.92),'iron',top=.72,style='rivet')
    b(A,(-9.66,35.86,0),(9.1,5.64,11.53),'steel',top=.79,style='panel')
    b(A,(-9.32,31.98,0),(10.51,1.35,12.01),'bronze')
    for s in (-1,1):
        b(A,(-10.2+s*2.18,37.57,4.48),(2.56,5.45,3.65),'iron',(14,0,-s*22),top=.21)
    b(A,(-9.99,34.69,5.99),(6.13,5.73,3.48),'pitch',bottom=(.71,.89),
      painted=stamp('oo.......oo/.oo.....oo./.##xxxox##./..**...**../..###.###../....###..../....#.#....'))
    b(A,(-9.99,33.07,8.11),(3.58,2.94,1.95),'iron',bottom=.67)
    chain=m.bone('chain',(-9.35,23,1.54),A,(2,0,15))
    end=links(m,chain,(-9.35,22.58,1.54),6,1.91,'steel',-.2,.11)
    b(chain,end,(1.81,2.18,1.28),'bronze',(0,0,-31))
    # Long straight blade forward on his intact left.
    A,E,p=arm(m,1,C,(8.85,33.5,0),(8.14,7.27),(-14,8,24),(-31,5,0),5.18,'pitch','steel','bronze')
    b(A,(8.85,33.77,0),(7.42,5.06,8.27),'steel',top=.77,style='panel')
    b(A,(8.85,31.15,0),(7.63,1.24,8.59),'iron')
    b(E,(8.85,21.6,2.61),(3.73,6.42,1.66),'iron',bottom=.78,painted=stamp('..x../.xox./x.o.x/..o../..o../..o../..o..'))
    hand=fist(m,E,p,4.5,'pitch','steel',1)
    w=m.grip(E,hand,(23,-14,-24))
    oath_blade(m,w,hand)
    # Open helm. The red scar continues from the eye socket onto the jaw.
    face(m,H,(0,40.46,.57),(8.73,8.72,7.92),'skin','bark','ice',style='snarl',scar=True,lip='umber')
    hair(m,H,(0,40.46,.57),(7.82,6.6,7.63),'bark',4,locks=False,bangs=False)
    b(H,(0,37.25,2.03),(8.3,3.56,5.54),'umber',(0,0,0),bottom=(.72,.88),style='hair',
        painted=stamp('..#####../..#ooo#../...###...','hide'))
    b(H,(0,44.91,.08),(10.42,4.53,10.22),'iron',top=.74,style='rivet')
    b(H,(0,43.04,.46),(10.73,1.4,10.63),'bronze')
    b(H,(0,44.81,.1),(1.54,5.81,11.21),'steel',top=(.81,.53))
    b(H,(0,41.88,5.39),(1.24,4.45,1.29),'steel',bottom=(.78,.7))
    for s,side in sides():
        b(H,(s*4.51,40.44,.45),(2.04,6.97,8.69),'iron',(0,0,s*6),bottom=(.7,.67),style='panel')
        b(H,(s*4.31,39.68,3.57),(1.59,6.08,2.31),'steel',(0,0,-s*16),bottom=.57)
        b(H,(s*5.69,42.54,-1.47),(1.35,4.16,4.16),'bronze',(45,0,0))
    return m

def raven(m,parent,origin,scale,*,yaw=0,label='hugin',perched=True):
    x,y,z=origin
    def p(i,j,k):return x+i*scale,y+j*scale,z+k*scale
    c=m.bone(label,origin,parent,(9 if perched else 25,yaw,0))
    h=m.bone(label+'_gaze',p(0,3.8,2.4),c,(-14 if perched else -35,-8,-7))
    def box(b,where,sz,mat,angles=(0,0,0),**opts):
        m.box(b,p(*where),tuple(i*scale for i in sz),mat,angles,**opts)
    box(c,(0,1.27,0),(4.28,5.28,7.44),'ink',(16,0,0),bottom=(.67,.81))
    box(h,(0,4.59,2.65),(4.43,4.08,4.71),'pitch',top=.83,v=-1)
    box(h,(0,3.99,5.53),(2.14,1.4,2.73),'iron',(-8,0,0),top=(.65,.85))
    box(h,(0,3.68,6.99),(1.86,1.18,1.81),'ink',(16,0,0),bottom=(.58,.89))
    for s,side in sides():
        box(h,(s*1.98,4.87,4.33),(.78,.93,1.18),'sun')
        box(h,(s*1.65,5.46,4.13),(1.61,.62,1.89),'ink',(0,0,-s*16))
        box(c,(s*.8,-1.34,.4),(.77,2.56,.74),'bronze')
        box(c,(s*1.05,-2.61,1.44),(1.53,.61,2.65),'bronze')
        q=p(s*1.91,2.66,1.88)
        a=m.bone(label+'_'+side+'_wing' if label!='bird' else side+'_wing',q,c,(0,0,0))
        if perched:
            box(a,(s*2.04,1.62,-.63),(1.84,4.03,6.4),'pitch',(21,0,0),style='plume')
            for j in range(3):
                box(a,(s*2.52,1.38-j*.62,-3+j*1.24),(1.12,1.21,6.28),'ink',(27+j*6,0,0),v=j%2)
        else:
            m.beam(a,p(s*1.66,2.51,1.87),p(s*6.86,4.07,2.66),1.75*scale,4.09*scale,'pitch')
            for j in range(5):
                m.beam(a,p(s*(2.5+j*.87),2.52+j*.43,.24+j*.53),
                         p(s*(5.68+j*2.18),3.29+j*.64,-5.34+j*1.73),1.06*scale,3.38*scale,
                         'ink' if j%2 else 'pitch',top=(.47,.16),v=0 if j%2 else -1,style='plume')
    # The raised front end of each tail feather runs into the rump.
    for j in (-1,0,1):box(c,(j,-.17,-5.04),(1.58,1.33,6.94),'ink',(-19,-j*9,0),v=1 if j else 0)

def northern_raven():
    # The guide folds its forearm against the ribs and the long flight
    # feathers over the tail. Odin's much smaller shoulder birds stay put.
    m=Body('northern_raven',20,2.14);b=m.box
    C=m.bone('bird',(0,6.41,0),'root',(8,0,0))
    H=m.bone('bird_gaze',(0,12.41,3.04),C,(-5,7,0))
    b(C,(0,8.61,-.3),(8.64,9.11,13.43),'ink',(14,0,0),bottom=(.75,.71),style='plume')
    b(C,(0,10.43,3.86),(8.12,8.87,7.56),'pitch',(-13,0,0),bottom=.73,style='plume',v=-1)
    b(H,(0,15.46,4.27),(8.35,7.16,7.69),'ink',top=.81,style='plume')
    b(H,(0,14.4,8.5),(4.97,3.02,4.24),'iron',(-8,0,0),top=.67,v=-1)
    b(H,(0,14.48,11.02),(3.39,2.12,3.29),'pitch',(14,0,0),bottom=.78)
    b(H,(0,13.78,12.52),(2.24,2.14,1.51),'ink',(35,0,0),bottom=.42)
    b(H,(0,12.89,9.24),(3.66,1.06,5.08),'ink',(-8,0,0),bottom=.68,v=-1)
    tail=m.bone('tail',(0,8.31,-4.75),C)
    for j in range(-1,2):
        b(tail,(j*2.08,8.26,-8.66),(2.53,1.49,11.74),'pitch',(-9,-12*j,0),
          top=(.81,.94),style='plume',v=-1 if j else 0)
    for s,side in sides():
        b(H,(s*3.48,15.69,6.68),(1.54,1.82,2.53),'sun',(0,-s*18,0),v=1)
        b(H,(s*3.36,16.98,6.34),(2.36,1.11,3.36),'ink',(-4,-s*19,-s*19))
        for j in range(2):
            b(H,(s*(3.74-j*.78),13.11-j*.57,3.87),(2.06,4.84,4.04),'pitch',
              (-19,0,s*21),bottom=.21,style='plume',v=-1+j)
        L=m.bone(side+'_leg',(2.03*s,5.81,.03),'root',(-7*s,0,0))
        m.beam(L,(s*2.03,5.96,.14),(s*2.43,.96,1.12),1.11,1.32,'bronze')
        b(L,(s*2.3,1.88,1.02),(1.61,.91,1.51),'gilt')
        for j in (-1,1):
            m.sole(L,(s*2.43,.82,1.05),(.58*j,.55,1.31),(.84,1.07,4.41),'pitch',yaw=j*16)
        W=m.bone(side+'_wing',(s*3.49,11.37,3.06),C,(0,-s*9,0))
        W=m.bone(side+'_fold',(s*3.49,11.37,3.06),W)
        b(W,(s*4.44,9.79,-1.3),(3.64,6.52,10.61),'ink',(4,0,0),bottom=.71,style='plume')
        for j in range(4):
            b(W,(s*(5.11+.13*j),8.06+j*.91,.41-j*.81),(1.37,2.32,7.8),'pitch',
              (-15-j*2,0,0),bottom=.48,style='plume',v=(j%3)-1)
        # One small silver stripe and an amber spot give the bird a distinct wing.
        b(W,(s*6.28,10.44,.63),(.45,1.19,3.24),'steel',(18,0,0),v=-1)
        b(W,(s*6.41,10.94,2.06),(.56,1.06,1.04),'sun',(45,0,0))
        P=m.bone(side+'_primary',(s*5.31,9.54,-4.01),W)
        for j in range(5):
            m.beam(P,(s*(5.11+.1*j),7.83+j*.91,-2.61),
                   (s*(4.41+.84*j),6.31+j*1.35,-11.67-j*1.12),1.88,1.59,
                   'ink' if j%2 else 'pitch',top=(.31,.43),style='plume',v=-1 if j%2 else 0)
    return m

def odin():
    m=Body('odin',48,1.76);b=m.box
    C=m.bone('chest',(0,19,0),'root',(8,-7,4))
    H=m.bone('head',(0,36,1.52),C,(-10,16,-7))
    for s,side in sides():
        steps(m,s,(s*3.47,19.58,0),9.78,(s*12-7,s*11,s*9,11),5.41,'ink','umber','steel','iron')
    b('root',(0,15.92,0),(13,12.78,8.94),'ocean',bottom=(1.34,1.17))
    for i in (-1,1):
        ribbon(m,'root',(i*3.42,20,5.12),12+i,5.68,'indigo',i*6,hem='bronze')
    b(C,(0,27,0),(14.6,15,9.43),'pitch',bottom=(.77,.82),style='rivet')
    b(C,(0,22.17,.23),(13.23,4.76,9.79),'hide',style='leather')
    b(C,(0,22,5.17),(5.63,3.75,1.44),'bronze',style='rim')
    b(C,(0,22,6.21),(4.36,2.52,1.19),'pitch',painted=stamp('xx.x.xx/.xx.xx./xx.x.xx','gilt'))
    # A heavy diagonal poncho closed by a six-spoked pin.
    b(C,(0,30,1),(19.87,9.54,10.63),'ocean',(2,0,-13),top=(.81,.94))
    b(C,(0,26.88,1.41),(19.64,1.73,10.57),'bronze',(2,0,-13))
    b(C,(0,32.53,1.05),(20.7,6.39,11.12),'indigo',(4,0,16),top=.89,v=-1)
    for i in range(-2,3):
        m.beam(C,(i*2.65-1,27.56-.6*i,6.89),(i*2.65,29.24-.6*i,6.91),.69,.55,'steel')
    star(m,C,(5.29,30.77,7.53),3.5,'gilt','ghost')
    # Raven mantle and rune-embroidered train.
    cape=m.bone('cloak',(0,34,-5),C,(14,0,-5))
    b(cape,(0,20,-5.7),(19.3,28.34,2.37),'ocean',bottom=(1.35,.93),v=-1)
    for i in (-2,-1,0,1,2):
        b(cape,(i*5.01,20+abs(i)*.67,-7.04),(5.22,29.17-abs(i)*2.1,1.46),'indigo',(2,i*4,i*6),
          bottom=(1.18,.9),v=-i%2-1,painted={'back':stamp('x.x.x/x.x.x/.xxx./..x../.xxx./x.x.x/x.x.x/..x../..x..',
              'gilt',center=(.5,.76))})
    for s,side in sides():
        for j in range(6):
            feather(m,cape,(s*(1.9+1.6*j),34,-7.1),(s*(4.44+2.7*j),15+j*2.27,-8.6),
                    4.65,'ink',v=j%2,light='iron' if j%2==0 else None)
        for j in range(5):
            feather(m,C,(s*(4+j*.78),35-j*.15,1),(s*(9.6+j*2.1),23.08+j*3.52,-2.64),
                    5.61,'pitch' if j%2 else 'ink',v=-1 if j%2 else 1,light='iron' if j%2==0 else None)
        b(C,(s*8.15,33.92,.17),(8.56,4.6,10.21),'wolf',(0,0,-s*13),top=.83,style='pelt')
        for i in range(4):
            b(C,(s*(5.13+i*1.81),33.44-i*.7,4.42),(3.72,5.39,3.22),'wolf',(15,9*s,-s*24),
              bottom=(.54,.51),style='pelt',v=1 if i%2 else 0)
    A,E,p=arm(m,-1,C,(-8.88,33.08,.12),(7.7,7.52),(-4,-23,-25),(-53,9,4),4.54,'pitch','iron','bronze')
    b(E,(-8.88,22.17,.09),(5.3,5.21,5.93),'steel',bottom=.79,style='armor')
    hand=fist(m,E,p,4.15,'umber','bronze')
    w=m.grip(E,hand,(-5,0,17))
    gungnir(m,w,hand)
    A,E,p=arm(m,1,C,(9.13,32,.21),(7.27,7.47),(-12,10,19),(-55,-7,-9),4.51,'indigo','ocean','bronze',cuff=1.25)
    fist(m,E,p,4.02,'umber','steel',s=1,open=True)
    # An eye patch, ivory wisps at the cheek and a long bound beard.
    face(m,H,(0,40.5,2.08),(8.77,8.44,7.9),'skin','snow','ghost',style='patch')
    hair(m,H,(0,40.37,2.08),(8.87,8.46,7.91),'snow',13,bangs=False,curl=6)
    b(H,(0,34.22,5.91),(7.43,9.97,3.52),'snow',(-13,0,0),bottom=.57,style='hair',v=1)
    b(H,(0,30.39,7.31),(3.69,1.3,2.58),'bronze')
    b(H,(0,28.29,7.75),(3.03,3.8,2.18),'snow',(-9,0,0),bottom=.4,style='hair')
    for s,_ in sides():
        b(H,(s*2.17,37.87,7.23),(5.29,1.92,2.31),'pearl',(0,0,-s*29),style='hair',v=1)
        b(H,(s*3.32,35.65,6.13),(2.04,7.61,2.42),'snow',(-16,0,-s*7),bottom=.52,style='hair')
    # Broad, uneven traveller's hat with a large notched brim.
    b(H,(0,43.77,1.25),(18.84,1.19,15.42),'ink',(4,1,4))
    b(H,(0,43.98,.77),(14.57,1.57,17.81),'iron',(4,1,4))
    b(H,(0,45.89,1.47),(11.79,5.54,11.04),'ocean',(1,5,4),top=(.69,.8))
    b(H,(0,44.79,1.58),(12.47,1.94,11.74),'hide',(4,1,4),style='leather')
    b(H,(-1.25,48.59,.48),(8.24,2.74,7.73),'ocean',(0,0,13),top=(.75,.65))
    for i in range(2):
        feather(m,H,(-4.84,44.26,4.46),(-9.74-i*2.38,51.58-i*3.32,.62),2.34,'ink',light='steel')
    rivet(m,H,(-4,44.8,7.52),2.27,'bronze','ghost')
    raven(m,C,(12.8,38.78,1.72),1.02,yaw=-26)
    raven(m,C,(-14.6,52.46,-5.01),.89,label='munin',yaw=30,perched=False)
    m.group('rider')
    raven(m,'root',(0,0,0),1.31,label='scout_0',perched=False)
    raven(m,'root',(0,0,0),1.31,label='scout_1',perched=False)
    from .changes import sleipnir
    sleipnir(m)
    return m

from .armory import bearded_axe, buckler, bow

def draugr(key):
    jarl=key=='draugr_jarl'
    archer=key=='draugr_archer'
    m=Body(key,43 if jarl else 39,1.67 if jarl else 1.24);b=m.box
    sight=m.bone('sight_line',(0,16,0)) if archer else 'root'
    C=m.bone('chest',(0,16,0),sight,(17 if jarl else 12,25 if archer else -18,-8 if jarl else 5))
    H=m.bone('head',(0,31,.46),C,(-8,-28 if archer else 19,11 if jarl else -7))
    w=6.9 if jarl else 5.3 if archer else 6
    for s,side in sides():
        steps(m,s,(s*.53*w,16.3,0),8.36,(s*14-9,s*7,11*s,19),w*.8,'umber' if jarl else 'pitch',
              'hide','bronze' if jarl else 'bark','iron' if jarl else None)
        ribbon(m,'root',(s*2.7,17,4.41),9-(1 if s>0 else 4),4.21,'ocean' if jarl else 'moss',s*9,hem='iron')
    b('root',(0,16,0),(w*1.72,5.83,w*1.26),'pitch')
    b(C,(0,23,0),(w*2,15.46,w*1.31),'iron' if jarl else 'undead',bottom=(.67,.81),style='scale')
    b(C,(0,18,0),(w*1.77,3.54,w*1.31),'hide',style='leather')
    rivet(m,C,(0,18,w*.69),2.88,'bronze','ice')
    for s,side in sides():
        for i in range(3):
            b(C,(s*w*.49,21.6+i*2.4,w*.61),(w*.81,1.61,.94),
              'steel' if jarl else 'undead',(0,0,s*(6-i*7)),v=0 if jarl else 1)
    if jarl:
        b(C,(0,28.38,.2),(15.51,7.23,9.86),'iron',bottom=(.78,.91),style='rivet',
          painted=stamp('x..x.....x..x/.x..x...x..x./..x..x.x..x../...x..x..x.../....x.x.x..../.....xxx...../......x......','bronze'))
        b(C,(0,25.89,.36),(13.49,1.32,9.54),'bronze',(0,0,-8))
        cape=m.bone('cloak',(0,30,-4),C,(14,0,-12))
        for i in range(-2,3):ribbon(m,cape,(i*2.74,30,-4.73),16+i*2.1,3.91,'ocean',i*6,hem='iron')
        b(C,(0,30.23,.41),(19.17,3.62,9.82),'fur',style='pelt')
        for s in (-1,1):
            b(C,(s*7.33,30.76,3.07),(5.97,4.9,5.48),'wolf',(0,0,-s*28),bottom=.57,style='pelt')
            links(m,C,(s*6,28,5.31),4,1.32,'bronze')
    if archer:
        b(C,(0,25.14,3.49),(2.2,15.7,1.47),'bark',(0,0,-36),style='leather')
        b(C,(-4.46,26.26,-4.51),(5.31,13.21,4.71),'umber',(0,0,29),style='leather')
        for i in range(3):
            x=-6.93-i*1.38
            b(C,(x,32.59+i,-4.39),(1.24,8,1.32),'bark',(0,0,24))
            b(C,(x-1.11,36.1+i,-4.39),(1.77,3.41,1.74),'bone',(0,0,24))
    for s,side in sides():
        A,E,p=arm(m,s,C,(s*(w+1.06),29.06,0),(6.89,6.35),
            (-18 if s>0 else -5,-s*11,s*(32 if archer else 21)),
            (-34 if s>0 else -17,-s*7,0),w*.69,'undead','pitch' if jarl else 'undead','bronze' if jarl else 'hide')
        if jarl or s<0:
            b(A,(s*(w+1.22),29,0),(w+1.03,4.93,w+2.01),'iron' if jarl else 'hide',top=.72,style='rivet')
            b(A,(s*(w+1.22),27.4,0),(w+1.23,.95,w+2.23),'bronze' if jarl else 'iron')
        hand=fist(m,E,p,w*.63,'undead',s=s)
        if s<0 and not archer:
            q=m.grip(E,hand,(23,-17,27 if jarl else 32))
            bearded_axe(m,q,hand,1.22 if jarl else .86,large=jarl)
        elif s<0:m.bone('string_hand',hand,E)
        elif archer:bow(m,m.grip(E,hand,(-5,39,-14),'bow'),hand,.93)
        else:
            q=m.grip(E,hand,(-5,17,-14),'shield')
            buckler(m,q,hand,9.47 if jarl else 6.93,'ocean' if jarl else 'bark','iron','ice',chip=True)
    b(H,(0,35.27,1.81),(8.64,8.48,7.88),'undead',bottom=.87,painted=emblem(
        'dddddddddddd/kkkkkddkkkkk/kkkkkkkkkkkk/dkmmkkkkmmkd/dk!!mkkm!!kd/ddmddkkddmdd/dddddkkddddd/ddddkddkdddd/ddkkkkkkkkdd/dktttktktkkd/dkdkdktkdtkd',
        {'k':('ink',0),'d':('undead',3),'m':('storm',3),'!':('storm',6),'t':('bone',4)}))
    b(H,(0,31.43,3.23),(5.76,2.38,4.63),'undead',(-11,0,0),bottom=.8,painted=stamp('x.x.x.x.x/.x.x.x.x.','bone'))
    if archer:
        b(H,(0,39.58,1.49),(10.65,4.31,11.06),'moss',top=(.73,.86))
        b(H,(0,35.1,-.77),(10.55,11.13,6.28),'moss')
        for s in (-1,1):b(H,(s*4.29,35.82,3.12),(2.18,7.41,7.41),'moss',(1,0,s*11))
    else:
        b(H,(0,39.14,1.14),(10.04,4.73,9.52),'iron',top=.68,style='rivet')
        b(H,(0,37.83,1.34),(10.42,1.27,9.85),'bronze' if jarl else 'pitch')
        b(H,(-4.4,35.65,1.46),(1.83,5.46,7.55),'iron',(0,0,17),bottom=.76)
        if jarl:
            for i,h in enumerate((3.75,2.42,5.12,3.88,1.64)):
                b(H,((i-2)*1.84,38.62+h*.37,5.47),(1.63,h,1.13),'bronze',(0,0,12-i*4),top=(.61,.68))
            b(H,(.2,37.33,6.1),(1.65,4.86,1.38),'iron',(0,0,16),bottom=.59)
            for s in (-1,1):
                b(H,(s*3.13,31.45,4.26),(1.38,6.18,1.04),'ice',(-6,0,s*8),bottom=.15)
    return m

def draugr_jarl():return draugr('draugr_jarl')
def draugr_warrior():return draugr('draugr_warrior')
def draugr_archer():return draugr('draugr_archer')

def mountain_troll():
    m=Body('mountain_troll',43,1.35);b=m.box
    C=m.bone('chest',(0,14,0),'root',(27,9,0))
    H=m.bone('head',(0,30,7.44),C,(-31,-7,-4))
    # A hunched quarry on short bowed legs, a tree trunk worn smooth at its root.
    for s,side in sides():
        steps(m,s,(6.93*s,14,0),7.9,(-23-s*8,14*s,s*15,28),9.48,'peat','peat',toe=s*20)
    b('root',(0,14.18,0),(21,8.74,16.58),'peat',bottom=.87,style='ash')
    b(C,(0,24,0),(25.27,22.26,18.43),'peat',bottom=(.67,.76),style='ash')
    b(C,(0,18.48,6.53),(18.46,12.67,9.23),'peat',bottom=.72,v=1,style='ash')
    b(C,(0,16.17,.77),(22.64,4.14,19.86),'umber',(0,0,-8),style='leather')
    b(C,(1,15.46,10.99),(6.16,4.28,1.78),'bone',(0,0,-12),style='ash')
    for j in range(-2,3):
        ribbon(m,C,(j*4,15.62-j*.56,11),8.43-j*.45,5.08,'hide' if j%2 else 'bark',j*5,hem='umber')
    for i,(x,y,z,w,h) in enumerate([(0,33,-4,12,16),(-9,33,-4,9,13),(10,32,-3,10,15),(-5,25,-10,11,12),
                             (5,22,-9,10,12),(-13,26,-6,8,7),(14,26,-5,9,8)]):
        a=(x*1.41,x*3.4,-x*2)
        b(C,(x,y,z),(w,h,w*.89),'basalt',a,top=.68,style='ash',v=i%2)
        b(C,(x,y+h*.32,z+.33),(.76*w,.26*h,w*.68),'moss',a,top=.9,style='pelt')
        if i%2==0:
            b(C,(x+1,y+h*.51,z),(1.6,3.8,1.61),'bone',(0,0,9))
            b(C,(x+1,y+h*.62,z),(4.5,2.1,4.29),'rust',(0,0,11),top=.52,style='ash')
    for s,side in sides():
        A,E,p=arm(m,s,C,(14.37*s,30.18,0),(11.8,11.44),
            ((32 if s<0 else 13),-9*s,s*21),(-39 if s<0 else -37,12*s,-s*4),
            9.91,'peat','peat',cuff=1.09)
        b(A,(s*14.23,30.16,.41),(11.82,9.1,12.2),'moss',top=(.72,.87),style='pelt')
        for j in range(3):
            b(A,(s*(12.7+j*2.39),32.76-j*.38,2-j*1.43),(4.58,6.73,5.1),'basalt',
              (-8,0,-s*(11+j*19)),top=.6,style='ash')
        for j in range(2):
            b(E,(s*14.37,10+j*3,0),(12.48,2.67,14),'hide',(2,0,j*7-4),style='leather')
        hand=fist(m,E,p,9.76,'peat',s=s)
        if s>0:
            stone=m.bone('boulder',hand,E)
            wrist=(hand[0],hand[1]+6.4,hand[2]+5.1)
            for name,position in ((stone,wrist),(m.bone('loosed',(0,8,0)),(0,8,0))):
                x,y,z=position
                b(name,(x,y,z),(11.81,10.03,11.21),'basalt',(7,-11,19),top=.7,bottom=.88,style='ash')
                b(name,(x+1.23,y+.72,z+.21),(9.88,11.53,9.81),'basalt',(-13,7,-18),top=.67,style='ash',v=1)
                b(name,(x+1.53,y+4.72,z+.03),(7.81,3.21,8.63),'moss',(-9,7,-19),top=.57,style='pelt')
                b(name,(x-3.49,y-.53,z+2.01),(5.13,5.63,6.11),'peat',(9,2,37),style='ash')
                # Keep the seam visible against the grey forearm and cuffs.
                m.link(name,[(x+3.1,y+4.4,z+3.7,1.8,1.7),(x-2.1,y+.2,z+5.9,1.43,1.31),
                             (x+2.61,y-1.11,z+5.53,1.4,1.15),(x-1.2,y-5.01,z+4.83,1.2,.92)],'sun')
                b(name,(x+4.98,y-1.91,z+.61),(3.8,6.73,6.8),'iron',(27,-4,9),top=.52,style='ash')
            for j in range(3):
                b(E,(16,1.18,j*3.4-3.41),(6.7,3.45,3.07),'basalt',(0,0,27),bottom=.57)
        else:
            k=m.grip(E,hand,(34,-14,48),'club')
            x,y,z=hand
            b(k,(x,y+5,z),(4.3,25.9,4.18),'bark',style='wood')
            b(k,(x,y+16.8,z),(9.71,17.42,9.98),'bark',bottom=.57,style='wood')
            b(k,(x,y+25.75,z),(8.88,1.52,9.37),'linen',style='wood')
            for j in (0,1,2):
                b(k,(x+(j-1)*3.18,y+18+j*1.67,z+4),(3.62,13,2.58),'moss' if j==1 else 'umber',
                  (0,0,6-j*7),bottom=(.58,.41),style='wood')
            m.beam(k,(x,y+14,z),(x+8,y+18,z+1),3.7,3.38,'bark',top=.72,style='wood')
    face(m,H,(0,31.12,10.77),(14.6,12.77,12.52),'peat','basalt','sun',style='snarl')
    b(H,(0,26.8,13.81),(14.71,6.19,10.48),'peat',bottom=.78,style='ash',v=1)
    b(H,(0,28.73,18.11),(11.42,2.23,2.68),'ink')
    for s,side in sides():
        b(H,(s*6.37,35.81,10.43),(4.73,4.89,8.67),'moss',(19,0,-s*13),style='pelt')
        b(H,(s*3.69,33.96,16.55),(7.13,1.98,3.13),'basalt',(0,0,s*21),style='ash')
        b(H,(s*5.08,30.14,19.43),(2.21,6.49,2.48),'bone',(-9,0,-s*9),top=.21)
        b(H,(s*8.34,32.43,10),(6.68,3.62,3.1),'peat',(0,0,s*27),top=(.66,.73))
        for j in range(2):b(H,(s*(2.78-j*1.83),28.28,19.19),(1.36,1.25,1.22),'bone',top=.71)
    b(H,(0,32.31,18.01),(3.41,6.14,4.93),'peat',(-21,0,0),bottom=(1.34,1.31),v=1)
    b(H,(0,30.32,20.63),(5.27,3.78,4.73),'peat',bottom=.79,v=1)
    return m

def valkyrie_trial():
    m=Body('valkyrie_trial',46,1.64);b=m.box
    C=m.bone('chest',(0,20,0),'root',(4,17,-2))
    H=m.bone('head',(0,34,.12),C,(-3,-18,2))
    b('root',(0,18.52,0),(10.23,5.38,7.72),'indigo')
    b(C,(0,26,0),(9.78,12.82,6.98),'ocean',bottom=(.76,.86))
    b(C,(0,29.24,.19),(11.41,7.87,7.56),'steel',bottom=(.77,.92),style='rivet')
    b(C,(0,21,0),(9.62,2.97,7.46),'bronze',style='rim')
    for s,side in sides():
        steps(m,s,(s*3.04,18.34,0),9.33,(s*11-6,9*s,6*s,12),4.6,'indigo','iron','gilt','steel')
        b('root',(s*5.42,17.56,0),(3.51,7.53,7.97),'steel',(0,0,s*19),top=.7,style='rim')
        m.beam(C,(0,26.27,4.19),(s*5.07,31.41,3.97),1.46,1.36,'gilt')
        for j in range(4):
            feather(m,C,(s*(.87+j*1.15),23.62,-3.69),(s*(4+j*2.49),7+j*1.8,-7.41),
                    3.16,'snow',v=-j%2,light='steel')
        wing(m,C,s,(s*3.02,31,-3.18),.96,'steel','snow','gilt',sweep=11,high=24,fold=32)
        A,E,p=arm(m,s,C,(6.83*s,31.49,0),(7.11,6.84),
                  (-11 if s<0 else -27,12*s,22*s),(-32 if s<0 else -54,11*s,-s*7),3.61,'ocean','steel','gilt')
        b(A,(6.83*s,31.84,0),(5.78,4.88,6.8),'pearl',(0,0,s*5),top=.67,style='panel')
        rivet(m,A,(6.83*s,31.96,3.61),1.91,'bronze','sun')
        hand=fist(m,E,p,3.54,'umber','gilt',s)
        if s<0:
            w=m.grip(E,hand,(2,4,13))
            x,y,z=hand
            b(w,(x,y+2,z),(1.4,39,1.42),'iron')
            for j in (-16,13,18,21):
                b(w,(x,y+j,z),(2,1.23,2.01),'gilt')
            b(w,(x,y+25,z),(3.52,8.25,1.54),'steel',top=.09)
            for i in (-1,1):
                feather(m,w,(x,y+19,z),(x+i*3.8,y+24,z),1.86,'snow',light='gilt')
            ribbon(m,w,(x+1,y+18,z),9.43,2.09,'wine',22,hem='bronze')
        else:
            w=m.grip(E,hand,(0,26,-6),'shield')
            buckler(m,w,hand,6.96,'steel','gilt','ghost',school='sun')
    b('root',(0,15.66,4.41),(4.55,9.69,1.15),'ocean',(-8,0,-6),bottom=(.64,.88),
      painted=stamp('x.....x/.x...x./..x.x../...x.../...x.../..x.x../.x...x./x.....x'))
    rivet(m,C,(0,26.31,4.56),2.77,'gilt','ice')
    b(C,(0,33.08,.32),(9.87,2.74,7.88),'wine',(0,0,-4),style='woven')
    face(m,H,(0,38.69,.67),(8.39,8.48,7.54),'fair','flax','ice',lip='wine')
    hair(m,H,(0,38.69,.67),(8.53,8.58,7.56),'flax',8)
    b(H,(0,42.71,.66),(10.27,3.78,10.02),'steel',top=.79)
    b(H,(0,41.19,.66),(10.55,1.35,10.39),'gilt')
    rivet(m,H,(0,41.14,5.97),2.95,'gilt','ice')
    for s,side in sides():
        for j in range(3):
            feather(m,H,(s*4.29,40.5,1.47),(s*(6.36+1.37*j),47.84-j*2.5,-1),
                    2.71,'pearl',v=1,light='gilt')
        b(H,(s*4.45,38.2,2.41),(1.48,6.7,4.59),'steel',(0,0,-s*11),bottom=.61)
        for j in range(5):
            b(H,(s*4.22,35.36-1.42*j,3.71+j*.41),(1.84,2.31,2.01),'flax',
              (0,0,29 if j%2 else -29),v=1 if j%2 else 0)
        b(H,(s*4.22,28.44,5.56),(1.95,1.43,2.13),'gilt')
    return m

def frost_wight():
    m=Body('frost_wight',41,1.92);b=m.box
    C=m.bone('chest',(0,15,0),'root',(14,-13,-8))
    H=m.bone('head',(0,30,1.64),C,(-9,11,15))
    b(C,(0,24,0),(9.66,13.63,7.63),'pitch',bottom=(.51,.64),style='sash')
    b(C,(0,26.61,1.55),(8.2,9.43,6.45),'frost',top=.72,style='ash')
    b(C,(0,18.43,0),(6.75,2.4,6.37),'steel',style='rim')
    # A spiral of shreds and detached ice chips instead of a pair of legs.
    for i in range(8):
        a=i*pi/4;x=sin(a)*2.6;z=cos(a)*2.6
        m.link('root',[(x,21,z,3.8,3.3),(x*1.6-1,12+i%3,z*1.4-1,3.6,2.59),
            (x*1.77+2,3+i%3*2,z*1.38-6,.31,.34)],'frost' if i%2 else 'ocean',style='sash')
        b('root',(x*2.6,2+i%4*2,z*2.1-3),(1.2,2+i%3,1.31),'ice',(-16,0,21-i*4),top=.11,bottom=.37)
    b(H,(0,34.45,1.46),(10.53,10.8,9.66),'ocean',top=(.73,.85),style='sash')
    b(H,(0,38,-1.26),(7.7,6.6,8.29),'frost',(-38,0,0),top=(.14,.42),style='sash')
    b(H,(0,33.73,5.63),(7.73,8.31,2.73),'ink',bottom=(.68,.74),v=-1,
      painted=stamp('......./......./.!*.*!./..*.*../......./...s.../...s...','frost','storm'))
    for s,side in sides():
        for j in range(3):
            m.beam(C,(s*.4,28-2*j,4.59),(s*4.77,29-2*j,3.06),1.3,1.31,'snow',top=.69)
            b(C,(s*(4.54+1.6*j),30-j*.61,0),(2.87,8.41-j,3.62),'ice',(-35,0,-s*(16+j*18)),top=.1)
        b(H,(s*4.09,33.97,5.73),(2.19,9.74,4.21),'frost',(8,0,-s*12),top=.72)
        A,E,p=arm(m,s,C,(5.77*s,28.46,0),(8.83,8.88),(-58 if s<0 else -12,4*s,19*s),
            (-38 if s<0 else -17,-s*7,-s*8),3.12,'ocean','frost','steel',cuff=1.1)
        ribbon(m,A,(s*6,28,-1.2),15.85,3.38,'ocean',12*s)
        fist(m,E,p,3.57,'ice',s=s,open=True)
        for j in range(3):
            b(E,(s*5.77,p[1]-4.9,j*1.23-1.23),(1.44,4-j%2,1.18),'snow',(0,0,-s*26),bottom=.19)
    star(m,C,(0,26.1,5.31),2.3,'ice','storm')
    return m

def runic_wolf():
    m=Body('runic_wolf',26,2);b=m.box
    C=m.bone('chest',(0,13,-4),'root',(-2,0,0))
    H=m.bone('head',(0,17,10.7),C,(3,-8,-3))
    b(C,(0,12.41,0),(8.78,8.23,21.08),'wolf',(4,0,0),style='pelt')
    b(C,(0,14.61,7.21),(11.69,12.83,10.78),'steel',(13,0,0),bottom=(.69,.75),style='pelt',v=-1)
    b(C,(0,14.34,11.06),(8.42,12.15,5.17),'snow',(17,0,0),bottom=.29,style='pelt')
    T=m.bone('tail',(0,14,-9),C,(0,-17,0))
    m.link(T,[(0,14,-9,3.88,3.9),(0,14.72,-15,4.79,4.6),(0,11,-22,4.3,4)],'wolf',style='pelt')
    m.beam(T,(0,11,-22),(0,11.4,-26.44),4.3,4,'snow',top=.12,style='pelt')
    for s,side in sides():
        for back in (False,True):
            x=s*(3.74 if back else 3.25);z=-7.65 if back else 7.08
            B=m.bone(side+('_leg' if back else '_arm'),(x,13,z),'root',(-12*s if back else 9*s,s*4,2*s))
            hock=m.bone(side+('_knee' if back else '_elbow'),(x,7,z),B,(17 if back else -6,0,0))
            b(B,(x,10.81,z),(4.63,9.78,6.24),'wolf',(-20 if back else 13,0,0),bottom=.68,style='pelt')
            m.link(hock,[(x,8.41,z+1,3.31,3.4),(x,4.12,z-1.5,2.33,2.6),(x,1.2,z,2.12,2.48)],'wolf',style='pelt')
            m.sole(hock,(x,1,z),(0,1.19,.54),(3.38,2.38,4.72),'snow',yaw=9*s,top=.75)
            if not back:b(hock,(x,4.7,z-1.12),(2.99,1.09,3.74),'bronze',(16,0,0))
        for j in range(3):
            b(C,(s*4.51,16.56-j*2,8.78-j*1.72),(3.98,7.43,4.81),'frost',(38,0,s*27),bottom=.27,style='pelt')
        b(C,(s*4.47,17.1,10.74),(2.1,5.85,4.93),'bronze',(25,0,s*21),style='rim')
    rivet(m,C,(0,13.74,14.58),3.48,'gilt','storm')
    b(H,(0,18.69,14.18),(9.86,8.16,8.67),'wolf',style='pelt')
    b(H,(0,17.43,19.34),(5.59,3.85,6.71),'snow',top=.87,style='pelt')
    b(H,(0,18.22,22.07),(4.91,2.31,2.49),'ink',bottom=.74)
    J=m.bone('jaw',(0,16.59,16.19),H,(-8,0,0))
    b(J,(0,15.1,18.98),(4.85,1.87,6.84),'ink')
    b(J,(0,14.43,19.56),(4.89,1.42,5.23),'snow',bottom=.67)
    for s,side in sides():
        b(H,(s*3.13,23.91,12.48),(4.07,6.44,3.36),'ink',(-13,0,-s*17),top=(.23,.57),style='pelt')
        b(H,(s*3.11,23.92,13.78),(2.53,4.53,1.33),'frost',(-13,0,-s*17),top=.17)
        b(H,(s*4.43,17.12,14.56),(3.28,7.73,6.27),'snow',(24,0,s*21),bottom=.37,style='pelt')
        b(H,(s*2.9,19.09,18.67),(2.47,1.48,.57),'storm',(0,0,s*17))
        b(H,(s*3.04,20.34,18.39),(3.98,1.36,1.51),'ink',(0,0,s*17))
        b(H,(s*2.11,15.29,20.95),(1,2.17,1.11),'bone',bottom=.21,v=2)
    b(H,(0,21.26,18.42),(2.73,3.19,.36),'iron',painted=stamp('..*../.***./*.*.*/..*../..*..'))
    return m

def dvergr_smith():
    m=Body('dvergr_smith',37,1.96);b=m.box
    C=m.bone('chest',(0,10,0),'root',(4,13,0))
    H=m.bone('head',(0,23,1.33),C,(-7,-16,3))
    b('root',(0,10,0),(15.06,6.15,11.27),'iron')
    b(C,(0,17,0),(16.54,14.27,11.66),'pine',top=.79)
    b(C,(0,16,5.33),(12.47,13.97,2.75),'hide',(-3,0,0),top=(.71,.89),style='leather')
    b(C,(0,13.06,.88),(17.65,3.23,13.49),'umber',style='leather')
    b(C,(1.6,12.81,7.68),(5.62,3.61,1.81),'bronze',style='rivet')
    b(C,(0,31,-6),(4.48,8.13,4.36),'rust',(-6,0,-13),style='hair')
    face(m,H,(0,28.05,1.11),(13.65,11.67,10.62),'skin','rust','jade',scar=True)
    hair(m,H,(0,27.87,1.3),(13.51,11.54,10.67),'rust',7,bangs=False)
    b(H,(0,31.9,1.39),(15.21,3.71,12.49),'umber',style='leather')
    b(H,(0,26.69,6.96),(4.16,3.64,4.03),'skin',top=.69,v=1)
    b(H,(0,21.92,5.32),(11.82,8.12,6.31),'rust',bottom=.72,style='hair')
    for s,side in sides():
        steps(m,s,(s*4.12,9.44,0),5,(s*13-5,s*9,s*10,8),6.49,'pitch','umber','bronze')
        b(H,(s*3.46,32.13,7.42),(5.81,5.42,3.06),'copper',(0,0,s*7),style='rivet')
        b(H,(s*3.46,32.13,9.08),(4.17,3.78,1.01),'ocean',(0,0,s*7),painted=stamp('.++../.+.../...../....*'))
        b(H,(s*3.42,24.68,8.09),(7.92,2.78,3.12),'flax',(0,0,-s*19),style='hair')
        for j in range(4):
            b(H,(s*2.77,21.34-1.78*j,7.32),(4.26-j*.35,2.87,3.56),'rust' if j!=2 else 'bronze',
              (0,0,(-1)**j*23),style='hair' if j!=2 else 'rim')
        A,E,p=arm(m,s,C,(9.12*s,21.06,0),(5.3,5.28),(-7,8*s,s*24),(-57 if s<0 else -23,-s*18,0),
                  5.85,'pine','skin','hide')
        b(E,(9.12*s,11.55,0),(5.93,2.46,6.58),'iron',style='rivet')
        hand=fist(m,E,p,5.52,'umber','iron',s)
        if s<0:
            w=m.grip(E,hand,(-12,46,16));x,y,z=hand
            b(w,(x,y+.6,z),(1.87,16.83,1.91),'bark',style='wood')
            b(w,(x,y+8,z),(12.31,5.65,5.14),'iron',style='rivet')
            b(w,(x+2.6,y+8,z),(2.45,6.37,5.71),'copper')
            b(w,(x-6.2,y+8,z),(2.1,5.89,5.53),'steel')
        else:
            b(E,(9.12,p[1]-1.78,p[2]+3.77),(4.42,2.97,7.37),'ember',top=.76)
    return m
