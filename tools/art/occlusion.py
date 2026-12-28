"""Compile opaque boxes to a shared six-bit face mask for Forge and Fabric."""

# Same order as ShrineRenderer.CORNERS. Sign is the outward direction.
FACES = ('south','north','east','west','up','down')
AXES = ((2,1),(2,0),(0,1),(0,0),(1,1),(1,0))

def coord(n):
    n=round(n,4)
    return int(n) if int(n)==n else n

def bake(parts):
    """Cover a face only when the union of the touching boxes actually
    hides its entire rectangle. Splits happen here, never in the game."""
    bounds=[[coord(c) for c in part[1:]] for part in parts]
    for i,(name,*_) in enumerate(parts):
        mask=0
        src=bounds[i]
        for face,(axis,side) in enumerate(AXES):
            u,v=(axis+1)%3,(axis+2)%3
            depth=src[axis+side*3]
            spans=[(src[u],src[v],src[u+3],src[v+3])]
            for j,b in enumerate(bounds):
                if i==j or not b[axis]<=depth<=b[axis+3]:continue
                if b[axis+3*side]==depth and i<j:continue
                left,top,right,bottom=b[u],b[v],b[u+3],b[v+3]
                remaining=[]
                for x,y,r,d in spans:
                    a,c=max(x,left),max(y,top)
                    h,k=min(r,right),min(d,bottom)
                    if a>=h or c>=k:
                        remaining.append((x,y,r,d))
                        continue
                    if a>x:remaining.append((x,y,a,d))
                    if h<r:remaining.append((h,y,r,d))
                    if c>y:remaining.append((a,y,h,c))
                    if k<d:remaining.append((a,k,h,d))
                spans=remaining
                if not spans:break
            if spans:mask|=1<<face
        if mask:yield (name,*src,mask)

def check_surface(parts,baked):
    """Independently sweep cross sections between every pair of edge coordinates.
    At each solid/air transition exactly one correctly oriented face must remain.
    This also detects identical overlaid faces that would flicker in the game."""
    spans=[tuple(coord(c) for c in part[1:]) for part in parts]
    kept={tuple(row[1:7]):row[7] for row in baked}
    assert len(kept)==len(baked), 'duplicate box'
    for d,pos,neg in ((0,4,8),(1,16,32),(2,1,2)):
        a,b=(d+1)%3,(d+2)%3
        def slices(rows,axis):
            edges=sorted({p[i] for p in rows for i in (axis,axis+3)})
            for l,h in zip(edges,edges[1:]):
                yield [p for p in rows if p[axis]<=l and p[axis+3]>=h]
        for stripe in slices(spans,a):
            for line in slices(stripe,b):
                for z in {p[i] for p in line for i in (d,d+3)}:
                    before=any(p[d]<z<=p[d+3] for p in line)
                    after=any(p[d]<=z<p[d+3] for p in line)
                    if before==after:continue
                    face=pos if before else neg
                    side=d+3 if before else d
                    owners=[p for p in line if p[side]==z and kept.get(p,0)&face]
                    assert len(owners)==1,(d,z,owners,line)
