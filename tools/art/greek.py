"""Olympus, temple guardians, the labyrinth and the petrified garden."""
from math import sin,cos,pi,radians,degrees
from .geometry import Body
from . import missiles
from .armory import (Grip,sides,stamp,rivet,ares_spear,aegis_shield,iron_spear,
                      poseidon_trident,olympian_javelin,buckler,bow)
from .pigments import color,emblem
from .details import arm,steps,fist,hair,face,links,rim,ribbon,star,feather,wing,disk,wreath

def meander(c='gilt'):
    def draw(im,side):
        w,h=im.size
        for y in range(h):
            for x in range(w):
                i=x%8
                if y==0 or y==h-1:v=2
                elif y==1 and i<=6 or i==6 and y<=h-2 or y==h-2 and i in (0,1,2,6,7) or i==2 and y>2 or y==3 and i in (3,4):v=5
                else:continue
                im.putpixel((x,y),color(c,v))
    return draw
def crest(m,H,p,sz,mat,metal,*,tall=1):
    g=Grip(m,H,p,sz)
    # A raked arch of horsehair, with a crest box that is visible from the side.
    g.box(0,0,0,3.54,2.77,10.43,metal,top=.74,style='rim')
    for j in range(10):
        t=radians(-49+13*j)
        y,z=6.77*cos(t)-5.46,7.44*sin(t)-1.64
        g.box(0,y,z,3.61,2.01,2.94,metal,(degrees(t),0,0),style='rim')
        g.bar((0,y,z),(0,y+cos(t)*(6.74+j*.31)*tall,z+sin(t)*(6.42+j*.36)*tall),
              4.77,4.14,mat,top=(.73,.91),style='hair',v=j%2)
    g.box(0,-1.06,5.63,3.38,4.28,1.67,metal,(22,0,0),style='panel')
def lamella(m,B,p,r,h,mat,trim,n=11):
    x,y,z=p
    for j in range(n):
        t=pi*(j+.5)/n-pi/2
        w=pi*r/n*1.08
        a=(10*cos(t),degrees(t),14*sin(t))
        u=x+(r+.91)*sin(t);v=z+r*.83*cos(t)
        m.box(B,(u,y,v),(w,h,1.46),mat,a,bottom=(.81,.94),style='leather',v=j%2)
        m.box(B,(u+sin(t)*.67,y-h*.33,v-.43*cos(t)),(w*.82,1.12,1.71),trim,a,style='rim')
def hoplon(m,B,p,sz):
    g=Grip(m,B,p,sz)
    disk(m,B,g.p(0,0,1.74),10.57*sz,3.32*sz,'bronze',steps=16,style='polish')
    rim(m,B,g.p(0,0,2.47),10.78*sz,1.77*sz,3.91*sz,'gilt',count=16,alt='bronze')
    disk(m,B,g.p(0,0,3.41),8.43*sz,1.37*sz,'wine',steps=16,style='flat')
    rim(m,B,g.p(0,0,3.39),8.97*sz,1.11*sz,2.43*sz,'pitch',count=16)
    for s,side in sides():
        g.bar((0,6.14,4.71),(s*5.41,-4.47,4.71),2.56,1.52,'gilt')
        g.bar((s*4.77,-4.34,4.77),(s*7.41,-3.11,4.77),1.46,1.44,'gilt',top=.14)
    for j in range(3):
        g.bar((-9.41+j*1.77,5.81+j*1.11,5.64),(-4.77+j*1.38,1.74+j*1.56,5.64),.74,.61,'ink',top=.16)
    g.gem(0,-.8,4.67,2.22,'bronze','ember')

def ares():
    m=Body('ares',53,1.48);b=m.box
    C=m.bone('chest',(0,18,0),'root',(14,28,2))
    H=m.bone('head',(0,33,1.37),C,(-11,-31,-3))
    b('root',(0,16.14,0),(14.47,7.78,10.21),'wine')
    b(C,(0,26,0),(17.96,15.4,11.31),'bronze',bottom=.69,style='rivet')
    b(C,(0,32.01,0),(13.06,6.46,9.13),'wine',top=.69,style='sash')
    b(C,(0,19.09,0),(15.19,4.16,11.47),'umber',style='leather')
    b(C,(0,19.17,.23),(15.57,2.48,11.63),'pitch',painted=meander())
    star(m,C,(0,19.37,6.17),3.29,'bronze','ember')
    lamella(m,'root',(0,14.61,0),7.31,7.21,'hide','bronze')
    K=m.bone('cloak',(0,32,-3.77),C,(13,0,11))
    b(K,(0,22,-6.47),(19.67,22.94,3.87),'wine',top=.76,style='sash')
    b(K,(0,12.76,-6.74),(19.22,3.13,3.84),'scarlet',painted={'back':meander('bronze')})
    for s,side in sides():
        steps(m,s,(s*4.34,16,0),8.57,(-24+s*17,17*s,13*s,31),6.36,'skin','umber','gilt','bronze',toe=22*s)
        b(C,(s*4.48,28.31,4.78),(9.11,7.21,5.29),'bronze',(0,0,s*13),bottom=.78,style='panel',v=1)
        for j in range(2):
            b(C,(s*3.07,22.38+j*2.31,4.84),(6.09,3.26,3.06),'bronze',(0,0,s*7),bottom=.77,style='polish')
        m.beam(C,(s*5.66,26.86,7.46),(s*7.41,33.69,3.86),2.37,2.44,'hide',style='leather')
        rivet(m,C,(s*6.37,30.77,6.23),2.84,'gilt','ember')
        A,E,p=arm(m,s,C,(s*9.87,30.24,0),(7.79,7.46),(-16 if s<0 else -35,s*8,26*s),
            (-61 if s<0 else -49,-s*9,-s*12),5.87,'skin','bronze','gilt')
        for j in range(3):
            b(A,(s*(10.11+j*.41),31.93-j*1.81,0),(8.44,4.33,9.13),'bronze' if j!=1 else 'pitch',
              (0,0,-s*11),top=.72,style='rivet')
        b(E,(s*9.87,18.16,2.47),(5.67,6.77,2.44),'bronze',bottom=.61,style='panel')
        hand=fist(m,E,p,5.37,'hide','steel',s)
        if s<0:ares_spear(m,m.grip(E,hand,(19,1,25)),hand,.82)
        else:hoplon(m,m.grip(E,hand,(-5,21,-4),'shield'),hand,.99)
    b(H,(0,38.39,1.17),(11.64,11.11,10.87),'ink',top=.74)
    b(H,(0,41.91,1.24),(13.19,6.51,12.46),'bronze',top=.81,style='polish')
    b(H,(0,40.31,1.38),(13.6,1.12,12.77),'gilt')
    b(H,(0,38.16,-2.61),(12.47,9.17,6.34),'bronze',bottom=.87,style='rivet')
    b(H,(0,37.79,7.26),(10.23,3.8,1.77),'ink',v=-1)
    b(H,(0,37.67,7.79),(2.03,7.94,2.27),'gilt',bottom=.58)
    for s,side in sides():
        b(H,(s*3.07,37.79,7.41),(3.44,1.01,1.91),'scarlet',(0,0,16*s))
        b(H,(s*3.46,40.34,7.27),(6.16,1.57,2.01),'bronze',(0,0,16*s))
        b(H,(s*5.69,36.69,2.24),(2.16,9.36,9.23),'bronze',(11,0,s*9),bottom=.83,style='rivet')
        b(H,(s*3.81,33.71,7.13),(4.31,5.47,2.34),'bronze',(0,0,-s*13),bottom=.67)
        b(H,(s*5.01,35.97,6.68),(3.01,1.36,2.67),'gilt',(0,0,s*16))
    crest(m,H,(0,44.36,2.33),1.04,'scarlet','bronze')
    return m

def little_owl(m,B,p,sz,free=False):
    # The round mask and raised white eyebrows are those of a little owl.
    g=Grip(m,B,p,sz)
    g.box(0,6.51,-.61,8.33,10.43,7.86,'umber',(-12,0,0),bottom=.78,style='plume')
    g.box(0,6.43,1.76,6.63,9.24,4.41,'bone',(-11,0,0),bottom=.67,style='plume',
          painted=stamp('.#..o..#/..o...o./#...#.../..o...#./.#..o.../..o...o./....#...','umber'))
    h=Grip(m,m.bone('head' if free else 'owl_beak',g.p(0,10,0),B,(3,-3 if free else 11,0)),p,sz)
    h.box(0,13.07,.31,11.21,8.74,9.37,'fur',top=.86,style='plume')
    h.box(0,12.41,4.31,9.67,6.41,2.01,'bone',bottom=.81)
    h.box(0,11.57,5.67,1.91,2.91,2.12,'gilt',(12,0,0),bottom=.11)
    for s,side in sides():
        h.box(s*2.83,13.14,5.17,4.43,4.42,1.72,'umber',(0,0,45))
        h.box(s*2.83,13.14,6.01,3.54,3.36,.74,'sun',
              painted=stamp('....../.____./._!__./.____./..__../......'))
        h.box(s*2.94,15.77,5.07,6.12,1.49,2.01,'bone',(0,0,18*s),v=2)
        g.box(s*1.93,1,.84,2.33,1.99,3.37,'gilt',top=.69)
        for j in range(2):g.box(s*(1.21+j*1.31),.69,2.43,.93,1.32,2.14,'bronze',(19,0,0))
        w=Grip(m,m.bone(side+'_wing' if free else side+'_pinion',g.p(s*3.57,8.71,0),B,(17,7*s,-4*s)),p,sz)
        w.box(s*4.18,6.81,-.74,2.67,6.61,6.79,'fur',top=.69,style='plume')
        for k in range(4):
            w.box(s*4.41,4.86-k*.41,1.51-k*1.71,1.94,6.16+k*.54,2.41,
                  'umber' if k%2==0 else 'fur',(16,0,0),bottom=.51,style='plume')
        if free:
            tip=m.bone(side+'_primary',(s*4.44,5.21,-.51),side+'_wing',(70,0,0))
            for j in range(6):
                m.beam(tip,(s*(4.41+.11*j),4.01,2.03-j*1.28),
                       (s*(4.21+j*.22),-8.7+.23*(j-2)**2,2.88-j*2.09),
                       1.84,2.92,'umber' if j%2 else 'fur',top=(.22,.44),style='plume')
                m.beam(tip,(s*(4.51+.13*j),5.41,2.28-j*1.29),
                       (s*(5.64+j*.19),-4.1+.23*(j-2)**2,2.79-j*1.92),
                       1.76,2.71,'flax' if j%2==0 else 'umber',top=.45,style='plume',v=-1)
        g.box(s*1.31,4.11,-5.51,2.91,8.36,2.06,'umber',(53,0,-s*12),top=.67,style='plume')
