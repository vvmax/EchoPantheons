package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.lang.management.ManagementFactory;
import javax.imageio.ImageIO;

/** Headless time for refreshing one frame of each attack diagram paired with
 * a portrait. No GUI widgets, texture uploads, GPU calls or game classes. */
public final class BookStudy {
    private static volatile int sink;
    private static final com.sun.management.ThreadMXBean threads=
        (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
    private static final class Sample {
        final String label;
        final List<Long> elapsed=new ArrayList<>();
        long allocated;
        Sample(String label){this.label=label;}
        void read(long start,long bytes){
            long dt=System.nanoTime()-start;
            allocated+=bytes()-bytes;
            elapsed.add(dt);
        }
        double ms(int percent){
            return elapsed.get((percent*elapsed.size()-1)/100)/1e6;
        }
        void report(int round){
            Collections.sort(elapsed);
            System.out.printf(Locale.ROOT,"%s,%s,%d,%d,%.4f,%.4f,%.4f,%.4f,%.2f%n",
                System.getProperty("java.version"),label,round,elapsed.size(),ms(50),ms(95),ms(99),ms(100),
                allocated/(1024.*elapsed.size()));
        }
    }
    private static long bytes(){return threads.getThreadAllocatedBytes(Thread.currentThread().getId());}
    private static Portrait.Skin skin(Kind kind)throws IOException{
        try(InputStream in=Roster.resource("textures/entity/"+kind.id+".png")){
            BufferedImage image=ImageIO.read(in);
            int w=image.getWidth(),h=image.getHeight();
            return new Portrait.Skin(w,h,image.getRGB(0,0,w,h,null,0,w));
        }
    }
    private static void frame(Portrait p,BattleMap map,Rehearsal a,int i,Sample s){
        int version=p.picture.revision,grid=map.picture.revision;
        long memory=bytes(),start=System.nanoTime();
        map.render(a.frames.get(i),false);
        p.render(a,i,29,8,false);
        s.read(start,memory);
        if(version==p.picture.revision||grid==map.picture.revision)throw new AssertionError("Skipped frame "+a.kind.id);
        sink+=p.picture.pixels[p.picture.pixels.length/2]+map.picture.revision;
    }
    private static void run(int round)throws IOException{
        Sample open=new Sample("initial"),large=new Sample("detail"),small=new Sample("thumbnail");
        List<Kind> kinds=new ArrayList<>(Roster.ALL.values());
        Collections.shuffle(kinds,new Random(1218+round));
        for(Kind kind:kinds){
            if(kind.moves.length==0)continue;
            Mesh mesh=Mesh.mob(kind);
            Portrait.Skin skin=skin(kind);
            Portrait detail=new Portrait(mesh,skin,true);
            Portrait thumb=new Portrait(mesh,skin,false);
            BattleMap bigMap=new BattleMap(),smallMap=new BattleMap();
            List<Integer> actions=new ArrayList<>();
            for(int i=1;i<=kind.moves.length;i++)actions.add(i);
            actions.add(Cue.KNIFE);actions.add(Cue.MELEE);
            for(int action:actions)for(int ph=1;ph<=kind.phase(0);ph++){
                if(!Rehearsal.available(kind,action,ph))continue;
                int n=Rehearsal.directions(kind,action,ph);
                for(int v=0;v<n;v++){
                    Rehearsal a=new Rehearsal(kind,action,ph,v);
                    bigMap.fit(a.bounds);smallMap.fit(a.bounds);
                    frame(detail,bigMap,a,0,open);
                    frame(thumb,smallMap,a,0,open);
                    int last=a.frames.size()-1;
                    int mid=Math.min(a.wind+a.duration/2,last-1);
                    for(int i:new int[]{a.wind-5,Math.min(a.wind,mid-1),mid,last}){
                        if(i<1)throw new IllegalStateException(kind.id);
                        if((round&1)==0){
                            frame(detail,bigMap,a,i,large);
                            frame(thumb,smallMap,a,i,small);
                        }else{
                            frame(thumb,smallMap,a,i,small);
                            frame(detail,bigMap,a,i,large);
                        }
                    }
                }
            }
        }
        if(round>0){
            if(open.elapsed.size()!=1050)throw new AssertionError(open.elapsed.size());
            open.report(round);small.report(round);large.report(round);
        }
    }
    public static void main(String[] args)throws Exception{
        if(!threads.isThreadAllocatedMemoryEnabled())throw new IllegalStateException("HotSpot allocation counter off");
        System.out.println("jvm,scene,round,frames,median_ms,p95_ms,p99_ms,max_ms,thread_KiB_per_frame");
        for(int i=0;i<4;i++)run(i);
    }
}
