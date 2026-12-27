"""Single source for progression, native recipes and both registration tables.
Amounts use id:count. Nine-cell patterns are written in row order, '.' is empty.
"""
import json
from pathlib import Path
from collections import Counter
from catalog import ROOT, ASSET, roster

MODERN = ROOT/'modern/resources'
LEGACY = ROOT/'legacy/src/main/resources'
DATA = MODERN/'data/echopantheons'
MOBS = {r[0]:r for r in roster()}
SCHOOLS = 'norse slavic japanese egyptian greek'.split()
SCHOOL_NAMES = 'Асгарда Полесья Ямато Нила Олимпа'.split()
MARKERS = ['runestone']+[k+'_marker' for k in SCHOOLS[1:]]
HELD = {'mjolnir':'maul','ritual_hammer':'maul','hel_staff':'staff','oath_blade':'sword','gungnir':'polearm'}
HELD.update(stonehide_shield='shield',veles_staff='staff',perun_axe='maul')
HELD.update(ritual_axe='maul',ritual_horn='maul')
HELD.update(thunder_drum='maul',moon_mirror='maul',kusanagi='sword',yata_shield='shield',oni_kanabo='maul',tengu_fan='maul',kappa_shield='shield')
HELD.update(sobek_spear='polearm',lion_blade='sword',uas_staff='staff',ra_staff='staff',guardian_shield='shield')
HELD.update(iron_spear='polearm',blank_shield='shield',ares_spear='polearm',aegis_shield='shield',ritual_trident='polearm',poseidon_trident='polearm',olympian_javelin='polearm')
objects = {}
recipes = []
rituals = {}
loot = {}
powers = {}
vanilla = {}
def lines(text):
    return [s.strip().split('|') for s in text.strip().splitlines() if s.strip() and s[0]!='#']

def item(key, name, category='material', group=5, life=0, hit=0):
    assert key not in objects, key
    objects[key] = (name,category,int(group),int(life),int(hit))

def quantity(part):
    pair = part.split(':')
    return pair[0],int(pair[1]) if len(pair)>1 else 1

def craft(output, inputs):
    key, n = quantity(output)
    pattern = '/' in inputs
    slots = [k for part in inputs.replace('/',' ').split() for k,count in [quantity(part)] for i in range(count)]
    assert len(slots)==9 if pattern else len(slots)<=9,(output,slots)
    recipes.append((key,n,pattern,slots))

for key,title in lines("""
iron_ingot|Железный слиток
gold_ingot|Золотой слиток
gold_nugget|Самородок золота
iron_axe|Железный топор
iron_sword|Железный меч
written_book|Подписанная книга
book|Книга
paper|Бумага
lapis_lazuli|Лазурит
redstone|Красная пыль
emerald|Изумруд
diamond|Алмаз
feather|Перо
stone_bricks|Каменные кирпичи
stone|Камень
glass|Стекло
leather|Кожа
cod|Сырая рыба
bone|Кость
bone_meal|Костная мука
string|Нить
coal|Уголь
bread|Хлеб
oak_log|Дубовое бревно
oak_sapling|Саженец дуба
oak_planks|Дубовые доски
wheat|Пшеница
wheat_seeds|Семена пшеницы
sugar|Сахар
glass_bottle|Пузырёк
clay_ball|Комок глины
sand|Песок
sandstone|Песчаник
apple|Яблоко
white_wool|Шерсть
red_dye|Красный краситель
stick|Палка
obsidian|Обсидиан
ender_pearl|Жемчуг Края
brown_mushroom|Коричневый гриб
red_mushroom|Красный гриб
arrow|Стрела
slime_ball|Сгусток слизи
water_bucket|Ведро воды
bucket|Ведро
baked_potato|Печёный картофель
writable_book|Книга и перо
"""):
    vanilla[key]=title

