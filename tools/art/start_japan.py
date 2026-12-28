"""Entrances at the reed pond, mountain, storm court and night shrine."""
from .arrival import stage, track, rise, echo
from .contact import Take, stance, grip, body, couple, vec, rot, smooth, offset
from .japan_moves import fabric, hold_sack
from .armory import sides


def whirlwind(m,actions):
    # The handles must not move through the knots when the bag inflates.
    # Solve again *after* interpolating the air pressure and the trunk.
    def carry(torso,look,sack,y,turn,side):
        p=hold_sack(m,torso,look,sack)
        for s,key in sides():
            p.joints[key+'_leg']=offset(m,key+'_leg',(-y*.86-s*y*1.24,0,s*y*.86))
            p.joints[key+'_knee']=offset(m,key+'_knee',y*(2.44-s*.75))
        return rise(p,y,-y*.32,turn,side)
    whorl=stage(m,
        (0,carry((23,17,9),(3,13,-8),(23,1,-1,0,-1,2,.86),15,-208,3)),
        (13,carry((9,-16,-7),(-7,1,1),(3,-1,1,1,-1,-1,1.04),16,-116,-6)),
        (26,carry((-9,-17,6),(-16,3,7),(-11,-1,3,-.51,1,-7.2,1.195),21,7,0)),
        (35,carry((3,11,8),(-9,-17,-3),(0,0,1,0,-1,-2,1.04),11,32,4)),
        (43,carry((34,4,1),(24,-3,6),(26,3,-3,-1,-1,3,.78),0,17,0)),
        (48,carry((32,2,-3),(14,-11,-4),(22,1,-2,0,-1,1,.84),0,14,0)),
        (65,carry((-4,11,-5),(-17,6,9),(-9,0,1,0,1,-5,1.14),0,-11,0)))
    names,times,data=whorl.arrays()
    scene=Take(m,0,linear=True)
    for i,(start,end) in enumerate(zip(times,times[1:])):
        for t in range(start,end):
            u=smooth(start,end,t)
            sample=dict(zip(names,(1-u)*data[i]+u*data[i+1]))
            p=hold_sack(m,sample['chest'][:3],(0,0,0),sample['bag'])
            sample.update({b:q for b,q in p.joints.items() if b.endswith(('_arm','_elbow'))})
            scene.key(t,sample)
    return scene.key(80,{})


def summon_drums(m,actions):
    def lift(t,torso,eyes,x,y,z,lean,arc,ring):
        p=stance(m,torso,eyes)
        p.joints['drum_ring']=offset(m,'drum_ring',(ring*.31,ring,-ring*.21))
        for s,side in sides():
            grip(p,side+'_bachi',(s*x,y+s*arc,z),(lean,s*9,-s*arc*3.1),(s*26,24,7))
        for i in range(7):
            delay=(3-abs(i-3))*6
            f=smooth(delay,delay+17,t)
            # The seven drums rise from the same waist-high arc and fan out.
            d='drum_'+str(i)
            a,b,c=p.pivot(d)
            p.joints[d]=offset(m,d,(-52*(1-f),ring*.34,17*ring/21,-a*.59*(1-f),
                                     (17-b)*(1-f),-4*(1-f),-.82*(1-f)))
        return p
    closed=lift(0,(22,-8,-2),(37,-2,4),5,24,15,2,-5,-26)
    lift1=lift(12,(7,-16,3),(-4,-24,-8),16,29,13,28,5,-12)
    lift2=lift(24,(4,16,-7),(-16,21,6),22,34,10,16,-4,11)
    sky=lift(35,(-12,1,2),(-27,-2,6),16,43,5,-19,8,2)
    high=echo(m,actions[1],-23)
    high.joints.pop('drum_3')
    # Cross the padded sticks over the breast and invite the player in.
    return stage(m,(0,closed),(12,lift1),(24,lift2),(35,sky),(42,sky),
                 (49,high),(55,high),(65,echo(m,actions[3],-25)))


def silver_arc(m,actions):
    def turn(phase,lift,z,c,h,pos,angle,arm,fold,spin):
        p=body(m,c,h,None,arm,(0,fold),cloak=lift*2+8)
        grip(p,'weapon',pos,angle,(-19,25,1))
        fabric(p,lift)
        p.aim('crescent',rot((0,-phase*.22,spin)))
        return rise(p,lift,z,phase)
    back=turn(-163,4,-7,(12,-4,6),(22,-36,8),(-19,24,5),(21,15,69),(-14,7,-4),17,-177)
    glance=turn(-127,6,-6,(3,19,7),(-7,61,-4),(-16,33,12),(18,-34,29),(-21,9,-14),14,-141)
    sweep=turn(-47,8,-2,(-4,28,-6),(-11,46,9),(-4,37,18),(-11,46,7),(-56,14,29),3,-82)
    zenith=turn(13,9,0,(-9,-18,6),(-17,-14,-8),(-13,45,9),(-22,1,14),(-68,-16,32),-19,-26)
    gleam=turn(7,5,0,(3,8,-3),(8,-24,7),(-8,32,16),(-1,12,-7),(-38,9,-21),-27,19)
    still=turn(-7,1,0,(6,3,-1),(4,7,4),(-14,26,12),(7,-11,23),(-3,6,-11),-17,8)
    return stage(m,(0,back),(15,glance),(28,sweep),(38,zenith),(49,gleam),(56,gleam),(68,still))


