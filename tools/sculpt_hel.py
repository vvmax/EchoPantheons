import math
import numpy as np
def nose(m):
    """One continuous anatomical surface, rather than bevelled boxes.

    Sections control the bridge, rounded tip, alar wings and columella. Real
    surface depressions form the nostrils. Triangle subdivisions retain planar
    quads for the existing Forge mesh loader and portable OBJ export.
    """
    sections=np.array([
        [-4.10,.28,.01],[-3.95,.32,.06],[-3.80,.36,.13],
        [-3.63,.40,.20],[-3.46,.43,.28],[-3.29,.46,.35],
        [-3.12,.50,.43],[-2.96,.57,.51],[-2.82,.69,.57],
        [-2.72,.81,.59],[-2.63,.87,.51],[-2.55,.82,.36],
        [-2.48,.69,.20],[-2.40,.47,.07],[-2.32,.26,.01],
    ])
    us=np.array([-1,-.85,-.7,-.55,-.38,-.2,0,.2,.38,.55,.7,.85,1])
    def point(u,y):
        width=float(np.interp(y,sections[:,0],sections[:,1]))
        depth=float(np.interp(y,sections[:,0],sections[:,2]))
        ridge=depth*max(0,1-u*u)**1.35
        wing=.12*math.exp(-((abs(u)-.72)/.20)**2-((y+2.66)/.15)**2)
        hollow=.10*math.exp(-((abs(u)-.59)/.14)**2-((y+2.53)/.065)**2)
        sculpt_y=-2.9+(y+2.9)*.75
        base_z=-2.6+.156*(sculpt_y+6.55)/6.5
        return np.array((.18+u*width/2,sculpt_y,base_z-.014-.86*(ridge+wing-hollow)))
    grid=[[point(u,y) for u in us] for y in sections[:,0]]
    vertices=[];faces=[]
    def triangle(a,b,c):
        tri=[a,b,c];centre=(a+b+c)/3
        mids=[(tri[j]+tri[(j+1)%3])/2 for j in range(3)]
        for j in range(3):
            start=len(vertices)
            vertices.extend([tri[j],mids[j],centre,mids[(j-1)%3]])
            faces.append([start+k for k in range(4)])
    for r in range(len(grid)-1):
        for c in range(len(us)-1):
            a,b,d,e=grid[r][c],grid[r+1][c],grid[r+1][c+1],grid[r][c+1]
            triangle(a,b,d);triangle(a,d,e)
    before=len(m.meshes['head']['faces'])
    m.add('sculpted nose skin','head',np.array(vertices),faces,'skin')
    for f in m.meshes['head']['faces'][before:]:f['_part']='sculpted nose skin'
    # These curved dark inserts sit inside the two recesses, not on flat boxes.
    for side in [-1,1]:
        vertices=[];faces=[]
        centre=point(side*.59,-2.53);centre[2]-=.002
        ring=[]
        for j in range(12):
            a=-j*math.tau/12
            p=point(side*.59+math.cos(a)*.13,-2.53+math.sin(a)*.034)
            p[2]-=.003;ring.append(p)
        for j in range(12):triangle(centre,ring[j],ring[(j+1)%12])
        before=len(m.meshes['head']['faces'])
        m.add('sculpted nose nostril cavity','head',np.array(vertices),faces,'leather')
        for f in m.meshes['head']['faces'][before:]:f['_part']='sculpted nose nostril cavity'


