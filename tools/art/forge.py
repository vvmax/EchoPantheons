"""Deterministic export, per-bone rest extents and draw cost for art review."""
from importlib import import_module
from catalog import ASSET
import sys
import numpy as np

PANELS=('north','slavic','japan','egypt','greek','rift')
def manifest():
    for line in (ASSET/'roster.tsv').read_text(encoding='UTF-8').splitlines():
        key,title,index,*rest=line.split('\t')
        yield key,title,PANELS[int(index)] if 0<=int(index)<5 else 'rift'

def bounds(m):
    ext=[]
    for name,(_,origin,_,faces) in m.bones.items():
        if not faces or name.startswith(('scout_','wyrm_','chip_','pit_','omen_')) or name in ('boulder','loosed','nocked','thorn','sun_ball'):continue
        r,t=m.bind(name)
        points=(np.asarray([p for p,i in faces])+origin)@r.T+t
        ext.append((points.min(axis=(0,1))[1],points.max(axis=(0,1))[1],name))
    base,_,bone=min(ext)
    high=max(ext,key=lambda row:row[1])[1]
    if base/m.height<-.015:
        raise ValueError(f'{m.id}.{bone} below floor by {-base/m.height:.1%} of body height')
    return '%5.2f -%5.2f %s'%(base/m.height,high/m.height,bone)

def export(names):
    for key,title,panel in manifest():
        if names and not (key in names or panel in names):continue
        model=getattr(import_module('art.'+panel),key)()
        assert model.id==key
        bones,faces,atlas=model.export()
        print('%-20s %2d joints %4d faces atlas %7s  %s'%(key,bones,faces,'%dx%d'%atlas,bounds(model)),flush=True)

if __name__=='__main__':export(sys.argv[1:])
