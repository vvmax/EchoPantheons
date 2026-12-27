"""The north. Times are local to the hit (negative ticks wind up)."""
from .contact import *

def thunder(m):
    def beat(chest,look,wrist,hammer,free,bend,cloak,pole=None):
        p=stance(m,chest,look,left_arm=free,left_elbow=bend,cloak=cloak)
        return grip(p,'hammer',wrist,hammer,pole)
    prepare=beat((-7,-41,7),(-8,-9,-6),(-16,31,-13),(-139,-15,21),(-47,-11,-6),6,9,(-23,23,-12))
    high=beat((-10,-26,5),(-15,-4,4),(-15,45,-4),(-203,11,23),(-31,-12,6),17,-3,(-23,37,8))
    arc=beat((14,5,5),(12,-4,-7),(-11,44,12),(-162,-7,11),(27,6,30),12,19,(-26,38,7))
    sling=beat((11,46,8),(3,2,-6),(-3,26.4,12.5),(-90,0,0),(35,18,18),7,36,(-14,28,21))
    reach=beat((19,43,9),(3,5,-11),(-3,24.5,26),(-88,3,12),(30,14,32),6,27,(-17,28,17))
    watch=beat((5,26,2),(-2,4,0),(-9,27,20),(-103,-11,0),(-17,0,8),-17,8)
    catch=beat((6,34,-1),(3,-7,2),(-3,26.4,12.5),(-90,0,0),(3,-14,9),-4,9,(-14,24,17))
    jolt=beat((-13,-13,15),(-4,-15,11),(-16,31,9),(-107,-19,-22),(-24,-4,22),-19,18)
    toss=score(m,30,(-19,prepare),(-7,high),(-3,arc),(0,sling),(3,reach),
               (12,watch),(27,watch),(34,catch),(36,catch),(39,jolt),(47,{}))
    # Head of Mjolnir down, edge on the floor, shoulders beyond the hips.
    brace=beat((12,-19,8),(14,-13,-6),(-16,22,6),(-55,18,-32),(-11,12,17),2,8)
    apex=beat((-16,-19,-5),(-27,-3,-9),(-9,47,-1),(-215,4,13),(-38,-6,25),14,-8,(-25,40,-2))
    plunge=beat((27,17,7),(21,-4,-7),(-8,31,24),(-107,-2,7),(18,4,36),-5,24,(-18,26,12))
    crack=beat((32,17,6),(26,-6,-6),(-5,20,23),(-48,0,-1),(15,6,40),-6,29,(-15,19,14))
    down=beat((35,16,6),(26,-6,-6),(-4,17.54,21),(-24,0,-1),(11,3,48),-6,32,(-14,19,13))
    stop=beat((39,11,3),(30,-7,-9),(-4,17.55,21),(-24,0,-1),(16,6,40),-8,43,(-14,19,13))
    rise=beat((26,-2,-4),(5,-1,7),(-12,19,16),(-39,9,-14),(-6,13,28),-23,24)
    ground=score(m,44,(-36,brace),(-18,apex),(-6,high),(-3,arc),(-1.6,plunge),(-.7,crack),(0,down),(2,stop),
                 (5,down),(13,rise),(23,{}))
    summon=beat((-8,11,-14),(-34,3,-7),(-13,50,5),(-178,0,-15),(-14,-17,39),18,-11,(-20,41,-7))
    spark=beat((-5,16,-7),(-2,1,-7),(-13,51,7),(-188,8,-9),(-59,0,13),24,21,(-26,42,-5))
    order=beat((19,-16,-7),(4,5,-4),(-14,40,9),(-154,18,-19),(-95,-4,-21),32,24)
    mark=score(m,56,(-43,prepare),(-26,summon),(-9,spark),(-4,summon),
               (0,order),(6,order),(13,brace),(21,{}))
    wind=beat((1,-48,13),(-5,1,7),(-21,31,-5),(-122,-59,-21),(-26,-13,12),-2,9)
    swing=beat((17,27,4),(12,-2,-11),(-3,24,26),(-72,6,0),(23,12,29),4,22,(-19,23,11))
    across=beat((17,62,-7),(7,21,-4),(13,24,18),(-68,47,19),(17,0,12),-18,15)
    melee=score(m,10,(-5,wind),(-2,arc),(0,swing),(3,across),(7,reach),(15,{}))
    return {1:toss,2:ground,3:mark,102:melee}

