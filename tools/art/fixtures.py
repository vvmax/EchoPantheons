"""Original shrine accessories. Coordinates are sixteenths of one block."""

def design(k,v,g):
    parts=[]
    def box(mat,x,y,z,u,h,w):
        assert 0<=x and x<u and u<=16 and 0<=z and z<w and w<=16 and 0<=y and y<h and h<=32
        parts.append([mat,x,y,z,u,h,w])
    def slab(mat,w,y,h,d):
        box(mat,8-w/2,y,8-d/2,8+w/2,y+h,8+d/2)
    def step(mat,w,y,h):
        slab(mat,w,y,h,w)
    def ring(mat,w,y,h,t):
        a=8-w/2
        b=8+w/2
        box(mat,a,y,a,b,y+h,a+t)
        box(mat,a,y,b-t,b,y+h,b)
        box(mat,a,y,a+t,a+t,y+h,b-t)
        box(mat,b-t,y,a+t,b,y+h,b-t)
    def face(mat,w,y,h,d):
        box(mat,8-w/2,y,8-d/2-.25,8+w/2,y+h,8-d/2)
        box(mat,8-w/2,y,8+d/2,8+w/2,y+h,8+d/2+.25)
    def turn(mat,x,y,z,u,h,w,angle):
        for i in range(angle):
            left=16-w
            w=u
            u=16-z
            z=x
            x=left
        box(mat,x,y,z,u,h,w)
    def arrow(mat,y,angle):
        turn(mat,7,y,1,9,y+.5,2,angle)
        turn(mat,6,y,2,10,y+.5,3,angle)
        turn(mat,5,y,3,11,y+.5,4,angle)
        turn(mat,7,y,4,9,y+.5,6,angle)
    if k=='runestone':
        # The four revealed faces illustrate the incantation in order.
        sigil=['rune0','sign_water','sign_feather','sign_beast','sign_human','rune5'][v]
        slab('forged',14,0,2,10)
        slab('iron',12,2,1,8)
        slab('chisel',10,3,10,5)
        slab('chisel',8,13,2,5)
        slab('chisel',4,15,1,5)
        face(sigil,8,4,9,5)
        for x in [2,12]:
            box('forged',x,3,4,x+2,6,12)
            box('iron',x+.25,6,4.5,x+1.75,7,11.5)
            if v in [1,2,3,4]:
                box('moonstone',x+.625,7,5,x+1.375,11,11)
        if v in [1,2,3,4]:
            slab('moonstone',2,14.5,1.75,5.5)
    elif k=='slavic_marker':
        slab('cypress',9,0,2,9)
        slab('rope',8,2,1.25,8)
        slab('cypress',6,3.25,9,6)
        face('bark_face',6,5,7,6)
        slab('rope',7,4,1,7)
        slab('cypress',9,12.25,1.25,8)
        slab('brass',7,13.5,.75,7)
        slab('oak',5,14.25,1.75,6)
        for x in [2,11]:
            box('oak',x,4.25,6,x+3,9,10)
            box('rope',x-.25,6,5.65,x+3.25,7,10.35)
        for x in [1,13]:
            box('cypress',x,7,7,x+2,11,9)
            box('reed',x+.25,11,7.25,x+1.75,13,8.75)
    elif k=='japanese_marker':
        slab('forged',14,0,1.25,6)
        for x in [3,11]:
            box('chisel',x-.75,1.25,6.25,x+2.75,3,9.75)
            box('silt',x,3,7,x+2,14,9)
            box('brass',x-.25,9,6.75,x+2.25,10,9.25)
        slab('red_cord',14,10,1,2.35)
        slab('red_cord',16,13,1.5,3)
        slab('forged',16,14.5,1,4)
        for x in [0,14]:
            box('forged',x,15.5,6,x+2,16,10)
        slab('rope',11,8.5,.75,2.6)
        face('papyrus',4.5,3,8.5,3)
        for x in [2.5,12.5]:
            box('papyrus',x,6,6.28,x+1,9,6.65)
            box('papyrus',x,6,9.35,x+1,9,9.72)
    elif k=='egyptian_marker':
        step('shadow',12,0,1)
        step('sandstone',10,1,2)
        step('enamel',9,3,1)
        step('brass',8,4,.75)
        step('sandstone',7,4.75,7.25)
        face('rune3',5.5,5,6.5,7)
        for x in [4.25,11]:
            box('enamel',x,5,4.25,x+.75,11.75,11.75)
        step('enamel',7.5,12,.75)
        step('brass',6,12.75,1.25)
        step('brass',4,14,1)
        step('brass',2,15,1)
    elif k=='greek_marker':
        # Low, wide kylix. A bronze pointer is only present after turning it.
        step('marbling',8,0,1.25)
        step('brass',6,1.25,.75)
        step('marbling',4,2,3)
        step('brass',6,5,.75)
        step('marbling',9,5.75,1.25)
        step('marbling',11.75,7,1)
        ring('inlay4',12,8,1.5,1)
        ring('brass',12.25,9.5,.75,1.25)
        for x in [0,14]:
            box('brass',x,8,6,x+2,9,10)
            box('brass',x+.5,9,6.5,x+1.5,11,9.5)
            box('brass',x,11,6,x+2,11.75,10)
        if v>0:
            step('enamel',10,8,.75)
            arrow('moonstone',10.25,v-1)
            step('brass',2.5,8.75,1)
    elif k=='water_bowl':
        step('chisel',9,0,1.5)
        step('enamel',8,1.5,1)
        step('chisel',11,2.5,3)
        step('forged',13,5.5,1)
        ring('chisel',14,6.5,3,2)
        ring('iron',13.5,9.5,.75,1.75)
        for t in range(4):
            turn('enamel',6.25,5,.65,9.75,9.75,1.5,t)
            turn('moonstone',7,6,.35,9,8,.65,t)
        if v>0:
            step(['','river','red_cord'][v],10,6.5,3.25)
        if v==2:
            step('sun_disc',5,9.75,.65)
    elif k=='ritual_basket':
        slab('cypress',10,0,1,7)
        slab('braid',12,1,4,8)
        slab('reed',13,5,.75,9)
        box('braid',1.5,5.75,3.5,14.5,6.75,4.5)
        box('braid',1.5,5.75,11.5,14.5,6.75,12.5)
        for x in [1.5,13.5]:
            box('braid',x,5.75,4.5,x+1,6.75,11.5)
        for x in [1,14]:
            box('rope',x,4,7,x+1,10,9)
        for x in [2,13]:
            box('rope',x,9,7,x+1,11,9)
        slab('rope',10,10,1.5,2)
        slab('red_cord',3,9.75,2,2.5)
        box('red_cord',7,7,5.5,8,10,7)
        box('red_cord',8,8,5.5,10,10,7)
    elif k=='rice_seed':
        # Fanned rice blades grow in two clumps, heavy ears nod outward.
        for x,z,d in [[4,5,1],[10,10,-1]]:
            h=3+3*v
            box('leaf',x,0,z,x+2,h,z+1.25)
            box('leaf',x-1,0,z-1,x,h-1,z+.75)
            box('leaf',x+2,.75,z+.75,x+3,h,z+2)
            box('leaf',x-2,h*.45,z-1,x-1,h+.25,z+.5)
            box('leaf',x+3,h*.55,z,x+4,h+.75,z+1.75)
            if v==2:
                box('frond',x,h,z,x+1,h+1.5,z+1.5)
            if v==3:
                box('kernels',x-.75,h-1,z-.6,x+2.25,h+2,z+1.75)
                a=x+1-3*d
                box('kernels',min(a,x+1),h+1,z-.5,max(a,x+1),h+2.5,z+1)
                box('kernels',a-.7,h-1,z-.7,a+.7,h+2,z+1.125)
                box('reed',x+2.5,h-2,z-.125,x+4.125,h+1,z+1.875)
    elif k=='flax_seed':
        # Three taller stalks. Blue petals appear before the seed capsules.
        for x,z,j in [[4,9,0],[7,4,1],[11,10,2]]:
            h=3+v*3+j*.75
            box('leaf',x,0,z,x+1,h,z+1)
            box('leaf',x-1.6,h*.25,z-.15,x+.15,h*.25+1,z+1.15)
            box('leaf',x+.85,h*.5,z-.5,x+2.4,h*.5+1,z+1.25)
            if v>0:
                box('leaf',x+.125,h*.62,z-1.25,x+1.25,h*.62+1.5,z+.75)
            if v==2:
                box('azure',x-.5,h,z-.75,x+1.5,h+2,z+1.5)
            if v==3:
                box('azure',x-1.25,h-.25,z-1.25,x+2.25,h+2,z+2.25)
                box('reed',x-2,h*.68,z-.25,x,h*.68+2,z+1.25)
    elif k=='cucumber_seed':
        # A low trailing vine with paired leaves, yellow blossoms and striped fruit.
        slab('leaf',9,0,1.25,1.5)
        for t in [0,2]:
            turn('vine',2,.75,5,7,2.25,8.5,t)
            turn('vine',5,1.25,3,8,2.75,6,t)
            if v>0:
                turn('leaf',5,2,6,6,3.75+v,8,t)
                turn('vine',2,3+v,5,7,4.6+v,9,t)
                turn('vine',.75,2+v,3.5,4.5,3.4+v,7,t)
            if v>=2:
                turn('vine',6,2.5,4,12,4,8,t)
                turn('kernels',2,3.4+v,3,3.5,4.5+v,4.5,t)
            if v==3:
                turn('fruit',4,.125,1.5,10,2.4,4,t)
                turn('leaf',9,.5,2,10.5,2.2,3.5,t)
    elif k=='olive_sapling':
        h=4+2*v
        slab('olive',1.75,0,h,1.75)
        box('frond',4,h-1,6,8,h+1,9)
        box('frond',8,h-1.5,7,11.75,h+.5,10)
        slab('vine',3,h+.25,2.5,3)
        if v>0:
            slab('frond',2,h+2.75,1,2.5)
            box('olive',8,h-3,7,11,h-2,8.5)
            box('leaves',10,h-2,5,13,h+.75,9)
        if v>1:
            box('olive',5,h-4,9,8,h-3,10)
            box('frond',3,h-3,8,7.25,h+.5,11)
            box('vine',5,h+1,5,10,h+3,8)
        if v==3:
            box('frond',4,h+3,6,8,h+5,9)
            box('frond',7.25,h+2,9,11,h+4,11)
    elif k=='ritual_gong':
        # The bronze disc hangs free between two narrow cords.
        slab('forged',16,0,1.5,8)
        for x in [1,13]:
            box('cypress',x,1.5,6.65,x+2,14,9.35)
            box('brass',x-.5,1.5,6,x+2.5,3.5,10)
            box('red_cord',x-.35,11,6.25,x+2.35,12.25,9.75)
        slab('cypress',16,13,1.5,3)
        slab('forged',13,14.5,1,3.5)
        for x in [4.75,10.5]:
            box('rope',x,10,7.625,x+.75,13.25,8.375)
        slab('brass',9,5,5,2)
        slab('brass',7,4,1,1.875)
        slab('brass',7,10,1,1.875)
        slab('brass',4.75,3,1,1.75)
        slab('brass',4.75,11,1,1.75)
        face('sun_disc',6.5,4.25,6.5,2)
        slab('forged',2.75,6,3,3.25)
        slab('brass',1.25,6.75,1.5,3.75)
    elif k=='ritual_bell':
        slab('forged',13,0,1.5,9)
        for x in [1.25,13.25]:
            box('cypress',x,1.5,6.75,x+1.5,14,9.25)
            box('brass',x-.25,11,6.25,x+1.75,12,9.75)
        slab('silt',16,13,1.5,3)
        slab('forged',14,14.5,1,4)
        slab('rope',2,10,3,2)
        step('moonstone',2.5,2,2)
        step('brass',2,3.5,2)
        step('brass',10,4.75,1.25)
        step('electrum',8,6,1)
        step('brass',7,7,3)
        step('brass',5,10,1.5)
        step('red_cord',4,11.5,.75)
        face('inlay2',1.5,7.5,1.75,7)
        face('red_cord',1,2.25,3,9)
    elif k=='ritual_drum':
        # Two skin colours distinguish a high note even from the side.
        tone=['silt','enamel'][v]
        for x in [2,11]:
            for z in [3,10]:
                box('cypress',x,0,z,x+3,4,z+3)
        slab('brass',10,2,1.25,9)
        slab(tone,12,4.125,5.75,10)
        slab(tone,10.25,4.25,5.5,12)
        for y in [3.25,9.75]:
            slab('forged',12.5,y+.0625,.875,10.5)
            slab('forged',10.5,y,1,12.5)
        for x in [3,7.5,12]:
            for z in [1.65,13.25]:
                box('rope',x,3.75,z,x+1,10.25,z+1.1)
        for x in [1.65,13.25]:
            for z in [4,11]:
                box('rope',x,3.75,z,x+1.1,10.25,z+1)
        step('drumskin',10,10.75,1.25)
        if v==1:
            step('rune2',6,12,.25)
    elif k=='ritual_lamp':
        step('forged',9,0,1.5)
        step('brass',7,1.5,.75)
        step('forged',4,2.25,3)
        step('forged',10,5.25,1.25)
        step('brass',8,6.5,.75)
        step('coals',6,7.25,.75)
        for x in [4,11]:
            for z in [4,11]:
                box('forged',x,7.25,z,x+1,12.5,z+1)
        step('forged',12,12.5,1)
        step('brass',9,13.5,.5)
        step('forged',6,14,1)
        step('sunbrass',2,15,1)
        if v==1:
            step('beacon',4.75,8,4.5)
            step('flame',5.25,8.25,.75)
    elif k=='reflector':
        # The arrow and the bright reflecting face always point the same way.
        step('forged',15,0,1.5)
        step('chisel',14,1.5,1.25)
        step('shadow',12,2.75,.75)
        step('brass',5,3.5,2)
        for x in [1.25,13.25]:
            turn('brass',x,2.75,6.5,x+1.5,10,9.5,v)
            turn('enamel',x-.5,8.25,6.25,x+2,10.75,9.75,v)
        turn('brass',3,6,7,13,13,9,v)
        turn('brass',4,5,7.125,12,6,8.875,v)
        turn('brass',4,13,7.125,12,14,8.875,v)
        turn('brass',5.5,14,7.25,10.5,15,8.75,v)
        turn('moonstone',7,15,7,9,16,9,v)
        turn('ocean_glass',4,6.25,6.68,12,12.75,7,v)
        turn('ocean_glass',5.25,5.6,6.72,10.75,6.25,7.125,v)
        turn('ocean_glass',5.25,12.75,6.72,10.75,13.4,7.125,v)
        turn('rune5',4.5,6.25,9,11.5,12.75,9.4,v)
        arrow('moonstone',3.5,v)
    elif k=='inscription':
        slab('chisel',15,0,2,9)
        slab('brass',13,2,.75,6)
        slab('forged',11,2.75,11.25,4)
        face('text',9,3.5,9.5,4)
        slab('brass',13,14,.75,5.5)
        slab('chisel',9,14.75,1.25,5)
        for x in [1.5,13]:
            box('chisel',x,3,6.25,x+1.5,13.75,9.75)
            box('sunbrass',x-.25,10,5.875,x+1.75,11,10.125)
        for z in [5,10]:
            box('red_cord',9.5,9.75,z,11,14,z+1)
            box('brass',9,9,z-.25,11.5,10.5,z+1.25)
    elif k=='seal_pedestal':
        step('marbling',12,0,1.5)
        step('forged',10,1.5,1)
        step('brass',7,2.5,.75)
        step('chisel',6,3.25,6.5)
        step('brass',8,9.75,1)
        step('forged',13,10.75,1.5)
        step('coals',9,12.25,1)
        for t in range(4):
            turn('marbling',6.75,3,4.25,9.25,9.75,5.25,t)
            turn('brass',2,12.25,2,4,14.75,4,t)
            turn('electrum',2.25,14.75,2.25,3.75,16,3.75,t)
            if v>0:
                turn('inlay'+str(v-1),7.25,4,3.75,8.75,9,4.25,t)
        if v>0:
            step('brass',8,13.25,.75)
            step('rune'+str(v-1),7,14,.75)
    elif k in ['wind_banner','war_banner','trial_banner']:
        # A long streamer, a shield-shaped standard and a split swallowtail.
        slab('forged',10,0,1.5,8)
        step('brass',5,1.5,1)
        step('cypress',2,2.5,22)
        step('brass',3,24.5,2)
        step('moonstone',2,26.5,2)
        cloth='banner'+str(g)
        if k=='wind_banner':
            slab('cypress',15,22.5,1.25,2.5)
            slab('leaf',7,11,11.5,2.75)
            face(cloth,7.25,13,9,2.75)
            for x in [2,12]:
                box('rope',x,18,7.25,x+2,23,8.75)
                box('inlay1',x-1.125,12,7,x+2.125,18,8)
                box('red_cord',x-1,8,7.25,x+.5,12.25,8.5)
            for x in [5,7.5,10]:
                box('inlay1',x,6.5+(x-5)*.8,6.4,x+1.625,11,7.35)
        elif k=='war_banner':
            slab('brass',16,22,1.5,3.5)
            slab('inlay4',12,12,10,2.5)
            face(cloth,10,12,10,2.5)
            for x in [1.5,13]:
                box('brass',x,11,6.625,x+1.5,24,9.375)
                box('brass',x-.5,22.25,6.35,x+2,26,9.65)
            slab('inlay4',10,10,2,2.375)
            slab('inlay4',6,8,2,2.25)
            slab('brass',3,6.5,1.5,2.25)
            slab('sun_disc',3.5,25.25,3,3.5)
            slab('brass',1,28.25,2,1.5)
        else:
            slab('iron',15,22,1.25,2.75)
            slab('enamel',10,11,11,2.25)
            face(cloth,10,11,11,2.25)
            for x in [1,13]:
                box('iron',x,21,6.25,x+2,25,9.75)
                box('moonstone',x+.5,25,7,x+1.5,27,9)
            for x in [3,9]:
                box('enamel',x,9,6.875,x+4,11,9.125)
            for x in [3,10]:
                box('inlay0',x,7,6.875,x+3,9,9.125)
            for x in [3,11]:
                box('iron',x,5,6.875,x+2,7,9.125)
    elif k=='runic_altar':
        # Tall foot, two straps, recessed throat and stepped horn.
        slab('forged',15,0,1.5,12)
        slab('chisel',13,1.5,2,10)
        slab('forged',10,3.5,5,8)
        face('rune0',4,3.75,4.5,8)
        slab('chisel',12,8.5,1,9)
        slab('iron',11,9.5,1,8)
        slab('forged',8,10.5,2,6)
        for x in [3.25,11.25]:
            box('iron',x,2.5,3.5,x+1.5,8.5,12.5)
            box('moonstone',x+.25,4,3,x+1.25,6,13)
        box('forged',1,12.5,4,12,15.25,12)
        box('chisel',.25,15.25,4,12.25,16,12)
        box('rune0',4.25,16,5.25,9.75,16.125,10.75)
        box('iron',12,13,5,14,15.5,11)
        box('iron',14,13.75,6,15,15.5,10)
        box('iron',15,14.25,7,16,15.5,9)
        box('iron',0,13,4.25,2,15.75,11.75)
    elif k=='challenge_focus':
        # Two staggered stone teeth frame a suspended shard.
        stone=['chisel','cypress','silt','sandstone','marbling','shadow'][v]
        light='inlay'+str(v)
        step('forged',13,0,1.5)
        step(stone,11,1.5,2)
        step('brass',9,3.5,.75)
        step('forged',7,4.25,1.5)
        step(light,5,5.75,.75)
        for x in [1,12]:
            box(stone,x,1.5,4,x+3,8.5,12)
            box('brass',x+.15,8.5,4.25,x+2.85,9.75,11.75)
            box(stone,x+.5,9.75,5,x+2.5,11,11)
            box(light,x+1,11,6,x+2,12.5,10)
            box('brass',x+.75,2.5,3.25,x+2.25,5,4)
        step('moonstone',1.25,7.25,8.75)
        step(light,3,8.5,6)
        step('rune'+str(v),5,9.25,4.5)
    elif k=='pantheon_altar':
        # Shared footprint, individual frames. The playable upper surface
        # stays clear at the centre for offerings and the interworld gate.
        school=min(v,5)
        stone=['chisel','cypress','silt','sandstone','marbling','shadow'][school]
        trim=['iron','brass','brass','enamel','brass','electrum'][school]
        gem='inlay'+str(school)
        seal='rune'+str(school)
        step('forged',16,0,1.25)
        step(trim,14,1.25,.75)
        step(stone,11.5,2,1.5)
        step(stone,9,3.5,7)
        face(seal,6.5,3.75,6.5,9)
        step(trim,11.5,10.5,.75)
        step(stone,15,11.25,2.25)
        step('forged',11,13.5,.5)
        step(seal,8,14,.5)
        for t in range(4):
            if school==0:
                turn('forged',2,2,2,5,11,5,t)
                turn('iron',1.875,6,1.875,5.125,7.25,5.125,t)
                turn(gem,1,13.5,1,3.5,15,3.5,t)
                turn('moonstone',.5,15,.5,2.5,16,2.5,t)
            elif school==1:
                turn('cypress',2,2,2,5,11,5,t)
                turn('rope',1.5,5,1.5,5.5,7,5.5,t)
                turn('frond',.5,13.5,1,5,14.75,3.5,t)
                turn('leaf',1,14.75,1,3,16,5,t)
            elif school==2:
                turn('forged',2,3,2,5,10.5,5,t)
                turn('red_cord',1.75,6,1.75,5.25,7.25,5.25,t)
                turn('forged',0,13.5,0,5,15,2,t)
                turn(trim,0,15,0,2,16,2,t)
            elif school==3:
                turn('enamel',2,2,2,5,10.5,5,t)
                turn('brass',1.75,8.75,1.75,5.25,10,5.25,t)
                turn('brass',.5,13.5,.5,4,15,4,t)
                turn('enamel',1.25,15,1.25,3.25,16,3.25,t)
            elif school==4:
                turn('marbling',2,2,2,5,8.75,5,t)
                turn('marbling',1.5,8.75,1.5,5.5,10.5,5.5,t)
                turn('brass',1,13.5,1,4,14.25,4,t)
                turn('inlay4',1.5,14.25,1.5,3.5,15,3.5,t)
            else:
                turn('blackstone',2,2,2,5,10.5,5,t)
                turn('moonstone',1.875,5.25,1.75,5.125,7.25,5.25,t)
                turn('electrum',.5,13.5,.5,3.5,15,3.5,t)
                turn('roseglass',1.25,15,1.25,2.75,16,2.75,t)
        if v==6:
            for x in [0,13]:
                box('blackstone',x,13.5,5,x+3,28,11)
                box('electrum',x+.125,22,4,x+2.875,24,12)
                box('moonstone',x,29,6,x+3,31,10)
            box('azimuth',3,15,7,13,28,9)
            box('electrum',.25,27,5.75,15.75,29,10.25)
    elif k=='rift_gate':
        # The threshold is two blocks high. Keep the centre line unobstructed.
        if v==0:
            slab('blackstone',16,0,2,14)
            slab('electrum',15,2,1,13)
            slab('threshold_low',10,3,13,4)
        else:
            slab('threshold_high',10,0,12,4)
            slab('electrum',10,12,1,7)
            slab('azimuth',4,10,6,9)
        for x in [0,13]:
            bottom=[3,0][v]
            box('blackstone',x,bottom,4,x+3,16,12)
            box('electrum',x+.5,bottom+.125,3,x+2.5,15.75,13)
            y=[4,11][v]
            box('moonstone',x+.125,y,2.875,x+2.875,y+1,13.125)
    elif k=='return_cache':
        slab('blackstone',16,0,2,13)
        slab('deepstone',14,2,6,12)
        slab('electrum',16,8,2,13)
        slab('nightstone',15,10,2,12.5)
        slab('deepstone',14,12,2,10)
        for x in [2,12]:
            box('electrum',x,1.75,1,x+2,11.75,15)
            box('electrum',x+.125,11.75,2,x+1.875,14.25,14)
        face('forged',5,5,6.25,14)
        face('brass',4,6,5,14.5)
        face('moonstone',2.25,7.25,2.25,15)
        face('heartglass',.75,6.5,1.375,15.5)
        slab('roseglass',3,14,.5,4)
    else:
        return None
    return parts
