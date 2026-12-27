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
    function decode(data) {
        const view = new DataView(data);
        let cursor = 0;
        function i16() { cursor += 2; return view.getInt16(cursor - 2); }
        function u16() { cursor += 2; return view.getUint16(cursor - 2); }
        function i32() { cursor += 4; return view.getInt32(cursor - 4); }
        const decoder = new TextDecoder();
        function string() {
            const size = u16();
            cursor += size;
            return decoder.decode(new Uint8Array(data, cursor - size, size));
        }
        if (i32() !== 0x45505631) throw new Error('Незнакомый формат модели');
        const parts = u16(), vertices = [], indices = [], boxes = [];
        for (let bone = 0; bone < parts; ++bone) {
            const faces = u16(), glowStart = u16();
            const p = new Float32Array(20);
            const lo = [Infinity, Infinity, Infinity], hi = [-Infinity, -Infinity, -Infinity];
            for (let face = 0; face < faces; ++face) {
                for (let j = 0; j < 20; ++j) {
                    const axis = j % 5;
                    p[j] = i16() / (axis < 3 ? 512 : 16384);
                    if (axis < 3) {
                        lo[axis] = Math.min(lo[axis], p[j]);
                        hi[axis] = Math.max(hi[axis], p[j]);
                    }
                }
                const ax = p[5]-p[0], ay = p[6]-p[1], az = p[7]-p[2];
                const bx = p[10]-p[0], by = p[11]-p[1], bz = p[12]-p[2];
                const nx = ay*bz-az*by, ny = az*bx-ax*bz, nz = ax*by-ay*bx;
                const first = vertices.length / 10;
                for (let j = 0; j < 20; j += 5) {
                    vertices.push(p[j],p[j+1],p[j+2],p[j+3],p[j+4],nx,ny,nz,
                                  bone,face >= glowStart ? 1 : 0);
                }
                indices.push(first,first+1,first+2,first,first+2,first+3);
            }
            boxes.push({lo, hi});
        }
        const clips = [], count = u16();
        for (let a = 0; a < count; ++a) {
            const title = string(), slot = i16(), lead = u16(), length = u16();
            const transforms = new Float32Array(length * parts * 8);
            for (let i = 0; i < transforms.length; i += 8) {
                transforms[i+3] = u16() / 4096;
                if (!transforms[i+3]) continue;
                for (let j = 0; j < 3; j++) transforms[i+j] = i32() / 1024;
                for (let j = 4; j < 8; j++) transforms[i+j] = i16() / 32767;
            }
            if (!length || lead >= length) throw new Error('Пустой приём');
            clips.push({title, slot, lead, length, transforms});
        }
        if (cursor !== data.byteLength || !count || !parts) throw new Error('Повреждённые данные');
        return {parts, boxes, clips, vertices:new Float32Array(vertices), indices:new Uint32Array(indices)};
    }

    // One row of the transform texture per joint. A zero scale encodes
    // visibility so a released arrow cannot also remain in the bow.
    function sample(model, clip, time, rows) {
        const head = Math.floor(time), blend = time - head, keep = 1 - blend;
        const from = head * model.parts * 8;
        const to = Math.min(clip.length - 1, head + 1) * model.parts * 8;
        const p = clip.transforms;
        for (let i = 0; i < rows.length; i += 8) {
            const a = i + from, b = i + to;
            if (!p[a+3] || !p[b+3]) {
                for (let j = 0; j < 8; ++j) rows[i+j] = p[a+j];
                continue;
            }
            let dot = 0;
            for (let j = 4; j < 8; ++j) dot += p[a+j] * p[b+j];
            const other = dot < 0 ? -blend : blend;
            for (let j = 0; j < 4; ++j) rows[i+j] = keep*p[a+j] + blend*p[b+j];
            let length = 0;
            for (let j = 4; j < 8; ++j) {
                const v = keep * p[a+j] + other * p[b+j];
                rows[i+j] = v;
                length += v*v;
            }
            const n = 1 / Math.sqrt(length);
            for (let j = 4; j < 8; ++j) rows[i+j] *= n;
        }
    }

    function bounds(model, clip) {
        const extents = [Infinity,Infinity,Infinity,-Infinity,-Infinity,-Infinity];
        const p = clip.transforms;
        for (let i = 0; i < p.length; i += 8) {
            const scale = p[i+3];
            if (!scale) continue;
            const x=p[i+4], y=p[i+5], z=p[i+6], w=p[i+7];
            const {lo, hi} = model.boxes[(i/8) % model.parts];
            function row(d, u, v, t) {
                const a=u*scale, b=v*scale, c=t*scale;
                const first = p[i+d] + Math.min(lo[0]*a,hi[0]*a)
                            + Math.min(lo[1]*b,hi[1]*b) + Math.min(lo[2]*c,hi[2]*c);
                const last = p[i+d] + Math.max(lo[0]*a,hi[0]*a)
                           + Math.max(lo[1]*b,hi[1]*b) + Math.max(lo[2]*c,hi[2]*c);
                extents[d] = Math.min(extents[d], first);
                extents[d+3] = Math.max(extents[d+3], last);
            }
            row(0, 1-2*(y*y+z*z), 2*(x*y-z*w), 2*(x*z+y*w));
            row(1, 2*(x*y+z*w), 1-2*(x*x+z*z), 2*(y*z-x*w));
            row(2, 2*(x*z-y*w), 2*(y*z+x*w), 1-2*(x*x+y*y));
        }
        if (!extents.every(Number.isFinite)) throw new Error('Модель не видна');
        return extents;
    }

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
    let engine, model, item, clip, playing, time, stamp, ticket = 0, raf = 0;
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
        redraw();
    }
    function seek(value) {
        if (!clip) return;
        time = clamp(value,0,clip.length-1);
        play(false);
    }
    function reset() {
        Object.assign(camera,{
            yaw:item.cat==='mob' ? .5 : .41, pitch:.12,
            zoom:1, offsetX:0, offsetY:0
        });
        redraw();
    }
    function fit() {
        if (!clip) return;
        // An arrow may travel 20 blocks. Do not shrink the archer to a
        // dot on every release. Offer a second, stable view of the full path.
        const wide = $('extent').getAttribute('aria-pressed') === 'true';
        const rest = model.clips[0];
        camera.box = wide ? clip.box : rest.box;
        camera.zoom = 1;
        camera.offsetX = camera.offsetY = 0;
        redraw();
    }
    function choose(index, animate) {
        clip = model.clips[index];
        if (!clip.box) clip.box = bounds(model,clip);
        time = 0;
        pose.selectedIndex = index;
        step.max = clip.length-1;
        step.style.setProperty('--impact', (clip.lead / Math.max(1,clip.length-1))*100 + '%');
        $('track').classList.toggle('marked',clip.lead>0);
        $('impact').disabled = !clip.lead;
        $('impact').title = clip.lead ? 'Пропустить подготовку ('+(clip.lead/20).toLocaleString('ru')+' с)' : '';
        $('play').disabled = $('prevTick').disabled = $('nextTick').disabled = step.disabled = clip.length<=1;
        $('extent').hidden = model.clips.length===1;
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
        model = item = clip = null;
        points.clear();
        $('animation').hidden = $('controls').hidden = $('tip').hidden = canvas.hidden = true;
        $('load').hidden = true;
        pose.replaceChildren();
    }
    async function open(entry, initial = 0) {
        close();
        const own = ticket;
        item = entry;
        $('load').textContent = 'Загрузка модели…';
        $('load').hidden = false;
        try {
            if (!window.DecompressionStream) throw new Error('Для просмотра в объёме нужен современный браузер');
            engine ||= renderer(canvas);
            const [bytes, image] = await request(item.id);
            if (own !== ticket) return;
            const texture = new Image();
            texture.src = 'data:image/png;base64,' + image;
            const [next] = await Promise.all([unpack(bytes),texture.decode()]);
            if (own !== ticket) return;
            next.clips[0].box = bounds(next,next.clips[0]);
            engine.set(next,texture);
            model = next;
            for (const [i,c] of model.clips.entries()) {
                const label = c.title + (c.lead ? '  ·  ' + (c.lead/20).toLocaleString('ru') + ' с' : '');
                pose.add(new Option(label,i));
            }
            $('load').hidden = true;
            $('animation').hidden = model.clips.length === 1;
            $('controls').hidden = canvas.hidden = false;
            canvas.setAttribute('aria-label','Повернуть модель • ' + item.name);
            $('extent').setAttribute('aria-pressed','false');
            reset();
            choose(clamp(initial,0,model.clips.length-1), !reduced.matches);
        } catch (e) {
            if (own !== ticket) return;
            close();
            $('load').textContent = e.message + '. Проверьте, что архив полностью распакован. Доступны листы и иконки.';
            $('load').hidden = false;
        }
    }

    pose.onchange = () => choose(pose.selectedIndex,!reduced.matches);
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
        points.set(e.pointerId, [e.clientX,e.clientY]);
    };
    canvas.onpointermove = e => {
        const last = points.get(e.pointerId);
        if (!last) return;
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
    canvas.onlostpointercapture = canvas.onpointercancel = canvas.onpointerup = e => points.delete(e.pointerId);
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
        if (item) open(item,pose.selectedIndex);
    });
    document.addEventListener('visibilitychange', () => { stamp=0; redraw(); });
    new ResizeObserver(redraw).observe(canvas);
    window.echoViewer = {open,close};
})();
