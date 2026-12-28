"""The Nile court. The judge plants his crook, the huntress stabs three
times, the falcon casts from the barge and the stone lions lift both paws."""
from .contact import *

def moves(m):
    return {'anubis':judge,'sobek':nile,'sekhmet':hunt,'set':desert,'ra':barge,
            'embalmed_guardian':shroud,'sphinx_guardian':lion,'solar_scarab':scarab,
            'nile_crocodile':croc,'mummy_spearman':thrust_low}.get(m.id,spirits)(m)

def judge(m):
    def seal(c,h,r,crook,l,ankh,jaw=2):
        p=stance(m,c,h,jaw=jaw)
        grip(p,'weapon',r,crook,(-18,26,-6))
        return grip(p,'ankh',l,ankh,(19,23,1))
    read=seal((4,7,0),(13,19,-1),(-14,21,6),(11,-6,9),(6,26,13),(6,2,-6))
    raise_seal=seal((-6,-14,2),(-7,1,6),(-16,39,1),(3,-14,14),(3,31,18),(-12,-7,7),13)
    floor=seal((11,16,-3),(7,-4,1),(-11,18.96,15),(1,3,1),(11,24,14),(11,13,-13))
    summon=seal((4,4,0),(-8,0,2),(-24,33,1),(0,-31,31),(23,33,5),(0,39,-27),18)
    open_hand=seal((-3,-31,3),(3,29,0),(-16,26,4),(-3,-8,6),(6,32,21),(11,0,7))
    feather=seal((2,-22,-1),(5,47,0),(-19,22,6),(0,9,13),(17,31,13),(-4,39,5))
    heart=seal((8,13,1),(13,22,0),(-7,20.8,14),(3,0,-1),(17,26,8),(9,18,-7))
    rule=score(m,30,(-22,read),(-11,raise_seal),(-5,raise_seal),(0,floor),(7,floor),(14,read),(23,{}))
    door=score(m,36,(-27,read),(-16,open_hand),(-8,raise_seal),(0,summon),(9,summon),
               (21,open_hand),(30,{}))
    def weigh(wind,count):
        cues=[(-wind+9,read)]
        for i in range(count):
            t=-wind+13+i*(wind-15)/count
            cues.append((t,feather if i%2==0 else heart))
        cues.extend([(-3,read),(0,open_hand),(21,feather),(51,heart),(84,read)])
        if count==4:cues.append((102,heart))
        cues.extend([(100 if count==3 else 120,feather),(115 if count==3 else 135,{})])
        return score(m,wind,*cues)
    return {1:rule,2:door,3:weigh(50,3),61:weigh(60,4),102:slash(m,10,high=.48)}

def nile(m):
    def bite(c,h,open_jaw,main,spear,other,bend,tail):
        p=body(m,c,h,None,other,(0,bend),jaw=open_jaw,tail_0=(2,tail,0))
        return grip(p,'weapon',main,spear,(-23,19,-4))
    coil=bite((26,-31,-7),(12,4,2),14,(-21,26,2),(27,26,23),(-52,3,-7),-12,31)
    crest=bite((-7,-21,6),(-31,-7,4),52,(-23,32,-1),(-6,4,27),(-46,12,16),-27,-19)
    wait=bite((1,9,2),(-21,3,7),47,(-17,23,7),(54,-14,12),(-11,17,13),-6,9)
    lunge=bite((37,4,-3),(-7,0,4),39,(-21,31,-1),(-29,11,14),(39,7,11),19,-6)
    close=bite((39,11,0),(4,-4,-1),5,(-22,29,-1),(-26,0,12),(22,7,7),6,14)
    pin=bite((26,-8,-4),(6,3,-4),2,(-20,25,11),(39,-27,9),(-63,4,19),-27,-8)
    half=bite((11,-9,4),(-17,3,7),44,(-26,31,1),(-11,6,23),(14,11,17),-4,9)
    rush=score(m,30,(-21,coil),(-14,wait),(-6,crest),(-3,half),(0,lunge),(9,lunge),(13,close),
               (17,close),(24,pin),(35,{}))
    snap=score(m,24,(-18,pin),(-11,wait),(-5,crest),(-3.5,half),(-2,lunge),(0,close),(12,pin),(21,pin),(29,{}))
    east=bite((9,-31,5),(-12,-22,-7),31,(-21,26,4),(12,-4,31),(-87,6,16),-23,24)
    west=bite((11,28,-6),(4,24,6),13,(-1,34,19),(37,31,13),(-43,8,31),-4,-23)
    tide=score(m,36,(-29,coil),(-20,east),(-11,west),(-6,crest),(0,pin),
               (17,west),(39,east),(59,west),(74,crest),(80,pin),(94,{}))
    return {1:rush,2:snap,3:tide,102:slash(m,11,high=.56,heavy=True)}

