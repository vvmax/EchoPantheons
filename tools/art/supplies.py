"""Materials with shapes based on their source. All dimensions in item texels."""
from .sprites import Sprite,group
from .expedition import leaf
from .armory import sides

@group('woven_cloth linen_strip enchanted_linen burial_wrap wind_sack_cloth')
def cloth(k):
    s=Sprite()
    if k=='woven_cloth':
        s.poly('linen2',4,7,20,4,27,9,25,24,9,28,3,23)
        s.poly('bone5',5,7,22,4,26,10,10,14,4,10)
        for j in (0,5,10):
            s.line('linen5',4,12+j,10,15+j,25,11+j,w=4)
            s.line('bone6',4,11+j,10,14+j,25,10+j)
            s.line('linen3',10,17+j,25,13+j)
            s.xy('linen4',6,12+j,13,14+j,19,13+j)
        s.poly('wine2',12,6,16,5,21,11,21,25,17,26,17,12)
        s.line('scarlet4',12,6,17,12,17,25,w=2)
        s.xy('linen5',15,7,16,8,17,9,19,13,19,15,19,17,19,19,19,21,19,23)
    if k in ('linen_strip','enchanted_linen'):
        magic=k=='enchanted_linen'
        s.poly('linen2',3,10,20,4,26,7,24,13,13,19,23,22,28,20,27,26,19,28,7,23,8,17,19,10,5,16)
        s.poly('linen4',3,10,19,4,25,7,21,11,19,10,5,16)
        s.line('bone6',4,10,20,4,24,6)
        s.poly('bone4',7,18,19,10,24,10,13,19,13,21,19,24,27,21,26,24,20,26,8,22)
        s.line('bone6',8,20,8,18,19,11)
        s.line('bone6',9,21,18,25,26,22)
        s.line('linen3',8,22,18,27,26,24)
        if magic:
            for n in range(3):
                x,y=11+4*n,19-3*n
                s.line('ocean3',x-1,y,x,y-2,x+2,y,x+1,y+1)
                s.xy('ice5',x,y-1)
            s.line('gilt4',5,14,14,10,w=2)
            s.line('gilt4',21,22,19,26,w=2)
            s.spark(25,15,'sun',2)
            s.spark(8,7,'ice')
        else:
            s.line('sand4',6,14,14,11)
            s.xy('linen3',13,17,16,15,12,8,18,9)
    if k=='burial_wrap':
        s.poly('bone3',3,18,13,5,22,5,28,11,26,21,19,28,8,26)
        s.line('bone5',4,18,13,6,21,6,26,10,w=4)
        for j in range(4):
            x=5+j*4;y=16-j*3
            s.line('linen3',x,y,x+10,y+9,w=3)
            s.line('bone6',x,y-1,x+11,y+9)
        s.poly('ocean2',9,8,13,5,27,17,24,21)
        s.line('gilt4',9,8,24,21,w=2)
        s.line('gilt5',13,5,27,17)
        s.rim(11,21,7,'linen','umber2',w=2)
        s.rim(11,21,4,'bone','umber1',w=1)
        s.gem(19,13,4,'jade','gilt')
    if k=='wind_sack_cloth':
        s.poly('pine2',3,9,9,4,17,8,27,4,26,14,29,20,25,24,16,22,6,27,5,19)
        s.poly('bone4',3,9,10,4,16,7,27,4,25,12,28,19,24,22,16,20,6,25,6,16)
        s.line('bone6',4,9,10,4,16,7,26,4,w=2)
        s.line('linen3',9,5,11,13,9,21)
        s.line('linen3',23,20,21,11,23,7)
        s.line('pine4',6,22,16,17,24,19,27,18,w=2)
        s.line('verdigris4',4,11,15,8,18,12,14,15,13,13,w=2)
        s.line('jade5',6,10,14,8)
        s.line('scarlet3',22,10,26,8,28,10,25,13,29,17,w=2)
    return s.finish()