def moves(m):
    return {'thor':thunder,'loki':trickster,'hel':dead,'tyr':oath,'odin':allfather,
            'mountain_troll':cairn,'draugr_jarl':crypt,'draugr_warrior':crypt}.get(m.id,lesser)(m)

def trickster(m):
    def trick(c,h,r,l,w,token,f=(0,0)):
        return body(m,c,h,r,l,f,{'knife':w,'coin':token},cloak=c[0]*.7)
    lower=trick((19,22,6),(10,0,-12),(-51,4,-3),(9,-16,11),(-24,17,-56),(8,34,41))
    present=trick((2,-41,-11),(-13,10,9),(11,-6,-12),(-32,14,22),(-44,11,-61),(7,44,55),(-11,21))
    flourish=trick((-12,-9,4),(-23,-4,12),(-59,0,-47),(-84,4,36),(-63,-31,-100),(-41,64,15),(16,28))
    split=trick((25,14,-4),(9,2,2),(-22,0,-61),(-15,0,49),(-34,-5,-84),(44,27,9),(6,2))
    mirror=score(m,24,(-16,present),(-6,flourish),(-3,flourish),(0,split),(6,split),(13,{}))
    crouch=trick((55,-24,8),(10,-8,-14),(-41,10,0),(-8,-9,31),(-12,33,-92),(34,21,6))
    dash=score(m,20,(-15,lower),(-10,crouch),(14,crouch),(16,lower),(24,{}))
    # Snap the coin from overhead to the opposite sleeve on the exchange.
    snap=trick((26,29,-17),(6,-13,-6),(-39,11,0),(-15,-11,-16),(-61,9,-14),(-9,-5,57))
    swap=score(m,26,(-14,lower),(-6,present),(0,flourish),(13,flourish),(16,snap),(19,snap),(28,{}))
    def throw(posture,point,direction,free):
        p=stance(m,posture,(4,-4,-1),left_arm=free,cloak=posture[0])
        return grip(p,'knife',point,direction,(-20,31,9))
    load=throw((-7,-16,11),(-13,40,-3),(-172,11,7),(-46,5,-12))
    ready=throw((6,7,18),(-10,43,9),(-147,0,9),(-12,10,9))
    send=throw((22,36,9),(-4,26.4,17),(-90,0,0),(35,14,31))
    catch=throw((26,48,3),(4,22,18),(-66,32,14),(39,7,9))
    dart=score(m,12,(-7,load),(-3,ready),(0,send),(3,catch),(10,lower),(16,{}))
    return {1:mirror,2:dash,3:swap,101:dart,102:slash(m,9,'knife',reverse=True)}

def dead(m):
    def lift(chest,head,where,turn,staff,tilt):
        p=stance(m,chest,head,cloak=chest[0]*.75)
        grip(p,'key',where,turn)
        return grip(p,'weapon',staff,tilt)
    inhale=lift((-13,-25,-7),(-22,-7,-13),(-17,28,2),(15,0,16),(15,28,11),(2,0,-14))
    freeze=lift((15,18,4),(16,-4,11),(-4,28,21),(-29,0,4),(17,24,2),(-16,0,-21))
    breath=score(m,28,(-13,inhale),(-5,inhale),(0,freeze),(7,freeze),(17,{}))
    grave=lift((18,-1,-5),(31,12,-5),(-8,21,13),(2,0,2),(13,21,10),(4,-11,-4))
    call=lift((-7,13,6),(-27,-3,9),(-12,45,7),(0,2,3),(12,32,12),(21,8,-27))
    mourn=score(m,36,(-23,grave),(-14,grave),(-3,call),(0,call),(9,inhale),(17,{}))
    cross=lift((-5,-13,4),(-6,-19,-7),(-3,39,13),(13,0,14),(7,33,12),(19,3,-3))
    right=lift((4,16,6),(11,-20,9),(-19,35,7),(11,5,-11),(17,23,1),(4,7,-24))
    left=lift((6,-17,-9),(6,23,-12),(-16,25,3),(-13,-6,9),(17,36,5),(21,9,-18))
    # Later cue variants select the matching starting half and reversal.
    return {1:breath,2:mourn,3:score(m,40,(-22,grave),(-10,cross),(0,right),(72,right),(82,{})),
            61:score(m,40,(-22,grave),(-10,cross),(0,left),(72,left),(82,{})),
            62:score(m,40,(-22,grave),(-10,cross),(0,right),(28,right),
                     (37,cross),(40,left),(72,left),(82,{})),
            63:score(m,40,(-22,grave),(-10,cross),(0,left),(28,left),
                     (37,cross),(40,right),(72,right),(82,{})),
            102:score(m,12,(-6,inhale),(-3,cross),(0,freeze),(4,freeze),(12,{}))}