def hunt(m):
    def lioness(c,h,wrist,spear,claw,elbow,teeth,flare):
        p=body(m,c,h,None,claw,(0,elbow),cloak=flare,tail=(4,-c[1],0),jaw=teeth)
        return grip(p,'weapon',wrist,spear,(-19,26,-6))
    crouch=lioness((24,-27,6),(7,7,6),(-19,25,1),(52,-12,16),(-23,7,8),-17,7,19)
    roar=lioness((-11,-16,7),(-33,0,4),(-16,34,-6),(19,-27,31),(-42,14,24),-37,33,11)
    lift=lioness((-9,-6,-2),(-19,3,-5),(-16,45,9),(17,-17,13),(-77,6,-13),23,19,49)
    mid=lioness((3,7,1),(19,-3,6),(-9,42,18),(68,0,6),(-63,11,9),12,21,56)
    lift.joints.update(right_leg=(-63,-8,-9),right_knee=(52,0,6),left_leg=(26,3,11))
    mid.joints.update(right_leg=(-42,-11,-6),right_knee=(57,0,6),left_leg=(18,11,6))
    land=lioness((34,28,-4),(16,19,7),(-3,21,24),(131,3,4),(31,24,8),19,24,44)
    high=lioness((-2,-37,1),(-26,8,6),(-22,31,1),(-11,2,23),(-81,18,17),-6,34,16)
    cut=lioness((11,17,1),(3,6,0),(-3,29,24),(103,-6,3),(-39,11,6),9,7,8)
    leap=score(m,24,(-18,roar),(-9,crouch),(-4,crouch),(0,lift),(6,lift),(10,mid),(12,land),
               (17,land),(22,cut),(31,{}))
    heat=score(m,32,(-23,crouch),(-15,high),(-6,roar),(0,cut),(6,cut),(18,crouch),(29,{}))
    rear=lioness((9,-41,3),(9,-5,7),(-12,23,-11),(96,-5,12),(-71,3,-11),-6,6,13)
    low=lioness((21,35,6),(16,3,4),(-6,23,28),(104,7,4),(23,19,6),16,29,31)
    thrust_up=lioness((9,42,-7),(1,11,9),(-1,33,26),(86,-4,-3),(19,7,6),-4,17,4)
    point=lioness((7,-21,-1),(-6,7,4),(-17,35,0),(84,-11,11),(-33,4,13),7,9,12)
    fast=score(m,20,(-15,roar),(-9,crouch),(-4,point),(0,thrust_up),(2,thrust_up),(8,rear),
               (11,rear),(14,low),(17,low),(23,point),(25,point),(28,cut),(31,cut),(39,crouch),(48,{}))
    return {1:leap,2:heat,3:fast,102:thrust(m,10,high=.49)}

def desert(m):
    def uas(c,h,where,turn,left,bend,shout):
        p=body(m,c,h,None,left,(0,bend),cloak=c[0]*.91+9,tail=(4,-c[1],0),jaw=shout)
        return grip(p,'weapon',where,turn,(-21,23,-6))
    # Every special begins with the long staff standing vertically.
    sign=uas((2,-21,-4),(6,2,4),(-16,21,6),(0,0,0),(-32,17,-4),-29,3)
    raise_uas=uas((-6,-6,-2),(-19,13,6),(-16,42,1),(0,0,0),(-64,-14,9),-8,19)
    split=uas((18,23,-1),(11,19,6),(-4,27,23),(96,9,-4),(31,19,6),-4,9)
    before=uas((-1,-42,7),(-11,-9,4),(-21,31,-4),(34,-13,46),(-43,-9,23),-14,4)
    cross=uas((9,42,-3),(6,13,-4),(6,26,19),(84,29,-11),(17,-13,13),-17,14)
    pull=uas((7,13,6),(3,-14,4),(-6,29,18),(43,7,9),(-14,13,9),-21,2)
    cut=[(-19,sign),(-12,before),(-5,before),(-2,pull),(0,split),(4,cross),(11,pull),(22,{})]
    drop=uas((21,-13,-6),(11,-1,6),(-15,20,12),(2,-6,9),(-66,19,27),-3,13)
    point=uas((13,-29,3),(11,-2,-5),(-19,33,1),(0,-7,11),(-87,-1,4),14,4)
    ridge=[(-25,sign),(-13,raise_uas),(-6,raise_uas)]
    for i,peak in enumerate((point,raise_uas,point)):
        ridge.extend([(i*14,drop),(i*14+3,drop),(i*14+9,peak)])
    ridge.extend([(44,sign),(52,{})])
    haze=score(m,40,(-31,sign),(-22,point),(-14,before),(-5,raise_uas),(0,drop),(7,sign),
               (24,point),(41,pull),(58,point),(76,sign),(88,{}))
    return {1:score(m,26,*cut),61:score(m,56,(-48,sign),(-37,raise_uas),(-30,raise_uas),(-26,point),*cut),
            2:score(m,34,*ridge),3:haze,102:slash(m,11,high=.61)}

