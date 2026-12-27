"""Voxel construction kit, shared by the Forge block renderer and native Fabric models."""
from PIL import Image,ImageDraw
from math import sin,cos,pi
import random,zlib
from content import objects, SCHOOLS, MODERN, ASSET, BLOCKS, dump, table
from art.masonry import PALETTE,shade,glyph,bronze,wood,silver,vellum,ink

dest=ASSET/'textures/block';dest.mkdir(parents=True,exist_ok=True)
models=MODERN/'assets/echopantheons'
def texture(key,color,kind,school=5):
    out=Image.new('RGB',(32,32),color);d=ImageDraw.Draw(out)
    rng=random.Random(zlib.crc32(key.encode()))
    dark,metal,gem,glow=PALETTE[school]
    if kind=='grain':
        for x in range(32):
            d.line([(x,y) for y in range(32)],shade(color,rng.randint(-17,15)))
        for j in range(11):
            x=rng.randint(0,31)
            d.line([(x+int(2*sin(y*.22+j)),y) for y in range(32)],shade(color,-19 if j%2 else 22))
        for y in (1,29):d.line((0,y,31,y),shade(color,30),2)
    if kind=='stone':
        for _ in range(100):
            x,y=rng.randint(0,31),rng.randint(0,31)
            d.rectangle((x,y,x+rng.randint(0,4),y+rng.randint(0,2)),shade(color,rng.randint(-23,19)))
        for j in (0,16):
            d.line((0,j,31,j),shade(color,-35))
            d.line((0,j+1,31,j+1),shade(color,14))
            d.line((6+j,j,6+j,j+15),shade(color,-30))
    if kind=='metal':
        for j in range(32):
            d.line([(0,j),(31,j)],shade(color,int(cos(j*pi/8)*15+sin(j*pi/16)*8)))
        for j in (4,20):
            d.line([(j,0),(j+8,31)],shade(color,29),2)
        for x in (4,26):
            for y in (4,26):
                d.ellipse((x-2,y-2,x+2,y+2),shade(color,-25),ink)
                d.point((x-1,y-1),shade(color,50))
    if kind in ('cloth','rune','letter','sky'):
        for y in range(32):
            for x in range(32):
                d.point((x,y),shade(color,(x+y)%3*3-5+int(8*sin(x*.53))))
        for j in (1,4,27,30):d.line((j,0,j,31),metal)
        if kind in ('cloth','rune'):
            d.rectangle((1,1,30,30),outline=metal,width=2)
            glyph(d,16,16,school,glow,2.4,3)
        if kind=='letter':
            for j in range(6):
                x=8
                for i in range(3):
                    r=x+rng.randint(2,5)
                    d.line((x,5+j*4,r,5+j*4),shade(wood,-17),2)
                    x=r+2
        if kind=='sky':
            for _ in range(46):
                d.point((rng.randint(0,31),rng.randint(0,31)),glow)
            glyph(d,16,16,5,gem,2.8,2)
    if kind=='leaves':
        for j in range(110):
            x=rng.randint(0,32);y=rng.randint(0,32)
            d.polygon([(x-2,y-2),(x+3,y-3),(x+1,y+2),(x-3,y+3)],shade(color,rng.randint(-29,27)))
        for x,y in [(4,9),(16,25),(25,12)]:d.ellipse((x,y,x+3,y+5),'#3a2846')
    if kind=='water':
        for y in range(3,30,6):
            for x in range(1,30,9):d.line([(x,y),(x+3,y-1),(x+6,y)],shade(color,42))
    d.line([(0,31),(0,0),(31,0)],shade(color,26))
    d.line([(1,31),(31,31),(31,1)],shade(color,-36))
    out.save(dest/(key+'.png'))

for k,c,style in [
    ('slate','#485263','stone'),('sandstone','#b58950','stone'),('marble','#c4c7bf','stone'),
    ('oak','#704130','grain'),('olive','#887244','grain'),('leaves','#53763e','leaves'),
    ('gold',bronze,'metal'),('iron',silver,'metal'),('black_iron','#353244','metal'),
    ('text',vellum,'letter'),('water','#378fb8','water'),('mirror','#87cbe3','metal'),
    ('coals','#482943','stone'),('flame','#ffb737','metal'),('shadow','#352e4c','stone'),
    ('stars','#2d2950','sky'),('glass','#7064ab','metal'),('rice','#abdb52','grain'),
    ('flax','#7d83d6','grain'),('cucumber','#4d9b40','grain'),('stem','#568336','grain')
]:texture(k,c,style)
for i,(base,trim,gem,light) in enumerate(PALETTE):
    texture('rune'+str(i),base,'rune',i)
    texture('banner'+str(i),base,'cloth',i)
    texture('inlay'+str(i),gem,'metal',i)