@group('rune_dust cold_ash pale_ash spirit_ash burial_dust grave_hoarfrost solar_ember sun_resin')
def ashes(k):
    s=Sprite()
    def powder(pts,t):
        for x,y,r in pts:
            s.poly(t+'1',x-r,y,x-1,y-r,x+r,y,x+r-1,y+2,x+1,y+3,x-r,y+2)
            s.poly(t+'3',x-r,y,x-1,y-r,x+r-1,y,x,y+1)
            s.line(t+'5',x-r,y,x-1,y-r,x+1,y-r+2)
            s.xy(t+'4',x+2,y,x+1,y+2,x-r+2,y+1)
    if k=='rune_dust':
        powder([(8,20,5),(21,19,6),(15,17,8),(21,23,4),(12,23,5)],'ice')
        s.poly('iron2',10,10,17,5,21,6,20,12,16,16,13,16)
        s.line('steel5',11,10,17,5,21,6)
        s.line('storm5',12,10,17,14,18,8,15,12)
        s.spark(6,11,'storm',2)
        s.spark(24,7,'ghost')
        s.box('ice4',4,24,6,25);s.xy('storm5',4,24,26,24,25,24)
    if k=='cold_ash':
        s.poly('pitch2',5,22,10,11,15,14,20,9,24,14,21,22)
        powder([(7,20,5),(20,19,7),(13,16,6),(14,22,7),(24,22,4)],'iron')
        s.line('frost5',5,18,8,14,11,16,14,13,19,15)
        s.line('frost4',18,12,20,8,24,14)
        s.line('ice4',10,9,7,5)
        s.xy('ice6',8,6,14,20,22,17,21,17)
        s.line('pitch3',5,25,8,26,w=2)
    if k=='pale_ash':
        powder([(9,23,6),(16,19,8),(23,22,5),(16,25,4)],'pearl')
        s.poly('pitch1',11,18,10,12,13,8,16,14,21,10,19,18)
        s.line('violet4',12,18,11,12,13,9,14,13)
        s.line('pearl5',13,17,13,13,15,16,18,16,20,12,w=2)
        s.line('pearl4',16,10,17,7,15,5,17,3,w=2)
        s.box('pearl4',22,7,23,8);s.xy('pearl6',8,10,7,11,23,7)
    if k=='spirit_ash':
        powder([(9,23,6),(19,19,8),(14,25,5),(24,23,3)],'indigo')
        s.poly('ghost3',11,19,10,14,14,16,13,10,21,2,19,10,23,9,21,17,17,21)
        s.line('ice5',10,15,13,17,14,11,20,3)
        s.poly('storm5',14,19,17,11,17,15,21,12,18,19)
        s.spark(17,17,'storm',2)
        s.xy('ghost5',8,11,6,17,23,17,23,18,25,8)
    if k=='burial_dust':
        s.poly('sand2',4,20,9,9,7,6,21,6,24,10,23,16,18,22)
        s.line('sand5',4,18,8,12,10,9,8,6,20,6)
        s.line('bark3',9,10,20,11,23,9,w=3)
        s.line('gilt5',10,9,21,10)
        s.line('linen5',14,15,16,11,17,8,19,6)
        powder([(14,20,6),(22,18,5),(20,23,7),(7,24,3)],'sand')
        s.xy('gilt5',17,17,25,18,28,21,24,24,13,26)
    if k=='grave_hoarfrost':
        for x,y,r,t in [(4,14,11,'frost'),(12,5,16,'ice'),(27,8,13,'frost'),(24,19,5,'ice')]:
            s.poly(t+'2',12,26,x-1,y,x+1,y,19,23,19,28)
            s.line(t+'5',x,y,13,25,w=2)
            s.line(t+'4',x+1,y+3,18,24)
        s.line('frost5',7,25,14,14,23,26,w=3)
        s.line('snow6',6,25,14,14,23,25)
        s.spark(14,18,'storm',3)
        s.spark(24,5,'ghost')
    if k=='solar_ember':
        s.poly('wine2',5,20,8,10,11,15,14,6,19,2,19,12,23,7,27,17,25,24,18,28,10,26)
        s.poly('rust4',6,21,8,13,12,17,16,7,18,4,18,16,23,10,26,18,23,25,14,27)
        s.poly('ember5',11,23,10,17,14,20,17,11,18,18,23,15,22,22,16,25)
        s.poly('sun6',14,21,16,16,17,20,21,19,19,24,15,24)
        s.xy('sun6',8,17,9,17,15,9,22,13)
        s.spark(5,9,'ember',1)
        s.spark(23,4,'sun')
    if k=='sun_resin':
        s.poly('copper2',3,20,8,11,18,5,24,9,27,18,23,23,11,27,5,25)
        s.poly('gilt3',4,19,8,12,18,6,23,9,24,16,19,21,11,24,5,23)
        s.poly('sun4',5,18,10,11,19,6,15,14,11,20,7,21)
        s.line('sun6',6,19,10,12,17,8,w=2)
        s.line('bronze2',14,19,19,16,17,13,20,11)
        s.line('gilt5',18,20,22,17)
        s.line('sun4',20,23,23,20)
        s.round('copper3',23,23,28,28);s.xy('sun5',24,24,25,24,26,25)
    return s.finish()

