"""Temporary silhouettes belong to the same skeleton as their owner."""
from .armory import sides, stamp, rivet
from .details import feather, links
from math import sin, cos, radians

def trickster(m):
    # A running, red-maned wolf. Its ears repeat the two folds of the hood.
    b=m.box
    C=m.bone('hound',(0,17,-2))
    H=m.bone('muzzle',(0,21,13),C,(-5,0,3))
    b(C,(0,17,0),(11.41,9.78,26.7),'umber',(6,0,0),bottom=(.87,.69),style='pelt')
    b(C,(0,17.33,9.76),(13.26,16.58,15.46),'rust',(23,0,0),bottom=(.72,.81),style='pelt')
    b(C,(0,16.52,13.43),(10.02,13.08,8.23),'linen',(26,0,0),bottom=.45,style='pelt')
    b(C,(0,17.36,-11.22),(11.21,11.44,10.43),'rust',(-10,0,0),bottom=.87,style='pelt')
    cape=m.bone('pelt',(0,23,11),C)
    b(cape,(0,24,7.44),(14.79,4.52,12.81),'pine',(14,0,3),top=(.73,.91))
    b(cape,(0,21.04,13.39),(15.54,4.99,10.44),'pine',(14,0,-13),style='sash')
    b(cape,(0,19.37,14.01),(14.89,1.51,10.67),'gilt',(14,0,-13))
    b(cape,(-.7,14.74,16.58),(6.92,7.36,2.4),'pine',(6,0,-13),bottom=.57,style='plume')
    rivet(m,cape,(-.9,14.18,18.19),4.4,'gilt','jade')
    # One silk scarf, one torn linen streamer.
    for s,side in sides():
        m.link(cape,[(s*4,25,11,5.22,2.4),(s*9,26.8,2,6.42,2.66),
                     (s*10.6,25,-9,4.52,1.65),(s*13,29,-17,1.16,.94)],'pine' if s<0 else 'scarlet')
        for j in range(3):
            b(cape,(s*(6.55+.45*j),21.57-j*2.15,10.68-j*3.13),(4.87,10.96,6.34),
              'rust' if j==0 else 'pine',(42,4,-s*27),bottom=.18,style='pelt')
        for rear in (False,True):
            x=s*(4.67 if rear else 4.12);z=-11.63 if rear else 9.66
            L=m.bone(side+('_hind' if rear else '_pounce'),(x,16,z),C,(0,s*7,s*3))
            K=m.bone(side+('_hock' if rear else '_paw'),(x,8.5,z),L)
            b(L,(x,13,z),(6.13,11.82,8.14),'rust',(-27 if rear else 14,0,0),bottom=.66,style='pelt')
            m.link(K,[(x,10.16,z+1,4.38,4.64),(x,5.79,z-2.46,2.94,3.18),
                      (x,1.91,z,3.36,3.57)],'ink' if rear else 'umber')
            b(K,(x,1.68,z+1.32),(4.4,3.15,6.43),'pitch',top=.72)
            for toe in (-1,0,1):
                b(K,(x+toe*1.35,1.01,z+4.29),(1.17,1.78,2.04),'gilt',(-27,0,0),bottom=.34)
            b(K,(x,5.57,z-2.21),(3.65,1.62,4.27),'bronze',(13,0,0))
    T=m.bone('tail_brush',(0,18,-15),C,(-4,11,0))
    m.link(T,[(0,18,-15,4,4),(1,18,-23,6,6),(4,21,-30,8,7),(4,25,-36,5,5)],'rust',style='pelt')
    m.beam(T,(4,25,-36),(6,26.9,-42),5.2,5.2,'linen',top=.19,style='pelt')
    b(H,(0,24.38,18.05),(11.42,10.97,10.73),'rust',top=(.86,.9),style='pelt')
    b(H,(0,23.11,24.13),(6.17,4.38,10.22),'linen',top=.8,style='pelt')
    b(H,(0,23.82,28.59),(5.13,2.44,3.47),'pitch',(-5,0,0),bottom=.67)
    J=m.bone('snarl',(0,21,21.4),H,(-14,0,0))
    b(J,(0,20.87,25.09),(5.31,1.3,8.18),'wine')
    b(J,(0,19.83,24.81),(5.61,1.78,8.28),'linen',bottom=.68)
    b(H,(0,28.33,16.42),(12.47,5.61,13.31),'pine',(-5,0,0),top=.74)
    b(H,(0,28.64,23.17),(9.42,1.03,1.6),'gilt',(0,0,-9),top=.74)
    for s,_ in sides():
        b(H,(s*4.68,31.28,15.63),(5.1,9.89,5.56),'pine',(24,0,-s*28),top=(.1,.24))
        b(H,(s*4.61,31.53,17.23),(3.58,8.48,3.48),'copper',(24,0,-s*28),top=.12)
        b(H,(s*5.49,22.58,18.14),(4.01,8.2,7.96),'linen',(28,0,s*27),bottom=.19,style='pelt')
        b(H,(s*3.49,25,23.41),(3.8,1.86,.94),'pitch',(0,0,s*19))
        b(H,(s*3.46,25,23.91),(1.4,1.37,.46),'jade',(0,0,s*19))
        b(H,(s*3.62,26.37,23.81),(4.46,1.23,1.14),'rust',(0,0,s*17))
        b(H,(s*2.42,20.12,26.77),(1.03,3.17,1.04),'pearl',(-7,0,0),bottom=.13)
    # A copper falcon sweeping back low over the line. The tail has two long
    # ribbons instead of another pair of identical wing fans.
    C=m.bone('kite',(0,15,0))
    H=m.bone('beak',(0,17,6.4),C,(7,0,-6))
    b(C,(0,14.72,0),(8.64,8.9,17.96),'pine',(14,0,0),bottom=(.61,.71))
    b(C,(0,12.23,1.44),(7.13,5.64,13.42),'linen',(11,0,0),bottom=(.63,.69),style='plume')
    b(H,(0,17.11,8.92),(8.18,7.45,8.21),'rust',top=.82,style='plume')
    b(H,(0,19.21,8.14),(8.94,4.53,9.52),'pine',top=.76)
    b(H,(0,16.82,14.7),(3.47,2.9,4.28),'gilt',top=(.68,.74))
    b(H,(0,15.61,16.61),(2.43,3.43,2.29),'bronze',(16,0,0),bottom=(.46,.75))
    b(C,(0,12.42,8.48),(7.13,5.47,6.52),'pine',(-11,0,0),bottom=.68,style='plume')
    rivet(m,C,(-.61,11.44,11.48),3.24,'gilt','jade')
    for s,side in sides():
        b(C,(s*1.78,11,-.52),(2.93,4.76,6.27),'rust',(33,0,0),bottom=.5,style='plume')
        for j in range(2):
            b(C,(s*(1.07+j*1.34),8.56,-1.7),(.94,2.65,1.52),'bronze',(38,0,0),bottom=.53)
        b(H,(s*3,17.6,12.83),(2.72,1.56,1.29),'ink',(0,0,s*12))
        b(H,(s*2.71,17.5,13.41),(1.24,1.16,.83),'jade',v=2)
        b(H,(s*2.66,18.95,12.72),(3.05,.72,2.46),'gilt',(0,0,s*15))
        feather(m,H,(s*2.85,19,7.88),(s*6.9,25.74,2.34),3.18,'rust',light='gilt')
        feather(m,C,(s*1.91,13.49,-5.34),(s*5,9,-20),5.11,'rust')
        m.link(C,[(s*1.91,15,-5,4.11,1.41),(s*2.72,14,-16,3.18,1.22),
                  (s*6,11.2,-26,2.84,.85),(s*6,14,-34,.36,.33)],'pine' if s<0 else 'scarlet')
        W=m.bone(side+'_aero',(s*2,16,5.5),C,(2,-s*3,s*12))
        m.beam(W,(s*2.46,16.21,5.48),(s*14.5,19.32,7.44),4.51,5.07,'rust')
        m.beam(W,(s*13.47,19.62,7.87),(s*31.21,15.18,1.24),3.26,3.58,'pine',top=.32)
        for i in range(5):
            x=s*(4+i*3)
            b(W,(x,16.82+sin(i*.7)*2,6.67),(4.78,4.73,3.54),'pine' if i%2 else 'rust',
                (22,-s*5,s*18),bottom=.74,style='plume')
            b(W,(x,17.54+sin(i*.7)*2,8.39),(3.89,.74,.91),'gilt',(0,0,s*(19-i*7)))
        for i in range(9):
            x=4.16+i*2.73
            e=(s*(6.1+3.99*i),17.76+sin(i*.67)*2,-11.77+i*1.41)
            P=(s*x,16.15+sin(i*.47)*2.56,5.21)
            m.beam(W,P,e,4.79,1.47,'ink' if i>5 else 'pine',top=(.19,.41),style='plume',v=i%2)
            m.beam(W,P,(e[0]*.86,e[1]+1.11,e[2]*.49),4.21,2.19,'rust',top=.31,style='plume',v=i%2)
            m.beam(W,P,(s*x*1.12,P[1]+.55,-.34),4.37,2.39,'bronze' if i%3==1 else 'pine',top=.53)

