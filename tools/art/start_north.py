"""Northern greetings. Each prop and companion is part of the one summoned rig."""
from math import sin,cos,pi
from .contact import grip, stance, body, protect, offset, locate, vec, rot
from .arrival import echo, stage, rise
from .armory import sides, stamp


def return_hammer(m,actions):
    def reach(chest,gaze,hand,turn,free):
        p=stance(m,chest,gaze,left_arm=free,left_elbow=-14,cloak=chest[0]*.91)
        return grip(p,'hammer',hand,turn,(-25,29,-5))
    # Approach from above the warrior's right shoulder. Catch
    # at the raised wrist, pull it back against the weight, then salute.
    h=reach((17,-33,6),(26,-31,-11),(-18,20,-7),(-113,11,-14),(-21,9,13))
    locate(h,'hammer',vec(-31,81,-21),rot((-28,0,9)),.46)
    turn=reach((7,-21,8),(-15,-29,6),(-24,29,-4),(-91,7,9),(-41,-5,-11))
    locate(turn,'hammer',vec(-29,78,-14),rot((-94,17,5)),.63)
    lift=reach((-5,-13,6),(-32,-22,7),(-19,39,2),(-145,0,13),(-48,0,3))
    locate(lift,'hammer',vec(-24,68,-7),rot((-169,9,13)),.93)
    open_hand=reach((-12,-11,-4),(-26,-15,-6),(-16,47,1),(-174,0,0),(-32,9,26))
    locate(open_hand,'hammer',vec(-21,55,1),rot((-189,11,7)))
    catch=reach((-9,-8,-7),(-18,-16,-7),(-16,48,5),(-179,4,3),(-33,12,23))
    fall=reach((6,-14,9),(-4,-9,4),(-19,32,14),(-133,-2,7),(-16,5,39))
    show=reach((-5,18,3),(-2,7,4),(-13,31,16),(-139,21,24),(-27,-3,-9))
    return stage(m,(0,h),(11,turn),(21,lift),(27,open_hand),(30,catch),
                 (34,fall),(39,fall),(50,show),(57,show),(67,echo(m,actions[2],-36)))


def penny(m,actions):
    def offer(c,h,r,l,w,token,f):
        return body(m,c,h,r,l,f,{'knife':w,'coin':token},cloak=c[0]*.7)
    peek=offer((22,3,7),(27,22,-9),(6,-13,4),(-23,17,7),(-17,11,-46),(2,8,7),(-16,-28))
    start=offer((12,-19,6),(13,19,4),(-24,4,-14),(-21,-9,19),(-13,9,-45),(-18,12,4),(-7,13))
    flick=offer((-7,-12,-6),(-24,14,9),(-14,7,-24),(-65,-14,7),(-63,4,-71),(-46,7,4),(-11,6))
    def toss(x,y,z,pitch,roll,gaze,arm):
        p=offer((-6,-3,3),gaze,(-24,-7,-13),arm,(-48,19,-37),(7,11,7),(-9,6))
        return locate(p,'coin',vec(x,y,z),rot((pitch,11,roll)),1.28)
    rise1=toss(16,49,9,-34,24,(-24,28,8),(-69,-2,2))
    peak=toss(12,61,6,46,16,(-39,24,9),(-32,2,6))
    spin=toss(9,60,8,107,9,(-38,11,9),(-17,3,19))
    drop=toss(8,51,13,181,4,(-21,9,6),(-18,7,11))
    catch=offer((7,-25,7),(17,11,-7),(-4,7,-16),(-18,3,11),(-24,-9,-64),(4,7,7),(-13,-12))
    taunt=offer((11,13,-8),(1,3,13),(15,-14,7),(-51,-11,11),(-41,9,-57),(9,3,24),(-8,24))
    bow=offer((37,11,7),(-3,5,-11),(-29,9,-37),(-4,17,36),(-47,17,-61),(17,-19,9),(-7,8))
    return stage(m,(0,peek),(10,start),(15,flick),(19,rise1),(25,peak),(29,spin),
                 (34,drop),(40,catch),(44,catch),(53,taunt),(62,bow),(66,bow))


