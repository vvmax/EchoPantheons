"""Compile original animation clips against the same pivots used for export."""
from importlib import import_module
from catalog import ASSET
from art.forge import manifest
from art.motion import write_cast
from art.archery import shot
from art.missiles import charge
from art.social import answer
from art import north_moves, slavic_moves, japan_moves, egypt_moves, greek_moves, rift_moves
from art.farewell import farewell
from art.arrival import entrance

def assemble():
    actors=[]
    for key,title,panel in manifest():
        model=getattr(import_module('art.'+panel),key)()
        actions=answer(model)
        actions[110]=farewell(model)
        if key.endswith('_archer'):actions[1]=shot(model)
        if panel=='north':actions.update(north_moves.moves(model))
        if panel=='slavic':actions.update(slavic_moves.moves(model))
        if panel=='japan':actions.update(japan_moves.moves(model))
        if panel=='egypt':actions.update(egypt_moves.moves(model))
        if panel=='greek':actions.update(greek_moves.moves(model))
        if panel=='rift':actions.update(rift_moves.moves(model))
        charge(model,actions)
        scene=entrance(model,actions)
        if scene is not None:actions[114]=scene
        if actions:actors.append((model,actions))
    return actors

if __name__=='__main__':
    path=ASSET/'motion.bin'
    actors=assemble()
    write_cast(path,actors)
    print(len(actors),'actors,',sum(len(a) for m,a in actors),'clips,',path.stat().st_size,'bytes')
