"""Small costume and anatomy parts. Character files set stance, body plan and loadout."""
from math import cos,sin,pi,radians,degrees
from .armory import sides,stamp,rivet
from .pigments import emblem,color

def steps(m,s,hip,knee,stance,width,cloth,boot,trim=None,armor=None,*,toe=None,lacing=False):
    """Stagger a leg, then counter-rotate the greave to keep the sole flat."""
    side='right' if s<0 else 'left'
    x,h,z=hip
    a,b,c,d=stance
    L=m.bone(side+'_leg',hip,'root',(a,b,c))
    K=m.bone(side+'_knee',(x,knee,z),L,(d,0,-.45*c))
    w=width
    m.box(L,(x,(knee+h)/2,z),(w,h-knee+1,w*1.13),cloth,bottom=.8)
    m.box(K,(x,knee*.57,z),(w*.81,knee*.94,w*.93),boot,top=1.09,bottom=.8,style='leather')
    if armor:
        m.box(K,(x,knee*.6,z+w*.33),(w*.76,knee*.63,w*.44),armor,bottom=.67,style='panel')
        m.box(K,(x,knee,z+w*.42),(w*.74,w*.75,w*.29),armor,bottom=.68)
    if trim:
        m.box(K,(x,knee*.85,z),(w*.98,w*.29,w*1.09),trim)
        m.box(K,(x,w*.61,z),(w*.91,.72,w),trim)
    if lacing:
        for i in range(3):m.box(K,(x,knee*.37+i*knee*.18,z),(w*.92,.66,w*.98),'hide',(-4,0,s*(16-i*17)))
    ankle=(x,w*.38,z)
    m.sole(K,ankle,(0,w*.265,w*.23),(w*.98,w*.53,w*1.49),boot,yaw=toe or s*12,top=(.91,.81))
    m.sole(K,ankle,(0,w*.075,w*.22),(w,w*.15,w*1.5),'ink',yaw=toe or s*12)
    if armor:m.sole(K,ankle,(0,w*.31,w*.71),(w*.95,w*.38,w*.6),armor,yaw=toe or s*12,top=.89)
    return L,K

def arm(m,s,parent,pivot,lengths,upper,lower,width,sleeve,armlet=None,trim=None,*,cuff=1):
    side='right' if s<0 else 'left'
    x,y,z=pivot;a,b=lengths;w=width
    A=m.bone(side+'_arm',pivot,parent,upper)
    E=m.bone(side+'_elbow',(x,y-a,z),A,lower)
    m.box(A,(x,y-.45*a,z),(w,a+.95,w*1.12),sleeve,bottom=.85)
    if armlet:
        m.box(E,(x,y-a-.44*b,z),(w*cuff,b+.32,w*1.14*cuff),armlet,
              bottom=(.79,.79) if cuff<=1 else (1.22,1.22),top=.9 if cuff>1 else 1)
    if trim:
        m.box(A,(x,y-a*.83,z),(w*.97,.95,w*1.09),trim)
        m.box(E,(x,y-a-b+.86,z),(w*(.93 if cuff<=1 else cuff*1.2),1.2,w*(1.07 if cuff<=1 else cuff*1.35)),trim)
    return A,E,(x,y-a-b,z)

def fist(m,E,wrist,size,mat='hide',trim=None,s=-1,open=False):
    x,y,z=wrist;w=size
    m.box(E,(x,y-w*.38,z),(w,w*.98,w*1.04),mat,bottom=.88,style='skin')
    if trim:m.box(E,(x+s*w*.39,y-w*.32,z),(w*.36,w*.8,w*1.06),trim,style='panel')
    m.box(E,(x-s*w*.42,y-w*.32,z+w*.38),(w*.34,w*.65,w*.43),mat,(-24,0,-s*16))
    if open:
        for i in range(3):
            m.box(E,(x,y-w*(.98-.07*abs(i-1)),z+(i-1)*w*.36),(w*.67,w*.72,w*.28),
                  mat,(i*8-4,0,-s*(10+i*8)),bottom=.72)
    return (x,y-w*.43,z+.12*w)

def crest(m,b,loc,w,h,mat,*,ang=0,s=1,plume='hair',side=0):
    x,y,z=loc
    for i in range(5):
        d=(i-2)/2
        m.box(b,(x+d*w*.43,y+(1-d*d*.35)*h*.41,z-side*abs(d)),(.27*w,h*(1-abs(d)*.31),w*.28),
              mat,(ang,0,-d*29*s),top=(.48,.5),style=plume,v=0 if i%2 else 1)

