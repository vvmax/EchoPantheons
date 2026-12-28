/* Offline atlas. Links are portable between unpacked copies of this release. */
(() => {
    'use strict';
    const {all,names,colors,sections,construction} = window.echoCatalog;
    const byId = new Map(all.map(i => [i.id,i]));
    const $ = id => document.getElementById(id);
    const nav = $('catalog'), search = $('query'), group = $('group'), family = $('family');
    const choices = ['rig','duel','stand','motion','outfit','icon','plan','hall'];
    const normalize = s => s.toLowerCase().replaceAll('ё','е').normalize('NFD')
                         .replace(/[\u0300-\u036f]/g,'').replace(/[_-]/g,' ');
    const categories = {
        mob:['mob'],gear:['weapon','staff','tool','shield'],
        wear:['helmet','chestplate','leggings','boots'],
        blocks:['block','altar','fixture','tree'],loot:['seal','trophy'],magic:['honor','relic','charm']
    };
    function section(entry) {
        if (entry.id === 'ritual_trident') return 'gear';
        return Object.keys(categories).find(s => categories[s].includes(entry.cat)) || 'stock';
    }
    function make(tag, label, cls) {
        const node = document.createElement(tag);
        if (label) node.textContent = label;
        if (cls) node.className = cls;
        return node;
    }
    function thumb(item) {
        const image = new Image();
        image.src = item.icon;
        image.alt = '';
        return image;
    }
    const navLinks = new Map();
    for (const item of all) {
        const a = make('a');
        a.href = '#' + item.id;
        a.style.setProperty('--ink',colors[item.part]);
        a.append(thumb(item),make('span',item.name));
        if (item.model) a.append(make('b','3D'));
        a.title = item.en + ' · ' + item.role;
        a.dataset.section = section(item);
        item.search = normalize([item.name,item.en,item.id,item.role,...(item.tags || [])].join(' '));
        nav.append(a);
        navLinks.set(item.id,a);
    }
    function related(out, title, list, target) {
        if (!list?.length) return;
        const block = make('div');
        const line = make('div',null,'links');
        block.append(make('h3',title),line);
        for (const id of list) line.append(link(id,target));
        out.append(block);
    }
    function link(id, mode, count = 1) {
        if (id === '.') return make('span',null,'blank');
        const item = byId.get(id);
        const label = (item?.name || names[id] || id) + (count > 1 ? ' × ' + count : '');
        if (!item) return make('span',label);
        const a = make('a');
        a.href = '#' + id + (mode ? '/' + mode : '');
        a.append(thumb(item),document.createTextNode(label));
        a.title = item.en;
        return a;
    }
    function details(item) {
        const out = $('related');
        out.replaceChildren();
        related(out,'Схемы с этим блоком',item.sites,'plan');
        if (item.cat==='fixture') related(out,'В зале Междумирья',['nameless'],'hall');
        related(out,'Награды за победу',item.rewards,'icon');
        related(out,'Связанные испытания',item.sources,'rig');
        if (item.joints) related(out,'Этот комплект',suits[item.part].pieces.filter(i=>i!==item).map(i=>i.id),'outfit');
        if (item.id === 'woven_crown') related(out,'Украшение с тем же названием',['heavens'],'rig');
        if (item.id === 'heavens') related(out,'Оберег с тем же названием',['woven_crown'],'icon');
        const recipes = item.recipes || [];
        for (const [i,[count,grid,parts]] of recipes.entries()) {
            const block = make('div',null,'recipe');
            const variant = recipes.length>1 ? ' · ' + (i+1) + '/' + recipes.length : '';
            const title = grid ? 'Верстак 3 × 3' : 'В любом порядке';
            block.append(make('h3',title + variant + ' · Выход ' + count + ' шт.'));
            const line = make('div',null,grid ? 'links grid' : 'links');
            if (grid) {
                for (const key of parts) line.append(link(key,'icon'));
            } else {
                const need = new Map();
                for (const key of parts) need.set(key,(need.get(key)||0)+1);
                for (const [key,n] of need) line.append(link(key,'icon',n));
            }
            block.append(line);
            out.append(block);
        }
        related(out,'Используется в рецептах',[...new Set(item.uses || [])],'icon');
    }

    const armour = $('armour'), wield = $('wield'), crown = $('crown');
    const suits = sections.slice(0,5).map((_,part) => {
        const pieces = all.filter(item => item.joints && item.part===part);
        const helm = pieces.find(item => item.cat==='helmet');
        armour.add(new Option('Комплект '+helm.name.replace(/^Шлем /,''),part));
        return {pieces,helm};
    });
    for (const gear of all.filter(i=>i.grip)) wield.add(new Option(gear.name,gear.id));
    function setOutfit(item, saved) {
        const [part,id,top] = saved || [];
        if (/^[0-4]$/.test(part) && (id==='none'||byId.get(id)?.grip) && ['0','1'].includes(top)) {
            armour.value = part;
            wield.value = id==='none' ? '' : id;
            crown.checked = top==='1';
        } else {
            if (item.joints) armour.value = item.part;
            if (item.grip) {
                if (!wield.value && item.part<5) armour.value = item.part;
                wield.value = item.id;
            }
            if (item.id==='heavens') crown.checked = true;
        }
    }
    function preview(index=0) {
        const {pieces,helm} = suits[armour.value];
        const items = [...pieces], hand = byId.get(wield.value);
        if (hand) items.push(hand);
        if (crown.checked) items.push(byId.get('heavens'));
        const title = armour.selectedOptions[0].text;
        const tip = '2/4 · '+helm.effects[0]+'   4/4 · '+helm.effects[1];
        const entry = {cat:'outfit',name:title,tip};
        window.echoViewer.open(entry,index,{items,hand,lift:helm.lift});
        $('title').textContent = title;
        $('subtitle').textContent = (hand?.name || 'Пустая рука') + (crown.checked?'  /  Венец пяти небес':'');
        $('id').textContent = items.map(i=>i.id).join(' · ');
        document.title = title+' · Примерка';
        document.documentElement.style.setProperty('--accent',colors[helm.part]);
        $('related').replaceChildren();
        related($('related'),'На манекене',items.map(i=>i.id),'icon');
        for (const id of ['rig','icon']) $(id).title = 'Открыть предмет «'+current.name+'»';
    }
    const layer = $('layer'), instructions = $('instructions');
    const plans = construction.plans;
    function site() {
        return mode==='hall' ? plans.interworld : mode==='plan' ? plans[current?.id] : null;
    }
    function grouped(out,title,list) {
        if (!list?.length) return;
        const line=make('div',null,'links');
        for (const [id,count] of list) line.append(link(id,'icon',count));
        out.append(make('h3',title),line);
    }
    function folder(title,expanded=false) {
        const node=make('details');
        node.append(make('summary',title));
        node.open=expanded;
        instructions.append(node);
        return node;
    }
    function bill(plan,index) {
        const s=plan.choices[index];
        const box=$('shopping');
        box.replaceChildren();
        const pack=make('div');
        grouped(pack,'Дар на один бой',s.offering);
        grouped(pack,'Настройка при первом запуске',s.attune);
        grouped(pack,'Возьмите с собой',s.equipment);
        box.append(pack);
        const supply=make('details');
        supply.append(make('summary','Сборы с нуля и порядок изготовления'));
        grouped(supply,'Сырьё с учётом полных партий',s.materials);
        const needs = [[s.solids,'доп. прочных блоков'],[s.water,'ячеек воды'],[s.anvils,'наковален']]
              .filter(([n])=>n).map(([n,k])=>k+' × '+n);
        if (needs.length) supply.append(make('p',needs.join('   ·   ')));
        supply.append(make('small','Расчёт для готового сплошного пола. Если требуется вода, пополняйте ведро у источника.'));
        if (s.crafts.length) {
            supply.append(make('h3','Порядок изготовления'));
            const list=make('ol');
            for (const [key,index,batches] of s.crafts) {
                const recipes=byId.get(key).recipes;
                const count=recipes[index][0]*batches;
                const note=(recipes.length>1 ? ' · рецепт '+(index+1) : '')+(batches>1?' · партий '+batches:'');
                const job=make('li');
                job.append(link(key,'icon',count),make('small',note));
                list.append(job);
            }
            supply.append(list);
        }
        grouped(supply,'Остаток',s.spare);
        grouped(supply,'Постройка и подготовка',s.build);
        grouped(supply,'Если место ещё не подходит',s.terrain);
        box.append(supply);
    }
    function guide(plan,choice) {
        instructions.replaceChildren();
        if (!plan) return;
        if (plan.hall) {
            const note=make('div',null,'notes');
            note.append(make('p','Это готовый зал за вратами. Вход на юге. Тайник находится к востоку от входа. Для начала встречи коснитесь знака в центре.'));
            instructions.append(note);
            return;
        }
        const prep=folder('Подготовка · '+plan.window,true);
        const steps=make('ol');
        for (const note of plan.notes) if (note!==plan.window+'.') steps.append(make('li',note));
        prep.append(steps);
        const coords=folder('Координаты блоков · X, Y, Z');
        coords.append(make('div',null,'cells'));
        if (plan.choices.length>1) {
            const pick=make('select');
            pick.id='offering';
            pick.setAttribute('aria-label','Выберите вариант дара');
            for (const [i,s] of plan.choices.entries())
                pick.add(new Option('Дар '+(i+1)+' · '+s.offering.map(([id,n])=>names[id]+' × '+n).join(', '),i));
            if (Number.isInteger(Number(choice)) && Number(choice)>=0 && Number(choice)<plan.choices.length) pick.selectedIndex=Number(choice);
            pick.onchange=()=>{bill(plan,pick.selectedIndex);replace();};
            instructions.append(pick);
        }
        const box=make('div');
        box.id='shopping';
        instructions.append(box);
        bill(plan,$('offering')?.selectedIndex || 0);
    }
    function building(saved) {
        const plan=site();
        $('viewer').hidden=$('construction').hidden=false;
        $('coords').hidden=instructions.hidden=!plan;
        layer.replaceChildren();
        const values=plan ? [...new Set(plan.cells.map(c=>c.y))].sort((a,b)=>a-b) : [];
        if (plan) {
            if (plan.hall) layer.add(new Option('Без стен и сводов','floor'));
            layer.add(new Option('Все слои','all'));
            for (const y of values) layer.add(new Option('Слой Y = '+y,String(y)));
            $('help').textContent = 'Золотая стрелка указывает на север. Одна клетка равна одному блоку. Дерево, камень, вода и наковальня показаны условно. Колесо меняет масштаб, Shift с перетаскиванием сдвигает вид.';
            if (plan.hall) $('help').textContent = 'Расположение зала относительно знака в центре. В виде сверху вход внизу, на юге.';
            $('subtitle').textContent = plan.hall ? 'Междумирье   /   Обсерватория' : sections[current.part]+'   /   Схема обряда';
            document.title = current.name+' · '+(plan.hall?'Обсерватория':'Схема');
        } else {
            for (const [i,title] of current.states.entries()) layer.add(new Option(title,String(i)));
            $('help').textContent = 'Потяните за модель, чтобы повернуть её. Колесо меняет масштаб.'+
                (current.states.length>1 ? ' В списке можно выбрать состояние блока.' : '');
        }
        if ([...layer.options].some(o=>o.value===saved?.[0])) layer.value=saved[0];
        layer.hidden=layer.options.length<2;
        guide(plan,saved?.[1]);
        revise();
    }
    function revise() {
        const plan=site(), id=plan?.hall ? 'interworld' : current.id;
        const empty=plan ? 'Укажите на блок, чтобы узнать его название и координаты' : '';
        $('coords').textContent=empty;
        const scene={id,mode:plan?0:Number(layer.value),layer:plan?layer.value:'all',
            select:c=>{ $('coords').textContent = c ? c.label+'   ·   X '+c.x+'   Y '+c.y+'   Z '+c.z : empty; }};
        if (plan) {
            const placed=window.echoConstruction.placements(construction,scene);
            const size=2*plan.radius+1;
            $('dimension').textContent=size+' × '+size+'   ·   блоков '+placed.length+' / '+plan.cells.length;
            if (!plan.hall) {
                const cells=instructions.querySelector('.cells');
                cells.replaceChildren();
                for (const c of [...placed].sort((a,b)=>a.y-b.y||a.z-b.z||a.x-b.x)) {
                    const row=make('div');
                    row.append(make('code',c.x+', '+c.y+', '+c.z),document.createTextNode('  '+c.label));
                    cells.append(row);
                }
            }
        } else {
            $('dimension').textContent=current.states.length>1 ? 'Вид '+(scene.mode+1)+' / '+current.states.length : 'Один вид';
        }
        window.echoViewer.open(current,0,null,scene);
    }
    layer.onchange = () => { revise(); replace(); };
    $('overhead').onclick = () => window.echoViewer.angle(true);
    $('angle').onclick = () => window.echoViewer.angle(false);

    let current, mode, available = [], mobView = 'rig', objectView = 'icon';
    function reveal(node) {
        if (!node) return;
        const p = nav.getBoundingClientRect(), q = node.getBoundingClientRect();
        // Keep the search field and the main page still on narrow viewports.
        if (q.left < p.left) nav.scrollLeft += q.left-p.left;
        if (q.right > p.right) nav.scrollLeft += q.right-p.right;
        if (q.top < p.top) nav.scrollTop += q.top-p.top;
        if (q.bottom > p.bottom) nav.scrollTop += q.bottom-p.bottom;
    }
    function show(item, forced, saved) {
        const swap = current===item && !saved && ((mode==='duel' && forced==='rig') || (mode==='rig' && forced==='duel'));
        const take = swap ? window.echoViewer?.position() : null;
        if (current) navLinks.get(current.id).removeAttribute('aria-current');
        window.echoViewer?.close();
        current = item;
        for (const id of ['head','views','footer']) $(id).hidden = !item;
        $('rig').title = $('icon').title = '';
        for (const id of ['viewer','paper','pixel','wardrobe','construction','coords','instructions']) $(id).hidden = true;
        $('empty').hidden = !!item;
        if (!item) return;
        const actor = item.cat === 'mob';
        $('icon').textContent = item.form && item.cat!=='seed' ? 'Миниатюра' : 'В инвентаре';
        const rig = item.model && !!window.echoViewer;
        const possible = {rig, duel:rig && item.combat && !!window.echoArena, stand:actor, motion:actor, icon:!actor,
            outfit:rig && !actor && !item.form && !!window.echoWardrobe,
            plan:rig && !!item.plan, hall:rig && item.id==='nameless'};
        const preference = forced || (family.value==='plans'?'plan':family.value==='duel'?'duel':family.value==='3d'||item.form?'rig':actor?mobView:objectView);
        mode = possible[preference] ? preference : actor ? rig?'rig':'stand' : 'icon';
        if (forced && actor && !['plan','hall'].includes(mode)) mobView = mode;
        if (forced && !actor && item.model && !item.form) objectView = mode;
        for (const id of choices) {
            $(id).hidden = !possible[id];
            $(id).setAttribute('aria-pressed',String(mode===id));
        }
        const a = navLinks.get(item.id);
        a.setAttribute('aria-current','page');
        reveal(a);
        document.documentElement.style.setProperty('--accent',colors[item.part]);
        $('title').textContent = item.name;
        $('subtitle').textContent = [sections[item.part],item.role,actor?item.health+' HP':item.en].join('   /   ');
        document.title = item.name + ' · Эхо пантеонов';
        $('id').textContent = item.cat === 'honor' ? 'heavens · награда профиля' : 'echopantheons:' + item.id;
        $('save').hidden = ['rig','duel','outfit','plan','hall'].includes(mode);
        const sheet = actor ? item.stem + (mode==='motion'?'-motion':'') + '.png' : item.icon;
        $('save').href = sheet;
        if (site() || mode==='rig' && item.form) {
            building(saved);
        } else if (mode === 'outfit') {
            $('viewer').hidden = $('wardrobe').hidden = false;
            $('help').textContent = 'Примерка на деревянном манекене. Можно менять оружие, комплект и венец, поворачивать модель и разбирать шаг по кадрам. Стойки специально подобраны для осмотра доспехов.';
            setOutfit(item,saved);
            preview();
        } else if (mode === 'duel') {
            $('viewer').hidden=false;
            $('help').textContent='Схема показывает вид сверху, север наверху. Выберите точку мышью, касанием или стрелками. '+
                'Линия под временем отмечает интервалы опасности для этой точки. Кнопка «К цели» возвращает исходную позицию. '+
                'Отдельно в окне 3D можно разглядеть замах. Положение цели в записи фиксировано. В бою учитываются также высота, укрытия, направление взгляда и предыдущие попадания.';
            window.echoViewer.open(item,0,null,null,{saved:saved||take?.saved||[],take,replace});
        } else if (mode === 'rig') {
            $('viewer').hidden = false;
            $('help').textContent = 'Потяните, чтобы повернуть. Колесо меняет масштаб, Shift с перетаскиванием сдвигает вид. ' +
                  (actor ? 'Ноль — начало приёма. Режим «Весь приём» показывает и полёт снаряда. Здесь видна работа самой модели без перемещений по арене и наземных меток.' : '');
            window.echoViewer.open(item,take||0);
        } else if (mode === 'icon') {
            $('pixel').hidden = false;
            $('sprite').src = item.icon;
            $('sprite').alt = item.name;
            $('itemName').textContent = item.name;
            $('spec').textContent = [
                item.wear ? 'Прочность ' + item.wear : '',
                item.damage ? 'Атака ' + item.damage : '',
                item.cooldown ? 'Перезарядка ' + (item.cooldown/20).toLocaleString('ru') + ' с' : ''
            ].filter(Boolean).join(' · ');
            $('ability').textContent = item.tip;
            $('help').textContent = item.cat==='honor' ? 'Значок из галереи побед.' :
                    item.form && item.cat!=='seed' ? 'Вид игрового блока на прозрачном фоне. Размер 96 × 96 пикселей.' :
                    'Значок из инвентаря в исходной палитре. Оригинал 32 × 32 пикселя.';
        } else {
            $('paper').hidden = false;
            $('sheet').href = $('image').src = sheet;
            $('image').alt = item.name + ' · ' + $(mode).textContent;
            $('help').textContent = 'Нажмите на лист для просмотра в полном размере. Стрелками можно листать карточки.';
        }
        if (mode!=='outfit') details(item);
        document.querySelector('main').scrollTop = 0;
    }
    function update(keep = false) {
        const terms = normalize(search.value.trim()).split(/\s+/);
        available = all.filter(item => {
            const a = navLinks.get(item.id);
            a.hidden = (group.value !== '' && group.value !== String(item.part))
                || (family.value==='plans' ? !item.plan : family.value==='blocks' ? !item.form :
                    family.value==='3d' ? !item.model : family.value==='duel' ? !item.combat : family.value && family.value!==a.dataset.section)
                || !terms.every(word=>item.search.includes(word));
            return !a.hidden;
        });
        $('count').textContent = available.length + ' из ' + all.length;
        $('next').disabled = $('back').disabled = available.length < 2;
        if (keep) return;
        if (!available.includes(current) || (family.value==='3d' && mode!=='rig' && mode!=='outfit')
            || family.value==='duel' && mode!=='duel' || family.value==='plans' && mode!=='plan' || family.value==='blocks' && mode!=='rig') {
            show(available.includes(current)?current:available[0]);
            replace();
        } else reveal(navLinks.get(current.id));
    }
    function replace() {
        let extra = mode==='outfit' && current ? '/'+armour.value+'/'+(wield.value||'none')+'/'+Number(crown.checked) : '';
        if (current && (site() || current.form && mode==='rig')) extra='/'+layer.value;
        if (site()?.choices.length>1) extra+='/'+$('offering').selectedIndex;
        if (mode==='duel') extra=window.echoViewer?.suffix() || '';
        const suffix = current ? '#'+current.id+'/'+mode+extra : '#';
        try { history.replaceState(null,'',suffix); } catch { /* local browser may deny history edits */ }
    }
    function go(item, forced) {
        if (!item) return;
        show(item,forced);
        replace();
    }
    function route() {
        const [id,view,...saved] = location.hash.slice(1).split('/');
        const item = byId.get(id) || all[0];
        if (!available.includes(item)) {
            $('search').reset();
            update(true);
        }
        show(item,choices.includes(view) ? view : undefined,saved);
        if (innerWidth<=850) window.scrollTo(0,0);
    }
    function step(n) {
        if (available.length>1) go(available[(available.indexOf(current)+n+available.length)%available.length]);
    }
    armour.onchange = wield.onchange = crown.onchange = () => {
        preview(Math.max(0,$('pose').selectedIndex));
        replace();
    };
    $('search').onsubmit = e => e.preventDefault();
    $('showAll').onclick = $('clear').onclick = () => { $('search').reset(); update(); };
    $('back').onclick = () => step(-1);
    $('next').onclick = () => step(1);
    for (const id of choices) $(id).onclick = () => go(current,id);
    group.onchange = family.onchange = search.oninput = () => update();
    document.addEventListener('keydown', e => {
        if (e.altKey || e.ctrlKey || e.metaKey || e.target.matches('input,select,canvas')) return;
        if (e.key==='ArrowLeft'||e.key==='ArrowRight') {
            e.preventDefault();
            step(e.key==='ArrowLeft'?-1:1);
        }
    });
    window.addEventListener('hashchange', route);
    window.addEventListener('resize', () => reveal(current && navLinks.get(current.id)));
    update(true);
    route();
})();
