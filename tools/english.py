"""English names shared by the native registries, Chronicle, traders and HUD."""

def entries(lines):
    result = {}
    for line in lines.strip().splitlines():
        key, value = line.split(' ', 1)
        assert key not in result and value, key
        result[key] = value
    return result


def labels(actors, schools):
    names = entries("""
pantheon_codex Chronicle of the Pantheons
runestone Runestone
runic_altar Thunder Anvil
ritual_hammer Ritual Hammer
ritual_axe Ritual Axe
ritual_horn Horn of the Winds
iron_spear Iron Spear
ritual_trident Votive Trident
blank_shield Forged Shield
honey_offering Honey Offering
woven_cloth Woven Cloth
linen_strip Strip of Linen
norse_sign Rune Sign
slavic_sign Oak Sign
japanese_sign Paper Sign
egyptian_sign Sun Sign
greek_sign Laurel Sign
slavic_marker Oak Idol
japanese_marker Ofuda Stand
egyptian_marker Small Obelisk
greek_marker Marble Bowl
pantheon_altar Pantheon Altar
dedication_tablet Dedication Tablet
inscription Stone Inscription
seal_pedestal Seal Socket
reflector Pivoting Mirror
water_bowl Spring Bowl
ritual_lamp Ritual Lamp
wind_banner Wind Banner
war_banner War Banner
trial_banner Trial Banner
ritual_gong Trial Gong
ritual_drum Ritual Drum
ritual_basket Offering Basket
ritual_bell Shrine Bell
challenge_focus Trial Stone
rice_seed Rice Seeds
flax_seed Flax Seeds
cucumber_seed Cucumber Seeds
olive_sapling Olive Sapling
rice_ball Rice Ball
rice_drink Rice Drink
red_grain_drink Crimson Brew
grain_sheaf Sheaf of Grain
travel_ration Travel Ration
ritual_mirror Silver Mirror
drum_membrane_blank Drum Skin
ritual_scarab Golden Scarab
magatama_blank Unfinished Magatama
sealed_clay_vessel Sealed Clay Jar
sun_lens Sun Lens
obol Obol
underworld_fruit Fruit of the Underworld
storm_charm Storm Sign
convergence_lens Lens of Convergence
mythic_offering Offering of Legends
waystone Waystone
olive_log Olive Log
olive_leaves Olive Leaves
rift_gate Interworld Gate
rift_floor Sky Slate
rift_wall Wall of Mist
rift_pylon Pylon of Memory
rift_heart Sign of Convergence
return_cache Personal Return Chest
copied_page Chronicle Page
heart_of_legends Heart of Legends
blank_crown Empty Crown
woven_crown Crown of Five Skies
mail_scrap Scraps of Mail
rune_dust Rune Dust
cold_ash Cold Ash
flax Flax
root_fibre Root Fibre
swamp_thread Marsh Thread
pale_ash Pale Ash
home_token Hearth Sign
rice Rice
cucumber Cucumber
mountain_feather Mountain Feather
shell_chip Shell Fragment
spirit_ash Spirit Ash
old_paper Old Paper
burial_dust Burial Dust
chitin_chip Chitin Fragment
scale_chip Crocodile Scale
olive_branch Olive Branch
olive Olive
bronze_chip Bronze Fragment
rough_feather Stiff Feather
star_shard Star Shard
mjolnir Mjölnir
mjolnir_shard Shard of Mjölnir
illusion_brooch Trickster's Brooch
illusion_thread Thread of Illusion
hel_staff Staff of Hel
grave_hoarfrost Grave Frost
oath_blade Oathblade
oath_link Oath Link
gungnir Gungnir
gungnir_shard Shard of Gungnir
burial_ward Burial Charm
burial_silver Burial Silver
stonehide_shield Stonehide Shield
stonehide Stonehide
club_heartwood Club Heartwood
feather_ward Valkyrie's Charm
trial_feather Feather of Trials
feather_clasp Feather Clasp
veles_staff Staff of Roots
veles_scale Scale of Veles
fate_amulet Knot of Fate
fate_thread Thread of Fate
wind_knot_amulet Wind Charm
wind_knot Wind Knot
abundance_bowl Bowl of Plenty
solar_ember Sun Ember
perun_axe Axe of Perun
perun_blade Blade of Perun
forest_ward Thicket Charm
living_heartwood Living Heartwood
river_ward Whirlpool Charm
river_pearl River Pearl
wet_chain Waterlogged Chain
noon_ward Midday Charm
dry_sun_ear Parched Ear of Wheat
harvest_ribbon Harvest Ribbon
wind_mantle Fūjin's Mantle
wind_sack_cloth Cloth of the Wind Bag
thunder_drum Raijin's Drum
thunder_drum_membrane Thunder Drum Skin
moon_mirror Tsukuyomi's Mirror
moon_mirror_shard Moon Mirror Shard
kusanagi Kusanagi
kusanagi_shard Shard of Kusanagi
yata_shield Yata Shield
yata_mirror_shard Yata Mirror Shard
oni_kanabo Kanabō
oni_horn Oni Horn
kanabo_spike Kanabō Spike
tengu_fan Tengu Fan
tengu_feather Tengu Feather
fan_leaf Fan Leaf
kappa_shield Water Shield
kappa_shell_plate Kappa Shell Plate
water_bowl_fragment Bowl Fragment
funerary_amulet Amulet of Anubis
anubis_amulet_fragment Fragment of Anubis's Amulet
sobek_spear Spear of Sobek
sobek_fang Fang of Sobek
lion_blade Lioness Blade
sekhmet_fang Fang of Sekhmet
uas_staff Was Sceptre
set_staff_shard Shard of Set's Sceptre
ra_staff Staff of Ra
ra_disk_fragment Fragment of Ra's Disk
burial_wrap Guardian's Shroud
enchanted_linen Enchanted Linen
burial_plate Burial Plate
scarab_ward Scarab Charm
scarab_carapace Scarab Wing Case
sun_resin Sun Resin
guardian_shield Sphinx Shield
royal_plate Royal Plate
guardian_stamp Guardian's Imprint
ares_spear Spear of Ares
war_bronze War Bronze
aegis_shield Aegis
aegis_shard Shard of the Aegis
poseidon_trident Trident of Poseidon
poseidon_prong Poseidon's Prong
hades_veil Veil of Hades
hades_helm_shard Shard of Hades' Helm
olympian_javelin Thunderbolt of Olympus
olympian_bolt Olympian Spark
gorgon_charm Gorgon Charm
gorgon_eye Gorgon Eye
gorgon_fang Gorgon Fang
horn_ward Horn of the Labyrinth
minotaur_horn Minotaur Horn
labyrinth_thread Labyrinth Thread
forge_ward Smith's Charm
cyclopean_steel Cyclopean Steel
forge_lens Smith's Lens
""")
    for god in 'thor loki hel tyr odin veles mokosh stribog dazhbog perun fujin raijin tsukuyomi susanoo amaterasu anubis sobek sekhmet set ra ares athena poseidon hades zeus'.split():
        names[god+'_seal'] = 'Seal of '+actors[god]
    for key, place in zip(schools, ['Asgard', 'Polesia', 'Yamato', 'the Nile', 'Olympus']):
        names['charged_plate_'+key] = 'Plate of '+place
        for slot in ('helmet', 'chestplate', 'leggings', 'boots'):
            names[key+'_'+slot] = slot.title()+' of '+place
    return names


