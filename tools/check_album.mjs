/* Run after preview.py --folios. Node >=18, no dependencies or browser. */
import assert from 'node:assert/strict';
import {readFileSync, existsSync} from 'node:fs';
import {gunzipSync} from 'node:zlib';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';

const root = resolve(process.argv[2] || 'build/art');
const file = name => resolve(root,name);
const text = name => readFileSync(file(name),'utf8');
function payload(name, prefix, suffix) {
    const source = text(name).trimEnd();
    assert(source.startsWith(prefix) && source.endsWith(suffix), name);
    return JSON.parse(source.slice(prefix.length,-suffix.length));
}
const html = text('index.html');
for (const match of html.matchAll(/<script src="([^"]+)"/g)) assert(existsSync(file(match[1])),match[1]);
const {all,construction} = payload('catalog.js','window.echoCatalog=',';');
const index = new Map(all.map(item=>[item.id,item]));
assert.equal(index.size,308);
assert.equal(all.length,index.size);
assert.equal(all.filter(i=>i.cat==='mob').length,73);
assert.equal(all.filter(i=>i.model).length,156);
assert.equal(all.filter(i=>i.plan).length,41);
assert.equal(all.filter(i=>i.form).length,33);
for (const item of all) {
    assert(existsSync(file(item.icon)),item.icon);
    if (item.cat==='mob') {
        assert(existsSync(file(item.stem+'.png')),item.id);
        assert(existsSync(file(item.stem+'-motion.png')),item.id);
    }
    for (const list of [item.uses,item.rewards,item.sources,item.sites]) {
        for (const id of list || []) assert(index.has(id),item.id+' / '+id);
    }
}
// Only import our local code modules. Treat the generated catalog and
// binary models as data, and exercise the same decoders used by the browser.
await import(pathToFileURL(file('pose.js')));
await import(pathToFileURL(file('arena.js')));
await import(pathToFileURL(file('wardrobe.js')));
await import(pathToFileURL(file('construction.js')));
const {decode,sample,bounds,paintFloor} = globalThis.echoFrames;
const {assemble} = globalThis.echoWardrobe;
const assets = new Map();
let takes=0, frames=0, faces=0;
function checkGeometry(model) {
    const {parts,vertices,indices,boxes} = model;
    assert.equal(parts,boxes.length);
    assert.equal(vertices.length%40,0);
    assert.equal(indices.length*40,vertices.length*6);
    assert(indices.every(i=>i<vertices.length/10));
    assert(vertices.every(Number.isFinite));
    for (let i=0; i<vertices.length; i+=10) {
        for (let j=i+3;j<=i+4;j++) assert(vertices[j]>=0 && vertices[j]<=1);
        assert(Number.isInteger(vertices[i+8])&&vertices[i+8]>=0&&vertices[i+8]<parts);
    }
}
const {contact,inspect,screen,danger}=globalThis.echoArena;
const recorded=new Set();
let actionFrames=0, actionSamples=0;
function checkArena(key,clip) {
    const {arena,lead,length,slot}=clip;
    if (!arena) {
        assert.equal(lead,0);
        return;
    }
    const id=[key,slot,arena.phase,arena.variant].join('/');
    assert(!recorded.has(id),id);
    recorded.add(id);
    assert(arena.frames.length>lead && arena.frames.length<=length,id);
    const test=inspect(clip,0,arena.target), map=screen(arena);
    if (key==='thor' && slot===1 && arena.phase===1) {
        assert.deepEqual(test.contacts,[lead+4,lead+29],id);
        assert.deepEqual(inspect(clip,.86,6).contacts,[]);
    }
    for (const [t,f] of arena.frames.entries()) {
        actionFrames++;
        assert(Number.isFinite(f.x+f.y+f.z+f.yaw),id);
        assert(map.x(f.x)>0 && map.x(f.x)<1 && map.z(f.z)>0 && map.z(f.z)<1,id);
        const [x,z]=map.world(map.x(f.x),map.z(f.z));
        assert(Math.abs(f.x-x)+Math.abs(f.z-z)<1e-10,id);
        paintFloor(f,(type,ink,p)=>{
            assert(type<3 && ink<=8 && p.every(Number.isFinite),id);
        });
        for (const s of f.hit) assert(s.p.every(Number.isFinite),id);
        for (const s of f.hit) assert(s.type<2 && [0,1,4,7].includes(s.ink) && t>=lead,id);
        assert.equal(test.marks[t],f.reference[0],id+' @ '+t+' target');
        assert.equal(contact(f,0,0),f.reference[1],id+' @ '+t+' origin');
        for (let i=1;i<=16;i++) {
            const x=((t*89+i*53)%401-200)/13, z=((t*179+i*67)%401-200)/13;
            assert.equal(contact(f,x,z),f.reference[i+1],id+' @ '+t+' / '+x+', '+z);
        }
        actionSamples+=18;
    }
    for (const t of test.contacts) assert(t>=lead && danger(test.marks[t]) && !danger(test.marks[t-1]),id);
    for (let t=arena.frames.length;t<length;t++) assert.equal(test.marks[t],9,id);
}
function checkClip(model,clip) {
    const wide=bounds(model,clip);
    if (clip.arena) {
        const near=clip.focus;
        assert(near && near.every(Number.isFinite));
        for (let d=0;d<3;d++) {
            assert(near[d]<near[d+3],clip.title);
            assert(wide[d] <= near[d]+.08 && wide[d+3] >= near[d+3]-.08,clip.title);
        }
    }
    const rows = new Float32Array(8*model.parts);
    for (let i=0; i<clip.length; i++) {
        sample(model,clip,Math.min(i+.5,clip.length-1),rows);
        for (let j=0; j<rows.length; j+=8) {
            if (!rows[j+3]) continue;
            const len=rows[j+4]**2+rows[j+5]**2+rows[j+6]**2+rows[j+7]**2;
            assert(Math.abs(len-1)<.0002,clip.title);
        }
    }
}
const entrances=new Set();
let gestures=0,gestureFrames=0;
for (const item of all.filter(i=>i.model&&!i.form)) {
    const [key,source,image] = payload('models/'+item.id+'.js','window.echoPose(...',');');
    assert.equal(key,item.id);
    const png = Buffer.from(image,'base64');
    assert.equal(png.readUInt32BE(),0x89504e47);
    const texture = {width:png.readUInt32BE(16),height:png.readUInt32BE(20)};
    const binary = gunzipSync(Buffer.from(source,'base64'));
    const model = decode(binary.buffer.slice(binary.byteOffset,binary.byteOffset+binary.byteLength));
    checkGeometry(model);
    if(item.grip){
        for(const clip of model.clips.slice(1)){
            assert(clip.length>12&&!clip.arena);
            const first=clip.transforms.subarray(0,model.parts*8);
            const last=clip.transforms.subarray(-model.parts*8);
            assert.deepEqual(first,last,key+' grip drift');
            assert(clip.transforms.some((v,i)=>Math.abs(v-first[i%first.length])>.02),key+' immobile');
            gestures++;gestureFrames+=clip.length;
        }
    }
    for (const clip of model.clips) {
        if (clip.title==='Выход к алтарю') {
            assert.equal(clip.length,81,key);
            assert.equal(item.cat,'mob',key);
            assert(!entrances.has(key),key);
            entrances.add(key);
        }
        checkClip(model,clip);
        checkArena(key,clip);
        takes++; frames+=clip.length;
    }
    faces+=model.vertices.length/40;
    if (item.cat!=='mob') assets.set(key,{model,texture});
}
assert.equal(entrances.size,41);
assert.equal(gestures,22);
console.log('Weapon studies',gestures,'frames',gestureFrames);
assert.equal(recorded.size,525);
assert.equal(actionFrames,35463);
console.log('Replays',recorded.size,'frames',actionFrames,'contact samples',actionSamples);
console.log('Models',123,'quads',faces,'clips',takes,'frames',frames);