@group('mail_scrap oath_link wet_chain')
def links(k):
    s=Sprite()
    if k=='mail_scrap':
        for x,y in [(10,10),(19,8),(7,18),(15,15),(24,14),(12,23),(21,21)]:
            s.rim(x,y,5,'iron',w=2)
            s.line('steel5',x-4,y,x-2,y-3,x+1,y-4)
            s.xy('steel6',x-3,y-2)
        s.line('rust3',8,24,11,27,13,27)
        s.xy('rust5',8,24,9,25)
        s.line('basalt2',24,9,26,7,28,8,w=2)
    if k=='oath_link':
        for x,y in ((10,21),(21,10)):
            s.rim(x,y,7,'steel',w=3)
            s.line('iron2',x+3,y+5,x+6,y+1)
            s.line('steel6',x-6,y-2,x-3,y-5,x,y-6)
        s.line('ink0',12,20,21,11,w=5)
        s.line('bronze3',12,20,21,11,w=3)
        s.line('gilt6',11,19,20,10)
        s.line('steel5',23,7,26,3)
        s.line('pitch0',13,7,17,8)
        s.gem(16,16,3,'ember','gilt')
        s.spark(9,8,'ember')
    if k=='wet_chain':
        for x,y in ((7,9),(10,18),(17,23),(24,17),(24,8)):
            s.rim(x,y,5,'verdigris',w=2)
        for x,y in [(7,14),(12,20),(21,20),(24,12)]:
            s.line('iron1',x-1,y-3,x+1,y+3,w=3)
            s.line('verdigris5',x-2,y-3,x,y+2)
        for x,y in [(6,24),(21,26),(16,11)]:
            s.poly('ice3',x-2,y,x,y-4,x+2,y,x+1,y+2,x-1,y+2)
            s.xy('storm6',x-1,y,x,y-2)
    return s.finish()

