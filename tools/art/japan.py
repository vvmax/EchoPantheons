"""Wind, thunder, the heavenly court and the river spirits."""
from .geometry import Body
from . import missiles
from .armory import (Grip,sides,stamp,rivet,drum_body,moon_mirror,kusanagi,
                      yata_shield,oni_kanabo,tengu_fan,kappa_shield)
from .pigments import color,emblem
from .details import arm,steps,fist,hair,face,links,rim,ribbon,star,feather,wing
from math import sin,cos,pi,radians,degrees
import numpy as np

def shide(m,b,p,scale=1):
    g=Grip(m,b,p,scale)
    for i in range(3):
        g.box((i%2)*.82,-.67-i*1.41,0,1.58,2.38,.47,'snow',(0,0,(1 if i%2 else -1)*33),style='sash',v=2)

def cord(m,b,pivot,rx,rz,silk='linen',count=10,w=1.84,papers=True):
    x,y,z=pivot
    for i in range(count):
        a,beta=(i+.5)*pi/count-pi/2,(i-.5)*pi/count-pi/2
        u=x+rx*sin(a);v=z+rz*cos(a)
        m.box(b,(u,y-.81*cos(a),v),(rx*pi/count*1.19,w,w*1.14),silk,(20,degrees(a),24),
              style='hair',v=i%2)
        if papers and i%3==1:shide(m,b,(u,y-1,v+.63),w*.54)
    for s,side in sides():
        m.box(b,(x+s*1.21,y-1,z+rz+.91),(w*1.13,w*1.31,w*1.1),silk,(0,0,-s*44),style='hair',v=1)
    m.box(b,(x,y-.76,z-rz),(rx*2,w*1.16,w),silk,style='hair')

def bead(m,b,p,sz,mat='jade'):
    g=Grip(m,b,p,sz)
    g.box(0,0,0,2.46,2.57,1.61,mat,(0,0,37),top=.75)
    g.box(.98,-1.23,0,1.45,2.54,1.16,mat,(0,0,-16),bottom=.57)
    g.bar((.76,-2.14,0),(-.49,-2.96,0),.99,.87,mat,top=.11)
    g.box(0,.14,.81,.82,.87,.39,'ink',(0,0,45))
def kabuto_plate(m,b,p,rows,w,h,d,mat,thread,ang=0):
    x,y,z=p
    for i in range(rows):
        m.box(b,(x+i*.41*ang,y-i*h,z),(w,h*1.21,d),mat,(3,0,-ang*6),style='panel',
            painted=stamp('.++...++...++./.oo...oo...oo.',thread),v=i%2)
    m.box(b,(x+(rows-1)*.41*ang,y-rows*h+.35*h,z),(w,.61,d+.08),thread,(3,0,-ang*6))

def storm_face(m,H,base,skin,mane,light,*,grin=False):
    x,y,z=base;b=m.box
    face(m,H,(x,y,z),(11.81,10.43,10.31),skin,mane,light,style='snarl')
    b(H,(x,y-3.63,z+2.03),(11.78,4.76,8.61),skin,bottom=.71,v=1)
    b(H,(x,y-2.94,z+6.01),(9.48,2.14,1.71),'ink',top=(.87,.91))
    b(H,(x,y-.84,z+5.33),(3.22,2.67,3.43),skin,top=.68,v=1)
    for s,_ in sides():
        b(H,(x+3.33*s,y+1.24,z+5.21),(5.73,1.36,1.61),mane,(0,0,s*21),style='hair')
        b(H,(x+s*4.04,y-2.33,z+6.81),(1.44,4.13,1.81),'bone',(7,0,-11*s),top=.13,v=2)
        b(H,(x+s*6.32,y-.37,z-.67),(4.57,3.61,2.67),skin,(0,-s*12,s*33),top=.53)
        b(H,(x+s*7.37,y-2,z+.69),(1.86,2.87,1.91),'gilt',(0,0,s*8),style='rim')
        if grin:
            for j in range(2):
                b(H,(x+s*(.84+1.42*j),y-2.62,z+6.81),(1.33,1.13,1.08),'bone',bottom=.81,v=2)
    b(H,(x,y+3.22,z-.69),(13.14,6.23,10.67),mane,top=.76,style='hair')

def fujin():
    m=Body('fujin',54,1.43);b=m.box
    C=m.bone('chest',(0,17,0),'root',(14,-16,-7))
    H=m.bone('head',(0,32,1.41),C,(-11,9,10))
    b('root',(0,14.07,0),(14.46,7.41,11.38),'indigo',bottom=.78)
    b(C,(0,24,0),(17.92,16.67,10.53),'scale',bottom=.68,style='skin')
    b(C,(0,18,0),(15.21,4.64,11.86),'violet',style='sash')
    b(C,(0,31.72,.38),(10.46,5.87,9.34),'scale',style='skin')
    cord(m,C,(0,19.37,0),7.51,6.1,'linen',10,1.91)
    # A squat, coiled stance. Each hand grips an end of the wind sack.
    hands=[]
    for s,side in sides():
        steps(m,s,(s*4.51,14.64,0),8.08,(-31+s*18,s*18,s*16,43),6.32,'indigo','scale','gilt',toe=19*s)
        sid=side+'_leg';b(sid,(4.51*s,11.62,0),(7.81,7.91,9.14),'violet',bottom=.69,style='sash')
        b(sid,(4.51*s,8.83,0),(6.09,2.43,6.89),'wine',style='sash')
        b(C,(s*4.16,28.66,4.77),(8.44,6.83,4.33),'scale',(0,0,s*14),bottom=.83,style='skin',v=1)
        for j in range(2):
            b(C,(s*2.52,25.14-2.56*j,4.81),(4.74,2.89,2.62),'scale',(0,0,-s*8),bottom=.82,style='skin',v=1)
        A,E,p=arm(m,s,C,(9.28*s,29.03,0),(7.98,7.41),
                  (-43 if s<0 else -26,-5*s,s*97 if s<0 else 92*s),
                  (-51 if s<0 else -39,s*9,s*52),5.87,'scale','scale','gilt',cuff=1.09)
        b(A,(s*9.39,28,0),(7.77,7.63,8.01),'scale',top=.72,style='skin',v=1)
        b(A,(s*9.31,23.14,0),(6.81,2.4,7.44),'bronze',style='rim')
        b(E,(s*9.28,16.51,0),(7.13,3.79,8.1),'wine',style='sash')
        hand=fist(m,E,p,5.43,'scale','gilt',s)
        r,t=m.bind(E);u,v=m.bind(C)
        q=u.T@(r@hand+t-v)
        m.bone(side+'_handle',hand,E)
        hands.append((s,q))
        b(E,(hand[0],hand[1],hand[2]),(3.71,3.93,6.27),'bone',(0,0,0),style='sash',v=2)
    F=m.bone('bag',(0,36,-8),C)
    for s,q in hands:
        m.bone(('left' if s>0 else 'right')+'_knot',q,F)
        r=(s*21.31,38.44,-4.41)
        m.beam(F,q,r,3.37,3.73,'bone',top=1.21,style='sash',v=2)
        b(F,r,(7.69,7.46,7.79),'wine',(-12,0,21*s),style='sash')
        m.link(F,[(*r,6.22,7.51),(s*18.72,44.22,-9.41,12.41,12.84),
                 (s*9.43,45.93,-10.34,13.38,14.14),(0,44.51,-11.27,11.59,12.86)],'bone',v=2,style='woven')
        b(F,(s*11.34,45.33,-10),(3.13,14.03,14.56),'verdigris',(8,0,s*9),style='woven')
        shide(m,F,(s*15.61,39.23,-4.67),1.2)
        ribbon(m,F,r,9.51,2.96,'scarlet',s*32,hem='gilt')
    storm_face(m,H,(0,36.64,1.97),'scale','rust','sun',grin=True)
    for i in range(-3,4):
        b(H,(i*2.12-2.93,42.66-i*.33,1.34),(4.21,12.81-abs(i)*.64,6.41),'rust',
          (-27,0,51-i*8),top=(.13,.37),style='hair',v=i%2)
    for s,_ in sides():
        b(H,(s*5.77,36,-.72),(3.83,8.64,7.47),'rust',(23,0,s*17),bottom=.41,style='hair')
    b(H,(0,40.44,3.49),(12.47,1.44,8.03),'gilt')
    bead(m,H,(0,40.58,7.8),.84,'jade')
    return m

