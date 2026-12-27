"""Render the production rigs through FrameStudy, including the production UVs and poses.
Run with --folios to output individual design sheets below build/art.
"""
from pathlib import Path
import argparse, os, subprocess, tempfile
from functools import lru_cache
from PIL import Image, ImageDraw, ImageFont
from catalog import ROOT, ASSET
from art.stills import movement, PICK, CAMERA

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
    run=['java','-Djava.awt.headless=true','-Xmx768m','-cp',
         os.pathsep.join((str(where),str(ROOT/'common/resources'))),'dev.echopantheons.FrameStudy']
    groups={}
    extra={r[0]:[] for r in data}
    if full:
        for text in subprocess.check_output([*run,'--gestures'],encoding='UTF-8').splitlines():
            key,slot,wind,title=text.split('\t')
            if key in extra:extra[key].append((int(slot),int(wind),title))
    for row in data:
        key=row[0]
        def add(tag,w,h,ang,pitch=0,move=0,tick=0,age=-1,speed=0):
            requests.append((key,tag,f'{key} {w} {h} {ang} {pitch} {move} {tick} {age} {speed} {where}/{key}-{tag}.png'))
        add('main',810,834,35 if key not in ('ares','athena','poseidon') else -36,5)
        if not full:continue
        for tag,ang in [('front',0),('side',90),('back',180)]:add(tag,696,720,ang)
        angle={'runic_wolf':32,'northern_raven':-32,'temple_ibis':-28,'hitodama':19,
               'karakasa_obake':17,'rune_leech':41,'nile_crocodile':-32}.get(key,-8)
        add('detail',1024,1112,angle,3)
        groups[key]=list(movement(row,extra[key]))
        for act in groups[key]:
            pitch=15 if key in ('scarab_cluster','nile_crocodile','solar_scarab','kappa_scout','kappa_elder') else 6
            for index,step in enumerate(act.steps):
                featured=PICK.get(key,(1,0) if row[-1] else (111,1))==(act.slot,index)
                size=864 if featured else 692
                add(f'pose-{act.slot}-{index}',size,size if featured else 632,act.angle,pitch,
                    act.slot,step,34+step-act.lead,0)
    process=subprocess.run([*run,'--measure'],
        input='\n'.join(r[2] for r in requests)+'\n',text=True,stdout=subprocess.PIPE,check=True)
    result=process.stdout.splitlines()
    assert len(result)==len(requests)
    tables={(key,tag):(where/f'{key}-{tag}.png',tuple(map(float,s.split())))
            for (key,tag,_),s in zip(requests,result)}
    for key,studies in groups.items():
        slot,index=PICK.get(key,(1,0) if key in CAMERA else (111,1))
        tables[key,'action']=tables[key,f'pose-{slot}-{index}']
    return tables,groups

