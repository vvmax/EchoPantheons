"""Dawn under the twin pylons and the weighing of the heart."""
from math import sin,cos,pi
from .contact import grip, stance, body, offset, locate, vec, rot, smooth
from .arrival import echo, stage, rise
from .armory import sides, stamp


def heart(m,actions):
    def weigh(t,slot,key,angle,scale,distance):
        p=echo(m,actions[slot],key)
        locate(p,'balance',vec(distance,0,4),rot((0,-15,0)),scale)
        p.joints['balance_arm']=(0,0,angle)
        for side in ('left','right'):
            p.joints[side+'_scale']=(0,0,-angle)
        return t,p
    # The scale pans pivot against the beam to stay level, even in the
    # overshoot. No player or heart has been selected yet.
    return stage(m,weigh(0,1,-22,-9,.24,24),weigh(12,2,-16,11,.76,32),
                 weigh(22,3,21,17,.88,36),weigh(33,3,51,-13,.88,36),
                 weigh(41,3,21,7,.88,36),weigh(48,1,-22,-3,.88,36),
                 weigh(53,1,-22,0,.88,36),weigh(61,1,-11,0,.53,33),
                 weigh(69,2,-27,0,0,31))


def river(m):
    # A crocodile's two curtains of spray, separate from the water marks
    # laid by the actual battle. One narrow pale cap on each crest.
    for s,side in sides():
        p=m.bone('omen_flood_'+side,(s*11,0,1))
        m.box(p,(s*14,.81,4),(18,1.56,17),'ocean',(0,s*21,0),top=(.81,.91))
        for i in range(4):
            x=s*(7+i*3.67)
            z=11-6.21*i
            h=7+i*5.31
            m.link(p,[(x,1.11,z,6.11,9.34),(x+s*3,h*.61,z,5.87,8.57),
                      (x+s*6,h,z+1,3.98,7.46),(x+s*9,h-1.6,z+3,1.61,4.71)],
                   'ocean' if i%2 else 'verdigris',style='scale',detail=.71)
            m.beam(p,(x+s*4,h*.82,z+4),(x+s*7,h+1,z+4),1.68,3.11,'ice',top=.72)
            m.box(p,(x+s*10,h+2,z+5),(1.72,3.97,1.61),'ice',(13,0,-s*44),top=.52)
            m.box(p,(x+s*7,h+3.45,z+1),(1.41,1.41,1.41),'snow',(0,0,45))


def breach(m,actions):
    def jaw(t,gaze,c,j,where,spear,arm,elbow,tail,spread,size,turn):
        p=body(m,c,gaze,None,arm,(0,elbow),jaw=j,tail_0=(2,tail,0),tail_1=(-3,tail*.31,0))
        grip(p,'weapon',where,spear,(-23,19,-4))
        for s,side in sides():
            locate(p,'omen_flood_'+side,vec(s*(6+spread),.45*size,7-spread*.41),rot((0,s*turn,0)),size)
        return t,p
    return stage(m,
        jaw(0,(22,-23,-7),(29,-21,6),4,(-19,22,4),(19,17,14),(-21,9,13),-23,14,0,.52,0),
        jaw(13,(9,-7,4),(25,1,-6),7,(-13,24,17),(14,6,9),(-41,6,-3),-16,24,4,1.09,7),
        jaw(23,(-7,19,6),(11,24,8),14,(-8,29,19),(31,17,21),(-39,9,-14),-9,-27,6,1.39,14),
        jaw(34,(-31,11,-7),(-7,11,7),52,(-19,37,8),(3,6,29),(-52,16,27),-26,-11,11,1.5,31),
        jaw(44,(-26,2,6),(-2,-6,9),44,(-21,34,11),(14,9,18),(-27,-9,16),-11,13,16,.91,47),
        jaw(53,(9,-7,-3),(21,-9,4),2,(-17,23,11),(26,14,7),(-14,11,17),-31,-34,19,.39,61),
        jaw(63,(3,6,1),(14,-16,1),3,(-14,24,9),(31,11,9),(-16,7,3),-13,6,21,0,69))