def feather(m,b,p,q,w,mat,*,v=0,light=None):
    m.beam(b,p,q,w,.92,mat,top=(.12,.51),style='plume',v=v)
    if light:
        a=(p[0],p[1],p[2]+.5)
        e=tuple(q[i]*.85+a[i]*.15 for i in range(3))
        m.beam(b,a,(e[0],e[1],e[2]+.32),w*.21,.48,light,top=(.22,.54))

def wing(m,b,s,pivot,size,outer,inner,trim,*,sweep=0,high=0,fold=0):
    # Feathered elbow with a separate moving fan of primaries.
    x,y,z=pivot
    side='right' if s<0 else 'left'
    W=m.bone(side+'_wing',pivot,b,(sweep,-s*fold,s*high))
    def P(a,b,c=0):return (x+s*a*size,y+b*size,z+c*size)
    m.beam(W,P(0,0),P(8,7.3),2.6*size,2.4*size,trim,top=.73)
    m.beam(W,P(7.5,7.1),P(17,9),2.06*size,1.88*size,trim,top=.41)
    for i in range(8):
        feather(m,W,P(4.5+1.6*i,3+min(i,4)*1.43,-.4),P(5+3.1*i,-10+1.6*i+.14*i*i,-.98),
                3.68*size,outer,v=i%2,light=inner if i%3==0 else None)
    for i in range(7):
        feather(m,W,P(3.2+i*1.96,2.2+min(i,3)*2.12,.74),P(5.5+2.67*i,-3.3+1.19*i+.14*i*i,.76),
                3.6*size,inner,v=-1 if i%2 else 0)
    return W

def links(m,b,start,n,sz,mat,lean=0,drop=0):
    x,y,z=start
    for i in range(n):
        pos=x+i*lean,y-sz*1.09*i,z+i*drop
        m.box(b,pos,(sz*(.45 if i%2 else 1),sz*1.57,sz*(1 if i%2 else .56)),mat,
              (0,0,(1 if i%2 else -1)*13),painted=stamp('_/_') if i%2==0 else None)
    return x+n*lean,y-sz*1.09*n,z+n*drop

def star(m,b,loc,r,metal,gem):
    for a in range(0,180,45):
        m.box(b,loc,(r*.26,r*(2 if a%90==0 else 1.46),r*.12),metal,(0,0,a),top=(.5,1),bottom=(.5,1))
    rivet(m,b,(loc[0],loc[1],loc[2]+.11*r),r*.83,metal,gem)

def rim(m,b,loc,radius,width,depth,mat,count=12,start=0,end=360,*,alt=None):
    x,y,z=loc
    for i in range(count):
        a,beta=map(radians,(start+(end-start)*i/count,start+(end-start)*(i+1)/count))
        p=(x+radius*sin(a),y+radius*cos(a),z)
        q=(x+radius*sin(beta),y+radius*cos(beta),z)
        m.beam(b,p,q,width,depth,alt if alt and i%2 else mat)

def wreath(m,b,loc,r,mat='gilt',gem='sun',span=80):
    x,y,z=loc
    for s,side in sides():
        for i in range(5):
            a=radians((i+.25)*span/5)
            m.box(b,(x+s*r*sin(a),y-.22+i*.49,z+r*(cos(a)-1)),
                  (r*.44,r*.24,r*.23),mat,(0,s*degrees(a),s*35),top=(.61,.64))
    rivet(m,b,loc,r*.48,mat,gem)

def ribbon(m,b,origin,length,width,mat,angle,*,hem=None,lean=0,twist=0):
    x,y,z=origin
    center=(x+sin(radians(angle))*.5*length,y-cos(radians(angle))*.5*length,z+lean)
    m.box(b,center,(width,length,.66),mat,(-2,twist,angle),bottom=(.8,1),style='sash')
    if hem:
        m.box(b,(x+sin(radians(angle))*(length-1),y-cos(radians(angle))*(length-1),z+lean+.16),
              (.87*width,1,.76),hem,(-2,twist,angle))

