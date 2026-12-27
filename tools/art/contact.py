"""Blocking poses in model space. A free hand may hold an exact prop angle
even while its elbow describes a different arc. The camera looks along -Z."""
from .motion import Pose, Take, play, dip, relative, offset, vec, rot, smooth, state
import numpy as np

def stance(m,chest,look=(0,0,0),**changes):
    p=Pose(m,relative(m,**changes))
    p.joints['chest']=chest
    p.aim('head',rot(look))
    return p

def grip(p,bone,point,angle,pole=None):
    if pole is None:
        arm=p.m.bones[bone][0]
        sign=1 if arm.startswith('left') else -1
        pole=vec(sign*.45,.45,-.08)*p.m.height
    p.arm(bone,np.array(point),np.array(pole))
    p.aim(bone,rot(angle))
    return p

def score(m,lead,*beats):
    """Lock the non-attacking arm, including the wrist, over the whole
    performance. Unkeyed lower limbs and small ornaments keep moving."""
    clip=play(m,lead,*beats)
    anchors={'left_arm','right_arm','left_elbow','right_elbow','chest','head'}
    for name in sorted(anchors&m.bones.keys()):
        clip.keys[-lead].setdefault(name,m.bones[name][2])
    return clip

def body(m,chest,look,right=None,left=None,fore=(0,0),aim=None,**change):
    """Delta angles for the upper arms, target angles for the gaze / props."""
    for side,arm,elbow in zip(('right','left'),(right,left),fore):
        if arm is not None:change[side+'_arm']=arm
        if elbow and side+'_elbow' in m.bones:change[side+'_elbow']=elbow
    p=stance(m,chest,look,**change)
    for name,q in (aim or {}).items():p.aim(name,rot(q))
    return p

def beats(m,lead,*rows):
    return score(m,lead,*[(r[0],body(m,*r[1:]) if len(r)>1 else {}) for r in rows])

def protect(p,height=.59,side=.085,depth=.34,angle=(2,0,0)):
    h=p.m.height
    return grip(p,'shield',vec(side,height,depth)*h,angle,vec(.38,.47,.12)*h)

def brace(m,lead,duration):
    p=stance(m,(-1,23,2),(-7,1,1))
    protect(p,.54,.23,.26,(7,24,-15))
    q=stance(m,(12,-25,0),(2,-5,4))
    protect(q,.57,.047,.39,(-5,-6,7))
    hold=stance(m,(9,-31,0),(-5,9,3))
    protect(hold,.58,.051,.37,(-2,8,2))
    for pos in (p,q,hold):
        grip(pos,'weapon',vec(-.29,.49,.04)*m.height,(32,-12,28))
    return score(m,lead,(-lead*.65,p),(-4,q),(0,hold),(duration-2,q),(duration+9,{}))

def weapon_pose(m,tool,roll,posture,point,direction,*,free=0,pole=None,screen=None,look=(2,0,0)):
    """Pose a blade or haft while leaving the other hand free to balance."""
    side=1 if m.bones[tool][0].startswith('left') else -1
    other='right' if side>0 else 'left'
    p=stance(m,posture,look)
    if other+'_arm' in m.bones:p.joints[other+'_arm']=offset(m,other+'_arm',(free,0,-side*max(3,abs(free)*.5)))
    if 'cloak' in m.bones:p.joints['cloak']=offset(m,'cloak',(posture[0]*.91,roll*.25,0))
    if 'chain' in m.bones:p.aim('chain',rot((-9,0,roll*.37)))
    if 'shield' in m.bones:
        if screen is None:
            protect(p,.55,.31,.05,(-8,-side*39,11))
        else:protect(p,*screen)
    return grip(p,tool,vec(*point)*m.height,direction,None if pole is None else vec(*pole)*m.height)

def thrust(m,lead=10,tool='weapon',second=False,high=.56):
    # The rear shoulder winds away from the target and the butt of the shaft
    # stays outside the ribs. Draw it back once before the second thrust.
    def jab(post,loc,direction,free,look=(1,3,4)):
        return weapon_pose(m,tool,27,post,loc,direction,free=free,look=look,
                           pole=(-.47,.54,-.16))
    draw=jab((3,-38,-4),(-.29,high,-.11),(68,-3,7),-37)
    ready=jab((-6,-25,-7),(-.24,high+.11,-.03),(86,6,0),-52,(-9,-5,9))
    drive=jab((18,33,5),(-.094,high,.59),(97,3,3),23,(8,0,-5))
    recoil=jab((14,26,4),(-.16,high-.019,.33),(93,-7,4),15)
    finish=jab((4,5,0),(-.28,high-.07,.19),(66,-14,8),-6)
    beats=[(-lead*.58,draw),(-3,ready),(0,drive),(2,drive),(5,recoil)]
    if second:
        high-=.074
        lower=jab((5,-42,7),(-.32,high-.06,.064),(102,2,7),-32)
        direct=jab((21,41,-5),(-.02,high,.59),(91,1,-2),34,(14,-4,8))
        beats.extend([(10,lower),(13,lower),(16,direct),(19,recoil),(24,finish),(31,{})])
    else:beats.extend([(9,finish),(16,{})])
    return score(m,lead,*beats)

