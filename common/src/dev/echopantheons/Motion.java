package dev.echopantheons;

import static java.lang.Math.*;

/** The native engines interpolate packets a few ticks behind the server.
 * A fast mover should stay in the middle of the visible hit area. */
final class Motion {
    double x,y,z;
    static double distance(Cue c,double time){return min(c.move.reach,max(0,time+1)*.85);}
    boolean project(Cue cue,double time,double baseY){
        if(cue==null||time<0)return false;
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
                y=cue.y+min(1,(time+1)*.5)*max(0,cue.floor-cue.y);
                break;
            }
            case "dash":{
                int run=Sequence.run(cue.move);
                if(cue.kind.id.equals("loki")&&cue.phase>1&&time>=run-1){
                    double t=min(1,(time-run+1)/20.),lift=sin(PI*t);
                    u=(1-t)*cue.move.reach;v=lift*2.1;y=cue.y+lift*2.35;
                }else{
                    u=distance(cue,time);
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
                u=cue.range*t;y=cue.y+7.6*t*(1-t);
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
