"""The sound palette for each actor. Columns are id, English display name,
pitch / idle / hurt / end / basic strike, then one entry per move. The shape
is checked against the actual attack before export to catch reordered rows."""
ACTORS="""
thor|Thor|.95 metal grunt hammer_fall hammer|hammer charged swing Mjölnir|ring rising maul Ground pound|mark spark thunder Thunder marks
loki|Loki|1.13 leaf puff rift edge|mirror trick rift Three reflections|dash snarl hound Wolf rush|swap paper trick Switch
hel|Hel|.95 soul rasp dissolve ice|cone winter frost Breath of death|call omen summon The buried|half rune soul Border of life
tyr|Týr|.94 chain metal hammer_fall swing|combo draw edge Three cuts|rails chain lash Border chain|parry brace parry Reprisal
odin|Odin|.82 raven grunt rest thrust|pierce rune bolt Gungnir|twins caw wing Thought and Memory|sector signal ice Rune circle|dash hooves thunder Sleipnir's charge
draugr_jarl|Draugr Jarl|.78 rasp clatter hammer_fall edge|cone unsheathe swing Overhead axe|cone breath frost Barrow breath|call signal summon Warband
mountain_troll|Mountain Troll|.77 snort grunt slab impact|bolt falling rumble Boulder|cone wood break Club|dash bull stomp Charge
valkyrie_trial|Valkyrie of Trials|1.09 wingbeat metal rest thrust|dash wing talon Dive|combo unsheathe thrust Spear flurry|guard brace guard Shield stance
draugr_warrior|Buried Warrior|.84 rasp grunt clatter impact|cone metal edge Warrior's axe|guard brace buckler Broken shield
draugr_archer|Dead Archer|.94 rasp puff clatter arrow|bolt bow arrow Dead arrow
frost_wight|Frost Wight|1.17 ghost ice dim frost|cone soul frost Icy touch
runic_wolf|Rune Wolf|1.07 snarl yelp howl hound|leap snarl hound Guardian leap
northern_raven|Northern Raven|.98 raven caw wingbeat wing
dvergr_smith|Dvergr Smith|1.09 hammer grunt hammer_fall hammer|cone haft hammer Smith's mallet
veles|Veles|.86 groan snort rest wood|roots groan root Stirring roots|snake hiss cobra Serpent shadow|call reed summon Herd mist
mokosh|Mokosh|1.12 loom puff thread snap|weave loom thread Warp and weft|spindle thread snap Bound spindle|garden field leaf Living field
stribog|Stribog|.82 reed breath dim gale|fan whistle gale Wind blades|wind reed hurricane Shifting wind|vortex rising swirl Twin whirlwinds
dazhbog|Dazhbog|1.03 field metal rest thrust|sweep prayer ray Solar sweep|discs glint sickle Searing disks|sun sun noon Noon in his palm
perun|Perun|.85 rain grunt last swing|axe unsheathe bolt Sky axe|rod charged thunder Ground the lightning|guard wood guard Oak shield|oak groan root Oak ring
leshy|Leshy|.86 groan wood crumble root|roots wood root Forest roots|grove leaf groan Change trees|call field reed Forest call
vodyanoy|Vodyanoy|.78 foam swallow surge water|line water spray Water arm|bubbles foam bubble Bubbles|wave swell surge Whirlpool wave
poludnitsa|Lady Midday|1.19 field puff dim sickle|cone draw sickle Sickle|line seeds gale Dry wind|sun spark noon Still noon
forest_lesser|Little Wood Spirit|1.26 leaf wood crumble thorn|cone leaf thorn Root push
kikimora|Marsh Kikimora|1.22 swarm spit foam spit|bolt foam spit Mud spit
upyr|Upyr|1.13 hiss rasp ghost tooth|leap rasp tooth Bloody bite
nav_shadow|Nav Shadow|.75 ghost puff dissolve void|bolt veil void Dark orb
polevik|Polevik|1.27 field puff leaf wood|cone field wood Sheaf
domovoy|Domovoy|.92 trill grunt leaf wood
fujin|Fūjin|.92 paper snort dim gale|four fan gale Fan of winds|inhale breath hurricane The wind bag|springs fold leap Air steps
raijin|Raijin|.99 mallet grunt toll drum|ring roll taiko Thunder ring|rhythm mallet drum Three beats|drums bells bolt Drum spirits
tsukuyomi|Tsukuyomi|.97 moon glint dissolve mirror|crescent glint sickle Moon crescent|echo mirror refract Echo of motion|dusk moon eclipse Night side
susanoo|Susanoo|.88 rain metal surge edge|tide swell torrent Tidal cut|combo draw edge Storm sword|eight cobra jaws Eight heads
amaterasu|Amaterasu|1.09 prayer glint rest ray|beams mirror ray Mirror beams|orbit bells glint Magatama rings|reflect peal refract Return the sun|eclipse veil eclipse Brief eclipse
oni_chieftain|Oni Chieftain|.79 bull grunt hammer_fall impact|cone chain break Kanabō|leap snarl leap Oni leap|dash roll stomp Stampede
daitengu|Daitengu|.99 wingbeat caw wing talon|cone fan gale Fan|dash wing talon Wind passage|ledge paper swirl Ledges
kappa_elder|Kappa Elder|.94 foam swallow water water|cone fold impact Sweep|line foam spray Water jet|dash swell surge River rush
karasu_tengu|Karasu Tengu|1.04 caw yelp wingbeat talon|dash raven talon Raven dive
kappa_scout|Young Kappa|1.26 bubble puff foam water|cone foam water Kappa push
kodama|Kodama|1.19 trill puff jade wood
hitodama|Hitodama|1.29 glint puff aether spark|bolt mirror spark Ember
karakasa_obake|Karakasa Obake|1.18 paper puff fold snap|leap fold leap Umbrella leap
yuki_onna|Yuki Onna|1.12 winter rasp dim frost|cone winter frost Snow breath
anubis|Anubis|.89 sistrum metal toll wood|rays sistrum ray Funerary bands|call omen summon Keepers of the scales|scales measure judgment Weighing of the heart
sobek|Sobek|.78 jaws snort surge swing|lunge swell surge Ambush from the water|jaws snarl jaws Jaws|river oar torrent Nile current
sekhmet|Sekhmet|1.08 cat grunt roar talon|leap cat leap Lion leap|scorch fire blaze Scorching trail|combo roar thrust Spear of rage
set|Set|.9 sand rasp storm wood|blade sand lash Sand blade|ridge falling break Ridge|haze dune storm Sandstorm
ra|Ra|.87 oar metal last ray|rays sun ray Sun spears|uraeus hiss cobra Uraeus|noon peal noon Zenith|night oar eclipse Night journey
embalmed_guardian|Embalmed Guardian|.91 rasp clatter crumble edge|combo draw sickle Khopesh|line paper lash Bindings|mark sistrum seal Mark of the sarcophagus
solar_scarab|Solar Scarab|.81 beetle chitin crumble chitin|dash beetle stone Rush|boulder noon rumble Sun ball|emerge sand falling Burrow
sphinx_guardian|Guardian Sphinx|.78 snarl grunt slab impact|paw roar talon Paw|leap rising leap Leap|cone dune sand Breath
tomb_sentinel|Tomb Sentinel|.97 metal clatter hammer_fall sickle|cone metal sickle Khopesh|guard brace buckler Tomb shield
mummy_spearman|Mummified Spearman|1.03 rasp puff paper thrust|line haft thrust Lunge
scarab_cluster|Scarab Swarm|1.29 beetle chitin crumble chitin|cone beetle chitin Swarm
nile_crocodile|Nile Crocodile|.91 snarl snort surge jaws|dash water jaws Lunge
temple_ibis|Temple Ibis|1.14 ibis caw wing wingbeat
sand_wraith|Sand Wraith|1.12 dune puff sand sand|bolt dune sand Sand
ares|Ares|.88 bronze metal hammer_fall thrust|combo metal thrust Spear flurry|dash brace guard Shield charge|phalanx signal bronze Phantom phalanx
athena|Athena|1.05 owl buckler rest thrust|wall brace bronze Shield lines|tactic draw thrust Tactician's spear|gaze hiss judgment Gaze of the Aegis
poseidon|Poseidon|.81 swell grunt surge thrust|wave swell surge Tide|eddies foam swirl Twin whirlpools|fault bronze break Earth trident
hades|Hades|.81 choir metal dissolve thrust|veil veil thrust Helm of invisibility|beats howl hound Three maws|crossing omen void Cracks in the boundary
zeus|Zeus|.89 rain grunt last bolt|fork charged bolt Lightning spears|eagle eagle wingbeat Eagle pass|links spark thunder Cloud links|height signal rumble Height of Olympus
medusa|Medusa|1.01 cobra rasp crumble hiss|gaze hiss stone Gorgon's gaze|bolt cobra spit Venom spit|cone swarm tooth Serpent strike
minotaur|Minotaur|.89 snort grunt hammer_fall edge|charge bull hooves Charge|cone draw swing Wide swing|combo metal edge Double cut
cyclops_smith|Cyclops Smith|.74 hammer grunt slab hammer|slam rising maul Hammer blow|shards metal break Shards|boulder groan rumble Boulder
spartoi_warrior|Spartoi Warrior|1.07 brace metal clatter thrust|line haft thrust Spear|guard brace buckler Shield
spartoi_archer|Spartoi Archer|1.14 metal puff clatter arrow|bolt bow arrow Arrow
harpy|Harpy|1.01 wingbeat squeal wing talon|cone breath wail Shriek|dash wing talon Dive
satyr|Satyr|1.08 reed grunt rest impact|cone snort impact Defensive shove
bronze_automaton|Bronze Automaton|.75 bronze clatter hammer_fall maul|fist brace maul Fist
sacred_owl|Sacred Owl|1.17 owl caw wing wingbeat
nameless|The Nameless|.89 void ghost dissolve void|lance rune bolt Runic lance|thorns groan root Roots of oblivion|mirrors mirror shatter Broken mirrors|sundial sun ray Alien sun|shadow wing thunder Sky shadow|grove omen thorn Root and lance|sand storm eclipse Sand and sky shadow|refraction moon refract Mirror and sun
echo_sentry|Echo Sentry|.9 clatter metal shatter thrust|line rising thrust Spear shard|dash rift edge Sentry rush
rune_leech|Rune Leech|1.28 swarm puff aether spit|bolt aether spit Leech spit
"""

