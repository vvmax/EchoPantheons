"""Rebuild all character and equipment assets, or just specified manifest IDs."""
import sys
from art.armory import held
from art.forge import export, manifest, PANELS
from content import HELD

if __name__ == '__main__':
    args = sys.argv[1:]
    unknown = set(args) - {k for k,_,_ in manifest()} - set(PANELS) - set(HELD) - {'held'}
    if unknown:
        sys.exit('Unknown: '+', '.join(sorted(unknown)))
    export(args)
    for k in HELD:
        if not args or 'held' in args or k in args:
            print('held/'+k,held(k).export())
