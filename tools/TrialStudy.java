package dev.echopantheons;

import dev.echopantheons.Archive.Site;
import dev.echopantheons.InterworldChecks.Plane;
import java.lang.management.ManagementFactory;
import java.util.*;
import static dev.echopantheons.SandboxWorld.*;
import static java.lang.Math.*;

/**
 * Run manually (see docs/BUILD.md). Provides two different views of the
 * production simulation. No frame rate, navigation, socket or human estimates.
 * The players stay alive. Their motion and retaliations follow fixed scripts.
 */
public final class TrialStudy {
    private TrialStudy(){}
    private static final class Participant extends Guest {
        final UUID stable;
        long bytes;
        double offsetX,offsetZ;
        public double x(){return super.x()+offsetX;}
        public double z(){return super.z()+offsetZ;}
        void at(double px,double pz,int y){
            position=new Point((int)floor(px),y,(int)floor(pz));
            offsetX=px-(position.x+.5);offsetZ=pz-(position.z+.5);
        }
        Participant(SandboxWorld w,int i){
            super(w);stable=new UUID(8,i);
            w.players.add(this);
        }
        public UUID id(){return stable;}
        void meter(byte[] packet){bytes+=packet.length;}
        public void overlay(String s){}
        public void notice(String s){}
    }
    private static final class Arena extends Duel implements Life.Body {
        final Life life=new Life();
        final Participant[] team;
        final Plane home;
        final Point center;
        final String name;
        int ticks,open,casts,hitsTaken,hitsDealt,high,packets,recalls,largestSave;
        int rechallenge,pylonTick,visited;
        long bytes;
        float hp=1000,max=1000;
        boolean done;

