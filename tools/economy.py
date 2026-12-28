"""Generate the Russian trial tables and workbench reference from runtime data."""
import argparse
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'common/resources/assets/echopantheons'
SECTIONS = ["Север", "Славяне", "Япония", "Египет", "Греция", "Междумирье"]
ROLES = {
    "god": "Божество",
    "chief": "Глава",
    "mini": "Мини-босс",
    "final": "Финал",
}
RULES = {
    "open": "открытое небо",
    "storm": "гроза",
    "hammer": "Ритуальный молот",
    "night": "ночь",
    "runes": "руны по часовой стрелке от севера",
    "roof": "крыша",
    "dark": "погасить четыре светильника",
    "oath": "общая клятва",
    "tomb": "взять погребальный дар",
    "gong": "три удара Ритуальным молотом по гонгу",
    "pillars": "три столба",
    "trial": "коснуться знамени",
    "dusk": "сумерки или ночь",
    "oak": "ствол дуба в радиусе 6",
    "water": "источник воды в радиусе 6",
    "wind": "четыре знамени",
    "horn": "Рог ветров",
    "dawn": "рассвет",
    "clear": "ясно",
    "axe": "Обрядовый топор",
    "rods": "четыре громоотвода из идолов",
    "grove": "четыре ствола",
    "basket": "коснуться корзины",
    "pool": "бассейн",
    "noon": "полдень",
    "shade": "три навеса",
    "rain": "дождь или гроза",
    "drums": "барабаны от запада через север к востоку",
    "light": "зеркала к центру",
    "drum": "ударить в барабан",
    "bell": "позвонить в колокол",
    "scales": "крыша, перо на западе и скарабей на востоке",
    "day": "день",
    "cups": "показать напиток четырём чашам",
    "sand": "пустыня или 16 блоков песка в основании",
    "vessel": "разбить сосуд",
    "lamps": "зажечь три светильника",
    "sarcophagus": "снять печать",
    "sunjar": "поднять сосуд",
    "riddle": "зажечь плиту",
    "war": "знамя войны",
    "statues": "чаши по часовой стрелке от севера",
    "flames": "показать обол чаше и зажечь три светильника",
    "steps": "ступени и колонны",
    "veil": "снять завесу",
    "columns": "четыре колонны",
    "forge": "коснуться наковальни",
    "-": "",
}
GUIDE = [
    "# Испытания и награды",
    "",
    "[Начать игру](PLAY.md) · [Все рецепты](RECIPES.md) · [Приёмы и здоровье](ROSTER.md)",
    "",
    "По строке каждого противника можно проверить стоимость попытки и личную награду. Следующая таблица показывает, что изготовить из трофея, как применить предмет и сколько секунд ждать до повторного действия. [Список материалов и раскладки](RECIPES.md) открывается по имени предмета.",
    "",
    "- Звёздочкой ★ отмечены логова, где одна группа может провести первую попытку без платы. Логово должно появиться в мире естественным путём или по команде строительства. Сигнал, действие и требования к площадке остаются. В остальных случаях дар оплачивает один участник. Цены указаны за попытку.",
    "- Для встречи с главой один раз установите четыре печати его пантеона. Для Безымянного нужны пять печатей глав и Линза схождения. [Порядок установки](PLAY.md#печати) общий для обеих версий.",
    "- За выполнение [условия участия](PLAY.md#совместное-прохождение) каждый получает полный набор личных предметов. Общая добыча и сферы опыта зависят от правил игры. Интервал 0–1 означает, что предмет может не выпасть.",
    "- Время суток задано в тиках. Рассвет 0–2000, день 0–11999, полдень 5000–7000, сумерки и ночь 12000–22999, ночь 13000–22999. При неподходящей погоде у Тора, Перуна, Райдзина и Сусаноо можно [добавить один Знак грозы](PLAY.md#тор). Зевс всегда требует знак.",
    "- Указана сторона рекомендуемой квадратной арены в блоках. У Тора центральный пол 9 × 9. У Безымянного домашнее основание 19 × 19, сам бой проходит в зале 41 × 41. Точные места блоков смотрите в **J → Ритуалы → Схема постройки**.",
    "- **V** применяет надетый оберег. **ПКМ** применяет предмет в основной руке. Щитом защищаются удержанием ПКМ. Время и износ указаны до улучшений. Для всех щитов отдельно расходуется прочность за блок. В игре 1 HP равен половине сердца.",
    "",
    "[Север](#север) · [Славяне](#славяне) · [Япония](#япония) · [Египет](#египет) · [Греция](#греция) · [Междумирье](#междумирье) · [Местная добыча](#местная-добыча)",
]
CRAFT = [
    "# Рецепты верстака",
    "",
    "[Условия обрядов и награды](ECONOMY.md) · [Как построить арены](PLAY.md) · [Посадка и сбор](PLAY.md#где-взять-растения)",
    "",
    "В двух версиях одинаковые 192 рецепта для 122 предметов. Если в ячейке несколько вариантов, выберите один. Количество указано на одну партию. Список без сетки можно выложить в любом порядке.",
    "",
    "В рецепте с сеткой цифры показывают расположение ингредиентов по строкам сверху вниз. Точка обозначает пустую ячейку. Например, `.1. / 121 / .1.` означает четыре экземпляра ингредиента 1 вокруг ингредиента 2. Зеркальный вариант также подходит.",
    "",
    "Для заготовок используйте предмет без собственного имени, зачарований, описания и особых меток. Износ и ремонт допустимы. В рецептах с шерстью подходит любой цвет.",
    "",
    "[Основы](#основы) · [Строительство](#строительство) · [Провизия и дары](#провизия-и-дары) · [Броня](#броня) · [Трофейные предметы](#трофейные-предметы)",
]
GROUPS = ["Основы", "Строительство", "Провизия и дары", "Броня", "Трофейные предметы"]
BREAKS = ["pantheon_codex", "norse_sign", "rice_seed", "charged_plate_norse", "mjolnir"]
FIRST = ["tomb", "gong", "trial", "sarcophagus", "sunjar", "veil"]
PASSIVE = ["fate_amulet", "forge_ward", "perun_axe"]
SUPPLEMENT = {
    "W": "бассейн 3 × 3 и четыре чаши с водой",
    "L": "зеркала к центру",
    "F": "пять гнёзд",
}
SPECIAL = {
    "susanoo": "рисовый напиток в восьми чашах",
    "sobek": "четыре канала",
    "poseidon": "две полосы воды и четыре островка",
}
HEAD1 = [
    "| Испытание | Арена и условия | Подношение | Каждому участнику с вкладом | Общая добыча и опыт |",
    "| --- | --- | --- | --- | --- |",
]
HEAD2 = ["| Предмет | Применение | Пауза | Износ | Свойство |", "| --- | --- | ---: | ---: | --- |"]
HEAD3 = ["| Обитатель | Пантеон | Добыча | Опыт |", "| --- | --- | --- | ---: |"]
HEAD4 = ["| Результат | Состав одной партии |", "| --- | --- |"]
FIN = ["[Как открыть Обсерваторию](PLAY.md#междумирье) · [Что делать с наградой](PLAY.md#после-победы)"]
DISCLAIMER = [
    "## Местная добыча",
    "",
    "Здесь указаны самостоятельные обитатели с добычей. Призванные помощники и двойники босса ничего не оставляют. Семена и материалы также можно [получить у торговцев](PLAY.md#где-взять-растения).",
    "",
]
EXTRAS = {
    "Строительство": [
        "В вариантах со знаком и камнем оба должны принадлежать одному пантеону. Выбор материалов при изготовлении Алтаря пантеона не задаёт посвящение. Для этого есть [табличка](PLAY.md#как-обустроить-алтарь).",
        "",
    ],
    "Броня": [
        "Одну партию из восьми пластин делают из восьми слитков железа и одного трофея. На полный комплект нужны три партии, то есть 24 железных слитка и три трофея одного пантеона. Подойдут три экземпляра одного трофея. Каждый трофей также можно потратить на [именной предмет](#трофейные-предметы), поэтому заранее выберите, что ковать первым.",
        "",
        "![Пять комплектов доспехов](visuals/armor.png)",
        "",
    ],
    "Трофейные предметы": [
        "В колонке под названием предмета указано имя противника. [Справочник наград](ECONOMY.md) подскажет, как начать бой, какой трофей получить и как работает готовый предмет.",
        "",
    ],
}


