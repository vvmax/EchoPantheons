"""Small, native-scale boss frames. Bars, numerals and timers are live."""
from PIL import Image, ImageDraw
from catalog import ASSET, ROOT

OUT=ASSET/'textures/gui/battle'
# Body, rim, shadow, bronze, specular, enamel, light.
COLORS=[
    '10192b 293e59 67444a c18d57 fff1b7 2581a7 85efff',  # Northern knot
    '191d19 413731 67363a c06b40 ffd799 b23933 ff7b42',  # Perun's oak
    '241520 49202d 712d2a d38447 ffe7a2 c84538 ffdd9d',  # Torii
    '0b1c2a 103e4b 733b2b d98a31 fff888 039893 82fdf1',  # Sun boat
    '161b34 313964 776358 d9ac57 fff7ce 4677d9 bfeaff',  # Ionic capital
    '1c122e 41255d 643a5b b67984 ffd8a3 a24cce f6a8ff'   # Star in the rift
]

def gauge(group,minor):
    w,h=(164,24) if minor else (214,28)
    im=Image.new("RGBA",(w,h))
    d=ImageDraw.Draw(im)
    body,rim,shadow,iron,gilt,enamel,light=['#'+v for v in COLORS[group].split()]
    black='#0a0914'
    def rect(c,x,y,u,v):d.rectangle((x,y,u,v),fill=c)
    def line(c,*points):d.line(points,fill=c)
    def dot(c,x,y):d.point((x,y),fill=c)
    def gem(x,y,r):
        for j,c in enumerate((black,shadow,iron,black,enamel,light)):
            b=r-j
            if b<0:break
            d.polygon([(x-b,y),(x,y-b),(x+b,y),(x,y+b)],fill=c)
        dot(gilt,x,y-1)
    def body_bar():
        end=w-8
        # The text panel rests on a thicker, inset health channel.
        for i,col in enumerate((black,shadow,iron,body)):
            x=w-3-i
            y=h-5-i
            d.polygon([(12,2+i),(end-i,2+i),(end-i+3,5+i),(end-i+3,10+i),
                       (x,14),(x,18-i),(end-i,y),(12,y)],fill=col)
        line(gilt,17,3,end-3,3)
        line(rim,15,5,end-2,5)
        line(black,15,4,end-2,4)
        line(black,15,h-4,end-2,h-4)
        line(iron,15,h-5,end,h-5)
        line(shadow,15,h-6,end,h-6)
        for side in range(2):
            for i,c in enumerate((shadow,iron,gilt,gilt,shadow)):
                x=(w//2)+i+(3 if side==0 else -6)
                line(c,x,1 if i in (1,2,3) else 2,x,3)
        # Bar corners match the live rect in BossGauge.
        a,b=((22,w-12) if minor else (26,w-13))
        y=15 if minor else 16
        end_y=17 if minor else 21
        rect(rim,a-2,y-2,b+1,end_y+1)
        rect(black,a-1,y-1,b,end_y+1)
        rect('#351d32',a,y,b-1,end_y)
        for x in range(a+7,b-1,8):
            dot('#5b2838',x,y+1)
        # Right endcap, crescent of bronze and two little fasteners.
        x=w-8
        line(black,x-6,5,x-3,8,x-3,10)
        line(iron,x-5,4,x-2,7,x-2,10)
        line(gilt,x-4,5,x-3,6)
        gem(x,y+1,6 if not minor else 5)
        dot(light,x,y+1)
        line(iron,x-4,h-6,x-2,h-8)
        line(gilt,x-3,h-7,x-2,h-8)
        for j,c in enumerate((shadow,iron,gilt)):
            dot(c,x-4-j,6)
        for i in range(2):
            xx=x-7-4*i
            line(black,xx+1,h-5,xx-1,h-3)
            line(iron,xx,h-5,xx-2,h-3)
            dot(gilt,xx-1,h-4)
            dot(black,xx-2,h-2)
    body_bar()
    # Left medallion. The charge is cut into a recessed disc.
    x=y=h//2-1
    r=h//2-1
    for i,c in enumerate((black,shadow,iron,black,rim,body)):
        size=r-i
        a=int(size*.46)
        d.polygon([(x+u,y+v) for u,v in ((-a,-size),(a,-size),(size,-a),(size,a),
            (a,size),(-a,size),(-size,a),(-size,-a))],fill=c)
    def pen(c,*pts):
        d.line([(x+pts[i],y+pts[i+1]) for i in range(0,len(pts),2)],fill=c)
    def stroke(c,*pts):
        for a,b in [(0,1),(1,0)]:pen(enamel,*[int(p)+(a if i%2==0 else b) for i,p in enumerate(pts)])
        pen(c,*pts)
    pen(gilt,-r+2,1,-r+2,-4,-4,-r+2,2,-r+2)
    pen(iron,-r+4,6,-5,r-2,4,r-2)
    if group==0:
        # Gebo and a double bound spear point
        stroke(light,-5,-4,4,5,4,0,-1,-5,-5,-1,-5,4,5,-5)
        pen(gilt,0,-7,0,-4)
        pen(gilt,0,4,0,6)
        pen(light,-5,-5,-5,-4,-3,-4)
        pen(light,4,-4,5,-4,5,-5)
    elif group==1:
        # Forked branches and exposed roots
        stroke(light,0,4,0,-5,-1,-6)
        for side in (-1,1):
            stroke(gilt,0,1,4*side,-3,4*side,-5)
            pen(gilt,5*side,-1,2*side,-1)
            stroke(light,0,2,3*side,5,5*side,5)
            pen(light,2*side,-4,2*side,-6)
        dot('#fff8d5',x,y)
    elif group==2:
        stroke(gilt,-6,-5,-4,-4,4,-4,6,-5)
        stroke(light,-5,-1,5,-1)
        for side in (-1,1):
            stroke(light,3*side,-3,3*side,5)
            pen(gilt,2*side,5,4*side,5)
        pen(gilt,0,-4,0,-2)
        pen(enamel,0,2,0,3)
    elif group==3:
        for i,c in enumerate((iron,gilt,'#bb3924','#ff9623')):
            a=4-i
            d.ellipse((x-a,y-2-a,x+a,y-2+a),fill=c)
        dot('#ffeaa0',x-1,y-3)
        for side in (-1,1):
            stroke(light,0,4,3*side,4,6*side,1)
            pen(gilt,5*side,0,5*side,-2)
    elif group==4:
        for side in (-1,1):
            s=side
            stroke(gilt,-s,-2,-s,-5,-4*s,-5,-5*s,-4,-5*s,-2,-3*s,-2,-3*s,-3)
            pen(light,2*s,1,2*s,5)
        stroke(light,-4,0,4,0)
        pen(gilt,-4,6,4,6)
    else:
        pen(enamel,-4,4,4,-4)
        pen(enamel,4,4,-4,-4)
        for s in (-1,1):
            stroke(light,0,s*6,s*2,s*2,6*s,0,2*s,-2*s,0,-6*s)
        pen(gilt,-1,0,1,0)
        pen(gilt,0,-1,0,1)
    if not minor:
        for s in (-1,1):
            dot(gilt,x+9*s,y+7);dot(light,x+9*s,y-7)
            pen(iron,s*12,-8,s*10,-8,s*10,-10)
    return im

# Small side readouts. Silhouettes remain distinct in monochrome.
BADGES={
    'gaze':('406082 90d9e8 fffbcd',[
        '  a      a  ',
        '   a aa a   ',
        '    bbbb    ',
        '  bbcaaabb  ',
        ' bccbaacccb ',
        'bccbcaaabccb',
        'bccaacaabccb',
        ' bccbaabccb ',
        '  abbbbbba  ',
        ' a  a  a  a ',
        '     bb     ',
        '     a      ']),
    'fury':('b43b3a ff8139 fff7a0',[
        '       b    ',
        '     bbb    ',
        '    abcb    ',
        ' b  bcb  b  ',
        ' abacbb bb  ',
        '  bbbbbabc  ',
        ' abbcbbabb  ',
        ' abccbcbbba ',
        ' abcccbbba  ',
        '  abcccba   ',
        '   abbaa    ',
        '    aa      '])
}

def bearings():
    # A lit point, dark fork and two tail feathers. Keep diagonal bearings
    # square on the pixel grid instead of rotating a tiny raster through 45°.
    for i,name in enumerate(('ahead','forward_right','right','back_right','behind','back_left','left','forward_left')):
        icon=Image.new('RGBA',(12,12))
        d=ImageDraw.Draw(icon)
        rear=i in (3,4,5)
        metal,mid,tip=('c13c3f','ff913d','fff8cd') if rear else ('417982','70ddec','fff8cd')
        if i%2==0:
            rows=('     tt     ','    tttt    ','    tmmmt   ','   tmmmmt   ',
                  '  tmmttmmm  ','  mmtbbtmm  ',' tmbb  bbmt ',' mb  tt  bm ',
                  ' b  tmmtt b ','    mbbm    ','    b  b    ','            ')
        else:
            rows=('            ','       tttt ','    tttmmmt ',' tttmmmmmm  ',
                  '  bmtttmmm  ','    btmtmm  ','   tmt bmt  ','  tmt  bm   ',
                  '  bt    b   ',' b          ','            ','            ')
        palette={'t':'#'+tip,'m':'#'+mid,'b':'#'+metal}
        for y,row in enumerate(rows):
            assert len(row)==12,(name,row)
            for x,ch in enumerate(row):
                if ch!=' ':d.point((x,y),fill=palette[ch])
        icon=icon.rotate(-90*(i//2))
        icon.save(OUT/(name+'.png'),optimize=True)

def taiko():
    # A lacquered rim and a forked ink arrow on the stretched hide.
    # Rotate only the stencil so the studs stay lit from the top left.
    arrow=('....#....','...###...','..#####..','.#######.','.#..#..#.',
           '....#....','....#....','...###...','.........')
    for i,name in enumerate(('n','e','s','w','done')):
        spent=name=='done'
        icon=Image.new('RGBA',(16,16))
        d=ImageDraw.Draw(icon)
        rim=['#110d1f','#655377','#39405a','#1c1934','#314163','#293048'] if spent else [
            '#140d23','#fbb360','#8b2437','#301134','#ffefb0','#dd9b59']
        for a,b,j in ((0,6,0),(1,5,1),(2,4,2),(3,3,4)):
            d.rounded_rectangle((a,a,14-a,14-a),radius=b,fill=rim[j])
        d.line((4,10,5,11,9,11,10,10),fill=rim[5])
        for x,y in ((2,7),(4,3),(10,3),(12,7),(4,11),(10,11)):
            d.point((x,y),fill='#8193ae' if spent else '#ffd694')
        if spent:
            d.line((4,7,6,9,10,5),fill='#91b6d2',width=2)
        else:
            for y,row in enumerate(arrow):
                for x,value in enumerate(row):
                    if value=='#':
                        u,v=x-4,y-4
                        for _ in range(i):
                            u,v=-v,u
                        d.point((u+7,v+7),fill='#2b1234')
        icon.save(OUT/('taiko_'+name+'.png'),optimize=True)

def needles():
    """Bronze astrolabe with a two-colour lodestone needle, sixteen stops."""
    from math import pi, sin, cos
    plate=Image.new("RGBA",(24,24))
    d=ImageDraw.Draw(plate)
    for radius,fill in ((11,'#101427'),(10,'#92543a'),(9,'#fed073'),(8,'#393450'),(7,'#16273c')):
        d.ellipse((12-radius,12-radius,11+radius,11+radius),fill=fill)
    for n in range(16):
        a=n*pi/8
        x=round(11.5+9*sin(a))
        y=round(11.5-9*cos(a))
        d.point((x,y),fill='#744134' if n%4 else '#ffe4ac')
        if n%4==0:
            x,y=((11,1),(21,11),(11,21),(1,11))[n//4]
            d.rectangle((x,y,x+1,y+1),fill='#fff0c1')
        elif n%2==0:
            d.point((round(11.5+7*sin(a)),round(11.5-7*cos(a))),fill='#467284')
    for n in range(17):
        image=plate.copy()
        d=ImageDraw.Draw(image)
        if n==16:
            d.polygon(((11,5),(18,11),(18,12),(12,18),(11,18),(5,12),(5,11),(11,5)),
                      fill='#143438',outline='#72efd7')
            d.line(((8,11),(10,13),(15,8)),fill='#fffcd6',width=2)
        else:
            a=n*pi/8
            for y in range(3,21):
                for x in range(3,21):
                    u,v=x-11.5,y-11.5
                    side=u*cos(a)+v*sin(a)
                    tip=u*sin(a)-v*cos(a)
                    if 0<=tip<8.4 and abs(side)<3.15-.31*tip:
                        color='#fff9cd' if side<0 or tip>5.5 else '#ffba51'
                    elif -6<tip<0 and abs(side)<2.1-.14*abs(tip):
                        color='#3ab0bb' if side<0 else '#277280'
                    else:
                        continue
                    d.point((x,y),fill=color)
            d.rectangle((10,10,13,13),fill='#55263a')
            d.rectangle((11,11,12,12),fill='#fff8c3')
        image.save(OUT/('needle%d.png'%n),optimize=True)

def paint():
    OUT.mkdir(exist_ok=True,parents=True)
    bearings()
    needles()
    taiko()
    for key,(palette,rows) in BADGES.items():
        icon=Image.new("RGBA",(12,12))
        d=ImageDraw.Draw(icon)
        for y,row in enumerate(rows):
            assert len(row)==12
            for x,ch in enumerate(row):
                if ch!=' ':d.point((x,y),fill='#'+palette.split()[ord(ch)-97])
        icon.save(OUT/(key+'.png'),optimize=True)
    sheet=Image.new('RGBA',(222,6*61),'#726f75')
    for i in range(6):
        for minor in ((True,False) if i<5 else (False,)):
            piece=gauge(i,minor)
            piece.save(OUT/(('minor' if minor else 'crest')+str(i)+'.png'),optimize=True)
            sheet.alpha_composite(piece,(4,i*61+(34 if minor else 2)))
    (ROOT/'build').mkdir(exist_ok=True)
    sheet.resize((sheet.width*4,sheet.height*4),Image.Resampling.NEAREST).save(ROOT/'build'/'boss-frames.png')

if __name__=='__main__':paint()
