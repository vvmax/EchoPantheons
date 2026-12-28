package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Content.Rite;
import dev.echopantheons.Regions.Bearing;
import dev.echopantheons.Regions.Slot;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.JournalChecks.*;
import java.util.*;

public final class DirectionsChecks {
    private static final String JARL="draugr_jarl";
    private static final Rite rite=Content.RITES.get(JARL);

    private static Slot slot(Land w,int x,int z,int kind){
        for(int i=0;i<4;i++){
            Slot s=new Slot(w.seed(),x,z,i,100);
            if(s.kind==kind)return s;
        }
        throw new AssertionError("slot");
    }
    private static void finish(Land w,String lot,Point dest,String id){
        Row status=w.archive().global(lot);
        status.flag("done",true);
        if(id==null)return;
        status.set("pos",dest.toString());
        Site site=w.archive().register(dest);
        site.set("type",id);site.flag("natural",true);
        site.set("school",Roster.ALL.get(id).group+1);
    }
    private static void drive(SandboxWorld w,Guest p){
        int n=0;
        while(p.state().directions.searching()){
            check(++n<=200,"search stuck");
            w.now++;
            p.state().directions.tick(p,p.state(),w.now);
            check(w.archive.survey.probes<=8,"biome work exceeded budget");
        }
    }
    private static void locations(){
        DenChecks.Town w=new DenChecks.Town();
        Guest p=w.guest();
        Slot god=slot(w,0,0,0),other=slot(w,-1,0,1),trial=slot(w,-2,-2,1);
        Point dest=trial.pos(90).offset(7,-7);
        finish(w,god.key,god.pos(91),"thor");
        finish(w,other.key,other.pos(80),"draugr_jarl");
        finish(w,trial.key,dest,JARL);
        p.data().flag("visited."+other.pos(80),true);
        w.reads=0;
        Journal.open(p,"rite:"+JARL,null);
        click(p,"Найти это логово");
        Bearing b=Directions.read(p);
        check(b!=null&&b.certain&&b.title.equals(JARL)&&b.pos.equals(dest),"wrong district, visit or type");
        check(w.forecasts==0&&w.reads==0&&w.surfaces==0,"map caused world reads");
        check(p.pointers.size()==1,"missing arrow");
        click(p,"Любое место");
        check(Directions.read(p).pos.equals(dest)&&p.pointers.size()==1,"cooldown replaced marker");
        w.now+=40;
        click(p,"Любое место");
        check(Directions.read(p).title.equals("thor"),"school search");
        Journal.open(p,"map",null);click(p,"Снять указатель");
        check(Directions.read(p)==null&&Directions.decode(p.pointers.get(2))==null,"remove marker");
        p.language=Language.EN;
        Journal.open(p,"creature:"+JARL,null);
        w.now+=40;click(p,"Find this lair");
        LanguageChecks.validate(p.page,p.lang());render(p.page);
        check(Directions.read(p).pos.equals(dest),"English bestiary");
        p.tick(105);
        check(p.pointers.size()==4&&p.updates.size()==1,"stationary arrow packet spam");
        Object level=new Object();
        Trails.enter(level);Meter.receive(p.pointers.get(3));Trails.tick(level,w.now);
        GaugeChecks.Screen out=new GaugeChecks.Screen();
        Compass.CLIENT.draw(out,320,true,p.x(),p.z(),0);
        check(out.textures.size()==1,"first snapshot lost on join");
        Trails.enter(new Object());out.textures.clear();
        Compass.CLIENT.draw(out,320,true,p.x(),p.z(),0);
        check(out.textures.isEmpty(),"cross-world arrow");
        w.interworld=true;
        p.state().directions.tick(p,p.state(),++w.now);
        check(p.pointers.size()==4,"wrong dimension marker");
        w.interworld=false;p.tick(5);
        check(p.pointers.size()==5&&p.updates.size()==2,"HUD not restored");
        p.logout();w.archive.read(w.archive.snapshot());p.tick(5);
        check(p.pointers.size()==6&&Directions.read(p).pos.equals(dest),"marker lost on restart");
        check(!p.data().known(JARL)&&!p.data().has("visited."+dest),"search granted lore or visit");
    }

