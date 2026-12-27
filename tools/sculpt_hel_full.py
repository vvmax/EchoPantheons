#!/usr/bin/env python3
"""Complete Hel sculpt, keeping the approved skin/nose and the established rig."""
import math
import numpy as np

from hel_mesh import loft,tube,oval,patch,bowl
from sculpt_hel import nose


def arc(x,y,z,rx,ry,n=16):
    return [(x+rx*math.cos(j*math.tau/n),y+ry*math.sin(j*math.tau/n),z) for j in range(n)]+[(x+rx,y,z)]


def face(m):
    b='head'
    # Rounded rectangular sections retain the familiar broad head, without the
    # stretched oval proportions of the rejected earlier experiment.
    loft(m,'sculpted cranium',b,[
        (-6.55,4.5,4.3,0,.08,0),(-6.23,5.55,5.0,0,.06,0),
        (-5.65,5.85,5.2,0,.03,0),(-4.8,5.8,5.2,0,0,0),
        (-3.8,5.65,5.07,0,0,0),(-2.9,5.5,5.04,0,0,0),
        (-1.9,5.12,4.96,0,0,0),(-.85,4.30,4.35,0,.02,0),
        (-.08,3.25,3.3,0,.16,0)],'skin',sides=24,power=3.8,split=True)
    nose(m)  # The approved 0.2.3 surface is reused without altering a vertex.
    # Living eye: a convex almond with fine curved lids and a small round iris.
    outline=[(.69,-3.85,-2.58),(.88,-4.03,-2.62),(1.20,-4.10,-2.64),
             (1.58,-4.04,-2.60),(1.89,-3.84,-2.50),(1.60,-3.65,-2.58),
             (1.22,-3.61,-2.65),(.88,-3.69,-2.63)]
    bowl(m,'living eye',b,outline,(1.26,-3.84,-2.73),'eye')
    oval(m,'living iris',b,(1.25,-3.84,-2.746),(.145,.19,.032),'gem',12,6)
    oval(m,'living pupil',b,(1.25,-3.84,-2.779),(.062,.125,.015),'cloth_dark',10,6)
    tube(m,'living upper eyelid',b,outline[:5],[.055,.09,.105,.09,.045],'skin',sides=8,steps=2)
    tube(m,'living lower eyelid',b,[outline[0]]+outline[:3:-1],[.04,.06,.07,.06,.04],
         'skin',sides=8,steps=2)
    tube(m,'soft eyebrow',b,[(.79,-4.36,-2.56),(1.14,-4.46,-2.60),(1.54,-4.43,-2.55),
         (1.86,-4.32,-2.43)],[.035,.065,.058,.02],'cloth_dark',sides=8,steps=2,depths=.04)
    # Lips have a gentle curved volume and a narrow recessed seam.
    tube(m,'living upper lip',b,[(.21,-1.71,-2.49),(.46,-1.79,-2.53),(.69,-1.75,-2.55),
         (.93,-1.79,-2.51),(1.20,-1.71,-2.40)],[.02,.055,.065,.05,.015],'skin',sides=8,steps=2,depths=.05)
    tube(m,'living lower lip',b,[(.24,-1.69,-2.49),(.56,-1.57,-2.55),(.87,-1.57,-2.53),
         (1.17,-1.70,-2.42)],[.018,.075,.067,.018],'skin',sides=8,steps=2,depths=.055)
    tube(m,'living mouth shadow',b,[(.25,-1.70,-2.515),(.70,-1.69,-2.572),
         (1.17,-1.70,-2.435)],[.012,.026,.012],'leather',sides=6,steps=3,depths=.012)
    # Anatomical orbital opening and connected cheek/jaw contours on the dead side.
    orbit=[(-2.12,-3.85,-2.44),(-1.98,-4.30,-2.55),(-1.55,-4.48,-2.65),
           (-.99,-4.38,-2.70),(-.62,-4.03,-2.73),(-.69,-3.55,-2.72),
           (-1.08,-3.28,-2.68),(-1.66,-3.22,-2.57),(-2.02,-3.46,-2.47)]
    bowl(m,'deep dead orbit',b,orbit,(-1.34,-3.86,-2.59),'cloth_dark')
    tube(m,'dead upper orbital arch',b,orbit[:5],
         [.09,.13,.15,.12,.065],'rune',sides=10,steps=2)
    tube(m,'bone lower orbital ridge',b,orbit[4:]+[orbit[0]],
         [.055,.07,.09,.10,.08,.06],'eye',sides=10,steps=2)
    oval(m,'cold recessed eye',b,(-1.32,-3.86,-2.64),(.11,.09,.025),'rune',10,6)
    tube(m,'temple bone',b,[(-2.43,-4.62,-1.76),(-2.39,-4.07,-2.13),
         (-2.30,-3.42,-2.30),(-2.08,-2.86,-2.47)],[.16,.20,.19,.10],'eye',sides=10,steps=3)
    tube(m,'zygomatic arch',b,[(-2.25,-3.35,-2.31),(-2.05,-2.91,-2.54),
         (-1.50,-2.76,-2.72),(-.72,-2.84,-2.69)],[.09,.13,.12,.055],'eye',sides=10,steps=3)
    nasal=[(-.58,-3.02,-2.58),(-.32,-3.12,-2.61),(-.17,-2.66,-2.66),(-.58,-2.49,-2.59)]
    bowl(m,'nasal hollow',b,nasal,(-.40,-2.79,-2.61),'cloth_dark')
    mouth=[(-2.0,-1.93,-2.44),(-1.47,-2.02,-2.64),(-.35,-1.95,-2.69),
           (-.25,-1.23,-2.66),(-1.40,-1.19,-2.60),(-1.94,-1.37,-2.42)]
    bowl(m,'dead mouth shadow',b,mouth,(-1.10,-1.61,-2.66),'cloth_dark')
    tube(m,'mandible bone',b,[(-2.36,-2.53,-2.04),(-2.30,-1.73,-2.22),
         (-1.86,-1.07,-2.52),(-1.02,-.96,-2.65),(-.24,-1.08,-2.63)],
         [.11,.17,.20,.20,.085],'eye',sides=12,steps=3)
    for j in range(5):
        x=-.46-j*.32
        loft(m,'rounded tooth',b,[(-1.87,.19,.19,x,-2.71,0),(-1.76,.25,.25,x,-2.73,0),
             (-1.46,.24,.24,x,-2.73,0),(-1.39,.18,.19,x,-2.71,0)],'eye',sides=10,power=2.8)
    # Small shaped ear is mostly framed by the dark side hair.
    oval(m,'living ear',b,(2.80,-3.3,.02),(.32,.74,.39),'skin',12,7)