function planCheck(data,assert,checkGeometry) {
    const {placements,build,pick}=globalThis.echoConstruction;
    const overhead={matrix:[1,0,0,0,0,1,0,-1,0],center:[0,0,0],scale:1};
    let blocks=0, variants=0, surfaces=0, layouts=0, points=0, layers=0, hall=0;
    for (const [id,states] of Object.entries(data.shapes)) {
        blocks++;
        for (let mode=0;mode<states.length;mode++) {
            variants++;
            const model=build(data,{id,mode});
            checkGeometry(model);
            surfaces+=model.indices.length/6;
        }
    }
    for (const [id,plan] of Object.entries(data.plans)) {
        if (!plan.hall) layouts++;
        const positions=new Set();
        for (const {x,y,z} of plan.cells) {
            assert(Math.max(Math.abs(x),Math.abs(z))<=plan.radius,id);
            const key=[x,y,z].join(',');
            assert(!positions.has(key),id+' / '+key);
            positions.add(key);
        }
        checkGeometry(build(data,{id}));
        if (plan.hall) {
            const floor=build(data,{id,layer:'floor'});
            checkGeometry(floor);
            for (const [x,z,key] of [[0,0,'rift_heart'],[0,19,'rift_gate'],[3,18,'return_cache']])
                assert.equal(pick(floor,overhead,16*x,16*z)?.key,key);
        }
        const heights=new Set(plan.cells.map(c=>c.y));
        for (const y of heights) {
            layers++;
            const scene={id,layer:String(y)}, rows=placements(data,scene);
            const model=build(data,scene);
            checkGeometry(model);
            const probe=new Map(model.pick.map(p=>[p.cell,p]));
            assert.equal(probe.size,rows.length);
            for (const cell of rows) {
                const {lo,hi}=probe.get(cell);
                assert.equal(cell.y,y);
                // Probe inside an actual part. An arch is allowed to be hollow.
                const target=pick(model,overhead,(lo[0]+hi[0])/2,-(lo[2]+hi[2])/2);
                assert(target===cell,id+' / '+cell.x+' '+y+' '+cell.z);
                if (plan.hall) hall++; else points++;
            }
        }
    }
    assert.equal(blocks,33);
    assert.equal(variants,115);
    assert.equal(surfaces,7988);
    assert.equal(layouts,41);
    assert.equal(points,1193);
    assert.equal(hall,5014);
    return {blocks,variants,surfaces,layouts,points,hall,layers};
}

