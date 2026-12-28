"""Interworld tiles. The floor is quiet between inlays so hazards keep their contrast."""
from math import sin, cos, pi
from random import Random
from PIL import Image, ImageDraw
from .masonry import PALETTE, glyph, shade

GROUND = ['nightstone','duskstone','deepstone','opal','studs','blackstone','electrum','moonstone']
WALL = ['mist','nebula','ashcloud','constellation','azimuth']
for school in range(5):
    GROUND.append('constellated'+str(school))
    WALL.append('obelisk'+str(school))

def ciel(out, name, i):
    rng = Random(23+i)
    sky = Image.new('RGB',(16,16))
    pen = ImageDraw.Draw(sky)
    for y in range(16):
        for x in range(16):
            cloud = sin(pi*x/15)*sin(pi*y/15)
            v = .42+(.29*sin(.4*x+.52*i)+.43*cos(.34*y+.56*x))*cloud+rng.uniform(-.1,.1)
            pen.point((x,y),(22+int(13*v),27+int(11*v),50+int(24*v)))
    for _ in range((0,3,2,6)[i%4]):
        x,y = rng.randrange(16),rng.randrange(16)
        pen.point((x,y),rng.choice(('#63679e','#816ea9','#535885','#8589af')))
    if i == 3:
        for x,y in [(4,9)]:
            pen.line((x,y-2,x,y+2),'#6b80b3')
            pen.line((x-1,y,x+1,y),'#acbbd8')
            pen.point((x,y),'#dbffff')
    elif i == 4:
        pen.polygon([(7,0),(12,7),(8,15),(3,8)],'#99806e')
        pen.polygon([(7,1),(11,7),(8,14),(4,8)],'#423050')
        pen.polygon([(7,3),(10,7),(8,12),(5,8)],'#72b1b8')
        pen.line((7,5,7,10),'#c4f6e8')
    elif i >= 5:
        _,rim,jewel,light = PALETTE[i-5]
        for x in (0,15):
            pen.line((x,0,x,15),'#282341')
            pen.line((1 if not x else 14,0,1 if not x else 14,15),shade(rim,-46))
        pen.polygon([(7,1),(13,7),(8,14),(2,8)],shade(jewel,-34))
        glyph(pen,7,8,i-5,light,1.02,1)
    sky.save(out/(name+'.png'))

def slab(out,name,i):
    colors = ['#44485f','#404461','#484a65','#777e9d','#4b4f6c','#1d1c35','#88604a','#559798']
    rng = Random(89+i)
    color = colors[min(7,i)] if i<8 else PALETTE[i-8][0]
    image = Image.new('RGB',(16,16),color)
    pen = ImageDraw.Draw(image)
    for y in range(16):
        for x in range(16):
            v = rng.randrange(-4,5)+round(3*cos((x-y)*pi/5))
            v += 9 if min(x,y)==0 else -13 if max(x,y)==15 else 0
            pen.point((x,y),shade(color,v))
    for j in range(10):
        x,y = rng.randrange(2,13),rng.randrange(1,14)
        pen.line((x,y,x+rng.randrange(1,3),y),shade(color,rng.choice((-7,8))))
    if i in (0,1,2):
        pen.line((0,14-i,4-i,15),shade(color,-9))
    if i == 3:
        pen.rectangle((1,1,14,14),outline='#616788')
        for d in (4,11):
            pen.line((6,d,9,d),'#909db4')
        pen.rectangle((6,6,9,9),outline='#9fb4be')
    if i == 4:
        for x in (0,13):
            for y in (0,13):
                pen.rectangle((x,y,x+2,y+2),'#38324f')
                pen.point((x+1,y+1),'#d0a669')
    if i==6:
        for j in range(2,14):
            pen.line((1,j,14,j),shade(color,round(10*cos(j*pi/7)+7*sin(j+1))))
        pen.line((0,0,15,0),'#cca673')
        pen.line((0,2,15,2),'#af8059')
        pen.line((0,13,15,13),'#bd8959')
        for x in (2,13):pen.rectangle((x,7,x+1,8),'#b88c69')
    if i==7:
        for y in range(16):
            for x in range(16):
                d=max(abs(7.5-x),abs(7.5-y))
                if d in (7.5,6.5,5.5) or abs(12-x-y)<1:
                    pen.point((x,y),shade(color,43 if d==6.5 else -34 if d==7.5 else 15))
        if i==7:
            pen.rectangle((3,3,12,12),'#87bcc5')
            pen.rectangle((4,4,11,11),'#9cd0d3')
            pen.rectangle((6,6,9,9),'#daeadd')
    if i>=8:
        _,rim,jewel,light=PALETTE[i-8]
        pen.rectangle((1,1,14,14),outline=shade(rim,-34))
        pen.polygon([(7,3),(12,7),(8,12),(3,8)],shade(jewel,-33))
        pen.rectangle((7,7,8,8),light)
    image.save(out/(name+'.png'))

def archway(path):
    # A thin band of light wraps the cut in the night. The two halves
    # continue directly across the boundary between the clickable blocks.
    sky=Image.new('RGB',(16,32))
    pen=ImageDraw.Draw(sky)
    for x in range(16):
        for y in range(32):
            a=abs(x-7.5);z=abs(y-15.5)
            d=a+z*.37
            if d<1.6:color='#ffffe5'
            elif d<2.8:color='#a3ffdf'
            elif d<4.2:color='#53c0c4'
            elif d<5.3:color='#3f668e'
            elif d<6.45:color='#383960'
            elif d<8 and round(d*2)%3==0:color='#5d5ba1'
            else:color='#241e4a'
            pen.point((x,y),color)
    for x,y,r in [(8,4,3),(3,12,2),(12,23,1),(7,26,2),(2,21,0),(12,7,1),(5,30,1)]:
        pen.line((x,y-r,x,y+r),'#c4b8ff')
        pen.line((x-r//2,y,x+r//2,y),'#e2daf6')
        pen.point((x,y),'#fffae8')
    sky.crop((0,0,16,16)).save(path/'threshold_high.png')
    sky.crop((0,16,16,32)).save(path/'threshold_low.png')

def tiles(path):
    archway(path)
    for i,name in enumerate(GROUND):slab(path,name,i)
    for i,name in enumerate(WALL):ciel(path,name,i)