def hair_and_crown(m):
    b='head'
    loft(m,'hair scalp',b,[(-6.85,2.9,3.2,0,.20,0),(-6.57,5.30,4.85,0,.18,0),
         (-6.14,6.03,5.5,0,.12,0),(-5.72,6.04,5.50,0,.10,0)],'cloth_dark',sides=32,power=3.2)
    backing=[]
    for y,rx,rz in [(-6.0,2.98,2.70),(-4.0,3.12,2.82),(-1.0,3.22,2.9),(2.4,3.27,3.02)]:
        row=[]
        for j in range(25):
            a=-1.55+j/24*3.1;s=math.sin(a);c=math.cos(a)
            row.append((math.copysign(abs(s)**(2/3.8),s)*rx,y,abs(c)**(2/3.8)*rz+.16))
        backing.append(row)
    patch(m,'hair continuous underlayer',b,backing,'cloth_dark',front=False,back=True)
    for j in range(9):
        a=(j-4)*math.pi/11
        x=math.copysign(abs(math.sin(a))**(2/3.8),math.sin(a))*2.83
        z=math.cos(a)**(2/3.8)*2.63+.04
        length=7.6+(j%3)*.75
        controls=[(x*.97,-5.95,z*1.02),(x*1.05,-3.7,z*1.05),(x*1.10,-.1,z*1.1),
                  (x*1.12,length-4,z*1.28),(x*1.04,length-2.7,z*1.35)]
        tube(m,'hair flowing back lock',b,controls,[.66,.72,.65,.40,.035],'cloth_dark',
             sides=10,steps=3,depths=[.35,.42,.40,.29,.03])
    for s in [-1,1]:
        for j in range(3):
            x=s*(2.55+j*.23)
            tube(m,'hair temple lock',b,[(x*.87,-5.6,-.72+j*.34),(x,-3.45,-.8+j*.36),
                 (x*1.04,-.4,-.50+j*.4),(x*.98,3.5+j*.8,.1+j*.4)],
                 [.47,.55,.45,.04],'cloth_dark',sides=10,steps=3,depths=[.32,.38,.32,.035])
    for j in range(3):
        tube(m,'hair swept fringe',b,[(-.25+j*.3,-6.23,-2.25),(.7+j*.35,-5.93,-2.60),
             (1.8+j*.23,-5.55+j*.12,-2.5),(2.45+j*.10,-5.12+j*.19,-1.93)],
             [.34,.48,.40,.025],'cloth_dark',sides=10,steps=3,depths=[.18,.24,.20,.02])
    circlet=[(math.sin(j*math.tau/32)*2.95,-6.13,math.cos(j*math.tau/32)*2.67+.08) for j in range(33)]
    tube(m,'ice circlet',b,circlet,.095,'steel_dark',sides=8,steps=1,caps=False)
    for j,h in enumerate([1.3,1.73,2.20,1.73,1.30]):
        x=(j-2)*1.04;z=-2.48+abs(j-2)*.11
        tube(m,'curved ice crown point',b,[(x,-6.15,z),(x*1.02,-6.15-h*.4,z-.02),
             (x*1.06,-6.15-h*.78,z+.03),(x*1.1,-6.15-h,z+.12)],
             [.19,.17,.11,.018],'steel',sides=8,steps=2,depths=[.18,.15,.09,.015])
        oval(m,'crown cold setting',b,(x,-6.13,z-.08),(.22,.22,.16),'steel_dark',10,6)


