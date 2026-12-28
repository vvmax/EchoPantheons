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
        if key.endswith('_shield'):
            # Two riveted leather straps and a bridge stand off the reverse.
            finish={'yata_shield':'gilt','kappa_shield':'verdigris','blank_shield':'iron',
                    'stonehide_shield':'bronze','guardian_shield':'gilt','aegis_shield':'bronze'}[key]
            g=Grip(m,'root',(0,0,-.44),PLAYER_SCALE[key])
            for s,_ in sides():
                g.box(3.43*s,0,0,1.97,11.31,1.91,'hide',(0,0,-s*12),style='leather')
                g.box(.01,2.77*s,-.41,1.51,1.61,4.87,finish,style='rivet')
                for t in (1,-1):
                    g.box(s*(3.46+t*.87),t*4.11,-1.03,1.46,1.41,.84,finish,(0,0,24),style='polish')
                g.box(s*2.14,0,-.54,4.31,1.47,1.44,finish)
            g.box(0,0,-2.61,1.46,5.77,1.46,'umber',style='leather')
    return m

class Grip:
    def __init__(self,m,b,origin,scale=1):
        self.m,self.b=m,b
        self.origin,self.scale=origin,scale
    def hinge(self,name,x,y,z):
        # Creature props are posed by their owner's rig. Only a separate
        # hand model has player-controlled pivots, all local to the grip.
        return self.m.bone(name,self.p(x,y,z),'root') if self.m.id.startswith('held/') else self.b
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
    g.b=g.hinge('shard',0,21,0)
    g.box(0,21,0,3.46,4.48,3.11,'storm',(0,0,0),top=.32,bottom=.71)
    g.box(.3,23.41,0,1.11,3.22,1.21,'ice',(0,0,-16),top=.14)
    g.b=b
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
        limb=m.bone('limb_'+side,g.p(0,2*s,0),b)
        g=Grip(m,limb,origin,scale)
        g.bar((0,2*s,0),(1.6,7*s,0),1.81,1.79,wood)
        g.bar((1.52,6.6*s,0),(5.63,12.58*s,0),1.69,1.65,wood,top=.54)
        g.bar((5.51,12.3*s,0),(4.13,15.11*s,0),1.09,1.14,metal,top=.36)
        g.box(1.59,6.85*s,.1,2.21,1.21,2.14,metal,(0,0,29*s))
        cord=m.bone('cord_'+side,g.p(5.6,12.56*s,0),limb)
        m.beam(cord,g.p(5.6,12.56*s,0),g.p(5.6,1.63,0),.36,.36,string)
    # The nock is at the string, the shaft leans left of the grip. The same
    # arrow switches from the bow socket to a world-aligned pivot on release.
    nock=g.p(5.6,1.63,-.88)
    greek=m.id=='spartoi_archer'
    for joint,pos in ((m.bone('nocked',nock,b,(0,-90,0)),nock),
                      (m.bone('loosed',(0,m.height*.65,0)),(0,m.height*.65,-9.6))):
        x,y,z=pos
        m.box(joint,(x,y,z+8.8),(.59,.59,18.42),'bone' if greek else 'bark')
        for s in (-1,1):
            m.box(joint,(x,y+s*.61,z+2.18),(.39,.91,4.14),'scarlet' if greek else 'bone',(s*12,0,0),top=.7)
        m.box(joint,(x,y,z+16.2),(.84,.84,1.44),'jade' if greek else 'ice')
        m.box(joint,(x,y,z+18.74),(2.31,4.33,1.23),'bronze' if greek else 'steel',(90,0,0),top=.08)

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



