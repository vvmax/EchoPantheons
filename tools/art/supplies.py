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
