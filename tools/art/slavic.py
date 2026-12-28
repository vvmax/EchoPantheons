"""The green court. Bark, hammered copper, milky flax, counted-thread sleeves."""
from math import cos,sin,pi,radians,degrees
from .geometry import Body
from .armory import sides,stamp,rivet,veles_staff,perun_axe,buckler,Grip
from .pigments import color
from .details import arm,steps,fist,hair,face,links,rim,ribbon,star,feather,wreath

def stitch(thread='wine',point='gilt',vertical=False):
    """Two interlocked stepped rhombi worked like counted-thread embroidery."""
    def draw(im,side):
        w,h=im.size
        for y in range(h):
            for x in range(w):
                i,j=(y,x) if vertical else (x,y)
                height=w if vertical else h
                u=abs(i%8-4);v=abs(2*j-height+1)
                if j==0 or j+1==height:ink=color(thread,2)
                elif u+v in (3,4):ink=color(thread,4)
                elif u<2 and v<=1:ink=color(point,5)
                else:continue
                im.putpixel((x,y),ink)
    return draw

def wheat(m,b,x,y,z,h,straw='linen',husk='gilt',angle=15):
    a=radians(angle)
    dx=h*sin(a);dy=h*cos(a)
    m.beam(b,(x,y,z),(x+dx,y+dy,z),.51,.49,straw)
    for i in range(6):
        s=(-1)**i;t=.51+i*.086
        m.box(b,(x+dx*t+s*.53,y+dy*t,z+.14),(1.14,h*.263,1.22),husk,(4,0,-angle-s*31),
              top=(.27,.39),style='hair',v=i%2)

def veles():
    m=Body('veles',49,1.48);b=m.box
    C=m.bone('chest',(0,18,0),'root',(10,-8,-3))
    H=m.bone('head',(0,33,1.63),C,(-8,8,1))
    b('root',(0,15,0),(15.75,9.3,10.38),'pine',top=.72,style='woven')
    b(C,(0,26,0),(17.96,16.78,11.38),'pine',bottom=.79,style='woven')
    b(C,(0,24,5.63),(6.1,14.61,1.48),'wine',top=(.73,1),painted=stitch('linen','gilt',True))
    b(C,(0,19.2,0),(16.01,4.35,11.9),'umber',style='leather')
    rivet(m,C,(-1.54,19.52,6.1),4.6,'copper','jade',8)
    Cape=m.bone('cloak',(0,33,-4),C,(8,0,0))
    b(Cape,(0,23.01,-6.67),(21.64,23.58,4.79),'fur',(1,0,0),bottom=(.89,.63),style='pelt')
    b(C,(0,33.16,-4.65),(17.92,5.51,7.77),"fur",(22,0,0),top=.76,style="pelt")
    for s,side in sides():
        steps(m,s,(s*4.29,16.41,0),8.36,(s*9-6,s*14,s*7,11),6.12,'hide','umber','copper',lacing=True)
        for j in range(3):
            b(Cape,(s*(1.71+3.46*j),14+j*2.15,-7.61),(5.44,15.77,3.83),'fur',(1,0,s*(6+j*3)),
              bottom=(.13,.37),style='pelt',v=j%2)
        b('root',(s*5.31,13.43,3.43),(7.81,10.08,5.78),'moss',(-9,s*10,s*13),top=(.78,.81),style='woven')
        b('root',(s*5,10,6.24),(7.23,3.13,1.18),'linen',(-9,s*10,s*13),painted=stitch())
        for j in range(2 if s>0 else 1):
            x=s*(6.7-j*4.36)
            b(C,(x,16-j*1.16,6.37),(4.32,5.49,4.19),'hide' if j==0 else 'linen',top=.64,bottom=.79,style='leather')
            b(C,(x,18.3-j*1.16,6.59),(3.18,1.03,3.92),'copper')
            b(C,(x,17.35-j*1.16,8.48),(1.52,2.1,1.12),'gilt')
        A,E,p=arm(m,s,C,(9.71*s,31,0),(7.15,7.63),(-16 if s<0 else -6,s*8,22*s),
                  (-53 if s<0 else -32,-s*16,-s*9),5.41,'fur','pine','copper',cuff=1.08)
        b(E,(s*9.71,19,0),(6.52,3.94,7.53),'linen',painted=stitch())
        b(A,(s*9.76,31.43,0),(9.84,8.28,12.41),'fur',(0,0,-s*11),top=.73,style='pelt')
        for j in range(4):
            b(A,(s*(6.59+j*1.99),31.07-j*.94,4.26),(4.33,9.53-j%2,5.91),'fur',
                (-12,0,s*21),bottom=.19,style='pelt',v=j%2)
        rivet(m,A,(s*8.46,30.96,7.38),3.12,'copper','jade')
        x,y,z=links(m,A,(s*8.46,29.13,7.43),3,1.43,'copper',s*.34,.27)
        b(A,(x,y,z),(2.57,3.48,1.96),'bone',bottom=.13)
        hand=fist(m,E,p,5.49,'skin',s=s,open=s>0)
        if s<0:veles_staff(m,m.grip(E,hand,(-5,9,13)),hand)
    # His horns belong to the heavy aurochs hide, the face underneath is human.
    face(m,H,(0,37.25,2.04),(11.64,10.71,10.41),'skin','bone','jade',style='stern')
    hair(m,H,(0,37,2.05),(11.67,10.62,10.54),'bone',12,bangs=False)
    b(H,(0,30.85,6.11),(11.63,9.27,6.37),'bone',(-19,0,-5),bottom=.59,style='hair')
    for i in range(-2,3):
        b(H,(i*2.14,29.01+.86*abs(i),9.16),(3.13,13.55-abs(i)*2.95,3.41),'bone',
          (-11-i*3,0,-i*9),bottom=.31,style='hair',v=i%2)
    b(H,(0,36.64,7.51),(2.39,4.01,3.17),'skin',top=.64,v=1)
    b(H,(0,41.55,.61),(15.4,8.51,13.57),'umber',(5,0,0),top=.82,style='pelt')
    b(H,(0,42,6.88),(7.21,4.67,6.81),'fur',(16,0,0),bottom=.78,style='pelt')
    b(H,(0,41.97,10.11),(6.32,2.99,2.32),'ink',bottom=.72)
    for s,side in sides():
        b(H,(s*3.43,34.24,9.11),(6.36,2.61,3.08),'snow',(0,0,-s*27),style='hair',v=1)
        b(H,(s*3.36,38.39,7.24),(5.82,1.51,1.36),'bone',(0,0,18*s),style='hair',v=2)
        b(H,(s*4.47,42,7.39),(2.04,1.56,1.03),'jade',(0,0,s*19))
        m.link(H,[(s*5.89,42.22,0,4.54,4.57),(s*10.44,42.56,1,3.11,3.36),
            (s*13.85,45.68,3.39,2.46,2.16),(s*14.19,50.34,6.27,.22,.35)],'bone')
        b(H,(s*9.63,42.44,.78),(1.97,4.66,4.72),'copper',(0,0,19*s))
    T=m.bone('tail_shadow',(5,15,-9),'root')
    m.link(T,[(5,15,-9,4.43,5.32),(14,12,-10,5.48,4.82),(19,18,-7,4.5,4.5),
        (16,26,-6,3.4,3.4),(19,32,-4,3.2,3.2),(18,36,-1,3.63,3.6)],'scale',style='scale',v=-1)
    b(T,(18,36.1,2.11),(5.21,4.11,8.39),'scale',(6,-11,0),bottom=.76,style='scale')
    for s,_ in sides():b(T,(18+s*1.82,36.66,5.57),(1.33,1.29,1.42),'sun')
    b(T,(17,34.63,6.49),(.41,.44,3.83),'wine',(9,0,0))
    # A cast shadow with the same eye and nose profile as the mantle snake.
    h=m.bone('wyrm_0',(0,12,0))
    b(h,(0,13.2,0),(12.71,9.13,15.4),'pitch',top=.72,style='scale')
    b(h,(0,12.15,5.02),(10.67,6.33,10.12),'scale',top=.74,style='scale')
    b(h,(0,7.53,4.76),(11.12,2.77,11.44),'bronze',(14,0,0),bottom=.57)
    for s,_ in sides():
        b(h,(s*4.77,14.74,6.14),(2.93,2.42,3.17),'sun')
        b(h,(s*4.36,16.33,5.73),(5.76,1.81,5.12),'verdigris',(6,0,s*21))
        b(h,(s*3.93,8.41,8.25),(1.98,5.23,1.84),'bone',(11,0,0),bottom=.12)
        m.beam(h,(s*4,15,0),(s*8,21,-8),3.14,3.31,'copper',top=.11)
    b(h,(0,8.06,11.32),(.68,.76,8.17),'scarlet',(-6,0,0))
    for j in range(1,10):
        part=m.bone('wyrm_'+str(j),(0,12,0))
        w=11.26-j*.51
        b(part,(0,12,0),(w,w*.79,13),'scale' if j%2 else 'pitch',top=.72,bottom=.78,style='scale')
        b(part,(0,12+w*.34,1),(w*.48,2.51,7.88),'bronze' if j%3==0 else 'verdigris',(13,0,0),top=.52)
    return m

