"""Pixel textures for the expedition, with layered metalwork, thread and carved glyphs."""
from PIL import Image, ImageDraw, ImageFilter, ImageChops
from math import cos,sin,pi
from pathlib import Path
import zlib, random
from content import objects, SCHOOLS, MODERN, ASSET, ROOT, BLOCKS

# dark weave, trim, enamel, glow
PALETTE=[
    ('#29354e','#adcad9','#3299be','#98fff1'),
    ('#583323','#e9bb71','#489355','#cdf092'),
    ('#6a2038','#fbce78','#dd4553','#ffead4'),
    ('#17415c','#f5bd46','#1dbab7','#a1fff1'),
    ('#4a2d59','#e1a95e','#536bb9','#f8eab1'),
    ('#302248','#c5966e','#9272df','#d7ffff')]
ink='#1b1725'
wood='#86442a'
vellum='#e7ca94'
bronze='#de9646'
silver='#9baebc'
def shade(col,v):
    c=bytes.fromhex(col[1:])
    return '#'+''.join('%02x'%max(0,min(255,p+v)) for p in c)

def glyph(draw,x,y,i,color,sz=1,weight=1):
    paths=[
        [[(0,-4),(0,4)],[(0,-4),(3,-2),(0,0),(-3,2),(0,4)]],
        [[(0,-4),(0,4)],[(-3,-2),(0,1),(3,-2)],[(-3,1),(0,4),(3,1)]],
        [[(-4,-3),(4,-3)],[(-3,-1),(3,-1)],[(-2,-3),(-2,3)],[(2,-3),(2,3)]],
        [[(0,4),(0,-1),(-2,-2),(-2,-4),(0,-5),(2,-4),(2,-2),(0,-1)],[(-3,0),(3,0)]],
        [[(-1,4),(-4,-1),(-3,-4)],[(-2,1),(-2,-2)],[(1,4),(4,-1),(3,-4)],[(2,1),(2,-2)]],
        [[(0,-4),(1,-1),(4,0),(1,1),(0,4),(-1,1),(-4,0),(-1,-1),(0,-4)]]]
    for chain in paths[i]:
        draw.line([(round(x+mx*sz),round(y+my*sz)) for mx,my in chain],color,width=weight)