def sacred_owl():
    m=Body('sacred_owl',17.71,1.52)
    little_owl(m,'root',(0,.32,0),1,True)
    return m

def athena():
    m=Body('athena',51,1.58);b=m.box
    C=m.bone('chest',(0,20,0),'root',(2,11,0))
    H=m.bone('head',(0,32,.53),C,(-1,-14,2))
    b('root',(0,13,0),(13.91,13.38,9.67),'snow',top=.73,style='sash',v=2)
    for i in range(-3,4):
        b('root',(1.93*i,12.01,4.37-.27*abs(i)),(2.94,14.07-abs(i),1.87),
          'snow',(5,i*7,i*3),top=.69,style='sash',v=1+i%2)
    b('root',(0,6.94,4.89),(14.43,3.66,1.67),'ocean',painted=meander())
    b(C,(0,26.61,0),(13.41,13.67,8.17),'pearl',bottom=.76,style='panel',v=1)
    b(C,(0,29.03,.51),(14.56,6.94,9.87),'bronze',bottom=.71,style='polish',v=1)
    b(C,(0,22.17,.77),(10.31,6.44,7.23),'bronze',style='panel')
    b(C,(0,20.44,.14),(12.71,2.77,9.23),'gilt')
    b(C,(0,20.07,.36),(13.06,1.57,9.36),'ocean',style='sash')
    lamella(m,'root',(0,16.76,0),5.87,5.39,'bronze','gilt',9)
    b(C,(.07,18.71,5.81),(5.77,7.11,1.24),'ocean',(6,0,0),bottom=.69,painted=meander())
    rivet(m,C,(0,20.41,6.61),3.49,'gilt','jade')
    K=m.bone('cloak',(0,31,-3.51),C,(14,-11,-4))
    b(K,(0,19.01,-5.74),(15.41,25.61,2.41),'ocean',top=.71,style='sash')
    b(K,(0,8.48,-5.76),(15.53,3.71,2.76),'indigo',painted={'back':meander()})
    for s,side in sides():
        steps(m,s,(s*3.11,19,0),8.83,(-13+s*11,14*s,4*s,13),4.77,'skin','umber','gilt','bronze')
        b(C,(s*4.71,30.31,3.86),(4.13,7.11,3.76),'gilt',(0,0,-s*14),bottom=.68,style='rivet')
        b(C,(s*3.87,27.61,4.77),(2.14,7.97,1.67),'ocean',(-8,0,-s*35),style='sash')
        rivet(m,C,(s*5.47,31.43,5.34),2.73,'gilt','jade')
        A,E,p=arm(m,s,C,(s*8.01,30.61,.14),(7.13,6.73),(-13 if s<0 else -30,0,s*21),
            (-64 if s<0 else -47,-s*6,-s*11),4.33,'fair','bronze','gilt')
        b(A,(s*8.61,29.87,0),(6.37,5.31,6.91),'snow',top=.84,style='sash',v=1)
        b(A,(s*8.81,31.21,0),(6.71,3.41,7.42),'pearl',top=.71,style='panel')
        b(E,(s*8.01,20.17,2.13),(3.17,5.01,1.31),'ocean',bottom=.5,style='scale')
        hand=fist(m,E,p,4.17,'fair',None,s)
        if s<0:
            W=m.grip(E,hand,(-6,13,8))
            g=Grip(m,W,hand,1)
            g.haft(-21.41,19.79,'ocean','bronze',1.33)
            g.box(0,24.33,0,5.34,13.31,1.51,'pearl',top=.04,bottom=.39)
            g.box(0,21.31,0,1.13,15.77,1.87,'gilt',top=.09)
            g.gem(0,17.41,1.04,3.33,'bronze','jade')
            for j in (-1,1):
                g.bar((.21*j,16.76,0),(j*3.94,20.17,0),1.81,1.39,'gilt',top=.11)
        else:
            G=m.grip(E,hand,(-8,16,-7),'shield')
            aegis_shield(m,G,hand,.86)
            eye=Grip(m,m.bone('glare',hand,G),hand,.86)
            for k in (-1,1):
                eye.box(k*1.98,.61,6.17,2.24,1.31,.84,'jade',(0,0,k*11),v=2)
                eye.box(k*1.87,.56,6.56,.74,1.53,.61,'sun',v=1)
    face(m,H,(0,37.41,.84),(10.33,9.67,9.53),'fair','umber','ice',lip='wine')
    hair(m,H,(0,37.41,.84),(10.33,9.67,9.53),'umber',13,bangs=False,curl=5)
    b(H,(0,41.01,.67),(12.37,5.87,11.54),'bronze',top=.82,style='polish',v=1)
    b(H,(0,39.86,.34),(12.71,1.27,12.77),'ocean')
    wreath(m,H,(0,40.44,7.11),6.81,'gilt','jade',88)
    for s,side in sides():
        b(H,(s*5.31,36.57,3.53),(2.06,8.13,5.87),'bronze',(-14,0,-s*12),bottom=.47,style='panel')
        for j in range(4):
            b(H,(s*(6.09+j*.48),39.86+j*1.51,2.64-j*1.31),
              (1.66,3.47,2.24),'pine' if j%2 else 'leaf',(-36,0,-s*24),top=.21)
    crest(m,H,(0,43.04,.23),.91,'ocean','gilt',tall=.83)
    b(C,(9.91,33.42,-.41),(6.32,1.13,5.21),'bronze',style='rivet')
    O=m.bone('owl',(9.93,34.01,-.41),C,(-1,-17,0))
    little_owl(m,O,(9.93,34.01,-.41),.55)
    return m