def mokosh():
    m=Body('mokosh',53,1.77);b=m.box
    C=m.bone('chest',(0,21,0),'root',(1,12,-2))
    H=m.bone('head',(0,34,.5),C,(1,-16,4))
    # A red sarafan over a white underdress. Each gore has its own moving hem.
    b('root',(0,10.96,0),(17.96,18.86,14.61),'wine',top=(.56,.52),style='sash',v=-1)
    for i in range(12):
        t=i*pi/6;s=sin(t);c=cos(t)
        x=s*5.39;z=c*4.18
        P=m.bone('train_'+str(i),(x,19,z),'root',(-12*c,0,13*s))
        b(P,(x,11.02,z),(3.36,17.65,2.38),'wine' if i%2 else 'scarlet',
          (0,i*30,0),bottom=(1.87,1.23),style='sash')
        b(P,(x,2.93,z),(6.09,3.55,3.09),'bone',(0,i*30,0),painted=stitch(),v=1)
    b('root',(0,17.83,0),(12.47,6.43,9.78),'scarlet',top=.72,style='woven')
    b('root',(0,12.05,6.95),(9.18,15.77,1.74),'snow',(-15,0,-1),top=(.7,.85),painted=stitch('scarlet','copper',True),v=2)
    b('root',(0,6.14,8.64),(9.42,3.72,1.47),'wine',(-12,0,-1),painted=stitch('linen','snow'))
    b(C,(0,27,0),(10.53,13.32,7.64),'scarlet',bottom=(.79,.93),style='woven')
    b(C,(0,30.09,.61),(9.43,6.28,7.82),'bone',bottom=.87,painted=stitch(),v=2)
    b(C,(0,20.06,0),(10.99,4,8.46),'pine',style='sash',painted=stitch('linen','gilt'))
    b(C,(0,33.48,0),(6,3.55,5.51),'pale')
    b(C,(0,32.89,0),(8.39,1.63,7.24),'wine',style='sash')
    for s,side in sides():
        steps(m,s,(s*2.83,16,0),8,(7*s-4,s*6,s*3,8),4.3,'wine','hide','copper')
        m.beam(C,(s*.58,27.28,4.52),(s*5.27,32.47,3.02),1.46,1.43,'pine')
        for j in range(4):
            x=s*(.87+1.23*j)
            b(C,(x,28.28+.47*j,4.62-.14*j),(1.36,1.45,1.46),'gilt' if j==0 else 'scarlet',(0,0,45))
            b(C,(x,27+.57*j,4.74-.14*j),(1.13,1.05,1.11),'gilt')
        for j in range(3):
            x,y,z=links(m,C,(s*(3.46+j),19,4.27-j*.91),5+j%2,1.09,'gilt',s*(.6-.13*j),.28)
            b(C,(x,y,z),(1.59,2.72,1.29),'jade' if j==1 else 'copper',(0,0,9*s),bottom=.19)
        A,E,p=arm(m,s,C,(6.37*s,30.79,0),(6.53,7.31),
                  (-7 if s<0 else -35,-s*12,32*s),(-64 if s<0 else -73,s*13,-s*13),3.94,'bone','snow','scarlet')
        b(A,(6.36*s,29.28,0),(5.97,7.37,6.11),'snow',bottom=.81,painted=stitch('wine','pine'),v=2)
        b(E,(6.36*s,22.26,-1),(6.46,6.94,8.87),'bone',bottom=(.57,.79),style='woven',v=2)
        b(E,(6.36*s,18.69,0),(4.38,4.21,5.24),'wine',painted=stitch('linen','snow'))
        hand=fist(m,E,p,3.46,'fair',s=s,open=s>0)
        x,y,z=hand
        if s<0:
            W=m.grip(E,hand,(-6,13,22))
            b(W,(x,y-1,z),(1.15,21,1.11),'flax',bottom=.37,top=.57)
            for i in range(6):
                d=5.71-abs(i-2.5)*1.12
                b(W,(x,y-5.67+i*.98-1.6,z),(d,1.25,d),'linen' if i%2 else 'bone',(0,0,4))
            b(W,(x,y-7.73,z),(5.42,1.27,5.31),'copper',style='rim')
            b(W,(x,y+6.6,z),(2.28,4.26,2.28),'bronze',top=.36)
            b(W,(x,y+4.41,z),(3.28,1.26,3.22),'jade')
        else:
            spindle=m.grip(E,hand,(0,0,-9),'bobbin')
            for j in (-1,1):
                b(spindle,(x,y+2+j*1.93,z),(4.12,.93,4.05),'gilt',style='rim')
            b(spindle,(x,y+2,z),(3.61,3.74,3.68),'scarlet',style='sash')
    rivet(m,C,(0,19.93,4.57),3.99,'gilt','jade')
    face(m,H,(0,38.3,.57),(8.71,9.35,8.14),'fair','umber','pine',lip='wine')
    hair(m,H,(0,38.6,.65),(8.9,9.51,8.34),'umber',7,bangs=False)
    b(H,(0,42.38,.26),(10.54,2.48,9.99),'wine',style='sash',painted=stitch('linen','gilt'))
    b(H,(0,44.82,-.37),(15.75,8.45,5.86),'scarlet',(-12,0,0),top=(.82,.64),bottom=(.69,1),painted=stitch('linen'))
    b(H,(0,46.84,1.82),(7.53,7.53,2.96),'wine',(-13,0,45),painted=stitch('gilt','snow'))
    rivet(m,H,(0,47.41,3.39),4.07,'gilt','jade')
    for s,side in sides():
        b(H,(s*5.36,45.46,2.11),(2.22,10.06,3.58),'gilt',(-14,0,-s*27),top=(.6,.78))
        for j in range(6):
            b(H,(s*(1.09+j*1.23),51.77-.91*j,1.34+j*.17),(1.47,1.38,1.27),'snow',(0,0,45),v=2)
        for j in range(3):
            x,y,z=links(m,H,(s*(5.17+1.11*j),43.37+j*1.52,4.13-j*1.62),7+j*2,.94,'pearl',s*.1,-.02)
            b(H,(x,y,z),(1.73,2.45,1.57),'jade' if j==0 else 'gilt',bottom=.22)
        ribbon(m,H,(s*5.76,41,-3.78),20.01,4.82,'scarlet',s*13,hem='gilt',lean=-2.72)
    from .start_slavic import silk
    silk(m)
    return m