        Arena(String id,int people,int remote){
            this(id,people,remote,id.equals("nameless")?InterworldChecks.setup():null);
        }
        Arena(String id,int people,int remote,Plane root){
            this(id,remote,root,party(root,people));
        }
        private static Participant[] party(Plane root,int people){
            SandboxWorld w=root==null?new SandboxWorld():root;
            Participant[] result=new Participant[people];
            for(int i=0;i<people;i++)result[i]=new Participant(w,i+1);
            if(root!=null){
                Point where=Observatory.origin(0);
                Site altar=InterworldChecks.start(root,result[0]);
                root.waitForRoom(0);
                for(Participant q:result){
                    q.position=CENTER.offset(1,1);
                    Passages.enter(q,altar);
                    check(q.world==root.far,"arrive");
                    q.position=where.offset(0,2);
                }
                check(Journal.block(result[0],where),"use sign");
            }
            return result;
        }
        Arena(String id,int remote,Plane root,Participant[] members){
            super(id,members[0].world);
            home=root;name=id;team=members;
            Participant player=members[0];
            Site altar;
            if(home!=null){
                center=Observatory.origin(0);
                altar=home.archive.site(CENTER);
            }else{
                center=CENTER;
                altar=RitualChecks.prepare(world,player,id);
                for(int i=1;i<team.length;i++)if(altar.rite().has("oath"))
                    Ritual.swear(team[i],altar,altar.number("oath")-1);
                Ritual.begin(player,altar);
            }
            check(altar.active(),id+" start");
            life.token=altar.get("active");
            x=center.x+.5;y=center.y+1;z=center.z+.5;
            for(int i=0;i<team.length;i++){
                team[i].position=center.offset(2+i%4,i/4);
                team[i].life=10000;
            }
            for(int i=0;i<remote;i++)new Participant(world,i+100).position=center.offset(350+i,180);
            for(int i=0;i<100;i++){
                time();
                check(life.tick(world,b.kind,this)==Encounter.State.PREPARING,"warmup");
            }
            fight=life.fight;
            check(!fight.preparing()&&fight.people()==people(),id+" party "+fight.people());
            day=world.day()<12000;
        }
        int people(){return team.length;}
        void time(){
            if(home==null)world.now++;
            else home.tick(1);
        }
        public void recall(Point origin){
            recalls++;
            x=center.x+.5;y=center.y+1;z=center.z+.5;
            b.cancel(this);
        }
        public float nativeHealth(){return hp;}
        public float nativeLimit(){return max;}
        public void baseHealth(double h){max=(float)h;}
        public void applyHealth(float h){hp=h;}
        public double healthRatio(){return hp/max;}
        public void healSelf(float n){hp=min(max,hp+(float)(n*max/life.displayMax()));}
        public void strike(Object player,Roster.Move m,double a,double v,int power){
            hitsTaken++;
            super.strike(player,m,a,v,power);
        }
        public boolean visible(Object player,Cue c){return Sight.clear(world,c,(Hero)player);}
        public boolean exposed(Object player,Cue c){return !Sight.shelter((Hero)player);}
        public void caption(String text){}
        public void sync(Cue c){
            if(c==null)return;
            int n=c.encode().length(); // base64, one octet per character
            bytes+=n;packets++;high=max(high,n);
            if(c.action<Cue.PHASE&&b.clock()==-c.wind)casts++;
        }
        void finishStudy(){
            life.finish(world,this,team[0]);
            done=true;
            check(team[0].data().defeated(name),name+" missing reward");
        }
        void hit(){
            Hero actor=team[0];
            if(b.defend(this,actor,actor))return;
            float amount=life.impact(world,this,b,actor,7);
            if(amount<=0)return;
            hitsDealt++;
            hp=home==null?max(0,hp-amount):Finale.clamp(fight,hp-amount,max);
            life.applied(this);
            if(hp<=0)finishStudy();
            else b.wounded(this,actor);
        }
        // Each transfer consumes 60 ticks. The arrival and 32 ticks of use
        // drive the actual pylon interaction, including its movement check.
        private boolean restoreSign(){
            if(home==null||!fight.record.has("erased")||visited==5)return false;
            pylonTick++;
            if(pylonTick<=60)return true;
            Point post=Observatory.pillar(center,visited);
            Participant q=team[0];
            Point stance=post.offset(2,0);
            q.at(stance.x+.5,stance.z+.5,stance.y);
            if((pylonTick-61)%4==0)check(Journal.block(q,post),"reach sign");
            if(pylonTick==93){
                check((fight.record.number("signs")&1<<visited)!=0,"unlit "+visited);
                visited++;pylonTick=0;
            }
            return true;
        }
        // A flat-floor trajectory, without vanilla pathfinding. Alternate
        // melee and retreat. The input thread never bypasses control effects.
        void steer(Participant q,int i,boolean measuring){
            double radius=measuring?2+(ticks/43+i)%7:b.busy()&&!b.transitioning()?5:2;
            double a=6.283185307179586*i/team.length+(ticks/80)*.8;
            // Keep the scripted target identical on 8 and 25. One ulp at a
            // three-block reach boundary can change an entire melee sequence.
            double tx=x+StrictMath.cos(a)*radius,tz=z+StrictMath.sin(a)*radius;
            double u=tx-center.x-.5,v=tz-center.z-.5;
            double scale=min(1,(fight.radius()-1)/max(1,hypot(u,v)));
            tx=center.x+.5+u*scale;tz=center.z+.5+v*scale;
            Condition state=q.state();
            if(state.root<=world.now&&state.stone<=world.now){
                double length=hypot(tx-q.x(),tz-q.z());
                double step=min(1,max(0,1+q.delta)*.22/max(.001,length));
                q.at(q.x()+step*(tx-q.x()),q.z()+step*(tz-q.z()),center.y);
            }
            double d=max(.001,hypot(x-q.x(),z-q.z()));
            q.lx=(x-q.x())/d;q.lz=(z-q.z())/d;
        }
        private void challenge(int gap){
            Participant q=team[0];
            if(b.busy()||q.state().stone>world.now||q.state().root>world.now||
                    abs(y-q.y())>2.8||hypot(q.x()-x,q.z()-z)>3+b.kind.width*.5)return;
            if(!Sight.clear(world,q.x(),q.eye(),q.z(),x,y+b.kind.height*.6,z,false))return;
            open++;
            if(ticks>=rechallenge){
                hit();rechallenge=ticks+gap;
            }
        }
        void update(int gap){
            ticks++;time();
            boolean measuring=gap==0;
            Encounter.State state=life.tick(world,b.kind,this);
            check(state!=Encounter.State.CLOSED,"unexpected termination "+name);
            for(Participant q:team){q.life=10000;q.state().tick(q);}
            if(state!=Encounter.State.READY)return;
            if(home!=null){
                int fade=b.finale.pulse(b,this);
                if(fade>0)finishStudy();
                if(fade!=0)return;
            }
            boolean working=!measuring&&restoreSign();
            if(!working)for(int i=0;i<team.length;i++)steer(team[i],i,measuring);
            if(!b.pause(this)){
                Participant q=team[ticks/100%team.length];
                b.tick(this,true,q.x(),q.z());
                b.publish(this);
                if(b.checking())for(Pilgrim actor:world.players()){
                    double dx=actor.x()-x,dz=actor.z()-z;
                    if(dx*dx+dz*dz>=1024||!life.target(actor.id(),actor.x(),actor.y(),actor.z()))continue;
                    Hero h=(Hero)actor;
                    b.consider(this,h,h.id(),h.x(),h.y(),h.z(),h.lookX(),h.lookZ(),true);
                }
                b.resolveShots(this);
            }
            if(!measuring&&!working)challenge(gap);
            if(!measuring&&ticks%100==0)largestSave=max(largestSave,b.save().length());
        }
        long personalBytes(){
            long total=0;
            for(Participant q:team)total+=q.bytes;
            return total;
        }
    }

