"""Olympus. Gestures are timed from the actual impacts, including the
formation's three thrusts and the fissure immediately following the tide."""
from .contact import *

def moves(m):
    return {'ares':warlord,'athena':aegis,'poseidon':earthshaker,'hades':underworld,
            'zeus':sky,'medusa':gorgon,'minotaur':bull,'cyclops_smith':smith}.get(m.id,locals_)(m)

def martial(m,c,h,spear,angle,shield,guard,wind):
    p=stance(m,c,h,cloak=wind)
    if 'owl' in m.bones:p.aim('owl',rot((4,-c[1]*.6-7,-3)))
    grip(p,'weapon',spear,angle,(-19,22,-3))
    return grip(p,'shield',shield,guard,(21,23,-3))

def warlord(m):
    def spear(*args):return martial(m,*args)
    low=spear((21,-32,-4),(9,2,4),(-16,21,-4),(104,11,-4),(4,29,21),(-9,6,6),17)
    lead=spear((14,-26,6),(3,7,-4),(-17,31,-6),(83,6,3),(6,26,19),(5,11,-7),9)
    high=spear((-3,-18,3),(-7,1,6),(-16,33,1),(24,-11,9),(8,34,13),(-4,14,9),-4)
    point=spear((11,24,1),(3,1,4),(-6,31,24),(96,9,4),(22,26,4),(11,43,-17),19)
    knee=spear((24,26,3),(11,4,6),(-6,22,24),(106,4,1),(21,33,4),(-13,37,9),29)
    over=spear((6,-11,3),(3,7,9),(-14,43,-1),(76,1,3),(11,22,16),(4,17,-3),19)
    finish=spear((17,36,-4),(14,3,-7),(-1,34,27),(113,0,1),(23,31,-4),(2,51,13),27)
    combo=score(m,22,(-16,high),(-9,lead),(-5,lead),(0,point),(3,point),(9,low),
                (11,low),(14,knee),(17,knee),(23,over),(25,over),(28,finish),(32,finish),(38,lead),(43,high),(51,{}))
    screen=spear((21,-21,6),(-7,2,6),(-17,28,-6),(33,-6,9),(1,29,21),(4,2,1),16)
    run=spear((34,-36,4),(9,-14,6),(-18,24,-11),(-56,2,19),(-1,28,26),(6,2,-3),53)
    stop=spear((16,-19,-6),(-4,-6,-2),(-17,29,-1),(-9,3,7),(4,26,22),(-13,3,9),31)
    dash=score(m,28,(-21,high),(-13,screen),(-5,stop),(0,run),(12,run),(19,stop),(25,screen),(35,{}))
    def order(group):
        beats=[(-27,screen),(-14,high),(-8,over),(0,finish),(11,high),(29,screen)]
        for t in ((48,72,96,128) if group else (48,72,96)):
            beats.extend([(t-10,over if t==128 else high),(t-5,lead),(t,point if t<128 else finish),(t+5,point)])
        beats.extend([(t+15,screen),(t+27,{})])
        return score(m,36,*beats)
    return {1:combo,2:dash,3:order(False),61:order(True),102:score(m,10,(-7,high),(-4,lead),(0,knee),(4,knee),(10,high),(16,{}))}

