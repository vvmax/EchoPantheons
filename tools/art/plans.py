"""Pack the game's sixteenth-block geometry and the Java construction guide."""
from base64 import b64encode
from io import BytesIO

from PIL import Image, ImageDraw

from catalog import ASSET

SCHOOLS = ('Север','Славяне','Япония','Египет','Олимп','Междумирье')
DIRECTIONS = ('Север','Восток','Юг','Запад')
STATES = {
    'pantheon_altar': (*SCHOOLS,'Врата открыты'),
    'challenge_focus': SCHOOLS,
    'seal_pedestal': ('Пустое гнездо',*SCHOOLS),
    'runestone': ('Чистая руна','Вода','Перо','Зверь','Человек','Руна Междумирья'),
    'greek_marker': ('Без метки',*DIRECTIONS),
    'reflector': DIRECTIONS,
    'water_bowl': ('Пустая','Вода','Дар показан'),
    'ritual_lamp': ('Погашен','Горит'),
    'ritual_drum': ('Низкий тон','Высокий тон'),
    'rift_gate': ('Порог','Свод'),
    'rift_floor': ('Ночной камень','Сумерки','Глубина','Опал','Заклёпки','Основание','Сплав','Лунный камень',*SCHOOLS[:5]),
    'rift_wall': ('Туман','Туманность','Пепел','Звезда','Ось',*SCHOOLS[:5]),
    'rift_pylon': tuple(half+' · '+v for half in ('Подножие','Навершие')
                         for v in ('Тень',*SCHOOLS[:5],'Тёмный камень','Огонь'))
}
for key in ('rice_seed','flax_seed','cucumber_seed','olive_sapling'):
    STATES[key] = ('Росток','Второй этап','Третий этап','Перед ростом дерева' if key=='olive_sapling' else 'Урожай')

def drawings(rows):
    shapes={}
    names={'slate','water','oak','iron','black_iron','blackstone'}
    for key,mode,material,*dims in rows:
        mode=int(mode)
        states=shapes.setdefault(key,[])
        if len(states)==mode:states.append([])
        assert len(dims)==7 and 0<int(dims[-1])<64,key
        states[mode].append([material,*map(float,dims[:6]),int(dims[-1])])
        names.add(material)
    assert len(shapes)==33 and sum(map(len,shapes.values()))==115
    for key,states in shapes.items():
        assert len(STATES.get(key,['']))==len(states),key
    colors=dict(axis='#486270',rim='#887459',grid='#2e4050',north='#f6c358')
    atlas=Image.new('RGB',(384,384),'#202b38')
    uv={}
    for i,material in enumerate(sorted(names|colors.keys())):
        x,y=32*(i%12),32*(i//12)
        assert y+32<=atlas.height
        if material in colors:
            tile=Image.new('RGB',(32,32),colors[material])
            if material=='north':
                brush=ImageDraw.Draw(tile)
                for j in range(20):
                    brush.line((0,j,15-int(j*.65),j),'#192837')
                    brush.line((16+int(j*.65),j,31,j),'#192837')
                brush.rectangle((0,20,11,31),'#192837')
                brush.rectangle((20,20,31,31),'#192837')
        else:
            with Image.open(ASSET/'textures/block'/(material+'.png')) as raw:
                tile=raw.convert('RGB')
        size=tile.width
        assert size in (16,32) and size==tile.height
        atlas.paste(tile,(x,y))
        inset=1/64
        uv[material]=[s/384 for s in (x+inset,y+inset,x+size-inset,y+size-inset)]
    out=BytesIO()
    atlas.save(out,format='PNG')
    return dict(shapes=shapes,uv=uv,atlas=b64encode(out.getvalue()).decode('ascii'))

def compile_plans(source,rows,data,names):
    library=drawings(rows)
    plans=library['plans']={}
    for line in (source/'plans.tsv').read_text(encoding='UTF-8').splitlines():
        kind,*fields=line.split('\t')
        if kind=='site':
            key,radius,window=fields
            assert key not in plans
            seen=set()
            site=plans[key]=dict(radius=int(radius),window=window,notes=[],cells=[],choices=[],hall=key=='interworld')
            if not site['hall']:data[key]['plan']=True
        elif kind=='note':
            site['notes'].append(fields[0])
        elif kind=='block':
            x,y,z=map(int,fields[:3])
            block,mode,label=fields[3:]
            assert (x,y,z) not in seen and max(abs(x),abs(z))<=site['radius'],(key,x,y,z)
            seen.add((x,y,z))
            if block in library['shapes']:
                if not site['hall']:
                    links=data[block].setdefault('sites',[])
                    if key not in links:links.append(key)
            else:
                assert block in ('solid','water','anvil','oak_log'),block
            site['cells'].append(dict(x=x,y=y,z=z,key=block,mode=int(mode),label=label))
        elif kind=='choice':
            solids,water,anvils=map(int,fields)
            choice=dict(solids=solids,water=water,anvils=anvils,crafts=[])
            site['choices'].append(choice)
        elif kind=='item':
            section,item,amount=fields
            assert item in names and int(amount)>0
            choice.setdefault(section,[]).append([item,int(amount)])
        elif kind=='craft':
            item,recipe,batches=fields
            assert int(batches)>0 and 0<=int(recipe)<len(data[item]['recipes'])
            choice['crafts'].append([item,int(recipe),int(batches)])
        else:
            raise ValueError(kind)
    assert len(plans)==42 and sum(len(s['choices']) for s in plans.values())==42
    assert len(plans['interworld']['cells'])==5014
    assert sum(len(s['cells']) for s in plans.values() if not s['hall'])==1193
    return library
