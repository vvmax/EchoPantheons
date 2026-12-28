/* Offline character viewer. Packed meshes contain only EchoPantheons assets. */
(() => {
    'use strict';
    const pending = new Map();
    const clamp = (x, lo, hi) => Math.min(hi, Math.max(x, lo));

    // Load only the requested model. Classic local scripts work from a
    // file URL without enabling CORS exceptions or running a web server.
    window.echoPose = (key, bytes, atlas) => {
        const job = pending.get(key);
        if (job) job.resolve([bytes, atlas]);
    };
    function request(key) {
        if (pending.has(key)) return pending.get(key).promise;
        const script = document.createElement('script');
        const job = {};
        job.promise = new Promise((resolve, reject) => {
            job.resolve = resolve;
            script.onload = () => reject(new Error('Файл не содержит модели'));
            script.onerror = () => reject(new Error('Не удалось прочитать модель'));
        }).finally(() => { pending.delete(key); script.remove(); });
        pending.set(key, job);
        script.src = 'models/' + key + '.js';
        document.head.append(script);
        return job.promise;
    }
    async function unpack(data) {
        const bytes = Uint8Array.from(atob(data), c => c.charCodeAt(0));
        const unpacked = new Blob([bytes]).stream().pipeThrough(new DecompressionStream('gzip'));
        return decode(await new Response(unpacked).arrayBuffer());
    }
    const {decode,sample,bounds} = window.echoFrames;

    const vertex = `#version 300 es
    precision highp float;
    layout(location=0) in vec3 position;
    layout(location=1) in vec2 uv;
    layout(location=2) in vec3 normal;
    layout(location=3) in vec2 joint;
    uniform highp sampler2D bones;
    uniform mat3 view;
    uniform vec3 center;
    uniform vec3 size;
    uniform vec2 pan;
    out vec2 tex;
    flat out vec3 light;
    vec3 rotateJoint(vec4 q, vec3 point){
        return point + 2. * cross(q.xyz, cross(q.xyz, point) + q.w * point);
    }
    void main() {
        vec4 transform = texelFetch(bones, ivec2(0, int(joint.x)), 0);
        vec4 q = texelFetch(bones, ivec2(1, int(joint.x)), 0);
        vec3 n = view * rotateJoint(q, normalize(normal));
        vec3 world = rotateJoint(q, position * transform.w) + transform.xyz;
        vec3 ndc = view * (world - center) * size;
        gl_Position = vec4(ndc.xy + pan, ndc.z, 1.);
        if (transform.w == 0. || n.z > .0001) gl_Position = vec4(2.,2.,2.,1.);
        tex = uv;
        float key = max(0., dot(n,vec3(-.47,-.73,-.49)));
        float fill = max(0., dot(n,vec3(.87,-.34,.34)));
        float rim = pow(1.-clamp(-n.z,0.,1.),4.) * fill;
        light = vec3(.64,.66,.72) + key*vec3(.49,.46,.39)
              + fill*vec3(.115,.145,.16) + rim*vec3(.03,.07,.11);
        light = max(light, vec3(1.17)*joint.y);
    }`;
    const fragment = `#version 300 es
    precision highp float;
    uniform sampler2D atlas;
    in vec2 tex;
    flat in vec3 light;
    out vec4 color;
    void main() {
        vec4 pixel = texture(atlas,tex);
        if (pixel.a < .4) discard;
        color = vec4(min(vec3(1.),pixel.rgb*light),1.);
    }`;

    function renderer(canvas) {
        const gl = canvas.getContext('webgl2',{alpha:true,antialias:true});
        if (!gl) throw new Error('Для просмотра в объёме нужен WebGL 2');
        const program = gl.createProgram();
        function attach(type, code) {
            const shader = gl.createShader(type);
            gl.shaderSource(shader,code);
            gl.compileShader(shader);
            if (!gl.getShaderParameter(shader,gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(shader));
            gl.attachShader(program,shader);
            gl.deleteShader(shader);
        }
        attach(gl.VERTEX_SHADER,vertex);
        attach(gl.FRAGMENT_SHADER,fragment);
        gl.linkProgram(program);
        if (!gl.getProgramParameter(program,gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(program));
        gl.useProgram(program);
        gl.enable(gl.DEPTH_TEST);
        const uniform = key => gl.getUniformLocation(program, key);
        const center = uniform('center'), size = uniform('size'), view = uniform('view'), pan = uniform('pan');
        const vb = gl.createBuffer(), ib = gl.createBuffer();
        gl.bindBuffer(gl.ARRAY_BUFFER,vb);
        gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);
        let stride = 0;
        [3,2,3,2].forEach((n, slot) => {
            gl.enableVertexAttribArray(slot);
            gl.vertexAttribPointer(slot,n,gl.FLOAT,false,40,stride*4);
            stride += n;
        });
        ['atlas','bones'].forEach((key, slot) => {
            gl.uniform1i(uniform(key),slot);
            gl.activeTexture(gl.TEXTURE0 + slot);
            gl.bindTexture(gl.TEXTURE_2D,gl.createTexture());
            for (const axis of [gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T])
                gl.texParameteri(gl.TEXTURE_2D,axis,gl.CLAMP_TO_EDGE);
            for (const type of [gl.TEXTURE_MIN_FILTER,gl.TEXTURE_MAG_FILTER])
                gl.texParameteri(gl.TEXTURE_2D,type,gl.NEAREST);
        });
        let rows;
        function set(model, texture) {
            rows = new Float32Array(8*model.parts);
            gl.bufferData(gl.ARRAY_BUFFER,model.vertices,gl.STATIC_DRAW);
            gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,model.indices,gl.STATIC_DRAW);
            gl.activeTexture(gl.TEXTURE0);
            gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,texture);
            gl.activeTexture(gl.TEXTURE1);
            gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA32F,2,model.parts,0,gl.RGBA,gl.FLOAT,null);
        }
        function draw(model, clip, time, camera) {
            const rect = canvas.getBoundingClientRect();
            if (!rect.width || !rect.height || gl.isContextLost()) return;
            const ratio = Math.min(devicePixelRatio || 1, 2, 2450/Math.max(rect.width,rect.height));
            const width = Math.round(rect.width * ratio), height = Math.round(rect.height * ratio);
            if (canvas.width !== width || canvas.height !== height) {
                canvas.width = width;
                canvas.height = height;
                gl.viewport(0,0,width,height);
            }
            sample(model,clip,time,rows);
            gl.texSubImage2D(gl.TEXTURE_2D,0,0,0,2,model.parts,gl.RGBA,gl.FLOAT,rows);
            gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
            const {yaw,pitch,zoom,offsetX,offsetY,box} = camera;
            const c = Math.cos(yaw), s = Math.sin(yaw), a = Math.cos(pitch), b = Math.sin(pitch);
            const matrix = [c,s*b,-s*a, 0,a,b, s,-c*b,c*a];
            const dx=box[3]-box[0], dy=box[4]-box[1], dz=box[5]-box[2];
            const projected = k => dx*Math.abs(matrix[k])+dy*Math.abs(matrix[k+3])+dz*Math.abs(matrix[k+6]);
            const fit = Math.min(width/Math.max(1,projected(0)),height/Math.max(1,projected(1)));
            const scale = fit * zoom * 1.77;
            camera.projection = {matrix, center:[box[0]+dx/2,box[1]+dy/2,box[2]+dz/2],scale:scale/2,
                pixelX:width/rect.width,pixelY:height/rect.height,offsetX,offsetY};
            gl.uniformMatrix3fv(view,false,matrix);
            gl.uniform3f(center,box[0]+dx/2,box[1]+dy/2,box[2]+dz/2);
            gl.uniform3f(size,scale/width,-scale/height,1/Math.max(800,projected(2)));
            gl.uniform2f(pan,2*offsetX/rect.width,-2*offsetY/rect.height);
            gl.drawElements(gl.TRIANGLES,model.indices.length,gl.UNSIGNED_INT,0);
        }
        return {set,draw};
    }

    const $ = id => document.getElementById(id);
    const canvas = $('stage'), step = $('scrub'), pose = $('pose');
    const points = new Map(), camera = {};
    let scene, click, tiles, fight, duel, cursor;
    const construction = window.echoCatalog.construction;
    function inspect(event) {
        const p = camera.projection;
        if (!p || !model?.pick?.length || !scene?.select) return;
        const rect = canvas.getBoundingClientRect();
        const x = (event.clientX - rect.left - rect.width * .5 - p.offsetX)*p.pixelX;
        const y = (event.clientY - rect.top - rect.height * .5 - p.offsetY)*p.pixelY;
        scene.select(window.echoConstruction.pick(model,p,x,y));
    }
    function angle(top) {
        if (!scene) return;
        const plan = construction.plans[scene.id];
        const back = ['reflector','ritual_bell','ritual_gong','slavic_marker'].includes(scene.id);
        Object.assign(camera, top ? {yaw:0,pitch:Math.PI/2} :
            plan ? {yaw:-.34,pitch:plan.hall ? .94 : .85} : {yaw:back?2.65:.5,pitch:.42});
        redraw();
    }
    let engine, model, item, clip, playing, time, stamp, ticket = 0, raf = 0, outfit;
    const reduced = matchMedia('(prefers-reduced-motion: reduce)');
    function redraw() {
        if (clip && engine && !document.hidden && !raf) raf = requestAnimationFrame(frame);
    }
    function frame(now) {
        raf = 0;
        if (!clip) return;
        if (playing && stamp) {
            time += Math.min(125, now - stamp) * Number($('rate').value) / 50;
            const hold = clip.slot > 0 ? 9 : 0;
            if (time >= clip.length + hold) time %= clip.length + hold;
        }
        stamp = now;
        const t = Math.min(clip.length-1, time);
        engine.draw(model,clip,t,camera);
        if (fight) fight.draw(Math.floor(t));
        step.value = Math.floor(t);
        const delta = Math.floor(t) - clip.lead;
        const label = clip.lead ? (delta > 0 ? '+' : '') + delta : String(delta);
        const text = label + ' т.';
        if ($('clock').textContent !== text) {
            $('clock').textContent = text;
            $('clock').classList.toggle('ready', delta === 0 && clip.lead > 0);
            step.setAttribute('aria-valuetext',text);
        }
        if (playing) redraw();
    }
    function play(value) {
        stamp = 0;
        playing = value && clip && clip.length > 1;
        $('play').textContent = playing ? 'Пауза' : 'Пуск';
        if (duel) duel.replace();
        redraw();
    }
    function seek(value) {
        if (!clip) return;
        time = clamp(value,0,clip.length-1);
        play(false);
    }
    function reset() {
        Object.assign(camera,{
            yaw:item.cat==='mob' ? .5 : outfit ? .23 : .41, pitch:.12,
            zoom:1, offsetX:0, offsetY:0
        });
        if (scene) angle(!!scene.top);
        redraw();
    }
    function fit() {
        if (!clip) return;
        // An arrow may travel 20 blocks. Do not shrink the archer to a
        // dot on every release. Offer a second, stable view of the full path.
        const wide = $('extent').getAttribute('aria-pressed') === 'true';
        camera.box = wide || !clip.focus ? clip.box : clip.focus;
        camera.zoom = 1;
        camera.offsetX = camera.offsetY = 0;
        redraw();
    }
    function choose(index, animate) {
        clip = model.clips[index];
        if (!clip.box) clip.box = bounds(model,clip);
        time = 0;
        pose.value = String(index);
        step.max = clip.length-1;
        step.style.setProperty('--impact', (clip.lead / Math.max(1,clip.length-1))*100 + '%');
        $('track').classList.toggle('marked',clip.lead>0);
        $('impact').disabled = !clip.lead;
        $('impact').title = clip.lead ? 'Пропустить подготовку ('+(clip.lead/20).toLocaleString('ru')+' с)' : '';
        $('play').disabled = $('prevTick').disabled = $('nextTick').disabled = step.disabled = clip.length<=1;
        $('extent').hidden = !!outfit || model.clips.length===1;
        $('impact').hidden = !!outfit;
        $('tip').textContent = item.tips?.[clip.slot-1] || item.tip || item.body || '';
        $('tip').hidden = !$('tip').textContent;
        fit();
        play(animate);
    }
    function close() {
        ticket++;
        cancelAnimationFrame(raf);
        raf = 0;
        playing = false;
        if (fight) fight.close();
        model = item = clip = outfit = scene = camera.projection = click = fight = duel = cursor = null;
        points.clear();
        $('animation').hidden = $('controls').hidden = $('tip').hidden = canvas.hidden = true;
        $('load').hidden = true;
        pose.replaceChildren();
    }
    async function read(entry) {
        const [bytes,image] = await request(entry.id);
        const texture = new Image();
        texture.src = 'data:image/png;base64,' + image;
        const [model] = await Promise.all([unpack(bytes),texture.decode()]);
        return {model,texture};
    }
    async function blockModel(nextScene) {
        if (!tiles) {
            tiles = new Image();
            tiles.src = 'data:image/png;base64,' + construction.atlas;
        }
        await tiles.decode();
        return {model:window.echoConstruction.build(construction,nextScene),texture:tiles};
    }
    async function open(entry, initial = 0, gear = null, nextScene = null, tactics = null) {
        const preserve = gear && outfit || nextScene && scene && nextScene.id === scene.id;
        const keep = preserve && clip ? {yaw:camera.yaw,pitch:camera.pitch,zoom:camera.zoom,
            offsetX:camera.offsetX,offsetY:camera.offsetY,time,playing} : null;
        close();
        const own = ticket;
        item = entry;
        outfit = gear;
        scene = nextScene;
        $('load').textContent = 'Загрузка модели…';
        $('load').hidden = false;
        try {
            if (!nextScene && !window.DecompressionStream) throw new Error('Для просмотра в объёме нужен современный браузер');
            engine ||= renderer(canvas);
            const files = nextScene ? [await blockModel(nextScene)] :
                await Promise.all((gear ? gear.items : [entry]).map(read));
            if (own !== ticket) return;
            const {model:next, texture} = gear ? window.echoWardrobe.assemble(gear,files) : files[0];
            next.clips[0].box = bounds(next,next.clips[0]);
            engine.set(next,texture);
            model = next;
            const sections=new Map();
            for (const [i,c] of model.clips.entries()) {
                const title=c.title.split(' · ');
                const prefix=c.slot>100 ? 2 : 1;
                const name=c.arena ? title.slice(0,prefix).join(' · ') : c.slot>=110 ? 'Жесты' : 'Движение';
                if (!sections.has(name)) {
                    const set=document.createElement('optgroup');
                    set.label=name;sections.set(name,set);pose.append(set);
                }
                const label = c.title + (c.lead ? '  ·  ' + (c.lead/20).toLocaleString('ru') + ' с' : '');
                sections.get(name).append(new Option(label,i));
            }
            $('load').hidden = true;
            $('animation').hidden = model.clips.length === 1;
            $('controls').hidden = canvas.hidden = false;
            canvas.setAttribute('aria-label','Повернуть модель • ' + item.name);
            $('extent').setAttribute('aria-pressed','false');
            reset();
            if (tactics) {
                fight=window.echoArena.controls({
                    select:(c,animate)=>choose(model.clips.indexOf(c),animate && !reduced.matches),
                    seek,tick:()=>Math.floor(time),toggle:()=>play(!playing),redraw,replace:tactics.replace
                });
                fight.open(model.clips,tactics.saved);
                duel=tactics;
                if(tactics.take) {
                    const {angle,time:tick,playing:resume}=tactics.take;
                    Object.assign(camera,angle);
                    time=clamp(tick,0,clip.length-1);
                    play(resume);
                }
                duel.replace();
            } else if (initial?.clip) {
                const index=model.clips.findIndex(c=>c.slot===initial.clip.slot &&
                    c.arena?.phase===initial.clip.phase && c.arena?.variant===initial.clip.variant);
                choose(Math.max(0,index),initial.playing);
                time=clamp(initial.time,0,clip.length-1);
                Object.assign(camera,initial.angle);
                cursor=initial.cursor;
            } else choose(clamp(initial,0,model.clips.length-1), keep ? keep.playing : !reduced.matches);
            if (keep) {
                const {time:was,playing:_,...view} = keep;
                Object.assign(camera,view);
                time = Math.min(clip.length-1,was);
            }
        } catch (e) {
            if (own !== ticket) return;
            close();
            $('load').textContent = e.message + '. Проверьте, что архив полностью распакован. Доступны листы и иконки.';
            $('load').hidden = false;
        }
    }

    pose.onchange = () => {cursor=null;choose(Number(pose.value),!reduced.matches);};
    $('play').onclick = () => play(!playing);
    $('prevTick').onclick = () => seek(Math.min(clip.length-1,Math.floor(time))-1);
    $('nextTick').onclick = () => seek(Math.floor(time)+1);
    $('impact').onclick = () => seek(clip.lead);
    $('extent').onclick = e => {
        const button = e.currentTarget;
        button.setAttribute('aria-pressed',String(button.getAttribute('aria-pressed')!=='true'));
        fit();
    };
    $('reset').onclick = reset;
    step.oninput = () => seek(Number(step.value));
    function zoom(factor) {
        camera.zoom = clamp(camera.zoom * factor,.14,9);
        redraw();
    }
    $('closer').onclick = () => zoom(1.22);
    $('farther').onclick = () => zoom(1/1.22);
    canvas.ondblclick = reset;
    canvas.onwheel = e => {
        if (!clip || e.ctrlKey) return;
        e.preventDefault();
        zoom(Math.exp(clamp(-e.deltaY * (e.deltaMode ? .054 : .00145),-.37,.37)));
    };
    canvas.onpointerdown = e => {
        if (!clip || points.size >= 2) return;
        canvas.setPointerCapture(e.pointerId);
        click = !points.size && !e.button && !e.shiftKey ? [e.clientX,e.clientY] : null;
        points.set(e.pointerId, [e.clientX,e.clientY]);
    };
    canvas.onpointermove = e => {
        const last = points.get(e.pointerId);
        if (!last) {
            if (!points.size && e.pointerType==='mouse') inspect(e);
            return;
        }
        if (click && Math.hypot(e.clientX-click[0],e.clientY-click[1])>5) click=null;
        const dx = e.clientX - last[0], dy = e.clientY - last[1];
        if (points.size === 2) {
            const other = [...points.values()].find(x => x !== last);
            const dist = (x,y) => Math.max(1, Math.hypot(x-other[0],y-other[1]));
            zoom(dist(e.clientX,e.clientY) / dist(...last));
            camera.offsetX += dx/2;
            camera.offsetY += dy/2;
        } else if (e.shiftKey || (e.buttons & 6)) {
            camera.offsetX += dx;
            camera.offsetY += dy;
        } else {
            camera.yaw -= dx*.009;
            camera.pitch = clamp(camera.pitch+dy*.009,-1.53,1.53);
        }
        points.set(e.pointerId,[e.clientX,e.clientY]);
        redraw();
    };
    canvas.oncontextmenu = e => e.preventDefault();
    canvas.onlostpointercapture = canvas.onpointercancel = e => {
        if (points.delete(e.pointerId)) click=null;
    };
    canvas.onpointerup = e => {
        if (points.delete(e.pointerId) && click && Math.hypot(e.clientX-click[0],e.clientY-click[1])<=5) inspect(e);
        click = null;
    };
    canvas.onkeydown = e => {
        if (!clip || e.altKey || e.ctrlKey || e.metaKey) return;
        switch (e.key) {
            case 'ArrowLeft':camera.yaw += .16;break;
            case 'ArrowRight':camera.yaw -= .16;break;
            case 'ArrowUp':camera.pitch = clamp(camera.pitch+.1,-1.53,1.53);break;
            case 'ArrowDown':camera.pitch = clamp(camera.pitch-.1,-1.53,1.53);break;
            case ' ':play(!playing);break;
            case '+':zoom(1.17);break;
            case '-':zoom(1/1.17);break;
            case 'Home':reset();break;
            default:return;
        }
        e.preventDefault();e.stopPropagation();redraw();
    };
    canvas.addEventListener('webglcontextlost', e => {
        e.preventDefault();
        cancelAnimationFrame(raf);
        raf = 0;
        engine = null;
        $('load').textContent = 'Восстановление изображения…';
        $('load').hidden = false;
    });
    canvas.addEventListener('webglcontextrestored', () => {
        if (item) open(item,Number(pose.value),outfit,scene,duel ? {...duel,saved:suffix().slice(1).split('/')} : null);
    });
    document.addEventListener('visibilitychange', () => { stamp=0; redraw(); });
    new ResizeObserver(redraw).observe(canvas);
    function suffix() {return fight ? fight.suffix(time,playing) : '';}
    function position(){
        if(!clip?.arena)return null;
        const {yaw,pitch}=camera;
        const {phase,variant}=clip.arena;
        const take={slot:clip.slot,phase,variant};
        const t=Math.min(time,clip.length-1);
        const point=fight?suffix().split('/').slice(5):cursor||[];
        return {clip:take,time:t,playing,angle:{yaw,pitch},cursor:point,
                saved:[take.slot,phase,variant,playing?'-':Math.floor(t),...point]};
    }
    window.echoViewer = {open,close,angle,suffix,position};
})();
