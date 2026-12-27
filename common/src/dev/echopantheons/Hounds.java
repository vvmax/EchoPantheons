package dev.echopantheons;

import static java.lang.Math.*;

/** Each shadow climbs out of its own warning circle. The upper and lower
 * jaws meet over the point sampled on the server every sixteen ticks. */
final class Hounds {
    final float x,y,z,size,pitch,bite,roll,poolZ,poolY,poolSize;
    static Hounds[] rise(Cue c,float time,float height){
        Hounds[] heads=new Hounds[3];
        for(int i=0;i<3;i++)heads[i]=new Hounds(c,time,i,31/height);
        return heads;
    }
    private Hounds(Cue c,float time,int slot,float scale){
        double u=c==null||c.marks<=slot?5:c.u[slot],v=c==null||c.marks<=slot?slot<2?slot==0?-4.21:4.21:0:c.v[slot];
        double d=time-16*slot,ready=smooth((d+16)/10),strike=smooth((d+4)/4);
        double show=smooth((time+36-3*slot)/8)*smooth((6-d)/5);
        size=(float)((1.11+.68*ready+.35*strike)*show);
        x=(float)(-v*scale);
        y=(float)(-(.79+.96*ready-.71*strike+(c==null?0:c.floor-c.y))*scale);
        // Leave the view out of the circle clear until the final lunge.
        double withdraw=(.69+1.11*ready)*(1-strike);
        z=(float)((withdraw-u)*scale+size*(6.85f*31/51+3*(1-strike)));
        poolZ=z+size*3.43f;
        poolY=c==null?0:(float)((c.y-c.floor)*scale);
        poolSize=(float)((.91+1.11*ready-1.11*strike)*show);
        pitch=(float)(-17-12*ready+34*strike);
        bite=(float)(25+42*ready-63*strike);
        roll=(float)(v*.9*(1-strike));
    }
    private static double smooth(double t){
        t=min(1,max(0,t));return t*t*(3-2*t);
    }
}
