"""Five heraldic stones in an open, broken circle. This is a reward worn
by the player, with no associated stack, so the back carries a second face."""
from math import sin, cos, radians
from .geometry import Body,rot
from .rift import constellation
from .armory import sides
from .sprites import Sprite
from catalog import ASSET

STONES='storm','jade','blush','ember','sun'

def diadem():
    m=Body('worn/heavens',31,5)
    h=m.bone('head',(0,24,0))
    def inlay(angle,y,z,w,dy,d,mat,roll=0,tilt=0,**opts):
        p=radians(angle)
        m.box(h,(z*sin(p),y,z*cos(p)),(w,dy,d),mat,
              matrix=rot((0,angle,0))@rot((tilt,0,roll)),**opts)
    # Dark, wide pieces alternating with gaps of light. Back and forehead
    # keep the highest points. The empty middle leaves room for a hat.
    for j in range(18):
        a=j*20
        low=.28*sin(radians(a))**2
        y=33.84+low
        inset='pitch' if j%2==0 else 'indigo'
        inlay(a,y,5.33,1.76,.94,.61,inset,painted=constellation,top=(.99,.88))
        inlay(a,y-.43,5.33,1.81,.22,.71,'gilt',v=1)
        if j%2:
            inlay(a,y+.43,5.39,1.84,.22,.61,'gilt')
            inlay(a,y+.22,5.74,.51,.51,.34,'sun',roll=45)
    # Five silhouettes telescope to a tall, star-cut keystone.
    for i,stone in enumerate(STONES):
        a=(i-2)*40
        t=1-abs(i-2)*.5
        height=34.78+t*.69
        width=1.13+t*.59
        inlay(a,34.38,5.48,1.69,1.61,.91,'gilt',bottom=.53,v=1)
        inlay(a,height,5.64,width+.31,width+.31,.88,'gilt',roll=45)
        inlay(a,height,6.12,width,width,.37,'pitch',roll=45)
        inlay(a,height,6.32,width*.77,width*.77,.39,stone,roll=45,style='polish',v=1)
        inlay(a,height+.16,6.58,width*.31,width*.31,.18,stone,roll=45,v=2)
        inlay(a,height+width*.73+.44,5.67,.82,1.1+t*.64,.77,'gilt',top=(.11,.3),tilt=16,v=1)
        # Each ray is visibly suspended just clear of its own point.
        inlay(a,height+width*.73+1.68+.21*t,6.04,.41+.07*t,.41+.07*t,.45,stone,roll=45,v=2)
        for s in (-1,1):
            inlay(a+12*s,34.57+.27*t,5.54,.56,1.61,.57,'gilt',roll=-s*26,top=.27,v=1)
    # The crescent-shaped rear clasp is visible when travelling in third person.
    for s in (-1,1):
        for i in range(3):
            inlay(180+s*(10+20*i),34.45-.17*i,5.48,.93,2.52-i*.44,.65,
                  'gilt',roll=43*s,top=(.16,.41),v=1)
        inlay(180+s*43,33.18,5.67,.59,.59,.48,'storm' if s==1 else 'sun',roll=45,v=1)
    for t in (0,90):
        inlay(180,35.04,5.62,.52,3.54,.74,'gilt',roll=t,top=.58,bottom=.58)
    inlay(180,35.04,5.99,1.72,1.72,.44,'gilt',roll=45)
    inlay(180,35.04,6.29,1.34,1.34,.4,'spirit',roll=45,style='polish')
    inlay(180,35.04,6.51,.68,.68,.25,'ice',roll=45,v=2)
    return m

def miniature():
    c=Sprite()
    c.round('indigo0',2,14,29,25)
    c.round('gilt4',3,15,28,24)
    c.round('indigo2',4,16,27,22)
    for s,_ in sides():
        def pt(x,y):return (15+x if s==1 else 15-x,y)
        c.poly('gilt2',*[pt(*p) for p in ((0,18),(6,13),(6,16),(13,11),(12,23),(0,26))],edge='pitch0')
        c.line('gilt5',pt(1,18),pt(6,14),pt(6,17),pt(12,13))
        c.line('gilt5',pt(1,25),pt(10,23))
        c.line('indigo1',pt(1,23),pt(10,21),pt(12,19),w=2)
        c.xy('ghost5',pt(6,22),pt(11,21))
    for j,(x,y) in enumerate(((3,16),(8,17),(15,15),(22,17),(27,16))):
        c.poly('gilt5',x-2,y-2,x,y-(8 if j==2 else 6),x+2,y-2)
        c.gem(x,y,5 if j==2 else 3,STONES[j])
        if j!=2:
            c.poly(STONES[j]+'2',x-2,y,x,y-2,x+2,y,x,y+2)
            c.line(STONES[j]+'4',x-1,y,x,y-1,x+1,y)
            c.xy(STONES[j]+'6',x,y-1)
        c.spark(x,y-(10 if j==2 else 8),STONES[j])
    c.spark(15,23,'sun',2)
    return c.image

def generate():
    diadem().export()
    folder=ASSET/'textures/gui/bestiary'
    folder.mkdir(parents=True,exist_ok=True)
    miniature().save(folder/'heavens.png')

if __name__=='__main__':generate()
