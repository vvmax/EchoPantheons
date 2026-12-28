/* A carved display stand, in the same 32-unit bind frame as the armour.
 * The pieces are loaded from their regular EPV files. Only the six wooden
 * supports and the presentation poses are specific to this viewer. */
(() => {
    'use strict';
    const rad = Math.PI / 180;
    const swatches = ['#493330','#694833','#996341','#b57d53','#dfad68','#322c34','#ffe59a','#875433'];
    const joints = ['head','body','right_arm','left_arm','right_leg','left_leg'];

    const canvas = () => document.createElement('canvas');
    function stand(make) {
        const vertices = [], indices = [];
        function box(joint, x,y,z, w,h,d, color) {
            for (let axis = 0; axis < 3; axis++) {
                const a=(axis+1)%3, b=(axis+2)%3;
                for (const sign of [-1,1]) {
                    const normal = [0,0,0];
                    normal[axis] = sign;
                    const first = vertices.length / 10;
                    for (const [u,v] of [[-1,-1],[1,-1],[1,1],[-1,1]]) {
                        const offset = [0,0,0];
                        offset[axis] = sign;
                        offset[a] = u;
                        offset[b] = v * sign;
                        vertices.push(x+offset[0]*w/2,y+offset[1]*h/2,z+offset[2]*d/2,
                            (color+.5)/swatches.length,.5,...normal,joint,color===6?1:0);
                    }
                    indices.push(first,first+1,first+2,first,first+2,first+3);
                }
            }
        }
        // Dark inset visor with a brass inlay. The mask is deliberately
        // narrow so each helmet's own cheeks and nose remain visible.
        box(0,0,-4,0,7.84,7.94,7.87,1);
        box(0,0,-3.05,-3.81,7.25,4.7,.45,2);
        box(0,0,-3.56,-4.06,6.94,1.98,.14,5);
        box(0,0,-1.7,-4.06,1.55,1.8,.24,7);
        box(0,0,-1.08,-4.22,1.05,.34,.18,4);
        box(1,0,5.98,0,7.93,11.96,3.98,1);
        for (const side of [-1,1]) {
            const arm = side<0?2:3;
            box(0,side*1.72,-3.57,-4.18,1.44,.47,.19,6);
            box(0,side*2.52,-2.36,-4.08,.61,.43,.18,4);
            box(0,side*2.52,-1.65,-4.08,.61,.91,.18,7);
            box(arm,side,3.97,0,3.91,11.77,3.91,2);
            box(arm,side,9.34,-1.97,3.35,.67,.23,1);
            box(arm,side,8.13,-1.97,3.57,.82,.22,3);
            box(arm+2,side*.08,6,0,3.89,11.95,3.9,0);
        }
        const palette = make();
        palette.width = swatches.length;
        palette.height = 1;
        const ctx = palette.getContext('2d');
        swatches.forEach((v,i) => {ctx.fillStyle=v;ctx.fillRect(i,0,1,1);});
        return {model:{parts:6,vertices,indices}, texture:palette, names:joints};
    }
    function multiply(a,b) {
        const [x,y,z,w] = a, [i,j,k,l] = b;
        return [w*i+x*l+y*k-z*j,w*j-x*k+y*l+z*i,w*k+x*j-y*i+z*l,w*l-x*i-y*j-z*k];
    }
    function turn(pitch=0, yaw=0, roll=0) {
        const x=pitch*rad/2, y=yaw*rad/2, z=roll*rad/2;
        return multiply([0,0,Math.sin(z),Math.cos(z)],
            multiply([0,Math.sin(y),0,Math.cos(y)],[Math.sin(x),0,0,Math.cos(x)]));
    }
    function point(transform,x,y,z) {
        const q=transform.slice(4);
        const v=multiply(multiply(q,[x,y,z,0]),[-q[0],-q[1],-q[2],q[3]]);
        return [v[0]+transform[0],v[1]+transform[1],v[2]+transform[2]];
    }

    function pose(gear, move, t) {
        const item = gear.hand, shield = item?.grip === 'shield';
        const stride = move===1 ? Math.sin(t)*25 : 0;
        const inspect = move===2 ? .5-.5*Math.cos(t) : 0;
        const base = move===1 ? -.56*Math.abs(Math.sin(t)) : .11*Math.sin(t);
        const broad = ['tengu_fan','thunder_drum','moon_mirror','mjolnir','ritual_hammer'].includes(item?.id);
        const drum = item?.id==='thunder_drum', bolt = item?.id==='olympian_javelin';
        const swing = item ? stride*.24 : stride;
        const hand = (shield?-54:drum?-62:item?-41:-7) - inspect*17 + swing;
        const arm = [-5,2+base,0,1,...turn(hand,drum?32:item?20:0,item?(bolt?32:broad?31:23):8)];
        const head = [0,base,0,1,...turn(1+inspect*12,6+inspect*21+Math.sin(t)*2)];
        const rig = {
            head, body:[0,base,0,1,...turn()],
            right_arm:arm,
            left_arm:[5,2+base,0,1,...turn(-7-stride,0,-8)],
            right_leg:[-1.9,12+base,0,1,...turn(-4-stride,0,3)],
            left_leg:[1.9,12+base,0,1,...turn(4+stride,0,-3)],
            diadem:[...point(head,0,-gear.lift-.17*Math.sin(t),0),1,...head.slice(4)]
        };
        if (item) {
            const grip = point(arm,-1,8.13,-.32);
            const long = item.grip==='polearm'||item.grip==='staff';
            // Twist the haft about its local Y axis. Rotating in world space
            // would sweep the foot of a long spear through the greaves.
            const pitch = (shield?1:long?36:drum?33:broad?19:31) + swing*.4 - inspect*12;
            const yaw = (shield?14:-9) + inspect*(shield?-21:54);
            const roll = shield?5:bolt?1:long?-7:drum?-42:broad?-26:-14;
            const pivot = [...grip,1,...multiply(turn(pitch,0,roll),turn(0,yaw))];
            const center = shield ? point(pivot,0,0,-3.22) : grip;
            rig.hand = [...center,1,...pivot.slice(4)];
        }
        return rig;
    }

    // Assemble once per equipment change. A single texture, joint table and
    // vertex buffer keep the cost per displayed frame independent of layers.
    function assemble(gear, files, make = canvas) {
        const layers = [stand(make)];
        for (const [i,{model,texture}] of files.entries()) {
            const item = gear.items[i];
            const names = item.grip ? Array.from({length:model.parts},(_,i)=>i?'hinge'+i:'hand')
                : item.joints || ['diadem'];
            if (names.length!==model.parts) throw new Error('Неверные крепления • '+item.name);
            layers.push({model, texture, names});
        }
        const keys = [...new Set(layers.flatMap(layer => layer.names))];
        const texture = make();
        texture.width = Math.max(...layers.map(l => l.texture.width));
        texture.height = layers.reduce((n,l) => n + l.texture.height,0);
        const ctx = texture.getContext('2d');
        const vertices = new Float32Array(layers.reduce((n,l)=>n+l.model.vertices.length,0));
        const indices = new Uint32Array(layers.reduce((n,l)=>n+l.model.indices.length,0));
        const boxes = keys.map(()=>({lo:[Infinity,Infinity,Infinity],hi:[-Infinity,-Infinity,-Infinity]}));
        let offset = 0, index = 0, y = 0;
        for (const layer of layers) {
            const image = layer.texture;
            ctx.drawImage(image,0,y);
            const {vertices:v,indices:ix} = layer.model;
            for (let i=0; i<ix.length; i++) indices[index++] = ix[i]+offset/10;
            vertices.set(v,offset);
            const map = layer.names.map(id=>keys.indexOf(id));
            for (let i=offset; i<offset+v.length; i+=10) {
                vertices[i+3] *= image.width/texture.width;
                vertices[i+4] = (vertices[i+4]*image.height+y)/texture.height;
                const joint = map[vertices[i+8]];
                vertices[i+8] = joint;
                const {lo,hi} = boxes[joint];
                for (let j=0; j<3; j++) {
                    lo[j] = Math.min(lo[j],vertices[i+j]);
                    hi[j] = Math.max(hi[j],vertices[i+j]);
                }
            }
            offset += v.length;
            y += image.height;
        }
        const parts = keys.length;
        const clips = ['Стойка','Шаг','Осмотр'].map((title,mode) => {
            const length = [84,26,66][mode];
            const transforms = new Float32Array(length*parts*8);
            for (let i=0; i<length; i++) {
                const frame = pose(gear,mode,i*2*Math.PI/(length-1));
                // The first item clip carries the grip-relative rest pose
                // for each hinge. Rotate all of them with the same wrist.
                if (frame.hand) {
                    const weapon=files[gear.items.indexOf(gear.hand)].model;
                    const bind=weapon.clips[0].transforms;
                    for(let k=1;k<weapon.parts;k++) {
                        const [x,y,z,,...q]=bind.subarray(k*8,k*8+8);
                        frame['hinge'+k]=[...point(frame.hand,x,y-24,z),1,...multiply(frame.hand.slice(4),q)];
                    }
                }
                keys.forEach((name,k)=>transforms.set(frame[name],(i*parts+k)*8));
            }
            return {title,slot:0,lead:0,length,transforms};
        });
        return {model:{parts,boxes,vertices,indices,clips},texture};
    }
    globalThis.echoWardrobe = {assemble};
})();