def poseidon():
    m=Body('poseidon',54,1.58);b=m.box
    C=m.bone('chest',(0,18,0),'root',(8,18,5))
    H=m.bone('head',(0,33,1.31),C,(-8,-24,-4))
    b('root',(0,13,0),(16.41,12.37,11.67),'ocean',top=.72,style='scale')
    b(C,(0,26,0),(18.87,15.77,10.76),'skin',bottom=.68,style='skin')
    b(C,(0,18.79,0),(15.54,4.76,11.34),'verdigris',style='scale')
    b(C,(0,17.34,0),(16.01,1.31,11.81),'gilt')
    b(C,(0,20.44,0),(15.67,1.11,11.51),'bronze')
    # A spiral breaking wave makes a ragged, trailing hem.
    for j in range(13):
        t=pi*2*(j+1)/13
        s=sin(t);f=cos(t);h=7.13+1.67*sin(t*3)-f*3
        p=(7.11*s,16,5.08*f)
        u=(10.61*s+f,h+1.57,7.36*f-s)
        v=(10.11*s+3.01*f,h,7.93*f-2.67*s)
        b('root',((p[0]+u[0])/2,(p[1]+u[1])/2,(p[2]+u[2])/2),(4.94,15.81-h,2.77),
            'ocean' if j%2 else 'scale',(-11,degrees(t),14),top=.74,style='scale')
        m.beam('root',u,v,3.54,3.13,'ice',top=.81)
        b('root',v,(3.63,2.87,2.57),'snow',(0,degrees(t),41),top=.66,v=2)
    for j in range(7):
        a=radians(-81+27*j)
        b(C,(5.02*sin(a),17.76+2.01*cos(a),5.87+cos(a)),(2.07,5.61,1.41),'gilt',
          (0,0,-degrees(a)),bottom=.43,style='panel')
    rivet(m,C,(0,18.41,7.77),4.63,'bronze','storm')
    for s,side in sides():
        steps(m,s,(s*4.11,17,0),8.43,(-18+s*15,23*s,13*s,19),6.11,'skin','verdigris','gilt','bronze')
        b(C,(s*4.54,29.24,4.63),(9.13,7.13,4.06),'skin',(-6,0,s*7),bottom=.78,style='skin')
        b(C,(s*3.13,23.86,4.81),(6.16,4.77,2.87),'skin',(2,0,s*11),bottom=.77,style='skin')
        A,E,p=arm(m,s,C,(s*10.31,30.43,0),(7.81,7.54),(-19 if s<0 else -35,s*7,s*(32 if s<0 else 41)),
          (-68 if s<0 else -28,-s*5,-s*18),6.01,'skin','bronze','gilt')
        b(A,(s*10.31,30.76,0),(7.81,6.91,8.06),'skin',(0,0,-s*13),top=.77,style='skin')
        b(A,(s*10.31,28.96,0),(7.88,2.17,8.27),'verdigris',style='rivet')
        b(E,(s*10.31,21.41,.03),(6.66,2.11,7.56),'gilt',style='panel')
        rivet(m,E,(s*10.31,19.01,3.13),3.37,'gilt','storm')
        hand=fist(m,E,p,5.61,'skin',None,s,open=s>0)
        if s<0:poseidon_trident(m,m.grip(E,hand,(-12,19,17)),hand,.99)
        else:
            for j in range(4):
                b(A,(s*(8.44+j*1.11),33.08-j*1.06,0),(5.14,3.56,10.44),'verdigris' if j%2 else 'gilt',
                  (0,0,-s*19),top=.54,style='scale')
                b(A,(s*(9.41+j*1.51),35.77-j*.99,-1),(2.67,6.01,3.43),'verdigris',
                  (-22,0,-s*35),top=.11,style='scale')
    face(m,H,(0,39.14,1.17),(12.51,11.47,11.11),'skin','scale','storm',style='snarl')
    hair(m,H,(0,39.14,1.17),(12.51,11.47,11.11),'scale',12,bangs=False,curl=9)
    b(H,(0,37.41,6.81),(2.06,3.43,1.86),'skin',top=.61)
    b(H,(0,34.41,6.01),(11.31,5.33,5.77),'ocean',bottom=.86,style='hair')
    for j in range(-2,3):
        x=j*2.39;f=abs(j)
        y=25.61+f*1.81
        path=[(x,35.87,6.04,3.47,5.74),(x+1.14,30.76+f,8.71,3.69,3.57),
              (x-.78,y,10.11,3.12,2.74),(x+1.84,y-1.11,10.47,.69,1.37)]
        m.link(H,path[:2],'scale',style='hair')
        m.link(H,path[1:3],'ice',style='hair')
        m.link(H,path[2:],'snow',style='hair',v=2)
    for s,side in sides():
        m.beam(H,(s*.41,36.07,8.74),(s*6.41,34.11,8.41),2.56,2.37,'snow',top=.46,style='hair',v=2)
        b(H,(s*3.46,40.46,6.83),(5.87,1.41,1.41),'snow',(0,0,15*s),v=2)
        for i in range(3):
            p=(s*(4.17+i),43.37-i*.74,1.37-i*2.47,4.46,4.36)
            q=(s*(7.11+i*1.41),42.74-i*2,-2.16-i*2.36,5.13,4.34)
            r=(s*(7.73+i*1.63),45.37-i*2,-5.17-i*2.17,1.41,2.11)
            m.link(H,[p,q],'ice',style='hair')
            m.link(H,[q,r],'snow',style='hair',v=2)
        m.link(H,[(s*2.67,43.04,5.31,2.91,2.91),(s*5.77,48.43,3.47,2.24,2.27),
                  (s*5.77,53.01,2.41,1.51,1.31)],'coral')
        for k in range(2):
            x=s*(9.11+k*2.44);y=48.46-k*3.07
            m.link(H,[(s*4.81,46.17-k*2.41,3.69,2.31,2.31),(x,y,.77,1.81,1.81),
                      (x+s*.76,y+2.67,-.36,1.14,1.14)],'coral')
    wreath(m,H,(0,42.66,7.23),6.74,'gilt','storm')
    from .start_greek import rollers
    rollers(m)
    return m

def shades(m):
    # Three independent shadows. The attack sequence opens the jaws in order.
    for j in range(3):
        q=(1 if j==1 else -1) if j!=2 else 0
        x,y,z=q*18.31,24+4*abs(q),10.71-q*1.41
        B=m.bone('cerberus_'+str(j),(x,y,z),'root',(-11,11*q,-13*q))
        g=Grip(m,B,(x,y,z),1)
        # The three dogs wear different votive coins. Each one rises out
        # of its own well, avoiding a detached silhouette from the side.
        pool=m.bone('pit_'+str(j),(0,0,0),'root')
        k=Grip(m,pool,(0,0,0))
        k.box(0,.43,0,16.76,.81,12.41,'ink',top=.72)
        k.box(0,.37,0,13.21,.67,17.93,'violet',top=.91)
        k.box(0,6.83,0,10.43,13.51,9.51,'pitch',top=.78,style='fur')
        for s in (-1,1):
            k.box(4.09*s,6.31,-.94,4.71,12.43,10.37,'violet',(0,0,s*7),top=.76,style='fur')
            k.bar((s*7,.41,-1.11),(s*10.77,9.61,-4.91),4.47,6.81,'ink',top=.11)
            k.bar((s*6,.41,4.41),(s*8.01,6.17,4.97),3.37,2.77,'violet',top=.04)
            k.box(s*9.67,6.11,-.61,1.43,2.69,1.43,'blush',(0,0,-s*19),top=.21)
            k.bar((s*5.61,.71,2.67),(s*3.71,4.61,5.31),2.06,2.27,'violet',top=.23)
        k.box(0,10.11,.26,12.74,2.36,11.63,'bronze',style='rivet')
        k.box(0,10.87,.26,12.96,.89,11.91,'gilt')
        k.gem(0,8.81,6.33,4.71,'gilt','ember')
        for i in (-1,1):
            k.box(i*4.77,10.1,6.1,1.36,1.36,1.36,'pearl',(0,0,45))
        g.bar((0,-4.1,-5.44),(0,.11,.44),9.33,8.79,'violet')
        g.box(0,1.04,0,10.36,8.77,9.66,'ink',top=.72,style='fur')
        g.box(0,-.74,5.16,7.36,4.41,7.11,'pitch',top=.74)
        g.box(0,-.37,8.44,4.11,2.77,2.07,'ink',bottom=.67)
        g.box(0,1.71,4.14,2.47,4.11,2.63,'bronze',bottom=.23)
        g.gem(0,4.11,4.23,3.43,'gilt',('ember','blush','ghost')[j])
        g.box(0,-2.87,5.81,6.21,.81,5.67,'wine',bottom=.91)
        for t in range(3):
            g.box(1.11*(t-1),-3.41,8.01,.92,1.43,1.03,'bone',bottom=.54)
        for s,side in sides():
            g.box(4.41*s,5.94,-1.31,3.83,6.41,2.57,'ink',(-19,0,-s*21),top=.06)
            g.box(2.91*s,2.44,4.89,3.24,1.37,1.67,'ember',(0,0,s*21))
            g.box(5.31*s,.41,-1.13,3.17,6.91,7.39,'violet',(-18,0,s*13),bottom=.27,style='fur')
            g.box(3.21*s,2.53,5.86,1.13,1.78,.53,'sun',(0,0,s*21))
            g.box(3.54*s,3.97,4.71,4.71,1.17,2.43,'iron',(0,0,s*23),style='rim')
            g.box(4.47*s,6.14,.11,1.64,4.01,1.11,'violet',(-19,0,-s*21),top=.17)
            g.box(s*3.34,-.81,5.51,2.21,3.31,5.71,'iron',(-17,0,s*11),bottom=.57,style='fur')
            g.box(s*1.11,-.43,9.51,1.01,.76,.44,'pitch')
            g.box(2.81*s,-3.76,7.47,1.19,3.88,1.36,'pearl',(-7,0,s*6),bottom=.09)
            g.box(3.01*s,-3.37,5.71,1.04,2.11,1.23,'bone',bottom=.19)
            for i in range(2):
                g.bar((s*(4.73+i),.19-i,-1.91+i*3.11),(s*(7.11+i),-5.01+i,-4.36+i*3.61),3.01,3.31,
                      'ink' if i else 'violet',top=.07,style='fur')
        J=m.bone('maw_'+str(j),(x,y-2.67,z+1.43),B,(47,0,0))
        h=Grip(m,J,(x,y,z),1)
        h.box(0,-3.96,4.14,6.71,2.87,8.13,'ink',bottom=.61)
        h.box(0,-2.61,4.81,5.46,1.21,6.06,'wine')
        h.box(0,-1.96,4.21,2.77,1.07,5.41,'ember',top=.78)
        for s,side in sides():h.box(s*2.39,-1.87,6.67,1.11,2.47,1.06,'pearl',top=.09)