def aegis(m):
    def spear(*args):return martial(m,*args)
    glance=spear((6,16,3),(-4,-13,4),(-8,27,17),(14,3,6),(16,28,9),(7,32,14),4)
    point=spear((11,-21,7),(-3,4,6),(-17,29,1),(7,-4,23),(2,29,21),(-4,1,-1),11)
    steady=spear((11,-14,-2),(-7,1,4),(-18,24,4),(3,-14,21),(0,31,19),(1,0,0),17)
    rest=spear((1,-9,4),(14,4,5),(-13,22,6),(7,0,0),(7,24,14),(1,6,13),6)
    salute=spear((-4,-7,-4),(-9,17,3),(-17,41,6),(0,3,-7),(17,34,7),(-11,21,6),14)
    block=spear((9,-21,3),(1,-6,6),(-12,23,1),(4,-4,9),(1,27,23),(9,6,7),19)
    wall=score(m,30,(-23,glance),(-13,salute),(-5,salute),(0,block),(6,block),
               (21,glance),(39,point),(61,rest),(74,block),(91,{}))
    draw=spear((4,-26,-4),(-6,2,1),(-14,32,-3),(79,2,3),(4,26,17),(4,11,7),6)
    drive=spear((19,27,2),(4,3,4),(-3,29,23),(97,4,3),(22,28,4),(-4,43,17),21)
    line=score(m,24,(-18,rest),(-14,draw),(-4,draw),(0,drive),(5,drive),(14,glance),(22,{}))
    stone=score(m,36,(-27,rest),(-18,glance),(-9,point),(0,steady),(19,point),
                (36,steady),(54,point),(60,block),(71,rest),(82,{}))
    return {1:wall,2:line,3:stone,102:score(m,11,(-6,draw),(-3,draw),(0,drive),(4,drive),(12,{}))}

def earthshaker(m):
    def tide(c,h,right,point,left,bend):
        p=body(m,c,h,None,left,(0,bend))
        return grip(p,'weapon',right,point,(-21,29,-4))
    rear=tide((-9,-27,4),(-6,3,-7),(-17,36,-1),(-4,-13,7),(-36,11,18),-19)
    crest=tide((-9,3,-7),(-14,4,-7),(-14,44,7),(-9,9,13),(-67,14,9),-31)
    cast=tide((9,18,-4),(-6,-3,-9),(-3,40,16),(48,0,0),(-11,1,7),11)
    hand=tide((24,27,1),(9,7,4),(-3,24,27),(121,2,3),(24,9,4),17)
    rise=tide((14,-26,-7),(11,-21,-4),(-19,24,4),(13,14,21),(-56,6,-23),-14)
    whirl=tide((11,13,6),(11,17,7),(-8,31,21),(49,26,-13),(-41,13,11),-13)
    close=tide((7,-7,4),(7,2,-9),(-12,26,13),(31,16,7),(-17,9,-14),-6)
    wave=score(m,32,(-24,close),(-13,rear),(-6,crest),(-3,cast),(0,hand),(8,hand),(19,close),(32,{}))
    currents=score(m,36,(-29,close),(-19,rise),(-9,whirl),(0,rise),(13,whirl),(26,rise),
                   (39,whirl),(50,crest),(55,cast),(60,hand),(67,close),(79,{}))
    throw=score(m,28,(-24,close),(-19,rear),(-16,crest),(-14,cast),(-9,hand),
                (-4,rise),(4,rise),(12,whirl),(16,cast),(20,crest),(27,close),(36,{}))
    return {1:wave,2:currents,3:throw,102:score(m,10,(-7,close),(-4,whirl),(0,hand),(3,hand),(9,whirl),(17,{}))}

def underworld(m):
    def bident(c,h,wrist,fork,left,bend,cloak):
        p=body(m,c,h,None,left,(0,bend),cloak=cloak)
        return grip(p,'weapon',wrist,fork,(-21,29,-5))
    crown=bident((6,11,0),(19,7,9),(-11,24,14),(3,4,0),(-48,13,-21),-64,11)
    retreat=bident((-6,-33,1),(-7,1,7),(-21,31,-1),(76,1,1),(-69,17,6),-21,23)
    shade=bident((16,-29,-6),(4,-4,-1),(-16,29,1),(102,14,9),(-17,11,-9),-6,43)
    rise=bident((7,-21,6),(-16,-11,6),(-17,42,1),(3,-6,9),(-86,4,6),21,19)
    seal=bident((13,11,-3),(8,7,-4),(-8,22,17),(7,6,-3),(-33,-9,16),-34,16)
    strike=bident((18,27,6),(7,2,6),(-3,27,24),(96,9,1),(31,17,4),17,21)
    # The last twenty ticks run from the final locked heading, even when
    # a player reveals the trail by restoring a lamp.
    veil=score(m,28,(-21,seal),(-14,crown),(-8,crown),(0,shade),(14,retreat),(33,shade),
               (40,retreat),(49,shade),(56,retreat),(60,strike),(65,strike),(76,seal),(87,{}))
    from_left=bident((7,-19,7),(6,-34,3),(-19,24,4),(1,3,7),(-71,-6,27),-11,4)
    from_right=bident((3,26,6),(9,34,4),(-7,27,17),(11,19,3),(-53,16,16),-19,4)
    hounds=score(m,36,(-27,crown),(-17,rise),(-9,from_right),(-5,from_right),(0,seal),
                 (8,from_left),(12,from_left),(16,seal),(23,rise),(27,rise),(32,seal),
                 (37,seal),(47,crown),(57,{}))
    crossings=score(m,34,(-27,from_left),(-19,from_right),(-11,rise),(-5,rise),(0,seal),(16,from_left),
                     (39,from_right),(57,crown),(68,{}))
    return {1:veil,2:hounds,3:crossings,102:score(m,10,(-7,seal),(-4,retreat),(0,strike),(4,strike),(11,seal),(16,{}))}

