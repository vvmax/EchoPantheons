"""Named attack rows. Times are in server ticks, widths are radii or half angles.
Each entry has windup, recovery, geometry, damage, reach, width, effect and the UI label.
An interrupted move cannot change the cost or timing of the move already on screen."""
ATTACKS = {
    'thor': [
        '30 30 hammer 9 18 .85 push Мьёльнир',
        '44 26 ring 8 15 .65 push Удар по земле',
        '56 30 mark 9 2.2 0 sky Громовые метки'],
    'loki': [
        '24 8 mirror 0 3 0 loki Три отражения',
        '20 30 dash 7 12 1 push Волчий проход',
        '26 36 swap 6 2 0 magic Подмена'],
    'hel': [
        '28 32 cone 6 10 35 frost Мёртвое дыхание',
        '36 40 call 0 2 0 frost_wight Погребённые',
        '40 40 half 1 11.5 0 magic Граница живого'],
    'tyr': [
        '20 40 combo 4 3.5 35 cut Три удара',
        '30 30 rails 4 12 .54 root Цепь границы',
        '16 40 parry 7 5 60 cut Ответ на поспешность'],
    'odin': [
        '30 36 pierce 11 24 .6 magic Гунгнир',
        '32 36 twins 8 2 0 magic Мысль и память',
        '40 40 sector 8 14 45 magic Руническое кольцо',
        '30 60 dash 10 26 1.5 push Проход Слейпнира'],
    'draugr_jarl': [
        '24 32 cone 7 4 50 cut Заплечный топор',
        '26 30 cone 4 6 35 frost Дыхание кургана',
        '36 36 call 0 2 0 draugr_warrior Зов дружины'],
    'mountain_troll': [
        '30 28 bolt 7 16 1 push Валун',
        '32 40 cone 8 5 65 push Дубина',
        '28 32 dash 7 12 1.5 push Таран'],
    'valkyrie_trial': [
        '26 28 dash 6 14 1 push Пикирование',
        '20 30 combo 3 4 40 cut Копейная серия',
        '20 30 guard 0 3 60 cut Щитовая стойка'],
    'draugr_warrior': [
        '16 22 cone 4 3 55 cut Топор дружинника',
        '16 12 guard 0 3 60 cut Обломок щита'],
    'draugr_archer': ['24 50 bolt 3 20 .45 cut Мёртвая стрела'],
    'frost_wight': ['20 18 cone 3 2.7 43 frost Стылое касание'],
    'runic_wolf': ['18 30 leap 4 1.55 0 cut Прыжок стража'],
    'northern_raven': [],
    'dvergr_smith': ['16 22 cone 4 2.8 47 push Молоток кузнеца'],
}

ATTACKS.update({
    'veles': [
        '30 36 roots 6 10 .5 root Движение корней',
        '28 30 snake 7 14 1 magic Змеиная тень',
        '36 40 call 0 2 0 forest_lesser Туман стада'],
    'mokosh': [
        '32 36 weave 5 9 .2 magic Нити между опорами',
        '30 40 spindle 6 2 0 bind Связанное веретено',
        '40 40 garden 0 3 0 moss Живая ткань поля'],
    'stribog': [
        '24 30 fan 6 16 .54 cut Воздушные лезвия',
        '36 36 wind 0 13 0 side Поворот ветра',
        '30 40 vortex 6 1.5 0 gale Два смерча'],
    'dazhbog': [
        '32 36 sweep 7 16 .6 magic Солнечный проход',
        '24 36 discs 5 14 .7 cut Раскалённые диски',
        '48 50 sun 8 14 0 fire Полдень в ладони'],
    'perun': [
        '28 40 axe 10 18 1 push Топор небес',
        '56 40 rod 10 2 0 magic Отвести молнию',
        '20 40 guard 0 6 60 cut Дубовый заслон',
        '36 40 oak 8 14 0 magic Кольцо дуба'],
    'leshy': [
        '26 30 roots 5 8 .5 root Корни леса',
        '30 30 grove 0 5 0 veil Смена дерева',
        '36 40 call 0 2 0 forest_lesser Лесной зов'],
    'vodyanoy': [
        '28 32 line 5 8 .5 pull Водяная рука',
        '30 32 bubbles 0 1.5 0 bubbles Пузыри',
        '32 36 wave 6 12 1.5 push Волна омута'],
    'poludnitsa': [
        '20 30 cone 6 4 50 cut Серп',
        '30 32 line 4 12 1.5 fire Сухой ветер',
        '40 40 sun 1 11 0 magic Стояние полудня'],
    'forest_lesser': ['20 28 cone 2 2.45 46 push Корневой толчок'],
    'kikimora': ['20 36 bolt 2 9 .51 mud Плевок грязью'],
    'upyr': ['18 40 leap 4 1.47 0 drain Кровавый укус'],
    'nav_shadow': ['24 36 bolt 3 10 .53 magic Сгусток тьмы'],
    'polevik': ['20 28 cone 2 2.6 43 push Сноп'],
    'domovoy': [],
})

