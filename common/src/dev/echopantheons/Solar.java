package dev.echopantheons;

import static dev.echopantheons.Zones.*;
import static java.lang.Math.*;

/** All roofs have priority over every wave, including the ones outside
 * the current band. Rings share one victim set for the entire invocation.
 * A full turn of Lady Midday's three sickles costs at most one hit. */
final class Solar {
    private Solar(){}
    static boolean noon(Cue c){return c.move.shape.equals("noon");}
    static boolean flash(Cue c){return noon(c)||c.move.shape.equals("sun")&&c.kind.id.equals("dazhbog");}
    static boolean harvest(Cue c){return c.move.shape.equals("sun")&&c.kind.id.equals("poludnitsa");}
    static int gap(Cue c){return noon(c)?24:harvest(c)?20:18;}
    static int waves(Cue c){return noon(c)?2:harvest(c)?4:3;}
    static boolean beat(Cue c,int tick){
        return (flash(c)||harvest(c))&&tick>=0&&tick<c.duration&&tick%gap(c)==0;
    }
    static String tip(Cue c,int t,boolean en){
        if(harvest(c))return en?"Moving sickles • find shade":"Серпы • встаньте в тень";
        String side=noon(c)?en?"Inward":"К центру":en?"Outward":"От центра";
        int elapsed=t<0?c.resume:t;
        int n=min(waves(c),1+(elapsed+gap(c)-1)/gap(c));
        return side+" "+n+"/"+waves(c)+(en?" • seek shade":" • в тень");
    }

    /** Concentric bands split the area, not the radius. At no point
     * does the entire disk hit the arena. Show the next band before it
     * strikes, and close the bright rim when it is safe to cross. */
    static void burst(Cue c,Zones out,double time){
        int count=waves(c),gap=gap(c);
        boolean inward=noon(c);
        int tick=(int)floor(time);
        double x=c.centerU,z=c.centerV;
        for(int i=0;i<count;i++){
            int delay=i*gap-tick;
            if(delay!=0&&!out.client)continue;
            int k=inward?count-i-1:i;
            double radius=c.move.reach;
            double inner=radius*sqrt(k/(double)count);
            double outer=radius*sqrt((k+1.)/count);
            if(delay< -2)continue;
            int kind=delay<=0?IMPACT:delay<=gap||i==0?HAZARD:NEXT;
            out.arc(x,z,inner,outer,0,PI,kind);
            if(!out.client||kind==NEXT)continue;
            for(int j=0;j<8;j++){
                double a=j*PI*.25+(inward?PI*.125:0);
                double extent=min(1.42,(outer-inner)*.6);
                double d=inward?outer-.5:max(.8,inner+.5);
                out.arrow(x+cos(a)*d,z+sin(a)*d,extent,a+(inward?PI:0),kind);
                if(delay<5){
                    double r=(inner+outer)*.5;
                    out.vertical(x+r*cos(a),z+r*sin(a),.33,.03,delay>0?.25:1.04,SHIELD);
                }
            }
        }
    }

    static void sickles(Cue c,Zones out,double time){
        double x=c.centerU,z=c.centerV,r=c.move.reach;
        int direction=(c.variant&1)==0?1:-1;
        double angle=direction*max(0,time)*PI/30;
        for(int i=0;i<3;i++){
            double a=angle+i*Zones.TAU/3;
            out.arc(x,z,0,r,a,PI/9,HAZARD);
            if(!out.client)continue;
            for(int k=0;k<3;k++){
                double d=2.8+3.1*k;
                out.arrow(x+d*cos(a),z+d*sin(a),1.62,a+direction*PI/2,HAZARD);
            }
            double tip=a+direction*PI/9;
            out.vertical(x+(r-.54)*cos(tip),z+(r-.54)*sin(tip),.38,.05,1.43,SHIELD);
        }
    }
}
