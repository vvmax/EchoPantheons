"""Anchor the drawing hand to the live string. Each bow has its own stave
length, amount of cant, cheek height and release. No client-side IK."""
from math import degrees, atan2
import numpy as np
from .motion import Pose, Take, vec, rot, smooth, state

def shot(m):
    north=m.id=='draugr_archer'
    scale=.93 if north else 1.08
    height=31 if north else 27
    take=Take(m,24,True)
    take.key(-24,{})
    # Bring both hands forward and turn side-on. The right hand draws an
    # arrow over the shoulder, then meets the cord below the eye.
    grab=Pose(m,dict(chest=(14,-16,-7),head=(-11,19,6)))
    grab.arm('string_hand',vec(-6.9 if north else -4.6,height+5,-4.7),vec(-17,height+4,3))
    grab.arm('bow',vec(6,height-9,11.3),vec(14,height-7,8))
    grab.aim('bow',rot((3,73,-25 if north else 32)))
    take.key(-21,grab)
    # The release is much faster than the draw. Extra samples here keep
    # the cord ends together even at high render frame rates.
    times=np.r_[np.arange(-18,0,.5),np.arange(0,2,.125),np.arange(2,10.05,.5)]
    for t in times:
        rise=smooth(-18,-5,t)
        pull=smooth(-16,-3,t)
        release=smooth(0,1.3,t)
        tension=pull*(1-release)
        flex=(13.4 if north else 11.6)*tension-2.8*smooth(1,2.4,t)*(1-smooth(2.4,4,t))
        follow=smooth(0,4,t)
        lower=smooth(3,11,t)
        pos=Pose(m)
        pos.joints['chest']=(5-6*rise+11*lower,-29-31*rise+35*lower-5*follow,2*rise-3*lower)
        pos.aim('head',rot((6-9*rise+8*lower,2,(-9 if north else 8)*rise)))
        grip=vec(-2.44+1.93*(1-rise)+7*lower,height-1.63*scale-5.3*(1-rise)-7*lower,
                 (12.45 if north else 12.28)+5.74*rise+.25*follow-5*lower)
        at=pos.arm('bow',grip,vec(13,height-9,10))
        cant=(-17 if north else 19)*(1-.67*rise)+(-9 if north else 12)*lower
        bearing=rot((0,0,cant))@rot((8*(1-rise),90+9*(1-rise)-4*lower,0))
        pos.aim('bow',bearing)
        length=(5.6*scale+(8.67 if north else 7.77)*tension)
        nock=vec(length,1.63*scale,0)
        pos.joints['nocked']=(0,-90,0,length-5.6*scale,0,0)
        # Each limb bends separately. Both lengths and both angular offsets
        # are solved from the transformed tips, not from the unstrung bow.
        for sign,side in ((-1,'right'),(1,'left')):
            angle=-sign*flex
            pos.joints['limb_'+side]=(0,0,angle)
            chord=rot((0,0,angle)).T@(nock-vec(0,sign*2*scale,0))-vec(5.6,sign*10.56,0)*scale
            h=(1.63-sign*12.56)*scale
            turn=degrees(atan2(-chord[0]/h,chord[1]/h))
            pos.joints['cord_'+side]=(0,0,turn,0,0,0,np.linalg.norm(chord)/abs(h))
        goal=at+bearing@(nock+vec(0,0,-.7))
        early=1-smooth(-18,-16,t)
        target=goal+vec(-7,5,-.4)*early
        if t>=0:
            retreat=smooth(0,5,t)
            target=at+bearing@vec(13.86,1.63*scale,-.7)
            after=vec(-7.3-2.7*lower,height-.2-8*lower,-.3+10*lower)
            target=target*(1-retreat)+after*retreat
        actual=pos.arm('string_hand',target,vec(-17,height-7+7.5*rise,-5.7))
        if -16<=t<0:
            assert np.linalg.norm(actual-goal)<.01,(m.id,t,actual,goal)
        take.key(t,pos)
    take.key(15,{})
    return take