def panel(canvas,entry,x,y,w,h,*,detail=False):
    path,(_,_,cx,cy)=entry
    with Image.open(path) as raw:
        if detail:
            crop={'sacred_owl':.69,'hitodama':.72,'karakasa_obake':.61,'kappa_elder':.59,
                  'rune_leech':.59,'northern_raven':.59,'domovoy':.63,'temple_ibis':.38}
            sx=min(raw.width,max(220,raw.width*crop.get(detail,.44)))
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
              ('back','Спина'),('detail','Деталь'),('action','В бою' if moves else 'Приветствие')]):
        x=48+n%3*394;y=184+(n//3)*436
        d.rectangle((x,y,x+378,y+416),fill=PAPER)
        panel(canvas,render[k,tag],x+13,y+12,352,351,detail=k if tag=='detail' else False)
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

def studies(i,r,entries,render):
    k,ru,g=r[:3]
    accent=ACCENTS[int(g)]
    width=1728
    stride=376
    sheet=Image.new('RGB',(width,252+stride*len(entries)),INK)
    d=ImageDraw.Draw(sheet)
    type_at(d,(48,56),f'{i:02}   /   '+TITLES[int(g)].upper(),20,accent,bold=True)
    type_at(d,(48,119),ru,48,bold=True,width=1110)
    type_at(d,(1678,58),'ДВИЖЕНИЕ',20,accent,bold=True,anchor='rm')
    type_at(d,(1678,109),'echopantheons:'+k,22,WHITE,anchor='rm')
    d.line((48,161,1678,161),fill=accent,width=2)
    for n,act in enumerate(entries):
        y=182+n*stride
        d.rectangle((48,y,1680,y+358),fill=PAPER)
        label={101:'КОПИЯ',102:'БЛИЖНИЙ БОЙ',110:'КОНЕЦ БОЯ'}.get(act.slot,
                  'ЖЕСТ' if not act.lead else f'ПРИЁМ   {act.slot:02}')
        type_at(d,(76,y+55),label,17,accent,bold=True)
        words=act.title.split()
        lines=['']
        for word in words:
            line=(lines[-1]+' '+word).strip()
            if d.textlength(line,font=font(29,True))>352 and lines[-1]:lines.append(word)
            else:lines[-1]=line
        for line,value in enumerate(lines):
            type_at(d,(76,y+119+line*38),value,29,bold=True,width=355)
        assert len(lines)<=3
        if act.lead:
            type_at(d,(76,y+260),'Подготовка',18,MUTED)
            seconds=f'{act.lead/20:g}'.replace('.',',')
            type_at(d,(76,y+301),seconds+' с',27,accent,bold=True)
        for col,t in enumerate(act.steps):
            x=455+404*col
            d.line((x-5,y+22,x-5,y+335),fill='#2d4155')
            panel(sheet,render[k,f'pose-{act.slot}-{col}'],x+14,y+14,367,292)
            offset=t-act.lead
            label=(f'{offset:+d}' if offset else '0') if act.lead else str(t)
            color=accent if act.lead and col==1 else MUTED
            type_at(d,(x+198,y+327),label+' т.',18,color,anchor='mm',bold=col==1)
    type_at(d,(48,sheet.height-42),'20 тиков за секунду. Ноль отмечает начало действия приёма. Для жестов и поражения время отсчитывается от первого кадра.',18,MUTED)
    sheet.save(ART/f'{i:02}-{k}-motion.png')

def album(rows,groups):
    from html import escape
    from string import Template
    body=[]
    for i,r in enumerate(rows,1):
        key,title,index=r[:3]
        prefix=f'{i:02}-{key}'
        words=' '.join(s.title for s in groups[key] if s.lead)
        body.append(f'<a href="{prefix}.png" data-part="{index}" data-stem="{prefix}" '
                    f'data-tags="{escape(words,quote=True)}" style="--ink:{ACCENTS[int(index)]}">'
                    f'<small>{i:02}</small><span>{escape(title)}</span></a>')
    html=(Path(__file__).parent/'art'/'album.html').read_text(encoding='UTF-8')
    chapters=''.join(f'<option value="{i}">{t}</option>' for i,t in enumerate(TITLES))
    (ART/'index.html').write_text(Template(html).substitute(entries='\n'.join(body),sections=chapters),encoding='UTF-8')

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--folios',action='store_true')
    args=parser.parse_args()
    data=rows()
    DOCS.mkdir(exist_ok=True,parents=True)
    with tempfile.TemporaryDirectory() as tmp:
        render,groups=frames(Path(tmp),data,args.folios)
        for i in range(6):
            gallery('pantheon-'+str(i+1) if i<5 else 'finale',[r for r in data if int(r[2])==i],
                    render,5 if i<5 else 3,332 if i<5 else 457,411 if i<5 else 532,TITLES[i])
        gallery('champions',[data[k] for k in (0,15,31,42,58,4,18,32,46,60)],render,5,361,452,'Герои и главы')
        if args.folios:
            from art.notes import ART_NOTES
            assert set(ART_NOTES)=={r[0] for r in data}
            ART.mkdir(exist_ok=True,parents=True)
            for i,r in enumerate(data,1):
                folio(i,r,render)
                studies(i,r,groups[r[0]],render)
            album(data,groups)
