"""The Nile pantheon. Animal profiles, segmented collars and layered linen."""
from math import cos,sin,pi,radians,degrees
from .geometry import Body
from . import missiles
from .armory import (Grip,sides,stamp,rivet,sobek_spear,lion_blade,uas_staff,
                      ra_staff,guardian_shield)
from .pigments import color,emblem
from .details import arm,steps,fist,hair,face,links,rim,ribbon,star,feather,wing,disk

def usekh(m,B,p,w,d,n=13,gem='ice',band='ocean',size=1):
    """Broad collar. Three individual bands of beads follow the clavicles."""
    x,y,z=p
    for j in range(3):
        for i in range(n):
            t=(i-(n-1)*.5)*pi/n
            r=w-(2-j)*1.13*size
            h=y-(1.14+j*.96)*cos(t)*size
            u=x+r*sin(t)
            v=z+cos(t)*(d+j*.82*size)
            m.box(B,(u,h,v),(r*pi/n*1.12,1.51*size,2.18*size),
                  'gilt' if j==0 or (i+j)%3==0 else band if j==1 else gem,
                  (11,degrees(t),degrees(t)*.18),bottom=.78)
    rivet(m,B,(x,y-3.57*size,z+d+2.03*size),3.12*size,'gilt',gem)
    m.box(B,(x,y-1.11*size,z-d-1.26*size),(w*1.52,2.77*size,3.26*size),band,style='rivet')
    m.box(B,(x,y-1.18*size,z-d-2.67*size),(w*1.33,.81*size,1.26*size),'gilt')
    m.box(B,(x,y-2.11*size,z-d-2.71*size),(3.73*size,3.73*size,1.64*size),'gilt',(0,0,45))
    m.box(B,(x,y-2.11*size,z-d-3.42*size),(2.14*size,2.14*size,1.11*size),gem,(0,0,45))
def ankh(m,B,p,scale=1):
    g=Grip(m,B,p,scale)
    g.box(0,-2.36,0,1.76,8.34,1.69,'gilt',bottom=(1.34,.9))
    g.box(0,.39,0,7.63,1.74,1.73,'gilt',top=(.82,.85))
    rim(m,B,g.p(0,3.54,0),2.71*scale,1.37*scale,1.69*scale,'gilt',count=10)
    g.gem(0,.33,.92,1.71,'bronze','jade')
def eye(m,B,p,s,size=1,shade='ink',glow='sun',*,tilt=14):
    g=Grip(m,B,p,size)
    g.box(0,0,0,3.52,2.12,1.37,shade,(0,0,s*tilt))
    g.box(0,.02,.69,2.77,1.25,.84,glow,(0,0,s*tilt),top=(1.17,.77))
    g.box(-s*.36,0,1.07,.59,1.33,.41,'ink',(0,0,s*7))
    g.bar((s*1.37,.49,.21),(s*3.47,1.93,-2.11),.97,.94,shade,top=.47)
    g.bar((s*1.27,-.32,.19),(s*1.84,-2.67,.24),.83,.77,shade,top=.29)
def crook(m,W,p,sz=1):
    g=Grip(m,W,p,sz)
    g.haft(-20.33,14.54,'gilt','ocean',1.68)
    for i in range(4):g.box(0,5.94+2.64*i,0,1.81,1.18,1.87,'ocean')
    g.box(0,14.14,0,2.73,2.94,2.61,'gilt',bottom=.69)
    for j in range(7):
        a,b=j*pi*.17,(j+1)*pi*.17
        g.bar((-4.33+4.33*cos(a),15.34+5.33*sin(a),0),(-4.33+4.33*cos(b),15.34+5.33*sin(b),0),
              1.99,2.33,'ocean' if j%2==0 else 'gilt')
    g.gem(-8,12.41,0,2.92,'gilt','ice')

def judgement(m):
    # The beam pivots on the central eye. Both suspension points inherit its
    # position but counter-rotate the ropes to stay vertical.
    x=39
    b=m.box
    C=m.bone('balance',(x,0,1.31),'root',(0,-9,0))
    b(C,(x,2,1.31),(17,4,11),'ink',top=.72,style='basalt')
    b(C,(x,4.41,1.31),(12.47,1.69,8.31),'bronze',style='rim')
    b(C,(x,18,1.31),(3.38,29,3.54),'ocean',bottom=1.37,style='rivet')
    for y in (6,9,24,28):b(C,(x,y,1.31),(4.36,1.37,4.24),'gilt')
    ankh(m,C,(x,37.51,1.31),1.09)
    D=m.bone('balance_arm',(x,30.36,1.31),C)
    b(D,(x,30.36,1.31),(33.71,2.38,2.43),'gilt',style='rim')
    b(D,(x,30.36,2.47),(30.62,.76,.64),'ink',style='rivet')
    b(D,(x,30.36,4.14),(5.97,5.97,2.64),'bronze',(0,0,45))
    b(D,(x,30.36,5.61),(4.07,4.07,1.14),'ice',(0,0,45),style='shine')
    for s,side in sides():
        p=x+s*14.64;v=1.31
        B=m.bone(side+'_scale',(p,30.36,v),D)
        b(D,(p,30.36,v),(3.03,4.39,3.04),'gilt',style='rim')
        b(B,(p,13.07,v),(10.71,2.72,10.76),'bronze',bottom=.53)
        b(B,(p,14.61,v),(11.38,.86,11.38),'gilt',style='rim')
        b(B,(p,14.79,v),(9.08,.87,9.08),'ocean')
        for q,_ in sides():
            for j in (-1,1):
                m.beam(B,(p,29.42,v),(p+q*5.31,15.14,v+j*4.77),.43,.44,'flax')
                b(B,(p+q*5.31,15.14,v+j*4.77),(1.24,1.27,1.17),'gilt')
        if s>0:
            b(B,(p,18.19,v),(5.33,5.41,5.12),'wine',top=.82,bottom=.61,style='polish')
            b(B,(p,20.83,v),(2.47,1.18,2.67),'gilt',style='rim')
            ankh(m,B,(p,18.46,v+2.56),.35)
        else:
            m.beam(B,(p-2,15.01,v),(p+1.12,26.06,v),.58,.65,'gilt')
            for j in range(5):
                b(B,(p-1.11+j*.48,18.38+j*1.52,v),(3.94-.36*j,2.81,1.6),'snow',
                    (0,0,27-j*9),top=.52,style='plume',v=j%2)

def anubis():
    m=Body('anubis',54,1.71);b=m.box
    judgement(m)
    C=m.bone('chest',(0,20,0),'root',(3,13,-1))
    H=m.bone('head',(0,34,.48),C,(-5,-19,1))
    b('root',(0,17.33,0),(11.82,6.91,8.37),'snow')
    b(C,(0,26.61,0),(13.74,14.48,8.71),'ink',bottom=(.67,.73),style='skin')
    b(C,(0,32.86,.11),(7.03,5.66,6.16),'pitch')
    b(C,(0,21,0),(11.43,3.76,8.41),'ocean',style='panel')
    b(C,(0,19.51,0),(12.47,1.11,9.12),'gilt')
    b(C,(0,22.07,0),(11.89,1.01,8.54),'gilt')
    b('root',(0,13.61,5.21),(6.38,11.38,1.48),'ocean',(-8,0,0),bottom=(.43,.68),style='woven')
    for j in range(5):b('root',(0,16.86-j*1.82,6.04+j*.24),(5.43-.43*j,.82,.62),'gilt')
    rivet(m,C,(0,20.87,4.87),3.62,'gilt','jade')
    usekh(m,C,(0,32.28,.61),8.06,3.54,gem='ice')
    for s,side in sides():
        steps(m,s,(s*3.41,18.42,0),9.33,(-6+11*s,11*s,6*s,9),4.61,'pitch','ink','gilt',toe=s*11)
        b('root',(s*4.32,15.46,0),(5.29,8.68,9.51),'bone',(4,0,s*24),top=(.66,.88),style='woven',v=2)
        for j in range(3):
            b('root',(s*(2.61+j*1.76),14.9+j*.63,4.58-j*.37),(1.81,10.36-j*1.33,1.56),
              'snow',(-7,s*11,s*(13+j*5)),style='sash',v=2-j%2)
        A,E,p=arm(m,s,C,(7.61*s,30.73,0),(7.22,7.41),(-9 if s<0 else -14,s*13,s*15),
            (-47 if s<0 else -79,-s*19,-s*12),4.12,'pitch','ink','gilt')
        b(A,(s*7.61,29,0),(5.31,5.52,6.24),'pitch',top=.72,style='skin')
        b(A,(s*7.61,26.84,0),(5.28,1.78,5.87),'gilt',style='rim')
        b(E,(s*7.61,19.27,0),(4.34,6.47,5.31),'gilt',bottom=.81,style='rim')
        for j in range(2):b(E,(s*7.61,18.32+j*2.08,0),(4.43+j*.16,.67,5.52),'ocean')
        hand=fist(m,E,p,3.83,'ink',s=s)
        if s<0:crook(m,m.grip(E,hand,(-6,13,9)),hand,.93)
        else:
            W=m.grip(E,hand,(0,14,-16),'ankh')
            ankh(m,W,(hand[0],hand[1]+4.64,hand[2]),1.06)
    # A long, narrow wedge below the cheek line. Tall tapering ears with inset lapis.
    b(H,(0,39.01,1.74),(10.04,9.91,10.67),'ink',top=.79,style='pelt')
    b(H,(0,39.88,-1.13),(11.79,10.24,8.44),'pitch',top=.72,style='sash')
    b(H,(0,37.58,8.24),(6.24,4.93,9.03),'ink',(11,0,0),top=(.71,.86))
    b(H,(0,36.69,13.37),(4.29,3.32,5.24),'pitch',(4,0,0),top=.76)
    b(H,(0,37.24,15.76),(4.53,2.81,2.24),'ink',bottom=.69,v=-1)
    J=m.bone('jaw',(0,36.27,5.37),H)
    b(J,(0,34.81,10.12),(4.18,1.67,10.41),'ink',(3,0,0),bottom=.67)
    b(J,(0,34.22,9.29),(3.44,1.06,10.27),'gilt',(3,0,0),bottom=.64)
    for s,side in sides():
        eye(m,H,(s*3.03,39.57,6.76),s,1.03,'gilt','sun')
        b(H,(s*3.33,47.02,.52),(4.54,14.84,4.06),'ink',(-6,0,-s*13),top=(.21,.43))
        b(H,(s*3.37,47.18,1.37),(2.87,11.62,3.02),'ocean',(-6,0,-s*13),top=(.18,.52))
        b(H,(s*2.79,44.41,.84),(4.16,1.24,4.14),'gilt',(-6,0,-s*13))
        b(H,(s*5.13,36.67,1.36),(3.15,10.77,7.26),'ocean',(2,0,s*8),bottom=.76,style='sash')
        for j in range(3):b(H,(s*(4.97+.19*j),39.37-2.37*j,1.43),(3.18,.81,7.38),'gilt',(2,0,s*9))
        b(H,(s*2.14,35.87,12.38),(1.12,1.91,.86),'bone',bottom=.26,v=2)
    b(H,(0,42.23,1.17),(10.46,1.33,10.97),'gilt')
    rivet(m,H,(0,42.14,7),2.71,'bronze','jade')
    return m

