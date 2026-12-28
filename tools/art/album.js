/* Offline atlas. Links are portable between unpacked copies of this release. */
(() => {
    'use strict';
    const {all,names,colors,sections} = window.echoCatalog;
    const byId = new Map(all.map(i => [i.id,i]));
    const $ = id => document.getElementById(id);
    const nav = $('catalog'), search = $('query'), group = $('group'), family = $('family');
    const choices = ['rig','stand','motion','outfit','icon'];
    const normalize = s => s.toLowerCase().replaceAll('ё','е').normalize('NFD')
                         .replace(/[\u0300-\u036f]/g,'').replace(/[_-]/g,' ');
    const categories = {
        mob:['mob'],gear:['weapon','staff','tool','shield'],
        wear:['helmet','chestplate','leggings','boots'],
        loot:['seal','trophy'],magic:['honor','relic','charm']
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
        if (current) navLinks.get(current.id).removeAttribute('aria-current');
        window.echoViewer?.close();
        current = item;
        for (const id of ['head','views','footer']) $(id).hidden = !item;
        $('rig').title = $('icon').title = '';
        for (const id of ['viewer','paper','pixel','wardrobe']) $(id).hidden = true;
        $('empty').hidden = !!item;
        if (!item) return;
        const actor = item.cat === 'mob';
        const rig = item.model && !!window.echoViewer;
        const possible = {rig, stand:actor, motion:actor, icon:!actor,
            outfit:rig && !actor && !!window.echoWardrobe};
        const preference = forced || (actor ? mobView : family.value==='3d' ? 'rig' : objectView);
        mode = possible[preference] ? preference : actor ? 'stand' : 'icon';
        if (forced && actor) mobView = mode;
        if (forced && !actor && item.model) objectView = mode;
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
        $('save').hidden = mode === 'rig' || mode === 'outfit';
        const sheet = actor ? item.stem + (mode==='motion'?'-motion':'') + '.png' : item.icon;
        $('save').href = sheet;
        if (mode === 'outfit') {
            $('viewer').hidden = $('wardrobe').hidden = false;
            $('help').textContent = 'Примерка на деревянном манекене. Можно менять оружие, комплект и венец, поворачивать модель и разбирать шаг по кадрам. Стойки специально подобраны для осмотра доспехов.';
            setOutfit(item,saved);
            preview();
        } else if (mode === 'rig') {
            $('viewer').hidden = false;
            $('help').textContent = 'Потяните, чтобы повернуть. Колесо меняет масштаб, Shift с перетаскиванием сдвигает вид. ' +
                  (actor ? 'Ноль — начало приёма. Режим «Весь приём» показывает и полёт снаряда. Здесь видна работа самой модели без перемещений по арене и наземных меток.' : '');
            window.echoViewer.open(item);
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
                || (family.value==='3d' ? !item.model : family.value && family.value!==a.dataset.section)
                || !terms.every(word=>item.search.includes(word));
            return !a.hidden;
        });
        $('count').textContent = available.length + ' из ' + all.length;
        $('next').disabled = $('back').disabled = available.length < 2;
        if (keep) return;
        if (!available.includes(current) || (family.value==='3d' && mode!=='rig' && mode!=='outfit')) {
            show(available.includes(current)?current:available[0]);
            replace();
        } else reveal(navLinks.get(current.id));
    }
    function replace() {
        const extra = mode==='outfit' && current ? '/'+armour.value+'/'+(wield.value||'none')+'/'+Number(crown.checked) : '';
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
