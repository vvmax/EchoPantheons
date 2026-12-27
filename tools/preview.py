"""Orthographic review sheet from the same binary meshes read by the two clients."""
from sculpts import *
from sculpt_thor import rotation
from PIL import ImageDraw,ImageFont
from pathlib import Path
out=Path('docs/visuals');out.mkdir(parents=True,exist_ok=True)
def pose(key):
 world={};points=[];uv=[]
 with open(ASSET/'models'/(key+'.mesh'),'rb') as f:
  def take(fmt):return struct.unpack('>'+fmt,f.read(struct.calcsize('>'+fmt)))
  def word():return f.read(take('H')[0]).decode()
  assert f.read(4)==b'EP01'
  for _ in range(take('H')[0]):
   b,p=word(),word();x,y,z,rx,ry,rz=take('6f');mat=np.eye(4);mat[:3,3]=x,y,z;mat[:3,:3]=rotation((rx,ry,rz))
   if p:mat=world[p]@mat
   world[b]=mat
   count=take('i')[0]
   a=np.frombuffer(f.read(count*40),dtype='>i2').reshape(count,4,5)
   points.append((a[:,:,:3]/512)@mat[:3,:3].T+mat[:3,3]);uv.append(a[:,:,3:].mean(axis=1)/32)
  assert not f.read(1)
 xyz=np.vstack(points)@rotation((0,-23,0)).T@rotation((-6,0,0)).T
 img=np.asarray(Image.open(ASSET/'textures/entity'/(key+'.png')))
 x,y=(np.vstack(uv)*img.shape[0]/512).astype(int).T
 normal=np.cross(xyz[:,1]-xyz[:,0],xyz[:,2]-xyz[:,0])
 normal/=np.maximum(1e-8,np.linalg.norm(normal,axis=1))[:,None]
 light=np.clip(.76+normal@[-.3,-.48,-.36]+.21*(1-abs(normal[:,2])),.46,1.43)
 rgb=np.clip(img[y,x]*light[:,None],0,255).astype('uint8')
 return xyz,rgb
def sheet(name,rows,cols,w,h):
 canvas=Image.new('RGB',(cols*w,((len(rows)+cols-1)//cols)*h),'#101824')
 draw=ImageDraw.Draw(canvas);font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',int(w*.063))
 for index,row in enumerate(rows):
  key,title=row[:2];x=index%cols*w;y=index//cols*h;xyz,rgb=pose(key)
  draw.rounded_rectangle((x+4,y+4,x+w-5,y+h-5),radius=12,fill='#1d2835')
  a=xyz[:,:,:2];mi=a.min(axis=(0,1));mx=a.max(axis=(0,1))
  a=(a-(mi+mx)/2)*min((w-26)/(mx[0]-mi[0]),(h-w*.23-12)/(mx[1]-mi[1]))+[x+w/2,y+(h-w*.16)/2]
  for i in np.argsort(-xyz[:,:,2].mean(axis=1)):draw.polygon(a[i].reshape(-1).tolist(),tuple(rgb[i]))
  draw.text((x+w/2,y+h-w*.103),title,fill='#ebd9b8',font=font,anchor='mm')
 canvas.save(out/(name+'.png'))
rows=list(roster())
sheet('champions',[rows[k] for k in (0,2,14,25+3,32,42,44,58,66,70)],5,390,500)
for i in range(5):sheet('pantheon-'+str(i+1),rows[14*i:14*i+14],5,300,390)
sheet('finale',rows[-3:],3,408,510)
