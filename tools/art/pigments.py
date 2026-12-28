"""Seven-value ramps. Shadow hue is chosen per material, never mixed with black."""
from PIL import Image, ImageDraw
from random import Random
from math import floor, sin, cos, pi
import zlib

RAMPS = {
    # metal
    'iron':     '0b1021 162138 2c4157 465f71 739299 a1c5bc def4dc',
    'pitch':    '090919 151426 242238 39354c 504e62 6d7482 9aafb0',
    'steel':    '11162b 29304b 404f71 657fa0 93b5cd d0e9ed f4fdef',
    'gilt':     '42192a 753123 a94f28 d98937 f9b952 ffdf85 fff6bc',
    'copper':   '281427 59202b 893727 b9532c df8243 f6b770 ffe2a1',
    'bronze':   '23192e 563135 83483a a76a3d d79a5c f2c777 f8eab9',
    'verdigris':'10132b 0b2f3c 155059 257673 55a992 90d4b0 e0fcd2',
    'pearl':    '272040 514c71 847797 aca4ba d3cfd5 f3e5e2 fff9ea',
    'ice':      '171e40 1c4066 267199 37a3c4 76daea b5fbff fffdec',
    'storm':    '0b1c3c 0a4065 05759e 08bbe2 48eeff b8ffff fffff8',
    'spirit':   '171449 35205c 642b93 964be2 c076ff f3b5ff fff3ff',
    'jade':     '14213a 0b484d 00806f 12b88a 71eab1 c8fbb5 f5ffde',
    'ember':    '4f1226 941c1e d83614 ff721e ffb42a ffe57b fffbd7',
    'sun':      '662233 9c4022 d87621 f7ba32 ffe667 fffaad ffffff',
    'ghost':    '182044 273678 3865b2 4895ef 83d2ff beeafa f8fcff',
    # cloth, paint, leather
    'wine':     '210f24 3c1128 68172e 962133 c93939 e6664c ffab6e',
    'scarlet':  '2e122e 62192d a32733 c73238 e74a37 f78351 ffc07a',
    'ocean':    '081225 101e36 113855 185478 227b95 5ea5ac 9dd9d4',
    'indigo':   '121029 1b1940 302969 464692 636bb8 82a2e8 c2dff4',
    'violet':   '140d26 251545 402457 643775 915097 c484b7 f3c2dc',
    'blush':    '441636 682345 a33760 ca5374 eb8193 fbb9b4 fff0db',
    'linen':    '372037 65403e 935e45 b98457 e5ae6a f6da9a fff0be',
    'snow':     '23233a 424663 6e7c91 95a3b2 bbc7c9 e0e1d3 fffae7',
    'ink':      '050615 0c0b1b 16162a 212139 343654 525671 767e97',
    'bark':     '170f23 321a2a 502d31 704136 965940 bb8051 e3b97c',
    'hide':     '1d1122 341c28 4d2730 6c352c 995339 c77f4a eaae6c',
    'umber':    '100d20 261625 3c232b 583231 7a4a39 9c7351 c89f75',
    'moss':     '0e1725 182b32 284235 455837 707839 a6a749 dedb82',
    'pine':     '0a1422 0a2b31 114038 20614a 338457 6cb75d bbd989',
    'leaf':     '14212d 1a3e32 2b6437 4e923f 84bd4a b8e25e f3fca8',
    'sand':     '3d263a 67403b 956045 bf8b54 d8ad69 f2ce87 f9eab7',
    'basalt':   '0b1020 1a1b30 292e42 404655 575f68 838584 a6a79b',
    # anatomy
    'bone':     '322039 5d4351 8f6e5e ac9277 d0b990 eedbab fff8d8',
    'rust':     '291326 531827 7c2421 af341c d9581e f38238 f9b859',
    'flax':     '382035 70332c 9c5635 c58041 eaaa55 ffdb8d fff1b6',
    'skin':     '391626 692632 944034 b85a42 db7a54 f6a574 ffcd94',
    'fair':     '53243b 883b3c ad5448 d67c5e eda17b f7bf90 ffdfad',
    'pale':     '33233e 644156 a36165 ca8477 eca788 f6caa7 ffefd0',
    'umber_skin':'210f25 3b1a2a 582835 7b3b37 9d5140 c27954 e7a470',
    'dusk':     '180d20 30142a 4f2130 672f34 874233 a85d3e d68955',
    'undead':   '12102a 1c273f 314052 3e6060 608570 93ab7d cedad2',
    'peat':     '0b1626 1d2b37 383f3d 505944 788052 a6a565 d4c37f',
    'fur':      '17111e 2f1e2a 4b3838 685348 8c7053 b49972 e5c693',
    'wolf':     '171628 292638 414251 635e64 877a73 b39881 cfbba2',
    'frost':    '111935 183052 2b4d70 3f7592 61a1b1 98c7cd e2f6d8',
    'scale':    '081425 0c2e3b 124b4a 1f6960 318977 64af86 ade1a0',
    'coral':    '42143a 79213b aa363c d75442 ef764f ffaa68 f8dda0',
}
METAL = set('iron pitch steel gilt copper bronze verdigris pearl ice'.split())
GLOW = set('storm spirit ghost ember jade sun'.split())
PALETTE = {k:[tuple(bytes.fromhex(c)) for c in v.split()] for k,v in RAMPS.items()}
def color(k,v=3):
    return PALETTE[k][min(6,max(0,int(v)))]
