package dev.echopantheons;

import static java.lang.Math.*;

/** The forge master's hot slag follows a low throwing arc. Shards fly
 * separately after the hammer breaks the stone, each stopping at cover. */
final class Smith {
    static final double ROCK=3.4*27/43,HEIGHT=3.4*21/43;
    static double rock(double limit,double t){return min(max(0,limit-.76),ROCK+max(0,t)*.85);}
    static double arc(double t){
        t=min(1,max(0,t));
        return HEIGHT+2.42*t*(1-t)-.73*t;
    }
    static Smith[] scatter(Cue c,float time,float height){
        if(time<0)return null;
        Smith[] parts=new Smith[3];
        for(int i=0;i<3;i++){
            double limit=c==null||i>=c.marks?14:c.u[i];
            if(time*.85<limit)parts[i]=new Smith(time,limit,c==null||i>=c.marks?(i-1)*.36:c.v[i],31/height);
        }
        return parts;
    }
    final float x,y,z;
    Smith(float t,double limit,double a,double scale){
        double d=min(limit,(t+1)*.85);
        x=(float)(-sin(a)*d*scale);
        z=(float)(-cos(a)*d*scale);
        y=(float)(-(.58+.61*min(1,t/3)+.36*sin(PI*d/limit))*scale);
    }
}