def oath(m):
    def hand(chest,position,blade,chain):
        p=stance(m,chest,(3,-5,-3),right_arm=(chain,7,-13),cloak=chest[0])
        p.aim('chain',rot((-6+chain*.61,0,15)))
        return grip(p,'weapon',position,blade)
    up=hand((-5,-14,6),(13,44,4),(-13,-4,-12),-24)
    split=hand((21,35,-6),(14,24,17),(68,47,-8),-49)
    post=hand((11,23,2),(13,26,13),(43,25,-31),-41)
    chain=score(m,30,(-17,post),(-6,up),(0,split),(7,post),(33,post),(52,split),(63,{}))
    guard=hand((9,36,4),(6,28,17),(3,-3,43),-2)
    lock=hand((4,19,3),(5,30,13),(-4,-7,31),-17)
    parry=score(m,16,(-10,post),(-4,lock),(0,guard),(15,lock),(28,guard),(38,{}))
    return {1:slash(m,20,hits=3),2:chain,3:parry,102:slash(m)}

def allfather(m):
    def lift(c,h,l,point,direction,bend):
        p=body(m,c,h,None,l,(0,bend),cloak=c[0]*.72)
        return grip(p,'weapon',point,direction)
    hover=lift((-6,-6,4),(-19,10,0),(-44,7,17),(-17,23,6),(9,-17,9),-12)
    call=lift((3,-19,-7),(-26,-6,7),(-86,0,23),(-18,26,1),(21,-9,14),-3)
    send=lift((12,-29,-6),(6,1,-7),(-41,2,-14),(-18,23,4),(-9,9,13),-8)
    twins=score(m,32,(-23,hover),(-15,call),(-7,call),(0,send),(7,send),(16,{}))
    high=lift((-5,16,-11),(-17,-9,-5),(-24,8,27),(-14,47,5),(8,21,12),12)
    lower=lift((19,25,3),(14,9,4),(-15,-6,41),(-7,22,18),(-1,4,5),4)
    sky=score(m,40,(-24,hover),(-11,high),(-5,high),(0,lower),(6,lower),(17,{}))
    # The seated pose is a separate procedural layer. Bring the reins and
    # the spear forward before the horse appears and after dismounting.
    seat=lift((13,-12,-6),(-6,3,-2),(-24,11,-7),(-15,30,10),(41,3,17),-8)
    gallop=lift((21,4,3),(4,1,-7),(-12,-19,-9),(-14,28,21),(100,12,8),-17)
    ride=score(m,30,(-23,seat),(-11,seat),(-2,gallop),(25,gallop),(31,seat),(42,{}))
    beam=thrust(m,30,high=.62)
    double=thrust(m,30,high=.62)
    for t in (9,16):del double.keys[t]
    double.key(11,high).key(16,lower).key(23,lower).key(32,{})
    return {1:beam,61:double,2:twins,3:sky,4:ride,102:thrust(m,11,high=.61)}

def crypt(m):
    if m.id=='draugr_warrior':return {1:slash(m,16),2:brace(m,16,24)}
    def lead(pose,look,axe,angle,wall):
        p=stance(m,pose,look,cloak=pose[0]*.67)
        grip(p,'weapon',axe,angle)
        return protect(p,*wall)
    breath=lead((-14,-32,-5),(-29,-4,-10),(-13,25,3),(-9,20,27),(.61,.22,.21))
    ice=lead((23,3,9),(16,3,0),(-15,20,16),(33,-6,14),(.52,.3,.13))
    rally=lead((-6,15,12),(-21,-2,-4),(-15,40,6),(12,12,7),(.6,.15,.23))
    clash=lead((9,-18,3),(2,0,6),(-3,32,15),(6,15,-18),(.55,.14,.27))
    return {1:slash(m,24,heavy=True),2:score(m,26,(-11,breath),(-4,breath),(0,ice),(7,ice),(16,{})),
            3:score(m,36,(-24,rally),(-14,clash),(-7,rally),(0,clash),(7,rally),(19,{})),
            102:slash(m,12)}