def sky(m):
    def lightning(c,h,wrist,bolt,left,bend,cloak):
        p=body(m,c,h,None,left,(0,bend),cloak=cloak)
        return grip(p,'weapon',wrist,bolt,(-27,29,-3))
    raise_bolt=lightning((-7,-17,9),(-16,7,6),(-17,47,1),(-11,-17,21),(-29,4,9),-19,13)
    open_sky=lightning((-6,6,0),(-23,1,-9),(-27,37,6),(0,4,11),(-59,7,21),-37,17)
    point=lightning((17,27,-4),(6,3,-7),(-6,31,26),(97,9,0),(21,13,19),21,33)
    shoulder=lightning((4,26,4),(-4,37,6),(-7,27,19),(11,6,3),(-48,9,13),-36,4)
    command=lightning((14,-23,7),(3,-2,7),(-21,31,6),(6,0,9),(-73,11,-34),-7,29)
    rear=lightning((-7,-29,-6),(-17,-14,-9),(-19,43,1),(42,-23,31),(-38,11,6),-14,4)
    rest=lightning((1,6,6),(16,9,3),(-13,31,13),(13,4,7),(-21,16,9),-51,-9)
    strike=lightning((27,17,-4),(23,11,6),(-8,29,24),(122,4,3),(-49,3,18),4,31)
    fork=score(m,30,(-21,rest),(-13,raise_bolt),(-5,rear),(0,point),(6,point),(16,rest),(27,{}))
    eagle=score(m,28,(-21,shoulder),(-13,open_sky),(-6,command),(0,command),(9,shoulder),
                (17,rest),(22,raise_bolt),(36,{}))
    links=score(m,36,(-27,rest),(-17,shoulder),(-9,open_sky),(0,point),(12,command),(31,raise_bolt),
                (44,shoulder),(55,open_sky),(60,rest),(71,{}))
    clouds=score(m,50,(-41,shoulder),(-32,open_sky),(-19,raise_bolt),(-7,rear),(0,strike),(9,strike),
                 (24,command),(40,point),(53,rest),(69,raise_bolt),(80,strike),(96,{}))
    return {1:fork,2:eagle,3:links,4:clouds,102:score(m,11,(-6,rear),(0,point),(5,strike),(14,{}))}