def huntress(m,actions):
    def gaze(t,c,h,hand,spear,claw,elbow,jaw,tail,light):
        p=body(m,c,h,None,claw,(0,elbow),cloak=9+c[0]*.71,tail=(4,tail,0),jaw=jaw)
        grip(p,'weapon',hand,spear,(-19,26,-6))
        p.joints['sun']=(0,0,t*2,0,0,0,light)
        return t,p
    return stage(m,
        gaze(0,(24,-31,-7),(19,-24,8),(-21,24,3),(18,17,34),(-13,8,-39),-39,2,13,.44),
        gaze(14,(16,-17,6),(3,-33,-3),(-17,28,1),(16,7,26),(-43,11,-31),-33,6,-37,.71),
        gaze(23,(8,13,-4),(4,31,9),(-13,27,17),(14,7,16),(-61,3,-14),-13,3,24,.87),
        gaze(32,(2,11,7),(-12,11,3),(-13,31,16),(2,0,14),(-43,16,18),-19,13,-17,1.02),
        gaze(38,(-12,-7,3),(-31,-7,9),(-16,39,7),(-3,6,21),(-63,17,29),-14,36,23,1.39),
        gaze(46,(-9,-16,-7),(-23,3,6),(-18,37,4),(24,-11,27),(-33,4,39),-19,29,39,1.26),
        gaze(53,(4,9,4),(4,2,-7),(-13,26,13),(27,16,14),(-28,3,17),-41,7,-13,1.13),
        gaze(67,(11,16,4),(6,-13,-3),(-14,24,9),(31,11,24),(-13,12,16),-17,2,9,1))


def mirage(m):
    # Six separate basalt and sandstone splinters, the glyph faces inwards.
    for i in range(6):
        b=m.bone('omen_shard_'+str(i))
        m.box(b,(0,0,0),(5.7,16,4.6),'sand' if i%2 else 'basalt',
              (0,0,8),top=(.77,.73),bottom=(.67,.76),style='ash')
        m.box(b,(0,9.13,0),(4.34,4.36,3.64),'bronze',(0,0,8),top=.14)
        m.box(b,(0,0,2.24),(4.53,10.34,.76),'pitch',(0,0,8),
              painted=stamp('...*./..**./..*../.***./..*../.*.*./*...*','gilt','ember'))


def dust(m,actions):
    def storm(t,slot,key,size,alt,yaw):
        p=echo(m,actions[slot],key)
        rise(p,0,0,yaw)
        for i in range(6):
            a=pi*(i/3+t/51)
            r=21+3.17*sin(i*9+t*.17)
            y=11+alt+sin(a*2)*4.37
            locate(p,'omen_shard_'+str(i),vec(r*sin(a),y,r*cos(a)),
                   rot((i*9,180*a/pi,24 if i%2 else -16)),size*(1 if i%2 else .81))
        return t,p
    return stage(m,storm(0,3,-31,.42,0,-29),storm(11,3,-22,.87,3,-13),
                 storm(22,3,-14,1.04,7,21),storm(32,3,-5,1.12,12,7),
                 storm(41,3,-5,.93,21,-4),storm(49,3,-22,.72,27,-11),
                 storm(58,3,7,.39,33,-7),storm(65,3,7,0,37,0))


def dawn(m,actions):
    def sail(t,slot,key,x,y,z,yaw,roll,wing,light):
        p=echo(m,actions[slot],key)
        rise(p,y,z,yaw,x,1,0,roll)
        for s,side in sides():
            p.joints[side+'_wing']=offset(m,side+'_wing',(wing*.39,-s*wing*.51,s*wing))
        p.joints['sun']=(0,0,0,0,0,0,light)
        return t,p
    return stage(m,
        sail(0,3,-37,17,14,-16,-112,7,-16,.34),
        sail(13,3,24,9,9,-11,-67,-7,-14,.63),
        sail(25,1,-21,-4,7,-6,-21,-9,9,.86),
        sail(33,3,-14,-8,13,-2,7,-3,34,1.09),
        sail(43,3,-5,-4,16,1,19,6,55,1.33),
        sail(54,3,0,0,7,3,9,3,43,1.24),
        sail(63,1,-21,0,2,1,-7,0,21,1.09),
        sail(70,1,-21,0,0,0,-4,0,9,1))