def hades():
    m=Body('hades',51,1.51);b=m.box
    C=m.bone('chest',(0,18,0),'root',(3,-9,0))
    H=m.bone('head',(0,33,.54),C,(-5,11,0))
    b('root',(0,10.11,0),(17.36,15.77,12.67),'ink',top=.71,style='sash')
    b(C,(0,25.31,0),(16.76,16.76,10.09),'basalt',bottom=.73,style='panel')
    b(C,(0,29.06,2.21),(17.23,9.89,8.84),'iron',bottom=.74,style='panel')
    b(C,(0,20.11,0),(14.03,4.36,11.44),'pitch',painted=meander('steel'))
    ribbon(m,C,(0,19.01,6.69),17.41,7.17,'violet',-4,hem='steel')
    star(m,C,(0,18.86,7.21),4.76,'steel','spirit')
    K=m.bone('cloak',(0,32.13,-2.87),C,(12,-4,-1))
    b(K,(0,17.41,-6.14),(24.67,32.47,4.03),'ink',top=.76,style='sash')
    b(K,(0,3.51,-6.44),(24.46,3.77,4.24),'violet',painted={'back':meander('steel')})
    for s,side in sides():
        steps(m,s,(s*4.06,17,0),8.83,(-9+s*6,s*17,s*6,13),5.87,'ink','pitch','steel','iron')
        b(K,(s*10.31,18.77,-1.81),(6.37,30.77,7.21),'violet',(2,s*17,s*8),top=.83,style='sash',v=-1)
        b(K,(s*11.37,17.41,-.43),(2.21,31.43,4.74),'iron',(1,s*24,s*8),style='rivet')
        b(C,(s*7.51,30.11,4.61),(4.33,11.13,4.37),'violet',(-3,0,-s*24),bottom=.77,style='sash')
        b(C,(s*8.01,35.81,-2.71),(4.37,12.76,8.16),'pitch',(-36,0,-s*27),top=.33,style='panel')
        rivet(m,C,(s*7.87,30.51,7.08),4.01,'steel','spirit')
        for k in range(5):
            b(C,(s*(1.46*k+.51),24.11+k*.89,6.94),(1.71,1.17 if k%2 else 2.09,1.04),
              'steel',(0,0,-s*39),style='rim')
        A,E,p=arm(m,s,C,(s*9.87,30.31,.1),(7.81,7.57),(-11 if s<0 else -21,0,s*26),
            (-66 if s<0 else -36,0,-s*6),5.73,'ink','iron','steel')
        for k in range(3):
            b(A,(s*(9.61+k),32.16-k*1.54,0),(8.44,4.33,10.37),'iron' if k!=1 else 'steel',
              (0,0,-s*17),top=.7,style='panel')
            b(A,(s*(10.21+k*1.31),34.41-k*1.77,-1.43),(2.21,6.41,3.43),'steel',
              (-19,0,-s*(31+k*11)),top=.11)
        b(E,(s*10.31,19.11,2.76),(4.41,8.36,2.31),'pitch',bottom=.47,style='panel')
        hand=fist(m,E,p,5.04,'pitch','steel',s,open=s>0)
        if s<0:
            g=Grip(m,m.grip(E,hand,(-5,11,6)),hand,.96)
            g.haft(-21.41,15.89,'pitch','steel',1.67)
            g.box(0,15.34,0,8.94,4.34,3.47,'iron',bottom=.47)
            g.gem(0,16.41,1.63,4.01,'steel','spirit')
            for k in (-1,1):
                g.box(k*3.41,20.86,0,2.81,12.86,2.76,'iron',top=.66)
                g.box(k*3.41,27.47,0,3.46,8.13,2.41,'steel',bottom=.47,top=.06)
                g.box(k*3.41,21.13,1.26,.91,9.81,1.04,'spirit',top=.04)
                g.bar((0,10.41,0),(k*5.87,16.61,0),1.81,1.47,'steel',top=.16)
        else:
            chain=links(m,m.grip(E,hand,(0,7,0),'obols'),hand,7,1.31,'steel',.41,.63)
            disk(m,'obols',chain,2.41,1.03,'gilt')
            rivet(m,'obols',(chain[0],chain[1],chain[2]+.61),1.77,'bronze','spirit')
    b(H,(0,38.04,1.01),(11.81,10.73,10.93),'ink',top=.73)
    b(H,(0,41.47,.84),(13.37,6.77,12.41),'pitch',top=.74,style='panel')
    b(H,(0,39.97,1.17),(13.67,1.06,12.46),'steel')
    b(H,(0,37.14,6.71),(2.01,4.04,1.61),'pale',top=.71)
    b(H,(0,34.87,6.31),(8.03,2.11,2.14),'pale',bottom=.73,
      painted=stamp('......./..___../.......'))
    for i in range(-2,3):
        h=8.67-abs(i)*1.69
        b(H,(i*2.04,33.94-h*.34,6.61),(2.83,h,3.47),'pitch',(-14,0,-i*9),bottom=.53,style='hair')
        t=radians(i*36)
        b(H,(6.61*sin(t),43+abs(i%2)*.57,6.44*cos(t)+.91),(3.31,10.41+abs(i%2)*3,2.07),
          'iron',(7,degrees(t),-i*7),top=.09,style='panel')
    for s,side in sides():
        b(H,(s*3.41,37.87,6.61),(3.37,1.17,1.11),'spirit',(0,0,s*12))
        b(H,(s*3.06,39.63,7.11),(6.41,1.46,2.06),'steel',(0,0,s*13))
        b(H,(s*5.69,35.47,2.66),(2.07,10.41,8.31),'iron',(12,0,s*9),bottom=.54,style='rivet')
        b(H,(s*3.31,35.04,7.13),(4.07,1.37,1.77),'pitch',(0,0,-s*23),style='hair')
    rivet(m,H,(0,41.36,8.11),3.37,'steel','spirit')
    shades(m)
    from .start_greek import bargain
    bargain(m)
    return m

def olympian_eagle(m):
    R=m.bone('soar',(0,41,0),'root',(0,-18,0))
    B=m.bone('eagle',(20.36,41,-2.14),R,(3,6,11));b=m.box
    b(B,(20.36,41,-2.14),(5.47,6.11,12.41),'umber',(8,0,0),bottom=.78,style='plume')
    b(B,(20.36,42.01,3.94),(5.31,5.67,6.11),'flax',(-9,0,0),top=.77,style='plume')
    b(B,(20.36,41.41,7.77),(2.81,2.77,3.61),'gilt',(9,0,0),bottom=.73)
    b(B,(20.36,40.31,8.94),(2.11,2.11,1.56),'bronze',(13,0,0),bottom=.18)
    for s,side in sides():
        b(B,(20.36+s*1.73,42.36,6.89),(1.54,1.13,.97),'ink')
        b(B,(20.36+s*1.67,43.21,6.71),(2.01,.71,1.21),'bone',(0,0,21*s))
        b(B,(20.36+s*1.39,37.77,-.31),(1.57,2.06,2.43),'gilt',(21,0,0),bottom=.57)
        wing(m,B,s,(20.36+s*1.94,42,.01),.53,'umber','flax','bronze',high=9,sweep=-21,fold=11)
    for j in range(-2,3):
        feather(m,B,(20.36+j,41,-6.61),(20.36+j*2.67,37,-15.71+abs(j)),2.11,'fur',light='flax')

def zeus():
    m=Body('zeus',52,1.57);b=m.box
    C=m.bone('chest',(0,21,0),'root',(-2,-18,-3))
    H=m.bone('head',(0,36,.94),C,(6,19,3))
    # Open side of the chiton and the gold clasp provide an asymmetric frame for the bolt.
    b('root',(0,16.13,0),(16.87,10.66,11.44),'snow',top=.72,style='sash',v=2)
    for j in range(-3,4):
        b('root',(j*2.47,15.93-j*.31,5.34-j*j*.13),(3.91,10.01+j*.59,2.17),'snow',
          (5,j*8,j*3),top=.67,style='sash',v=2-j%2)
    b('root',(0,12.01,6.61),(18.71,2.94,1.43),'indigo',(4,0,-13),painted=meander())
    b(C,(0,29,0),(19.87,15.68,11.47),'fair',bottom=.73,style='skin')
    b(C,(0,20.87,0),(16.01,4.77,11.76),'bronze',painted=meander())
    b(C,(0,22.94,0),(16.38,1.26,12.01),'gilt')
    star(m,C,(0,21,6.29),3.83,'gilt','sun')
    K=m.bone('cloak',(6.33,35,-2.71),C,(21,7,18))
    b(K,(4.97,21.04,-6.71),(17.91,28.64,3.57),'indigo',top=.67,style='sash')
    b(K,(4.97,8.77,-6.77),(17.77,3.61,3.91),'ocean',painted={'back':meander()})
    b(K,(10.69,23.41,-5.34),(6.03,29.67,3.83),'snow',(-7,0,11),style='sash',v=1)
    for s,side in sides():
        steps(m,s,(s*4.53,19,0),10.02,(-14+s*11,s*9,s*10,17),6.31,'fair','bronze','gilt','gilt')
        b(C,(s*4.94,32.01,4.93),(9.46,7.87,4.41),'fair',(-7,0,s*7),bottom=.81,style='skin')
        b(C,(s*3.47,26.76,4.94),(6.77,5.37,2.63),'fair',(2,0,s*9),bottom=.76,style='skin')
        A,E,p=arm(m,s,C,(s*10.83,33.74,0),(8.03,7.91),(-11 if s<0 else -21,8*s,s*39),
            (-81 if s<0 else -13,-s*4,-s*7),6.43,'fair','fair','gilt')
        b(A,(s*11.01,33.69,0),(7.81,7.42,8.37),'fair',(0,0,-s*13),top=.72,style='skin')
        b(A,(s*11.01,31.11,0),(7.94,2.77,8.74),'gilt',style='rivet')
        b(E,(s*10.83,21.01,0),(6.37,6.03,7.03),'gilt',bottom=.83,style='panel')
        rivet(m,E,(s*10.83,21.31,3.46),3.37,'bronze','ghost')
        hand=fist(m,E,p,5.66,'fair',None,s,open=s>0)
        if s<0:olympian_javelin(m,m.grip(E,hand,(-9,-7,23)),hand,1.16)
    for j in range(3):
        m.beam(C,(-7.74+j*1.31,22.81,.94+j*1.77),(6.67+j*1.31,36.03,3.37),5.87,6.47,
               'snow',style='sash',v=1+j%2)
        m.beam(C,(-6.34+j*1.47,23.01+j*1.49,6.11),(7.86+j*.54,33.91+j*1.47,6.11),3.33,2.84,
               'snow',style='sash',v=2-j%2)
    b(C,(9.43,35.04,.61),(9.31,6.61,12.36),'snow',(0,0,-16),top=.76,style='sash',v=2)
    disk(m,C,(8.57,34.41,7.88),3.74,1.31,'gilt')
    star(m,C,(8.57,34.41,8.78),3.31,'bronze','ghost')
    face(m,H,(0,42.61,1.39),(12.47,11.87,11.33),'fair','snow','ghost',style='snarl')
    hair(m,H,(0,42.61,1.39),(12.47,11.87,11.33),'snow',10,locks=False,bangs=False,curl=9,bias=2)
    b(H,(0,40.71,7.17),(2.14,3.51,2.11),'fair',top=.69)
    b(H,(0,38.44,6.51),(10.67,5.36,6.74),'snow',top=.91,style='hair',v=1)
    for i in range(-2,3):
        y=28.84+abs(i)*2.09
        m.link(H,[(i*2.37,38.46,7.43,3.47,5.43),(i*2.14,y+3.46,9.33,3.63,4.36),
                  (i*1.76,y,10.33,1.87,2.94),(i*1.36,y-.71,11.61,.39,.61)],'snow',style='hair',v=2-i%2)
    for s,side in sides():
        b(H,(s*3.46,43.69,7.31),(6.04,1.44,1.34),'snow',(0,0,s*16),v=2)
        m.beam(H,(s*.37,39.14,9.31),(s*5.87,37.61,9.76),2.14,2.47,'snow',top=.77,style='hair',v=2)
        for k in range(4):
            b(H,(s*6.14,45.46-k*2.47,1.01-k*.33),(4.36,5.67,10.91),'snow',
              (21,s*14,-s*(31-k*18)),bottom=.67,style='hair',v=1+k%2)
            b(H,(s*(6.43+k*.83),46.67+k*.86,2.34-k*1.51),(2.87,5.81,2.74),'gilt',
              (-36,0,-s*37),top=.04,style='panel')
    wreath(m,H,(0,45.97,7.43),7.04,'gilt','ghost',92)
    olympian_eagle(m)
    return m

