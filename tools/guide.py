"""Write the player reference with the same Russian labels as the Chronicle."""
import argparse
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'docs/ROSTER.md'
CHAPTERS = ['Скандинавия', 'Славянские земли', 'Япония', 'Египет', 'Греция', 'Междумирье']
RANKS = dict(chief='глава', final='финал', god='босс', mini='мини-босс', mob='моб', servant='прислужник')
TEMPERS = dict(hostile='враждебный', neutral='нейтральный', passive='мирный')


def guide():
    with TemporaryDirectory() as dest:
        sources = sorted((ROOT/'common/src').rglob('*.java'))
        subprocess.run(['javac', '-encoding', 'UTF-8', '-proc:none', '-d', dest,
                        *sources, ROOT/'tools/Guide.java'], check=True)
        return subprocess.check_output(['java', '-cp', dest+os.pathsep+str(ROOT/'common/resources'),
                                        'dev.echopantheons.Guide'], encoding='utf-8')


def render(data):
    lines = [
        '# Справочник существ', '',
        'ID нужен для [настроек сервера](CONFIG.md). Для призыва выберите имя в [Летописи](PLAY.md) и проверьте [стоимость ритуала](ECONOMY.md).', '',
        'Здоровье приведено для одного игрока на обычной сложности. Проценты указывают, когда меняются фазы. '
        'В таблице дан базовый урон при попадании. Серии, усиления, броня и сложность могут изменить итог. '
        'У призыва указано максимальное число помощников. Сроки между двумя частями парного приёма отсчитываются от конца первого замаха.', '',
        'Чтобы узнать, куда уходить от удара, откройте [разбор приёма](PLAY.md#разбор-приёма) в Бестиарии. '
        'Отдельной строкой показан короткий удар, который босс может нанести вблизи между основными приёмами.', '',
    ]
    previous = None
    for row in data.splitlines():
        key, name, group, rank, temper, hp, gates, attacks = row.split('\t')
        group = int(group)
        if previous != group:
            if previous is not None:
                lines.append('')
            sheet = 'finale' if group == 5 else 'pantheon-'+str(group+1)
            lines += ['## '+CHAPTERS[group], '', '![Модели](visuals/'+sheet+'.png)', '',
                      '| Имя и ID | Роль | HP и фазы | Подготовка и урон |', '| --- | --- | ---: | --- |']
            previous = group
        if gates:
            hp += '<br>'+gates
        lines.append(f'| {name}<br>`{key}` | {RANKS[rank]}<br>{TEMPERS[temper]} | {hp} | {attacks} |')
    return '\n'.join(lines)+'\n'


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    data = render(guide())
    if args.check:
        if data != OUT.read_text(encoding='utf-8'):
            raise SystemExit('Regenerate docs/ROSTER.md with python3 tools/guide.py')
    else:
        OUT.write_text(data, encoding='utf-8')