const atlas=Buffer.from(construction.atlas,'base64');
assert.equal(atlas.readUInt32BE(),0x89504e47);
assert.equal(atlas.readUInt32BE(16),384);
assert.equal(atlas.readUInt32BE(20),384);
for (const item of all.filter(i=>i.form)) {
    assert.equal(item.states.length,construction.shapes[item.id].length,item.id);
}
const tested=planCheck(construction,assert,checkGeometry);
assert.equal(tested.layers,107);
let prices=0;
for (const item of all.filter(i=>i.plan)) {
    const plan=construction.plans[item.id];
    assert(plan.notes.length && plan.choices.length,item.id);
    for (const list of plan.choices) {
        prices++;
        const stock=new Map(list.materials);
        function take(key,n) {
            assert(stock.get(key)>=n,item.id+' needs '+key);
            stock.set(key,stock.get(key)-n);
        }
        for (const [key,indexed,batches] of list.crafts) {
            const [count,,slots]=index.get(key).recipes[indexed];
            for (const slot of slots) if (slot!=='.') take(slot,batches);
            stock.set(key,(stock.get(key)||0)+count*batches);
        }
        for (const section of ['build','terrain','equipment','attune','offering','spare']) {
            for (const [key,n] of list[section] || []) take(key,n);
        }
        assert([...stock.values()].every(n=>n===0),item.id+' unaccounted items');
    }
}
assert.equal(prices,42);
console.log('Plans',tested,'offerings',prices);

function standIn() {
    // All pixel drawing is skipped. Assembly still uses the real atlas sizes.
    return {getContext:()=>({fillRect(){},drawImage(){}})};
}
function clearance(gear,model,weapon) {
    const hand = (model.parts-weapon.parts-(gear.items.at(-1).cat==='honor'?1:0))*8;
    const rows = new Float32Array(8*model.parts);
    const v = weapon.vertices;
    for (const clip of model.clips) for (let tick=0;tick<clip.length;tick++) {
        sample(model,clip,tick,rows);
        for(let part=0;part<weapon.parts;part++){
            const start=hand+8*part;
            const [tx,ty,tz,scale,x,y,z,w] = rows.subarray(start,start+8);
            assert.equal(scale,1);
            const xx=1-2*(y*y+z*z), xy=2*(x*y-z*w), xz=2*(x*z+y*w);
            const yx=2*(x*y+z*w), yy=1-2*(x*x+z*z), yz=2*(y*z-x*w);
            const zx=2*(x*z-y*w), zy=2*(y*z+x*w), zz=1-2*(x*x+y*y);
            for (let i=0;i<v.length;i+=10) {
                if(v[i+8]!==part)continue;
                const X=Math.abs(tx+xx*v[i]+xy*v[i+1]+xz*v[i+2]);
                const Y=ty+yx*v[i]+yy*v[i+1]+yz*v[i+2];
                const Z=Math.abs(tz+zx*v[i]+zy*v[i+1]+zz*v[i+2]);
                // Conservative volumes around the body. Hands and their grips
                // are intentionally in contact. Plumes still need visual review.
                const head=Y<0&&Y>-11&&X<5.25&&Z<5.4;
                const torso=Y>=-.5&&Y<12&&X<4.8&&Z<3.45;
                const legs=Y>=10&&Y<24&&X<6&&Z<4.5+Math.max(0,Y-11)*.45;
                if (head||torso||legs||Y>24.5)
                    throw new Error([gear.hand.id,clip.title,part,tick,X,Y,Z].join(' '));
            }
        }
    }
}

const hands = all.filter(item=>item.grip);
assert.equal(hands.length,29);
let suits=0, poses=0;
for (let part=0;part<5;part++) {
    const pieces = all.filter(item=>item.joints&&item.part===part);
    assert.equal(pieces.length,4);
    const helm = pieces.find(item=>item.cat==='helmet');
    for (const hand of [null,...hands]) for (const crown of [false,true]) {
        const items=pieces.slice();
        if (hand) items.push(hand);
        if (crown) items.push(index.get('heavens'));
        const gear = {items,hand,lift:helm.lift};
        const {model,texture} = assemble(gear,items.map(i=>assets.get(i.id)),standIn);
        assert(Math.max(texture.width,texture.height)<=2048);
        checkGeometry(model);
        for (const clip of model.clips) {
            checkClip(model,clip);
            poses += clip.length;
        }
        // The arm uses the same bind pose for all five equally sized suits.
        if (hand && part===0 && !crown) clearance(gear,model,assets.get(hand.id).model);
        suits++;
    }
}
assert.equal(suits,300);
console.log('Wardrobe',suits,'combinations',poses,'poses');
