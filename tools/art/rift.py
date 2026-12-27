"""The shapes in the gap between worlds. Deliberate negative space, suspended metal."""
from math import sin,cos,pi,radians,degrees
from .geometry import Body
from .armory import Grip,sides,rivet,stamp
from .pigments import color,seed
from .details import links,rim,star,disk,feather

def constellation(im,side):
    from PIL import ImageDraw
    from random import Random
    w,h=im.size
    rng=Random(seed(('sky',w,h,side)))
    d=ImageDraw.Draw(im)
    for y in range(h):
        for x in range(w):
            q=abs(x*1.17-y+w*.21+1.07*sin(.44*y))
            t=int(4-max(0,q*4/w)+rng.random()*1.14)
            d.point((x,y),color('spirit' if x+y>h*.87 else 'ghost',t if t>0 else 0))
    for i in range(1+w*h//17):
        x=rng.randrange(w);y=rng.randrange(h)
        if i%7==5:
            d.line((x-1,y,x+1,y),color('ice',4))
            d.line((x,y-1,x,y+1),color('ice',4))
        d.point((x,y),color('storm',6 if i%2 else 4))

def coronet(m,parent,index,p,scale=1):
    """Five heraldic shapes in the same footprint, each broken at two points."""
    mat,glow=(('steel','storm'),('bark','jade'),('pearl','blush'),('gilt','ember'),('bronze','sun'))[index]
    B=m.bone('coronet_'+str(index),p,parent,(5,0,(8,-17,9,13,-8)[index]))
    g=Grip(m,B,p,scale)
    for a,l in ((22,125),(176,162)):
        rim(m,B,p,5.91*scale,1.71*scale,1.91*scale,mat,7,a,a+l,alt='pitch' if index==0 else None)
    if index==0:
        g.box(0,0,.03,1.51,11.67,1.51,'ice',top=.43)
        g.box(0,-.43,.34,.54,8.04,1.51,'storm')
        for s,side in sides():
            g.bar((.21*s,-.41,.03),(s*3.13,3.01,.03),1.44,1.61,'storm')
            g.bar((s*4.31,4.07,0),(s*5.61,8.91,0),2.71,2.77,'steel',top=.09)
        g.bar((-2.01,-4.47,.31),(1.71,-1.69,.31),1.47,1.67,'ice')
    elif index==1:
        g.box(0,-.63,.41,3.11,7.77,3.06,'bark',top=.71,style='wood')
        for j in range(6):
            a=pi*.33333*j
            g.box(3.43*sin(a),3.37*cos(a),1.67,2.46,4.77,1.31,'moss' if j%2 else 'leaf',
                  (0,0,-degrees(a)+21),top=.11)
        g.gem(0,.01,2.01,2.61,'bronze','jade')
        for s,side in sides():
            g.bar((s*3.47,4.77,0),(s*6.41,7.77,0),1.71,1.61,'umber',top=.31)
            g.box(s*6.21,6.61,1.06,2.34,3.11,2.31,'flax',bottom=.41)
            g.box(s*6.21,7.77,1.06,2.74,1.71,2.67,'bark',top=.67)
    elif index==2:
        disk(m,B,g.p(0,0,.31),4.34*scale,1.67*scale,'ice',steps=8,style='polish',v=2)
        rim(m,B,g.p(0,0,1.17),4.17*scale,.97*scale,1.07*scale,'wine',8,26,321)
        g.bar((2.67,3.33,1.51),(-1.11,-.37,1.51),.83,.87,'indigo')
        g.bar((-.76,.11,1.51),(.77,-4.67,1.51),.67,.67,'pitch')
        for s,side in sides():
            for i in range(3):
                g.box(s*(5.34+i%2),-2.61-i*2.01,.73,1.71,3.31,1.17,'snow',
                      (0,0,31*s),v=2)
        g.gem(0,5.61,1.71,2.91,'gilt','blush')
    elif index==3:
        disk(m,B,g.p(0,.41,1.04),3.77*scale,2.41*scale,'ember')
        star(m,B,g.p(0,.41,2.41),3.31*scale,'gilt','sun')
        for s,side in sides():
            for i in range(3):
                g.bar((s*5.37,1.41-i*1.57,.14),(s*(10.11-i),3.17-i*2.31,0),1.47,1.77,
                      'gilt' if i!=1 else 'ocean',top=.43)
        g.bar((0,-7.41,.04),(0,-3.76,.04),1.61,2.06,'gilt',top=1.41)
    else:
        for s,side in sides():
            for j in range(5):
                a=radians(27+j*29)
                g.box(s*5.87*sin(a),5.87*cos(a),1.21,2.57,5.04,1.33,'gilt' if j%2 else 'bronze',
                      (0,0,s*(45-degrees(a))),top=.11,style='panel')
            g.bar((0,3.81,.01),(s*2.91,-2.61,.14),1.69,2.01,'sun')
            g.bar((s*1.61,-4.67,0),(s*5.77,-7.41,0),1.61,2.44,'gilt',top=.21)
    # Cleaved tips, droplet and distinct school light.
    g.box(-1.01,6.11,.33,1.74,2.01,1.31,mat,(0,0,33),bottom=.19)
    g.gem(1.34,-5.41,.94,2.06,mat,glow)
    return B

def omens(m):
    """Short-lived shapes held by the king. Five casts are legible even
    with the particles turned off. All sockets are part of the actor."""
    def prop(name,p,parent):
        return Grip(m,m.bone('omen_'+name,p,parent),p)

    # Splintered ice lance with a counterweight and asymmetric side prongs.
    g=prop('lance',(-16.41,18.79,1.31),'right_grasp')
    g.box(0,1.09,0,2.14,41.43,2.09,'storm',style='shine')
    g.box(0,10.43,0,2.51,13.07,2.46,'steel',bottom=.87,style='rim')
    g.box(0,-16.77,0,2.41,5.04,2.57,'iron',bottom=.57)
    g.gem(0,-20,0,4.23,'steel','ice')
    g.box(0,27.04,0,6.04,23.11,4.11,'ice',top=.08,bottom=.34,style='polish')
    g.box(0,25.61,1.11,2.11,19.81,2.33,'storm',top=.13)
    for s,side in sides():
        g.bar((0,13.61,0),(6.44*s,21.14,0),2.37,2.49,'pearl',top=.77)
        g.bar((6.01*s,19.11,0),(4.34*s,27.61+2*s,0),3.01,2.61,'storm',top=.04)
    g.gem(0,14.61,1.54,4.41,'steel','spirit')

    # The sun's two eclipsing rings cradle a burning diamond.
    g=prop('disk',(0,43.04,21),'chest')
    g.box(0,0,0,9.61,9.61,6.31,'ember',(0,0,45),style='shine')
    g.box(0,0,3.46,7.13,7.13,2.87,'sun',(0,0,45))
    g.box(0,0,4.81,4.13,4.13,1.21,'snow',(0,0,45))
    for j in range(2):
        rim(m,g.b,g.origin,8.17,1.73,2.74,'gilt',8,180*j+21,180*j+159)
    for j in range(8):
        a=j*45;u,v=sin(radians(a)),cos(radians(a))
        g.box(10.03*u,10.03*v,0,2.21,6.41 if j%2==0 else 4.31,2.61,
              'sun' if j%2==0 else 'ember',(0,0,-a),top=.03)

    for s,side in sides():
        p=(16.41*s,18.79,1.31)
        g=prop('briar_'+side,p,side+'_grasp')
        g.box(0,.71,0,4.61,14.39,4.63,'bark',bottom=.61,style='wood')
        for k in (-1,1):
            g.bar((0,4.66,0),(s*k*6.41,11,0),3.71,3.66,'bark',top=.77,style='wood')
            g.bar((s*k*6.11,9.91,0),(s*k*4.77,19.31-k*2,.77),2.76,3.31,'leaf',top=.1)
            g.box(6.41*k,12.41,2.14,3.71,7.04,2.13,'leaf',(0,0,-k*51),bottom=.57,top=.04)
            g.bar((0,-4,0),(k*4.31,-8.86,2.61),3.76,3.31,'jade',top=.14)
        g.gem(0,9.61,1.04,5.71,'moss','jade')

        # Matching broken faces. The line in the glass continues in
        # the opposite hand when the shards close.
        g=prop('mirror_'+side,p,side+'_grasp')
        g.box(0,2.61,0,12.81,15.07,2.57,'pearl',top=.67,bottom=.91,style='polish')
        g.box(0,2.71,1.26,10.67,13.93,1.03,'ice',top=.76,bottom=.9,style='polish')
        g.box(s*2.71,11.31,0,4.03,7.01,2.66,'ice',(0,0,-s*27),top=.03)
        g.box(-s*2.74,-6.61,.14,4.73,9.71,2.66,'pearl',(0,0,-s*21),bottom=.06)
        g.bar((s*4.34,8.21,2.04),(-s*2.04,3.01,2.04),1.14,1.07,'violet')
        g.bar((-s*2.74,2.71,2.04),(s*1.41,-4.41,2.04),1.13,1.09,'blush')
        g.box(s*6.31,2,0,2.11,17.41,3.91,'wine',(0,0,s*7),style='rim',top=.67)
        g.gem(s*6.51,-3.31,2.11,3.37,'gilt','blush')

        # A fan of shadow quills sweeps back against the wheel, then
        # folds in towards the armour when the eagle crosses the arena.
        g=prop('quill_'+side,(s*17.64,45.46,-1.34),side+'_arm')
        for j in range(5):
            a=s*(18+j*16)
            d=21.31-j*2.37
            x,y=sin(radians(a)),cos(radians(a))
            g.box(x*(d*.5+3),y*(d*.5+3),-j*1.11,5.04,d,2.61,'indigo' if j%2 else 'ink',
                  (0,0,-a),top=.05,style='sash')
            g.box(x*(d*.47+3),y*(d*.47+3),-j*1.11+1.31,1.27,d*.91,.93,'gilt',
                  (0,0,-a),top=.03)
        g.gem(0,1,1.41,5.41,'bronze','sun')

def nameless():
    m=Body('nameless',84,1.52);b=m.box
    C=m.bone('chest',(0,24,0),'root',(8,4,0))
    H=m.bone('head',(0,51,1.04),C,(-5,-7,-6))
    # Nothing bridges the broken breastplate. The sky can be seen through the ribs.
    b(C,(0,25.41,0),(13.14,6.14,10.41),'pitch',bottom=.61,style='panel')
    b(C,(0,49.34,.01),(21.47,5.43,10.66),'ink',top=.67,style='sash')
    b(C,(0,50.34,-4.11),(14.36,8.64,6.11),'violet',top=.61,style='sash')
    P=m.bone('core',(0,38.44,1.01),C,(5,17,13))
    b(P,(0,38.44,1.01),(7.13,8.11,6.87),'ghost',(0,0,45),bottom=.73,
        painted={k:constellation for k in ('front','left','right','back','top','base')})
    star(m,P,(0,38.44,4.61),3.74,'pearl','storm')
    for j in range(7):
        a=radians(j*51+4)
        b(P,(5.77*sin(a),38.44+5.73*cos(a),1.41*cos(a)),(1.47,2.67,2.21),
          'spirit' if j%2==0 else 'ghost',(0,13,j*31),top=.11)
    b('root',(0,18.43,0),(15.46,11.66,10.84),'ink',top=.73,style='sash')
    for i in range(-2,3):
        length=16.31-(2*i+1)%5*1.41
        x=i*3.03
        B=m.bone('shroud_'+str(i+2),(x,19.81,3.47),'root',(-7+i*2,i*11,i*7))
        b(B,(x,20-length*.51,4.71),(3.74,length,2.77),'violet' if i==0 else 'pitch',
          bottom=.41,style='sash',painted=stamp('....+/..+../...+./..+../..+../.*.../..*../..*../.*.../.*.../.*...','steel','spirit'))
        b(B,(x,18.71-length,4.67),(2.14,2.71,1.54),'pearl',(0,0,11*i),bottom=.11)
    b(H,(0,57.73,-1.41),(13.01,13.07,9.33),'ink',top=.81,bottom=.73,v=-2)
    b(H,(0,57.47,3.37),(11.77,12.41,4.37),'ink',top=.73,bottom=.51,
      painted=lambda im,side:im.paste(color('ink',0),(0,0,*im.size)),v=-2)
    b(H,(0,64.04,.04),(12.47,4.33,11.04),'pitch',top=.61,style='panel')
    b(H,(0,62.94,5.71),(4.04,5.91,2.37),'steel',bottom=.04,style='panel')
    for s,side in sides():
        rib=m.bone(side+'_rib',(s*10.01,47.41,.01),C)
        m.link(rib,[(s*7.01,26.67,.01,3.74,5.67),(s*11.41,35.67,-1.31,4.31,6.41),
           (s*12.01,45.11,0,6.71,8.33),(s*8.01,49.13,-2,7.71,7.13)],'pitch',style='panel')
        for i in range(3):
            y=44.91-i*6.44
            m.link(rib,[(s*11.67,y+1.77,.71,4.21,6.41),(s*(8.61-i*.37),y,5.41,3.41,3.67),
                 (s*(4.41-i*.61),y-3.11,6.01,.34,.57)],'steel' if i!=1 else 'iron',style='rim')
            m.beam(rib,(s*11.01,y+2.67,-2.31),(s*4.01,y-1.11,-6.61),
                   4.37,4.14,'iron',top=.14,style='panel')
        b(rib,(s*11.13,46.01,3.17),(7.06,5.11,5.31),'pearl',(0,0,-s*44),bottom=.41,style='panel')
        b(C,(s*7.37,26.11,1.11),(6.11,7.44,9.61),'iron',(0,0,-s*23),bottom=.63,style='panel')
        m.beam(C,(s*8.44,27.13,5.87),(0,21.04,6.11),3.76,2.67,'steel',top=.31)
        b('root',(s*8.01,19.41,-2.01),(6.37,9.76,9.41),'iron',(0,0,s*21),top=.81,style='panel')
        for j in range(3):
            K=m.bone('tail_'+side+str(j),(s*(6.61+j),22.61,-2.81),'root',(17+11*j,7*s,s*(21+j*14)))
            b(K,(s*(6.67+j),13.01,-4.31),(5.09,21.11-j*3.33,4.37),'ink' if j!=1 else 'violet',
              bottom=.23,style='sash')
        # The cheek pieces leave a deep black keyhole in the visor.
        m.link(H,[(s*4.09,51.47,4.87,1.37,2.11),(s*6.94,58.41,4.37,3.11,4.67),
          (s*5.41,63.07,4.36,3.76,5.01),(s*1.67,63.93,5.31,1.74,2.71)],'steel',style='panel')
        b(H,(s*6.31,57.41,-1.04),(4.01,12.47,9.31),'pitch',(13,0,-s*17),bottom=.36,style='rivet')
        b(H,(s*5.61,63.07,5.01),(3.74,11.34,3.11),'pearl',(3,0,-s*34),top=.01,style='rim')
        b(H,(s*3.11,64.87,.56),(2.44,9.67,3.43),'pitch',(-13,0,-s*14),top=.11)
        A=m.bone(side+'_arm',(s*16.43,45.41,0),C,(-11,0,s*(24 if s<0 else 32)))
        E=m.bone(side+'_elbow',(s*16.43,34.87,.01),A,(-27 if s<0 else -52,0,-s*17))
        b(A,(s*16.47,45.87,.01),(10.67,8.01,12.41),'pitch',(0,0,-s*19),top=.61,style='panel')
        b(A,(s*16.76,43.04,.01),(11.37,1.44,12.81),'steel',(0,0,-s*19),style='rim')
        for j in range(3):
            b(A,(s*(16.47+j*2.11),49.71-j*1.17,-.87-j*1.71),(4.37,11.71-j,5.01),
              'steel' if not j else 'iron',(-17,0,-s*(31+j*19)),top=.06,style='panel')
        rivet(m,A,(s*16.34,46.77,6.47),4.11,'pearl','spirit')
        b(A,(s*16.37,39.01,0),(4.36,5.13,5.14),'iron',bottom=.46,style='rivet')
        b(E,(s*16.37,34.44,0),(3.14,3.14,3.11),'spirit',(0,0,45))
        b(E,(s*16.41,28.46,0),(7.33,8.71,7.41),'iron',bottom=.73,style='panel')
        b(E,(s*16.41,28.03,3.67),(4.17,10.36,2.43),'steel',top=.09,bottom=.51)
        b(E,(s*16.41,24.41,0),(6.41,1.41,6.61),'pearl')
        F=m.bone(side+'_grasp',(s*16.41,23.01,0),E)
        b(F,(s*16.41,20.87,0),(7.41,5.37,4.67),'ink',top=.77,style='rivet')
        for j in (-1,0,1):
            x=s*(16.41+j*2.44)
            m.link(F,[(x,19.11,.41,2.31,3.04),(x+s*j*.43,15.17+abs(j)*.81,1.41,1.94,1.94),
              (x,12.76+abs(j),4.41,.11,.13)],'steel',style='rim')
        b(F,(s*12.94,19.36,1.46),(2.44,5.77,2.84),'pearl',(-34,0,-s*22),bottom=.26)
    # A vertical orbit; a child joint keeps the sigil upright as it moves.
    T=m.bone('frame',(0,46.71,-9.41),'root',(-11,0,-5))
    O=m.bone('wheel',(0,46.71,-9.41),T)
    for j in range(5):
        a=radians(j*72);p=(35.71*sin(a),46.71+35.71*cos(a),-9.41)
        coronet(m,O,j,p,.98)
        rim(m,O,(0,46.71,-9.41),35.71,.83,1.04,'steel',6,j*72+21,j*72+53)
        b(O,(35.71*sin(a+.63),46.71+35.71*cos(a+.63),-9.41),(2.64,2.64,2.37),'spirit',
          (0,0,45-j*72))
    omens(m)
    return m

def echo_sentry():
    m=Body('echo_sentry',45,1.42);b=m.box
    C=m.bone('chest',(0,16,0),'root',(14,16,-6))
    H=m.bone('head',(0,29,.77),C,(-8,-19,7))
    b('root',(0,14.04,0),(11.77,5.41,7.77),'pitch',bottom=.51,style='rivet')
    b(C,(0,17.41,0),(7.13,3.01,6.11),'iron',top=.67)
    b(C,(0,20.36,0),(5.61,1.81,4.87),'spirit',bottom=.76)
    b(C,(0,26.01,0),(14.41,8.03,9.33),'pitch',bottom=.51,style='panel')
    b(C,(0,26.87,4.77),(7.04,7.31,1.67),'steel',(0,0,45),style='rim')
    b(C,(0,26.87,5.44),(5.77,5.71,1.57),'violet',(0,0,45),
       painted=stamp('.!....../..*..../..!*.../...*.../..!**../...*!../....!../.....*.','iron','spirit'))
    b(H,(0,34.87,.31),(10.01,10.43,10.06),'ink',bottom=.71,top=.81,v=-2)
    b(H,(0,37.04,0),(11.44,6.17,10.41),'iron',top=.64,style='panel')
    b(H,(0,34.76,5.41),(9.41,1.47,1.67),'steel',(0,0,-13))
    b(H,(0,33.67,5.81),(6.37,1.07,1.06),'spirit',(0,0,-13))
    S=m.bone('halo',(0,37.61,-6.61),H)
    for a in range(0,360,180):rim(m,S,(0,37.61,-6.61),8.36,1.77,2.14,'steel',5,a+21,a+163,alt='iron')
    for s,side in sides():
        b(H,(s*4.77,34.01,1.74),(2.34,11.04,6.67),'iron',(8,0,-s*16),bottom=.19,style='rim')
        b(H,(s*4.01,39.77,3.11),(2.91,8.77,3.17),'steel',(-18,0,-s*31),top=.09)
        b('root',(s*4.67,11.41,-.04),(4.36,7.01,6.14),'iron',(0,0,s*21),bottom=.41,style='panel')
        b('root',(s*2.41,5.69,-.21),(2.74,7.01,4.33),'ink',(11,0,-s*23),bottom=.06)
        b(C,(s*4.71,23.91,3.47),(3.01,7.31,3.21),'iron',(0,0,-s*33),bottom=.31,style='panel')
        A=m.bone(side+'_arm',(s*8.01,27.87,0),C,(-31 if s<0 else -14,0,s*24))
        E=m.bone(side+'_elbow',(s*8.01,21.04,0),A,(-54 if s<0 else -21,0,-s*11))
        b(A,(s*8.37,27.67,0),(6.81,5.94,8.77),'iron',(0,0,-s*19),top=.67,style='rivet')
        b(A,(s*8.61,30.77,0),(4.04,7.41,5.11),'steel',(-17,0,-s*41),top=.04)
        b(E,(s*8.01,21.11,0),(2.77,2.77,2.71),'spirit',(0,0,45))
        b(E,(s*8.01,15.77,0),(4.93,6.36,5.03),'iron',bottom=.71,style='panel')
        p=(s*8.01,11.41,.03)
        b(E,p,(4.36,4.11,4.67),'pitch',style='rivet')
        if s<0:
            g=Grip(m,m.grip(E,p,(16,17,28)),p)
            g.haft(-13.61,10.71,'pitch','steel',1.31)
            g.box(0,15.34,0,5.77,12.41,2.17,'steel',bottom=.66,top=.03)
            g.box(0,14.31,.84,2.41,10.31,1.71,'spirit',top=.06)
            g.gem(0,10.04,1.44,3.87,'iron','spirit')
        else:
            for j in range(3):
                b(E,(s*8.01,8.37,(j-1)*1.61),(2.53,4.31,1.31),'pearl',(j*13,0,-s*21),bottom=.06)
    return m

def rune_leech():
    m=Body('rune_leech',19,1.46);b=m.box
    # The same faceted fragment forms on the back, then leaves from the jaws.
    for joint in ('spit','loosed'):
        K=m.bone(joint,(0,10,0),'root')
        g=Grip(m,K,(0,10,0))
        g.box(0,0,0,3.69,3.69,3.84,'violet',(19,0,45))
        g.box(0,0,1.57,2.41,2.41,1.89,'spirit',(0,0,45))
        for s in (-1,1):
            g.bar((s*1.41,0,1.69),(s*3.67,-s*1.93,-3.11),1.81,1.91,'steel',top=.09)
            g.bar((0,s*1.41,.63),(-s*1.67,s*2.83,-5.43),1.74,2.01,'spirit',top=.09)
            g.box(0,-s*2.11,-3.33,1.14,1.27,1.87,'blush',(6,0,45))
    H=m.bone('head',(0,7.41,6.67),'root',(4,0,0))
    b(H,(0,7.81,8.41),(11.77,8.31,8.11),'pitch',top=.73,style='scale')
    b(H,(0,6.31,11.13),(6.81,5.44,4.44),'ink',bottom=.71)
    b(H,(0,6.44,13.43),(4.36,4.36,1.19),'spirit',(0,0,45))
    b(H,(0,6.44,14.06),(2.67,2.87,.93),'ink',(0,0,45))
    for s,side in sides():
        b(H,(s*3.86,9.21,11.83),(3.11,1.41,1.36),'ember',(0,0,s*17))
        b(H,(s*4.31,10.71,8.61),(3.61,6.31,5.04),'iron',(-33,0,-s*41),top=.14,style='rim')
        J=m.bone(side+'_mandible',(s*4.14,6.01,10.01),H)
        m.link(J,[(s*4.14,6.01,10.01,3.17,2.93),(s*6.11,3.67,13.41,2.43,2.77),
                  (s*4.01,4.31,16.37,1.67,1.71),(s*.91,6.47,17.41,.17,.14)],'steel')
    seg=[(6.41,5.01,10.13),(7.77,1.77,11.31),(8.44,-1.87,11.71),
         (8.14,-5.33,10.47),(8.67,-8.71,8.74),(11.41,-11.01,6.17)]
    B='root'
    for j,(y,z,w) in enumerate(seg):
        if j:
            py,pz,k=seg[j-1]
            B=m.bone('segment_'+str(j),(0,(y+py)/2,(z+pz)/2),B)
            jewel=('storm','jade','blush','ember','sun')[j-1]
            b(B,(0,(y+py)/2,(z+pz)/2),(w*.83,6.77,2.71),jewel,(-21,0,0))
            b(B,(0,(y+py)/2+4.17,(z+pz)/2),(2.14,3.41,2.41),jewel,(0,0,45))
        b(B,(0,y,z),(w,7.41,3.14),'ink',top=.78,style='scale')
        b(B,(0,y+3.41,z),(w*.77,4.93,3.46),'pitch',(-24,0,0),top=.36,style='panel')
        for s,side in sides():
            b(B,(s*w*.39,y+1.81,z),(w*.41,4.66,3.34),'iron',(-23,0,-s*17),top=.36,style='panel')
            if j<5:
                L=m.bone(side+'_claw'+str(j),(s*w*.34,y,z),B)
                m.link(L,[(s*w*.34,y,z,2.37,2.37),(s*(w*.64+1.41),y-.71,z-1.11,1.77,1.91),
                      (s*(w*.74+1.04),2.04,z+.71,1.41,1.46),(s*(w*.69+1.41),.14,z+1.61,.11,.21)],'pitch')
    m.link(B,[(0,12.01,-11.41,4.36,4.11),(0,16.11,-9.41,3.01,3.33),(0,18.61,-5.41,.11,.16)],'pearl')
    return m