def medusa():
    m=Body('medusa',51,1.58);b=m.box
    C=m.bone('chest',(0,20,0),'root',(11,-26,-9))
    H=m.bone('head',(0,32,.43),C,(-7,28,12))
    b('root',(0,17.74,0),(12.47,6.11,9.76),'scale',top=.72,style='scale')
    b(C,(0,26.04,0),(13.04,13.43,8.01),'scale',bottom=.67,style='scale')
    b(C,(0,28.76,.14),(13.43,6.67,9.04),'violet',top=.81,style='sash')
    b(C,(0,20.07,0),(12.41,3.33,9.26),'bronze',painted=meander())
    rivet(m,C,(0,20.41,4.87),3.37,'gilt','jade')
    for s,side in sides():
        steps(m,s,(s*3.47,18,0),9.21,(-27+s*21,s*17,s*12,32),5.21,'scale','umber','bronze',lacing=True)
        for k in range(3):
            ribbon(m,'root',(s*(2.33+k*1.41),18.86,5.14-k*.61),10.71+k*1.77,3.53,
                   'violet' if k!=2 else 'wine',s*(4+k*6),hem='bronze',twist=s*15*k)
        b('root',(s*4.11,12.41,-4.71),(8.34,14.61,2.77),'violet',(14,0,s*11),top=.72,style='sash')
        b(C,(s*3.01,28.89,4.36),(2.21,9.41,1.47),'bronze',(-9,0,-s*44),top=.61)
        A,E,p=arm(m,s,C,(s*7.64,30.01,0),(7.81,7.23),(-48 if s<0 else -9,0,s*39),
            (-39 if s<0 else -48,-s*12,-s*11),4.21,'scale','scale','bronze')
        for k in range(3):
            b(E,(s*7.64,17.01+k*1.37,0),(4.34,.91,4.79),'gilt' if k==1 else 'bronze',(0,0,s*14))
            b(A,(s*(7.67+k*.61),30.31-k*.81,0),(4.86,3.47,5.41),'bronze' if not k else 'scale',
              (0,0,-s*14),top=.73,style='scale')
        fist(m,E,p,3.63,'scale',None,s,open=True)
    face(m,H,(0,37.31,1.11),(11.31,10.06,9.91),'undead','ink','sun',style='snarl',lip='wine')
    b(H,(0,40.44,-1.47),(13.47,9.71,11.01),'pine',top=.86,style='scale')
    wreath(m,H,(0,39.81,6.41),5.77,'bronze','jade')
    for s,side in sides():
        b(H,(s*3.17,37.37,6.11),(2.97,1.17,.54),'sun',(0,0,9*s),painted=stamp('.._../.._../.._..'))
        b(H,(s*1.47,34.41,6.11),(.81,1.71,.66),'bone',bottom=.11)
        rim(m,H,(s*5.87,33.67,3.46),1.81,.61,.77,'gilt',8)
        for i in range(3):
            b(H,(s*6.06,38.46-i*1.41,2.96),(2.67,4.11,4.14),'scale',(0,0,-s*11),style='scale')
    # Snakes are jointed, with a different resting S curve and rattle on each side.
    for j,(s,y,z,a,h,f) in enumerate([(-1,37,-1,12,31,4),(1,37,-1,10,32,8),
        (-1,41,-2,15,39,9),(1,41,-2,14,39,6),(-1,43,.4,10,46,5),(1,43,.4,11,45,9),
        (-1,44,-2,3,49,6),(1,44,-3,5,50,3),(0,44,-1,0,46,8)]):
        p=(s*4.71,y,z)
        T=m.bone('snake_'+str(j),p,H)
        x=s*a;material=['scale','pine','moss'][j%3]
        mid=(x*.77+s*2.71,1.67+(y+h)*.5,z-2.21,3.66,3.81)
        m.link(T,[(*p,3.87,3.77),mid,(x+s*1.47,h+1.67,z+2.01,3.41,3.29),
               (x,h,f-1.11,2.46,2.51)],material,style='scale',v=j%2)
        J=m.bone('viper_'+str(j),(x,h,f),T,(7+j%3*7,-s*19,-s*11))
        b(J,(x,h,f),(4.31,3.17,5.41),material,bottom=.83,style='scale',v=1)
        b(J,(x,h-1.11,f+.81),(3.17,1.33,4.27),'moss',bottom=.77,v=1)
        for k in (-1,1):
            b(J,(x+k*1.26,h+.37,f+2.66),(1.24,.84,.64),'sun',(0,0,k*17))
            b(J,(x+k*.97,h-1.46,f+2.77),(.64,1.31,.43),'bone',bottom=.11)
        if j%2:b(J,(x,h-1.81,f+3.46),(.57,.48,2.04),'scarlet',(26,0,0))
    missiles.venom(m)
    return m

def hooves(m,s,h,k,stance,w,mat):
    side='right' if s<0 else 'left';x=w*.74*s;b=m.box
    a,c,d=stance
    L=m.bone(side+'_leg',(x,h,0),'root',(a,s*11,c*s))
    K=m.bone(side+'_knee',(x,k,0),L,(d,0,-s*c*.53))
    b(L,(x,(k+h)/2,0),(w,h-k+2.01,w*1.29),mat,bottom=.79,style='fur')
    b(K,(x,k*.71,-.31),(w*.81,k*.87,w*.93),mat,bottom=.61,style='fur')
    b(K,(x,k*.41,-1.11),(w*.81,w*.31,w*.97),'hide',style='leather')
    b(K,(x,k*.43,-1.14),(w*.83,w*.14,w*.99),'bronze')
    ankle=(x,w*.38,0)
    # A backwards hock ends in two separate flat toes.
    r,t=m.bind(K)
    from numpy import array
    foot=r@ankle+t
    m.beam(K,(x,k*.41,-1.44),r.T@(array([foot[0],w*.26,foot[2]+w*.34])-t),
           w*.69,w*.71,mat,style='fur')
    for j in (-1,1):
        m.sole(K,ankle,(w*.26*j,w*.31,w*.41),(w*.47,w*.62,w*1.19),
               'pitch',top=(.76,.66),yaw=16*s+j*8,style='polish')
    return L,K
