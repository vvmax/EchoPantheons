"""Each invocation has its own hand path. The wheel, shutters, core and
garment are deliberately unkeyed. They stay reactive to the live encounter."""
from .contact import *

def moves(m):
    return {'nameless':king,'echo_sentry':sentry,'rune_leech':leech}[m.id](m)

def king(m):
    # The claws point down along -Y. Keep the elbow on the silhouette
    # while the finger tips close around the weapon or pass the visor.
    def spell(chest,gaze,right,r,left,l):
        p=stance(m,chest,gaze)
        grip(p,'right_grasp',right,r,(-34,29,-2))
        return grip(p,'left_grasp',left,l,(34,29,-2))
    awake=spell((4,-9,6),(-6,11,4),(-23,33,13),(-46,21,-24),(19,34,17),(-62,-6,16))
    heart=spell((2,6,0),(-8,-1,0),(-11,34,19),(-143,11,17),(12,36,19),(-93,6,-13))
    reverse=spell((-8,-24,7),(-12,-7,4),(-21,51,-11),(-47,14,9),(3,39,23),(-134,-7,21))
    chamber=spell((1,-36,3),(4,-4,6),(-23,52,-3),(-63,11,21),(6,37,29),(-126,-13,6))
    cast=spell((27,27,-4),(11,3,-7),(-3,42,36),(-83,11,9),(26,26,-4),(27,1,16))
    drag=spell((26,42,-7),(4,7,-4),(1,37,38),(-55,9,13),(27,29,-12),(31,19,3))
    release=spell((13,29,6),(4,-6,7),(-7,32,31),(-21,13,16),(23,34,-1),(7,21,31))
    lance=score(m,46,(-36,heart),(-23,reverse),(-12,chamber),(-5,chamber),(0,cast),(3,drag),(11,release),(23,{}))
    mark=spell((19,21,6),(26,-19,7),(-12,23,21),(11,-6,-28),(26,33,3),(-26,23,14))
    bind=spell((18,-26,-9),(16,19,3),(-26,34,4),(-24,-11,-16),(11,24,21),(-11,21,27))
    reap=spell((-7,2,6),(-16,3,7),(-29,46,9),(-147,21,-24),(29,46,9),(-147,-21,24))
    drive=spell((34,4,-3),(33,0,1),(-23,22,23),(24,-6,9),(23,22,23),(23,-3,-9))
    over=spell((23,-6,4),(16,6,6),(-22,25,24),(-41,9,23),(22,25,24),(-44,11,-26))
    roots=score(m,46,(-36,awake),(-29,mark),(-21,bind),(-11,reap),(-6,reap),(0,drive),
                (4,drive),(9,over),(16,heart),(25,{}))
    pair=score(m,36,(-27,mark),(-19,bind),(-9,reap),(-6,reap),(0,drive),(3,drive),(8,over),
               (13,reverse),(19,chamber),(24,cast),(28,drag),(34,release),(43,{}))
    # Sweep two plates apart and hold them for the length of the crossing.
    palms=spell((6,-14,6),(-7,1,1),(-4,46,19),(-17,11,7),(4,29,19),(-153,4,-6))
    glare=spell((-4,7,1),(-13,9,4),(-31,41,12),(-127,46,53),(31,41,12),(-127,-46,-53))
    reflect=spell((8,-14,-4),(-6,-21,-4),(-34,47,6),(-94,33,47),(29,31,11),(-89,-39,-44))
    refract=spell((13,13,6),(-9,21,7),(-31,34,14),(-89,42,41),(33,48,3),(-103,-37,-43))
    split=spell((17,1,0),(7,-4,-1),(-32,42,18),(-96,49,12),(32,42,18),(-96,-49,-12))
    glass=[(-40,awake),(-29,palms),(-23,palms),(-13,glare),(-5,glare),(0,split),(6,split),
           (17,reflect),(33,refract),(49,reflect),(57,split),(60,split)]
    mirrors=score(m,50,*glass,(68,palms),(79,{}))
    point=spell((-6,23,3),(-17,11,7),(-11,46,16),(-154,6,19),(26,41,9),(-57,-6,9))
    above=spell((-3,6,0),(-28,-4,1),(-11,67,7),(-157,13,57),(11,67,7),(-157,-13,-57))
    disk=spell((6,-14,3),(-6,13,7),(-7,54,24),(-117,19,51),(12,47,24),(-103,-13,-51))
    shine=spell((13,-27,4),(1,-21,6),(-16,37,11),(-86,31,66),(1,36,32),(-87,-11,-64))
    arc=spell((9,1,1),(3,4,0),(-13,34,26),(-106,21,36),(13,42,26),(-87,-23,-39))
    dusk=spell((21,21,-4),(14,23,7),(-1,37,34),(-76,17,51),(19,34,17),(-83,-24,-48))
    collapse=spell((31,7,9),(16,7,9),(-4,33,23),(-14,21,3),(4,29,25),(-41,-21,-4))
    sun=[(-36,point),(-23,above),(-13,above),(-6,disk),(0,shine),(9,shine),(26,arc),
         (44,dusk),(54,dusk),(59,collapse),(69,awake),(77,{})]
    solar=score(m,54,(-44,heart),*sun)
    noon=score(m,40,*[(t,p) for t,p in glass if t>-40],*[(104+t,p) for t,p in sun])
    cover=spell((-3,16,6),(-16,3,7),(-8,53,17),(-83,19,64),(9,53,19),(-89,-23,-56))
    talon=spell((6,-17,9),(3,7,7),(-34,47,2),(-6,13,-21),(7,49,21),(-16,14,-4))
    flock=spell((23,17,1),(14,7,6),(-27,51,13),(-37,13,-41),(27,51,13),(-37,-13,41))
    pounce=spell((27,-27,-7),(6,-13,3),(-31,34,2),(27,11,-7),(3,34,34),(-99,-19,-26))
    chase=spell((19,-43,4),(1,-16,11),(-24,33,-7),(7,17,13),(-9,33,33),(-76,-17,-4))
    wing=[(-14,cover),(-8,talon),(-4,flock),(0,pounce),(11,chase),(22,pounce),(28,awake),(39,{})]
    shadow=score(m,44,(-34,heart),(-23,cover),*wing)
    veil=score(m,34,(-27,mark),(-22,over),*wing)
    touch=score(m,12,(-9,awake),(-4,talon),(0,pounce),(4,chase),(9,over),(16,{}))
    return tokens({1:lance,2:roots,3:mirrors,4:solar,5:shadow,6:pair,7:veil,8:noon,102:touch})

