"""The green court. Crook strikes, horn, loom and the sun shield."""
from .contact import *

def moves(m):
    return {'veles':herder,'mokosh':weaver,'stribog':blow,'dazhbog':sunrise,
            'perun':oak,'leshy':grove,'vodyanoy':mill,'poludnitsa':harvest}.get(m.id,wild)(m)

def herder(m):
    def lead(pose,look,wrist,direction,hand,tail,bend=0):
        p=body(m,pose,look,None,hand,(0,bend),cloak=pose[0]*.82,tail_shadow=tail)
        return grip(p,'weapon',wrist,direction)
    take=lead((9,3,-2),(14,4,-3),(-16,26,16),(2,-9,21),(-12,-7,7),(-1,-14,0))
    bend=lead((25,19,4),(25,4,-3),(-14,28,16),(4,-4,27),(-42,-4,12),(21,-24,0))
    lift=lead((-7,-21,6),(-16,3,7),(-14,42,-3),(-22,19,11),(-66,2,-5),(-8,-28,5),27)
    strike=lead((24,32,-2),(14,-11,-7),(-7,20.22,23),(-3,4,10),(11,4,39),(19,4,0))
    roots=score(m,30,(-27,take),(-23,bend),(-11,lift),(-4,lift),(0,strike),(4,strike),(9,bend),(15,take),(20,{}))
    start=lead((14,38,5),(21,30,7),(-15,27,17),(14,22,12),(-22,-17,63),(-23,-19,8),31)
    spire=lead((-7,21,-4),(-4,14,-4),(-14,31,11),(44,9,38),(-115,12,16),(2,-19,9),28)
    send=lead((27,-18,6),(21,-12,-4),(-15,24,1),(24,-11,32),(-105,-4,-27),(45,-43,-6),19)
    wave=lead((21,-24,-4),(14,-11,-8),(-22,25,0),(2,-5,24),(-79,13,16),(15,-34,3),17)
    one=score(m,28,(-25,take),(-21,start),(-9,spire),(-5,spire),(0,send),(6,wave),(16,bend),(21,take),(26,{}))
    two=score(m,28,(-25,take),(-21,start),(-9,spire),(-5,spire),(0,send),(6,wave),(20,bend),(30,lift),
              (39,start),(44,strike),(49,send),(54,wave),(63,bend),(68,take),(71,{}))
    call=lead((-9,6,-5),(-24,17,5),(-25,32,1),(3,7,26),(-63,-8,43),(-9,-16,-7),-12)
    herd=score(m,36,(-32,take),(-27,bend),(-18,call),(-13,start),(-5,call),(0,spire),(7,call),(19,{}))
    return {1:roots,2:one,61:two,3:herd,102:slash(m,11,high=.63)}

def weaver(m):
    def warp(c,h,hand,thread,angle=(2,0,9),twist=(4,-9,-9)):
        p=stance(m,c,h)
        grip(p,'bobbin',thread,twist,(22,26,0))
        return grip(p,'weapon',hand,angle,(-19,28,2))
    folded=warp((6,-14,8),(21,-19,-2),(-7,24,14),(0,31,14),(21,16,-24),(9,-14,26))
    crossed=warp((14,2,-3),(22,-3,8),(-1,30,18),(3,24,14),(-17,20,19),(-23,7,-54))
    wide=warp((-7,6,6),(-13,19,-3),(-23,30,1),(19,38,5),(-1,-18,36),(-5,19,-21))
    string=warp((4,19,9),(-4,6,-6),(-16,28,13),(19,35,3),(18,28,39),(14,17,28))
    woven=score(m,32,(-25,folded),(-18,crossed),(-10,wide),(-6,crossed),(0,string),
                (15,wide),(32,string),(53,wide),(80,string),(92,{}))
    up=warp((-6,-6,5),(-23,-4,3),(-9,43,8),(9,27,16),(19,13,-12),(21,-4,3))
    aim=warp((12,23,2),(4,6,-8),(-1,30,26),(15,29,6),(73,4,19),(-11,3,11))
    snap=warp((21,35,1),(14,-6,3),(-1,22,24),(21,25,-2),(111,0,11),(-13,9,-14))
    spindle=score(m,30,(-21,folded),(-16,crossed),(-9,up),(-5,up),(0,aim),(15,aim),
                  (20,snap),(23,snap),(32,folded),(42,{}))
    left=warp((5,34,8),(7,23,-6),(-1,25,19),(21,28,-7),(49,35,-9),(21,-1,-27))
    right=warp((5,-38,-5),(9,-27,4),(-23,27,-4),(1,25,19),(34,-30,18),(39,25,-17))
    grow=warp((21,0,1),(32,4,4),(-14,22,19),(16,22,17),(55,-10,21),(32,18,-22))
    garden=score(m,40,(-31,left),(-23,right),(-13,wide),(-6,crossed),(0,grow),(13,wide),
                 (28,left),(52,right),(72,grow),(83,folded),(92,{}))
    return {1:woven,2:spindle,3:garden,102:score(m,10,(-7,crossed),(-3,string),(0,aim),(3,snap),(9,folded),(17,{}))}

