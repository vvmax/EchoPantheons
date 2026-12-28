"""Assemble mono one-shots from the edited clips in kit/.
JAR builds use the prepared Ogg files. This is the offline sound editor."""
from concurrent.futures import ThreadPoolExecutor
from functools import lru_cache
from pathlib import Path
import argparse, subprocess
import numpy as np
from scipy.io.wavfile import read, write
from scipy.signal import butter, sosfilt, resample_poly
from fractions import Fraction

HERE=Path(__file__).parent
ROOT=HERE.parents[1]
OUT=ROOT/'common/resources/assets/echopantheons/sounds'
RATE=24000

def fade(x,head,tail):
    a=min(len(x),round(head*RATE))
    b=min(len(x),round(tail*RATE))
    x[:a]*=np.linspace(0,1,a)**1.5
    if b:x[-b:]*=np.linspace(1,0,b)**1.8
    return x

@lru_cache(None)
def source(name):
    rate,raw=read(HERE/'kit'/f'{name}.wav')
    assert rate==RATE and raw.ndim==1 and raw.dtype==np.int16
    return raw.astype(float)/32768

def layer(name,speed=1.,gain=1.,at=0.,*,cut=0.,length=3.,reverse=False,attack=.002,
          release=.055,low=0,high=0):
    """Rates vary duration and texture. All time arguments are in seconds."""
    sound=source(name)[round(cut*RATE):]
    if reverse:sound=sound[::-1]
    ratio=Fraction(1/speed).limit_denominator(112)
    data=resample_poly(sound,ratio.numerator,ratio.denominator)[:round(length*RATE)].copy()
    if low:data=sosfilt(butter(2,low,fs=RATE,btype='lowpass',output='sos'),data)
    if high:data=sosfilt(butter(2,high,fs=RATE,btype='highpass',output='sos'),data)
    assert np.max(np.abs(data))>.0005,name
    data*=gain/max(.07,np.max(np.abs(data)))
    fade(data,attack,release)
    return (at,data)

library={}
def fx(name,duration,*parts):
    assert name not in library,name
    size=round(duration*RATE)
    track=np.zeros(size)
    for start,sound in parts:
        pos=round(RATE*start)
        assert 0<=pos<size and np.max(np.abs(sound[:size-pos]))>.001,name
        length=min(size-pos,len(sound))
        track[pos:pos+length]+=sound[:length]
    # Remove subsonic rumble and tame differences in perceived intensity
    # without flattening short transients. Ceiling leaves headroom for
    # Vorbis reconstruction and spatialisation.
    track=sosfilt(butter(2,43,fs=RATE,btype='highpass',output='sos'),track)
    fade(track,.0012,min(.12,duration*.19))
    track/=np.max(np.abs(track))
    energy=np.max(np.convolve(track**2,np.ones(720)/720,'valid'))**.5
    track=np.tanh(track*min(1.48,.29/max(energy,.05)))
    track*=min(1,.76/np.max(np.abs(track)))
    assert np.isfinite(track).all() and len(track)>RATE*.1,name
    library[name]=track

