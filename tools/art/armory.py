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
    else:raise KeyError(key)
    return m

if __name__=='__main__':
    from content import HELD
    for name in HELD:print(name,held(name).export())