# All activated rewards. Cooldown-only passives are called at trigger time.
POWERS="""
mjolnir swing
illusion_brooch trick
hel_staff frost
oath_blade brace
gungnir bolt rune
feather_ward wing
veles_staff root
fate_amulet soul
wind_knot_amulet gale
abundance_bowl field
perun_axe thunder
river_ward surge
wind_mantle wingbeat
thunder_drum taiko mallet
moon_mirror mirror
kusanagi torrent
yata_shield refract
oni_kanabo break chain
tengu_fan fan
kappa_shield water
sobek_spear jaws
lion_blade roar
uas_staff sand
ra_staff ray sun
ares_spear thrust
aegis_shield guard
poseidon_trident surge
hades_veil veil
olympian_javelin bolt
gorgon_charm cobra
horn_ward hooves
forge_ward hammer
"""

EVENTS="""
rite.start summon|Начинается ритуал|Ritual begins
rite.seal seal|Печать установлена|Seal installed
rite.win open|Испытание пройдено|Trial won
rite.dismiss dim|Призыв угасает|Summon fades
rite.pylon peal|Пилон зажёгся|Pylon ignites
rite.shutdown last|Венцы распадаются|Crowns break apart
rite.dissolve dissolve|Эхо угасает|The echo fades
rite.gate passage|Открывается проход|Passage opens
rite.travel rift|Камень пути отзывается|Waystone stirs
rite.recover reveal|Потерянное возвращено|Belongings recovered
rite.award jade|Награда получена|Reward claimed
rite.repair hammer|Кузня звенит|Forge rings
rite.entry scroll|Запись в Летописи|Chronicle entry
rite.trade click|Обмен завершён|Trade complete
rite.discover reveal|Найдена надпись|Inscription discovered
rite.garden leaf|Срезаны стебли|Stalks cut
rite.offer wood|Подношение принято|Offering accepted
combat.lock lock|Цель зафиксирована|Target locked
combat.break shatter|Защита разрушена|Guard broken
combat.block guard|Щит принял удар|Shield blocks
combat.reflect parry|Снаряд отражён|Projectile reflected
combat.catch buckler|Мьёльнир возвращается|Mjölnir returns
combat.hit impact|Попадание|Hit
combat.hammer hammer|Молот ударяет|Hammer strikes
combat.deflect deny|Удар отклонён|Blow deflected
combat.escape wing|Цель ускользает|Target slips away
combat.root root|Корни тянутся вверх|Roots rise
combat.glass mirror|Луч отражается|Beam reflects
combat.charge charged|Разряд накапливается|Charge builds
combat.knot snap|Узел разорван|Knot breaks
combat.faint dim|Поле угасает|Field fades
combat.cancel fold|Подготовка прервана|Action cancelled
combat.sink stomp|Тяжёлый шаг|Heavy footfall
combat.sun ray|Вспышка солнца|Solar flash
combat.drum drum|Удар по барабану|Drum struck
combat.snap ice|Лёд трескается|Ice cracks
combat.flare fire|Огонь разгорается|Flames flare
combat.raven caw|Ворон кричит|Raven calls
combat.beak talon|Когти рассекают воздух|Talons slash
combat.night eclipse|Свет меркнет|The light dims
combat.bandage thread|Союзник перевязан|Ally bandaged
"""

