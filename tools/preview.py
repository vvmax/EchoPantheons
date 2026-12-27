"""Render the production rigs through FrameStudy, including the production UVs and poses.
Run with --folios to output individual design sheets below build/art.
"""
from pathlib import Path
import argparse, os, subprocess, tempfile
from functools import lru_cache
from PIL import Image, ImageDraw, ImageFont
from catalog import ROOT, ASSET

DOCS=ROOT/'docs/visuals'
ART=ROOT/'build/art'
TITLES=('Север','Славянские земли','Япония','Египет','Олимп','Междумирье')
ACCENTS=('#85e7fa','#bed976','#ff9d98','#f7c664','#8bb7ed','#c8a9ff')
LABELS={'god':'Божество','chief':'Глава пантеона','final':'Финальный босс','mini':'Испытание','servant':'Прислужник',
        'hostile':'Противник','neutral':'Нейтральное существо','passive':'Мирное существо'}
PAPER='#182432'
INK='#121c29'
WHITE='#f6eddc'
MUTED='#b4c6cf'
FACES=Path(os.environ.get('ECHO_FONT_PATH','/usr/share/fonts/truetype/dejavu'))
@lru_cache(None)
def font(size,bold=False):
    return ImageFont.truetype(str(FACES/('DejaVuSans-Bold.ttf' if bold else 'DejaVuSans.ttf')),size)
def type_at(d,loc,s,px,fill=WHITE,*,bold=False,width=None,anchor='lm'):
    while width and d.textlength(s,font=font(px,bold))>width and px>11:px-=1
    d.text(loc,s,font=font(px,bold),fill=fill,anchor=anchor)
def rows():
    return [(s+('' if s.count('\t')==9 else '\t')).split('\t') for s in (ASSET/'roster.tsv').read_text(encoding='UTF-8').splitlines()]

def frames(where,data,full):
    common=ROOT/'common/src/dev/echopantheons'
    java=sorted(str(p) for p in common.glob('*.java'))+[str(ROOT/'tools/FrameStudy.java')]
    subprocess.run(['javac','-encoding','UTF-8','-d',str(where),*java],check=True)
    requests=[]
    for row in data:
        key=row[0]
        def add(tag,w,h,ang,pitch=0,move=0,tick=0,age=-1,speed=0):
            requests.append((key,tag,f'{key} {w} {h} {ang} {pitch} {move} {tick} {age} {speed} {where}/{key}-{tag}.png'))
        add('main',810,834,35 if key not in ('ares','athena','poseidon') else -36,5)
        if not full:continue
        for tag,ang in [('front',0),('side',90),('back',180)]:add(tag,696,720,ang)
        add('detail',1024,1112,-8,3)
        idx={'hades':2,'susanoo':3,'thor':1,'odin':2,'hel':2,'nameless':6}.get(key,1)
        if row[-1]:
            move=row[-1].split(';')[idx-1].split()
            add('action',820,788,-21,6,idx,round(int(move[0])*.79),16,.08)
        else:add('action',820,788,-24,8,0,0,5,.24)
    process=subprocess.run(['java','-Djava.awt.headless=true','-Xmx768m','-cp',
        os.pathsep.join((str(where),str(ROOT/'common/resources'))),'dev.echopantheons.FrameStudy','--measure'],
        input='\n'.join(r[2] for r in requests)+'\n',text=True,stdout=subprocess.PIPE,check=True)
    result=process.stdout.splitlines()
    assert len(result)==len(requests)
    return {(key,tag):(where/f'{key}-{tag}.png',tuple(map(float,s.split())))
            for (key,tag,_),s in zip(requests,result)}

