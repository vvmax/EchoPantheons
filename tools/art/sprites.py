"""Pixel drawings in a 32 × 32 inventory cell. Each family shares a pose and
palette with what appears on the mob. Coordinates are deliberately whole texels.
"""
from PIL import Image,ImageDraw
from .pigments import color,emblem,PALETTE
from .armory import sides
from math import sin,cos,pi,radians
from catalog import ASSET

def pigment(t):
    if isinstance(t,tuple):return color(*t) if len(t)==2 else t
    if isinstance(t,str) and t[-1].isdigit():return color(t[:-1],int(t[-1]))
    return color(t) if t in PALETTE else t

class Sprite:
    def __init__(self):
        self.image=Image.new('RGBA',(32,32))
        self.d=ImageDraw.Draw(self.image)
    def line(self,paint,*pts,w=1):
        self.d.line(pts,fill=pigment(paint),width=w)
    def xy(self,paint,*pts):
        self.d.point(pts,fill=pigment(paint))
    def poly(self,paint,*pts,edge=None):
        self.d.polygon(pts,fill=pigment(paint),outline=pigment(edge) if edge else None)
    def box(self,t,x,y,a,b,edge=None):
        self.d.rectangle((x,y,a,b),fill=pigment(t),outline=pigment(edge) if edge else None)
    def round(self,t,x,y,a,b,edge=None):
        self.d.ellipse((x,y,a,b),fill=pigment(t),outline=pigment(edge) if edge else None)
    def gem(self,x,y,r,t='storm',rim='gilt'):
        for i,col in enumerate((rim+'1',rim+'5',t+'1',t+'3')):
            a=r-i
            if a>0:self.poly(col,x-a,y,x,y-a,x+a,y,x,y+a)
        a=max(1,r-3)
        self.poly(t+'5',x-a,y,x,y-a,x+a,y,x,y)
        self.xy(t+'6',x,y-a,x-1,y)
        if a>1:self.line(t+'4',x,y,x+a-1,y)
        if r>2:self.line(rim+'3',x-r+1,y,x,y+r-1,x+r-1,y)
    def spark(self,x,y,t='storm',r=1):
        self.line(t+'4',x-r,y,x+r,y);self.line(t+'4',x,y-r,x,y+r);self.xy(t+'6',x,y)
    def staff(self,x,y,u,v,material='bark',trim='gilt',width=4):
        # A haft points up and right. Wound leather runs across the lit face.
        self.line(material+'0',x,y,u,v,w=width+2)
        self.line(material+'2',x,y,u,v,w=width)
        self.line(material+'4',x-1,y-1,u-1,v-1,w=max(1,width-2))
        n=max(1,round((u-x)/3))
        for i in range(1,n):
            a=round(x+i*(u-x)/n);b=round(y+i*(v-y)/n)
            self.line(material+'1',a-2,b-1,a+1,b+1)
            self.line(material+'5',a-1,b-2,a,b-1)
        self.line(trim+'1',x-2,y-2,x+2,y+2,w=3)
        self.line(trim+'4',x-2,y-2,x+2,y+2)
        self.line(trim+'6',x-2,y-2,x,y)
    def rim(self,x,y,r,t,inside=None,*,w=2):
        """Chiselled ring with two short, high-contrast highlights."""
        self.d.ellipse((x-r,y-r,x+r,y+r),fill=pigment(inside) if inside else None,
                       outline=pigment(t+'1'),width=w+1)
        for start,end,v in ((10,105,3),(105,165,2),(165,274,4),(274,370,3),
                            (202,235,6),(252,278,5),(21,42,5)):
            self.d.arc((x-r,y-r,x+r,y+r),start,end,pigment(t+str(v)),width=w)
        if r>=5:self.d.arc((x-r+1,y-r+1,x+r-1,y+r-1),33,134,pigment(t+'2'),width=1)
    def cord(self,x,y,a,b,t,*,w=3):
        self.line(t+'0',x,y,a,b,w=w+2)
        self.line(t+'2',x,y,a,b,w=w)
        self.line(t+'4',x,y-1,a,b-1,w=max(1,w-2))
    def tile(self,pattern,x,y,palette,sz=1):
        for j,row in enumerate(pattern.split('/')):
            for i,ch in enumerate(row):
                if ch!='.':
                    a,b=x+i*sz,y+j*sz
                    self.box(palette[ch],a,b,a+sz-1,b+sz-1)
    def finish(self,outline='ink0'):
        rgba=self.image
        result=Image.new('RGBA',rgba.size)
        ink=pigment(outline)+(255,)
        for y in range(32):
            for x in range(32):
                p=rgba.getpixel((x,y))
                if p[3]:result.putpixel((x,y),p)
                elif any(rgba.getpixel((i,j))[3] for i,j in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)]
                         if 0<=i<32 and 0<=j<32):result.putpixel((x,y),ink)
        return result