def stribog():
    from .armory import ritual_horn
    m=Body('stribog',49,1.56);b=m.box
    C=m.bone('chest',(0,20,0),'root',(-7,-16,3))
    H=m.bone('head',(0,35,0),C,(8,18,-6))
    b('root',(0,17.33,0),(11.3,6.53,7.63),'ocean',style='sash')
    b(C,(0,27.28,0),(12.47,15.46,8.58),'verdigris',bottom=.73,style='woven')
    b(C,(0,26.27,4.14),(5.11,12.41,2.1),'snow',(0,0,-13),painted=stitch('ocean','copper',True))
    b(C,(0,20.44,0),(11.14,3.83,8.94),'hide',style='leather')
    rivet(m,C,(-1.41,20.28,4.62),3.93,'copper','storm',7)
    K=m.bone('cloak',(0,32.5,-4),C,(15,0,-5))
    b(K,(0,25,-5.27),(19.35,18.48,4.97),'ocean',top=.72,style='sash')
    for s,side in sides():
        steps(m,s,(s*3.47,17.29,0),8.56,(s*14-3,13*s,7*s,10),4.61,'bone','umber','bronze',lacing=True)
        b('root',(s*5.26,14.4,1.14),(4.16,11,7.86),'ocean',(19,0,s*17),top=(.73,.65),style='sash')
        b(C,(s*6,32.77,0),(8.64,5.33,10.48),'ocean',(2,0,-s*16),bottom=.78,style='sash')
        rivet(m,C,(s*5.57,32.71,5.37),3.84,'copper','ice')
        for j in range(3):
            x=s*(2+j*3.31)
            m.link(K,[(x,24.3,-4.76,4.99,3.57),(x+3,14+j*2,-6.11,5.42,3.61),
                      (x+10,9+j*2,-10.51,4.26,2.62),(x+16,12+j*4,-16,.34,.27)],
                   ('ocean','verdigris','snow')[j],style='sash')
        A,E,p=arm(m,s,C,(7.29*s,31.87,0),(7.11,7.4),(-12 if s<0 else -35,-s*17,29*s if s<0 else 52),
                  (-46 if s<0 else -27,6*s,-s*19),4.34,'ocean','snow','copper')
        b(A,(s*7.29,28.67,0),(6.16,8.35,7.67),'verdigris',top=.69,style='sash')
        b(E,(s*7.29,21.11,-.71),(5.12,5.37,7.43),'bone',bottom=.76,painted=stitch('ocean'),v=2)
        b(E,(s*7.29,18.7,0),(4.51,3.62,5.16),'bronze',style='rim')
        hand=fist(m,E,p,4.15,'fair',s=s,open=s>0)
        if s<0:ritual_horn(m,m.grip(E,hand,(-5,18,-13)),hand,1.07)
        else:
            x,y,z=hand
            for j in range(3):
                feather(m,E,(x+1,y+1,z+j-1),(x+6+j,y-4-j*2,z+2*j),1.48,'snow',light='ice')
    b(C,(0,34,.5),(7,4.6,7.13),'fair')
    face(m,H,(0,39.17,.77),(9.71,9.78,9.58),'fair','iron','storm',style='stern')
    b(H,(0,39.09,5.81),(1.96,4.34,2.69),'skin',top=.66,v=1)
    b(H,(0,35.63,4.79),(9.47,6.12,5.28),'snow',(-7,0,9),bottom=.73,style='hair',v=2)
    b(H,(0,41.02,-1.79),(10.81,10.54,8.37),'snow',(-18,0,0),style='hair',v=1)
    # Whiskers and crest swept out towards the same leeward side as the train.
    for i in range(-2,3):
        m.link(H,[(i*1.98,36.64,6.33,2.74,2.24),(i*1.78+1.91,31.22+i*.34,8.33,2.9,2.76),
               (i*1.21+6.71,27.37+i*.69,10.22,2.12,1.94),(12+i*1.15,27.36+i,9.31,.2,.29)],
               'snow',style='hair',v=1+i%2)
        b(H,(i*2.26+2.42,44.88,-1.23),(3.3,6.05+(.7*i),11.63),'snow',(-32,-22,-48),
          top=(.27,.53),style='hair',v=1+i%2)
    for s,side in sides():
        b(H,(s*3.47,40.86,5.39),(5.44,1.15,1.53),'snow',(0,0,s*19),style='hair',v=2)
        b(H,(s*3.54,37.05,7.38),(7.01,2.12,2.51),'snow',(-6,0,s*14),bottom=.64,style='hair',v=2)
        for j in range(3):
            b(H,(s*(5.14+j*.76)+.34*j,39.19+j*.74,-2.36),(2.93,2.64,12.37+j*1.99),'snow',
              (-8-j*9,-11-s*(4+j*5),0),top=.66,style='hair',v=1+j%2)
    b(H,(0,42.57,1.26),(10.78,1.1,10.4),'copper')
    rivet(m,H,(0,42.7,6.67),2.72,'bronze','storm')
    # Two incomplete spiral gusts, thinner than his boots.
    for j in range(2):
        pts=[]
        for i in range(9):
            a=pi*(.26*i+.56*j);r=9.51+i*.89
            pts.append((sin(a)*r,3+1.25*i+j*3.42,-cos(a)*r,.62+i*.07,.57+i*.08))
        m.link('root',pts,'snow' if j==0 else 'ice')
    return m

def sun_wheel(m):
    """The shield's diamond and eight teeth open into a two-sided pinwheel.
    Empty space between the spokes survives the foreshortened side view."""
    y=80
    k=m.bone('omen_wheel',(0,y,0))
    rim(m,k,(0,y,0),9.48,1.76,3.83,'bronze',count=16)
    rim(m,k,(0,y,0),8.35,1.23,4.15,'sun',count=16)
    for i in range(8):
        a=pi*.25*i
        def ray(d,t=0,z=0):return d*sin(a)+t*cos(a),y+d*cos(a)-t*sin(a),z
        reach=17.64-i%2*2.88
        m.beam(k,ray(8.91),ray(reach,1.32),4.12,3.66,'gilt',top=(.12,.52),v=1)
        m.beam(k,ray(8.34,-3.07),ray(12.37,-3.28),1.85,1.83,'ember',top=.18)
        m.beam(k,ray(2.12),ray(8),2.82,2.77,'ember',top=.48)
        for side in (-1,1):
            m.beam(k,ray(8.74,.01,side*1.94),ray(reach-.59,1.32,side*1.03),2.38,.88,'sun',top=.12,v=1)
    m.box(k,(0,y,0),(7.81,7.81,4.94),'gilt',(0,0,45))
    m.box(k,(0,y,0),(5.5,5.5,5.68),'ember',(0,0,45))
    m.box(k,(0,y,0),(3.79,3.79,6.53),'sun',(0,0,45),style='flat',v=2)

def harvest_moon(m):
    """The reaper's sickle becomes a crescent with rye in its open arc."""
    y=80
    k=m.bone('omen_harvest',(0,y,0))
    # Thicken the heel and run the white cutting edge to a fine point.
    arc=[(-1.41,-11.1,3.2),(-9.13,-7.76,4.46),(-11.47,.66,5.38),
         (-8.19,8.3,4.16),(-1.93,11.67,3),(5.17,10.36,1.38),(10.56,6.36,.13)]
    for i,((x,h,w),(u,v,n)) in enumerate(zip(arc,arc[1:])):
        m.beam(k,(x,y+h,0),(u,y+v,0),w,2.84,'gilt',top=(n/w,.72),v=1)
        for s in (-1,1):
            m.beam(k,(x*(1+.022*w),y+h*(1+.022*w),s*1.47),
                   (u*(1+.022*n),y+v*(1+.022*n),s*1.47),w*.52,.74,'sun',top=(n/w,.92),v=1)
    m.beam(k,(-4.73,y-11.81,0),(12.47,y-8.37,0),2.58,2.74,'wine',style='sash')
    for s in (-1,1):
        m.box(k,(4.5+7*s,y-9.96+1.43*s,0),(2.44,4.31,4.06),'gilt',(0,0,11))
    for j in range(3):
        a=radians(-14+24*j)
        def ear(d,side,z=0):return 2.26+sin(a)*d+side*cos(a),y-9+cos(a)*d-side*sin(a),z
        m.beam(k,ear(0,0),ear(15,0),.82,.77,'ember')
        for n in range(5):
            s=(-1)**n;d=5.1+n*2.05
            m.beam(k,ear(d-.47,0),ear(d+3.46,s*2.01),2.06,2.54,'sun' if n%2 else 'gilt',top=.27,v=1)
    m.box(k,(2,y-9.85,0),(4.31,4.31,4.47),'ember',(0,0,45))
    m.box(k,(2,y-9.85,0),(2.73,2.73,4.94),'sun',(0,0,45),v=1)