def barge(m):
    def falcon(c,h,r,staff,l,disk,jaw,wing):
        p=stance(m,c,h,jaw=jaw)
        for side,s in (('left',1),('right',-1)):
            p.joints[side+'_wing']=offset(m,side+'_wing',(wing*.26,s*wing*.22,s*wing))
        grip(p,'sun_orb',l,disk,(21,35,3))
        return grip(p,'weapon',r,staff,(-24,35,-6))
    palm=falcon((6,11,-4),(11,16,6),(-16,33,12),(8,-4,9),(3,37,17),(13,19,4),3,9)
    flare=falcon((-9,3,7),(-18,1,6),(-17,41,9),(11,-13,14),(17,48,1),(-14,11,0),11,31)
    aim=falcon((6,-23,6),(6,7,4),(-19,31,1),(2,0,13),(4,36,23),(3,-4,-1),7,61)
    fire=falcon((16,21,-4),(4,11,-9),(-4,37,20),(93,-7,7),(23,33,6),(12,6,9),13,32)
    sides=falcon((-4,11,0),(-11,6,2),(-23,39,1),(1,-7,7),(24,39,1),(1,7,-4),8,42)
    draw=falcon((4,-32,7),(9,2,4),(-19,34,-1),(16,-19,23),(1,43,17),(11,31,-13),11,-7)
    release=falcon((24,-23,4),(24,-4,1),(-21,36,2),(22,-13,13),(1,29,22),(49,7,-7),2,26)
    sink=falcon((16,9,7),(26,16,-7),(-9,33,14),(0,4,0),(6,32,14),(17,-14,-21),9,-6)
    high=falcon((-9,9,7),(-23,4,6),(-14,52,1),(-2,-6,17),(17,52,4),(-11,11,-14),19,59)
    cast=score(m,30,(-21,palm),(-13,flare),(-5,aim),(0,fire),(6,fire),(14,palm),(24,{}))
    snake=score(m,36,(-29,palm),(-19,flare),(-9,draw),(-4,draw),(0,release),(7,release),
                (15,aim),(24,palm),(32,{}))
    # Arms open for the outer disk, fold inwards as the centre ignites.
    gather=falcon((22,3,6),(26,-1,-5),(-8,37,17),(-17,-3,15),(3,34,21),(32,7,-23),17,-10)
    flash=score(m,48,(-37,sink),(-23,sides),(-14,flare),(-5,high),(0,sides),(6,sides),
                (15,high),(19,high),(24,gather),(29,gather),(38,palm),(51,{}))
    dark=score(m,40,(-29,sides),(-18,palm),(-9,draw),(0,sink),(9,sink),(23,palm),(37,draw),
               (54,aim),(60,release),(69,palm),(78,{}))
    staff=score(m,12,(-7,draw),(-4,aim),(0,fire),(4,fire),(9,palm),(15,{}))
    return {1:cast,2:snake,3:flash,4:dark,102:staff}

