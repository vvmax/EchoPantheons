package dev.echopantheons;

import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Optional real-tick study. Never loaded by the shipped mod. The same 32
 * participants remain online in the control and in all eight arenas. */
abstract class ServerStudy {
    static final String PROPERTY="echopantheons.study";
    static boolean requested(){return System.getProperty(PROPERTY)!=null;}
    private static final String[] IDS={"loki","thor","raijin","hel","ares","susanoo","anubis","zeus"};
    // Each load occupies each position once and follows every other load once.
    private static final int[][] ORDER={{0,1,8,4},{1,4,0,8},{4,8,1,0},{8,0,4,1}};
    private static final int GATHER=Encounter.WARMUP+60;
    private static final int BREAK=8;
    private static final int PARTY=4;
    private final int rounds=Integer.getInteger(PROPERTY+".rounds",ORDER.length);
    private final int ticks=Integer.getInteger(PROPERTY+".ticks",400);
    private final com.sun.management.ThreadMXBean threads=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
    private final long thread=Thread.currentThread().getId();
    private final Path output=Paths.get(System.getProperty(PROPERTY));
    private final long[] elapsed=new long[ticks],allocated=new long[ticks],cpu=new long[ticks],interval=new long[ticks],epoch=new long[ticks];
    private final int[] serverTick=new int[ticks];
    private final int[] busy=new int[ticks],helpers=new int[ticks],attacks=new int[ticks],hits=new int[ticks];
    private final Hero[] players=new Hero[PARTY*IDS.length];
    private final Point[] centers=new Point[IDS.length];
    private final EchoMob[] mobs=new EchoMob[IDS.length];
    private final Encounter[] fights=new Encounter[IDS.length];
    private final Cue[] last=new Cue[IDS.length];
    private final int[] activeTicks=new int[IDS.length],lastAge=new int[IDS.length];
    final Transit root;
    private final String label;
    private final StringBuilder rows=new StringBuilder("loader,jvm,round,position,arenas,players,tick,wall_ns,cpu_ns,allocated_bytes,interval_ns,busy,helpers,attacks,hits,server_tick,epoch_ms\n");
    private int stage=-1,arenas=8,clock=-BREAK;
    private long started,previous,bytes,processor;
    private boolean done;
    ServerStudy(String loader,Transit base){
        label=loader;root=base;
        if(ticks<160||ticks>2400||rounds<1||rounds>ORDER.length||!threads.isThreadAllocatedMemoryEnabled()
           ||!threads.isThreadCpuTimeEnabled()||Files.exists(output)||root.difficulty()==0)
            throw new IllegalStateException("Select a fresh file, HotSpot and non-peaceful difficulty");
    }
    abstract void load(Point center);
    abstract Hero create(int i);
    abstract void position(Hero player,double x,double y,double z);
    abstract EchoMob find(String uid);
    abstract int age(EchoMob actor);
    abstract int count();
    abstract int children();
    abstract void stop();