def dazhbog():
    m=Body('dazhbog',51,1.52);b=m.box
    C=m.bone('chest',(0,20,0),'root',(3,16,2))
    H=m.bone('head',(0,35,.76),C,(-5,-19,-2))
    b('root',(0,17.73,0),(12.47,6.53,8.32),'wine')
    b(C,(0,27,0),(13.78,14.56,8.77),'bronze',bottom=.74,style='rivet')
    b(C,(0,30.77,.5),(15.27,8.33,9.26),'gilt',bottom=.74,style='panel')
    b(C,(0,34,.5),(8.44,4.91,7.44),'wine',top=.72,style='sash')
    b(C,(0,21.14,0),(12.82,3.54,8.94),'wine',painted=stitch('linen','gilt'))
    star(m,C,(0,29.3,5.3),4.97,'bronze','sun')
    b('root',(0,14.46,4.6),(5.85,11.02,1.41),'snow',(-7,0,3),bottom=(.76,.81),style='sash',v=2,
      painted=stitch('scarlet','gilt',True))
    for j in range(3):b(C,(0,23.28+j*1.41,0),(12.14+.52*j,1.24,9.62+.23*j),'gilt',style='rim')
    halo=m.bone('halo',(0,39.6,-6.76),C)
    rim(m,halo,(0,39.6,-6.86),10.18,1.48,2.1,'gilt',count=16)
    rim(m,halo,(0,39.6,-6.96),8.65,1.1,1.7,'ember',count=16)
    for j in range(16):
        a=j*pi/8
        m.beam(halo,(sin(a)*10.33,39.6+cos(a)*10.33,-6.73),
               (sin(a)*(13.54-j%2),39.6+cos(a)*(13.54-j%2),-7.44),
               1.77,1.72,'sun' if j%2==0 else 'gilt',top=.14)
    K=m.bone('cloak',(0,33,-4),C,(10,0,5))
    b(K,(0,21.2,-6.3),(16.21,24.79,4.12),'wine',top=.78,style='woven')
    b(K,(0,11,-6.93),(16.56,5.42,3.41),'bone',painted={'back':stitch('scarlet','gilt')},v=1)
    for s,side in sides():
        steps(m,s,(3.56*s,18.16,0),9.25,(-7+s*11,8*s,9*s,13),5.24,'linen','hide','bronze','gilt')
        for j in range(3):
            b('root',(s*(4.67+j*.38),18.6-j*1.75,0),(4.14+j*.71,3.17,9.53),'bronze' if j%2 else 'gilt',
              (3,0,s*13),top=(.82,.88),style='rivet')
        wheat(m,C,4.83*s,26.06,5.47,7.26,angle=s*8)
        ribbon(m,K,(s*6.4,31,-6),24.27,4.03,'scarlet',s*16,hem='gilt')
        A,E,p=arm(m,s,C,(8.03*s,32.14,0),(7.28,7.43),(-9 if s<0 else -26,s*13,s*19),
                  (-44 if s<0 else -58,-s*4,-s*12),4.37,'wine','bronze','gilt')
        for j in range(2):
            b(A,(s*8.01,32.21-2.05*j,0),(7.82,4.59,8.33),'gilt' if j==0 else 'bronze',top=.71,style='panel')
        rivet(m,A,(s*8.37,31.43,4.33),2.73,'bronze','sun')
        b(E,(8.03*s,20.86,1.57),(4.76,6.65,3.04),'gilt',bottom=(.61,.71),style='panel')
        hand=fist(m,E,p,4.43,'hide','gilt',s)
        if s<0:
            W=m.grip(E,hand,(-5,-8,12))
            g=Grip(m,W,hand)
            g.haft(-20.02,16.56,'hide','bronze',1.45)
            g.box(0,20.17,0,4.97,7.36,1.87,'gilt',top=(.44,.68),bottom=(.41,.7))
            g.box(0,25.89,0,2.34,6.54,1.58,'snow',top=.07,v=1)
            g.box(0,21.6,1,1.1,8.45,.77,'sun',top=.13)
            for i,_ in sides():
                g.bar((.45*i,16,0),(4.1*i,21.94,0),1.53,1.81,'bronze',top=.16)
            ribbon(m,W,g.p(.87,15,0),9.84,2.57,'scarlet',28,hem='gilt')
        else:
            W=m.grip(E,hand,(0,15,-9),'shield')
            buckler(m,W,hand,9.13,'wine','gilt','sun',school='sun')
    face(m,H,(0,40.46,.75),(9.73,9.81,8.92),'fair','flax','sun',style='watch',lip='skin')
    hair(m,H,(0,40.37,.64),(9.81,9.85,8.99),'flax',13,curl=9,bias=1)
    b(H,(0,43.04,.92),(10.67,1.7,9.84),'scarlet',painted=stitch())
    rivet(m,H,(0,43.16,6.13),3.49,'bronze','sun')
    for s,side in sides():
        for j in range(3):
            b(H,(s*(4.17+j*.79),41.72-j*1.66,1.49-j*.89),(2.97,7.9-j,4.35),'flax',
              (29,0,s*(7+j*7)),bottom=.37,style='hair',v=j%2)
        b(H,(s*4.77,42.68,4.37),(1.54,2.18,1.58),'gilt',(0,0,s*18))
    sun_wheel(m)
    return m

def perun():
    m=Body('perun',51,1.51);b=m.box
    C=m.bone('chest',(0,20,0),'root',(8,23,1))
    H=m.bone('head',(0,36,1.1),C,(-9,-25,-2))
    b('root',(0,17,0),(15.71,7.44,10.64),'pitch')
    b(C,(0,27,0),(18.46,15.77,11.02),'iron',bottom=.74,style='scale')
    b(C,(0,31.48,.78),(18.79,8.48,11.68),'steel',bottom=.84,style='panel')
    b(C,(0,34,.21),(12.48,5.51,9.97),'ocean',style='sash')
    b(C,(0,20,0),(15.39,4.76,11.76),'umber',style='leather')
    rivet(m,C,(-1,20.18,6.41),4.13,'gilt','storm',8)
    b('root',(0,13.63,6.51),(6.13,10.69,1.51),'ocean',(-7,0,-12),style='sash',
      painted=stitch('gilt','storm',True))
    # A fork of storm-split heartwood is suspended in the mantle. Chips lift under charge.
    K=m.bone('cloak',(0,32,-4),C,(12,0,-5))
    b(K,(0,22,-6.43),(19.76,23.96,4.1),'ocean',top=.72,style='woven')
    fork=m.bone('oak',(0,25,-6.4),C)
    b(fork,(0,25.89,-7.16),(5.85,13.07,5.44),'bark',bottom=.56,style='wood')
    for s,side in sides():
        m.link(fork,[(0,28,-7,4.91,4.33),(s*9,37,-9,4.41,4.33),
              (s*11.37,44.82,-10,3.55,3.41),(s*16.71,52.79,-13,1.11,1.13)],'bark',style='wood')
        m.link(fork,[(s*10.15,41.49,-9.41,3.84,3.41),(s*18.31,43.97,-9.23,2.44,2.37),
              (s*24.57,50.02,-8.01,.31,.32)],'bark',style='wood')
        b(fork,(s*20.55,44.48,-9.13),(6.74,2.08,2.34),'bark',(0,0,s*7),style='wood')
        b(fork,(s*11.37,47.41,-10.51),(2.14,6,2.32),'bark',(0,0,s*18),top=.52,style='wood')
        b(fork,(s*14.23,43.41,-9.42),(2.23,4.27,4.25),'gilt',(0,0,s*21))
        m.link(fork,[(s*15.76,51.57,-11.71,.41,.37),(s*19.06,50.56,-8.22,.91,.93),
                (s*16.47,47.96,-8.33,.81,.76),(s*21.36,46.24,-7.44,.32,.41)],'storm')
        steps(m,s,(s*4.77,17.69,0),9.44,(s*15-9,11*s,14*s,16),6.37,'pitch','iron','gilt','steel')
        for j in range(3):
            b('root',(s*(5.34+j*.69),17.81-j*2.08,.23),(6.51,4.28,10.87),'iron',
              (-5,s*6,s*17),top=(.83,.91),style='rivet',v=j%2)
            b(C,(s*(3.74+.44*j),23.48+j*1.94,4.66),(7.86,3.11,2.09),'iron',
              (0,0,s*9),style='panel',v=j%2)
        m.beam(C,(0,28.22,6.64),(s*8.15,33.42,5.39),1.69,1.72,'gilt')
        for j in range(2):
            b(C,(s*(3.67+j*2.52),32+j*1.68,6.21),(1.57,3.17,1.77),'bronze',(0,0,s*34))
        A,E,p=arm(m,s,C,(s*10.81,31.84,0),(7.22,8.22),(-13 if s<0 else -35,s*14,s*31),
            (-39 if s<0 else -49,-s*13,-s*13),6.31,'ocean','steel','gilt')
        for j in range(3):
            b(A,(s*(10.61+j*.84),34.45-2.27*j,0),(9.63-j*.68,4.49,11.82-j*.74),
              'steel' if j!=1 else 'iron',(0,0,-s*8),top=.73,style='rivet')
        b(A,(s*10.81,33.53,0),(10.02,1.22,12.31),'gilt',(0,0,-s*8))
        b(E,(s*10.81,20.64,2.14),(6.24,6.64,3.46),'iron',bottom=.79,style='panel')
        rivet(m,E,(s*10.81,20.99,4.06),2.77,'bronze','storm')
        hand=fist(m,E,p,5.43,'umber','iron',s)
        if s<0:perun_axe(m,m.grip(E,hand,(-5,17,22)),hand)
        else:
            W=m.grip(E,hand,(0,24,7),'shield')
            buckler(m,W,hand,10.94,'bark','steel','storm')
            x,y,z=hand
            for j in range(4):
                t=pi/2*j+pi/4
                b(W,(x+sin(t)*5.97,y+cos(t)*5.97,z+3.74),(1.63,7.52,1.37),'bronze',(0,0,-45-90*j),style='rivet')
    star(m,C,(0,28.42,7.17),3.37,'gilt','storm')
    face(m,H,(0,40.93,1.44),(10.93,10.87,9.67),'skin','steel','storm',style='snarl',scar=True)
    b(H,(0,40.36,6.32),(2.22,3.81,2.8),'skin',top=.75,v=1)
    hair(m,H,(0,41,1.34),(11.09,11.01,9.91),'snow',13,bangs=False,curl=11,bias=2)
    b(H,(0,44.74,1.66),(12.36,2.46,10.97),'iron',style='rivet')
    rivet(m,H,(0,44.71,7.63),2.75,'gilt','storm')
    b(H,(0,36,4.84),(8.64,5.13,5.23),'snow',bottom=.65,style='hair',v=2)
    for s,side in sides():
        b(H,(s*3.47,42.59,6.56),(5.42,1.62,1.37),'snow',(0,0,s*21),style='hair',v=2)
        m.link(H,[(s*.2,38.39,8.44,2.69,2.91),(s*5.42,37.08,8.51,2.93,2.62),
                 (s*7.61,33.66,8.85,1.84,2.07),(s*6.37,30.47,8.57,.31,.63)],'flax',style='hair',v=1)
        for j in range(3):
            b(H,(s*(4.97+j*.79),41.33-j*.55,-1.69-j),(3.43,6.12,8.82),'snow',
              (19,17*s,s*(23-j*23)),bottom=(.67,.43),style='hair',v=j%2+1)
    from .start_slavic import grove
    grove(m)
    return m

