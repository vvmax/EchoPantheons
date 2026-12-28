"""Entrances at the polis, coast, labyrinth, forge and summit."""
from math import sin,pi
from .contact import grip, stance, body, offset, locate, vec, rot, smooth
from .arrival import echo, stage, rise, track
from .armory import sides, stamp
from .greek_moves import martial


def war(m,actions):
    def rank(t,yaw,c,h,hand,spear,off,shield,cloak):
        p=martial(m,c,h,hand,spear,off,shield,cloak)
        return t,rise(p,yaw=yaw)
    return stage(m,
        rank(0,-71,(12,6,6),(26,4,-6),(-16,26,9),(6,2,11),(4,31,16),(2,0,3),11),
        rank(15,-71,(11,11,6),(3,47,-4),(-16,26,9),(2,0,7),(4,31,16),(2,0,3),11),
        rank(26,-23,(3,6,-3),(-7,21,6),(-13,36,14),(7,6,11),(14,33,11),(2,21,9),19),
        rank(36,4,(-7,-6,-2),(-17,-9,4),(-17,42,6),(4,9,23),(17,39,7),(-14,21,16),21),
        rank(42,4,(-7,-6,-2),(-17,-9,4),(-17,42,6),(4,9,23),(17,39,7),(-14,21,16),21),
        rank(49,4,(18,11,6),(14,6,-4),(-9,26,18),(1,3,7),(9,29,16),(4,9,6),39),
        (57,echo(m,actions[2],-13)),(66,echo(m,actions[2],-5)))


def wisdom(m,actions):
    def report(t,c,g,spear,tilt,shield,face,x,y,z,yaw,flap):
        p=martial(m,c,g,spear,tilt,shield,face,6)
        locate(p,'owl',vec(x,y,z),rot((4,yaw,3)),1.12)
        p.joints['owl_beak']=(9,-yaw*.73,11)
        for s,side in sides():
            p.joints[side+'_pinion']=offset(m,side+'_pinion',(-11,0,s*flap))
        return t,p
    # The owl hops from the aegis to the shoulder. Her eyes follow it.
    return stage(m,
        report(0,(6,6,3),(16,17,-4),(-16,27,6),(4,7,9),(12,23,11),(1,9,4),13,34,11,-37,4),
        report(13,(9,1,7),(11,19,-7),(-15,26,7),(3,-4,13),(13,23,12),(1,6,6),14,34,12,-46,14),
        report(21,(4,9,3),(-4,21,-4),(-13,27,7),(2,-9,9),(13,24,11),(2,4,4),14,36,11,-31,63),
        report(26,(1,6,1),(-7,29,6),(-12,29,7),(4,6,7),(14,27,11),(2,4,4),17,42,7,-24,31),
        report(30,(1,6,1),(-4,29,6),(-12,29,7),(4,6,7),(14,27,11),(2,4,4),14,39,4,-46,72),
        (36,echo(m,actions[1],-23)),(42,echo(m,actions[1],-23)),
        (52,echo(m,actions[1],-13)),(58,echo(m,actions[1],-13)),(68,echo(m,actions[1],0)))


def rollers(m):
    # A pair of curling waves. The whitecaps follow the upper lips of
    # the spiral rather than filling the space between it and the trident.
    for s,side in sides():
        b=m.bone('omen_crest_'+side,(s*14,0,-6))
        for j in range(3):
            x=s*(23+j*4)
            h=13+j*9
            z=4-6.23*j
            m.link(b,[(x-s*12,.81,z,11,9),(x,7,z,9,8.7),(x+s*3,h,z,6.6,7),
                      (x-s*2,h+6,z,6.3,6.3),(x-s*9,h+5,z+3,4.31,5),
                      (x-s*11,h,z+6,.87,1.22)],
                   'ocean' if j!=1 else 'verdigris',style='scale',detail=.64)
            m.link(b,[(x+s*5,h-3,z+3,1.61,2),(x-s*1,h+6,z+3,3.98,3.3),
                      (x-s*9,h+6,z+6,3,2),(x-s*11,h+2,z+7,.81,.93)],'ice')
            for i in range(3):
                m.box(b,(x-s*(5+i*4),h+9-i*.9,z+5),(2.7,3.14,2.77),'snow',
                      (7,0,31+i*11),top=.52,v=1)