def clothes(m):
    loft(m,'tailored mourning bodice','chest',[
         (-.1,6.4,4.5,0,0,.005),(1.8,8.15,5.0,0,0,.01),
         (4.3,7.8,4.9,0,0,.014),(7.0,6.6,4.5,0,0,.02),
         (10.0,6.55,4.4,0,.05,.018)],'cloth_dark',sides=32,power=3.0,folds=10)
    loft(m,'living neck','chest',[(-1.2,2.45,2.7,0,0,0),(.45,2.8,2.95,0,0,0)],'skin',sides=20,power=2.7)
    # Rolled neckline follows the shoulders instead of two square pads.
    collar=[(math.sin(j*math.tau/24)*1.88,-.10+.16*math.cos(j*math.tau/24),
             math.cos(j*math.tau/24)*1.72) for j in range(25)]
    tube(m,'rolled mourning collar','chest',collar,.18,'cloth_dark',sides=8,steps=1,caps=False)
    loft(m,'full pleated burial gown','root',[
         (9.2,6.8,4.6,0,.04,.015),(11.0,8.15,5.1,0,.06,.025),
         (14.0,9.1,5.7,0,.13,.04),(18.0,9.9,6.35,0,.22,.055),
         (21.4,10.5,6.65,0,.3,.065),(23.4,10.8,6.8,0,.38,.06)],
         'cloth_dark',sides=64,power=2.9,folds=16,hem=.28)
    # Two restrained silver seam cords follow the front folds.
    for s in [-1,1]:
        tube(m,'gown silver seam','root',[(s*1.4,10.9,-2.54),(s*1.8,14.0,-2.91),
             (s*2.1,18,-3.19),(s*2.4,22.8,-3.39)],[.035,.04,.04,.035],'steel_dark',sides=6,steps=3)
    loft(m,'waist leather band','root',[(9.85,7.05,4.8,0,.04,0),(10.45,7.15,4.9,0,.04,0)],
         'leather',sides=32,power=3.0)
    # Mortuary lock, with rounded casing and a recessed keyhole.
    oval(m,'funerary lock','root',(0,10.16,-2.57),(.67,.65,.27),'gold_dark',16,8)
    tube(m,'lock shackle','root',[(-.31,9.87,-2.71),(-.28,9.38,-2.68),(0,9.24,-2.69),
         (.28,9.38,-2.68),(.31,9.87,-2.71)],.08,'steel_dark',sides=8,steps=3)
    oval(m,'lock keyhole','root',(0,10.05,-2.84),(.09,.12,.018),'cloth_dark',10,6)
    for s in [-1,1]:
        oval(m,'cloak silver brooch','chest',(s*3.05,.9,-2.43),(.56,.62,.24),'gold_dark',16,8)
        loop=arc(s*3.05,.9,-2.66,.43,.48,16)
        tube(m,'brooch rim','chest',loop,.045,'steel',sides=6,steps=1,caps=False)
    # One continuous cloak surface, with small waves and a curved hem.
    grid=[]
    for r in range(15):
        t=r/14;y=.35+t*21
        row=[]
        for j in range(25):
            u=j/24*2-1
            x=u*(3.65+1.45*t)
            z=.30+.8*t+.20*math.cos(u*math.pi*6)*(1+t*.5)+.13*u*u
            yy=y+(.48*(1-u*u)+.22*math.cos(u*math.pi*3) if r==14 else 0)
            row.append((x,yy,z))
        grid.append(row)
    patch(m,'flowing funeral cloak','cloak',grid,'cloth_dark',front=False,back=True)


