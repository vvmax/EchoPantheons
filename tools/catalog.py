"""Generate one portable combat table, retaining IDs, timings and names from the design."""
import re, json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ASSET=ROOT/'common/resources/assets/echopantheons'
# shape, damage, reach, half width, effect. Boss windup and name are read from the design.
bosses={
'thor':'hammer 9 18 .85 push;ring 8 15 .65 push;mark 9 2.2 0 sky',
'loki':'mirror 4 12 .65 veil;dash 7 12 1 push;swap 5 2 0 blind',
'hel':'cone 6 10 35 frost;call 0 2 0 frost_wight;half 1 14 0 frost',
'tyr':'combo 4 5 48 push;rails 4 14 .7 root;parry 7 5 50 push',
'odin':'pierce 11 24 .6 magic;twins 7 2 0 blind;sector 8 14 45 magic;dash 10 26 1.5 push',
'veles':'lanes 6 10 .5 root;snake 7 14 1 magic;call 0 2 0 forest_lesser',
'mokosh':'rails 5 16 .65 root;line 6 14 .7 root;garden 4 3 0 root',
'stribog':'fan 6 14 .65 push;wind 1 13 0 side;vortex 3 3 0 pull',
'dazhbog':'sweep 7 16 1.5 fire;fan 5 14 .85 fire;sun 8 15 0 fire',
'perun':'hammer 10 18 1 push;mark 9 2.3 0 sky;guard 6 5 65 push;sector 8 15 45 root',
'fujin':'four 6 14 .6 push;cone 3 12 35 pull;triple 5 1.5 0 lift',
'raijin':'ring 7 13 .7 push;beats 6 2 0 sky;call 0 2 0 hitodama',
'tsukuyomi':'sweep 6 16 .9 magic;echo 6 2 0 blind;half 1 15 0 blind',
'susanoo':'wave 7 15 3 push;combo 4 5 50 push;eight 6 14 1 magic',
'amaterasu':'rails 8 16 .7 magic;orbit 7 13 .8 magic;guard 5 6 70 fire;sector 6 15 45 blind',
'anubis':'lanes 6 12 .5 root;call 0 2 0 tomb_sentinel;scales 8 15 2 magic',
'sobek':'dash 9 14 1.25 push;cone 8 5 44 root;wind 2 12 0 side',
'sekhmet':'leap 8 2.5 0 push;rails 6 14 1 fire;combo 3 5 35 fire',
'set':'sweep 7 14 1 push;beats 6 2 0 lift;storm 3 8 0 blind',
'ra':'fan 8 16 .7 fire;snake 9 16 1 fire;sun 9 16 0 fire;call 0 2 0 sand_wraith',
'ares':'combo 3 5 30 push;dash 8 12 1 push;call 0 3 0 spartoi_warrior',
'athena':'rails 5 12 1 push;line 7 16 .6 push;gaze 3 10 35 stone',
'poseidon':'wave 8 16 4 push;vortex 3 3.5 0 pull;lanes 7 14 .65 lift',
'hades':'swap 7 2 0 blind;beats 7 2.2 0 root;rails 6 13 .8 root',
'zeus':'fan 9 18 .7 sky;dash 9 18 1 push;rails 8 16 .8 magic;sector 9 16 50 sky'}
# Other creatures: windup ticks followed by the same pattern fields.
moves={
'draugr_jarl':'24 guard 5 4 70 push;28 cone 5 8 40 frost;36 call 0 2 0 draugr_warrior',
'mountain_troll':'30 bolt 7 16 1 push;34 dash 8 12 1.5 push;35 ring 6 9 .75 lift',
'valkyrie_trial':'26 dash 6 14 1 push;18 combo 3 4 40 push;26 fan 4 12 .6 magic',
'leshy':'26 rails 5 8 .55 root;30 call 0 2 0 forest_lesser;24 swap 4 2 0 root',
'vodyanoy':'28 line 5 8 .5 pull;30 vortex 3 3 0 pull;22 cone 4 6 45 push',
'poludnitsa':'20 cone 6 4 50 cut;26 wind 2 8 0 side;34 sun 6 10 0 fire',
'oni_chieftain':'28 cone 8 5 60 push;30 leap 7 2.5 0 lift;26 dash 6 12 1.25 push',
'daitengu':'22 fan 5 14 .55 push;25 leap 5 2 0 push;28 wind 2 9 0 side',
'kappa_elder':'20 dash 5 8 1 pull;24 cone 4 5 50 push;26 vortex 3 2 0 pull',
'embalmed_guardian':'20 guard 5 4 60 push;28 cone 5 8 35 blind;25 call 0 2 0 mummy_spearman',
'solar_scarab':'30 dash 7 12 1.2 push;32 sun 6 10 0 fire;24 call 0 2 0 scarab_cluster',
'sphinx_guardian':'26 leap 7 2.5 0 push;32 cone 4 10 35 blind;36 scales 6 10 2 magic',
'medusa':'36 gaze 3 10 35 stone;20 line 5 5 .8 venom;25 fan 4 10 .5 venom',
'minotaur':'30 dash 8 12 1.25 push;24 cone 6 5 65 cut;28 ring 6 7 .75 lift',
'cyclops_smith':'32 mark 8 3 0 lift;30 bolt 6 14 1 fire;38 ring 7 10 .7 push',
'draugr_warrior':'16 cone 4 3 55 cut;18 guard 3 3 60 push',
'draugr_archer':'24 bolt 3 14 .5 cut','frost_wight':'20 cone 3 3 55 frost','runic_wolf':'18 leap 4 1.6 0 cut',
'northern_raven':'','dvergr_smith':'18 cone 4 3 55 push',
'forest_lesser':'20 cone 2 4 45 push','kikimora':'20 bolt 2 9 .6 frost','upyr':'18 leap 4 1.7 0 drain',
'nav_shadow':'24 bolt 3 10 .6 magic','polevik':'19 cone 2 3 50 push','domovoy':'',
'karasu_tengu':'20 dash 4 9 .65 push','kappa_scout':'20 cone 3 3 45 push','kodama':'','hitodama':'24 bolt 2 8 .6 magic',
'karakasa_obake':'20 leap 3 1.5 0 cut;16 guard 2 2 80 push','yuki_onna':'28 cone 4 7 35 frost',
'tomb_sentinel':'18 cone 4 3 55 cut;18 guard 3 3 70 push','mummy_spearman':'20 line 4 4 .5 cut',
'scarab_cluster':'16 cone 2 2 70 cut','nile_crocodile':'20 dash 5 5 .8 pull','temple_ibis':'','sand_wraith':'26 bolt 3 10 .6 blind',
'spartoi_warrior':'20 line 4 4 .5 cut;18 guard 3 3 60 push','spartoi_archer':'24 bolt 3 14 .5 cut',
'harpy':'26 cone 2 7 35 push;24 dash 4 9 .7 cut','satyr':'20 cone 3 3 40 push','bronze_automaton':'24 cone 5 3 50 push;28 ring 4 5 .55 lift',
'sacred_owl':'','echo_sentry':'24 pierce 5 12 .65 magic','rune_leech':'22 leap 3 1.4 0 drain',
'nameless':'36 pierce 9 24 .6 magic;36 rails 6 12 .5 root;40 rails 8 15 .8 magic;44 sweep 8 18 1.5 fire;34 dash 9 20 1.25 push;38 call 0 2 0 echo_sentry;40 sector 9 16 55 blind;32 call 0 2 0 rune_leech;36 orbit 8 14 1 magic;32 beats 8 2 0 sky;30 eight 9 15 1 magic;34 ring 10 16 .72 lift'}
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
   attacks=[]
   if key in bosses:
    rows=[line.split('|')[1:] for line in block.splitlines() if line.startswith('| ')][2:]
    specs=bosses[key].split(';')
    assert len(specs)==len(rows),(key,len(rows))
    for row,spec in zip(rows,specs):
     warn=re.search(r'(\d+(?:\.\d+)?) с\b',row[1])
     delay=re.search(r'(\d+(?:\.\d+)?) с\b',row[3])
     attacks.append('%d %d %s %s'%(round(float(warn[1])*20) if warn else 30,round(float(delay[1])*20) if delay else 36,spec,row[0].strip().split(',')[0]))
   elif moves[key]:
    for ix,spec in enumerate(moves[key].split(';')):
     seconds,rest=spec.split(' ',1)
     attacks.append(seconds+' '+('32' if rank!='mob' else '42')+' '+rest+' '+rest.split()[0])
   yield key,name,group,rank,hp,w,h,speed,('passive' if not attacks else 'neutral' if key in neutral else 'hostile'),';'.join(attacks)
if __name__=='__main__':
 rows=list(roster())
 assert len(rows)==len(set(x[0] for x in rows))==73,len(rows)
 (ASSET/'roster.tsv').write_text(''.join('\t'.join(map(str,row)).rstrip('\t')+'\n' for row in rows))
 for lang in ['ru_ru','en_us']:
  names={r[0]:(r[1] if lang=='ru_ru' else r[0].replace('_',' ').title()) for r in rows}
  for version in ['modern','legacy/src/main']:
   p=ROOT/version/'resources/assets/echopantheons/lang';p.mkdir(parents=True,exist_ok=True)
   if version=='modern':(p/(lang+'.json')).write_text(json.dumps({'entity.echopantheons.'+k:v for k,v in names.items()},ensure_ascii=False,indent=2)+'\n')
   else:(p/(lang[:3]+lang[3:].upper()+'.lang')).write_text(''.join('entity.echopantheons.'+k+'.name='+v+'\n' for k,v in names.items()))