def lesser(m):
    if m.id=='dvergr_smith':return {1:slash(m,16,high=.59,heavy=True)}
    if m.id=='frost_wight':
        return {1:beats(m,20,(-14,(-4,23,8),(-12,-7,6),(-16,4,-41),(-21,11,37)),
                        (-5,(6,-26,-6),(-5,10,11),(-23,12,-24),(-39,-6,24)),
                        (0,(27,3,3),(14,5,4),(-49,6,13),(-66,2,-14)),
                        (6,(18,15,-7),(3,-4,-9),(-32,0,-37),(-22,0,41)),(15,))}
    if m.id=='runic_wolf':
        return {1:dip(m,18,(-10,dict(head=-17,jaw=5,chest=11,tail=19)),
                      (-3,dict(head=-23,jaw=32,chest=9,tail=38)),(0,dict(head=-7,jaw=29,chest=-18)),
                      (7,dict(head=-13,jaw=44,chest=0)),(12,dict(head=15,jaw=-4,chest=14,tail=28)),
                      (19,{}))}
    if m.id=='valkyrie_trial':
        draw=stance(m,(6,-36,3),(-9,3,4),left_wing=(4,-21,25),right_wing=(4,21,-25))
        grip(draw,'weapon',(-13,28,1),(72,4,17))
        protect(draw,.63,.1,.4)
        head=stance(m,(32,19,-7),(7,2,9),left_wing=(17,44,16),right_wing=(17,-44,-16))
        grip(head,'weapon',(-3,29,25),(98,1,7))
        protect(head,.59,.22,.38)
        return {1:score(m,26,(-16,draw),(-7,draw),(0,head),(15,head),(26,{})),
                2:thrust(m,20,second=True),3:brace(m,20,40),102:thrust(m,10)}
    return {}

def cairn(m):
    def pose(c,h,hand,club,angle,rock=(0,0,0)):
        p=stance(m,c,h)
        grip(p,'club',club,angle,(-38,22,-9))
        return grip(p,'boulder',hand,rock,(37,24,-4))
    open_arm=pose((3,7,-4),(14,3,-7),(30,12,8),(-22,12,8),(29,-15,41))
    bend=pose((18,24,-3),(17,-4,9),(23,8,20),(-22,14,9),(35,15,51))
    pick=pose((4,39,7),(-6,15,7),(26,29,-5),(-15,15,15),(49,3,33),(21,4,14))
    throw=pose((-9,15,-9),(-12,7,13),(17,49,-2),(-19,18,14),(33,11,45),(21,5,21))
    go=pose((11,-12,7),(9,3,-4),(14,37,22),(-24,17,-2),(37,-45,49),(39,10,26))
    send=pose((25,-29,-3),(12,-4,-7),(3,24.4,15),(-23,16,-7),(24,-19,38),(53,18,21))
    hit=pose((28,-39,-9),(11,2,-13),(-4,20,28),(-20,17,-9),(44,-21,23))
    rock=score(m,30,(-28,open_arm),(-25,bend),(-17,pick),(-8,throw),(-3,go),(0,send),(4,hit),(11,open_arm),(16,{}))
    load=pose((-6,-41,9),(-6,2,-5),(19,21,21),(-29,30,-15),(19,-24,39))
    lift=pose((1,-14,9),(-13,-3,-5),(18,15,23),(-24,43,9),(14,-25,29))
    cut=pose((17,38,-8),(14,3,-11),(27,13,-1),(-7,22,32),(99,6,9))
    cross=pose((14,49,-7),(13,19,4),(27,14,-4),(4,22,29),(98,25,-12))
    stop=pose((12,49,-2),(13,19,4),(27,14,-4),(12,23,21),(99,57,-13))
    shoulder=pose((2,33,-7),(13,9,4),(22,17,5),(-8,24,22),(49,19,7))
    club=score(m,32,(-26,open_arm),(-21,load),(-8,lift),(-4,lift),(0,cut),(2,cross),(4,stop),
               (8,shoulder),(13,open_arm),(22,{}))
    charge=pose((23,-8,3),(34,3,6),(15,15,23),(-24,17,7),(22,2,25))
    slam=pose((29,-34,-6),(28,-7,4),(5,23,29),(-25,22,-6),(37,-17,17))
    dash=score(m,28,(-23,open_arm),(-18,bend),(-9,charge),(0,slam),(13,slam),(18,charge),(23,open_arm),(27,{}))
    ward=pose((9,-21,5),(-13,6,6),(-2,43,19),(-24,17,7),(27,1,39))
    # Every joint is fixed, including legs. A statue has no breathing cycle.
    still={b:ward.local(b) for b in m.bones}
    return {1:rock,2:club,3:dash,104:play(m,0,(0,still),(1,still)),102:score(m,13,(-10,open_arm),(-7,pick),(-3,go),(0,slam),(3,hit),(9,open_arm),(14,{}))}
