package dev.echopantheons;
import java.lang.management.ManagementFactory;
import java.util.*;
import static dev.echopantheons.SandboxWorld.*;
/** Chronicle search on a uniform biome stub. Times cover CPU work in
 * the isolated search, fake heroes and test loop, not a Minecraft tick. */
public final class AtlasStudy {
    static final class World extends BuildingChecks.TestLand {
        int forecasts,mode;
        public String forecast(Point q){forecasts++;return mode==0?"taiga":"ocean";}
    }
    static final com.sun.management.ThreadMXBean mx=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
    @SuppressWarnings("deprecation")
    static final long id=Thread.currentThread().getId();
    static long mem(){return mx.getThreadAllocatedBytes(id);}
    static void run(int mode,int players,int samples){
        World w=new World();w.mode=mode;
        Random r=new Random(76);
        Guest[] g=new Guest[players];
        Content.Rite rite=Content.RITES.get("draugr_jarl");
        for(int p=0;p<players;p++)g[p]=w.guest();
        long[] times=new long[samples];
        long allot=0,used=0;
        int ticks=0,delayed=0,probes=0,max=0;
        for(int n=-100;n<samples;n++){
            for(Guest p:g)p.position=new Point(r.nextInt(24000000)-12000000,68,r.nextInt(24000000)-12000000);
            w.now+=1000;
            w.forecasts=0;
            long q=mem(),t=System.nanoTime();
            for(Guest p:g)Directions.search(p,0,mode==2?null:rite);
            long start=System.nanoTime()-t;
            int k=0;
            for(;k<1600;k++){
                w.now++;
                boolean stop=true;
                for(Guest p:g)if(p.state().directions.searching()){
                    p.state().directions.tick(p,p.state(),w.now);stop=false;
                }
                if(stop)break;
            }
            if(n>=0){
                used+=System.nanoTime()-t;allot+=mem()-q;
                times[n]=start;max=Math.max(max,k);
                if(k>=1600)delayed++;
                if(mode==0){
                    for(Guest p:g)if(!p.data().has("track"))throw new AssertionError("missing route");
                }else for(Guest p:g){
                    if(p.data().has("track")||p.inbox.size()!=1||!p.inbox.get(0).contains("4096"))
                        throw new AssertionError("unexpected failure or early timeout");
                }
                ticks+=k;probes+=w.forecasts;
            }
            for(Guest p:g){p.inbox.clear();p.pointers.clear();}
        }
        Arrays.sort(times);
        System.out.printf(Locale.US,"%d, %d, %d, %.3f, %.3f, %.3f, %.3f, %d, %.1f, %d, %d, %.1f%n",
            mode,players,samples,times[samples/2]/1e6,times[samples*95/100]/1e6,times[samples*99/100]/1e6,
            used/1e6/samples,allot/samples/players,(double)ticks/samples,max,delayed,(double)probes/samples);
    }
    public static void main(String[] args){
        System.out.println("mode, users, samples, accept50_ms, accept95_ms, accept99_ms, total_ms, bytesPer, meanTicks, maxTicks, timeouts, queries");
        if(!mx.isThreadAllocatedMemorySupported())throw new UnsupportedOperationException("Allocation counter required");
        if(!mx.isThreadAllocatedMemoryEnabled())mx.setThreadAllocatedMemoryEnabled(true);
        for(int players:new int[]{1,16})for(int mode=0;mode<3;mode++)run(mode,players,players==1?512:128);
    }
}
