/* Replay the two streams produced by the real combat clock. Coordinates
 * on the floor are in blocks. Collision data remains in the caster's own
 * reference frame so rotated inclusive edges do not move after export. */
(() => {
    'use strict';
    const HIT=0, SAFE=1, PATH=2, GUIDE=3, HEAL=4, OBJECT=5, SHIELD=6, IMPACT=7, NEXT=8, VOID=9;
    const danger = k => k===HIT || k===IMPACT;
    const safe = k => k===SAFE || k===HEAL;

    function contact(frame,x,z) {
        if (!frame) return VOID;
        const u=(x-frame.cx)*frame.dx+(z-frame.cz)*frame.dz;
        const v=(z-frame.cz)*frame.dx-(x-frame.cx)*frame.dz;
        let result=VOID;
        for (const {type,p,ink} of frame.hit) {
            const du=u-p[0], dv=v-p[1];
            if (type===0) {
                const dx=p[2]-p[0], dz=p[3]-p[1], dot=dx*du+dz*dv, length=dx*dx+dz*dz;
                if (dot<0 || dot>length || length<1e-8) continue;
                const cross=dv*dx-du*dz;
                if (cross*cross > p[4]*p[4]*length) continue;
            } else {
                const d=du*du+dv*dv;
                if (d>p[3]*p[3] || d<p[2]*p[2]) continue;
                if (p[5]<Math.PI-1e-8 && du*Math.cos(p[4])+dv*Math.sin(p[4])<Math.sqrt(d)*Math.cos(p[5])) continue;
            }
            if (safe(ink)) return ink;
            if (result===VOID) result=ink;
        }
        return result;
    }

    function inspect(clip,x,z) {
        const {arena}=clip, marks=new Uint8Array(clip.length);
        marks.fill(VOID);
        const contacts=[];
        for (const [i,f] of arena.frames.entries()) {
            const kind=marks[i]=contact(f,x,z);
            if (danger(kind) && !danger(marks[i-1])) contacts.push(i);
        }
        return {marks,contacts};
    }

    function clamp(v,a,b){return Math.min(b,Math.max(a,v));}
    function screen(arena) {
        const scale=1/arena.side, x0=.5-arena.x*scale, z0=.5-arena.z*scale;
        return {
            x: x=>x0+x*scale, z: z=>z0+z*scale, scale,
            world: (x,y)=>[(clamp(x,0,1)-x0)/scale,(clamp(y,0,1)-z0)/scale]
        };
    }


    const tau=Math.PI*2;
    const edge=['#ff7770','#70f4c2','#668ba5','#91afcc','#70f4c2','#ffda7a','#82edff','#ff7770','#f0c684'];
    const fill=['#b23746a8','#126557dd','#33516a48','#36556b66','#106c59cc','#9a633088','#276f8f90','#ce404aaa','#ac884533'];

    // The local projection stays fixed across a take. The danger at the
    // cursor comes from contact(), never a colour picked from a pixel.
    function chart(canvas) {
        const g=canvas.getContext('2d',{alpha:false});
        const ground=document.createElement('canvas'), bg=ground.getContext('2d',{alpha:false});
        let size, scale, project, arena, stripes;
        const X=x=>project.x(x)*size, Z=z=>project.z(z)*size;
        function layout(record,n) {
            arena=record;
            size=n;
            project=screen(arena);scale=project.scale*size;
            ground.width=ground.height=size;
            bg.fillStyle='#132232';bg.fillRect(0,0,n,n);
            const [x0,z0]=project.world(0,0), [x1,z1]=project.world(1,1);
            for (let x=Math.floor(x0);x<x1;x++) {
                for (let z=Math.floor(z0);z<z1;z++) if ((x+z)&1) {
                    bg.fillStyle='#162838';bg.fillRect(X(x),Z(z),scale,scale);
                }
            }
            function grid(a,start,end,axis) {
                for (let i=Math.ceil(start);i<end;i++) {
                    bg.fillStyle=i===0?'#455b6d':'#283c4d';
                    const p=Math.floor(a(i)),l=i===0?2:1;
                    if(axis)bg.fillRect(p,0,l,n);else bg.fillRect(0,p,n,l);
                }
            }
            grid(X,x0,x1,true);grid(Z,z0,z1,false);
            const swatch=document.createElement('canvas');
            const side=swatch.width=swatch.height=Math.max(6,Math.round(n/42));
            const ctx=swatch.getContext('2d');
            ctx.fillStyle='#864e32a6';
            ctx.fillRect(0,0,side,side);
            ctx.strokeStyle='#ffae6080';ctx.lineWidth=side*.19;
            ctx.beginPath();
            for (const x of [-side,0,side]) {
                ctx.moveTo(x,side);ctx.lineTo(x+side,0);
            }
            ctx.stroke();
            stripes=g.createPattern(swatch,'repeat');
        }
        function shape(type,ink,p,early) {
            const x=X(p[0]), z=Z(p[1]);
            const warn=early&&danger(ink);
            const weight=Math.max(1.25,size*.004);
            g.lineWidth=weight;
            g.strokeStyle=warn?'#ffae65':edge[ink];
            g.fillStyle=warn?stripes:fill[ink];
            g.setLineDash(ink===NEXT || ink===PATH ? [weight*3,weight*2] : []);
            g.beginPath();
            if(type===0) {
                const b=X(p[2]),d=Z(p[3]);
                const len=Math.hypot(b-x,d-z);
                if(len<.01)return;
                const m=(d-z)*p[4]*scale/len,n=(b-x)*p[4]*scale/len;
                g.moveTo(x-m,z+n);g.lineTo(b-m,d+n);g.lineTo(b+m,d-n);g.lineTo(x+m,z-n);
            }else if(type===1) {
                const r=p[2]*scale,R=p[3]*scale,a=p[4]-p[5],b=p[4]+p[5];
                if(R<=0||r<0)return;
                if(p[5]>=Math.PI-1e-8){
                    g.arc(x,z,R,0,tau);
                    if(r>0){g.moveTo(x+r,z);g.arc(x,z,r,0,-tau,true);}
                }else{
                    g.arc(x,z,R,a,b);
                    if(r>0)g.arc(x,z,r,b,a,true);else g.lineTo(x,z);
                }
            }else{
                const r=p[2]*scale,c=Math.cos(p[3]),s=Math.sin(p[3]);
                const a=x+r*c,b=z+r*s,h=Math.min(size*.026,r*.4);
                g.moveTo(x,z);g.lineTo(a,b);g.lineTo(a-c*h+s*h*.62,b-s*h-c*h*.62);
                g.moveTo(a,b);g.lineTo(a-c*h-s*h*.62,b-s*h+c*h*.62);g.stroke();
                return;
            }
            g.closePath();
            if(type!==1||p[3]*scale>weight*1.1)g.fill('evenodd');
            g.stroke();
        }
        function pins(body,target,x,z,warm){
            g.setLineDash([]);
            const unit=Math.max(size/400,.75);
            function ring(u,v,r,c,w){
                g.lineWidth=w*unit;g.strokeStyle=c;
                g.beginPath();g.arc(u,v,r*unit,0,tau);g.stroke();
            }
            if(Math.hypot(x,z-target)>.025){
                g.setLineDash([3*unit,3*unit]);
                ring(X(0),Z(target),8,'#daefe4',1.8);
                g.setLineDash([]);
            }
            g.save();
            g.translate(X(body.x),Z(body.z));g.rotate(body.yaw);g.scale(unit,unit);
            g.strokeStyle='#142231';g.lineWidth=6;
            g.beginPath();g.moveTo(0,-10);g.lineTo(10,0);g.lineTo(0,10);g.lineTo(-10,0);g.closePath();g.stroke();
            g.lineWidth=2;g.fillStyle='#394664';g.fill();g.strokeStyle='#fff4d5';g.stroke();
            g.fillStyle='#ffe283';g.beginPath();g.moveTo(0,14);g.lineTo(-4,6);g.lineTo(4,6);g.fill();
            g.fillRect(-2,-2,4,4);
            g.restore();
            const mx=X(x),my=Z(z),color=warm?'#fff09f':'#fcfffc';
            ring(mx,my,8,'#111a25',5);ring(mx,my,8,color,2);
            for(const a of [0,Math.PI/2,Math.PI,3*Math.PI/2]){
                const u=Math.cos(a)*unit,v=Math.sin(a)*unit;
                g.beginPath();g.moveTo(mx+u*5,my+v*5);g.lineTo(mx+u*14,my+v*14);
                g.strokeStyle='#111a25';g.lineWidth=5*unit;g.stroke();
                g.strokeStyle=color;g.lineWidth=2*unit;g.stroke();
            }
            const top=14*unit;
            g.font='600 '+Math.round(top)+'px system-ui';g.fillStyle='#b9ccdc';g.textAlign='center';
            g.fillText('С',top,top*1.34);
        }
        return (clip,t,x,z,hot,n)=>{
            if(size!==n || arena!==clip.arena)layout(clip.arena,n);
            g.drawImage(ground,0,0);
            const body=arena.frames[Math.min(t,arena.frames.length-1)];
            if(t<arena.frames.length)globalThis.echoFrames.paintFloor(body,shape,t<clip.lead);
            pins(body,arena.target,x,z,hot);
        };
    }
    const $=id=>document.getElementById(id);
    const fmt=n=>n.toLocaleString('ru',{maximumFractionDigits:2});
    const number=(s,otherwise)=>s!==undefined&&s!==''&&Number.isFinite(Number(s))?Number(s):otherwise;
    function options(select,items,chosen) {
        select.replaceChildren(...items.map(([v,title])=>new Option(title,v)));
        select.value=String(chosen);
    }
    function controls(bind) {
        const {select,seek,toggle,redraw,replace,tick}=bind;
        const canvas=$('floor'), field=$('field'), map=chart(canvas);
        const move=$('move'),phase=$('phase'),pattern=$('pattern');
        const result=$('contact'),pin=$('point'),risk=$('risk');
        const parts=['lineup','field','result','key','exposure'];
        let clips,current,arena,project,probe,grab=null;
        let x,z,previous=-1,n=0;
        function resize() {
            if(!arena)return;
            const size=Math.floor(Math.min(field.clientWidth,field.clientHeight));
            if(!size)return;
            n=Math.max(1,Math.round(size*Math.min(2,devicePixelRatio||1)));
            canvas.style.width=canvas.style.height=size+'px';
            if(canvas.width!==n||canvas.height!==n){
                canvas.width=canvas.height=n;previous=-1;redraw();
            }
        }
        const observer=new ResizeObserver(resize);
        function track() {
            const bar=$('exposure'), end=current.length-1, steps=probe.marks;
            bar.replaceChildren();
            for(let i=0;i<end;){
                const k=steps[i];
                let j=i+1;
                while(j<steps.length && steps[j]===k)j++;
                if(danger(k)||safe(k)){
                    const interval=document.createElement('i');
                    interval.className=danger(k)?'danger':'safe';
                    interval.style.left=i*100/end+'%';
                    interval.style.width=(j-i)*100/end+'%';
                    bar.append(interval);
                }
                i=j;
            }
        }
        function point(u,v) {
            [x,z]=project.world(project.x(u),project.z(v));
            // Do not perturb inclusive positions when restoring the aimed
            // point or using the keyboard to move by an exact half block.
            if(project.x(u)>=0&&project.x(u)<=1)x=u;
            if(project.z(v)>=0&&project.z(v)<=1)z=v;
            probe=inspect(current,x,z);
            pin.textContent='X '+fmt(x)+'  ·  Z '+fmt(z);
            risk.disabled=probe.contacts.length===0;
            risk.title=risk.disabled?'В этой точке нет попаданий':'К следующей угрозе';
            previous=-1;
            track();redraw();
        }
        function position(event) {
            const box=canvas.getBoundingClientRect();
            const p=project.world((event.clientX-box.left)/box.width,(event.clientY-box.top)/box.height);
            point(Math.round(p[0]*100)/100,Math.round(p[1]*100)/100);
        }
        function draw(frame) {
            if(frame===previous||!arena||!n)return;
            const k=probe.marks[frame];
            map(current,frame,x,z,danger(k),n);
            const early=frame<current.lead;
            const tail=frame>=arena.frames.length;
            result.className=early?'warning':danger(k)?'danger':safe(k)?'safe':'';
            result.textContent=early?'Замах':tail?'Возврат':danger(k)?'В зоне удара':
                k===HEAL?'Лечение':k===SAFE?'Защита':'Вне зоны';
            const a=frame*current.transforms.length/current.length;
            let visible=false;
            for(let i=a+3;i<a+current.transforms.length/current.length;i+=8){
                if(current.transforms[i]){visible=true;break;}
            }
            $('veil').hidden=visible;
            previous=frame;
        }
        function choose(list,phaseNo,variation,params) {
            current=list.find(c=>c.arena.phase===phaseNo && c.arena.variant===variation) ||
                list.find(c=>c.arena.phase===phaseNo) || list[0];
            arena=current.arena;
            project=screen(arena);
            const group=clips.filter(c=>c.slot===current.slot);
            const phases=[...new Set(group.map(c=>c.arena.phase))];
            const variants=group.filter(c=>c.arena.phase===arena.phase);
            const name=c=>c.title.split(' · ').slice(0,c.slot>100?2:1).join(' · ');
            const titles=new Map();
            for(const c of clips)if(!titles.has(c.slot)||c.arena.phase===arena.phase)titles.set(c.slot,name(c));
            options(move,[...titles.entries()],current.slot);
            options(phase,phases.map(n=>[n,'Фаза '+n]),arena.phase);
            options(pattern,variants.map(({arena:r})=>[r.variant,r.label||'Основной']),arena.variant);
            phase.hidden=phases.length<=1 && arena.phase===1;
            phase.disabled=phases.length===1;
            pattern.hidden=variants.length<2;
            $('order').textContent=arena.order.replaceAll(' > ',' → ');
            previous=-1;
            const t=number(params?.[3],-1);
            const restore=Number.isInteger(t)&&t>=0&&t<current.length;
            select(current,!restore);
            if(restore)seek(t);
            const u=number(params?.[4],0),v=number(params?.[5],arena.target);
            point(Math.abs(u)<100?u:0,Math.abs(v)<100?v:arena.target);
            resize();
            if(!params)replace();
        }
        function open(all,params){
            clips=all.filter(c=>c.arena);
            if(!clips.length)throw new Error('В этой карточке нет боевых приёмов');
            for(const id of parts)$(id).hidden=false;
            $('space').classList.add('tactics');
            observer.observe(field);
            const group=clips.filter(c=>c.slot===number(params[0],0));
            choose(group.length?group:clips,number(params[1],1),number(params[2],0),params);
        }
        move.onchange=()=>choose(clips.filter(c=>c.slot===+move.value),arena.phase,0);
        phase.onchange=()=>choose(clips.filter(c=>c.slot===current.slot),+phase.value,arena.variant);
        pattern.onchange=()=>choose(clips.filter(c=>c.slot===current.slot),arena.phase,+pattern.value);
        const enlarge=$('enlarge');
        function focusModel(on) {
            $('space').classList.toggle('large',on);
            enlarge.setAttribute('aria-pressed',String(on));
            enlarge.setAttribute('aria-label',on?'Увеличить схему':'Увеличить модель');
        }
        enlarge.onclick=()=>focusModel(!$('space').classList.contains('large'));
        risk.onclick=()=>{
            const ticks=probe.contacts,time=tick();
            if(ticks.length)seek(ticks.find(t=>t>time)??ticks[0]);
        };
        $('target').onclick=()=>{point(0,arena.target);replace();};
        canvas.onpointerdown=e=>{
            if(e.button!==0||grab!==null||!arena)return;
            canvas.setPointerCapture(grab=e.pointerId);
            position(e);
        };
        canvas.onpointermove=e=>{if(e.pointerId===grab)position(e);};
        canvas.onlostpointercapture=()=>{grab=null;replace();};
        canvas.onkeydown=e=>{
            const step=e.shiftKey ? .1 : .5;
            switch(e.key){
                case 'ArrowUp':point(x,z-step);break;
                case 'ArrowDown':point(x,z+step);break;
                case 'ArrowLeft':point(x-step,z);break;
                case 'ArrowRight':point(x+step,z);break;
                case 'Home':point(0,arena.target);break;
                case ' ':toggle();break;
                default:return;
            }
            replace();e.preventDefault();e.stopPropagation();
        };
        function close(){
            observer.disconnect();
            focusModel(false);
            enlarge.onclick=null;
            for(const id of parts)$(id).hidden=true;
            $('space').classList.remove('tactics');
            $('veil').hidden=true;
            for(const node of [move,phase,pattern,risk,$('target'),canvas]){
                node.onclick=node.onchange=node.onkeydown=node.onpointerdown=node.onpointermove=node.onlostpointercapture=null;
            }
            arena=null;
        }
        function suffix(t,playing){
            if(!arena)return '';
            let route='/'+[current.slot,arena.phase,arena.variant].join('/');
            const custom=x!==0||z!==arena.target;
            if(!playing||custom)route+='/'+(playing?'-':clamp(Math.floor(t),0,current.length-1));
            if(custom)route+='/'+x.toFixed(3)+'/'+z.toFixed(3);
            return route;
        }
        return {open,close,draw,suffix};
    }
    globalThis.echoArena={contact,inspect,screen,danger,safe,controls};
})();