def croc_head(m,H,p,sz=1,wild=False):
    g=Grip(m,H,p,sz)
    mat='moss' if wild else 'scale'
    dark='peat' if wild else 'verdigris'
    g.box(0,0,0,14.41,8.48,12.58,mat,top=(.73,.79),style='scale')
    g.box(0,-.57,9.12,10.64,4.37,14.74,mat,(4,0,0),top=(.74,.94),style='scale')
    g.box(0,-.44,15.78,10.22,4.38,4.87,dark,top=(.76,.81),style='scale')
    g.box(0,-2.61,10.63,9.73,1.36,14.56,'wine',bottom=.81,v=-1)
    J=m.bone('jaw',g.p(0,-2.17,1.03),H,(-4,0,0))
    k=Grip(m,J,p,sz)
    k.box(0,-4.42,8.81,10.94,3.33,18.48,mat,bottom=(.77,.87),style='scale')
    k.box(0,-3.39,10.41,8.62,1.48,14.43,'wine')
    k.box(0,-5.63,10.11,8.22,1.96,15.74,'bone',bottom=.67,style='scale')
    for s,side in sides():
        g.box(s*4.44,2.89,2.11,5.62,5.39,8.17,dark,top=.67,style='scale',v=-1)
        eye(m,H,g.p(s*4.29,3.21,6.09),s,sz*.98,'peat' if wild else 'ink','sun')
        g.box(s*3.23,1.47,16.22,2.61,1.87,3.12,'peat',top=.72)
        g.box(s*3.11,2.33,16.78,1.29,.62,1.26,'ink')
        for j in range(5):
            g.box(s*4.83,-3.03,5.11+j*2.88,1.47,3.39-j%2,1.36,'bone',bottom=.14,v=1)
            k.box(s*5.19,-3.54,6.31+j*2.81,1.41,2.28+j%2,1.47,'bone',top=.13,v=2)
        for j in range(2):
            g.box(s*(1.11+j*2.44),-3.11,17.92,1.56,2.42+j*.81,1.33,'bone',bottom=.13,v=1)
            k.box(s*(2.11+j*2.29),-3.7,18.01,1.19,2.21+j*.66,1.31,'bone',top=.14,v=2)
    return J

def croc_tail(m,B,p,sz,mat):
    root=Grip(m,B,p,sz);parent=B
    for j in range(3):
        q=root.p(0,-j*1.23,-j*9)
        T=m.bone('tail_'+str(j),q,parent,(-5+j*3,-7+j*11,0))
        g=Grip(m,T,q,sz)
        g.box(0,-.64,-4.41,9.13-j*2.54,9.42,8.47-j*2.49,mat,(-98,0,0),
              top=(.71,.71) if j<2 else (.17,.27),style='scale')
        for i in range(3):
            g.box(0,3.61-j*1.16-i*.55,-i*3.11,2.57-j*.57,3.63-j*.61,3.12,'peat',
                  (-31,0,0),top=.31,style='scale')
        parent=T

def sobek():
    m=Body('sobek',52,1.36);b=m.box
    C=m.bone('chest',(0,17,0),'root',(14,-16,1))
    H=m.bone('head',(0,34,2.91),C,(-17,11,-4))
    b('root',(0,14.51,0),(16.47,7.88,12.12),'verdigris',bottom=.74,style='scale')
    b(C,(0,26,0),(21.89,18.53,14.21),'scale',bottom=.67,style='scale')
    b(C,(0,24.07,5.76),(11.64,13.33,4.73),'moss',bottom=.68,style='scale',v=2)
    b(C,(0,31.61,0),(16.41,8.6,13.07),'scale',top=.72,style='scale')
    usekh(m,C,(0,32.01,.71),11.03,6.21,17,'jade','ocean',1.31)
    b(C,(0,18.36,.74),(17.89,3.39,13.76),'bronze',style='rivet')
    b('root',(0,13.81,6.16),(9.71,11.67,3.24),'bone',(-14,0,0),bottom=.61,style='woven',v=2)
    b('root',(0,13.81,7.56),(4.13,11.53,1.76),'ocean',(-14,0,0),bottom=.61,style='sash')
    rivet(m,C,(0,18.36,7.78),4.47,'gilt','jade')
    croc_tail(m,'root',(0,14.71,-4.73),1.03,'scale')
    for s,side in sides():
        steps(m,s,(s*4.97,15.18,0),7.61,(-19+s*14,17*s,13*s,24),6.96,'scale','scale','gilt','verdigris',toe=s*22)
        for j in range(3):
            b('root',(s*(5.83+j*.56),16.33-j*1.83,.41),(7.13,3.36,12.34),'verdigris' if j%2 else 'ocean',
              (-5,0,s*13),top=.83,style='panel')
            b(C,(s*4.17,24.37+j*3.31,-6.61),(3.67,4.61,6.17),'peat',(-27,0,s*18),bottom=.47,style='scale')
        A,E,p=arm(m,s,C,(s*11.51,30.23,0),(8.33,7.41),(-19 if s<0 else -6,s*8,s*27),
            (-65 if s<0 else -17,-s*4,-s*9),6.41,'scale','verdigris','gilt')
        b(A,(s*11.63,29.52,0),(8.41,8.61,9.54),'scale',top=.72,style='scale')
        b(A,(s*11.57,26.36,.31),(8.84,2.57,9.83),'gilt',style='rim')
        b(E,(s*11.51,18.38,0),(6.91,6.24,7.91),'ocean',bottom=.79,style='scale')
        for j in range(2):b(E,(s*11.51,17.18+j*2.61,0),(6.87+j*.23,1.11,7.92+j*.14),'gilt')
        hand=fist(m,E,p,5.82,'scale','gilt',s,open=s>0)
        if s<0:sobek_spear(m,m.grip(E,hand,(-7,9,16)),hand,.835)
        else:
            for j in range(3):b(E,(11.43,7.43,j*2.09-1.86),(2.11,3.43,1.87),'bone',(0,0,-13),bottom=.17)
    croc_head(m,H,(0,35.81,4.07))
    b(H,(0,40.46,2.93),(13.28,3.16,9.96),'gilt',top=.87,style='rim')
    b(H,(0,46.13,1.83),(7.31,9.41,7.31),'snow',(-7,0,0),top=.67,style='woven',v=2)
    b(H,(0,51.11,1.06),(5.64,3.72,5.73),'wine',top=.54)
    for s,side in sides():
        b(H,(s*5.47,46.31,2.17),(2.91,12.62,4.91),'ocean',(-11,0,-s*11),top=.57,style='plume')
        b(H,(s*5.44,46.73,4.49),(.96,12.84,1.21),'gilt',(-11,0,-s*11),top=.24)
        m.link(H,[(s*4,40.72,2.41,2.77,3.12),(s*10.48,42.66,1.64,2.16,2.38),
            (s*13.19,46.16,1.21,.21,.23)],'gilt')
    rivet(m,H,(0,43.91,6.83),4.72,'gilt','ember')
    from .start_egypt import river
    river(m)
    return m

