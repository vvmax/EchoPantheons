"""Voxel construction kit, shared by the Forge block renderer and native Fabric models."""
from PIL import Image,ImageDraw
from math import sin,cos,pi
import random,zlib
from content import objects, SCHOOLS, MODERN, ASSET, BLOCKS, dump, table
from art.observatory import GROUND, WALL, tiles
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

tiles(dest)

# Alternating cold and warm edges make the suspended star readable at icon size.
for key,colors in {
    'heartglass':('#34316f','#595da2','#4abfff','#a1fff1','#ecffef'),
    'roseglass':('#502660','#93457d','#e57aba','#ffafd3','#fff2da'),
    'sunbrass':('#562f35','#994929','#e69140','#ffda7c','#fff0b4'),
}.items():
    im=Image.new('RGB',(16,16));d=ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            p=min(x,15-x,y,15-y)
            facet=0 if p==0 else 1 if x+y>22 else 2 if x>y else 3
            if p==0 and x+y<13:facet=2
            if 10<=x+y<=11 and p>0 or p==1 and x+y<11:facet=4
            d.point((x,y),colors[facet])
    im.save(dest/(key+'.png'))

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
        if k!='runic_altar':g=min(5,variant)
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
        if k=='pantheon_altar' and variant==6:
            # The open portal is the original block with a different state.
            # No temporary blocks are placed in somebody's base.
            for x in (0,13):
                box('blackstone',x,15,5,x+3,28,11)
                box('electrum',x,22,4,x+3,24,12)
                box('moonstone',x,28,6,x+3,31,10)
            box('azimuth',3,15,7,13,28,9)
            box('electrum',2,27,6,14,29,10)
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
    elif k=='rift_pylon':
        level=variant%8
        school=level-1 if 1<=level<=5 else 5
        etched='obelisk'+str(school) if school<5 else 'shadow'
        light='inlay'+str(school) if school<5 else 'blackstone'
        if variant<8:
            step('blackstone',0,0,2);step('electrum',1,2,1);step('shadow',2,3,2)
            step('deepstone',4,5,10);step('electrum',3,14,2)
            plate(etched,5,8,9,4)
            for x in (2,12):
                for z in (2,12):box('electrum',x,3,z,x+2,9,z+2)
        else:
            step('blackstone',3,0,2)
            step('electrum',6,2,1)
            step(light,6,4,10);step(etched,4,5,8)
            for x in (1,13):
                box('electrum',x,0,5,x+2,7,11);box('electrum',x+.5,7,7,x+1.5,11,9)
            step('moonstone' if school<5 else 'coals',7,14,2)
    elif k=='waystone':
        # The star hangs inside two open compass arcs. The two pairs of
        # cardinal points have different heights and enamel inlays.
        step('deepstone',1.5,0,1.5)
        step('electrum',2.5,1.5,.75);step('blackstone',3,2.25,1.25)
        step('opal',4,3.5,.75)
        for turn in (False,True):
            def arc(mat,u,y,w,h,d):
                v=(16-d)/2
                if turn:box(mat,v,y,u,16-v,y+h,u+w)
                else:box(mat,u,y,v,u+w,y+h,16-v)
            for s in (-1,1):
                def jaw(mat,offset,y,width,h,d):
                    arc(mat,8+offset*s-width/2,y,width,h,d)
                jaw('sunbrass',4.2,3.45,2,1.2,2.8)
                jaw('deepstone',5.54,4.35,1.74,2.6,2.44)
                jaw('electrum',6.5,6.35,1.55,5.3 if not turn else 2.4,1.75)
                jaw('sunbrass',6.48,7.23,1.81,1.52,2.5)
                if turn:
                    jaw('heartglass',6.47,8.75,1,1.45,1.32)
                else:
                    jaw('electrum',5.67,11.65,1.57,1.81,1.66)
                    jaw('sunbrass',4.36,13.43,2.12,1.47,1.65)
                    jaw('roseglass',3.31,14.9,1.27,1.1,1.31)
        tile('heartglass',1.48,5,9.3)
        tile('heartglass',2.51,6.75,5.68)
        tile('heartglass',4.05,7.89,3.47)
        box('heartglass',3.25,8.93,7.2,12.75,10.36,8.8)
        box('heartglass',7.09,8.9,3.25,8.91,10.41,12.75)
        tile('moonstone',1.06,14.3,1.31)
    elif k=='seal_pedestal':
        base('marble')
        step('slate',4,5,8)
        step('gold',3,13,1);ring('black_iron',2,14,2,12,2)
        step('rune'+str(variant-1) if variant else 'coals',3,14,1.5)
        plate('inlay'+str(variant-1) if variant else 'black_iron',6,3,6,4)
    elif k=='inscription':
        step('slate',2,0,3)
        box('gold',2,3,6,14,16,10)
        box('text',3,4,5.5,13,15,10.5)
    elif k=='return_cache':
        box('deepstone',1,1,2,15,12,14)
        box('blackstone',0,0,1,16,2,15);box('electrum',0,8,1,16,10,15)
        box('nightstone',.5,10,1.5,15.5,12,14.5)
        box('deepstone',1,12,3,15,14,13)
        for x in (2,12):
            box('electrum',x,1,1,x+2,12,15);box('electrum',x,12,2,x+2,14,14)
        box('gold',6,6,0,10,11,1.5);box('moonstone',7,8,0,9,10,16)
    elif k=='rift_heart':
        step('blackstone',0,0,2);step('electrum',1,2,1);step('deepstone',2,3,2)
        step('gold',5,5,1);step('moonstone',6,6,1)
        for x in (1,13):
            for z in (1,13):
                box('electrum',x,4,z,x+2,8,z+2)
                box('opal',x+.5,8,z+.5,x+1.5,10,z+1.5)
        step('moonstone',6,9,7);step('azimuth',5,10,5)
    elif k=='rift_gate':
        if variant==0:
            box('blackstone',0,0,2,16,2,14)
            box('electrum',0,2,3,16,3,13)
            box('threshold_low',1,3,6,15,16,10)
        else:
            box('threshold_high',1,0,6,15,13,10)
            box('electrum',1,12,4,15,13,12)
            box('azimuth',6,10,3,10,16,13)
        for x in (0,13):
            box('blackstone',x,0,4,x+3,16,12)
            box('electrum',x+.5,0,3,x+2.5,16,13)
            y=11 if variant else 3
            box('moonstone',x,y,3,x+3,y+1,13)
    elif k=='rift_floor':step(GROUND[variant],0,0,16)
    elif k=='rift_wall':step(WALL[variant],0,0,16)
    elif k in ('olive_log','olive_leaves'):
        step(dict(olive_log='olive',olive_leaves='leaves')[k],0,0,16)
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
        n=6 if k in ('pantheon_altar','challenge_focus','runestone') else 7 if k in ('seal_pedestal','rift_pylon') else 4 if cat=='seed' or k=='reflector' else 3 if k=='water_bowl' else 2 if k in ('ritual_lamp','ritual_drum') else 1
        if k=='pantheon_altar':n=7
        if k=='rift_gate':n=2
        if k=='rift_pylon':n=16
        if k=='rift_floor':n=len(GROUND)
        if k=='rift_wall':n=len(WALL)
        for variant in range(n):
            parts=build(k,variant)
            for part in parts:rows.append((k,variant,*part))
            faces={m:'echopantheons:block/'+m for m,*_ in parts}
            faces['particle']=faces[parts[0][0]]
            elements=[]
            for m,x,y,z,x2,y2,z2 in parts:
                surfaces={f:{'texture':'#'+m,'uv':[0,0,16,16]} for f in ('up','down','east','west','north','south')}
                if k in ('rift_floor','rift_wall'):
                    for f,values in surfaces.items():values['cullface']=f
                elements.append({'from':[x,y,z],'to':[x2,y2,z2],'faces':surfaces})
            dump(models/'models/block'/(k+'_'+str(variant)+'.json'),{'textures':faces,'elements':elements})
        dump(models/'blockstates'/(k+'.json'),{'variants':{'mode='+str(i):{'model':'echopantheons:block/'+k+'_'+str(i%n)} for i in range(16)}})
        if cat!='seed':
            dump(models/'models/item'/(k+'.json'),{'parent':'echopantheons:block/'+k+'_0','display':{'gui':{'rotation':[30,225,0],'scale':[.52,.52,.52] if max(p[5] for p in parts)>18 else [.67,.67,.67]}}})
    table('forms',rows)
if __name__=='__main__':write()