    final void setup(){
        for(int i=0;i<IDS.length;i++){
            // Centers share the same local chunk coordinates, 80 blocks apart.
            Point c=centers[i]=new Point(8+(i%4-2)*80,116,8+(i/4)*80);
            load(c);
            if(root.archive().site(c)!=null)throw new AssertionError("Study site occupied");
            for(int x=-21;x<=21;x++)for(int z=-21;z<=21;z++){
                Point q=c.plus(x,-1,z);
                if(!root.place(q,"stone",0)||!root.solid(q))throw new AssertionError("No arena floor "+q);
            }
            Archive.Site site=root.archive().register(c);
            site.set("type",IDS[i]);
            if(!root.place(c,site.scheme().controller,0))throw new AssertionError("Missing controller "+c);
            for(int j=0;j<PARTY;j++){
                int k=i*PARTY+j;
                players[k]=create(k);
                stand(k,0);
                if(!players[k].eligible())throw new AssertionError("Inactive participant "+k);
            }
        }
        System.out.println("ECHO_STUDY_READY "+label+" players="+players.length);
    }
    private void stand(int i,int t){
        Point c=centers[i/PARTY];
        double angle=t*.015+Math.PI*.5*(i%PARTY);
        double radius=4.5+i%PARTY;
        position(players[i],c.x+.5+radius*Math.cos(angle),c.y+.02,c.z+.5+radius*Math.sin(angle));
    }
    private void open(){
        System.out.println("ECHO_STUDY_STAGE "+label+" stage="+stage+" arenas="+arenas);
        for(int i=0;i<arenas;i++){
            Point c=centers[i];
            Archive.Site site=root.archive().site(c);
            UUID key=new UUID(716243L,(stage+2)*100L+i);
            site.set("active",key.toString());
            Hero owner=players[i*PARTY];
            Realm.Arrival body=root.summon(site,c.offset(0,-3),key,owner);
            if(body==null)throw new AssertionError("Failed to spawn "+site.id()+" at "+c);
            Encounter e=fights[i]=Encounter.open(root,site,c,key);
            if(!e.bind(body.uid()))throw new AssertionError("Missing binding");
            site.flag("started",true);site.set("startedAt",root.now());site.set("sponsor",owner.id().toString());
            EchoMob boss=mobs[i]=find(body.uid());
            if(boss==null)throw new AssertionError("No native body "+site.id());
            lastAge[i]=age(boss);last[i]=null;activeTicks[i]=0;
        }
    }
    final void start(){
        if(done)return;
        if(Thread.currentThread().getId()!=thread)throw new AssertionError("Not the server thread");
        if(clock==0)open();
        for(int i=0;i<players.length;i++){
            Hero p=players[i];
            if(!p.alive())throw new AssertionError("Lost target "+i);
            if(p.hp()<p.maxHp())p.hp(p.maxHp());
            stand(i,Math.max(0,clock));
        }
        if(clock==Encounter.WARMUP+1)for(int i=0;i<arenas;i++){
            // Cross a real health threshold. Keep the same phase on each pass.
            mobs[i].setHealth(mobs[i].getMaxHealth()*.35f);
        }
        if(stage>=0&&clock>=GATHER)epoch[clock-GATHER]=System.currentTimeMillis();
        bytes=threads.getThreadAllocatedBytes(thread);
        processor=threads.getCurrentThreadCpuTime();
        started=System.nanoTime();
    }
    final void end(){
        if(done)return;
        // These targets have no sockets and are not in the server login
        // directory. Include the same per-player condition tick on both ports.
        for(Hero p:players){
            p.state().input(p,false);
            p.state().tick(p);
        }
        long end=System.nanoTime(),cost=threads.getCurrentThreadCpuTime()-processor;
        long allocatedBytes=threads.getThreadAllocatedBytes(thread)-bytes;
        int n=clock-GATHER;
        if(stage>=0&&n>=0){
            serverTick[n]=count();
            elapsed[n]=end-started;cpu[n]=cost;allocated[n]=allocatedBytes;interval[n]=started-previous;
            busy[n]=attacks[n]=hits[n]=0;
            helpers[n]=children();
            for(Hero p:players)if(p.hp()<p.maxHp())hits[n]++;
        }
        previous=started;
        if(clock>=0)for(int i=0;i<arenas;i++){
            EchoMob mob=mobs[i];
            Encounter e=fights[i];
            int now=age(mob);
            if(!e.living()||now!=lastAge[i]+1||clock>=GATHER&&(e.preparing()||e.people()!=PARTY))
                throw new AssertionError("Lost live encounter "+IDS[i]+" at "+clock+" age "+lastAge[i]+"/"+now+" group "+e.people());
            lastAge[i]=now;
            Cue cast=mob.battle.cue();
            if(n>=0&&cast!=null){
                activeTicks[i]++;
                if(stage>=0){
                    busy[n]++;
                    if(last[i]!=cast)attacks[n]++;
                }
            }
            last[i]=cast;
        }
        if(++clock<GATHER+(stage<0?180:ticks))return;
        if(stage>=0)record();
        for(int i=0;i<arenas;i++){
            if(activeTicks[i]==0)throw new AssertionError("No attack "+IDS[i]);
            fights[i].finish(root,false);
        }
        clock=-BREAK;
        if(++stage==rounds*4){
            done=true;
            try{Files.write(output,rows.toString().getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);}
            catch(IOException failed){throw new UncheckedIOException(failed);}
            System.out.println("ECHO_STUDY_PASS "+label+" "+(rounds*4*ticks)+" ticks");
            stop();
        }else arenas=ORDER[stage/4][stage%4];
    }
    private void record(){
        String prefix=label+","+System.getProperty("java.version")+","+(stage/4+1)+","+(stage%4+1)+","+arenas+","+players.length+",";
        for(int i=0;i<ticks;i++){
            if(elapsed[i]<=0||cpu[i]<0||allocated[i]<0||interval[i]<=0||arenas==0&&helpers[i]>0)
                throw new AssertionError("Invalid sample at "+stage+"/"+i);
            rows.append(prefix).append(i).append(',').append(elapsed[i]).append(',').append(cpu[i]).append(',')
                .append(allocated[i]).append(',').append(interval[i]).append(',').append(busy[i]).append(',')
                .append(helpers[i]).append(',').append(attacks[i]).append(',').append(hits[i]).append(',').append(serverTick[i]).append(',').append(epoch[i]).append('\n');
        }
    }
}