for row in lines("""
pantheon_codex|Летопись пантеонов|book|5|0|0|book lapis_lazuli
runestone:4|Рунический камень|block|0|0|0|. stone_bricks . / stone_bricks lapis_lazuli stone_bricks / . stone_bricks .
runic_altar|Громовая наковальня|altar|0|0|0|iron_ingot runestone iron_ingot / . stone_bricks . / stone_bricks:3
ritual_hammer|Ритуальный молот|tool|0|250|6|iron_ingot:3 / iron_ingot stick iron_ingot / . stick .
ritual_axe|Обрядовый топор|tool|1|250|6|iron_axe paper lapis_lazuli
ritual_horn|Рог ветров|tool|1|128|1|bone:2 iron_ingot:2 leather
iron_spear|Железное копьё|tool|4|250|5|iron_ingot:2 stick:2 string
ritual_trident|Обетный трезубец|material|4|0|0|iron_ingot:3 stick:2 lapis_lazuli
blank_shield|Кованый щит|shield|5|384|1|oak_planks:6 iron_ingot:2 leather
honey_offering|Медовое подношение|offering|0|0|0|glass_bottle sugar wheat gold_nugget
woven_cloth|Тканое полотно|material|1|0|0|flax:4
linen_strip:4|Полоса льна|material|3|0|0|string:4 wheat
norse_sign|Знак рун|sign|0|0|0|paper lapis_lazuli iron_ingot
slavic_sign|Знак дуба|sign|1|0|0|paper lapis_lazuli oak_sapling
japanese_sign|Бумажный знак|sign|2|0|0|paper lapis_lazuli string
egyptian_sign|Знак солнца|sign|3|0|0|paper lapis_lazuli sand
greek_sign|Знак лавра|sign|4|0|0|paper lapis_lazuli gold_nugget
slavic_marker:4|Дубовый идол|block|1|0|0|stone_bricks:4 oak_log lapis_lazuli
japanese_marker:4|Стойка с офуда|block|2|0|0|stone_bricks:4 paper gold_nugget
egyptian_marker:4|Малый обелиск|block|3|0|0|sandstone:4 lapis_lazuli gold_nugget
greek_marker:4|Мраморная чаша|block|4|0|0|stone_bricks:4 bone_meal gold_nugget
pantheon_altar|Алтарь пантеона|altar|5|0|0|stone_bricks:4 iron_ingot:2 MARK SIGN
dedication_tablet|Табличка посвящения|tablet|5|0|0|clay_ball paper lapis_lazuli SIGN
inscription|Плита преданий|block|5|0|0|stone_bricks:2 paper SIGN
seal_pedestal|Гнездо печати|block|5|0|0|stone_bricks:4 gold_ingot MARK
reflector|Поворотное зеркало|block|5|0|0|glass:4 iron_ingot:2 gold_ingot
water_bowl|Чаша источника|block|5|0|0|stone_bricks:3 clay_ball:2
ritual_lamp:2|Ритуальный светильник|block|5|0|0|stone_bricks:3 coal gold_nugget SIGN
wind_banner:2|Знамя ветра|block|1|0|0|white_wool:3 stick:2 SIGN
war_banner|Знамя войны|block|4|0|0|woven_cloth:2 stick:2 red_dye greek_sign
trial_banner|Знамя испытания|block|0|0|0|woven_cloth:2 stick:2 iron_ingot norse_sign
ritual_gong|Гонг испытания|block|0|0|0|iron_ingot:3 oak_planks:2 SIGN
ritual_drum|Барабан обряда|block|2|0|0|leather:2 oak_planks:3 japanese_sign
ritual_basket|Корзина даров|block|1|0|0|stick:3 wheat:2 string
ritual_bell|Колокол святилища|block|2|0|0|iron_ingot:2 gold_nugget:2 string SIGN
challenge_focus|Камень испытания|altar|5|0|0|MARK:2 iron_ingot:2 paper:2 SIGN
rice_seed:2|Семена риса|seed|2|0|0|wheat:4 japanese_sign
flax_seed:2|Семена льна|seed|1|0|0|wheat:4 slavic_sign
cucumber_seed:2|Семена огурца|seed|2|0|0|wheat_seeds:4 japanese_sign
olive_sapling|Саженец оливы|seed|4|0|0|oak_sapling:4 greek_sign gold_nugget
rice_ball:2|Рисовый колобок|food|2|0|4|rice:3 wheat
rice_drink:4|Рисовый напиток|offering|2|0|0|rice:4 sugar glass_bottle:4
red_grain_drink:4|Багряный напиток|offering|3|0|0|wheat:3 red_dye sugar glass_bottle:4
grain_sheaf|Сноп колосьев|offering|1|0|0|wheat:4 string
travel_ration:2|Дорожный паёк|food|4|0|6|bread:2 apple
ritual_mirror|Серебряное зеркало|offering|2|0|0|glass:4 iron_ingot:4 lapis_lazuli
drum_membrane_blank|Кожа барабана|offering|2|0|0|leather:2 string:2 gold_ingot
ritual_scarab|Золотой скарабей|offering|3|0|0|gold_nugget:3 lapis_lazuli clay_ball
magatama_blank|Заготовка магатамы|offering|2|0|0|gold_nugget lapis_lazuli clay_ball
sealed_clay_vessel|Запечатанный сосуд|offering|3|0|0|clay_ball:4 paper
sun_lens|Солнечная линза|offering|3|0|0|glass:4 gold_ingot:4 redstone
obol:2|Обол|offering|4|0|0|gold_nugget paper
underworld_fruit|Плод подземного мира|offering|4|0|0|apple red_dye
storm_charm|Знак грозы|offering|5|0|0|iron_ingot:4 lapis_lazuli:4 redstone
convergence_lens|Линза схождения|offering|5|0|0|glass:4 gold_ingot:4 diamond
mythic_offering|Дар преданий|offering|5|0|0|ender_pearl gold_ingot redstone
waystone:2|Путевой знак|block|5|0|0|star_shard:4
"""):
    out,name,category,group,life,hit,spec=row
    item(quantity(out)[0],name,category,group,life,hit)
    if 'SIGN' in spec or 'MARK' in spec:
        for i,k in enumerate(SCHOOLS):
            craft(out,spec.replace('SIGN',k+'_sign').replace('MARK',MARKERS[i]))
    else:
        craft(out,spec)

