/* Offline album pose format, shared by the renderer and the archive checks. */
(() => {
    'use strict';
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

    globalThis.echoFrames = {decode,sample,bounds};
})();
