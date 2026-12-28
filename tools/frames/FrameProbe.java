package dev.echopantheons;

import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.lang.management.ManagementFactory;

/** Local client fixture for both builds. A dedicated flat test world provides
 * lighting, camera and terrain. Stand-ins never travel over the network. */
abstract class FrameProbe {
    final Path root=Paths.get(System.getProperty("echo.probe")).toAbsolutePath();
    final long[] dt=new long[65536], heap=new long[65536];
    final com.sun.management.ThreadMXBean threads=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
    final String[] rosters={"", "loki", "loki loki loki loki loki", "loki loki loki loki loki",
                "hel frost_wight frost_wight frost_wight","ares spartoi_warrior spartoi_warrior spartoi_warrior"};
    final String[] pages={"page","map","attack","paused","model","fitting"};
    final String[] scenes={"platform","one","four","assault","frost","phalanx"};
    static final int[][] ORDER={{0,1,2,3,4,5},{5,4,3,2,1,0},{2,4,1,5,3,0},{0,3,5,1,4,2}};
    final EchoMob[] bodies=new EchoMob[8];
    final double[] bx=new double[8],bz=new double[8],by=new double[8];
    final float[] yaw=new float[8];
    final int[] actions=new int[8],loops=new int[8],started=new int[8];
    final String[] cue=new String[8];
    final int first=6040001;
    final int window=Integer.getInteger("echo.window",6500), settle=Integer.getInteger("echo.settle",2200);
    final int rounds=Integer.getInteger("echo.cycles",4);
    long prev,bytes,t0;
    int sample,step=-1,clock,actors,missing,frames,scene;
    boolean measuring,pagesOpen;
    String last="",plan="";
    abstract EchoMob add(int id,Roster.Kind k,double x,double y,double z,float heading);
    abstract void remove(int id);
    abstract boolean exists(int id,EchoMob m);
    abstract void align(double x,double y,double z,float pitch);
    abstract void place(EchoMob m,double x,double y,double z,float heading);
    abstract void signal(EchoMob m,boolean shade,int action,int start,float aim,String raw);
    abstract String cue(Roster.Kind k,int action,double x,double y,double z,double distance,int i);
    FrameProbe(){
        if(!threads.isThreadAllocatedMemorySupported()||!threads.isThreadAllocatedMemoryEnabled())
            throw new IllegalStateException("FrameProbe requires HotSpot thread allocation counters");
        if(rounds<=0||window<=0||settle<=0)throw new IllegalArgumentException("Invalid measurement window");
    }
    void journal(int scene){throw new IllegalStateException("Use prepare.py --chronicle for this study");}
    boolean paired(){return false;}
    boolean split(){return reading()&&paired();}
    int sampleOrder(){return split()?step/2:step;}
    // Reverse each pair in the next round. Entries keep the same actor,
    // map, clock rate and output size on both sides of the comparison.
    boolean control(){return split()&&((step+scene+sampleOrder()/6)&1)==0;}
    boolean reading(){return plan.equals("journal");}
    long painted,volume;
    int drawn;
    final long[] drawNs=new long[dt.length],drawBytes=new long[dt.length];
    void frame(){
        long now=System.nanoTime();
        long allocated=threads.getThreadAllocatedBytes(Thread.currentThread().getId());
        if(measuring&&sample<dt.length){
            heap[sample]=allocated-bytes;
            if(reading()){
                if(drawn!=1)missing++;
                drawNs[sample]=painted;
                drawBytes[sample]=volume;
            }
            dt[sample++]=now-prev;
        }
        drawn=0;frames++;prev=now;bytes=allocated;
    }
    void run(int gameTime,double x,double y,double z) throws Exception {
        if(++clock%5==1){
            Path q=root.resolve("command");
            if(Files.isRegularFile(q)){
                String s=new String(Files.readAllBytes(q),"UTF-8").trim();
                if(!s.equals(last)){
                    last=s;
                    sample=0;measuring=false;step=-1;
                    String[] args=s.split(" ");
                    plan=args[0];
                    if(!reading()&&pagesOpen)journal(-1);
                    if(args[0].equals("bench")||reading()){
                        start(0,gameTime,x,y,z);
                    }else if(args[0].equals("show")){
                        String[] line=s.split(" ",6);
                        stage(line.length<6?"":line[5],Double.parseDouble(line[1]),Double.parseDouble(line[2]),
                            Float.parseFloat(line[3]),Float.parseFloat(line[4]),x,y,z,gameTime);
                    }else if(args[0].equals("test")){
                        set(Integer.parseInt(args[1]),gameTime,x,y,z);
                    }
                    report("scene "+s);
                }
            }
        }
        if(step>=0){
            long elapsed=(System.nanoTime()-t0)/1000000;
            if(!measuring&&elapsed>=settle){
                sample=0;missing=0;measuring=true;
            }else if(measuring&&elapsed>=settle+window){
                measuring=false;
                save();
                start(step+1,gameTime,x,y,z);
            }
        }
        for(int i=0;i<actors;i++){
            if(!exists(first+i,bodies[i]))missing++;
            place(bodies[i],bx[i],by[i],bz[i],yaw[i]);
            if(loops[i]>0&&gameTime-started[i]>=loops[i]){
                started[i]=gameTime;
                signal(bodies[i],i>0,actions[i],started[i],yaw[i],cue[i]);
            }
        }
    }
    void report(String line) throws IOException {
        System.out.println("EP_PROBE "+line);
        Files.write(root.resolve("status"),(line+"\n").getBytes("UTF-8"));
    }
    void start(int which,int tick,double x,double y,double z) throws IOException {
        step=which;
        int entry=sampleOrder();
        if(entry>=rounds*6){
            step=-1;
            report("finished "+last);
            return;
        }
        set(ORDER[(entry/6)%ORDER.length][entry%6],tick,x,y,z);
        t0=System.nanoTime();
    }
    void set(int key,int tick,double x,double y,double z){
        scene=key;
        if(reading()){
            stage("",8,2.25,4,0,x,y,z,tick);
            journal(key);
        }else stage(rosters[key],8,2.25,4,0,x,y,z,tick);
    }
    void stage(String names,double range,double gap,float pitch,float turn,double x,double y,double z,int tick){
        for(int i=0;i<actors;i++)remove(first+i);
        actors=0;
        align(x,y,z,pitch);
        if(names.length()==0)return;
        String[] parts=names.split(" ");
        if(parts.length>bodies.length)throw new IllegalArgumentException("At most eight actors");
        boolean custom=plan.equals("show");
        for(String name:parts){
            int i=actors++;
            Roster.Kind kind=Roster.ALL.get(name);
            double off=custom?(i-(parts.length-1)*.5)*gap:(i==0?0:((i+1)/2)*(i%2==1?-gap:gap));
            double ahead=custom?range:range+(i>=3?1.5:0);
            double ax=bx[i]=x+off,ay=by[i]=y+(kind.flying?.9:0),az=bz[i]=z+ahead;
            float aim=yaw[i]=180+turn;
            EchoMob m=bodies[i]=add(first+i,kind,ax,ay,az,aim);
            place(m,ax,ay,az,aim);
            boolean knife=!custom&&scene==3&&i>0;
            int action=actions[i]=custom?0:knife?101:scene==3?2:scene==4&&i==0?1:scene==5&&i==0?1:0;
            int loop=loops[i]=action==0?0:knife?22:kind.moves[action-1].wind+kind.moves[action-1].recovery;
            int began=started[i]=tick-(knife?i*4:0);
            cue[i]=action==0?"":cue(kind,action,ax,ay,az,ahead,i);
            signal(m,!custom&&i>0&&name.equals("loki"),action,began,aim,cue[i]);
        }
    }
    void save() throws IOException {
        if(sample<=0||sample==dt.length||missing!=0)throw new IOException("Incomplete frame sample "+step);
        String tag=(control()?"control-":"")+(sampleOrder()/6)+"-"+(reading()?pages:scenes)[scene];
        try(PrintWriter out=new PrintWriter(root.resolve(tag+".csv").toFile(),"UTF-8")){
            out.println(reading()?"ns,allocated,book_ns,book_allocated":"ns,allocated");
            for(int i=0;i<sample;i++)out.println(dt[i]+","+heap[i]+(reading()?","+drawNs[i]+","+drawBytes[i]:""));
            if(out.checkError())throw new IOException("Could not save frame sample "+step);
        }
        report(tag+" n="+sample+" missing="+missing+" frames="+frames);
    }
}