def seed(key):
    return zlib.crc32(str(key).encode())

def paint(width,height,material,face,salt,style,variant,design=None):
    """Paint the unfolded plane in discrete clusters at the model's texel density."""
    rng=Random(salt)
    m=material
    if not style:
        style=('steel' if m in METAL else 'shine' if m in GLOW else
               'hair' if m in ('rust','flax') else 'cloth')
    bias={'top':1,'base':-1,'back':0,'left':0,'right':0,'front':0}[face]+variant
    def pigment(v): return color(m,v+bias)
    w,h=width,height
    ink=Image.new('RGB',(w,h),pigment(3))
    d=ImageDraw.Draw(ink)
    def line(x,y,u,v,i): d.line((x,y,u,v),fill=pigment(i))
    def bar(x,y,u,v,i): d.rectangle((x,y,u,v),fill=pigment(i))
    if style=='pelt':
        # Staggered tufts, in a darker saddle falling into a pale belly.
        for x in range(0,w,2):
            end=h//3+rng.randrange(max(1,h//6))
            bar(x,0,x+1,end,2)
            line(x,end,x,end+1,2)
            under=3*h//4+rng.choice((0,0,1,-1))
            if under<h:bar(x,under,x+1,h-1,4)
        for i in range(w*h//15+1):
            x,y=rng.randrange(w),rng.randrange(h)
            v=(2 if y<h//3 else 3 if y<3*h//4 else 4)+rng.choice((1,1,-1))
            line(x,y,x+1,y,v);line(x+1,y+1,x+1,y+2,v)
        if h>=4:line(0,0,w-1,0,4)
    elif style in ('hair','wood','plume'):
        for x in range(w):
            i=rng.choice((2,3,3,4))
            cut=rng.randrange(1,h+1)
            line(x,0,x,h-1,i)
            if cut<h:line(x,cut,x,h-1,i-1)
            if x%3==0:line(x,0,x,min(h//4,cut),i+1)
        if style=='plume' and w>4:
            for x in range(w//2):line(x,h-1-x%2,w//2,h-x*2-2,2)
            line(w//2,0,w//2,h,4)
        if h>=4:line(0,h-1,w-1,h-1,2)
    elif style in ('steel','panel','rim','polish','rivet','polished','armor'):
        # Broad horizontal reflections, broken rim light and a cool lower edge.
        if h>2:
            bar(0,0,w-1,h//3,4)
            bar(0,(2*h+1)//3,w-1,h-1,2)
        if w>=5 and h>=3:
            x0=rng.randint(w//6,w//2)
            for y in range(h):
                x=x0-y//2
                line(x,y,x+max(0,w//7-1),y,5 if y<h//3+1 else 4 if y<h*2//3 else 3)
        if w>=4 and h>=4:
            line(w-1,1,w-1,h-1,2);line(0,0,0,h-2,4)
            line(0,h-1,w-1,h-1,1)
            if style in ('rivet','panel','armor'):
                line(1,1,w-2,1,2)
                if h>5:line(1,h-2,w-2,h-2,4)
                if w>5:
                    for x in [1,w-2]:
                        line(x,1,x,h-1,2)
                        if h>5:
                            for y in [2,h-3]:
                                line(x,y,x,y+1,1);line(x,y,x,y,5)
            if style in ('rim','armor'):
                line(0,0,0,h-1,5);line(w-1,0,w-1,h-2,4)
                line(0,h-2,w-1,h-2,4)
        if h>=2:line(0,0,w-1,0,5)
        if w>=3:line(1,0,max(1,w//3),0,6)
    elif style=='shine':
        bar(0,0,w-1,h-1,4)
        if min(w,h)>3:d.rectangle((0,0,w-1,h-1),outline=pigment(2))
        if min(w,h)>4:bar(2,2,w-3,h-3,6)
        else:line(0,0,w-1,0,6)
    elif style in ('flat','solid'):
        pass
    elif style=='scale':
        for y in range(-1,h,3):
            for x in range(-2,w,4):
                i=x+(y//3%2)*2
                bar(i,y,i+2,y+2,3);line(i+1,y+2,i+2,y+2,2)
                line(i+1,y,i+2,y,4)
    else:
        if w>4 and h>4:
            # Folds, scuffs and blocks of reflected light, never per-pixel noise.
            for j in range((w*h)//27+1):
                x,y=rng.randint(0,w-1),rng.randint(0,h-1)
                bar(x,y,x+rng.randrange(1,4),y+rng.randrange(1,3),rng.choice((2,4)))
            for x in range(2,w,4):
                if style in ('cloth','sash','woven'):
                    i=rng.randint(0,max(1,h//3))
                    line(x,h//2+i,x-1,h-1,2)
                    line(x+1,h//2+i+1,x,h-1,4)
        if w>2 and h>2:
            if style in ('leather','woven','sash'):
                line(0,h-2,w-1,h-2,4)
                if style=='leather' and h>=5:
                    for x in range(1,w,3):line(x,1,x,1,5)
            line(0,0,w-1,0,4)
            line(w-1,1,w-1,h-1,2)
            line(0,h-1,w-1,h-1,2)
        if style=='ash':
            for i in range(w*h//22):
                x,y=rng.randrange(w),rng.randrange(h)
                line(x,y,x+1,y,1);line(x,y+1,x+1,y+1,4)
    if design is not None:
        design(ink,face)
    return ink

def emblem(rows,palette,center=(.5,.5),scale=1,mirror=False):
    """An explicit pixel drawing over a face. Dots preserve the underlying material."""
    rows=rows.split('/') if isinstance(rows,str) else rows
    def stamp(im,face):
        width=max(map(len,rows))
        x0=round(im.width*center[0]-scale*width*.5)
        y0=round(im.height*center[1]-scale*len(rows)*.5)
        d=ImageDraw.Draw(im)
        for j,row in enumerate(rows):
            for i,c in enumerate(row):
                if c in ' .': continue
                value=palette[c]
                if isinstance(value,tuple) and len(value)==2:value=color(*value)
                x=x0+(width-i-1 if mirror else i)*scale;y=y0+j*scale
                d.rectangle((x,y,x+scale-1,y+scale-1),fill=value)
    # Small seals can be lit independently of the object carrying them.
    stamp.lit=any(c in palette and isinstance(palette[c],tuple) and len(palette[c])==2
                  and palette[c][0] in GLOW for row in rows for c in row)
    return stamp
