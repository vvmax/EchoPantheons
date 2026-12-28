"""Sculpted armor. Author in a 32 unit biped bind pose, then export
each volume relative to the vanilla joint that will drive it.
"""
from math import radians,sin,cos
from .geometry import Body
from .armory import sides, stamp, rivet
from .gear import DYES

bordure=stamp('..x...x...x...x...x...x...x...x../.x.x.x.x.x.x.x.x.x.x.x.x.x.x.x.x./x.+.x.+.x.+.x.+.x.+.x.+.x.+.x.+.x/.x.x.x.x.x.x.x.x.x.x.x.x.x.x.x.x./..x...x...x...x...x...x...x...x..','wine')
knot=stamp('.+.+./+.#.+/.+*+./+.#.+/.+.+.','gilt','jade')
thunder=stamp('...*./..*!./.*!../*!**./..!*./.!*../.*...','steel','storm')
shimmer=stamp('....+.../.+..+.+./..+.+.+./....+...','gilt')
seams=stamp('.+...+...+...+...+...+...+...+...+./.#...#...#...#...#...#...#...#...#.', 'gilt')

def crown(m,n):
    t,r,p,q,g=DYES[n]
    b=m.box
    H=m.bone('head',(0,24,0))
    shell={'norse':'steel','slavic':'pine','japanese':'pitch','egyptian':'ghost','greek':'bronze'}[n]
    # The hat layer extends half a unit beyond the skin.
    b(H,(0,30.97,0),(9.5,3.55,9.5),shell,top=.977,style='steel' if n!='slavic' else 'woven')
    b(H,(0,26.9,-4),(9.46,5.4,1.42),shell,style='scale' if n in ('norse','slavic') else 'panel')
    for s,_ in sides():
        b(H,(s*4.29,27,-.54),(.84,5.48,8.2),shell)
    if n=='norse':
        b(H,(0,32.95,0),(7.7,.8,7.8),'steel',top=.72)
        b(H,(0,29.52,0),(9.85,.85,9.93),'gilt',style='rivet')
        b(H,(0,32.9,0),(1.6,1.36,9.4),'iron',top=.83)
        b(H,(0,31.25,4.76),(1.6,3.51,.7),'steel')
        b(H,(0,28.28,5),(.98,3.97,.41),'steel',bottom=.72)
        rivet(m,H,(0,30.42,5.16),1.81,'gilt','storm')
        for s,_ in sides():
            b(H,(s*3.86,26.57,4.06),(1.9,5.14,1.65),'steel',(0,s*13,0),bottom=.78,painted=thunder)
            b(H,(s*4.85,29.26,1),(1.1,2.4,2.8),'gilt',(15,0,0),bottom=.79)
            for i in range(3):
                x=5
                m.beam(H,(s*x,28.8-i*.15,1-i*.5),(s*(8.46-i*.77),34.2-i*1.63,-1-i*.98),
                       1.42,1.72,'snow',top=(.34,.59),style='rim',v=1-i//2)
            b(H,(s*5.2,29.68,1.68),(.71,1.41,1.1),'storm')
    elif n=='slavic':
        b(H,(0,33.64,0),(8.99,2.27,8.97),'pine',top=.48,style='woven')
        b(H,(0,35.42,0),(4.34,1.74,4.35),'bronze',top=.27)
        b(H,(0,36.73,0),(1.33,1.9,1.34),'gilt',top=.26)
        b(H,(0,31.67,4.72),(1.4,2.52,.38),'bronze')
        b(H,(0,30.03,0),(10.1,1.6,10.05),'fur',style='hair',top=1.03)
        for i in range(8):
            b(H,(i*1.32-4.62,29.69+.22*(i%3),4.97),(1.44,1.62,.95),'fur',
              (0,0,10-i*3),bottom=.57,style='hair',v=i%3-1)
        for s,_ in sides():
            for z in (-1,1):
                m.beam(H,(4.56*s,32.23,4.52*z),(s*1.06,35.7,z*1.09),.65,.67,'bronze')
            b(H,(s*4.59,26.89,-.39),(1.23,5.27,7.73),'pine',bottom=.94,style='woven')
            b(H,(s*4.5,25,1.91),(1.57,1.39,4.28),'linen',painted=bordure,v=2)
            b(H,(s*3.89,26.71,4.18),(1.71,5.08,1.2),'bark',(0,s*16,s*8),bottom=.71,style='woven',painted=knot)
        b(H,(0,24.5,4.43),(8.27,2.1,1.43),'linen',top=1.1,v=2,painted=bordure)
        rivet(m,H,(0,30.64,5.27),2.3,'bronze','jade')
    elif n=='japanese':
        b(H,(0,33.19,0),(8,1.41,8),'pitch',top=.71)
        for x in (-3.13,-1,1,3.13):
            b(H,(x,32.11,.16),(.38,2.1,9.85),'wine',top=1.04)
        for i in range(3):
            y=28.74-i*1.8
            b(H,(0,y,-5.22-i*.42),(10+i*.51,2.15,1.23),'wine',(13,0,0),bottom=1.08)
            for s,_ in sides():
                b(H,(s*(5.24+i*.45),y,-.73-i*.13),(1.24,2.2,9.8+i*.31),'wine',
                  (0,0,s*14),bottom=1.08,style='steel',v=1)
                b(H,(s*(5.23+i*.45),y+.44,-.58-i*.13),(1.45,.31,9.95+i*.31),'pitch',(0,0,s*14))
                for z in (-2.7,.1,2.9):
                    b(H,(s*(5.94+i*.45),y-.33,z),(.32,.68,.44),'gilt')
        b(H,(0,29.72,4.66),(10.17,.82,2.44),'wine',(-8,0,0),style='rim')
        b(H,(0,25.25,4.56),(7.84,3.07,1.27),'wine',bottom=.79,
          painted=stamp('xx...................xx/..xxx.....xxx.....xxx../.....xxxxx...xxxxx...../..___________________../.._+__+__+__+__+__+__../...#______________#..../.....xxxxxxxxxxxxx.....','scarlet'))
        for s,_ in sides():
            b(H,(s*2.99,26.03,5.28),(.71,2.22,.64),'bone',(-18,0,s*12),top=.14,v=1)
            m.link(H,[(s*.6,30,5.63,1.61,.91),(s*4.68,31.6,5.37,1.37,.91),
                      (s*6.79,34.99,4.74,.61,.54),(s*7.26,36.91,4.21,.17,.23)],'gilt')
        rivet(m,H,(0,30.85,5.94),2.23,'gilt','ember')
    elif n=='egyptian':
        b(H,(0,31.86,-.42),(11.52,3.4,10.64),'ghost',top=.78)
        b(H,(0,29.77,0),(9.88,1.14,9.94),'gilt',painted=seams)
        b(H,(0,31.27,4.77),(10.51,.57,.45),'gilt')
        b(H,(0,32.73,4.55),(9.79,.56,.45),'gilt')
        for s,_ in sides():
            for i in range(7):
                x=5.01+.41*min(i,3)-.35*max(0,i-3)
                for j,mat in enumerate(('ghost','gilt')):
                    z=.21 if i<4 else .61
                    b(H,(s*x,32.28-i*1.54-j*.83,z),(2.2,.96 if not j else .78,9.48-i*.08),mat,
                      (0,s*1,0),shift=(s*(-.26 if i<3 else .25),0),v=int(j==0)-int(i%2==1))
            b(H,(s*4.68,24.51,4.06),(2.13,3.04,1.89),'gilt',bottom=.89,
              painted=stamp('xxxxx/sssss/*****/xxxxx/sssss/*****/xxxxx','gilt','ghost'))
        b(H,(0,30.45,5.04),(.89,2.23,.86),'gilt')
        b(H,(0,32.77,5.12),(2.38,3.7,1.25),'gilt',bottom=.52,top=.8)
        b(H,(0,33.74,5.62),(1.9,1.65,1.14),'gilt',(24,0,0),painted=stamp('...../s...s/!...!/.....','gilt','jade'))
        rivet(m,H,(0,32.1,5.78),1,'gilt','jade')
    else:
        b(H,(0,33.31,-.15),(8.33,1.34,8.44),'bronze',top=.68)
        b(H,(0,34.1,-.53),(1.8,.91,8.72),'gilt',top=.78)
        b(H,(0,29.46,0),(9.95,.87,10.13),'gilt',style='steel')
        b(H,(0,27.92,5.02),(1.32,4.04,.71),'bronze',bottom=.67)
        for s,_ in sides():
            b(H,(s*2.64,29.24,4.91),(4.18,.74,.66),'bronze',(0,0,s*13),v=1)
            b(H,(s*3.39,25.07,4.29),(2.69,4.11,1.37),'bronze',(0,s*10,s*7),bottom=.87,
              painted=stamp('...+../...++./..o+../..+.../..*.../..*.../.***../.**...','gilt','verdigris',mirror=s==1))
            for i in range(5):
                b(H,(s*4.83,29.49+.18*i,i*1.51-3.1),(.48,1.03,1.98),'verdigris',(-28,0,0),top=.62,v=i%2)
        for i in range(9):
            a=31*(i-4)/2
            c=cos(radians(a));z=sin(radians(a))
            b(H,(0,30.2+5.88*c,-1.11+5.92*z),(1.63,4.6,1.95),'scarlet',(a,0,0),bottom=(.67,.61),v=i%3-1)
            b(H,(0,30.2+7.82*c,-1.11+7.9*z),(1.69,.99,2.19),'wine',(a,0,0),v=1)
        m.link(H,[(0,33,-5,1.7,2.56),(0,30.52,-7.33,1.52,1.53),(0,26.16,-7.91,.73,.68)],'wine')

def cuirass(m,n):
    t,r,p,q,g=DYES[n]
    b=m.box
    C=m.bone('body',(0,24,0))
    cloth=['hide','pine','pitch','pearl','wine'][list(DYES).index(n)]
    b(C,(0,18.79,0),(9.14,10.96,5.24),cloth,bottom=.97,style='woven',v=2 if n=='egyptian' else 0)
    if n=='norse':
        b(C,(0,18.67,0),(9.39,10.62,5.47),'iron',style='scale')
        b(C,(0,20.44,0),(9.67,5.98,5.84),'steel',bottom=.94,style='rivet')
        for s,_ in sides():
            b(C,(s*2.33,21.22,2.96),(4.13,3.98,.55),'steel',(0,s*5,0),bottom=.8,painted=thunder)
            m.beam(C,(s*4.49,24.36,3.19),(s*.59,21.45,3.69),2.54,1.84,'snow',style='hair',top=.72)
            m.beam(C,(s*4.06,24.15,-2.36),(s*.32,21.52,-3.15),2.48,1.41,'snow',style='hair',top=.79)
            for i in range(3):
                b(C,(s*(1.76+i*1.16),21.28+i*.74,3.91),(1.75,3.07,1.26),'snow',(0,s*6,-s*9),bottom=.38,v=i%2,style='hair')
        for s in (-1,1):
            m.beam(C,(3.86,22.72,3.52*s),(-3.78,14.33,3.01*s),1.53,.61,'hide',style='leather')
        rivet(m,C,(0,20.51,3.94),2.24,'gilt','storm')
        rivet(m,C,(-2.87,15.46,3.34),.75,'bronze','storm')
    elif n=='slavic':
        for s,_ in sides():
            m.beam(C,(s*3.43,23.9,2.83),(0,19.65,2.9),1.83,.56,'linen',painted=bordure,v=2)
            for i in range(4):
                b(C,(s*3.97,21.43-i*1.86,2.27),(1.88,2.44,1.05),'bark',(0,s*22,s*7),bottom=.8,style='leather')
                b(C,(s*3.77,21.38-i*1.86,2.89),(.53,.53,.42),'bronze',(0,0,45))
        b(C,(0,17.42,2.74),(2.14,6.51,.49),'linen',painted=bordure,v=2)
        b(C,(0,20.88,-2.82),(7.22,5.58,.65),'pine',bottom=.47,
          painted=stamp('....+...+..../.x..+.*.+..x./.++.+*+*+.++./...+++*+++.../..x..+*+..x../.....+*+...../...xx.+.xx...','linen','jade'))
        rivet(m,C,(0,19.72,3.41),2.44,'bronze','jade')
    elif n=='japanese':
        for i in range(4):
            b(C,(0,21.71-2.16*i,0),(9.74-i*.11,2.39,5.99-i*.1),'wine',top=.95,style='steel',painted=seams)
            b(C,(0,20.88-2.16*i,0),(9.88-i*.11,.4,6.12-i*.1),'pitch')
        for s,_ in sides():
            b(C,(s*3.2,22,0),(1.33,4.27,6.45),'indigo',(0,0,-s*7),style='woven')
            b(C,(s*3.11,21.04,3.23),(1.12,.97,.55),'gilt')
            m.beam(C,(s*4.1,20.87,-3.17),(-s*4.1,15,-3.17),.86,.51,'indigo',style='woven')
        rivet(m,C,(0,20.12,3.36),2.85,'gilt','scarlet')
        for z in (-1,1):rivet(m,C,(0,17.76,3.12*z),1.14,'gilt','sun')
    elif n=='egyptian':
        for i in range(4):b(C,(0,19.09-i*1.59,0),(9.31+i*.02,1.74,5.45+i*.019),'linen',(0,0,6-i*3),v=2)
        for i,mat in enumerate(('gilt','ghost','jade','gilt','ghost','gilt')):
            for s,_ in sides():
                y=23.45-i*1.04
                m.beam(C,(s*4.28,y+.91,2.95),(-s*.41,y-.92,3.16+s*.009),1.14,.6,mat,painted=seams if i%2 else None)
                m.beam(C,(s*4.28,y+.91,-2.95),(-s*.41,y-.92,-3.13+s*.009),1.14,.6,mat)
        rivet(m,C,(0,18.4,3.66),2.63,'gilt','jade')
        b(C,(0,16.33,3.22),(.72,2.37,.7),'gilt')
    else:
        b(C,(0,18.72,0),(9.57,9.52,5.87),'bronze',bottom=.93,style='steel')
        for s,_ in sides():
            b(C,(s*2.32,20.36,2.91),(4.63,4.09,1.02),'bronze',(0,0,-s*6),bottom=.78,top=.93)
            b(C,(s*2.28,20.45,-2.91),(4.44,5.92,.74),'bronze',(0,0,-s*7),bottom=.65)
            m.beam(C,(s*3.78,23.65,3.21),(0,22.08,3.41),1,.71,'gilt')
            for i in range(2):
                b(C,(s*1.57,17.31-i*1.9,2.94),(3.1,1.8,.74),'bronze',(0,0,-s*3),bottom=.89)
        rivet(m,C,(0,21.85,3.56),1.84,'gilt','verdigris')
        b(C,(-3.43,22.02,0),(2.74,4.29,7.19),'wine',style='woven',bottom=.87)
        b(C,(-2.87,18.22,-3.22),(3.84,10.62,.91),'wine',(9,0,-6),style='woven')
        rivet(m,C,(-3.33,21.01,3.74),1.83,'gilt','jade')
    for s,side in sides():
        A=m.bone(side+'_arm',(5*s,22,0))
        x=s*6
        if n=='norse':
            b(A,(x,18.12,0),(4.87,11.44,4.82),'iron',style='scale')
            b(A,(x,21.97,0),(5.76,4.89,6.18),'steel',top=.95,style='rivet',painted=thunder)
            for i in range(4):
                b(A,(x+s*(.71+i*.49),24.52-i*.44,2.13-i*1.37),(2.64,3.99,3.13),'snow',
                  (5,i*6,s*17),bottom=.63,style='hair',v=i%3-1)
            b(A,(x,15.26,0),(5.22,4.78,5.25),'hide',style='leather')
            b(A,(x,15.58,2.42),(3.37,4.89,1.11),'steel',bottom=.81,painted=thunder)
        elif n=='slavic':
            b(A,(x,18.38,0),(4.76,11.67,4.89),'pine',style='woven')
            b(A,(x,16.81,0),(4.96,2.81,5.09),'linen',v=2,painted=bordure)
            b(A,(x,14.35,0),(5.01,2.97,5.26),'bark',style='leather')
            for i in range(3):
                b(A,(x+s*.2,23.04-i*1.71,0),(5.72,2.47,5.78),'bark',(0,0,s*9),top=.89,v=1,style='leather',painted=seams)
                b(A,(x+s*.2,22.24-i*1.71,0),(5.82,.38,5.82),'bronze',(0,0,s*9))
            rivet(m,A,(x,14.46,2.79),1.02,'bronze','leaf')
        elif n=='japanese':
            b(A,(x,18.29,0),(4.81,11.41,4.89),'pitch',style='scale')
            for i in range(4):
                b(A,(x+s*(.64+i*.24),23.44-i*1.76,0),(5.72,2.04,6.11),'wine',
                  (0,0,s*8),top=.92,style='steel',v=1,painted=seams)
                b(A,(x+s*(.64+i*.24),22.72-i*1.76,0),(5.77,.38,6.14),'pitch',(0,0,s*8))
            b(A,(x,15.23,0),(5.31,4.59,5.35),'pitch',style='rivet')
            b(A,(x,15.5,2.69),(3.84,3.86,.51),'wine',bottom=.76,style='armor')
        elif n=='egyptian':
            b(A,(x,22.25,0),(5.12,3.91,5.48),'gilt',painted=shimmer)
            for i in range(2):
                b(A,(x,23.43-i*1.66,0),(5.32,.81,5.56),'ghost',style='sash')
                b(A,(x,18.87-i*5.42,0),(4.92,1.12,4.94),'gilt')
            b(A,(x,15.45,0),(5.04,3.28,5.07),'gilt',style='rivet')
            b(A,(x,15.45,0),(5.19,1.77,5.21),'ghost')
            rivet(m,A,(x,15.45,2.73),1.55,'gilt','jade')
        else:
            b(A,(x,22.55,0),(5.51,3.64,5.73),'wine',style='woven')
            for i in range(4):
                b(A,(x-1.88+i*1.26,20.47,2.29),(1.17,3.96,1.05),'hide',(8,0,0),bottom=.8)
                b(A,(x-1.88+i*1.26,19.07,2.99),(.91,.53,.51),'bronze')
            b(A,(x,22.78,0),(5.78,2.73,6.42),'bronze',top=.88,painted=shimmer)
            b(A,(x,15.46,0),(5.19,5.18,5.26),'bronze',bottom=.93,style='rivet')
            b(A,(x,16.92,0),(5.3,.81,5.41),'verdigris',style='scale')
        b(A,(x,13.21,0),(5.25,.84,5.43),r)

def tassets(m,n):
    t,r,p,q,g=DYES[n]
    b=m.box
    C=m.bone('body',(0,24,0))
    web={'norse':'hide','slavic':'wine','japanese':'indigo','egyptian':'ghost','greek':'hide'}[n]
    b(C,(0,13.07,0),(9.83,2.38,6.12),web,style='leather',painted=seams)
    for y in (12.07,14.07):b(C,(0,y,0),(9.93,.36,6.17),r)
    rivet(m,C,(0,13.12,3.32),1.99,r,g)
    if n=='slavic':
        for s in (-1,1):
            b(C,(s*1.41,10.94,3.09),(1.63,5.19,.54),'wine',(7,0,s*13),painted=bordure)
        b(C,(3.69,11.38,.13),(3.39,3.24,4.27),'hide',bottom=.81,style='leather')
        b(C,(4.26,12.19,.17),(2.77,1.94,4.51),'bark',bottom=.86)
        b(C,(5.62,11.65,0),(.39,.93,.91),'bronze',(45,0,0))
    if n=='egyptian':
        b(C,(0,9.71,3.03),(4.36,5.94,.53),'gilt',(-6,0,0),bottom=.43)
        b(C,(0,9.95,3.33),(3.32,5.14,.42),'ghost',(-6,0,0),bottom=.45,painted=stamp('..+++../...+.../.+.+.+./..+.+../...+.../..+++../...+...','gilt'))
    for s,side in sides():
        x=1.98*s;z=.018*s
        L=m.bone(side+'_leg',(s*1.9,12,0))
        cloth={'norse':'hide','slavic':'pine','japanese':'pitch','egyptian':'linen','greek':'wine'}[n]
        b(L,(x,6.62+s*.013,z),(4.64,10.92,4.73),cloth,style='woven',v=2 if n=='egyptian' else -1)
        if n=='norse':
            b(L,(x,9.41,z),(4.74,5.31,5.1),'iron',style='scale')
            b(L,(x+s*1.42,9.45,z),(2.24,4.79,5.32),'steel',(0,0,s*6),style='rivet',bottom=.86)
            b(L,(x,6.79,z+2.42),(3.73,2.82,1.02),'steel',bottom=.68,painted=thunder)
        if n=='slavic':
            b(L,(x,8.85,z),(4.89,6.78,4.97),'pine',top=.95,style='woven')
            b(L,(x,6.98+s*.019,z),(5.01,2.3,5.13),'linen',v=2,painted=bordure)
            b(L,(x,5.79+s*.019,z),(5.11,.45,5.28),'wine')
            b(L,(s*4.31,9.52,z),(1.09,4.53,4.71),'bark',(0,0,s*7),bottom=.91,style='leather')
        if n=='japanese':
            for j in range(3):
                y=11.4-j*1.99+s*.021
                b(L,(x+s*.43,y,z),(4.92,2.22,5.59),'wine',top=.91,style='steel',painted=seams)
                b(L,(x+s*.43,y-.81,z),(5.01,.32,5.66),'pitch')
                b(L,(s*(4.68+j*.41),y,z),(1.39,2.33,4.28),'wine',(0,0,s*16),top=.89,v=1,style='steel')
        if n=='egyptian':
            b(L,(x,9.34+s*.015,z),(5.16,6.1,5.38),'pearl',v=2,style='woven',top=.93)
            b(L,(x,7.36+s*.014,z),(5.22,.84,5.49),'ghost')
            b(L,(x,6.56+s*.014,z),(5.28,.64,5.55),'gilt')
            for j in range(3):
                b(L,(s*(1.16+j*1.33),9.78,z+2.67),(.91,4.36,.41),'linen',v=2,style='woven')
        if n=='greek':
            b(L,(x,9.19+s*.016,z),(4.85,5.87,5.21),'wine',top=.94,style='woven')
            for a in range(3):
                for f in (-1,1):
                    b(L,(s*(.83+a*1.38),9.78,z+f*2.7),(1.29,4.98,.59),'bronze',(f*5,0,0),bottom=.75,
                      painted=stamp('.+./.../.#./.../.+.','gilt'))
            for a in range(3):
                b(L,(s*4.66,9.65,1.65*(a-1)),(.74,4.72,1.51),'bronze',(0,0,7*s),bottom=.81)

def boots(m,n):
    t,r,p,q,g=DYES[n]
    b=m.box
    for s,side in sides():
        x=s*2.11
        z=s*.023
        L=m.bone(side+'_leg',(s*1.9,12,0))
        shoe='hide' if n not in ('egyptian','japanese') else ('linen' if n=='egyptian' else 'pitch')
        b(L,(x,2.92,z),(4.87,5.32,4.99),shoe,style='leather',v=int(n=='egyptian'))
        b(L,(x,.39+s*.012,z+.46),(5.14,.96,6.22),'pitch',v=-1)
        b(L,(x,1.29+s*.014,z+2.13),(5.06,1.74,2.56),shoe,top=.9)
        b(L,(x,.83+s*.014,z+.51),(5.19,.32,6.3),r)
        if n=='norse':
            b(L,(x,1.31,z+2.42),(4.95,1.42,2.27),'steel',top=.92)
            b(L,(x,4.77+s*.022,z),(5.19,1.27,5.32),'snow',style='hair',top=1.02)
            for i in range(3):
                b(L,(x+s*1.36*(i-1),4.63+.23*(i%2),2.52),(1.51,1.98,.87),'snow',
                   (0,0,s*(6-i*8)),bottom=.6,v=i%2,style='hair')
            b(L,(x,2.97,z),(5.08,.93,5.26),'steel',style='rivet',painted=seams)
        elif n=='slavic':
            b(L,(x,3.48,z),(4.99,3.51,5.16),'pine',style='woven')
            b(L,(x,4.26+s*.014,z),(5.11,1.67,5.29),'linen',painted=bordure,v=2)
            b(L,(x,1.41,z+2.54),(4.97,1.47,2.19),'bark',top=.91,v=1)
            b(L,(x,2.69+s*.019,z),(5.18,.74,5.31),'bark')
        elif n=='japanese':
            for i in range(3):
                b(L,(x,5.21-i*1.31,z+2.47),(3.69,1.52,1.04),'wine',top=.86,style='steel',painted=seams)
            for i in range(2):
                b(L,(x,4.51-i*2.01+s*.017,z),(5.11,.7,5.22),'indigo',(7,0,s*(7-i*14)),v=1)
        elif n=='egyptian':
            b(L,(x,3.69+s*.016,z),(5.21,3.96,5.28),'gilt')
            for i in range(2):
                b(L,(x,5.11-i*1.38+s*.018,z),(5.31,.64,5.36),'ghost',style='woven')
            rivet(m,L,(x,3.61,z+2.79),1.62,'gilt','jade')
            b(L,(x,1.39,z+2.41),(4.93,1.41,2.33),'gilt',top=.91)
        else:
            b(L,(x,4.18+s*.013,z),(5.1,3.88,5.16),'bronze',style='rivet')
            b(L,(x,5.26,z+2.32),(3.94,3.35,1.55),'bronze',bottom=.66,painted=stamp('..*../.*.*./..*../.*...','gilt','verdigris'))
            for i in range(2):
                b(L,(x,1.52,2.94+i*.09),(.81,3.29,.87),'wine',(20,0,59-i*118))

def stand():
    """Carved display figure. Keep all six parts on the same joints as the armour."""
    m=Body('exhibit/stand',31,2.4)
    head=m.bone('head',(0,24,0))
    chest=m.bone('body',(0,24,0))
    b=m.box
    b(head,(0,28,0),(7.84,7.94,7.87),'bark',style='wood')
    b(head,(0,27.05,3.8),(7.26,4.7,.45),'hide',bottom=.81)
    b(head,(0,27.56,4.06),(6.94,1.98,.14),'pitch',bottom=.9)
    b(head,(0,25.7,4.06),(1.55,1.8,.24),'copper',bottom=.73)
    b(head,(0,25.08,4.22),(1.05,.34,.18),'gilt')
    b(chest,(0,18.02,0),(7.93,11.96,3.98),'bark',style='wood')
    for s,side in sides():
        b(head,(s*1.72,27.57,4.18),(1.44,.47,.19),'sun')
        b(head,(s*2.52,26.36,4.08),(.61,.43,.18),'gilt')
        b(head,(s*2.52,25.65,4.08),(.61,.91,.18),'copper',bottom=.45)
        arm=m.bone(side+'_arm',(5*s,22,0))
        b(arm,(s*6,18.03,0),(3.91,11.77,3.91),'bark',style='wood',v=1)
        b(arm,(s*6,12.66,1.97),(3.35,.67,.23),'umber')
        b(arm,(s*6,13.87,1.97),(3.57,.82,.22),'bronze')
        leg=m.bone(side+'_leg',(1.9*s,12,0))
        b(leg,(s*1.98,6,0),(3.89,11.95,3.9),'umber',style='wood')
    m.export()

def generate():
    from .fallback import layers
    stand()
    for n in DYES:
        builds={}
        for piece,build in (('helmet',crown),('chestplate',cuirass),('leggings',tassets),('boots',boots)):
            m=Body('worn/'+n+'_'+piece,31,3)
            build(m,n)
            m.export()
            builds[piece]=m
        layers(n,builds)

if __name__=='__main__':generate()