def hair(m,b,center,size,mat,length,*,bangs=True,locks=True,curl=0,bias=0):
    x,y,z=center;w,h,d=size
    m.box(b,(x,y+.05*h,z-.34*d),(w*1.13,h*1.12,d*.62),mat,(3,0,0),style='hair',v=bias-1)
    m.box(b,(x,y+.46*h,z),(w*1.1,h*.31,d*1.09),mat,(-3,0,0),top=(.88,.92),style='hair',v=bias)
    if length>0:
        for i in (-2,-1,0,1,2):
            l=length*(1-.12*abs(i))
            m.box(b,(x+.21*i*w,y+h*.15-l/2,z-d*.52),(.282*w,l,.33*d),mat,
                  (11+abs(i)*2,i*4,curl*i),bottom=(.67,.66),style='hair',v=bias-i%2)
    for s,side in sides():
        if bangs:
            m.box(b,(x+s*w*.28,y+h*.35,z+.48*d),(.54*w,.27*h,.21*d),mat,(-3,0,s*15),
                  bottom=(.69,.75),style='hair',v=bias)
        if locks:
            m.box(b,(x+s*w*.457,y+h*.02,z+.29*d),(.23*w,h*.87,d*.44),mat,(-4,0,s*6),
                  bottom=(.72,.67),style='hair',v=bias)

def face(m,b,center,size,skin,hair,eyes,*,style='watch',scar=False,lip=None):
    from . import portraits
    if m.id in portraits.CAST:
        return portraits.assemble(m,b,center,size,skin,hair,eyes)
    # Pixel portraits, authored as colored planes so small faces don't have protruding eyeballs.
    from PIL import ImageDraw
    def draw(im,side):
        w,h=im.size
        d=ImageDraw.Draw(im)
        def line(x,y,r,t,material,value):d.line((x,y,r,t),fill=color(material,value))
        y=int(.51*h)
        for i in range(2):
            mid=w//2 if i==0 else (w-1)//2
            s=-1 if i==0 else 1
            q=mid+s*max(2,w//7)
            end=mid+s*max(3,(w*3)//8-1)
            if style=='patch' and i==1:
                for j in range(4):line(mid,y+2-j,w-1,y-j-2,'ink',2)
                d.rectangle((q,y-1,end,y+2),fill=color('ink',1))
                line(q,y+2,end,y+2,'bronze',4)
                continue
            if style=='split' and not i:
                d.rectangle((0,0,mid-1,h-1),fill=color('frost',3))
                line(1,y+2,q,y+2,'frost',1)
                for j in range(0,mid,2):line(j,y+4,j,y+5,'bone',5)
            line(q,y-1,end+s,y-1,'ink',0)
            line(q,y,end,y,eyes,5)
            line(q,y,q,y+1,eyes,2)
            line(q+s,y,q+s,y+1,eyes,6)
            line(q+2*s,y,q+2*s,y,'ink',1)
            if style in ('watch','split','wary'):
                line(q,y-2,end+s,y-2,hair,2)
                line(end+s,y-2,end+s*2,y-3,hair,1)
                line(q,y+1,end,y+1,skin,3)
            else:
                line(q-s,y-1,end+s,y-3,hair,2)
                line(q-s,y-2,end+s,y-4,hair,1)
                if style=='snarl':line(q,y+3,end,y+3,skin,1)
        if scar:line(int(.8*w),y-3,int(.65*w),y+3,'wine',2)
        if lip is not None:
            line(w//2-1,min(h-2,y+3),w//2+1,min(h-2,y+3),lip,2)
            if style=='wary':line(w//2+1,y+3,w//2+2,y+2,lip,2)
    m.box(b,center,size,skin,style='skin',painted=draw)

def disk(m,b,loc,r,depth,mat,*,steps=12,style=None,v=0):
    """Fill a regular ring with trapezoids meeting edge-to-edge, without coplanar overdraw."""
    x,y,z=loc
    for j in range(steps//2):
        a,beta=2*pi*j/steps,2*pi*(j+1)/steps
        top=max(.002,sin(a));bottom=max(.002,sin(beta))
        m.box(b,(x,y+r*.5*(cos(beta)+cos(a)),z),(r*2,r*(cos(a)-cos(beta)),depth),mat,
              top=(top,1),bottom=(bottom,1),style=style,v=v,
              skip=('top ' if j>0 else '')+('base' if j+1<steps//2 else ''))

def lift(m,dy,name='rider'):
    """Group a fully articulated rider, including resting feet, above a separate mount."""
    import numpy as np
    y=np.array([0.,dy,0.])
    children={k:(name if p=='root' else p,c+y,a,f) for k,(p,c,a,f) in m.bones.items() if k!='root'}
    _,origin,angles,parts=m.bones['root']
    m.bones={'root':('',origin,angles,[]),name:('root',y,angles,parts),**children}
    if 'root' in m.solids:m.solids[name]=m.solids.pop('root')
    return name