def drum_body(m,b,loc,r):
    from .details import rim
    g=Grip(m,b,loc,r/5)
    def tomoe(im,side):
        from PIL import ImageDraw
        draw=ImageDraw.Draw(im);w,h=im.size
        for i in range(3):
            a=2*pi*i/3
            def p(u,v):return (round((.5+u*cos(a)+v*sin(a))*(w-1)),round((.5+u*sin(a)-v*cos(a))*(h-1)))
            x,y=p(.0,.247)
            r=max(1,int(.111*w))
            draw.ellipse((x-r,y-r,x+r,y+r),fill=color('ink',0))
            draw.line([p(.03,.326),p(.21,.32),p(.31,.24),p(.4,.094)],fill=color('ink',0),width=max(1,round(w*.071)))
    for s,side in sides():
        g.box(0,0,s*2.88,6.52,6.56,1.56,'bone',painted=tomoe if s>0 else {'back':tomoe},v=1,detail=2.1)
        g.box(0,0,s*2.77,8.48,4.77,1.65,'bone',v=1)
        g.box(0,0,s*2.77,4.77,8.48,1.65,'bone',v=1)
        rim(m,b,g.p(0,0,s*2.93),4.57*g.scale,1.19*g.scale,2.1*g.scale,'gilt',count=10,alt='bronze')
    for i in range(10):
        a=i*pi/5
        g.box(4.21*sin(a),4.21*cos(a),0,3.06,1.52,4.91,'wine',(0,0,-36*i),style='leather',v=i%2)

def thunder_drum(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-6.19,7.6,'bark','gilt',1.72)
    drum_body(m,b,g.p(0,8.48,0),6.89*scale)
    for s,side in sides():
        if not m.id.startswith('held/'):
            g.bar((s*5,7,0),(s*9,4,0),.66,.68,'scarlet')
            g.box(s*9,4,0,2.38,2.48,2.38,'gilt',(0,0,45))
            continue
        # Den-den daiko. A pair of weighted cords strike opposite skins.
        g.b=b
        g.box(s*6,8.48,s*5.45,1.03,1.27,2.15,'bronze')
        g.box(s*6,8.48,s*6.38,1.55,1.55,.55,'gilt',(0,0,45))
        g.b=g.hinge('bead_'+side,s*6,8.48,s*6.45)
        g.bar((s*6,8.48,s*6.45),(s*8.92,5.12,s*6.45),.51,.49,'scarlet')
        g.box(s*8.92,5.12,s*6.45,2.26,2.33,2.31,'gilt',(0,0,45),top=.72,bottom=.72)
        g.box(s*8.92,5.12,s*7.52,1.22,1.22,.47,'ember',(0,0,45))

def moon_mirror(m,b,origin,scale=1):
    from .details import rim,star
    g=Grip(m,b,origin,scale)
    g.haft(-4.3,6.51,'indigo','pearl',1.61)
    g.box(0,10.43,0,8.74,9.24,2.51,'indigo',top=(.81,.86),bottom=(.83,.87))
    g.box(0,10.43,1.47,6.99,6.99,.91,'steel',(0,0,45),style='polish',v=1)
    if m.id.startswith('held/'):
        # The outward side of a projected ward is visible to other players.
        seal=stamp('......ooX..../....oXX....../...xX+...*.../..oX+...*!*../..xX+....*.../..X!X..s..../'
                   '..X!X......../..xX+.....o../...oXX+..xo../....oXXXXo.../......oo.....','pearl','spirit')
        g.box(0,10.43,-1.47,6.7,6.65,.83,'indigo',painted={'back':seal},detail=1.5)
        for s in (-1,1):
            g.box(s*3.51,10.43,-1.74,1.12,1.12,.73,'gilt',(0,0,45))
            g.box(0,10.43+s*3.61,-1.74,1.12,1.12,.73,'spirit',(0,0,45))
    rim(m,b,g.p(0,10.43,0),4.62*scale,1.27*scale,3.11*scale,'pearl',count=10)
    moon=g.hinge('crescent',0,10.43,0)
    rim(m,moon,g.p(0,10.43,0),6.1*scale,1.51*scale,1.81*scale,'bronze',count=9,start=80,end=320)
    star(m,moon,g.p(-3.87,15,0),2.92*scale,'pearl','spirit')
    g.gem(0,5.06,1.23,2.53,'pearl','ghost')
    g.box(-.38,-6,0,1.2,5.96,1.19,'violet',(0,0,-12),style='sash')