def blow(m):
    # The mouthpiece is the short end at (2.35,5.42,0) in the horn model.
    def sound(posture,look,arm,angle,train,bend=-8):
        p=body(m,posture,look,None,arm,(0,bend),cloak=train)
        r,head=p.world('head')
        mouth=head+r@vec(0,1.97,7.23)
        where=mouth-rot(angle)@vec(2.35,5.42,0)*1.07
        grip(p,'weapon',where,angle,(-16,29,4))
        return p
    near=body(m,(11,-24,-4),(22,-21,-4),None,(-26,12,0),(0,18),cloak=(21,3,12))
    grip(near,'weapon',(-8,26,13),(-17,58,-16))
    ready=sound((-4,11,-4),(-9,-5,4),(-23,14,-9),(-22,73,-9),(9,-4,11))
    gale=sound((2,14,-7),(-16,7,0),(-57,4,13),(-32,83,-12),(41,15,12),14)
    strike=sound((9,13,3),(7,-4,-8),(-25,-14,24),(-19,74,-4),(48,31,-9),18)
    fan=score(m,24,(-18,near),(-11,ready),(-4,gale),(0,strike),(4,strike),(10,near),(21,{}))
    def push(side):
        first=body(m,(3,-27*side,-5*side),(-6,13*side,7*side),None,(-73,2,-17*side),
                   (0,15),cloak=(26,-11*side,21*side))
        last=body(m,(18,12*side,7*side),(7,31*side,-4*side),None,(-48,19,33*side),
                  (0,43),cloak=(44,13*side,-37*side))
        grip(first,'weapon',(-23,35,5),(19,74,-13))
        grip(last,'weapon',(-13,31,17),(-21,37*side,-27))
        return score(m,36,(-24,first),(-14,ready),(-5,gale),(0,last),(16,strike),(36,last),
                     (52,gale),(70,last),(79,last),(89,near),(96,{}))
    high=sound((-9,21,6),(-31,11,6),(-108,-6,-12),(-53,67,-17),(41,2,12),17)
    swirl=score(m,30,(-24,near),(-13,ready),(-9,strike),(-3,high),(0,gale),(19,strike),
                (41,high),(63,ready),(89,gale),(116,high),(122,strike),(132,{}))
    return {1:fan,2:push(1),61:push(-1),3:swirl,102:palm(m,11,1)}

def invocation(take,harvest=False):
    """The lower tip remains above his halo or her raised arm.
    A full disk collapses after each push. The sickle pitches with the cut."""
    key='omen_harvest' if harvest else 'omen_wheel'
    gap=20 if harvest else 18
    for t,joints in take.keys.items():
        p=Pose(take.m,joints)
        hit=max(0,1-min(abs(t-i*gap) for i in range(4 if harvest else 3))/7)
        if harvest:
            size=smooth(-29,-8,t)*(1-smooth(78,93,t))*(1+.14*hit)
            loc=vec(-1.6,76.4-3.1*hit,1.56)
            spin=(-7+hit*21,19*np.sin(t*.092),-17+34*hit)
        else:
            size=smooth(-37,-13,t)*(1-smooth(36,52,t))*(.87+.22*hit)
            loc=vec(2.66,78.43-1.42*hit,-.32+hit*4)
            spin=(12,15*np.sin(t*.083),2.68*t)
        locate(p,key,loc,rot(spin),size)
        joints[key]=p.joints[key]
    return take

