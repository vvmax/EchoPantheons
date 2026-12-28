package dev.echopantheons;

import java.util.*;
import static dev.echopantheons.SandboxWorld.*;
import dev.echopantheons.Archive.*;
import dev.echopantheons.Encounter.State;

public final class EncounterChecks implements Life.Body {
    final SandboxWorld world=new SandboxWorld();
    final Guest p=world.guest();
    final Roster.Kind kind;
    final Battle battle;
    final Life life=new Life();
    Site s;
    float hp,max;
    boolean recalled;
    EncounterChecks(String id){
        kind=Roster.ALL.get(id);battle=new Battle(kind);
        hp=max=Math.min(1000,kind.hp);
        s=RitualChecks.prepare(world,p,id);
        Ritual.begin(p,s);
        check(s.active(),id);
        life.token=s.get("active");
    }
    private final String entityId=UUID.randomUUID().toString();
    public String uid(){return entityId;}
    public double x(){return CENTER.x+.5;}
    public double y(){return CENTER.y+1;}
    public double z(){return CENTER.z+.5;}
    public float nativeHealth(){return hp;}
    public void applyHealth(float h){hp=h;}
    public float nativeLimit(){return max;}
    public void baseHealth(double h){max=(float)h;}
    public void recall(Point origin){recalled=true;}
    void hit(Guest source,float logical){
        float n=life.impact(world,this,battle,source,logical);
        hp=Math.max(0,hp-n);
        if(hp<=0)life.finish(world,this,source);
        life.applied(this);
    }
    State step(){
        world.now++;
        return life.tick(world,kind,this);
    }
    void warm(){
        for(int i=0;i<100;i++)check(step()==State.PREPARING,"grace");
        check(step()==State.READY,"never ready");
    }
    void group(){
        check(step()==State.PREPARING&&max==320,"solo");
        hit(p,50);
        check(hp==max,"preparation hit");
        for(int i=1;i<100;i++)step();
        hit(p,80);check(hp==240,"early");
        Guest two=world.guest();
        hit(two,24);check(max==480&&hp==336,"two");
        Guest three=world.guest();
        hit(three,0);check(max==640&&hp==448,"three");
        world.players.remove(three);
        for(int i=0;i<15;i++)step();
        check(max==640&&hp==448,"left");
        Guest four=world.guest(),five=world.guest(),six=world.guest(),seven=world.guest(),eight=world.guest();
        Guest nine=world.guest(),ten=world.guest(),spectator=world.guest(),builder=world.guest();
        spectator.observer=true;builder.creative=true;
        for(int i=0;i<15;i++)step();
        Encounter f=life.fight;
        check(max==1000&&f.health()==1440&&Math.abs(hp-700)<.001,"HP cap");
        check(!f.accepts(spectator.id)&&!f.accepts(builder.id),"spectator");
        f.heal(four.id,four.id,20); // self healing is not contribution
        f.heal(five.id,p.id,8);
        f.block(six.id,9.999);
        f.helper(seven.id);f.helper(seven.id);
        f.objective(eight.id);
        f.block(nine.id,10);
        f.damage(ten.id,3.19);
        two.dead=true;
        Encounter.onDeath(two);
        world.players.remove(two);
        for(int i=0;i<36;i++){p.items[i]="stone";p.counts[i]=64;}
        life.saved();
        world.archive.read(world.archive.snapshot());
        s=world.archive.site(CENTER);life.fight=null;
        step();
        check(f!=life.fight&&!f.living()&&s.active(),"stale fight");
        Life other=new Life();other.token=life.token;
        Life.Body impostor=new Life.Body(){
            public float nativeHealth(){return 1;}
            public float nativeLimit(){return 1;}
            public void applyHealth(float h){throw new AssertionError("clone changed HP");}
            public void baseHealth(double h){throw new AssertionError("clone attached");}
            public double x(){return CENTER.x+.5;}
            public double y(){return CENTER.y;}
            public double z(){return CENTER.z+.5;}
            public void recall(Point origin){throw new AssertionError("copy recalled");}
        };
        check(other.tick(world,kind,impostor)==State.CLOSED&&other.fight==null,"clone joined a match");
        check(other.impact(world,impostor,battle,p,40)==0,"clone was vulnerable");
        other.cancel(world,impostor);
        check(life.fight.living()&&s.active(),"clone cancelled live match");
        other=new Life();other.token=life.token;
        hit(p,144);check(Math.abs(hp-600)<.001,"conversion");
        hit(p,1000);check(hp==0&&!s.active(),"victory");
        life.finish(world,this,p);
        check(p.data().pending("thor_seal")==1&&p.data().pending("mjolnir_shard")==1,"full");
        check(two.data().pending("thor_seal")==1,"death offline");
        check(five.data().defeated("thor")&&seven.data().defeated("thor")&&eight.data().defeated("thor")&&nine.data().defeated("thor"),"contributor");
        for(Guest g:new Guest[]{three,four,six,ten,spectator,builder})
            check(!g.data().defeated("thor"),"unqualified rewarded");
        check(other.tick(world,kind,this)==State.CLOSED,"duplicate");
        p.take(35,64);
        check(p.data().claim(p,"thor_seal")==1&&p.data().claim(p,"thor_seal")==0,"claim");
        check(world.archive.existing("fight."+life.token)==null,"leaked record");
    }
    void failures(){
        Guest q=world.guest();
        warm();
        check(life.fight.group()==2&&life.fight.health()==162,"mini scale");
        check(life.fight.step(world,x()+54,y(),z())==State.RETURN,"escape");
        hit(q,30);
        world.level=0;
        check(step()==State.CLOSED&&!s.active()&&s.time("ready")==world.now+1200,"peaceful");
        check(!q.data().defeated(kind.id),"peaceful loot");
    }
    void abandonment(){
        warm();hit(p,50);
        world.players.clear();
        for(int i=0;i<1220;i++)step();
        check(!s.active()&&!p.data().defeated(kind.id),"abandonment");
    }
    private static void watch(){
        class Scene extends BuildingChecks.TestLand {
            int searches;
            boolean found,hidden;
            int missing=Integer.MIN_VALUE;
            String who="";
            public boolean ready(int x,int z){return (x>>4)!=missing;}
            public boolean actorsReady(int x,int z){return ready(x,z)&&!(hidden&&(x>>4)==-1);}
            public boolean actorExists(Point center,int radius,String token,String uid){
                check(radius<=30&&radius>0,"invalid spatial query");
                check(token.equals(archive.site(CENTER).get("active")),"wrong encounter");
                check(uid.equals(who),"wrong actor");
                searches++;return found;
            }
            void advance(int count){
                for(int i=0;i<count;i++)archive.watch.tick(this,++now);
            }
        }
        Scene w=new Scene();
        Guest p=w.guest();
        Site site=RitualChecks.prepare(w,p,"odin");
        Ritual.begin(p,site);
        String token=site.get("active");
        Encounter encounter=Encounter.resume(w,token);
        w.who=UUID.randomUUID().toString();
        check(encounter.bind(w.who)&&encounter.join(p),"actor identity");
        encounter.damage(p.id(),500);
        w.archive.read(w.archive.snapshot());
        site=w.archive.site(CENTER);
        w.missing=-1;
        w.advance(50000);
        check(w.searches==0&&site.active(),"world loaded a sleeping battle");
        w.hidden=true;w.missing=Integer.MIN_VALUE;w.advance(1200);
        check(w.searches==0&&site.active(),"block loading preceded the entity sections");
        w.hidden=false;w.found=true;w.advance(400);
        check(w.searches>=2&&w.searches<=5&&site.active(),"removed stationary actor or expensive scans");
        w.found=false;
        int n=w.searches;
        for(int i=0;i<120&&w.searches==n;i++)w.advance(1);
        w.advance(45);
        check(w.searches==n+1&&site.active(),"no confirmation delay");
        encounter=Encounter.resume(w,token);
        encounter.step(w,CENTER.x,CENTER.y,CENTER.z);
        w.advance(170);
        check(w.searches==n+1&&site.active(),"ignored new heartbeat");
        w.advance(60);check(site.active(),"second grace too short");
        w.missing=-1;w.advance(250);
        check(site.active()&&w.searches==n+2,"closed while sleeping");
        w.missing=Integer.MIN_VALUE;
        w.advance(60);check(site.active(),"grace lost on load");
        w.advance(80);
        check(!site.active()&&site.time("ready")>w.now&&site.attuned(),"altar did not recover");
        check(!p.data().has("encounter")&&!p.data().defeated("odin")&&p.count("odin_seal")==0,"false win");
        check(w.archive.existing("fight."+token)==null,"orphan receipt");
        int searches=w.searches;
        w.advance(2000);check(w.searches==searches,"finished match still scanned");
        site.set("active",UUID.randomUUID().toString());
        w.archive.read(w.archive.snapshot());w.who="";w.advance(160);
        check(!w.archive.site(CENTER).active(),"missing record blocked altar");
        site=w.archive.site(CENTER);site.set("type","nameless");site.set("arena",2);
        site.set("active",UUID.randomUUID().toString());
        w.archive.read(w.archive.snapshot());w.advance(160);
        check(!w.archive.site(CENTER).active(),"dangling final portal");
    }
    static void delivery(){
        SandboxWorld w=new SandboxWorld();
        Guest p=new Guest(w){
            boolean nested;
            @Override public int give(String id,int count,String tag){
                check(!nested,"re-entrant delivery");
                nested=true;
                if(id.equals("star_shard")){
                    check(data().claim(this,id)==0,"repeated claim");
                    data().owe(id,1);
                    count=Math.min(2,count);
                }else if(id.equals("pantheon_altar")){
                    check(!data().collect(this,tag),"duplicate parcel");
                }
                nested=false;
                return super.give(id,count,tag);
            }
        };
        Profile d=p.data();
        Guest other=w.guest();
        d.owe("star_shard",4);
        check(d.claim(other,"star_shard")==0,"wrong owner");
        p.observer=true;
        check(d.claim(p,"star_shard")==0,"spectator");
        p.observer=false;
        check(d.claim(p,"star_shard")==2&&d.pending("star_shard")==3,"lost concurrent grant");
        check(p.count("star_shard")==2,"extra shards");
        String receipt="shrine."+UUID.randomUUID();
        String tag=receipt+"|odin|4";
        w.archive.global(receipt).set("type","odin");
        w.archive.global(receipt).set("seals",4);
        d.set("recovery."+receipt,tag);
        check(!d.collect(other,tag)&&d.collect(p,tag)&&!d.collect(p,tag),"parcel ownership");
        check(Collections.frequency(Arrays.asList(p.tags),tag)==1,"one parcel");
    }
    private static void profiles(){
        int[] writes={0};
        Archive a=new Archive(()->writes[0]++);
        UUID first=new UUID(4,4),other=new UUID(5,5); // same hash, different identities
        Profile p=a.profile(first);
        check(p!=a.profile(other)&&p==a.profile(new UUID(4,4)),"UUID profile identity");
        check(writes[0]==0&&a.snapshot().isEmpty(),"reading an empty profile writes progress");
        p.owe("iron_ingot",3);
        check(writes[0]==1&&a.profile(other).pending("iron_ingot")==0,"cross-account debt");
        Map<String,String> before=a.snapshot();
        a.read(before);
        check(a.profile(first)!=p&&a.profile(first).pending("iron_ingot")==3,"stale profile after reload");
        check(a.snapshot().equals(before)&&writes[0]==1,"reload mutated a record");
        a.read(Collections.emptyMap());
        check(a.profile(first).pending("iron_ingot")==0,"forgotten debt survived");
    }
    public static void main(String[] args){
        profiles();delivery();watch();
        new EncounterChecks("thor").group();
        new EncounterChecks("draugr_jarl").failures();
        new EncounterChecks("zeus").abandonment();
        System.out.println("Encounter OK: 1–10 participants, native cap, grace, contribution, death, reload, cancellation");
    }
}