ATTACKS.update({
    'fujin': [
        '26 32 four 6 14 .5 cut Веер ветров',
        '30 40 inhale 7 12 35 cut Вдох мешка',
        '32 40 springs 5 1.5 0 magic Воздушные ступени'],
    'raijin': [
        '28 32 ring 7 12 .71 magic Кольцо грома',
        '40 40 rhythm 5 11 41 magic Три доли',
        '36 40 drums 4 2 0 magic Духи барабанов'],
    'tsukuyomi': [
        '26 32 crescent 6 16 .5 magic Лунный серп',
        '32 40 echo 4 16 .5 magic Эхо движения',
        '40 40 dusk 1 11 0 magic Ночная сторона'],
    'susanoo': [
        '26 34 tide 8 16 1 push Разрез прилива',
        '24 40 combo 4 4 50 cut Штормовой меч',
        '48 50 eight 6 14 .68 cut Восемь голов'],
    'amaterasu': [
        '32 36 beams 8 16 .54 magic Зеркальные лучи',
        '30 40 orbit 7 13 .77 magic Кольца магатама',
        '40 40 reflect 0 5 0 light Возврат солнца',
        '40 40 eclipse 1 13 0 magic Короткое затмение'],
    'oni_chieftain': [
        '28 36 cone 8 5 60 cut Удар канабо',
        '30 36 leap 7 2.5 0 push Прыжок они',
        '26 32 dash 6 12 1.25 push Разгон'],
    'daitengu': [
        '22 32 cone 5 9 30 side Веер',
        '26 32 dash 6 12 1 push Воздушный проход',
        '30 36 ledge 5 12 1 side Уступы'],
    'kappa_elder': [
        '18 28 cone 4 3.1 51 push Подсечка',
        '24 32 line 4 9 .5 cut Струя',
        '24 32 dash 5 9 .88 push Водный рывок'],
    'karasu_tengu': ['20 30 dash 4 9 .65 push Пикирование ворона'],
    'kappa_scout': ['20 30 cone 3 2.6 45 push Толчок каппы'],
    'kodama': [],
    'hitodama': ['24 42 bolt 2 8 .55 magic Искра'],
    'karakasa_obake': ['20 30 leap 3 1.5 0 cut Прыжок зонта'],
    'yuki_onna': ['28 42 cone 4 7 35 frost Снежное дыхание'],
})

ATTACKS.update({
    'anubis': [
        '30 36 rays 6 12 .5 magic Погребальные полосы',
        '36 40 call 0 2 0 tomb_sentinel Стражи весов',
        '50 60 scales 4 3 0 magic Взвешивание'],
    'sobek': [
        '30 40 lunge 9 12 1.25 cut Бросок из воды',
        '24 40 jaws 8 3.5 48 grip Челюсти',
        '36 36 river 5 10 1.5 cut Течение Нила'],
    'sekhmet': [
        '24 32 leap 8 2.5 0 cut Львиный прыжок',
        '32 36 scorch 6 10 1 fire Палящий след',
        '20 40 combo 3 5 30 cut Копьё ярости'],
    'set': [
        '26 36 blade 7 16 .75 cut Лезвие песка',
        '34 40 ridge 7 12 1 push Гряда',
        '40 40 haze 0 6 0 veil Песчаная буря'],
    'ra': [
        '30 36 rays 8 18 .5 magic Солнечные копья',
        '36 40 uraeus 9 16 1 magic Урей',
        '48 50 noon 9 15 0 magic Вершина дня',
        '40 40 night 0 2 0 sand_wraith Ночной путь'],
    'embalmed_guardian': [
        '22 32 combo 3 3.5 48 cut Хопеш',
        '28 36 line 4 10 .5 bind Бинты',
        '34 40 mark 5 2.5 0 magic Знак саркофага'],
    'solar_scarab': [
        '26 36 dash 6 12 1 cut Рывок',
        '30 36 boulder 7 14 1 push Солнечный шар',
        '34 40 emerge 5 2.5 0 cut Выход из песка'],
    'sphinx_guardian': [
        '26 36 paw 7 5 55 cut Лапа',
        '32 40 leap 7 2.5 0 cut Прыжок',
        '32 60 cone 4 10 35 veil Выдох'],
    'tomb_sentinel': [
        '18 22 cone 4 3.1 48 cut Хопеш',
        '16 22 guard 0 6 55 block Щит гробницы'],
    'mummy_spearman': ['20 28 line 4 4 .55 cut Выпад'],
    'scarab_cluster': ['16 24 cone 2 2.4 47 cut Рой'],
    'nile_crocodile': ['24 36 dash 5 7 .9 cut Бросок'],
    'temple_ibis': [],
    'sand_wraith': ['26 40 bolt 3 10 .48 magic Песок'],
})

