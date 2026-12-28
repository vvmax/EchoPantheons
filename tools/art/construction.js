/* Cuboids from Furnishing, layouts from Blueprint and Observatory. Blocks are
 * 16 units across. The camera looks north, +X east, +Z south. No game files,
 * third-party textures, network or WebGL are needed to build the mesh. */
(() => {
    'use strict';
    const corners = [[6,4,5,7],[3,1,0,2],[7,5,1,3],[2,0,4,6],[2,6,7,3],[4,0,1,5]];
    const normals = [[0,0,-1],[0,0,1],[1,0,0],[-1,0,0],[0,-1,0],[0,1,0]];
    const unit = [0,0,0,16,16,16];
    const substitutes = {
        solid:[['slate', ...unit]], water:[['water', ...unit]], oak_log:[['oak', ...unit]],
        anvil:[['iron',2,0,3,14,3,13],['black_iron',4,3,5,12,10,11],['iron',0,10,3,16,16,13]]
    };

    function placements(data, scene) {
        const {id,mode=0,layer='all'} = scene;
        const plan = data.plans[id];
        if (!plan) return [{x:0,y:0,z:0,key:id,mode}];
        if (layer==='all') return plan.cells;
        if (layer==='floor' && plan.hall) return plan.cells.filter(c=>c.y<=1 && Math.abs(c.x)<21 && Math.abs(c.z)<21);
        return plan.cells.filter(c=>c.y===Number(layer));
    }

    function build(data, scene) {
        const {id, layer='all'} = scene;
        const plan = data.plans[id];
        const hall = plan?.hall;
        const placed = placements(data,scene);
        const voxels = new Set();
        const key = (x,y,z) => x*16384 + z*128 + y;
        const tile = block => block==='rift_floor'||block==='rift_wall'||block==='solid'||block==='water'||block==='oak_log';
        for (const cell of placed) if (tile(cell.key)) voxels.add(key(cell.x,cell.y,cell.z));
        const faces = [], table = [], pick = [];
        const lo = [Infinity,Infinity,Infinity], hi = [-Infinity,-Infinity,-Infinity];
        function quad(mat, x,y,z,u,v,w, face, lit) {
            const rect=data.uv[mat], first=faces.length/10;
            if (!rect) throw new Error('Нет рисунка ' + mat);
            const normal=normals[face], points=corners[face];
            for (let n=0;n<4;n++) {
                const c=points[n], a=c&1 ? u : x, b=c&2 ? -v : -y, d=c&4 ? -w : -z;
                faces.push(a,b,d, rect[n<2?0:2], rect[n===0||n===3?1:3], ...normal, 0,lit);
                lo[0]=Math.min(lo[0],a);lo[1]=Math.min(lo[1],b);lo[2]=Math.min(lo[2],d);
                hi[0]=Math.max(hi[0],a);hi[1]=Math.max(hi[1],b);hi[2]=Math.max(hi[2],d);
            }
            table.push(first,first+1,first+2,first,first+2,first+3);
        }
        // Give the grid a dark bed. Each interval is one block, never
        // part of the list of required materials. An isolated level has no
        // floor above or below the selected cells.
        if (plan && !hall) {
            const r=plan.radius, full=layer==='all';
            const bottom=full?0:16*Number(layer);
            const cut = new Set(placed.filter(c=>c.y<0).map(c=>key(c.x,0,c.z)));
            const border=r*16+8;
            quad('blackstone',-border,bottom-.5,-border,border,bottom-.5,border,4,0);
            for (let x=-r;x<=r;x++) for (let z=-r;z<=r;z++) {
                if (cut.has(key(x,0,z))) continue;
                const m=x===0||z===0?'axis':Math.abs(x)===r||Math.abs(z)===r?'rim':'grid';
                quad(m,x*16-7.7,bottom-.25,z*16-7.7,x*16+7.7,bottom-.25,z*16+7.7,4,0);
            }
            quad('north',-9,bottom,-border-16,9,bottom,-border,4,1);
        }
        for (const cell of placed) {
            const {key:block,mode,x,y,z}=cell;
            const shapes = data.shapes[block];
            const parts = shapes ? shapes[mode%shapes.length] : substitutes[block];
            if (!parts) throw new Error('Нет модели ' + block);
            const tileBlock = tile(block);
            for (const [material,a,b,c,d,e,f,mask=63] of parts) {
                const x0=x*16+a-8, y0=y*16+b, z0=z*16+c-8, x1=x*16+d-8, y1=y*16+e, z1=z*16+f-8;
                if (plan) pick.push({cell,lo:[x0,-y1,-z1],hi:[x1,-y0,-z0]});
                for (let face=0;face<6;face++) {
                    if (!(mask & (1<<face))) continue;
                    if (tileBlock) {
                        const [i,j,k]=normals[face];
                        if (voxels.has(key(x+i,y-j,z-k))) continue;
                    }
                    quad(material,x0,y0,z0,x1,y1,z1,face,0);
                }
            }
        }
        if (!table.length) throw new Error('В выбранном слое нет блоков');
        const transforms=new Float32Array([0,0,0,1,0,0,0,1]);
        const clips=[{title:'Постройка',slot:0,lead:0,length:1,transforms}];
        return {parts:1,boxes:[{lo,hi}],clips,pick,
                vertices:new Float32Array(faces),indices:new Uint32Array(table)};
    }

    // Orthographic picking against the exact cuboids, including narrow
    // banners and the openings between the uprights. Nearest surface wins.
    function pick(model, projection, x, y) {
        const {matrix:m,center,scale}=projection;
        const start=center.map((a,i)=>a+(m[3*i]*x+m[3*i+1]*y)/scale);
        let closest=Infinity, hit=null;
        for (const part of model.pick) {
            let enter=-Infinity, exit=Infinity;
            for (let i=0;i<3;i++) {
                const dir=m[3*i+2], a=part.lo[i]-start[i], b=part.hi[i]-start[i];
                if (Math.abs(dir)<1e-8) {
                    if (a>0 || b<0) {enter=Infinity;break;}
                } else {
                    enter=Math.max(enter,(dir<0?b:a)/dir);
                    exit=Math.min(exit,(dir<0?a:b)/dir);
                    if (enter>exit) break;
                }
            }
            if (enter<=exit&&enter<closest) {closest=enter;hit=part.cell;}
        }
        return hit;
    }
    globalThis.echoConstruction={build,pick,placements};
})();