def raijin():
    m=Body('raijin',52,1.31);b=m.box
    C=m.bone('chest',(0,18,0),'root',(8,6,-3))
    H=m.bone('head',(0,33,.81),C,(-9,-7,4))
    b('root',(0,15.46,0),(16.4,6.43,10.36),'ink')
    b(C,(0,26,0),(20.12,17.74,11.86),'rust',bottom=.73,style='skin')
    b(C,(0,33.73,0),(10.51,6.42,9.74),'rust')
    b(C,(0,20,0),(17.96,4.14,12.31),'indigo',style='sash')
    cord(m,C,(0,20.44,.63),8.63,6.41,'linen',13,2.38)
    b('root',(0,13.07,6.22),(6.16,9.94,1.57),'wine',(-11,0,9),bottom=(.67,.88),painted=stamp(
        '..xxx../.x.X.x./x..X..x/...XXX./..XXX../...X.../..X..../.X.....','gilt',scale=1))
    for s,side in sides():
        steps(m,s,(s*4.86,15.63,0),8.17,(-22+s*11,16*s,14*s,31),6.36,'ink','rust','gilt','pitch',toe=s*27)
        b(side+'_leg',(4.86*s,12.61,.14),(8.44,8.34,10.02),'indigo',bottom=.68,style='sash')
        b(side+'_leg',(4.86*s,9.69,.13),(6.36,2.47,7.44),'bronze',style='rim')
        b(C,(s*4.67,29.89,4.69),(10.1,7.95,6.84),'rust',(3,0,s*13),bottom=.78,style='skin',v=1)
        for j in range(2):
            b(C,(s*2.99,25.79-j*2.36,5.63),(5.96,2.81,2.69),'rust',(0,0,s*7),bottom=.82,style='skin',v=1)
        for j in range(4):
            b(C,(s*(1.38+2.28*j),29.17+j*1.41,8.29-j*.48),(2.84,3.09,2.91),
              'gilt' if j==1 else 'pitch',(0,0,45),style='polish')
        A,E,p=arm(m,s,C,(s*10.91,31.23,0),(7.87,7.42),
            (-21 if s<0 else -57,-s*4,43*s if s<0 else 65*s),(-76 if s<0 else -57,s*8,-s*19),
            6.37,'rust','rust','gilt',cuff=1.14)
        b(A,(s*11.54,30.77,0),(9.46,8.57,9.21),'rust',top=.72,style='skin',v=1)
        b(A,(s*10.81,26.64,0),(7.24,2.02,8.16),'pitch',style='rivet')
        b(E,(s*10.91,18.3,0),(8.28,5.67,9.23),'indigo',top=.77,style='panel')
        rivet(m,E,(s*10.91,18.37,4.43),3.12,'gilt','sun')
        hand=fist(m,E,p,5.84,'rust',s=s)
        W=m.grip(E,hand,(-6 if s<0 else 27,8*s,-s*31),side+'_bachi')
        g=Grip(m,W,hand)
        g.haft(-6.48,11.43,'bark','gilt',1.81)
        g.box(0,12.77,0,4.54,5.62,4.74,'linen',top=.83,bottom=.94)
        g.box(0,12.48,0,4.77,1.27,4.89,'wine',style='sash')
        g.box(0,-6.46,0,3.06,2.34,2.86,'bronze',bottom=.72)
    storm_face(m,H,(0,38.07,1.41),'rust','pitch','sun',grin=True)
    b(H,(0,43.46,1.21),(13.06,2.61,11.77),'indigo',style='sash')
    rivet(m,H,(0,43.58,7.36),2.73,'gilt','ember')
    b(H,(0,45.21,2.47),(3.67,8.49,3.47),'bone',(18,0,0),top=.16,v=1)
    for s,side in sides():
        for j in range(3):
            b(H,(s*(5.61+1.24*j),40.11-j*2.29,-1.7),(6.51-j*.64,8.11,9.28),'pitch',
              (-19,0,-s*(26+23*j)),top=.34,style='hair',v=j%2-1)
            b(H,(s*(2.34+j*1.67),44.27-j*.39,-.66),(4.13,7.34,7.31),'pitch',
              (-28,0,-s*(17+j*19)),top=.27,style='hair',v=j%2-1)
    ring=m.bone('drum_ring',(0,32,-10),'root',(6,0,0))
    rim(m,ring,(0,31,-11.41),26.35,1.77,1.77,'gilt',count=18,start=-88,end=88)
    for i in range(-3,4):
        t=i*.503
        p=(sin(t)*26.35,31+cos(t)*26.35,-11.43)
        D=m.bone('drum_'+str(i+3),p,ring,(-6,-i*7.5,-i*3))
        drum_body(m,D,p,5.74)
        A=m.bone('chime_'+str(i+3),p,D,(0,0,-i*29))
        rim(m,A,(p[0],p[1],p[2]+4.83),5.51,1.14,.91,'storm',count=10,alt='ice')
        b(A,(p[0],p[1]+7.39,p[2]+4.83),(3.68,3.68,1.67),'storm',(0,0,45),style='shine')
        b(A,(p[0],p[1]+7.39,p[2]+5.91),(1.96,1.96,.68),'snow',(0,0,45))
        for s in (-1,1):
            b(A,(p[0]+s*3.47,p[1]+6.35,p[2]+4.74),(1.42,3.92,1.03),'gilt',(0,0,20*s),top=.34)
    for s,_ in sides():m.beam(ring,(s*7,28,-5),(s*26.22,32,-11.48),2.67,2.82,'umber')
    return m

