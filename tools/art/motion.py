"""Pose authoring. Angles are in degrees in the sculpt's own coordinate system.
Two-bone and prop constraints are solved offline. The client only blends rows."""
import struct
from math import atan2, degrees, hypot, sqrt
import numpy as np
from .geometry import rot

def smooth(a,b,t):
    v=np.clip((t-a)/(b-a),0,1)
    return v*v*(3-2*v)

def vec(*args):return np.array(args,dtype=float)
def unit(v):return v/np.linalg.norm(v)

def euler(r,near=None):
    raw=np.degrees([atan2(r[2,1],r[2,2]),atan2(-r[2,0],hypot(r[2,1],r[2,2])),atan2(r[1,0],r[0,0])])
    if near is None:return raw
    # Both ZYX branches are valid. Keep the one with the shortest way around
    # to the next sample, including the first transition from the rest pose.
    opt=np.stack((raw,(raw[0]+180,180-raw[1],raw[2]+180)))
    delta=(opt-near+180)%360-180
    return near+delta[np.argmin((delta*delta).sum(axis=1))]

def align(a,b):
    a=unit(a);b=unit(b)
    x,y,z=np.cross(a,b)
    skew=np.array([[0,-z,y],[z,0,-x],[-y,x,0]])
    if np.dot(a,b)<-.99999:
        n=unit(np.cross(a,np.eye(3)[np.argmin(abs(a))]))
        return 2*np.outer(n,n)-np.eye(3)
    return np.eye(3)+skew+skew@skew/(1+np.dot(a,b))

class Pose:
    def __init__(self,m,base=None):
        self.m=m
        self.joints={} if base is None else dict(base)
    def pivot(self,b):
        return self.m.bones[b][1]
    def local(self,b):
        return self.joints.get(b,self.m.bones[b][2])
    def world(self,b):
        if not b:return np.eye(3),np.zeros(3)
        parent,p,rest,_=self.m.bones[b]
        r,t=self.world(parent)
        v=self.local(b)
        offset=v[3:6] if len(v)>=6 else 0
        return r@rot(v[:3]),t+r@(p-(self.pivot(parent) if parent else 0)+offset)
    def aim(self,b,R):
        self.joints[b]=euler(self.world(self.m.bones[b][0])[0].T@R)
    def arm(self,tip,goal,pole,*,near=False):
        """Bend towards an elbow target. The wrist stays on the reachable
        sphere if the artist pulls it beyond the length of the two links."""
        fore=self.m.bones[tip][0]
        upper=self.m.bones[fore][0]
        parent=self.m.bones[upper][0]
        frame,_=self.world(parent)
        _,shoulder=self.world(upper)
        a=self.pivot(fore)-self.pivot(upper)
        b=self.pivot(tip)-self.pivot(fore)
        u,v=map(np.linalg.norm,(a,b))
        ray=goal-shoulder
        d=np.clip(np.linalg.norm(ray),abs(u-v)+.002,u+v-.002)
        axis=unit(ray);guide=pole-shoulder
        side=unit(guide-axis*(axis@guide))
        center=(d*d+u*u-v*v)/(2*d)
        elbow=axis*center+side*sqrt(max(0,u*u-center*center))
        upper_base=rot(self.local(upper)[:3]) if near else np.eye(3)
        lower_base=rot(self.local(fore)[:3]) if near else np.eye(3)
        turn=align(upper_base@a,frame.T@elbow)@upper_base
        self.joints[upper]=(*euler(turn),*self.local(upper)[3:])
        self.joints[fore]=euler(align(lower_base@b,(frame@turn).T@(axis*d-elbow))@lower_base)
        return shoulder+axis*d

def state(angle):
    return np.array([*angle,*([0,0,0] if len(angle)==3 else []),*([1] if len(angle)<7 else [])],float)

class Take:
    def __init__(self,m,lead,linear=False):
        self.m,self.lead,self.linear=m,lead,linear
        self.keys={}
    def key(self,t,pose):
        if isinstance(pose,Pose):pose=pose.joints
        assert t not in self.keys
        assert pose.keys()<=self.m.bones.keys(),(self.m.id,t,pose.keys()-self.m.bones.keys())
        self.keys[t]=pose.copy()
        return self
    def arrays(self):
        names=[b for b in self.m.bones if any(b in pose for pose in self.keys.values())]
        ticks=sorted(self.keys)
        data=np.array([[state(self.keys[t].get(name,self.m.bones[name][2])) for name in names] for t in ticks])
        for a,b in zip(data,data[1:]):
            for last,cur in zip(a,b):
                if np.max(abs(cur[:3]-last[:3]))>120:
                    cur[:3]=euler(rot(cur[:3]),last[:3])
        return names,ticks,data
    def write(self,out,slot):
        from . import trails
        names,ticks,data=self.arrays()
        out.write(struct.pack('>?HBH',self.linear,self.lead,len(names),len(ticks)))
        out.write(bytes(list(self.m.bones).index(b) for b in names))
        factors=[20,-20,-20,31*256/self.m.height,-31*256/self.m.height,-31*256/self.m.height,4096]
        values=np.rint(data*factors)
        assert np.isfinite(values).all() and np.max(np.abs(values))<32768,self.m.id
        assert (data[:,:,6]>=0).all()
        for tick,row in zip(ticks,values):
            out.write(struct.pack('>h',round(tick*16)))
            out.write(row.astype('>i2').tobytes())
        trails.write(out,self,slot,names,ticks,values/factors)

def write_cast(path,actors):
    with path.open('wb') as out:
        def name(s):
            data=s.encode('ascii')
            out.write(struct.pack('>H',len(data)))
            out.write(data)
        out.write(struct.pack('>4sH',b'EPA2',len(actors)))
        for m,actions in actors:
            name(m.id)
            out.write(bytes([len(m.bones)]))
            for joint in m.bones:name(joint)
            out.write(bytes([len(actions)]))
            for slot,take in sorted(actions.items()):
                out.write(bytes([slot]))
                take.write(out,slot)

def offset(m,b,delta):
    if isinstance(delta,(int,float)):delta=(delta,)
    v=state(m.bones[b][2])
    v[:len(delta)]+=delta
    return v

def relative(m,**deltas):
    return {b:offset(m,b,d) for b,d in deltas.items()}

def play(m,lead,*beats):
    take=Take(m,lead)
    if lead>0:take.key(-lead,{})
    for tick,beat in beats:take.key(tick,beat)
    return take

def dip(m,lead,*rows):
    return play(m,lead,*[(t,relative(m,**v)) for t,v in rows])