def sundisk(m,B,p,r,uraeus=False):
    x,y,z=p
    disk(m,B,p,r,2.13,'ember',steps=16,style='flat',v=1)
    rim(m,B,p,r,1.34,2.91,'gilt',count=16)
    disk(m,B,(x,y+.4,z+1.23),r*.78,.74,'sun',steps=16,style='flat',v=-1)
    if uraeus:
        rim(m,B,(x,y,z+1.86),r*.62,.78,.76,'gilt',count=12)
        star(m,B,(x,y+.27,z+2.28),r*.52,'gilt','sun')
        rim(m,B,(x,y,z-1.42),r*.67,1.04,.93,'bronze',count=12)
        ankh(m,B,(x,y,z-2.27),.72)
        m.link(B,[(x,y-r,z+1,1.71,1.39),(x,y-r+3,z+3.16,2.1,2.04),
                  (x,y-r+6,z+3.41,2.93,2.78),(x,y-r+6.6,z+6.41,2.26,1.74)],'gilt')
        for s,_ in sides():
            m.box(B,(x+1.62*s,y-r+5.23,z+2.88),(2.47,5.51,1.79),'ocean',
                  (0,0,-s*16),bottom=.57,style='scale')
            m.box(B,(x+1.17*s,y-r+6.74,z+5.81),(.77,.74,1.23),'ember')
    else:star(m,B,(x,y,z+1.76),r*.69,'gilt','ember')
def sekhmet():
    m=Body('sekhmet',51,1.58);b=m.box
    C=m.bone('chest',(0,20,0),'root',(8,18,3))
    H=m.bone('head',(0,33,.93),C,(-8,-21,-2))
    b('root',(0,17.1,0),(12.47,7.44,9.78),'wine')
    b(C,(0,26.61,0),(12.28,13.74,9.16),'scarlet',bottom=(.67,.73),style='sash')
    b(C,(0,30.77,.62),(12.71,7.72,9.91),'bronze',bottom=.73,style='panel')
    b(C,(0,34,.21),(8.64,6.12,7.41),'sand')
    usekh(m,C,(0,33.23,.54),8.36,5.14,13,'ember','wine')
    b(C,(0,20.78,0),(11.79,4.27,8.94),'wine',style='sash')
    b(C,(0,19.37,0),(12.48,1.36,9.21),'gilt')
    b('root',(0,13.63,5.11),(6.86,12.41,1.73),'scarlet',(-9,0,9),bottom=(.48,.89),style='sash',
      painted=stamp('x.....x/x..x..x/.x.x.x./..xxx../...x.../..xxx../.x.x.x./...x.../...x...','gilt'))
    rivet(m,C,(-1.61,20.36,4.87),3.12,'gilt','ember')
    K=m.bone('cloak',(0,32,-4.38),C,(12,0,-7))
    b(K,(0,19.75,-6.41),(14.51,26.78,3.47),'wine',top=.72,style='sash')
    for s,side in sides():
        steps(m,s,(s*3.77,18.48,0),9.44,(-9+s*16,13*s,9*s,13),5.24,'sand','sand','gilt','bronze')
        b('root',(s*5.31,13.61,0),(5.94,12.41,10.03),'wine',(9,0,s*21),top=.57,style='sash')
        b('root',(s*6.86,9.51,-.66),(6.07,1.17,10.14),'gilt',(9,0,s*21))
        ribbon(m,K,(s*4.44,26,-6),19.16,5.53,'scarlet',s*26,hem='gilt')
        A,E,p=arm(m,s,C,(s*7.52,31.28,0),(7.13,7.47),(-12 if s<0 else -25,9*s,s*28),
             (-53 if s<0 else -31,-s*6,-s*9),4.61,'sand','sand','gilt')
        b(A,(s*7.61,30,.02),(6.33,6.51,7.36),'gilt',top=.68,style='panel')
        rivet(m,A,(s*7.43,29.61,3.73),2.69,'bronze','ember')
        b(E,(s*7.52,20.61,0),(5.08,5.36,6.29),'wine',bottom=.76,style='sash')
        for j in range(2):b(E,(s*7.52,19.42+j*2.52,0),(5.17,1.08,6.31),'gilt',style='rim')
        hand=fist(m,E,p,4.34,'sand','gilt',s,open=s>0)
        if s<0:
            W=m.grip(E,hand,(-5,12,17))
            g=Grip(m,W,hand);g.haft(-19.64,20.02,'wine','gilt',1.72)
            g.box(0,23.91,0,5.41,10.44,2.21,'gilt',top=.12,bottom=.62)
            g.box(0,23.81,1.14,1.25,8.04,.97,'ember',top=.11)
            for i,_ in sides():
                g.bar((i*1.08,18.11,0),(i*4.33,22.69,0),1.69,2.14,'bronze',top=.16)
            g.gem(0,18,1,3.06,'gilt','ember')
            ribbon(m,W,g.p(.71,16,0),11.63,1.77,'scarlet',19,hem='gilt')
        else:
            for i in range(-1,2):
                b(E,(7.26,10.94,i*1.46),(1.24,2.69,1.34),'bone',(0,0,-34),bottom=.14,v=1)
    b(H,(0,38.04,2.41),(11.47,10.08,10.42),'sand',top=.93,style='pelt')
    b(H,(0,36.03,7.71),(6.44,4.37,5.36),'sand',top=.67,v=1)
    b(H,(0,36.76,10.19),(3.76,1.63,1.97),'ink',bottom=.57)
    J=m.bone('jaw',(0,35,5.24),H)
    b(J,(0,33.61,7.33),(6.47,2.81,5.68),'ink',bottom=.71)
    b(J,(0,32.87,7.42),(6.22,1.78,5.31),'bone',bottom=.66,v=2)
    for s,side in sides():
        b(H,(s*5.87,42.84,1.04),(4.83,5.84,3.87),'umber',(0,0,-s*29),top=.81,bottom=.76)
        b(H,(s*5.98,43.04,2.62),(3.31,4.11,2.48),'sand',(0,0,-s*29),top=.83)
        eye(m,H,(s*3.12,38.52,7.47),s,1.06,'ink','sun')
        b(H,(s*2.34,35.04,9.48),(4.61,2.68,3.54),'bone',bottom=.78,v=2,
          painted=stamp('...../.._../_..._/.....'))
        b(H,(s*2.72,33.46,10.19),(1.07,2.81,1.21),'bone',bottom=.17,v=2)
        b(H,(s*5.23,36.39,4.69),(2.38,7.12,5.33),'sand',(8,0,-s*9),bottom=.34,style='pelt')
        b(H,(s*5.96,32.67,1.61),(2.56,13.04,4.61),'wine',(7,0,s*7),bottom=.51,style='sash')
    b(H,(0,41.21,2.78),(11.55,1.46,10.74),'gilt')
    sundisk(m,m.bone('sun',(0,46,-.77),H),(0,46,-.77),6.86)
    T=m.bone('tail',(1,16,-4),'root',(-2,16,0))
    m.link(T,[(1,16,-4,2.33,2.36),(5,8,-8,2.14,2.11),(13,6,-9,1.86,1.91),
              (17,10,-8,1.71,1.71)],'sand')
    b(T,(17.23,11,-8),(3.31,6.32,3.14),'umber',(6,0,-9),top=.19,style='pelt')
    return m

