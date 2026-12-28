"""Wind and thunder, the court of light, the sea and the river spirits."""
from .contact import *
from .taiko import drumroll

def moves(m):
    if m.id=='raijin':return drumroll(m)
    if m.id=='fujin':return winds(m)
    if m.id=='tsukuyomi':return moon(m)
    if m.id=='susanoo':return sea(m)
    return {'amaterasu':sunlight,'oni_chieftain':fort,'daitengu':mountain,
            'karasu_tengu':mountain,'kappa_elder':pool,'kappa_scout':pool}.get(m.id,spirits)(m)

def hold_sack(m,c,h,bag):
    p=stance(m,c,h)
    p.joints['bag']=bag
    joint,origin=p.world('bag')
    for side in ('left','right'):
        knot=side+'_knot'
        goal=origin+joint@(p.pivot(knot)-p.pivot('bag'))*bag[-1]
        # Start the IK elbow near the raised rest arm.
        pole=p.world(side+'_elbow')[1]
        p.arm(side+'_handle',goal,pole,near=True)
    return p

def winds(m):
    def carry(c,h,bag):return hold_sack(m,c,h,bag)
    inflate=carry((-4,11,-5),(-23,6,9),(-9,0,1,0,1,-5,1.14))
    billow=carry((-9,-17,6),(-16,3,7),(-11,-1,3,-.51,1,-7.2,1.195))
    bend=carry((22,3,-4),(14,2,-7),(18,1,0,0,-1,1,.91))
    empty=carry((34,4,1),(24,-3,6),(26,3,-3,-1,-1,3,.78))
    ready=carry((13,-29,-9),(-2,-18,6),(0,-5,-6,2,-3,-1,1))
    first=carry((16,21,6),(9,14,-4),(-4,7,3,-3,0,-3,1.03))
    step=carry((-14,3,-9),(-26,-6,7),(-26,-1,-4,1,-1,-6,1.12))
    four=score(m,26,(-19,ready),(-12,inflate),(-5,billow),(-2,bend),
               (0,empty),(5,empty),(9,bend),(18,{}))
    inhale=score(m,30,(-21,bend),(-13,empty),(-4,bend),(0,ready),
                 (16,first),(28,inflate),(36,billow),(40,empty),(45,empty),(53,bend),(64,{}))
    springs=score(m,32,(-25,first),(-15,ready),(-7,bend),(0,step),(6,inflate),
                  (10,empty),(14,bend),(23,{}))
    actions={1:four,2:inhale,3:springs,102:score(m,10,(-7,ready),(-4,inflate),(0,empty),(4,bend),(11,{}))}
    # Evaluate the constraint through the whole swing. Just interpolating
    # the elbows at the extremes leaves the knots behind on the release.
    for slot,action in list(actions.items()):
        names,times,data=action.arrays()
        dense=Take(m,action.lead,linear=True)
        for i in range(len(times)-1):
            a,b=times[i:i+2]
            count=int(max(2,(b-a)*2))
            for tick in np.linspace(a,b,count,endpoint=False):
                amount=smooth(a,b,tick)
                sample=dict(zip(names,(1-amount)*data[i]+amount*data[i+1]))
                dense.key(tick,carry(sample['chest'][:3],(0,0,0),sample['bag']))
                dense.keys[tick]['head']=sample['head']
        dense.key(times[-1],{})
        actions[slot]=dense
    return actions

def fabric(p,wind=0):
    # The heavy hems fall back under gravity as the sleeves lift.
    for sign,side in ((1,'left'),(-1,'right')):
        p.aim(side+'_furisode',rot((11+wind,6*sign,6*sign)))
    return p

