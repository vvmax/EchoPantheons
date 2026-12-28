package dev.echopantheons;

import static java.lang.Math.*;

/**
 * An attack describes geometry exactly once. The server tests a player's feet
 * against the primitives. Both renderers draw the same primitives, in the same
 * local coordinate system, including the safe parts of a pattern.
 */
public abstract class Zones {
    static final int HAZARD=0,SAFE=1,PATH=2,GUIDE=3,HEAL=4,OBJECT=5,SHIELD=6,IMPACT=7,NEXT=8,VOID=9;
    static final double TAU=2*PI;
    final boolean client;
    Zones(boolean client){this.client=client;}
    abstract void strip(double u1,double v1,double u2,double v2,double radius,int kind);
    abstract void arc(double u,double v,double inner,double outer,double angle,double half,int kind);
    void disc(double u,double v,double radius,int kind){arc(u,v,0,radius,0,PI,kind);}
    void box(double a,double b,double c,double d,int kind){
        strip(a,(b+d)*.5,c,(b+d)*.5,abs(d-b)*.5,kind);
    }
    void ring(double u,double v,double r,double half,int kind){
        arc(u,v,max(0,r-half),r+half,0,PI,kind);
    }
    void beam(double a,double b,double r,double angle,double half,int kind){
        strip(a,b,a+r*cos(angle),b+r*sin(angle),half,kind);
    }
    void vertical(double u,double v,double r,double bottom,double top,int kind){}
    void arrow(double u,double v,double length,double angle,int kind){}
    void orb(double u,double v,double h,double radius,int kind){}
    void magic(){}
    void serpent(double range,double width,int sign,int style){}
    void countIn(double angle,double half,double remaining){}
    void exchange(double u,double v,double radius,double time){}
    void shadow(double u,double v,double angle,double progress){}
    void hoplon(double u,double v,double angle,double scale){}
    void cloud(double u,double v,double height){}
    void screen(double u,double v,double radius){}
    void crescent(double u,double v,double angle,int tone){}
    void spindle(double a,double b,double h,double size,boolean cut){}
    void silk(double u,double v,double x,double z,double height,boolean cut){}
    /** Server-side, reusable. Boundaries are inclusive and a safe area wins
     * an overlap. First contact identifies which of several zones was hit. */
    static final class Test extends Zones {
        double u,v;
        int result,part,counter;
        Test(){super(false);}
        int sample(Cue c,double time,double x,double z){
            u=c.along(x,z);v=c.across(x,z);
            result=VOID;part=-1;counter=0;
            Pattern.emit(c,time,this);
            return result;
        }
        private void record(int kind,int index){
            if(result==SAFE||result==HEAL)return;
            if(kind==SAFE||kind==HEAL||result==VOID){result=kind;part=index;}
        }
        private boolean physical(int kind){return kind==HAZARD||kind==SAFE||kind==HEAL||kind==IMPACT;}
        @Override void strip(double a,double b,double x,double z,double r,int kind){
            if(!physical(kind))return;
            int index=counter++;
            double dx=x-a,dz=z-b,du=u-a,dv=v-b;
            double dot=dx*du+dz*dv,length=dx*dx+dz*dz;
            if(dot<0||dot>length||length<1e-8)return;
            double cross=dv*dx-du*dz;
            if(cross*cross<=r*r*length)record(kind,index);
        }
        @Override void arc(double a,double b,double start,double end,double angle,double half,int kind){
            if(!physical(kind))return;
            int index=counter++;
            double du=u-a,dv=v-b,l=du*du+dv*dv;
            if(l>end*end||l<start*start)return;
            if(half<PI-1e-8&&du*cos(angle)+dv*sin(angle)<sqrt(l)*cos(half))return;
            record(kind,index);
        }
    }
}