def kusanagi(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-6.29,4.14,'ocean','bronze',1.42)
    for i in range(5):g.box(0,-4.59+i*1.76,.11,1.58,.89,1.78,'jade',(0,0,28))
    # A long, straight double-edged blade, with jade calyx and bronze guard.
    g.box(0,4.3,0,9.27,1.56,2.48,'bronze',style='rim')
    g.box(0,4.62,0,6.16,2.73,2.67,'gilt',top=(.47,.72))
    g.box(0,16.91,0,3.98,22.07,1.23,'steel',top=(.67,.76))
    g.box(0,29.52,0,2.76,3.53,.91,'snow',top=.07,v=1)
    for s,side in sides():
        g.bar((s*1.89,6,0),(s*1.19,28,0),.62,1.38,'snow',top=.61,v=2)
        g.bar((s*1.14,4.54,.87),(s*4.32,8.46,.86),2.03,1.63,'verdigris',top=.23)
        g.bar((s*4.04,4.45,0),(s*5.64,2.42,0),1.37,1.59,'gilt',top=.28)
    g.box(0,16.4,.74,1.17,20.23,.57,'ice',top=.18)
    g.gem(0,6,1.69,3.31,'gilt','jade')
    g.box(1.37,-7.42,0,1.22,5.03,1.11,'ocean',(0,0,34),style='sash')

def yata_shield(m,b,origin,scale=1):
    from .details import rim
    g=Grip(m,b,origin,scale)
    g.box(0,0,1.41,12.76,12.76,2.18,'wine',(0,0,45))
    g.box(0,0,1.53,12.76,12.76,2.26,'scarlet')
    rim(m,b,g.p(0,0,2),8.43*scale,1.84*scale,2.81*scale,'gilt',count=16)
    for i in range(8):
        a=i*pi/4
        g.box(7.14*sin(a),7.14*cos(a),3.02,2.83,6.48,1.83,'gilt',(0,0,-i*45),top=.1,bottom=.79)
        g.box(7.11*sin(a),7.11*cos(a),4.01,1.26,3.12,.71,'sun',(0,0,-i*45),top=.33)
    rim(m,b,g.p(0,0,3.22),5.41*scale,1.34*scale,2.46*scale,'bronze',count=12)
    g.box(0,0,3.53,8.14,8.14,1.81,'pearl',(0,0,45),v=1)
    g.box(0,0,3.74,7.72,7.72,1.81,'pearl',style='polish',v=2)
    g.gem(0,0,4.81,4.53,'gilt','ember')

def oni_kanabo(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-9.27,9.81,'umber','bronze',2.33)
    g.box(0,17.1,0,7.53,20,7.52,'pitch',bottom=(.52,.52),style='rivet')
    g.box(0,27,0,8.22,2.37,8.19,'steel',top=.8,style='rim')
    for j in range(4):
        h=10.4+j*4.46;r=2.31+j*.41
        g.box(0,h,0,2*r+.47,1.49,2*r+.48,'iron' if j%2 else 'bronze',style='rivet')
        for s,side in sides():
            g.bar((s*r,h,0),(s*(r+2.67),h,0),2.48,2.52,'steel',top=.19)
            g.bar((0,h,s*r),(0,h,s*(r+2.67)),2.48,2.52,'steel',top=.19)
    g.box(1.31,5.78,1.38,1.87,7.98,1.94,'scarlet',(0,0,18),style='sash')

def tengu_fan(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-5.43,5.72,'bark','gilt',1.28)
    for i in range(-4,5):
        g.b=g.hinge('leaf_'+str(i+4),0,4,.19*i)
        a=pi*.102*i;d=16.48-abs(i)*.79
        p=(sin(a),4.12+cos(a),.19*i)
        q=(sin(a)*d,4+cos(a)*d,.19*i)
        g.bar(p,q,4.13,1.13,'scarlet' if i%2 else 'wine',top=.13,style='plume')
        g.bar((p[0],p[1],p[2]+.57),(q[0]*.91,q[1]*.91,q[2]+.53),.57,.48,'linen',top=.23)
    g.b=b
    g.gem(0,5,1.29,3.38,'bronze','sun')
    g.box(-1.73,-5.27,0,1.34,6.13,1.25,'wine',(0,0,-26),style='sash')

def kappa_shield(m,b,origin,scale=1):
    buckler(m,b,origin,scale*8.46,'pine','moss','ice',school='shell')
    g=Grip(m,b,origin,scale)
    for s,side in sides():
        g.bar((s*2.32,3.32,3.61),(s*5.43,.47,3.89),1.46,1.57,'jade',top=.57)
        g.bar((s*4.78,-1.47,3.71),(s*.61,-5.64,3.38),1.44,.98,'verdigris',top=.54)
    g.gem(0,0,4.41,6.14,'verdigris','ice')