def materials(ingredients):
    names = {key: key.replace('_', ' ').title() for key in ingredients}
    names.update(writable_book='Book and Quill', written_book='Signed Book', cod='Raw Fish',
                 redstone='Redstone Dust', slime_ball='Slimeball', white_wool='Wool')
    return names

POWERS = entries("""
mjolnir Throw for 8 damage. Wait for the hammer to return before throwing again.
illusion_brooch Draw ordinary enemies to a decoy for 4s.
hel_staff Freeze up to 3 targets in an 8-block cone. Deals 6 magic damage and inflicts frost for 3s.
oath_blade Parry for 0.6s to block 80% of a frontal hit. Strike within 5s of a parry for 3 extra damage.
gungnir Charge for 0.7s to pierce up to 3 enemies in a 24-block line. Deals 10 damage. Stone stops the spear.
burial_ward Halves frost duration.
stonehide_shield Reduces knockback by 80% while blocking.
feather_ward Reduces fall damage by 40%. Leap up and forward up to 1.5 blocks.
veles_staff Snare up to 3 targets in a 10-block line for 1s. Deals 5 damage.
fate_amulet Survive a fatal blow with 4 HP. Retie the knot at an altar using 4 string and a gold nugget.
wind_knot_amulet Dash 2.5 blocks where you look. Once per jump.
abundance_bowl Tend up to 5 crops on farmland. Use in the air to restore 4 hunger.
perun_axe Block with a shield to charge a strike for 8s. Lightning deals 6 damage to two nearby enemies.
forest_ward Halves the time spent in roots.
river_ward Breathe underwater for 30s.
noon_ward Halves damage from solar heat.
wind_mantle Glide for 3s without gaining height.
thunder_drum After 0.5s a shock wave hits up to 4 foes within 4 blocks. Deals 7 damage and knocks them back.
moon_mirror Reflect a single incoming missile from the front within 0.8s. Toggle night vision in the Chronicle.
kusanagi Cut through up to 3 foes and one missile in a 3 × 8 strip. Deals 8 damage.
yata_shield Sneak and use to clear frost, heat and poison. Reflects one missile within 1s.
oni_kanabo Wind up for 0.6s. Sweep a 100° arc up to 4 blocks away for 6 damage.
tengu_fan Dash 2.5 blocks in the direction you are moving.
kappa_shield Sneak and use to absorb up to 6 missile damage for 2s.
funerary_amulet On death the Chronicle saves half your experience points.
sobek_spear Deals 9 damage in water. Dash 3 blocks for 6 damage. Short thrust on land.
lion_blade Build up to 3 fury charges for 5s by landing hits. Use to spend them on a strike for 10 damage.
uas_staff Push foes in a 70° cone up to 8 blocks away for 5 damage. Hold on sand for +10% movement speed.
ra_staff Charge for 0.8s to fire a 20-block beam. Deals 10 damage to the first target and 6 to the second.
burial_wrap Shortens frost and sand haze by 40%.
scarab_ward Halves sand haze duration. Move 10% faster on sand.
guardian_shield Extends the perfect block window to 0.65s.
ares_spear Thrust up to 7 blocks, hitting up to 3 targets for 8 damage.
aegis_shield Raise to halve the rate of petrification. Sneak and use to reflect.
poseidon_trident Throw up to 20 blocks for 9 damage. The trident returns. Sneak in water to dash instead.
hades_veil Ordinary enemies lose track of you for 5s. Attacking ends the effect.
olympian_javelin Throw up to 20 blocks. Lightning jumps between 3 foes for 9, 5 and 3 damage.
gorgon_charm Petrify foes in a 60° arc for 2s. Bosses are slowed instead.
horn_ward Charge 3 blocks on the ground for 5 damage. Mark the entrance in the Chronicle.
forge_ward Improve one altar repair by 20%.
""")
