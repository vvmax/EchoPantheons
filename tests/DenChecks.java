package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import static dev.echopantheons.SandboxWorld.*;

public final class DenChecks {
    static final class Town extends BuildingChecks.TestLand {
        final List<Neighbor> npcs=new ArrayList<>();
        boolean enabled=true;
        Rules options=Rules.DEFAULT;
        @Override public Rules rules(){return options;}
        int crowded,forecasts;
        String climate="plains";
        @Override public String forecast(Point at){forecasts++;return climate;}
        @Override public int light(Point p){return clock>13000?4:15;}
        @Override public boolean wildlife(){return enabled;}
        @Override public boolean resident(Point site,int room,String ticket,String id,Point pos){
            if(fail)return false;
            Neighbor n=new Neighbor(id);
            n.life.lodge(site,room,ticket);
            n.position=pos;
            npcs.add(n);return true;
        }
        void pass(int ticks){
            for(int i=0;i<ticks;i++){
                ++now;
                int before=npcs.size();
                archive.ecology.tick(this);
                for(Neighbor n:npcs)if(now%20==0)Ecology.checkIn(this,n.life);
                crowded=Math.max(crowded,npcs.size()-before);
            }
        }
        Site make(String id){
            command("preview",id);command("build",id);
            Site s=archive.site(CENTER);
            check(s!=null,"missing "+id+" "+messages);
            return s;
        }
    }
    static final class Neighbor implements Market.Contact {
        final Roster.Kind kind;
        final Life life=new Life();
        Point position=CENTER,target;
        boolean dead;
        Neighbor(String id){kind=Roster.ALL.get(id);}
        public Roster.Kind species(){return kind;}
        public Life life(){return life;}
        public boolean near(Pilgrim p){return !dead&&p.distance(position)<36;}
        public void present(Pilgrim p){}
        public void lead(Point dest){target=dest;}
        public double x(){return position.x+.5;}
        public double y(){return position.y;}
        public double z(){return position.z+.5;}
    }
    static void campMap(Language lang){
        Town w=new Town();
        Guest p=w.guest();p.language=lang;
        Set<String> titles=new HashSet<>();
        for(Camp c:Camp.ALL){
            Monument plan=new Monument(c.id,9L);
            Point origin=CENTER.offset(c.ordinal()*64,0),slab=origin.plus(plan.slab.x,plan.slab.y,plan.slab.z);
            Site s=w.archive.register(origin);
            s.flag("natural",true);s.set("camp",plan.type+1);s.set("school",plan.school+1);
            s.set("slab",slab.toString());w.place(slab,"inscription",c.school);
            Journal.open(p,"school:region"+c.school,null);
            JournalChecks.click(p,c.title(lang));
            check(p.page.title.equals(c.title(lang))&&!p.data().has(c.location),"preview spoiled camp "+c);
            p.position=slab.offset(16,0);
            check(!Journal.block(p,slab)&&!p.data().has(c.location),"long reach "+c);
            p.position=slab.offset(1,0);
            check(Journal.block(p,slab)&&titles.add(p.page.title)&&c.title(lang).equals(p.page.title),"missing title "+c);
            check(p.data().has("visited."+origin)&&p.data().get(c.location).equals(origin.toString()),"missing camp "+c);
            check(!p.data().seen(c.host)&&LanguageChecks.has(p,c.advice(lang))&&p.page.rows.stream().anyMatch(row->row.text.endsWith(c.arrival(lang))),"host "+c);
            LanguageChecks.validate(p.page,lang);JournalChecks.render(p.page);
            JournalChecks.click(p,lang.mob(Roster.ALL.get(c.host)));
            check(p.page.title.equals(lang.mob(Roster.ALL.get(c.host))),"bestiary "+c);
        }
        check(titles.size()==10,"duplicate camp name");
        p.data().set("last.camp0",p.data().get(Camp.SMITHY.location));
        p.data().set(Camp.SMITHY.location,"");
        p.data().set("last.camp4",CENTER.offset(0,2000).toString());
        w.archive.read(w.archive.snapshot());
        for(Camp c:Camp.ALL){
            Journal.open(p,"map",null);
            check(!p.data().has("last.camp0")&&p.data().has("last.camp4"),"migration");
            LanguageChecks.validate(p.page,lang);JournalChecks.render(p.page);
            JournalChecks.click(p,c.title(lang));
            check(p.data().get("trackName").equals(c.id)&&p.data().get("track").equals(CENTER.offset(c.ordinal()*64,0).toString()),"pin "+c);
            Language switched=Language.of(lang==Language.RU);
            check(new Regions.Bearing(p.position,p.data().get("trackName"),true).describe(p.position,switched)
                .startsWith(c.title(switched)),"language "+c);
        }
    }