craft('woven_cloth','linen_strip:4 string')
for k,s in zip(SCHOOLS,['rune_dust:2','root_fibre:2 white_wool','old_paper:2 spirit_ash','burial_dust:2 gold_nugget','bronze_chip:2 bone']):
    craft(k+'_sign',s)

for key,name,cat in lines("""
olive_log|Ствол оливы|tree
olive_leaves|Крона оливы|tree
rift_gate|Врата Междумирья|fixture
rift_floor|Небесный сланец|fixture
rift_wall|Граница тумана|fixture
rift_pylon|Пилон памяти|fixture
rift_heart|Знак схождения|fixture
return_cache|Личный сундук возврата|fixture
copied_page|Страница летописи|page
heart_of_legends|Сердце преданий|trophy
blank_crown|Пустой венец|trophy
woven_crown|Венец пяти небес|charm
"""):
    item(key,name,cat,5,256 if key=='woven_crown' else 0)

for i,lst in enumerate([
    'mail_scrap Кольчужный лоскут|rune_dust Руническая пыль|cold_ash Холодный пепел',
    'flax Лён|root_fibre Корневое волокно|swamp_thread Болотная нить|pale_ash Бледный пепел|home_token Домовой знак',
    'rice Рис|cucumber Огурец|mountain_feather Горное перо|shell_chip Осколок панциря|spirit_ash Пепел духа|old_paper Старая бумага',
    'burial_dust Погребальная пыль|chitin_chip Кусочек хитина|scale_chip Крокодилья чешуя',
    'olive_branch Оливковая ветвь|olive Оливка|bronze_chip Осколок бронзы|rough_feather Жёсткое перо',
    'star_shard Осколок звезды'
]):
    for entry in lst.split('|'):
        key,name=entry.split(' ',1)
        item(key,name,'material',i)

