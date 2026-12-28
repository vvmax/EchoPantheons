package dev.echopantheons;

import dev.echopantheons.Instinct.Local;
import static java.lang.Math.*;

/** Short powered flights between local perches. Direct steering uses the
 * creature's real collision box. No paths are requested over unloaded land. */
final class Flight {
    static final int AIR=1<<29;
    // At rest leave a clear view of the beak, even from a low camera.
    static final double TALONS=1.65;
    private double vx,vz,vy,ground;
    private boolean flying,supported;
    private int obstacles,side;
    private Point waypoint;
    private long next,arrive;

    int mode(){return flying?AIR:0;}
    private void wings(Local m,boolean up){
        if(flying==up)return;
        flying=up;
        m.motionChanged();
    }
    private static double clip(double value,double amount){return max(-amount,min(amount,value));}
    private static boolean room(Realm w,Point q){
        return w.at(q).equals("air")&&w.at(q.plus(0,1,0)).equals("air");
    }
    /** Bounded column probe. A void or a tall drop never acts as a perch. */
    private static int ground(Realm w,int x,int top,int z){
        for(int i=1;i<=6;i++){
            Point p=new Point(x,top-i,z);
            if(!w.loaded(p))break;
            if(w.solid(p)||w.at(p).equals("water"))return p.y+1;
        }
        return Integer.MIN_VALUE;
    }
    void begin(Realm w,Local m){
        m.halt();
        int bed=ground(w,(int)floor(m.x()),(int)floor(m.y()+.06),(int)floor(m.z()));
        supported=bed!=Integer.MIN_VALUE;
        ground=supported?bed:m.y()-2;
    }
    private void steer(Local m,double x,double y,double z,double speed,boolean face){
        double dx=x-m.x(),dz=z-m.z(),d=hypot(dx,dz);
        double h=min(speed,d*.36)/max(.001,d);
        vx=.34*vx+.66*dx*h;
        vz=.34*vz+.66*dz*h;
        double climb=m.species().id.equals("hitodama")?.135:.22;
        vy=clip(vy*.32+clip((y-m.y())*.38,climb)*.68,climb);
        // Inspect only the next few ticks. Climb low obstacles, sidestep
        // high ones and keep the chosen side until clear of a corner.
        double probe=min(2.4,.56/max(.01,hypot(vx,vz)));
        if(!m.space(vx*probe,max(0,vy),vz*probe)){
            if(obstacles==0)side=(m.identity()&1)==0?1:-1;
            obstacles=9;
            if(supported&&m.y()-ground<2.66&&m.space(0,climb,0)){
                vx=vz=0;vy=climb;
            }else{
                double a=-vz*side,b=vx*side;
                if(!m.space(a*probe,0,b*probe)){a=-a;b=-b;side=-side;}
                if(m.space(a*probe,0,b*probe)){vx=a;vz=b;}
                else vx=vz=0;
                vy=min(0,vy);
            }
        }else if(obstacles>0)obstacles--;
        if(face&&d>.25)m.face(dx,dz);
        wings(m,!supported||m.y()-ground>.075||y>ground+.25||vy>.065);
        m.glide(vx,vy,vz);
    }
    void stop(Local m){
        vx=vy=vz=0;m.glide(0,0,0);
        wings(m,!supported||m.y()-ground>.12);
    }
    void land(Local m){
        if(supported&&m.y()<=ground+.001){stop(m);return;}
        vx=vz=0;vy=min(-.026,clip((ground-m.y())*.53,.24));
        m.glide(0,vy,0);wings(m,true);
    }
    private static double cruise(Local m){
        return m.species().id.equals("temple_ibis")?.24:m.species().speed;
    }
    void toward(Local m,Point target,boolean landing){
        double x=target.x+.5,z=target.z+.5,d=hypot(m.x()-x,m.z()-z);
        double y=max(ground+1.13,min(ground+2.35,target.y+1.23));
        if(landing&&d<7&&target.y>ground+.5){
            // Reach the cap before crossing its edge. Steering at the exact
            // cap height can converge just below it and circle indefinitely.
            y=target.y+.35;
            if(d<1.55&&m.y()<target.y+.07){
                x=m.x();z=m.z();
            }
        }else if(landing&&d<1.6)y=target.y+.08;
        steer(m,x,y,z,cruise(m),true);
    }
    void flee(Local m,double x,double z){
        double dx=m.x()-x,dz=m.z()-z,len=hypot(dx,dz);
        if(len<.1){dx=1;dz=0;}
        steer(m,m.x()+dx,ground+1.94,m.z()+dz,cruise(m),true);
    }
    void pursue(Local m,double x,double y,double z,int tick){
        double dx=x-m.x(),dz=z-m.z(),d=hypot(dx,dz);
        boolean spirit=m.species().id.equals("hitodama");
        double target=max(ground+.3,min(ground+(spirit?1.82:2.24),y+(spirit?1.32:1.04)));
        double extra=spirit?sin(tick*.13)*.15:sin(tick*.09)*.15;
        if(d>.15)m.face(dx,dz);
        double keep=spirit?5.3:2.55;
        if(spirit&&d<4.2)keep=6;
        double ratio=(d-keep)/max(.1,d);
        steer(m,m.x()+dx*ratio,target+extra,m.z()+dz*ratio,cruise(m),false);
    }
    /** A bird sometimes flies to a new perch within its own territory. */
    void idle(Realm w,Local m,Point home,int tick){
        if(m.species().id.equals("hitodama")){
            steer(m,m.x(),ground+1.18+.16*sin(tick*.119),m.z(),.1,false);
            return;
        }
        long now=w.now();
        if(next==0)next=now+20+floorMod(m.identity(),90);
        if(waypoint==null&&now>=next){
            next=now+108+floorMod(m.identity()^tick,100);
            double a=6.283185307*floorMod(tick*617+m.identity(),997)/997;
            int r=m.species().temper.equals("passive")?5:7;
            for(int i=0;i<3;i++,a+=2.08){
                int x=home.x+(int)round(cos(a)*r),z=home.z+(int)round(sin(a)*r);
                int y=ground(w,x,home.y+3,z);
                if(y==Integer.MIN_VALUE)continue;
                Point q=new Point(x,y,z);
                if(room(w,q)){waypoint=q;arrive=now+75;break;}
            }
        }
        if(waypoint!=null){
            if(now>=arrive||!w.loaded(waypoint)||hypot(waypoint.x+.5-m.x(),waypoint.z+.5-m.z())<.18){
                waypoint=null;
            }else{toward(m,waypoint,true);return;}
        }
        land(m);
    }
    /** Prefer a safe cap near the plaque. An owl at Athena's sanctuary
     * perches up high, a raven lands close enough to show the inscription. */
    static Point perch(Realm w,Local m,Point sign){
        boolean owl=m.species().id.equals("sacred_owl");
        if(owl){
            for(Archive.Site site:w.archive().near(sign,24)){
                if(!site.id().equals("athena")||!site.get("slab").equals(sign.toString()))continue;
                Point q=cap(w,m,sign,7);
                if(q!=null)return q;
            }
        }
        Point q=cap(w,m,sign,2);
        return q==null?sign.plus(0,1,0):q;
    }
    private static Point cap(Realm w,Local m,Point p,int distance){
        double best=Double.MAX_VALUE;Point answer=null;
        for(int i=-distance;i<=distance;i++)for(int j=-distance;j<=distance;j++){
            if(abs(i)+abs(j)>distance||i==0&&j==0)continue;
            int x=p.x+i,z=p.z+j;
            int y=ground(w,x,p.y+(distance>2?6:2),z);
            if(y==Integer.MIN_VALUE||distance>2&&y<p.y+2)continue;
            Point q=new Point(x,y,z);
            if(!w.solid(q.plus(0,-1,0))||!room(w,q))continue;
            double score=hypot(m.x()-(x+.5),m.z()-(z+.5))*.09+i*i+j*j;
            if(score<best){best=score;answer=q;}
        }
        return answer;
    }
}
