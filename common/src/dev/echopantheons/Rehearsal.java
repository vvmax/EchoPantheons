package dev.echopantheons;

import dev.echopantheons.Battle.Fighter;
import dev.echopantheons.Roster.*;
import java.util.*;
import static java.lang.Math.*;

/**
 * A single attack on an open floor. The Chronicle and the offline album
 * share a recording made by the real combat clock. No Minecraft world,
 * entity registration, player inventory or network connection is involved.
 */
final class Rehearsal {
    final Kind kind;
    final int slot,phase,variant,wind,duration;
    final double target;
    final List<Frame> frames=new ArrayList<>();
    final Frame first;
    final Bounds bounds=new Bounds();
    private final Zones.Test test=new Zones.Test();

    static final class Frame {
        final Cue cue;
        final double x,y,z,yaw;
        final int time,flags;
        Frame(Actor body,Battle battle,Cue cue){
            this.cue=cue;
            x=body.x;y=body.y;z=body.z;yaw=body.yaw;
            time=battle.clock();
            int state=battle.state();
            if(cue.kind.flying&&cue.move.shape.equals("dash"))state|=Flight.AIR;
            if(cue.kind.rank.equals("final")){
                if(cue.phase==2)state|=Finale.ERASED;
                if(cue.phase>=3)state|=Finale.ALL<<Finale.LIT;
                if(cue.phase==4)state|=Finale.OPEN|Finale.CROWNED;
            }
            flags=state;
        }
        void draw(Stencil out){
            out.c=cue;
            Pattern.emit(cue,time,out);
        }
    }

    /** Fixed target. The test point is free to move without turning a
     * previously locked line or changing the location of a mirror. */
    private static double distance(Move m){
        switch(m.shape){
            case "slam":case "fist":case "jaws":case "paw":case "tactic":case "lunge":
            case "cone":case "line":case "guard":case "parry":case "combo":case "gaze":
                return min(6,m.reach*.7);
            case "wall":case "half":case "sector":return 6.5;
            default:return 6;
        }
    }
    static int directions(Kind kind,int action,int phase){
        if(Sequence.secondary(kind,action,phase))return 2;
        if(kind.id.equals("raijin")&&action==2)return 8;
        if(kind.id.equals("hel")&&action==3||kind.id.equals("stribog")&&action==2)return 2;
        return 1;
    }

    Rehearsal(Kind k,int action,int phase,int variant){
        kind=k;slot=action;this.phase=phase;this.variant=variant;
        if(action!=Cue.KNIFE&&action!=Cue.MELEE&&!k.inPhase(action,phase))
            throw new IllegalArgumentException("Unreachable move "+k.id+" / "+action+" / "+phase);
        Battle b=new Battle(k);
        Actor body=new Actor(1);
        Move m=Cue.resolve(k,action,phase);
        target=distance(m);
        if(k.flying&&m.shape.equals("dash"))body.y=3;
        if(k.id.equals("loki")&&m.shape.equals("swap"))body.summon("loki",-4,5,1);
        b.restore(variant,phase>=3&&k.rank.equals("final")?Finale.ALL:0);
        if(variant>0&&Sequence.secondary(k,action,phase)){
            if(k.id.equals("leshy"))b.consume(1);
            b.follow(action);
        }
        b.start(body,action,phase,0,target);
        wind=b.cue().wind;
        bounds.point(0,0,1.1);bounds.point(0,target,.7);
        while(b.busy()){
            if(frames.size()>=512)throw new IllegalStateException("Unfinished preview "+k.id);
            b.publish(body);
            Frame frame=new Frame(body,b,body.visible);
            frames.add(frame);
            bounds.point(frame.x,frame.z,.84);
            frame.draw(bounds);
            if(!b.pause(body))b.tick(body,true,0,target);
        }
        first=frames.get(0);
        duration=frames.size()-wind;
        if(duration<1)throw new IllegalStateException("Empty preview "+k.id);
    }

    // Geometric contact only. Height, facing, walls and previous hits
    // are intentionally not turned into fictitious damage numbers.
    int zone(int frame,double x,double z){
        if(frame<0||frame>=frames.size())return Zones.VOID;
        Frame f=frames.get(frame);
        return f.time<0?Zones.VOID:test.sample(f.cue,f.time,x,z);
    }