def threshold(m):
    # Two frost-split border stones, antler runes and burial lamps.
    from .details import links
    for s,side in sides():
        pillar=m.bone('omen_stela_'+side,(s*24,0,-8))
        x=s*24
        m.box(pillar,(x,18,-8),(11.8,36,9.7),'basalt',top=(.82,.81),style='ash',detail=.54)
        m.box(pillar,(x,3,-8),(13.07,6,11.1),'pitch',top=.94,detail=.68)
        m.box(pillar,(x,35.6,-8),(9.82,5.2,8.31),'ice',top=.63,shift=(-s*2,0),detail=.81)
        m.box(pillar,(x,21,-3.39),(7.13,18,1.56),'pitch',style='ash',
              painted=stamp('...*.../*..*..*/*..*..*/.*.*.*./..***../...*.../...*.../...*.../...*.../...*...','iron','storm'))
        for y in (6,31.9):
            m.box(pillar,(x,y,-8),(12.48,1.33,10.36),'steel',detail=.6)
            m.box(pillar,(x,y,-2.5),(2.66,2.66,1.07),'storm',(0,0,45))
        for i in (-1,0,1):
            m.box(pillar,(x+i*3.1,36+(i==0)*3,-7.2),(3.68,13-abs(i)*4,6.1),'frost',
                  (-7,0,-11*i),top=(.13,.37))
        chain=links(m,pillar,(x-s*6,31,-5),5,1.58,'steel',-s*.81,.38)
        m.box(pillar,chain,(4.17,6.33,4.24),'ice',top=.65)
        m.box(pillar,(chain[0],chain[1],chain[2]+2.09),(2.23,4.76,.94),'storm',bottom=.41)
        m.box(pillar,(chain[0],chain[1]+3.14,chain[2]),(4.09,2.23,4.06),'pitch',top=.57)
        m.box(pillar,(chain[0],chain[1]-3.4,chain[2]),(5.28,1.42,5.28),'iron',bottom=.69)


def border(m,actions):
    def pass_gate(p,delta,angle,high,yaw,depth,lift,spin):
        rise(p,lift,depth,yaw)
        for s,side in sides():
            b='omen_stela_'+side
            locate(p,b,vec(s*(13+delta),.08,-1.7),rot((0,-s*angle,0)),high)
        p.aim('key',rot((spin,11,-spin*.66)))
        return p
    closed=pass_gate(echo(m,actions[2],-23),0,17,1.07,-72,-13,1,7)
    watch=pass_gate(echo(m,actions[3],-10),4,31,1.17,-49,-9,2,21)
    frost=pass_gate(echo(m,actions[2],0),10,16,1.19,-21,-4,4,-14)
    pass1=pass_gate(echo(m,actions[3],0),15,4,1,-1,1,6,-24)
    life=pass_gate(echo(m,actions[61],0),18,-23,.63,19,1,4,9)
    breath=pass_gate(echo(m,actions[1],-13),21,-35,.31,13,0,2,19)
    settle=pass_gate(echo(m,actions[2],-23),21,-39,0,0,0,0,-7)
    return stage(m,(0,closed),(13,watch),(23,frost),(37,pass1),(48,life),(55,breath),
                 (65,settle))


def witness(m,actions):
    def pledge(c,h,l,angle,arm,chain):
        p=stance(m,c,h,right_arm=arm,cloak=c[0]*.61)
        p.aim('chain',rot(chain))
        return grip(p,'weapon',l,angle,(23,24,3))
    quiet=pledge((24,-11,6),(34,-7,-6),(11,23,19),(37,13,38),(-13,9,-6),(-6,13,6))
    see=pledge((11,-9,7),(14,-19,4),(16,27,13),(33,29,18),(-53,7,-13),(-11,1,27))
    vow=pledge((-4,7,-3),(-23,-19,7),(11,34,11),(3,3,16),(-96,0,-21),(21,3,19))
    pause=pledge((-3,12,-4),(-14,-18,6),(9,36,9),(7,0,9),(-89,0,-19),(-13,1,6))
    salute=pledge((8,13,-4),(4,1,-6),(4,31,17),(7,-4,4),(-46,3,-6),(-27,4,-7))
    return stage(m,(0,quiet),(15,see),(28,vow),(36,pause),(42,vow),(50,salute),
                 (58,salute),(67,echo(m,actions[3],-4)))


def counsel(m,actions):
    def listen(t,c,h,hand,spear,l,b):
        p=body(m,c,h,None,l,(0,b),cloak=c[0]*.57)
        grip(p,'weapon',hand,spear)
        # Muninn sweeps in a semicircle overhead. Hugin turns to Odin.
        a=pi*(.07+.91*t)
        flight=vec(29*cos(a),51+13*sin(a)+7*t,-6+17*sin(a))
        locate(p,'munin',flight,rot((12+17*t,-115+141*t,23-48*t)),1.3-.35*t)
        p.joints['munin_gaze']=(-19,-20*t,6)
        p.joints['hugin_gaze']=(-16+19*t,-61+33*t,-18*t)
        return p
    return stage(m,
        (0,listen(0,(22,-4,7),(26,16,-14),(-17,21,6),(7,2,9),(-3,3,7),-17)),
        (13,listen(.21,(11,4,3),(4,29,-11),(-16,25,11),(11,-4,16),(-27,7,16),-19)),
        (23,listen(.37,(4,9,-3),(-16,26,6),(-15,27,9),(1,1,7),(-51,4,34),-11)),
        (32,listen(.54,(-8,-9,6),(-24,3,9),(-14,29,12),(1,-4,12),(-63,17,8),-17)),
        (43,listen(.73,(-9,-12,-6),(-13,-23,6),(-18,35,3),(-7,3,17),(-61,9,37),-16)),
        (55,listen(.89,(2,-21,-3),(3,-7,-6),(-21,29,-5),(7,9,19),(-34,3,13),-7)),
        (62,listen(1,(9,-17,2),(4,3,3),(-19,22,-3),(7,-3,17),(-14,9,7),-21)),
        (74,echo(m,actions[2],-23)))