def set():
    m=Body('set',51,1.56);b=m.box
    C=m.bone('chest',(0,18,0),'root',(9,-18,-4))
    H=m.bone('head',(0,32,1.41),C,(-11,27,6))
    b('root',(0,16.04,0),(13.14,6.76,9.41),'pitch')
    b(C,(0,26,0),(16.87,15.77,10.48),'pitch',bottom=.68,style='rivet')
    b(C,(0,32,.53),(8.11,4.87,7.23),'rust')
    for j in range(3):
        b(C,(0,23.71+j*2.39,3.83+j*.56),(11.81+j*1.14,4.32,2.77),'wine' if j==1 else 'iron',
           (7,0,0),bottom=.78,style='panel')
    b(C,(0,20,0),(13.76,4.87,9.91),'scarlet',style='sash')
    b(C,(0,19.36,0),(14.37,1.64,10.22),'bronze',style='rim')
    b('root',(0,13.43,5.19),(5.16,12.41,1.76),'wine',(-9,0,6),bottom=.71,style='sash',
      painted=stamp('xx...../..xx.../....xx./...xx../..xx.../..xx.../..xxxx./....xx./...xx../..x....','gilt'))
    star(m,C,(0,28.17,6.58),3.22,'bronze','ember')
    K=m.bone('cloak',(0,31,-4.41),C,(14,0,-12))
    b(K,(0,21.21,-5.84),(14.16,22.64,3.36),'wine',top=.72,style='sash')
    for s,side in sides():
        steps(m,s,(s*4.06,17.42,0),8.74,(s*16-14,13*s,12*s,19),5.56,'rust','ink','bronze','pitch')
        for j in range(2):
            b('root',(s*(5.34+j*.77),16.33-j*3.12,.54),(5.82+j,5.74,9.51),'pitch',
              (-5,0,s*21),top=.67,style='rivet',v=j%2)
        m.beam(C,(0,28.87,6.27),(s*7.31,33.31,3.94),1.36,1.98,'gilt')
        ribbon(m,K,(s*4.41,26,-5.73),19.67,4.11,'scarlet',s*22,hem='bronze')
        A,E,p=arm(m,s,C,(s*9.34,30.77,0),(7.81,7.33),
            (-19 if s<0 else -5,s*7,s*24),(-52 if s<0 else -26,s*13,-s*12),5.13,'rust','iron','bronze')
        for j in range(3):
            b(A,(s*(9.76+j*.61),32.76-2.16*j,0),(8.21,4.26,9.22),'pitch' if j!=1 else 'wine',
              (0,0,-s*14),top=.72,style='panel')
        b(A,(s*10.47,33.07,0),(4.33,9.44,6.21),'bronze',(0,0,-s*37),top=(.14,.42))
        b(E,(s*9.34,19.09,2.38),(5.39,8.48,2.49),'pitch',bottom=.64,style='rivet')
        b(E,(s*9.34,19.33,3.64),(1.44,7.09,.92),'ember',top=.18,bottom=.39)
        hand=fist(m,E,p,4.61,'ink','bronze',s,open=s>0)
        if s<0:uas_staff(m,m.grip(E,hand,(-6,-18,8)),hand,.85)
    b(H,(0,37.16,2.44),(10.86,10.16,10.67),'rust',top=(.74,.81),style='pelt')
    b(H,(0,38.21,-1.34),(11.67,9.41,7.61),'wine',style='pelt')
    b(H,(0,41.49,2.43),(10.61,1.93,10.31),'pitch',style='rim')
    rivet(m,H,(0,41.37,7.87),2.86,'bronze','ember')
    # The long descending snout and square-ended ears are unique to Set.
    m.link(H,[(0,37.16,5.23,6.26,5.11),(0,36.64,11.21,5.31,4.53),
            (0,34.41,15.11,4.34,4.16),(0,30.81,17.31,3.41,3.31)],'rust',style='pelt')
    b(H,(0,31.22,17.38),(3.86,3.42,3.91),'ink',(21,0,0),bottom=.68)
    J=m.bone('jaw',(0,34.48,5.01),H)
    m.link(J,[(0,34.14,5.43,5.26,3.06),(0,33.93,10.41,4.13,2.41),
              (0,32.13,13.87,3.41,2.36),(0,30.71,15.46,2.67,2.26)],'ink')
    for s,side in sides():
        eye(m,H,(s*3.41,38.18,7.37),s,.94,'ink','ember')
        b(H,(s*4.47,45.46,1.93),(4.11,13.12,3.67),'wine',(-7,0,-s*11),bottom=.69,style='pelt')
        b(H,(s*4.87,47.48,3.31),(2.67,8.41,1.54),'rust',(-7,0,-s*11),bottom=.57)
        b(H,(s*5.47,51.13,1.26),(4.35,1.98,4.17),'ink',(-7,0,-s*11))
        b(H,(s*4.59,45.76,1.83),(4.37,1.08,4.23),'gilt',(-7,0,-s*11))
        b(H,(s*5.07,35.14,4.21),(2.64,7.41,5.34),'pitch',(6,0,s*16),bottom=.16)
    T=m.bone('tail',(1,16,-4),'root',(0,-11,0))
    m.link(T,[(1,16,-4,2.44,2.42),(6,12,-12,1.87,1.79),(12,17,-16,1.53,1.57),
              (14,24,-17,1.22,1.28)],'ink')
    for s,_ in sides():m.beam(T,(14,23.77,-17),(14+3*s,28,-19),1.74,1.82,'wine',top=.09)
    from .start_egypt import mirage
    mirage(m)
    return m

def barge(m):
    B=m.bone('barge',(0,7,0),'root',(0,18,0));b=m.box
    b(B,(0,5.23,0),(37.17,6.51,17.41),'bark',bottom=(.67,.61),style='wood')
    b(B,(0,4.27,0),(32.11,2.38,15.87),'bronze',bottom=.87,style='rim')
    b(B,(0,7.61,0),(38.88,2.41,18.42),'gilt',top=(.96,.89),style='rim')
    for s,side in sides():
        m.link(B,[(s*15,5.66,0,6.04,15.83),(s*23.67,8.48,0,6.37,11.38),
                (s*30.06,15.44,0,5.69,7.36),(s*32.67,21.04,0,4.87,4.34)],'bark',style='wood')
        m.link(B,[(s*16,8.11,0,2.76,16.91),(s*23.21,11.06,0,2.33,12.67),
                (s*28.62,16.47,0,2.21,9.23),(s*31.22,21.6,0,2.14,5.13)],'gilt')
        for q,_ in sides():
            b(B,(s*20.78,8.06,6.78*q),(7.57,3.54,1.56),'ocean',(0,s*q*13,s*24),style='rivet')
            b(B,(s*27.07,12.89,4.98*q),(8.64,3.57,1.31),'bronze',(0,s*q*18,s*42),style='panel')
            m.link(B,[(s*28.61,16.53,4*q,.53,.53),(s*19.73,11.48,6.67*q,.53,.53),
                    (s*13.53,11.87,8.68*q,.51,.51)],'linen')
            b(B,(s*13.53,10.43,q*8.46),(1.72,6.37,1.77),'bronze',top=.72)
        b(B,(s*32.4,21.64,0),(5.27,4.67,5.64),'gilt',(0,0,-s*19),style='rivet')
        b(B,(s*33.64,24.51,0),(2.97,4.24,2.94),'ice',(0,0,-s*22),top=.17)
        b(B,(0,7.63,9.04*s),(36.24,3.37,1.67),'ocean',bottom=(.86,.94),style='panel')
        for j in range(7):
            rivet(m,B,((j-3)*4.69,7.59,9.94*s),1.96,'gilt','sun',45)
        for j in range(4):
            feather(m,B,(s*2.24,7.46,10.42),(s*(13.43+j*2.21),2.72+j*1.56,10.07),2.83,
                    'ice' if j%2==0 else 'ocean',light='gilt')
    star(m,B,(0,6.73,10.91),4.56,'gilt','ember')
    b(B,(-34.69,24.62,0),(4.17,6.64,5.26),'ocean',(0,0,-26),top=.78)
    b(B,(-37.1,27.23,0),(6.47,3.67,4.04),'gilt',(0,0,-8),bottom=.78)
    b(B,(-40.07,26.24,0),(1.98,3.98,3.38),'bronze',(0,0,12),bottom=.37)
    rivet(m,B,(-36.84,27.37,2.22),1.54,'bronze','sun')
    b(B,(32.74,24.38,0),(7.47,2.17,6.83),'bronze',(0,0,-16))
    b(B,(33.22,26.43,0),(5.14,5.77,4.78),'ember',(0,0,-12),top=.12)

