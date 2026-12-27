"""Articulated pantheon meshes, authored in model pixels. Negative Z faces the viewer."""
import gzip, struct, math, sys, json, zlib
import numpy as np
from PIL import Image
from catalog import ASSET,roster
from sculpt_thor import Model,MATERIALS,COLORS,hammer
from sculpt_hel_full import character
from hel_mesh import tube,loft,oval
from math import sin,cos,pi
# Gear, head, back piece and mantle colours are independent of combat rank.
styles="""
thor hammer thunder mantle 992838 b34016
loki knife fox cape 236449 a74226
hel staff dead cape 273749 28333f
tyr sword steel chain 993735 c98555
odin spear patch ravens 345478 bccad2
draugr_jarl axe undead banner 365968 495851
mountain_troll club troll rocks 536537 574c30
valkyrie_trial spear winged wings 385686 e6bb67
draugr_warrior axe undead shield 375258 7b7262
draugr_archer bow hood quiver 586655 524731
frost_wight claw ghost cape 506b87 c4e9f2
dvergr_smith hammer smith apron 854433 b96730
veles staff antler fur 6f4235 988065
mokosh spindle veil thread 8f2f43 784427
stribog fan wind scarf 5f8488 dce7df
dazhbog spear sun halo bd6525 d98228
perun axe storm oak 385987 70462e
leshy root tree mushrooms 53682e 62602d
vodyanoy chain fish kelp 226762 305746
poludnitsa sickle wheat scarf e9d2a6 d5a046
forest_lesser root tree mushrooms 71974c 8c6237
kikimora reed hag kelp 54673a 36422d
upyr claw fang fur 723847 54424e
nav_shadow claw ghost shroud 423655 251c31
polevik sickle wheat bundle b58439 e3ad59
domovoy spoon smith sack a34229 bfc0ae
fujin fan oni sack 327663 324236
raijin mallet oni drums b3352d 382832
tsukuyomi blade moon crescent 3d4479 29213e
susanoo blade tide scarf 18677e 1b2635
amaterasu mirror sun halo ae2831 241b24
oni_chieftain club oni tiger a13927 292127
daitengu fan tengu wings 94312a e5daca
kappa_elder staff kappa shell 407f61 445837
karasu_tengu staff crow wings 342e42 242132
kappa_scout reed kappa shell 448b73 638639
yuki_onna fan veil shroud e2edef 22223a
anubis crook jackal collar 323143 1f1d29
sobek khopesh croc collar 186764 4a6239
sekhmet spear lion halo b23925 ae6b2e
set staff set cape 6d2031 352128
ra staff falcon halo b87526 313d51
embalmed_guardian khopesh mummy shield 83795a cfbf90
tomb_sentinel khopesh jackal shield 264351 33313a
mummy_spearman spear mummy bundle c3ad84 b4a577
sand_wraith claw ghost shroud ad8759 c6935f
ares spear sparta shield 952628 612021
athena spear owl aegis 3d6374 663927
poseidon trident tide kelp 126779 98c9ca
hades bident underworld cape 442952 211927
zeus bolt storm halo e2ded5 c7c5c1
medusa dagger snakes scales 226551 38654a
minotaur axe bull fur 762e1f 483327
cyclops_smith hammer cyclops apron 654234 382420
spartoi_warrior spear sparta shield 617043 36291b
spartoi_archer bow sparta quiver 635238 524428
harpy claw winged wings 684759 483247
satyr flute goat sack 775437 593727
bronze_automaton fist bronze core 45746a 805435
"""
STYLE={k:v for k,*v in (s.split() for s in styles.strip().splitlines())}
def rig(size=1,legs=11):
 m=Model();m.bone('root');m.bone('chest','root');m.bone('head','chest',(0,-.4,0));m.bone('cloak','chest',(0,.5,2.1),(8,0,0))
 for side,s in [('left',1),('right',-1)]:
  m.bone(side+'_arm','chest',(s*4.65*size,1.15,0),(0,0,-s*8))
  m.bone(side+'_elbow',side+'_arm',(0,5.25,0),(-12,0,0))
  m.bone(side+'_leg','root',(s*1.94*size,legs,0))
  m.bone(side+'_knee',side+'_leg',(0,6,0))
 m.bone('weapon','right_elbow',(0,4.95,-.35),(8,0,-23 if gear in ('bident','trident','spear','staff','crook','root') else -8))
 return m

def sculpt(row):
 global m,big,chief,id,head,back,gear,group
 id,name,group,rank=row[:4]
 big=rank in ('chief','final','god','mini');chief=rank in ('chief','final')
 gear,head,back=STYLE.get(id,['','',''])[:3]
 if id=='thor':return thunderer()
 if id=='hel':return winter()
 m=Model()
 if id in STYLE:human()
 else:beast()
 return m

