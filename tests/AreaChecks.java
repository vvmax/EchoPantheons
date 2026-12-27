package dev.echopantheons;

import static dev.echopantheons.SandboxWorld.*;
import static java.lang.Math.*;
import java.util.*;

public final class AreaChecks {
    static final Zones.Test test=new Zones.Test();
    static double maximum;
    static String label="";
    static int moves,samples;

    static boolean danger(Cue c,int tick,double x,double z){
        int kind=test.sample(c,tick,x,z);
        return kind==Zones.HAZARD||kind==Zones.IMPACT;
    }
    // Remove columns occupied by fixtures, posts and the functioning
    // altar itself. Check all remaining block centres every active tick.
    static boolean[] walkable(Content.Rite r){
        int n=r.size;
        boolean[] walk=new boolean[n*n];
        Arrays.fill(walk,true);
        if(r.finale()){
            for(Observatory.Cell cell:Observatory.plan()){
                Point o=cell.offset;
                if(abs(o.x)<=20&&abs(o.z)<=20&&(o.y==0||o.y==1))walk[(o.z+20)*41+o.x+20]=false;
            }
        }else{
            Monument m=new Monument(r.kind.id,1483L);
            for(int j=0;j<n;j++)for(int i=0;i<n;i++)for(int y=0;y<2;y++){
                Monument.Block b=m.at(i-n/2,y,j-n/2);
                if(b!=null&&!b.id.equals("water")&&!b.id.equals("air"))walk[j*n+i]=false;
            }
        }
        return walk;
    }
    static double peak(int size,Cue c,int granularity,int interval,boolean[] walk){
        int cells=size*granularity,high=0;
        int free=0;
        for(boolean open:walk)if(open)free+=granularity*granularity;
        check(free>=cells*cells*.80,"obstructed template "+c.kind.id);
        int occupied=0;
        for(int tick=0;tick<c.duration;tick+=interval){
            int n=0;
            int live=0;
            for(int j=0;j<cells;j++)for(int i=0;i<cells;i++){
                double dx=(i+.5)/granularity-size*.5,dz=(j+.5)/granularity-size*.5;
                if(danger(c,tick,CENTER.x+.5+dx,CENTER.z+.5+dz)){
                    n++;
                    if(walk[j/granularity*size+i/granularity])live++;
                }
            }
            samples++;
            high=max(high,n);occupied=max(occupied,live);
        }
        return max(occupied/(double)free,high/(double)(cells*cells));
    }
    static void sweep(){
        for(Content.Rite r:Content.RITES.values()){
            String id=r.kind.id;
            boolean[] walk=walkable(r);
            Duel f=new Duel(id);
            if(!r.finale())RitualChecks.prepare(f.world,f.p,id);
            for(int index=1;index<=r.kind.moves.length;index++){
                moves++;
                String key=id+"."+r.kind.moves[index-1].shape;
                double max=0;
                for(int phase=1;phase<=r.kind.phase(0);phase++){
                    f.at(7,3);f.b.restore(phase,0);
                    Cue c=f.start(index,phase);
                    double rate=peak(r.size,c,1,1,walk);
                    if(rate>.18)rate=max(rate,peak(r.size,c,4,6,walk));
                    max=max(rate,max);
                }
                check(max<=.35,key+" exceeds 35 percent of a template floor: "+max);
                if(max>maximum){maximum=max;label=key;}
            }
        }
        System.out.println("Arena "+moves+" attacks across "+samples+" frames, maximum "+label+" "+round(10000*maximum)/100.);
    }
    static void icons(){
        for(String id:new String[]{"dazhbog","poludnitsa"}){
            Roster.Kind kind=Roster.ALL.get(id);
            Mesh body=new Mesh(kind);
            Mesh.Bone token=body.nodes.get(id.equals("dazhbog")?"omen_wheel":"omen_harvest");
            check(!token.visible(null),"idle sign");
            Cue c=AudioChecks.move(id,3,2);
            for(int t=-c.wind;t<c.duration;t++){
                Mesh.Pose p=new Mesh.Pose(kind,t+120,0,3,c.wind+t,c);
                if(t>=-7)check(token.visible(p)&&token.size(p)>.7,id+" sign missing "+t);
                if(!token.visible(p))continue;
                double clearance=Double.POSITIVE_INFINITY;
                for(int j=0;j<token.vertices.length;j+=5){
                    float[] v=token.vertices;
                    double[] at=ChoreographyChecks.point(token,p,v[j],v[j+1],v[j+2]);
                    clearance=min(clearance,(24-at[1])*body.scale-kind.height);
                }
                check(clearance>.15,id+" covers crown at "+t+": "+clearance);
            }
        }
    }
    static void sun(){
        icons();
        for(String id:new String[]{"dazhbog","ra"}){
            boolean ra=id.equals("ra");
            Duel f=EgyptChecks.ritual(id);
            f.at(ra?13:4,0);
            Cue c=f.start(3,2);
            int gap=Solar.gap(c);
            check(Solar.beat(c,0)&&Solar.beat(c,gap)&&Solar.beat(c,c.duration-1),id+" timing");
            check((BossGauge.deadline(c,0)&65535)==gap,id+" timing HUD");
            f.skip(c.wind);
            check(f.hits==1,"first ring "+id);
            f.at(ra?4:10,0);
            f.skip(6);
            f.b.load(f.b.save(),0,0);
            check(Solar.tip(f.b.cue(),-20,true).contains("2/"),"restored ring hint");
            check(f.b.cue().wind>=20,id+" no renewed tell");
            f.skip(27+gap);
            if(!ra)f.at(13,0);
            f.finish();
            check(f.hits==1,id+" multiple hits after restart");
            f.at(ra?5:13,0);
            c=f.start(3,2);
            f.skip(c.wind+c.duration-2);check(f.hits==1,id+" early hit");
            f.next();check(f.hits==2,id+" delayed hit");f.finish();
            // The safe roofs still win against an overlapping ring.
            for(int i=0;i<c.marks;i++)if(!c.gone(i)){
                for(int t=0;t<c.duration;t++)check(f.sample(c,t,c.u[i]+.5,c.v[i])==Zones.SAFE,"shade "+id);
            }
        }
        Duel f=new Duel("poludnitsa");
        f.at(4,0);
        Cue c=f.start(3,2);
        f.at(3,3);
        check(!danger(c,0,f.p.x(),f.p.z()),"sickles initial exit");
        f.finish();
        check(f.hits==4,"midday pulses cap "+f.hits);
        f.at(5,-6);c=f.start(3,1);f.finish();check(f.hits==4,"sickle roof");
    }

