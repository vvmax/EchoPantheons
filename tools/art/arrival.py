"""Short tableaux for the gathering period. The actor never moves on the server.
The last beat restores the exact rest pose and hides all temporary scenery."""
from math import sin,cos,radians
from .motion import Pose, play, offset, vec, rot, smooth
import numpy as np
from .contact import stance, grip, locate
from .armory import sides


def stage(m,*beats):
    scenes={bone for _,p in beats for bone in (p.joints if isinstance(p,Pose) else p)
            if bone.startswith(('omen_','orochi_')) or bone=='balance'}
    clear={bone:(0,0,0,0,0,0,0) for bone in scenes}
    def full(p):
        return {**clear,**(p.joints if isinstance(p,Pose) else p)}
    return play(m,0,*[(t,full(p)) for t,p in beats],(80,clear))


def grotto(m):
    """Iwayado. Separate stone leaves, a broken solar crest and rice-straw rope."""
    from .japan import shide
    for s,side in sides():
        rock=m.bone('omen_iwato_'+side,(s*10,3,14))
        # Offset the centre seam from one level to the next. Both cuts use
        # the same profile, viewed from opposite sides of the fault.
        seam=[(0,-1),(15,2),(22,-1.34),(32,1),(39,-2),(59,.6)]
        for i,((y,x),(yy,xx)) in enumerate(zip(seam,seam[1:])):
            e=25-(i-2)**2*.81+(i%2)*2.1
            w=e-s*x
            m.box(rock,(x+s*w/2,(y+yy)/2+.11,12.41),(w,yy-y+.33,6.53),'pitch',
                  top=((e-s*xx)/w,1),shift=((xx-x)*.5,0),detail=.51,style='ash')
            m.beam(rock,(x+s*.43,y+.21,15.92),(xx+s*.43,yy+.08,15.92),
                   .84,.93,'ember' if i in (0,4) else 'sun',detail=.79)
        for i,(x,y,w,h,ang) in enumerate(((22,18,12,35,7),(15,46,16,28,-9),(6,55,12,14,7),
                                          (28,9,10,19,10),(21,33,10,12,18),(14,6,14,11,13))):
            m.box(rock,(s*(x+.48*sin(i)),y,12.5),(w,h,10.43),'basalt',
                  (0,11*s,ang*s),top=(.73,.78),detail=.46,style='ash',v=i%3-1)
        # One half of the two-piece bronze inlay. The slit catches the light.
        for i in range(6):
            a=radians(15+i*30)
            x,y=s*12.35*sin(a),33+12.35*cos(a)
            m.box(rock,(x,y,18.72),(2.14,6.71,2.1),'gilt',(0,0,-s*(15+i*30-90)),detail=.79)
            m.box(rock,(s*8.46*sin(a),33+8.46*cos(a),17.6),(1.2,4.52,1.22),'scarlet',
                  (0,0,-s*(15+i*30-90)))
            if i in (1,2,3,4):
                m.box(rock,(x*1.29,33+(y-33)*1.29,18.52),(2.85,6.43,1.53),'bronze',
                      (0,0,-s*(15+i*30)),top=.11)
        m.box(rock,(s*3.49,33,17.4),(4.33,9.21,2.61),'sun',(0,0,-12*s),top=.52,bottom=.69)
        for i in range(9):
            x=2.24+i*2.83
            m.box(rock,(s*x,12.6+.012*x*x,19.24),(4.27,3.54,3.77),'flax',
                  (32,0,s*(32+1.3*x)),style='hair',v=i%2)
            if i in (2,6):
                m.box(rock,(s*x,12.4+.012*x*x,19.4),(1.41,4.12,4.12),'scarlet')
                shide(m,rock,(s*x,11.52+.012*x*x,20.23),1.46)


def sunrise(m):
    from .japan_moves import fabric
    def reveal(opening,rise,angle,size,z,lift,spin,c,h,left,mirror,right,ribbon,shade):
        p=stance(m,c,h,cloak=shade*.72,magatama=(-shade*.21,c[1]*.19,c[2]))
        grip(p,'shield',left,mirror,(23,27,-1))
        grip(p,'sun_thread',right,ribbon,(-23,27,0))
        fabric(p,shade)
        p.joints['root']=(0,0,0,0,lift,z)
        p.aim('halo',rot((0,c[1]*.44,spin)))
        for s,side in sides():
            locate(p,'omen_iwato_'+side,vec(s*(10+opening),4.97+rise,14-opening*.32),
                   rot((0,s*angle,-s*opening*.24)),size)
            for i in range(3):
                hem=side+'_hem_'+str(i)
                p.joints[hem]=offset(m,hem,(shade*.7,-s*shade*.3,s*shade*.31))
        return p
    closed=reveal(0,0,0,1,-11,0,-74,(16,-4,2),(36,7,-4),
                  (5,24,16),(32,-9,3),(-7,28,17),(14,2,-14),1)
    tremor=reveal(.87,.64,1,1,-11,0,-70,(13,-4,2),(26,3,-4),
                  (5,27,15),(14,-13,-4),(-4,30,17),(13,8,-11),3)
    peek=reveal(6,0,11,1,-10,1,-61,(6,6,-3),(7,-11,7),
                (5,31,16),(-11,6,6),(-16,29,12),(1,12,-16),9)
    part=reveal(21,.35,32,.94,-6,3,-35,(-6,11,-4),(-12,-7,4),
                (19,36,9),(-26,38,-3),(-21,32,8),(-7,0,-16),17)
    lift=reveal(25,1.22,55,.52,-1,5,4,(-8,-9,4),(-18,10,7),
                (12,45,9),(-31,8,7),(-20,39,9),(-14,2,19),21)
    daylight=reveal(26,3,74,0,1,3,16,(-3,-19,8),(-4,5,2),
                    (7,37,17),(-21,-7,11),(-20,34,5),(2,-11,22),8)
    bow=reveal(26,3,74,0,0,.24,7,(7,-17,0),(11,4,1),
               (12,30,13),(-4,16,16),(-12,23,11),(3,-3,-9),-3)
    return stage(m,(0,closed),(9,tremor),(11,closed),(19,peek),(32,part),(43,lift),
                 (52,daylight),(65,bow))


