"""Strike one of seven drum skins with a linen-wrapped mallet. The four
outer directions are read from right to left in the same order as the cue."""
from .contact import *
from .motion import align

def beat(p,side,index,wish,slide=0,loft=0):
    # Project the *volume* of the padded bachi head onto the drum normal.
    # A thin point constraint would allow the rest of the pad through.
    stick=('left' if side>0 else 'right')+'_bachi'
    drum='drum_'+str(index)
    r,o=p.world(drum)
    z=r[:,2]
    face=o+z*(3.66*5.74/5*1.18)+r[:,0]*slide
    target=face+z*loft
    pad=np.array([v for v,j in p.m.bones[stick][3]]).reshape((-1,3))
    pad=pad[pad[:,1]>9.75]-vec(0,12.77,0)
    rotation=align(vec(0,1,0),target-wish)
    for it in range(4):
        offset=-np.min(pad@(rotation.T@z))
        wrist=target+z*offset-rotation@vec(0,12.77,0)
        # Re-evaluate the direction after shifting the mallet away from
        # the surface. Keep one point of the pad directly over the tomoe.
        center=target+z*offset
        if it<3:rotation=align(vec(0,1,0),center-wish)
    elbow=vec(side*24,26,12) if index==3 else vec(side*24,31,9)
    reached=p.arm(stick,wrist,elbow)
    p.aim(stick,rotation)
    gap=(reached-wrist)@z
    if abs(gap)>.1:raise ValueError((index,gap,wrist,reached))
    return p

def drumroll(m):
    def rest(c,h,r,l,w,v):
        p=stance(m,c,h)
        grip(p,'right_bachi',r,w,(-24,28,5))
        grip(p,'left_bachi',l,v,(24,28,5))
        return p
    folded=rest((9,0,1),(14,3,-4),(-4,28,14),(12,-4,-42),(6,26,18),(22,7,48))
    apart=rest((-7,5,-4),(-11,3,7),(-22,38,7),(-13,6,36),(22,39,7),(-7,9,-38))
    want=rest((11,-9,4),(1,3,-4),(-11,36,13),(27,9,13),(15,32,12),(21,-9,-18))
    def bring(p,where,turn):
        return locate(Pose(m,p.joints),'drum_3',vec(*where),rot((turn,0,0)),1.18)
    flight=bring(folded,(0,62,7),-23)
    lower=bring(apart,(0,49,21),-45)
    ready=bring(apart,(0,22,22),-83)
    high=bring(want,(0,18,22),-103)
    double=bring(stance(m,(12,0,1),(31,-4,4)),(0,17,22),-103)
    for side in (-1,1):
        beat(double,side,3,vec(side*12,32,11),side*2.99)
    ring=score(m,28,(-23,flight),(-18,lower),(-12,ready),(-5,high),(-3,high),(0,double),
               (2,double),(7,high),(12,ready),(17,lower),(21,flight),(28,{}))
    def swat(num):
        s=-1 if num<3 else 1
        high=num in (2,4)
        hand='right_bachi' if s>0 else 'left_bachi'
        p=stance(m,(4 if high else 6,-s*18,s*8),(-19 if high else -1,29*s,s*8))
        grip(p,hand,(-s*14,28,13),(42,-s*4,11*s),(-22*s,23,3))
        return beat(p,s,num,vec(s*15,39,9) if high else vec(s*18,27,8))
    def lift(num):
        s=-1 if num<3 else 1
        arms=[(-14,28,13),(37,-2,19),(14,28,13),(31,3,-17)]
        hand=(0 if s<0 else 2)
        arms[hand]=(s*19,42 if num in (2,4) else 32,10)
        arms[hand+1]=(23 if num in (2,4) else 36,3,-s*24)
        return rest((-3,-s*16,s*8),(-12,s*16,s*7),*arms)
    lifts={n:lift(n) for n in (0,1,2,4,5,6)}
    hits={n:swat(n) for n in lifts}
    # The sector list can start on any drum, in either direction. Reuse
    # these six solved contacts and generate only the legal sequences.
    result={1:ring,102:slash(m,10,'right_bachi',high=.65)}
    for slot in range(16):
        sectors=[(slot//2+(-1 if slot&1 else 1)*k)%4 for k in (0,1,3,2)]
        if slot<8:sectors.pop()
        keys=[(-32,folded),(-19,apart)]
        for i,k in enumerate(sectors):
            k*=2
            keys.extend([(i*16-8,lifts[k]),(i*16-4,lifts[k]),(i*16,hits[k]),(i*16+3,lifts[k])])
        keys.extend([(i*16+10,want),(i*16+18,{})])
        result[60+slot if slot else 2]=score(m,40,*keys)
    rhythm=[(-25,apart),(-14,folded)]
    for at,k in ((0,1),(50,5),(114,1)):
        rhythm.extend([(at-8,lifts[k]),(at-4,lifts[k]),(at,hits[k]),
                       (at+5,lifts[k]),(at+13,apart)])
    rhythm.extend(((26,folded),(72,want),(92,folded),(134,{})))
    result[3]=score(m,36,*rhythm)
    return result