def design():
    L=layer
    # Short volleys, edges, impacts, arcs.
    fx('draw',.72,L('steel',.92),L('plate',.85,.29),L('gust',1.22,.3,.04))
    fx('unsheathe',.63,L('chain',1.22,.62),L('steel',1.24,.82,.055))
    fx('edge',.57,L('rush',1.22,cut=.05),L('clang',1.31,.5,.122))
    fx('swing',.54,L('rush',.88,cut=.046),L('lash',.83,.42,.18,low=3600))
    fx('thrust',.45,L('flint',.81),L('rush',1.49,.74,.03),L('chink',1.6,.29,.14))
    fx('haft',.72,L('oak',.68),L('plate',.81,.55,.09),L('oak',.84,.85,.247))
    fx('metal',.78,L('plate',.84,.75),L('clack',.77,.5,.15),L('chink',.86,.32,.24))
    fx('brace',.71,L('clack',.74),L('chain',.81,.7,.07),L('knock',.87,.85,.33))
    fx('guard',.67,L('clang',.67),L('thud',1.5,.57),L('plate',1.22,.33,.06))
    fx('buckler',.5,L('knock',1.08,.7),L('chink',1.21,.66),L('snap',.9,.75,.156))
    fx('bronze',.89,L('steel',.71),L('cask',.95,.47,.03),L('clack',.64,.52))
    fx('parry',.72,L('clang',.85),L('steel',1.38,.66,.085),L('thud',1.89,.3))
    fx('chain',.75,L('chain',.77),L('plate',.66,.47,.122),L('creak',1.34,.19))
    fx('maul',.93,L('thud',.71),L('clang',.71,.56),L('rolling',1.84,.52,.008))
    fx('rumble',1.23,L('rolling',1.69),L('knock',.72,.61,.082),L('shale',.69,.67,.176))
    fx('impact',.44,L('thud',1.42),L('lash',1.26,.36))
    fx('hammer',.58,L('clack',1.2,.69),L('clang',.88),L('hide',2.21,.33))
    fx('clatter',.68,L('plate',1.08,.83),L('chain',.99,.64,.097),L('clack',1.4,.51,.28))
    fx('bow',.68,L('creak',1.43),L('chain',1.5,.22),L('sigh',2,.36,.078))
    fx('arrow',.46,L('snap',.9),L('rush',1.49,.68,.018),L('steel',1.87,.4,.04))
    fx('hooves',.69,L('knock',1.63,.69),L('oak',1.39,.69,.05),L('knock',1.21,.83,.21),
       L('oak',1.11,.84,.32),L('plate',1.5,.4,.014))
    fx('stomp',.62,L('thud',1.26),L('shale',1.68,.37),L('knock',.92,.41,.054))
    fx('rising',.72,L('gust',1.34,.87),L('echo',1.44,.32,.02),L('steel',1.22,.33))
    fx('leap',.61,L('rush',.94,.83,reverse=True,cut=.026),L('knock',.91,.37),L('seeds',2.4,.29))
    fx('break',.85,L('split',.73),L('shale',1.11,.71,.13),L('thud',1.12,.84))
    fx('hammer_fall',.9,L('clang',.81,.87),L('plate',.66,.66,.086),L('thud',1.19,.73,.318))
    fx('click',.24,L('snap',1.52),L('chink',1.57,.5),L('oak',1.66,.38))
    fx('scroll',.37,L('tear',.85,.72),L('flint',1.18,.58,.13),L('gust',2.66,.55))
    # Cold wind and forge.
    fx('rune',.94,L('horn',1.97,.49),L('chink',1.19,.58),L('glass',1.6,.5,.101))
    fx('signal',1.12,L('horn',1.38,.79),L('clang',.73,.54),L('rolling',1.57,.48))
    fx('winter',1.01,L('gust',.86,.85),L('chink',1.13,.71),L('glass',1.84,.48,.12))
    fx('frost',.85,L('split',1.13),L('glass',1.54,.6),L('bark',1.62,.17,.1,reverse=True))
    fx('thunder',1.11,L('crack',.82),L('rolling',1.98,.67),L('thud',1.17,.77))
    fx('spark',.62,L('flint',1.11),L('sparks',1.63,.71,.088),L('clang',1.25,.25,.081))
    fx('bolt',.67,L('crack',1.31),L('snap',.7,.64),L('rolling',2,.39))
    fx('charged',.97,L('chain',.76,.48),L('sparks',1.63,.64),L('rolling',1.44,.72,.125))
    fx('ice',.7,L('chink',.93),L('split',1.22,.56,.165),L('glass',1.5,.61,.06))
    fx('trick',.83,L('caw',1.07,.64),L('seeds',1.31,.52,.083),L('drop',1.33,.79,.292))
    fx('rift',.82,L('portal',1.67,.88),L('chink',1.43,.67),L('echo',1.91,.33,reverse=True))
    fx('soul',1.11,L('sigh',1.2,.78),L('glass',1.48,.41,.019),L('hoot',.65,.43,.01))
    # Groves, loom and swift rivers.
    fx('wood',.66,L('oak',.79,.93),L('tear',.65,.63,.03),L('knock',.84,.48,.222))
    fx('groan',.8,L('creak',.77),L('swarm',.77,.45),L('oak',.82,.38,.188))
    fx('root',.85,L('split',.56),L('door',1.43,.64,.069),L('creak',1.06,.52,.08))
    fx('thorn',.55,L('tear',.82),L('rush',1.51,.7),L('seeds',1.89,.55,.064))
    fx('leaf',.77,L('flutter',.95,.68),L('tear',.81,.61,.012),L('gust',1.44,.57))
    fx('loom',.79,L('oak',1.23,.85),L('seeds',.93,.7,.05),L('oak',1.3,.57,.18),L('clack',1.3,.37,.31))
    fx('snap',.46,L('snap',.97),L('tear',1.22,.69),L('rush',1.27,.52,.057))
    fx('thread',.77,L('flutter',1.36,.41),L('glass',1.14,.42),L('portal',1.77,.34,reverse=True))
    fx('field',.8,L('hoot',1.63,.35),L('seeds',.92,.52),L('flutter',1.68,.59,.109))
    fx('reed',1.01,L('horn',1.81,.77),L('seeds',1.42,.34),L('sigh',2.1,.55,.14))
    fx('sickle',.45,L('rush',1.39,.69),L('steel',1.68,.91,.032))
    fx('water',.82,L('splash',.78,.74),L('stream',1.71,.67,.041))
    fx('swell',.9,L('surf',1.29,.89),L('rolling',1.47,.62,.148))
    fx('surge',.99,L('splash',.56,.84),L('surf',.94,.81,.037),L('thud',1.24,.56))
    fx('spray',.6,L('splash',1.31,.79),L('gust',1.52,.55),L('stream',2.31,.44))
    fx('foam',.79,L('glug',1.04,.87),L('stream',2.33,.39,.2))
    fx('bubble',.53,L('glug',1.56,.63,cut=.085),L('drop',1.39,.62,.058))
    fx('rain',.82,L('stream',2,.67),L('rolling',1.8,.47),L('caw',.86,.2,.102))
    fx('hurricane',1.06,L('gust',.91,.82),L('horn',1.44,.36,reverse=True),L('rush',.71,.79,.48))
    fx('swirl',.76,L('rush',1.11),L('echo',1.93,.43,.013,reverse=True),L('seeds',1.36,.21))
    # Paper, bells, drums and polished mirrors.
    fx('taiko',.89,L('hide',.78),L('knock',.62,.65),L('rolling',1.8,.29))
    fx('drum',.62,L('hide',1.16),L('oak',.87,.7),L('clack',1.28,.2))
    fx('roll',.8,L('oak',1.39,.75),L('hide',1.53,.61,.038),L('oak',1.16,.52,.201),
       L('hide',1.53,.69,.294),L('clack',1.23,.57,.37),L('hide',1.18,.74,.45))
    fx('mallet',.48,L('oak',1.42,.97),L('oak',1.33,.81,.132),L('cask',1.77,.6,.139))
    fx('peal',1.14,L('bells',.89,.84),L('cask',.84,.5),L('sigh',1.67,.43,.042))
    fx('prayer',.87,L('bells',1.36),L('oak',.83,.41,.19),L('flutter',1.45,.42))
    fx('paper',.65,L('flutter',1.11,.79),L('tear',1.15,.84),L('rush',1.44,.38,.139))
    fx('fan',.65,L('snap',1.54,.72),L('gust',1.64,.7),L('flutter',1.88,.61),L('oak',.85,.7,.21))
    fx('fold',.57,L('tear',1.2,.65),L('oak',1.38,.73,.11),L('flint',1.38,.8,.21))
    fx('mirror',.77,L('chink',1.34,.73),L('glass',1.45,.5),L('sigh',2.2,.39,.085))
    fx('moon',.93,L('sigh',1.79,.72),L('drop',.78,.53),L('glass',.68,.37,.017))
    fx('glint',.53,L('chink',1.52),L('bells',1.79,.41,.043),L('rush',1.38,.4))
    fx('refract',.9,L('clang',1.26,.62),L('drop',1.04,.47,.16),L('glass',1.55,.56,.11))
    fx('gale',.69,L('gust',1.87,.92),L('rush',1.27,.76,.182),L('flutter',1.28,.36))
    fx('whistle',.6,L('gust',1.94,.76),L('hoot',1.81,.51,.015),L('tear',1.24,.43))
    fx('torrent',1,L('hide',1.24,.67),L('lash',.83,.61),L('surf',1.47,.65),L('steel',1.12,.6))
    # Sand, sistrum, jaws and the barque.
    fx('sistrum',.8,L('seeds',1.14,.91),L('chink',.86,.52),L('bells',1.68,.48,.034))
    fx('measure',.98,L('chain',.9,.81),L('chink',.9,.67,.085),L('cask',1.41,.63,.24))
    fx('judgment',1.15,L('cask',.67,.84),L('clang',.67,.76),L('seeds',.8,.48,.16))
    fx('sand',.83,L('seeds',.75,.79),L('shale',1.13,.49),L('gust',1.5,.57,.25))
    fx('dune',.94,L('gust',.94,.88),L('seeds',1.21,.86),L('swarm',1.34,.33,.13))
    fx('storm',1.2,L('gust',1.11,.7),L('door',1.39,.66,.09),L('sparks',1.06,.53,.127),L('rolling',1.57,.61))
    fx('fire',1,L('sparks',1.28,.6),L('flare',1.86,.83),L('clack',.77,.49))
    fx('blaze',.84,L('flare',1.66,.92,cut=.288),L('flint',.76,.66),L('sparks',2,.57,.082))
    fx('ray',.63,L('clang',1.53,.57),L('flare',2.41,.69,cut=.17),L('chink',1.19,.67))
    fx('sun',.9,L('cask',1.29,.74),L('bells',1.38,.69),L('flare',1.72,.59,.056))
    fx('noon',1,L('clang',1.23,.78),L('hide',1.35,.67),L('sparks',1.46,.65,.116))
    fx('stone',.76,L('knock',.91,.73),L('shale',1.38,.71),L('oak',.66,.63,.06))
    fx('falling',.94,L('shale',.98,.83),L('door',1.02,.58),L('thud',.84,.61,.3))
    fx('slab',1.22,L('door',.92),L('rolling',1.57,.61),L('clack',.99,.65,.603))
    fx('tooth',.57,L('clack',.84,.84),L('split',1.6,.6),L('snort',1.42,.46,.066))
    fx('jaws',.8,L('growl',1.86,.6),L('splash',.93,.79),L('clack',.72,.86,.206))
    fx('oar',.84,L('creak',1.36,.71),L('splash',.91,.78,.073),L('stream',1.6,.46))
    fx('spit',.49,L('splash',1.29,.73),L('hiss',2.21,.71),L('rush',1.31,.61))
    fx('swallow',.75,L('glug',1.23,.85),L('snort',1.46,.5),L('swarm',1.54,.37))
    # Masks, underworld and the void beyond the crowns.
    fx('choir',1.24,L('sigh',1.42,.79),L('horn',.84,.49),L('creak',.66,.29,.12))
    fx('omen',1.08,L('echo',1.36,.79),L('chink',.69,.55,.124),L('sigh',1.67,.5))
    fx('eclipse',1.1,L('horn',1.51,.59,reverse=True),L('flare',1.89,.65),L('rolling',1.74,.57))
    fx('signal_end',.8,L('glass',1.55,.79),L('sigh',1.56,.63),L('clack',1.49,.47))
    fx('dim',.77,L('sigh',1.5,.76,cut=.275),L('glass',1.21,.31))
    fx('veil',.87,L('gust',1.33,.82,reverse=True),L('sigh',1.57,.8),L('clack',.82,.38,.184))
    fx('void',1.15,L('echo',1.36,.85),L('rolling',1.37,.57),L('glass',1.25,.4,.051))
    fx('passage',1.66,L('portal',1.1,.88),L('door',1.1,.57,.21),L('echo',1.09,.77))
    fx('open',1.42,L('cask',.93,.66),L('bells',1.18,.66),L('sigh',1.31,.5),L('door',1.31,.36,.225))
    fx('seal',.98,L('drop',.89,.76,.173),L('clack',1.11,.69),L('glass',1.17,.54),L('hide',1.28,.26))
    fx('lock',.34,L('clack',1.11,.83),L('chink',1.25,.76),L('knock',1.13,.66))
    fx('deny',.33,L('knock',1.39,.84),L('knock',1.36,.74,.098),L('plate',1.6,.24))
    fx('reveal',.81,L('tear',.87,.68),L('drop',1.24,.74,.063),L('seeds',1.13,.34,.031))
    fx('shatter',.86,L('split',1.28,.72),L('glass',1.12,.73),L('clang',1.31,.64,.049))
    fx('summon',1.24,L('horn',1.86,.58),L('creak',.81,.31),L('sigh',1.17,.6,.08),L('thud',.86,.58))
    fx('dissolve',1.92,L('echo',.82,.75,reverse=True),L('sigh',.83,.69),L('glass',.87,.56,.08))
    fx('last',1.87,L('thud',.71,.86),L('crack',.59,.49),L('rolling',1.12,.65,.123),L('bells',.74,.47,.237))
    fx('aether',.78,L('drop',.95,.57),L('sigh',1.65,.72),L('sparks',2.3,.53))
    # Animal calls and lightweight vocal textures.
    fx('wing',.67,L('gust',1.96,.79),L('flutter',1.53,.67),L('rush',1.42,.61,.19))
    fx('wingbeat',.8,L('flutter',1.46,.72),L('gust',2.01,.79),L('gust',2.2,.68,.26))
    fx('talon',.63,L('caw',1.49,.71),L('steel',1.24,.59),L('flutter',1.35,.4))
    fx('raven',.55,L('raven'))
    fx('caw',.66,L('caw',.93))
    fx('owl',.78,L('hoot',.81,.9),L('hoot',.75,.61,.29))
    fx('ibis',.53,L('caw',1.63,.69),L('hoot',1.24,.76,.089))
    fx('eagle',1.19,L('eagle',1.19),L('gust',1.1,.51))
    fx('wail',1.11,L('eagle',.64,.63),L('sigh',1.06,.75))
    fx('snort',.7,L('snort',.98))
    fx('bull',1.05,L('growl',1.19,.7),L('snort',.79,.84,.17),L('knock',.89,.35))
    fx('roar',.91,L('lion',.94),L('growl',1.34,.49),L('rolling',2,.32))
    fx('cat',.81,L('lion',1.04))
    fx('hound',.62,L('bark',.83),L('growl',1.63,.67))
    fx('snarl',.79,L('growl',1.39))
    fx('howl',1.01,L('bark',.76,.61),L('horn',1.67,.45),L('growl',1.18,.62,.022))
    fx('breath',.84,L('sigh',1.61,.85,cut=.18),L('creak',1.22,.19))
    fx('grunt',.39,L('snort',1.32,.82,cut=.024),L('knock',1.4,.51))
    fx('rasp',.65,L('sigh',1.42,.64,cut=.13),L('hiss',1.58,.42),L('creak',1.71,.65))
    fx('hiss',.84,L('hiss',1.18,.92))
    fx('cobra',.91,L('hiss',1.42,.67),L('swarm',1.36,.68),L('seeds',1.28,.55))
    fx('beetle',.64,L('swarm',1.67,.8),L('flutter',2.13,.64))
    fx('chitin',.51,L('tear',1.16,.7),L('swarm',1.93,.76),L('snap',1.81,.49,.089))
    fx('ghost',.92,L('sigh',1.75,.7),L('hoot',.69,.55),L('chain',1.4,.18,.061))
    fx('yelp',.45,L('bark',1.34,.79),L('flint',.75,.4))
    fx('trill',.66,L('hoot',2.16,.72),L('hoot',2.27,.6,.135),L('seeds',1.66,.43))
    fx('puff',.47,L('sigh',2.42,.8,cut=.264),L('flutter',2.6,.49))
    fx('squeal',.57,L('eagle',1.59,.68,cut=.131),L('plate',1.16,.42))
    fx('crumble',.73,L('shale',1.08,.72),L('knock',1.13,.81,.099),L('seeds',1.82,.43))
    fx('toll',1.4,L('cask',.74,.68),L('clang',.61,.61),L('chain',1.22,.23,.121))
    fx('rest',1.43,L('sigh',1.09,.7),L('glass',1.29,.39),L('plate',.71,.41,.283))
    fx('lash',.48,L('lash',1.31,.84),L('rush',1.61,.62),L('chain',1.82,.38,.093))
    fx('swarm',.83,L('swarm',1.34,.83),L('flutter',1.75,.54),L('hiss',1.48,.29))
    fx('seeds',.8,L('seeds',1.16,.82),L('tear',1.06,.53,.008),L('sigh',2,.39))
    fx('bells',.79,L('bells',1.28,.78),L('chink',1.57,.59))
    fx('jade',.72,L('drop',1.26,.8),L('glass',1.87,.45,.067),L('oak',1.38,.37))

