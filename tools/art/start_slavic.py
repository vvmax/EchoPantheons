"""Fibre, roots, grain, wind and bronze at the green court."""
import numpy as np
from .contact import grip, stance, body, offset, locate, vec, rot, smooth
from .motion import align
from .arrival import echo, stage, rise, track
from .armory import sides


def silk(m):
    # The whole line scales to the span between the two sockets. A knot at
    # the midpoint makes even a short strand read against white sleeves.
    b=m.bone('omen_silk')
    m.box(b,(0,0,0),(.78,32,.78),'scarlet',style='sash')
    m.box(b,(0,0,0),(1.58,2.1,1.58),'gilt',(0,0,45))
    m.box(b,(0,0,.76),(1.02,1.02,.58),'sun',(0,0,45))


def weave(m,actions):
    def warp(t,c,g,w,angle,b,tilt):
        p=stance(m,c,g)
        grip(p,'weapon',w,angle,(-19,28,2))
        grip(p,'bobbin',b,tilt,(22,26,0))
        def pin(name,h):
            turn,o=p.world(name)
            return o+turn@vec(0,h,0)
        a,b=pin('weapon',4.4),pin('bobbin',2)
        f=smooth(2,9,t)*(1-smooth(57,67,t))
        return locate(p,'omen_silk',(a+b)*.5,align(vec(0,1,0),b-a),np.linalg.norm(b-a)*f/32)
    return track(m,warp,
        (0,((16,21,4),(27,11,-7),(-1,23,19),(31,19,-7),(6,26,14),(14,-11,19))),
        (11,((12,4,-3),(21,-6,7),(-6,26,17),(14,9,13),(9,31,16),(-11,11,-14))),
        (22,((1,-23,6),(3,-19,7),(-19,32,1),(3,-19,31),(6,26,17),(7,0,9))),
        (33,((-9,-11,-6),(-16,1,9),(-16,38,7),(-9,-7,14),(19,21,8),(17,4,-6))),
        (41,((4,13,-4),(11,19,3),(-7,32,16),(2,23,-7),(13,28,11),(3,7,9))),
        (52,((-6,6,6),(-9,6,-3),(-21,27,7),(4,-11,23),(21,29,8),(-9,-4,-23))),
        (59,((-6,6,6),(-9,6,-3),(-21,27,7),(4,-11,23),(21,29,8),(-9,-4,-23))),
        (68,((11,-14,7),(9,3,-7),(-11,28,12),(21,11,-14),(9,28,16),(9,-14,14))))


def warden(m,actions):
    def call(c,h,w,turn,arm,fold,tail,coat):
        p=body(m,c,h,None,arm,(0,fold),cloak=coat,tail_shadow=tail)
        return grip(p,'weapon',w,turn)
    back=call((22,13,6),(31,17,-8),(-15,22,17),(6,4,19),(-26,12,16),-34,(9,-57,8),17)
    sniff=call((8,23,-6),(-17,41,7),(-13,29,15),(21,18,24),(-38,6,-21),-39,(-11,26,0),4)
    heed=call((3,-22,4),(-7,-31,6),(-27,27,-4),(9,-3,24),(-26,14,-4),-27,(17,51,-11),3)
    offer=call((-9,3,-6),(-14,11,7),(-22,34,3),(9,11,27),(-69,-11,34),7,(-1,-51,0),-8)
    lean=call((16,-24,8),(2,-9,-7),(-19,22,7),(12,-4,21),(-82,13,-14),21,(26,-41,0),19)
    return stage(m,(0,rise(back,0,0,-109)),(15,rise(sniff,0,0,-81)),
                 (28,rise(heed,0,0,-19)),(36,echo(m,actions[1],-27)),(49,offer),
                 (55,offer),(66,lean))


def horn(m,actions):
    # Keep the horn in contact with his mouth throughout the breath.
    def sound(t,c,h,free,angle,wind):
        p=body(m,c,h,None,free,(0,-8),cloak=wind)
        r,head=p.world('head')
        mouth=head+r@vec(0,1.97,7.23)
        where=mouth-rot(angle)@vec(2.35,5.42,0)*1.07
        return grip(p,'weapon',where,angle,(-16,29,4))
    call=track(m,sound,
        (17,((-4,11,-4),(-9,-5,4),(-23,14,-9),(-22,73,-9),(9,-4,11))),
        (26,((-8,6,-4),(-21,2,7),(-36,11,2),(-37,81,-13),(41,26,18))),
        (39,((1,9,-7),(-12,7,4),(-57,4,13),(-24,83,-12),(56,-29,-14))),
        (52,((4,8,-3),(-3,4,3),(-19,-11,26),(-19,76,-4),(32,13,-4))))
    fold=body(m,(19,-16,2),(24,7,-6),None,(-11,6,-12),(0,-31),cloak=14)
    grip(fold,'weapon',(-7,26,16),(11,43,-17))
    call.key(0,fold).key(10,actions[1].keys[-18])
    call.key(62,actions[1].keys[-18])
    p=body(m,(-11,-17,-3),(-9,6,6),None,(-49,11,24),(0,-13),cloak=(34,-21,23))
    call.key(69,grip(p,'weapon',(-16,27,6),(-14,33,7)))
    return call


