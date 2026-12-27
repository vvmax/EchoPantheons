"""Compile original animation clips against the same pivots used for export."""
from importlib import import_module
from catalog import ASSET
from art.forge import manifest
from art.motion import write_cast
from art.archery import shot

def assemble():
    actors=[]
    for key,title,panel in manifest():
        if not key.endswith('_archer'):continue
        model=getattr(import_module('art.'+panel),key)()
        actions={1:shot(model)}
        actors.append((model,actions))
    return actors

if __name__=='__main__':
    path=ASSET/'motion.bin'
    actors=assemble()
    write_cast(path,actors)
    print(len(actors),'actors,',sum(len(a) for m,a in actors),'clips,',path.stat().st_size,'bytes')