def encode(pair):
    name,samples=pair
    path=OUT/f'{name}.ogg'
    raw=np.rint(samples*32767).astype('<i2').tobytes()
    command=['ffmpeg','-loglevel','error','-y','-f','s16le','-ar',str(RATE),'-ac','1','-i','-',
        '-fflags','+bitexact','-flags:a','+bitexact','-codec:a','libvorbis','-q:a','4',str(path)]
    subprocess.run(command,input=raw,check=True)
    check=subprocess.check_output(['ffmpeg','-loglevel','error','-i',str(path),'-f','f32le','-'])
    v=np.frombuffer(check,dtype='<f4')
    assert abs(len(v)-len(samples))<=1024 and .15<np.max(abs(v))<1,name
    return v

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--review',action='store_true',help='Also export a local review reel from the final Ogg files')
    args=parser.parse_args()
    design()
    OUT.mkdir(exist_ok=True,parents=True)
    with ThreadPoolExecutor(max_workers=3) as pool:
        decoded=list(pool.map(encode,library.items()))
    if args.review:
        dest=ROOT/'build/foley'
        dest.mkdir(exist_ok=True,parents=True)
        reel=[];offset=0
        for name,v in zip(library,decoded):
            print('%6.2f  %s'%(offset/RATE,name))
            reel.extend((v,np.zeros(2400)))
            offset+=len(v)+2400
        write(dest/'review.wav',RATE,(np.concatenate(reel)*24576).astype(np.int16))
    print(len(decoded),'decoded mono effects at',RATE,'Hz')