# Encounter | layout and clear width | weather and interactive requirements | price | primary | world loot.
for k,form,rules,price,prize,drops in lines("""
thor|R25|open storm hammer|iron_ingot:8 honey_offering|mjolnir_shard|iron_ingot:4-8
loki|R25|night runes|cod feather gold_ingot|illusion_thread|gold_nugget:2-4
hel|R25|night roof dark|bone:4 bread:2|grave_hoarfrost|bone:2-4
tyr|R25|oath|iron_sword gold_ingot|oath_link|iron_ingot:2-4
odin|O33|night open|written_book gold_ingot:4 honey_offering|gungnir_shard|gold_ingot:4-8
draugr_jarl|M17|tomb|bone:4 iron_ingot:2|burial_silver mail_scrap:2|mail_scrap:0-1
mountain_troll|M21|gong pillars|stone:8 cod|stonehide club_heartwood|-
valkyrie_trial|M21|trial|feather gold_ingot:2|trial_feather feather_clasp|-
veles|R25|dusk oak|wheat:4 white_wool:2 emerald|veles_scale|white_wool:2-4
mokosh|R25|water|woven_cloth white_wool:2 bread|fate_thread|flax:2-4
stribog|R25|open wind horn|feather:4|wind_knot|feather:2-4
dazhbog|L25|dawn clear|bread:2 gold_ingot:2|solar_ember|gold_ingot:2-4
perun|O33|open storm axe rods|iron_ingot:4 gold_ingot:2 oak_log|perun_blade|iron_ingot:4-8
leshy|M21|grove|bread red_mushroom brown_mushroom|living_heartwood root_fibre:2|-
vodyanoy|M21|basket pool|cod:3|river_pearl wet_chain|-
poludnitsa|M21|noon shade|grain_sheaf|dry_sun_ear harvest_ribbon|-
fujin|R25|open wind|feather:4 white_wool:2 japanese_sign|wind_sack_cloth|feather:2-4
raijin|R25|rain drums|drum_membrane_blank redstone:4|thunder_drum_membrane|redstone:2-4
tsukuyomi|W25|night|ritual_mirror lapis_lazuli:2|moon_mirror_shard|lapis_lazuli:2-4
susanoo|W29|rain|rice_drink:8 iron_sword|kusanagi_shard|iron_ingot:2-4
amaterasu|O33|dawn clear light|ritual_mirror gold_ingot:4 magatama_blank|yata_mirror_shard|gold_ingot:4-8
oni_chieftain|M21|drum|rice_ball:2|oni_horn kanabo_spike:2|-
daitengu|M21|bell|feather:2 rice_ball|tengu_feather fan_leaf|-
kappa_elder|M17|pool|cucumber:2/cod:4 rice_ball|kappa_shell_plate water_bowl_fragment|-
anubis|R25|scales|feather ritual_scarab woven_cloth:2|anubis_amulet_fragment|linen_strip:2-4
sobek|W29|day|cod:4 emerald|sobek_fang|scale_chip:2-4
sekhmet|R25|noon clear cups|red_grain_drink:4 gold_ingot|sekhmet_fang|gold_ingot:2-4
set|R29|open sand vessel|redstone:4 gold_ingot:2 sealed_clay_vessel|set_staff_shard|sand:4-8
ra|O33|noon clear lamps|gold_ingot:4 ritual_scarab sun_lens|ra_disk_fragment|gold_ingot:4-8
embalmed_guardian|M17|sarcophagus|linen_strip:4 gold_ingot|enchanted_linen burial_plate|-
solar_scarab|M21|sunjar|sand:4 gold_nugget:2|scarab_carapace sun_resin|-
sphinx_guardian|M21|riddle|gold_ingot sandstone:2|royal_plate guardian_stamp|-
ares|R25|war|iron_sword iron_spear red_dye:2|war_bronze|iron_ingot:2-4
athena|R25|statues|olive_branch:2 iron_sword gold_ingot|aegis_shard|gold_ingot:2-4
poseidon|W29|-|ritual_trident cod:4 lapis_lazuli:2|poseidon_prong|lapis_lazuli:2-4
hades|R25|roof flames|obol coal:3 underworld_fruit|hades_helm_shard|obsidian:2-4
zeus|O33|open steps|gold_ingot:4 olive_branch:2 storm_charm|olympian_bolt|gold_ingot:4-8
medusa|M21|veil columns|ritual_mirror:2 cod|gorgon_eye gorgon_fang:2|-
minotaur|M29|pillars|wheat:4 iron_ingot|minotaur_horn labyrinth_thread|-
cyclops_smith|M21|forge|iron_ingot:4|cyclopean_steel forge_lens|-
nameless|F41|-|mythic_offering:5|heart_of_legends blank_crown star_shard:4|-
"""):
    mob=MOBS[k]
    if mob[3] in ('god','chief'):
        item(k+'_seal','Печать · '+mob[1],'seal',mob[2])
        prize+=' '+k+'_seal'
        craft('charged_plate_'+SCHOOLS[mob[2]]+':8','iron_ingot:8 '+prize.split()[0])
    rituals[k]=(form[0],int(form[1:]),rules,price,prize)
    loot[k]=(dict(god=100,chief=200,mini=35,final=500)[mob[3]],drops)

for k,xp,drops in lines("""
draugr_warrior|5|mail_scrap:1-2 bone:0-1
draugr_archer|5|arrow:1-2 rune_dust
frost_wight|5|cold_ash
runic_wolf|5|rune_dust leather:0-1
forest_lesser|3|root_fibre
kikimora|4|swamp_thread:1-2 slime_ball:0-1
upyr|6|pale_ash bone:0-1
nav_shadow|4|pale_ash
karasu_tengu|5|mountain_feather stick:0-1
kappa_scout|4|shell_chip
hitodama|3|spirit_ash
karakasa_obake|4|old_paper stick:0-1
yuki_onna|6|cold_ash:1-2
tomb_sentinel|5|linen_strip:1-2 iron_ingot:0-1
mummy_spearman|5|linen_strip burial_dust
scarab_cluster|3|chitin_chip
nile_crocodile|6|scale_chip
sand_wraith|4|burial_dust
spartoi_warrior|5|bronze_chip bone:0-1
spartoi_archer|5|arrow:1-2 bronze_chip
harpy|5|rough_feather
bronze_automaton|8|bronze_chip:1-2 iron_ingot:0-1
"""):
    loot[k]=(int(xp),drops)

for i,school in enumerate(SCHOOLS):
    plate='charged_plate_'+school
    item(plate,'Пластина '+SCHOOL_NAMES[i],'material',i)
    for slot,title,hp,pattern in [
        ('helmet','Шлем',300,'XXX/X.X/...'),('chestplate','Нагрудник',450,'X.X/XXX/XXX'),
        ('leggings','Поножи',420,'XXX/X.X/X.X'),('boots','Сапоги',350,'X.X/X.X/...')
    ]:
        key=school+'_'+slot
        item(key,title+' '+SCHOOL_NAMES[i],slot,i,hp)
        craft(key,' / '.join(' '.join(plate if c=='X' else '.' for c in l) for l in pattern.split('/')))