PLAYER_SCALE.update(thunder_drum=.86,moon_mirror=.97,kusanagi=.68,yata_shield=.85,oni_kanabo=.68,tengu_fan=.83,kappa_shield=.99)



def sobek_spear(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-21.61,18.99,'verdigris','gilt',1.72)
    g.box(0,-22.11,0,2.14,3.98,2.11,'bronze',bottom=.13)
    g.box(0,22.17,0,5.62,9.37,2.36,'iron',bottom=(.51,.79),top=(.47,.66),style='scale')
    g.box(0,27.82,0,4.14,7.63,1.77,'steel',top=.09)
    g.box(0,23.26,1.08,1.9,13.33,1.11,'gilt',top=.14,bottom=.39)
    for s,side in sides():
        for i in range(3):
            g.bar((s*(2.21-.25*i),20.03+i*2.65,0),(s*(4.17-.34*i),16.33+i*3.13,0),
                  1.94,1.71,'bone',top=.1,v=1)
    g.gem(0,19.92,1.52,3.11,'gilt','jade')

def lion_blade(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-5.41,6.14,'wine','gilt',1.64)
    g.box(0,4.01,0,7.18,2.52,2.24,'gilt',bottom=.61)
    g.box(0,9.72,0,2.1,10.43,1.54,'bronze',top=.74)
    # A forward hook with a gold spine along the concave edge.
    for i,(p,q,r,t) in enumerate([((0,11,0),(-5,15,0),2.4,4.41),((-4.43,14.48,0),(-5.74,21,0),4.41,5.37),
            ((-5.73,20.43,0),(-3.17,26,0),5.37,3.11),((-3.78,25.61,0),(1.43,29.3,0),3.49,.12)]):
        g.bar(p,q,r,1.67,'gilt',top=(t/r,.94))
        g.bar((p[0]-.81,p[1],.71),(q[0]-.78,q[1],.71),r*.63,.65,'steel',top=(t/r,.72),v=1)
    g.gem(0,5,1.49,3.71,'bronze','ember')
    for s,_ in sides():
        g.bar((s*2.41,4.32,0),(s*4.74,7.37,0),1.71,1.77,'bone',top=.1)
    g.box(.98,-6.12,0,1.37,5.67,1.43,'scarlet',(0,0,22),style='sash')

def uas_staff(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-18.69,18,'ink','bronze',1.62)
    for s,side in sides():
        g.bar((s*.48,-18,0),(s*2.12,-23.59,0),1.49,1.68,'gilt',top=.47)
    g.box(0,17.74,0,3.32,4.61,3.47,'wine',bottom=.53)
    g.box(-.34,21,0,7.86,5.74,4.26,'gilt',(0,0,12),bottom=.79,style='rivet')
    g.bar((-2.57,21.21,0),(-7,18.54,0),3.06,2.82,'bronze',top=.64)
    g.bar((-6.54,18.93,0),(-7.93,16.76,0),2.02,1.84,'gilt',top=.28)
    for j in range(2):
        g.box(.66+j*2.41,25.16+j*.81,0,1.74,7.49,2.08,'gilt',(0,0,-13-j*11),bottom=.66)
        g.box(.65+j*2.8,27.36+j,0,1.93,2.04,2.11,'wine',(0,0,-13-j*11))
    g.gem(-1.11,21.96,2.13,2.21,'ink','ember',34)

