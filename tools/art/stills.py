"""Cameras for the animation folios. Each signed angle keeps the active
hand (or head) clear of the body at the first contact of that move."""
from typing import NamedTuple

CAMERA={
    'thor':(48,-45,39),'loki':(38,-37,-41),'hel':(-34,28,-19),'tyr':(47,-43,32),
    'odin':(44,23,-42,49),'draugr_jarl':(44,-39,-34),'mountain_troll':(38,-51,49),
    'valkyrie_trial':(43,-38,22),'draugr_warrior':(41,-35),'draugr_archer':(56,),
    'frost_wight':(42,),'runic_wolf':(-46,),'dvergr_smith':(-37,),
    'veles':(34,-38,41),'mokosh':(28,32,-32),'stribog':(-22,43,-35),
    'dazhbog':(29,13,-44),'perun':(46,27,-25,38),'leshy':(34,-26,-39),
    'vodyanoy':(33,-38,29),'poludnitsa':(-31,45,19),'forest_lesser':(36,),
    'kikimora':(-33,),'upyr':(-29,),'nav_shadow':(39,),'polevik':(-26,),
    'fujin':(-31,33,23),'raijin':(-24,28,-11),'tsukuyomi':(31,-35,-22),
    'susanoo':(43,-34,22),'amaterasu':(-26,27,-32,23),'oni_chieftain':(36,-27,-38),
    'daitengu':(-26,46,16),'kappa_elder':(26,-29,-46),'karasu_tengu':(-41,),
    'kappa_scout':(37,),'hitodama':(29,),'karakasa_obake':(29,),'yuki_onna':(-23,),
    'anubis':(34,-27,-33),'sobek':(-39,46,24),'sekhmet':(41,-43,47),'set':(38,25,-36),
    'ra':(41,-28,24,-33),'embalmed_guardian':(49,-31,39),'solar_scarab':(-38,-51,23),
    'sphinx_guardian':(31,-36,36),'tomb_sentinel':(43,-26),'mummy_spearman':(48,),
    'scarab_cluster':(-28,),'nile_crocodile':(38,),'sand_wraith':(-43,),
    'ares':(44,-34,34),'athena':(-31,41,-33),'poseidon':(42,-29,36),
    'hades':(37,-34,46),'zeus':(44,-23,34,-39),'medusa':(19,-23,32),
    'minotaur':(-39,43,-36),'cyclops_smith':(34,-29,-44),'spartoi_warrior':(47,-31),
    'spartoi_archer':(56,),'harpy':(26,-39),'satyr':(29,),'bronze_automaton':(37,),
    'nameless':(37,-34,16,24,-20,-16,16,-24),'echo_sentry':(-41,45),'rune_leech':(-29,)
}

# One angle for each of the three stills. Offsets in game ticks from
# release, not clip percentages. The second image is always tick zero.
BEFORE={
    'thor':(9,8,7),'hel':(8,10,7),'loki':(9,16,7),'odin':(7,28,12,10),
    'dazhbog':(11,10,9),'stribog':(12,11,8),'veles':(11,13,9),'perun':(9,6,9,10),
    'raijin':(9,5,11),'susanoo':(8,7,10),'amaterasu':(13,11,10,15),
    'sobek':(7,10,8),'sekhmet':(7,11,6),'ra':(10,9,13,11),
    'minotaur':(9,8,6),'cyclops_smith':(10,9,7),'zeus':(9,12,10,13),
    'nameless':(12,10,12,10,9,13,12,12)
}
AFTER={
    'thor':(5,11,11),'hel':(8,18,14),'loki':(8,11,7),'tyr':(12,7,11),
    'odin':(8,5,13,11),'draugr_jarl':(6,5,11),'mountain_troll':(3,8,10),
    'mokosh':(10,7,13),'stribog':(13,22,10),'dazhbog':(43,32,12),
    'perun':(5,8,13,26),'poludnitsa':(7,6,22),'veles':(9,10,13),
    'fujin':(9,25,11),'raijin':(9,16,14),'tsukuyomi':(8,13,18),
    'susanoo':(8,16,19),'amaterasu':(19,15,37,18),'oni_chieftain':(7,9,9),
    'sekhmet':(8,18,16),'set':(6,13,18),'ra':(9,9,18,16),
    'embalmed_guardian':(16,6,11),'solar_scarab':(8,5,12),
    'ares':(14,9,17),'athena':(9,7,20),'poseidon':(9,11,5),'hades':(8,16,10),
    'zeus':(10,13,16,24),'minotaur':(9,6,16),'cyclops_smith':(21,5,3),
    'nameless':(9,11,10,12,9,24,24,60)
}

# Select a single strong pose for the materials sheet by move, column.
PICK={
    'thor':(2,1),'loki':(2,1),'hel':(2,1),'tyr':(1,1),'odin':(4,1),
    'draugr_jarl':(3,1),'valkyrie_trial':(1,1),'mountain_troll':(1,0),
    'dvergr_smith':(1,1),'veles':(2,1),'mokosh':(1,1),'stribog':(2,0),
    'dazhbog':(3,0),'perun':(4,0),'leshy':(1,1),'vodyanoy':(3,1),'poludnitsa':(3,1),
    'fujin':(2,1),'raijin':(2,1),'tsukuyomi':(1,1),'susanoo':(3,1),
    'amaterasu':(1,1),'oni_chieftain':(3,1),'daitengu':(3,1),'kappa_elder':(2,1),
    'anubis':(3,1),'sobek':(1,0),'sekhmet':(1,0),'set':(2,0),'ra':(3,0),
    'embalmed_guardian':(2,1),'solar_scarab':(2,0),'sphinx_guardian':(1,1),
    'ares':(2,0),'athena':(1,0),'poseidon':(1,1),'hades':(1,1),'zeus':(1,1),
    'medusa':(3,1),'minotaur':(1,1),'cyclops_smith':(2,1),'nameless':(1,1)
}
GESTURES={111:'Приветствие',112:'Обмен',113:'Направление',110:'Поражение',114:'Выход к алтарю'}

class Study(NamedTuple):
    slot:int
    title:str
    angle:int
    steps:tuple
    lead:int

def movement(row,gestures):
    key=row[0]
    moves=row[-1].split(';') if row[-1] else []
    assert len(moves)==len(CAMERA.get(key,())),key
    for i,move in enumerate(moves):
        wind,_,shape,_,_,_,_,name=move.split(' ',7)
        assert name!=shape,(key,name)
        lead=int(wind)+(10 if key=='nameless' and i<5 else 0)
        first=BEFORE[key][i] if key in BEFORE else max(4,round(lead*.29))
        after=AFTER[key][i] if key in AFTER else (3 if shape=='bolt' else 7)
        assert 0<first<lead
        yield Study(i+1,name,CAMERA[key][i],(lead-first,lead,lead+after),lead)
    for slot,lead,title in gestures:
        if slot==110:
            yield Study(slot,GESTURES[slot],-35,(3,10,18),0)
        elif slot==114:
            yield Study(slot,GESTURES[slot],12,(7,32,55),0)
        elif slot in GESTURES:
            yield Study(slot,GESTURES[slot],(-25,31,-38)[slot-111],(2,6,11),0)
        else:
            assert slot in (101,102)
            yield Study(slot,title,38 if slot==102 else -40,(lead-4,lead,lead+5),lead)
