package dev.echopantheons;

import static java.lang.Math.*;

/** The native engines interpolate packets a few ticks behind the server.
 * A fast mover should stay in the middle of the visible hit area. */
final class Motion {
    double x,y,z;
    // At the end of a rush the tip of the muzzle reaches the last block.
    // Measured along the axis of travel from the moving model's origin.
    static double jaws(Cue c){
        return c.kind.id.equals("sobek")?1.75:c.kind.id.equals("nile_crocodile")?1.65:0;
    }
    static double distance(Cue c,double time){
        double r=c.move.shape.equals("lunge")||c.move.shape.equals("dash")?c.limit:c.move.reach;
        if(c.kind.id.equals("mountain_troll")&&c.action==1)return min(r,max(0,time*.85+1.80));
        return min(r,max(0,time+1)*.85)*max(0,1-jaws(c)/max(1,r));
    }
    static boolean breach(Cue c){
        return c.kind.aquatic&&c.floor>c.y+.01&&
            (c.move.shape.equals("lunge")||c.move.shape.equals("dash"));
    }
    boolean project(Cue cue,double time,double baseY){
        if(cue==null)return false;
        if(time<0){
            // Get the whole box above the lip before applying the first
            // forward impulse. A low ceiling still stops this via Fighter.move.
            if(time< -6||!breach(cue))return false;
            double t=min(1,(time+7)/6);
            x=cue.x;z=cue.z;y=cue.y+(cue.floor-cue.y)*t*t*(3-2*t);
            return true;
        }
        double u=0,v=0;
        y=baseY;
        switch(cue.move.shape){
            case "charge":u=min(cue.limit,max(0,time+1)*.85);break;
            case "veil":
                if(cue.marks<2||time>40)return false;
                double amount=Greek.progress(cue,time);
                u=cue.u[1]*amount;v=cue.v[1]*amount;
                break;
            case "lunge":{
                double r=distance(cue,time);
                u=r*cos(cue.turn);v=r*sin(cue.turn);
                y=breach(cue)?cue.floor:cue.y;
                break;
            }
            case "dash":{
                if(cue.kind.id.equals("loki")&&cue.phase>1&&time>=cue.wolfTicks()-1){
                    double t=min(1,(time-cue.wolfTicks()+1)/20.),lift=sin(PI*t);
                    u=(1-t)*cue.limit;v=lift*2.1*cue.arc();y=cue.y+lift*2.35*abs(cue.arc());
                }else{
                    u=distance(cue,time);
                    if(breach(cue))y=cue.floor;
                    if(cue.kind.flying){
                        u=min(cue.limit,u);
                        double t=min(1,(time+1)/cue.duration);
                        y=cue.y+(cue.floor-cue.y)*t*t*(3-2*t);
                    }
                }
                break;
            }
            case "leap":{
                double t=min(1,time/12.);
                u=cue.landing()*t;y=cue.y+4*cue.lift()*t*(1-t);
                break;
            }
            case "combo":
                v=Sequence.sidestep(cue,time);
                if(v==0||time>24)return false;
                break;
            default:return false;
        }
        x=cue.wx(u,v);z=cue.wz(u,v);
        return true;
    }
}