def shroud(m):
    def wrap(c,h,wrist,open_hand,flow,blade,angle):
        p=stance(m,c,h)
        grip(p,'loose_wrap_1',wrist,open_hand,(21,27,-6))
        for i in range(-1,2):
            p.aim('loose_wrap_'+str(1+i),rot((flow+i*9,13*i,7*i)))
        return grip(p,'weapon',blade,angle,(-19,23,1))
    pull=wrap((9,26,4),(8,11,-6),(18,24,1),(4,7,11),11,(-4,33,16),(19,7,3))
    cast=wrap((23,-29,6),(11,-1,-3),(1,26,26),(1,-3,3),-33,(-21,26,4),(7,11,23))
    touch=wrap((14,-21,-6),(7,4,-9),(6,27,19),(3,-4,-9),-11,(-17,23,1),(37,21,17))
    curse=wrap((-7,-16,9),(-3,4,3),(16,44,3),(1,3,-4),19,(-13,32,16),(14,6,9))
    knot=wrap((21,21,5),(21,13,-3),(13,24,1),(7,13,2),9,(-1,28,21),(111,0,7))
    def sword(*args,**kwargs):
        take=slash(*args,**kwargs)
        for t,d in take.keys.items():
            if 'right_arm' not in d or not 'weapon' in d:continue
            for i in range(3):
                pose=Pose(m,d)
                name='loose_wrap_'+str(i)
                pose.aim(name,rot((-23+i*11,14+i*9,13-i*7)))
                d[name]=pose.joints[name]
        return take
    return {1:sword(m,22,hits=2,interval=16,high=.57,heavy=True),
            2:score(m,28,(-21,touch),(-14,pull),(-7,pull),(0,cast),(3,cast),(12,touch),(24,{})),
            3:score(m,34,(-27,pull),(-16,touch),(-7,curse),(0,knot),(5,knot),(16,pull),(22,{})),
            102:sword(m,11,high=.48)}


def thrust_low(m):
    def spear(chest,look,where,turn):
        p=stance(m,chest,look)
        return couple(p,'weapon','forward_hand',np.array(where),turn,8.17,[vec(-15,21,-4),vec(13,17,7)])
    cradle=((12,-33,1),(4,6,-6),(-6,19,8),(42,21,-7))
    rear=((9,-36,3),(-7,3,7),(-8,24,1),(83,27,-11))
    release=((29,-8,3),(13,6,-4),(-4,20,19),(99,2,6))
    relax=((17,-24,1),(7,-11,11),(-4,22,12),(69,9,3))
    return {1:sequence(m,20,[(-14,cradle),(-8,rear),(-4,rear),(0,release),
                              (3,release),(10,relax),(15,cradle),(21,None)],spear,3)}

def scarab(m):
    def mandibles(c,h,open_jaw):
        return dict(chest=c,head=h,left_jaw=(0,open_jaw,-open_jaw*.37),right_jaw=(0,-open_jaw,open_jaw*.37))
    splay=mandibles((4,4,1),(-12,-7,4),33)
    low=mandibles((8,3,-4),(-2,-4,-1),8)
    lift=mandibles((-9,0,3),(-17,4,-3),26)
    push=mandibles((-3,-3,1),(-9,2,1),4)
    grip=mandibles((3,0,0),(-9,1,1),-13)
    close=mandibles((-3,-3,1),(-11,1,4),-19)
    dig=mandibles((19,0,-3),(34,0,4),21)
    dash=score(m,26,(-19,lift),(-9,low),(-5,splay),(0,push),(6,splay),(11,push),
               (14,close),(18,lift),(27,{}))
    ball=score(m,30,(-23,low),(-16,grip),(-11,push),(-5,lift),(-2,lift),(0,push),
               (5,close),(11,lift),(22,{}))
    dig=score(m,34,(-27,splay),(-19,dig),(-8,dig),(-2,low),(0,lift),(5,lift),(15,{}))
    return {1:dash,2:ball,3:dig,102:score(m,11,(-7,lift),(-4,splay),(0,close),(4,close),(9,{}))}