def panel(canvas,entry,x,y,w,h,*,detail=False):
    path,(_,_,cx,cy)=entry
    with Image.open(path) as raw:
        if detail:
            sx=min(raw.width,max(220,raw.width*.44))
            sy=sx*h/w
            dx=min(raw.width-sx,max(0,cx-sx*.5))
            dy=min(raw.height-sy,max(0,cy-sy*.5))
            raw=raw.crop((round(dx),round(dy),round(dx+sx),round(dy+sy)))
        raw.thumbnail((w,h),Image.Resampling.LANCZOS)
        canvas.paste(raw,(x+(w-raw.width)//2,y+(h-raw.height)//2),raw)

def gallery(name,data,render,cols,w,h,title):
    lines=(len(data)+cols-1)//cols
    canvas=Image.new('RGB',(cols*w+64,lines*h+144),INK)
    d=ImageDraw.Draw(canvas)
    type_at(d,(44,55),title,38,bold=True)
    type_at(d,(canvas.width-45,57),'ЭХО ПАНТЕОНОВ     /     МОДЕЛИ',18,MUTED,anchor='rm')
    count=len(data)
    for i,r in enumerate(data):
        key,ru,index,role=r[:4];index=int(index)
        c=i%cols
        x=32+w*c+(cols-min(cols,count-i+c))*w//2
        y=105+i//cols*h
        block='#233549' if role in ('chief','final') else PAPER
        d.rectangle((x+5,y+5,x+w-5,y+h-5),fill=block)
        d.line((x+23,y+24,x+46,y+24),fill=ACCENTS[index],width=3)
        type_at(d,(x+w-21,y+25),LABELS[role if role!='mob' else r[8]].upper(),12,
                ACCENTS[index],anchor='rm',width=w-82)
        panel(canvas,render[key,'main'],x+16,y+43,w-32,h-103)
        type_at(d,(x+w//2,y+h-33),ru,21,bold=True,anchor='mm',width=w-34)
    canvas.save(DOCS/(name+'.png'))

def folio(i,r,render):
    k,ru,g,role,hp,w,h,_,temp,moves=r
    g=int(g);accent=ACCENTS[g]
    canvas=Image.new('RGB',(1728,1120),INK)
    d=ImageDraw.Draw(canvas)
    type_at(d,(48,56),f'{i:02}   /   '+TITLES[g].upper(),20,accent,bold=True)
    type_at(d,(48,119),ru,48,bold=True,width=1110)
    type_at(d,(1678,58),LABELS[role if role!='mob' else temp],23,MUTED,anchor='rm')
    type_at(d,(1678,109),'echopantheons:'+k,22,WHITE,anchor='rm')
    d.line((48,161,1678,161),fill=accent,width=2)
    for n,(tag,t) in enumerate([('front','Спереди'),('main','Три четверти'),('side','Профиль'),
              ('back','Спина'),('detail','Деталь'),('action','Подготовка' if moves else 'Движение')]):
        x=48+n%3*394;y=184+(n//3)*436
        d.rectangle((x,y,x+378,y+416),fill=PAPER)
        panel(canvas,render[k,tag],x+13,y+12,352,351,detail=tag=='detail')
        type_at(d,(x+189,y+389),t,19,anchor='mm')
    meta=ART_NOTES[k]
    fw,fh,*_=render[k,'front'][1]
    depth=render[k,'side'][1][0]
    details=[('Коллизия',f'{float(w):g} × {float(h):g} блока'),
        ('Габариты в стойке',f'{fw:.2f} × {fh:.2f} × {depth:.2f} блока'),
        ('Материалы',meta[0]),('Основа образа',meta[1]),('Игровая деталь',meta[2]),
        ('Уязвимость' if moves else 'Взаимодействие',meta[3])]
    for n,(label,body) in enumerate(details):
        x,y=1250,213+n*136
        type_at(d,(x,y),label.upper(),15,accent,bold=True)
        words=body.split()
        lines=['']
        for part in words:
            line=(lines[-1]+' '+part).strip()
            if d.textlength(line,font=font(20))>426:lines.append(part)
            else:lines[-1]=line
        assert len(lines)<=3,(k,label,lines)
        for j,line in enumerate(lines):type_at(d,(x,y+36+j*26),line,20)
    type_at(d,(1250,1032),'Ширина × высота × глубина с экипировкой',15,MUTED)
    type_at(d,(48,1084),'Эхо пантеонов     /     Рендер игровой модели     /     Forge 1.7.10   ·   Fabric 26.4.1',16,MUTED)
    canvas.save(ART/f'{i:02}-{k}.png')

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--folios',action='store_true')
    args=parser.parse_args()
    data=rows()
    DOCS.mkdir(exist_ok=True,parents=True)
    with tempfile.TemporaryDirectory() as tmp:
        render=frames(Path(tmp),data,args.folios)
        for i in range(6):
            gallery('pantheon-'+str(i+1) if i<5 else 'finale',[r for r in data if int(r[2])==i],
                    render,5 if i<5 else 3,332 if i<5 else 457,411 if i<5 else 532,TITLES[i])
        gallery('champions',[data[k] for k in (0,15,31,42,58,4,18,32,46,60)],render,5,361,452,'Герои и главы')
        if args.folios:
            from art.notes import ART_NOTES
            assert set(ART_NOTES)=={r[0] for r in data}
            ART.mkdir(exist_ok=True,parents=True)
            for i,r in enumerate(data,1):folio(i,r,render)