def rise(p,y=0,z=0,yaw=0,x=0,size=1,pitch=0,roll=0):
    p.joints['root']=(pitch,yaw,roll,x,y,z,size)
    return p


def track(m,pose,*beats):
    """Solve a continuous hand or prop constraint on an eased control curve.
    Evaluate in model space before converting to local rotations for the client."""
    samples=[]
    for (a,start),(b,end) in zip(beats,beats[1:]):
        for t in range(a,b):
            f=smooth(a,b,t)
            controls=[np.asarray(u)*(1-f)+np.asarray(v)*f for u,v in zip(start,end)]
            samples.append((t,pose(t,*controls)))
    t,last=beats[-1]
    samples.append((t,pose(t,*last)))
    take=stage(m,*samples)
    take.linear=True
    return take


def echo(m,clip,key,**changes):
    """Reuse an exact contact pose from a combat move without its timeline."""
    p=Pose(m,clip.keys[key])
    for name,value in changes.items():p.joints[name]=value
    return p


def entrance(m,actions):
    if m.id=='amaterasu':return sunrise(m)
    if m.id=='nameless':return assembly(m)
    from . import start_japan, start_north, start_slavic, start_egypt, start_greek
    for act in (start_japan,start_north,start_slavic,start_egypt,start_greek):
        if m.id in act.scenes:return act.scenes[m.id](m,actions)


def assembly(m):
    """Five crowns close on the broken breastplate. Their sockets and the
    moving core stay in the same live orbit as the first combat phase."""
    def knit(t,turn,lift,chest,gaze,right,r,left,l):
        p=stance(m,chest,gaze)
        grip(p,'right_grasp',right,r,(-34,29,-2))
        grip(p,'left_grasp',left,l,(34,29,-2))
        rise(p,lift,-lift*.46,turn)
        for i in range(5):
            delay=i*5
            f=smooth(2+delay,29+delay,t)
            crown='coronet_'+str(i)
            x,y,z=p.pivot(crown)-p.pivot('wheel')
            r0=1-f
            # The root remains over the centre. Crowns emerge from the
            # hollow, orbit in sequence and reach their combat sockets.
            p.joints[crown]=offset(m,crown,(r0*29,0,r0*21,
                                           -x*r0*.76,-y*r0*.76,23*r0,-r0*.69))
            cloth='shroud_'+str(i)
            p.joints[cloth]=offset(m,cloth,(r0*-29,(i-2)*r0*29,(i-2)*r0*17,
                                           (i-2)*r0*6,7*r0,-r0*2,-.69*r0))
        for s,side in sides():
            u=1-smooth(5+s*2,36+s*4,t)
            k=side+'_arm'
            p.joints[k]=(*p.joints[k][:3],s*u*21,u*7,-u*9,1-u*.33)
            p.joints[side+'_rib']=offset(m,side+'_rib',(u*9,-s*u*7,s*u*33,s*u*4,0,u*6))
            for j in range(3):
                p.joints['tail_'+side+str(j)]=offset(m,'tail_'+side+str(j),
                                                       (u*23,u*17,s*u*(17+6*j)))
        u=1-smooth(8,41,t)
        p.joints['head']=(*p.joints['head'][:3],0,u*12,-u*7,1-.57*u)
        p.joints['frame']=offset(m,'frame',(u*26,u*14,0,0,0,3*u,-.67*u))
        return t,p
    return stage(m,
        knit(0,-29,12,(19,-16,3),(37,-11,6),(-16,31,9),(-66,11,14),(13,29,12),(-44,13,16)),
        knit(11,-16,14,(14,-9,4),(22,9,-7),(-11,34,17),(-83,21,6),(17,31,14),(-64,16,7)),
        knit(22,4,11,(4,12,1),(-9,21,-4),(-23,39,7),(-104,16,11),(26,37,8),(-89,13,-17)),
        knit(31,13,7,(-4,7,6),(-16,11,3),(-29,46,9),(-134,17,-21),(29,46,9),(-129,-26,24)),
        knit(41,6,6,(-8,-11,4),(-23,3,-4),(-23,54,11),(-146,7,-24),(19,57,9),(-138,-7,26)),
        knit(49,-4,8,(-6,-17,4),(-13,9,-7),(-19,46,14),(-117,19,-31),(16,44,21),(-111,4,31)),
        knit(58,-9,4,(6,6,0),(7,3,7),(-11,34,19),(-143,11,17),(12,36,19),(-93,6,-13)),
        knit(65,0,2,(4,-9,6),(-6,11,4),(-23,33,13),(-46,21,-24),(19,34,17),(-62,-6,16)))