def toadstool(m,b,loc,size,tilt=0,mat='rust'):
    x,y,z=loc
    m.box(b,loc,(size*.42,size*.9,size*.46),'bone',(0,0,tilt),top=.72,v=2)
    top=(x-size*.41*sin(radians(tilt)),y+size*.41,z)
    m.box(b,top,(size*1.41,size*.71,size*1.26),mat,(0,0,tilt),top=(.48,.57),style='ash',
        painted=stamp('.++.../....+./..+...','snow'))
    m.box(b,(top[0],top[1]+size*.31,z),(.23*size,size*.12,.34*size),'snow',(0,0,tilt),v=2)
def sprig(m,b,pivot,s,size=1,leaf='leaf'):
    x,y,z=pivot
    for j in range(3):
        m.box(b,(x+s*(j*.64+1)*size,y+(1-j*1.03)*size,z-j*.66*size),
              (2.31*size,4.27*size,2.1*size),leaf,(0,0,-s*(31+j*42)),
              top=.12,bottom=.58,style='pelt',v=1-j%2)

def leshy():
    m=Body('leshy',52,1.51);b=m.box
    C=m.bone('chest',(0,16,0),'root',(14,-7,-4))
    H=m.bone('head',(0,31,3),C,(-14,6,6))
    b('root',(0,16,0),(13.72,7.77,9.23),'bark',top=.72,style='wood')
    b(C,(0,24,0),(16.64,17.74,11.73),'umber',bottom=(.6,.67),style='wood')
    b(C,(0,32.1,-3.96),(19.11,9.66,9.82),'moss',top=(.71,.89),style='pelt')
    for s,side in sides():
        x=4.88*s
        L=m.bone(side+'_leg',(x,15,0),'root',(-12+s*14,9*s,12*s))
        K=m.bone(side+'_knee',(x,8,1.42),L,(17,0,-6*s))
        b(L,(x,11.79,0),(6.36,9.2,6.43),'umber',bottom=.67,style='wood')
        b(K,(x,5.43,.32),(5.12,8.48,5.98),'bark',bottom=1.28,style='wood')
        for j in range(3):
            m.sole(K,(x,1.42,0),(0,1.77,2.09),(3.91,3.54,10.28),'bark',yaw=28*(j-1)+s*11,top=(.68,.54),style='wood')
            b(K,(x+s*1.94,8+j*.92,1.16),(3.38,4,4.21),'moss',(6,0,-s*(12+j*12)),top=.38,style='pelt')
        for j in range(4):
            b(C,(s*(3.46+j*2.44),29.17-.52*j,-2+j),(4.34,14+j,8.14),'bark',
              (-8,0,-s*(9+j*12)),bottom=(.71,.62),top=(.52,.76),style='wood',v=j%2-1)
            b(C,(s*(3.6+j*2.93),32.3-j*.17,-2+j),(6,6.5,8.14),'moss',
              (-9,0,-s*(12+j*12)),top=.66,style='pelt')
            ribbon(m,C,(s*(5.68+j*1.82),31.43,4),13.51-j%2*4.77,2.72,'pine',4*s+j*3,lean=.7)
        A,E,p=arm(m,s,C,(s*10.36,29.89,.32),(9.83,9.83),(-7 if s<0 else 6,9*s,s*19),
            (-42 if s<0 else -26,-s*6,-s*9),5.24,'umber','bark')
        b(E,(s*11.87,14.93,-1.13),(4.37,10.36,5.47),'moss',(13,0,s*8),bottom=.57,style='pelt')
        sprig(m,A,(s*13,23.72,1.13),s,1.29)
        hand=fist(m,E,p,4.48,'bark',s=s,open=s>0)
        if s<0:
            W=m.grip(E,hand,(-5,12,12))
            x,y,z=hand
            m.link(W,[(x,y-12.31,z,3.8,3.71),(x,y-5,z,1.87,1.77),(x,y+11,z,2.1,2.03),
                (x-4,y+17,z,3.13,3.03),(x-2,y+24,z,1.68,1.77),(x+3,y+26,z,.6,.54)],'bark',style='wood')
            m.beam(W,(x-4,y+17,z),(x-9,y+22,z),2.63,2.59,'bark',top=.48,style='wood')
            sprig(m,W,(x-8.73,y+22,z),-1,1.37)
            toadstool(m,W,(x-4.9,y+23,z),3.24,21)
            b(W,(x-1.19,y+18,z+.33),(3.23,4.18,3.1),'jade',(0,0,22),top=.52,bottom=.37)
        else:
            for B in (m.bone('thorn',hand,E),m.bone('loosed',(0,8,0))):
                x,y,z=m.bones[B][1]
                b(B,(x,y-.94,z),(2.63,11.87,2.44),'bark',bottom=.53,style='wood')
                b(B,(x,y-8.42,z),(3.58,6.11,3.73),'bone',bottom=.06)
                for j in (-1,1):
                    b(B,(x+j*1.63,y+3.26,z),(1.73,6.41,1.47),'leaf',(0,0,-29*j),top=.16)
                b(B,(x,y-5.73,z),(3.74,2.28,3.91),'jade',bottom=.75)
    b(H,(0,36.69,3.92),(12.47,12.33,10.8),'bark',bottom=.83,style='wood')
    b(H,(0,36.59,8.53),(10.67,6.14,3.12),'umber',bottom=(.73,.91),v=-1)
    b(H,(0,35.81,10.69),(2.83,5.69,4.82),'bark',(-25,0,-5),top=.54,style='wood',v=1)
    b(H,(0,41.41,2.69),(14.77,6.58,12.41),'moss',top=.72,style='pelt')
    eyes=m.bone('true_pin',(0,37.22,10.29),H)
    for s,side in sides():
        b(eyes,(s*3.13,37.22,10.29),(2.48,1.73,.94),'jade',(0,0,s*9))
        b(H,(s*3.76,38.91,10.18),(6.51,2.33,2.61),'moss',(0,0,s*19),style='pelt')
        m.link(H,[(s*4.6,40,1.07,3.62,3.67),(s*10.67,43.72,0,2.6,2.49),
                  (s*13.8,49-s*1.83,-3,1.74,1.91),(s*19,52-s*1.1,-3,.41,.42)],'bark',style='wood')
        m.beam(H,(s*11.77,45,-1),(s*17.09,45.83,1.22),1.69,1.69,'bark',top=.39,style='wood')
        sprig(m,H,(s*13.78,49-s*1.83,-3),s,1.35)
        sprig(m,H,(s*17.09,45.83,1.22),s,.79)
        for j in range(3):
            m.link(H,[(s*(1.14+2.01*j),33.7,9,2.99,3.97),(s*(1.34+2.47*j),30+j*.66,11.64,2.66,2.62),
                 (s*(2.61+j*2.74),25.54+2*j,12.21,1.51,1.68),(s*(1.2+j*3.42),21+j*3.13,10,.37,.31)],
                  'moss' if j==1 else 'bark',style='wood',v=1)
    for x,y,z,size,t in [(-4,44,4,3.47,19),(1,45.17,3,5.44,-7),(5.13,43.16,4.33,3.1,-19)]:
        toadstool(m,H,(x,y,z),size,t)
    toadstool(m,C,(10,35.21,-.51),4.47,-13)
    toadstool(m,C,(14.17,33.51,1.34),2.94,-42)
    return m

