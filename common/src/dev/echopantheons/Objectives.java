package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.Zones.*;

/** Attackable marks. A swing must actually point at a visible node, at
 * arm's length. Clients never send an objective ID or a claimed damage value. */
final class Objectives {
    private Objectives(){}
    static void knot(Zones out,Cue c,int i,double h,double r){
        if(!out.client||c.gone(i))return;
        double u=c.u[i],v=c.v[i];
        int tone=c.nicked(i)?SHIELD:OBJECT;
        out.ring(u,v,r+.33,.052,tone);
        out.vertical(u,v,.17,0,h,tone);
        if(c.kind.id.equals("mokosh")){
            out.spindle(u,v,h,r,c.nicked(i));return;
        }
        out.orb(u,v,h,r,tone);
        if(!c.nicked(i)){
            out.orb(u+.41,v,h,.16,tone);out.orb(u-.41,v,h,.16,tone);
        }
    }
    static boolean strike(Battle.Fighter from,Cue c,int first,int count,int hits,double h){
        return strike(from,c,first,count,hits,h,0,0);
    }
    // A moving objective has a fixed origin in the published cue. Its current
    // offset is derived from the attack clock on both sides.
    static boolean strike(Battle.Fighter from,Cue c,int first,int count,int hits,double h,double du,double dv){
        Realm world=from.realm();
        if(world==null||count==0)return false;
        // A node may be well away from its caster. Bound the query by all
        // live nodes and the swing reach plus the target radius, not the mob.
        double minX=Double.MAX_VALUE,maxX=-Double.MAX_VALUE,minZ=minX,maxZ=maxX;
        for(int i=first;i<first+count;i++)if(!c.gone(i)){
            double x=c.wx(c.u[i]+du,c.v[i]+dv),z=c.wz(c.u[i]+du,c.v[i]+dv);
            minX=min(minX,x);maxX=max(maxX,x);minZ=min(minZ,z);maxZ=max(maxZ,z);
        }
        if(maxX<minX)return false;
        int old=c.broken;
        double reach=max(maxX-minX,maxZ-minZ)*.5+4.4;
        for(Pilgrim p:world.nearby((minX+maxX)*.5,(minZ+maxZ)*.5,reach)){
            if(!(p instanceof Hero)||!eligible(from,p))continue;
            Hero player=(Hero)p;Condition state=player.state();
            if(state.swung<0||state.swung<world.now()-1||state.swung-state.lastCut<5)continue;
            int index=nearest(player,c,first,count,h,du,dv);
            if(index<0)continue;
            state.lastCut=state.swung;
            if(hits>1&&!c.nicked(index)){
                c.breakAt(8+index);
                player.overlay(player.tr("§6Ещё один удар","§6Strike once more"));
            }else{
                c.breakAt(index);
                if(from.raid()!=null)from.raid().objective(p.id());
                Chime.KNOT.send(player);
                player.overlay(player.tr("§bСвязь разорвана","§bLink severed"));
                from.signal(-1,0);
            }
        }
        return c.broken!=old;
    }
    static boolean eligible(Battle.Fighter from,Pilgrim p){
        Encounter fight=from.party();
        return p.eligible()&&(fight==null||fight.accepts(p.id())&&fight.involved(p));
    }
    private static int nearest(Hero p,Cue c,int first,int count,double h,double du,double dv){
        int answer=-1;double best=3.65;
        for(int i=first;i<first+count;i++){
            if(c.gone(i))continue;
            double x=c.wx(c.u[i]+du,c.v[i]+dv),z=c.wz(c.u[i]+du,c.v[i]+dv),y=c.floor+h;
            double a=x-p.x(),b=z-p.z(),dy=y-p.eye();
            double d=a*p.lookX()+b*p.lookZ()+dy*p.lookY();
            if(d<=0||d>best||a*a+b*b+dy*dy-d*d>.49)continue;
            if(!Sight.clear(p.world(),p.x(),p.eye(),p.z(),x,y,z,false))continue;
            best=d;answer=i;
        }
        return answer;
    }
    static int choose(Battle.Fighter f,Cue c,double x,double z,double max){
        int chosen=-1;
        for(int i=0;i<c.marks;i++){
            double gap=c.gap(i,x,z);
            if(c.gone(i)||gap>max)continue;
            max=gap;chosen=i;
        }
        return chosen;
    }
    static void fixtures(Cue c,String role,int number,double x,double z){
        Blueprint plan=Blueprint.get(c.kind.id);
        for(int i=0;i<number;i++){
            Blueprint.Cell cell=plan.find(role,i);
            if(cell==null)throw new IllegalStateException(c.kind.id+" "+role+" "+i);
            c.fixed(cell.offset.x+x,cell.offset.z+z);
        }
    }
    static Pilgrim closest(Battle.Fighter f,Cue c,double x,double z){
        if(f.realm()==null)return null;
        Pilgrim selected=null;
        double best=1.5;
        for(Pilgrim p:f.realm().nearby(x,z,best)){
            double gap=hypot(p.x()-x,p.z()-z);
            if(gap>best||!eligible(f,p))continue;
            selected=p;best=gap;
        }
        return selected;
    }
}
