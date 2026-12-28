package dev.echopantheons;

import static dev.echopantheons.Zones.*;
import static java.lang.Math.*;

/** The crypt and oath hall are tied to the floor, even if the player
 * draws their guardian to an edge and attacks from a different direction. */
final class North {
    private North(){}
    private static void tiles(Cue c,Zones out,double low,double high,double depth,int color){
        double u=cos(c.turn),v=sin(c.turn);
        out.strip(c.centerU+low*u,c.centerV+low*v,c.centerU+high*u,c.centerV+high*v,depth,color);
    }
    static boolean emit(Cue c,double time,Zones out){
        String id=c.kind.id;
        int tick=(int)floor(time);
        double r=c.move.reach,w=c.move.width,a=c.centerU,b=c.centerV;
        switch(c.move.shape){
            case "half":
                if(!id.equals("hel"))return false;
                int side=((c.variant&1)==0?1:-1)*(c.phase>1&&tick>=40?-1:1);
                tiles(c,out,-1.5,1.5,r,SAFE);
                tiles(c,out,side*1.5,side*11,11,HAZARD);
                if(c.phase>1&&tick>=20&&tick<40)tiles(c,out,-side*1.5,-side*11,11,NEXT);
                if(out.client)for(int i=-4;i<=4;i++){
                    double h=.6+.48*cos(time*.26-i*.7);
                    double x=side*2*cos(c.turn)-i*2.35*sin(c.turn);
                    double z=side*2*sin(c.turn)+i*2.35*cos(c.turn);
                    out.vertical(a+x,b+z,.28,.05,h,HAZARD);
                }
                return true;
            case "rails":
                if(!id.equals("tyr"))return false;
                for(int sign=-1;sign<=1;sign+=2){
                    tiles(c,out,sign*1.5,sign*r,w,HAZARD);
                    if(out.client)for(double p=1.5;p<=r;p+=.5){
                        double x=a+cos(c.turn)*p*sign,z=b+sin(c.turn)*p*sign;
                        if(p==r||p==1.5)out.vertical(x,z,.22,0,1.4,SHIELD);
                        out.orb(x,z,.47+.14*abs(2*(p-1.5)/(r-1.5)-1),.124,HAZARD);
                    }
                }
                tiles(c,out,-1.5,1.5,w,SAFE);
                return true;
            case "combo":
                if(!id.equals("tyr")||c.phase<2)return false;
                double lateral=Sequence.sidestep(c,28);
                if(out.client&&tick<25&&abs(lateral)>.05){
                    out.arrow(0,0,abs(lateral),signum(lateral)*PI/2,GUIDE);
                    if(tick<15)out.arc(0,lateral,0,r,0,toRadians(w),NEXT);
                }
                out.arc(0,tick>14?lateral:0,0,r,0,toRadians(w),tick<0||tick%14==0?HAZARD:NEXT);
                return true;
            case "swap":
                if(!id.equals("loki"))return false;
                if(c.marks==0||c.broken!=0)return true;
                out.disc(0,0,r,tick==16?IMPACT:tick<0?HAZARD:NEXT);
                if(out.client){
                    out.vertical(0,0,.62,0,tick<16?.32:3,HAZARD);
                    if(tick<0){
                        out.disc(c.u[0],c.v[0],.83,OBJECT);
                        out.vertical(c.u[0],c.v[0],.58,0,3.8,OBJECT);
                        out.arrow(0,0,hypot(c.u[0],c.v[0]),atan2(c.v[0],c.u[0]),GUIDE);
                    }
                    out.exchange(c.u[0],c.v[0],r,time);
                }
                return true;
            case "dash":
                if(!id.equals("loki")||c.phase<2)return false;
                r=c.limit;
                int run=c.wolfTicks();
                if(out.client){
                    for(int i=0;i<20;i++){
                        double t=i/20.;
                        double lift=c.arc()*sin(t*PI);
                        out.orb((1-t)*r,2.1*lift,.9+2.35*abs(lift),.105,GUIDE);
                    }
                    if(tick<0){out.box(0,-w,r,w,PATH);out.arrow(0,0,min(r,2.6),0,HAZARD);}
                }
                if(tick>=0&&tick<run){
                    double x=Motion.distance(c,time);
                    out.box(max(0,x-1),-w,min(r,x+1),w,HAZARD);
                }
                return true;
            case "twins":
                if(!id.equals("odin"))return false;
                for(int i=0;i<c.marks;i++){
                    out.disc(c.u[i],c.v[i],r,HAZARD);
                    out.vertical(c.u[i],c.v[i],.22,0,tick<0?1:4.2,HAZARD);
                    if(out.client){
                        double k=time*.09+i*PI;
                        out.orb(c.u[i]+cos(k),c.v[i]+sin(k),2.3+sin(k*2)*.34,.23,OBJECT);
                    }
                }
                return true;
            case "sector":
                if(!id.equals("odin"))return false;
                // 3 quarter circles together occupy less than 35% of 33×33.
                for(int i=0;i<4;i++)out.arc(a,b,0,12.6,c.turn+PI*i/2,PI/4,i==0?SAFE:HAZARD);
                return true;
            case "pierce":
                if(!id.equals("odin")||c.phase==1)return false;
                if(tick<=0)out.strip(0,0,r,0,w,HAZARD);
                out.arc(a,b,0,12.6,c.turn,PI/4,tick==16?IMPACT:tick<=0?NEXT:tick<16&&out.client?HAZARD:NEXT);
                return true;
            default:return false;
        }
    }
}