# mob, Russian material names (same order as rewards), equipment, use tuning, additional cost.
for mob,materials,key,title,tuning,extra,hint in lines("""
thor|Осколок Мьёльнира|mjolnir|Мьёльнир|weapon 7 30 1|pattern|Бросок и возврат. Урон 8. Второй молот до возврата не бросить.
loki|Нить иллюзий|illusion_brooch|Брошь обманщика|charm 0 400 1|gold_ingot:2 leather|Приманка отвлекает обычных противников на 4 с.
hel|Могильный иней|hel_staff|Посох Хель|staff 4 240 2|iron_ingot:2 stick:2 bone|Холодный конус до 8 блоков. До 3 целей, 6 магического урона и иней на 3 с.
tyr|Звено клятвы|oath_blade|Клинок клятвы|weapon 7 160 2|iron_sword gold_nugget|Стойка на 0,6 с уменьшает передний удар на 80%. Успех даёт +3 к следующему удару на 5 с.
odin|Осколок Гунгнира|gungnir|Гунгнир|weapon 8 160 2|iron_ingot:2 stick:2 leather|После 0,7 с пробивает до трёх врагов на линии 24 блока. Урон 10. Камень останавливает копьё.
draugr_jarl|Погребальное серебро/Кольчужный лоскут|burial_ward|Погребальный оберег|charm 0 0 0|leather|Иней держится вдвое меньше.
mountain_troll|Каменная шкура/Сердцевина дубины|stonehide_shield|Щит каменной кожи|shield 1 0 0|blank_shield|При блоке снижает отбрасывание на 80%.
valkyrie_trial|Перо испытания/Перьевая пряжка|feather_ward|Оберег валькирии|charm 0 400 1|string|Снижает урон от падения на 40%. Шаг вверх и вперёд до 1,5 блока.
veles|Чешуя Велеса|veles_staff|Посох корней|staff 4 240 2|stick:2 emerald string|Корни вдоль линии 10 блоков. До 3 целей, урон 5 и захват на секунду.
mokosh|Нить судьбы|fate_amulet|Узел судьбы|charm 0 6000 4|gold_ingot:2 woven_cloth|Спасает от смертельного удара, оставляет 4 здоровья. Перезарядка у алтаря за 4 нити и золотой самородок.
stribog|Узел ветра|wind_knot_amulet|Оберег ветров|charm 0 300 1|feather:2 string|Рывок на 2,5 блока по взгляду. В воздухе один раз до посадки.
dazhbog|Солнечный уголь|abundance_bowl|Чаша достатка|relic 1 1200 2|gold_ingot:2 wheat:2|На грядке ускоряет до пяти растений. В воздухе утоляет 4 единицы голода.
perun|Лезвие Перуна|perun_axe|Топор Перуна|weapon 8 200 2|iron_axe oak_log|Блок щитом заряжает удар на 8 с. Разряд наносит ещё двум соседним врагам по 6 урона.
leshy|Живая древесина/Корневое волокно|forest_ward|Оберег чащи|charm 0 0 0|string|Корни отпускают вдвое быстрее.
vodyanoy|Речная жемчужина/Мокрая цепь|river_ward|Оберег омута|charm 0 1200 1|glass|Подводное дыхание на 30 с.
poludnitsa|Сухой колос/Жатвенная лента|noon_ward|Полуденный оберег|charm 0 0 0|woven_cloth|Вдвое снижает урон от солнечного жара.
fujin|Полотно мешка ветров|wind_mantle|Плащ Фудзина|charm 0 400 1|white_wool:2 feather:2|Планирование без подъёма на 3 с.
raijin|Громовая мембрана|thunder_drum|Барабан Райдзина|relic 2 300 2|ritual_drum redstone:2|Через 0,5 с ударная волна до 4 блоков. Отбрасывает до 4 врагов, урон 7.
tsukuyomi|Осколок лунного зеркала|moon_mirror|Зеркало Цукуёми|charm 0 240 1|ritual_mirror string:2|Отражает один передний снаряд за 0,8 с. Ночное зрение включается в Летописи.
susanoo|Осколок Кусанаги|kusanagi|Кусанаги|weapon 7 200 2|iron_sword lapis_lazuli:2|Разрез 3 × 8 до трёх врагов и одного снаряда. Урон 8.
amaterasu|Осколок Ята|yata_shield|Щит Ята|shield 1 600 4|blank_shield gold_ingot:2|Присесть и нажать ПКМ. Снимает иней, жар и яд. Отражает один снаряд за 1 с.
oni_chieftain|Рог они/Шип канабо|oni_kanabo|Канабо|weapon 6 240 2|stick:2|После 0,6 с размашистый удар в секторе 100° до 4 блоков. Урон 6.
daitengu|Перо тэнгу/Лист веера|tengu_fan|Веер тэнгу|relic 1 200 1|stick|Рывок на 2,5 блока в направлении движения.
kappa_elder|Пластина каппы/Осколок чаши|kappa_shield|Водяной щит|shield 1 300 4|blank_shield|Присесть и нажать ПКМ. Покров на 2 с поглощает до 6 единиц урона снаряда.
anubis|Осколок амулета Анубиса|funerary_amulet|Амулет Анубиса|charm 0 0 4|gold_ingot:2 feather|При гибели сохраняет половину очков опыта в Летописи.
sobek|Клык Собека|sobek_spear|Копьё Собека|weapon 7 240 2|iron_spear scale_chip:2|В воде урон 9. Рывок на 3 блока с ударом 6. На суше короткий выпад.
sekhmet|Клык Сехмет|lion_blade|Клинок львицы|weapon 7 240 2|iron_sword red_dye:2|Попадания дают до трёх зарядов ярости на 5 с. ПКМ тратит их на удар 10.
set|Осколок посоха Сета|uas_staff|Посох уас|staff 4 240 2|stick:2 gold_ingot sand|Конус 70° до 8 блоков, урон 5 и толчок. На песке в руке даёт +10% скорости.
ra|Осколок диска Ра|ra_staff|Посох Ра|staff 4 240 3|gold_ingot:2 stick:2 glass|Через 0,8 с луч до 20 блоков. Первая цель получает 10, вторая 6.
embalmed_guardian|Зачарованный лён/Погребальная пластина|burial_wrap|Пелена стража|charm 0 0 0|string|Иней и песчаная пелена проходят на 40% быстрее.
solar_scarab|Надкрылье скарабея/Солнечная смола|scarab_ward|Оберег скарабея|charm 0 0 0|leather|Песчаная пелена вдвое короче. На песке +10% скорости.
sphinx_guardian|Царская пластина/Оттиск стража|guardian_shield|Щит сфинкса|shield 1 0 0|blank_shield|Окно точного блока увеличено до 0,65 с.
ares|Бронза войны|ares_spear|Копьё Ареса|weapon 7 200 2|iron_spear red_dye:2|Выпад на 7 блоков, урон 8 максимум трём целям.
athena|Осколок эгиды|aegis_shield|Эгида|shield 1 240 3|blank_shield olive_branch|Поднятый щит вдвое замедляет окаменение. Присесть и нажать ПКМ для отражения.
poseidon|Зубец Посейдона|poseidon_trident|Трезубец Посейдона|weapon 7 80 2|ritual_trident lapis_lazuli:2|Возвращающийся бросок на 20 блоков, урон 9. Присев в воде, можно сделать рывок.
hades|Осколок шлема Аида|hades_veil|Завеса Аида|charm 0 600 2|leather obsidian:2|На 5 с обычные мобы теряют цель. Нападение прекращает эффект.
zeus|Олимпийская молния|olympian_javelin|Молния Олимпа|weapon 8 120 3|gold_ingot:2 stick:2|Снаряд до 20 блоков. Цепь до трёх противников, урон 9, 5 и 3.
medusa|Глаз горгоны/Клык горгоны|gorgon_charm|Оберег горгоны|charm 0 600 2|ritual_mirror|Окаменение на 2 с в секторе 60°. Боссов только замедляет.
minotaur|Рог минотавра/Нить лабиринта|horn_ward|Рог лабиринта|charm 0 400 1|leather|Наземный рывок на 3 блока, урон 5. В Летописи можно отметить вход.
cyclops_smith|Циклопическая сталь/Линза кузнеца|forge_ward|Кузнечный оберег|charm 0 1200 1|iron_ingot:2|Усиливает один ремонт у алтаря на 20%.
"""):
    cat,damage,cd,cost=tuning.split()
    g=MOBS[mob][2]
    minor=MOBS[mob][3]=='mini'
    life=({'weapon':384,'relic':96,'shield':512,'charm':96} if minor else
          {'weapon':1024,'shield':768,'staff':512,'relic':512,'charm':128})[cat]
    item(key,title,cat,g,life,damage)
    powers[key]=(mob,cd,cost,hint)
    prizes=rituals[mob][-1].split()
    if not minor:prizes.pop()
    assert len(prizes)==len(materials.split('/')),mob
    for part,name in zip(prizes,materials.split('/')):
        mat=quantity(part)[0]
        if mat not in objects:item(mat,name,'trophy',g)
    if extra=='pattern':
        craft(key,'iron_ingot mjolnir_shard iron_ingot / . stick . / . leather .')
    else:
        craft(key,' '.join(prizes+[extra]))