def show(clip,props):
    """Solve the socket angles after the hands. Each entry is
    (first, full, last full, end, transform). Keep idle scale at zero."""
    for name,(start,up,hold,end,solver) in props.items():
        name='omen_'+name
        for t,k in clip.keys.items():
            size=smooth(start,up,t)*(1-smooth(hold,end,t))
            if name.startswith('omen_quill_'):size*=1.33
            p=Pose(clip.m,k)
            angle=solver(t,p)
            if name=='omen_disk':
                a,pa=p.world('right_grasp')
                b,pb=p.world('left_grasp')
                hand=(pa+a@vec(0,-5,2)+pb+b@vec(0,-5,2))*.5
                place=hand+vec(0,0,9.)
                locate(p,name,place,rot(angle),size)
            else:
                p.aim(name,rot(angle))
                p.joints[name]=(*p.joints[name],0,0,0,size)
            k[name]=p.joints[name]
    return clip

def tokens(clips):
    def lance(t,p):
        u=smooth(-23,-10,t)
        v=smooth(-5,0,t)
        return (9+14*u+72*v,-7+8*v,31-4*u-18*v)
    def twin(name,times,solver):
        out={}
        for s,side in ((-1,'right'),(1,'left')):
            out[name+'_'+side]=(*times,lambda t,p,s=s:solver(t,s))
        return out
    def sun(t,p):return (0,0,2.1*t)
    def roots(t,s):return (21+134*smooth(-9,0,t),11*s,-27*s)
    def shield(t,s):return (-9+9*s,-s*(31-21*smooth(-23,0,t)),s*(23-16*smooth(-23,0,t)))
    def wing(t,s):return (-7,-s*26,s*(1+29*smooth(-14,0,t)))
    show(clips[1],{'lance':(-36,-12,0,11,lance)})
    show(clips[2],twin('briar',(-36,-21,4,16),roots))
    show(clips[3],twin('mirror',(-40,-13,60,79),shield))
    show(clips[4],{'disk':(-44,-23,54,69,sun)})
    show(clips[5],twin('quill',(-34,-14,0,11),wing))
    show(clips[6],{**twin('briar',(-36,-19,0,8),roots),
                   'lance':(3,19,24,34,lambda t,p:lance(t-24,p))})
    show(clips[7],twin('quill',(-22,-8,0,11),wing))
    show(clips[8],{**twin('mirror',(-29,-13,57,68),shield),
                   'disk':(60,81,158,173,lambda t,p:sun(t-104,p))})
    return clips

