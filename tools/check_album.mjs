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
const {all} = payload('catalog.js','window.echoCatalog=',';');
const index = new Map(all.map(item=>[item.id,item]));
assert.equal(index.size,279);
assert.equal(all.length,index.size);
assert.equal(all.filter(i=>i.cat==='mob').length,73);
assert.equal(all.filter(i=>i.model).length,123);
for (const item of all) {
    assert(existsSync(file(item.icon)),item.icon);
    if (item.cat==='mob') {
        assert(existsSync(file(item.stem+'.png')),item.id);
        assert(existsSync(file(item.stem+'-motion.png')),item.id);
    }
    for (const list of [item.uses,item.rewards,item.sources]) {
        for (const id of list || []) assert(index.has(id),item.id+' / '+id);
    }
}
// Only import our two local code modules. Treat the generated catalog and
// binary models as data, and exercise the same decoders used by the browser.
await import(pathToFileURL(file('pose.js')));
await import(pathToFileURL(file('wardrobe.js')));
const {decode,sample,bounds} = globalThis.echoFrames;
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
function checkClip(model,clip) {
    bounds(model,clip);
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
for (const item of all.filter(i=>i.model)) {
    const [key,source,image] = payload('models/'+item.id+'.js','window.echoPose(...',');');
    assert.equal(key,item.id);
    const png = Buffer.from(image,'base64');
    assert.equal(png.readUInt32BE(),0x89504e47);
    const texture = {width:png.readUInt32BE(16),height:png.readUInt32BE(20)};
    const binary = gunzipSync(Buffer.from(source,'base64'));
    const model = decode(binary.buffer.slice(binary.byteOffset,binary.byteOffset+binary.byteLength));
    checkGeometry(model);
    for (const clip of model.clips) {
        checkClip(model,clip);
        takes++; frames+=clip.length;
    }
    faces+=model.vertices.length/40;
    if (item.cat!=='mob') assets.set(key,{model,texture});
}
console.log('Models',123,'quads',faces,'clips',takes,'frames',frames);

function standIn() {
    // All pixel drawing is skipped. Assembly still uses the real atlas sizes.
    return {getContext:()=>({fillRect(){},drawImage(){}})};
}
function clearance(gear,model,weapon) {
    const hand = (model.parts-1-(gear.items.at(-1).cat==='honor'?1:0))*8;
    const rows = new Float32Array(8*model.parts);
    const v = weapon.vertices;
    for (const clip of model.clips) for (let tick=0;tick<clip.length;tick++) {
        sample(model,clip,tick,rows);
        const [tx,ty,tz,scale,x,y,z,w] = rows.subarray(hand,hand+8);
        assert.equal(scale,1);
        const xx=1-2*(y*y+z*z), xy=2*(x*y-z*w), xz=2*(x*z+y*w);
        const yx=2*(x*y+z*w), yy=1-2*(x*x+z*z), yz=2*(y*z-x*w);
        const zx=2*(x*z-y*w), zy=2*(y*z+x*w), zz=1-2*(x*x+y*y);
        for (let i=0;i<v.length;i+=10) {
            const X=Math.abs(tx+xx*v[i]+xy*v[i+1]+xz*v[i+2]);
            const Y=ty+yx*v[i]+yy*v[i+1]+yz*v[i+2];
            const Z=Math.abs(tz+zx*v[i]+zy*v[i+1]+zz*v[i+2]);
            // Conservative volumes around the body. Hands and their grips
            // are intentionally in contact. Plumes still need visual review.
            const head=Y<0&&Y>-11&&X<5.25&&Z<5.4;
            const torso=Y>=-.5&&Y<12&&X<4.8&&Z<3.45;
            const legs=Y>=10&&Y<24&&X<6&&Z<4.5+Math.max(0,Y-11)*.45;
            if (head||torso||legs||Y>24.5)
                throw new Error([gear.hand.id,clip.title,tick,X,Y,Z].join(' '));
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
