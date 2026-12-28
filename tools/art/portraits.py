"""Paint directly in the UV space of the heads. The little illuminated
marks are temporary, the shadows of hair and coronets stay put. Left/right
below refer to the audience. All coordinate ranges include their ends.
"""
from PIL import Image,ImageDraw
from .pigments import color

# Hair and armour can overlap the outer two columns and the top four
# rows. The last three rows tend to be seen from below at melee distance.
def loki(f):
    f.dash(1,4,6,3,'b')
    f.dash(3,3,5,3,'h')
    f.dash(9,5,13,6,'b')
    f.eye(2,7,'wGgD',wing=-1)
    f.eye(9,8,'DGGw',narrow=True)
    f.dash(1,9,3,9,'r')
    f.dot(4,10,'r')
    f.dot(6,10,'r')
    f.dash(4,11,6,12,'m')
    f.dash(6,12,10,12,'m')
    f.dash(4,11,5,11,'m')
    f.dash(6,12,8,12,'w')
    f.dot(10,11,'m')
    f.dash(3,11,4,11,'m')
    if f.lit:
        f.dash(2,10,4,10,'+')
        f.dash(5,11,9,11,'w')

def valkyrie_trial(f):
    # The two lines of blue paint echo her wings.
    for s in (-1,1):
        f.dash(1,4,6,5,'b',s)
        f.dash(2,4,4,4,'h',s)
        f.eye(2,7,'wgDD',wing=-1,side=s)
        f.dash(1,11,4,9,'T',s)
        f.dash(2,12,4,10,'B',s)
    f.dash(6,12,9,12,'m')
    f.dot(8,13,'r')

def hel(f):
    # Her other half is a separate bone plate.
    f.dash(9,5,13,4,'b')
    f.eye(9,7,'DGgw',wing=1)
    f.dash(11,9,11,12,'B')
    f.dot(11,10,'g')
    f.dash(9,12,10,12,'m')
    f.dash(8,13,9,13,'r')

def tyr(f):
    for s in (-1,1):
        f.dash(1,4,6,6,'b',s)
        f.eye(2,7,'wGDD',narrow=True,side=s)
        f.dash(2,9,5,9,'2',s)
    f.dash(4,11,10,11,'m')
    f.dash(12,4,10,11,'m')
    f.dash(13,4,11,11,'r')
    f.dash(10,11,9,13,'m')

def mokosh(f):
    # Plucked eyebrows and a red counted-thread step below each cheek.
    for s in (-1,1):
        f.dash(1,5,3,4,'b',s)
        f.dash(3,4,6,4,'h',s)
        f.eye(2,7,'wwDG',side=s)
        f.dash(2,9,3,10,'r',s)
        f.dash(3,10,4,9,'R',s)
        f.dot(3,11,'R',s)
    f.dash(6,12,9,12,'m')
    f.dash(7,13,8,13,'r')
    if not f.lit:f.dot(5,12,'r')

def dazhbog(f):
    # White gold brows and two groups of three sunbeams.
    for s in (-1,1):
        f.dash(1,5,6,6,'b',s)
        f.dash(2,4,6,5,'h',s)
        f.eye(2,7,'wgDG',side=s)
        f.dash(1,10,3,9,'r',s)
        f.dash(2,12,4,10,'r',s)
        f.dot(5,10,'+',s)
        f.dash(3,11,4,10,'+',s)
    f.dash(6,12,10,12,'m')
    f.dot(5,11,'m')
    f.dash(6,13,9,13,'3')

def poludnitsa(f):
    # Dry tear tracks. No whites in the eyes even at rest.
    for s in (-1,1):
        f.dash(1,5,5,4,'b',s)
        f.eye(2,7,'bggb',side=s)
        f.dash(1,9,5,9,'m',s)
        f.dash(4,10,4,12,'r',s)
        f.dot(4,10,'+',s)
    if f.lit:
        f.dash(6,11,9,11,'D')
        f.dash(6,12,9,12,'m')
        f.dash(7,13,8,13,'r')
    else:
        f.dash(6,12,9,12,'m')
        f.dot(10,13,'m')