def ra():
    from .details import lift
    m=Body('ra',61,1.42);b=m.box
    C=m.bone('chest',(0,18,0),'root',(0,-8,-1))
    H=m.bone('head',(0,33,.31),C,(-5,15,2))
    b('root',(0,15.66,0),(13.66,9.61,10.11),'bone',top=.76,style='woven',v=2)
    b(C,(0,25.88,0),(15.46,15.87,10.17),'umber_skin',bottom=(.67,.79),style='skin')
    b(C,(0,33,0),(9.61,5.91,8.4),'bone',style='plume')
    b(C,(0,19.87,0),(13.72,5.32,9.91),'gilt',style='panel')
    b(C,(0,19.16,0),(14.03,1.31,10.37),'ocean')
    b('root',(0,12.82,5.73),(6.53,12.99,2.42),'gilt',(-7,0,0),bottom=.41,style='rim')
    b('root',(0,13.07,6.41),(4.28,12.54,1.84),'ocean',(-7,0,0),bottom=.33,style='panel')
    rivet(m,C,(0,19.88,5.37),4.64,'bronze','sun')
    usekh(m,C,(0,32.87,.46),9.74,4.88,17,'ice','ocean',1.18)
    for s,side in sides():
        steps(m,s,(s*4.06,17.06,0),8.43,(-4+s*9,13*s,7*s,8),5.41,'umber_skin','hide','gilt','bronze')
        b('root',(s*5.33,13.61,.14),(6.57,11.38,10.54),'bone',(-4,0,s*17),top=(.78,.83),style='sash',v=2)
        b('root',(s*6.37,9.53,.39),(6.71,1.11,10.67),'gilt',(-4,0,s*17))
        m.beam(C,(s*.44,22.36,5.21),(s*6.01,30.43,4.47),1.42,1.49,'gilt')
        for j in range(3):
            b(C,(s*(1.71+j*1.11),24.27+j*1.23,5.46),(1.61,2.71,1.73),'ocean',(0,0,s*33))
        A,E,p=arm(m,s,C,(s*8.51,30.54,0),(7.49,7.73),
                  (-11 if s<0 else -35,s*6,s*26 if s<0 else s*39),(-58 if s<0 else -67,s*12,-s*9),
                  4.77,'umber_skin','gilt','bronze')
        b(A,(s*8.77,29.61,0),(7.43,6.51,7.91),'gilt',top=.73,style='panel')
        b(A,(s*8.71,27.37,0),(7.76,1.46,8.1),'ocean',style='rim')
        for j in range(3):b(E,(s*8.51,17.34+2.03*j,0),(4.62+j*.17,1.06,5.69),'ocean',style='rim')
        hand=fist(m,E,p,4.36,'umber_skin','gilt',s,open=s>0)
        if s<0:ra_staff(m,m.grip(E,hand,(-6,13,11)),hand,.96)
        else:
            W=m.grip(E,hand,(0,0,0),'sun_orb')
            sundisk(m,W,(hand[0],hand[1]+4.43,hand[2]+2.11),3.29)
        # A feather mantle, folded close enough to leave the rim of the barge visible.
        fan=m.bone(side+'_wing',(s*4.3,31,-4.01),C,(8,0,s*3))
        for j in range(6):
            feather(m,fan,(s*(1.01+1.24*j),32-j*.47,-5.24),
                  (s*(4.44+j*3.47),10.32+j*2.7,-9.12),4.61,
                  'ocean' if j%2==0 else 'ice',light='gilt')
    b(H,(0,38.39,1.77),(12.47,10.67,10.09),'bone',top=.87,style='plume',v=2)
    b(H,(0,41.73,1.04),(13.91,7.42,12.16),'ocean',top=.67,style='plume')
    b(H,(0,42.01,1.23),(14.02,1.37,12.68),'gilt')
    b(H,(0,38.06,8.62),(6.04,4.74,6.66),'gilt',(6,0,0),top=.69)
    b(H,(0,36.59,11.01),(4.93,5.47,4.21),'bronze',(13,0,0),bottom=.41)
    b(H,(0,34.87,11.11),(2.94,3.41,2.43),'ink',(16,0,0),bottom=.14)
    J=m.bone('jaw',(0,36,5.77),H)
    b(J,(0,34.61,8.44),(5.31,2.53,5.84),'gilt',bottom=.63)
    for s,side in sides():
        eye(m,H,(s*3.4,39.46,6.89),s,1.12,'ink','sun')
        b(H,(s*4.61,36.13,6.57),(1.53,6.81,1.71),'ocean',(4,0,s*12),bottom=.13)
        b(H,(s*6.01,36.26,.62),(3.36,13.03,8.41),'ocean',(5,0,s*12),bottom=.74)
        for j in range(4):b(H,(s*(5.68+.46*j),40.14-j*2.61,.63-j*.14),(3.61,.94,8.68),'gilt',(4,0,s*11))
    sundisk(m,m.bone('sun',(0,49,-2),H),(0,49,-2),8.77,True)
    lift(m,8.76)
    barge(m)
    uraeus(m)
    return m

def wrapping(m,B,p,start,end,r,count,*,thick=1,mat='bone'):
    x,_,z=p
    d=(end-start)/count
    for j in range(count):
        m.box(B,(x,start+d*(j+.45),z),(r+.23*(j%3),d*1.17,r*thick+.19*(j%3)),mat,
              (4-j%3*3,0,j%3*6-7),style='woven',v=j%2)
def nemes(m,H,p,sz,edge='gilt',base='ocean',broken=False):
    g=Grip(m,H,p,sz)
    g.box(0,1.36,-1.7,14.57,11.31,9.81,base,top=.81,style='woven')
    g.box(0,5.04,.24,14.27,5.36,12.41,base,top=.77,style='sash')
    g.box(0,3.54,.34,14.57,1.47,12.74,edge,style='rim')
    for s,side in sides():
        g.box(s*6.79,-1.99,.74,4.14,12.33,9.11,base,(9,0,s*13),top=(.73,.94),style='sash')
        for j in range(4 if broken and s>0 else 6):
            g.box(s*(5.72+j*.47),2.06-j*1.86,.94-j*.27,3.18+j*.21,.98,9.44,
                  edge,(9,0,s*14),style='rim')
        if not broken or s<0:g.box(s*5.81,-7.16,4.91,2.38,8.36,2.68,edge,(-4,0,-s*19),bottom=.57)
    g.gem(0,3.61,6.78,3.54,edge,'jade')

def embalmed_guardian():
    m=Body('embalmed_guardian',47,1.46);b=m.box
    C=m.bone('chest',(0,18,0),'root',(14,-14,-6))
    H=m.bone('head',(0,33,1.48),C,(-5,21,9))
    b('root',(0,16.33,0),(13.51,7.17,9.67),'umber')
    b(C,(0,25.61,0),(16.57,14.47,10.36),'peat',bottom=.73,style='ash')
    wrapping(m,C,(0,0,.33),19,30,13.07,5,thick=.81)
    b(C,(0,31.61,-.54),(16.43,6.11,11.36),'bronze',top=.72,style='rivet')
    usekh(m,C,(0,32.14,.11),9.74,5.74,13,'jade','verdigris')
    b(C,(0,18.86,0),(15.11,4.38,11.42),'verdigris',style='rivet')
    rivet(m,C,(-1.61,18.84,5.94),3.84,'bronze','jade')
    for j in range(-2,3):
        ribbon(m,'root',(j*2.88,17.29,5.81),10.16-abs(j)*1.46,4.16,'bone' if j%2 else 'sand',j*8,hem='bronze')
    for s,side in sides():
        L,K=steps(m,s,(s*4.06,16.69,0),8.43,(-12+s*9,s*18,s*8,19),5.41,'bone','umber','bronze')
        wrapping(m,K,(s*4.06,0,0),2.74,9.11,4.91,3,thick=1.09)
        A,E,p=arm(m,s,C,(9.16*s,30.09,.21),(7.94,8.33),(-13 if s<0 else -39,s*7,29*s),
                   (-46 if s<0 else -41,s*6,-s*4),5.06,'undead','undead','bronze')
        wrapping(m,E,(s*9.16,0,0),14,22,4.96,3,thick=1.12)
        hand=fist(m,E,p,5.11,'peat','bone',s,open=s>0)
        if s<0:
            b(A,(-9.24,29.88,.27),(8.44,6.83,10.69),'bronze',top=.69,style='rivet')
            b(A,(-9.63,27.23,.33),(8.61,2.71,10.99),'verdigris',style='rim')
            lion_blade(m,m.grip(E,hand,(14,6,26)),hand,.89)
        else:
            wrapping(m,A,(9.16,0,.21),22.34,30.47,5.39,4,thick=1.13)
            for j in range(3):
                x,y,z=hand
                B=m.grip(E,hand,(8*j,-11*j,-19+j*18),'loose_wrap_'+str(j))
                m.link(B,[(x,y,z,1.81,1.37),(x+3.91,y-7+j,z+4,2.49,.64),
                       (x+1.23,y-13+j*3,z+10,1.51,.71),(x+5,y-12+j*4,z+15,.27,.54)],'bone',style='sash')
    b(H,(0,37.54,2.04),(10.89,10.74,10.14),'ink',bottom=.79)
    nemes(m,H,(0,37.71,1.61),1.1,'bronze','verdigris',True)
    b(H,(0,37.77,7.21),(10.04,10.21,3.24),'gilt',bottom=.73,style='panel',
      painted=stamp('.......___..../.........__.../........__..../.........__.../........__..../_______.._____/'
      '_!*!*_.._!*!*_/..__......__../.._......._.../.........__.../....____.._.../..........__..','gilt','jade'))
    b(H,(0,36.73,9.23),(2.14,4.39,1.87),'bronze',top=.71)
    b(H,(0,31.41,8.44),(2.67,6.46,2.62),'ocean',(-11,0,0),bottom=.71,style='panel')
    for j in range(3):b(H,(0,32.64-j*1.69,8.1+j*.29),(2.67,.66,2.81),'gilt')
    b(H,(3.51,35.42,8.79),(3.36,4.89,.71),'pitch',(0,0,23),bottom=.57,style='ash')
    b(H,(3.1,37.43,9.26),(3.07,1.23,.7),'jade',(0,0,13))
    return m

