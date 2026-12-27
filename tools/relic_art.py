"""Rebuild inventory art from independent pixel illustrations, with no GUI rendering fallback."""
from art.sprites import DRAWINGS,write
from content import ASSET,objects,HELD,BLOCKS
import sys

def main(keys):
    item_keys={k for k,(_,cat,*_) in objects.items() if cat not in BLOCKS or cat=='seed'}
    assert not DRAWINGS.keys()-item_keys
    assert not HELD.keys()-DRAWINGS.keys()
    directory=ASSET/'textures/item'
    directory.mkdir(exist_ok=True,parents=True)
    write(keys)
    print(f'{len(keys or DRAWINGS)} sprites, {len(HELD)} held models')

if __name__=='__main__':main(sys.argv[1:])