def tsukuyomi(f):
    # One dark crescent, with the opposite eye painted like a mirror.
    f.dash(1,4,6,5,'b')
    f.dash(9,5,13,4,'b')
    f.eye(2,7,'wGgD',wing=-1)
    f.eye(9,7,'DGgw',wing=1,narrow=True)
    f.dash(2,10,3,11,'V')
    f.dash(3,11,5,11,'V')
    f.dash(2,9,2,10,'V')
    f.dot(4,10,'G')
    f.dash(6,12,9,12,'m')
    f.dot(10,12,'3')

def susanoo(f):
    for s in (-1,1):
        f.dash(1,4,6,6,'b',s)
        f.dash(1,5,6,6,'b',s)
        f.eye(2,7,'wgDG',wing=-1,side=s)
        f.dash(2,9,5,10,'2',s)
    f.dash(13,3,10,12,'r')
    f.dash(14,3,11,12,'5')
    f.dash(2,11,6,10,'b')
    f.dash(9,10,13,11,'b')
    f.dash(5,11,10,11,'m')
    if f.lit:
        f.dash(6,11,8,11,'w')
        f.dash(5,12,10,12,'m')

def amaterasu(f):
    f.dash(7,3,8,3,'R')
    f.dash(7,4,8,4,'+')
    for s in (-1,1):
        f.dash(3,4,5,4,'b',s)
        f.dash(1,6,6,6,'r',s)
        f.eye(2,7,'wgDg',wing=-1,side=s)
        f.dash(1,10,4,9,'R',s)
        f.dash(2,11,4,10,'r',s)
        f.dot(4,11,'+',s)
    f.dash(6,12,9,12,'m')
    f.dash(7,13,8,13,'R')

def yuki_onna(f):
    for s in (-1,1):
        f.dash(2,5,6,4,'b',s)
        f.eye(2,7,'wBgD',side=s)
        f.dash(4,9,4,11,'T',s)
        f.dot(4,10,'G',s)
        f.dot(5,9,'B',s)
    f.dash(6,12,9,12,'V')
    f.dash(7,13,8,13,'B')

def athena(f):
    for s in (-1,1):
        f.dash(1,4,6,6,'b',s)
        f.eye(2,7,'wgDD',wing=-1,side=s)
        f.dash(2,9,5,10,'2',s)
        f.dash(2,10,3,12,'B',s)
        f.dash(3,12,4,11,'T',s)
    f.dash(5,12,10,12,'m')
    f.dash(6,13,8,13,'3')

def harpy(f):
    for s in (-1,1):
        f.dash(1,4,7,6,'b',s)
        f.dash(1,5,7,7,'m',s)
        f.eye(2,7,'ggDg',wing=-1,side=s)
        f.dash(1,9,4,9,'m',s)
        f.dash(2,10,3,11,'R',s)
        f.dash(3,10,5,11,'R',s)
    f.dash(5,12,10,12,'m')
    if f.lit:
        f.dash(4,13,11,13,'D')
        f.dash(5,14,10,14,'r')
        f.dash(5,12,10,12,'w')
    else:f.dash(7,13,9,13,'r')

def satyr(f):
    f.dash(1,4,5,5,'b')
    f.dash(10,4,13,3,'b')
    f.eye(2,7,'ggDw',narrow=True)
    f.eye(10,7,'wDgg',wing=1)
    f.dash(4,11,10,12,'m')
    f.dash(6,12,10,12,'m')
    f.dash(10,12,12,10,'m')
    f.dash(6,12,9,12,'w')
    for i in [1,3,5,9,11,13]:
        f.dot(i,9+i%3,'2')

CAST={f.__name__:f for f in (loki,valkyrie_trial,hel,tyr,mokosh,dazhbog,poludnitsa,
      tsukuyomi,susanoo,amaterasu,yuki_onna,athena,harpy,satyr)}