def slash(m,lead=10,tool='weapon',hits=1,interval=14,high=.56,heavy=False,reverse=False):
    """Outside cut, returning cut, vertical finish. Turn at the waist
    through the blow, with the chain or cloth following by a few degrees."""
    s=1 if m.bones[tool][0].startswith('left') else -1
    def cut(torso,wrist,blade,free=9,eyes=1,pole=None):
        a,b,c=torso;x,y,z=wrist;r,u,v=blade
        cross=(.38*s,.48,-.06) if pole is None else (pole[0]*s,pole[1],pole[2])
        return weapon_pose(m,tool,s*b,(a,s*b,s*c),(s*x,y,z),(r-(180 if reverse else 0),s*u,s*v),
                           free=free,pole=cross,look=(eyes,s*5,s*c*.9))
    lift=cut((-8,38,-8),(.36,.73,-.032),(24,13,-34),-38,-7)
    high_guard=cut((-11,22,-11),(.26,.9,.045),(-20,14,-13),-35,-9,(.44,.78,.08))
    swing=cut((2,6,-6),(.37,.72,.24),(53,44,-18),-23,-3)
    strike=cut((23 if heavy else 16,-31,7),(.03,high,.58),(104 if heavy else 98,-6,7),31,9)
    pass_by=cut((19,-56,4),(-.19,high-.049,.32),(108,-52,19),31,13)
    pull=cut((3,-37,8),(-.09,high+.05,.27),(79,-34,27),11,3)
    back=cut((12,-19,-9),(.05,high+.058,.54),(82,5,-11),21,5)
    sweep=cut((7,13,-1),(.38,.7,.18),(69,49,17),-7,1)
    chop=cut((25,-23,10),(.09,high-.055,.56),(111,-3,1),44,14)
    relax=cut((7,-9,4),(.28,.5,.18),(47,11,-22),2)
    timing=[(-lead*.64,lift),(-4,high_guard if heavy else lift),(-2,swing),(0,strike),(3,pass_by)]
    last=0
    if hits>=2:
        last=interval
        timing.extend([(last-5,pull),(last-3,pull),(last,back),(last+4,sweep)])
    if hits>=3:
        last=2*interval
        timing.extend([(last-6,high_guard),(last-3,high_guard),(last-1.6,swing),(last,chop),(last+3,chop)])
    timing.extend([(last+9,relax),(last+17,{})])
    return score(m,lead,*timing)

def palm(m,lead=11,side=-1,*,high=.6):
    hands=[]
    for mult in (1,-1):
        limb='right' if side*mult<0 else 'left'
        hands.append((limb+'_arm',limb+'_elbow'))
    def pose(pitch,yaw,roll,front,back,bend,look):
        p=stance(m,(pitch,yaw*side,roll*side),(look,0,roll*side))
        for (arm,lower),xyz in zip(hands,(front,back)):
            p.joints[arm]=(xyz[0],xyz[1]*side,xyz[2]*side)
            if lower in m.bones:p.joints[lower]=(bend if arm==hands[0][0] else -47,0,0)
        return p
    pull=pose(1,38,-7,(-1,12,30),(-52,33,-11),-89,-5)
    draw=pose(-3,25,11,(-44,-6,31),(-38,22,-8),-71,6)
    strike=pose(19,-26,5,(-109+(0.6-high)*135,-14,-9),(21,-6,-37),-8,11)
    follow=pose(16,-34,3,(-91,-11,-16),(18,-2,-27),-26,3)
    return score(m,lead,(-lead*.63,pull),(-3,draw),(0,strike),(3,follow),(10,{}))

def locate(p,key,center,orient,size=1):
    """Place a prop in world space even if its parent is tilted."""
    parent,pivot,_,_=p.m.bones[key]
    r,t=p.world(parent)
    change=r.T@(center-t)-(pivot-p.pivot(parent))
    p.aim(key,orient)
    p.joints[key]=(*p.joints[key],*change,size)
    return p

def axis_grip(p,bone,tip,hold,point,pole):
    """Keep the end of a tool on a world-space point instead of dictating
    its rotation. The wrist lies on the sphere about the point near hold."""
    from .motion import align
    turn=align(vec(0,tip,0),point-hold)
    place=point-turn@vec(0,tip,0)
    p.arm(bone,place,pole)
    p.aim(bone,turn)
    return p

def couple(p,tool,offhand,wrist,angle,down,poles):
    """Two hands on one rigid haft. Project the primary grip into the
    intersection of both arms' workspaces before solving either elbow."""
    axis=rot(angle)
    grips=[]
    for b,f in ((tool,0),(offhand,down)):
        shift=axis@vec(0,f,0)
        lower=p.m.bones[b][0];upper=p.m.bones[lower][0]
        anchor=p.world(upper)[1]-shift
        limit=np.linalg.norm(p.pivot(lower)-p.pivot(upper))+np.linalg.norm(p.pivot(b)-p.pivot(lower))
        grips.append((b,shift,anchor,limit-.14))
    for j in range(12):
        changed=False
        for b,shift,anchor,limit in grips:
            d=wrist-anchor
            r=np.linalg.norm(d)
            if r>limit:
                wrist=anchor+d*(limit/r)
                changed=True
        if not changed:break
    for (b,shift,anchor,limit),pole in zip(grips,poles):
        p.arm(b,wrist+shift,pole)
    p.aim(tool,axis)
    return p

def sequence(m,lead,controls,solver,subdivision=2):
    """Interpolate the controls before applying constraints. Use dense,
    linear samples just during motion and two keys for a hold."""
    take=Take(m,lead,linear=True).key(-lead,{})
    time,control=controls[0]
    take.key(time,solver(*control))
    for t,target in controls[1:]:
        if target is None:
            take.key(t,{})
        elif target==control:
            take.key(t,solver(*target))
        else:
            n=max(1,int((t-time)*subdivision))
            for i in range(1,n+1):
                f=i/n;alpha=f*f*(3-2*f)
                row=[np.array(a)*(1-alpha)+np.array(b)*alpha for a,b in zip(control,target)]
                take.key(time+f*(t-time),solver(*row))
        time,control=t,target
    return take
