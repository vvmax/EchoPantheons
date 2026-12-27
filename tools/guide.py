"""Generate the player's roster from the same data used by both servers."""
from catalog import ROOT, roster

chapters = ['Скандинавия', 'Славянские земли', 'Япония', 'Египет', 'Греция', 'Междумирье']
ranks = dict(chief='глава', final='финал', god='босс', mini='мини-босс', mob='моб', servant='прислужник')
tempers = dict(hostile='враждебный', neutral='нейтральный', passive='мирный')
labels = dict(guard='Блок', cone='Удар по дуге', call='Призыв', bolt='Выстрел', dash='Рывок',
              ring='Кольцевая волна', combo='Серия ударов', fan='Веер', leap='Прыжок',
              rails='Две линии', swap='Перенос', line='Выпад', vortex='Вихри', wind='Порыв',
              sun='Вспышка', scales='Весы', gaze='Взгляд', mark='Метка', pierce='Пробивающий луч',
              sweep='Скользящий луч', sector='Сектор', orbit='Орбиты', beats='Три удара', eight='Восемь лучей')
lines = [
    '# Справочник существ', '',
    'ID нужен для [настроек сервера](CONFIG.md). Для призыва выберите имя в [Летописи](PLAY.md) и проверьте [стоимость ритуала](ECONOMY.md).', '',
    'У каждого приёма в скобках указаны секунды подготовки и базовый урон за одно попадание. '
    'Прочерк обозначает приём без прямого урона. Серии, вторые фазы, броня и сложность могут изменить итог. '
    'HP указаны для одного игрока на обычной сложности при стандартных настройках.', ''
]
for key,name,group,rank,hp,w,h,speed,temper,attacks in roster():
    if key in ['thor','veles','fujin','anubis','ares','nameless']:
        sheet = 'finale' if group==5 else 'pantheon-'+str(group+1)
        lines += ['## '+chapters[group], '', '![Модели](visuals/'+sheet+'.png)', '',
                  '| Имя и ID | Роль | HP | Подготовка и урон |', '| --- | --- | ---: | --- |']
    details = []
    for move in filter(None,attacks.split(';')):
        wind,rest,shape,damage,reach,width,effect,title = move.split(' ',7)
        if title==shape:
            title=labels[shape]
        if shape=='call':
            title+=' ×'+reach+' `'+effect+'`'
        value='—' if damage=='0' or shape in ['call','guard','mirror'] else damage
        timing=f'{int(wind)/20:g} с'
        if key=='nameless':
            if shape in ('lance','thorns','mirrors','sundial','shadow'):
                timing='0.5 + '+timing
            if shape=='grove':
                timing+=' и 1.2 с'
                value='6 + 9, всего до 12'
            if shape=='refraction':
                timing+=' и 2.2 с'
                value='8 + 8, всего до 12'
        details.append(f'{title} ({timing}, {value})')
    abilities='<br>'.join(details) if details else 'Без атак'
    lines.append(f'| {name}<br>`{key}` | {ranks[rank]}<br>{tempers[temper]} | {hp} | {abilities} |')
    if key in ['dvergr_smith','domovoy','yuki_onna','sand_wraith','sacred_owl']:
        lines.append('')
(ROOT/'docs/ROSTER.md').write_text('\n'.join(lines)+'\n',encoding='utf-8')
