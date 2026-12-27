package dev.echopantheons;

import dev.echopantheons.Archive.Row;
import dev.echopantheons.Battle.Fighter;
import static dev.echopantheons.Observatory.*;
import static java.lang.Math.*;

/** The claims live on a particular encounter. Approaching a post reserves it
 * against other leeches but never prevents a player from lighting it. */
final class Retinue {
    static final String LEECH="rune_leech",GUARD="echo_sentry";
    static final int CYCLE=400;
    private static final String[] OWNER=new String[5],UNTIL=new String[5],LOCK=new String[5];
    static{
        for(int i=0;i<5;i++){
            OWNER[i]="claw."+i;UNTIL[i]="lease."+i;LOCK[i]="parasite."+i;
        }
    }
    private static int dx(int i){return abs(PYLONS[i][0])>abs(PYLONS[i][1])?Integer.signum(PYLONS[i][0]):0;}
    private static int dz(int i){return dx(i)==0?Integer.signum(PYLONS[i][1]):0;}
    static Point outside(Point c,int i){return pillar(c,i).offset(dx(i),dz(i));}
    static boolean locked(Row d,int i,long now){return d.time(LOCK[i])>now;}
    private static boolean reserved(Row d,int i,long now){return d.time(UNTIL[i])>now;}
    private static boolean available(Row d,int i){return (d.number("signs")&1<<i)==0;}
    static void wave(Encounter e,Fighter f){
        Row d=e.record;Realm w=f.realm();
        if(d.time("reinforce")>w.now()||d.has("dismissed"))return;
        boolean present=false;
        for(Pilgrim p:w.players())if(e.accepts(p.id())&&e.involved(p)){present=true;break;}
        if(!present)return;
        d.set("reinforce",w.now()+CYCLE);
        int start=floorMod(d.number("cycle"),5);
        d.set("cycle",start==4?0:start+1);
        Point c=e.center;
        for(int i=0;i<5;i++){
            int slot=(start+i)%5;
            if(!available(d,slot)||reserved(d,slot,w.now()))continue;
            Point spawn=pillar(c,slot).offset(5*dx(slot),5*dz(slot));
            if(!clear(w,spawn,1))continue;
            f.summon(LEECH,spawn.x+.5,spawn.z+.5,2);
            break;
        }
        for(int i=0;i<5;i++){
            int slot=(start+2+i)%5;
            Point spawn=c.offset(PYLONS[slot][0]/2,PYLONS[slot][1]/2);
            if(!clear(w,spawn,3)||spawn.distanceSq(f.x(),f.y(),f.z())<3)continue;
            f.summon(GUARD,spawn.x+.5,spawn.z+.5,2);
            break;
        }
    }
    private static boolean clear(Realm w,Point p,int height){
        if(!w.loaded(p)||!w.solid(p.plus(0,-1,0)))return false;
        for(int i=0;i<height;i++)if(w.barrier(p.plus(0,i,0),false))return false;
        return true;
    }

    private Encounter leader;
    private final String id;
    private final boolean leech;
    private int slot=-1,roster;
    private Point goal;
    private long next;
    Retinue(String id,boolean leech){this.id=id;this.leech=leech;}
    boolean accepts(java.util.UUID player){return leader!=null&&leader.accepts(player);}
    boolean ready(Realm w,String master){
        if(leader==null||!leader.living()||roster!=leader.record.number("count")){
            leader=Encounter.resume(w,master);
            if(leader==null||!leader.kind.id.equals("nameless"))return false;
            roster=leader.record.number("count");
        }
        return !leader.record.has("dismissed")&&!leader.record.has("fading");
    }
    private void find(Realm w,Fighter f){
        Row d=leader.record;long now=w.now();
        double best=24*24;
        for(int i=0;i<5;i++){
            if(!available(d,i))continue;
            boolean own=id.equals(d.get(OWNER[i]));
            if(!own&&reserved(d,i,now))continue;
            Point g=outside(leader.center,i);
            double distance=g.distanceSq(f.x(),f.y(),f.z());
            if(!own&&distance>best||!clear(w,g,1))continue;
            best=distance;slot=i;goal=g;
            if(own)break;
        }
        if(slot<0){next=now+12;return;}
        d.set(OWNER[slot],id);
        d.set(UNTIL[slot],now+16);
    }
    void leave(){
        if(slot<0||leader==null)return;
        Row d=leader.record;
        if(id.equals(d.get(OWNER[slot]))){
            d.set(LOCK[slot],0);d.set(UNTIL[slot],0);d.set(OWNER[slot],"");
        }
        slot=-1;goal=null;
    }
    /** Returns true while movement is controlled by this goal. Native path
     * finding only takes over after a collision. Targeting remains enabled. */
    boolean attend(Realm w,Fighter f,boolean casting){
        if(!leech||leader==null)return false;
        Row d=leader.record;long now=w.now();
        if(slot>=0&&(!available(d,slot)||!id.equals(d.get(OWNER[slot]))))leave();
        if(slot<0&&now>=next)find(w,f);
        if(slot<0)return false;
        if(d.time(UNTIL[slot])<=now+8)d.set(UNTIL[slot],now+16);
        double x=goal.x+.5-f.x(),z=goal.z+.5-f.z(),dist=hypot(x,z);
        Instinct.Local actor=f instanceof Instinct.Local?(Instinct.Local)f:null;
        if(dist<.24&&abs(f.y()-goal.y)<.4){
            if(actor!=null)actor.halt();
            if(!casting)f.face(-dx(slot),-dz(slot));
            if(d.time(LOCK[slot])<=now+6)d.set(LOCK[slot],now+12);
            return true;
        }
        d.set(LOCK[slot],0);
        if(casting)return true;
        f.face(x,z);
        double step=min(1,.18/max(.01,dist));
        if(abs(f.y()-goal.y)<.51&&f.move(f.x()+x*step,goal.y+.02,f.z()+z*step)){
            if(actor!=null)actor.halt();
        }else if(actor!=null&&now%12==0)actor.walk(goal.x+.5,goal.y,goal.z+.5,1.1);
        return true;
    }
}
