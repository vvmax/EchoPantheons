package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import static dev.echopantheons.SandboxWorld.*;

public final class DenChecks {
    static final class Town extends BuildingChecks.TestLand {
        final List<Neighbor> npcs=new ArrayList<>();
        boolean enabled=true;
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
    public static void main(String[] args){
        camps();deals();guide();regionalAtlas();
        System.out.println("Den PASS 10 camps, 12 visitors, reload, spawn budgets, stock, guiding, home, crops");
    }
}
