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

def export_obj(data,name):
 """Portable authoring copy with the same rest transforms and UVs as the game."""
 dest=ROOT/'docs/models';dest.mkdir(parents=True,exist_ok=True);transforms={}
 tw,th=data.get('texture',[512,512])
 for b in data['bones']:
  local=np.eye(4);local[:3,:3]=rotation(b['rotation']);local[:3,3]=b['pivot']
  transforms[b['name']]=transforms.get(b.get('parent'),np.eye(4))@local
 lines=['# EchoPantheons sculpted mesh; Y-up, hard face normals','mtllib '+name+'.mtl','usemtl atlas','s off'];offset=0;uv_index=1
 for mesh in data['meshes']:
  points=np.array(mesh['vertices']);world=np.column_stack((points,np.ones(len(points))))@transforms[mesh['bone']].T
  lines.append('g '+mesh['bone'])
  for x,y,z,_ in world:lines.append('v %.5f %.5f %.5f'%(x,24-y,-z))
  for face in mesh['faces']:
   for u,v in face['uv']:lines.append('vt %.7f %.7f'%(u/tw,1-v/th))
   indices=face['indices'][:3] if face['indices'][2]==face['indices'][3] else face['indices']
   lines.append('f '+' '.join(str(offset+idx+1)+'/'+str(uv_index+j) for j,idx in enumerate(indices)))
   uv_index+=4
  offset+=len(points)
 (dest/(name+'.obj')).write_text('\n'.join(lines)+'\n')
 (dest/(name+'.mtl')).write_text('newmtl atlas\nKd 1 1 1\nmap_Kd ../../src/main/resources/assets/echopantheons/textures/entity/'+name+'.png\n')

def fittings(m,bone,x,y,z,width=1.0):
 m.box('mount',bone,(x,y,z),(width,.65,.35),'gold',bevel=.08)
 m.box('rivet',bone,(x,y,z-.22),(.32,.32,.2),'steel',rot=(0,0,45),bevel=.04)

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