def moon(m):
    def spell(c,h,where,turn,f,bend,train=4):
        p=body(m,c,h,None,f,(0,bend),cloak=c[0]*.91,crescent=(0,0,c[1]*.67))
        grip(p,'weapon',where,turn,(-21,25,-2))
        return fabric(p,train)
    near=spell((9,-21,6),(9,-18,4),(-7,24,13),(-9,33,23),(-23,9,-14),-14)
    draw=spell((-5,-31,9),(-9,5,6),(-16,31,2),(27,-14,41),(-7,24,9),-6,9)
    present=spell((13,29,4),(1,4,0),(-2,22,22),(1,3,-14),(-41,-3,-9),17,21)
    edge=spell((21,41,-5),(9,17,7),(4,26,23),(15,21,-67),(3,7,9),18,33)
    blade=score(m,26,(-19,near),(-13,draw),(-6,draw),(0,present),(4,edge),(11,present),(21,near),(32,{}))
    left=spell((-7,27,6),(-2,24,9),(-4,28,21),(11,31,-12),(-61,9,23),-13)
    right=spell((6,-31,-4),(14,-19,-7),(-22,26,-6),(15,23,-14),(-48,16,6),-9)
    high=spell((-7,14,7),(-24,4,0),(-8,41,11),(0,-12,6),(-66,9,19),-27)
    ring=score(m,32,(-23,near),(-14,high),(-6,near),(0,left),(12,near),(20,right),
               (27,right),(35,high),(40,near),(52,{}))
    triple=score(m,32,(-23,near),(-14,high),(-6,near),(0,left),(12,near),(20,right),
                 (30,high),(36,high),(40,present),(48,edge),(59,near),(72,{}))
    close=spell((16,-9,-3),(18,1,1),(-16,23,14),(33,14,24),(-17,4,-21),-39)
    dusk=score(m,40,(-31,right),(-19,left),(-11,high),(-4,high),(0,close),
               (17,left),(40,close),(56,right),(76,close),(88,{}))
    return {1:blade,2:ring,61:triple,3:dusk,102:score(m,12,(-6,near),(-3,draw),(0,edge),(6,near),(14,{}))}

def sea(m):
    def both(body,eyes,hand,blade):
        p=stance(m,body,eyes,cloak=body[0]*.83)
        return couple(p,'weapon','bracer',np.array(hand),blade,-4.53,[vec(-20,25,-5),vec(24,22,-4)])
    ready=((5,-12,4),(-3,9,-6),(-3,27,16),(24,-3,21))
    high=((-12,-9,4),(-13,11,6),(-4,44,7),(-19,-8,8))
    arc=((8,4,0),(7,2,4),(-3,35,18),(43,0,9))
    down=((24,11,0),(16,-4,4),(-1,20,20),(128,0,0))
    follow=((13,19,-7),(6,6,-3),(3,26,16),(93,13,-13))
    tide=sequence(m,26,[(-20,ready),(-10,high),(-5,high),(-2,arc),(0,down),
                  (4,down),(10,follow),(19,ready),(27,None)],both,3)
    def command(index,t):
        look=21-6*index
        c=(3+13*t,look,6-t*5)
        p=body(m,c,(4*t,look*1.1,-7),None,(-42-35*t,14,-4-7*t),(0,8*t),cloak=9+19*t)
        return grip(p,'weapon',(-7+1.48*index,37-9*t,14+9*t),(41+52*t,look,-7))
    def heads(phase):
        timing=[(-36,both(*ready)),(-25,both(*high)),(-17,both(*high))]
        for i in range(8):
            k=i if i<4 or phase==1 else 11-i
            t=i*14+(20 if phase==2 and i>=4 else 0)
            if phase==2 and i==4:
                timing.extend([(52,both(*ready)),(61,both(*high))])
            timing.extend([(t-10,command(k,0)),(t-4,command(k,0)),(t,command(k,1)),(t+2,command(k,1))])
        timing.extend([(t+11,both(*ready)),(t+21,{})])
        return score(m,48,*timing)
    return {1:tide,2:slash(m,24,hits=2,interval=16,high=.53),3:heads(1),61:heads(2),
            102:slash(m,10,high=.57)}