    private static void forecasts(){
        for(int fail=0;fail<3;fail++){
            DenChecks.Town w=new DenChecks.Town();
            w.climate="taiga";
            Guest p=w.guest();
            p.position=new Point(-2029,210,515);
            Directions.search(p,0,rite);drive(w,p);
            Bearing b=Directions.read(p);
            check(b!=null&&!b.certain&&JARL.equals(b.title)&&!b.lot.isEmpty(),"missing estimate");
            Slot site=slot(w,b.pos.x>>9,b.pos.z>>9,1);
            check(site.key.equals(b.lot)&&site.x==b.pos.x&&site.z==b.pos.z,"not the den");
            check(Regions.choose(w,site,0,false).equals(JARL)||Regions.choose(w,site,0,true).equals(JARL),
                "impossible draw");
            p.tick(10);
            Point placed=b.pos.offset(6,-6).plus(0,-130,0);
            finish(w,b.lot,placed,fail==0?JARL:fail==1?"thor":null);
            p.tick(21);
            Bearing now=Directions.read(p);
            if(fail==0)check(now!=null&&now.certain&&now.pos.equals(placed),"wrong landing");
            else check(now==null,"unbuilt or mismatched shrine retained");
            check(p.pointers.size()==2&&w.surfaces==0,"resolved more than once");
        }
        class Split extends BuildingChecks.TestLand {
            int forecasts;
            final Slot shrine=slot(this,0,0,0),trial=slot(this,0,0,1);
            public String forecast(Point q){forecasts++;return q.x==shrine.x&&q.z==shrine.z?"desert":"taiga";}
        }
        Split s=new Split();
        Regions.Survey survey=s.archive.survey;
        check(survey.estimate(s,s.shrine)==3&&survey.estimate(s,s.trial)==0&&s.forecasts==2,"shared district biome");
        s.archive.global(s.shrine.area).set("school",4);
        check(survey.estimate(s,s.trial)==-1&&s.forecasts==2,"stale school in climate cache");
        class Border extends InterworldChecks.Plane {
            int probes;
            public String forecast(Point q){probes++;return "taiga";}
            public boolean border(Point q){return Math.abs(q.x)<30&&Math.abs(q.z)<30;}
        }
        Border limited=new Border();
        Guest a=limited.guest();
        Slot denied=slot(limited,0,0,1);
        finish(limited,denied.key,denied.pos(75),JARL);
        Directions.search(a,0,rite);drive(limited,a);
        check(limited.probes==0&&!a.data().has("track"),"outside world border");
    }