ATTACKS.update({
    'ares': [
        '22 36 combo 3 4 30 cut Копейная серия',
        '28 40 dash 8 12 1 push Натиск щита',
        '36 40 phalanx 4 3 1 cut Призрачная фаланга'],
    'athena': [
        '30 36 wall 4 3 0 cut Щитовые линии',
        '24 36 tactic 7 12 .5 cut Копьё тактика',
        '36 44 gaze 0 12 35 stone Взгляд эгиды'],
    'poseidon': [
        '32 36 wave 8 16 2 push Прилив',
        '36 40 eddies 6 2 0 magic Два водоворота',
        '28 40 fault 7 14 .5 cut Трезубец земли'],
    'hades': [
        '28 36 veil 8 10 .75 cut Шлем незримого',
        '36 40 beats 7 2 0 cut Три пасти',
        '34 40 crossing 6 12 .58 magic Трещины предела'],
    'zeus': [
        '30 36 fork 9 18 .5 magic Копья молний',
        '28 40 eagle 9 18 1 cut Орлиный проход',
        '36 40 links 8 12 .68 magic Облачные связи',
        '50 50 height 1 16 45 magic Высота Олимпа'],
    'medusa': [
        '36 40 gaze 0 10 35 stone Взгляд Горгоны',
        '24 32 bolt 3 12 .48 venom Ядовитый плевок',
        '20 32 cone 5 3.5 35 cut Выпад волос'],
    'minotaur': [
        '30 40 charge 7 12 1.25 push Таран',
        '26 36 cone 7 5 70 cut Замах',
        '20 36 combo 3 4 50 cut Серия'],
    'cyclops_smith': [
        '32 50 slam 8 3 0 push Удар молота',
        '28 36 shards 4 14 .45 cut Осколки',
        '30 40 boulder 7 16 1 push Валун'],
    'spartoi_warrior': [
        '20 28 line 4 4 .56 cut Копьё',
        '16 26 guard 0 6 55 block Щит'],
    'spartoi_archer': ['24 26 bolt 3 16 .54 cut Выстрел'],
    'harpy': [
        '26 36 cone 2 7 35 gale Крик',
        '24 30 dash 4 9 .72 cut Пикирование'],
    'satyr': ['20 36 cone 3 3 40 push Защитный толчок'],
    'bronze_automaton': ['26 40 fist 5 3 44 cut Кулак'],
    'sacred_owl': [],
})

# The crown lift precedes, and never shortens, the five windups below.
# Phase III has three authored pairs. Phase IV borrows the first five rows.
ATTACKS.update({
    'nameless': [
        '36 40 lance 9 24 .6 magic Руническое копьё',
        '36 40 thorns 6 12 .5 root Корни забывания',
        '40 40 mirrors 8 24 .45 magic Разбитые зеркала',
        '44 40 sundial 8 18 1.5 fire Чужое солнце',
        '34 40 shadow 9 20 1.25 cut Небесная тень',
        '36 60 grove 12 24 .6 root Корень и копьё',
        '34 60 sand 9 20 1.25 cut Песок и небесная тень',
        '40 60 refraction 12 18 1.5 magic Зеркало и солнце'],
    'echo_sentry': [
        '20 18 line 4 3.5 .68 cut Осколок копья',
        '24 30 dash 5 6 .75 push Рывок стража'],
    'rune_leech': ['24 24 bolt 2 9 .46 magic Плевок паразита'],
})