def forest_lesser():
    m=Body('forest_lesser',29,2.12);b=m.box
    C=m.bone('chest',(0,6,0),'root',(4,10,0))
    H=m.bone('head',(0,13,1.21),C,(1,-15,-7))
    b(C,(0,10,0),(8.64,9.43,6.66),'bark',top=.65,style='wood')
    b(H,(0,18.64,.77),(14.4,11.15,11.64),'bark',bottom=(.73,.78),style='wood')
    b(H,(0,22.94,.76),(15.77,5.42,13.54),'moss',top=(.77,.84),style='pelt')
    b(H,(0,17.94,5.81),(9.86,7,3.71),'umber',bottom=(.76,.81))
    b(H,(0,16.69,7.81),(1.6,.81,1.01),'ink')
    for s,side in sides():
        b(H,(s*2.69,18.4,7.87),(2.12,3.01,1.68),'sun',top=.79)
        b(H,(s*5.36,17.35,6.34),(2.24,6.82,2.89),'bark',(0,0,-s*16),bottom=.62,style='wood')
        sprig(m,H,(s*6.92,20.07,0),s,1.18)
        A=m.bone(side+'_arm',(s*3.42,12,0),C,(6*s,0,28*s))
        m.beam(A,(s*3.43,12,0),(s*4.87,6,3),1.93,2.16,'bark',style='wood')
        for j in range(3):
            m.beam(A,(s*4.87,6,3),(s*5.1,3.44,2+j*1.56),1.04,1.13,'bark',top=.64,style='wood')
        L=m.bone(side+'_leg',(s*2.41,8,0),'root',(s*11,0,s*4))
        b(L,(s*2,4.88,0),(3.49,5.71,3.61),'umber',style='wood')
        m.sole(L,(s*2,1.41,0),(0,1.62,.45),(4.27,3.24,6.33),'bark',yaw=s*17,top=.76)
        sprig(m,C,(s*1.46,12,3.09),s,1.12)
    b(H,(-1,26,0),(1.31,5.38,1.67),'pine',(0,0,12))
    sprig(m,H,(-1.32,28,0),-1,1.24)
    sprig(m,H,(-1.23,26.99,0),1,.88)
    toadstool(m,H,(4.21,25.39,3.32),2.62,-17)
    m.group('sapling')
    from .changes import herd
    herd(m)
    return m

def vodyanoy():
    m=Body('vodyanoy',39,1.56);b=m.box
    C=m.bone('chest',(0,12,0),'root',(9,15,-3))
    H=m.bone('head',(0,25.79,4.35),C,(-8,-11,4))
    # A sagging belly, a millstone trailed by its chain and split fan fins.
    b('root',(0,12.13,0),(18.52,10.17,14.12),'scale',bottom=.72,style='scale')
    b(C,(0,18.42,.09),(20.79,16.81,15.64),'scale',top=(.82,.78),style='scale')
    b(C,(0,16.48,5.24),(20.98,15.16,15.96),'verdigris',bottom=.72,top=.89,v=1,style='scale')
    b(C,(0,17.92,12.61),(12.47,11.38,4.66),'undead',(6,0,0),bottom=.57,top=.74,style='scale',v=2)
    T=m.bone('tail',(0,12,-5.66),'root',(0,-20,0))
    m.link(T,[(0,12,-5,9.12,8.17),(0,7.77,-15,6.51,6.72),(0,6,-23,3.98,4.46)],'scale',style='scale')
    for s,side in sides():
        feather(m,T,(.29*s,6,-22),(s*8.46,10,-32),6.37,'verdigris',light='ice')
        steps(m,s,(s*5.79,10.73,0),5.41,(-19+s*11,14*s,s*11,24),6.66,'scale','verdigris',toe=s*23)
        b('root',(s*7.31,11.14,4.24),(5.09,7.58,9.44),'ocean',(-16,s*9,s*18),top=(.79,.66),style='sash')
        A,E,p=arm(m,s,C,(10.13*s,23.81,0),(7.13,7.44),(-36 if s<0 else -21,-7*s,s*36),(-38 if s<0 else -58,s*13,-s*4),
                  6.28,'scale','verdigris',cuff=1.09)
        b(A,(10.78*s,23,0),(7.65,7.53,8.21),'scale',top=(.72,.88),style='scale',v=1)
        for j in range(3):
            feather(m,E,(11.36*s,14.26-j*2.33,-2.62),(s*(17.29-1.11*j),19.43-3.23*j,-5.29),3.29,'scale',light='ice')
        hand=fist(m,E,p,5.46,'verdigris',s=s,open=s<0)
        if s>0:
            W=m.grip(E,hand,(-6,16,-14),'millstone')
            x,y,z=links(m,W,hand,4,1.79,'iron',0,.56)
            rim(m,W,(x,y-.85,z),4.46,3.16,3.36,'basalt',alt='iron')
            for j in range(4):
                t=pi*.5*j
                b(W,(x+sin(t)*4.41,y-.85+cos(t)*4.41,z+1.63),(1.72,1.75,1.14),'verdigris',(0,0,j*90))
        else:
            for j in range(3):b(E,(-11,9.9+j*1.52,0),(7.84,1.44,9.42),'iron',(8,0,j*7),style='rivet')
    b(H,(0,30.74,4.89),(15.44,11.84,11.51),'verdigris',top=(.76,.94),style='scale',v=1)
    b(H,(0,27.12,8.41),(14.89,6.91,8.87),'scale',bottom=.76,style='scale')
    b(H,(0,28.49,12.39),(12.07,1.32,2.52),'ink')
    b(H,(0,30.28,12.96),(4.38,3.92,4.52),'verdigris',top=.72)
    b(H,(0,35.81,2.14),(10.97,2.56,9.46),'pine',(-11,0,6),top=.72)
    for i in range(-3,4):
        b(H,(i*1.61,23.61+abs(i)*.78,12.8),(2.72,12.42-abs(i)*2.34,3.31),'pine' if i%2 else 'moss',
          (-17,i*2,i*11),bottom=.16,style='pelt')
    for s,side in sides():
        b(H,(s*4.12,32.42,10.41),(4.57,4.46,3.29),'scale',top=.82)
        b(H,(s*4.12,32.33,12.29),(2.62,2.49,1.39),'sun',painted=stamp('.._../.._../.._..'))
        b(H,(s*4.64,34.06,11.53),(6.13,1.67,2.31),'moss',(0,0,s*21),style='pelt')
        for j in range(4):feather(m,H,(s*6,33-j*1.66,6),(s*(13.41-j*.79),37.42-j*3.89,2),3.69,'verdigris',light='ice')
        m.link(H,[(s*1.82,30,14,1.51,1.51),(s*8.53,27.33,16.42,1.16,1.19),
              (s*12.98,29.3,15.71,.66,.72),(s*14.69,32.67,14,.32,.32)],'moss')
    for j in range(5):
        a=j*2*pi/5
        b(H,(-3+sin(a)*1.78,37.32,.93+cos(a)*1.79),(2.62,1.91,2.78),'blush',(0,72*j,0),top=.48,v=2)
    b(H,(-3,37.97,1),(2.26,1.86,2.71),'sun',top=.64)
    links(m,C,(-12,25,-1),7,1.86,'iron',.28,-1)
    from .start_slavic import reed
    reed(m)
    return m