def jarl(m,actions):
    def salute(c,h,axe,angle,wall):
        p=stance(m,c,h,cloak=c[0]*.67)
        grip(p,'weapon',axe,angle)
        return protect(p,*wall)
    seal=salute((16,-9,7),(31,4,-6),(-13,24,16),(7,4,-16),(.61,.07,.29))
    lift=salute((1,9,6),(-7,-3,7),(-12,33,12),(-6,1,-3),(.64,.07,.34))
    knock=salute((17,31,8),(3,6,3),(-1,32,20),(11,-7,-23),(.58,.13,.31))
    split=salute((-7,-14,7),(-19,-22,-9),(-21,36,7),(9,11,39),(.54,.42,.12))
    return stage(m,(0,seal),(14,lift),(21,knock),(24,knock),(29,lift),(33,knock),
                 (36,knock),(43,lift),(52,split),(59,split),(68,echo(m,actions[2],-11)))


def wake(m,actions):
    def shield(c,h,free,hand,turn):
        p=stance(m,c,h)
        grip(p,'club',hand,turn,(-38,22,-9))
        grip(p,'boulder',free,(9,3,11),(39,27,0))
        p.joints.pop('boulder')
        return p
    sleep=shield((29,-11,6),(39,-6,-7),(-1,24,23),(-18,15,16),(61,6,22))
    cover=shield((21,-13,7),(19,12,8),(-4,32,23),(-25,14,9),(37,-12,33))
    peek=shield((26,3,-4),(11,34,-8),(13,33,22),(-24,12,7),(32,13,37))
    yawn=shield((-7,8,-9),(-28,-7,11),(26,39,4),(-24,24,12),(14,9,53))
    stretch=shield((-11,2,3),(-17,11,4),(28,43,-5),(-28,37,-3),(-9,7,41))
    return stage(m,(0,sleep),(11,sleep),(21,cover),(29,peek),(37,cover),(49,yawn),
                 (56,stretch),(61,stretch),(71,peek))


def judgment(m,actions):
    def choose(c,h,spear,tilt,shield,wing,high,yaw):
        p=protect(stance(m,c,h),*shield)
        grip(p,'weapon',spear,tilt)
        for s,side in sides():
            k=side+'_wing'
            p.joints[k]=offset(m,k,(wing*.25,s*wing,-s*wing*.65))
            p.joints[side+'_leg']=offset(m,side+'_leg',(high*(.3+s),s*high*.42,s*high*.71))
            p.joints[side+'_knee']=offset(m,side+'_knee',high*(1.5-s))
        return rise(p,high,-high*.38,yaw)
    return stage(m,
        (0,choose((13,21,3),(22,18,7),(-13,26,9),(9,-14,21),(.64,.08,.37),38,23,-91)),
        (15,choose((4,-19,6),(9,11,3),(-21,29,1),(24,-13,48),(.58,.32,.14),-29,16,-39)),
        (25,choose((-6,-31,9),(-4,1,7),(-19,34,9),(34,-21,14),(.59,.16,.31),18,13,2)),
        (34,choose((1,-14,3),(4,-11,3),(-17,31,12),(29,11,9),(.61,.17,.34),-41,7,7)),
        (42,choose((24,-7,7),(28,1,-6),(-12,24,16),(37,7,11),(.56,.07,.38),19,0,0)),
        (55,choose((7,-13,3),(1,-7,7),(-14,26,14),(24,-11,17),(.57,.21,.23),33,0,0)),
        (66,choose((-5,-17,7),(-9,1,3),(-19,37,8),(18,1,26),(.63,.24,.21),7,0,0)))


scenes={'thor':return_hammer,'loki':penny,'hel':border,'tyr':witness,'odin':counsel,
        'draugr_jarl':jarl,'mountain_troll':wake,'valkyrie_trial':judgment}