def ball(b,c,r,mat,n=0):
 n=n or (14 if big else 8)
 oval(m,mat,b,c,r,mat,n,max(4,n//2))
def rod(b,pts,r,mat,n=0):
 tube(m,mat,b,pts,r,mat,sides=n or (10 if big else 6),steps=3 if big and len(pts)>2 else 1)
def box(b,c,d,mat,rot=(0,0,0),bevel=.12):
 m.box(mat,b,c,d,mat,rot=rot,bevel=bevel)
def ring(b,x,y,z,r,w,mat,squash=1):
 rod(b,[(x+r*sin(i*pi/16),y+r*cos(i*pi/16)*squash,z) for i in range(33)],w,mat,8)
def wing(parent,s,span,mat):
 b=('right' if s<0 else 'left')+'_wing';m.bone(b,parent,(s*2,1,1.4))
 rod(b,[(0,0,0),(s*span*.62,-span*.42,1),(s*span,-span*.25,1.8)],[.8,.55,.09],'gold')
 for i in range(10 if big else 7):
  t=i/(9 if big else 6);x=span*t
  rod(b,[(s*x,-span*.33*t,1.2),(s*(x+1.6),span*(.32-.38*t),2),(s*(x+2.55),span*(.87-.68*t),2.7)],[.52,.88,.015],mat if i%2 else 'steel',8)
def thunderer():
 # Broad, low stance, separate layered gorget, plaited beard and a short-handled hammer.
 global m
 m=rig(1.37)
 for joint in m.bones:
  if joint['name']=='weapon':
   joint['name']='hammer';joint['rotation']=[39,17,-29]
  if joint['name']=='right_elbow':joint['rotation']=[-24,0,0]
  if joint['name']=='cloak':joint['rotation']=[13,0,0]
 b='chest'
 loft(m,'thunder cuirass',b,[(0,10,5.1,0,0,0),(2,12.7,6.6,0,0,0),(5,11,6.1,0,0,0),(8,8.35,5.4,0,0,0),(11,9,5.52,0,0,0)],'steel_dark',sides=20)
 ball(b,(0,0,0),(2.3,1.9,2.4),'skin')
 for j in range(-6,7):
  rod('cloak',[(j*.72,0,.47),(j*.82,5,1.7),(j*1.14,13,2),(j*1.27,21-abs(j)*.68,3.8)],[.48,.65,.79,.78],'cloth_red' if j%3 else 'cloth_dark')
 for side,s in [('left',1),('right',-1)]:
  a,e,l,k=[side+'_'+n for n in ('arm','elbow','leg','knee')]
  rod(l,[(0,-1,0),(s*.33,2,0),(0,6,0)],[1.98,2.29,1.69],'mail')
  rod(k,[(0,-.7,0),(0,2.2,0),(s*.48,5,0)],[1.68,2.01,1.58],'leather')
  box(k,(s*.4,5.88,-1),(4.07,2.38,6),'leather',bevel=.49)
  ball(k,(0,.24,-1.47),(1.98,1.84,.87),'steel')
  for j in range(3):box(k,(0,1.75+j*1.17,-1.63),(3.3-.26*j,1.41,.7),'steel_dark',(0,0,-s*5))
  rod(a,[(0,-.34,0),(s*.59,2.68,-.31),(0,5.57,0)],[2.28,2.29,1.6],'skin')
  ball(a,(s*.4,3.26,-.77),(1.82,2.14,1.67),'skin')
  rod(e,[(0,-.3,0),(0,1.42,0),(0,4.52,0)],[1.55,2.12,1.58],'leather')
  for j in range(3):
   y=1.1+j*1.18
   rod(e,[(0,y-.48,0),(0,y+.51,0)],[2.27-.13*j,2.18-.13*j],'steel',12)
   rod(e,[(0,y+.39,0),(0,y+.65,0)],[2.24-.13*j,2.23-.13*j],'gold',12)
  ball(e,(0,5.13,0),(1.7,1.66,1.7),'leather')
  for j in range(4):ball(e,(s*.37,5.26,-1.14+j*.76),(1.68,1.28,.45),'steel_dark',8)
  if s<0:
   for j in range(3):
    ball(a,(s*j*.37,-.69+j*.75,0),(3.37-.25*j,1.8,3.41),'steel')
    box(a,(s*j*.37,.02+j*.78,-2.83),(5.15-j*.25,.27,.54),'gold',(0,0,-s*8))
  for j in range(10 if s>0 else 5):
   x=1.61+j*.68
   rod(b,[(s*x,-.5,0),(s*x,-.86,-1.91),(s*(x+.42),.06,-2.89),(s*(x+.85),1.95+.63*cos(j*2.7),-3.63)],[.73,1.13,.91,.05],'fur' if j%2 else 'eye')
  for j in range(3):
   ball(b,(s*(3.46-.31*j),2.56+j*2.36,-2.91),(1.28,1.23,.54),'steel')
   ring(b,s*(3.46-.31*j),2.56+j*2.36,-3.18,1.12,.15,'gold')
   box(b,(s*(3.46-.31*j),2.56+j*2.36,-3.49),(.55,.55,.18),'rune',(0,0,45))
  for j in range(4):
   box('root',(s*(.65+j*1.19),11.75,-2.65+.24*j),(1.32,5.55-j*.53,.67),'leather' if j%2 else 'steel_dark',(0,0,-s*6))
 box('root',(0,9.23,0),(10.05,1.76,6.6),'leather')
 box('root',(0,9.26,-3.51),(2.51,2.51,.64),'gold',(0,0,45))
 box('root',(0,9.26,-3.94),(1.7,1.7,.36),'gem',(0,0,45))
 face('skin','steel')
 for s in (-1,1):
  for j in range(4):
   x=s*(.39+.57*j)
   rod('head',[(x,-1.87,-2.37),(x*1.32,-.86,-2.89),(x*1.22,1.83,-3.53),(x*.82,3.86-j*.71,-4.24)],[.48,.82,.59,.04],'hair' if j%2 else 'hair_shadow')
  rod('head',[(0,-2.11,-3.05),(s*1.25,-2.02,-3.02),(s*2.23,-.76,-3.21)],[.33,.5,.13],'hair')
  for strand in range(2):
   rod('head',[(s*1.14+.26*sin(t*.99+strand*pi),1.74+t*.26,-3.97+.27*cos(t*.99+strand*pi)) for t in range(15)],.39,'hair' if strand else 'hair_shadow',6)
  for y in (2.31,4.55):rod('head',[(s*1.14,y,-3.97),(s*1.14,y+.6,-3.97)],.76,'gold')
 hammer(m,'hammer',(0,-7,0))
 return m

def winter():
 global m
 m=character(rig(.94,11))
 next(j for j in m.bones if j['name']=='weapon')['rotation']=[14,0,-19]
 # Broken ice diadem with a taller crest on the dead side and a branching fracture.
 for s in (-1,1):
  for j in range(4):
   x=s*(.5+j*.72);h=(4.68 if s<0 else 2.73)-j*.32
   rod('head',[(x,-5.7,-2.62+j*.33),(x*1.22,-6.86,-2.12+j*.38),(x*1.94,-6.34-h,-1+j*.41)],[.38,.54,.035],'rune' if s<0 and j%2 else 'steel',6)
  for j in range(6):
   x=s*(2.37+j*.57)
   rod('chest',[(x*.77,1,.6),(x,-.65,1.17),(x*1.44,-2.68+j*.52,1.98)],[.74,.61,.03],'steel' if s<0 else 'cloth_red')
   rod('cloak',[(s*j*.79,.04,1.2),(s*j*.94,7,2.6),(s*j*1.25,17,3.5),(s*j*1.43,23-j*.9,4.2)],[.59,.78,.85,.11],'cloth_red' if j%2 else 'cloth_dark')
  for j in range(3):
   rod('chest',[(s*3.67,.43+j*.34,-1.6),(s*2.03,1.7+j*.64,-2.62),(0,2.46+j*.88,-2.78)],.108,'steel',6)
  for j in range(4):
   x=s*(.83+j*1.03)
   rod('root',[(x*.58,9,-2.43),(x*.75,15,-3.02),(x,21.5-j*.6,-3.11)],[.075,.15,.035],'steel',6)
  for j in range(4):
   rod('head',[(s*2.54,-5.96,-1.13),(s*(2.84+j*.18),-3.7,-1.56+j*.36),(s*(3.34+j*.22),-.43,-1.91+j*.79),(s*(3.78+j*.4),5.24-j,-2.22+j*.96)],[.58,.44,.49,.02],'cloth_red' if j%2 else 'cloth_dark')
 rod('head',[(0,-5.76,-2.84),(.2,-4.56,-2.86),(-.27,-3.68,-2.79),(.03,-3.06,-2.93),(-.11,-2.54,-2.78)],[.115,.078,.062,.047,.01],'rune',6)
 rod('head',[(.2,-4.56,-2.86),(.52,-4.76,-2.82),(.85,-4.6,-2.79)],[.074,.039,.01],'rune',6)
 ball('head',(-1.32,-3.86,-2.84),(.21,.24,.08),'rune')
 box('chest',(0,4.3,-2.86),(1.56,1.56,.61),'steel',(0,0,45))
 box('chest',(0,4.3,-3.18),(1.03,1.03,.41),'rune',(0,0,45))
 return m

def regalia(w):
 b='chest'
 if group==3:
  # Concentric rows of faience tile beads with a winged solar pectoral.
  for j in range(5):
   for k in range(-7,8):
    a=k*.165
    x=(2.84+j*.55)*sin(a)*w
    y=-.34+(2.32+j*.63)*cos(a)
    box(b,(x,y,-2.77+.079*x*x),(.57+.11*j,.74,.38),('gold','gem','gold','steel_dark','gold')[j],(0,0,-a*57))
  ball(b,(0,3.98,-3.15),(1.04,1.1,.42),'gem')
  for j in range(-3,4):
   box('root',(j*.68,12.33,-3.17),(.67,7-abs(j)*.85,.56),'eye' if j%2 else 'fur',(0,0,-j*4))
  for s in (-1,1):
   for j in range(6):rod(b,[(s*.88,4.21,-3.11),(s*(1.74+.34*j),3.88,-3.17),(s*(1.88+j*.57),3.21-j*.17,-2.72)],[.24,.32,.05],'gold')
 elif group==2:
  # Overlapping collars, wide sleeves, silk sash and articulated armour lames.
  warrior=head in ('oni','tengu','tide','crow')
  for s,side in [(-1,'right'),(1,'left')]:
   rod(b,[(s*2,.03,-1.34),(s*1.72,1.91,-2.51),(-s*.34,5,-2.72),(-s*1.88,7,-2.48)],[.54,.66,.61,.41],'cloth_dark' if s<0 else 'fur')
   if warrior:
    for j in range(4):
     box(side+'_arm',(s*1.44*w,.44+j*.96,0),(2.72*w,1.27,5.61),'cloth_dark',(0,0,-s*16))
     box(side+'_arm',(s*1.44*w,.7+j*.96,-2.88),(2.78*w,.23,.26),'gold')
     box('root',(s*3.86*w,10.06+j*.98,0),(2.4*w,1.38,6.1),'steel_dark',(0,0,-s*11))
   else:
    loft(m,'silk sleeve',side+'_arm',[(0,3.6,4.51,0,0,0),(4,4,5.6,0,.83,0),(7,5.6,6.4,0,1.1,0),(9,4.91,7,0,1.98,0)],'cloth_red',sides=14,folds=6)
    for j in range(3):rod(side+'_arm',[(-2,8-j*.7,.3),(0,8.35-j*.7,-1.57),(2,8-j*.7,.3)],.16,'gold',6)
  box(b,(0,7.89,0),(8.33*w,2.77,5.78),'cloth_dark')
  for j in range(3):box(b,(0,7.33+.46*j,-2.97),(8.28*w,.19,.28),'gold')
  for s in (-1,1):ball(b,(s*.75,7.85,-3.1),(.89,.7,.5),'cloth_red')
 elif group==4:
  for j in range(5):
   rod(b,[(-3.92,.1,-1.86),(-3.35,1.44+j*.89,-2.75),(.73,3.38+j*.91,-2.98),(3.5,4.37+j*.72,-1.92)],.57,'cloth_red' if j!=4 else 'gold')
  ring(b,-3.65,1.41,-3.14,1.04,.26,'gold')
  ball(b,(-3.65,1.41,-3.12),(.85,.85,.39),'rune')
  if head in ('sparta','owl','bull','bronze','cyclops'):
   for j in range(-4,5):
    box('root',(j*1.05*w,11.42,-3.12+.071*j*j),(w,5.43-.34*abs(j),.51),'leather' if j%2 else 'steel_dark',(0,0,-j*3.3))
    ball('root',(j*1.13*w,13.43-abs(j)*.15,-3.41+.071*j*j),(.28,.28,.16),'gold',6)
 elif group==1:
  for j in range(3):
   box(b,(0,7.84+j*.51,-2.99),(8.32*w,.53,.27),'cloth_red' if j%2 else 'fur')
  for j in range(-4,5):
   box(b,(j*.81,8.36,-3.16),(.51,.51,.18),'gold_dark',(0,0,45))
  for s in (-1,1):
   for j in range(7):
    x=s*(1.75+j*.58)*w
    rod(b,[(x,-.15,.85),(x,-.54,-1.12),(x,-.1,-2.35),(x+s*.74,2.89-j*.24,-2.83)],[.44,.78,.72,.034],'fur' if j%2 else 'hair')
  if head in ('veil','wheat','sun'):
   for j in range(-5,6):
    box('head',(j*.54,-6.69+.051*j*j,-1.87),(1,3.82-.1*j*j,.76),'cloth_red',(0,0,j*7))
    ball('head',(j*.73,-8.43+.097*j*j,-1.87),(.35,.38,.35),'gold',8)
 else:
  for s in (-1,1):
   for j in range(3):
    rod(b,[(s*(4.73-j),.45,-1.41),(s*(2.84-j*.71),4,-2.88),(s*(.87-j*.57),6.36-j*.77,-2.37)],.22,'leather' if j!=1 else 'gold_dark')
  ball(b,(0,4.82,-2.65),(1.19,1.25,.42),'gold')
  ball(b,(0,4.82,-2.99),(.71,.81,.31),'rune')

def human():
 global m
 broad=head in ('oni','troll','bull','cyclops','bronze') or id=='perun'
 skirt=head in ('veil','moon','wheat','owl','sun','underworld','ghost','snakes') or back in ('halo','shroud','thread')
 w=1.37 if broad else .90 if skirt else 1.
 m=rig(w)
 skin={'oni':'cloth_red' if id!='fujin' else 'gem','mummy':'fur','troll':'hair','tree':'wood','bronze':'gold_dark','bull':'hair','undead':'mail','ghost':'cloth_dark','fish':'gem','kappa':'hair','lion':'hair','croc':'hair','jackal':'hair','falcon':'steel_dark','set':'hair','crow':'hair'}.get(head,'skin')
 metal='gold' if group in (3,4) else 'steel'
 b='chest'
 loft(m,'fitted ribs',b,[(0,7*w,4,0,0,0),(1.6,9*w,5.1,0,0,0),(4,8*w,5,0,0,0),(8.2,6*w,4.2,0,0,0),(11,7*w,4.5,0,0,0)],skin if broad else 'cloth_red',sides=20 if big else 10)
 ball(b,(0,0,0),(1.8,1.6,1.65),skin)
 if skirt or big:
  loft(m,'pleated hem','root',[(8,6.6*w,4.5,0,0,.01),(10,7.6*w,5.5,0,0,.03),(13,8*w,6.2,0,0,.04),(22 if skirt else 14.5,10*w,7.5,0,.45,.06)],'cloth_red',sides=32 if big else 16,folds=10,hem=.55)
 if back in ('cape','banner','scarf','shroud','fur','ravens') or chief:
  for i in range(-4,5):
   rod('cloak',[(i*.88,0,.32),(i,5,1.3),(i*1.28,13,1.8),(i*1.4,20-abs(i)*.78,2.7)],[.51,.7,.82,.69],'cloth_dark' if i%2 else 'cloth_red')
 if back in ('apron','tiger','scales'):
  box(b,(0,8,-2.8),(6,12,.55),'leather')
  for i in range(5):box(b,(0,i*1.9+3,-3.22),(5.5,.75,.32),metal if back=='scales' else 'gold_dark',(0,0,(-1)**i*12))
 box(b,(0,8.7,0),(7.7*w,1.7,5.32),'leather')
 box(b,(0,8.7,-2.9),(2,1.6,.6),'gold');box(b,(0,8.7,-3.27),(1,.87,.3),'gem',(0,0,45))
 for s,side in [(-1,'right'),(1,'left')]:
  a,e,l,k=[side+'_'+n for n in ('arm','elbow','leg','knee')]
  for bone,length,r,color in [(a,5.4,1.55*w,skin if broad else 'cloth_red'),(e,4.6,1.4*w,skin),(l,6.2,1.77*w,'cloth_dark'),(k,5.8,1.54*w,'leather')]:
   loft(m,bone,bone,[(-.5,r*1.5,r*1.6,0,0,0),(.5,r*2,r*2,0,0,0),(length*.5,r*1.92,r*2,0,0,0),(length,r*1.55,r*1.6,0,0,0)],color,sides=12 if big else 8)
  ball(e,(0,4.88,0),(1.2*w,1.47,1.36),skin)
  if big:
   for j in range(4):rod(e,[(s*.74,4.56,j*.58-.85),(s*.9,5.82,j*.57-.82),(s*.12,6.32,j*.51-.75)],[.33,.32,.18],skin,6)
  box(k,(0,6,-.64),(3.36*w,2,4.6),'hair_shadow' if head in ('bull','goat') else 'leather')
  for y in [1.3,3.8]:box(e,(0,y,0),(3*w,.68,3.04),metal)
  box(k,(0,1.12,-.15),(3.5*w,1.46,3.8),'steel_dark')
  if back in ('wings','ravens'):wing('chest',s,11 if big else 8,'fur' if head=='winged' else 'cloth_dark')
  ball(a,(0,.38,0),(2.18*w,1.73,2.57),'fur' if back=='fur' else metal)
  for j in range(3 if big else 1):
   box(a,(s*1.34*w,j*.82+.6,-.1),(1.52*w,.98,3.95),'gold_dark' if j==2 else 'steel_dark',(0,0,s*-14))
  if back in ('shield','oak','aegis') and s==1:
   ball(e,(.5,4,-2),(4.5,5,.88),'wood' if back=='oak' else 'steel_dark')
   ring(e,.5,4,-2.42,4.18,.36,'gold',1.1);ball(e,(.5,4,-2.92),(1.04,1.18,.83),metal)
  if back in ('thread','kelp','chain','scarf','bundle'):
   for j in range(3):
    rod(b,[(s*3,1,j*.48),(s*(6+j),5,3),(s*(6.5+j),12,2),(s*(8+j),17-j,5)],[.22,.42,.38,.04],['gold','gem','cloth_red'][j])
  if back in ('rocks','mushrooms'):
   for j in range(4):
    ball(b,(s*(2+j%2),j*2,2.6),(1.9,1.6,1.7),'steel_dark' if back=='rocks' else 'cloth_red')
 if back in ('quiver','sack','shell'):
  ball(b,(0,5,3.7),(4.8,5.7,2.5),'hair_shadow' if back=='shell' else 'leather')
  if back=='quiver':
   for j in range(4):rod(b,[(j,4,5),(j+1,-4,4)],.18,'wood')
 regalia(w)
 face(skin,metal)
 weapon()
 ornaments()
def face(skin,metal):
 b='head'
 bird=head in ('falcon','crow')
 animal=head in ('jackal','set','bull','goat','lion','croc','kappa') or bird
 loft(m,'brow and jaw',b,[(-6.9,3.8,3.6,0,0,0),(-6.25,5.8,5.2,0,0,0),(-4.5,6.1,5.5,0,0,0),(-3,5.85,5.3,0,0,0),(-1.3,5.1,4.7,0,0,0),(-.15,3.75,3.9,0,0,0)],skin,sides=20 if big else 12,power=3.45)
 if head in ('thunder','antler','storm','sun','tide','fox','patch','wind','wheat','moon','oni','tengu','hag','snakes','fang','goat','tree'):
  # Sweep the hair back from the temples, leaving the eyes and headgear clear.
  ball(b,(0,-5.95,.28),(3.36,1.96,3.10),'hair')
  mane=head in ('thunder','oni','tree','storm','antler','tengu')
  for s in (-1,1):
   for j in range(4):
    x=s*(.38+j*.70)
    rod(b,[(x,-5.24-abs(j-1)*.18,-2.61+j*.14),(x,-6.67,-2.08),(x*1.23,-7.42,.19),
     (x*1.48,-9.6+.44*j if mane else -5.2,2.77)],[.08,.72,.92,.09],'hair' if j%2 else 'hair_shadow')
   rod(b,[(s*2.35,-6.66,-.4),(s*2.87,-4.58,-1.34),(s*3,-2.37,-1.12),(s*3.43,.5 if mane else 3.55,-.51)],[.82,.82,.57,.04],'hair')
   if mane:
    for j in range(3):
     rod(b,[(s*1.8,-5.4+j*1.1,.4),(s*3.15,-4.9+j*1.56,1),(s*(4.41-j*.21),-6.5+j*2.68,2.53)],[.6,1.1,.06],'hair')
 if head=='cyclops':
  ball(b,(0,-3.9,-2.62),(1.6,1.29,.41),'eye');ball(b,(0,-3.9,-3),(.72,.78,.26),'gem')
 if animal:
  z=-7.45 if head=='croc' else -5.8
  rod(b,[(0,-3.45,-1.7),(0,-2.9,-3.6),(0,-2.28,z)],[1.75,1.2 if bird else 1.65,.06 if bird else 1.15],'gold' if bird or head=='kappa' else skin,14)
  if not bird:ball(b,(0,-2.42,z-.16),(1,.58,.61),'hair_shadow')
  if head=='croc':
   for s in [-1,1]:
    for j in range(6):rod(b,[(s*1.12,-2.37,-3-j*.73),(s*1.26,-1.2,-3-j*.73)],[.24,.03],'fur')
 elif head!='ghost':
  size=2.7 if head in ('troll','tengu','hag') else .7
  rod(b,[(0,-4,-2.35),(0,-2.86,-2.57-size*.6),(0,-2.55,-2.75-size)],[.26,.55,.44],skin)
  box(b,(0,-1.38,-2.39),(1.98,.22,.29),'hair_shadow')
 if head in ('steel','undead','sparta','winged','owl','bronze','smith','underworld'):
  ball(b,(0,-5.7,0),(3.48,2.1,3.3),metal)
  box(b,(0,-4.88,0),(6.9,.68,6.33),'gold_dark')
  if head in ('sparta','owl'):
   for j in range(13):
    t=j*pi/13
    rod(b,[(0,-6.8+1.6*cos(t),-2.6*cos(t)),(0,-7-3.1*sin(t),-3.7*cos(t)),(0,-7-4.8*sin(t),-4.76*cos(t))],[.47,.74,.37],'cloth_red')
  if head=='smith':box(b,(0,-5.56,-3.6),(4.5,1.12,.8),'gold')
 if head in ('hood','ghost','veil','underworld'):
  ball(b,(0,-4,1),(3.5,3.98,3.18),'cloth_dark')
  for s in (-1,1):rod(b,[(0,-6.85,-2.48),(s*3,-5,-2.21),(s*3.48,-1,-1.66),(s*3.77,3,-1.26)],[.92,.76,.98,.46],'cloth_red')
 for s in [-1,1]:
  if head!='cyclops':
   ball(b,(s*1.32,-3.7,-2.67),(.85,.44,.28),'rune' if head in ('ghost','tree','undead','bronze') else 'eye')
   if head not in ('ghost','undead'):ball(b,(s*1.23,-3.67,-2.93),(.27,.34,.11),'cloth_dark' if head!='patch' or s>0 else 'gold')
   rod(b,[(s*.46,-4.08,-2.9),(s*1.37,-4.41,-2.94),(s*2.39,-4.3,-2.36)],[.22,.31,.11],'hair_shadow')
  if head=='patch' and s<0:ball(b,(-1.3,-3.72,-3),(.97,.82,.39),'leather')
  if head in ('oni','troll','fang'):
   rod(b,[(s*1.32,-1,-2.05),(s*1.53,-1.7,-2.84),(s*1.62,-2.46,-3.05)],[.44,.32,.025],'fur')
  if head in ('bull','goat','oni','antler','tree'):
   rod(b,[(s*2,-5.5,0),(s*4.3,-6.4,.33),(s*5.25,-8.5,.9),(s*4.17,-10.16,1.2)],[1.04,.93,.58,.025],'wood' if head in ('tree','antler') else 'fur')
   if head in ('tree','antler'):
    for j in range(3):rod(b,[(s*4.4,-7-j*.46,.5),(s*(7-j*.33),-7-j,0),(s*(7.6-j*.9),-8.8-j,0)],[.45,.31,.05],'wood')
  if head in ('set','jackal','fox','lion'):
   rod(b,[(s*1.88,-5.47,0),(s*2.65,-7.76,.18),(s*2.96,-10.7 if head!='lion' else -8.1,.4)],[1.18,.85,.58 if head=='set' else .08],'hair')
  if head in ('sun','wind','storm','wheat','moon','patch','tide','underworld','owl'):
   for j in range(4):rod(b,[(s*j*.75,-5.98,-1.25),(s*j*.82,-7.02,-1.6),(s*j*.98,-9.6+j*.61,-1.8)],[.52,.47,.03],'gold')
  if head in ('mummy','falcon','jackal','croc','set'):
   for j in range(7):box(b,(s*3.32,-4.96+j*.93,.6),(1.48,1.24,5.42),'gold' if j%2 else 'steel_dark',(0,0,-s*5))
  if head not in ('bronze','mummy','croc','falcon','set','jackal','ghost'):
   for j in range(6 if big else 3):
    x=s*(.45+j*.5);length=8 if head in ('veil','sun','moon','hag','wind','lion','tide','wheat','winged') else 1.36
    strand=[(x,-6.2,0),(x,-5.47,2.17),(x*1.24,-1.65,2.23),(x*1.35+.51*sin(j),length-j*.23,2.8)]
    if head=='snakes':
     strand=[(x,-5,0),(x*1.91,-8,1),(s*(4+j*.44),-6+j*.91,0),(s*(3.46+j*.43),-6+j,-3.21)]
     ball(b,strand[-1],(.54,.51,.84),'gem')
    rod(b,strand,[.81,.94,.71,.37 if head=='snakes' else .04],'hair' if j%2 else 'hair_shadow')
  if head in ('smith','tide','storm','patch','tree','antler','fish','goat','wind','underworld'):
   for j in range(5 if big else 3):
    x=s*(.28+j*.48)
    rod(b,[(x,-1.23,-2),(x*1.15,.42,-2.6),(x*.95,2,-3.08),(x*.82,5.5-j*.75,-3.53)],[.55,.65,.51,.045],'hair' if j%2 else 'hair_shadow')
  if head=='winged':
   for j in range(4):rod(b,[(s*2.8,-5.5,0),(s*(4.4+j*.48),-8+j*.9,1.88)],[.72,.05],'fur')
 if head=='kappa':ball(b,(0,-6.65,0),(3.3,.8,3.31),'gold');ball(b,(0,-7.1,0),(2.62,.45,2.62),'gem')
 if head in ('troll','hag','tengu'):ball(b,(0,-2.41,-5.5),(.86,.95,.97),skin)

def weapon():
 b='weapon'
 if gear in ('claw','fist'):
  for s in ('right_elbow','left_elbow'):
   for j in range(3):rod(s,[(j-.9,5,-.88),(j-.9,6.8,-1.6),(j-.9,7.5,-2.45)],[.29,.19,.012],'steel')
  return
 if gear=='bolt':
  rod(b,[(0,6,0),(-1,1,0),(1.5,1,0),(-1,-6,0),(2,-6,0),(0,-14,0)],[.03,.82,.74,.86,.92,.05],'rune');return
 if gear=='bow':
  rod(b,[(0,-9,4),(0,-5,0),(0,0,-.7),(0,6,0),(0,9,4)],[.18,.44,.38,.43,.18],'wood')
  rod(b,[(0,-9,4),(0,9,4)],.064,'fur');return
 if gear=='fan':
  for j in range(-5,6):
   a=j*.205
   rod(b,[(0,1,0),(sin(a)*4,-cos(a)*4,0),(sin(a)*8,-cos(a)*8,0)],[.12,.53,.88],'gold' if j%2 else 'cloth_red')
  return
 if gear=='flute':
  for j in range(6):rod(b,[(j*.54,1,0),(j*.54,-5+j*.5,0)],.31,'gold_dark')
  return
 short=gear in ('knife','sword','dagger','blade','sickle','khopesh')
 end=-2 if short else -7 if gear in ('axe','hammer','mallet','spindle','spoon','mirror') else -13
 rod(b,[(0,1.7 if short else 6,0),(0,end,0)],.38 if gear!='club' else .93,'wood')
 for y in [1.32,-1.32,end+.04]:ball(b,(0,y,0),(.57,.4,.57),'gold')
 if short:
  box(b,(0,-2,0),(3.7,.67,1),'gold')
  l=6 if gear in ('dagger','knife') else 12
  bend=3.5 if gear in ('sickle','khopesh') else .9 if gear=='blade' else 0
  rod(b,[(0,-2,0),(0,-4,0),(bend,-l*.76,0),(0,-l,0)],[.6,.98,.89,.02],'steel',10)
 elif gear=='trident':
  ball(b,(0,end,0),(.9,1.4,.75),'gem')
  rod(b,[(0,end,0),(0,end-4.9,0),(0,end-6.2,0),(0,end-8.42,0)],[.45,.31,.89,.02],'gold')
  for s in (-1,1):
   rod(b,[(0,end+1,0),(s*2.43,end-.66,0),(s*2.68,end-3.74,0),(s*2.26,end-4.2,0),(s*2.84,end-6.69,0)],[.46,.38,.28,.61,.02],'gold')
   rod(b,[(0,end+2,0),(s*1.64,end+.43,0),(s*2.14,end-1.11,0)],[.29,.34,.05],'gem')
 elif gear in ('bident','spear','reed','root'):
  for j in {'bident':[-1,1],'root':[-1,0,1]}.get(gear,[0]):
   rod(b,[(0,end+1,0),(j*1.67,end-.2,0),(j*1.6,end-2.1,0),(j*1.52,end-4+abs(j),0)],[.48,.46,.74,.02],'gold' if group==4 else 'steel')
 elif gear=='axe':
  for s in [-1,1]:
   rod(b,[(0,end,0),(s*1.86,end,0),(s*3.08,end,0)],[.58,1.63,2.27],'steel',12)
 elif gear in ('hammer','mallet'):box(b,(0,end,0),(5,3,3.52),'steel_dark');box(b,(0,end,0),(1.7,3.28,3.72),'gold_dark')
 elif gear=='club':
  rod(b,[(0,-3,0),(0,-10,0),(0,-12,0)],[1,2.22,1.73],'wood')
  for j in range(7):ball(b,(sin(j*3)*1.5,-5-j,cos(j*3)*1.5),(.7,.74,.64),'steel_dark')
 elif gear=='crook':rod(b,[(0,-13,0),(0,-16,0),(2.6,-16,0),(3,-14,0)],.55,'gold')
 elif gear=='chain':
  for j in range(12):ring(b,sin(j*.4),-12+j,0,.49,.14,'steel',1.45)
 else:
  ring(b,0,end,0,1.82,.31,'gold');ball(b,(0,end,0),(1.5,1.64,.57),'rune' if gear!='spoon' else 'wood')

def ornaments():
 b='chest'
 if back=='crescent':
  rod(b,[(8.4*sin(j*.148),-3+8.4*cos(j*.148),4) for j in range(-14,15)],[.04+1.15*(1-abs(j)/14) for j in range(-14,15)],'rune')
 if back in ('halo','drums'):
  r=7.6 if chief or back=='drums' else 5.8
  ring(b,0,-3,4,r,.34,'gold')
  for j in range(12):
   t=2*pi*j/12;x,y=r*sin(t),-3+r*cos(t)
   if back=='drums' and j%2==0:
    ball(b,(x,y,4),(1.82,1.82,1.23),'cloth_red');ring(b,x,y,3.1,1.57,.29,'gold')
   else:rod(b,[(x,y,4),(x*1.38,-3+(y+3)*1.38,4)],[.54,.02],'rune' if back=='crescent' else 'gold')
 if head=='troll':
  for s in ['right_elbow','left_elbow']:ball(s,(0,4,.1),(2.51,3.25,2.52),'hair')
 if head=='tree':
  for j in range(5):ball('head',(sin(j*1.33)*2.3,-6+j*.23,cos(j*1.33)*2.3),(1.6,1.7,1.5),'hair')
def beast():
 m.bone('root')
 b='root'
 if id in ('northern_raven','sacred_owl','temple_ibis'):
  owl=id=='sacred_owl';ibis=id=='temple_ibis'
  m.bone('head',b,(0,7,-4))
  ball(b,(0,13,0),(5,6,6),'fur' if ibis else 'hair',12)
  ball('head',(0,0,0),(5.2 if owl else 3.8,4.8,4.3),'hair')
  rod('head',[(0,1,-2),(0,1,-5),(0,3,-12 if ibis else -7)],[1.8,1.35,.04],'gold_dark')
  for s in [-1,1]:
   if owl:ring('head',s*2,-.4,-3.82,1.84,.5,'fur')
   ball('head',(s*1.95,-.47,-3.86),(.77,.87,.61),'gold')
   wing(b,s,11,'hair');rod(b,[(s*2,16,0),(s*2,23,.4),(s*2,23,-3)],.43,'gold_dark')
  for j in range(5):rod(b,[(0,14,3),(j-2,16,7),((j-2)*2,19,12)],[2,1.42,.09],'hair_shadow')
 elif id in ('nile_crocodile','runic_wolf','sphinx_guardian'):
  croc=id=='nile_crocodile';wolf=id=='runic_wolf'
  color='gem' if croc else 'steel_dark' if wolf else 'gold_dark'
  ball(b,(0,13,0),(6,5.9,13),color,18)
  m.bone('head',b,(0,10 if croc else 7,-10))
  ball('head',(0,0,-1),(5,4.5,5),color,16)
  if croc or wolf:
   box('head',(0,1.41,-6 if wolf else -8),(6,3,7 if wolf else 13),color)
   box('head',(0,3.54,-6 if wolf else -8),(5.8,1.27,6.6 if wolf else 12),'fur')
  else:
   ball('head',(0,0,-3.44),(4.38,4.87,3.63),'skin')
   box('head',(0,.52,-6.67),(1,1.7,1.7),'skin')
   box('head',(0,-3,0),(11,1.1,13),'gold')
  for s in [-1,1]:
   ball('head',(s*2.15,-.65,-4.98 if wolf or croc else -6.73),(.73,.55,.44),'rune')
   if wolf:
    ball('head',(0,1,-9.6),(2.77,1.56,1.05),'cloth_dark')
    for j in range(5):
     rod('head',[(s*3.25,-2+j,0),(s*5.31,j-1,-1),(s*(6.34-j*.36),j+.48,1)],[1.24,1.44,.08],'steel' if j%2 else 'steel_dark')
   if croc:
    ball('head',(s*1.73,.11,-13),(.74,.58,.68),'steel_dark')
    for j in range(10):rod(b,[(s*2,9,j*2.52-9),(s*2,5.94+abs(j-4)*.43,j*2.52-7)],[1.21,.06],'hair_shadow')
   if wolf:rod('head',[(s*3,-2,0),(s*4,-8,0)],[1.93,.12],'steel')
   if not wolf and not croc:
    wing(b,s,14,'gold')
    for j in range(9):box('head',(s*4.74,j-3,0),(2,1.23,9),'gold' if j%2 else 'gem')
   else:
    for j in range(6):rod('head',[(s*2.7,2.4,-4-j*(2 if croc else 1)),(s*2.75,4.1,-4-j*(2 if croc else 1))],[.47,.02],'eye')
   for k in [-1,1]:
    limb=('left' if s*k>0 else 'right')+('_arm' if k<0 else '_leg')
    m.bone(limb,b,(s*4.33,13,k*8))
    rod(limb,[(0,0,0),(s*1.6,4,k*1.9),(s,9,-.6)],[2.5,2.12,1.57],color)
    ball(limb,(s,9.3,-1),(2.2,1.65,3),color)
  m.bone('tail',b,(0,13,10))
  rod('tail',[(0,0,0),(0,2,7),(4,5,14),(7,3,20)],[4.3,3.3,1.6,.09],color)
  for j in range(8):box(b,(0,7.36+abs(4-j)*.46,j*2.7-9),(4.9,1.4,1.06),'rune' if wolf else 'gold_dark')
 elif id in ('solar_scarab','scarab_cluster'):
  for x,y,z,r in ([(0,14,0,1)] if big else [(-6,18,0,.49),(6,18,1,.47),(0,18,-9,.45),(0,18,9,.44)]):
   ball(b,(x,y,z),(8*r,6*r,10*r),'steel_dark')
   for s in [-1,1]:
    ball(b,(x+s*3.59*r,y-3*r,z),(4.5*r,4*r,9.7*r),'gem')
    for j in [-1,0,1]:
     name=('right' if s<0 else 'left')+'_leg_'+str(j)+'_'+str(z)
     m.bone(name,b,(x+s*5*r,y,z+j*5*r))
     rod(name,[(0,0,0),(s*5*r,-2*r,j*3*r),(s*8*r,24-y,j*5*r)],[1.1*r,.87*r,.04],'gold')
    rod(b,[(x+s*4*r,y,z-8*r),(x+s*3*r,y+1,z-14*r),(x+s*r,y,z-15*r)],[r,r,.1],'gold_dark')
   if big:ball(b,(0,4,-3),(4,4,4),'gold');ring(b,0,4,-3,4.6,.48,'gold')
 elif id=='karakasa_obake':
  loft(m,'paper canopy',b,[(-3,.7,.7,0,0,0),(1,13,13,0,0,.04),(9,20,20,0,0,.06)],'cloth_red',sides=24,folds=12,hem=.7)
  for j in range(12):rod(b,[(0,-3,0),(6.8*sin(j*pi/6),1,6.8*cos(j*pi/6)),(10.2*sin(j*pi/6),9,10.2*cos(j*pi/6))],.15,'wood')
  ball(b,(0,4.8,-8),(3,3,1.42),'eye');ball(b,(0,5,-9.41),(1.2,1.8,.4),'cloth_dark')
  rod(b,[(0,9,-6),(0,14,-9),(2,16,-12),(4,14,-12)],[1.63,1.68,1.4,.15],'cloth_red')
  m.bone('left_leg',b,(0,8,0));rod('left_leg',[(0,0,0),(0,14,0)],1.26,'wood');box('left_leg',(0,14,-1),(4,2,6),'leather')
 elif id in ('nameless','echo_sentry'):
  m.bone('chest',b,(0,6,0));m.bone('head','chest',(0,-7,0))
  ring('chest',0,0,0,4,.65,'steel_dark');ball('chest',(0,0,0),(2.63,3.17,2.6),'rune',20)
  for s in [-1,1]:
   arm=('left' if s>0 else 'right')+'_arm';m.bone(arm,'chest',(s*6,0,0))
   for j in range(5):box(arm,(s*sin(j*.7)*2,2.55*j,0),(2.7-j*.23,2,2.3),'steel_dark',(0,0,s*(j-2)*7))
   for j in range(4):rod(arm,[(s*.55,11,j*.65-1),(s,13,j*.68-1),(0,14.55,j*.75-1)],[.36,.3,.03],'gold')
   ball('head',(s*1.18,0,0),(1.23,2.81,2.2),'gold_dark')
   ball('head',(s*1.1,-.38,-2.14),(.76,.38,.26),'rune')
  for j in range(12 if big else 6):
   t=j*pi/(6 if big else 3);rod(b,[(4*sin(t),10,4*cos(t)),(6*sin(t),15,6*cos(t)),(8*sin(t),23-j%3,8*cos(t))],[1,1.48,.08],'cloth_dark' if j%2 else 'steel_dark')
  if big:
   m.bone('halo','chest',(0,-2,4));ring('halo',0,0,0,12,.41,'gold_dark')
   for i in range(5):
    x=12*sin(2*pi*i/5);y=-12*cos(2*pi*i/5)
    ring('halo',x,y,0,2,.36,'gold');box('halo',(x,y,0),(2.23,2.23,1),['rune','gem','cloth_red','gold','steel'][i],(0,0,45))
 elif id=='rune_leech':
  for j in range(10):
   m.bone('tail'+str(j),b,(sin(j*.8)*3,5+j*1.65,j*1.1-5))
   ball('tail'+str(j),(0,0,0),(3.4-j*.22,2.12,3),'steel_dark' if j%2 else 'gem')
  ring(b,0,5,-7.4,2.76,.71,'rune')
 elif id in ('hitodama','kodama'):
  spirit=id=='hitodama';m.bone('head',b,(0,9,0))
  ball('head',(0,0,0),(6.68,7,6),'rune' if spirit else 'fur',14)
  for s in (-1,1):
   ball('head',(s*2.54,0,-5.64),(1.11,1.6 if s==1 else 1.24,.64),'cloth_dark')
   if not spirit:rod(b,[(s*1.6,14,0),(s*2,23,0)],1.2,'wood')
  if spirit:
   for j in range(3):rod(b,[(0,10,0),(j*3-3,14,2),(-2,17,5),(j*2,17,11)],[2.27,2,1,.035],'gem')
  else:ball(b,(0,17,0),(4,4,3),'wood');rod('head',[(0,-5,0),(2,-9,0),(5,-9,0)],[.54,1.72,.1],'gem')
 else:raise ValueError(id)

def export(row):
 key=row[0];model=sculpt(row);count=0
 dest=ASSET/'models';dest.mkdir(parents=True,exist_ok=True)
 with open(dest/(key+'.mesh'),'wb') as file:
  file.write(b'EP01'+struct.pack('>H',len(model.bones)))
  for bone in model.bones:
   for s in [bone['name'],bone.get('parent','')]:file.write(struct.pack('>H',len(s))+s.encode('ascii'))
   file.write(struct.pack('>6f',*bone['pivot'],*bone['rotation']))
   obj=model.meshes.get(bone['name'],{'faces':[]});fs=obj['faces'];file.write(struct.pack('>i',len(fs)))
   if not fs:continue
   coords=np.array(obj['vertices'])[[f['indices'] for f in fs]]
   uv=np.array([f['uv'] for f in fs])
   assert np.isfinite(coords).all() and np.abs(coords).max()<63
   data=np.concatenate([coords*512,uv*32],axis=2).round().astype('>i2')
   file.write(data.tobytes());count+=len(fs)
 # A hand-selected palette per character. Preserve material-specific grain at a fixed texel density.
 palette=COLORS.copy()
 if key in STYLE:palette[7],palette[1]=['#'+c for c in STYLE[key][-2:]]
 if key in STYLE:
  palette[2]='#'+''.join('%02x'%int(.62*n) for n in bytes.fromhex(STYLE[key][-1]))
 if key=='hel':palette[0]='#ddb7a8';palette[3]='#91bbcf';palette[7]='#37426a';palette[11]='#79f7ff';palette[8]='#253246';palette[12]='#ebe2cd'
 if key in ('nile_crocodile','kappa_elder','kappa_scout'):palette[13]='#587557'
 if key in ('northern_raven','karasu_tengu'):palette[1]='#252639'
 if key=='sacred_owl':palette[1]='#bc9865'
 if key=='nile_crocodile':palette[2]='#2e4933';palette[14]='#6b8040'
 if key=='runic_wolf':palette[4]='#34475f'
 if key=='nameless':palette[4]='#302b48';palette[11]='#89f3ed'
 if key=='yuki_onna':palette[0]='#c2dfeb'
 rng=np.random.default_rng(zlib.crc32(key.encode()))
 y,x=np.mgrid[:128,:128];pix=np.zeros((512,512,3),dtype='uint8')
 for j,col in enumerate(palette):
  grain=rng.normal(0,2,(128,128))+3*np.cos(.09*x+.027*y)
  if j in [3,4,5,14]:grain+=10*np.cos(x*.072+y*.062)+14*np.exp(-((x+y-117)*.15)**2)
  if j in [1,2,9,15]:grain+=6*np.sin(x*.48+np.cos(y*.11)*1.6)+3*np.sin(x*1.45)
  if j in [7,8]:grain+=((x+y)%3-1)*3+((x-y)%4-2)*1.5
  if j==10:grain+=np.where((x+3*(y//5%2))%7<2,-17,2)
  rgb=np.array(list(bytes.fromhex(col[1:])))
  pix[j//4*128:j//4*128+128,j%4*128:j%4*128+128]=np.clip(rgb+grain[:,:,None],0,255)
 dest=ASSET/'textures/entity';dest.mkdir(parents=True,exist_ok=True)
 atlas=Image.fromarray(pix)
 if key=='hel':
  # Fine metallic flecks and cloth texture, preserving the original UV layout.
  detail=rng.normal(0,2.8,(1024,1024,1))
  atlas=Image.fromarray(np.clip(np.array(atlas.resize((1024,1024)))+detail,0,255).astype('uint8'))
 atlas.save(dest/(key+'.png'))
 print(key,count,flush=True)
if __name__=='__main__':
 for row in roster():
  if len(sys.argv)==1 or row[0] in sys.argv[1:]:export(row)
