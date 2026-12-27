package dev.echopantheons;

import java.util.*;
import static dev.echopantheons.SandboxWorld.*;
import dev.echopantheons.Archive.*;
import dev.echopantheons.Blueprint.Cell;

/** No commands or creative exemptions. Drive the same actions as the book and the furniture. */
public final class RitualChecks {
    static Site prepare(SandboxWorld w,Guest p,String id){
        Blueprint b=Blueprint.get(id);Content.Rite r=b.rite;
        Point o=CENTER;
        w.rain=r.has("rain");w.storm=r.has("storm");w.roof=r.has("roof")||r.has("scales");
        w.clock=Ritual.start(r);
        w.place(o,b.controller,0);
        if(b.controller.equals("pantheon_altar"))p.hold("dedication_tablet");
        if(!id.equals("thor"))Ritual.dedicate(p,o,id);
        Site s=Ritual.visit(p,o);
        check(s!=null&&s.id().equals(id),id+" dedication");
        for(Cell cell:b.cells){
            if(cell.role.equals("center"))continue;
            String key=cell.block.equals("solid")?"stone":cell.block;
            w.place(cell.at(o),key,cell.role.equals("pool")?0:Math.max(0,cell.mode));
        }
        if(r.has("sand"))for(int i=0;i<16;i++)w.place(o.plus(i/4,-1,i%4),"sand",0);
        if(r.has("oak"))w.place(o.offset(5,2),"oak_log",0);
        if(r.has("water"))w.place(o.plus(5,-1,2),"water",0);
        return activate(w,p,s);
    }
    static Site activate(SandboxWorld w,Guest p,Site s){
        String id=s.id();
        Blueprint b=s.scheme();Content.Rite r=s.rite();
        Point o=s.pos;
        w.rain=r.has("rain");w.storm=r.has("storm");w.roof=r.has("roof")||r.has("scales");
        w.clock=Ritual.start(r);
        p.position=o.offset(1,1);
        if(r.has("oath"))Ritual.swear(p,s,1);
        if(!Ritual.confirmation(r).isEmpty())Ritual.confirm(p,s);
        if(b.sockets.length>0){
            Map<String,Integer> seals=Ritual.sealPrice(s);
            check(!Ritual.preview(p,s).valid(),"attunement must be explicit");
            p.supply(seals);Ritual.attune(p,s);
            check(s.attuned(),"no imprint "+id);
            for(String key:seals.keySet())check(p.count(key)==0,"free seal "+key);
            p.supply(seals);
            Ritual.attune(p,s);
            for(String key:seals.keySet())check(p.count(key)==1,"repeat charged "+key);
        }
        p.supply(r.prices.get(0));
        if(r.has("runes")||r.has("drums")||r.has("statues")){
            String role=r.has("runes")?"rune":r.has("drums")?"drums":"statue";
            p.position=b.find(role,1).at(o);Ritual.touch(p,p.position);
            check(!s.has("sequence"),id+" misstep");
        }
        for(Cell c:b.cells){
            p.position=c.at(o);
            if(c.role.equals("mirror"))for(int i=0;i<4&&!c.correct(w,p.position);i++){
                Ritual.touch(p,p.position);w.now+=7;
            }
            if(c.role.equals("dark")&&!c.correct(w,p.position))Ritual.touch(p,p.position);
            if(c.role.equals("drums")&&!c.correct(w,p.position)){
                p.crouch=true;Ritual.touch(p,p.position);p.crouch=false;
            }
            switch(c.role){
                case "pool":p.hold("water_bucket");Ritual.touch(p,p.position);break;
                case "rice":p.hold("rice_drink");Ritual.touch(p,p.position);break;
                case "cup":p.hold("red_grain_drink");Ritual.touch(p,p.position);break;
                case "scale":p.hold(c.index==0?"feather":"ritual_scarab");Ritual.touch(p,p.position);break;
                case "obol":p.hold("obol");Ritual.touch(p,p.position);break;
                case "rune":case "statue":case "drums":Ritual.touch(p,p.position);break;
                case "call":
                    if(r.has("gong"))p.hold("ritual_hammer");
                    for(int i=0;i<(r.has("gong")?3:1);i++)Ritual.touch(p,p.position);
            }
        }
        p.position=o.offset(1,1);
        if(!b.tool.isEmpty())p.hold(b.tool);
        p.data().flag("lore."+id,false);
        return s;
    }