def night_silk(im,side):
    from PIL import ImageDraw
    w,h=im.size
    pen=ImageDraw.Draw(im)
    for i in range(w*h//22):
        x=(11*i+5)%w;y=(17*i*i+3*i+1)%h
        pen.point((x,y),fill=color('steel',5))
        if i%7==0:
            pen.line((x,y-1,x,y+1),fill=color('pearl',3))
            pen.line((x-1,y,x+1,y),fill=color('pearl',3))
            pen.point((x,y),fill=color('pearl',6))
    pen.line((0,h-2,w,h-2),fill=color('pearl',4))
    pen.line((0,h-4,w,h-4),fill=color('indigo',5))

def tsukuyomi():
    m=Body('tsukuyomi',53,1.66);b=m.box
    C=m.bone('chest',(0,20,0),'root',(-2,9,1))
    H=m.bone('head',(0,34,.5),C,(1,-23,4))
    b('root',(0,13.61,0),(14.16,14.61,10.36),'ink',top=.72,style='sash')
    b(C,(0,26,0),(11.74,13.86,7.99),'ink',bottom=.81,style='woven')
    b(C,(0,32.51,.22),(8.64,5.87,6.73),'snow')
    b(C,(0,20.83,0),(11.47,4.52,9.41),'indigo',style='sash')
    b(C,(0,20.09,0),(11.88,1.18,9.82),'pearl')
    rivet(m,C,(-2.01,20.24,5.07),3.12,'steel','spirit')
    K=m.bone('cloak',(0,32,-4),C,(8,0,3))
    b(K,(0,19.41,-5.15),(16.47,28.69,3.72),'indigo',top=(.76,.87),style='sash',painted={'back':night_silk})
    # The moon is a thin open arc, carried slightly off axis to frame the mirror arm.
    moon=m.bone('crescent',(0,34,-8),C)
    for j in range(13):
        t=radians(-65+j*16)
        u=radians(-65+(j+1)*16)
        r=17.4
        m.beam(moon,(sin(t)*r-3,34.4+cos(t)*r,-8),
               (sin(u)*r-3,34.4+cos(u)*r,-8),.54+3.69*sin(j*pi/13),1.79,
               'pearl',top=(.54+3.69*sin((j+1)*pi/13))/(.54+3.69*sin(j*pi/13)),v=1)
    for s,side in sides():
        steps(m,s,(s*3.13,18.3,0),9.33,(-3+s*8,12*s,5*s,8),4.37,'pitch','snow','indigo')
        b('root',(s*4.33,12.76,.09),(6.86,12.63,10.32),'indigo',(-2,0,s*14),top=.72,
          style='sash',painted=night_silk)
        ribbon(m,'root',(s*1.72,19.56,5.13),14.16,4.19,'pitch',s*9,hem='pearl',twist=s*8,lean=.67)
        m.beam(C,(-s*2.73,23.14+(s+1)*1.27,4.76),(s*4.84,33.48,3.29),2.21,1.54,'indigo')
        m.beam(C,(-s*1.18,25.39+(s+1)*.92,5.1),(s*3.87,33.99,3.68),.84,1.66,'pearl')
        A,E,p=arm(m,s,C,(s*6.38,31.47,0),(6.91,7.44),
                  (-17 if s<0 else -35,s*17,42*s if s<0 else 41),(-53 if s<0 else -35,s*7,-s*4),
                  3.78,'ink','indigo','pearl',cuff=1.28)
        kabuto_plate(m,A,(s*6.58,32.14,0),3,1.58,6.41,7.46,'steel','pearl',s)
        x,y,z=p
        sleeve=m.grip(E,(x,y+3.26,z),(6,11*s,6*s),side+'_furisode')
        b(sleeve,(x,y-2.42,z),(6.82,15.46,8.74),'indigo',(4,0,s*13),bottom=(1.34,.83),style='woven',painted=night_silk)
        b(sleeve,(x+s*1.64,y-9.61,z),(9.11,1.61,7.49),'pearl',(4,0,s*13))
        b(E,(x,y+.44,z),(5.14,2.52,6.11),'snow')
        hand=fist(m,E,p,3.82,'pale',s=s,open=s>0)
        if s<0:moon_mirror(m,m.grip(E,hand,(-1,-18,18)),hand)
        else:
            star(m,E,(x,hand[1]-1,z+4.42),2.04,'pearl','ghost')
    star(m,m.bone('true_star',(2.43,29.24,5.48),C),(2.43,29.24,5.48),2.83,'pearl','spirit')
    face(m,H,(0,38.67,.67),(8.91,9.86,8.48),'pale','ink','spirit',lip='wine')
    hair(m,H,(0,38.73,.67),(9.03,9.94,8.56),'ink',19,curl=6)
    b(H,(0,43.72,.38),(10.05,3.36,9.55),'indigo',style='woven')
    b(H,(0,43.04,.67),(10.47,.97,9.61),'pearl')
    b(H,(0,47.78,-1.34),(6.57,9.26,6.41),'pitch',(-12,0,0),top=(.68,.64),style='sash')
    b(H,(0,48.36,1.84),(2.16,8.29,1.24),'indigo',(-12,0,0),painted=night_silk)
    b(H,(0,51.57,-1.98),(4.97,1.34,4.77),'pearl',(-12,0,0),top=.68)
    star(m,H,(0,44.29,5.71),2.06,'pearl','ghost')
    for s,side in sides():
        b(H,(s*4.64,36.73,4.29),(1.62,13.04,2.62),'ink',(1,0,s*6),bottom=.57,style='hair')
        bead(m,H,(s*5.61,37.42,3.91),.73,'ghost')
    return m

def orochi(m):
    # Eight water apparitions, indexed in the order of the bites.
    for i in range(8):
        s=-1 if i<4 else 1
        a=abs(i-3.5)
        x=s*(2.71+a*11.11);y=63.44-a*a*2.7;z=-11.6+3*a
        B=m.bone('orochi_'+str(i),(x*.18,19,-6),'root',(0,0,0))
        m.link(B,[(x*.18,19,-6,5.17,5.13),(x*.68,32-a*3,-12-a,7.14,6.37),
               (x*1.07,y-6,-15+a*.57,6.26,6.32),(x,y,z,5.51,5.44)],'ice',style='scale',v=-1)
        g=Grip(m,B,(x,y,z))
        g.box(0,0,0,9.81,7.46,9.42,'ice',top=.72,style='scale')
        g.box(0,-.17,5,6.23,3.54,8.67,'frost',top=.82)
        jaw=m.bone('jaw_wave_'+str(i),(x,y-3.27,z+1.6),B)
        j=Grip(m,jaw,(x,y,z))
        j.box(0,-3.36,5,5.74,2.4,8.11,'ocean',(-8,0,0))
        j.box(0,-5.27,5,6.43,1.77,9.37,'ice',(-11,0,0),bottom=.78)
        j.box(0,-2.36,6.3,4.14,.44,4.2,'coral',(-6,0,0))
        tell=m.bone('surge_'+str(i),(x,y+4.8,z),B)
        spark=Grip(m,tell,(x,y,z))
        spark.box(0,6.4,3.8,3.6,3.6,2.1,'sun',(0,0,45),style='rivet')
        spark.box(0,6.4,5.1,2.35,2.35,.8,'snow',(0,0,45),v=2)
        for t in (-1,1):
            spark.box(5.2*t,2.94,1.44,.55,6.27,1.37,'sun',(17,0,-13*t))
        for t,_ in sides():
            g.box(3.11*t,1.38,4.53,2.89,1.73,2.78,'sun',(0,0,t*19))
            g.box(3.64*t,2.81,4.34,4.57,1.3,2.53,'ocean',(0,0,t*19))
            g.bar((2.72*t,.08,9.33),(6.44*t,1.49,10.43),.86,.93,'storm',top=.24)
            g.box(2.44*t,-2.83,9.02,1.47,3.55,1.71,'snow',bottom=.13,v=2)
            g.bar((2.72*t,1.61,1),(6.32*t,7.29,-3.71),2.61,2.84,'storm',top=.11)
            g.bar((3.11*t,0,1.41),(8.11*t,2.04,-6.14),2.45,3.16,'frost',top=.11)

def susanoo():
    m=Body('susanoo',49,1.37);b=m.box
    C=m.bone('chest',(0,18,0),'root',(13,-23,1))
    H=m.bone('head',(0,33,1.64),C,(-17,25,-4))
    b('root',(0,15.77,0),(13.7,7.34,8.94),'indigo')
    b(C,(0,25.86,0),(14.81,15.68,9.03),'ocean',bottom=.74,style='sash')
    b(C,(0,31.72,.54),(10.26,6.63,9.75),'skin',top=.62)
    b(C,(0,20.36,0),(14.01,4.16,9.66),'indigo',style='sash')
    cord(m,C,(0,20.81,.11),7.37,5.14,'linen',13,1.96)
    b('root',(0,14.22,5.13),(5.21,10.36,1.69),'ocean',(-8,0,-13),style='sash',painted=stamp(
        '.....x./...xx../.xx..../xx...../.xxx.../...xxx./...+.../..xx.../.x.....','ice'))
    for s,side in sides():
        steps(m,s,(s*4.13,16.29,0),8.54,(-23+s*17,s*21,s*12,32),5.41,'indigo','umber','bronze','steel',toe=25*s)
        b(side+'_leg',(4.13*s,13.07,0),(6.61,8.32,7.67),'ocean',bottom=.71,style='sash')
        kabuto_plate(m,'root',(s*5.08,17,0),3,1.99,5.74,10.87,'iron','ocean',s)
        m.beam(C,(-s*2.29,23.36,4.69),(s*5.91,33.67,3.33),3.29,2.28,'ice' if s>0 else 'snow',style='sash')
        m.beam(C,(-s*1.92,24.41,5.57),(s*4.78,33.4,4.1),1.04,1.43,'ocean')
        for j in range(3):
            b(C,(s*(3.46+.47*j),23.06+j*1.12,4.18+j*.21),(6.65,1.74,1.93),'iron',(0,0,s*7),style='rivet')
        A,E,p=arm(m,s,C,(s*8.01,30.74,0),(7.44,7.16),(5 if s<0 else -29,s*9,31*s),
            (-37,-s*12,-s*13),5.1,'skin','iron','bronze')
        kabuto_plate(m,A,(s*8.91,32.49,0),3 if s>0 else 2,1.75,7.66,7.48,'steel','ocean',s)
        b(E,(s*8.01,19.37,1.86),(5.81,6.14,3.34),'steel',bottom=.69,style='rivet')
        hand=fist(m,E,p,4.37,'hide','iron',s,open=s>0)
        if s<0:kusanagi(m,m.grip(E,hand,(31,-11,48)),hand)
        else:
            m.bone('bracer',hand,E)
            for j in range(3):bead(m,E,(8.01+(j-1)*1.78,17,2.87),.71,'jade')
    # A scabbard hangs behind the opposite hip.
    m.beam(C,(7.12,19.76,3.74),(15.46,9.71,-18.48),2.57,2.74,'pitch')
    for j in (0,1,6):b(C,(7.44+j*1.28,19.69-j*1.56,3.53-j*3.48),(3.16,1.43,3.21),'bronze',(64,0,24))
    K=m.bone('cloak',(0,31,-4.33),C,(21,0,8))
    b(K,(0,27,-4.37),(15.61,10.42,5.36),'indigo',bottom=.81,style='sash')
    for j in range(-2,3):
        m.link(K,[(j*2.37,28,-5,4.71,2.81),(j*3.07+3,19,-7,4.93,2.47),
              (j*4.12+9.77,12+abs(j)*1.23,-15,3.27,1.71),(j*4.16+14.73,15+j,-18.87,.33,.23)],
              'ocean' if j%2 else 'ice',style='sash',v=-1)
    face(m,H,(0,38.17,1.31),(10.11,10.48,9.53),'skin','ink','ice',style='snarl',scar=True,lip='hide')
    hair(m,H,(0,38.43,1.4),(10.39,10.72,9.77),'ink',15,bangs=False,curl=9)
    b(H,(0,41.03,1.24),(11.3,1.67,10.37),'ocean',style='woven')
    b(H,(0,44.47,-1.34),(5.21,2.87,4.37),'gilt')
    b(H,(0,46,-3.46),(7.41,6.13,10.47),'pitch',(-35,0,6),top=.66,style='hair')
    b(H,(0,33.21,5.47),(4.29,4.62,3.46),'ink',bottom=.31,style='hair')
    for s,side in sides():
        for j in range(4):
            b(H,(s*(4.78+j*1.17),39.48-j*.58,-1.36-j),(3.4,10.77+j*1.87,7.47),
              'pitch',(21+j*11,s*18,s*(9+j*9)),bottom=.24,style='hair',v=-j%2)
        b(H,(s*4.33,37.74,5.72),(2.14,10.53,2.09),'ink',(3,0,s*7),bottom=.33,style='hair')
        bead(m,H,(s*5.93,36,3.8),.83,'jade')
    orochi(m)
    return m

def sunrise(im,side):
    from PIL import ImageDraw
    w,h=im.size
    pen=ImageDraw.Draw(im)
    for i in range(-1,w+1,7):
        y=h//2+(i%3)*2-3
        pen.line((i,y-1,i+5,y-1),fill=color('wine',2))
        pen.line((i-2,y,i+2,y),fill=color('gilt',4))
        pen.line((i,y+1,i+6,y+1),fill=color('gilt',4))
    pen.line((0,h-2,w,h-2),fill=color('gilt',4))
    pen.line((0,h-4,w,h-4),fill=color('wine',3))

def amaterasu():
    m=Body('amaterasu',51,1.56);b=m.box
    C=m.bone('chest',(0,20,0),'root',(1,-13,-1))
    H=m.bone('head',(0,34,.5),C,(-5,17,-2))
    b('root',(0,11.38,0),(15.41,19.41,11.23),'wine',top=.67,style='sash')
    b(C,(0,26.83,0),(11.79,14.23,7.36),'snow',bottom=.69,style='woven',v=2)
    b(C,(0,32.57,0),(7.81,5.67,6.41),'pale')
    b(C,(0,21.08,0),(11.79,5.74,9.12),'scarlet',style='woven',painted=sunrise)
    b(C,(0,20.44,0),(12.23,1.48,9.46),'gilt')
    rivet(m,C,(0,20.48,5.12),3.64,'bronze','jade')
    # A lacquered red and gold sun behind the headdress, eight long spokes.
    halo=m.bone('halo',(0,36.57,-9.43),C)
    from .details import disk
    disk(m,halo,(0,36.57,-9.62),13.56,1.67,'scarlet',steps=16,style='flat')
    disk(m,halo,(0,36.57,-10.51),8.36,.97,'ember',steps=12,style='flat',v=-1)
    star(m,halo,(0,36.57,-11.72),7.31,'gilt','ember')
    for j in range(8):
        t=j*45
        a=radians(t)
        b(halo,(sin(a)*14.31,36.57+cos(a)*14.31,-8.92),(2.81,10.43,1.97),
           'gilt',(0,0,-t),top=.09)
        b(halo,(sin(a)*14.31,36.57+cos(a)*14.31,-7.88),(1.24,8.39,.94),
           'sun',(0,0,-t),top=.12)
    rim(m,halo,(0,36.57,-9.51),13.56,1.53,2.77,'gilt',count=16)
    rim(m,halo,(0,36.57,-9.51),10.61,1.11,2.11,'ember',count=16)
    K=m.bone('cloak',(0,33.49,-4),C,(14,0,0))
    b(K,(0,21.53,-5.84),(14.64,25.63,3.54),'scarlet',top=.68,style='sash',painted={'back':sunrise})
    for s,side in sides():
        steps(m,s,(s*2.7,17.34,0),8.56,(-5+7*s,s*15,4*s,8),4.28,'wine','bone','gilt')
        for j in range(3):
            P=m.bone(side+'_hem_'+str(j),(s*(1.12+j*1.67),19,2),'root',(6-j*7,0,s*(6+j*7)))
            b(P,(s*(1.12+j*1.67),11.09,4.26-j*1.67),(3.28+j*1.74,17.43-j*.76,3.81+j*1.38),
              'scarlet' if j<2 else 'bone',bottom=(1.61,.94),style='sash',painted=sunrise if j==2 else None,v=1 if j>0 else 0)
            b(P,(s*(1.12+j*1.67),3.73+j*.39,4.27-j*1.67),(5.37+j*2.61,1.2,3.98+j*1.43),'gilt')
        m.beam(C,(-s*2.59,23.28+(s+1),4.61),(s*4.74,33.94,3.32),2.27,1.73,'scarlet')
        m.beam(C,(-s*.76,26.53,5.22),(s*3.94,34.06,4.04),1.16,1.11,'snow',v=2)
        A,E,p=arm(m,s,C,(s*6.37,30.77,0),(6.37,6.46),
                  (-23 if s<0 else -35,s*14,s*49),(-47 if s<0 else -25,-s*6,s*18),
                  3.86,'snow','bone','scarlet')
        b(A,(s*6.37,28.22,0),(6.24,7.63,7.77),'bone',top=.72,style='woven',v=2)
        b(A,(s*6.37,30.77,0),(6.86,1.22,8.14),'gilt')
        x,y,z=p
        sleeve=m.grip(E,(x,y+3.26,z),(6,11*s,8*s),side+'_furisode')
        b(sleeve,(x+s*1.69,y-4.14,z-2.84),(7.96,15.92,10.34),'snow',(11,9*s,11*s),
          top=(.72,.69),style='woven',painted=sunrise,v=2)
        b(sleeve,(x+s*2.87,y-11.02,z-4.16),(8.34,3.12,10.52),'wine',(11,9*s,11*s),painted=sunrise)
        b(sleeve,(x+s*3.31,y-12.14,z-4.39),(8.57,.79,10.78),'gilt',(11,9*s,11*s))
        b(E,(x,y+1.12,z),(5.82,3.54,6.58),'scarlet',bottom=.87,painted=sunrise)
        hand=fist(m,E,p,3.74,'pale',s=s,open=s<0)
        if s>0:
            W=m.grip(E,hand,(-6,13,6),'shield')
            yata_shield(m,W,hand,.86)
        else:
            strip=m.grip(E,hand,(0,0,-5),'sun_thread')
            shide(m,strip,hand,1.54)
            bead(m,strip,(hand[0],hand[1]-7.46,hand[2]),1.2)
        m.link(K,[(s*4.64,31,-5,2.41,1.72),(s*11.37,21,-7.34,2.51,1.72),
                  (s*17.78,15.21,-6,2.5,1.6),(s*23.69,18.64,-4,.71,.43)],'scarlet',style='sash')
    B=m.bone('magatama',(0,32,4),C)
    for j in range(-3,4):
        x=j*1.74;y=28.64+.43*j*j
        b(B,(x,y,5.86-abs(j)*.34),(1.91,1.69,1.86),'gilt',(0,0,45))
        if j%2==0:bead(m,B,(x,y-.68,6.51-abs(j)*.33),.82 if j else 1.07,'jade')
    face(m,H,(0,38.94,.76),(8.87,9.87,8.47),'pale','ink','sun',style='watch',lip='wine')
    hair(m,H,(0,39.12,.73),(9.17,10.24,8.64),'ink',23,curl=9,bangs=False)
    b(H,(0,42.33,.89),(10.07,1.51,9.71),'gilt')
    star(m,H,(0,43.32,6.38),3.19,'gilt','ember')
    b(H,(0,46.19,-1.34),(6.33,4.68,6.77),'ink',top=.76,style='hair')
    b(H,(0,44.94,-1.34),(6.41,1.42,7.14),'scarlet')
    for s,side in sides():
        b(H,(s*4.76,35.04,4.37),(2.08,13.43,3.29),'ink',(4,0,s*7),bottom=.78,style='hair')
        for j in range(3):
            b(H,(s*(4.78+j*1.11),43.31-j*.82,3.12-j),(1.78,8.74-j,1.87),
               'gilt',(-11,0,-s*(26+j*19)),top=.27)
            b(H,(s*(3.46+1.07*j),41.78-j*.76,5.09-j*.73),(1.89,2.04,1.87),
               'scarlet' if j%2 else 'bone',(0,0,45),v=2)
        b(H,(s*5.81,38.09,3.73),(.61,5.12,.64),'gilt')
        bead(m,H,(s*5.81,35.61,3.71),.61)
    from .arrival import grotto
    grotto(m)
    return m

def stripe(im,side):
    from PIL import ImageDraw
    w,h=im.size
    pen=ImageDraw.Draw(im)
    for j in range(1,h,4):
        k=0 if j%8==1 else w-1
        end=w*.58 if not k else w*.39
        pen.polygon([(k,j-1),(end,j+2),(k,j+2)],fill=color('ink',1))

def oni_chieftain():
    m=Body('oni_chieftain',47,1.42);b=m.box
    C=m.bone('chest',(0,15,0),'root',(19,18,-7))
    H=m.bone('head',(0,30,3.8),C,(-23,-19,7))
    b('root',(0,13.43,0),(17.77,9.43,12.76),'umber')
    b(C,(0,23,0),(24.41,19.91,15.78),'scarlet',bottom=(.61,.69),style='skin')
    b(C,(0,20.07,4.17),(16.76,10.72,10.14),'scarlet',bottom=.76,style='skin')
    for i in (-1,1):
        for j in range(2):b(C,(i*3.23,22.26-j*2.85,9.23),(6.44,4.14,3.55),'scarlet',(5,0,i*12),bottom=.8,style='skin',v=1)
        b('root',(i*7.07,10.4,6.42),(6.4,8.78,4.32),'flax',(-9,0,i*14),bottom=.67,style='pelt',painted=stripe)
    b(C,(-10.59,29.3,.14),(11.64,8.36,14.61),'flax',(2,0,9),top=.76,style='pelt',painted=stripe)
    m.beam(C,(-11,30,7),(7,17,11),4.12,3.26,'hide',style='leather',painted=stripe)
    b(C,(0,15.46,0),(19.42,5.23,16.79),'hide',style='leather')
    b(C,(0,14.61,8.48),(19,4.33,4.67),'pitch',style='rivet')
    b('root',(0,9.77,6.43),(10.42,10.17,4.93),'flax',(-9,0,-12),bottom=.57,
        style='pelt',painted=stripe,v=1)
    b(C,(0,14.37,11.31),(6.33,5.96,2.77),'bone',bottom=.61,
        painted=stamp('......../.______./.._.._../.._.._../...__.../........'))
    for s,side in sides():
        steps(m,s,(s*5.61,13.66,0),7.51,(s*11-29,16*s,s*15,38),8.03,'rust','scarlet','pitch',toe=s*27)
        b(side+'_leg',(s*5.61,12,0),(10.63,7.56,11.93),'flax',bottom=.67,style='pelt',painted=stripe)
        b(C,(s*5.39,26.67,6.37),(11.54,8.24,6.91),'scarlet',(5,0,s*14),bottom=.72,style='skin')
        A,E,p=arm(m,s,C,(12.11*s,28.19,0),(9.46,9.21),
                  (-11 if s<0 else 9,s*7,33*s),(-64 if s<0 else -27,0,-s*6),8.12,'rust','scarlet',cuff=1.09)
        b(A,(s*12.69,27.46,0),(10.23,10.17,11.13),'scarlet',top=.72,style='skin')
        b(A,(s*12.11,21.14,0),(9.04,3.09,10.12),'pitch',style='rivet')
        b(E,(s*12.11,12.43,0),(10.77,5.11,12.21),'iron',style='rivet')
        for j in range(3):b(E,(s*17.84,12.47,3.44*j-3.44),(2.57,4.77,2.87),'steel',(0,0,-90*s),top=.15)
        hand=fist(m,E,p,7.69,'rust','iron',s,open=s>0)
        if s<0:oni_kanabo(m,m.grip(E,hand,(-12,33,26)),hand,1.09)
        else:
            b(A,(s*13,29.52,0),(12.47,8.34,14.86),'pitch',top=.65,style='rivet')
            for j in range(3):b(A,(12+j*2.33,33.47-j*.83,2.1),(2.87,8.42,3.12),'bone',(7,0,-j*29),top=.08)
    storm_face(m,H,(0,34.33,5.84),'scarlet','ink','sun')
    for s,side in sides():
        m.link(H,[(s*4.34,39.12,8.19,3.31,3.33),(s*6.66,43.21,10.1,2.52,2.52),
                   (s*5.67,47.78,11.61,.26,.38)],'bone')
        b(H,(s*5.58,41.31,9.41),(3.54,1.51,3.43),'gilt',(23,0,-s*27))
        for j in range(3):
            b(H,(s*(6.34+j*.84),34.31-j*2.63,3.12),(5.16,9.71,7.62),'ink',(12,0,s*29),
              bottom=.26,style='hair',v=j%2)
    b(H,(0,39.37,1.01),(12.76,6.61,11.13),'pitch',(-27,0,0),top=.74,style='hair')
    b(H,(0,42.01,-1.7),(6.3,3.67,5.61),'wine',style='woven')
    b(H,(0,44.22,-4),(6.72,6.83,10.3),'pitch',(-21,0,0),bottom=.67,style='hair')
    return m

def daitengu():
    m=Body('daitengu',48,1.51);b=m.box
    C=m.bone('chest',(0,18,0),'root',(8,-27,-3))
    H=m.bone('head',(0,33,.98),C,(-8,26,-2))
    b('root',(0,16.33,0),(13.94,8.16,9.44),'pitch')
    b(C,(0,25.21,0),(14.42,14.33,9.87),'bone',bottom=.74,style='woven',v=2)
    b(C,(0,19.39,0),(13.48,4.27,10.06),'pitch',style='sash')
    b(C,(0,32.26,0),(10.16,5.04,8.89),'wine',top=.72,style='sash')
    b(C,(0,25.41,5.41),(4.47,11.06,2.77),'ocean',painted=stamp(
        '...+.../..+x+../.+x.x+./..+x+../...+.../......./...+.../..+x+../.+x.x+./..+x+../...+...'))
    for s,side in sides():
        steps(m,s,(s*3.86,16.18,0),8.43,(-4+s*9,s*13,s*9,13),5.24,'pitch','bone','hide',lacing=True)
        b(side+'_leg',(s*3.86,12.58,0),(6.61,8.36,8.43),'pitch',bottom=.76,style='sash')
        wing(m,C,s,(s*3.96,30,-4.32),1.37,'ink','pitch','iron',high=8,fold=32,sweep=9)
        b(C,(s*4.01,27.56,4.68),(3.86,13.43,2.91),'ocean',(2,0,-s*12),style='sash')
        for j in range(3):
            b(C,(s*(3.28+j*1.03),23.56+j*4.19,6.42-j*.16),(3.02,3.37,3.32),
              'scarlet' if j!=1 else 'flax',(0,0,45),style='pelt')
        A,E,p=arm(m,s,C,(s*8.01,30.49,0),(7.41,7.44),(-17,s*6,s*26),(-46 if s<0 else -68,s*8,-s*11),
            4.77,'bone','pitch','bronze')
        b(A,(s*8.01,26.67,-1.34),(7.11,9.07,9.86),'bone',top=.67,style='woven',v=2)
        b(A,(s*8.01,23.13,-1.31),(7.26,1.47,10.11),'wine')
        hand=fist(m,E,p,4.19,'rust',s=s,open=s>0)
        if s<0:tengu_fan(m,m.grip(E,hand,(-5,12,16)),hand,1.06)
        else:
            W=m.grip(E,hand,(0,19,-9),'rosary')
            rim(m,W,(hand[0],hand[1]-3.41,hand[2]),3.4,1.77,1.64,'bronze',alt='umber')
            ribbon(m,W,(hand[0],hand[1]-6.6,hand[2]),5.41,1.79,'wine',13,hem='gilt')
    face(m,H,(0,38.17,.92),(10.64,10.14,9.71),'scarlet','ink','sun',style='snarl')
    hair(m,H,(0,38.17,.72),(10.87,10.47,9.92),'snow',16,curl=11,bangs=False,bias=1)
    b(H,(0,37.24,10.44),(2.86,3.57,12.87),'scarlet',(6,0,0),top=.76,v=1)
    b(H,(0,34.41,5.33),(9.12,3.36,3.67),'ink',bottom=.66)
    b(H,(0,31.72,5.14),(5.14,7.62,3.87),'snow',(-7,0,0),bottom=.19,style='hair',v=2)
    for s,side in sides():
        b(H,(s*3.21,39.73,5.97),(5.72,1.68,1.43),'ink',(0,0,s*21),style='hair')
        b(H,(s*3.66,35.04,7.21),(6.93,2.11,2.56),'snow',(0,0,s*19),style='hair',v=2)
        b(H,(s*3,34.37,7.09),(1.44,2.43,1.46),'bone',bottom=.11,v=2)
        b(H,(s*5.31,38.84,2.64),(1.03,10.84,1.36),'wine',(0,0,s*22))
    b(H,(0,44.01,1.6),(8.44,4.11,7.23),'pitch',(-9,0,0),top=.69,style='panel')
    b(H,(0,45.78,1.11),(6.28,1.14,5.14),'wine',(-9,0,0))
    return m

def karasu_tengu():
    m=Body('karasu_tengu',43,1.47);b=m.box
    C=m.bone('chest',(0,18,0),'root',(18,21,-4))
    H=m.bone('head',(0,29,2.32),C,(-14,-16,5))
    b('root',(0,16,0),(11.77,6.7,8.61),'ink')
    b(C,(0,23.67,0),(11.84,14.63,9.47),'pitch',bottom=.69,style='plume')
    b(C,(0,28.76,.33),(13.47,4.37,10.47),'wine',(3,0,-7),style='sash')
    b(C,(0,18.61,0),(10.64,2.81,8.96),'bronze',style='leather')
    b(H,(0,34.01,3.13),(11.63,10.86,11.41),'pitch',top=.74,style='plume')
    b(H,(0,33,10.31),(5.98,3.27,7.99),'iron',(7,0,0),top=.72)
    b(H,(0,31.81,14.17),(4.41,3.84,3.13),'iron',(-17,0,0),bottom=.22)
    J=m.bone('jaw',(0,32,8.3),H)
    b(J,(0,30.48,10.49),(5.06,1.67,6.52),'ink',(-7,0,0),bottom=.72)
    b(H,(0,39.47,3),(7.14,4.11,6.21),'wine',top=.65)
    b(H,(0,38.48,3.28),(7.11,1.26,6.33),'gilt')
    for s,side in sides():
        b(H,(s*3.64,34.18,8.57),(2.69,1.71,1.34),'ember',(0,0,s*17))
        b(H,(s*3.54,35.47,8.56),(5.21,1.46,1.88),'ink',(0,0,s*16))
        wing(m,C,s,(s*3.06,26.41,-3.39),1.04,'pitch','iron','ink',fold=21,high=24)
        L=m.bone(side+'_leg',(s*3.37,16,0),'root',(-21+s*16,9*s,9*s))
        K=m.bone(side+'_knee',(s*3.37,8.81,.42),L,(27,0,0))
        b(L,(s*3.37,12.24,0),(5.56,9.17,6.33),'ink',bottom=.74,style='plume')
        b(K,(s*3.37,5.41,.03),(2.91,8.41,3.14),'bronze',bottom=.61)
        for j in range(3):m.sole(K,(s*3.37,1.1,0),(0,1.02,2.47),(1.33,2.04,6.51),'bronze',yaw=s*8+(j-1)*23,top=.69)
        A,E,p=arm(m,s,C,(6.62*s,27.24,0),(6.48,6.38),(-8,7*s,26*s),(-32 if s<0 else -14,0,0),3.12,'ocean','ink','bronze')
        hand=fist(m,E,p,3.54,'pitch',s=s,open=s>0)
        if s<0:
            W=m.grip(E,hand,(4,6,25))
            g=Grip(m,W,hand);g.haft(-13.51,13.81,'umber','bronze',1.31)
            rim(m,W,g.p(0,16.51,0),3.09,1.28,1.34,'bronze',count=8)
            g.gem(0,16.36,0,2.61,'gilt','ember')
            for j in (-1,1):shide(m,W,g.p(2.07*j,14.77,0),.81)
    return m

def kappa_bowl(m,H,origin,scale=1):
    g=Grip(m,H,origin,scale)
    g.box(0,0,0,11.86,2.48,10.36,'moss',bottom=.79,style='pelt')
    g.box(0,1.14,0,9.37,2.17,8.94,'bone',bottom=.73,style='rim')
    W=m.bone('bowl_water',g.p(0,2.94,0),H)
    m.box(W,g.p(0,2.94,0),(7.7*scale,.85*scale,7.36*scale),'ice',style='polish',v=1)
    for s,_ in sides():
        g.box(s*4.29,2.19,0,1.01,1.77,9.14,'linen',style='rim')
        g.box(0,2.17,s*4.16,7.68,1.79,1.18,'linen',style='rim')
        for j in range(4):
            g.box(s*(4.42+j*.61),.93,2-j*1.72,2.26,3.54+j*.86,2.31,'pine',(17,0,-s*(31+j*19)),
                  top=.14,style='plume')

def turtle_back(m,C,p,scale=1):
    g=Grip(m,C,p,scale)
    g.box(0,0,0,17.74,18.19,8.91,'moss',bottom=(.67,.81),top=(.72,.91),style='scale')
    g.box(0,.34,-4.41,7.39,7.43,4.76,'pine',(0,0,45),style='panel')
    for j in range(8):
        t=j*pi/4
        g.box(6.11*sin(t),6.74*cos(t),-3.74,5.08,4.79,3.66,'pine',
              (21,0,-45*j),top=.89,bottom=.69,style='panel',v=j%2)
        g.box(8.81*sin(t),9.62*cos(t),-1.11,7.31,1.91,3.57,'linen',
              (12,0,-j*45),style='rim')
def flipper(m,E,p,s,r=1):
    g=Grip(m,E,p,r)
    g.box(0,-1.92,0,4.04,4.73,5.01,'scale',bottom=(.69,1.26),style='scale',v=1)
    for i in range(-1,2):
        g.box(0,-4.21,i*2.34,1.91,3.76-abs(i)*.56,2.19,'leaf',(-11*i,0,s*7),bottom=.57)

def kappa_elder():
    m=Body('kappa_elder',35,1.81);b=m.box
    C=m.bone('chest',(0,12,0),'root',(19,2,-3))
    H=m.bone('head',(0,24,3.11),C,(-23,-11,2))
    b('root',(0,11.61,0),(14.74,9.27,10.54),'scale',bottom=.72,style='scale')
    b(C,(0,17,0),(17.36,14.46,12.37),'scale',bottom=(.73,.79),style='scale')
    b(C,(0,16.91,5.07),(13.81,13.43,7.76),'moss',bottom=.74,style='scale',v=1)
    for j in range(3):b(C,(0,13.16+j*3.46,8.54),(9.71+j*.66,3.11,1.97),'linen',bottom=.88,v=1)
    turtle_back(m,C,(0,19.34,-5.36),1.11)
    b(C,(0,22.17,.77),(17.54,4.04,14.37),'wine',top=.72,style='sash')
    cord(m,C,(0,22,1.87),8.37,6.91,'bone',11,1.6,False)
    bead(m,C,(0,20.44,10),1.39)
    face(m,H,(0,27.28,5.11),(14.42,10.14,11.67),'scale','pine','sun',style='stern')
    b(H,(0,30.03,4.63),(15.18,5.41,10.53),'pine',top=.67,style='plume')
    kappa_bowl(m,H,(0,32.29,4.81),1.19)
    b(H,(0,25.79,12.13),(9.83,2.86,7.69),'linen',(4,0,0),top=.67,v=1)
    J=m.bone('jaw',(0,24.41,10.13),H,(-4,0,0))
    b(J,(0,23.89,12.14),(8.44,1.76,6.93),'bronze',bottom=.71)
    b(J,(0,21.92,11.1),(5.73,4.38,4.23),'snow',bottom=.26,style='hair',v=2)
    for s,side in sides():
        steps(m,s,(s*4.68,10.47,0),5.24,(s*12-18,18*s,s*15,23),6.26,'scale','leaf','pine',toe=s*31)
        b(H,(4.36*s,28.69,10.77),(5.69,1.83,2.31),'snow',(0,0,s*16),style='hair',v=2)
        b(H,(6.07*s,26.86,6.43),(4.26,10.33,4.14),'snow',(13,0,s*19),bottom=.36,style='hair',v=1)
        m.link(H,[(4.3*s,25.24,13.13,1.82,1.83),(7.14*s,23.43,14.05,1.61,1.43),(9.42*s,24.07,13.86,.52,.52)],'bone')
        A,E,p=arm(m,s,C,(s*8.46,20.32,0),(6.27,6.18),(-23 if s<0 else -35,-s*2,36*s),
                  (-44 if s<0 else -36,0,-s*6),5.67,'scale','scale','moss')
        b(E,(s*8.46,10.01,0),(6.11,2.79,7.02),'verdigris',style='panel')
        flipper(m,E,p,s,1.16)
    return m

def kappa_scout():
    m=Body('kappa_scout',29,1.89);b=m.box
    C=m.bone('chest',(0,9,0),'root',(11,-12,4))
    H=m.bone('head',(0,16,2.91),C,(-14,21,-4))
    b('root',(0,8.72,0),(11.3,6.18,8.29),'leaf',bottom=.67)
    b(C,(0,13,0),(11.58,10.17,9.14),'leaf',bottom=.79,style='scale')
    b(C,(0,11.86,4.04),(8.91,8.44,4.49),'linen',bottom=.73,style='scale',v=1)
    turtle_back(m,C,(0,12.64,-3.93),.76)
    b(H,(0,21.44,4.31),(14.27,11.31,10.83),'leaf',bottom=.77,style='skin')
    kappa_bowl(m,H,(0,26.69,4.32),1.01)
    b(H,(0,19.23,10.41),(7.04,2.13,5.39),'flax',top=.73,v=1)
    b(H,(0,17.94,10.44),(6.16,1.23,4.77),'bronze',bottom=.71)
    for s,side in sides():
        steps(m,s,(s*3.27,8.26,0),4.42,(s*17-4,9*s,11*s,9),4.33,'leaf','moss',toe=s*17)
        b(H,(s*3.89,21.87,9.84),(2.96,3.4,1.66),'ink',top=.87,painted=stamp(
            '.XX../.XX../...../...../..ss./.ss..','snow','jade'))
        b(H,(s*5.58,19.63,9.72),(2.33,.81,.76),'coral')
        A,E,p=arm(m,s,C,(6.1*s,15.77,0),(4.33,4.68),(-12,s*7,s*31),(-12 if s<0 else -51,0,0),3.49,'leaf','moss')
        flipper(m,E,p,s,.72)
    b(C,(0,16.38,1.26),(12.48,2.03,9.71),'ocean',style='sash')
    ribbon(m,C,(-3,16,.21),9.74,2.63,'ocean',-58,hem='snow',lean=-4.31)
    return m

def kodama():
    # A flowering burl, standing on two split roots. The canopy leans towards a sign.
    m=Body('kodama',25,1.92);b=m.box
    C=m.bone('chest',(0,5,0),'root',(2,0,4))
    H=m.bone('head',(0,11,.33),C,(-4,8,-11))
    b(C,(0,8.15,0),(7.73,7.56,6.51),'bone',top=.72,style='wood',v=2)
    b(H,(0,14.61,1.03),(13.28,9.78,11.86),'bone',bottom=(.67,.77),style='wood',v=2)
    b(H,(0,14.06,5.86),(8.44,6.43,4.14),'pine',top=(.82,.83),bottom=.78)
    b(H,(0,18.89,1),(14.26,3.98,12.12),'leaf',(0,0,-6),top=.72,style='pelt')
    b(H,(0,21.46,0),(2.14,6.88,2.38),'bark',(0,0,11),top=.61,style='wood')
    for s,side in sides():
        L=m.bone(side+'_leg',(2.22*s,6,0),'root',(4*s,0,6*s))
        b(L,(s*2.35,3.77,0),(3.62,4.43,3.91),'bark',bottom=.87,style='wood')
        m.sole(L,(s*2.35,1.46,0),(0,1.24,.63),(3.72,2.48,5.14),'bark',yaw=9*s,top=.67)
        b(H,(s*2,14.47,8.08),(1.72,2.38,1.13),'jade',bottom=.73)
        A=m.bone(side+'_arm',(3.39*s,9,0),C,(-17,s*6,s*26))
        b(A,(s*3.86,7,0),(2.46,6.73,2.79),'bone',top=.71,style='wood',v=2)
        b(A,(s*4.31,7.36,1.67),(2.78,6.68,1.93),'leaf',(7,0,-s*44),bottom=.17,top=.74,style='pelt')
        b(H,(s*3.01,22+s*.64,.21),(4.34,6.17,3.34),'leaf',(-11,0,-s*61),top=.21,style='pelt',v=1)
    for i in range(5):
        a=i*2*pi/5
        b(H,(-5.43+2.43*sin(a),19.33+2.43*cos(a),5.87),(3.37,3.53,1.89),'blush',
          (7,0,-72*i),top=.62,v=2)
    b(H,(-5.43,19.34,6.84),(2.46,2.54,1.66),'sun',(0,0,45))
    b(C,(0,9.4,3.46),(7.12,2.16,2.14),'wine',style='sash')
    b(C,(0,7.94,4.38),(2.09,2.31,1.8),'gilt',bottom=.72)
    return m

def hitodama():
    m=Body('hitodama',25,1.8);b=m.box
    C=m.bone('chest',(0,9,0),'root',(2,0,-8))
    T=m.bone('tail',(0,12,-2),C)
    mark=m.bone('thunder_sign',(0,29,0),'root')
    for s in (-1,1):
        m.beam(mark,(0,35,0),(s*6,29,0),1.6,1.6,'gilt')
        m.beam(mark,(s*6,29,0),(0,23,0),1.6,1.6,'gilt')
    b(mark,(0,29,0),(4.1,4.1,3.83),'ember',(0,0,45),style='shine')
    m.link(T,[(0,10,-1,8.17,7.53),(3.45,16,-3,6.42,5.51),(-1.27,20.33,-5,3.56,3.38),
              (-1.83,23,-7.41,1.81,1.91),(1.54,25,-9.41,.21,.23)],'ghost',style='cloth')
    b(C,(0,9,0),(11.74,9.24,10.42),'ghost',top=(.84,.77),bottom=.78,style='cloth')
    b(C,(0,6.23,.41),(10.61,6.01,8.51),'ice',bottom=.61)
    b(C,(0,9.3,3.36),(8.44,10.39,7.67),'storm',(0,0,-14),top=.52,bottom=.79)
    b(C,(0,9.87,6.57),(5.09,3.54,4.51),'snow',style='flat',v=3)
    b(T,(2.57,15.51,-3.11),(4.33,4.13,4.46),'ghost',style='cloth')
    m.link(C,[(0,5.43,6.16,4.21,3.63),(0,9.61,6.77,6.13,4.77),(-1.81,15.77,5.61,.62,1.04)],
           'snow',style='flat',v=3)
    for s,_ in sides():
        m.link(C,[(s*2.83,4.43,.17,3.52,4.13),(s*6.37,7.61,-.47,3.13,4.53),
            (s*5.61,11.31+s*1.41,.42,2.77,2.42),(s*8.46,15.72+s*2.06,1.43,.19,.31)],'ice',style='shine')
        b(C,(s*11.01,10.87+s*4.62,-.43),(1.93,2.23,1.91),'storm',(0,0,45))
        b(C,(s*7.33,6.77-s*1.73,2.41),(1.22,1.28,1.34),'ghost',(0,0,45))
    missiles.spark(m)
    return m

def karakasa_obake():
    m=Body('karakasa_obake',42,1.46);b=m.box
    C=m.bone('chest',(0,17,0),'root',(5,-8,9))
    H=m.bone('head',(0,35,0),C,(0,12,-5))
    L=m.bone('right_leg',(0,17,0),'root',(-19,0,-11))
    K=m.bone('right_knee',(0,9,0),L,(42,0,7))
    b(L,(0,13,0),(4.37,10.06,4.73),'bone',bottom=.67,v=2)
    b(K,(0,5.83,0),(3.66,7.71,4.01),'bone',bottom=.79,v=1)
    m.sole(K,(0,2.72,0),(0,3.07,1.33),(4.93,2.49,8.69),'bone',top=.77,v=1)
    m.sole(K,(0,2.72,0),(0,2.97,2.79),(5.09,2.87,1.41),'scarlet',top=.78)
    m.sole(K,(0,2.72,0),(0,1.91,1),(6.17,1.54,10.87),'bark',style='wood')
    for j in (-1,1):m.sole(K,(0,2.72,0),(0,.68,j*3+1),(5.71,1.36,1.83),'umber')
    b(C,(0,24,0),(2.11,18.38,2.19),'bark',style='wood')
    b(C,(0,17,0),(5.47,3.16,5.58),'bronze',style='rim')
    b(H,(0,36.69,0),(3.66,11.61,3.66),'bark',top=.68,style='wood')
    b(H,(0,38.78,0),(5.48,2.02,5.49),'gilt',style='rim')
    # One joint per rib. A little overlap prevents bright cracks as the canopy folds.
    for j in range(12):
        turn=m.bone('spoke_'+str(j),(0,38,0),H,(0,j*30,0))
        P=m.bone('paper_'+str(j),(0,38,0),turn,(-37,0,0))
        b(P,(0,27.47,0),(7.42,21.06,1.58),'scarlet' if j%3 else 'wine',top=(.09,.71),style='woven')
        b(P,(0,18.17,0),(7.36,1.11,1.83),'flax',top=(.94,.87))
        b(P,(0,23.61,0),(5.31,1.48,1.86),'wine',top=(.92,.84))
        m.beam(P,(.24,38,.44),(3.41,16.67,.54),.63,.93,'bark',style='wood')
        b(P,(0,17.04,.23),(6.47,1.41,1.52),'wine',(0,0,j%2*13-6),bottom=.78)
    facepart='paper_0'
    b(facepart,(0,26.61,1.38),(11.68,9.75,3.82),'ink',top=.74,bottom=.79)
    b(facepart,(0,26.62,2.37),(10.49,8.27,3.82),'bone',top=.81,bottom=.82,v=2)
    b(facepart,(.41,26.31,4.77),(5.8,6.72,1.66),'pitch',top=.81,bottom=.81,painted=stamp(
        '.XX..../.XX..../......./...*.../..*.*../...*...','snow','ember'))
    b(facepart,(0,20.01,1.43),(10.07,3.64,4.43),'ink',bottom=.69)
    T=m.bone('tongue',(0,20.19,2.31),facepart,(11,0,11))
    m.link(T,[(0,20.34,3,4.28,2.43),(.49,15.77,5.04,4.39,2.34),
             (-3.81,10.91,6.82,3.46,1.97),(-6.19,12.69,8.91,1.37,.91)],'blush',style='skin',v=1)
    return m

def yuki_onna():
    m=Body('yuki_onna',41.5,1.82);b=m.box
    C=m.bone('chest',(0,17,0),'root',(7,-16,3))
    H=m.bone('head',(0,29,.63),C,(-3,19,-9))
    b('root',(0,10.04,0),(13.08,17.63,9.44),'frost',top=.61,style='woven',v=1)
    b(C,(0,23.61,0),(9.89,12.53,6.54),'snow',bottom=.72,style='sash',v=2)
    b(C,(0,29,0),(5.87,5.08,5.04),'pale')
    b(C,(0,18.61,0),(9.13,4.81,7.29),'ice',style='sash',painted=night_silk)
    b(C,(0,18.76,0),(9.41,.84,7.74),'indigo')
    b(C,(0,19.3,-4.13),(11.57,6.91,4.47),'ocean',bottom=.71,style='sash')
    for s,side in sides():
        steps(m,s,(s*2.43,15.69,0),7.83,(-4+s*9,s*7,s*3,8),3.49,'snow','bone')
        P=m.bone(side+'_hem_0',(s*2.31,17,0),'root',(4,0,s*13))
        b(P,(s*2.31,10,.63),(7.61,16.91,9.57),'snow',top=(.49,.72),style='sash',v=2)
        b(P,(s*2.31,2.43,.67),(7.76,1.23,9.77),'ice',style='sash')
        m.beam(C,(-s*2.3,20.61+s,3.63),(s*4.41,29.3,2.22),1.46,1.47,'frost')
        A,E,p=arm(m,s,C,(s*5.31,26.91,0),(6.74,7.13),(-21 if s<0 else -30,s*3,s*12),
            (-83 if s<0 else -44,-s*16,-s*14),3.04,'snow','snow','ice')
        x,y,z=p
        sleeve=m.grip(E,(x,y+3,z),(-4,s*17,s*9),side+'_furisode')
        b(sleeve,(x+.86*s,y-1.42,z-.86),(6.19,14.26,8.87),'snow',(8,0,s*14),top=.74,style='woven',v=2)
        b(sleeve,(x+2.33*s,y-7.92,z-1.82),(6.23,1.33,8.84),'frost',(8,0,s*14))
        fist(m,E,p,3.09,'pale',s=s,open=s>0)
    face(m,H,(0,33.96,1.19),(8.2,9.47,7.99),'pale','ink','ice',lip='wine')
    hair(m,H,(0,33.94,1.03),(8.4,9.81,8.16),'ink',26,bangs=False,curl=6)
    b(H,(0,36.83,4.68),(8.73,3.01,2.27),'ink',style='hair')
    for s,side in sides():
        b(H,(s*4.13,28.27,4.06),(2.58,18.91,3.28),'ink',(4+s*11,0,s*6),bottom=.53,style='hair')
        for j in range(2):b(H,(s*(4.74+j*.88),36.52,-2.36),(1.17,1.11,9.27),'steel',(-18-j*13,-s*22,0))
    star(m,H,(4.07,36.53,5.63),2.52,'snow','ice')
    return m
