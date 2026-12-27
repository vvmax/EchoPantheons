"""A single root-space projectile is used for both preparation and flight.
Size and position convert from sculpt units into blocks at the launch key."""
from math import sin,cos,pi
from catalog import ASSET
from .armory import Grip
from .contact import Pose,locate,vec,rot

def spark(m):
    # The figure is only 0.6 blocks tall, so the first flight step covers
    # more than its entire body length. Uncoil the tails before release.
    g=Grip(m,m.bone('loosed',(0,12,0)),(0,12,0),.63)
    g.box(0,0,1.43,11.31,11.31,14.61,'storm',(0,0,45),bottom=.78,style='shine')
    g.box(0,0,4.27,8.36,8.36,12.41,'ghost',(0,0,45))
    g.box(0,.66,9.01,4.77,4.77,5.91,'snow',(0,0,45),style='flat',v=2)
    for s in (-1,1):
        g.bar((s*3.47,1.31,3.04),(s*7.31,3.01,-6.61),5.41,7.77,'ghost',top=.72)
        g.bar((s*7.31,3.01,-6.61),(s*5.41,-1.01,-14.63-5*s),4.13,5.04,'ice',top=.03)
        g.box(s*8.46,-2.06,5.47,2.77,2.61,4.31,'ice',(0,0,-s*27))
        g.box(s*9.67,1.67,-12.31,1.87,2.31,3.37,'storm',(0,-s*13,45))
    g.bar((0,-2.41,6.17),(0,-5.41,-13.21),4.91,4.31,'storm',top=.11)

def dust(m):
    g=Grip(m,m.bone('loosed',(0,11,0)),(0,11,0))
    g.box(0,0,0,5.33,5.71,7.31,'sand',(21,33,45),style='ash')
    g.box(.14,.37,2.43,3.84,4.11,4.61,'ember',(-13,6,37))
    for j in range(12):
        a=j*pi/4
        r=2.83+j*.17
        g.box(r*cos(a),r*sin(a),2.71-.93*j,2.67,3.11-j*.13,4.03-j*.14,
              ('bone','sand','umber')[j%3],(17,11,j*45),style='ash')
    g.box(-1.47,-2.04,-6.61,2.11,2.23,2.58,'gilt',(0,27,19))

def venom(m):
    g=Grip(m,m.bone('loosed',(0,9,0)),(0,9,0),.86)
    g.box(0,0,.24,7.61,7.51,7.31,'pine',(0,16,43),style='scale')
    g.box(0,0,2.31,5.61,5.61,5.67,'jade',(13,1,45))
    g.box(-1.51,1.31,4.31,2.11,2.17,2.37,'flax',(0,0,45))
    for s in (-1,1):
        g.bar((s*2.67,-s*1.03,-.43),(s*3.44,s*3.76,-8.21),3.24,2.77,'jade',top=.12)
        g.box(s*5.19,s*1.11,1.31,1.63,2.07,2.61,'moss',(0,0,-s*21))
        g.box(s*1.91,-s*3.74,-6.11+s,2.11,2.41,3.67,'leaf',(0,19,s*11))
    g.bar((0,0,0),(0,1.87,-7.41),5.04,5.11,'leaf',top=.17)

def charge(m,clips):
    if m.id=='medusa':
        clip=clips[2]; height=33.2
        steps=[(-19,(-2,31,11),.01),(-11,(-2,38,5.7),.26),(-6,(-2,38,7.6),.61)]
    elif m.id=='kikimora':
        clip=clips[1]; height=23.4
        steps=[(-14,(4,26,13),.04),(-5,(-1,30,14),.69)]
    elif m.id=='nav_shadow':
        clip=clips[1]; height=24.2
        steps=[(-15,(6,28,12),.31),(-6,(0,29,14),.89)]
    elif m.id=='sand_wraith':
        clip=clips[1]; height=27
        steps=[(-19,(-2,31,11),.26),(-11,(-6,31,13),.64),(-5,(-6,31,13),.91)]
    elif m.id=='hitodama':
        clip=clips[1]; height=13.75
        steps=[(-16,(-1,14,9),.29),(-8,(4,13,13),.64),(-4,(3,14,17),.86)]
    else:return
    table=(ASSET/'roster.tsv').read_text(encoding='UTF-8').splitlines()
    blocks=next(float(line.split('\t')[6]) for line in table if line.startswith(m.id+'\t'))
    steps.append((0,(0,height,m.height*.85/blocks),1))
    steps.insert(0,(-clip.lead,steps[0][1],0))
    for t,pos,size in steps:
        pose=Pose(m,clip.keys[t])
        locate(pose,'loosed',vec(*pos),rot((0,0,-12*t)),size)
        clip.keys[t]=pose.joints
    clip.keys[max(clip.keys)]['loosed']=clip.keys[-clip.lead]['loosed']