    static void attempt(String id){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,id);
        int[] counts=p.counts.clone();
        w.reads=0;
        Ritual.Check preview=Ritual.preview(p,s);
        check(preview.valid(),id+" "+preview.issues+" "+preview.highlight);
        check(w.reads<11000,id+" unbounded validation "+w.reads);
        check(Arrays.equals(counts,p.counts),id+" preview consumed");
        w.fail=true;
        Ritual.begin(p,s);
        check(w.attempts==1&&!s.active()&&Arrays.equals(counts,p.counts),id+" spawn failure");
        w.fail=false;
        w.onSpawn=()->check(Ritual.begin(p,w.archive.site(CENTER)).equals(Ritual.LOCKED),id+" missing lock");
        String answer=Ritual.begin(p,s);
        check(w.attempts==2&&w.alive==1&&s.active(),id+" "+answer);
        for(String key:s.rite().prices.get(0).keySet())check(p.count(key)==0,"no cost "+key);
        if(!s.scheme().tool.isEmpty())check(p.wear(p.selected())==1,id+" tool");
        check(Ritual.pack(p,s).equals(Ritual.LOCKED),id);
        check(Ritual.begin(p,s).equals(Ritual.LOCKED)&&w.attempts==2,id);
        w.archive.read(w.archive.snapshot());
        s=w.archive.site(CENTER);
        check(s.active()&&s.id().equals(id)&&w.archive.near(CENTER,0).size()==1,id+" reload");
        s.finish(w.now,true);
        check(!s.active()&&s.time("ready")==w.now+s.rite().cooldown(),id);
        if(!s.attuned())return;
        String packed=Ritual.pack(p,s);
        check(w.archive.site(CENTER)==null&&w.at(CENTER).equals("air"),id+" "+packed);
        p.hold("pantheon_altar");
        Point moved=CENTER.offset(30,-100);
        w.archive.read(w.archive.snapshot());
        w.place(moved,"pantheon_altar",0);
        check(Ritual.redeem(w,moved,"pantheon_altar",p.tag()),id+" portable");
        w.place(CENTER,"pantheon_altar",0);
        check(!Ritual.redeem(w,CENTER,"pantheon_altar",p.tag()),id+" duplicate");
        Site restored=w.archive.site(moved);
        check(restored.attuned()&&restored.time("ready")==s.time("ready"),id+" transfer");
    }
    static void errors(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,"thor");int[] counts=p.counts.clone();
        w.storm=false;w.rain=true;Ritual.begin(p,s);
        w.storm=true;w.roof=true;Ritual.begin(p,s);
        w.roof=false;w.level=0;Ritual.begin(p,s);
        w.level=2;p.position=CENTER.offset(12,2);Ritual.begin(p,s);
        p.position=CENTER;p.denied=true;Ritual.begin(p,s);p.denied=false;
        w.place(CENTER.offset(0,3),"air",0);
        check(Ritual.preview(p,s).status().contains("7/8"),"ring missing");
        Ritual.begin(p,s);
        w.place(CENTER.offset(0,3),"runestone",0);
        w.place(CENTER.plus(0,2,0),"stone",0);Ritual.begin(p,s);
        check(w.attempts==0&&Arrays.equals(counts,p.counts),"early rejection did work");
        w.place(CENTER.plus(0,2,0),"air",0);
        w.onSpawn=()->p.named[0]=true;
        Ritual.begin(p,s);
        check(w.attempts==1&&w.alive==0&&!s.active()&&Arrays.equals(counts,p.counts),"inventory changed during spawn");
        p.named[0]=false;
        p.position=CENTER;
        for(int i=0;i<36;i++)if(p.amount(i)==0){p.items[i]="stone";p.counts[i]=64;}
        Ritual.pack(p,s);
        check(w.archive.site(CENTER)==s,"no receipt space");
        p.login();p.login();check(p.data().pending("pantheon_codex")==1,"one codex");
        p.take(35,64);p.data().claim(p,"pantheon_codex");
        check(p.count("pantheon_codex")==1&&p.data().pending("pantheon_codex")==0,"codex delivery");
    }
    public static void main(String[] args){
        for(String id:Content.RITES.keySet())attempt(id);
        errors();
        System.out.println("Rites OK: 41 layouts, puzzles, locks, costs, refunds, saved attunements, relocation");
    }
}