def minotaur():
    m=Body('minotaur',48,1.48);b=m.box
    C=m.bone('chest',(0,16,0),'root',(23,12,4))
    H=m.bone('head',(0,29,4.01),C,(-9,-16,-7))
    b('root',(0,15,0),(16.31,7.56,11.67),'fur',style='fur')
    b(C,(0,24,0),(23.73,17.74,13.07),'skin',bottom=.61,style='skin')
    b(C,(0,26.01,-5.61),(16.34,18.43,8.11),'umber',top=.73,style='fur')
    b(C,(0,16.71,0),(16.81,4.41,12.41),'hide',style='leather')
    b(C,(0,16.71,6.51),(6.71,5.06,2.14),'bronze',painted=meander())
    ribbon(m,'root',(0,16.11,7.31),9.37,7.31,'wine',-9,hem='bronze')
    m.beam(C,(-10.31,31.43,6.91),(7.81,18.11,5.93),4.21,3.43,'umber',style='leather')
    rivet(m,C,(-3.41,26.91,8.36),4.01,'bronze','ember')
    b(H,(0,35.04,7.71),(16.43,14.41,13.47),'umber',top=.84,style='fur')
    b(H,(0,31.43,14.31),(12.47,7.41,9.33),'fur',bottom=.81,style='fur')
    b(H,(0,32.01,18.31),(10.61,4.71,3.47),'pitch',top=.87)
    b(H,(0,28.61,13.94),(10.31,4.01,8.76),'umber',bottom=.71)
    b(H,(0,29.24,17.87),(8.44,1.21,1.77),'ink')
    rim(m,H,(0,29.41,20.04),2.71,1.03,1.17,'gilt',10)
    for k in range(5):
        b(H,((k-2)*1.71,40.44,-k*2.07+10.81),(6.76,8.74,6.77),'umber',
          (-18+k*17,0,-(k-2)*13),top=.41,style='fur',v=-k%2)
    T=m.bone('tail',(0,15,-5.81),'root',(21,-13,-33))
    m.link(T,[(0,15,-5.81,2.09,2.09),(0,10.07,-8.77,1.51,1.41),
              (0,5.77,-9.41,1.36,1.47)],'fur')
    b(T,(0,4.41,-9.41),(3.41,6.31,3.04),'umber',bottom=.13,style='fur')
    for s,side in sides():
        hooves(m,s,16,9,(-23+s*17,15,36),6.74,'umber')
        b(C,(s*5.67,27.87,5.61),(11.77,9.41,5.41),'skin',(4,0,s*7),bottom=.78,style='skin')
        A,E,p=arm(m,s,C,(s*12.01,28.46,0),(8.41,8.71),(-29 if s<0 else -46,0,(42 if s<0 else 31)*s),
                   (-49 if s<0 else -21,-s*9,-s*14),7.37,'skin','hide','bronze')
        b(A,(s*12.41,28.43,0),(9.41,8.77,10.36),'umber' if s<0 else 'skin',
          (0,0,-s*11),top=.71,style='fur' if s<0 else 'skin')
        for k in range(3):
            b(E,(s*12.01,13.41+k*2.71,0),(7.66,1.44,8.27),'bronze' if k!=1 else 'pitch',style='rivet')
        hand=fist(m,E,p,6.47,'umber_skin','hide',s,open=s>0)
        if s<0:
            g=Grip(m,m.grip(E,hand,(-6,-13,28)),hand,.96)
            g.haft(-13.67,19.09,'bark','gilt',2.41)
            g.box(0,16.41,0,4.71,11.14,4.47,'bronze',style='rivet')
            g.gem(0,16.41,2.31,4.66,'bronze','ember')
            for j in (-1,1):
                g.box(j*4.77,16.41,0,6.41,7.11,2.57,'pitch')
                for i in (-1,0,1):
                    g.box(j*(8.61-abs(i)*.97),16.41+i*6.11,0,6.76,7.91,3.14,'iron',
                          (0,0,i*j*17),top=.43 if i==1 else 1,bottom=.43 if i==-1 else 1,style='panel')
                    g.box(j*(11.94-abs(i)*1.47),16.41+i*6.91,0,2.41,7.94,1.61,'steel',
                          (0,0,i*j*26),top=.08 if i==1 else 1,bottom=.08 if i==-1 else 1)
        b(H,(s*2.97,32.43,20.07),(2.14,1.61,1.11),'ink',(0,0,-s*18))
        b(H,(s*4.94,36.16,14.31),(4.94,3.11,1.79),'ink',(0,0,s*19))
        b(H,(s*4.61,36.06,15.04),(3.71,1.19,1.16),'ember',(0,0,s*19))
        b(H,(s*4.87,37.94,14.04),(7.04,2.14,3.41),'umber',(0,0,s*19),style='fur')
        b(H,(s*10.31,36.41,5.61),(8.61,3.87,3.41),'fur',(0,0,s*21),top=.41,style='fur')
        horn=[(s*6.01,39.77,8.66,6.61,6.44),(s*11.87,39.63,9.41,4.74,4.81),
              (s*15.77,43.46,12.13,3.47,3.61),(s*16.37,49.41,14.01,.31,.43)]
        m.link(H,horn,'bone',v=1)
        m.beam(H,(s*8.01,39.67,8.96),(s*10.31,39.67,9.21),6.41,6.33,'bronze',top=.91)
    return m

def cyclops_smith():
    m=Body('cyclops_smith',43,1.42);b=m.box
    C=m.bone('chest',(0,14,0),'root',(15,9,-2))
    H=m.bone('head',(0,29,3),C,(-8,-9,4))
    b('root',(0,14,0),(19.77,9.43,14.01),'pitch',top=.77)
    b(C,(0,23,0),(23.43,19.77,15.46),'umber_skin',bottom=.81,style='skin')
    b(C,(0,29.03,0),(28.13,11.44,15.91),'umber_skin',top=.84,style='skin')
    b(C,(0,23.41,6.11),(15.46,15.41,4.76),'umber',top=.86,style='leather',painted=stamp(
        'x............x/#...o..o..o..#/x..xxxxxxxx..x/#..o......o..#/x..o......o..x/#..o......o..#/x...xxxxxx...x','bronze'))
    b(C,(0,15.46,0),(21.89,5.04,17.41),'pitch',style='leather')
    b(C,(-1.04,15.67,8.94),(7.04,4.81,1.74),'bronze',style='rivet')
    b(C,(-1.04,15.67,9.81),(4.36,2.77,1.11),'pitch')
    b('root',(0,10.43,7.77),(20.36,10.01,2.41),'umber',(18,0,0),top=.89,style='leather',
      painted=stamp('.x..............x./................../.x..............x./................../.x..............x./................../.x..............x./..x.x.x.x.x.x.x...','bone'))
    b(C,(7.01,14.31,9.47),(6.13,6.71,3.39),'hide',bottom=.87,style='leather')
    b(C,(7.01,15.71,11.07),(6.33,2.77,1.21),'umber',bottom=.87)
    rivet(m,C,(7.01,14.77,11.61),1.46,'bronze','gilt')
    b(H,(0,36.03,5.97),(15.76,16.13,14.39),'umber_skin',top=.74,style='skin')
    b(H,(0,32.36,10.61),(13.37,8.01,8.81),'umber_skin',bottom=.81,style='skin')
    b(H,(0,30.77,14.93),(7.77,1.01,1.04),'ink',(0,0,6))
    b(H,(0,29.04,11.14),(12.47,6.01,9.41),'pitch',bottom=.66,style='hair')
    b(H,(0,33.94,15.01),(4.36,3.31,3.74),'skin',top=.64,style='skin')
    b(H,(0,38.17,13.16),(10.79,7.41,2.61),'ink',top=.79,bottom=.84)
    b(H,(0,38.01,14.21),(9.67,6.17,1.71),'bone',top=.83,bottom=.74,v=2)
    I=m.bone('pupil',(0,38.21,14.63),H)
    b(I,(0,38.21,15.31),(4.77,4.31,.81),'ember',painted=stamp(
        '.*****./.*___*./*__!!_*/s__!!_s/s_____s/.s___s./..sss..','gilt','ember'))
    for s,side in sides():
        steps(m,s,(s*5.61,14,0),7.43,(-28+s*16,s*17,s*14,36),8.36,'pitch','umber','bronze','iron')
        m.beam(C,(s*8.01,34.61,-6.61),(-s*5.81,15.77,-7.77),3.37,3.54,'hide',style='leather')
        b(C,(s*8.31,34.61,0),(3.86,2.77,14.87),'hide',style='leather')
        b(C,(s*5.77,18.43,-8.71),(3.47,3.63,2.06),'bronze',style='rivet')
        if s<0:b(C,(0,23.71,-8.47),(4.77,5.31,3.44),'bronze',(0,0,45),style='rivet')
        b(C,(s*8.01,29.36,1.04),(4.17,13.11,14.46),'hide',(-4,0,-s*21),top=.71,style='leather')
        rivet(m,C,(s*6.37,29.36,8.47),2.44,'gilt','bronze')
        b(H,(s*3.47,41.01,14.14),(7.71,1.81,2.34),'pitch',(0,0,s*11),style='hair')
        b(H,(s*7.61,35.87,5.36),(3.16,4.67,4.17),'skin',(0,0,-s*11),bottom=.57)
        b(H,(s*5.97,31.41,12.41),(3.11,6.41,4.67),'pitch',(14,0,-s*19),style='hair')
        b(H,(s*3.94,29.04,15.11),(1.57,5.81,1.76),'bone',(7,0,-s*11),top=.11)
        A,E,p=arm(m,s,C,(s*14.14,29.03,0),(8.44,9.37),(-23 if s<0 else -35,-s*9,s*27),
            (-63 if s<0 else -21,0,-s*9),8.21,'umber_skin','basalt','copper')
        b(A,(s*14.41,28.46,0),(10.37,10.44,12.06),'umber_skin',(0,0,-s*16),top=.73,style='skin')
        for k in range(3):
            b(E,(s*14.14,12.61+k*2.83,0),(8.46,2.81,9.36),'pitch',style='rivet')
            b(E,(s*14.14,13.76+k*2.83,0),(8.57,.71,9.44),'rust' if s>0 else 'ember')
        hand=fist(m,E,p,7.41,'umber_skin','iron',s,open=s>0)
        if s<0:
            g=Grip(m,m.grip(E,hand,(-6,13,28)),hand)
            g.haft(-13.67,16.61,'bark','copper',2.97)
            g.box(0,14.37,0,18.43,9.04,8.36,'basalt',top=.87,style='rivet')
            g.box(0,14.37,0,6.04,11.67,9.87,'iron',style='panel')
            for k in (-1,1):
                g.box(k*8.57,14.37,0,4.04,11.04,10.13,'copper')
                g.box(k*10.79,14.37,0,2.31,9.07,8.36,'steel')
                g.box(k*5.11,14.37,0,1.01,9.31,8.74,'ember')
            g.gem(0,14.37,4.91,4.31,'copper','ember')
        else:
            smith_stones(m,hand,E)
            rim(m,H,(s*8.01,32.87,6.47),1.87,.93,1.13,'gilt',8)
            for k in range(3):
                b(A,(s*(14.41+k*.67),32.33-k*2.17,0),(11.41,4.33,13.01),'pitch' if k!=1 else 'copper',
                  (0,0,-s*14),top=.78,style='rivet')
    from .start_greek import anvil
    anvil(m)
    return m