def swell(m,actions):
    def tide(t,grip_time,a,b,delta,angle,alt):
        p=echo(m,actions[2],grip_time)
        rise(p,alt,-alt*.57)
        for s,side in sides():
            locate(p,'omen_crest_'+side,vec(s*(8+delta),4.61*max(.35,a if s<0 else b),-8),rot((0,-s*angle,0)),a if s<0 else b)
        return t,p
    return stage(m,tide(0,-29,.31,.16,0,26,1),tide(13,-19,1.16,.41,8,7,3),
                 tide(24,-9,.67,1.11,9,-9,6),tide(34,0,1.04,.97,11,-14,8),
                 tide(44,50,1.31,1.29,11,0,11),tide(54,50,.91,.89,16,6,5),
                 tide(63,-29,.28,.16,23,19,0),tide(69,-29,0,0,26,28,0))


def bargain(m):
    from .details import disk
    for i in range(3):
        b=m.bone('omen_obol_'+str(i))
        disk(m,b,(0,0,0),3.57,1.17,'bronze',steps=10)
        m.box(b,(0,0,.79),(4.97,4.97,.41),'gilt',
              painted=stamp('..*../*.*.*/.***./..*../.***.','ink','spirit'))


def toll(m,actions):
    # Three obols leave the chain, fall one by one and vanish into the ground.
    def fee(t,slot,key,angle):
        p=echo(m,actions[slot],key)
        p.aim('obols',rot((11,0,angle)))
        r,start=p.world('obols')
        origin=start+r@vec(2.87,-10.01,4.41)
        for i in range(3):
            u=smooth(7+i*9,38+i*9,t)
            pos=origin*(1-u)+vec(-19+16*i,4,16)*u+vec(0,21,3)*sin(pi*u)
            locate(p,'omen_obol_'+str(i),pos,rot((-241*u,31*i,16*i)),
                   smooth(4+i*9,12+i*9,t)*(1-smooth(36+i*9,42+i*9,t)))
        return t,p
    return stage(m,fee(0,1,-14,14),fee(8,2,-27,8),fee(15,2,-9,13),fee(24,2,-17,27),
                 fee(32,2,-17,7),fee(40,2,-9,12),fee(49,2,8,29),fee(57,2,0,17),fee(66,2,47,3))


def sky(m,actions):
    def fly(t,slot,key,x,y,z,yaw,bank,wings,light):
        p=echo(m,actions[slot],key)
        p.joints['soar']=(0,-18,0)
        locate(p,'eagle',vec(x,y,z),rot((9,yaw,bank)),1.24-.24*smooth(38,69,t))
        for s,side in sides():
            p.joints[side+'_wing']=offset(m,side+'_wing',(wings*.13,-s*wings*.13,s*wings))
        tool=p.local('weapon')
        p.joints['weapon']=(*tool[:3],0,0,0,light)
        return t,p
    return stage(m,
        fly(0,1,-21,-21,56,-23,54,24,-13,.16),
        fly(9,1,-21,-14,64,-17,44,19,33,.29),
        fly(16,2,-13,0,69,-6,51,13,-21,.64),
        fly(23,2,22,14,68,4,39,7,23,.93),
        fly(31,2,22,27,61,11,31,-11,-19,1.14),
        fly(39,2,-21,30,54,13,16,-14,31,.96),
        fly(46,2,-21,29,49,11,-13,-23,-29,.96),
        fly(54,2,-6,26,43,9,-26,-17,21,1),
        fly(62,2,-21,21,42,6,-21,-9,-18,1),
        fly(69,1,-21,19,41,4,-13,6,13,1))


def snakes(m,actions):
    def lift(t,c,h,arms,elbows,turn,arch,yaw):
        p=body(m,c,h,arms[0],arms[1],elbows)
        for i in range(9):
            b='snake_'+str(i)
            s=(-1)**(i+1)
            u=smooth(8+i*2,24+i*2,t)
            flutter=sin(i*1.17+t*.19)
            p.joints[b]=offset(m,b,(47*(1-u)+arch*u,s*yaw+flutter*11,12*s*flutter,0,0,0,.41+.59*u))
            n='viper_'+str(i)
            p.joints[n]=offset(m,n,(-arch*.69-9*flutter,-s*yaw*.81,4*s))
        return t,rise(p,0,0,turn)
    return stage(m,
        lift(0,(21,3,-4),(29,-3,7),((-19,7,11),(-21,9,-16)),(-23,-14),113,0,7),
        lift(14,(13,-29,6),(7,-36,11),((-37,11,13),(-17,-4,24)),(-11,-28),87,-7,11),
        lift(25,(6,-26,4),(-4,-21,7),((-26,9,-19),(-27,-3,18)),(-19,-24),38,-13,-11),
        lift(33,(7,14,9),(-6,13,-11),((-37,13,-29),(-49,11,6)),(-8,-11),-11,-21,19),
        lift(44,(-9,11,-7),(-23,-3,7),((-53,9,-31),(-21,4,29)),(7,-14),-6,-37,24),
        lift(53,(9,1,-3),(7,2,4),((-8,-4,9),(-32,13,-6)),(-39,-28),0,3,6),
        lift(65,(6,-13,6),(4,11,-7),((-26,6,-14),(-41,9,11)),(-11,-7),0,-19,-7))