def tomb_sentinel():
    m=Body('tomb_sentinel',42,1.49);b=m.box
    C=m.bone('chest',(0,17,0),'root',(6,23,-4))
    H=m.bone('head',(0,30,1.17),C,(-6,-21,2))
    b('root',(0,14.43,0),(12.47,7.86,9.41),'bone',top=.69,style='woven')
    b(C,(0,23.53,0),(13.01,13.48,8.74),'peat',bottom=.69,style='ash')
    b(C,(0,26.61,0),(14.86,8.78,10.03),'verdigris',bottom=.79,style='rivet')
    b(C,(0,17.93,0),(12.74,2.47,9.43),'bronze',style='rim')
    ankh(m,C,(0,26.88,5.71),.79)
    for s,side in sides():
        steps(m,s,(s*3.47,15.87,0),8.01,(s*12-9,9*s,7*s,13),4.84,'bone','hide','bronze','verdigris')
        A,E,p=arm(m,s,C,(s*7.37,28.46,0),(6.77,6.84),(-14 if s<0 else -37,7*s,23*s),(-22 if s<0 else -54,-s*14,0),
            4.12,'peat','bone','bronze')
        b(A,(s*7.67,28.41,0),(6.14,5.31,6.47),'bronze',top=.71,style='panel')
        hand=fist(m,E,p,4.21,'peat',s=s)
        if s<0:lion_blade(m,m.grip(E,hand,(11,-5,37)),hand,.74)
        else:guardian_shield(m,m.grip(E,hand,(0,26,4),'shield'),hand,.76)
    b(H,(0,35.13,1.54),(10.36,10.94,9.73),'pitch',top=.79)
    b(H,(0,35.23,6.06),(10.09,10.03,4.73),'bronze',bottom=.67,style='panel')
    b(H,(0,39.04,.77),(11.81,4.61,11.24),'verdigris',top=.73,style='rivet')
    b(H,(0,34.61,8.41),(1.54,5.19,1.39),'gilt',top=.74)
    for s,_ in sides():
        eye(m,H,(s*2.8,35.67,8.33),s,.79,'ink','jade')
        b(H,(s*4.69,32.19,3.32),(2.47,8.74,5.01),'verdigris',(11,0,s*13),bottom=.46)
    b(H,(0,32.24,8.47),(4.36,1.71,1.03),'pitch',painted=stamp('x.x.x./x.x.x.'))
    return m

def mummy_spearman():
    m=Body('mummy_spearman',43,1.51);b=m.box
    C=m.bone('chest',(0,17,0),'root',(13,-22,-5))
    H=m.bone('head',(0,30,1.19),C,(-8,24,-11))
    b('root',(0,15,0),(9.73,6.84,7.61),'umber')
    b(C,(0,23.71,0),(10.96,13.73,6.78),'peat',bottom=.69,style='ash')
    wrapping(m,C,(0,0,0),21,31,9.88,5,thick=.73)
    b(C,(0,17.83,0),(10.28,3.62,7.66),'hide',style='leather')
    m.beam(C,(-6,29.31,3.68),(4.94,21.29,3.71),2.67,2.16,'sand',style='sash')
    for s,side in sides():
        L,K=steps(m,s,(s*2.83,16.53,0),8.46,(s*13-13,11*s,7*s,18),3.89,'peat','peat','bone')
        wrapping(m,K,(s*2.83,0,0),3,9,3.44,3,thick=1.22)
        ribbon(m,'root',(s*2.38,17,3.96),8.81+s*2.09,4.36,'sand',s*16)
        A,E,p=arm(m,s,C,(6.14*s,28.11,0),(7.46,7.54),(-4 if s<0 else -41,3*s,s*19),
            (-51 if s<0 else -12,-s*16,-s*8),3.87,'peat','peat','bone')
        wrapping(m,A,(6.14*s,0,0),21,28.27,3.73,3,thick=1.14)
        wrapping(m,E,(6.14*s,0,0),13.11,18,3.62,2,thick=1.17)
        hand=fist(m,E,p,3.78,'peat',s=s,open=s>0)
        if s>0:m.bone('forward_hand',hand,E)
        if s<0:
            W=m.grip(E,hand,(24,-9,16))
            g=Grip(m,W,hand);g.haft(-16.57,18.72,'bark','bronze',1.33)
            g.box(0,22.33,0,3.72,8.43,1.61,'iron',bottom=.64,top=.12)
            g.box(0,20.36,0,1.61,6.36,1.91,'bronze',top=.16)
            ribbon(m,W,g.p(.52,17.37,0),8.64,1.69,'bone',21)
    b(H,(0,35.03,1.64),(9.39,10.64,9.27),'peat',bottom=.81,style='ash')
    wrapping(m,H,(0,0,1.61),36.41,41.01,9.66,3,thick=1.07)
    wrapping(m,H,(0,0,1.61),30,33.69,8.87,2,thick=1.13)
    for s,_ in sides():b(H,(s*2.31,35.11,6.41),(2.41,1.12,.86),'sun',(0,0,9*s))
    b(H,(.66,35.77,6.71),(3.28,11.34,1.16),'bone',(0,0,24),style='sash')
    m.link(H,[(4.14,38.04,-2.83,2.31,1.31),(5.89,34.36,-5.43,2.31,1.21),(7.63,26.24,-7.93,2.13,.91)],'bone',style='sash')
    return m

def sphinx_guardian():
    m=Body('sphinx_guardian',43,1.44);b=m.box
    C=m.bone('chest',(0,19,-9),'root',(-4,0,0))
    H=m.bone('head',(0,27,13.43),C,(6,-13,1))
    b(C,(0,19,0),(17.16,15.77,35.04),'sand',bottom=(.76,.86),style='ash')
    b(C,(0,20.33,12.41),(19.91,17.57,17.46),'sand',bottom=.81,style='ash')
    b(C,(0,21.13,-13.47),(17.46,12.73,15.86),'sand',top=.72,style='ash')
    b(C,(0,24.34,13.64),(16.93,11.87,14.18),'bronze',top=.73,style='panel')
    b(C,(0,21.13,18.71),(13.87,12.69,5.48),'ocean',bottom=.69,style='rivet')
    star(m,C,(0,22.17,21.94),5.31,'gilt','sun')
    for s,side in sides():
        for rear in (False,True):
            x=s*(6.61 if rear else 6.14)
            z=-12.77 if rear else 12.31
            L=m.bone(side+('_leg' if rear else '_arm'),(x,21,z),'root',(-9*s if rear else 6*s,8*s,s*4))
            K=m.bone(side+('_knee' if rear else '_elbow'),(x,11,z),L,(13 if rear else -8,0,0))
            b(L,(x,16.33,z),(9.81,15.41,12.63),'sand',(-19 if rear else 9,0,0),
              bottom=(.61,.71),top=(.82,.91),style='ash')
            b(K,(x,7.36,z),(6.37,11.91,8.17),'sand',top=.83,bottom=.77,style='ash')
            b(K,(x,6.11,z),(6.61,2.38,8.18),'bronze',style='rivet')
            m.sole(K,(x,2.34,z),(0,2.38,1.77),(8.33,4.76,11.01),'sand',top=(.83,.72),yaw=8*s,style='ash')
            for j in range(3):
                m.sole(K,(x,2.34,z),((j-1)*2.67,1.81,5.79),(2.58,3.54,4.76),'bone',top=.72,yaw=8*s)
        B=m.bone(side+'_plate',(s*8.46,22.19,3),C,(0,0,s*7))
        b(B,(s*8.49,20.44,.54),(2.71,10.36,15.67),'gilt',top=(.81,.94),style='panel')
        for j in range(5):
            b(B,(s*9.81,20.43,-4.43+j*2.52),(1.71,8.33,2.11),'ocean' if j%2 else 'ice',
              (21,0,0),bottom=(.67,.61),style='plume')
        b(B,(s*10.86,20.36,0),(1.91,5.43,5.41),'sun',(45,0,0))
    face(m,H,(0,33.46,15.19),(13.02,13.14,12.71),'sand','ink','sun',style='watch',lip='bronze')
    nemes(m,H,(0,33.77,14.78),1.27)
    b(H,(0,32.43,21.89),(2.66,4.37,2.81),'sand',top=.69,v=1)
    b(H,(0,26.67,20.67),(3.36,6.63,3.17),'bronze',(-14,0,0),bottom=.57,style='rivet')
    for s,side in sides():
        b(H,(s*3.93,34.53,21.53),(5.78,1.13,.77),'ocean',(0,0,9*s))
        b(H,(s*4.86,33.03,21.58),(1.22,3.43,.67),'ocean',(0,0,19*s),bottom=.29)
    T=m.bone('tail',(1,21,-18),'root')
    m.link(T,[(1,21,-18,3.11,3.08),(3,12,-24,2.43,2.37),(11,6,-27,2.46,2.43),
              (19,10,-23,1.67,1.84),(20,17,-20,1.53,1.78)],'sand',style='ash')
    b(T,(20,18,-20),(4.26,7.33,4.67),'bronze',(16,0,4),top=.34,style='pelt')
    return m

