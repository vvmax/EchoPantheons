"""Package only generated EchoPantheons assets. Usable from a file URL."""
from base64 import b64encode
from collections import defaultdict
from html import escape
from pathlib import Path
from string import Template
import gzip
import json
import re
import shutil

from catalog import ASSET
from art.notes import ART_NOTES
from art.plans import STATES, compile_plans

HERE = Path(__file__).parent
CATEGORIES = {
    'block':'Постройка', 'altar':'Алтарь', 'fixture':'Междумирье', 'tree':'Дерево',
    'book':'Летопись', 'page':'Страница', 'tablet':'Табличка', 'material':'Материал',
    'tool':'Инструмент', 'shield':'Щит', 'offering':'Дар', 'sign':'Знак',
    'seed':'Растение', 'food':'Еда', 'trophy':'Трофей', 'charm':'Оберег',
    'seal':'Печать', 'weapon':'Оружие', 'staff':'Посох', 'relic':'Реликвия',
    'helmet':'Шлем', 'chestplate':'Нагрудник', 'leggings':'Поножи', 'boots':'Сапоги'
}
ARMOR = ('helmet','chestplate','leggings','boots')
EXTRA = {
    'woven_crown':'В мастерской вплетите два разных пассивных оберега в пустой венец. Каждый сохранит половину силы.',
    'linen_strip':'Во время испытания присядьте и нажмите ПКМ по раненому союзнику с полосой льна в руке.',
    'heavens':'После победы над Безымянным откройте в летописи галерею побед. Венец можно носить поверх шлема. Это украшение хранится в профиле.'
}

def table(name):
    for line in (ASSET/(name+'.tsv')).read_text(encoding='UTF-8').splitlines():
        yield line.split('\t')

def encoded(blob):
    return b64encode(blob).decode('ascii')

def packed(path,key,model,from_dir):
    assert re.fullmatch('[a-z0-9_]+',key)
    source=(from_dir/(model+'.epv')).read_bytes()
    assert source[:4]==b'EPV2',model
    image=(ASSET/'textures/entity'/(model+'.png')).read_bytes()
    # file:// fetch is not portable. A classic script includes just the active
    # rig and its texture, namespaced so rapid navigation cannot swap skins.
    value=json.dumps([key,encoded(gzip.compress(source,compresslevel=7,mtime=0)),encoded(image)],separators=(',',':'))
    (path/'models'/(key+'.js')).write_text('window.echoPose(...'+value+');\n',encoding='utf-8')

