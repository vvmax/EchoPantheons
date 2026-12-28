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
        if(b.sockets.length>0&&!s.attuned()){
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

    // Prepare the very same world again, without rebuilding the altar, issuing
    // extra seals or skipping the interaction sequence. Recheck after a restart.
    static Site repeat(SandboxWorld w,Guest p,Site old,String previous){
        String id=old.id();
        long next=old.time("ready");
        check(next>w.now&&next<=w.now+old.rite().cooldown()&&!old.active(),id+" missing cooldown");
        for(int i=0;i<36;i++)if(p.amount(i)>0)p.take(i,p.amount(i));
        w.archive.read(w.archive.snapshot());
        Site site=w.archive.site(old.pos);
        check(site!=old&&!Ritual.usable(p,old)&&site.number("clears")==1,id+" stale altar");
        check(site.number("seals")==site.scheme().sockets.length,id+" lost seals");
        activate(w,p,site);
        check(w.now<next,id+" renewal took too long");
        w.now=next-1;
        int[] counts=p.counts.clone();
        int attempts=w.attempts;
        Ritual.begin(p,site);
        check(!site.active()&&w.attempts==attempts&&Arrays.equals(p.counts,counts),id+" started before cooldown");
        for(String key:Ritual.sealPrice(site).keySet())check(p.count(key)==0,id+" repeat needs "+key);
        w.now=next;
        String answer=Ritual.begin(p,site);
        check(site.active()&&!site.get("active").equals(previous),id+" repeat failed "+answer);
        for(String key:site.rite().prices.get(0).keySet())check(p.count(key)==0,id+" free restart "+key);
        return site;
    }

    static void attempt(String id){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,id);
        check(s.rite().finale()||Encounter.radius(s)<=Encounter.MAX_OUTDOOR_RADIUS,id+" radius too large");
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
    static void signal(){
        for(String id:new String[]{"cyclops_smith","valkyrie_trial","mountain_troll","oni_chieftain","vodyanoy","daitengu"}){
            SandboxWorld w=new SandboxWorld();Guest p=w.guest();
            Site s=prepare(w,p,id);
            Cell trigger=s.scheme().find("call",0);
            Point q=trigger.at(s.pos);
            for(String key:trigger.block.equals("anvil")?
                    new String[]{"anvil","chipped_anvil","damaged_anvil"}:new String[]{trigger.block}){
                w.place(q,key,0);
                s.set("sequence",0);
                int[] before=p.counts.clone();
                Ritual.begin(p,s);
                check(!s.active()&&w.attempts==0&&Arrays.equals(before,p.counts),"missing signal "+key);
                int n=s.rite().has("gong")?3:1;
                for(int i=1;i<=n;i++){
                    check(Journal.block(p,q),"server ignored "+key);
                    check(s.number("sequence")==i,"signal count "+key);
                    check(Ritual.preview(p,s).valid()==(i==n),"premature signal "+key);
                }
                check(Arrays.equals(before,p.counts),"signal charged items "+key);
                if(trigger.block.equals("anvil")){
                    check(!Journal.block(p,q),"ordinary repairs blocked");
                    check(p.inbox.get(p.inbox.size()-1).contains("Наковальня"),"untranslated anvil");
                }
            }
        }
    }
    static void fixtures(){
        for(String[] pair:new String[][]{{"loki","rune"},{"athena","statue"},{"raijin","drums"},
                {"susanoo","rice"},{"anubis","scale"},{"sekhmet","cup"},{"hades","obol"}}){
            String id=pair[0],role=pair[1];
            SandboxWorld w=new SandboxWorld();Guest p=w.guest();
            Site s=prepare(w,p,id);
            int[] before=p.counts.clone();
            Cell cell=s.scheme().find(role,role.equals("obol")?0:1);
            Point q=cell.at(CENTER);
            w.place(q,cell.block,0);
            Ritual.begin(p,s);
            check(!s.active()&&w.attempts==0&&Arrays.equals(before,p.counts),id+" used a stale fixture");
            if(role.equals("drums")){
                p.position=q;p.crouch=true;Ritual.touch(p,q);p.crouch=false;
                check(!Ritual.preview(p,s).valid(),"retuning must replay the affected beats");
            }
            if(role.equals("rune")||role.equals("statue")||role.equals("drums")){
                p.position=CENTER;
                check(Ritual.preview(p,s).highlight.contains(q),id+" lost next sign");
                if(!role.equals("drums")){
                    check(!Hints.installed(w,q,cell),"blank sign hidden in overlay");
                }
                for(int i=1;i<(role.equals("drums")?3:4);i++){
                    p.position=s.scheme().find(role,i).at(CENTER);Ritual.touch(p,p.position);
                }
            }else{
                check(Ritual.preview(p,s).highlight.contains(q),"lost bowl not highlighted");
                check(!Hints.installed(w,q,cell),"empty bowl hidden in overlay");
                p.position=q;
                p.hold(role.equals("scale")?"ritual_scarab":role.equals("obol")?"obol":
                    role.equals("rice")?"rice_drink":"red_grain_drink");
                Ritual.touch(p,q);
            }
            p.position=CENTER;
            check(Hints.installed(w,q,cell),id+" restored sign remains in overlay");
            check(Ritual.preview(p,s).valid(),id+" cannot re-arm");
            check(Arrays.equals(before,p.counts),id+" consumed an extra offering");
        }
    }
    static void sockets(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site installed=prepare(w,p,"odin");
        Point socket=installed.scheme().find("seal",1).at(CENTER);
        Point overlap=CENTER.offset(10,0);
        String ticket="shrine."+UUID.randomUUID();
        Row packed=w.archive.global(ticket);packed.set("type","zeus");packed.set("seals",4);
        String tag=ticket+"|zeus|4";
        check(!Ritual.validTicket(w,overlap,"pantheon_altar",tag),"overlapping socket");
        check(w.mode(socket)==1&&w.archive.existing(ticket)==packed,"rollback changed imprint");
        w.place(overlap,"pantheon_altar",4);
        Site adjacent=w.archive.register(overlap);adjacent.set("type","zeus");
        for(Cell cell:adjacent.scheme().cells)if(cell.role.equals("seal"))
            w.place(cell.at(overlap),cell.block,0);
        p.supply(Ritual.sealPrice(adjacent));
        int[] before=p.counts.clone();p.position=overlap;
        Ritual.attune(p,adjacent);
        check(!adjacent.attuned()&&Arrays.equals(before,p.counts),"double attunement");
        Ritual.refresh(w,installed);
        check(w.mode(socket)==1&&Ritual.fixed(w,socket),"imprint lost");
        w.place(CENTER,"unloaded",0);
        check(Ritual.fixed(w,socket),"sleeping controller released a seal");
        check(!Ritual.validTicket(w,CENTER.offset(0,40),"pantheon_altar",ticket+"|zeus|0"),"wrong seals");
    }
    static void nestedPlacement(){
        final Point one=CENTER,two=CENTER.offset(36,0);
        String ticket="shrine."+UUID.randomUUID(),tag=ticket+"|zeus|4";
        SandboxWorld w=new SandboxWorld(){
            @Override public boolean set(int x,int y,int z,String id,int mode){
                boolean result=super.set(x,y,z,id,mode);
                if(one.equals(new Point(x,y,z))&&mode==4)
                    check(!Ritual.redeem(this,two,id,tag),"receipt redeemed twice during a world callback");
                return result;
            }
        };
        w.place(one,"pantheon_altar",0);w.place(two,"pantheon_altar",0);
        Row packed=w.archive.global(ticket);packed.set("type","zeus");packed.set("seals",4);
        check(Ritual.redeem(w,one,"pantheon_altar",tag),"placement refused");
        check(w.archive.site(one).attuned()&&w.archive.site(two)==null&&w.archive.existing(ticket)==null,"receipt not consumed once");
    }
    static void localStorm(){
        for(String id:new String[]{"thor","perun","raijin","susanoo"}){
            SandboxWorld w=new SandboxWorld();Guest p=w.guest(),ally=w.guest();
            Site s=prepare(w,p,id);
            w.storm=false;w.rain=false;
            Ritual.storm(p,s,true);
            check(!Ritual.pending(p,s)&&!Ritual.preview(p,s).valid(),id+" missing sign");
            p.give(Ritual.STORM,1,"");ally.give(Ritual.STORM,1,"");
            int[] prior=p.counts.clone();
            check(!Ritual.preview(p,s).valid(),id+" inventory alone must not spend");
            Ritual.storm(p,s,true);
            check(Ritual.pending(p,s)&&Ritual.preview(p,s).valid(),id+" substitute");
            check(!Ritual.price(ally,s).containsKey(Ritual.STORM)&&!Ritual.pending(ally,s),id+" party consent");
            w.now+=1200;
            check(!Ritual.preview(p,s).valid(),id+" expired");
            Ritual.storm(p,s,true);p.data().disconnect();
            check(!Ritual.pending(p,s),id+" relog");
            Ritual.storm(p,s,true);
            w.fail=true;Ritual.begin(p,s);
            check(w.attempts==1&&!s.active()&&Arrays.equals(p.counts,prior)&&p.fx.isEmpty(),id+" rejection");
            w.fail=false;w.onSpawn=()->w.storm=true;
            Ritual.begin(p,s);
            check(w.alive==0&&!s.active()&&Arrays.equals(p.counts,prior),id+" weather changed while summoning");
            w.storm=false;w.onSpawn=()->{};
            p.language=Language.EN;
            Journal.open(p,"altar",CENTER);LanguageChecks.validate(p.page,p.lang());
            JournalChecks.click(p,"Cancel Storm Sign");
            check(!Ritual.pending(p,s),id+" cancelled");
            JournalChecks.click(p,"Use Storm Sign");
            JournalChecks.render(p.page);LanguageChecks.validate(p.page,p.lang());
            if(s.scheme().tool.isEmpty())JournalChecks.click(p,"Begin trial");
            else Journal.block(p,CENTER);
            check(s.active()&&w.alive==1&&!w.storm&&!w.rain&&p.count(Ritual.STORM)==0,id+" local payment");
            check(!Ritual.pending(p,s)&&p.fx.size()==1,id+" storm cue");
            Flourish storm=Flourish.decode(p.fx.get(0).encode(61));
            check(storm.kind==Flourish.STORM&&storm.x==CENTER.x+.5&&storm.start==w.now,"wrong sign");
            int[] points={0};
            Trails.draw(new Flourish[]{storm},(x,y,z,rgba)->{
                check(Double.isFinite(x+y+z)&&Math.abs(x-storm.x)<3&&Math.abs(z-storm.z)<3&&y>=storm.y-.01,"cloud bounds");
                points[0]++;
            },w.now+19,p.x(),p.eye(),p.z());
            check(points[0]>100&&points[0]%4==0&&points[0]<1800,"storm geometry");
        }
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,"thor");p.give(Ritual.STORM,1,"");
        w.storm=false;
        Journal.open(p,"altar",CENTER);JournalChecks.click(p,"Применить Знак грозы");
        w.storm=true;
        Journal.block(p,CENTER);
        check(!s.active()&&p.count(Ritual.STORM)==1,"tool quote changed");
        Journal.block(p,CENTER);
        check(s.active()&&p.count(Ritual.STORM)==1&&p.fx.isEmpty(),"natural storm priority");
        SandboxWorld other=new SandboxWorld();Guest q=other.guest();
        Site z=prepare(other,q,"zeus");
        Ritual.storm(q,z,true);
        check(!Ritual.pending(q,z)&&q.count(Ritual.STORM)==1,"Zeus still needs a single sign");
        Ritual.begin(q,z);
        check(z.active()&&q.count(Ritual.STORM)==0&&q.fx.size()==1,"Olympian storm");
    }
    static void occupied(){
        for(String id:Content.RITES.keySet()){
            if(id.equals("nameless"))continue;
            SandboxWorld w=new SandboxWorld();
            Guest p=w.guest();
            Site s=prepare(w,p,id);
            Point initial=Ritual.preview(p,s).spawn;
            Guest blocker=w.guest();blocker.position=initial;
            int[] before=p.counts.clone();
            Ritual.Check second=Ritual.preview(p,s);
            check(second.valid()&&!initial.equals(second.spawn),id+" occupied spawn");
            // Another player leaves the old spot while the summon event runs.
            // Revalidate the chosen cell, not a new preferred direction.
            w.onSpawn=()->blocker.position=CENTER.offset(6,5);
            String start=Ritual.begin(p,s);
            check(s.active()&&w.alive==1&&w.attempts==1,id+" retry "+start);
            check(!Arrays.equals(p.counts,before),id+" did not pay");
        }
        SandboxWorld w=new SandboxWorld();
        Guest p=w.guest();Site s=prepare(w,p,"draugr_jarl");
        p.position=CENTER.offset(0,-2);
        Point east=CENTER.offset(2,0);
        check(east.equals(Ritual.preview(p,s).spawn),"walk-up from north");
        int[] before=p.counts.clone();
        w.onSpawn=()->w.place(east.plus(0,1,0),"stone",0);
        Ritual.begin(p,s);
        check(!s.active()&&w.alive==0&&Arrays.equals(p.counts,before),"replaced arrival cell");
        w.place(east.plus(0,1,0),"air",0);
        for(int[] d:Blueprint.CARDINAL){
            for(int r:new int[]{2,5})w.guest().position=CENTER.offset(r*d[0],r*d[1]);
            w.guest().position=CENTER.offset(5*d[0]-2*d[1],5*d[1]+2*d[0]);
        }
        Guest last=w.guest();last.position=CENTER;
        Ritual.Check busy=Ritual.preview(p,s);
        check(!busy.valid()&&busy.spawn==null&&busy.status().contains("Отойдите"),"crowded arena");
        Ritual.begin(p,s);
        check(!s.active()&&w.attempts==1&&Arrays.equals(before,p.counts),"summon into crowd");
        last.observer=true;
        check(Ritual.preview(p,s).valid(),"spectator blocked arrival");
    }
    static void changedArena(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,"thor");int[] before=p.counts.clone();
        w.onSpawn=()->w.storm=false;
        Ritual.begin(p,s);
        check(!s.active()&&w.alive==0&&w.attempts==1&&Arrays.equals(before,p.counts),"late storm");
        w.storm=true;
        w.onSpawn=()->w.place(CENTER.offset(0,3),"air",0);
        Ritual.begin(p,s);
        check(!s.active()&&w.alive==0&&w.attempts==2&&Arrays.equals(before,p.counts),"late ring change");
        check(p.wear(p.selected())==0,"failed cast wore the hammer");
        w.place(CENTER.offset(0,3),"runestone",0);w.onSpawn=()->{};
        Ritual.begin(p,s);check(s.active()&&w.alive==1,"retry lost lock");
    }
    static void ranges(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,"thor");int[] before=p.counts.clone();
        int reach=Encounter.radius(s)*2;
        for(int d:new int[]{reach-1,reach,reach+1}){
            Site other=w.archive.register(CENTER.offset(d,0));
            other.set("type","thor");other.set("active",UUID.randomUUID().toString());
            Ritual.begin(p,s);
            if(d<=reach){
                check(!s.active()&&w.attempts==0&&Arrays.equals(before,p.counts),"overlapping trial "+d);
            }else check(s.active()&&w.attempts==1,"disjoint trials blocked");
            w.archive.forget(other.pos);
        }
    }
    static void oldPage(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Site s=prepare(w,p,"kappa_elder");
        check(Journal.block(p,CENTER),"choice altar");
        check(p.pay("cucumber:2"),"remove previous offering");
        p.supply(s.rite().prices.get(1));
        int[] before=p.counts.clone();
        JournalChecks.click(p,"Начать испытание");
        check(!s.active()&&w.attempts==0&&Arrays.equals(before,p.counts),"unapproved alternate price");
        JournalChecks.click(p,"Начать испытание");
        check(s.active()&&w.attempts==1&&p.count("cod")==0,"alternate confirmation");
        SandboxWorld other=new SandboxWorld();Guest guest=other.guest();
        Site first=prepare(other,guest,"valkyrie_trial");
        check(Journal.block(guest,CENTER),"open focus");
        other.archive.forget(CENTER);
        Site replaced=other.archive.register(CENTER);
        replaced.set("type",first.id());replaced.set("sequence",1);
        JournalChecks.click(guest,"Начать испытание");
        check(!replaced.active()&&other.attempts==0&&guest.count("feather")==1,"stale altar page");
    }
    static void inscription(){
        BuildingChecks.TestLand w=new BuildingChecks.TestLand();Guest p=w.guest();
        Site s=prepare(w,p,"valkyrie_trial");s.flag("natural",true);
        Point q=CENTER.offset(-2,13);s.set("slab",q.toString());
        w.place(q,"unloaded",0);
        Ritual.visit(p,CENTER);
        check(!p.data().known(s.id())&&w.at(q).equals("unloaded"),"assumed missing");
        w.place(q,"inscription",0);
        Ritual.visit(p,CENTER);check(!p.data().known(s.id()),"reading from too far away");
        w.place(q,"air",0);
        Ritual.visit(p,CENTER);
        check(p.data().known(s.id())&&p.data().has("hint."+s.id()),"restore missing hint");
        check(w.at(q).equals("inscription")&&Garden.harvest(Content.ITEMS.get("inscription"),w.mode(q),.5f).isEmpty(),
            "cannot farm repaired inscription");
        Guest qReader=w.guest();qReader.position=q;
        check(Journal.block(qReader,q)&&qReader.data().known(s.id())&&qReader.data().has("hint."+s.id()),"restored text");
        w.place(q,"chest",0);
        Guest next=w.guest();Ritual.visit(next,CENTER);
        check(w.at(q).equals("chest")&&next.data().known(s.id()),"must not replace a chest");
        w.place(q,"air",0);w.containers.add(q);Ritual.visit(next,CENTER);
        check(w.at(q).equals("air"),"must not replace a block entity");
    }
    public static void main(String[] args){
        for(String id:Content.RITES.keySet())attempt(id);
        errors();signal();fixtures();sockets();nestedPlacement();localStorm();occupied();changedArena();ranges();oldPage();inscription();
        System.out.println("Rites OK: 41 layouts, puzzles, locks, costs, refunds, saved attunements, relocation");
    }
}