def poludnitsa():
    m=Body('poludnitsa',54,1.63);b=m.box
    C=m.bone('chest',(0,21,0),'root',(7,-19,5))
    H=m.bone('head',(0,35,1.1),C,(-2,17,-16))
    b(C,(0,27,0),(9.15,13.41,6.96),'bone',bottom=.71,style='woven',v=2)
    b(C,(0,20.65,0),(8.44,3.4,6.64),'wine',painted=stitch('gilt','bone'))
    b(C,(0,34,.43),(5.93,4.6,5.31),'pale')
    b('root',(0,11.39,0),(13.69,20.16,11.59),'snow',top=(.46,.51),style='woven',v=1)
    for i in range(9):
        a=i*pi*2/9;s=sin(a);c=cos(a)
        P=m.bone('train_'+str(i),(s*3.54,20,c*3.18),'root',(-12*c,0,12*s+4))
        b(P,(s*3.54,12,c*3.18),(3.36,17.66-i%3,2.46),'bone',
          (0,i*40,0),bottom=(1.87,.94),style='woven',v=1+i%2)
        b(P,(s*3.54,4.41+i%3*.39,c*3.18),(5.94,1.13,2.64),'linen',(0,i*40,0))
    for s,side in sides():
        steps(m,s,(s*2.1,17.83,0),9.16,(-6+11*s,s*9,2*s,11),3.64,'bone','pale')
        A,E,p=arm(m,s,C,(s*5.64,31.22,0),(7.26,8.46),(-11 if s<0 else -28,s*10,s*23),(-23 if s<0 else -57,-s*11,0),
            3.14,'bone','pale','linen')
        b(A,(s*5.64,28,0),(4.77,7.46,6.33),'bone',bottom=.66,style='woven',v=2)
        b(A,(s*5.64,25,0),(3.92,3.17,5.22),'linen',painted=stitch(),v=2)
        hand=fist(m,E,p,3.04,'pale',s=s,open=s>0)
        if s<0:
            W=m.grip(E,hand,(18,-8,24))
            g=Grip(m,W,hand)
            g.haft(-6.14,6.88,'bark','copper',1.31)
            for i,(p,q) in enumerate([((0,6,0),(-5,7,0)),((-4.72,6.8,0),(-7,12,0)),((-7,11.5,0),(-6,17,0)),
                        ((-6.1,16.62,0),(-1,20.11,0)),((-1.4,20.08,0),(5,18.12,0))]):
                g.bar(p,q,3.31-i*.39,1.51,'steel',top=.12 if i==4 else .88,v=1)
                g.bar((p[0],p[1],.79),(q[0],q[1],.79),1.16,.41,'snow',top=.13 if i==4 else .95,v=1)
            ribbon(m,W,g.p(.1,5,0),14.73,1.27,'scarlet',-36)
        else:
            W=m.grip(E,hand,(9,16,-13),'grain')
            for i in range(4):wheat(m,W,hand[0],hand[1]-3,hand[2]+i*.39,15+i,angle=-26+i*13)
        ribbon(m,C,(s*3.4,20,2.49),12.8+s*2.47,1.69,'wine',13+s*11,hem='gilt')
    face(m,H,(0,39.55,.66),(8.44,9.31,7.86),'pale','flax','sun',style='wary',lip='wine')
    hair(m,H,(0,39.69,.55),(8.58,9.55,7.98),'flax',23,curl=9,bias=1)
    b(H,(0,43.89,.32),(10.44,3.41,9.56),'moss',style='pelt')
    for s,side in sides():
        b(H,(s*4.29,35.92,3.98),(2.26,17,2.09),'flax',(2+s*7,0,s*8),bottom=.31,style='hair',v=1)
        for i in range(3):
            wheat(m,H,s*(1.17+i*1.64),43,4.66-i,9.57-i*.7,husk='linen',angle=s*(13+i*19))
            b(H,(s*(1.11+i*2.14),43-i*.41,5-i*.43),(2.38,2.3,1.94),'scarlet' if i==1 else 'snow',(0,0,45),v=i%2)
    harvest_moon(m)
    from .start_slavic import field
    field(m)
    return m

def sedge(m,b,pivot,n=3):
    x,y,z=pivot
    for j in range(n):
        i=j-(n-1)*.5
        end=(x+i*4.77,y+8.84-j%2*2.15,z-1.11)
        m.beam(b,pivot,end,.48,.56,'moss')
        m.box(b,end,(1.72,4.27,1.66),'bark',(-7,0,-i*29),style='pelt')
        m.beam(b,pivot,(x+i*6.92+.83,y+6.6,z+.57),1.69,1.77,'leaf',top=.08,style='pelt')
def kikimora():
    m=Body('kikimora',41,1.65);b=m.box
    C=m.bone('chest',(0,15,0),'root',(28,-11,6))
    H=m.bone('head',(0,25,5.03),C,(-31,11,-8))
    b('root',(0,12.78,0),(12.48,10.36,8.36),'pine',top=.69,style='woven')
    b(C,(0,21,0),(11.81,14.67,9.33),'moss',bottom=.73,style='woven')
    b(C,(0,26.86,-3),(12.9,10.66,9.23),'peat',top=.78,style='pelt')
    sedge(m,C,(3,30,-5))
    mud=m.bone('loosed',(0,9,0))
    b(mud,(0,9,0),(8.44,8.54,10.61),'peat',(7,-9,16),bottom=.65,top=.76)
    for i in range(6):
        a=i*pi/3
        b(mud,(4*cos(a),9+4*sin(a),2.71-i),(3.63,3.24,3.86),'moss' if i%2 else 'umber',
          (4,7,60*i),top=.54,v=i%3)
    b(C,(0,16.51,0),(11.62,2.38,9.34),'umber',style='leather')
    face(m,H,(0,29.52,6.38),(10.51,9.87,8.94),'undead','moss','sun',style='snarl',lip='peat')
    hair(m,H,(0,29.55,6.38),(10.71,10.13,9.17),'pine',13,curl=-11,bias=-1)
    b(H,(0,28.76,11.19),(2.18,5.53,4.21),'undead',(-27,0,9),top=.58)
    b(H,(0,32.74,6.34),(12.56,2.21,10.79),'hide',(0,0,-6),style='woven')
    for s,side in sides():
        steps(m,s,(s*3.06,12.81,0),6.69,(s*14-17,s*22,s*14,22),3.49,'peat','verdigris',lacing=True)
        for j in range(3):
            b(H,(s*(4.28+j*1.1),29.17-j*.83,10.17-j*2.26),(2.67,11.53+j*1.19,3.54),'moss' if j==1 else 'pine',
              (-8+j*4,11*s,7*s),bottom=.19,style='pelt',v=j-1)
            ribbon(m,'root',(s*(1.1+j*1.9),14,4.01),9.37-j%2*2.61,2.83,'peat',s*11,hem='moss',lean=.42)
        A,E,p=arm(m,s,C,(s*6.29,24,1),(6.75,8.14),(-31 if s<0 else -6,-6*s,29*s),(-17,s*7,-s*9),
            3.94,'pine','undead','moss')
        fist(m,E,p,3.78,'undead',s=s,open=True)
        b(A,(s*6.55,22,1.27),(5.14,6.16,6.34),'peat',top=.64,style='pelt')
    sprig(m,H,(-4.14,33.68,9.43),-1,1.47)
    b(H,(-4,33.59,10.31),(2.41,2.21,2.13),'blush',(0,0,45))
    return m

def upyr():
    m=Body('upyr',35,1.84);b=m.box
    C=m.bone('chest',(0,14,0),'root',(32,11,-8))
    H=m.bone('head',(0,29,4.27),C,(-31,-12,4))
    b('root',(0,13,0),(11.69,6.91,8.96),'ink')
    b(C,(0,22.89,0),(15.21,14.53,8.84),'pale',bottom=.54,v=-1,style='skin')
    b(C,(0,16.84,0),(10.01,6.01,8.24),'umber',style='leather')
    b(C,(0,26.91,-2.61),(16.12,9.77,9.21),'wine',top=.74,style='sash',v=-1)
    face(m,H,(0,32.14,5.11),(9.93,9.14,9.38),'pale','pitch','ember',style='snarl',scar=True)
    b(H,(0,28.77,9.41),(8.44,4.01,2.72),'wine',bottom=.77,v=-2)
    hair(m,H,(0,32,5.11),(10.17,9.42,9.61),'ink',7,curl=9,bangs=False,locks=False)
    b(H,(0,36.12,9.48),(4.66,4.48,1.69),'ink',(-8,0,0),bottom=.12,style='hair')
    J=m.bone('jaw',(0,30,6.36),H,(-8,0,0))
    b(J,(0,27.79,7.63),(7.22,2.42,6.93),'pale',bottom=.69,v=-1)
    for s,side in sides():
        steps(m,s,(s*3.54,13.43,0),7.51,(s*22-29,s*16,s*13,36),5.24,'ink','umber','wine',lacing=True)
        b(C,(s*6.37,24.88,2.7),(3.86,12.63,4.43),'wine',(0,0,-s*19),bottom=.43,style='sash')
        for j in range(3):
            b(C,(s*2.34,25.39-j*1.68,4.36),(4.19,.96,1.36),'pale',(0,0,s*21),top=.82,v=1)
        b(H,(s*5.79,32.84,5.27),(3.33,5.89,2.49),'pale',(-31,0,-s*32),top=.22)
        b(H,(s*2.72,29.24,10.89),(1.67,3.51,1.23),'bone',bottom=.16,v=2)
        b(J,(s*1.71,29.39,11.02),(1.37,1.6,1.1),'bone',top=.71,v=2)
        A,E,p=arm(m,s,C,(8.03*s,27.29,0),(8.56,9.47),(-13 if s<0 else 9,5*s,s*31),
                   (-49 if s<0 else -18,-s*6,-s*6),4.13,'wine','pale','hide')
        b(A,(s*8.01,27.18,0),(6.47,6.14,6.23),'ink',top=.71,style='sash')
        hand=fist(m,E,p,4.29,'pale',s=s)
        x,y,z=hand
        for j in range(4):
            h=6.7-abs(j-1.35)*1.48
            m.link(E,[(x,y-1,z+j*1.39-2.64,1.33,1.26),(x+s*1.72,y-h,z+j*1.69-3,1.09,1.17),
                       (x-s*.63,y-h-1.81,z+j*1.35-2.74,.23,.21)],'bone')
    return m

