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