def sentry(m):
    def spear(chest,look,wrist,blade,arm,elbow):
        p=body(m,chest,look,None,arm,(0,elbow))
        return grip(p,'weapon',wrist,blade,(-22,19,-4))
    open_arm=spear((1,-14,6),(-13,9,7),(-16,19,6),(26,16,36),(-31,16,37),-27)
    aim=spear((-3,-31,1),(-9,6,9),(-14,26,-3),(84,4,0),(-69,-14,6),-4)
    raise_arm=spear((6,-14,7),(-4,3,1),(-16,32,1),(103,6,0),(-46,7,13),-14)
    drive=spear((31,34,6),(9,-3,-4),(-2,24,24),(103,1,-1),(27,9,4),26)
    recoil=spear((19,43,9),(11,4,-9),(1,23,21),(111,6,-3),(21,-6,9),11)
    thrust=score(m,20,(-15,open_arm),(-9,aim),(-5,aim),(0,drive),(3,drive),(6,recoil),
                 (12,raise_arm),(19,{}))
    guard=spear((26,-14,-4),(13,-7,4),(-13,19,4),(47,7,-24),(-33,-21,17),-57)
    roll=spear((37,-19,-11),(17,-11,-7),(-17,20,4),(94,9,3),(-66,11,13),-29)
    dash=spear((44,-19,-7),(16,-1,-1),(-19,18,-2),(37,-21,29),(-119,13,-24),13)
    stop=spear((34,26,4),(11,3,13),(-9,21,21),(87,11,3),(-51,16,21),-14)
    rush=score(m,24,(-17,guard),(-11,roll),(-6,roll),(0,dash),(7,dash),(11,stop),(17,guard),(23,{}))
    return {1:thrust,2:rush}

def leech(m):
    # A pulse travels along the five gems to the mandibles. The final
    # position is the origin of the missile at its first simulated tick.
    def spit(tilt,gape,bend,point,angle,scale):
        p=Pose(m,{'head':(tilt,0,0),'left_mandible':(-gape*.29,gape,0),
                  'right_mandible':(-gape*.29,-gape,0)})
        for i,k in enumerate(bend):
            p.joints['segment_'+str(i+1)]=(k,2 if i%2 else -1,0)
        return locate(p,'loosed',np.array(point),rot((0,0,angle)),scale)
    a=spit(-9,6,[2,4,6,9,13],(0,20,-7),-130,.21)
    b=spit(-12,11,[6,9,14,9,1],(0,19,-3),-105,.41)
    c=spit(-16,17,[11,14,4,1,-1],(0,18,1),-79,.61)
    d=spit(-34,28,[17,6,1,-1,1],(0,17,8),-61,.77)
    e=spit(-39,36,[12,6,4,1,1],(0,15,14),-34,.91)
    f=spit(-20,21,[6,4,4,1,1],(0,19*.55,19*.85/.9),0,1)
    g=spit(4,4,[2,3,1,1,1],(0,7,17),30,.41)
    h=spit(-13,15,[6,9,6,1,-3],(0,7,16),72,.06)
    clip=play(m,24,(-21,a),(-16,b),(-13,c),(-9,d),(-5,e),(-3,e),(0,f),(2,g),(7,h),(14,{}))
    clip.keys[-24]['loosed']=(*a.joints['loosed'][:6],0)
    clip.keys[14]['loosed']=clip.keys[-24]['loosed']
    return {1:clip}