def ra_staff(m,b,origin,scale=1):
    from .details import disk,rim
    g=Grip(m,b,origin,scale)
    g.haft(-23,16,'gilt','ocean',1.66)
    for y in range(6,15,3):g.box(0,y,0,1.86,1.51,1.81,'ocean')
    g.box(0,16.61,0,4.21,5.43,3.46,'bronze',bottom=.36)
    disk(m,b,g.p(0,23,0),5.61*scale,2.51*scale,'ember',style='flat',v=1)
    rim(m,b,g.p(0,23,0),5.67*scale,1.37*scale,3.19*scale,'gilt')
    g.b=g.hinge('sun_disc',0,23,0)
    g.gem(0,23,1.41,5.41,'gilt','sun')
    if m.id.startswith('held/'):
        for i in range(8):
            a=i*pi/4
            g.box(4.23*sin(a),23+4.23*cos(a),1.56,1.42,2.38,.63,
                  'sun' if i%2 else 'ember',(0,0,-45*i),top=.18)
    g.b=b
    for s,side in sides():
        g.bar((s*.56,17.19,0),(s*7.31,23.43,0),1.56,2.32,'gilt',top=.46)
        for j in range(3):
            g.bar((s*(3+j),18.44+j,0),(s*(5.17+2*j),14+j*1.83,0),1.61,1.97,
                  'ocean' if j%2==0 else 'ice',top=.26)
    g.box(0,-22.68,0,2.84,3.01,2.76,'gilt',bottom=.41)