def sea_god(m,actions):
    # This is the shadow of the serpent, no attack jewel or bite pulses.
    def pose(t,torso,eyes,wrist,blade):
        p=stance(m,torso,eyes,cloak=torso[0]*.78)
        couple(p,'weapon','bracer',vec(*wrist),blade,-4.53,[vec(-20,25,-5),vec(24,22,-4)])
        for i in range(8):
            k=abs(2*i-7)
            f=smooth(k,16+k,t)*(1-smooth(47-k,69-k,t))
            p.joints['orochi_'+str(i)]=(-11+15*f,0,(3.5-i)*3.2*(1-f),0,-13*(1-f),0,f*.83)
            p.joints['jaw_wave_'+str(i)]=((24 if i%2 else 13)*f,0,0)
        return p
    return track(m,pose,
        (0,((26,12,4),(33,4,7),(1,23,20),(68,7,-53))),
        (9,((18,-11,6),(19,-14,2),(-6,26,16),(55,-15,-41))),
        (19,((2,-27,4),(-7,-41,-3),(-11,29,12),(14,-14,26))),
        (29,((-5,-8,2),(-16,8,-7),(-5,35,15),(4,-11,6))),
        (38,((-9,6,-3),(-24,17,-4),(-4,41,12),(-11,11,-14))),
        (50,((2,21,-4),(2,26,-3),(-2,31,16),(34,21,-31))),
        (62,((11,16,2),(4,3,-6),(-1,25,19),(61,11,-28))),
        (69,((8,6,6),(-3,-8,4),(-4,26,17),(39,7,6))))


def kanabo(m,actions):
    def haul(t,c,g,w,a,arm,bend):
        p=body(m,c,g,None,arm,(0,bend))
        return grip(p,'weapon',w,a,(-28,19,0))
    drag=((34,-36,4),(17,-23,8),(-24,16,-5),(77,-66,24),(-38,-13,-6),-34)
    turn=((31,-14,9),(-4,7,8),(-22,18,3),(66,-58,17),(-53,7,-8),-22)
    shoulder=((-6,-3,8),(-7,5,-11),(-17,33,13),(-57,-6,9),(-11,9,14),-39)
    jeer=((4,16,-3),(-21,13,-7),(-14,35,16),(-61,4,-3),(-76,14,36),-23)
    fist=((14,11,3),(11,-1,2),(-17,33,17),(-51,16,6),(-13,6,-32),-57)
    return track(m,haul,(0,drag),(16,turn),(22,turn),(33,shoulder),(44,jeer),
                 (49,fist),(54,jeer),(59,fist),(67,shoulder))


def cliff(m,actions):
    def fly(c,h,x,y,z,angle,w,alt,turn):
        p=body(m,c,h,None,(-26,5,17-alt),(0,-14))
        grip(p,'weapon',(x,y,z),angle,(-24,28,0))
        p.aim('rosary',rot((12+alt,0,-6)))
        for s,side in sides():
            p.joints[side+'_wing']=offset(m,side+'_wing',(.33*w,-s*w,s*w*.42))
            p.joints[side+'_leg']=offset(m,side+'_leg',(alt*(1+s),0,s*alt*.31))
            p.joints[side+'_knee']=offset(m,side+'_knee',alt*(1.9-s))
        return rise(p,alt,-alt*.57,turn)
    return stage(m,
        (0,fly((18,7,5),(28,15,-9),-14,22,12,(38,11,27),-26,22,-51)),
        (14,fly((27,-9,4),(7,12,-4),-21,24,11,(43,-13,36),39,14,-17)),
        (25,fly((-7,8,8),(-6,-18,-3),-16,38,7,(1,0,43),-41,9,21)),
        (32,fly((18,11,-6),(23,11,-7),-13,24,17,(53,13,32),21,1,4)),
        (37,fly((28,2,1),(28,13,4),-7,18,19,(64,11,12),38,0,0)),
        (53,fly((8,-24,3),(3,4,8),-3,32,15,(13,3,-16),-6,0,0)),
        (65,fly((2,-21,6),(-9,7,3),-18,34,8,(12,2,17),11,0,0)))


def pond(m,actions):
    def greet(c,h,r,l,w,bend):
        p=body(m,c,h,r,l,bend,jaw=w)
        p.aim('bowl_water',rot((0,0,0)))
        return p
    listen=greet((22,26,-4),(1,36,-8),(-9,6,-11),(-74,7,24),9,(-16,-28))
    look=greet((15,-18,4),(-6,-32,7),(-46,12,-18),(-11,3,11),17,(-39,-17))
    welcome=greet((-1,1,1),(-7,1,0),(-32,0,-32),(-32,0,32),21,(-9,-9))
    bow=greet((46,-1,0),(13,1,1),(-6,4,3),(-6,-4,-3),0,(-25,-25))
    proud=greet((3,2,6),(-12,2,-7),(-38,7,-11),(-13,7,6),16,(-39,-6))
    return stage(m,(0,listen),(13,look),(23,welcome),(28,welcome),(41,bow),
                 (48,bow),(58,proud),(65,proud))


scenes={'fujin':whirlwind,'raijin':summon_drums,'tsukuyomi':silver_arc,
        'susanoo':sea_god,'oni_chieftain':kanabo,'daitengu':cliff,'kappa_elder':pond}