@group('root_fibre swamp_thread illusion_thread fate_thread wind_knot labyrinth_thread harvest_ribbon')
def ties(k):
    s=Sprite()
    if k=='root_fibre':
        for x,y,u,v in [(3,26,25,11),(13,28,21,4),(7,28,24,7),(4,21,21,2)]:
            s.line('umber1',x,y,x+2,y-6,17,14,u,v,w=4)
            s.line('bark3',x,y,x+2,y-6,15,14,u,v,w=2)
            s.line('sand5',x-1,y,x+1,y-6,14,14,u,v)
        leaf(s,18,11,29,5,'moss')
        s.line('pine2',10,12,18,19,w=5)
        s.line('leaf4',9,13,16,20,w=2)
        s.line('moss5',12,11,18,17)
    if k=='swamp_thread':
        for x,y in ((11,19),(16,14),(20,13),(17,19),(12,14)):
            s.rim(x,y,7,'peat',w=1)
        s.line('pine3',8,12,9,21,15,25,23,20,w=2)
        s.line('moss4',19,10,26,13,24,20,28,24,24,27,w=2)
        s.line('peat5',5,9,8,7,12,8,18,15)
        s.xy('leaf5',18,12,19,13,22,17,8,20)
        leaf(s,8,15,4,6,'moss',2)
    if k=='illusion_thread':
        s.line('pine1',3,20,6,25,14,24,21,11,26,10,28,14,26,17,19,16,11,6,7,5,4,8,w=4)
        s.line('jade4',3,20,6,25,14,24,21,11,26,10,28,14,26,17,19,16,11,6,7,5,4,8,w=2)
        s.line('pine3',9,18,17,6,24,4,26,6,25,9,18,10,9,23,w=2)
        s.line('gilt4',6,18,9,14,21,24,26,23,27,19,w=2)
        s.line('jade5',5,8,8,6,13,11)
        s.line('jade6',7,24,13,23,20,11)
        s.gem(15,15,4,'jade','bronze')
        s.spark(23,5,'jade')
        s.spark(5,16,'sun')
    if k=='fate_thread':
        s.line('wine2',5,21,21,5,w=6)
        for x,y in [(8,22),(22,8)]:
            s.line('bark1',x-4,y-4,x+4,y+4,w=5)
            s.line('bronze4',x-4,y-4,x+4,y+4,w=3)
            s.line('gilt5',x-5,y-4,x,y+1)
        for j in range(5):
            s.line('wine1',7+j*2,16-j*2,13+j*2,23-j*2,w=4)
            s.line('scarlet4',7+j*2,15-j*2,14+j*2,22-j*2,w=2)
            s.line('blush5',8+j*2,16-j*2,10+j*2,18-j*2)
        s.line('scarlet3',21,15,26,18,25,23,20,25,24,28,28,27,w=2)
        s.line('blush5',25,20,22,24,20,24)
        s.gem(13,17,3,'sun','bronze')
    if k=='wind_knot':
        for j,(x,y) in enumerate([(10,11),(20,11),(15,19)]):
            s.rim(x,y,7,'linen',w=2)
            s.line('bone6',x-6,y-2,x-3,y-6,x+1,y-6)
        s.line('ocean1',6,19,15,10,22,17,19,21,w=4)
        s.line('ice4',6,19,15,10,22,17,19,21,w=2)
        s.line('bone5',7,26,7,23,14,17,22,25,26,24,w=2)
        s.line('ocean4',8,22,3,28,w=3)
        s.line('ice4',22,23,27,28,w=3)
        s.gem(15,15,4,'storm','bronze')
    if k=='labyrinth_thread':
        s.round('wine1',4,5,24,25)
        s.round('wine3',4,5,23,23)
        for i in range(3):
            s.line('wine1',6+i*4,11-i,10+i*4,17-i,16+i*3,22-i,w=3)
            s.line('scarlet5',6+i*4,10-i,10+i*4,16-i,16+i*3,21-i)
        for j in range(3):
            s.line('wine1',5+j,16+j*3,12+j,11+j*3,20+j,8+j*3,w=3)
            s.line('scarlet4',5+j,15+j*3,12+j,10+j*3,20+j,7+j*3,w=2)
            s.line('blush5',6+j,14+j*3,11+j,11+j*3)
        s.line('wine3',19,18,26,19,28,25,19,28,19,23,24,23,w=2)
        s.xy('scarlet6',7,9,8,8,10,7,19,26,20,27)
    if k=='harvest_ribbon':
        s.poly('wine2',12,10,7,20,3,28,9,25,12,29,16,14,20,28,23,25,28,27,19,9)
        s.line('scarlet4',6,23,10,18,13,11,w=3)
        s.line('scarlet5',20,13,24,23)
        s.line('gilt5',5,24,9,22,12,24)
        s.line('gilt5',20,23,22,21,26,23)
        for sign,_ in sides():
            def x(d):return 15+sign*d
            s.poly('scarlet3',x(0),11,x(9),4,x(12),6,x(11),14,x(7),17)
            s.line('blush5',x(1),11,x(9),5,x(11),6)
            s.line('wine1',x(2),11,x(9),10,x(8),13,x(3),12)
        s.gem(15,12,5,'sun','gilt')
    return s.finish()

