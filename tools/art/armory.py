"""Signature weapons. Coordinates are relative to the grip before posing."""
from .pigments import emblem, color
from math import sin,cos,pi

AXIS = ('right','left')
def sides():
    return ((-1,'right'),(1,'left'))

def stamp(pattern,base='gilt',shine='storm',**opts):
    return emblem(pattern,{'#':(base,1),'o':(base,3),'x':(base,4),'+':(base,5),
                  'X':(base,6),'s':(shine,2),'*':(shine,4),'!':(shine,6),'_':('ink',0)},**opts)
def rivet(m,b,loc,size=1,metal='gilt',gem='storm',rot=45):
    x,y,z=loc
    m.box(b,(x,y,z),(size,size,size*.35),metal,(0,0,rot))
    m.box(b,(x,y,z+size*.2),(size*.57,size*.57,size*.28),gem,(0,0,rot))

def mjolnir(m,b,grip,scale=1):
    """Split striking faces on each side of a bright central storm knot."""
    def piece(x,y,z,w,h,d,mat,**opts):
        p=tuple(a+t*scale for a,t in zip(grip,(x,y,z)))
        m.box(b,p,(w*scale,h*scale,d*scale),mat,**opts)
    piece(0,-2,0,1.8,14,1.8,'bark',style='wood')
    for y in range(-4,5,2):
        piece(0,y,0,2.1,1.24,2.1,'hide',angles=(0,0,-12),style='leather')
    piece(0,5.3,0,2.6,1.5,2.6,'gilt',top=.72)
    piece(0,6.1,0,1.75,1,1.75,'ice')
    piece(0,-4.1,0,3.55,2.2,3.55,'gilt',top=.68)
    piece(0,-5.24,0,4,.65,4,'pitch')
    piece(0,-9,0,9,6.75,5.65,'iron',style='panel')
    for s,side in sides():
        piece(s*5.2,-9,0,2.45,7.3,6.7,'steel',style='rim')
        piece(s*6.79,-9,0,1.15,6.2,5.5,'pitch')
        piece(s*7.42,-9,0,.33,5.1,4.35,'ice',style='panel')
        piece(s*3.9,-9,0,.88,7.8,7.2,'gilt')
        piece(s*3.03,-9,0,.48,6.74,5.92,'storm')
        for y in [-12.2,-5.8]:
            piece(s*1.85,y,0,3.06,1.24,6.34,'bronze')
        piece(s*5.65,-9,3.51,1.18,3.12,.35,'pitch',painted=stamp('*/!/!/*'))
    piece(0,-9,0,5.3,6.53,6.41,'pitch',painted=stamp(
        '...#x#.../..#xXx#../.#x+_+x#./#x_*!*_x#/#x_s!s_x#/#x_*!*_x#/.#x+_+x#./..#xXx#../...#x#...'))
    for s in (-1,1):
        piece(0,-9,3.41*s,3.35,3.35,.8,'gilt',angles=(0,0,45))
        piece(0,-9,3.96*s,2.5,2.5,.58,'storm',angles=(0,0,45))
    piece(0,-12.78,0,2.4,1.1,2.4,'gilt',bottom=.62)

def held(key):
    from .geometry import Body,rot
    m=Body('held/'+key,31,2)
    if key=='mjolnir':
        mjolnir(m,'root',(0,-2.4,0),.82)
        # Player grip points up. The god carries the hammer low.
        for points,uv in m.bones['root'][3]:
            points[:]=points@rot((0,0,180)).T
    elif key=='ritual_hammer':
        m.box('root',(0,1,0),(1.6,15,1.6),'bark',style='wood')
        m.box('root',(0,8.5,0),(10,4.7,4.9),'steel',style='rim')
        m.box('root',(0,8.5,0),(4.1,5.6,5.5),'hide',style='leather')
        for s in (-1,1):
            m.box('root',(1.83*s,8.5,0),(.67,5.88,5.7),'copper')
            m.box('root',(5.24*s,8.5,0),(1.31,5.34,5.67),'iron')
        rivet(m,'root',(0,8.5,2.88),1.8,'copper','gilt',0)
        m.box('root',(0,-5,0),(2.09,1.67,2.06),'copper')
        m.box('root',(-1.06,-6.14,0),(1.1,3.98,1.1),'wine',(0,0,-29))
    else:
        f=globals()[key]
        f(m,'root',(0,0,0),PLAYER_SCALE[key])
    return m

