package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import dev.echopantheons.Battle.Fighter;

/** Decisions made once, before the first warning packet. No world queries
 * from renderers. Only the compact result from the server reaches the client. */
final class Tactics {
    private Tactics(){}
    static List<Pilgrim> targets(Fighter f,Cue c,double radius){
        List<Pilgrim> players=new ArrayList<>();
        Realm w=f.realm();
        if(w==null)return players;
        Encounter raid=f.party();
        for(Pilgrim p:w.nearby(c.x,c.z,radius+.01)){
            if(!p.eligible()||raid!=null&&(!raid.accepts(p.id())||!raid.involved(p)))continue;
            double u=c.along(p.x(),p.z()),v=c.across(p.x(),p.z());
            if(u*u+v*v>radius*radius||abs(p.y()-c.floor)>4)continue;
            if(!c.has(Cue.PIERCING)&&!Sight.clear(w,c.x,c.y+c.kind.height*.6,c.z,p.x(),p.y()+1,p.z(),false))continue;
            players.add(p);
        }
        players.sort(Comparator.comparing(Pilgrim::id));
        return players;
    }
    private static void marks(Fighter f,Cue c,double tx,double tz,int cursor){
        List<Pilgrim> list=targets(f,c,20);
        if(list.isEmpty()){c.add(tx,tz);return;}
        for(int i=0;i<list.size()&&c.marks<4;i++){
            Pilgrim p=list.get((i+cursor)%list.size());
            c.add(p.x(),p.z());
        }
    }
    private static boolean ground(Realm w,double x,double y,double z){
        Point p=new Point((int)floor(x),(int)floor(y+.1),(int)floor(z));
        return w.loaded(p)&&w.solid(p.plus(0,-1,0))&&!w.barrier(p,false)&&!w.barrier(p.plus(0,1,0),false);
    }
    /** Prefer a safe rune with a walkable approach and a landing tile. */
    static float opening(Fighter f,Cue c,int count,double distance){
        double start=-c.heading()+(c.variant%count)*2*PI/count;
        Realm w=f.realm();
        if(w==null)return (float)start;
        int best=-1;
        double chosen=start;
        for(int i=0;i<count;i++){
            double a=start+i*2*PI/count,dx=cos(a),dz=sin(a);
            int score=0;
            for(int j=0;j<3;j++){
                double r=distance*(.45+j*.24);
                for(int side=-1;side<=1;side++){
                    double x=c.centerU+r*dx-side*dz,z=c.centerV+r*dz+side*dx;
                    if(ground(w,c.wx(x,z),c.floor,c.wz(x,z)))score+=side==0?3:1;
                }
            }
            if(score>best){best=score;chosen=a;}
            if(score==15)break;
        }
        return (float)chosen;
    }
    /** Cast once for a warning, again at release, and check just the short
     * moving interval in flight. A late wall can only shorten a warning.
     * The area sampled for hits extends one block beyond the center. */
    static boolean clipShot(Fighter f,Cue c,int tick){
        Realm w=f.realm();
        if(w==null)return false;
        boolean hammer=c.move.shape.equals("hammer");
        double start=0,end=c.limit;
        if(tick>0){
            start=max(0,(hammer?c.hammer(tick-1):Motion.distance(c,tick-1))-.02);
            end=min(end,(hammer?c.hammer(tick):Motion.distance(c,tick))+1);
        }
        if(start>=end)return false;
        double x=c.wx(start,0),y=c.y+c.origin()+start*c.pitch,z=c.wz(start,0);
        // Sight skips the launch cell. In flight that cell can itself
        // have been filled since the previous tick.
        boolean buried=start>0&&w.blocksRay((int)floor(x),(int)floor(y),(int)floor(z),false);
        double depth=buried?start:start+Sight.reach(w,x,y,z,c.dx,c.pitch,c.dz,end-start);
        float before=c.limit;
        if(tick<=0&&c.archery())depth=min(depth,f.alliedCover(c));
        if(depth<end)c.limit=(float)max(0,depth);
        if(tick>=0&&c.limit==before)return false;
        if(hammer)c.duration=max(1,2*(int)ceil(c.limit));
        else c.duration=max(tick+1,max(1,(int)ceil((c.limit-(c.kind.id.equals("mountain_troll")?.95:0))/.85)));
        return c.limit<before;
    }
    /** Intersection of the announced lane with the leash sphere. Reserve
     * vertical room for the body, even when it comes up from the water.
     * Clipping is decided before release and travels in the normal Cue. */
    private static double edge(double u,double v,double height,double radius){
        return max(0,u+sqrt(max(0,radius*radius-height*height-v*v))-.125);
    }
    // A lateral attack can cross the rim even when its target is in bounds.
    // Prefer a full step in either direction. If both would leave the arena,
    // use the available part of the chord on the side nearest the centre.
    static void step(Fighter f,Cue c,double u,double v){
        Encounter fight=f.raid();
        if(fight!=null){
            double length=hypot(u,v),height=abs(c.y-fight.center.y);
            for(int side=0;side<2;side++){
                double along=(c.centerU*u+c.centerV*v)/length;
                double across=(c.centerV*u-c.centerU*v)/length;
                double room=edge(along,across,height,fight.radius());
                if(room>=length)break;
                if(side==0){
                    v=copySign(abs(v),c.centerV);
                }else{
                    u*=room/length;v*=room/length;
                }
            }
        }
        c.point(u,v);
    }
    private static void leap(Encounter fight,Cue c){
        double r=fight.radius(),h=abs(c.y-fight.center.y);
        double d=min(c.range,edge(c.centerU,c.centerV,h,r));
        double g0=r*r-fight.center.distanceSq(c.x,c.y,c.z);
        double g1=r*r-fight.center.distanceSq(c.wx(d,0),c.y,c.wz(d,0));
        // At time t, the chord has (1-t)*g0 + t*g1 + d²*t*(1-t) to spare.
        // Lifting the body by 4*l*t*(1-t) costs at most (8*h*l+4*l²)*t*(1-t).
        // The bound also covers the frames between two server positions.
        double spare=sqrt(max(0,g0-.001))+sqrt(max(0,g1-.001));
        double lift=min(Cue.APEX,sqrt(h*h+(d*d+spare*spare)*.25)-h);
        if(d<c.range||lift<Cue.APEX)c.point(d,lift);
    }
    static void lane(Fighter f,Cue c){
        Encounter fight=f.raid();
        if(fight==null)return;
        String shape=c.move.shape;
        boolean lunge=shape.equals("lunge"),dash=shape.equals("dash");
        if(!lunge&&!dash&&!shape.equals("charge"))return;
        double height=max(abs(c.y-fight.center.y),abs(c.floor-fight.center.y));
        double u=c.centerU,v=c.centerV;
        if(lunge){
            // Sobek tracks a player until lock. Recompute from the original
            // length, never from the shorter lane of the previous heading.
            double a=cos(c.turn),b=sin(c.turn);
            u=c.centerU*a+c.centerV*b;v=c.centerV*a-c.centerU*b;
            c.limit=(float)c.move.reach;
        }
        double room=edge(u,v,height,fight.radius());
        double reach=min(c.limit,room+Motion.jaws(c));
        c.limit=(float)reach;
        c.duration=max(1,(int)ceil(c.limit/.85));
        if(dash&&c.kind.id.equals("loki")&&c.phase>1){
            c.duration+=20;
            // Put the return arc on the side of the arena centre. At
            // either end the remaining clearance limits its sideways lift.
            double far=max(abs(u),abs(u-reach));
            double gap=max(0,fight.radius()*fight.radius()-far*far-v*v-height*height-.01);
            // The straight chord gains reach²*t*(1-t) of squared clearance.
            // sin(pi*t) <= 4*t*(1-t), including between rendered frames.
            double bend=min(1,(gap+reach*reach*.25)/(2.1*2.1+2.35*2.35+4.7*height));
            c.turn=(float)copySign(bend,v==0?1:v);
            c.flags|=Cue.ARC;
        }
    }
    static void prepare(Fighter f,Cue c,double tx,double tz,int cursor){
        Encounter fight=f.raid();
        if(fight!=null){
            c.centerU=(float)c.along(fight.center.x+.5,fight.center.z+.5);
            c.centerV=(float)c.across(fight.center.x+.5,fight.center.z+.5);
        }
        String id=c.kind.id;
        switch(c.move.shape){
            case "mark":marks(f,c,tx,tz,cursor);break;
            case "combo":
                if(fight!=null&&id.equals("tyr")&&c.phase>1)step(f,c,0,Sequence.sidestep(c,28));
                break;
            case "leap":if(fight!=null)leap(fight,c);break;
            case "dash":
                if(c.kind.flying){
                    // Talons reach ahead of the body. Land short, or pass
                    // beyond a point-blank target, leaving room to retaliate.
                    double distance=hypot(tx-c.x,tz-c.z);
                    c.limit=(float)min(c.move.reach,distance<2.5?distance+Flight.TALONS:distance-Flight.TALONS);
                    c.duration=(int)ceil(c.limit/.85);
                }
                break;
            case "bolt":case "hammer":clipShot(f,c,-1);break;
            case "mirror":
                // Clones are flagged independently of display names and are
                // only ever owned by their original Loki.
                int count=Sequence.summons(c.kind,c.move,c.phase);
                for(int i=0;i<count;i++){
                    double angle=2*PI*(i+.33)/count;
                    double a=c.centerU+cos(angle)*7,b=c.centerV+sin(angle)*7;
                    if(f.realm()!=null&&!ground(f.realm(),c.wx(a,b),c.floor,c.wz(a,b))){
                        a=cos(angle)*3;b=sin(angle)*3;
                    }
                    c.point(a,b);
                }
                break;
            case "swap":
                if(id.equals("loki")){
                    double distance=0;
                    for(Fighter actor:f.children(id)){
                        double r=hypot(actor.x()-f.x(),actor.z()-f.z());
                        if(r<distance||r>26)continue;
                        distance=r;c.marks=0;c.add(actor.x(),actor.z());c.special=actor.identity();
                    }
                }
                break;
            case "twins":
                if(id.equals("odin")){
                    c.add(tx,tz);
                    for(Pilgrim other:targets(f,c,22))if(hypot(other.x()-tx,other.z()-tz)>=4.75){
                        c.add(other.x(),other.z());break;
                    }
                    if(c.marks<2){
                        double sign=(c.v[0]-c.centerV>0)?-1:1;
                        c.point(c.u[0],c.v[0]+5.5*sign);
                    }
                }
                break;
            case "sector":
                if(id.equals("odin"))c.turn=opening(f,c,4,11);
                break;
            case "pierce":
                if(id.equals("odin"))c.turn=(float)((c.variant%2==0?1:-1)*PI*.5);
                break;
            case "half":case "rails":c.turn=(float)-c.heading();break;
            default:break;
        }
    }
}