def from_tile(inlay):
    """Expand a tight hand-drawn tile. Dots stay transparent until outlining."""
    x,y,inks,rows=inlay
    w=len(rows[0])
    assert 0<=x<=32-w and 0<=y<=32-len(rows)
    assert w>0 and all(len(row)==w for row in rows)
    sprite=Sprite()
    sprite.tile('/'.join(rows),x,y,inks)
    return sprite.finish()

def hammer(key):
    s=Sprite()
    if key=='mjolnir':
        s.staff(5,26,17,14,'hide','gilt',4)
        s.gem(4,27,3)
        s.line('gilt1',9,15,16,22,w=4)
        s.line('gilt4',10,14,17,21,w=2)
        s.line('gilt6',10,14,13,17)
        # Recessed core between the striking faces.
        s.poly('pitch1',6,10,14,2,29,17,21,25)
        s.poly('iron3',8,9,15,3,28,16,21,23)
        s.line('steel5',11,6,14,3,28,17)
        s.line('pitch0',9,12,19,22,25,16,w=2)
        for offset in (0,12):
            i=offset
            s.poly('steel1',4+i,8+i,11+i,1+i,17+i,1+i,19+i,3+i,9+i,13+i)
            s.poly('steel3',4+i,8+i,10+i,2+i,14+i,2+i,6+i,10+i)
            s.line('steel6',4+i,8+i,10+i,2+i,15+i,2+i)
            s.line('steel4',6+i,10+i,11+i,5+i)
            s.line('iron0',7+i,11+i,16+i,2+i)
            s.line('ice4',8+i,11+i,11+i,8+i)
            s.xy('ice6',9+i,10+i)
            if i==0:s.line('gilt1',9,14,20,3,w=2)
        s.line('gilt4',9,14,19,4,w=2)
        s.line('gilt6',9,13,12,10)
        s.line('gilt4',15,20,25,10,w=2)
        s.line('gilt6',18,16,21,13)
        s.gem(17,12,6)
        s.spark(25,4)
        s.xy('ice4',27,7,23,7)
        s.line('storm3',5,13,3,15,6,15,3,18)
        s.xy('storm6',4,15,4,17)
    else:
        s.staff(6,25,18,13,'bark','copper',3)
        s.poly('iron1',9,8,15,2,29,16,23,22)
        s.poly('steel3',9,8,15,2,28,15,22,21)
        s.line('steel5',9,8,15,2,28,15,w=2)
        s.line('steel1',11,10,16,5,21,10,19,12)
        s.line('steel4',20,18,25,13,28,16,w=2)
        s.poly('hide1',12,12,19,5,25,11,18,18)
        s.line('copper5',13,12,19,6)
        s.line('copper3',17,16,23,10)
        s.box('copper',17,10,20,13)
        s.line('gilt5',17,12,17,10,19,10)
        s.line('wine3',3,23,3,27,6,28,6,30,w=2)
    return s.finish()

def shard():
    s=Sprite()
    s.poly('iron2',5,19,11,11,16,12,14,9,22,4,29,10,20,24,12,27)
    s.poly('steel4',6,18,12,11,16,12,14,9,22,4,25,7,12,22)
    s.line('steel6',5,19,12,11,16,12,14,9,21,4,24,6)
    s.poly('iron1',7,20,17,17,24,8,28,10,19,23,12,26)
    s.line('gilt3',9,22,17,19,24,10,w=2)
    s.line('gilt5',9,21,13,19)
    s.line('storm3',23,6,18,14,21,14,12,21,w=2)
    s.line('storm6',22,7,17,14,20,14,14,19)
    s.line('steel4',14,25,18,23)
    s.spark(9,7,'storm',2)
    s.spark(24,22)
    s.poly('steel4',3,24,7,25,4,28)
    return s.finish()

DRAWINGS={'mjolnir':hammer,'ritual_hammer':hammer,'mjolnir_shard':lambda k:shard()}
def group(names):
    def register(func):
        for name in names.split():
            assert name not in DRAWINGS,name
            DRAWINGS[name]=func
        return func
    return register

from . import weapons
from . import gear
from . import seals
from . import trophies
from . import supplies
from . import expedition
from . import insignia

def write(keys=None):
    for k in (keys or DRAWINGS):
        im=DRAWINGS[k](k)
        im.save(ASSET/'textures/item'/(k+'.png'))
if __name__=='__main__':
    from art.sprites import write as export_all
    export_all()