def icon(k):
    name,cat,g,life,attack=objects[k]
    seed=zlib.crc32(k.encode())
    base,trim,gem,light=PALETTE[g]
    img=Image.new('RGBA',(40,40));d=ImageDraw.Draw(img)
    def poly(pts,c,border=ink):
        d.polygon(pts,c,outline=border)
    def rect(x,y,r,b,c):
        d.rectangle((x,y,r,b),c,outline=ink)
        if b-y>=3 and r-x>=3:
            d.line([(x+1,b-1),(x+1,y+1),(r-1,y+1)],shade(c,32))
            d.line([(x+2,b-1),(r-1,b-1),(r-1,y+2)],shade(c,-31))
    def band(x,y,r,b,c,w):
        d.line((x,y,r,b),ink,width=w+2);d.line((x,y,r,b),c,width=w)
        d.line((x-1,y-1,r-1,b-1),shade(c,42),width=1)
    def disc(x,y,r,c):
        d.ellipse((x-r,y-r,x+r,y+r),c,ink)
        if r>=3:
            d.arc((x-r+1,y-r+1,x+r-1,y+r-1),158,287,shade(c,52),2)
            d.arc((x-r+1,y-r+1,x+r-1,y+r-1),-26,130,shade(c,-38),2)
    def jewel(x,y,w,h,c=gem):
        poly([(x-w,y),(x,y-h),(x+w,y),(x,y+h)],c)
        if w>=3:
            d.polygon([(x-w+2,y),(x,y-h+2),(x,y)],shade(c,59))
            d.polygon([(x+w-1,y),(x,y+h-1),(x,y)],shade(c,-38))
            d.point((x-1,y-1),light)
    def badge(x,y,size):
        disc(x,y,size,trim);disc(x,y,size-2,base)
        glyph(d,x,y,g,light,(size-3)/4)
    if k=='pantheon_codex':
        poly([(4,8),(26,4),(35,8),(35,31),(11,36),(4,32)],base)
        poly([(6,26),(33,22),(34,31),(10,35),(6,32)],vellum)
        for j in range(3):d.line((12,30+j*2,32,26+j*2),'#af8054')
        poly([(4,8),(27,4),(34,8),(34,27),(10,32),(4,29)],base)
        d.line([(5,9),(10,12),(32,8)],trim,2)
        d.line([(8,11),(8,29),(11,31)],'#73443a',3)
        for y in (14,25):d.line((4,y,10,y+3),bronze,2)
        badge(21,19,8)
        poly([(24,30),(28,29),(28,37),(26,35),(24,38)],'#cf4536')
    elif cat in ('helmet','chestplate','leggings','boots'):
        if cat=='helmet':
            poly([(5,29),(5,15),(10,9),(18,6),(26,8),(32,14),(34,29),(29,34),(26,21),(13,21),(11,35)],base)
            d.line([(6,17),(12,13),(27,13),(32,17)],trim,3)
            d.line([(10,15),(13,10),(20,9),(28,12)],shade(gem,25),2)
            if g in (2,4):poly([(16,9),(14,3),(22,2),(32,6),(29,10),(23,6),(20,10)],gem)
            jewel(20,16,5,7)
        if cat=='chestplate':
            poly([(3,19),(4,9),(12,6),(19,12),(27,6),(35,9),(36,19),(31,20),(29,34),(10,34),(8,20)],base)
            for x in (4,26):
                for j in range(3):rect(x,8+3*j,x+9,13+3*j,trim if j==0 else gem)
            d.line([(11,15),(19,22),(29,15)],trim,2)
            for y in (24,27,30):d.line([(11,y),(20,y+2),(28,y)],shade(trim,-18),2)
            jewel(20,21,5,6)
        if cat=='leggings':
            for x in (7,22):
                rect(x,7,x+10,34,base)
                for j in range(4):rect(x-1,12+j*4,x+11,16+j*4,trim if j==0 else gem)
                jewel(x+5,28,5,5)
            rect(6,5,33,12,wood);rect(16,6,23,11,trim)
        if cat=='boots':
            for x,y in [(17,7),(4,12)]:
                rect(x,y+11,x+17,y+21,wood);rect(x+5,y,x+16,y+14,base)
                for j in range(3):rect(x+4,y+j*4,x+17,y+3+j*4,trim if j==0 else gem)
                d.line((x+1,y+18,x+16,y+18),trim,2)
    elif cat=='shield':
        if k in ('blank_shield','stonehide_shield','kappa_shield'):
            poly([(6,7),(19,4),(33,7),(31,26),(20,36),(8,26)],trim)
            poly([(8,10),(19,7),(31,10),(29,25),(20,32),(10,25)],base)
            for xx in range(12,30,4):d.line((xx,10,xx+1,25),shade(base,22),2)
        else:
            disc(20,20,16,trim);disc(20,20,13,base)
            for j in range(12):
                a=j*pi/6
                d.line((20+10*sin(a),20+10*cos(a),20+14*sin(a),20+14*cos(a)),gem,width=2)
        badge(20,19,9)
        for x,y in ((10,11),(29,11),(11,25),(28,25)):disc(x,y,1,light)
    elif k=='tengu_fan':
        for j in range(9):
            a=(j-4)*.26
            x,y=19+16*sin(a),25-16*cos(a)
            poly([(19,31),(x-3,y),(x+2*sin(a),y-6),(x+3,y)],vellum if j%2 else gem)
        disc(19,31,3,trim)
    elif k=='thunder_drum':
        rect(6,12,33,28,wood)
        d.ellipse((6,22,33,35),base,trim,2)
        for j in range(7):band(7+j*4,13,7+j*4,26,trim,1)
        d.ellipse((5,5,34,20),vellum,ink,2)
        glyph(d,19,12,g,base)
        band(22,33,32,15,trim,2);disc(32,14,3,gem)
    elif k in ('ritual_horn','minotaur_horn','oni_horn','sobek_fang','sekhmet_fang','gorgon_fang'):
        poly([(5,5),(12,12),(19,16),(26,17),(34,15),(30,28),(22,31),(13,27),(8,19)],vellum)
        d.line([(7,10),(15,19),(24,22),(30,21)],'#ae794f',2)
        for j in range(3):band(20+4*j,17,17+4*j,29+j%2,trim if j!=1 else base,2)
    elif k=='olympian_javelin' or k=='olympian_bolt':
        poly([(27,2),(8,22),(17,21),(4,37),(32,15),(22,15),(35,2)],trim)
        d.line([(29,5),(17,18),(24,17),(11,31)],light,2)
    elif cat in ('weapon','staff','tool') or k=='ritual_trident':
        band(6,33,28,11,wood,4)
        for j in range(4):band(5+j*3,31-j*3,8+j*3,34-j*3,shade(trim,-40),1)
        jewel(5,34,3,3,trim)
        if k in ('mjolnir','ritual_hammer'):
            poly([(11,10),(20,2),(37,19),(29,28)],silver)
            poly([(12,10),(19,6),(33,21),(28,26)],base)
            for x,y in ((16,6),(29,19)):band(x-3,y+4,x+4,y-3,trim,3)
            glyph(d,24,15,0,light)
        elif 'axe' in k:
            poly([(17,7),(27,4),(29,10),(37,14),(35,26),(31,30),(30,22),(20,12),(13,12)],trim)
            poly([(21,7),(31,13),(35,23),(33,24),(28,17),(21,12)],silver)
            jewel(27,11,4,4)
        elif 'trident' in k:
            band(18,11,28,21,trim,2)
            for j in (-1,0,1):
                band(22+5*j,16+5*j,32+4*j,6+4*j,trim,2)
                poly([(28+4*j,7+4*j),(34+4*j,4+4*j),(31+4*j,10+4*j)],light)
            jewel(21,18,4,4)
        elif cat=='staff':
            for i in (-1,1):d.line([(21,18),(26+i*7,13+i*5),(28+i*8,6+i*5)],trim,3)
            badge(28,11,7);d.line((18,17,22,21),gem,2)
        elif 'spear' in k or k=='gungnir':
            poly([(19,19),(23,9),(37,2),(30,16)],silver)
            d.line((20,18,34,5),trim,2);jewel(21,18,4,4)
            if k!='iron_spear':d.line([(19,17),(10,14),(4,20)],gem,3)
        elif k=='oni_kanabo':
            band(16,23,32,7,base,10)
            for j in range(4):
                for i in (-1,1):jewel(17+j*4+i*4,21-j*4+i*4,3,3,trim)
        else:
            curve=3 if k=='kusanagi' else 0
            poly([(12,23),(27,7+curve),(37,2),(31,12+curve),(18,29)],silver)
            d.line([(15,24),(29,10+curve),(34,5)],light,2)
            band(8,18,21,31,trim,3);jewel(14,25,4,4)
    elif cat=='charm':
        d.arc((8,2,31,25),148,390,trim,2)
        for side in (-1,1):d.line([(20+side*11,12),(20+side*6,19),(20,22)],bronze,2)
        disc(20,22,10,base)
        if seed%3==0:
            jewel(20,23,12,14,trim);jewel(20,23,9,10)
        elif seed%3==1:
            for j in range(6):jewel(20+int(sin(j*pi/3)*11),23+int(cos(j*pi/3)*10),4,4,trim)
            disc(20,23,10,gem)
        else:
            disc(20,23,11,trim);disc(20,23,9,gem)
        glyph(d,20,23,g,light,1.3,2)
        for j in (-1,1):disc(20+j*7,19+seed%9,2,trim)
    elif cat=='seal' or k in ('obol','guardian_stamp','ritual_scarab'):
        disc(20,20,16,base);disc(20,20,15,trim);disc(20,20,12,base)
        for j in range(8):
            a=j*pi*.25
            x,y=20+round(13*sin(a)),20+round(13*cos(a))
            jewel(x,y,2,2,light if j%2==0 else gem)
        # Each seal carries a different deity monogram in the shared school border.
        if cat=='seal':
            disc(20,20,8,shade(base,17))
        glyph(d,20,20,g,light,1.5,2)
    elif cat=='sign' or k in ('dedication_tablet','old_paper','copied_page'):
        poly([(10,4),(31,6),(29,36),(8,33)],vellum if cat!='tablet' else silver)
        rect(8,3,33,8,trim);rect(6,30,31,35,trim)
        glyph(d,20,19,g,base,1.9,3)
        d.line((12,11,11,26),gem,2)
        d.line((28,10,27,28),gem,2)
    elif 'drink' in k or k in ('honey_offering','sealed_clay_vessel'):
        rect(14,3,25,12,wood)
        rect(12,7,27,11,trim)
        color={'honey_offering':'#f3a332','rice_drink':'#edf8d7','red_grain_drink':'#cb3548'}.get(k,'#ad5d4c')
        poly([(14,11),(25,11),(27,16),(33,19),(31,31),(27,35),(12,35),(7,30),(6,20),(13,15)],shade(trim,32))
        poly([(8,21),(31,21),(29,31),(26,33),(12,33),(9,30)],color)
        d.line([(9,23),(10,19),(14,17)],'#fff9e2',2);badge(20,26,6)
    elif k in ('abundance_bowl','rice_ball','travel_ration','underworld_fruit','rice','cucumber','olive'):
        c={'rice_ball':'#fff4d8','travel_ration':'#e18d46','underworld_fruit':'#d63755','cucumber':'#5f9831','olive':'#91a34f','rice':'#fff3c5'}.get(k,'#ffc752')
        if k=='cucumber':band(10,30,29,9,c,12)
        else:
            for x,y in [(14,20),(24,19),(19,14),(19,24)]:disc(x,y,8,c)
        if k in ('rice','abundance_bowl'):
            poly([(4,20),(35,20),(30,32),(26,35),(13,35),(8,32)],base)
            d.line((6,22,33,22),trim,3);glyph(d,20,27,g,light)
        elif k=='rice_ball':rect(14,22,23,32,'#264542')
        elif k=='travel_ration':band(10,14,28,25,base,3)
        else:poly([(20,10),(25,3),(33,4),(28,10)],'#538443')
    elif k=='olive_sapling' or 'branch' in k or 'feather' in k or k in ('flax','grain_sheaf','dry_sun_ear','fan_leaf'):
        c=('#73a64b' if 'olive' in k else '#eed295' if 'feather' not in k else trim)
        for j in range(5):
            x=10+j*4;y=30-j*4
            poly([(x,y),(x-1,y-10),(x+2,y-14),(x+4,y-2)],shade(c,-j*5))
            poly([(x,y),(x+10,y-2),(x+13,y-8),(x+4,y-6)],shade(c,21-j*5))
        band(5,35,32,5,wood if 'feather' not in k else base,2)
    elif cat=='seed' or k.endswith(('ash','dust')):
        rng=random.Random(seed)
        for i in range(25):
            x,y=rng.randint(9,30),rng.randint(13,29)
            disc(x,y,3,shade(vellum if cat=='seed' else gem,rng.randint(-38,27)))
        if cat=='seed':poly([(19,16),(19,8),(28,3),(26,10)],'#6da93d')
    elif 'mirror' in k or 'lens' in k or 'eye' in k or 'pearl' in k:
        band(8,33,18,20,wood,4);disc(22,16,13,trim);disc(22,16,10,gem)
        d.line((14,17,22,8),light,2);d.line((15,22,27,10),light,1)
        if 'eye' in k:disc(22,16,5,ink);jewel(22,16,1,4,light)
    elif 'crown' in k:
        poly([(6,31),(3,8),(12,18),(20,4),(28,18),(36,9),(32,31)],trim)
        rect(5,24,33,32,bronze);jewel(20,24,6,8)
    elif 'plate' in k or 'shell' in k or 'bronze' in k or 'steel' in k or 'silver' in k or 'mail' in k or 'scrap' in k:
        for j in range(3):
            y=23-j*6
            poly([(6,y),(23,y-5),(34,y),(34,y+7),(16,y+12),(6,y+7)],shade(trim,-30))
            poly([(6,y),(23,y-5),(34,y),(16,y+5)],shade(trim,16))
            d.line((16,y+5,16,y+10),gem,2)
        glyph(d,20,10,g,base,.86)
    elif 'cloth' in k or 'linen' in k or 'thread' in k or 'fibre' in k or 'ribbon' in k or 'veil' in k:
        band(13,27,26,12,trim,18)
        for j in range(8):band(7+2*j,20-2*j,20+2*j,32-2*j,base if j%2 else gem,2)
        d.line([(26,23),(32,32),(25,36),(15,34)],trim,2)
    else:
        rng=random.Random(seed)
        c=gem if seed%2 else trim
        for x,y,w,h in [(13,24,8,10),(24,19,9,16),(28,27,6,7)][:1+seed%3]:
            jewel(x+rng.randint(-2,2),y,w,h,c)
        if cat=='trophy':glyph(d,20,20,g,light,1.22)
    # Silhouette cues stay readable at inventory scale, even within a single region.
    if cat=='seal':
        disc(20,20,11,base)
        signs={
           'thor':'-6,-6 6,-6 6,-1 0,-1 0,7 0,-1 -6,-1 -6,-6',
           'loki':'-7,-7 -2,-4 2,-4 7,-7 5,1 0,7 -5,1 -7,-7',
           'hel':'0,-8 0,8 -5,4 -7,-1 -4,-6 0,-8 4,-6 6,-3 3,-2',
           'tyr':'-6,-1 0,-7 6,-1 0,-7 0,7 -4,3 4,3',
           'odin':'-8,0 -3,-4 3,-4 8,0 0,5 -8,0 0,-2 0,2',
           'veles':'-8,-6 -6,0 6,0 8,-6 6,0 0,7 -6,0',
           'mokosh':'-6,0 0,-7 6,0 0,7 -6,0 6,0',
           'stribog':'-8,-3 4,-3 5,-6 2,-6 4,-3 -8,-3 -8,2 7,2 5,6 2,6',
           'dazhbog':'0,-8 -5,-3 -5,4 -8,4 8,4 5,4 5,-3 0,-8',
           'perun':'-6,-5 6,-5 1,0 5,0 -3,7 0,2 -7,2 -1,-5',
           'fujin':'0,0 -4,0 -4,4 1,6 7,1 6,-5 0,-7 -5,-5 -8,0',
           'raijin':'-7,-3 -6,5 5,5 7,-3 -7,-3 0,-6 7,-3 0,0 -7,-3',
           'tsukuyomi':'3,-8 -4,-5 -7,0 -3,6 4,7 0,3 -1,-2 3,-8',
           'susanoo':'-7,-7 6,6 2,1 5,-2 -2,5 1,2',
           'amaterasu':'-7,0 -4,-5 2,-7 6,-4 6,3 2,7 -5,5 -7,0',
           'anubis':'0,-8 0,5 -3,6 3,6 0,5 0,-5 -6,-4 -8,1 -4,1 -6,-4 6,-4 4,1 8,1 6,-4',
           'sobek':'-8,4 -5,-4 -2,0 0,-6 3,0 6,-3 8,4 -8,4',
           'sekhmet':'-6,-3 -4,-6 4,-6 6,-3 7,2 0,7 -7,2 -6,-3 0,2 6,-3',
           'set':'-7,-7 -1,-4 0,6 -4,8 0,6 4,8 0,6 -1,-4 6,-6',
           'ra':'-7,-1 -4,-6 3,-6 7,-1 3,3 -3,3 -7,-1 -3,3 0,8 3,3',
           'ares':'0,-8 -3,-3 0,-5 0,7 0,-5 3,-3 0,-8 0,1 -5,1 5,1',
           'athena':'-7,-6 -2,-3 2,-3 7,-6 6,3 0,7 -6,3 -7,-6 0,1 7,-6',
           'poseidon':'-6,-6 -6,0 6,0 6,-6 6,0 0,0 0,-8 0,7',
           'hades':'-6,-7 -6,-1 0,2 0,8 0,2 6,-1 6,-7',
           'zeus':'2,-8 -6,1 0,1 -3,8 6,-2 1,-2 2,-8'}
        pts=[tuple(20+int(v) for v in point.split(',')) for point in signs[k[:-5]].split()]
        d.line(pts,gem,4);d.line(pts,light,2)
    if k=='mjolnir':
        for x,y in [(10,12),(29,27)]:
            band(x,y,x+10,y-10,bronze,2)
        d.line([(19,16),(22,12),(24,17),(28,13)],light,2)
        disc(6,34,4,bronze);disc(6,34,2,ink)
    if k in ('perun_axe','poseidon_trident','olympian_javelin','gungnir'):
        d.line([(8,22),(12,17),(15,15),(21,15),(16,20),(11,19)],gem,2)
        jewel(10,28,5,5,light)
        d.line([(23,26),(28,28),(27,24),(35,28)],light,1)
    if k=='ra_staff':
        disc(28,11,9,bronze);disc(28,11,6,'#ed6927');disc(28,11,3,'#fff37c')
        for s in (-1,1):
            band(26+s*4,11+s*3,22+s*8,13+s*10,trim,2)
    if k in ('ritual_hammer','ritual_axe','ritual_trident'):
        rect(8,21,15,28,wood);d.line((9,25,13,22),vellum,2)
    if k in ('gorgon_fang','sobek_fang','sekhmet_fang'):
        for j in range(3):
            jewel(12+j*4,23+j*3,3,4,{'gorgon_fang':'#65b442','sobek_fang':'#41d5bf','sekhmet_fang':'#ee5736'}[k])
    if k in ('river_ward','noon_ward','wind_knot_amulet'):
        if k=='river_ward':
            disc(20,23,7,'#1c9de1');d.line([(17,24),(20,17),(23,24),(20,27),(17,24)],'#e4f9ff',2)
        elif k=='noon_ward':
            for j in range(6):
                a=j*pi/3
                jewel(round(20+10*cos(a)),round(23+10*sin(a)),2,3,bronze)
            disc(20,23,6,'#ffd34c')
        else:d.arc((8,13,33,23),0,290,light,2)
    if k in ('ritual_scarab','scarab_carapace'):
        c=gem if k=='ritual_scarab' else '#4e819e'
        disc(20,14,5,bronze)
        for s in (-1,1):
            d.ellipse((17+4*s,17,23+4*s,30),c,ink)
            for j in range(3):band(20+s*7,18+5*j,20+s*12,15+8*j,bronze,1)
    if k=='old_paper':
        d.polygon([(10,23),(14,26),(11,30),(19,30),(10,32)],'#845944')
        d.line((27,11,21,16),wood,2)
    if k in ('moon_mirror_shard','yata_mirror_shard'):
        if k.startswith('moon'):d.arc((17,7,31,23),55,255,light,4)
        else:
            for j in range(8):
                a=j*pi/4;jewel(int(22+10*cos(a)),int(16+10*sin(a)),3,3,bronze)
    if k in ('mail_scrap','burial_silver','kappa_shell_plate','shell_chip','cyclopean_steel','war_bronze','bronze_chip','burial_plate','royal_plate'):
        if k=='mail_scrap':
            for y in range(16,26,6):
                for x in range(13,28,6):d.ellipse((x,y,x+6,y+6),outline=ink,width=2)
        elif k.endswith('_chip'):
            d.line([(16,9),(20,17),(17,21),(24,31)],ink,3)
        elif k=='war_bronze':band(12,21,28,24,base,5);jewel(20,23,4,6,gem)
        elif k=='kappa_shell_plate':disc(16,15,9,'#469754');d.arc((10,7,24,20),0,270,vellum,2)
        elif k=='royal_plate':
            poly([(12,23),(10,14),(17,17),(20,10),(24,17),(30,14),(28,23)],base)
        else:jewel(19,22,6,7,light)
    if k in ('flax','dry_sun_ear','fan_leaf','olive_sapling','feather_clasp','tengu_feather','grain_sheaf'):
        if k=='olive_sapling':poly([(4,36),(9,29),(19,32),(22,37)],wood)
        elif k=='feather_clasp':badge(16,25,6)
        elif k=='tengu_feather':band(12,19,23,8,gem,3)
        elif k=='flax':
            for x in [9,20,29]:disc(x,14,4,'#7c85e7')
        elif k=='grain_sheaf':band(5,22,18,32,gem,4)
        elif k=='dry_sun_ear':disc(12,12,6,'#ffd538')
        else:band(8,33,27,10,'#4d9932',5)
    if k in ('woven_cloth','harvest_ribbon','fate_thread','root_fibre','enchanted_linen'):
        if k=='woven_cloth':rect(14,11,26,27,vellum);glyph(d,20,19,1,base,1.5,2)
        elif k=='harvest_ribbon':
            poly([(15,16),(6,2),(14,5),(21,22),(32,30),(32,37),(24,32)],'#b52c30')
        elif k=='root_fibre':d.line([(5,13),(17,23),(32,10),(27,17),(33,16)],wood,3)
        else:badge(19,20,7)
    if k=='wind_knot':d.arc((5,7,34,31),10,350,vellum,3)
    # Extrude a one pixel silhouette and trim the working margin.
    rim=Image.new('RGBA',img.size,ink)
    rim.putalpha(img.getchannel('A').filter(ImageFilter.MaxFilter(3)))
    rim.alpha_composite(img)
    return rim.resize((32,32),Image.Resampling.NEAREST)