    private static void delayed(){
        class Remote extends BuildingChecks.TestLand {
            int calls;
            public String forecast(Point q){return ++calls<=9?"desert":"taiga";}
        }
        Remote w=new Remote();
        Guest p=w.guest(),second=w.guest();
        Directions.search(p,0,rite);
        Directions.search(second,0,rite);
        check(w.calls==8&&p.state().directions.searching()&&second.state().directions.searching(),"shared forecast quota");
        Journal.open(second,"map",null);
        click(second,"Остановить поиск");
        drive(w,p);drive(w,second);
        check(Directions.read(p)!=null&&Directions.read(second)==null&&w.calls==10,"resume or cancel");
        check(w.reads==0&&w.surfaces==0,"unknown district forced terrain");
        w.now+=40;
        Directions.search(p,2,null);
        check(p.state().directions.searching(),"empty search ended too soon");
        Directions.pin(p,new Bearing(CENTER,"pin",true));
        drive(w,p);
        check(Directions.read(p).pos.equals(CENTER),"late survey overwrote manual pin");
        w.now+=40;Directions.search(p,2,null);
        drive(w,p);
        check(Directions.read(p).pos.equals(CENTER)&&p.inbox.get(p.inbox.size()-1).contains("4096"),"absent fallback");
    }
    private static void skipped(){
        DenChecks.Town w=new DenChecks.Town();w.climate="taiga";
        Guest p=w.guest(),second=w.guest();
        Directions.search(p,0,rite);drive(w,p);
        Bearing first=Directions.read(p);
        Set<String> blocked=new HashSet<>();
        for(int i=0;i<5;i++){
            Bearing previous=Directions.read(p);
            check(blocked.add(previous.lot),"repeating old terrain");
            Journal.open(p,"map",null);render(p.page);
            if(i==0){
                click(p,"Пропустить и искать дальше");
                check(Directions.read(p).lot.equals(first.lot)&&!p.state().directions.skipping(),"skip on cooldown");
            }
            w.now+=40;
            click(p,"Пропустить и искать дальше");drive(w,p);
            Bearing found=Directions.read(p);
            check(found!=null&&found.title.equals(JARL)&&!blocked.contains(found.lot),"lost target after skipping");
        }
        check(w.forecasts<=6&&w.archive.district(0,0)==null,"skip generated a district");
        Directions.search(second,0,rite);drive(w,second);
        check(Directions.read(second).lot.equals(first.lot),"other player's skips");
        p.language=Language.EN;
        Journal.open(p,"map",null);
        LanguageChecks.validate(p.page,p.lang());render(p.page);
        click(p,"Include skipped sites");
        w.now+=40;Directions.search(p,0,rite);drive(w,p);
        check(Directions.read(p).lot.equals(first.lot),"forgotten skip still ignored");
        w.now+=40;Directions.search(p,0,null);drive(w,p);
        Bearing any=Directions.read(p);
        check(any.region()==0,"missing district");
        w.now+=40;
        Journal.open(p,"map",null);click(p,"Skip and search farther");drive(w,p);
        check(!any.lot.equals(Directions.read(p).lot)&&Directions.read(p).region()==0,"district skip");
        w.now+=40;
        Journal.open(p,"map",null);
        Directions.pin(p,new Bearing(CENTER,"pin",true));
        click(p,"Skip and search farther");
        check(Directions.read(p).pos.equals(CENTER),"stale skip replaced newer marker");
        p.logout();
        check(!p.state().directions.skipping(),"skip retained between logins");
        finish(w,first.lot,first.pos,JARL);
        w.now+=40;Directions.search(p,0,rite);
        check(Directions.read(p).certain,"newly completed site");
        w.archive.read(w.archive.snapshot());
        w.now+=40;Directions.search(p,0,rite);
        check(Directions.read(p).certain,"lost lookup index over restart");
        w.archive.remove(first.lot);
        w.now+=40;Directions.search(p,0,rite);drive(w,p);
        check(!Directions.read(p).certain,"removed district lot pointed at moved altar");
    }
    private static void fairness(){
        DenChecks.Town w=new DenChecks.Town();w.climate="ocean";
        Guest[] group=new Guest[32];
        int[] first=new int[group.length];
        int[] count=new int[group.length];
        int largestDelay=0;
        for(int i=0;i<group.length;i++){
            Guest p=group[i]=w.guest();
            p.position=new Point(-160000+i*10000,70,0);
            Directions.search(p,0,null);
        }
        check(w.forecasts==8,"first forecast burst");
        group[3].logout();
        int tick;
        for(tick=1;tick<=1000;tick++){
            w.now++;
            int before=w.forecasts;
            boolean done=true;
            for(int i=0;i<group.length;i++){
                Guest p=group[i];
                if(!p.state().directions.searching())continue;
                done=false;
                int n=w.forecasts;
                p.state().directions.tick(p,p.state(),w.now);
                if(w.forecasts!=n){
                    count[i]+=w.forecasts-n;
                    if(first[i]==0)first[i]=tick;
                    largestDelay=Math.max(largestDelay,first[i]);
                }
            }
            check(w.forecasts-before<=8,"shared limit exceeded");
            if(done)break;
        }
        check(tick<1000&&largestDelay<=4,"unfair queue");
        for(int i=0;i<group.length;i++){
            Guest p=group[i];
            if(i==3)check(p.inbox.isEmpty()&&count[i]==0,"logout retained a queue entry");
            else check(count[i]>180&&p.inbox.size()==1&&p.inbox.get(0).contains("4096"),"premature timeout "+i);
        }
        check(w.reads==0&&w.surfaces==0,"queue requested terrain");
    }
    private static void all(){
        int n=0;
        for(Rite r:Content.RITES.values()){
            if(r.finale())continue;
            DenChecks.Town w=new DenChecks.Town();
            Guest p=w.guest();
            int school=r.kind.group;
            w.climate=new String[]{"taiga","swamp","cherry","desert","plains"}[school];
            Directions.search(p,school,r);drive(w,p);
            Bearing guess=Directions.read(p);
            check(guess!=null&&!guess.certain&&guess.title.equals(r.kind.id),"forecast "+r.kind.id);
            Slot q=slot(w,guess.pos.x>>9,guess.pos.z>>9,r.mini()?1:0);
            check(q.key.equals(guess.lot)&&(Regions.choose(w,q,school,true).equals(r.kind.id)||
                Regions.choose(w,q,school,false).equals(r.kind.id)),"rite not in terrain draw "+r.kind.id);
            check(w.surfaces==0&&w.reads==0&&guess.pos.distanceSq(p.pos())<=4096L*4096,"map forced terrain or too far");
            n++;
        }
        check(n==40,"surface encounters");
    }
    private static void client(){
        Point q=new Point(-228,64,412);
        for(boolean certain:new boolean[]{false,true}){
            Bearing b=Directions.decode(Directions.encode(new Bearing(q,JARL,certain)));
            check(b.certain==certain&&b.title.equals(JARL)&&b.pos.x==q.x&&b.pos.z==q.z,"route encoding");
            Compass c=new Compass();c.set(b);
            for(boolean en:new boolean[]{false,true})for(int width:new int[]{256,320,427,550,854}){
                GaugeChecks.Screen out=new GaugeChecks.Screen();
                out.w=width;out.english=en;
                for(int n=0;n<16;n++){
                    double a=Math.PI*n/8;
                    check(Compass.angle(-Math.sin(a),Math.cos(a),0)==n,"world heading "+n);
                    check(Compass.angle(0,20,3600-n*22.5)==n,"camera heading "+n);
                    c.draw(out,width,en,q.x+.5,q.z-25.5,-n*22.5);
                }
                c.draw(out,width,en,q.x+.5,q.z+.5,1);
                check(out.textures.size()==17,"rose incomplete at "+width+" "+out.textures.size());
            }
        }
        for(byte[] malformed:new byte[][]{{},{1},{6,0},{6,0,0,0,0,0,0,0,0,0,0,0},new byte[120]}){
            try{Directions.decode(malformed);throw new AssertionError("accepted malformed pointer");}
            catch(IllegalArgumentException expected){}
        }
    }
    public static void main(String[] args){
        locations();forecasts();delayed();skipped();fairness();all();client();
        System.out.println("Directions PASS 40 targeted encounters, 16 bearings, 32 simultaneous surveys, shared budget, shifted sites, portals, cancellation and reload");
    }
}