def arms_and_legs(m):
    for side,s in [('right',-1),('left',1)]:
        arm=side+'_arm';fore=side+'_elbow';leg=side+'_leg';knee=side+'_knee'
        dead=side=='left';skin='rune' if dead else 'skin'
        loft(m,'rounded sleeve',arm,[(-.40,2.6,3.15,0,.1,0),(.45,3.45,3.75,0,.1,.018),
             (2.0,3.1,3.5,0,.05,.03),(4.0,2.65,3.1,0,0,.035),(5.25,2.6,3,0,0,.04)],
             'cloth_dark',sides=24,power=2.7,folds=8)
        oval(m,'elbow',fore,(0,.1,0),(1.16,.91,1.35),skin,16,8)
        loft(m,'anatomical forearm',fore,[(.05,2.35,2.7,0,0,0),(1.3,2.65,2.85,0,0,0),
             (2.8,2.3,2.55,0,0,0),(4.25,1.8,2.12,0,-.07,0)],skin,sides=20,power=2.6)
        for y in [1.0,3.3]:
            loft(m,'wrapped forearm band',fore,[(y-.18,2.63 if y<2 else 2.16,2.97 if y<2 else 2.53,0,0,0),
                 (y+.18,2.59 if y<2 else 2.10,2.93 if y<2 else 2.47,0,0,0)],'leather',sides=24,power=2.6)
        oval(m,'anatomical palm',fore,(0,4.85,-.03),(1.04,1.02,1.0),skin,16,8)
        for j in range(4):
            x=(j-1.5)*.46
            if dead:
                length=[1.75,2.20,2.35,1.9][j]
                controls=[(x,5.2,-.1),(x*1.04,5.8,-.22),(x*1.08,5.4+length,-.49),
                          (x*.95,5.5+length,-.89)]
                radii=[.21,.20,.15,.055]
            else:
                controls=[(x,5.1,-.15),(x,5.62,-.62),(x*.93,5.32,-1.02),(x*.88,4.82,-.86)]
                radii=[.23,.22,.18,.13]
            tube(m,'skeletal finger' if dead else 'curled living finger',fore,controls,radii,
                 'eye' if dead else 'skin',sides=10,steps=3)
            if dead:oval(m,'finger joint',fore,(x,5.84,-.23),(.23,.23,.21),'eye',10,6)
        thumb=[(-s*.87,4.35,-.03),(-s*1.27,4.9,-.32),(-s*.94,5.42,-.78),(-s*.48,5.2,-.94)]
        tube(m,'skeletal thumb' if dead else 'living thumb',fore,thumb,[.28,.27,.20,.10],
             'eye' if dead else 'skin',sides=10,steps=3)
        if dead:
            for x in [-.44,.44]:
                tube(m,'exposed forearm bone',fore,[(x,1.3,-1.27),(x*.9,2.4,-1.32),(x*.8,3.8,-1.11)],
                     [.10,.13,.08],'eye',sides=8,steps=3)
            for j in range(4):
                x=(j-1.5)*.46
                tube(m,'back of hand bone',fore,[(x*.3,4.08,-.88),(x*.7,4.65,-1.04),(x,5.2,-.93)],
                     [.07,.11,.08],'eye',sides=8,steps=2)
        loft(m,'hidden thigh',leg,[(0,3.1,3.7,0,0,0),(3,3.3,3.9,0,0,0),
             (6,2.7,3.3,0,0,0)],'cloth_dark',sides=16,power=2.5)
        oval(m,'knee joint',knee,(0,.2,0),(1.35,.9,1.5),'leather',12,7)
        loft(m,'boot shaft',knee,[(.3,2.65,3.2,0,0,0),(2.6,2.75,3.25,0,0,0),
             (5.55,2.5,3.05,0,-.12,0)],'leather',sides=20,power=2.5)
        oval(m,'rounded boot toe',knee,(0,5.65,-1.05),(1.64,1.0,2.58),'leather',20,10)
        loft(m,'curved boot sole',knee,[(6.2,3.2,5.2,0,-1.05,0),(6.65,3.15,5.12,0,-1.05,0)],
             'steel_dark',sides=24,power=2.6)