def labyrinth(m,actions):
    def glare(t,c,h,r,axe,l,bend,tail,leg):
        p=body(m,c,h,None,l,(0,bend),tail=(8,tail,6))
        grip(p,'weapon',r,axe,(-27,23,-3))
        p.joints['left_leg']=offset(m,'left_leg',(-leg,leg*.27,leg*.11,0,.16*leg,0))
        p.joints['left_knee']=offset(m,'left_knee',leg*.91)
        return t,p
    return stage(m,
        glare(0,(37,-21,3),(26,11,-3),(-21,23,1),(3,13,19),(-39,12,-7),-16,9,0),
        glare(16,(11,6,-3),(-4,39,13),(-16,29,9),(19,7,14),(-46,7,21),-14,-34,3),
        glare(24,(16,-29,4),(1,-22,-9),(-24,23,-3),(11,7,21),(-29,13,-17),-31,29,13),
        glare(33,(29,-16,8),(21,-6,3),(-23,21,4),(-4,0,13),(-34,13,7),-21,-9,46),
        glare(38,(39,-7,3),(24,1,4),(-19,22,7),(3,11,24),(-12,4,11),-29,36,0),
        glare(45,(29,-16,8),(21,-6,3),(-23,21,4),(-4,0,13),(-34,13,7),-21,-9,41),
        glare(50,(39,-7,3),(24,1,4),(-19,22,7),(3,11,24),(-12,4,11),-29,36,0),
        (61,echo(m,actions[1],-24)),(67,echo(m,actions[2],-13)))


def anvil(m):
    p=m.bone('omen_anvil',(-4,0,30))
    m.box(p,(-4,2,30),(19,4,11),'pitch',top=.72,style='rivet')
    m.box(p,(-4,6,30),(11,6,8),'iron',bottom=.81,style='rivet')
    m.box(p,(-4,10,30),(22,5,11),'steel',bottom=.79,style='armor')
    m.beam(p,(6,10,30),(16,11,30),7.61,4.17,'iron',top=.34)
    m.box(p,(-4,12.76,30),(15,1.07,5.91),'copper',style='rim')
    m.box(p,(-4,13.42,30),(13,1.04,4.74),'ember',style='shine')
    for s,side in sides():
        b=m.bone('omen_spark_'+side)
        for i in range(5):
            m.box(b,(s*(3+1.1*i),4*i,2*i-4),(1.2,2+i*.71,1.2),
                  'sun' if i%2 else 'ember',(i*13,0,-s*(13+i*11)),top=.34)


def forge(m,actions):
    def work(t,c,h,w,turn,hand,lit,scale):
        p=stance(m,c,h)
        grip(p,'weapon',w,turn,(-29,27,-4))
        grip(p,'boulder',hand,(0,0,0),(29,27,-4))
        p.joints.pop('boulder')
        p.joints['pupil']=(0,0,0,-1.34+.91*lit,-.7+.83*lit,0)
        locate(p,'omen_anvil',vec(-4,0,31),rot((0,0,0)),scale)
        for s,side in sides():
            locate(p,'omen_spark_'+side,vec(-4+s*(7+11*lit),14+lit*6,31),
                   rot((11,14*s,-s*lit*19)),lit)
        return p
    raised=((-4,11,3),(-11,4,6),(-14,37,11),(49,11,6),(21,21,11))
    ready=((17,17,-3),(7,3,-7),(-9,33,16),(74,4,9),(21,19,6))
    touch=((29,21,4),(19,0,-3),(-4,20.32,16.63),(90,0,0),(19,17,11))
    return track(m,work,(0,(*touch,0,1)),(13,(*raised,0,1)),(19,(*ready,0,1)),
                 (22,(*touch,.01,1)),(25,(*touch,.79,1)),(33,(*raised,0,1)),
                 (39,(*ready,0,1)),(42,(*touch,.01,1)),(45,(*touch,1,1)),
                 (52,(*ready,0,.71)),(58,(*raised,0,.31)),(66,(*ready,0,0)))


scenes={'ares':war,'athena':wisdom,'poseidon':swell,'hades':toll,'zeus':sky,
        'medusa':snakes,'minotaur':labyrinth,'cyclops_smith':forge}