def smith(m):
    def carry(c,h,left,rock,right,hammer):
        p=stance(m,c,h)
        grip(p,'boulder',left,rock,(29,27,-4))
        return grip(p,'weapon',right,hammer,(-29,27,-4))
    bend=carry((26,31,3),(21,13,7),(21,12,13),(39,-9,4),(-14,21,21),(11,6,27))
    take=carry((6,34,-4),(4,17,-4),(21,24,1),(11,6,9),(-13,22,17),(14,3,26))
    raise_arm=carry((-4,21,-4),(-16,6,3),(24,43,1),(16,7,9),(-17,22,17),(13,6,23))
    roll=(53,18,21)
    hand=vec(0,21,27)-rot(roll)@vec(0,4.54,7.63)
    cast=carry((27,-23,-4),(7,7,-4),hand,roll,(-23,21,-6),(23,-11,33))
    toss=carry((7,-14,3),(-4,-7,7),(11,37,22),(36,7,13),(-21,23,-4),(16,-14,31))
    open_hand=carry((29,-34,-7),(12,-4,7),(-7,21,27),(44,13,33),(-21,23,-4),(27,-13,23))
    stone=score(m,30,(-26,bend),(-21,bend),(-14,take),(-7,raise_arm),(-3,toss),(0,cast),
                (4,open_hand),(10,take),(21,{}))
    first=carry((19,-19,7),(9,3,6),(14,29,18),(0,0,0),(-26,18,1),(23,-7,23))
    lift=carry((-4,-9,4),(-11,1,7),(11,34,11),(0,0,0),(-17,47,1),(-7,-6,9))
    over=carry((11,16,-7),(13,4,9),(21,28,-1),(0,0,0),(-9,42,19),(38,-3,-4))
    swing=carry((31,22,1),(16,4,3),(23,24,1),(0,0,0),(-4,28,26),(84,1,7))
    brake=carry((41,24,2),(22,1,-1),(27,17,1),(0,0,0),(-4,20.36,23),(113,0,0))
    slam=carry((44,26,2),(24,1,-1),(27,17,1),(0,0,0),(-4,15.46,21),(124,0,0))
    kneel=carry((51,17,6),(26,4,6),(18,9,17),(0,0,0),(-4,15.46,21),(124,0,0))
    breathe=carry((47,16,6),(11,3,1),(18,9,17),(0,0,0),(-4,15.46,21),(124,0,0))
    release=carry((26,19,-7),(9,-3,6),(22,18,14),(0,0,0),(-11,22,21),(96,9,3))
    hammer=score(m,32,(-27,first),(-16,lift),(-9,lift),(-5,over),(-2,swing),(-1,brake),(0,slam),
                 (5,slam),(11,kneel),(22,breathe),(37,kneel),(44,breathe),(49,release),(56,{}))
    # Re-solve the haft while his shoulder lowers, so the striking face
    # stays planted throughout the fifty tick recovery.
    for t in (6.5,8,9.5):
        d=smooth(5,11,t)
        blend={k:state(v)+(state(kneel.joints[k])-state(v))*d for k,v in slam.joints.items()}
        pose=Pose(m,blend)
        grip(pose,'weapon',(-4,15.46,21),(124,0,0),(-29,27,-4))
        hammer.key(t,pose)
    # For flying slag the smith crouches to the side and skims the
    # floor with a low sidearm stroke, then flicks the head back up.
    # The long overhead smash is reserved for the circular shockwave.
    turn=carry((22,-31,5),(9,2,7),(9,27,19),(0,0,0),(-29,21,-4),(88,-51,9))
    sweep=carry((34,-14,9),(16,7,9),(19,24,16),(0,0,0),(-24,17,9),(112,-39,3))
    scrape=carry((42,9,7),(21,4,0),(26,16,7),(0,0,0),(-16,18.1,18),(118,-22,2))
    tap=carry((44,18,3),(22,3,1),(27,17,1),(0,0,0),(-10,16.9,19.5),(120,-10,1))
    scoop=carry((29,36,-7),(-1,9,7),(22,21,-11),(0,0,0),(3,24,21),(87,26,-8))
    arc=carry((17,34,-9),(-7,4,7),(27,27,-4),(0,0,0),(5,30,18),(71,46,3))
    shatter=score(m,28,(-21,first),(-14,turn),(-7,turn),(-4,sweep),(-2,scrape),(-1,tap),(0,slam),
                  (3,scoop),(7,arc),(11,scoop),(15,swing),(19,release),(28,{}))
    fist=score(m,12,(-7,first),(-4,over),(0,swing),(5,release),(14,{}))
    return {1:hammer,2:shatter,3:stone,102:fist}