def earth_sown(is_bow):
    m=Body('spartoi_archer' if is_bow else 'spartoi_warrior',39 if is_bow else 41,1.56);b=m.box
    sight=m.bone('sight_line',(0,16,0)) if is_bow else 'root'
    C=m.bone('chest',(0,16,0),sight,(14,-29,-9) if is_bow else (11,23,1))
    H=m.bone('head',(0,27,1),C,(-9,33,7) if is_bow else (-8,-24,0))
    b('root',(0,13,0),(11.64,6.37,8.11),'moss',style='sash')
    b(C,(0,21,0),(11.66 if is_bow else 13.77,12.41,8.47),'bark',bottom=.73,style='wood')
    b(C,(0,16.04,0),(11.77,2.77,9.23),'hide',style='leather')
    lamella(m,'root',(0,12.23,0),5.81,5.63,'umber' if is_bow else 'bronze','bronze' if is_bow else 'gilt',7)
    if is_bow:
        b(C,(0,26,0),(13.67,5.21,10.36),'pine',top=.77,style='sash')
        b(C,(.36,23.61,-6.69),(6.16,15.77,5.41),'hide',(0,0,23),bottom=.78,style='leather')
        for k in range(4):
            x=-4.41+k*1.41
            b(C,(x,32.01-k*.37,-6.64),(.66,9.43,.67),'bone',(0,0,26-k*5))
            b(C,(x-1.11,35.04-k*.37,-6.64),(1.34,4.01,1.41),'scarlet',(0,0,26-k*5),bottom=.33)
        m.beam(C,(-6.34,26.41,5.01),(5.14,16.41,4.41),2.71,2.71,'hide',style='leather')
    else:
        b(C,(0,22.94,1.01),(14.43,9.01,8.34),'bronze',bottom=.76,style='rivet')
        b(C,(0,24.77,0),(15.11,4.77,11.44),'bronze',top=.83,style='panel')
        rivet(m,C,(0,24.37,5.91),4.13,'gilt','jade')
    b(H,(0,31.61,1.04),(10.31,9.81,9.87),'bark',style='wood',
      painted=stamp('..x....o.../..o....o.../.........../___.....___/.___...___./.***...***./..o.....o../.....#...../.._._._._../.._._._._../.._.#.#._..','umber','jade'))
    b(H,(0,29.03,4.31),(7.41,4.87,4.23),'bark',bottom=.78,style='wood',
      painted=stamp('...##.../________/o_o__o_o/o_o__o_o/x.x..x.x','bone'))
    if is_bow:
        b(H,(0,33.41,-1.47),(11.87,11.66,8.77),'pine',(-4,0,0),top=.89,style='sash')
        b(H,(0,36.11,4.17),(12.47,4.04,6.01),'pine',(6,0,0),top=.87,style='sash')
    else:
        b(H,(0,35.31,1.46),(11.61,5.17,11.34),'bronze',top=.79,style='panel')
        b(H,(0,33.44,1.37),(12.04,.94,11.87),'verdigris')
        b(H,(0,31.87,6.74),(1.71,5.13,1.21),'bronze',bottom=.51)
        b(H,(0,38.44,-.41),(3.04,4.76,10.01),'moss',(-9,0,0),top=.69,style='plume')
    for s,side in sides():
        L,K=steps(m,s,(s*3.23,14,0),7.37,(-24+s*19,s*19,s*11,29),4.77,'bark','umber','bronze',
                  None if is_bow else 'bronze',lacing=is_bow)
        m.link(K,[(s*4.74,7.77,-1.11,1.81,2.01),(s*6.11,5.17,1.14,1.51,1.21),
                  (s*5.87,2.41,2.76,.36,.44)],'bark',style='wood')
        b(H,(s*4.93,31.41,3.54),(2.47,9.01,5.51),'pine' if is_bow else 'bronze',
          (-11,0,s*7),bottom=.53,style='sash' if is_bow else 'rivet')
        m.link(H,[(s*4.43,33.36,.41,2.51,2.23),(s*7.31,36.41,-1.71,1.81,1.67),
                  (s*8.46,39.14,-3.47,.46,.59)],'bark')
        b(H,(s*8.71,37.31,-.77),(2.43,4.01,2.47),'leaf',(37,0,-s*44),top=.11)
        A,E,p=arm(m,s,C,(s*7.61,24.61,0),(6.47,6.07),(-34 if s>0 else -21,0,s*(43 if is_bow and s>0 else 24)),
                   (-49 if s<0 else -37,0,-s*8),4.24,'bark','hide','bronze')
        b(A,(s*7.94,25.19,0),(6.44,4.01,7.11),'moss' if is_bow else 'bronze',
          (0,0,-s*13),top=.61,style='rivet')
        hand=fist(m,E,p,3.94,'bark',None,s)
        if is_bow:
            if s>0:bow(m,m.grip(E,hand,(-6,135,-25),'bow'),hand,1.08,'bronze','jade')
            else:m.bone('string_hand',hand,E)
        elif s<0:iron_spear(m,m.grip(E,hand,(12,8,23)),hand,.89)
        else:buckler(m,m.grip(E,hand,(-14,21,0),'shield'),hand,7.16,'bronze','verdigris','jade',chip=True)
    return m
def spartoi_warrior():return earth_sown(False)
def spartoi_archer():return earth_sown(True)

def harpy():
    m=Body('harpy',40,1.59);b=m.box
    C=m.bone('chest',(0,16,0),'root',(26,0,7))
    H=m.bone('head',(0,26.71,1.77),C,(-17,6,-6))
    b('root',(0,15,0),(11.81,7.93,9.67),'umber',style='plume')
    b(C,(0,21.03,0),(13.03,11.61,8.11),'fair',bottom=.67,style='skin')
    b(C,(0,22.91,0),(13.46,6.11,9.11),'wine',top=.87,style='plume')
    b(C,(0,24.01,0),(13.87,2.01,9.46),'bronze',style='rim')
    star(m,C,(0,22.44,5.14),2.97,'bronze','ember')
    T=m.bone('tail',(0,16.01,-3.11))
    for j in range(-3,4):
        feather(m,T,(j*1.54,16,-3.11),(j*3.57,9.31,-19.67+abs(j)*1.71),3.84,
                'wine' if j%2 else 'fur',light='flax')
    face(m,H,(0,31.36,2.04),(10.67,10.07,9.41),'fair','wine','sun',style='snarl',lip='wine')
    hair(m,H,(0,31.36,2.04),(10.67,10.07,9.41),'rust',11,bangs=False,curl=9)
    b(H,(0,34.87,6.11),(6.74,4.36,2.77),'wine',(0,0,-23),bottom=.33,style='plume')
    for s,side in sides():
        for j in range(3):
            feather(m,H,(s*4.47,33.04-j,4.01),(s*(7.04+j*2.33),40.87-j*2.97,-4.41),
                    3.17,'rust' if j==1 else 'umber',light='flax')
        rim(m,H,(s*5.44,27.87,4.31),1.71,.77,1.21,'gilt',8)
        wing(m,C,s,(s*5.61,24.61,.14),.89,'umber','rust','flax',high=9,sweep=-14,fold=-31)
        b(C,(s*6.01,24.43,.11),(4.31,5.31,5.61),'wine',top=.67,style='plume')
        for j in range(3):
            feather(m,'root',(s*(2.03+j*1.73),17,4.41-j),(s*(3.46+j*2.31),11.31-j*.71,3.47-j),
                    3.81,'rust' if j else 'wine',light='flax')
        x=s*3.11
        L=m.bone(side+'_leg',(x,15,0),'root',(-34+s*16,13*s,s*11))
        K=m.bone(side+'_knee',(x,9.41,0),L,(58,0,-s*7))
        b(L,(x,12.67,0),(5.41,7.03,5.91),'fur',bottom=.74,style='plume')
        b(K,(x,6.71,0),(2.51,7.87,2.76),'flax',bottom=.74,style='scale')
        b(K,(x,4.01,0),(3.07,1.77,3.43),'bronze')
        for j in (-1,0,1):
            m.beam(K,(x,3.77,0),(x+j*2.21,2.41,4.37-abs(j)),1.44,1.67,'flax',top=.71)
            b(K,(x+j*2.21,2.01,4.77-abs(j)),(1.11,2.77,1.16),'pitch',(-19,0,0),bottom=.07)
    return m

