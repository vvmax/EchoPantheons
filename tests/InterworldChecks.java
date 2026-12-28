package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import static dev.echopantheons.Observatory.*;
import static dev.echopantheons.SandboxWorld.*;

public final class InterworldChecks {
    static class Plane extends SandboxWorld implements Transit {
        Plane far;
        int writes,peak,requests,retired;
        boolean sleeping,denied,blocked,hidden;
        public Archive archive(){return interworld?far.archive:archive;}
        public long seed(){return 8;}
        public String climate(Point q){return "";}
        public boolean container(Point q){return false;}
        public boolean stock(Point q,Map<String,Integer> items){return false;}
        public boolean ready(int x,int z){return !sleeping;}
        public boolean actorsReady(int x,int z){
            return ready(x,z)&&!(hidden&&x==origin(0).x+16&&z==origin(0).z);
        }
        public int surface(int x,int z){return CENTER.y;}
        public boolean set(int x,int y,int z,String id,int mode){
            if(blocked)return false;
            writes++;
            return super.set(x,y,z,id,mode);
        }
        public List<Pilgrim> players(){return new ArrayList<>(players);}
        public Transit other(int dim,boolean start){return dim==dimension()?this:far;}
        public Point spawnPoint(){return CENTER.offset(85,85);}
        public boolean request(Point point,int radius){requests++;return !denied;}
        public void release(Point point,int radius){retired++;}
        public boolean border(Point p){return true;}
        public boolean cross(Pilgrim passenger,Point to,float yaw,float pitch){
            Guest p=(Guest)passenger;
            check(!sleeping&&at(to).equals("air")&&solid(to.plus(0,-1,0)),"safe destination "+to);
            p.world.players.remove(p);p.world=this;p.position=to;players.add(p);return true;
        }
        public Arrival summon(Site s,Point spawn,UUID token,Pilgrim owner){
            return interworld?super.summon(s,spawn,token,owner):archive.gates.open(this,s,token,owner);
        }
        void tick(int n){
            for(int i=0;i<n;i++){
                ++now;far.now=now;
                far.writes=0;Passages.end(this);
                far.peak=Math.max(far.peak,far.writes);
                check(far.writes<=Passages.WRITES,"world tick budget");
            }
        }
        void reload(){archive.read(archive.snapshot());}
        void waitForRoom(int n){
            for(int j=0;j<800;j++){
                Row r=Passages.hall(archive,n);
                if(r!=null&&r.has("open"))return;
                tick(1);
            }
            throw new AssertionError("Hall "+n+" did not open.");
        }
    }
    static Plane setup(){
        Plane root=new Plane();
        root.far=new Plane();root.far.far=root;root.far.interworld=true;return root;
    }
    static Site start(Plane root,Guest p){
        Site site=RitualChecks.prepare(root,p,"nameless");
        String status=Ritual.begin(p,site);
        check(site.active()&&p.count("mythic_offering")==0,status);
        return site;
    }
    static void map(){
        Set<Point> seen=new HashSet<>();
        for(Observatory.Cell cell:plan()){
            Point d=cell.offset;
            check(seen.add(d),"overlap");
            check(Math.abs(d.x)<=22&&Math.abs(d.z)<=22,"oversized plan");
        }
        for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++)
            check(seen.contains(new Point(x,-1,z)),"gap in the floor");
        for(int i=0;i<COUNT;i++)
            for(int j=0;j<i;j++)check(origin(i).distanceSq(origin(j))>=65536,"room spacing");
    }
    static void cross(){
        Plane root=setup(),w=root.far;Guest p=root.guest();Site s=start(root,p);
        Point c=origin(0);String key=s.get("active");
        w.hidden=true;
        root.tick(180);Passages.enter(p,s);
        check(p.world==root&&w.peak==0&&!Passages.hall(root.archive,0).has("open"),"neighbors still loading entities");
        w.hidden=false;
        root.tick(30);Passages.enter(p,s);check(p.world==root,"no early admission");
        root.reload();s=root.archive.site(CENTER);
        root.waitForRoom(0);Passages.enter(p,s);check(p.world==w&&p.position.equals(pad(c)),"arrival");
        check(w.mode(pillar(c,1))==2&&w.mode(pillar(c,4))==5,"schools");
        Journal.block(p,gate(c));root.tick(1);
        check(p.world==root&&!p.data().has("passage")&&s.active(),"preparation exit");
        Passages.enter(p,s);p.position=c.plus(0,-2,0);root.tick(1);
        check(p.position.equals(pad(c)),"rescue");
        p.position=c.plus(0,-3,0);root.tick(1);
        check(p.world==root&&s.active(),"no second fall during rescue cooldown");
        Passages.enter(p,s);p.position=c.offset(0,2);check(Journal.block(p,c),"heart");
        Encounter encounter=Encounter.resume(w,key);
        check(encounter!=null&&encounter.accepts(p.id())&&w.alive==1,"one encounter");
        Guest outside=w.guest();outside.position=c;
        check(!encounter.join(outside),"transit ticket required");w.players.remove(outside);
        check(!Journal.block(p,gate(c)),"no remote gate");
        root.reload();encounter=Encounter.resume(w,key);s=root.archive.site(CENTER);
        Journal.block(p,c);check(w.alive==1&&encounter!=null,"reload");
        encounter.objective(p.id());check(encounter.finish(w,true),"victory");
        check(p.count("star_shard")==4&&!s.active()&&p.data().has("heavens"),"winnings");
        p.position=pad(c);root.place(s.pos,"air",0);
        Journal.block(p,gate(c));root.tick(1);
        check(p.world==root&&p.position.equals(root.spawnPoint()),"lost home");
        root.tick(12);check(w.retired==1&&Passages.free(root)==0,"release lease");
    }
    static void occupied(){
        Plane root=setup(),w=root.far;Guest p=root.guest();Site altar=start(root,p);
        Point c=origin(0);root.waitForRoom(0);Passages.enter(p,altar);p.position=c.offset(0,2);
        Guest first=null;
        for(int[] d:Blueprint.CARDINAL){
            Guest visitor=w.guest();visitor.position=c.offset(3*d[0],3*d[1]);
            if(first==null)first=visitor;
        }
        Journal.block(p,c);
        check(w.attempts==0&&altar.active()&&p.data().pending("mythic_offering")==0,"crowd spent gate");
        first.position=c.offset(7,3);Journal.block(p,c);
        check(w.attempts==1&&w.alive==1&&Encounter.resume(w,altar.get("active"))!=null,"freed landing");
    }
    static void failure(){
        for(int mode=0;mode<5;mode++){
            Plane root=setup(),w=root.far;Guest p=root.guest();
            Site s=RitualChecks.prepare(root,p,"nameless");
            if(mode==0)w.denied=true;
            Ritual.begin(p,s);
            if(mode==0){check(!s.active()&&p.count("mythic_offering")==5,"reservation unavailable");continue;}
            if(mode==1)w.blocked=true;
            if(mode==2)w.sleeping=true;
            if(mode==3)w.place(origin(0).plus(0,-1,0),"chest",0);
            if(mode==4){
                root.waitForRoom(0);Passages.enter(p,s);p.position=origin(0).offset(1,0);
                w.fail=true;Journal.block(p,origin(0));Journal.block(p,origin(0));
            }
            root.tick(1400);root.reload();root.tick(20);
            check(!root.archive.site(CENTER).active()&&root.archive.site(CENTER).attuned(),"unlocked "+mode);
            check(p.data().pending("mythic_offering")==5,"refund "+mode);p.data().claim(p,"mythic_offering");
            check(p.count("mythic_offering")==5,"refund once "+mode);
            check(Passages.free(root)==0,"leaked "+mode);
            if(mode==3)check(w.at(origin(0).plus(0,-1,0)).equals("chest"),"protected tile");
        }
    }
    static void simultaneous(){
        Plane root=setup(),w=root.far;Guest p=root.guest();
        for(int i=0;i<5;i++){
            Site s=root.archive.register(CENTER.offset(118*i,0));s.set("type","nameless");
            root.place(s.pos,s.scheme().controller,5);
            UUID key=UUID.randomUUID();s.set("active",key.toString());
            Realm.Arrival gate=root.archive.gates.open(root,s,key,p);
            check((i==4)==(gate==null),"capacity");
        }
        check(Passages.free(root)<0,"capacity reached");
        root.tick(100);root.reload();
        root.waitForRoom(3);for(int i=0;i<4;i++)root.waitForRoom(i);
        check(w.peak<=Passages.WRITES,"all slots shared write cap");
        root.tick(Passages.LOBBY+40);check(w.retired==4&&p.data().pending("mythic_offering")==0,"voluntary expiry");
        System.out.println("Interworld PASS "+plan().length+" cells, four arenas, max "+w.peak+" writes in one tick");
    }
    static void abandonedBattle(){
        Plane root=setup(),w=root.far;Guest p=root.guest(),ally=root.guest();
        Site s=start(root,p);String key=s.get("active");
        root.waitForRoom(0);
        Passages.enter(p,s);Passages.enter(ally,s);
        Point c=origin(0);p.position=c.offset(0,2);ally.position=c.offset(1,2);
        check(Journal.block(p,c),"battle start");
        Encounter encounter=Encounter.resume(w,key);
        check(encounter!=null&&encounter.accepts(p.id())&&encounter.accepts(ally.id()),"both registered");
        encounter.objective(p.id());
        w.players.remove(p);w.players.remove(ally);
        String newer=UUID.randomUUID().toString();
        ally.data().set("encounter",newer);
        root.reload();root.tick(Passages.TIMEOUT+35);
        check(!p.data().has("encounter")&&ally.data().get("encounter").equals(newer),"expire only the old party");
        check(!p.data().defeated("nameless")&&p.data().pending("mythic_offering")==0,"combat timeout rewards");
        check(!root.archive.site(CENTER).active()&&root.archive.existing("fight."+key)==null,"released fight");
        check(Passages.free(root)==0,"abandoned battle lease");
        root.reload();w.players.add(p);root.tick(1);
        check(p.world==root&&!p.data().has("hall")&&!p.data().has("return"),"late reconnect after closing");
    }
    static void respawn(){
        Plane root=setup(),w=root.far;Guest p=root.guest(),ally=root.guest();
        Site s=start(root,p);root.waitForRoom(0);Passages.enter(p,s);Passages.enter(ally,s);
        Point c=origin(0);p.position=c.offset(0,2);ally.position=c.offset(1,2);
        Journal.block(p,c);
        String key=s.get("active");Encounter fight=Encounter.resume(w,key);
        check(fight!=null&&fight.accepts(p.id())&&fight.accepts(ally.id()),"respawn participants");
        fight.objective(p.id());fight.objective(ally.id());
        check(Recovery.deposit(p,"mjolnir","My hammer",1,"mjolnir|original"),"personal cache");
        p.dead=true;Encounter.onDeath(p);p.logout();w.players.remove(p);
        root.reload();root.tick(1);
        p.world=root;p.position=CENTER.offset(1,1);p.dead=false;root.players.add(p);
        p.state().tick(p);
        check(!p.data().has("hall")&&!p.data().has("passage")&&!p.data().has("return")
                &&!p.data().has("encounter"),"respawned without using the gate");
        fight=Encounter.resume(w,key);
        check(fight!=null&&fight.qualified(p.id())&&fight.finish(w,true),"respawn contribution");
        check(p.data().pending("star_shard")==4&&ally.count("star_shard")==4,"death grace");
        root.reload();
        Recovery.retrieve(p,0);Recovery.retrieve(p,0);
        int hammers=0;
        for(int i=0;i<36;i++)if(p.key(i).equals("mjolnir")){
            check(p.tag(i).equals("original"),"lost native item tag");
            hammers+=p.amount(i);
        }
        check(Recovery.count(p.data())==0&&hammers==1,"single recovered hammer");
        check(p.data().claim(p,"star_shard")==4&&p.data().claim(p,"star_shard")==0,"single reward");
    }
    static void rematch(){
        Plane root=setup(),w=root.far;Guest p=root.guest();Site s=start(root,p);
        Point c=origin(0);String previous="";
        for(int run=1;run<=2;run++){
            if(run==2)s=RitualChecks.repeat(root,p,s,previous);
            String key=s.get("active");
            check(!key.equals(previous)&&s.number("arena")==1,"stale hall");
            previous=key;
            root.waitForRoom(0);
            for(int i=0;i<5;i++)check(w.mode(pillar(c,i))==i+1,"stale sign "+i);
            Passages.enter(p,s);p.position=c.offset(0,2);
            check(p.world==w&&Journal.block(p,c),"sign on return");
            Encounter fight=Encounter.resume(w,key);
            check(fight!=null&&fight.accepts(p.id())&&!fight.qualified(p.id()),"old final credit");
            for(int i=0;i<5;i++)w.place(pillar(c,i),PYLON,6);
            fight.objective(p.id());
            check(fight.finish(w,true)&&!fight.finish(w,true),"final rematch reward");
            check(s.time("ready")==root.now+s.rite().cooldown()&&p.data().has("heavens"),"final cooldown");
            check(p.data().number("victory.nameless")==run&&p.count("star_shard")==4,"repeat prize");
            p.position=pad(c);Journal.block(p,gate(c));root.tick(12);
            check(p.world==root&&Passages.free(root)==0&&w.retired==run,"repeat exit");
        }
    }
    static void offline(){
        Plane root=setup(),w=root.far;Guest p=root.guest();Site s=start(root,p);
        root.waitForRoom(0);Passages.enter(p,s);w.players.remove(p);
        root.tick(Passages.TIMEOUT+35);check(Passages.free(root)==0&&!s.active(),"abandoned room");
        root.reload();root.archive.global("hall.0").set("key",UUID.randomUUID().toString());
        w.players.add(p);Passages.traveler(p);
        check(p.world==root&&p.distance(CENTER)<16,"traveler cannot rejoin another party's copy");
        p.data().set("encounter",UUID.randomUUID().toString());
        p.state().tick(p);
        check(!p.data().has("encounter"),"missing participation record on reconnect");
    }
    public static void main(String[] args){map();cross();rematch();occupied();failure();offline();abandonedBattle();respawn();simultaneous();}
}