rows=[]
def build(k,variant):
    parts=[]
    def box(mat,*bounds):
        assert len(bounds)==6 and all(0<=v<=32 for v in bounds),(k,bounds)
        assert all(bounds[i]<bounds[i+3] for i in range(3)), (k,bounds)
        parts.append((mat,*bounds))
    def ring(mat,x,y,z,w,h,t=1):
        box(mat,x,y,z,x+w,y+h,z+t)
        box(mat,x,y,z+w-t,x+w,y+h,z+w)
        box(mat,x,y,z+t,x+t,y+h,z+w-t)
        box(mat,x+w-t,y,z+t,x+w,y+h,z+w-t)
    def step(mat,x,y,h):
        box(mat,x,y,x,16-x,y+h,16-x)
    def tile(mat,w,y,h):
        a,b=8-w/2,8+w/2
        box(mat,a,y,a,b,y+h,b)
    def base(stone='slate'):
        step(stone,1,0,2);step('black_iron',2,2,1);step(stone,3,3,2)
    def plate(mat,y=4,w=7,h=7,edge=3):
        a,b=8-w/2,8+w/2
        box(mat,a,y,edge-.5,b,y+h,edge)
        box(mat,a,y,16-edge,b,y+h,16.5-edge)
        box(mat,edge-.5,y,a,edge,y+h,b)
        box(mat,16-edge,y,a,16.5-edge,y+h,b)
    name,cat,g,_,_=objects[k]
    if cat=='altar':
        if k!='runic_altar':g=variant
        stone=['slate','oak','black_iron','sandstone','marble','shadow'][g]
        base(stone)
        step(stone,3,5,6)
        for x in (2,11):
            for z in (2,11):box('gold' if g>=3 else 'iron',x,3,z,x+3,11,z+3)
        plate('rune'+str(g),4,6,6)
        step('black_iron',2,10,1)
        if k=='runic_altar':
            box('iron',4,11,5,12,13,11)
            box('black_iron',1,13,4,13,16,12)
            box('iron',0,14,4,2,16,12)
            box('iron',13,13,5,15,16,11)
            box('iron',15,14,6,16,16,10)
            box('rune0',4,16,5,10,16.25,11)
        elif k=='challenge_focus':
            step('gold',3,11,1)
            step('coals',4,12,1)
            for x,z in [(1,1),(1,12),(12,1),(12,12)]:box('iron',x,11,z,x+3,14,z+3)
            tile('rune'+str(g),6,13,1)
        else:
            step(stone,0,11,2);ring('gold',1,13,1,14,1);step('rune'+str(g),3,13,1)
            for x,z in [(0,0),(0,12),(12,0),(12,12)]:box('inlay'+str(g),x,13,z,x+4,16,z+4)
    elif k=='runestone':
        step('slate',2,0,3);step('black_iron',3,3,1);step('slate',4,4,10)
        step('iron',4,13,1);step('slate',5,14,2)
        plate('rune'+str(variant),5,7,7,4)
    elif k=='slavic_marker':
        step('slate',2,0,3);step('oak',4,3,11)
        step('gold',3,4,1);step('oak',3,14,1);step('oak',5,15,1);plate('rune1',6,7,7,4)
    elif k=='japanese_marker':
        step('slate',2,0,2);step('oak',6,2,13)
        box('inlay2',1,12,5,15,14,11);box('black_iron',0,14,5,16,15,11)
        box('banner2',4,4,4,12,12,6);box('banner2',4,4,10,12,12,12)
    elif k=='egyptian_marker':
        step('sandstone',1,0,2);step('gold',3,2,1);step('sandstone',4,3,10)
        step('gold',5,13,2);step('gold',6,15,1);plate('rune3',4,7,8,4)
    elif k in ('greek_marker','water_bowl','ritual_basket'):
        mat='marble' if k=='greek_marker' else 'oak' if k=='ritual_basket' else 'slate'
        step(mat,2,0,2);step(mat,5,2,3);step('gold',4,5,1)
        step(mat,2,6,2);ring(mat,1,8,1,14,3,2);ring('gold',1,11,1,14,1)
        if variant:step('water' if variant==1 else 'inlay2',3,8,3)
    elif k in ('wind_banner','war_banner','trial_banner'):
        step('iron',3,0,2);step('oak',7,2,26);step('gold',6,28,2)
        box('gold',1,25,6,15,27,10)
        box('banner'+str(g),3,8,5.75,13,25,6.25)
        for x in (3,7,11):box('inlay'+str(g),x,6,6,x+2,8,6.5)
    elif k in ('ritual_gong','ritual_bell','ritual_drum'):
        step('oak',2,0,2)
        if k=='ritual_drum':
            step('oak',5,2,3);step('gold',2,5,1);step('inlay2',2,6,7);ring('gold',2,12,2,12,2)
            step('text' if not variant else 'rune2',3,13,1)
        else:
            for x in (1,13):box('oak',x,0,6,x+2,14,10)
            box('gold',0,14,6,16,16,10)
            if k=='ritual_bell':
                step('black_iron',7,2,12);step('gold',4,5,6);step('gold',5,11,2);step('gold',3,4,1)
            else:
                box('gold',4,3,6,12,14,10);box('gold',3,4,6,13,13,10);step('black_iron',7,13,1)
                box('rune0',5,5,5.5,11,12,10.5)
    elif k=='ritual_lamp':
        step('slate',3,0,2);step('iron',6,2,4);step('gold',3,6,1)
        step('flame' if variant else 'coals',4,7,6)
        for x,z in [(3,3),(3,12),(12,3),(12,12)]:box('black_iron',x,7,z,x+1,13,z+1)
        step('black_iron',3,13,1);step('gold',5,14,1);step('black_iron',7,15,1)
    elif k=='reflector':
        base()
        box('gold',3,5,6,13,16,10);box('mirror',4,6,5.5,12,15,6);box('rune5',4,6,10,12,15,10.5)
        for j,w in enumerate((2,4,6)):
            box('inlay0',8-w/2,5,0.5+j,8+w/2,5.6,1.5+j)
        for _ in range(variant):
            parts=[(m,16-z2,y,x,16-z,y2,x2) for m,x,y,z,x2,y2,z2 in parts]
    elif k in ('seal_pedestal','waystone','rift_pylon'):
        base('marble' if k=='seal_pedestal' else 'shadow')
        step('slate' if k=='seal_pedestal' else 'shadow',4,5,8)
        step('gold',3,13,1);ring('black_iron',2,14,2,12,2)
        step('rune'+str(variant-1) if variant else 'coals',3,14,1.5)
        plate('inlay'+str(variant-1) if variant else 'black_iron',6,3,6,4)
        if k=='rift_pylon':
            step('glass',6,16,4);step('rune'+str(variant-1) if variant else 'stars',4,20,8)
            step('gold',5,28,1)
    elif k=='inscription':
        step('slate',2,0,3)
        box('gold',2,3,6,14,16,10)
        box('text',3,4,5.5,13,15,10.5)
    elif k=='return_cache':
        box('shadow',1,0,1,15,13,15);ring('gold',1,9,1,14,1)
        box('gold',6,6,0,10,11,1);step('rune5',4,13,1)
    elif k in ('rift_gate','rift_heart'):
        base('shadow');step('stars',4,5,9);step('glass',3,14,2)
        if k=='rift_gate':
            for x in (0,13):box('gold',x,0,6,x+3,28,10)
            box('stars',3,16,7,13,29,9);box('shadow',0,28,5,16,31,11)
    elif k in ('olive_log','olive_leaves','rift_floor','rift_wall'):
        step(dict(olive_log='olive',olive_leaves='leaves',rift_floor='shadow',rift_wall='stars')[k],0,0,16)
    elif cat=='seed':
        if k=='olive_sapling':
            step('olive',7,0,7+2*variant);step('leaves',4,6+variant,4+variant);step('leaves',6,10+variant,2+variant)
        else:
            plant=k.split('_')[0]
            for i,(x,z) in enumerate([(3,3),(10,4),(5,9),(11,11)]):
                h=3+variant*3-i%2
                box('stem',x,0,z,x+1,h,z+1)
                for side in (-1,1):
                    box('stem',x+side*2,h/2,z,x+1+side*2,h*.75+1,z+2)
                    box('stem',min(x,x+side*2),h/2,z,max(x,x+side*2)+1,h/2+1,z+1)
                if variant>=2:
                    box(plant,x-1,h-1,z-1,x+2,h+variant,z+2)
    assert parts,k
    return parts