def bull(m):
    def horn(c,h,wrist,axe,off,bend,tail):
        p=body(m,c,h,None,off,(0,bend),tail=(8,tail,11))
        return grip(p,'weapon',wrist,axe,(-27,23,-3))
    paw=horn((27,-16,3),(24,-6,9),(-24,17,6),(6,2,27),(-33,12,-9),-9,24)
    rise=horn((7,-13,6),(-16,-11,7),(-21,29,3),(-7,-11,31),(-21,3,11),-14,-9)
    low=horn((41,-11,3),(29,-4,1),(-21,18,-1),(-21,3,26),(23,4,6),13,16)
    run=horn((51,4,-3),(36,-7,4),(-21,21,-1),(-41,9,13),(43,7,6),16,-9)
    pull=horn((13,-39,8),(3,7,4),(-26,29,-1),(13,-19,47),(-41,16,11),-23,24)
    start=horn((4,-9,6),(-11,7,4),(-21,39,7),(43,-27,39),(-14,13,9),3,13)
    point=horn((26,23,-3),(16,-7,3),(-6,27,26),(98,6,11),(29,13,7),19,-6)
    far=horn((24,36,-9),(6,14,9),(3,24,19),(93,43,-17),(27,19,21),13,-26)
    back=horn((26,21,6),(7,11,4),(-6,23,26),(89,7,11),(16,4,7),3,-9)
    finish=horn((21,-7,7),(14,-11,7),(-19,23,11),(87,-43,26),(-17,13,11),-4,9)
    # Just one forehoof paws the floor before a charge.
    paw.joints.update(left_leg=(-43,9,11),left_knee=(31,0,3))
    dash=score(m,30,(-24,rise),(-17,paw),(-13,low),(-9,paw),(-5,low),(0,run),
               (16,run),(21,low),(28,rise),(37,{}))
    cut=score(m,26,(-21,rise),(-13,pull),(-7,pull),(-4,start),(0,point),(5,far),(11,back),(21,{}))
    # Reverse grip across the chest warns of two shorter cuts, the
    # first from the opposite shoulder and the second from below.
    cross=horn((6,34,-6),(-1,-6,-3),(4,30,19),(58,48,-18),(9,24,28),16,-13)
    lift=horn((14,38,-6),(1,4,1),(4,33,19),(69,51,13),(23,19,21),8,19)
    snap=horn((31,18,3),(16,-3,6),(-6,21,26),(101,-1,6),(26,4,3),13,16)
    drive=horn((26,-17,9),(8,-4,9),(-22,18,9),(99,-56,19),(-28,-7,9),-6,9)
    low_cut=horn((28,23,-3),(6,-9,-3),(-7,24,26),(85,6,-16),(13,6,9),8,-13)
    combo=score(m,20,(-14,far),(-9,cross),(-4,lift),(0,snap),(5,drive),
                (10,drive),(13,finish),(16,low_cut),(20,far),(28,back),(35,{}))
    return {1:dash,2:cut,3:combo,102:score(m,12,(-8,pull),(-4,start),(0,point),(4,back),(13,{}))}

def gorgon(m):
    def snakes(c,h,right,left,bend,arch,yaw,fang):
        p=body(m,c,h,right,left,bend)
        # Each pair has a different rest curve. Offset in waves from the
        # shorter snakes beside the cheek to the tallest ones at the crown.
        for j in range(9):
            b='snake_'+str(j)
            s=(-1)**(j+1)
            p.joints[b]=offset(m,b,(arch*(.69+.044*j),yaw*s*(.9+.08*(j%3)),s*yaw*.34))
            v='viper_'+str(j)
            p.joints[v]=offset(m,v,(fang-arch*.72,-s*yaw*.89,s*fang*.21))
        return p
    veil=snakes((17,-14,7),(26,-6,9),(-16,19,21),(-44,7,-21),(-23,-31),21,-11,11)
    open_hand=snakes((-4,9,-4),(-17,9,7),(-6,11,-31),(-31,-7,36),(-13,-16),-34,14,9)
    eye=snakes((9,13,6),(1,0,0),(-16,11,-7),(-59,4,23),(17,-9),-16,-11,3)
    still=snakes((11,-9,-6),(0,0,0),(-11,17,-11),(-34,13,13),(-7,-11),-19,9,9)
    draw=snakes((-7,21,7),(-27,-9,-7),(16,17,-19),(-14,19,21),(-27,-19),-27,19,-9)
    bite=snakes((37,11,7),(13,-7,4),(-4,-9,7),(19,-6,9),(19,23),19,-19,1)
    spit=snakes((26,-14,-4),(6,4,3),(23,9,-11),(17,-7,11),(23,7),26,14,-4)
    gaze=score(m,36,(-27,veil),(-16,open_hand),(-7,eye),(0,still),(13,eye),
               (31,still),(49,eye),(60,still),(71,veil),(81,{}))
    volley=score(m,24,(-19,veil),(-11,draw),(-6,draw),(0,spit),(3,spit),(12,still),(19,{}))
    hair=score(m,20,(-14,open_hand),(-5,draw),(0,bite),(4,spit),(11,veil),(19,{}))
    return {1:gaze,2:volley,3:hair,102:score(m,11,(-6,still),(-3,draw),(0,bite),(4,bite),(11,{}))}