class Miniature:
    """One canvas per expression, authored on the same sixteen pixel grid."""
    def __init__(self,key,skin,hair,eyes,action):
        self.lit=action=='intent'
        self.closed=action=='rest'
        self.key=key
        self.inks={str(i):color(skin,i) for i in range(7)}
        self.inks.update({key:color(pigment,value) for key,pigment,value in (
            ('r','coral',3),('R','scarlet',4),('b',hair,1),('h',hair,3),('m','wine',1),
            ('D','ink',0),('g',eyes,4),('G',eyes,6),('w','bone',6),('+','sun',5),
            ('T','ice',4),('B','ocean',2),('V','indigo',3))})
        if self.lit:
            self.inks['g']=color(eyes,5)
            self.inks['D']=color(eyes,1)

    def xy(self,x,y,side):return (x if side<0 else 15-x,y)
    def dot(self,x,y,c,side=-1):self.d.point(self.xy(x,y,side),self.inks[c])
    def dash(self,x,y,u,v,c,side=-1):
        self.d.line([self.xy(x,y,side),self.xy(u,v,side)],self.inks[c])
    def eye(self,x,y,pixels,wing=0,narrow=False,side=-1):
        end=x+len(pixels)-1
        self.dash(x,y+2,end,y+2,'3',side)
        if self.closed:
            self.dot(x,y,'b',side)
            self.dash(x,y+1,end,y+1,'D',side)
            if self.key in ('satyr','loki','mokosh'):self.dot(end,y,'b',side)
            return
        self.dash(x,y-1,end,y-1,'D',side)
        if wing:
            tip=x-1 if wing<0 else end+1
            self.dot(tip,y-1,'D',side)
            self.dot(tip,y-2,'b',side)
        for j,c in enumerate(pixels):
            self.dot(x+j,y,c,side)
            self.dot(x+j,y+1,'2' if narrow and not self.lit else 'g' if c=='G' else c,side)
        if self.lit:
            j=2 if x<7 else 1
            self.dot(x+j,y,'g',side)
            self.dot(x+j,y+1,'G',side)
        if self.key in ('loki','mokosh','amaterasu') and not narrow:
            self.dot(end if x<7 else x,y+1,'3',side)

    def __call__(self,im,side):
        # The top, bottom and side light belongs to the silhouette. No
        # randomly placed blemishes or accidental second mouths on faces.
        mini=Image.new('RGB',(16,16),self.inks['4'])
        self.d=ImageDraw.Draw(mini)
        for s in (-1,1):
            self.dash(0,0,0,15,'2',s)
            self.dash(1,1,1,14,'3',s)
            self.dash(2,12,2,14,'3',s)
            self.dash(2,10,5,10,'5',s)
            self.dash(2,5,5,5,'5',s)
        for j in range(4):self.dash(0,j,15,j,'2223'[j])
        self.dash(0,15,15,15,'2')
        self.dash(0,14,15,14,'3')
        self.dash(6,14,9,14,'4')
        self.dash(6,9,7,9,'5')
        self.dash(7,10,8,10,'3')
        CAST[self.key](self)
        del self.d
        im.paste(mini if im.size==(16,16) else mini.resize(im.size,Image.Resampling.NEAREST))

def assemble(m,b,center,size,skin,hair,eyes):
    # Three fronts use the same corner positions and separate islands
    # inside the existing atlas. Exactly one is visible for any pose.
    m.box(b,center,size,skin,style='flat',skip='front')
    for action in ('awake','intent','rest'):
        k=m.bone('face_'+action,center,b)
        m.box(k,center,size,skin,style='flat',skip='right left top base back',
              painted=Miniature(m.id,skin,hair,eyes,action),pixels=(16,16))
    w,h,d=size
    x,y,z=center
    # Keep dawn, dusk and interior light on the skin. A single bright
    # texel inside each iris can catch the light during a cast.
    for s in (-1,1):
        if m.id=='hel' and s<0:continue
        pos=4 if s<0 else 10 if m.id in ('tsukuyomi','loki','hel') else 11
        row=9 if m.id=='loki' and s>0 else 8
        m.box('face_intent',(x+(pos-7.5)*w/16,y-(row-7.5)*h/16,z+d*.5+.027),
              (w*.064,h*.064,.029),'sun' if eyes=='sun' else ('spirit' if eyes=='spirit' else
               'jade' if eyes in ('jade','pine','leaf') else 'storm'),style='flat',v=2,
               skip='right left top base back',pixels=(1,1))
    features(m,b,center,size)