def write():
    for k,(_,cat,_,_,_) in objects.items():
        if cat not in BLOCKS:continue
        n=6 if k in ('pantheon_altar','challenge_focus','runestone') else 7 if k in ('seal_pedestal','waystone','rift_pylon') else 4 if cat=='seed' or k=='reflector' else 3 if k=='water_bowl' else 2 if k in ('ritual_lamp','ritual_drum') else 1
        for variant in range(n):
            parts=build(k,variant)
            for part in parts:rows.append((k,variant,*part))
            faces={m:'echopantheons:block/'+m for m,*_ in parts}
            faces['particle']=faces[parts[0][0]]
            elements=[]
            for m,x,y,z,x2,y2,z2 in parts:
                elements.append({'from':[x,y,z],'to':[x2,y2,z2],'faces':{f:{'texture':'#'+m,'uv':[0,0,16,16]} for f in ('up','down','east','west','north','south')}})
            dump(models/'models/block'/(k+'_'+str(variant)+'.json'),{'textures':faces,'elements':elements})
        dump(models/'blockstates'/(k+'.json'),{'variants':{'mode='+str(i):{'model':'echopantheons:block/'+k+'_'+str(i%n)} for i in range(16)}})
        if cat!='seed':
            dump(models/'models/item'/(k+'.json'),{'parent':'echopantheons:block/'+k+'_0','display':{'gui':{'rotation':[30,225,0],'scale':[.52,.52,.52] if max(p[5] for p in parts)>18 else [.67,.67,.67]}}})
    table('forms',rows)
if __name__=='__main__':write()
