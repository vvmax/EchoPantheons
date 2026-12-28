"""Master the six original Sound instrumentals for long streamed loops.

The game ships with the finished Vorbis assets. This optional editor expects
the uncut stereo session WAVs in its first argument. It does not need or read
model state. Use --out for auditioning a different master.
"""
from pathlib import Path
import argparse
import subprocess
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt, resample_poly

ROOT=Path(__file__).resolve().parents[2]
# Stem, opening pickup in seconds, musical period of the loop, overlap
# between the identical downbeats at each end, warm/cold spectral balance.
EDITS=[
    ('bough',  0,     75,       3,  1.1),
    ('sickle', 0,     67.5,     2,   .9),
    ('tide',   0,     72,       5,  1.1),
    ('prow',   0,     72,       3,   .95),
    ('marble', 0,     640/9,    2., 1.0),
    ('eclipse',.05,   80,       5.,  .96),
]

def render(key,offset,length,overlap,tone,source,dest):
    sample,data=wavfile.read(source/(key+'.wav'))
    assert data.dtype==np.int16 and data.ndim==2 and data.shape[1]==2 and sample==48000
    data=data.astype('float32')/32768
    audio=sosfilt(butter(2,31,btype='highpass',fs=sample,output='sos'),data,axis=0)
    bass=sosfilt(butter(1,270,btype='lowpass',fs=sample,output='sos'),audio,axis=0)
    audio+=(tone-1)*bass
    n,m=round(length*sample),round(overlap*sample)
    a=round(offset*sample)
    assert a+n+m<=len(audio)
    wave=audio[a:a+n].copy()
    # The outgoing material at t=length continues across t=0. Crossfade
    # inside the loop, then leave unmodified room on both sides for Vorbis.
    w=np.linspace(0,np.pi/2,m,endpoint=True)[:,None]
    wave[:m]=wave[:m]*np.sin(w)+audio[a+n:a+n+m]*np.cos(w)
    # Downsample the loop and the adjacent borders together.
    pad=480
    wave=resample_poly(np.pad(wave,((pad,pad),(0,0)),mode='wrap'),2,3,axis=0)[320:-320]
    gain=min(.79/np.max(np.abs(wave)),10**(-20/20)/np.sqrt((wave*wave).mean()))
    wave*=gain
    x=np.arange(len(wave))
    # Smooth any first-sample discontinuity without a perceptible rest.
    border=np.minimum(np.minimum(x+1,len(x)-x)/190,1)
    wave*=np.sin(border[:,None]*np.pi*.5)
    result=dest/(key+'.ogg')
    subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','2',
        '-i','pipe:','-map_metadata','-1','-c:a','libvorbis','-q:a','3.5',
        '-fflags','+bitexact','-flags:a','+bitexact',str(result)],
        input=wave.astype('<f4').tobytes(),check=True)
    raw=subprocess.check_output(['ffmpeg','-v','error','-i',str(result),'-f','f32le','pipe:'])
    final=np.frombuffer(raw,'<f4').reshape(-1,2)
    rms=10*np.log10(np.mean(final*final))
    peak=np.max(np.abs(final))
    assert abs(len(final)-len(wave))<=256 and peak<.97 and -24<rms< -17
    assert np.max(np.abs(final[0]-final[-1]))<.02,key
    print(key,round(len(final)/32000,2),round(float(rms),2),round(float(peak),3),result.stat().st_size)

if __name__=='__main__':
    args=argparse.ArgumentParser(description=__doc__)
    args.add_argument('source',type=Path)
    args.add_argument('--out',type=Path,default=ROOT/'common/resources/assets/echopantheons/sounds/music')
    options=args.parse_args()
    options.out.mkdir(parents=True,exist_ok=True)
    for row in EDITS:render(*row,options.source,options.out)