class Grip:
    def __init__(self,m,b,origin,scale=1):
        self.m,self.b=m,b
        self.origin,self.scale=origin,scale
    def p(self,x,y,z):return tuple(q+t*self.scale for q,t in zip(self.origin,(x,y,z)))
    def box(self,x,y,z,w,h,d,mat,angles=(0,0,0),**opts):
        self.m.box(self.b,self.p(x,y,z),(w*self.scale,h*self.scale,d*self.scale),mat,angles,**opts)
    def bar(self,p,q,w,d,mat,**opts):
        self.m.beam(self.b,self.p(*p),self.p(*q),w*self.scale,d*self.scale,mat,**opts)
    def gem(self,x,y,z,w,metal='gilt',glow='storm',rot=45):
        rivet(self.m,self.b,self.p(x,y,z),w*self.scale,metal,glow,rot)
    def haft(self,bottom,top,shaft,trim,thick=1.36):
        self.box(0,(top+bottom)/2,0,thick,top-bottom,thick,shaft,style='wood' if shaft=='bark' else None)
        for h in (bottom+.75,-3,3,top-.75):
            self.box(0,h,0,thick*1.41,1.32,thick*1.41,trim)
        for h in range(-2,3):self.box(0,h,0,thick*1.15,.88,thick*1.15,'hide',(0,0,13),v=abs(h)%2)

def hel_staff(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-21,16,'pitch','steel')
    g.box(0,-21.6,0,1.66,2.1,1.66,'ice',bottom=.3)
    g.box(0,16.3,0,4.78,1.91,3,'ice',bottom=(.51,.64))
    for s,side in sides():
        g.bar((s*.8,16,0),(s*4,20,0),1.81,1.95,'steel')
        g.bar((s*4,19.5,0),(s*2.7,25,0),1.82,1.95,'frost',top=.72)
        g.box(s*2.56,26,0,1.37,4 if s==1 else 2,1.55,'ice',(0,0,-s*4),top=.15)
        g.box(s*4.4,19.8,0,1.37,3.8,1.52,'bone',(0,0,-s*23),bottom=.19)
    g.box(0,21,0,3.46,4.48,3.11,'storm',(0,0,0),top=.32,bottom=.71)
    g.box(.3,23.41,0,1.11,3.22,1.21,'ice',(0,0,-16),top=.14)
    g.gem(0,16,1.29,1.96,'steel','storm')

def oath_blade(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-6.3,5,'pitch','bronze',1.53)
    g.box(0,-6.67,0,2.41,2.41,1.9,'gilt',(0,0,45))
    g.box(0,15.2,0,3.87,20.62,1.05,'steel',top=(.8,.89))
    g.box(0,27.28,0,3.09,3.81,.93,'steel',top=(.05,.51))
    g.box(0,14.4,0,1.16,18.16,1.22,'iron',top=(.47,.84))
    for s,_ in sides():
        g.bar((0,4.48,0),(s*5.2,4.48,0),1.5,1.87,'gilt')
        g.bar((s*4.71,4.46,0),(s*6,2.66,0),1.62,1.96,'bronze',top=.78)
        g.box(s*1,7.65,0,1.51,6,1.37,'gilt',(0,0,-s*16),top=(.18,.71))
    g.gem(0,5.06,.81,3.17,'bronze','ember')

def gungnir(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-17.1,20.2,'bark','gilt',1.23)
    g.box(0,-18.14,0,1.57,3.5,1.62,'steel',bottom=.28)
    g.box(0,18,0,2.48,2.87,2.42,'pitch')
    g.box(0,23,0,4.53,6.45,1.36,'steel',bottom=(.46,.86))
    g.box(0,31.48,0,4.64,10.64,1.42,'steel',top=(.04,.18))
    g.box(0,26,0,1.64,14.78,1.68,'gilt',top=(.16,.65))
    for s,_ in sides():
        g.bar((s*.62,19,0),(s*4.56,25.9,0),1.43,1.59,'bronze',top=.27)
        g.bar((s*.6,17,0),(s*2.4,12,0),1.06,1.29,'ink',top=.21)
    g.gem(0,24.5,.9,3.22,'gilt','ghost')