def lion(m):
    def strike(sign,x):
        side='right' if sign==-1 else 'left'
        c=((-17,sign*8,sign*11),(-3,-sign*12,sign*4),(3,-sign*14,-sign*6))[x]
        p=stance(m,c,(4,-sign*7,-sign*7),tail=(8,sign*24,7))
        p.joints[side+'_arm']=((-51,sign*24,sign*22),(-79,sign*11,sign*6),(-43,-sign*18,-sign*9))[x]
        p.joints[side+'_elbow']=((-63,sign*13,0),(17,0,0),(24,0,0))[x]
        return p
    right=[strike(-1,i) for i in range(3)]
    left=[strike(1,i) for i in range(3)]
    paw=[(-16,right[0]),(-6,right[0]),(0,right[1]),(4,right[2])]
    reach=stance(m,(-13,4,3),(-4,11,-4),right_arm=-51,right_elbow=17,left_arm=-65,left_elbow=21,
                 right_leg=(11,0,0,0,1.22,0),left_leg=(9,0,0,0,1.22,0),tail=(4,27,6))
    fold=stance(m,(6,-4,1),(3,-7,2),right_arm=-23,right_elbow=19,left_arm=-17,left_elbow=13,tail=(4,-9,4))
    brace=stance(m,(-21,1,-1),(-7,-3,-9),right_arm=-73,right_elbow=37,left_arm=-57,left_elbow=3,
                 right_leg=(8,0,0,0,1.22,0),left_leg=(8,0,0,0,1.22,0),tail=(21,-9,1))
    inhale=stance(m,(-14,3,-2),(-27,-3,7),tail=(3,24,3))
    exhale=stance(m,(6,0,0),(11,4,3),tail=(4,-24,-4))
    return {1:score(m,26,*paw,(13,{})),61:score(m,26,*paw,(9,left[0]),(14,left[0]),
                           (18,left[1]),(23,left[2]),(32,{})),
            2:score(m,32,(-21,inhale),(-11,fold),(-5,fold),(0,brace),(5,brace),
                    (9,reach),(12,fold),(17,fold),(27,{})),
            3:score(m,32,(-24,fold),(-13,inhale),(-5,inhale),(0,exhale),(5,exhale),(13,{})),
            102:score(m,12,(-6,left[0]),(0,left[1]),(5,left[2]),(13,{}))}

def croc(m):
    # The upper muzzle tips back as the jaw opens. Keep the bottom teeth
    # above ground when the animal reaches the lip of the river.
    draw=dict(chest=(-7,-8,0),head=(-12,11,4),jaw=26,tail_0=(3,-19,0))
    open_jaw=dict(chest=(-11,0,0),head=(-15,1,2),jaw=43,tail_0=(6,19,1))
    lunge=dict(chest=(-6,0,0),head=(-4,1,1),jaw=21,tail_0=(3,-21,1))
    bite=dict(chest=(1,3,0),head=(-3,-3,2),jaw=3,tail_0=(4,24,1))
    return {1:dip(m,24,(-16,draw),(-7,open_jaw),(-4,open_jaw),(0,lunge),(4,lunge),
                  (7,bite),(11,bite),(17,{}))}

def spirits(m):
    if m.id=='tomb_sentinel':return {1:slash(m,18,high=.55),2:brace(m,16,30)}
    if m.id=='scarab_cluster':
        # The five attackers jump in a fan instead of sliding as a block.
        take=Take(m,16).key(-16,{})
        for t in range(-14,16):
            p=Pose(m)
            for i in range(5):
                s=1 if i%2 else -1
                name='bug_'+str(i)
                dx,dy,dz=p.pivot(name)
                a=smooth(-15,-8,t)-smooth(-8,-3,t)
                d=max(-1,min(1,(t-i*.9+1)/7))
                b=(1-d*d)**2
                p.joints[name]=(-11*a+11*b*d,(-9*a+21*b)*s,4*s*b,(.39*dx+(5 if i==4 else -5 if i==3 else 0))*b,(9+2*i)*b+.82*a,
                                (23-dz)*b-6*a)
            take.key(t,p)
        return {1:take.key(17,{})}
    if m.id=='sand_wraith':
        rear=body(m,(2,-31,-7),(-4,-6,9),(-44,6,-33),(-19,-11,13),(-16,-11))
        seal=body(m,(-7,2,-1),(-11,6,3),(-46,7,9),(-67,-7,-13),(-27,-17))
        fire=body(m,(19,23,4),(11,3,7),(-74,7,9),(-6,19,21),(43,7))
        for p,a in ((rear,-17),(seal,21),(fire,46)):
            for s,side in ((1,'left'),(-1,'right')):
                for i in range(2):
                    name=side+'_wrap_'+str(i)
                    p.joints[name]=offset(m,name,(a*(.5+i*.51),s*a*.48,a*.34))
        return {1:score(m,26,(-19,seal),(-11,rear),(-5,rear),(0,fire),(4,fire),(11,seal),(19,{}))}
    return {}
