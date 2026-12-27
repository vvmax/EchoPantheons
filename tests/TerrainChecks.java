package dev.echopantheons;

import static dev.echopantheons.SandboxWorld.check;
import static java.lang.Math.*;

public final class TerrainChecks {
    static final class Hills implements Ground.Source {
        int count,reads;
        boolean changed;
        public int tops(int x,int y,int z){
            reads++;
            if(y==70)count++;
            switch(x){
                case -4:return Ground.UNKNOWN;
                case -3:return y<=67?Ground.FULL:0;
                case -2:return y<=68?Ground.FULL:0;
                case -1:return y==69?Ground.solid(.5):0;
                case 0:return y==70?Ground.steps(.5,1,.5,1):y<70?Ground.FULL:0;
                case 1:return y==70?Ground.steps(.5,.5,1,1):y<70?Ground.FULL:0;
                case 2:return y<=71?Ground.FULL:0;
                case 3:return y==70?Ground.solid(.0625):0;
                case 4:return y==70?Ground.solid(.875):0;
                case 5:return Ground.FULL;
                case 6:return y==70&&changed?Ground.FULL:y<70?Ground.FULL:0;
                default:return y<70||y==72?Ground.FULL:0;
            }
        }
        void budget(){
            check(count<=Ground.BUDGET&&reads<=4*Ground.BUDGET,"terrain budget "+count+" / "+reads);
            reads=0;count=0;
        }
    }
    static void same(double actual,double expect){check(abs(actual-expect)<.00001,actual+" expected "+expect);}
    static Cue cue(String id,int move){
        Cue c=AudioChecks.move(id,move,1);c.floor=70;return c;
    }
    static void survey(){
        int east=Ground.steps(.5,1,.5,1),south=Ground.steps(.5,.5,1,1);
        check(Ground.turn(east,south,true)==Ground.steps(.5,.5,.5,1),"outer turn");
        check(Ground.turn(east,south,false)==Ground.steps(.5,1,1,1),"inner turn");
        Hills hills=new Hills();
        Ground.Survey s=new Ground.Survey();
        Ground g=s.read(hills,0,70,-3);
        hills.budget();
        double[] target={70,70,68,68,69,69,69.5,69.5,70.5,71,70.5,70.5,72,72,70.0625,70.0625,70.875,70.875,70,70,70,70,70,70};
        for(int i=0;i<target.length;i++)same(g.surface(i-8,-6,70),target[i]);
        same(g.surface(2,-5,70),71);
        same(g.surface(-1,-5,70),69.5);
        same(g.surface(2,42,70.1),70.1);
        for(int i=0;i<9;i++){g=s.read(hills,0,70,-3);hills.budget();}
        Ground again=s.read(hills,0,70,-3);hills.budget();
        check(g==again,"unmodified snapshot");
        hills.changed=true;
        for(int i=0;i<8;i++){again=s.read(hills,0,70,-3);hills.budget();}
        same(g.surface(12,-5,70),70);
        same(again.surface(12,-5,70),71);
        for(int i=1;i<=128;i++){
            int z=i-32;
            g=s.read(hills,i%3,70,z);hills.budget();
            same(g.surface(2,z*2,70),70.5);
            same(g.surface(0,z*2+1,70),70.5);
        }
        s.clear();
        Ground fresh=s.read((x,y,z)->y<70?Ground.FULL:0,1,70,96);
        same(fresh.surface(0,192,70),70);
        check(!fresh.needed(cue("sobek",1)),"plain arena");
        Cue c=cue("sobek",1);c.floor=78;
        check(!g.needed(c),"other level");
    }
    static final class Records implements Glyphs.Sink {
        double[] a=new double[4],b=new double[4];
        int n,raised,lower,walls;
        boolean vertical;
        double area,y;
        Ground snapshot;
        boolean strict;
        public void put(double x,double y,double z,int color){
            int pos=n++&3;
            if(pos==0){this.y=y;vertical=false;}
            if(strict){
                check(Double.isFinite(x+y+z),"finite");
                if(this.y!=y)vertical=true;
                if(y>70.043)raised++;
                else if(y<70.041)lower++;
            }
            a[pos]=x;b[pos]=z;
            if(pos==3){
                double cx=(a[0]+a[1]+a[2]+a[3])*.25,cz=(b[0]+b[1]+b[2]+b[3])*.25;
                double surface=0;
                for(int i=0,j=3;i<4;j=i++)
                    surface+=(a[j]-cx)*(b[i]-cz)-(a[i]-cx)*(b[j]-cz);
                area+=abs(surface)*.5;
                if(vertical){check(abs(surface)<1e-10,"sloping quad");walls++;}
                if(strict&&abs(surface)>1e-10)
                    same(y,snapshot.surface((int)floor(cx*2),(int)floor(cz*2),70)+.042);
            }
        }
    }
    static void borders(){
        Ground.Survey s=new Ground.Survey();
        Ground g=null;
        Hills world=new Hills();
        for(int i=0;i<5;i++)g=s.read(world,0,70,0);
        Cue c=cue("sobek",1);
        for(double origin:new double[]{0,2.4,-5.7}){
            for(int i=0;i<43;i++){
                Records ink=new Records();
                ink.strict=true;ink.snapshot=g;
                Ground.Paint p=Ground.Paint.start(g,ink).forMove(c,-1);
                double l=16+i*.4,w=1+i*.014,dx=cos(.363*i),dz=sin(.363*i);
                p.line(origin-l/2*dx,70.042,-l/2*dz,origin+l/2*dx,l/2*dz,w,0);
                p.finish();
                check(ink.n%4==0,"partial quad");same(ink.area,l*w);
                if(origin==0&&i==0)check(ink.walls>0&&ink.raised>0&&ink.lower>0,"disconnected stairs");
            }
        }
        Cue tide=cue("poseidon",1);
        check(tide.above(71,0)&&!tide.above(70.5,0)&&!cue("vodyanoy",3).above(71,0),"tide rule");
        Records hide=new Records();
        Ground.Paint p=Ground.Paint.start(g,hide).forMove(tide,2);
        p.quad(.6,0,.6,1,1,1,1,0,70.042,0);
        p.finish();
        same(hide.y,70.042);
        same(hide.area,.4);
        Cue high=cue("zeus",4);
        check(!high.above(71,1)&&high.above(72,1),"Zeus high ground");
        Cue wind=cue("fujin",3);
        check(!wind.above(71,0)&&wind.above(71,10),"updraft timing");
    }
    static void stress(){
        Object world=new Object();
        Traces traces=new Traces();
        int n=0;
        for(Roster.Kind k:Roster.ALL.values())for(int pos=0;pos<k.moves.length;pos++){
            double hp=k.rank.equals("final")?(pos<5?.98:pos<7?.6:pos<9?.36:.1):.16;
            Cue c=new CombatChecks(k.id,pos,hp).b.cue();
            c.floor=70;
            traces.watch(world,++n,k,100,c.encode());
        }
        traces.tick(world,101,id->true);
        check(traces.view().length==n,"all cues");
        Hills h=new Hills();
        Ground snapshot=null;
        for(int i=0;i<5;i++){
            snapshot=traces.project(h,.3,73,.5);
            check(snapshot!=null,"missing snapshot");
            h.budget();
        }
        Traces.Frame[] captured=traces.view();
        // Saturating the joint terrain budget still leaves every tell
        // in place, even if subsequent casters have to use flat paint.
        Records crowd=new Records(),bare=new Records();
        Traces.draw(captured,snapshot,crowd,0,1,0,101);
        Traces.draw(captured,null,bare,0,1,0,101);
        check(crowd.n%4==0&&abs(crowd.area-bare.area)<.001,"lost crowded warnings");
        check(crowd.n<=bare.n+35000,"shared split limit");
        for(Traces.Frame f:captured)traces.watch(world,f.entity,f.cue.kind,100,"bad!");
        traces.tick(world,102,id->true);
        check(traces.view().length==0,"invalid retained");
        check(traces.project(h,.3,73,.5)==null&&h.count==0,"idle reads");
        traces.tick(new Object(),101,id->true);
        long total=0,raw=0;int max=0;
        for(Traces.Frame f:captured){
            Traces.Frame[] one={f};
            for(double t:new double[]{101,99.9+f.cue.wind,100.2+f.cue.wind+f.cue.duration*.4}){
                Records level=new Records(),hills=new Records();
                Traces.draw(one,null,level,0,1,0,t);
                Traces.draw(one,snapshot,hills,0,1,0,t);
                check(hills.n%4==0&&hills.n<=level.n+34000,"count "+f.cue.kind.id);
                check(abs(level.area-hills.area)<.001,"changed XZ area "+f.cue.kind.id+" "+level.area+" "+hills.area);
                raw+=level.n;total+=hills.n;max=max(max,hills.n);
            }
        }
        check(total>raw&&h.count==0,"immutable render");
        System.out.println("Terrain "+n+" attacks × 3, preserved area. Flat "+raw+", slopes "+total+", peak "+max);
    }
    public static void main(String[] args){survey();borders();stress();}
}