def render(path,source,rows,labels,palette,titles):
    for folder in ('models','icons','faces'):
        (path/folder).mkdir(exist_ok=True)
    data={}
    names={k:v for k,*v in table('names')}
    advice={k:v for k,*v in table('chronicle_ru')}
    titles_en={k:v[0] for k,*v in table('labels')}
    held=dict(table('held'))
    outfits={}
    for line in (source/'equipment.tsv').read_text(encoding='UTF-8').splitlines():
        key,joints,lift,pair,set_bonus=line.split('\t')
        outfits[key]=dict(joints=joints.split(','),lift=float(lift),effects=[pair,set_bonus])
    assert len(outfits)==20
    powers={k:v for k,*v in table('powers')}
    sources=defaultdict(list)
    uses=defaultdict(list)
    recipes=defaultdict(list)
    ru=dict(table('materials'))
    for k,title,*_ in table('objects'):
        ru[k]=title
    for actor,_,_,_,_,loot in table('rituals'):
        for entry in loot.split():
            sources[entry.split(':')[0]].append(actor)
    for k,count,shaped,slots in table('recipes'):
        ingredients=slots.split()
        assert all(i=='.' or i in ru for i in ingredients),k
        recipes[k].append([int(count),shaped=='1',ingredients])
        for item in dict.fromkeys(ingredients):
            if item!='.':uses[item].append(k)
    for i,(k,title,g,role,hp,w,h,_,temp,moves) in enumerate(rows,1):
        packed(path,k,k,source)
        shutil.copyfile(ASSET/'textures/gui/bestiary'/(k+'.png'),path/'faces'/(k+'.png'))
        assert len(names[k])-1==len(advice[k])-3, k
        data[k]=dict(name=title,en=names[k][0],id=k,part=int(g),cat='mob',num=i,
                     combat=bool(moves),role=labels[temp if role=='mob' else role],health=int(hp),icon='faces/'+k+'.png',
                     model=True,body=ART_NOTES[k][2],tip=ART_NOTES[k][3],tips=advice[k][3:],
                     stem=f'{i:02}-{k}',tags=names[k][1:]+[s.split(' ',7)[7] for s in moves.split(';') if s],
                     rewards=[item for item in sources if k in sources[item]])
    item_ids=[]
    for k,title,cat,g,wear,damage in table('objects'):
        block=cat in ('block','altar','fixture','tree')
        form=block or cat=='seed'
        if block and cat!='fixture' and g=='5':g=6
        if k in ('pantheon_codex','blank_shield','dedication_tablet','storm_charm','copied_page'):g=6
        model='held/'+k if k in held else 'worn/'+k if cat in ARMOR else None
        if model:packed(path,k,model,source)
        assert k not in data,k
        icon='icons/'+k+'.png'
        origin=source if block else ASSET/'textures/item'
        shutil.copyfile(origin/(k+'.png'),path/icon)
        item_ids.append(k)
        power=powers.get(k)
        links=sources[k].copy()
        if power and power[0] in data and power[0] not in links:links.append(power[0])
        data[k]=dict(name=title,en=titles_en[k],id=k,part=int(g),cat=cat,role=CATEGORIES[cat],
                     model=form or model is not None,icon=icon,wear=int(wear),damage=int(damage),
                     tip=power[-1] if power else EXTRA.get(k,''),cooldown=int(power[1]) if power else 0,
                     sources=links,recipes=recipes[k],uses=uses[k])
        if form:data[k].update(form=True,states=STATES.get(k,[title]))
        if cat in ARMOR:data[k].update(outfits[k])
        if k in held:data[k]['grip']=held[k]
    for g in range(5):
        kit=[v for v in data.values() if v['cat'] in ARMOR and v['part']==g]
        assert sorted(v['cat'] for v in kit)==sorted(ARMOR)
        assert sorted(j for v in kit for j in v['joints'])==sorted(
            ('head','body','body','right_arm','left_arm','right_leg','left_leg','right_leg','left_leg'))
    assert len(item_ids)==234 and len(held)==29 and sum(v['cat'] in ARMOR for v in data.values())==20
    # This is a profile award, separate from the craftable charm with the same name.
    packed(path,'heavens','worn/heavens',source)
    shutil.copyfile(ASSET/'textures/gui/bestiary/heavens.png',path/'icons/heavens.png')
    data['heavens']=dict(name='Венец пяти небес',en='Crown of Five Skies',id='heavens',part=5,
                         cat='honor',role='Украшение',icon='icons/heavens.png',model=True,
                         tip=EXTRA['heavens'],sources=['nameless'])
    data['nameless']['rewards'].append('heavens')
    count=sum(v['model'] for v in data.values())
    assert len(list(source.rglob('*.epv')))==123 and count==156
    plans=compile_plans(source,table('forms'),data,ru)
    assert all(v.get('form',False)==(v['id'] in plans['shapes']) for v in data.values())
    assert all(item in data for v in data.values() for item in v.get('rewards',[]))
    for k in ('album.css','pose.js','arena.js','wardrobe.js','construction.js','viewer.js','album.js'):
        shutil.copyfile(HERE/k,path/k)
    titles=(*titles,'Общие предметы')
    archive=dict(all=list(data.values()),construction=plans,names=ru,colors=(*palette,'#bfd0dc'),sections=titles)
    (path/'catalog.js').write_text('window.echoCatalog='+json.dumps(archive,ensure_ascii=False,separators=(',',':'))+';\n',encoding='UTF-8')
    chapters=''.join(f'<option value="{i}">{escape(t)}</option>' for i,t in enumerate(titles))
    links=''.join(f'<a href="{v["stem"]}.png">{escape(v["name"])}</a> <a href="{v["stem"]}-motion.png">Движение</a><br>'
                 for v in data.values() if v['cat']=='mob')
    html=(HERE/'album.html').read_text(encoding='UTF-8')
    (path/'index.html').write_text(Template(html).substitute(entries=links,sections=chapters),encoding='UTF-8')
    print(f'Album: {len(rows)} characters, {len(item_ids)} items, 1 cosmetic, {count} 3D models, 41 plans and the Interworld')
