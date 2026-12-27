package dev.echopantheons;

import dev.echopantheons.Instinct.Local;
import dev.echopantheons.Roster.Kind;

import static java.lang.Math.*;

/** Small pools, one-block shores and short dives. Swim velocity is in
 * blocks per tick. The land attribute remains the native navigation speed. */
final class Swim {
    static final int WATER=1<<30;
    private double surface,depth,vx,vy,vz;
    private int side,bank,blocked,steer;
    private boolean wet;
    private Point pool,waypoint;
    private int next;
    static float land(Kind k){
        switch(k.id){
            case "nile_crocodile":return .18f;
            case "kappa_elder":return .20f;
            default:return k.speed;
        }
    }
    static double speed(Kind k){
        switch(k.id){
            case "nile_crocodile":return .27;
            case "kappa_scout":return .26;
            case "vodyanoy":case "kappa_elder":return .28;
            default:return .30;
        }
    }
    private static double draft(Kind k){
        switch(k.id){
            case "nile_crocodile":return .61;
            case "kappa_scout":return .69;
            case "kappa_elder":return .84;
            case "vodyanoy":return 1.25;
            default:return 1.41;
        }
    }
    static boolean water(Realm w,int x,int y,int z){
        String block=w.block(x,y,z);
        return block.equals("water")||block.equals("flowing_water")||block.equals("bubble_column");
    }
    static double surface(Realm w,int x,int y,int z){
        int top=y;
        for(int i=1;i<=3&&water(w,x,y+i,z);i++)top++;
        return top+1;
    }
    private static double cap(double a,double max){return a>max?max:a< -max?-max:a;}
    int mode(){return wet?WATER:0;}
    void begin(Realm w,Local m){
        int x=(int)floor(m.x()),z=(int)floor(m.z()),y=(int)floor(m.y()+.02);
        boolean here=water(w,x,y,z);
        // Keep steering while crossing the lip. Release once stable ground
        // is under the body, even if a foot still touches the side of a pool.
        boolean now=here||bank>0&&wet&&water(w,x,y-1,z);
        if(now!=wet){
            wet=now;m.motionChanged();
            vx=vy=vz=0;bank=blocked=steer=0;waypoint=null;
            if(!now){next=90;return;}
        }
        if(!wet)return;
        m.halt();
        if(here){
            surface=surface(w,x,y,z);
            int top=(int)surface-1;
            int base=top;
            if(water(w,x,top-1,z)){
                base--;
                if(water(w,x,base-1,z))base--;
            }
            depth=max(base+.02,surface-draft(m.species()));
            if(pool==null||pool.x!=x||pool.y!=top||pool.z!=z)pool=new Point(x,top,z);
        }
        if(bank>0)bank--;
        m.glide(0,0,0);
    }
    void hold(Local m){
        vx=vz=vy=0;bank=0;
        m.glide(0,0,0);
    }
    private void stroke(Local m,double x,double y,double z,boolean chase,boolean face){
        double dx=x-m.x(),dz=z-m.z(),range=hypot(dx,dz);
        if(face&&range>.1)m.face(dx,dz);
        double speed=speed(m.species());
        double step=min(speed,max(0,range-(chase?1.73:.04))*.36);
        double scale=step/max(.01,range);
        vx=vx*.28+dx*scale*.72;vz=vz*.28+dz*scale*.72;
        // Dive toward a submerged target. Surface to breathe or to cast
        // if there is no target. Do not follow a swimmer into a deep shaft.
        double h=chase&&y<surface-1.6?max(surface-2.7,min(depth,y+.15)):depth;
        if(bank>0)h=surface+.08;
        vy=cap(vy*.28+cap((h-m.y())*.52,.24)*.72,.24);
        if(!m.space(0,vy,0))vy=0;
        if(hypot(vx,vz)>.01&&!m.space(vx*1.35,0,vz*1.35)){
            double rise=surface-m.y()+.08;
            if(rise>0&&rise<=1.65&&m.space(0,rise,0)&&m.space(vx*1.4,rise,vz*1.4)){
                // Keep the correction vertical until the whole box clears
                // the step. Otherwise a wide creature catches its rear feet.
                bank=9;vy=min(.24,rise);
                vx=vz=0;
            }else{
                if(blocked++%24==0)side=side>0?-1:1;
                // Slide parallel to the face rather than rotating the
                // tangent back into it as the target angle changes.
                double ax=abs(dz)>abs(dx)?-signum(dz)*step*side:0;
                double az=abs(dz)>abs(dx)?0:signum(dx)*step*side;
                if(!m.space(ax*1.35,0,az*1.35)){side=-side;ax=-ax;az=-az;}
                if(m.space(ax*1.35,0,az*1.35)){vx=ax;vz=az;}
                else vx=vz=0;
                if(blocked>16)waypoint=null;
            }
        }else if(blocked>0)blocked--;
        m.glide(vx,vy,vz);
    }
    void toward(Local m,Point goal){
        stroke(m,goal.x+.5,goal.y,goal.z+.5,false,true);
    }
    void chase(Local m,double x,double y,double z){
        stroke(m,x,y,z,true,true);
    }
    void idle(Realm w,Local m,int tick,boolean anchor){
        if(!wet){
            if(anchor||m.species().elite||m.life().home==null)return;
            if(next>0){next--;return;}
            // One radial sample per direction. No shoreline or path scans.
            int k=floorMod(tick+m.identity(),8);
            for(int i=0;i<8;i++){
                double a=(i+k)*PI/4;
                int x=(int)floor(m.x()+cos(a)*3),z=(int)floor(m.z()+sin(a)*3);
                int y=(int)floor(m.y())-1;
                if(!water(w,x,y,z))continue;
                m.walk(x+.5,y+.2,z+.5,1.05);break;
            }
            next=76+floorMod(m.identity(),30);return;
        }
        if(anchor){hold(m);return;}
        if(waypoint==null&&steer<=0){
            steer=56+floorMod(tick+m.identity(),53);
            int k=floorMod(tick*19+m.identity(),12);
            for(int i=0;i<4;i++){
                double a=(k+3*i)*PI/6;
                int x=(int)floor(m.x()+cos(a)*2.65),z=(int)floor(m.z()+sin(a)*2.65);
                if(!water(w,x,pool.y,z))continue;
                waypoint=new Point(x,pool.y,z);break;
            }
        }
        steer--;
        if(waypoint!=null){
            if(steer<=0||hypot(m.x()-waypoint.x-.5,m.z()-waypoint.z-.5)<.2
                    ||!water(w,waypoint.x,waypoint.y,waypoint.z))waypoint=null;
            else{toward(m,waypoint);return;}
        }
        stroke(m,m.x(),depth,m.z(),false,false);
    }
}