def staff(m):
    b='weapon'
    next(bone for bone in m.bones if bone['name']==b)['rotation']=[8,0,-7]
    tube(m,'curved staff wood',b,[(.22,7,0),(0,2,0),(0,-3,0),(.15,-9,.08),
         (0,-14,.12),(.10,-17.8,.12)],[.28,.34,.32,.36,.42,.37],'wood',sides=14,steps=3)
    # Spiral grip and fitted ferrules use actual curved volumes.
    grip=[]
    for j in range(41):
        t=j/40;a=t*math.tau*4
        grip.append((math.cos(a)*.36,1.8-t*4.1,math.sin(a)*.36))
    tube(m,'staff grip winding',b,grip,.085,'leather',sides=6,steps=1)
    for y in [-14.8,-11,6.5]:
        loft(m,'staff ferrule',b,[(y-.35,1.0,.95,.06,.10,0),(y+.35,1.02,.96,.06,.10,0)],
             'steel_dark',sides=16,power=2.0)
    for s in [-1,1]:
        tube(m,'frost staff curved prong',b,[(s*.24,-15.4,.12),(s*1.31,-16.6,.1),
             (s*1.52,-18.35,.11),(s*.98,-20.1,.16)],[.28,.29,.21,.035],'steel',sides=10,steps=3)
    loft(m,'faceted frost heart',b,[(-20.0,.05,.08,0,.1,0),(-19.3,1.1,.95,0,.1,0),
         (-18.2,1.55,1.20,0,.1,0),(-17.0,.7,.65,0,.1,0),(-16.6,.08,.1,0,.1,0)],
         'gem',sides=8,power=2)
    oval(m,'staff pommel',b,(.22,7.15,0),(.40,.48,.40),'steel_dark',12,8)


def character(m):
    clothes(m);arms_and_legs(m);face(m);hair_and_crown(m);staff(m)
    return m