def rows(table):
    for line in (ASSETS / (table + '.tsv')).read_text(encoding='utf-8').splitlines():
        yield line.split('\t')


def index(table):
    return {row[0]: row for row in rows(table)}


roster = index('roster')
objects = index('objects')
names = {row[0]: row[1] for table in ('materials', 'objects') for row in rows(table)}
powers = {row[1]: row for row in rows('powers')}
sources = {row[0]: row[1] for row in powers.values()}
spoils = index('spoils')


def label(item, n='1'):
    return names[item] + ('' if str(n) == '1' else ' ×' + str(n).replace('-', '–'))


def cost(text):
    def group(part):
        if part == '-':
            return '—'
        return ', '.join(label(*s.split(':')) for s in part.split())

    return '<br>**или** '.join(group(part) for part in text.split('/'))


def icon(folder, key):
    path = ASSETS / 'textures' / folder / (key + '.png')
    if not path.is_file():
        raise FileNotFoundError(path)
    size = 32 if folder == 'item' else 64
    return f'<img width="{size}" src="../{path.relative_to(ROOT).as_posix()}" alt=""><br>'


def ability(key):
    item, _, ticks, wear, tip = powers[key]
    cat = objects[item][2]
    if ticks == '0' or item in PASSIVE:
        use = {'shield': 'Блок', 'charm': 'Надеть'}.get(cat, 'При ударе')
    else:
        use = {'shield': 'Присесть + ПКМ', 'charm': 'V'}.get(cat, 'ПКМ')
    time = '—' if ticks == '0' else f'{int(ticks) / 20:g} с'.replace('.', ',')
    wear = '—' if wear == '0' else wear
    title = f'[{names[item]}](RECIPES.md#{item})<br>{roster[key][1]}'
    return f'| {icon("item", item)}{title} | {use} | {time} | {wear} | {tip} |'


