"""Produce a plain equipment layer for mods which only display vanilla UVs.
Bake the joint's painted quads into six orthogonal views. Runtime uses the meshes.
"""
from PIL import Image
import numpy as np
from .geometry import FACES,PLANES,CORNERS
from .pigments import paint
from content import MODERN

D=4
def view(segments,index,pivot,scale,dim):
    quad=CORNERS[PLANES[index]]
    axes=np.stack((quad[2]-quad[1],quad[1]-quad[0],quad.mean(axis=0)*2))/2
    W,H=dim[0]*D,dim[1]*D
    out=np.zeros((H,W,4),dtype='uint8')
    zbuf=np.zeros((H,W),float)
    for verts,tex in segments:
        uv=np.array(((0,0),(0,1),(1,1),(1,0)))
        points=((verts-pivot)/scale)@axes.T
        points[:,:2]=(points[:,:2]+.5)*[W,H]
        for j in (1,2):
            a,b,c=points[[0,j,j+1]]
            v=b-a;w=c-a
            det=v[0]*w[1]-v[1]*w[0]
            if det>=-.001:continue
            if min(a[1],b[1],c[1])>=H or min(a[0],b[0],c[0])>=W or max(a[1],b[1],c[1])<=0 or max(a[0],b[0],c[0])<=0:continue
            y,x=np.mgrid[max(0,int(min(a[1],b[1],c[1]))):min(H,int(max(a[1],b[1],c[1]))+1),
                         max(0,int(min(a[0],b[0],c[0]))):min(W,int(max(a[0],b[0],c[0]))+1)]
            if not x.size:continue
            r=x+.5-a[0];s=y+.5-a[1]
            f=(r*w[1]-s*w[0])/det;g=(v[0]*s-v[1]*r)/det
            z=a[2]+f*v[2]+g*w[2]
            mask=(f>=-1e-5)&(g>=-1e-5)&(f+g<=1.00001)&(z>zbuf[y,x])
            y=y[mask];x=x[mask]
            if not len(x):continue
            zbuf[y,x]=z[mask]
            u,t=(uv[j,:,None]*f[mask]+uv[j+1,:,None]*g[mask]).clip(0,.99999)
            out[y,x,:3]=tex[(t*len(tex)).astype(int),(u*tex.shape[1]).astype(int)]
            out[y,x,3]=255
    return Image.fromarray(out)

def wrap(dst,model,joint,x,y,w,h,d,pivot,scale):
    pieces=[(v,np.asarray(paint(*model.faces[t]))) for v,t in model.bones[joint][-1]]
    for i,(l,r,a,b) in enumerate(((d,d,w,h),(d+w,d,d,h),(d*2+w,d,w,h),
                                  (0,d,d,h),(d,0,w,d),(d+w,0,w,d))):
        face=view(pieces,i,pivot,scale,(a,b))
        if i==5:face=face.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        dst.paste(face,((x+l)*D,(y+r)*D))

def layers(school,builds):
    for legs in (False,True):
        im=Image.new('RGBA',(64*D,32*D))
        if not legs:
            wrap(im,builds['helmet'],'head',0,0,8,8,8,(0,4,0),(10,9,10))
            wrap(im,builds['chestplate'],'right_arm',40,16,4,12,4,(-1,-4,0),(5.5,13,6))
        wrap(im,builds['leggings' if legs else 'chestplate'],'body',16,16,8,12,4,(0,-6,0),(9.5,12,6))
        wrap(im,builds['leggings' if legs else 'boots'],'right_leg',0,16,4,12,4,(0,-6,0),(5,12,5))
        folder=MODERN/'assets/echopantheons/textures/entity/equipment'/('humanoid_leggings' if legs else 'humanoid')
        folder.mkdir(parents=True,exist_ok=True)
        im.save(folder/(school+'.png'))