def features(m,b,center,size):
    x,y,z=center
    w,h,d=size
    def box(a,k,depth,width,height,length,mat,tilt=0,**styles):
        m.box(b,(x+a,y+k,z+d/2+depth),(width,height,length),mat,(0,0,tilt),**styles)
    if m.id=='dazhbog':
        # The lower jaw is outlined in short, turned-up golden whiskers.
        for s in (-1,1):
            box(s*1.53,-1.92,.47,3.54,.87,1.34,'flax',-s*14,v=1,style='hair',bottom=.87)
            box(s*3.47,-2.14,.11,1.71,.89,1.36,'flax',s*32,style='hair',top=.72)
            box(s*3.96,-1.06,.08,1.27,2.52,1.06,'flax',-s*26,style='hair',top=.18)
            box(s*2.39,.87,.17,3.59,.61,.68,'flax',s*11,style='hair',v=1)
        box(0,-.69,.13,1.47,1.61,1.33,'fair',top=.61,v=1,style='flat')
        box(0,-4.59,.06,3.13,1.51,1.94,'flax',style='hair',bottom=.21,v=1)
    if m.id=='harpy':
        # The bronze paint follows the turn of the feathers.
        for s in (-1,1):
            box(s*3.71,-1.83,.23,2.13,.53,.74,'bronze',s*32,style='polish')
            box(s*4.29,-3.01,.26,1.44,.52,.79,'gilt',s*32)
    if m.id=='satyr':
        box(0,-.87,.52,2.87,1.48,1.86,'hide',bottom=(.67,.82),style='flat')
        box(-.56,-.64,1.47,1.24,.43,.21,'skin',style='flat',v=1)
    if m.id=='susanoo':
        for s in (-1,1):
            box(s*1.72,-1.81,.33,3.74,.81,1.19,'ink',-s*21,style='hair')
            box(s*2.73,1.06,.32,4.14,.77,1.08,'ink',s*18,style='hair')
    if m.id=='athena':
        # Keep the nasal clear of both eyes. Two bright cheek hinges extend
        # the helmet down either side of the open face.
        box(0,1.76,.47,1.04,3.31,1.34,'bronze',bottom=.61,v=1,style='polish')
        for s in (-1,1):
            box(s*4.47,-2.11,-.27,1.44,4.19,1.33,'gilt',-s*17,bottom=.39)
            box(s*4.73,-.76,.32,1.27,1.27,.83,'ocean',45,v=1)
    if m.id=='valkyrie_trial':
        for s in (-1,1):
            box(s*3.94,-1.68,-.14,1.36,5.51,1.57,'steel',-s*8,bottom=.62)
            box(s*3.97,-.21,.57,1.33,1.71,.62,'ice',45)
    if m.id=='mokosh':
        for s in (-1,1):
            box(s*4.11,-1.89,.01,.59,2.34,.83,'gilt',-s*7,style='polish')
            box(s*3.96,-3.11,.26,1.36,1.36,1.04,'jade',45)
    if m.id=='tsukuyomi':
        box(-3.67,-1.46,.61,.58,4.21,.71,'pearl',3,style='polish')
        box(-3.81,-3.59,.87,1.09,1.09,1.19,'spirit',45)
    if m.id=='yuki_onna':
        # Icicles suspended below the temples.
        for s in (-1,1):
            box(s*3.93,-3.81,.61,.87,5.74+s,1.03,'ice',4*s,bottom=.13,v=1)