    private static void pace(){
        System.out.println("id,rank,interval,seconds,open_pct,strikes,casts,hits,recalls,max_cue_bytes,max_sampled_save_chars,signs,win");
        for(Content.Rite r:Content.RITES.values())for(int gap:new int[]{14,40}){
            Arena f=new Arena(r.kind.id,1,0);
            while(!f.done&&f.ticks<24000)f.update(gap);
            System.out.printf(Locale.ROOT,"%s,%s,%d,%.2f,%.2f,%d,%d,%d,%d,%d,%d,%d,%s%n",
                f.name,r.kind.rank,gap,f.ticks/20.,100.*f.open/f.ticks,f.hitsDealt,
                f.casts,f.hitsTaken,f.recalls,f.high,f.largestSave,f.visited,f.done);
        }
    }
    private static long cpu(){
        java.lang.management.ThreadMXBean t=ManagementFactory.getThreadMXBean();
        return t.isCurrentThreadCpuTimeSupported()&&t.isThreadCpuTimeEnabled()?t.getCurrentThreadCpuTime():-1;
    }
    private static long allocated(){
        java.lang.management.ThreadMXBean bean=ManagementFactory.getThreadMXBean();
        if(!(bean instanceof com.sun.management.ThreadMXBean))return -1;
        com.sun.management.ThreadMXBean b=(com.sun.management.ThreadMXBean)bean;
        if(!b.isThreadAllocatedMemorySupported()||!b.isThreadAllocatedMemoryEnabled())return -1;
        return b.getThreadAllocatedBytes(Thread.currentThread().getId());
    }
    private static double delta(long from,long to,int ticks){
        return from<0||to<0?-1:(to-from)/(double)ticks;
    }
    private static double percentile(long[] ns,int rank){
        return ns[(int)ceil(ns.length*rank/100.)-1]/1000.;
    }
    private static void profile(int count,int party,int remote,int warm,int ticks,boolean print){
        String[] pool={"thor","anubis","mokosh","medusa","sekhmet","raijin","loki","kappa_elder"};
        Arena[] arenas=new Arena[count];
        for(int i=0;i<arenas.length;i++)arenas[i]=new Arena(pool[i%pool.length],party,remote);
        for(int i=0;i<warm;i++)for(Arena a:arenas)a.update(0);
        long[] latency=new long[ticks];
        long wire=0;int calls=0,maxCue=0,casts=0,contacts=0,reads=0;
        for(Arena a:arenas){
            wire-=a.personalBytes()+a.bytes;
            calls-=a.packets;casts-=a.casts;contacts-=a.hitsTaken;reads-=a.world.reads;
            a.high=0;
        }
        long cpuStart=cpu(),heap=allocated();
        for(int i=0;i<ticks;i++){
            long start=System.nanoTime();
            for(Arena a:arenas)a.update(0);
            latency[i]=System.nanoTime()-start;
        }
        long stop=allocated(),cpuEnd=cpu();
        for(Arena a:arenas){
            wire+=a.personalBytes()+a.bytes;
            calls+=a.packets;
            maxCue=max(maxCue,a.high);
            casts+=a.casts;contacts+=a.hitsTaken;reads+=a.world.reads;
        }
        if(!print)return;
        Arrays.sort(latency);
        double cost=delta(cpuStart,cpuEnd,ticks);
        System.out.printf(Locale.ROOT,"%d,%d,%d,%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.0f,%d,%d,%d,%d,%d,%d%n",
             count,party,remote,ticks,percentile(latency,50),percentile(latency,95),
             percentile(latency,99),percentile(latency,100),cost<0?-1:cost/1000.,delta(heap,stop,ticks),
             casts,contacts,reads,calls,maxCue,wire);
    }
    public static void main(String[] args){
        if(args.length==1&&args[0].equals("pace")){pace();return;}
        if(args.length!=0)throw new IllegalArgumentException("Expected no arguments or pace");
        System.out.println("arenas,team_per_arena,remote_per_arena,ticks,p50_us,p95_us,p99_us,max_us,cpu_us_tick,bytes_tick,casts,hits,reads,cue_updates,max_cue_bytes,encoded_bytes");
        profile(8,4,0,1800,2000,false);
        for(int pass=0;pass<3;pass++){
            profile(1,1,0,500,8000,true);
            profile(8,4,0,500,8000,true);
            profile(8,4,128,500,8000,true);
        }
    }
}