def sleipnir(m):
    # Odin sits at a height of 34 units. Two offset pairs of hooves at
    # each end take separate beats in the gallop, with a folded pastern.
    density=m.density
    m.density=1.27
    b=m.box
    C=m.bone('sleipnir',(0,20,0))
    N=m.bone('mane',(0,27,12.8),C)
    H=m.bone('bridle',(0,40,22),N,(15,0,-1))
    b(C,(0,23,0),(16.71,15.87,34.43),'iron',bottom=(.76,.89),style='pelt')
    b(C,(0,23,12.4),(17.65,19.29,15.14),'wolf',(-8,0,0),bottom=(.71,.89),style='pelt')
    b(C,(0,23.27,-12.56),(17.31,17.74,16.28),'wolf',(9,0,0),bottom=.78,style='pelt')
    b(N,(0,33.15,16.26),(11.69,23.84,14.07),'wolf',(-23,0,0),top=(.73,.69),style='pelt')
    # The crest divides into blade-shaped tufts of cold foam.
    for j in range(7):
        y=31.61+j*2.39;z=10.14+j*1.73
        b(N,(0,y,z),(4.36,6.32,10.31),'frost',(-40,0,0),top=.49,style='hair',v=j%2)
        b(N,(0,y+1.58,z-2.95),(2.72,4.27,8.35),'ghost',(-46,0,0),top=.41)
    b(H,(0,41.27,25.79),(10.81,10.45,12.81),'wolf',top=.83,style='pelt')
    b(H,(0,36.57,31.72),(8.41,7.44,12.8),'iron',(27,0,0),top=(.84,.93),style='pelt')
    b(H,(0,33.67,36.88),(8.17,6.24,6.7),'pitch',(21,0,0),bottom=.79)
    b(H,(0,40.86,31.97),(3.36,9.23,1.86),'frost',(-18,0,0),bottom=.54)
    b(H,(0,42.96,32.36),(4.26,3.54,1.21),'bronze',(0,0,45))
    rivet(m,H,(0,42.96,33.34),2.48,'gilt','ghost')
    b(H,(0,35.27,34.11),(9.05,7.7,1.73),'hide',(29,0,0))
    b(H,(0,35.2,34.84),(9.15,7.77,.68),'bronze',(29,0,0))
    T=m.bone('tail_storm',(0,27,-18.54),C)
    m.link(T,[(0,27,-18,6,6),(-2,25,-25,6,5),(0,20,-28,6,5),
              (0,15,-32,7,5),(2,9,-38,3,2)],'iron',style='hair')
    for s,side in sides():
        m.link(T,[(s,26,-18,4,5),(s*3,26,-25,3,4),(s*3,22,-31,3,4),
                  (s*5,18,-34,3,4),(s*4,17,-41,.51,1.31)],'frost',style='hair')
        b(H,(s*3.54,47.32,23.91),(3.23,6.62,3.15),'iron',(18,0,-s*18),top=.49)
        b(H,(s*4.64,41.48,30.23),(2.81,2.38,4.1),'ink',(13,0,0))
        b(H,(s*5.79,41.5,31.74),(1.38,1.55,2.63),'ghost',(12,0,0),v=2)
        b(H,(s*5.34,43.89,29.52),(1.68,1.19,7.33),'bronze',(22,0,0))
        b(H,(s*3.07,33.5,40.32),(1.44,1.28,.85),'ink',(0,0,-s*14))
        m.beam(H,(s*3.76,44.88,21.14),(s*4.56,35.25,34.43),1.75,1.7,'hide')
        m.link(N,[(s*4.46,36,30.66,1.08,1.25),(s*8.15,29.54,20,1.19,1.27),
                  (s*8.45,30.6,12.42,1.17,1.35),(s*11.36,38,7.06,1.19,1.31)],'hide')
        b(C,(s*8.46,26.24,10.93),(3.27,10.28,12.97),'indigo',(4,-s*6,0),style='armor',bottom=.81)
        for k in range(3):
            b(C,(s*(8.84+k*.24),30.64-k*2.43,11.44),(3.28,3.29,12.21),'bronze' if k==0 else 'ocean',
              (-8,0,0),top=(.81,.94),style='panel')
        m.beam(C,(s*8.28,27.56,17.52),(s*1.78,19.45,20.44),2.51,1.95,'bronze')
        b(C,(s*8.23,23.34,-10.28),(2.71,14.28,16.17),'ocean',(-17,0,s*7),bottom=(.9,.68),style='plume')
        b(C,(s*8.9,19.61,-12.33),(2.11,1.72,14.8),'gilt',(-17,0,0))
        for j in range(4):
            x=s*(4.97 if j in (0,3) else 6.74)
            z=(-15.05,-8.16,7.27,14.41)[j]
            rear=j<2
            L=m.bone(side+'_stride'+str(j),(x,22,z),C,(-5 if rear else 4,s*4,s*2))
            K=m.bone(side+'_fetlock'+str(j),(x,11,z),L,(6 if rear else -6,0,0))
            b(L,(x,17.55,z),(5.18,13.07,6.91),'wolf',(-11 if rear else 7,0,0),bottom=.58,style='pelt')
            b(K,(x,10.62,z),(3.92,4.36,4.82),'iron',style='armor')
            m.link(K,[(x,10.54,z,3.38,3.47),(x,5.63,z-1.11,2.56,3.05),(x,2.93,z,3.22,3.67)],'iron')
            b(K,(x,6.8,z-.62),(3.53,1.24,4.22),'gilt')
            m.sole(K,(x,1.75,z),(0,1.57,.79),(4.62,3.14,6.41),'pitch',yaw=s*3,top=(.68,.74))
            m.sole(K,(x,1.75,z),(0,.48,.78),(4.71,.96,6.44),'frost',yaw=s*3)
    b(C,(0,31.52,-1.7),(19.35,3.89,16.74),'hide',style='leather',top=(.91,.73))
    b(C,(0,20.51,20.44),(5.83,6.09,2.58),'indigo',(0,0,45))
    rivet(m,C,(0,20.58,22.26),4.67,'gilt','ghost')
    m.density=density