@group('mountain_feather rough_feather trial_feather tengu_feather feather_clasp fan_leaf')
def feathers(k):
    s=Sprite()
    if k=='feather_clasp':
        s.rim(16,16,10,'bronze','indigo2')
        s.rim(16,16,7,'gilt',w=1)
        for sign,_ in sides():
            for j in range(3):
                x=16+sign*(12-j);y=5+j*5
                s.poly('steel2',16,18,x,y,x-sign,y+6,16,22)
                s.line('pearl5',16,18,x,y,w=2)
                s.line('pearl6',x,y,x-sign*3,y+4)
        s.gem(16,16,6,'ghost','gilt')
    elif k=='fan_leaf':
        s.poly('wine2',4,24,6,12,11,14,10,5,16,9,22,3,23,11,29,10,24,18,27,21,15,23)
        for x,y in [(7,13),(11,6),(21,4),(28,11),(26,21)]:
            s.line('scarlet4',9,21,x,y,w=3)
            s.line('linen5',9,21,x,y)
        s.line('bronze3',4,27,21,6,w=2)
        s.line('gilt6',3,26,15,13)
    else:
        t,l,p = {'mountain_feather':('pitch','steel','bone'),'rough_feather':('umber','flax','sand'),
              'trial_feather':('steel','snow','gilt'),'tengu_feather':('ink','indigo','scarlet')}[k]
        s.poly(t+'1',8,22,8,15,13,9,13,13,16,6,28,2,27,11,22,14,25,14,20,19,16,18,17,21,11,24)
        s.poly(t+'3',8,21,9,15,12,11,12,15,17,7,27,3,20,12)
        s.poly(l+'3',10,22,20,12,26,5,24,11,18,16,22,15,19,18,15,18,13,21)
        s.line(l+'5',8,20,10,15,12,13)
        s.line(l+'4',14,14,18,7,27,3,w=2)
        s.line(l+'6',16,11,18,7,26,3)
        s.line(t+'1',9,22,25,6,w=3)
        s.line(p+'4',4,28,25,6,w=2)
        s.line(p+'6',3,27,17,13)
        s.xy(l+'5',16,20,17,19,19,17,23,12,24,11)
        if k=='trial_feather':
            s.poly('gilt4',10,14,13,7,20,4,16,8)
            s.gem(10,21,4,'ghost','gilt')
            s.spark(7,8,'ghost')
        if k=='tengu_feather':
            s.line('wine2',5,22,10,27,w=4)
            s.line('scarlet5',5,21,10,26)
            s.line('scarlet3',11,25,16,26,19,23,w=2)
            s.line('gilt4',19,12,23,13)
        if k=='rough_feather':
            s.line('umber2',10,15,12,17);s.line('umber2',13,11,16,13)
            s.line('bark2',18,16,19,19)
            s.poly((0,0,0,0),20,20,16,17,21,17)
            s.poly((0,0,0,0),7,13,11,15,7,18)
            s.line('bark3',9,23,10,25,15,24)
        if k=='mountain_feather':
            s.poly('pitch2',8,21,6,14,9,10,10,13,11,7,17,4,26,2)
            s.line('steel4',6,16,8,11)
            s.line('indigo4',11,13,13,8,20,5)
            s.line('steel5',7,18,8,16)
        if k=='tengu_feather':
            s.poly('wine2',19,7,23,4,29,1,25,9)
            s.line('scarlet4',19,7,26,3)
            s.line('blush5',23,6,27,3)
    return s.finish()