def buckler(m,b,origin,radius,base,edge,stone,*,chip=False,school='cross'):
    g=Grip(m,b,origin,radius/8)
    for i,height in enumerate((7,11,13,15,15,15,13,11,7)):
        if chip and i>=6:height-=(i-5)*2
        y=-1 if chip and i>5 else 0
        g.box((i-4)*1.69,y,1.3,1.68,height,1.83,base,v=-(i%2),style='wood' if school=='cross' else 'panel')
    from .details import rim
    rim(m,b,g.p(0,0,1.83),7.69*g.scale,1.56*g.scale,2.38*g.scale,edge,count=14,
        start=68 if chip else 0,end=354 if chip else 360)
    if school=='cross':
        g.box(0,0,2.35,1.34,14.4,.74,edge)
        g.box(0,0,2.32,14.28,1.36,.74,edge)
    elif school=='sun':
        for i in range(8):
            a=pi*.25*i
            g.box(4.41*sin(a),4.41*cos(a),2.57,1.65,4.14,.91,edge,(0,0,-45*i),top=.18)
    elif school=='shell':
        for i in range(6):
            a=pi/3*i;g.box(4.63*sin(a),4.63*cos(a),2.38,4.65,4.54,1.9,base,(12,0,-60*i),top=.76,v=1)
    g.gem(0,0,3.01,5.75,edge,stone,45)
    for s,side in sides():
        g.box(s*5.87,0,2.86,1.16,1.21,.85,edge,v=1)

def bearded_axe(m,b,origin,scale=1,*,metal='steel',haft='bark',trim='bronze',rune='ice',large=False):
    g=Grip(m,b,origin,scale)
    g.haft(-6.3,14,haft,trim,1.64)
    g.box(0,11.87,0,3.83,5.33,3.07,'iron',style='rivet')
    g.box(-3.34,11.49,0,4.63,4.58,2.29,metal,(0,0,1),bottom=(.87,.65))
    g.box(-6.38,11.39,0,3.46,7.65,1.53,metal,(0,0,4),bottom=(1.03,.79))
    g.box(-7.74,11.38,.05,1.53,8.06,1.25,metal,(0,0,0),v=1)
    g.bar((-7.56,8,0),(-5.4,4.37,0),2.51,1.36,metal,top=.27)
    g.bar((-7.56,14.76,0),(-6.01,17.42,0),2.38,1.36,metal,top=.18)
    g.gem(0,11.56,1.43,2.67,trim,rune)
    if large:
        g.box(-4.74,11.62,1.01,2.11,4.03,.51,rune,(0,0,14),top=.28,bottom=.33)
        g.bar((1.37,11.83,0),(6,13.43,0),2.79,1.96,trim,top=.18)
    else:g.box(2.4,11.31,0,1.65,3.36,2.29,trim)
def bow(m,b,origin,scale=1,wood='bark',metal='bronze',string='bone'):
    g=Grip(m,b,origin,scale)
    g.box(0,0,0,1.62,6,1.51,'hide')
    for s,side in sides():
        g.bar((0,2*s,0),(1.6,7*s,0),1.81,1.79,wood)
        g.bar((1.52,6.6*s,0),(5.63,12.58*s,0),1.69,1.65,wood,top=.54)
        g.bar((5.51,12.3*s,0),(4.13,15.11*s,0),1.09,1.14,metal,top=.36)
        g.box(1.59,6.85*s,.1,2.21,1.21,2.14,metal,(0,0,29*s))
    g.bar((5.6,-12.56,0),(5.6,12.56,0),.32,.32,string)