    static void camps(){
        for(int i=0;i<5;i++)for(int j=0;j<2;j++){
            Town w=new Town();
            Site s=w.make(Monument.camp(i,j));
            for(int n=0;n<12;n++)w.guest();
            w.enabled=false;w.pass(60);
            check(!s.has("room.0"),"spawn rule");
            w.enabled=true;w.fail=true;w.pass(40);
            check(!s.has("room.0"),"failed spawn stranded a ticket");
            w.fail=false;w.pass(80);w.clock=16000;
            for(Pilgrim p:w.players)((Guest)p).position=CENTER.offset(55,0);
            w.pass(380);
            check(Ecology.hostiles(s)==6&&w.crowded<=3,"camp capacity "+i+"."+j+" "+Ecology.hostiles(s));
            check(s.has("room.0")&&w.npcs.stream().filter(n->n.life.room==0).count()==1,"unique guide");
            Neighbor keeper=w.npcs.stream().filter(n->n.life.room==0).findFirst().get();
            if(i==2&&j==1){
                Point bowl=Market.find(w,keeper);
                check(bowl!=null&&w.at(bowl).equals("water_bowl"),"kappa did not find a pool offering");
            }
            Town reloaded=new Town();
            reloaded.archive.read(w.archive.snapshot());
            reloaded.now=w.now;reloaded.clock=w.clock;reloaded.guest();
            check(Ecology.checkIn(reloaded,keeper.life),"reload rejects guide");
            reloaded.pass(210);
            check(reloaded.npcs.stream().noneMatch(n->n.life.room==0),"reload duplicated guide");
            Life stale=new Life();
            stale.lodge(CENTER,0,"different");
            check(!Ecology.checkIn(reloaded,stale),"stale entity");
            for(Neighbor n:w.npcs)if(n.life.room>=2)Ecology.release(w,n.life);
            check(Ecology.hostiles(s)==0,"clear");
            w.pass(450);check(Ecology.hostiles(s)==0,"premature repopulation");
            w.now+=24000;
            ((Guest)w.players.get(0)).position=CENTER;
            w.pass(220);
            check(Ecology.hostiles(s)==0,"under player's feet");
            ((Guest)w.players.get(0)).position=CENTER.offset(60,0);
            w.pass(190);check(Ecology.hostiles(s)==6,"never populated again");
        }
        Town w=new Town();Guest visitor=w.guest();
        for(int i=0;i<7;i++){
            Site s=w.archive.register(CENTER.offset(42+i*9,0));
            s.flag("natural",true);s.set("school",1);s.set("camp",1);
        }
        w.clock=16001;w.pass(540);
        check(w.npcs.size()==24&&w.crowded<=2,"district capacity "+w.npcs.size());
    }
    static void crowdedWorld(){
        Town w=new Town();
        final int count=300;
        for(int i=0;i<count;i++){
            Point where=CENTER.offset(i*384,0);
            w.guest().position=where;
            Site site=w.archive.register(where);
            site.flag("natural",true);site.set("school",1);site.set("guide","dvergr_smith");
        }
        w.reads=0;
        w.pass(20);
        check(w.reads<80&&w.npcs.size()==2,"first census was not bounded: "+w.reads);
        w.pass(200);
        check(w.npcs.size()==count&&w.crowded==2,"districts at the end of the player list starved");
        Set<Point> homes=new HashSet<>();
        for(Neighbor n:w.npcs)check(homes.add(n.life.home),"duplicate guide "+n.life.home);
        w.players.clear();w.pass(25);w.guest();w.pass(50);
        check(w.npcs.size()==count,"logout changed room ownership");

        Town dense=new Town();
        for(int i=0;i<80;i++){
            Point where=CENTER.offset(i*384,0);
            dense.guest().position=where;
            for(int j=0;j<9;j++){
                Site site=dense.archive.register(where.offset((j%3-1)*38,(j/3-1)*38));
                site.flag("natural",true);site.set("school",1);site.set("guide","dvergr_smith");
            }
        }
        dense.pass(400);
        check(dense.npcs.size()==720&&dense.crowded==2,"skipped last camp in a neighborhood");
    }
    static void trails()throws Exception{
        Town w=new Town();Guest visitor=w.guest();
        java.nio.file.Path root=java.nio.file.Files.createTempDirectory("echo-trails");
        java.nio.file.Path config=root.resolve("echopantheons.properties");
        try{
            java.nio.file.Files.write(config,Collections.singletonList("spawns.wandering=true"));
            w.options=Rules.load(root);
        }finally{
            java.nio.file.Files.deleteIfExists(config);java.nio.file.Files.deleteIfExists(root);
        }
        w.clock=16000;w.pass(200);
        check(w.archive.sites().size()==1,"no first wandering camp");
        Site watched=w.archive.sites().iterator().next();
        visitor.position=CENTER.offset(450,0);w.pass(200);
        check(w.archive.sites().size()==2,"no second wandering camp");
        w.enabled=false;visitor.position=watched.pos;
        w.now+=6100;w.pass(200);
        check(w.archive.sites().size()==1&&w.archive.site(watched.pos)==watched,
            "a nearby camp blocked retirement of a distant one");
        w.players.clear();w.pass(40);
        check(w.archive.sites().isEmpty(),"empty world retained camps");
    }
    static void deals(){
        Town w=new Town();
        Guest a=w.guest(),b=w.guest();
        Neighbor n=new Neighbor("dvergr_smith");
        a.give("iron_ingot",36,"");
        b.give("iron_ingot",10,"");
        Journal.speak(a,n);Journal.speak(b,n);
        int nonce=a.page.nonce;
        Journal.click(a,nonce,0);w.now++;
        Journal.click(a,nonce,0);w.now++;
        check(a.count("mail_scrap")==2,"replayed purchase");
        for(int i=0;i<3;i++){Journal.click(a,a.page.nonce,0);w.now++;}
        Journal.click(b,b.page.nonce,0);w.now++;
        check(a.count("mail_scrap")==8&&b.count("mail_scrap")==0,"two players oversold");
        check(b.count("iron_ingot")==10&&a.count("iron_ingot")==20,"price");
        w.now+=24000;
        Journal.speak(b,n);Journal.click(b,b.page.nonce,0);w.now++;
        check(b.count("mail_scrap")==2,"restock");
        b.position=CENTER.offset(12,0);
        Journal.click(b,b.page.nonce,0);w.now++;
        check(b.count("mail_scrap")==2&&b.page.hide,"remote buy");
        Arrays.fill(a.items,"iron_ingot");Arrays.fill(a.counts,64);
        int before=a.count("iron_ingot");
        new Market.Counter(n,a).trade(0);
        check(a.count("iron_ingot")==before,"full pack");
        a=w.guest();a.give("emerald",10,"");
        new Market.Counter(n,a).trade(2);
        a.hold("copied_page");
        String t=a.tag();check(t.startsWith("page.")&&Journal.use(a)&&a.data().known(t.substring(5)),"traded clue");
        for(String vendor:new String[]{"satyr","dvergr_smith"}){
            Market.Counter shop=new Market.Counter(new Neighbor(vendor),a);
            for(String key:new String[]{"rice_seed","flax_seed","cucumber_seed","olive_sapling"})
                check(shop.goods.stream().anyMatch(x->x.item.equals(key)&&x.quantity==2&&x.max==4),vendor+" "+key);
        }
    }
    static void guide(){
        Town w=new Town();
        Guest a=w.guest();
        a.give("wheat_seeds",4,"");
        Neighbor bird=new Neighbor("northern_raven");
        Market.Counter shop=new Market.Counter(bird,a);
        shop.trade(0);check(a.count("wheat_seeds")==4,"no landmark");
        Point target=CENTER.offset(0,9);
        Site s=w.archive.register(target);
        s.flag("natural",true);s.set("slab",target.toString());w.place(target,"inscription",0);
        Point wall=CENTER.plus(0,1,3);
        w.place(wall,"stone",0);shop.trade(0);check(a.count("wheat_seeds")==4,"through wall");
        w.place(wall,"air",0);shop.trade(0);
        check(a.count("wheat_seeds")==3&&target.equals(bird.target),"guidance");
        shop.trade(1);shop.trade(1);check(a.count("feather")==1,"feather limit");
        a.give("bread",6,"");Neighbor old=new Neighbor("domovoy");
        Market.Counter token=new Market.Counter(old,a);token.trade(0);token.trade(0);
        check(a.count("home_token")==1,"duplicate home");
        w.place(CENTER,"slavic_marker",0);a.hold("home_token");
        w.fail=true;
        Journal.block(a,CENTER);check(a.count("home_token")==1&&w.archive.site(CENTER)==null,"failed home");
        w.fail=false;Journal.block(a,CENTER);
        check(w.npcs.size()==1&&w.archive.site(CENTER).has("house")&&a.count("home_token")==0,"home");
        shop=new Market.Counter(w.npcs.get(0),a);shop.trade(0);shop.trade(0);
        check(a.count("string")>=1&&a.count("string")<=2,"domovoy");
        a.hold("home_token");Point other=CENTER.offset(1,0);w.place(other,"slavic_marker",0);
        Journal.block(a,other);
        check(a.count("home_token")==1&&w.npcs.size()==1,"house limit");
        w.place(CENTER,"air",0);
        check(!Ecology.checkIn(w,w.npcs.get(0).life)&&w.archive.site(CENTER)==null,"lost house");
        w.place(CENTER,"greek_marker",0);
        a.supply(Content.cost("oak_sapling:4 gold_nugget"));a.hold("oak_sapling");Journal.block(a,CENTER);
        check(a.count("olive_sapling")==1&&a.count("gold_nugget")==0,"olive");
        w.place(CENTER,"water_bowl",0);
        a.supply(Content.cost("wheat:8 japanese_sign slavic_sign"));a.hold("wheat");
        Journal.block(a,CENTER);Journal.block(a,CENTER);
        check(a.count("flax_seed")==2&&a.count("rice_seed")==2,"bowl seeds");
    }
    static void regionalAtlas(){
        Town w=new Town();
        w.climate="desert";Guest p=w.guest();
        Regions.Bearing b=Regions.locate(p,0,true);
        check(b==null&&w.forecasts==8,"wrong biome or unbounded work "+w.forecasts);
        check(Regions.locate(w.guest(),0,true)==null&&w.forecasts==8,"player limit multiplies by users");
        b=Regions.locate(p,3,true);check(b!=null&&!b.certain,"forecast not used");
        check(w.reads==0&&w.archive.snapshot().isEmpty(),"search altered terrain or save");
        w.now++;
        check(Regions.locate(p,0,true)==null&&w.forecasts==16,"search failed to move outwards");
        w.archive.register(CENTER).flag("trail",true);
        check(w.archive.snapshot().isEmpty(),"temporary spawn point persisted");
    }
    static void spatial(){
        Archive a=new Archive(()->{});
        List<Point> points=new ArrayList<>();
        int[] coords={-29999721,-4096,-257,-33,-32,-31,-1,0,1,31,32,33,237,4096,29999714};
        for(int x:coords)for(int z:coords)for(int h=0;h<2;h++){
            Point p=new Point(x,70+17*h,z);
            points.add(p);a.register(p).set("type","thor");
        }
        // Different cells with identical hash codes must not share entries.
        for(int z:new int[]{0,-239,-478}){
            Point p=new Point((-z/239)*32+9,70,z*32+4);
            points.add(p);a.register(p).set("type","loki");
        }
        for(int phase=0;phase<3;phase++){
            for(Point p:points)for(int r:new int[]{0,9,13,28,32,56,84,128,152}){
                Set<Site> expected=new HashSet<>();
                for(Site s:a.sites())if(s.pos.distanceSq(p)<=(long)r*r)expected.add(s);
                List<Site> found=a.near(p,r);
                if(expected.size()!=found.size()||!expected.containsAll(found)||!found.containsAll(expected))
                    throw new AssertionError("Mismatched neighborhood "+p+" radius "+r);
            }
            if(phase==0)for(int i=1;i<points.size();i+=3)a.forget(points.get(i));
            else if(phase==1)a.read(a.snapshot());
        }
    }
    public static void main(String[] args)throws Exception{
        spatial();camps();campMap(Language.RU);campMap(Language.EN);crowdedWorld();trails();deals();guide();regionalAtlas();
        System.out.println("Den PASS 10 camps, 300 districts, temporary camps, reload, spawn budgets, stock, guiding, home, crops");
    }
}
