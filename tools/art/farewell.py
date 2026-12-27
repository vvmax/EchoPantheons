"""Defeat during the native twenty ticks, without moving the hit box.
Knights lower a knee, robed spirits withdraw, insects roll, animals crouch.
All poses use the actor's actual leg lengths and resting weapon direction."""
from .motion import Pose, Take, offset, rot, smooth, euler
import numpy as np

KNEEL=set("""thor loki tyr odin draugr_jarl mountain_troll valkyrie_trial veles stribog
dazhbog perun leshy vodyanoy fujin raijin susanoo oni_chieftain daitengu kappa_elder
anubis sobek sekhmet set embalmed_guardian ares athena poseidon hades zeus medusa
minotaur cyclops_smith""".split())
VANISH=set("""hel frost_wight mokosh poludnitsa nav_shadow tsukuyomi amaterasu hitodama
yuki_onna ra sand_wraith nameless echo_sentry karakasa_obake""".split())
CROUCH={'sphinx_guardian','runic_wolf','nile_crocodile'}
SHELL={'solar_scarab','scarab_cluster','rune_leech'}
SMALL={'sacred_owl','temple_ibis','northern_raven','kodama','domovoy','forest_lesser','polevik'}
PROPS={'weapon','knife','key','club','shield','bow','hammer','grain','bobbin','oak'}

def shape(m):
    # Exclude sockets and effects that are never visible in the rest pose.
    hidden=set()
    active={}
    for b,(parent,p,angle,faces) in m.bones.items():
        if parent in hidden or b in ('hound','kite','sleipnir','herd','balance','glare','loosed','nocked','spit','boulder','sun_ball','scout_0','scout_1','thunder_sign') or \
                b.startswith(('orochi_','wyrm_','chip_','pit_','omen_','chime_','cerberus_')):
            hidden.add(b)
        elif faces:
            active[b]=np.vstack([v for v,i in faces])
    return active

def floor(pos,active,keys):
    low=1e3
    for b in keys:
        if b not in active:continue
        r,t=pos.world(b)
        low=min(low,t[1]+np.min(active[b]@r[1]))
    return low