def linen(m,actions):
    def loosen(t,c,h,w,angle,l,flow,fan):
        p=stance(m,c,h)
        grip(p,'loose_wrap_1',l,(0,0,0),(21,27,-6))
        grip(p,'weapon',w,angle,(-19,23,1))
        for i in range(-1,2):
            p.aim('loose_wrap_'+str(1+i),rot((flow+9*i,13*i,fan+8*i)))
        return t,p
    return stage(m,
        loosen(0,(8,0,1),(31,0,0),(3,29,16),(1,3,-39),(-4,28,14),9,-21),
        loosen(17,(8,0,1),(27,0,0),(3,29,16),(1,3,-39),(-4,28,14),7,-23),
        loosen(22,(6,3,-7),(2,-21,11),(0,29,18),(3,6,-27),(-2,33,16),14,-9),
        loosen(34,(-6,-19,-4),(-16,6,7),(-18,34,3),(2,6,34),(17,39,11),41,31),
        loosen(43,(7,16,9),(9,17,6),(-13,31,13),(31,16,13),(21,26,7),-46,49),
        loosen(53,(2,7,-6),(4,16,3),(-14,29,14),(11,7,13),(16,36,11),13,-39),
        loosen(62,(13,-23,4),(6,3,3),(-17,23,3),(37,14,26),(6,29,18),-14,19),
        (69,echo(m,actions[2],-21)))


def veil(m):
    for s,side in sides():
        b=m.bone('omen_wing_'+side,(s*4,17,1))
        for j in range(5):
            x=s*(37-j*2.7)
            y=26-j*2.9
            z=4-j*4.7
            m.beam(b,(s*4,17,1-j),(x,y,z),4.81,4.76,'ice' if j%2==0 else 'ocean',
                   style='plume',top=(.33,.23),detail=.81)
            m.beam(b,(s*11,18,3-j*1.46),(x-s*2.76,y+.33,z+1.66),
                   .94,1.31,'gilt',top=.45)


def unfurl(m,actions):
    def beat(t,open_jaw,flare,alt,bank):
        p=stance(m,(4,0,0),(-9-alt,3,4),right_jaw=(0,-open_jaw,open_jaw*.37),
                 left_jaw=(0,open_jaw,-open_jaw*.37))
        for s,side in sides():
            p.joints[side+'_elytron']=offset(m,side+'_elytron',(flare*.96,-s*flare*.54,s*flare*.11))
            p.joints['omen_wing_'+side]=(4,0,s*bank,0,0,0,smooth(11,42,flare))
            for i in range(3):
                p.joints[side+'_coxa_'+str(i)]=(alt*(1-i),s*alt,s*alt*.81)
                p.joints[side+'_tibia_'+str(i)]=offset(m,side+'_tibia_'+str(i),(0,s*alt,s*alt*1.4))
        return t,rise(p,alt,-alt*.31,-alt*.81)
    beats=[beat(0,-11,1,0,0),beat(11,16,3,0,6),beat(19,31,28,0,27)]
    for i in range(10):
        alt=(5,9,11,13,13,11,9,8,7,3)[i]
        beats.append(beat(24+i*3,26-i*2,46,alt,38 if i%2 else -16))
    beats.extend([beat(56,19,27,0,27),beat(63,3,9,0,3),beat(69,-9,3,0,0)])
    return stage(m,*beats)


def riddle(m,actions):
    def look(t,c,g,paw,tail,plate):
        p=stance(m,c,g,tail=(3,tail,0))
        for s,side in sides():
            p.joints[side+'_plate']=offset(m,side+'_plate',(0,s*plate*.39,s*plate))
        if paw:
            side='left' if paw>0 else 'right'
            p.joints[side+'_arm']=offset(m,side+'_arm',-abs(paw))
            p.joints[side+'_elbow']=offset(m,side+'_elbow',abs(paw)*.47)
        return t,p
    watch=look(0,(6,0,0),(21,0,0),0,0,0)
    return stage(m,watch,(14,watch[1]),look(22,(4,0,0),(4,-37,-11),0,26,4),
                 look(31,(3,2,1),(-3,24,7),0,-24,17),
                 look(42,(-11,1,4),(-14,4,-3),49,31,41),
                 look(51,(-8,1,1),(-4,7,-7),36,17,34),
                 look(60,(4,0,0),(13,1,1),0,-9,17),look(68,(1,-3,3),(2,9,-9),0,16,3))


scenes={'anubis':heart,'sobek':breach,'sekhmet':huntress,'set':dust,'ra':dawn,
        'embalmed_guardian':linen,'solar_scarab':unfurl,'sphinx_guardian':riddle}