def sunrise(m):
    # The face of the sun shield, including its forward normal, sweeps
    # continuously with the ray. The spear rests clear of the shield arm.
    def beam(yaw,high=0):
        c=(3+high*.1,yaw-24,4)
        p=stance(m,c,(3+high,yaw*.84,-5),cloak=(21,yaw*.3,-9))
        r=rot((high,yaw,0))
        grip(p,'shield',vec(3,29,0)+r@vec(0,0,21),(high,yaw,0),(23,19,4))
        return grip(p,'weapon',(-17,28,-1),(-9,2,19),(-25,22,-4))
    def pose(c,h,where,turn,sun,disk):
        p=stance(m,c,h,cloak=c[0]*.85)
        grip(p,'shield',sun,disk)
        return grip(p,'weapon',where,turn)
    rest=pose((-5,18,-6),(-1,4,0),(-15,28,12),(21,4,19),(19,25,11),(-13,21,-4))
    call=pose((-13,-9,6),(-31,11,-4),(-9,43,6),(9,2,21),(13,42,8),(-34,16,3))
    raise_sun=pose((-9,3,-7),(-1,-5,7),(-16,29,12),(7,-11,19),(6,51,2),(-74,8,2))
    down=pose((23,-29,5),(21,6,1),(-14,24,1),(-12,10,9),(3,21,24),(41,1,7))
    sweep=score(m,32,(-23,rest),(-12,beam(53,-12)),(-4,beam(45)),
                *[(i*4,beam(45-6*i)) for i in range(16)],(69,rest),(81,{}))
    hits=[]
    for i in range(3):
        at=i*16;ang=37.8*(1-i)
        hits.extend(((at-11,beam(ang+11,-27)),(at-5,beam(ang-16,-11)),
                     (at,beam(ang)),(at+3,beam(ang,19))))
    discs=score(m,24,(-18,rest),*hits,(41,rest),(53,{}))
    # The first ring breaks at his feet. Each new stroke of the shield
    # sends the blaze farther out, with a higher finish to the last lift.
    brace=pose((-8,8,2),(-14,6,-3),(-20,25,-2),(14,3,-2),(13,42,12),(-19,12,11))
    far=pose((11,-9,-3),(-2,3,-4),(-23,28,-1),(-7,1,16),(7,32,28),(2,7,-4))
    noon=score(m,48,(-37,rest),(-26,call),(-13,raise_sun),(-5,raise_sun),
               (0,down),(5,down),(12,brace),(14,brace),(18,far),(21,far),
               (29,raise_sun),(32,raise_sun),(36,down),(41,down),(52,rest),(63,{}))
    return {1:sweep,2:discs,3:invocation(noon),102:thrust(m,11,high=.62)}

def oak(m):
    def stance_axe(c,h,hand,axe,oak,direction,cloak,turn):
        p=stance(m,c,h,cloak=cloak,oak=turn)
        grip(p,'shield',oak,direction,(26,23,-3))
        return grip(p,'weapon',hand,axe,(-27,31,-1))
    to=stance_axe((3,-26,4),(-13,-3,6),(-22,32,-4),(12,6,29),(6,27,17),(-21,-6,-2),13,-5)
    high=stance_axe((-12,-11,-7),(-21,-8,-4),(-13,49,1),(-18,0,8),
                    (17,26,13),(2,23,9),-8,11)
    blade=stance_axe((8,13,6),(12,-4,2),(-8,38,19),(45,38,52),
                    (22,27,2),(-4,46,19),11,-7)
    line=stance_axe((26,29,4),(24,-6,3),(-3,19,24),(90,-21,90),
                    (18,23,-4),(12,81,31),39,-24)
    flash=stance_axe((11,24,-4),(9,8,-5),(-8,22,22),(90,13,81),
                     (23,28,5),(-1,44,12),28,-6)
    crack=score(m,28,(-21,to),(-13,high),(-5,high),(-2.2,blade),(0,line),
                (5,line),(13,flash),(18,blade),(20,line),(23,line),(29,flash),(40,{}))
    call=stance_axe((-11,3,6),(-34,-9,4),(-18,36,9),(-4,-2,32),
                    (15,35,13),(-21,19,-3),-4,9)
    aim=stance_axe((8,16,-6),(-1,9,3),(-13,47,3),(7,0,16),
                   (14,26,15),(-4,22,13),12,2)
    lock=stance_axe((13,29,7),(9,0,-6),(-5,30,22),(91,4,0),
                    (23,29,4),(-3,51,23),19,-6)
    rod=score(m,56,(-41,call),(-31,aim),(-26,lock),(-22,lock),(-10,high),(-4,aim),
              (0,lock),(9,lock),(16,to),(29,{}))
    offer=stance_axe((-9,-13,2),(-12,11,4),(-23,35,4),(33,16,44),
                     (22,34,8),(-26,27,-26),6,-7)
    roots=stance_axe((29,6,-9),(33,9,3),(-16,17,18),(33,-16,13),
                     (19,17,18),(24,17,-29),31,-28)
    tree=score(m,36,(-28,to),(-16,call),(-7,offer),(-3,offer),(0,roots),(7,roots),
               (15,offer),(28,to),(37,{}))
    return {1:crack,2:rod,3:brace(m,20,40),4:tree,102:slash(m,12,heavy=True)}

