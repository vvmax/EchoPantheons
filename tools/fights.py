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