def sunlight(m):
    def beam(c,h,left,mirror,right,ribbon,shade):
        p=stance(m,c,h,cloak=c[0]*.78,magatama=(-shade*.21,c[1]*.19,c[2]))
        grip(p,'shield',left,mirror,(23,27,-1))
        grip(p,'sun_thread',right,ribbon,(-23,27,0))
        return fabric(p,shade)
    heart=beam((6,-14,6),(16,4,-3),(7,26,15),(-13,6,6),(-6,31,17),(-17,5,7),-4)
    raise_sun=beam((-6,-6,-3),(-16,3,7),(9,45,9),(-41,11,3),(-9,37,8),(-7,1,-17),7)
    west=beam((4,-32,7),(2,-19,4),(-1,34,19),(-14,-36,23),(-23,23,-7),(3,-9,11),19)
    east=beam((2,33,-7),(4,36,3),(18,26,-3),(-9,56,-17),(-3,34,21),(-16,12,-7),9)
    open_sky=beam((-9,3,5),(-22,8,-9),(21,38,4),(-19,16,19),(-19,42,7),(-11,3,18),13)
    horizon=beam((1,5,6),(-4,-7,-9),(21,30,7),(3,15,37),(-22,29,9),(16,27,18),3)
    present=beam((9,-21,6),(-1,1,7),(1,29,23),(3,0,-12),(-16,31,5),(-3,6,11),14)
    seal=beam((17,-14,-8),(6,-3,-5),(3,28,21),(3,2,14),(-6,37,14),(-16,-11,6),3)
    dark=beam((18,8,-4),(33,8,-3),(11,24,18),(42,3,6),(-11,21,19),(31,16,12),2)
    rays=score(m,32,(-23,heart),(-13,open_sky),(-6,raise_sun),(0,horizon),(20,west),
               (30,horizon),(41,east),(59,horizon),(71,heart),(84,{}))
    orbit=score(m,30,(-23,west),(-16,east),(-8,heart),(0,west),(18,open_sky),
                (36,east),(50,horizon),(60,west),(72,heart),(83,{}))
    mirror=score(m,40,(-31,heart),(-17,raise_sun),(-6,seal),(0,present),(38,seal),(74,present),
                 (101,seal),(143,present),(159,seal),(170,heart),(182,{}))
    eclipse=score(m,40,(-33,horizon),(-21,open_sky),(-10,raise_sun),(0,dark),(17,heart),
                  (37,dark),(57,heart),(76,dark),(92,{}))
    return {1:rays,2:orbit,3:mirror,4:eclipse,102:score(m,12,(-7,heart),(-4,open_sky),(0,east),(5,east),(14,{}))}

def fort(m):
    def swing(c,h,where,turn,side,bend):
        p=body(m,c,h,None,side,(0,bend))
        return grip(p,'weapon',where,turn,(-25,29,-1))
    start=swing((28,-21,4),(2,9,3),(-24,17,1),(24,-11,37),(-46,7,9),-12)
    high=swing((-8,4,8),(-21,-7,7),(-13,44,7),(-31,7,12),(-87,13,-13),7)
    middle=swing((4,11,-7),(36,-7,7),(-4,41,12),(35,3,1),(-68,21,-4),17)
    smash=swing((34,21,5),(21,8,-6),(-4,19,23),(116,7,9),(12,-4,34),13)
    up=swing((13,27,3),(17,3,-7),(-9,21,18),(76,1,4),(-17,26,-7),-19)
    jump=score(m,30,(-21,start),(-7,start),(0,high),(6,middle),(10,middle),(12,smash),
               (16,smash),(24,up),(36,{}))
    rush=swing((41,-41,6),(4,-11,13),(-24,23,-8),(-61,24,3),(-37,14,9),9)
    charge=score(m,26,(-19,up),(-13,start),(-6,rush),(13,rush),(18,start),(29,{}))
    ready=swing((-5,-31,-2),(-7,1,7),(-21,32,1),(24,-11,32),(-66,19,4),-27)
    sweep=swing((11,-9,-8),(3,5,7),(-21,31,17),(73,-42,14),(-17,11,25),-18)
    strike=swing((21,21,2),(4,7,-9),(-1,26,27),(97,3,-3),(17,5,34),4)
    far=swing((16,42,3),(7,18,-7),(4,27,19),(94,34,-8),(18,6,9),-8)
    recover=swing((4,26,-4),(6,9,-3),(-7,25,11),(64,22,-7),(-19,18,-7),-13)
    wide=score(m,28,(-21,start),(-13,ready),(-6,ready),(-2,sweep),
               (0,strike),(3,far),(8,far),(13,recover),(21,{}))
    knock=score(m,12,(-7,ready),(-4,sweep),(0,strike),(4,up),(13,{}))
    return {1:wide,2:jump,3:charge,102:knock}