def grove(m):
    def branch(c,h,r,l,w,elbow):
        p=body(m,c,h,None,l,(0,elbow))
        return grip(p,'weapon',r,w,(-27,19,-3))
    reach=branch((21,35,4),(21,9,6),(-13,23,22),(-35,14,42),(21,3,28),12)
    high=branch((3,-12,-6),(-18,4,11),(-18,43,7),(-23,-4,15),(-4,21,17),-41)
    roots=branch((33,11,7),(21,-12,-5),(-19,12.4,17),(-39,12,-2),(0,8,2),18)
    grow=score(m,26,(-15,high),(-7,high),(0,roots),(6,roots),(13,reach),(22,{}))
    left=branch((25,31,-8),(1,23,11),(-14,28,19),(-29,21,26),(12,12,21),11)
    right=branch((18,-36,7),(6,-39,19),(-23,28,-5),(-24,17,8),(-11,7,23),-14)
    still=branch((1,2,-9),(-14,-3,-9),(-26,36,3),(-49,-14,29),(-10,-5,18),32)
    swap=score(m,30,(-23,left),(-16,right),(-6,still),(3,still),(9,left),(16,{}))
    call=branch((24,-28,5),(-16,1,1),(-25,21,-4),(-92,-17,-5),(9,13,27),-26)
    summon=score(m,36,(-24,reach),(-15,call),(-10,right),(-5,call),
                 (0,still),(5,still),(17,{}))
    staff=slash(m,11,high=.55,heavy=True)
    staff.key(6,branch((14,27,-4),(6,-13,4),(-4,28,24),(34,21,5),(83,17,-3),6))
    return {1:grow,2:swap,3:summon,101:thorn(m),102:staff}

def thorn(m):
    def cast(c,h,arm,rod,thorn,angle):
        p=stance(m,c,h)
        grip(p,'weapon',arm,rod,(-22,21,-4))
        return grip(p,'thorn',thorn,angle,(25,18,6))
    load=cast((6,16,-14),(9,17,11),(-21,16,5),(11,19,23),(24,38,7),(-159,16,9))
    pull=cast((9,-6,-2),(4,7,9),(-21,18,9),(16,19,9),(17,42,13),(-124,19,-7))
    sling=cast((17,-14,-4),(6,-3,-9),(-20,17,7),(8,11,26),(4,28.6,.85*52/3),(-90,0,0))
    reach=cast((32,-27,3),(16,-4,7),(-17,17,-4),(12,18,9),(-6,23,26),(-49,-9,-18))
    return score(m,12,(-9,load),(-4,pull),(0,sling),(3,reach),(13,{}))

def mill(m):
    def pole(c,h,arm,bend,grasp,weight):
        p=body(m,c,h,arm,None,(bend,0))
        return grip(p,'millstone',grasp,weight,(24,16,-3))
    rear=pole((3,-23,8),(-9,3,6),(-19,3,-15),-11,(16,23,12),(-6,-19,-7))
    take=pole((24,23,-6),(11,2,-3),(-95,3,23),26,(21,23,-2),(-11,-9,-26))
    heave=pole((-6,37,8),(-14,13,9),(-73,-9,-13),-41,(18,24,-3),(-12,-19,-31))
    link=score(m,28,(-21,heave),(-11,rear),(-4,rear),(0,take),(4,take),(8,heave),(18,{}))
    deep=pole((22,-7,11),(26,4,0),(12,14,9),-37,(21,21,11),(-18,17,-23))
    air=pole((-9,6,-7),(-24,17,8),(-94,17,16),16,(22,35,3),(-24,11,-37))
    cough=pole((14,-8,0),(6,2,-2),(-63,8,-17),-23,(16,27,9),(34,21,-9))
    bubbles=score(m,30,(-21,deep),(-9,air),(-6,air),(0,cough),(8,air),(17,cough),(22,deep),(29,{}))
    crest=pole((6,4,-3),(-4,1,-6),(-118,3,15),17,(13,36,9),(-149,-14,3))
    breakwater=pole((23,-22,4),(24,-11,0),(-48,13,-13),23,(7,24,22),(-89,0,-13))
    basin=pole((22,-38,3),(17,-3,4),(-19,-8,-19),11,(6,17,18),(-33,-9,-9))
    wave=score(m,32,(-25,deep),(-16,air),(-7,crest),(-3,crest),(0,breakwater),(4,basin),
               (16,deep),(24,{}))
    return {1:link,2:bubbles,3:wave,102:score(m,11,(-6,rear),(-3,deep),(0,take),(4,take),(9,rear),(14,{}))}