def armor(school,g,legs):
    # Standard humanoid unwrap. Opaque painted islands leave the other slots clear.
    base,trim,gem,light=PALETTE[g]
    out=Image.new('RGBA',(256,128));d=ImageDraw.Draw(out)
    def wrap(x,y,w,h,panels,helm=False):
        for j in range(panels):
            a=x+j*w
            for yy in range(h):
                for xx in range(w):
                    v=(13 if xx%12 in (1,2) else 0)+(5 if yy%2 else -3)+int(12*cos(xx*pi*2/w))
                    col=base
                    if yy<4 or yy>=h-4:col=trim
                    if yy in (5,h-6) or xx<2 or xx>=w-2:col=gem
                    if 7<yy<h-7:
                        if g==0 and (xx+yy//4*3)%7<3 and yy%5<2:v+=39
                        if g==1 and abs((xx+yy)%16-8)<2:col=trim
                        if g==2 and yy%9<3:col=gem
                        if g==3 and yy<16 and yy%3:col=gem if xx%5>1 else trim
                        if g==4 and (xx+yy)%14<2:col=trim
                    d.point((a+xx,y+yy),shade(col,v))
            if helm and j==1:d.rectangle((a+3,y+12,a+w-4,y+h-4),fill=(0,0,0,0))
            elif w>=24:glyph(d,a+w//2,y+h//2,g,light,1.5,2)
    if not legs:
        d.rectangle((32,0,95,31),base);wrap(0,32,32,32,4,True)
        d.rectangle((160,64,223,79),trim);wrap(160,80,16,48,4)
    d.rectangle((16,64,47,79),base);wrap(0,80,16,48,4)
    d.rectangle((80,64,143,79),base)
    for x,w in [(64,16),(80,32),(112,16),(128,32)]:wrap(x,80,w,48,1)
    return out

if __name__=='__main__':
    dest=ASSET/'textures/item';dest.mkdir(parents=True,exist_ok=True)
    for k,(_,cat,_,_,_) in objects.items():
        if cat not in BLOCKS or cat=='seed':
            icon(k).save(dest/(k+'.png'))
    for i,school in enumerate(SCHOOLS):
        for leg in (False,True):
            img=armor(school,i,leg)
            path=MODERN/'assets/echopantheons/textures/entity/equipment'/('humanoid_leggings' if leg else 'humanoid')
            path.mkdir(parents=True,exist_ok=True)
            img.save(path/(school+'.png'))
            path=ROOT/'legacy/src/main/resources/assets/echopantheons/textures/models/armor'
            path.mkdir(parents=True,exist_ok=True)
            img.save(path/(school+('_layer_2.png' if leg else '_layer_1.png')))