def nav_shadow():
    m=Body('nav_shadow',44,1.93);b=m.box
    C=m.bone('chest',(0,14,0),'root',(-6,13,-4))
    H=m.bone('head',(0,30,1),C,(19,-23,14))
    b(C,(0,22,0),(11.61,16,6.31),'ink',bottom=(.37,.61),v=-1)
    b(C,(0,29.61,0),(15.42,5.88,8.3),'violet',top=.61,style='woven',v=-2)
    b(H,(0,35.53,.61),(9.13,10.77,7.34),'ink',bottom=(.72,.91),v=-2)
    b(H,(0,39.82,.38),(12.16,5.44,10.51),'pitch',top=.71,style='sash')
    b(H,(0,38.52,5.32),(10.93,3.47,1.21),'violet',(0,0,8),painted=stitch('pearl','spirit'))
    b(H,(0,35.42,4.64),(3.36,.98,.89),'spirit')
    orb=m.bone('loosed',(0,9,0))
    b(orb,(0,9,0),(6.13,6.13,7.52),'spirit',(29,21,45))
    for j in range(7):
        a=j*2*pi/7
        b(orb,(sin(a)*4.01,9+cos(a)*4.01,-1.47),(3.44,1.89,10.7),'violet' if j%2 else 'pitch',
          (13,0,-360*j/7),style='sash')
    for i in range(-3,4):
        t=i*.81
        m.link('root',[(sin(t)*3.76,17,cos(t)*2.87,3.37,2.79),(sin(t)*4.91-1.57,10+i%2,cos(t)*3.17,3.04,2.21),
                  (sin(t)*6.13+3.44,1.74+1.39*abs(i),cos(t)*3.91-4,.33,.31)],'pitch' if i%2 else 'ink',style='sash')
    for s,side in sides():
        m.link(H,[(4.79*s,39,.32,4,8.77),(s*6.61,32,-.96,3.62,8.32),
                  (s*9.67,23,-3.69,3.51,6.68),(s*13.71,11,-8,1.19,4.11)],'pitch',style='sash')
        m.beam(C,(s*6.45,30,3.91),(-s*4.46,18,3.15),2.86,1.21,'violet',style='woven',painted=stitch('pearl','spirit',True))
        A,E,p=arm(m,s,C,(s*6.34,28.79,0),(7.46,8.9),(-44 if s<0 else -4,0,s*22),(-56,-s*21,-s*9),
                  2.67,'ink','pitch',cuff=1.46)
        b(E,(s*6.34,16.81,-2.68),(5.17,8.09,9.54),'violet',top=.39,style='sash',v=-1)
        fist(m,E,p,3.07,'ink',s=s,open=True)
    rivet(m,C,(0,24.87,4.81),2.98,'pearl','spirit')
    return m

def polevik():
    m=Body('polevik',34,1.98);b=m.box
    C=m.bone('chest',(0,10,0),'root',(8,-7,4))
    H=m.bone('head',(0,18,0),C,(-5,12,4))
    b(C,(0,13,0),(11.81,10.43,8.27),'moss',top=(.73,.81),style='woven')
    b(C,(0,10.79,0),(12.41,2.52,8.41),'hide',painted=stitch('gilt','bone'))
    b(H,(0,21.21,1.18),(12.27,10.34,9.33),'umber',bottom=.79,style='wood')
    b(H,(0,21.69,5.47),(10.46,6.51,2.18),'ink',bottom=(.76,.91))
    b(H,(0,19.87,6.74),(2.67,1.45,1.71),'flax',bottom=.51)
    for s,side in sides():
        steps(m,s,(s*3.06,9.65,0),5,(s*8-5,s*6,s*6,7),3.76,'umber','hide','linen')
        A,E,p=arm(m,s,C,(s*5.61,16,0),(4,5.14),(-19,0,s*34),(-29 if s<0 else -66,-s*4,0),
            3.14,'bone','moss','wine')
        fist(m,E,p,3.54,'umber',s=s)
        b(H,(s*2.7,21.79,6.7),(1.83,2.31,.84),'sun',top=.72)
        for j in range(3):
            b(H,(s*(1.6+j*2.33),18.1+j*.28,5.3-j*1.22),(3.17,8.48-j,3.58),'linen',
              (-8,0,s*(6+j*24)),bottom=.17,style='hair',v=j%2)
            wheat(m,C,s*3.81,12.41,-5-j,13.31-j*2.27,angle=s*(13+j*23))
        for j in range(2):
            b(H,(s*6.66,25.39-j,.61),(7.81,1.65,13.19),'linen',(0,0,-s*12),top=.89,v=1-j,style='woven')
    b(H,(0,25.03,.22),(16.21,2.21,15.18),'linen',top=.84,style='woven')
    b(H,(0,28.28,.13),(11.11,5.79,10.78),'linen',top=.52,style='woven')
    b(H,(0,26.83,.21),(11.74,2.02,11.38),'wine',top=.81)
    wheat(m,H,-4.68,25.86,5,9.22,angle=-26)
    b(H,(-4.81,26.21,6.14),(2.66,2.49,1.41),'ghost',(0,0,45))
    return m

def domovoy():
    m=Body('domovoy',32,2.09);b=m.box
    C=m.bone('chest',(0,9,0),'root',(9,11,-4))
    H=m.bone('head',(0,17,.83),C,(-14,-14,5))
    b('root',(0,9,0),(12.78,6.31,9.41),'umber')
    b(C,(0,12.77,0),(14.78,10.31,10.82),'wine',top=.76,style='woven')
    b(C,(0,8.56,.5),(15.12,2.71,11.12),'linen',painted=stitch('wine','pine'))
    face(m,H,(0,22.72,2.34),(14.57,12.06,11.94),'fair','bone','ocean',lip='wine')
    hair(m,H,(0,22.68,1.38),(14.68,12.42,12.24),'bone',9,locks=False,curl=9,bias=1)
    b(H,(0,17.41,7.36),(13.41,8.98,6.28),'bone',bottom=.67,style='hair',v=2)
    for j in range(-2,3):
        b(H,(2.27*j,15+abs(j)*.42,9.58),(3.52,8.51-abs(j)*1.36,3.72),'bone',
          (-11,j*5,-j*11),bottom=.57,style='hair',v=2-j%2)
    for s,side in sides():
        steps(m,s,(s*3.37,7.53,0),4.24,(s*11-6,s*12,s*9,8),4.78,'umber','linen','hide')
        A,E,p=arm(m,s,C,(s*7.33,15.48,1),(4.36,4.81),(-26 if s<0 else -8,0,s*22),
                  (-43 if s<0 else -18,-s*8,0),4.62,'wine','wine','linen')
        hand=fist(m,E,p,3.74,'fair',s=s)
        if s<0:
            W=m.grip(E,hand,(-12,3,16))
            g=Grip(m,W,hand)
            g.box(0,1.11,0,1.27,14.14,1.31,'bark',style='wood')
            for j in range(-2,3):
                g.box(j*1.37,10.36,0,2.17,7.62-abs(j),3.13,'linen',(0,0,-j*11),top=(.51,.68),style='hair')
            g.box(0,8.12,0,6.36,1.27,3.83,'wine')
        b(H,(s*4,24.57,8.43),(5.14,1.27,1.18),'bone',(0,0,-s*11),style='hair',v=2)
        b(H,(s*3.82,18.42,10.27),(7.91,3.18,3.28),'snow',(0,0,-s*13),style='hair',v=2)
        b(H,(s*7.16,22.43,3.61),(3.39,4.91,3.34),'skin',(0,0,-s*18),bottom=.73,v=1)
    b(H,(0,21.61,10.09),(4.14,3.34,4.41),'skin',top=.79,v=1)
    b(H,(0,27.56,2.1),(17.16,3.41,16.76),'wine',(0,0,-5),style='woven',painted=stitch('linen','gilt'))
    b(H,(-.99,29.43,1.23),(17.71,6.21,16.96),'hide',(-3,0,7),top=(.68,.74),style='pelt')
    b(H,(-4.11,31.12,1.16),(9.82,3.89,9.84),'hide',(0,0,15),top=.69,style='pelt')
    return m
