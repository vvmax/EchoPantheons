package dev.echopantheons;

import static java.lang.Math.*;

/** Local render paths only. The eagle can finish its banking turn while
 * the server already warns about Zeus's next attack. */
final class Olympus {
    private Olympus(){}
    static final class Return {
        final int end;
        final double x,y,z;
        Return(Cue c,int end){
            this.end=end;
            double far=c.move.shape.equals("eagle")?c.limit:distance(c);
            x=c.wx(far,0);y=c.floor;z=c.wz(far,0);
        }
    }
    static double distance(Cue c){return c==null?10:max(1.7,min(13,c.range));}
    static void trident(Mesh.Pose p,double u,double v,double base,double time){
        if(time< -14||time>16)return;
        // Match the exact hand key on release and catch. The middle point
        // is the longest of the three. It stops on the original floor.
        double t=time<=0?(14+time)/14:max(0,min(1,(16-time)/13));
        double r=2.9/54.;
        p.flight=(float)max(.01,16*r*(1-t)+u*t);
        p.flightX=(float)(-3*r*(1-t)-v*t);
        p.flightY=(float)(40*r*(1-t)+(base+34.37*r)*t+1.67*sin(t*PI));
        p.spin=(float)(48+132*t);
    }

    static final class Eagle {
        final float x,y,z,yaw,pitch,roll,spread;
        private static double ease(double t){t=min(1,max(0,t));return t*t*(3-2*t);}
        /** A strike and a return share their terminal waypoint. */
        static Eagle pass(float strike,double limit){
            double t=ease((strike+18)/18);
            double distance=min(limit,max(.85,(strike+1)*.85));
            double arc=sin(t*PI);
            return new Eagle(t,distance,.91*arc,1.31+1.67*arc,
                    0,28*sin(t*PI*2-PI),-24*arc);
        }
        static Eagle back(double u,double v,double h,double time){
            double t=max(0,min(1,time/21)),angle=atan2(v,u);
            double lift=ease(t*3),bend=1.97*sin(PI*t);
            double forward=u-bend*sin(angle),side=v+bend*cos(angle);
            double finish=ease((t-.68)/.32);
            double face=angle*(1-finish)+PI*(ease(t*4)+finish);
            return new Eagle(1-ease(t),forward,side,h+1.31+2.7*lift,
                    toDegrees(face),-47*sin(2*PI*t),41*sin(PI*t));
        }
        private Eagle(double t,double u,double v,double h,double turn,double tilt,double bank){
            spread=(float)t;
            double scale=31/2.9;
            x=(float)(20.36*31/52.*(1-t)-v*scale*t);
            // Eagle's parent is a rotating pivot over Zeus's shoulder.
            y=(float)((41*31/52.-h*scale)*t);
            z=(float)(2.14*31/52.*(1-t)-u*scale*t);
            yaw=(float)(-6*(1-t)+turn);
            pitch=(float)(3*(1-t)+tilt*t);
            roll=(float)(-11*(1-t)+bank*t);
        }
    }
}
