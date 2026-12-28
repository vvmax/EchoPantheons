"""Trace the edge through the sampled rig, including transforms above the
shoulder. All positions are relative to the feet, in units of body height.
The renderer only clips and turns this short strip towards the locked aim."""
import struct
import numpy as np
from .motion import Pose

# Tint and impact beats per clip. Thrust trails follow one facet rather
# than a length of shaft (otherwise the stroke disappears when edge-on).
CUTS={
    'thor':           (0x4abdfc,{2:[0],102:[0]}),
    'loki':           (0x61fdb0,{102:[0]}),
    'tyr':            (0xffb662,{1:[0,14,28],102:[0]}),
    'odin':           (0x84f2ff,{102:[0]}),
    'draugr_jarl':    (0x53ffc3,{1:[0],102:[0]}),
    'mountain_troll': (0xdbb57d,{2:[0]}),
    'valkyrie_trial': (0xffde8a,{2:[0,16],102:[0]}),
    'draugr_warrior': (0x70e2cc,{1:[0]}),
    'dvergr_smith':   (0xff7235,{1:[0]}),
    'veles':          (0x7ae08b,{102:[0]}),
    'dazhbog':        (0xffb845,{102:[0]}),
    'perun':          (0x8ba7ff,{1:[0,20],102:[0]}),
    'leshy':          (0x98ca54,{102:[0]}),
    'poludnitsa':     (0xffd953,{1:[0],102:[0]}),
    'tsukuyomi':      (0xb789ff,{1:[0],102:[0]}),
    'susanoo':        (0x51c4ff,{1:[0],2:[0,16],102:[0]}),
    'oni_chieftain':  (0xff663a,{1:[0],2:[12],102:[0]}),
    'daitengu':       (0xf48765,{1:[0],3:[20],102:[0]}),
    'anubis':         (0x29f2c5,{102:[0]}),
    'sobek':          (0x68edd9,{102:[0]}),
    'sekhmet':        (0xff7336,{1:[12],3:[0,14,28],102:[0]}),
    'set':            (0xff5946,{1:[0],61:[0],102:[0]}),
    'ra':             (0xffd35a,{102:[0]}),
    'embalmed_guardian':(0xfbbc57,{1:[0,16],102:[0]}),
    'tomb_sentinel':  (0xd8c88d,{1:[0]}),
    'ares':           (0xff5d34,{1:[0,14,28],102:[0]}),
    'athena':         (0xffea78,{2:[0],102:[0]}),
    'poseidon':       (0x44c6ff,{102:[0]}),
    'hades':          (0xd698ff,{102:[0]}),
    'zeus':           (0xffde49,{102:[0]}),
    'minotaur':       (0xff8141,{2:[0],3:[0,16],102:[0]}),
    'cyclops_smith':  (0xff6129,{1:[0],2:[0],102:[0]}),
    'spartoi_warrior':(0xbde9a4,{1:[0]})
}
SPEAR={'odin','valkyrie_trial','dazhbog','sekhmet','ares','athena','poseidon','hades','spartoi_warrior'}
TOOLS={'thor':'hammer','loki':'knife','mountain_troll':'club'}

def edge(model,tool):
    points=np.vstack([q for q,uv in model.bones[tool][-1]])
    axial=points[:,1]*(-1 if tool in ('hammer','knife') else 1)
    tip=points[axial>=axial.max()-.95].mean(axis=0)
    if model.id=='minotaur':tip[0]=-8.4
    if tool=='club':tip=np.array([.5,26.,0])
    if model.id=='cyclops_smith':tip[2]=4.6
    inner=tip*.61
    if model.id in SPEAR:
        inner=tip*.81
        inner[2]+=model.height*.068
    return np.stack((tip,inner))

def write(out,clip,slot,names,times,data):
    model=clip.m
    tint,beats=CUTS.get(model.id,(0,{}))
    impacts=beats.get(slot,[])
    out.write(bytes([len(impacts)]))
    if not impacts:return
    tool=TOOLS.get(model.id,'weapon')
    assert tool in names,(model.id,slot)
    blade=edge(model,tool)
    time=np.rint(np.array(times)*16)/16
    for hit in impacts:
        out.write(struct.pack('>hIB',hit,tint,list(model.bones).index(tool)))
        path=[]
        for t in np.arange(hit-3.5,hit+3.51,.25):
            i=np.searchsorted(time,t,side='right')
            assert 0<i<len(time),(model.id,slot,t)
            f=(t-time[i-1])/(time[i]-time[i-1])
            if not clip.linear:f=f*f*(3-2*f)
            row=data[i-1]+f*(data[i]-data[i-1])
            pose=Pose(model,dict(zip(names,row)))
            r,p=pose.world(tool)
            path.append(p+blade@r.T)
        values=np.rint(np.vstack((blade[0],np.vstack(path)))*8192/model.height)
        assert np.isfinite(values).all() and np.max(np.abs(values))<32768
        out.write(values.astype('>i2').tobytes())