def herd(m):
    # The beast-shadows of Veles are small aurochs carved in black bog oak.
    b=m.box
    C=m.bone('herd',(0,14,0))
    H=m.bone('bull',(0,16,11),C,(-8,-7,4))
    b(C,(0,13.61,0),(12.47,12.41,23.01),'pitch',bottom=(.67,.88),style='pelt')
    b(C,(0,15.81,6.21),(14.11,14.28,13.63),'iron',(7,0,0),bottom=.78,style='pelt',v=-1)
    b(H,(0,17.92,13.5),(10.79,11.44,10.2),'ink',bottom=(.76,.81),style='wood')
    b(H,(0,14.37,18.16),(9.28,5.98,7.88),'pitch',top=.72)
    b(H,(0,20.86,14.96),(12.02,6.31,9.78),'pitch',top=.76,style='pelt')
    for s,side in sides():
        b(H,(s*2.52,14.98,22.17),(1.72,1.22,.81),'ink')
        b(H,(s*3.39,17.84,18.47),(2.21,1.41,.84),'jade',(0,0,12*s))
        for k in range(3):
            b(H,(s*(1.46+k*1.72),21.57-k*.31,19.36),(2.06,5.28-k*.41,1.91),'iron',
              (-8,0,-s*16),bottom=.26,v=-1,style='pelt')
        m.link(H,[(4*s,21.5,13.8,4,4),(9*s,20.27,14.32,3.54,3.59),
                  (13*s,22.32,15.26,2.38,2.74),(13.66*s,27.23,18.14,.42,.51)],'frost')
        b(H,(s*8.46,20.48,14.22),(1.63,4.27,4.14),'copper',(0,0,15*s))
        b(C,(s*5.96,15,7.45),(3.15,10.78,8.46),'ink',(21,0,0),bottom=.32,style='pelt')
        for end in (-1,1):
            x=s*4.44;z=end*7.9
            B=m.bone(side+str(end+2)+'_cloven',(x,12,z),C)
            b(B,(x,8.4,z),(4.36,9.12,5.45),'ink',(6*end,0,0),bottom=.66)
            b(B,(x,4.38,z),(3.14,6.22,3.52),'iron',bottom=.81)
            b(B,(x,1.27,z+.42),(3.89,2.54,5.68),'pitch',top=.71)
    T=m.bone('tail_oak',(0,16,-11),C,(-7,9,0))
    m.link(T,[(0,16,-11,1.77,1.86),(0,14,-14,1.42,1.63),(0,6,-13,1.11,1.84)],'pitch')
    b(T,(0,5.03,-13),(2.68,5.13,2.79),'iron',top=.41,style='pelt')
