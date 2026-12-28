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
    static boolean available(Kind k,int action,int phase){
        if(action==Cue.KNIFE)return k.decoys()&&phase==1;
        if(action==Cue.MELEE)return k.elite&&(phase==1||phase==2&&k.touch(1)!=k.touch(2));
        return k.inPhase(action,phase);
    }
    // Count distinct diagrams on an open floor. Symmetric rotations which
    // produce the same strips (the oak, two opposite beams) only occur once.
    static int layouts(Kind k,int slot,int phase,boolean follow){
        if(slot>=Cue.PHASE)return 1;
        switch(k.moves[slot-1].shape){
            case "sector":case "phalanx":case "height":case "reflect":case "river":return 4;
            case "half":case "wind":case "bubbles":case "garden":case "weave":
            case "dusk":case "eclipse":case "beams":case "links":
            case "sundial":case "refraction":return 2;
            case "combo":return k.id.equals("tyr")&&phase>1?2:1;
            case "pierce":return k.id.equals("odin")&&phase>1?2:1;
            case "grove":return k.id.equals("leshy")?4:1;
            case "roots":return follow?1:k.id.equals("veles")?4:2;
            case "sun":return k.id.equals("poludnitsa")?(phase>1?6:2):phase>1?4:1;
            case "wave":return k.id.equals("vodyanoy")&&phase>1?3:1;
            case "springs":case "drums":case "night":return 3;
            case "rhythm":case "orbit":case "ledge":return 8;
            case "scales":return 6;
            case "blade":return phase>1?4:1;
            case "veil":return phase>1?6:2;
            default:return 1;
        }
    }
    static int directions(Kind kind,int action,int phase){
        int n=layouts(kind,action,phase,false);
        return Sequence.secondary(kind,action,phase)?n+layouts(kind,action,phase,true):n;
    }
    final boolean follow;
    final int layout;
    String order(Language lang){
        Cue c=first.cue;
        switch(c.move.shape){
            case "rhythm":
                StringJoiner order=new StringJoiner(" > ");
                for(int i=0;i<Japan.beats(phase);i++)order.add(lang.dir(Japan.sector(c,i)));
                return lang.tr("Барабаны  ","Drums  ")+order;
            case "scales":
                return BattleWords.caption(Egypt.sequence(c),lang==Language.EN)
                    .replace("Весы   ","").replace("Scales   ","").replace("→",">").replace("  "," ");
            default:return "";
        }
    }
    String label(Language lang){
        if(directions(kind,slot,phase)<2)return "";
        boolean chain=Sequence.secondary(kind,slot,phase);
        String title=chain?follow?lang.tr("В связке","Follow-up"):lang.tr("Обычный","Standard"):
            lang.tr("Рисунок","Pattern");
        return title+(layouts(kind,slot,phase,follow)>1?" "+(layout+1):"");
    }

    Rehearsal(Kind k,int action,int phase,int variant){
        kind=k;slot=action;this.phase=phase;this.variant=variant;
        if(!available(k,action,phase)||variant<0||variant>=directions(k,action,phase))
            throw new IllegalArgumentException("Unreachable move "+k.id+" / "+action+" / "+phase+" / "+variant);
        int basic=layouts(k,action,phase,false);
        follow=variant>=basic;layout=follow?variant-basic:variant;
        Battle b=new Battle(k);
        Actor body=new Actor(1);
        Move m=Cue.resolve(k,action,phase);
        target=distance(m);
        if(k.flying&&m.shape.equals("dash"))body.y=3;
        if(k.id.equals("loki")&&m.shape.equals("swap"))body.summon("loki",-4,5,1);
        b.restore(layout,phase>=3&&k.rank.equals("final")?Finale.ALL:0);
        if(action==Cue.KNIFE)b.illusion(true);
        if(follow){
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

    /** Sample the same motion and airborne equipment as the entity renderers.
     * For a recovery tail the player supplies a running Performance instance. */
    Mesh.Pose pose(int tick,Performance play){
        boolean active=tick<frames.size();
        Frame f=frames.get(active?tick:frames.size()-1);
        Cue c=active?f.cue:null;
        int action=active?slot:0,flags=active?f.flags:f.flags&~Flight.AIR;
        float speed=(flags&Flight.AIR)!=0?.23f:0;
        play.tick(kind,0,tick,c);
        Mesh.Pose pose=new Mesh.Pose(kind,42+tick,speed,action,tick,c).with(flags);
        play.apply(pose,action,tick,0,0,0,0);
        play.recall(pose,f.x,f.y,f.z,(float)toDegrees(f.yaw),tick,0);
        return pose;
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