    private static final class Actor implements Fighter {
        final int id;
        double x,y,z,yaw;
        Cue visible;
        int charge=-1;
        boolean living=true;
        final Map<String,List<Fighter>> helpers=new HashMap<>();
        Actor(int id){this.id=id;}
        public double x(){return x;}
        public double y(){return y;}
        public double z(){return z;}
        public double floor(){return 0;}
        public double aim(){return 1;}
        public double healthRatio(){return 1;}
        public boolean visible(Object p){return true;}
        public boolean sky(Object p){return true;}
        public boolean standing(){return living;}
        public int identity(){return id;}
        public void release(){living=false;}
        public void charge(int index){charge=index;}
        public int charged(){return charge;}
        public void face(double a,double b){yaw=atan2(-a,b);}
        public boolean move(double a,double h,double b){x=a;y=h;z=b;return true;}
        public void signal(int move,int wind){}
        public void marker(double a,double h,double b,boolean active){}
        public void strike(Object player,Move move,double dx,double dz,int power){}
        public void summon(String type,double a,double b,int cap){
            List<Fighter> group=helpers.computeIfAbsent(type,t->new ArrayList<>());
            if(group.size()>=cap)return;
            Actor child=new Actor(group.size()+2);
            child.move(a,y,b);group.add(child);
        }
        public List<Fighter> children(String type){return helpers.getOrDefault(type,Collections.emptyList());}
        public void sync(Cue cue){
            visible=cue==null?null:Cue.decode(cue.kind,cue.encode());
            if(cue!=null&&visible==null)throw new IllegalStateException("Invalid rehearsal cue "+cue.kind.id);
        }
    }

    /** Project local combat geometry to world X/Z with north at the top. */
    abstract static class Stencil extends Zones {
        Cue c;
        Stencil(){super(true);}
        abstract void line(double x,double z,double endX,double endZ,double radius,int ink);
        abstract void sector(double x,double z,double inner,double outer,double angle,double half,int ink);
        abstract void pointer(double x,double z,double length,double angle,int ink);
        @Override final void strip(double a,double b,double u,double v,double radius,int ink){
            if(radius>0)line(c.wx(a,b),c.wz(a,b),c.wx(u,v),c.wz(u,v),radius,ink);
        }
        @Override final void arc(double a,double b,double inner,double outer,double angle,double half,int ink){
            if(outer>0&&half>.001)sector(c.wx(a,b),c.wz(a,b),inner,outer,angle+c.heading(),half,ink);
        }
        @Override final void arrow(double a,double b,double length,double angle,int ink){
            if(length>.05)pointer(c.wx(a,b),c.wz(a,b),length,angle+c.heading(),ink);
        }
        @Override void serpent(double range,double width,int sign,int ink){
            double step=range/24;
            for(int i=0;i<24;i++){
                double a=step*i,b=a+step;
                strip(a,Slavic.width(a,sign),b,Slavic.width(b,sign),width,ink);
            }
        }
        @Override void silk(double a,double b,double u,double v,double height,boolean cut){
            strip(a,b,u,v,.06,cut?SHIELD:OBJECT);
        }
        @Override void spindle(double a,double b,double h,double size,boolean cut){
            disc(a,b,size,cut?SHIELD:OBJECT);
        }
        @Override void screen(double a,double b,double radius){ring(a,b,radius,.06,GUIDE);}
        @Override void orb(double a,double b,double height,double radius,int ink){
            if(ink==OBJECT||ink==SHIELD)disc(a,b,radius,ink);
        }
    }

    static final class Bounds extends Stencil {
        double left,top,right,bottom;
        double x(){return (left+right)*.5;}
        double z(){return (top+bottom)*.5;}
        double side(){return max(7,max(right-left,bottom-top)+1.4);}
        void point(double x,double z,double r){
            left=min(left,x-r);top=min(top,z-r);right=max(right,x+r);bottom=max(bottom,z+r);
        }
        void line(double x,double z,double u,double v,double r,int ink){
            double dx=u-x,dz=v-z,d=hypot(dx,dz);
            if(d<1e-8)return;
            double a=dz*r/d,b=dx*r/d;
            point(x+a,z-b,0);point(u+a,v-b,0);
            point(x-a,z+b,0);point(u-a,v+b,0);
        }
        void sector(double x,double z,double inner,double outer,double angle,double half,int ink){
            point(x,z,0);
            point(x+outer*cos(angle-half),z+outer*sin(angle-half),0);
            point(x+outer*cos(angle+half),z+outer*sin(angle+half),0);
            for(int i=0;i<4;i++){
                double a=i*PI/2;
                if(cos(angle-a)>=cos(half)-1e-8)point(x+outer*cos(a),z+outer*sin(a),0);
            }
        }
        void pointer(double x,double z,double length,double angle,int ink){
            point(x,z,0);point(x+length*cos(angle),z+length*sin(angle),.22);
        }
    }
}