def gift(m,actions):
    def present(c,h,w,turn,shield,face,spin,disk):
        p=stance(m,c,h,cloak=c[0]*.63,halo=(0,0,spin))
        grip(p,'shield',shield,face)
        grip(p,'weapon',w,turn)
        y,a,size=disk
        return locate(p,'omen_wheel',vec(0,y,-13),rot((0,c[1]*.45,a)),size)
    return stage(m,
        (0,present((17,-14,5),(21,6,-8),(-16,21,3),(11,9,13),(4,31,21),(11,7,9),-83,(7,-84,.21))),
        (13,present((13,2,-3),(12,-9,4),(-13,27,14),(4,3,14),(7,33,21),(2,-7,3),-65,(18,-62,.83))),
        (27,present((-4,7,6),(-17,9,-7),(-17,34,9),(3,7,21),(14,41,12),(-34,13,6),-27,(38,-34,1.41))),
        (36,present((-11,5,4),(-23,3,-4),(-19,37,2),(-6,6,23),(9,48,7),(-58,7,12),9,(55,-14,1.23))),
        (45,present((-6,-6,-3),(-13,9,7),(-18,29,4),(-11,3,16),(12,44,12),(-34,24,6),24,(61,19,.93))),
        (57,present((6,-14,7),(4,0,-9),(-21,26,1),(11,6,23),(6,31,24),(2,4,11),19,(45,41,.37))),
        (65,echo(m,actions[1],-23)))


def grove(m):
    from .slavic import sprig
    for s,side in sides():
        b=m.bone('omen_oak_'+side,(s*14,.03,2))
        # One lightning-struck trunk split in two, its bark lit from inside.
        m.link(b,[(s*14,0,2,9,9),(s*18,16,2,7.5,8),(s*17,29,1,6.1,6.2),
                  (s*23,42,1,4,4),(s*24,55,0,.9,.8)],'bark',style='wood',detail=.66)
        m.link(b,[(s*18,29,1,4,4),(s*25,34,4,3.8,3),(s*33,44,4,.9,.9)],'bark',style='wood')
        m.link(b,[(s*16,3,6.1,1.74,1.67),(s*19,15,6.31,1.16,1.64),(s*16,28,4.27,1.42,1.28),
                  (s*23,41,3.54,.99,1.12),(s*23,52,1.28,.19,.27)],'storm')
        for x,z in ((22,9),(11,14),(29,-7)):
            m.beam(b,(s*16,9,2),(s*x,1,z),5.03,4.96,'bark',top=(.31,.61),style='wood',detail=.71)
        sprig(m,b,(s*32,43,4),s,1.48)
        sprig(m,b,(s*23,49,1),-s,1.23)
        sprig(m,b,(s*24,36,3),s,1.63,'moss')


def cleft(m,actions):
    def split(t,slot,key,opening,scale,tilt):
        p=echo(m,actions[slot],key)
        for s,side in sides():
            b='omen_oak_'+side
            locate(p,b,vec(s*(8+opening),1.44+opening*.061,4-opening*.42),
                   rot((0,s*tilt,-s*opening*.54)),scale)
        p.joints['oak']=offset(m,'oak',(9,-12+opening,0,0,0,0,-.83+.83*smooth(11,38,t)))
        return (t,p)
    return stage(m,split(0,4,0,0,.78,11),split(12,4,0,.5,1.02,4),
                 split(19,4,15,6,1.12,-6),split(27,4,-16,13,1.16,-21),
                 split(36,4,-16,19,1,-37),split(46,4,15,23,.71,-46),
                 split(55,4,28,23,.39,-54),split(62,4,28,21,0,-59))