@group('shell_chip chitin_chip scale_chip bronze_chip stonehide kappa_shell_plate veles_scale')
def scutes(k):
    s=Sprite()
    if k=='shell_chip':
        s.poly('moss1',4,13,16,5,24,8,27,17,22,18,23,23,13,27,9,24,11,19,6,20)
        s.poly('pine3',4,13,16,5,24,8,25,15,19,17,21,21,12,25,10,23,13,17,6,18)
        s.line('leaf5',5,13,15,6,23,8,w=2)
        s.line('pine5',5,14,14,11,24,9)
        s.line('moss2',16,6,16,15,22,20,w=3)
        s.line('moss4',15,6,15,15,20,20)
        s.line('bone4',8,20,12,18,10,24)
        s.xy('leaf5',18,12,19,12,13,21)
    if k=='chitin_chip':
        s.poly('ocean1',6,11,16,5,26,10,26,15,21,21,19,19,16,26,6,22)
        s.poly('verdigris3',6,11,16,5,24,9,17,16,14,22,6,20)
        s.poly('verdigris4',7,11,15,5,20,8,12,17,7,18)
        s.line('jade5',7,12,15,5,20,8,w=2)
        s.line('ocean2',11,21,14,14,22,7)
        s.line('iron4',21,9,25,12,24,16)
        s.line('ice5',7,16,13,10)
        s.poly('pine1',21,26,23,22,26,22,25,26)
        s.xy('jade5',24,23,23,24)
    if k=='scale_chip':
        s.poly('peat1',5,15,12,9,21,5,28,12,24,20,16,27,8,23)
        s.poly('moss3',5,15,13,9,22,5,25,13,20,21,15,25,9,21)
        s.poly('pine3',7,16,12,12,16,24,12,22)
        s.poly('moss4',12,11,20,6,17,22,16,24)
        s.line('moss5',5,15,12,10,22,5)
        s.line('moss5',12,10,16,22)
        s.line('moss2',18,23,19,12,22,9)
        s.xy('leaf5',21,13,20,16,9,16,10,17)
    if k=='bronze_chip':
        s.poly('bronze1',4,21,8,14,16,13,13,10,19,4,27,8,26,17,16,20,15,25,8,27)
        s.poly('bronze3',4,21,9,15,16,13,13,10,20,4,27,8,22,14,12,17,13,22,7,24)
        s.line('bronze5',4,21,8,15,16,13,14,10,19,4,25,7,w=2)
        s.line('copper4',13,22,17,17,25,14)
        s.line('gilt5',17,12,20,9,22,10)
        s.line('verdigris3',21,15,24,13,w=2)
        s.xy('gilt5',9,20,10,19,17,11)
        s.poly('bronze4',20,24,26,21,25,25,22,27)
    if k=='stonehide':
        s.poly('basalt1',4,5,11,8,18,6,25,4,27,10,22,14,23,21,27,25,21,28,13,25,6,28,3,23,8,18,7,13,3,11)
        s.poly('fur3',4,6,12,9,24,6,26,10,20,14,22,21,25,24,20,26,13,24,6,27,5,23,10,17,7,12,3,11)
        for x,y in [(8,9),(16,8),(13,15),(9,20),(18,18)]:
            s.poly('iron2',x-2,y,x+2,y-2,x+6,y+3,x,y+5,x-3,y+3)
            s.poly('basalt4',x-2,y,x+2,y-2,x+5,y+1,x,y+3)
            s.line('iron5',x-2,y,x+2,y-2)
        s.line('moss3',4,7,9,9,14,6,22,7,25,5,w=4)
        s.line('leaf4',3,6,9,8,14,5,20,6)
        s.xy('moss5',5,8,6,8,10,9,19,8,13,7,23,5)
    if k=='kappa_shell_plate':
        s.poly('pine1',4,10,16,3,27,10,26,21,16,28,5,21)
        s.poly('moss3',4,10,16,3,27,10,24,19,16,25,6,20)
        s.poly('pine3',8,11,16,7,23,11,22,18,16,22,9,18,edge='pine1')
        s.line('moss5',5,10,16,3,26,10)
        s.line('jade4',9,17,8,11,16,7,23,11)
        s.line('moss5',7,21,16,26,24,20)
        s.line('pine1',16,7,16,3,w=2)
        s.line('pine1',5,20,10,17);s.line('pine1',21,17,25,20)
        s.line('verdigris4',12,13,16,10,20,13,18,17,16,19,13,17)
    if k=='veles_scale':
        s.poly('pine1',5,9,15,2,24,6,26,16,18,28,11,24,6,18)
        s.poly('scale3',6,9,15,2,23,6,24,14,17,26,11,21,7,18)
        s.poly('pine4',7,9,14,4,15,14,17,25,10,16)
        s.line('bronze4',6,10,15,3,23,7,w=2)
        s.line('gilt5',6,9,15,2)
        s.line('jade5',9,11,15,15,21,10)
        s.line('jade4',10,15,16,20,21,15)
        s.line('scale5',15,5,17,23,w=2)
        s.gem(15,9,4,'jade','copper')
        s.spark(25,6,'jade')
    return s.finish()