def compose(roster,objects):
    from pathlib import Path
    from collections import Counter
    root=Path(__file__).resolve().parents[2]/'common/resources/assets/echopantheons'
    sources={p.stem for p in (root/'sounds').glob('*.ogg')}
    events,translated,captions={},[],{'ru_ru':{},'en_us':{}}
    def event(key,clip,ru,en,pitch=1,category='hostile'):
        assert key not in events,key
        assert clip in sources,(key,clip)
        sub='subtitles.echopantheons.'+key
        captions['ru_ru'][sub]=ru
        captions['en_us'][sub]=en
        events[key]={'category':category,'subtitle':sub,
                     'sounds':[{'name':'echopantheons:'+clip,'pitch':round(pitch,3)}]}
    for line in ACTORS.strip().splitlines():
        key,name,base,*parts=line.split('|')
        rate,idle,hurt,end,hand=base.split()
        rate=float(rate)
        _,ru,group,rank,_,_,_,_,temper,row=roster[key]
        moves=row.split(';') if row else []
        assert len(parts)==len(moves),key
        prefix='entity.'+key+'.'
        def actor(label,clip,a,b,tone=1):
            event(prefix+label,clip,ru+' • '+a,name+' • '+b,rate*tone,
                  'neutral' if temper!='hostile' and rank=='mob' else 'hostile')
        actor('idle',idle,'Рядом','Nearby')
        actor('hurt',hurt,'Ранение','Hurt')
        actor('end',end,'Поражение','Defeat')
        if temper!='hostile' and rank=='mob':
            actor('reply','hiss' if key=='nile_crocodile' else idle,'Отклик','Responds',1.17)
        if rank in ('god','chief','final','mini'):
            tone=('signal','reed','peal','judgment','bronze','void')[group]
            actor('tell.shift',tone,'Смена фазы','Phase shift')
            actor('strike.shift','eclipse' if group==5 else 'signal_end','Новая фаза','New phase')
            actor('tell.melee','metal' if hand in ('edge','hammer','swing','thrust') else 'rising',
                  'Замах','Prepares to attack',1.15)
            actor('strike.melee',hand,'Удар вблизи','Close strike')
        if key in ('loki','leshy'):
            actor('tell.copy','leaf' if key=='leshy' else 'click','Бросок копии','Decoy winds up')
            actor('strike.copy','thorn' if key=='leshy' else 'arrow','Копия атакует','Decoy attacks')
        kinds=Counter()
        notes=[key,name]
        tells=set()
        for part,move in zip(parts,moves):
            shape,tell,hit,english=part.split(' ',3)
            spec=move.split(' ',7)
            assert shape==spec[2],(key,shape,spec[2])
            assert tell not in tells and tell!=hit,(key,tell,hit)
            tells.add(tell)
            notes.append(english)
            kinds[shape]+=1
            tag=shape if kinds[shape]==1 else shape+'_'+str(kinds[shape])
            # Both phases use one sound event. Only the live HUD knows the beat count.
            title,caption=('Ритм барабанов','Drum rhythm') if shape=='rhythm' else (spec[7],english)
            actor('tell.'+tag,tell,'Подготовка • '+title,'Prepare • '+caption)
            actor('strike.'+tag,hit,title,caption)
        translated.append(notes)
    assert len({r[0] for r in translated})==len(roster)==73
    for line in POWERS.strip().splitlines():
        key,hit,*start=line.split()
        ru=objects[key][0]
        en=key.replace('_',' ').title()
        event('relic.'+key,hit,ru,en,category='player')
        if start:event('relic.'+key+'.tell',start[0],ru+' • Зарядка',en+' • Charging',category='player')
    for line in EVENTS.strip().splitlines():
        event_key,ru,en=line.split('|')
        key,clip=event_key.split()
        event(key,clip,ru,en,category='block' if key.startswith('rite.') else 'player')
    used={entry['sounds'][0]['name'].split(':')[1] for entry in events.values()}
    assert used==sources,('unassigned sounds',sources-used)
    for name in ('bough','sickle','tide','prow','marble','eclipse'):
        assert (root/'sounds/music'/(name+'.ogg')).is_file()
        events['music.'+name]={'category':'music','sounds':[
            {'name':'echopantheons:music/'+name,'stream':True}]}
    return events,translated,captions