def economy():
    result = GUIDE.copy()
    for i, section in enumerate(SECTIONS):
        result.extend(['', '## ' + section, '', *HEAD1])
        trials = []
        for key, layout, width, conditions, price, reward in rows('rituals'):
            _, name, group, role, *_ = roster[key]
            if int(group) != i:
                continue
            flags = conditions.split()
            star = ' ★' if any(x in FIRST for x in flags) else ''
            rules = [RULES[x] for x in flags] + [SUPPLEMENT.get(layout), SPECIAL.get(key)]
            detail = f'{width} × {width}<br>' + ', '.join(filter(None, rules))
            title = f'{icon("gui/bestiary", key)}**{name}**{star}<br>{ROLES[role]}'
            _, xp, dropped = spoils[key]
            common = '' if dropped == '-' else cost(dropped) + '<br>'
            result.append(f'| {title} | {detail} | {cost(price)} | {cost(reward)} | {common}{xp} XP |')
            if role != 'final':
                trials.append(key)
        if trials:
            result.extend(['', *HEAD2, *(ability(key) for key in trials)])
        else:
            result.extend(['', *FIN])
    result.extend(['', *DISCLAIMER, *HEAD3])
    for key, xp, drops in spoils.values():
        _, name, group, role, *_ = roster[key]
        if role == 'mob':
            result.append(f'| {name} | {SECTIONS[int(group)]} | {cost(drops)} | {xp} |')
    return result


def pattern(ingredients, shaped):
    totals = Counter(k for k in ingredients if k != '.')
    if not shaped:
        return ', '.join(label(k, n) for k, n in totals.items())
    digits = {k: str(i) for i, k in enumerate(totals, 1)}
    grid = ''.join(digits.get(k, '.') for k in ingredients)
    if len(grid) != 9:
        raise ValueError(grid)
    key = ', '.join(f'{v} — {names[k]}' for k, v in digits.items())
    return f'`{grid[:3]} / {grid[3:6]} / {grid[6:]}` {key}'


def recipes():
    result = CRAFT.copy()
    items = {}
    for key, count, shaped, grid in rows('recipes'):
        n, layouts = items.setdefault(key, (count, []))
        if count != n:
            raise ValueError(f'Update layout for variable yield of {key}')
        layouts.append(pattern(grid.split(), shaped == '1'))
    if len(items) != 122 or sum(len(a) for _, a in items.values()) != 192:
        raise ValueError('Update crafting index and counts')
    for key, (n, variants) in items.items():
        if key in BREAKS:
            title = GROUPS[BREAKS.index(key)]
            result.extend(['', '## ' + title, '', *EXTRAS.get(title, []), *HEAD4])
        origin = '<br>' + roster[sources[key]][1] if key in sources else ''
        title = f'<a name="{key}"></a>**{label(key, n)}**{origin}'
        result.append(f'| {title} | {"<br>**или** ".join(variants)} |')
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='fail if a reference is stale')
    args = parser.parse_args()
    for name, generate in [('ECONOMY', economy), ('RECIPES', recipes)]:
        path = ROOT / 'docs' / (name + '.md')
        contents = '\n'.join(generate()) + '\n'
        if args.check:
            if contents != path.read_text(encoding='utf-8'):
                raise SystemExit(f'Stale {path.name}. Run python3 tools/economy.py')
        else:
            path.write_text(contents, encoding='utf-8')


if __name__ == '__main__':
    main()