# Local finds are optional substitutes. Keep the primary routes first so
# the supply planner never asks for a mob drop on an uncharted world.
craft('norse_sign','cold_ash:2 paper')
craft('linen_strip:4','swamp_thread:2 wheat')
craft('slavic_sign','pale_ash:2 oak_sapling')
craft('japanese_sign','mountain_feather:2 paper')
craft('water_bowl','shell_chip:2 clay_ball')
craft('ritual_scarab','chitin_chip:2 gold_nugget lapis_lazuli')
craft('travel_ration:2','olive:2 bread')
craft('greek_sign','rough_feather:2 paper')

BLOCKS = {'block','tree','altar','seed','fixture'}
def dump(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':'))+'\n',encoding='utf-8')

def table(file,rows):
    (ASSET/(file+'.tsv')).write_text(''.join('\t'.join(map(str,row))+'\n' for row in rows),encoding='utf-8')

def registry(k):
    if k=='white_wool':return '#minecraft:wool'
    return ('minecraft:' if k in vanilla else 'echopantheons:')+k

def write():
    table('held',HELD.items())
    table('objects',[(k,*v) for k,v in objects.items()])
    table('materials',vanilla.items())
    table('powers',[(k,*v) for k,v in powers.items()])
    table('rituals',[(k,*v) for k,v in rituals.items()])
    table('spoils',[(k,*v) for k,v in loot.items()])
    table('recipes',[(out,count,int(shaped),' '.join(slots)) for out,count,shaped,slots in recipes])
    valid=set(objects)|set(vanilla)
    assert len(rituals)==41 and len(powers)==40
    for k,(_,_,_,price,award) in rituals.items():
        for q in (price.replace('/',' ')+' '+award).split():assert quantity(q)[0] in valid,(k,q)
    for k,(_,drops) in loot.items():
        for q in drops.split():assert q=='-' or q.split(':')[0] in valid,(k,q)
    def ingredient(key):
        if key in ('iron_sword','iron_axe','blank_shield'):
            return {'fabric:type':'fabric:components','base':registry(key),
                    'components':{'!minecraft:custom_name':{},'!minecraft:custom_data':{},
                                  'minecraft:enchantments':{},'minecraft:lore':[]}}
        return registry(key)
    seen={}
    number=Counter()
    for out,count,shaped,slots in recipes:
        assert out in objects and set(slots)<=valid|{'.'},(out,set(slots)-valid)
        spec=tuple(slots if shaped else sorted(slots))
        assert spec not in seen,(out,seen.get(spec))
        seen[spec]=out
        number[out]+=1
        data={'result':{'id':registry(out),'count':count}}
        if shaped:
            letters={k:chr(65+i) for i,k in enumerate(sorted(set(slots)-{'.'}))}
            pattern=''.join(letters.get(s,' ') for s in slots)
            data.update(type='minecraft:crafting_shaped',key={v:ingredient(k) for k,v in letters.items()},
                        pattern=[pattern[n:n+3] for n in range(0,9,3) if pattern[n:n+3].strip()])
        else:
            data.update(type='minecraft:crafting_shapeless',ingredients=list(map(ingredient,slots)))
        suffix='' if number[out]==1 else '_'+str(number[out])
        dump(DATA/'recipe'/(out+suffix+'.json'),data)
    from foley.cues import compose
    events,actors,subtitles=compose(MOBS,objects)
    dump(ASSET/'sounds.json',events)
    table('names',actors)
    actor_names={entry[0]:entry[1] for entry in actors}
    import english
    labels=english.labels(actor_names,SCHOOLS)
    assert labels.keys()==objects.keys(),labels.keys()^objects.keys()
    assert english.POWERS.keys()==powers.keys()
    labels.update(english.materials(vanilla))
    table('labels',[(k,v,english.POWERS[k]) if k in english.POWERS else (k,v) for k,v in labels.items()])
    for lang in ('ru_ru','en_us'):
        names={}
        old={'death.attack.echopantheons':'%1$s пал от реликвии %2$s' if lang=='ru_ru' else "%1$s was struck down by %2$s"}
        for k,r in MOBS.items():
            label=r[1] if lang=='ru_ru' else actor_names[k]
            names['entity.echopantheons.'+k]=label
            old['entity.echopantheons.'+k+'.name']=label
        for k,(name,cat,g,life,hit) in objects.items():
            block=cat in BLOCKS
            label=name if lang=='ru_ru' else labels[k]
            names[('block' if block else 'item')+'.echopantheons.'+k]=label
            old[('tile' if block else 'item')+'.echopantheons.'+k+'.name']=label
        for k,ru,en in [('key.echopantheons.charm','Применить оберег','Use charm'),('key.echopantheons.journal','Открыть Летопись','Open chronicle'),('key.categories.echopantheons','Эхо пантеонов','Echo Pantheons'),('key.category.echopantheons.controls','Эхо пантеонов','Echo Pantheons'),('itemGroup.echopantheons','Эхо пантеонов','Echo Pantheons')]:
            names[k]=old[k]=ru if lang=='ru_ru' else en
        intro='§6Эхо пантеонов §7· §fОткройте Летопись клавишей J. Вкладка «Первые следы» поможет начать.' if lang=='ru_ru' else '§6Echo Pantheons §7· §fPress J to open your Chronicle and read First Signs.'
        old['echopantheons.welcome']=names['echopantheons.welcome']=intro
        names.update(subtitles[lang])
        old.update(subtitles[lang])
        (MODERN/'assets/echopantheons/lang'/(lang+'.json')).write_text(json.dumps(names,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
        (LEGACY/'assets/echopantheons/lang'/(lang[:3]+lang[3:].upper()+'.lang')).write_text(''.join(k+'='+v+'\n' for k,v in old.items()),encoding='utf-8')
    for school in SCHOOLS:
        dump(MODERN/'assets/echopantheons/equipment'/(school+'.json'),
             {'layers':{part:[{'texture':'echopantheons:'+school}] for part in ('humanoid','humanoid_leggings')}})
    for k,(_,cat,_,_,_) in objects.items():
        dest=MODERN/'assets/echopantheons'
        path='echopantheons:item/'+k
        # The block framework emits the matching item model for each block.
        if cat not in BLOCKS or cat=='seed':
            parent='handheld' if cat in ('weapon','staff','tool') else 'generated'
            dump(dest/'models/item'/(k+'.json'),{'parent':'minecraft:item/'+parent,'textures':{'layer0':path}})
        item_view={'type':'minecraft:model','model':path}
        if k in HELD:
            held='echopantheons:item/held/'+k
            item_view={'type':'minecraft:select','property':'minecraft:display_context',
                       'cases':[{'when':['firstperson_righthand','firstperson_lefthand',
                                         'thirdperson_righthand','thirdperson_lefthand'],
                                 'model':{'type':'minecraft:special','base':held,
                                          'model':{'type':'echopantheons:armory','item':k}}}],
                       'fallback':item_view}
            display={}
            for side,direction in (('right',1),('left',-1)):
                display['firstperson_'+side+'hand']={'rotation':[-19,-72*direction,-18*direction],
                    'translation':[-1.3,-1.7,-5],'scale':[.67]*3}
                display['thirdperson_'+side+'hand']={'rotation':[54,-27*direction,-28*direction],
                    'translation':[0,1.5,-1],'scale':[1.0]*3}
                if HELD[k] in ('staff','polearm','sword'):
                    disp=display['firstperson_'+side+'hand']
                    disp['rotation']=[-30,-61*direction,-14*direction]
                    disp['translation']=[-1.6,-4,-3]
                    disp['scale']=[.64]*3
                    display['thirdperson_'+side+'hand']['rotation']=[42,-32*direction,-19*direction]
                if HELD[k]=='shield':
                    display['firstperson_'+side+'hand']={'rotation':[-22,-144*direction,-8*direction],
                        'translation':[-1.85,-1.43,-4.47],'scale':[.61]*3}
                    display['thirdperson_'+side+'hand']={'rotation':[79,-12*direction,-8*direction],
                        'translation':[0,1.53,-1.31],'scale':[.97]*3}
                # Game coordinates look down -Z. Show the outside of the gear to observers.
                third=display['thirdperson_'+side+'hand']['rotation']
                third[1]+=180*direction
                third[2]*=-1
            dump(dest/'models/item/held'/(k+'.json'),{'textures':{'particle':path},'display':display})
            if HELD[k]=='shield':
                # BLOCK on a non-vanilla item uses the sword stance. Rotate the grip back
                # onto the forearm and raise its top edge below the crosshair.
                raised=dict(display)
                for side,direction in (('right',1),('left',-1)):
                    raised['firstperson_'+side+'hand']={'rotation':[-90.32,59.57*direction,162.27*direction],
                        'translation':[3.91, 1.48, 2.08],'scale':[0.65]*3}
                dump(dest/'models/item/held'/(k+'_raised.json'),{'textures':{'particle':path},'display':raised})
                case=item_view['cases'][0]
                case['model']={'type':'minecraft:condition','property':'minecraft:using_item',
                               'on_true':dict(case['model'],base=held+'_raised',
                                              model=dict(case['model']['model'],raised=True)),
                               'on_false':case['model']}
            if k in ('ra_staff','thunder_drum','oni_kanabo','gungnir'):
                case=item_view['cases'][0]
                held_model=case['model']
                item_view['cases']=[
                    {'when':case['when'][:2],'model':dict(held_model,model=dict(held_model['model'],first_person=True))},
                    {'when':case['when'][2:],'model':held_model}]
        dump(dest/'items'/(k+'.json'),{'model':item_view})
    print(len(objects),'objects',len(recipes),'recipes',len(powers),'rewards')

if __name__=='__main__':
    write()