    /** At least two disjoint passages from the inner walk to the outer
     * gallery, over all paired attacks at all five pylon bearings. */
    static void escape(){
        boolean[] walk=walkable(Content.RITES.get("nameless"));
        Duel f=new Duel("nameless");
        for(int variant=0;variant<2;variant++)for(int move=6;move<=8;move++){
            for(int[] p:Observatory.PYLONS){
                f.b.restore(variant,31);
                f.at(p[0],p[1]);Cue c=f.start(move,3);
                for(int t=0;t<c.duration;t++){
                    int routes=0;
                    for(int i=0;i<16;i++){
                        double a=i*PI/8;
                        boolean clear=true;
                        for(double r=4;r<=16;r+=.5){
                            double x=r*cos(a),z=r*sin(a);
                            for(int s=-1;s<=1;s++){
                                double xx=x-s*.4*sin(a),zz=z+s*.4*cos(a);
                                int j=(int)round(zz)+20,k=(int)round(xx)+20;
                                if(!walk[j*41+k]||danger(c,t,CENTER.x+.5+xx,CENTER.z+.5+zz)){
                                    clear=false;break;
                                }
                            }
                            if(!clear)break;
                        }
                        if(clear&&++routes==2)break;
                    }
                    check(routes==2,"no escape "+move+" at "+t);
                }
            }
        }
    }
    public static void main(String[] args){
        sweep();sun();escape();
    }
}