def solar_scarab():
    m=Body('solar_scarab',26,1.42);b=m.box
    sun_ball(m)
    C=m.bone('chest',(0,11,0),'root',(7,0,0))
    H=m.bone('head',(0,11,8),C,(-8,-3,1))
    b(C,(0,12,-3.41),(22.36,11.08,23.41),'ink',bottom=(.71,.69),top=.82,style='scale')
    b(C,(0,15.61,7.06),(23.81,12.47,11.04),'verdigris',bottom=.68,top=.74,style='rivet')
    b(C,(0,17.33,11.91),(19.43,4.22,2.88),'gilt',top=.79,style='rim')
    b(C,(0,20.71,7.43),(8.04,3.36,8.23),'bronze',(0,45,0),top=.71)
    b(C,(0,22.04,7.43),(5.43,2.03,5.49),'sun',(0,45,0),top=.71)
    b(C,(0,19.41,-5.43),(10.86,5.28,12.67),'ice',top=.72,style='rivet')
    b(C,(0,23.16,-5.47),(6.16,2.38,6.41),'sun',(0,45,0),top=.72)
    b(C,(0,11,-14.13),(14.81,5.39,3.54),'bronze',bottom=.73,style='scale')
    b(H,(0,11.28,13.36),(15.77,8.93,8.78),'pitch',top=.68)
    b(H,(0,14.41,14.71),(14.33,5.86,8.11),'bronze',top=.73,style='panel')
    for s,side in sides():
        eye(m,H,(s*4.44,12.37,17.43),s,1.36,'ink','jade')
        J=m.bone(side+'_jaw',(s*4.33,9,16.44),H)
        m.link(J,[(s*4.33,9,16.44,4.38,3.83),(s*6.66,8.77,21.31,3.19,3.33),
                  (s*5.49,10.19,25.39,2.36,2.54),(s*1.41,12.06,27.17,.23,.27)],'gilt')
        m.beam(J,(s*6.33,8.77,21.33),(s*2.83,10.38,21.94),2.63,2.44,'bone',top=.12)
        m.link(H,[(s*6.61,14,14.03,1.17,1.21),(s*10.42,19.41,19.37,1.13,1.04),
              (s*14.19,18.74,22.18,1.46,1.41)],'bronze')
        W=m.bone(side+'_elytron',(s*2.64,18.36,5),C,(0,s*3,-s*6))
        b(W,(s*6.33,16.84,-5.24),(12.47,9.86,22.67),'verdigris',top=(.67,.83),bottom=(.84,.96),style='panel')
        b(W,(s*6.41,18.87,-6.22),(11.79,6.66,19.13),'pine',top=.67,style='scale')
        b(W,(s*2.01,19.16,-5.41),(2.23,5.26,21.34),'gilt',style='rim')
        for j in range(4):
            b(W,(s*6.41,21.54,1-j*4.47),(8.41,1.56,2.41),'bronze',(0,s*24,-s*13),top=.68,style='rivet')
        for j in range(3):
            z=10-j*10.51;k=(18.13+j%2*4.36)*s
            L=m.bone(side+'_coxa_'+str(j),(s*8,12,z),'root')
            E=m.bone(side+'_tibia_'+str(j),(k,13,z+(1-j)*5.11),L)
            m.beam(L,(s*6.11,10,z),(k,13,z+(1-j)*5.11),4.63,5.09,'iron',top=.69)
            b(L,(k,13,z+(1-j)*5.11),(4.41,4.37,4.79),'bronze',(0,0,45),style='rivet')
            m.link(E,[(k,13,z+(1-j)*5.11,3.51,4.01),(k+s*4.43,5.33,z+(1-j)*7.28,2.63,3.14),
                  (k+s*5.06,1.53,z+(1-j)*9.47,1.19,1.57)],'pitch')
            m.sole(E,(k+s*5.06,1.53,z+(1-j)*9.47),(0,1.01,1.02),(2.91,2.02,5.67),'bronze',yaw=s*18,top=.66)
    from .start_egypt import veil
    veil(m)
    return m

def scarab_cluster():
    m=Body('scarab_cluster',14,1.31);b=m.box
    for i,(x,y,z,a) in enumerate([(0,2,1,-17),(11,0,6,25),(-10,0,8,-45),
                                 (-8,0,-9,16),(7,0,-10,-14)]):
        B=m.bone('bug_'+str(i),(x,y,z),'root',(0,a,0))
        g=Grip(m,B,(x,y,z),1.21 if i==0 else .87)
        g.box(0,4,-.54,8.31,6.87,12.02,'pitch',top=(.67,.76),bottom=.76)
        g.box(0,5.06,4.66,7.41,3.41,4.74,'bronze',top=.74)
        for s,_ in sides():
            g.box(2.07*s,6.31,-2.14,3.86,4.22,9.64,'verdigris',(3,0,-s*11),top=.67)
            g.box(2.12*s,4.69,7.21,1.41,1.16,.83,'jade')
            g.bar((1.91*s,3.51,6.12),(2.54*s,3.54,9.57),1.36,1.77,'gilt',top=.16)
            for j in range(3):
                g.bar((s*3,3.54,(j-1)*4),(s*5.84,.63,(j-1)*5.93),1.56,1.47,'iron',top=.62)
    return m

def nile_crocodile():
    m=Body('nile_crocodile',17,1.48);b=m.box
    C=m.bone('chest',(0,8,-2),'root',(0,0,0))
    H=m.bone('head',(0,8.48,12.74),C,(4,2,0))
    b(C,(0,8.31,-.34),(16.76,10.48,30.77),'moss',top=(.81,.87),bottom=(.89,.94),style='scale')
    b(C,(0,5.61,0),(15.11,6.08,29.24),'bone',bottom=.82,style='scale')
    for s,side in sides():
        for j in range(6):
            b(C,(s*(3.74+j*.14),13.11,-12.1+j*4.53),(4.43,4.14,4.28),'peat',
              (-19,0,-s*16),top=.59,style='scale',v=j%2)
        for rear in (False,True):
            x=s*5.77;z=-8.91 if rear else 8.46
            L=m.bone(side+('_leg' if rear else '_arm'),(x,8.76,z),'root')
            K=m.bone(side+('_knee' if rear else '_elbow'),(s*11.41,5.93,z),L)
            m.beam(L,(x,8.77,z),(s*11.71,6.28,z-2.37),5.41,5.74,'moss',top=.72,style='scale')
            m.beam(K,(s*11.71,6.48,z-2.37),(s*12.01,1.69,z+.38),3.76,4.01,'peat',top=.76,style='scale')
            for j in range(3):
                m.sole(K,(s*12.01,1.41,z),(0,1.06,2.31),(1.57,2.12,6.74),
                       'peat',yaw=s*18+(j-1)*23,top=(.67,.61))
    croc_head(m,H,(0,8.17,16.33),1,True)
    croc_tail(m,'root',(0,8.44,-13.01),1.19,'moss')
    return m

def temple_ibis():
    m=Body('temple_ibis',35,1.73);b=m.box
    C=m.bone('chest',(0,14,-3),'root',(-2,0,0))
    H=m.bone('head',(0,27.46,5.8),C,(-4,12,2))
    b(C,(0,16,.47),(8.87,9.86,15.46),'snow',(11,0,0),bottom=(.74,.81),style='plume',v=2)
    m.link(C,[(0,17.14,4.77,6.13,5.61),(0,21.21,6.33,4.17,4.31),(0,26.44,4.91,3.16,3.37),
              (0,30.47,7.61,3.73,3.74)],'ink')
    b(C,(0,20.72,6.1),(5.09,1.69,5.26),'gilt')
    rivet(m,C,(0,20.41,8.77),1.74,'bronze','jade')
    b(H,(0,31.12,8.42),(6.31,5.87,6.81),'pitch',top=.82,style='plume',v=-1)
    m.link(H,[(0,31.33,11.06,2.77,3.11),(0,30.88,16.66,2.11,2.26),
              (0,27.8,21.31,1.27,1.41),(0,23.99,22.68,.37,.49)],'ink')
    for s,side in sides():
        b(H,(s*2.67,31.74,10.54),(1.03,1.29,1.27),'sun')
        L=m.bone(side+'_leg',(s*2.11,14,0),'root',(s*4,0,0))
        K=m.bone(side+'_knee',(s*2.11,7,-1),L,(0,0,0))
        m.beam(L,(s*2.11,14,0),(s*2.11,7,-1),1.77,1.84,'pitch',top=.77)
        m.beam(K,(s*2.11,7,-1),(s*2.11,.69,1),1.11,1.14,'ink')
        b(K,(s*2.11,6.31,-.83),(1.84,1.27,1.88),'bronze')
        for j in range(3):m.sole(K,(s*2.11,.83,1),(0,.48,1.71),(.83,.96,4.47),'ink',yaw=s*11+(j-1)*24,top=.67)
        W=m.bone(side+'_wing',(s*3.67,18,4.81),C,(0,-s*13,0))
        W=m.bone(side+'_fold',(s*3.67,18,4.81),W)
        b(W,(s*4.56,16.84,-.71),(4.33,7.19,12.78),'snow',(8,0,0),bottom=.78,style='plume',v=2)
        for j in range(5):m.beam(W,(s*5.04,14.31+j*.96,1.04),(s*5.71,12.91+j,-7.12-j*1.14),
                         2.81,2.14,'snow' if j>1 else 'pitch',top=.29,style='plume',v=1)
        tip=m.bone(side+'_primary',(s*5.41,15.84,-5.41),W)
        for j in range(6):
            m.beam(tip,(s*5.61,12.74+j*1.17,-5.33),
                   (s*(4.07+j*1.77),12.71+1.36*j,-15.86-j*.97),2.56,2.74,
                   'ink' if j%2 else 'pitch',top=(.17,.54),v=0 if j>1 else -1,style='plume')
    return m

