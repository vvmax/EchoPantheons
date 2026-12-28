"""Short replies. 111 opens a conversation, 112 accepts a trade or gift,
113 means that the guide has a destination and starts walking or flying."""
from .motion import dip

def answer(m):
    key=m.id
    def talk(*rows):
        return dip(m,0,(0,{}),*rows,(rows[-1][0]+6,{}))
    if key=='dvergr_smith':
        # The smith squints, feels the weight of the metal and presents it.
        greeting=talk((5,dict(head=(7,16,6),chest=-5,right_elbow=-11)),
                      (12,dict(head=(-4,-3,-5),left_arm=(-29,5,8),left_elbow=-25)))
        exchange=talk((5,dict(head=15,left_arm=(-12,-4,-12),left_elbow=-48)),
                      (10,dict(head=9,chest=(7,-14,0),left_arm=-27,left_elbow=-11)),
                      (15,dict(head=-2,chest=4,left_arm=(-59,-6,-8),left_elbow=4)))
        return {111:greeting,112:exchange}
    if key=='satyr':
        # Tip the horns and sweep an arm out while balancing on split hooves.
        return {111:talk((6,dict(head=(-8,15,12),chest=(7,-14,-4),tail=-29)),
                         (13,dict(head=(11,8,-2),chest=-5,left_arm=(-53,-6,32),tail=25))),
                112:talk((5,dict(chest=(17,-14,-3),head=(3,14,9),left_arm=(-25,5,11),tail=-37)),
                         (11,dict(chest=(-9,-8,-7),left_elbow=-23,left_arm=(-49,4,43),tail=35)),
                         (16,dict(chest=3,head=-6,left_arm=(-22,3,28),tail=-18)))}
    if key=='domovoy':
        return {111:talk((6,dict(chest=-9,head=(-8,13,-13),left_arm=(0,-16,33))),
                         (10,dict(head=(4,0,9),left_arm=(-53,4,28)))),
                112:talk((5,dict(chest=(13,-12,6),head=7,right_arm=-14,left_arm=(-26,9,-14),left_elbow=-35)),
                         (11,dict(chest=2,left_arm=(-56,-6,-13),left_elbow=-10,head=-3)),
                         (16,dict(head=(14,3,0),chest=-6,left_arm=-39))),
                113:talk((6,dict(head=(-6,54,0),chest=-7,left_arm=(-61,0,27))),
                         (12,dict(head=(2,31,9),left_arm=(-52,0,18))))}
    if key=='polevik':
        # The field spirit touches the brim, then shares a handful of seed.
        return {111:talk((6,dict(head=(11,-5,-9),right_arm=(-60,8,-7),right_elbow=-71)),
                         (12,dict(head=-3,right_arm=(-27,-4,-16),right_elbow=-59))),
                112:talk((4,dict(chest=(8,8,2),head=3,right_arm=(-11,3,18),right_elbow=-54)),
                         (10,dict(chest=-8,head=(4,12,4),right_arm=(-61,5,9),right_elbow=15)),
                         (16,dict(head=9,right_arm=(-31,0,-12)))),
                113:talk((6,dict(head=(1,-48,-8),chest=(5,-24,0),right_arm=(-59,0,-21))),
                         (11,dict(head=(4,-12,9),right_arm=-46)))}
    if key in ('kodama','forest_lesser'):
        kodama=key=='kodama'
        # Kodama tilt their masks in alternating directions. The mossy
        # sapling answers more slowly and spreads its branches.
        return {111:talk((4,dict(head=(-8,4,36 if kodama else 13),chest=-6)),
                         (9,dict(head=(7,-4,-21 if kodama else -11),chest=8)),
                         (14,dict(head=(-5,4,19 if kodama else 2),chest=-3))),
                112:talk((5,dict(head=14,chest=7,left_arm=(-53,0,-14),right_arm=(-64,0,19))),
                         (11,dict(head=-9,chest=-8,left_arm=(-81,0,14),right_arm=(-79,0,-19)))),
                113:talk((6,dict(head=(2,48,18),left_arm=(-76,21,34),right_arm=(8,0,-18))),
                         (11,dict(chest=6,head=(12,15,-9),left_arm=(-58,11,27))))}
    if key=='kappa_scout':
        # Keep the water level during the polite bow.
        bow=dict(chest=19,head=11,bowl_water=-30,right_arm=-15,left_arm=-15)
        return {111:talk((7,bow),(10,bow)),
                112:talk((6,dict(chest=12,head=9,bowl_water=-21,left_elbow=20,right_elbow=-18,
                                 right_arm=(-44,9,16),left_arm=(-35,-9,-18))),
                         (13,dict(head=11,bowl_water=-11,right_arm=-47,left_arm=-14))),
                113:talk((5,bow),(12,dict(head=(-7,-32,-11),right_arm=(-47,-17,-8),bowl_water=7)))}
    if key in ('northern_raven','sacred_owl','temple_ibis'):
        raven=key=='northern_raven'
        head='bird_gaze' if raven else 'head'
        owl=key=='sacred_owl'
        neck={} if owl else {'bird' if raven else 'chest':17 if raven else 13}
        return {111:talk((5,{head:(-6,43 if owl else 29,17)}),
                         (11,{head:(7,-13,-10)})),
                112:talk((5,{head:27 if owl else 38,**neck}),
                         (9,{head:-7}),(12,{head:19})),
                113:talk((5,{head:(10,-24,4)}),(9,{head:(-12,9,-4)}))}
    return {}
