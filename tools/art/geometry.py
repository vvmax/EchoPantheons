"""Articulated cut-block geometry. Model units are in a right-handed coordinate
system with +Y up, +Z towards the viewer. Bind pivots are in model space.
"""
from pathlib import Path
from math import cos,sin,pi,atan2,hypot,degrees,radians
import struct
import numpy as np
from PIL import Image
from .pigments import paint,seed,GLOW
from catalog import ASSET

FACES=('front','right','back','left','top','base')
CORNERS=np.array([[-1,-1,1],[1,-1,1],[1,1,1],[-1,1,1],
                  [-1,-1,-1],[1,-1,-1],[1,1,-1],[-1,1,-1]],float)
PLANES=np.array([[3,0,1,2],[2,1,5,6],[6,5,4,7],[7,4,0,3],[7,3,2,6],[0,4,5,1]])
def rot(angle):
    u,v,w=map(radians,angle)
    a,b,c,d,e,f=cos(u),sin(u),cos(v),sin(v),cos(w),sin(w)
    return np.array([[c*e,b*d*e-a*f,a*d*e+b*f],[c*f,b*d*f+a*e,a*d*f-b*e],[-d,b*c,a*c]])

class Body:
    def __init__(self,id,height=48,density=1.65):
        self.id,self.height,self.density=id,height,density
        self.bones={}
        self.faces=[]
        self.solids={}
        self.bone('root')
    def bone(self,name,pivot=(0,0,0),parent='root',angles=(0,0,0)):
        if name=='root':parent=''
        assert name not in self.bones and (not parent or parent in self.bones),name
        self.bones[name]=(parent,np.asarray(pivot,dtype=float),np.asarray(angles),[])
        return name

    def box(self,bone,center,size,mat,angles=(0,0,0),*,top=1,bottom=1,shift=(0,0),
            style=None,v=0,painted=None,skip='',matrix=None,detail=1,pixels=None):
        """One low-poly volume with independent faces. Top/bottom adjust footprint."""
        assert bone in self.bones and min(size)>0,(self.id,bone,size)
        points=CORNERS*(np.array(size)/2)
        for t,ids in ((top,[2,3,6,7]),(bottom,[0,1,4,5])):
            if not isinstance(t,tuple):t=(t,t)
            points[ids,0]*=t[0];points[ids,2]*=t[1]
        points[[2,3,6,7],0]+=shift[0];points[[2,3,6,7],2]+=shift[1]
        if matrix is None:matrix=rot(angles)
        parts=self.bones[bone]
        P=(points@matrix.T+np.asarray(center)-parts[1])[PLANES]
        if not skip:self.solids.setdefault(bone,[]).append(P)
        spans=np.maximum(np.linalg.norm(P[:,3]-P[:,0],axis=1),np.linalg.norm(P[:,2]-P[:,1],axis=1))
        heights=np.maximum(np.linalg.norm(P[:,1]-P[:,0],axis=1),np.linalg.norm(P[:,2]-P[:,3],axis=1))
        for idx,face in enumerate(FACES):
            if face in skip:continue
            base=mat.get(face,mat['all']) if isinstance(mat,dict) else mat
            design=painted.get(face) if isinstance(painted,dict) else painted if idx==0 else None
            w=max(1,round(spans[idx]*self.density*detail));h=max(1,round(heights[idx]*self.density*detail))
            if pixels is not None:w,h=pixels
            tile=(w,h,base,face,seed((len(self.faces)//6%13,face,self.id)),style,v,design)
            self.faces.append(tile)
            parts[3].append((P[idx],len(self.faces)-1))

    def beam(self,bone,a,b,width,depth,mat,**opts):
        p,q=np.asarray(a),np.asarray(b)
        x,y,z=q-p
        length=np.linalg.norm(q-p)
        if length<.01:raise ValueError((a,b))
        self.box(bone,(p+q)/2,(width,length,depth),mat,
                 (degrees(atan2(z,hypot(x,y))),0,degrees(atan2(-x,y))),**opts)
    def link(self,bone,path,mat,**opts):
        """Polyline of blocks with individual cross sections (x,y,z,width,depth)."""
        for p,q in zip(path,path[1:]):
            self.beam(bone,p[:3],q[:3],p[3],p[4],mat,
                      top=(q[3]/p[3],q[4]/p[4]),**opts)
    def bind(self,bone):
        parent,origin,xyz,faces=self.bones[bone]
        R,t=self.bind(parent) if parent else (np.eye(3),np.zeros(3))
        return R@rot(xyz),R@(origin-rot(xyz)@origin)+t

    def grip(self,parent,anchor,angle=(0,0,0),name='weapon'):
        # Keep a staff vertical, or a blade directed at the target, at rest.
        R=self.bind(parent)[0].T@rot(angle)
        angles=np.degrees([atan2(R[2,1],R[2,2]),atan2(-R[2,0],hypot(R[2,1],R[2,2])),
                           atan2(R[1,0],R[0,0])])
        return self.bone(name,anchor,parent,angles)

    def sole(self,bone,ankle,center,size,mat,yaw=0,**opts):
        # Resting sole is level even if the shin is already bent/rolled in bind pose.
        R,t=self.bind(bone)
        foot=R@ankle+t
        rotation=rot((0,yaw,0))
        c=R.T@([foot[0],0,foot[2]]+rotation@center-t)
        self.box(bone,c,size,mat,matrix=R.T@rotation,**opts)

    def group(self,name):
        """Wrap the existing figure in a joint. Added forms are siblings,
        so the renderer can skip the entire hidden skeleton in one test."""
        original=self.bones
        self.bones={}
        self.bone('root')
        for key,(parent,origin,xyz,faces) in original.items():
            if key=='root':
                self.bones[name]=('root',origin,xyz,faces)
                if key in self.solids:self.solids[name]=self.solids.pop(key)
            else:self.bones[key]=(name if parent=='root' else parent,origin,xyz,faces)
        return name

    def cull(self):
        # A convex face entirely inside a solid on the SAME joint stays hidden
        # under every pose. Leave coplanar faces and other joints untouched.
        remap={}
        for name,(_,_,_,faces) in self.bones.items():
            covered=set()
            if faces:
                polys=np.asarray([f for f,i in faces])
                lo=polys.min(axis=1);hi=polys.max(axis=1)
                for shape in self.solids.get(name,[]):
                    ids=np.flatnonzero(((lo>shape.min(axis=(0,1))+.001)&(hi<shape.max(axis=(0,1))-.001)).all(axis=1))
                    if not len(ids):continue
                    axes=np.cross(shape[:,1]-shape[:,0],shape[:,2]-shape[:,0])
                    axes/=np.maximum(np.linalg.norm(axes,axis=1)[:,None],1e-8)
                    axes*=np.sign(((shape[:,0]-shape.mean(axis=(0,1)))*axes).sum(axis=1))[:,None]
                    plane=(shape[:,0]*axes).sum(axis=1)
                    inside=((polys[ids]@axes.T)<plane-.004).all(axis=(1,2))
                    covered.update(ids[inside])
            for i,(_,tex) in enumerate(faces):
                if i not in covered:remap[tex]=len(remap)
            faces[:]=[(p,remap[t]) for p,t in faces if t in remap]
        self.faces=[self.faces[t] for t in remap]

    def atlas(self):
        # A guard texel belongs to its island. Reuse an island only when
        # its shape and all the painted pixels match, including that guard.
        faces=[]
        for rect in self.faces:
            image=paint(*rect)
            edge=np.pad(np.asarray(image),((1,1),(1,1),(0,0)),mode='edge')
            faces.append((image.height+2,image.width+2,edge.tobytes()))
        tiles=sorted(set(faces),key=lambda t:(-t[0],-t[1],t[2]))

        def layout(width):
            skyline=[0]*width
            slots=[]
            for h,w,_ in tiles:
                if w>width:return None
                # Rest the tile on the lowest available group of w columns.
                # If two positions match, keep the leftmost one.
                low=513
                for x in range(width-w+1):
                    y=max(skyline[x:x+w])
                    if y<low:
                        low=y
                        pos=x
                        if not y:break
                if low+h>512:return None
                slots.append((pos,low))
                skyline[pos:pos+w]=[low+h]*w
            height=max(64,1<<(max(skyline)-1).bit_length())
            return (width*height,max(width,height),height),width,height,slots

        # A 1/32-texel inset must be exact at 14-bit UV precision on both axes.
        options=filter(None,map(layout,(64,128,256,512)))
        best=min(options,default=None)
        if best is None:raise ValueError('texture overflow: '+self.id)
        _,width,height,slots=best
        layer=Image.new('RGB',(width,height),(16,16,30))
        coords={}
        for tile,(x,y) in zip(tiles,slots):
            h,w,data=tile
            layer.paste(Image.frombytes('RGB',(w,h),data),(x,y))
            x1,y1,x2,y2=x+1.03125,y+1.03125,x+w-1.03125,y+h-1.03125
            coords[tile]=np.array([[x1,y1],[x1,y2],[x2,y2],[x2,y1]])/[width,height]
        return layer,[coords[tile] for tile in faces]

    def luminous(self,name,index):
        w,h,mat,face,salt,style,variant,design=self.faces[index]
        # Cloth, foliage and the bulk of a flame retain their shadow.
        # Only the gem, its inlay or the small engraved plate may brighten.
        if style in ('cloth','sash','pelt','wood','plume'):return False
        if mat in GLOW:return True
        if mat=='blush' and (name in ('segment_3','coronet_2','omen_glass') or self.id=='worn/heavens'):
            return True
        handle=name in ('hammer','weapon','shield','knife','club','ankh') or self.id.startswith('held/')
        if handle and mat=='ice' and style!='panel':return True
        return handle and w*h<=196 and bool(getattr(design,'lit',False))

    def export(self,folder=ASSET):
        self.cull()
        atlas,coords=self.atlas()
        (folder/'textures/entity').mkdir(parents=True,exist_ok=True)
        (folder/'models').mkdir(parents=True,exist_ok=True)
        (folder/'textures/entity'/self.id).parent.mkdir(exist_ok=True)
        (folder/'models'/self.id).parent.mkdir(exist_ok=True)
        atlas.save(folder/'textures/entity'/(self.id+'.png'),optimize=True)
        with (folder/'models'/(self.id+'.mesh')).open('wb') as out:
            def write(fmt,*args):out.write(struct.pack('>'+fmt,*args))
            def string(s):
                data=s.encode('ascii');write('H',len(data));out.write(data)
            write('4sH',b'EP02',len(self.bones))
            # Normalise into the client bind frame. All new rigs share a 31-unit height.
            sign=np.array([1,-1,-1])
            scale=sign*(31/self.height)
            for name,(parent,origin,xyz,faces) in self.bones.items():
                string(name);string(parent)
                relative=(origin-self.bones[parent][1])*scale if parent else origin*scale+[0,24,0]
                # Two contiguous spans, one atlas and the same vertex count.
                # Neither renderer needs a second pass over ordinary faces.
                unlit,lit=[],[]
                for p,i in faces:
                    (lit if self.luminous(name,i) else unlit).append((p,i))
                faces=unlit+lit
                write('6fiH',*relative,*(xyz*sign),len(faces),len(lit))
                if not faces:continue
                vertices=np.array([p for p,i in faces])*scale*512
                uv=np.array([coords[i] for p,i in faces])*16384
                assert np.max(abs(vertices))<32767,(self.id,name)
                out.write(np.rint(np.concatenate([vertices,uv],axis=-1)).astype('>i2').tobytes())
        return len(self.bones),len(self.faces),atlas.size
