#!/usr/bin/env python3
"""Curved surfaces with planar quads/triangles for the existing 4-vertex game batch."""
import math
import numpy as np


def emit(m,name,bone,points,polygons,material):
    source=np.array(points,dtype=float);verts=[];faces=[]
    def quad(ps):
        start=len(verts);verts.extend(ps);faces.append([start+j for j in range(4)])
    def triangle(a,b,c):
        # Legacy Tessellator uses four vertices per face. Repeating the final
        # index renders a triangle without adding artificial subdivisions.
        start=len(verts);verts.extend([a,b,c]);faces.append([start,start+1,start+2,start+2])
    for poly in polygons:
        ps=source[poly]
        if len(poly)==4 and abs(np.dot(np.cross(ps[1]-ps[0],ps[2]-ps[0]),ps[3]-ps[0]))<1e-7:
            quad(ps)
        else:
            for j in range(1,len(poly)-1):triangle(ps[0],ps[j],ps[j+1])
    if not faces:return
    before=len(m.meshes.get(bone,{}).get('faces',[]))
    m.add(name,bone,np.array(verts),faces,material)
    for f in m.meshes[bone]['faces'][before:]:f['_part']=name


def cap(indices,points,target):
    ps=np.array([points[i] for i in indices[:3]])
    if np.dot(np.cross(ps[1]-ps[0],ps[2]-ps[0]),target)<0:indices=indices[::-1]
    return [indices[:1]+indices[j:j+3] for j in range(1,len(indices)-2,2)]


def loft(m,name,bone,sections,material,sides=24,power=2.8,folds=0,hem=0,caps=True,split=False):
    """Sections (y,width,depth,cx,cz,fold_amplitude), from top to bottom."""
    points=[]
    for r,(y,w,d,cx,cz,amp) in enumerate(sections):
        for j in range(sides):
            a=j*math.tau/sides;s=math.sin(a);c=math.cos(a)
            pleat=1+amp*math.cos(folds*a+.22*math.sin(a*3))+.22*amp*math.cos((folds+3)*a)
            x=cx+math.copysign(abs(s)**(2/power),s)*w*.5*pleat
            z=cz-math.copysign(abs(c)**(2/power),c)*d*.5*pleat
            yy=y+(hem*(.55*math.cos(a*5)+.25*math.sin(a*9)) if r==len(sections)-1 else 0)
            points.append((x,yy,z))
    polygons=[]
    for r in range(len(sections)-1):
        for j in range(sides):
            polygons.append([r*sides+j,(r+1)*sides+j,(r+1)*sides+(j+1)%sides,r*sides+(j+1)%sides])
    if caps:
        polygons+=cap(list(range(sides)),points,(0,-1,0))
        polygons+=cap(list(range((len(sections)-1)*sides,len(sections)*sides)),points,(0,1,0))
    if split:
        # Rings have vertices on X=0, so visible side quads meet at a clean seam.
        for sign,mat in [(1,'skin'),(-1,'rune')]:
            selected=[f for f in polygons if (sum(points[i][0] for i in f)>=0)==(sign>0)]
            emit(m,name+' '+mat,bone,points,selected,mat)
    else:emit(m,name,bone,points,polygons,material)


def smooth_path(controls,steps):
    controls=np.array(controls,dtype=float);out=[];parameters=[]
    for i in range(len(controls)-1):
        a=controls[max(0,i-1)];b=controls[i];c=controls[i+1];d=controls[min(i+2,len(controls)-1)]
        for k in range(steps):
            t=k/steps
            out.append(.5*((2*b)+(-a+c)*t+(2*a-5*b+4*c-d)*t*t+(-a+3*b-3*c+d)*t*t*t))
            parameters.append(i+t)
    out.append(controls[-1]);parameters.append(len(controls)-1)
    return np.array(out),np.array(parameters)


def tube(m,name,bone,controls,radii,material,sides=10,steps=3,depths=None,caps=True):
    path,ts=smooth_path(controls,steps)
    if np.isscalar(radii):radii=[radii]*len(controls)
    if depths is None:depths=radii
    elif np.isscalar(depths):depths=[depths]*len(controls)
    widths=np.interp(ts,np.arange(len(controls)),radii)
    depths=np.interp(ts,np.arange(len(controls)),depths)
    tangents=np.gradient(path,axis=0);tangents/=np.linalg.norm(tangents,axis=1)[:,None]
    previous=None;points=[]
    for p,t,w,d in zip(path,tangents,widths,depths):
        if previous is None:
            v=np.array([0.,0.,1.])
            if abs(np.dot(v,t))>.92:v=np.array([0.,1.,0.])
        else:v=previous
        v=v-t*np.dot(t,v);v/=np.linalg.norm(v);u=np.cross(t,v);u/=np.linalg.norm(u);previous=v
        for j in range(sides):
            a=j*math.tau/sides
            points.append(p+u*math.cos(a)*max(.015,w)+v*math.sin(a)*max(.015,d))
    polygons=[]
    for r in range(len(path)-1):
        centre=(path[r]+path[r+1])/2
        for j in range(sides):
            f=[r*sides+j,(r+1)*sides+j,(r+1)*sides+(j+1)%sides,r*sides+(j+1)%sides]
            ps=np.array([points[i] for i in f])
            if np.dot(np.cross(ps[1]-ps[0],ps[2]-ps[0]),ps.mean(axis=0)-centre)<0:f.reverse()
            polygons.append(f)
    if caps:
        polygons+=cap(list(range(sides)),points,-tangents[0])
        polygons+=cap(list(range((len(path)-1)*sides,len(path)*sides)),points,tangents[-1])
    emit(m,name,bone,points,polygons,material)


def oval(m,name,bone,centre,radii,material,sides=16,rings=8):
    x,y,z=centre;rx,ry,rz=radii
    sections=[]
    for j in range(rings+1):
        a=math.pi*j/rings;r=max(.025,math.sin(a))
        sections.append((y-math.cos(a)*ry,2*rx*r,2*rz*r,x,z,0))
    loft(m,name,bone,sections,material,sides=sides,power=2)


def patch(m,name,bone,grid,material,front=True,back=False):
    rows=len(grid);cols=len(grid[0]);points=np.array(grid).reshape((-1,3));polygons=[]
    for r in range(rows-1):
        for c in range(cols-1):
            f=[r*cols+c,(r+1)*cols+c,(r+1)*cols+c+1,r*cols+c+1]
            ps=points[f];nz=np.cross(ps[1]-ps[0],ps[2]-ps[0])[2]
            if (nz<0)!=front:f.reverse()
            polygons.append(f)
            if back:polygons.append(f[::-1])
    emit(m,name,bone,points,polygons,material)


def bowl(m,name,bone,outline,centre,material):
    # A shallow curved bowl/convex eye patch from an outline and a central point.
    points=[np.array(centre)];polygons=[]
    for t in [.33,.66,1]:
        points.extend(np.array(centre)+(np.array(p)-centre)*t for p in outline)
    n=len(outline)
    for j in range(n):polygons.append([0,1+(j+1)%n,1+j])
    for r in range(2):
        for j in range(n):
            a=1+r*n+j;b=1+r*n+(j+1)%n
            polygons.append([a,b,b+n,a+n])
    for f in polygons:
        ps=np.array([points[i] for i in f])
        if np.cross(ps[1]-ps[0],ps[2]-ps[0])[2]>0:f.reverse()
    emit(m,name,bone,points,polygons,material)