def harvest(m):
    def cut(c,h,b,a,l,d):
        p=stance(m,c,h)
        grip(p,'grain',l,d,(21,24,0))
        return grip(p,'weapon',b,a,(-23,23,4))
    nod=cut((16,-28,3),(27,-4,11),(-18,26,-2),(3,11,27),(2,26,16),(16,23,-22))
    sow=cut((4,-19,9),(-9,-7,-9),(-17,35,5),(-11,9,16),(14,41,12),(21,3,7))
    wind=cut((23,-39,-9),(13,-23,6),(-17,29,-5),(11,5,21),(2,31,24),(96,9,-2))
    dust=score(m,30,(-21,nod),(-12,sow),(-6,sow),(0,wind),(6,wind),(13,nod),(26,{}))
    sun=cut((-9,-3,-7),(-38,-6,9),(-13,45,2),(4,2,14),(12,43,3),(4,13,-22))
    stop=cut((7,4,1),(3,-6,-7),(-19,41,4),(9,0,36),(17,42,6),(16,11,-22))
    # Alternate the sickle and the ears of rye on each crossing.
    noon=score(m,40,(-29,nod),(-17,sow),(-8,sun),(0,stop),(9,sun),(17,sow),(20,wind),
               (24,wind),(33,sun),(40,stop),(49,sun),(57,sow),(60,wind),(65,wind),
               (73,sun),(80,stop),(86,sow),(93,nod),(107,{}))
    return {1:slash(m,20,high=.51),2:dust,3:invocation(noon,True),102:slash(m,10,high=.44)}

def wild(m):
    if m.id=='forest_lesser':
        return {1:dip(m,20,(-13,dict(chest=-19,head=-17,right_arm=16,left_arm=21,herd=7,bull=22)),
                      (-6,dict(chest=21,head=-21,right_arm=-49,left_arm=-47,herd=-8,bull=-16)),
                      (0,dict(chest=39,head=-11,right_arm=-121,left_arm=-129,herd=16,bull=31)),
                      (4,dict(chest=29,head=-12,right_arm=-119,left_arm=-128,herd=-9,bull=-32)),
                      (15,{}))}
    if m.id=='kikimora':
        return {1:beats(m,20,(-14,(6,23,-7),(-14,9,-9),(32,13,-24),(13,-7,26)),
                        (-5,(-5,9,6),(-27,-2,7),(-21,3,7),(-14,3,-9)),
                        (0,(41,2,2),(16,1,1),(21,-6,-21),(32,3,9)),
                        (3,(47,13,-3),(22,9,-4),(18,-4,-16),(16,-10,11)),
                        (11,(18,-14,9),(-11,7,-6),(-14,6,9),(-23,6,-12)),(16,))}
    if m.id=='upyr':
        def p(c,h,r,l,w):return body(m,c,h,r,l,(16,13),jaw=w)
        load=body(m,(39,-23,9),(7,4,-9),(22,5,-11),(23,-1,28),(16,-23),jaw=7)
        ready=p((28,2,0),(2,-3,-5),(19,7,-46),(-16,4,36),12)
        open_hand=p((6,17,-8),(-21,-9,4),(-91,17,-13),(-91,8,7),35)
        claws=p((37,7,4),(-12,-3,-6),(-97,10,13),(-97,-3,-21),52)
        bite=p((48,-9,-4),(19,7,0),(-89,19,27),(-88,-6,-27),4)
        land=p((18,23,-4),(9,-14,4),(-55,13,-11),(-66,16,-7),12)
        rise=body(m,(23,12,-2),(7,-11,2),(-7,7,-13),(-21,3,7),(-21,-37),jaw=3)
        return {1:score(m,18,(-9,load),(-5,load),(-3,ready),(0,open_hand),(7,claws),(10,claws),
                        (12,bite),(15,bite),(18,land),(22,rise),(27,{}))}
    if m.id=='nav_shadow':
        return {1:beats(m,24,(-15,(4,24,4),(31,-6,-11),(-12,23,12),(-41,13,-15)),
                        (-6,(-11,-4,-8),(-17,3,7),(-67,15,-42),(-93,-4,38),(11,13)),
                        (0,(26,12,-2),(14,1,4),(-55,15,7),(-94,-3,-11),(42,41)),
                        (4,(19,32,-6),(11,-8,-3),(-33,4,-8),(-79,13,16),(21,23)),(17,))}
    if m.id=='polevik':return {1:palm(m,20,1,high=.42)}
    return {}
