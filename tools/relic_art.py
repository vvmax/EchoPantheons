"""Rebuild inventory, equipment UVs, optional pixel-art contact sheets."""
from art.sprites import DRAWINGS,write
from art.seals import INTAGLIO
from content import ASSET,objects,HELD,BLOCKS,ROOT,SCHOOLS
from PIL import Image,ImageDraw
import sys

def validate(items):
    assert set(items)==DRAWINGS.keys(),set(items)^DRAWINGS.keys()
    assert not HELD.keys()-DRAWINGS.keys()
    # Depending on GUI scale, reductions to 16 texels can sample either
    # neighbour on each axis. A single resize misses three of those grids.
    phases=[(1,0,0)]+[(2,x,y) for y in range(2) for x in range(2)]
    seen={phase:{} for phase in phases}
    shapes={phase:{} for phase in phases}
    dies={}
    for key in items:
        if objects[key][1]=='seal':
            glyph=INTAGLIO[key[:-5]][2].replace('/','')
            family=dies.setdefault(objects[key][2],{})
            for other,mark in family.items():
                difference=sum((a=='.')!=(b=='.') for a,b in zip(glyph,mark))
                assert difference>=15,(key,other,difference)
            family[key]=glyph
        im=DRAWINGS[key](key)
        assert im.size==(32,32) and im.mode=='RGBA',key
        pixels=im.load()
        for phase,bucket in seen.items():
            step,x,y=phase
            colors=bytes(c for j in range(y,32,step) for i in range(x,32,step)
                         for c in pixels[i,j])
            mask=colors[3::4]
            assert set(mask)=={0,255},(key,phase)
            assert colors not in bucket,(key,bucket.get(colors),phase)
            bucket[colors]=key
            # The family frames on seals deliberately stay alike.
            if objects[key][1]!='seal':
                other=shapes[phase].get(mask)
                assert other is None,(key,other,phase)
                shapes[phase][mask]=key

def samples(items):
    dest=ROOT/'docs/visuals'
    def category(tag):return [k for k in items if objects[k][1]==tag]
    def group(*tags):return [k for t in tags for k in category(t)]
    gear=[]
    for i,n in enumerate(SCHOOLS):
        gear+=category('seal')[i*5:(i+1)*5]+['charged_plate_'+n]
        gear+=[n+'_'+k for k in ('helmet','chestplate','leggings','boots')]
    armory=group('weapon','staff','tool')+['ritual_trident']+group('shield','relic','charm')
    armory+=['storm_charm','home_token','convergence_lens']
    trophies=category('trophy')
    rest=[k for k in items if k not in gear+armory+trophies]
    assert len(gear)==len(armory)==len(rest)==50
    for gallery,batch in (('regalia',gear),('armory',armory),('treasures',trophies),('inventory',rest)):
        scale=3
        cols=len(batch)//5
        im=Image.new('RGB',(42*cols+6,42*5+6),'#111523')
        draw=ImageDraw.Draw(im)
        for i,k in enumerate(batch):
            x=8+42*(i%cols);y=8+42*(i//cols)
            draw.rectangle((x-2,y-2,x+39,y+39),fill='#192538' if i//cols%2 else '#202d42')
            draw.line((x,y+37,x+37,y+37),fill='#304157')
            item=DRAWINGS[k](k)
            im.paste(item,(x+3,y+3),item)
        im.resize((im.width*scale,im.height*scale),Image.Resampling.NEAREST).save(dest/(gallery+'.png'))

def main(keys):
    item_keys=[k for k,(_,cat,*_) in objects.items() if cat not in BLOCKS or cat=='seed']
    validate(item_keys)
    if '--sheets' in keys:
        samples(item_keys)
        keys.remove('--sheets')
    directory=ASSET/'textures/item'
    directory.mkdir(exist_ok=True,parents=True)
    write(keys)
    if not keys:
        from art import armor,diadem
        armor.generate()
        diadem.generate()
    print(f'{len(keys or DRAWINGS)} sprites, {len(HELD)} held models')

if __name__=='__main__':main(sys.argv[1:])