def guardian_shield(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.box(0,0,1,13.16,18.61,3.39,'bronze',bottom=(.72,.91),style='rim')
    g.box(0,.63,2.62,11.38,15.72,1.33,'ocean',bottom=(.71,.89),style='panel')
    g.box(0,4.22,3.36,8.73,5.51,2.73,'gilt',top=.78)
    g.box(0,1.17,4.12,5.34,6.11,2.11,'sand',bottom=.68,painted=stamp(
        '........./........./___...___/.!*...*!./....o..../...ooo.../........./..#___#..','bronze','jade'))
    g.box(0,-2.36,4.42,1.94,4.43,1.71,'bronze',bottom=.57)
    for s,side in sides():
        for j in range(5):g.box(s*(3.52-j*.19),2.57-j*1.76,3.61,2.81,1.76,1.93,'gilt' if j%2 else 'ocean')
        g.bar((s*4.77,8.19,2),(s*2.53,10.54,2),1.82,3.79,'gilt')
    g.gem(0,5,4.91,2.61,'bronze','jade')
    g.gem(0,-6.53,3.11,2.13,'gilt','ice')

PLAYER_SCALE.update(sobek_spear=.59,lion_blade=.69,uas_staff=.61,ra_staff=.59,guardian_shield=.89)



def iron_spear(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-17.31,16.37,'bark','iron',1.31)
    g.box(0,20.78,0,3.83,10.48,1.66,'steel',bottom=.67,top=.06)
    g.box(0,18.43,0,1.61,8.49,2.01,'iron',top=.08)
    for j in range(3):g.box(0,12.41+j*1.07,0,1.74,.94,1.77,'bone',(0,0,11))
def blank_shield(m,b,origin,scale=1):
    buckler(m,b,origin,scale*8.01,'bark','iron','steel')

def ares_spear(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-21.86,17.41,'umber','bronze',1.76)
    g.box(0,-23.44,0,2.17,4.14,2.18,'steel',bottom=.15)
    g.box(0,18.33,0,4.47,5.91,2.74,'gilt',bottom=.51)
    g.box(0,25.04,0,6.53,13.43,1.83,'bronze',bottom=(.67,.61),top=(.31,.43))
    g.box(0,32.76,0,3.05,5.91,1.19,'steel',top=.14)
    g.box(0,25.61,1.12,2.01,17.11,.79,'wine',top=.16)
    for s,side in sides():
        g.bar((s*2.88,19.41,0),(s*1.09,31.61,0),1.37,1.73,'steel',top=.47,v=1)
        g.bar((s*1.07,17.71,0),(s*5.47,21.87,0),2.16,2.44,'gilt',top=.18)
    g.gem(0,18.61,1.71,3.74,'gilt','ember')
    for j in range(2):
        g.box(1.46+j*1.76,12.04,.78,2.34,10.27-j*2.14,.91,'wine' if j else 'scarlet',
              (0,0,19+j*19),bottom=.57,style='sash')
def aegis_shield(m,b,origin,scale=1):
    from .details import disk,rim
    g=Grip(m,b,origin,scale)
    disk(m,b,g.p(0,0,1.64),9.91*scale,2.46*scale,'ocean',steps=16,style='scale')
    rim(m,b,g.p(0,0,1.87),9.67*scale,1.97*scale,3.01*scale,'gilt',count=16,alt='bronze')
    rim(m,b,g.p(0,0,3.02),7.83*scale,1.21*scale,1.21*scale,'bronze',count=16)
    for s,side in sides():
        for j in range(3):
            g.bar((s*2.41,3.14-j*2.46,3.69),(s*(4.41+j),5.41-j*3.47,4.21),
                  1.94,1.74,'verdigris')
            g.box(s*(4.37+j),5.29-j*3.47,4.71,2.12,2.03,1.93,'jade',(0,0,s*21))
        g.bar((s*.44,-5.24,2.86),(s*4.77,-4.41,3.73),1.81,1.74,'gilt',top=.13)
    # Repoussé Gorgon. Sunken eyes and bronze fangs framed by stone serpents.
    g.box(0,.41,4.11,7.89,8.03,3.69,'bronze',bottom=(.64,.78),
          painted=stamp('....x..x..../...x.xx.x.../...#....#.../___......___/.___....___./.*!*....*!*./..#......#../..x..oo..x../....____..../...+....+.../............','gilt','jade'))
    g.box(0,.14,6.11,1.62,3.81,1.21,'gilt',top=.51)
    g.gem(0,4.43,5.83,2.76,'gilt','jade')
def ritual_trident(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-16,14,'bark','iron',1.49)
    g.box(0,17.31,0,2.26,13.17,1.77,'steel',top=.14)
    for s,_ in sides():
        g.bar((0,11.31,0),(s*4.46,13.34,0),1.72,1.84,'iron')
        g.bar((s*4.29,12.76,0),(s*4.11,21.97,0),1.96,1.57,'steel',top=.08)
    g.gem(0,13.09,.98,2.78,'iron','ghost')
def poseidon_trident(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.haft(-20.41,17.11,'verdigris','gilt',1.73)
    g.box(0,-21.11,0,2.71,4.61,2.78,'bronze',bottom=.12)
    g.box(0,22.47,0,3.31,17.93,2.4,'gilt',top=.46)
    g.box(0,31.13,0,4.28,7.17,2.19,'ice',top=.04,bottom=.52,v=1)
    g.box(0,24,1.17,1.28,15.03,.83,'storm',top=.11)
    for s,side in sides():
        g.bar((.21*s,15.19,0),(s*5.87,19.52,0),2.79,2.77,'gilt')
        g.bar((s*5.57,18.28,0),(s*6.37,28.69,0),2.49,2.37,'bronze',top=.67)
        g.box(s*6.51,28.76,0,3.94,6.81,2.11,'ice',(0,0,-s*5),top=.06,bottom=.47,v=1)
        g.bar((s*5.41,18.33,0),(s*7.61,22.41,0),1.87,2.11,'gilt',top=.17)
        g.bar((s*.51,13.47,0),(s*3.12,17.37,0),1.17,1.46,'ice',top=.34)
    g.gem(0,16.01,1.31,4.13,'gilt','storm')
def olympian_javelin(m,b,origin,scale=1):
    g=Grip(m,b,origin,scale)
    g.box(0,0,0,2.47,9.43,2.43,'sun')
    for s,side in sides():
        for j,(p,q,w,t) in enumerate([((0,3),(4.17,12.21),4.47,.74),((4.74,11.12),(-3.44,9.67),3.37,1.22),
                                       ((-1.94,9.46),(3.34,23.14),4.67,.04)]):
            a=p[0]*s,p[1]*s,0;e=q[0]*s,q[1]*s,0
            g.bar(a,e,w,2.74,'gilt',top=t)
            g.bar((a[0],a[1],1.29),(e[0],e[1],1.09),w*.63,1.69,'sun',top=t)
            g.bar((a[0],a[1],2.08),(e[0],e[1],1.69),w*.22,1.04,'snow',top=t,v=2)
        g.bar((s*4.14,s*9.63,0),(s*6.81,s*16.42,0),1.21,1.23,'storm',top=.09)
        g.box(0,s*3.61,0,3.74,1.61,3.68,'bronze')
        g.box(s*5.77,s*4.83,0,1.54,1.57,1.63,'sun',(0,0,45))

PLAYER_SCALE.update(iron_spear=.72,blank_shield=1.05,ares_spear=.55,aegis_shield=.85,ritual_trident=.72,poseidon_trident=.56,olympian_javelin=.77)

if __name__=='__main__':
    from content import HELD
    for name in HELD:print(name,held(name).export())
