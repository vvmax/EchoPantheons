"""Paint the journal binding and render its illustrations from the production rigs."""
from catalog import ROOT, ASSET,roster
from art.notes import ART_NOTES
from PIL import Image,ImageDraw
from random import Random
import os,subprocess,tempfile,pathlib

DEST=ASSET/'textures/gui'
def binding():
    im=Image.new('RGBA',(316,222))
    d=ImageDraw.Draw(im)
    def box(x,y,a,b,c):d.rectangle((x,y,a,b),fill='#'+c)
    def line(c,*pts):d.line(pts,fill='#'+c)
    rng=Random(1706)
    for x,y,a,b,c in ((1,4,314,217,'100e19'),(4,1,311,220,'100e19'),(2,5,313,216,'4d2633'),
        (5,2,310,219,'622d32'),(6,3,309,216,'b87543'),(7,4,308,214,'18172e'),
        (9,6,306,213,'3b4662'),(11,7,305,211,'18223c'),(92,5,307,216,'8a5439'),
        (94,8,306,215,'d59753'),(96,7,305,213,'724533'),(95,5,304,212,'f8d08c'),
        (97,5,302,210,'e6b570'),(100,5,300,209,'ffe7ae'),(101,6,299,208,'f8dda1')):
        box(x,y,a,b,c)
    for i in range(1040):
        x=rng.randint(104,297);y=rng.randint(6,207)
        line(rng.choice(('f6d99d','fee3a8','f5d69c')),x,y,min(299,x+rng.randint(0,5)),y)
    for i in range(510):
        x=rng.randint(12,86);y=rng.randint(8,208)
        line(rng.choice(('1c2943','1c2844','202b44')),x,y,min(86,x+rng.randint(0,3)),y)
    # Metal spine, sewn through the parchment signatures
    for x,c in enumerate(('100f20','634031','c38847','f6c971','a05d3b','653035','3d212f','a26039','d99756','facb7f')):
        line(c,87+x,4,87+x,212)
    for y in range(24,207,36):
        box(84,y,87,y+5,'0f1022');box(97,y-1,102,y+4,'995538')
        box(86,y,99,y+5,'57302e');box(86,y,99,y+3,'db9947');box(88,y,94,y+1,'fff2b8')
        line('874833',86,y+4,99,y+4)
    for j in (0,1):
        for i in (0,1):
            def stroke(c,*pts):
                line(c,*[(315-n if i else n) if t%2==0 else (221-n if j else n) for t,n in enumerate(pts)])
            for delta,col in enumerate(('70322e','c97738','ffcc68','97502b')):
                v=2+delta
                stroke(col,v,22,v,6,v+4,2+delta,23,2+delta)
            stroke('64322d',5,17,17,5)
            stroke('ebb45a',5,19,19,5)
            stroke('ffe9a8',5,16,16,5)
            stroke('f9cc77',3,21,6,24,8,22,6,20,3,21)
            stroke('ffe9a8',9,8,9,10,10,9,8,9)
    for x,dx in ((13,1),(82,-1)):
        line('6f604d',x,34,x+3*dx,37,x,40)
        line('e8b867',x+2*dx,36,x+2*dx,38)
        line('6f604d',x,187,x+3*dx,190,x,193)
    for y in (37,190):
        line('68634e',19,y,76,y)
        d.polygon((42,y,47,y-3,52,y,47,y+3),fill='#cf8842',outline='#eebb62')
        line('fff9b9',46,y,48,y)
    for y in (33,189):
        line('ba7f48',105,y,295,y)
        line('fff3c2',105,y+1,295,y+1)
        for x in (106,294):
            d.polygon((x-2,y,x,y-2,x+2,y,x,y+2),fill='#9d5436')
            d.point((x,y),'#ffeeab')
    # Woven bookmark and a pale astronomy seal behind the chapter number
    box(258,1,277,5,'522230');box(259,1,276,4,'a33338')
    for s in (-1,1):
        x=268+8*s
        line('ce4540',x,1,x,4)
        line('e89f50',x+s*2,209,x+s*2,216)
    im.save(DEST/'chronicle.png')

def portraits():
    path=DEST/'bestiary'
    path.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory() as where:
        src=ROOT/'common/src/dev/echopantheons'
        args=['javac','-encoding','UTF-8','-d',where]+sorted(str(p) for p in src.glob('*.java'))+[str(ROOT/'tools/FrameStudy.java')]
        subprocess.run(args,check=True)
        cmds=[]
        for row in roster():
            k=row[0]
            yaw=-29 if k in ('athena','ares','ra','poseidon','hel','perun','fujin') else 24
            cmds.append(f'{k} 112 112 {yaw} 6 0 0 -1 0 {path}/{k}.png')
        subprocess.run(['java','-Djava.awt.headless=true','-cp',os.pathsep.join([where,str(ROOT/'common/resources')]),
                        'dev.echopantheons.FrameStudy'],input='\n'.join(cmds)+'\n',text=True,check=True)

def lore():
    with (ASSET/'lore.tsv').open('w',encoding='utf-8') as out:
        for row in roster():
            k=row[0];mat,origin,detail,tactic=ART_NOTES[k]
            print(k,origin,detail,tactic,sep='\t',file=out)

if __name__=='__main__':
    DEST.mkdir(parents=True,exist_ok=True)
    binding();portraits();lore()