def mountain(m):
    bird=m.id=='karasu_tengu'
    def swish(c,h,wrist,fan,l,bend,wing):
        p=body(m,c,h,None,l,(0,bend))
        if bird:p.joints['jaw']=offset(m,'jaw',bend*.87)
        else:
            p.aim('rosary',rot((c[0]*.64,c[1]*.65,-9)))
            for s,side in ((1,'left'),(-1,'right')):
                p.joints[side+'_wing']=offset(m,side+'_wing',(wing*.31,-s*wing,s*wing*.52))
        return grip(p,'weapon',wrist,fan,(-24,29,3))
    hang=swish((-11,-16,9),(-18,6,0),(-19,31,6),(9,17,22),(-24,16,13),-14,-19)
    point=swish((23,17,3),(3,7,8),(-3,27,23),(92,3,8),(-2,-11,-7),3,29)
    flight=swish((41,4,-8),(4,-9,11),(-3,26,27),(104,3,9),(5,11,28),16,56)
    flare=swish((-2,26,-6),(-8,-9,4),(-11,31,17),(39,19,21),(-27,-9,38),19,-32)
    dash=score(m,20 if bird else 26,(-15,hang),(-6,point),(0,flight),(10 if bird else 14,flight),
               (16 if bird else 21,flare),(27 if bird else 34,{}))
    if bird:return {1:dash}
    fan=swish((-9,-34,6),(-11,-17,-4),(-16,41,5),(-6,-7,2),(-25,19,9),-13,-15)
    cut=swish((24,36,-8),(14,8,-9),(-1,22,22),(49,26,-38),(13,9,6),9,23)
    open_hand=swish((6,-11,-9),(-13,12,-5),(-24,31,-1),(7,13,39),(-84,7,24),17,-3)
    blast=score(m,22,(-16,hang),(-9,fan),(-5,fan),(0,cut),(5,point),(12,hang),(23,{}))
    ledge=score(m,30,(-20,hang),(-9,fan),(-4,flare),(0,open_hand),(13,open_hand),(16,fan),
                (20,cut),(25,cut),(32,hang),(42,{}))
    return {1:blast,2:dash,3:ledge,102:score(m,10,(-7,hang),(-3,fan),(0,cut),(4,point),(13,{}))}

def pool(m):
    def head(c,h,r,l,w,bend):
        p=body(m,c,h,r,l,bend)
        if 'jaw' in m.bones:p.joints['jaw']=offset(m,'jaw',w)
        p.aim('bowl_water',np.eye(3))
        return p
    crouch=head((21,-24,8),(3,3,4),(21,9,-18),(-34,17,-4),-4,(-12,23))
    thrust=head((37,27,-4),(14,7,-4),(-94,17,4),(31,11,11),21,(27,-3))
    sweep=head((22,51,7),(6,13,6),(-61,12,24),(12,14,7),9,(21,3))
    cut=score(m,20,(-11,crouch),(-4,crouch),(0,thrust),(3,sweep),(14,{}))
    if m.id=='kappa_scout':return {1:cut}
    inhale=head((-7,13,-3),(-13,1,6),(-24,9,-17),(-11,17,9),23,(-18,-31))
    spit=head((31,0,3),(9,1,2),(22,-12,-29),(27,7,37),31,(13,7))
    chase=head((42,2,1),(3,-7,0),(-77,7,-11),(-83,-12,9),21,(21,31))
    return {1:cut,2:score(m,24,(-16,crouch),(-7,inhale),(-4,inhale),(0,spit),(3,spit),(13,{})),
            3:score(m,24,(-18,inhale),(-11,crouch),(-4,chase),(10,chase),(16,spit),(24,{})),
            102:score(m,11,(-6,crouch),(0,thrust),(4,thrust),(10,{}))}

def spirits(m):
    if m.id=='karakasa_obake':
        # The twelve ribs still fold together at takeoff. The eye and
        # tongue are children of the front panel and go with it.
        return {1:dip(m,20,(-13,dict(head=-11,chest=4,tongue=12)),(-6,dict(head=6,chest=11,tongue=23)),
                      (0,dict(head=-11,chest=-18,tongue=-16)),(6,dict(head=9,chest=23,tongue=-34)),
                      (12,dict(head=16,chest=25,tongue=-34)),(15,dict(head=-16,chest=17,tongue=21)),(24,{}))}
    if m.id=='yuki_onna':
        fold=fabric(body(m,(9,-14,9),(16,-3,11),(-23,17,31),(-12,-19,-27),(-14,-7)))
        ice=fabric(body(m,(-11,9,6),(-16,4,-7),(-76,14,-42),(-72,-8,38),(11,4)),21)
        sweep=fabric(body(m,(14,9,-4),(4,-4,3),(-78,-6,9),(-57,12,-8),(23,19)),13)
        drift=fabric(body(m,(7,-33,3),(7,-11,6),(-41,13,-16),(-34,13,-13),(7,21)),4)
        return {1:score(m,28,(-21,fold),(-10,ice),(-6,ice),(0,sweep),(5,sweep),(14,drift),(25,{}))}
    if m.id=='hitodama':
        return {1:dip(m,24,(-16,dict(chest=(-31,-11,9),tail=32)),(-8,dict(chest=(-23,31,9),tail=(9,-24,18))),
                      (-4,dict(chest=(-31,11,-11),tail=24)),(0,dict(chest=(39,3,7),tail=-33)),
                      (5,dict(chest=(13,-31,3),tail=-47)),(16,{}))}
    return {}
