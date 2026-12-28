"""Generate one portable combat table, retaining IDs, timings and names from the design."""
import re
from fights import ATTACKS
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ASSET=ROOT/'common/resources/assets/echopantheons'
neutral='valkyrie_trial dvergr_smith forest_lesser polevik kappa_scout nile_crocodile satyr'.split()
def roster():
 for group in range(6):
  doc=next((ROOT/'docs/design').glob('0%d-*'%(group+3))).read_text()
  entries=[]
  for m in re.finditer(r'^###? ([a-z_]+) — (.+)$',doc,re.M):
   block=doc[m.end():].split('\n##')[0]
   entries.append((m[1],m[2].split(',')[0],block))
  entries.extend((m[1],m[2].strip().capitalize(),m[3]) for m in re.finditer(r'^\| `([a-z_]+)`, (.*?)\| (.*?)\|',doc,re.M))
  for pos,(key,name,block) in enumerate(entries):
   hp=int(re.search(r'(\d+) HP',block)[1])
   w,h=map(float,re.search(r'(\d+\.?\d*)×(\d+\.?\d*)',block).groups())
   speed=re.search(r'\b0\.\d+',re.split(r'×[0-9.]+',block,1)[1])
   speed=float(speed[0]) if speed else .24
   rank=('final' if pos==0 else 'servant') if group==5 else ('chief' if pos==4 else 'god' if pos<5 else 'mini' if pos<8 else 'mob')
   attacks=ATTACKS[key]
   yield key,name,group,rank,hp,w,h,speed,('passive' if not attacks else 'neutral' if key in neutral else 'hostile'),';'.join(attacks)
if __name__=='__main__':
 rows=list(roster())
 assert len(rows)==len(set(x[0] for x in rows))==73,len(rows)
 assert set(ATTACKS)=={r[0] for r in rows}
 (ASSET/'roster.tsv').write_text(''.join('\t'.join(map(str,row)).rstrip('\t')+'\n' for row in rows))
 from content import write
 write()