def thicket(m,actions):
    def stir(c,h,r,l,w,elbow):
        p=body(m,c,h,None,l,(0,elbow))
        return grip(p,'weapon',r,w,(-27,19,-3))
    log=stir((29,-4,7),(43,-14,-9),(-19,16,11),(0,-11,13),(-4,7,7),-24)
    grow=stir((24,3,-6),(33,11,21),(-18,23,9),(23,19,31),(-21,3,19),-17)
    call=stir((-7,21,7),(-26,19,7),(-13,39,11),(12,7,23),(-57,12,39),-17)
    watch=stir((11,14,-4),(-7,-29,-11),(-14,29,14),(17,-11,21),(-71,12,27),11)
    offer=stir((21,-17,-6),(9,-4,-4),(-21,23,-7),(9,-12,16),(-69,9,-11),-14)
    return stage(m,(0,rise(log,size=.21)),(9,rise(grow,size=.41)),
                 (23,rise(call,size=1.13)),(31,rise(watch,size=1.04)),
                 (44,echo(m,actions[1],-7)),(51,offer),(58,offer),(68,echo(m,actions[2],-6)))


def reed(m):
    from .slavic import sedge
    for s,side in sides():
        b=m.bone('omen_mill_'+side,(s*9,0,9))
        sedge(m,b,(s*8,.14,9),4)
        sedge(m,b,(s*16,.14,4),3)
        for i in range(-1,3):
            m.box(b,(s*(12+i*4),.64,13-i*4),(8.44,.68,5.6),'ocean',(0,s*(i*23+18),0),style='scale')
            m.box(b,(s*(11+i*4),1.13,13-i*4),(4.33,.46,1.36),'ice',(0,s*(i*23+18),0))


def wheel(m,actions):
    def pull(c,h,arm,elbow,chain,w,tail,span,size):
        p=body(m,c,h,arm,None,(elbow,0),tail=(0,tail,0))
        grip(p,'millstone',chain,w,(24,16,-3))
        for s,side in sides():
            locate(p,'omen_mill_'+side,vec(s*(6+span),.19,7-span*.37),rot((0,s*span,0)),size)
        return p
    return stage(m,
        (0,pull((26,-14,7),(31,19,-6),(-24,7,13),-31,(17,19,14),(-6,27,7),-51,1,1.19)),
        (15,pull((11,6,-4),(-7,-26,4),(-21,-14,-6),-19,(16,24,14),(2,-9,-22),3,3,1.44)),
        (26,pull((-6,21,8),(-14,11,6),(-17,-6,-11),-31,(16,36,9),(-13,12,-29),31,9,1.36)),
        (37,pull((6,-9,-4),(7,24,4),(-56,16,-11),4,(12,31,14),(-9,-12,7),-34,14,1.09)),
        (46,pull((19,-16,-7),(13,7,11),(-27,-9,-33),-13,(16,21,12),(16,24,11),-23,19,.61)),
        (58,pull((7,13,3),(4,-14,-4),(-11,6,-19),-28,(17,22,14),(-6,9,-21),31,21,0)),
        (67,echo(m,actions[1],-11)))


def field(m):
    from .slavic import wheat
    for s,side in sides():
        b=m.bone('omen_rye_'+side,(s*9,0,7))
        for j in range(5):
            wheat(m,b,s*(4+j*4.11),.88,7+(2*j)%5,16+((3*j+2)%5)*3,'flax','gilt',s*(j*6-7))


def noon(m,actions):
    def row(t,c,h,w,tilt,grain,turn,span,lift,yaw):
        p=stance(m,c,h)
        grip(p,'grain',grain,turn,(21,24,0))
        grip(p,'weapon',w,tilt,(-23,23,4))
        for s,side in sides():
            locate(p,'omen_rye_'+side,vec(s*(7+span),.11,9-span*.44),rot((0,s*yaw,0)),lift)
        return (t,p)
    return stage(m,
        row(0,(22,-21,4),(27,-16,7),(-17,19,3),(37,-21,16),(3,24,18),(33,11,6),1,1.17,0),
        row(14,(13,-4,-7),(13,-3,6),(-11,22,16),(51,11,-14),(7,32,16),(9,-3,-9),3,1.31,9),
        row(24,(-6,14,-3),(-7,11,4),(-7,34,11),(23,7,-9),(14,41,11),(-7,4,-17),8,1.22,17),
        row(34,(-11,9,-6),(-16,11,7),(-11,37,11),(11,-6,3),(12,46,8),(-21,4,-8),10,.91,29),
        row(49,(3,6,7),(7,13,-4),(-21,29,8),(6,-14,31),(7,32,18),(9,14,-8),14,.66,44),
        row(60,(11,-7,4),(19,-14,-4),(-14,27,13),(12,6,13),(3,29,16),(17,21,6),16,0,51),
        (68,echo(m,actions[2],-21)))


scenes={'veles':warden,'mokosh':weave,'stribog':horn,'dazhbog':gift,'perun':cleft,
        'leshy':thicket,'vodyanoy':wheel,'poludnitsa':noon}