def sand_wraith():
    m=Body('sand_wraith',44,1.74);b=m.box
    C=m.bone('chest',(0,15,0),'root',(11,9,7))
    H=m.bone('head',(0,30,1.07),C,(-3,-8,-14))
    b(C,(0,23.17,0),(11.86,13.61,7.04),'sand',bottom=.34,style='ash')
    b(C,(0,27.11,.21),(12.47,6.11,8.67),'umber',bottom=.71,style='ash')
    for i in range(8):
        a=i*pi/4;x=sin(a)*4.27;z=cos(a)*4.37
        m.link('root',[(x*.61,20,z*.61,3.81,3.71),(z*1.23,11+i%2,-x*1.24,2.73,2.87),
               (-x*1.71,5+i%2*4.27,-z*1.64,.41,.38)],'sand' if i%2 else 'bone',style='sash')
        b('root',(x*1.23,1.74+i%4*1.58,z*1.23),(1.94,1.74,2.11),'sand',(16,0,21*i),style='ash')
    wrapping(m,C,(0,0,.57),25.41,31,11.46,3,thick=.72)
    b(H,(0,35,1.17),(9.63,10.56,9.27),'umber',bottom=.69,style='ash')
    b(H,(0,34.49,5.36),(7.81,7.86,2.43),'pitch',bottom=.54,v=-1)
    wrapping(m,H,(0,0,1.03),37.07,42.57,10.33,3)
    for s,side in sides():
        b(H,(3.91*s,34.36,5.09),(2.01,9.34,3.74),'bone',(7,0,-s*16),bottom=.43,style='woven')
        b(H,(s*1.94,35.14,6.74),(2.71,1.19,.84),'ember',(0,0,s*21))
        A,E,p=arm(m,s,C,(6.14*s,28.56,0),(7.11,8.14),(-27 if s<0 else -6,-11*s,s*21),
            (-61 if s<0 else -27,0,s*9),2.61,'sand','umber')
        wrapping(m,E,(6.14*s,0,0),15,21,3.64,3,thick=1.29)
        fist(m,E,p,3.09,'sand',s=s,open=True)
        for j in range(2):
            B=m.bone(side+'_wrap_'+str(j),(s*4.01,29,0),C)
            m.link(B,[(s*4.01,28.11,-1,2.64,2.19),(s*(9.76+j*3),24.38,-6,2.26,1.46),
                   (s*(16.47+j*3.71),19+j*3,-8,2.43,1.77),(s*21,23+j*4,-11,.38,.41)],'bone',style='sash')
    ankh(m,C,(0,26.36,5.47),.71)
    missiles.dust(m)
    return m

def uraeus(m):
    """The cobra issuing from the sun wears Ra's striped lappets."""
    h=m.bone('wyrm_0',(0,15,0))
    b=m.box
    b(h,(0,15,0),(8.64,6.14,9.81),'gilt',top=.72,style='scale')
    b(h,(0,14.4,4.36),(6.81,3.69,5.82),'bronze',(11,0,0),top=.84)
    b(h,(0,11.38,4.22),(6.23,1.51,6.15),'gilt',(21,0,0),bottom=.57)
    b(h,(0,12,4.56),(5.38,1.04,5.11),'wine',(17,0,0),top=.74)
    b(h,(0,7.63,-1.92),(4.87,8.13,4.66),'ocean',(-17,0,0),style='scale')
    b(h,(0,15.92,4.83),(2.21,2.24,2.11),'jade',(11,0,45),style='shine')
    b(h,(0,18,0),(4.56,1.87,5.77),'ocean',top=.61)
    b(h,(0,19.86,0),(4.6,4.6,1.48),'sun',(0,0,45),top=.78)
    for k in range(3):
        b(h,(0,6.17+2.01*k,.27-.54*k),(3.86,1.03,1.37),'gilt',(-14,0,0))
    for s,_ in sides():
        b(h,(s*3.4,15.47,3.41),(2.23,1.67,2.66),'ink',(3,0,s*21))
        b(h,(s*3.58,15.47,4.12),(1.49,1.04,1.93),'sun',(3,0,s*21))
        b(h,(s*2.18,12.12,6.22),(1.14,2.96,1.24),'snow',(6,0,0),bottom=.07)
        b(h,(s*4.74,11.44,-2.61),(6.89,11.68,3.96),'ocean',(-14,s*17,-s*28),top=.83,bottom=.59,style='scale')
        b(h,(s*5.61,14.61,-2.74),(6.43,6.32,3.73),'gilt',(-14,s*17,-s*28),top=.71,style='rim')
        for k in range(3):
            b(h,(s*(3.92+1.12*k),8.06+2.17*k,-.64-.24*k),(4.69,.99,1.44),'bronze',(-14,s*18,-s*21))
        b(h,(s*6.23,14.83,-.97),(3.01,2.99,1.51),'wine',(0,s*16,45))
        b(h,(s*6.23,14.86,-.38),(1.68,1.66,1.87),'sun',(0,s*16,45))
    for j in range(1,10):
        part=m.bone('wyrm_'+str(j),(0,15,0))
        w=8.64-j*.42
        b(part,(0,15,0),(w,w*.89,11.68),'ocean',top=.72,bottom=.87,style='scale')
        b(part,(0,15+w*.36,2.14),(w*.81,1.71,4.72),'gilt',(9,0,0),top=.54)
        for s,_ in sides():
            b(part,(s*w*.42,15,2.19),(w*.21,w*.61,3.41),'bronze',(17,0,s*4),top=.78)

def sun_ball(m):
    """Hammered plates bounded by five raised gold rings. The meridians,
    lozenges and alternating lapis insets show how fast it turns."""
    from .pigments import seed
    import numpy as np
    orb=m.bone('sun_ball',(0,0,0))
    seg=16
    R=18.41
    latitudes=(-79,-59,-49,-31,-25,-7,7,25,31,49,59,79)
    def xyz(a,t,r):
        angle=radians(a)
        return (r*sin(angle),r*cos(angle)*cos(t),r*cos(angle)*sin(t))
    def tile(points,shade,style,tone):
        size=max(1,round(m.density*np.linalg.norm(np.subtract(points[0],points[3]))))
        h=max(1,round(m.density*np.linalg.norm(np.subtract(points[0],points[1]))))
        m.faces.append((size,h,shade,'front',seed((len(m.faces)%11,shade,m.id)),style,tone,None))
        m.bones[orb][3].append((np.array(points),len(m.faces)-1))
    for j in range(seg):
        t,u=2*pi*j/seg,2*pi*(j+1)/seg
        for i,(l,r) in enumerate(zip(latitudes,latitudes[1:])):
            ring=i%2==1
            base=R if not ring else R+.51
            mat=('gilt' if i in (1,9) else 'bronze') if ring else ('verdigris' if i in (0,10,4,6) else 'ocean')
            tile([xyz(l,t,base),xyz(l,u,base),xyz(r,u,base),xyz(r,t,base)],mat,
                 'rim' if ring else 'scale',j%3-1)
            if ring:
                # Wind the risers toward the recessed plates. Their normals
                # point away from the equator of the raised band.
                for a,p,q in ((l,R,base),(r,base,R)):
                    tile([xyz(a,t,p),xyz(a,u,p),xyz(a,u,q),xyz(a,t,q)],'bronze','rim',0)
            if i in (2,4,5,6,8) and j%2==(1 if i in (4,6) else 0):
                k=(l+r)/2
                # Hammer the raised inlay into the band. A single floating
                # diamond left daylight under its rim at grazing angles.
                angles=[(k-5,(t+u)*.5),(k,u-.057),(k+5,(t+u)*.5),(k,t+.057)]
                gem=[xyz(a,b,base+(.46 if n%2==0 else .48)) for n,(a,b) in enumerate(angles)]
                tile(gem,'sun' if i in (5,8,2) else 'gilt','shine',0)
                # Foot penetrates even the lowest chord of the sixteen
                # segments. A slight flare gives the setting a gold bevel.
                foot=[xyz(k+(a-k)*1.12,(t+u)*.5+(b-(t+u)*.5)*1.12,base-1.08) for a,b in angles]
                for n in range(4):
                    tile([gem[n],gem[n-1],foot[n-1],foot[n]],'gilt','rim',n%2-1)
    for s,_ in sides():
        m.box(orb,(s*17.67,0,0),(2.11,7.28,7.28),'bronze',(45,0,0),style='rim')
        m.box(orb,(s*18.72,0,0),(1.29,4.43,4.43),'sun',(45,0,0),style='shine')