@group('home_token club_heartwood living_heartwood dry_sun_ear')
def grain(k):
    s=Sprite()
    if k=='home_token':
        s.poly('bark1',3,14,15,4,28,13,24,15,24,26,7,26,7,16)
        s.box('bark3',7,13,23,25)
        s.line('linen4',8,24,8,14,15,9,22,14,22,24,w=2)
        for y in (17,20,23):s.line('bark1',9,y,22,y)
        s.line('wine2',3,14,15,4,28,14,w=4)
        s.line('scarlet4',2,14,15,3,29,14,w=2)
        s.line('linen5',5,11,15,3,22,8)
        s.box('flax4',12,15,18,21)
        s.line('umber2',12,18,18,18);s.line('umber2',15,15,15,21)
        s.xy('sun6',13,16,16,16,13,19)
        s.line('gilt4',15,6,15,11)
    if k in ('club_heartwood','living_heartwood'):
        live=k.startswith('living')
        s.poly('umber1',4,22,14,8,19,6,22,10,28,13,17,27,10,29)
        s.poly('bark3',5,20,14,8,18,6,20,11,25,14,15,24,12,27)
        s.line('sand4',6,19,15,8,18,6,w=2)
        s.line('umber2',10,19,16,12,20,11)
        s.line('bark5',15,21,23,14)
        s.line('bark2',18,23,26,14,w=2)
        s.round('bark1',3,16,17,29)
        s.round('linen4',4,17,15,27)
        s.line('bark3',5,23,9,18,14,21,11,25,8,24,10,21)
        s.line('bone5',5,21,8,18,11,18)
        if live:
            s.gem(10,23,4,'jade','bark')
            s.line('leaf3',15,14,18,5,w=2)
            leaf(s,18,9,28,3,'leaf')
            leaf(s,16,9,7,4,'pine')
            s.spark(6,11,'jade')
        else:
            s.line('iron2',10,14,21,22,w=4)
            s.line('iron5',10,13,20,20)
            s.xy('steel6',13,16,14,16,19,20)
            s.poly('bark3',13,11,9,6,12,5,17,9)
            s.line('linen5',9,6,12,5)
    if k=='dry_sun_ear':
        s.rim(18,14,9,'bronze','ember3',w=1)
        s.round('sun4',11,8,24,20)
        s.cord(5,28,23,4,'flax',w=2)
        for i in range(5):
            x=9+i*3;y=23-i*4
            leaf(s,x,y,x-1,y-7,'linen',2)
            leaf(s,x,y,x+7,y-2,'flax',2)
            s.line('sun6',x,y-1,x+4,y-2)
        s.spark(11,5,'sun',2)
        s.spark(24,22,'ember')
    return s.finish()
