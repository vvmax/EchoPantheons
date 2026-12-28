package dev.echopantheons;

import java.lang.management.ManagementFactory;
import java.util.*;

/** Cost of the spatial lookup shared by the census, journal and rituals. */
public final class NearbyStudy {
    private static final com.sun.management.ThreadMXBean threads=
        (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
    private static final long id=Thread.currentThread().getId();
    private static volatile long sink;
    private static final int CYCLES=2400;
    private static void run(Archive archive,Point[] players,String name,int series){
        long checksum=0,hits=0;
        long[] durations=new long[CYCLES];
        long bytes=threads.getThreadAllocatedBytes(id);
        for(int i=0;i<durations.length;i++){
            long time=System.nanoTime();
            for(Point p:players){
                List<Archive.Site> nearby=archive.near(p,128);
                hits+=nearby.size();
                for(int j=0;j<nearby.size();j++)checksum=checksum*31+nearby.get(j).pos.hashCode();
            }
            durations[i]=System.nanoTime()-time;
        }
        bytes=threads.getThreadAllocatedBytes(id)-bytes;
        sink^=checksum;
        if(series==0)return;
        Arrays.sort(durations);
        System.out.printf(Locale.ROOT,"%s,%s,%d,%d,%d,%d,%d,%.2f,%.2f,%.1f%n",
            System.getProperty("java.version"),name,series,players.length,durations.length,hits,checksum,
            durations[CYCLES/2]/1000.,durations[(95*CYCLES-1)/100]/1000.,bytes*1./CYCLES);
    }
    private static void test(String name,int gap){
        Archive archive=new Archive(()->{});
        Point[] players=new Point[32];
        Random rng=new Random(716243);
        for(int i=0;i<players.length;i++){
            Point p=players[i]=new Point(rng.nextInt(1200000)-600000,70,rng.nextInt(1200000)-600000);
            if(gap==0)continue;
            for(int x=-128;x<=128;x+=gap)for(int z=-128;z<=128;z+=gap)
                archive.register(p.offset(x,z));
        }
        if(gap!=0){
            for(int i=0;i<32768;i++)
                archive.register(new Point(1200000+rng.nextInt(1200000),70,rng.nextInt(1200000)));
        }
        for(int i=0;i<6;i++)run(archive,players,name,i);
    }
    public static void main(String[] args){
        if(!threads.isThreadAllocatedMemoryEnabled())throw new IllegalStateException("HotSpot allocation counter off");
        System.out.println("jvm,scene,series,players,cycles,results,checksum,median_us,p95_us,bytes_per_cycle");
        test("empty",0);test("sparse",128);test("village",32);
    }
}