def satyr():
    m=Body('satyr',40,1.69);b=m.box
    C=m.bone('chest',(0,15,0),'root',(8,18,4))
    H=m.bone('head',(0,25,.61),C,(-5,-28,-9))
    b('root',(0,13.43,0),(11.74,7.36,8.31),'fur',style='fur')
    b(C,(0,20.44,0),(12.47,11.67,8.21),'skin',bottom=.73,style='skin')
    b(C,(0,22.51,0),(12.89,6.41,8.94),'moss',top=.81,style='sash')
    b(C,(0,15.46,0),(11.96,2.77,9.43),'umber',style='leather')
    m.beam(C,(-5.81,25.41,4.14),(6.37,15.41,4.11),2.01,2.14,'hide',style='leather')
    m.beam(C,(-5.81,25.41,-4.14),(6.37,15.41,-4.11),2.01,2.14,'hide',style='leather')
    b('root',(6.36,14.01,3.01),(6.67,7.11,4.61),'hide',(0,17,-12),bottom=.78,style='leather')
    b('root',(6.81,15.01,4.69),(6.71,3.87,2.77),'umber',(0,17,-12),bottom=.77,style='leather')
    rivet(m,'root',(7.31,14.41,6.21),2.13,'bronze','gilt')
    b(m.bone('tail',(0,14,-3.93)),(0,14.43,-6.14),(3.36,5.81,3.14),'bone',(-57,0,0),top=.41,style='fur')
    face(m,H,(0,30.01,1.34),(11.71,10.43,9.89),'skin','umber','leaf',style='wary',lip='wine')
    hair(m,H,(0,30.01,1.34),(11.71,10.43,9.89),'umber',7,curl=9)
    b(H,(0,25.47,5.57),(4.36,3.74,2.81),'umber',(-13,0,0),bottom=.37,style='hair')
    for s,side in sides():
        hooves(m,s,14,8,(-26+s*9,8,45),5.41,'fur')
        b(H,(s*7.61,30.06,1.94),(6.13,3.11,2.13),'skin',(0,0,s*26),top=.77,
          painted=stamp('......../..oooo../.o####o./........','hide'))
        m.link(H,[(s*4.77,34.41,1.47,3.37,3.47),(s*6.67,37.46,1.91,2.84,2.91),
                  (s*5.81,40.31,.11,1.83,1.67),(s*3.67,39.61,-2.14,.36,.41)],'bone')
        m.beam(H,(s*4.94,34.77,1.61),(s*5.77,36.11,1.81),3.49,3.48,'bronze')
        A,E,p=arm(m,s,C,(s*6.67,23.46,0),(5.37,5.77),(-11 if s<0 else -6,-8*s,s*17),
                   (-91 if s<0 else -33,19 if s<0 else -11,-s*9),4.17,'skin','skin','hide')
        b(A,(s*7.21,23.63,0),(5.04,4.11,5.87),'leaf',(0,0,-s*11),top=.78,style='sash')
        hand=fist(m,E,p,3.67,'skin',None,s)
        if s<0:
            g=Grip(m,m.grip(E,hand,(-6,-19,-14)),hand)
            for k in range(6):
                g.box(k*1.04,3.21+.53*k,.67,1.02,10.41-1.11*k,1.04,'linen' if k%2 else 'sand',
                      v=k%2,painted={'top':stamp('ooo/o_o/ooo','umber')})
            for k in range(2):g.box(2.61,4.31+k*2.33,.67,6.41,1.01,1.27,'bronze' if k else 'wine')
        else:
            rim(m,H,(s*7.34,28.46,2.94),1.31,.61,.86,'gilt',8)
            for i in range(3):b(H,(s*(3.74+i),33.77,5.47-i*2.21),(2.13,3.74,1.71),'leaf',
              (21,0,-s*(31+i*11)),top=.11)
    return m

def bronze_automaton():
    m=Body('bronze_automaton',45,1.48);b=m.box
    C=m.bone('chest',(0,15,0),'root',(13,13,0))
    H=m.bone('head',(0,32,1.14),C,(-7,-16,0))
    b('root',(0,14,0),(13.06,6.04,9.91),'verdigris',bottom=.76,style='rivet')
    b(C,(0,20.04,0),(8.44,10.41,7.13),'pitch',style='rivet')
    for j in range(3):
        b(C,(0,16.76+j*2.43,0),(11.04+j,1.11,8.77+j*.36),'bronze',style='rim')
    b(C,(0,27,0),(17.36,11.87,11.11),'bronze',bottom=.68,style='rivet')
    b(C,(0,31.64,0),(19.11,4.36,12.41),'verdigris',top=.83,style='panel')
    disk(m,C,(0,26.67,5.67),5.61,2.76,'pitch')
    rim(m,C,(0,26.67,7.01),5.47,1.41,2.11,'gilt')
    disk(m,C,(0,26.67,7.21),3.74,1.14,'ember',v=-1)
    star(m,C,(0,26.67,8.01),3.41,'gilt','sun')
    b(H,(0,36.04,.46),(10.04,9.43,9.41),'bronze',top=.8,style='panel')
    b(H,(0,36.41,4.81),(9.41,3.47,2.11),'pitch',bottom=.71)
    b(H,(0,36.31,5.91),(6.87,1.17,1.37),'ember')
    b(H,(0,39.61,0),(11.77,3.17,11.14),'verdigris',top=.71,style='rim')
    b(H,(0,42.01,-.41),(3.14,5.43,7.67),'gilt',(-11,0,0),top=.61,style='rivet')
    for s,side in sides():
        D=m.bone(side+'_valve',(0,26.67,8.04),C)
        b(D,(s*2.29,26.67,8.54),(1.74,7.11,1.44),'bronze',(0,0,-s*23),bottom=.73,style='rivet')
        steps(m,s,(s*4.06,14,0),7.61,(-19+s*11,s*11,s*9,21),5.43,'iron','pitch','verdigris','bronze')
        A,E,p=arm(m,s,C,(s*11.01,29.03,0),(7.94,9.37),(-23 if s<0 else -11,0,s*17),
                  (-34 if s<0 else -21,0,-s*6),5.37,'pitch','bronze','gilt',cuff=1.44)
        b(A,(s*11.01,29.03,0),(8.34,9.31,10.11),'bronze',top=.73,style='rivet')
        b(A,(s*11.01,29.87,0),(8.53,2.71,10.43),'verdigris',painted=meander())
        b(E,(s*11.01,21.03,0),(6.97,6.77,7.06),'pitch',(0,0,45))
        rivet(m,E,(s*11.01,21.03,3.74),3.41,'bronze','ember')
        b(E,(s*11.01,14.44,0),(9.11,2.04,10.54),'verdigris',style='rivet')
        b(E,(s*11.01,9.04,0),(8.11,6.77,8.41),'pitch')
        for k in range(3):
            b(E,(s*11.01,9.04,(k-1)*3.11),(8.44,7.11,2.77),'bronze',bottom=.84,style='panel')
        b(E,(s*7.11,9.51,2.13),(3.74,5.77,4.31),'bronze',(-24,0,-s*7),style='rivet')
        b(C,(s*4.01,30.04,-6.37),(4.01,12.71,5.67),'pitch',style='rivet')
        for k in range(3):b(C,(s*4.01,26.41+k*3.74,-6.37),(4.67,1.44,6.11),'bronze')
    return m

def smith_stones(m,hand,elbow):
    b=m.box
    stone=m.bone('boulder',hand,elbow)
    wrist=(hand[0],hand[1]+4.54,hand[2]+7.63)
    for name,p in ((stone,wrist),(m.bone('loosed',(0,10,0)),(0,10,0))):
        x,y,z=p
        b(name,p,(15.8,14.31,15.46),'basalt',(7,-11,19),top=.7,bottom=.88,style='ash')
        b(name,(x-1.11,y+.52,z+.54),(13.88,16.33,13.07),'basalt',(-13,7,-18),top=.67,style='ash',v=1)
        b(name,(x-.87,y+6.46,z+.21),(12.47,4.27,10.43),'peat',(-9,7,-19),top=.64,style='ash')
        b(name,(x+6.09,y-2.11,z+2.01),(5.13,7.63,9.17),'iron',(9,2,37),style='ash')
        b(name,(x+.51,y-2.17,z+6.09),(9.72,7.67,4.43),'bronze',(13,19,21),top=.69,style='ash')
        for s,_ in sides():
            m.link(name,[(x+6.17*s,y+6,z+.21,2.1,2.3),(x+3.46*s,y+3.86,z+6.57,1.98,2.19),
                         (x+.64*s,y+.71,z+8.41,1.51,1.16),(x+3.08*s,y-4,z+7.86,.36,.33)],'ember',style='shine')
            b(name,(x+7.26*s,y+.54,z+1.24),(2.03,5.46,3.47),'copper',(21,8,s*33),bottom=.57)
    for j in range(3):
        q=m.bone('chip_'+str(j),(0,9,0))
        b(q,(0,9,0),(5.72,4.61,4.69),'basalt',(19,11,21),bottom=.73,top=.59,style='ash')
        b(q,(0,9.09,.57),(2.58,6.04,5.13),'ember',(-13,43,9),top=.47,bottom=.56,style='shine')
        b(q,(-1.04,10.37,-1.03),(3.67,3.67,3.11),'copper',(21,9,14),top=.71)
        b(q,(2.43,8.36,.63),(3.01,3.21,3.76),'iron',(-11,3,7),bottom=.59,style='ash')