def stonehide_shield(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.box(0,0,.62,11.4,16,2.44,'bark',bottom=(.67,1),style='wood')
    for s,side in sides():
        g.box(s*5.25,.84,2,4.52,13.43,3.8,'basalt',(0,0,-s*13),bottom=(.52,.83),top=(.82,.88),style='ash')
        g.box(s*3.1,-3.97,3.2,3.7,10.36,3.43,'iron',(0,0,-s*28),bottom=.57,style='ash')
        g.box(s*4.3,6.18,2.87,5.13,3.73,3.37,'moss',(0,0,s*13),top=.58,style='pelt')
        g.box(s*4.86,1.51,4.24,5.68,1.2,1.7,'bronze',(0,0,s*16))
    g.box(0,2.19,3.24,6.21,12.41,3.51,'basalt',top=.72,style='ash',v=1)
    g.gem(0,.31,5.33,4.44,'bronze','jade')
    g.box(0,-7.59,2,5.26,4.08,4.93,'bronze',bottom=(.26,.78),style='rivet')

def veles_staff(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-18.91,11,'bark','copper',1.73)
    g.box(0,-18.94,0,2.72,2.74,2.61,'copper',bottom=.81)
    for i,(p,q) in enumerate([((0,10,0),(-2.39,17.4,0)),((-2.39,16.9,0),(-.39,22.17,0)),
                             ((-.57,21.74,0),(4.44,23,0)),((4,22.99,0),(7.26,20.13,0)),
                             ((7.24,20.5,0),(6,17.5,0))]):
        g.bar(p,q,2.62-i*.23,2.37,'bark',style='wood')
        g.box(*p,2.94-i*.22,1.26,2.74,'copper',(0,0,34-21*i))
    g.bar((.21,10,0),(3.39,15.46,0),1.69,1.64,'bone',top=.15)
    g.box(2.34,19,0,2.87,2.87,3.34,'jade',(0,0,45))
    for s,side in sides():
        g.bar((-1.4,16.64,0),(-5.71,16.23+2*s,0),1.98,1.91,'moss',top=.21)
    g.box(-3.29,12,0,.53,7.77,.57,'bronze',(0,0,-6))
    g.gem(-3.63,8.14,0,2.55,'copper','sun',19)

def perun_axe(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-9.57,15.42,'bark','gilt',1.87)
    g.box(0,16.28,0,2.85,4.22,2.49,'steel',top=.16)
    g.box(-3.65,12.45,0,9.7,6.32,2.89,'iron',(0,0,-7),top=(1.34,.88),bottom=(.89,.9),style='rivet')
    g.box(-8.27,11.93,0,5.73,12.81,2.26,'steel',(0,0,-11),top=(1.08,.87),bottom=(.77,.8))
    g.box(-10.68,11.5,0,2.14,14.18,1.59,'snow',(0,0,-9),top=(1.37,.66),bottom=(.65,.43),v=1)
    g.bar((-6.96,9.1,0),(-10.66,3.41,0),3.83,2.1,'steel',top=.12)
    g.bar((-10.01,17.14,0),(-13.16,19.83,0),3.56,1.41,'snow',top=.07)
    g.bar((.57,12.89,0),(7.82,15.45,0),3.58,2.96,'steel',top=.1)
    g.box(0,12.56,0,3.98,7.2,4.13,'gilt',style='rim')
    for side in (-1,1):
        g.box(-6.31,13,side*1.52,5.4,4.43,.68,'iron',painted=stamp('....*../...*!../..*!.../.*!!!*./...!*../..!*.../..*....'))
        g.box(-3,12.46,side*1.61,1.68,6.4,.61,'gilt',(0,0,14))
    g.gem(0,12.61,2.26,3.9,'bronze','storm')
    g.box(.98,8,1,1.38,7.77,1.42,'scarlet',(0,0,19),bottom=.64,style='sash')

PLAYER_SCALE=dict(hel_staff=.62,oath_blade=.76,gungnir=.62,stonehide_shield=.97,veles_staff=.64,perun_axe=.8)



def ritual_axe(m,b,origin,scale=1):
    bearded_axe(m,b,origin,scale,metal='steel',haft='bark',trim='copper',rune='ghost')
    g=Grip(m,b,origin,scale)
    g.box(-1.27,5.84,0,2.1,7.36,.63,'ocean',(0,0,-23),style='sash',painted=stamp(
        '..!../.***./!.*.!/..*../.***./..*..','snow','ghost'))

def ritual_horn(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.bar((.21,-.51,0),(2.37,5.41,0),2.52,2.72,'bone',top=.53)
    g.box(2.35,5.42,0,1.98,1.98,1.95,'copper',(0,0,-24))
    g.bar((.56,.36,0),(-3,-4.43,0),2.44,2.42,'bone',top=1.51)
    g.bar((-2.13,-4.12,0),(-7.4,-5.31,0),3.62,3.54,'bone',top=1.56)
    g.bar((-6.88,-5.38,0),(-12.48,-3.22,0),5.39,5.44,'bone',top=1.53)
    g.box(-2.39,-3.69,0,1.28,4.52,4.44,'bronze',(0,0,31))
    g.box(-7.01,-5.04,0,2.06,5.95,6.17,'copper',(0,0,-12),style='rim')
    g.box(-12.03,-3.46,0,2.44,9.33,9.25,'bronze',(0,0,-24),style='rivet')
    g.box(-13.33,-2.91,0,.68,7.28,7.47,'umber',(0,0,-24))
    g.gem(-7,-5,3.14,2.98,'gilt','ice')

PLAYER_SCALE.update(ritual_axe=.9,ritual_horn=.84)

if __name__=='__main__':
    from content import HELD
    for name in HELD:print(name,held(name).export())