def farewell(m):
    key=m.id
    take=Take(m,0).key(0,{})
    active=shape(m)
    rest=floor(Pose(m),active,active)
    props=set(m.bones)&PROPS
    sign=1 if key in ('thor','ares','raijin','vodyanoy','odin','polevik','kappa_elder','minotaur',
                      'dazhbog','stribog','hades','sekhmet','mountain_troll','draugr_warrior','satyr','dvergr_smith') else -1
    times=(3,5,6,7,7.75,8.5,9.25,10,11.5,13,16,20) if key in SHELL else (3,5,6,7,8.5,10,11.5,13,16,20)
    for t in times:
        impact=max(0,1-abs(t-3)/4)
        kneel=smooth(3,13,t)
        bow=smooth(4,16,t)
        settle=smooth(14,20,t)
        pos=Pose(m)
        j=pos.joints
        def add(name,*deltas):
            if name in m.bones:j[name]=offset(m,name,deltas)
        def towards(name,angle,weight):
            if name in m.bones:
                j[name]=m.bones[name][2]*(1-weight)+np.array(angle)*weight
        turn=sign*9*impact
        pitch=yaw=roll=0
        scale=1
        lift=0
        add('head',-18*impact+25*bow,turn*.7,6*bow*sign)
        add('chest',-9*impact+16*bow,turn,-turn*.4+6*bow*sign)
        add('cloak',11*impact-8*bow)
        add('jaw',18*impact+6*bow)
        for side,s in (('left',1),('right',-1)):
            add(side+'_arm',13*impact-18*bow,s*4*bow,s*(11*impact-6*bow))
            add(side+'_elbow',-8*impact+12*bow)
            add(side+'_wing',14*bow,-s*14*bow,-s*(19*impact+8*bow))
        if key in KNEEL:
            # One knee to the ground, the other shin planted. Heavy props
            # counter-rotate independently of the collapsing shoulder.
            for s,side in ((-1,'right'),(1,'left')):
                down=sign==s
                towards(side+'_leg',(10 if down else -79,s*15,s*10),kneel)
                towards(side+'_knee',(79 if down else 83,0,-s*6),kneel)
            if key=='fujin':
                for arm in ('right_arm','right_elbow','left_arm','left_elbow'):j[arm]=m.bones[arm][2]
            if key=='thor':add('right_arm',-3*impact-21*bow,12*bow,-23*bow)
            if key=='odin':
                for bird in ('hugin','munin'):
                    add(bird,19*bow)
                    for side,s in (('left',1),('right',-1)):add(bird+'_'+side+'_wing',-12*bow,0,45*s*bow)
            if key=='kappa_elder':add('bowl_water',-30*bow)
            if key=='medusa':
                for b in m.bones:
                    if b.startswith('snake_'):add(b,38*bow)
            add('cloak',11*impact-29*kneel)
            if key=='mountain_troll':add('right_elbow',-8*impact-44*bow)
            if key=='minotaur':add('right_elbow',-8*impact-2*bow)
            for prop in sorted(props):
                # Prevent a large axe, shield or spear rotating through the
                # legs as the chest folds. Ease the butt or blade along the floor.
                direction=m.bind(prop)[0]
                angle={'anubis':57,'odin':52,'dazhbog':51,'athena':49,'sekhmet':51,'minotaur':57,
                       'thor':-21,'mountain_troll':25}.get(key,43)
                if prop in ('shield','knife'):angle=16
                tilt=-11*impact+angle*kneel
                pos.aim(prop,rot((tilt,0,sign*10*bow))@direction)
        elif key in VANISH:
            for side,s in (('left',1),('right',-1)):
                add(side+'_arm',-8*impact-25*bow,17*s*bow,s*(28*impact+31*kneel))
                add(side+'_furisode',11*bow,-7*s*bow,-s*22*kneel)
            for b in m.bones:
                if b.startswith(('train_','shroud_','spoke_')):add(b,-17*bow,0,14*bow)
            add('halo',0,0,-65*bow)
            add('sun',0,0,37*bow)
            if key=='ra':add('barge',-8*kneel,0,17*bow)
            yaw=sign*(19*bow+46*settle)
            pitch=-8*impact
            scale=1-.18*kneel-.78*settle
            lift=m.height*(.21*kneel+.42*settle)
        elif key in CROUCH:
            add('head',-16*impact+14*bow,turn,28*sign*bow)
            add('chest',-7*impact+5*bow,turn*.3,8*sign*bow)
            for s,side in ((-1,'right'),(1,'left')):
                add(side+'_arm',-48*kneel,0,s*21*kneel)
                add(side+'_elbow',35*kneel)
                add(side+'_leg',33*kneel,0,s*16*kneel)
                add(side+'_knee',-28*kneel)
                add(side+'_plate',-27*kneel,0,s*21*bow)
            add('tail',-24*impact+15*bow,-17*bow)
        elif key in SHELL:
            for b in m.bones:
                if 'coxa_' in b or 'claw' in b:add(b,-60*bow)
                if b.startswith('bug_'):add(b,13*bow,18*sign*bow,18*bow)
                if b.startswith('segment_'):add(b,-18*bow,20*bow)
            roll=sign*(162*kneel+18*settle)
            pitch=-12*impact+4*bow
        elif key in SMALL:
            add('bird',-14*impact+19*bow)
            add('bird_gaze',28*bow,0,-12*bow)
            roll=-7*impact-13*bow
            pitch=9*kneel
            scale=1-.1*kneel-.84*settle
            lift=.22*m.height*settle
        else:
            roll=sign*(-8*impact+72*kneel+7*bow)
            pitch=-6*impact-14*kneel
            for side,s in (('left',1),('right',-1)):
                add(side+'_leg',-19*kneel,s*9*bow,s*7*bow)
                add(side+'_knee',28*kneel)
                add(side+'_arm',9*impact-32*bow,0,-s*16*bow)
        j['root']=(pitch,yaw,roll)
        if key in ('tomb_sentinel','spartoi_warrior','draugr_archer','dvergr_smith','draugr_warrior'):
            prop,tilt={
                'tomb_sentinel':('shield',(90,-19,0)),
                'spartoi_warrior':('shield',(90,-22,0)),
                'draugr_archer':('bow',(0,90,-90)),
                'dvergr_smith':('weapon',(-20,0,69)),
                'draugr_warrior':('weapon',(21,0,70))}[key]
            # Lay the shield along the ground, or roll the axe clear of
            # the fallen body. Interpolate through the wrist's local frame.
            parent=pos.world(m.bones[prop][0])[0]
            prev=m.bones[prop][2]
            j[prop]=prev+(euler(parent.T@rot(tilt),prev)-prev)*kneel
        # Re-anchor the lowest solid point in the model. Long weapons
        # should rest against the ground before the body rolls onto them.
        lowest=floor(pos,active,active)
        height=lift+scale*(rest-lowest)
        j['root']=(pitch,yaw,roll,0,height,0,scale)
        take.key(t,j)
    return take