def locals_(m):
    if m.id=='spartoi_warrior':return {1:thrust(m,20),2:brace(m,16,30)}
    if m.id=='harpy':
        # The primary feathers keep beating with flight. Pull the talons up
        # and fan the tail before driving both feet into the dive.
        gather=stance(m,(12,-23,4),(-17,5,11),tail=(-37,-26,4),left_leg=-46,right_leg=-29)
        cry=stance(m,(47,13,-7),(3,-6,3),tail=(18,11,-7),left_leg=-11,right_leg=-3)
        flare=stance(m,(34,9,7),(-7,1,1),tail=(6,-17,9),left_leg=-23,right_leg=-13)
        pounce=stance(m,(24,-11,11),(0,-9,4),left_leg=-74,left_knee=-37,right_leg=-39,right_knee=-39,tail=-41)
        attack=stance(m,(38,7,-4),(6,2,6),left_leg=-84,left_knee=-76,right_leg=-61,right_knee=-41,tail=(-7,9,7))
        return {1:score(m,26,(-14,gather),(-7,gather),(-1,cry),(3,flare),(6,cry),(16,{})),
                2:score(m,24,(-17,flare),(-8,gather),(0,pounce),(5,attack),(11,attack),(16,flare),(22,{}))}
    if m.id=='satyr':
        def pipe(torso,look,pipes,angle,arm,bend):
            p=body(m,torso,look,None,arm,(0,bend),tail=(4,torso[1]*.83,6))
            return grip(p,'weapon',pipes,angle,(-17,16,-3))
        guard=pipe((11,33,1),(3,-8,6),(-2,24,13),(-21,31,-13),(-14,17,13),-56)
        pull=pipe((4,43,-9),(-7,8,-9),(-8,23,11),(-11,21,-24),(13,19,44),-71)
        hit=pipe((27,-27,-3),(7,-4,-1),(-13,19,0),(-6,13,-47),(-112,3,-11),13)
        over=pipe((14,-46,3),(6,-13,4),(-11,13,-6),(-36,-9,-41),(-96,1,-29),-4)
        return {1:score(m,20,(-15,guard),(-8,pull),(-4,pull),(0,hit),(4,over),(11,guard),(18,{}))}
    if m.id=='bronze_automaton':
        # Hold, ratchet twice, let the piston go. The vent shutters remain
        # under the control of the missed-hit state for two seconds.
        arm=body(m,(2,-21,-4),(-5,7,3),(-9,9,-14),(-21,16,6),(-37,-31))
        wind=body(m,(-1,-33,-7),(-3,4,-3),(3,13,-23),(-57,6,14),(-50,-37))
        lock=body(m,(4,-37,-11),(0,-2,-4),(21,19,-37),(-74,7,18),(-77,-41))
        extend=body(m,(23,27,7),(9,2,1),(-107,-3,11),(39,-13,21),(32,13))
        shock=body(m,(26,39,9),(16,6,4),(-97,-3,9),(41,-11,13),(21,-6))
        return {1:score(m,26,(-21,arm),(-18,arm),(-15,wind),(-11,wind),(-8,lock),(-3,lock),
                        (0,extend),(2,shock),(6,shock),(11,arm),(17,{}))}
    return {}