def thor():
 m=Model();m.bone('root',pivot=(0,-1,0));m.bone('chest','root');m.bone('head','chest',pivot=(0,-.6,0));m.bone('beard','head',pivot=(0,-1.1,-2.4))
 m.bone('cloak','chest',pivot=(0,0,2.9),rot=(7,0,0))
 m.bone('right_arm','chest',pivot=(-6.5,1,0),rot=(0,0,6));m.bone('right_elbow','right_arm',pivot=(0,5.5,0),rot=(-9,0,0))
 m.bone('left_arm','chest',pivot=(6.5,1,0),rot=(0,0,-8));m.bone('left_elbow','left_arm',pivot=(0,5.5,0),rot=(-12,0,0))
 m.bone('right_leg','root',pivot=(-2.4,12,0));m.bone('right_knee','right_leg',pivot=(0,6.2,0))
 m.bone('left_leg','root',pivot=(2.4,12,0));m.bone('left_knee','left_leg',pivot=(0,6.2,0))
 m.bone('hammer','right_elbow',pivot=(0,5.3,-.2),rot=(90,0,0))
 # Tapered anatomy underneath the layered equipment.
 m.box('neck','chest',(0,-.4,0),(3,2.5,3.2),'skin',bevel=.3)
 m.box('ribcage','chest',(0,4.5,0),(11,9,5.2),'mail',taper=(.72,.9),bevel=.6)
 m.box('waist','root',(0,10,0),(8.1,4,4.8),'leather',taper=(1.1,1),bevel=.35)
 for s in [-1,1]:
  m.box('breastplate','chest',(s*2.55,3,-2.3),(4.9,5.3,1.45),'steel',taper=(.88,1),rot=(0,s*7,-s*5),bevel=.3)
  m.box('plate rim','chest',(s*2.55,.65,-2.8),(4.7,.35,.4),'gold',rot=(0,0,-s*5),bevel=.06)
  for row in range(2): m.box('lower lamella','chest',(s*2.2,6.1+row*1.15,-2.35),(4.2,1.35,.8),'steel_dark',taper=(.94,1),rot=(0,s*4,0),bevel=.15)
  for j in range(3): fittings(m,'chest',s*(1.1+j*1.2),1.4,-3.08,.5)
  # Inlaid interlace follows the breastplate instead of outlining every face.
  for j in range(3):
   x=s*(1.5+j*.65)
   m.beam('chest knot','chest',(x,2.3,-3.12),(x+s*.65,4.3,-3.12),.10,.08,'gold')
   m.beam('chest knot','chest',(x+s*.65,2.3,-3.14),(x,4.3,-3.14),.10,.08,'gold')
 # Diagonal baldric, belt, buckle, pouch and articulated skirt plates.
 m.beam('baldric','chest',(-4.5,.5,-3.33),(3.2,9.3,-3.0),.9,.28,'leather')
 fittings(m,'chest',-2.7,2.6,-3.56,.9)
 m.box('belt','root',(0,10.4,0),(9.3,1.65,5.5),'leather',bevel=.18)
 m.box('buckle frame','root',(.3,10.4,-2.94),(2.25,1.75,.45),'gold',bevel=.18)
 m.box('buckle inset','root',(.3,10.4,-3.2),(1.45,1.05,.14),'steel_dark',bevel=.08)
 m.box('buckle jewel','root',(.3,10.4,-3.32),(.55,.7,.2),'gem',rot=(0,0,45),bevel=.07)
 for s in [-1,1]:
  for j in range(3):
   m.box('skirt lamella','root',(s*(1.4+j*1.35),12.5,-1.9+j*.35),(1.65,3.1,.7),'steel_dark' if j%2 else 'leather',taper=(.76,1),rot=(0,s*j*18,s*5),bevel=.15)
   fittings(m,'root',s*(1.4+j*1.35),11.4,-2.35+j*.35,.5)
 m.box('hip pouch','root',(4.5,11,1.1),(2.2,3,2.5),'leather',bevel=.35)
 m.box('pouch flap','root',(4.5,10,2.45),(2.5,1.6,.4),'leather',bevel=.12)
 fittings(m,'root',-4.7,10.8,-1,.7)
 # Arms: upper arm, elbow socket, separate forearm, layered bracer and fingers.
 for side,s in [('right',-1),('left',1)]:
  arm=side+'_arm';fore=side+'_elbow';leg=side+'_leg';knee=side+'_knee'
  m.box('upper arm',arm,(0,2,0),(3.4,6,3.7),'skin',taper=(.87,.87),bevel=.35)
  m.box('elbow',fore,(0,.15,0),(2.9,1.7,3.2),'cloth_dark',bevel=.28)
  m.box('forearm',fore,(0,2.7,0),(3,5.4,3.5),'skin',taper=(.9,.9),bevel=.35)
  for j in range(3): m.box('gauntlet plate',fore,(0,1.2+j*1.05,-1.45),(3.5-j*.15,1.7,1.15),'steel',rot=(0,0,s*2),bevel=.2)
  for y in [1.1,3.5]:
   m.box('bracer band',fore,(0,y,0),(3.45,.4,3.8),'gold_dark',bevel=.07)
  m.box('gloved hand',fore,(0,5.1,-.05),(2.8,2.1,3),'leather',bevel=.27)
  for finger in range(3): m.box('knuckle',fore,(-.85+finger*.85,4.9,-1.62),(.65,.95,.45),'steel',bevel=.1)
  m.box('thumb',fore,(-s*1.5,5.1,-.3),(.8,1.6,1.3),'leather',rot=(0,0,s*18),bevel=.12)
  m.box('thigh',leg,(0,2.8,0),(3.9,6,4.3),'cloth_dark',taper=(.86,.86),bevel=.4)
  m.box('thigh guard',leg,(s*.45,2.8,-1.95),(3.4,4.7,.85),'steel_dark',taper=(.9,1),bevel=.22)
  m.box('knee socket',knee,(0,.2,0),(3.4,2,3.8),'leather',bevel=.3)
  m.box('knee cap',knee,(0,.25,-1.95),(3.3,2.3,1.2),'steel',taper=(.8,1),bevel=.28)
  m.box('shin',knee,(0,3.2,0),(3.1,5.3,3.5),'leather',taper=(.9,.9),bevel=.25)
  m.box('greave',knee,(0,3.25,-1.6),(2.8,4.6,1),'steel',taper=(.85,1),bevel=.22)
  m.beam('greave rib',knee,(0,1.6,-2.18),(0,4.7,-2.05),.22,.18,'gold')
  for y in [2,4.5]: m.box('boot strap',knee,(0,y,0),(3.3,.38,3.75),'gold_dark',bevel=.06)
  m.box('boot',knee,(0,5.5,-.75),(3.7,2.6,5.5),'leather',bevel=.4)
  m.box('toe cap',knee,(0,5.4,-2.6),(3.8,1.7,2.4),'steel_dark',bevel=.3)
  m.box('boot sole',knee,(0,6.6,-.7),(3.9,.55,5.6),'cloth_dark',bevel=.1)
 # Asymmetric forged right pauldron.
 for i in range(3):
  m.box('shoulder lames','right_arm',(-.2-i*.3,-.3+i*.8,0),(5.4-i*.15,1.55,5.6),'steel',rot=(0,0,10-i*5),bevel=.35)
  m.box('pauldron rim','right_arm',(-.25-i*.3,-.8+i*.8,-2.65),(4.8,.23,.28),'gold',rot=(0,0,10-i*5),bevel=.04)
 # Dense fur on left shoulder and collar, shaped tufts break the silhouette.
 for i in range(14):
  a=i*math.pi*2/14
  if math.sin(a)<-.35: continue  # Open front collar leaves the long beard unobstructed.
  m.box('fur mantle','chest',(math.cos(a)*5.2,-.25,math.sin(a)*2.7),(2.4,1.7,2.3),'fur',taper=(.7,.75),rot=(0,i*23,(1 if math.cos(a)>0 else -1)*12),bevel=.22)
 for i in range(13):
  a=i*math.pi*2/13
  m.box('pelt fringe','left_arm',(math.cos(a)*2.6,1.3+(i%3)*.35,math.sin(a)*2.3),(1.1,2.4+(i%3)*.5,1.3),'fur',taper=(.12,.25),rot=(0,i*21,-math.cos(a)*22),bevel=.12)
 for i in range(3):
  m.box('pelt crown','left_arm',((i-1)*1.65,-.4+(i%2)*.2,0),(2.8,1.9,5.1-abs(i-1)*.4),'fur',taper=(.7,.8),rot=(0,(i-1)*12,(i-1)*13),bevel=.28)
 for i in range(7):
  m.box('pelt top tuft','left_arm',((i%3-1)*1.5,-.7,(i//3-1)*1.7),(1.4,1.2,2.4),'fur',taper=(.35,.5),rot=(15,i*43,-12),bevel=.14)
 # Split, folded crimson cloak and stitched border.
 for i in range(5):
  x=(i-2)*1.7
  m.box('cloak fold','cloak',(x,9.3,.15+abs(i-2)*.28),(1.95,17.5-(i%2)*.8,.38),'cloth_red',taper=(1.05,1),rot=(-3,0,(i-2)*-1.8),bevel=.04)
  m.box('cloak tail','cloak',(x,18.2-(i%2)*.8,.6+abs(i-2)*.28),(1.85,3.3,.38),'cloth_red',taper=(.35,1),rot=(-4,0,(i-2)*-2),bevel=.04)
 for s in [-1,1]:
  m.beam('cloak woven edge','cloak',(s*4.1,2,.6),(s*4.45,17.5,1.15),.22,.15,'gold_dark')
 # Smaller sculpted face with cheek planes, nose bridge and an expressive brow.
 m.box('head','head',(0,-3.4,0),(6.5,6.8,5.8),'skin',taper=(.86,.9),bevel=.55)
 m.box('jaw','head',(0,-.9,-.3),(5.2,2.1,4.7),'skin',taper=(.8,.9),bevel=.3)
 m.box('nose bridge','head',(0,-3.2,-3.12),(.85,2.05,1.1),'skin',taper=(1.1,1),bevel=.12)
 m.box('nose tip','head',(0,-2.25,-3.5),(1.25,.7,.75),'skin',bevel=.13)
 for s in [-1,1]:
  m.box('ear','head',(s*3.25,-3,0),(1,1.9,1.5),'skin',rot=(0,0,s*-8),bevel=.19)
  m.box('eye socket','head',(s*1.48,-3.85,-2.93),(1.8,1.02,.25),'hair_shadow',rot=(0,0,s*-5),bevel=.08)
  m.box('eye','head',(s*1.48,-3.85,-3.1),(1.25,.52,.15),'eye',bevel=.025)
  m.box('iris','head',(s*1.32,-3.86,-3.2),(.36,.48,.12),'gem',bevel=.02)
  m.box('brow','head',(s*1.5,-4.5,-3.1),(2.2,.55,.7),'hair',rot=(0,0,s*-10),bevel=.08)
  m.box('cheek','head',(s*2,-2.3,-2.75),(1.7,1.3,.6),'skin',rot=(0,0,s*-12),bevel=.18)
 # Swept locks, tapered side/back hair and small bound temple braids.
 for i in range(5):
  x=(i-2)*1.25
  m.box('crown lock','head',(x,-6.7+(i%2)*.15,-.2),(2.05,1.7,6.1),'hair',taper=(.6,.8),rot=(i%2*4,-12,-15),bevel=.25)
 for i in range(3):
  m.box('swept fringe','head',(-2.1+i*1.3,-5.9-i*.22,-2.65),(1.4,2.2,1.15),'hair',taper=(.35,.6),rot=(-8,-12,-28),bevel=.17)
 for i in range(7):
  m.box('back lock','head',((i-3)*.95,-2.4,2.6),(1.65,7.1+(i%2)*.7,1.7),'hair' if i%2 else 'hair_shadow',taper=(.5,.55),rot=(-7,0,(i-3)*-3),bevel=.2)
 for s in [-1,1]:
  m.box('temple lock','head',(s*3.1,-4.4,-.65),(1.1,4.2,3.3),'hair',taper=(.7,.8),rot=(0,s*-10,s*-8),bevel=.18)
  for j in range(5):
   m.box('side braid','head',(s*(3.25+.12*math.sin(j*2)),-1.6+j*.67,-.9+.15*math.cos(j*2)),(.85,1,.85),'hair',rot=(0,j*37,s*8),bevel=.1)
  m.box('braid ring','head',(s*3.4,1.15,-.9),(1.05,.4,1.05),'gold',bevel=.07)
 # Layered moustache and forked beard; no single slab covers the face.
 for s in [-1,1]:
  m.box('moustache','head',(s*1.2,-1.45,-3.16),(2.2,.85,1),'hair',taper=(.7,.8),rot=(0,s*5,s*-14),bevel=.15)
 for i in range(5):
  x=(i-2)*1.0
  m.box('beard lock','beard',(x,1.1,-.6),(1.5,4.5-abs(i-2)*.5,1.55),'hair' if i%2 else 'hair_shadow',taper=(.5,.55),rot=(-5,0,-x*6),bevel=.18)
 for s in [-1,1]:
  for j in range(5):
   m.box('beard braid','beard',(s*(.85+.17*math.sin(j*2)),2.4+j*.62,-.65+.18*math.cos(j*2)),(1.05,1,1.05),'hair',rot=(0,j*35,s*-3),bevel=.12)
  m.box('beard clasp','beard',(s*.85,4.8,-.65),(1.25,.55,1.25),'gold',bevel=.1)
 hammer(m,'hammer',(0,-7,0))
 return m

def atlas():
 im=Image.new('RGB',(512,512));d=ImageDraw.Draw(im)
 for i,(name,color) in enumerate(zip(MATERIALS,COLORS)):
  x=i%4*128;y=i//4*128;rgb=np.array(Image.new('RGB',(1,1),color))[0,0].astype(float)
  rng=np.random.default_rng(1200+i)
  for yy in range(128):
   for xx in range(128):
    grain=rng.normal(0,1.6)
    if name.startswith('hair'): grain+=math.sin(xx*.9+math.sin(yy*.12))*9+math.sin(xx*.33+yy*.03)*4
    elif name=='fur': grain+=math.sin(xx*.54+math.sin(yy*.27)*1.8)*7+math.sin(yy*.8+xx*.2)*3
    elif name=='mail': grain+=(-15 if (xx+((yy//6)%2)*3)%7<2 and yy%6<4 else 3)
    elif name.startswith('cloth'): grain+=((xx%3)-1)*1.7+((yy%3)-1)*1.7
    elif name in ['steel','steel_dark']: grain+=math.sin(xx*.13+yy*.04)*3
    elif name in ['leather','wood']: grain+=math.sin(xx*.2+math.sin(yy*.06))*3
    d.point((x+xx,y+yy),fill=tuple(np.clip(rgb+grain,0,255).astype(int)))
  if name in ['steel','steel_dark']:
   for j in range(12):
    sx=x+int(rng.integers(6,117));sy=y+int(rng.integers(6,120))
    d.line((sx,sy,min(x+126,sx+int(rng.integers(2,9))),sy-1),fill=tuple(np.clip(rgb+17,0,255).astype(int)))
  if name=='leather':
   for row in range(7,128,16):
    for col in range(6,128,8): d.line((x+col,y+row,x+col+2,y+row+1),fill='#705542')
 (ASSET/'textures/entity').mkdir(parents=True,exist_ok=True)
 im.save(ASSET/'textures/entity/thor.png');im.save(ASSET/'textures/entity/mjolnir.png')
