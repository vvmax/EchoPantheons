package dev.echopantheons;

import static dev.echopantheons.Zones.*;
import static java.lang.Math.*;
import dev.echopantheons.Roster.Move;

/** A negative local time is the windup. Preview-only shapes never deal damage. */
final class Pattern {
    private Pattern(){}
    static double progress(double t,int ticks){return min(1,max(0,t/max(1,ticks-1)));}
    static void emit(Cue c,double time,Zones out){
        Move move=c.move;
        int tick=(int)floor(time);
        double t=max(0,time),r=move.reach,w=move.width,d=c.range,angle;
        boolean active=time>=0,preview=out.client&&!active;
        String id=c.kind.id;
        boolean second=c.phase>=2;
        double percent=progress(t,c.duration);
        if(c.kind.group==0&&North.emit(c,time,out))return;
        if(c.kind.group==1&&Slavic.emit(c,time,out))return;
        if(c.kind.group==2&&Japan.emit(c,time,out))return;
        if(c.kind.group==3&&Egypt.emit(c,time,out))return;
        if(c.kind.group==4&&Greek.emit(c,time,out))return;
        if(c.kind.group==5&&Convergence.emit(c,time,out))return;
        switch(move.shape){
            case "shift":
                out.ring(0,0,r*max(.02,min(1,-time/c.wind)),.12,GUIDE);
                out.vertical(0,0,.68,0,3.8,GUIDE);
                return;
            case "guard":case "parry":
                out.arc(0,0,1.05,1.35,0,toRadians(w),SHIELD);
                out.vertical(1.05,0,.54,0,1.45,SHIELD);return;
            case "call":case "mirror":{
                int n=move.shape.equals("mirror")?(second?4:3):(int)r;
                if(id.equals("hel")&&second)n=3;
                for(int i=0;i<n;i++){
                    double a=Zones.TAU*i/n,x=cos(a)*3,z=sin(a)*3;
                    if(i<c.marks){x=c.u[i];z=c.v[i];}
                    out.disc(x,z,.85,OBJECT);
                    out.vertical(x,z,.68,.03,1.4,OBJECT);
                }
                return;
            }
            case "leap":
                out.disc(d,0,r,tick>=0&&tick<12?PATH:HAZARD);
                if(preview)out.arrow(0,0,d,0,PATH);
                return;
            case "mark":
                for(int i=0;i<c.marks;i++){
                    out.disc(c.u[i],c.v[i],r,HAZARD);
                    out.vertical(c.u[i],c.v[i],.14,.04,active?6:.75,HAZARD);
                    if(id.equals("thor")&&second){
                        out.disc(c.u[i],c.v[i]+3,r,HAZARD);
                        out.vertical(c.u[i],c.v[i]+3,.14,.04,active?6:.75,HAZARD);
                    }
                }
                return;
            case "swap":out.disc(d,0,r,HAZARD);return;
            case "triple":for(int i=-1;i<=1;i++)out.disc(d,i*4,r,HAZARD);return;
            case "beats":
                for(int i=0;i<3;i++){
                    if(tick>14*i+4)continue;
                    int type=tick==14*i||tick<0&&i==0?HAZARD:NEXT;
                    out.disc(d,(i-1)*3,r,type);
                    out.vertical(d,(i-1)*3,.18,0,tick>=14*i?4:.48,type);
                }
                return;
            case "echo":out.disc(d*.5,0,r,HAZARD);out.disc(d,0,r,HAZARD);return;
            case "garden":
                out.box(d-1.5,-4.5,d+1.5,-1.5,HEAL);
                out.box(d-1.5,1.5,d+1.5,4.5,HAZARD);return;
            case "twins":case "vortex":
                out.disc(d,-3,r,HAZARD);out.disc(d,3,r,HAZARD);
                if(move.shape.equals("vortex")){
                    out.vertical(d,-3,.72,0,3,HAZARD);out.vertical(d,3,.72,0,3,HAZARD);
                }
                return;
            case "ring":{
                // Thor drives the bottom edge of the hammer into the ground
                // in front of his right knee. The warning shares that origin.
                boolean slam=c.kind.id.equals("thor");
                double u=slam?1.48:c.kind.id.equals("raijin")?22*c.kind.height/52.:0,v=slam?.26:0;
                if(preview){
                    out.ring(u,v,r,.12,PATH);
                    for(int i=0;i<8;i++)out.arrow(u,v,2.4,i*PI/4,HAZARD);
                }
                if(slam&&out.client){
                    out.strip(u,v-.46,u,v+.46,.105,time<0?NEXT:IMPACT);
                    if(time>=0&&time<9)for(int i=0;i<6;i++)out.beam(u,v,1.52,i*PI/3,.07,GUIDE);
                }
                out.ring(u,v,(t+1)*r/c.duration,w,HAZARD);
                return;
            }
            case "tide":
                out.strip(0,0,r,0,w,HAZARD);
                if(out.client)for(double p=.36;p<=r;p+=.76){
                    double h=.21+.08*sin(time*.27+p*1.72);
                    for(int s=-1;s<=1;s+=2)out.vertical(p,s*(w-.08),.09,0,active?h*4:h,GUIDE);
                }
                return;
            case "wave":{
                if(preview){out.box(0,-w,r,w,PATH);out.arrow(0,0,min(4,r),0,HAZARD);}
                double x=min(r,(t+1)*.85);
                out.strip(x,-w,x,w,.87,HAZARD);
                if(out.client)for(double p=-w;p<=w;p+=.8)out.vertical(x,p,.38,0,.4+.28*abs(sin(t*.31+p)),IMPACT);
                return;
            }
            case "hammer":case "dash":case "bolt":{
                boolean missile=move.shape.equals("bolt"),hammer=move.shape.equals("hammer");
                if(hammer||missile)r=c.limit;
                boolean dive=c.kind.flying&&move.shape.equals("dash");
                double front=dive?Flight.TALONS+.05:max(1,Motion.jaws(c)+.04);
                if(dive)r=min(r,c.limit+front);
                double x=hammer?c.hammer(t):min(dive?c.limit:r,Motion.distance(c,t));
                if(preview||hammer&&out.client){
                    out.box(0,-w,r,w,PATH);
                    out.arrow(.38,0,min(3,r*.75),0,HAZARD);
                    if(hammer)out.arrow(r-.25,0,2.5,PI,HAZARD);
                }
                if(!active)return;
                out.box(max(0,x-1),-w,min(r,x+front),w,HAZARD);
                if(missile&&!c.projectile()){
                    out.orb(x,0,max(.25,c.origin()+c.pitch*x),.22,IMPACT);
                    if(out.client&&id.equals("hitodama"))for(int i=1;i<=7;i++){
                        double a=x-i*.17;
                        if(a>0)out.orb(a,sin(i*.87+t)*.12,max(.25,c.origin()+c.pitch*a)+.027*i,.18-.019*i,GUIDE);
                    }
                }
                return;
            }
            case "sweep":{
                double v=-5+10*percent;
                if(preview)out.arrow(r*.5,-5,9.5,PI*.5,PATH);
                out.strip(0,v,r,v,w,HAZARD);return;
            }
            case "snake":{
                double x=r*(t+1)/c.duration;
                if(out.client)for(int i=0;i<18;i++){
                    double a=r*i/18,b=r*(i+1)/18;
                    out.strip(a,2*sin(.67*a),b,2*sin(.67*b),w,PATH);
                }
                if(active)out.box(x-1.15,2*sin(.67*x)-w,x+1.15,2*sin(.67*x)+w,HAZARD);
                return;
            }
            case "lanes":for(int i=-1;i<=1;i++)out.strip(0,i*3,r,i*3,w,HAZARD);return;
            case "rails":
                out.strip(0,2,r,2,w,HAZARD);out.strip(0,-2,r,-2,w,HAZARD);return;
            case "line":case "pierce":
                out.strip(0,0,r,0,w,HAZARD);
                if(out.client)out.arrow(0,0,min(3,r-.12),0,HAZARD);return;
            case "eight":
                for(int beat=0;beat<8;beat++){
                    int i=Sequence.head(beat,c.phase),due=Sequence.bite(i,c.phase);
                    if(tick>due+3||tick<due-20&&beat!=0)continue;
                    double side=Sequence.side(i),turn=Sequence.spread(i);
                    int style=tick==due?IMPACT:tick<due?(i==Sequence.activeHead((float)time,c.phase)?HAZARD:NEXT):PATH;
                    if(!out.client&&tick!=due)continue;
                    if(out.client){
                        double speed=tick<due?max(.08,min(1,(time-due+20)/20)):1;
                        double pos=r*(tick<due?0:min(1,(time-due)*.46));
                        out.orb(pos*cos(turn),side+pos*sin(turn),1.2,.11+.29*speed,style);
                        if(tick<due)out.arrow(0,side,2.1,turn,style);
                    }
                    out.beam(0,side,r,turn,w,style);
                }
                return;
            case "four":case "fan":
                int rays=move.shape.equals("four")?4:3;
                for(int i=0;i<rays;i++){
                    double a=(i-(rays-1)*.5)*PI/12;
                    out.beam(0,0,r,a,w,HAZARD);
                }
                return;
            case "combo":if(active&&tick%Sequence.interval(id,move)!=0){if(out.client)out.arc(0,0,0,r,0,toRadians(w),NEXT);return;}
            case "gaze":case "cone":
                out.arc(0,0,0,r,0,toRadians(w),HAZARD);
                if(move.shape.equals("gaze"))out.orb(.16,0,c.kind.height*.86,.31,OBJECT);
                return;
            case "half":
                out.arc(0,0,0,r,0,PI/2,HAZARD);return;
            case "sector":
                out.arc(0,0,0,r,PI,PI-toRadians(w),HAZARD);
                out.arc(0,0,0,r,0,toRadians(w),SAFE);return;
            case "orbit":
                for(int i=0;i<3;i++){
                    angle=i*Zones.TAU/3+t*.04;
                    out.arc(0,0,r*.44-w,r*.44+w,angle,PI/6,HAZARD);
                    out.arc(0,0,r*.8-w,r*.8+w,angle,PI/6,HAZARD);
                }
                return;
            case "sun":case "storm":case "wind":out.disc(0,0,r,HAZARD);return;
            case "scales":
                out.disc(0,0,r,tick==c.duration-1?HAZARD:PATH);
                out.disc(d,-3,w,SAFE);out.disc(d,3,w,SAFE);return;
            default:throw new IllegalStateException(move.shape);
        }
    }
}
