#!/usr/bin/env python3
"""Build original articulated quad meshes, material atlas and portable OBJ sources."""
from pathlib import Path
import json, math, zlib
import numpy as np
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
ASSET=ROOT/'src/main/resources/assets/echopantheons'
MATERIALS=['skin','hair','hair_shadow','steel','steel_dark','gold','leather','cloth_red','cloth_dark','fur','mail','rune','eye','gem','gold_dark','wood']
COLORS=['#bb876b','#a24a27','#6d2a1b','#627983','#34454c','#b58b42','#48342b','#782c32','#292e33','#b5aa8c','#47535a','#83dce2','#c7e0d9','#46a4b4','#735423','#593a27']

def rotation(angles):
 x,y,z=np.radians(angles)
 rx=np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])
 ry=np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
 rz=np.array([[math.cos(z),-math.sin(z),0],[math.sin(z),math.cos(z),0],[0,0,1]])
 return rz@ry@rx

class Model:
 def __init__(self): self.bones=[]; self.meshes={}; self.parts=0
 def bone(self,name,parent=None,pivot=(0,0,0),rot=(0,0,0)):
  b=dict(name=name,pivot=list(pivot),rotation=list(rot))
  if parent: b['parent']=parent
  self.bones.append(b)
 def add(self,name,bone,verts,faces,material,decor=False):
  m=self.meshes.setdefault(bone,dict(bone=bone,vertices=[],faces=[]))
  offset=len(m['vertices']); m['vertices'].extend(np.round(verts,5).tolist())
  seed=zlib.crc32(name.encode()); index=MATERIALS.index(material)
  tx=index%4*128; ty=index//4*128
  for fi,face in enumerate(faces):
   p=np.array([verts[i] for i in face]); width=max(np.linalg.norm(p[3]-p[0]),np.linalg.norm(p[2]-p[1])); height=max(np.linalg.norm(p[1]-p[0]),np.linalg.norm(p[2]-p[3]))
   uw=max(3,min(105,width*8)); vh=max(3,min(105,height*8))
   u=tx+6+(seed+fi*3)%max(1,int(114-uw)); v=ty+6+(seed//7+fi*5)%max(1,int(114-vh))
   uv=[[u,v],[u,v+vh],[u+uw,v+vh],[u+uw,v]]
   m['faces'].append(dict(indices=[offset+i for i in face],uv=uv,material=material))
  self.parts+=1
 def box(self,name,bone,center,size,mat,taper=(1,1),rot=(0,0,0),bevel=.13,matrix=None):
  w,h,d=size; bevel=min(bevel,w*.16,h*.2,d*.16)
  layers=[(0,w/2-bevel,d/2-bevel),(bevel,w/2,d/2),(h-bevel,w/2*taper[0],d/2*taper[1]),(h,w/2*taper[0]-bevel,d/2*taper[1]-bevel)]
  if bevel<.01: layers=[(0,w/2,d/2),(h,w/2*taper[0],d/2*taper[1])]
  vertices=[]
  for y,hx,hz in layers:
   hx=max(.025,hx); hz=max(.025,hz); cut=min(hx,hz)*.28
   vertices.extend([(xx,y-h/2,zz) for xx,zz in [(-hx+cut,-hz),(hx-cut,-hz),(hx,-hz+cut),(hx,hz-cut),(hx-cut,hz),(-hx+cut,hz),(-hx,hz-cut),(-hx,-hz+cut)]])
  faces=[]
  for ring in range(len(layers)-1):
   for i in range(8): faces.append([ring*8+i,(ring+1)*8+i,(ring+1)*8+(i+1)%8,ring*8+(i+1)%8])
  for cap in [[0,1,2,3],[0,3,4,7],[4,5,6,7]]:
   faces.append(cap)
   faces.append([i+(len(layers)-1)*8 for i in reversed(cap)])
  transform=rotation(rot) if matrix is None else matrix
  vertices=np.array(vertices)@transform.T+np.array(center)
  self.add(name,bone,vertices,faces,mat)
 def beam(self,name,bone,a,b,width,depth,mat):
  a=np.array(a);b=np.array(b);delta=b-a;length=np.linalg.norm(delta);direction=delta/length
  source=np.array([0.,1.,0.]);cross=np.cross(source,direction);c=np.dot(source,direction)
  if c<-.999: r=rotation((180,0,0))
  else:
   k=np.array([[0,-cross[2],cross[1]],[cross[2],0,-cross[0]],[-cross[1],cross[0],0]])
   r=np.eye(3)+k+k@k/(1+c)
  self.box(name,bone,(a+b)/2,(width,length+.08,depth),mat,bevel=.04,matrix=r)
 def write(self,name):
  dest=ASSET/'models';dest.mkdir(parents=True,exist_ok=True)
  data=dict(format=1,texture=[512,512],bones=self.bones,meshes=list(self.meshes.values()),parts=self.parts)
  (dest/(name+'.json')).write_text(json.dumps(data,separators=(',',':')))
  export_obj(data,name)
  return data

def hammer(m,bone='root',offset=(0,0,0)):
 def box(n,c,s,mat,**kw): m.box(n,bone,np.array(c)+offset,s,mat,**kw)
 box('forged head', (0,-3,0),(10,5.5,5),'steel_dark',bevel=.4)
 box('hammer core',(0,-3,-.02),(8.7,4.5,5.2),'steel',bevel=.3)
 for side in [-1,1]:
  box('striking cap',(side*4.7,-3,0),(1.1,5.8,5.6),'steel',bevel=.23)
  box('cap band',(side*3.8,-3,0),(.35,5.5,5.4),'gold',bevel=.07)
  box('rune inset',(0,-3,side*2.65),(3.2,3.6,.18),'steel_dark',bevel=.12)
  # Raised, restrained thunder rune on each engraved face.
  z=side*2.79
  for i,(a,b) in enumerate([((0,-4.4,z),(0,-1.6,z)),((0,-4.2,z),(1,-3.4,z)),((1,-3.4,z),(0,-2.7,z)),((0,-2.8,z),(-.7,-2,z))]):
   m.beam('hammer rune'+str(i),bone,np.array(a)+offset,np.array(b)+offset,.15,.1,'rune')
  for x in [-2.9,2.9]:
   box('head pin',(x,-3,side*2.66),(.4,.4,.15),'gold',rot=(0,0,45),bevel=.04)
 box('neck',(0,.4,0),(2.4,2.2,2.4),'gold_dark',bevel=.18)
 box('short haft',(0,5.9,0),(1.6,10.3,1.6),'wood',bevel=.15)
 for i in range(9): box('leather grip',(0,2.0+i*.9,0),(1.82,.45,1.82),'leather',rot=(0,0,-12),bevel=.07)
 box('pommel',(0,11.2,0),(2.6,1.1,2.6),'gold',bevel=.22)
 for i in range(8):
  a=i*math.pi/4;b=(i+1)*math.pi/4
  m.beam('wrist loop',bone,np.array((math.cos(a)*.9,12.5+math.sin(a)*1.2,0))+offset,np.array((math.cos(b)*.9,12.5+math.sin(b)*1.2,0))+offset,.25,.25,'leather')
