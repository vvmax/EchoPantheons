package dev.echopantheons;

import java.util.UUID;
import static dev.echopantheons.Zones.*;
import static java.lang.Math.*;
import dev.echopantheons.Battle.Fighter;

/** Spatial trials of the grove, the loom, the wind and the open sky. */
final class Slavic {
    private Slavic(){}
    private static double sign(Cue c){return (c.variant&1)==0?1:-1;}
    private static void anchor(Cue c,Fighter f){
        c.flags|=Cue.FIELD;
        if(f.raid()!=null)c.floor=f.raid().center.y;
    }
    static UUID prepare(Fighter f,Cue c,double x,double z){
        boolean second=c.phase>1;
        switch(c.move.shape){
            case "call":
                if(c.kind.id.equals("veles")){
                    c.fixed(-4,-4);c.fixed(4,4);
                }
                break;
            case "grove":
                anchor(c,f);
                for(int i=0;i<4;i++)c.fixed(i<2?-4:4,i%2==0?-4:4);
                c.special=(int)Math.floorMod(3L*c.variant+1,4L);
                break;
            case "roots":
                if(!c.has(Cue.ECHO)){
                    anchor(c,f);
                    c.turn=(float)(-c.heading()+PI*.5*(c.variant%4));
                }
                break;
            case "weave":
                anchor(c,f);
                c.turn=(float)(-c.heading()+PI*.5*(c.variant%4));
                for(int s=-1;s<=1;s+=2){
                    double d=s*(second?3.5:7);
                    c.point(c.centerU-sin(c.turn)*d,c.centerV+cos(c.turn)*d);
                }
                break;
            case "spindle":
                c.add(x,z);break;
            case "garden":
                anchor(c,f);c.fixed(-4,-4);c.fixed(4,4);break;
            case "fan":
                if(second)c.point(max(2,min(c.range-1,12)),0);
                break;
            case "vortex":
                c.point(c.range-5,-3.3);c.point(c.range-5,3.3);
                if(second)c.point(c.range-7,0);
                break;
            case "sweep":case "sun":
                anchor(c,f);
                int roofs=c.kind.id.equals("dazhbog")?4:3;
                Objectives.fixtures(c,"shade",roofs,0,0);
                if(second&&c.move.shape.equals("sun"))c.breakAt(c.variant%roofs);
                break;
            case "rod":
                anchor(c,f);Objectives.fixtures(c,"rod",4,0,0);
                c.point(c.along(x,z),c.across(x,z));
                double best=Double.POSITIVE_INFINITY;
                for(int i=0;i<4;i++){
                    if(f.raid()!=null&&f.raid().record.time("rod."+i)>f.realm().now())continue;
                    double gap=c.gap(i,x,z);
                    if(gap<best){best=gap;c.special=i;}
                }
                Pilgrim target=Objectives.closest(f,c,x,z);
                return target==null?null:target.id();
            case "oak":
                anchor(c,f);
                c.turn=Tactics.opening(f,c,3,10);
                break;
            case "bubbles":c.point(c.range,0);c.point(c.range,4*sign(c));break;
            case "wave":
                if(c.kind.id.equals("vodyanoy")){
                    Objectives.fixtures(c,"islet",3,0,0);
                    if(second)c.breakAt(c.variant%3);
                    if(f.raid()!=null)c.floor=f.raid().center.y;
                }
                break;
            default:break;
        }
        return null;
    }
    static void tick(Battle battle,Fighter f,Cue c,int t,UUID marked){
        switch(c.move.shape){
            case "weave":case "spindle":
                if(Objectives.strike(f,c,0,c.marks,c.move.shape.equals("weave")?2:1,1.35))battle.change();
                break;
            case "snake":
                if(c.phase>1&&t==24)f.caption("Тень меняет направление • 1 с");
                break;
            case "wind":
                if(t>=0&&t%4==0)f.crosswind(-c.dz*sign(c),c.dx*sign(c),c.move.reach);
                break;
            case "rod":
                if(t<=-26&&!c.gone(5)){
                    if(t%4==0||t==-26){
                        Pilgrim p=marked!=null&&f.realm()!=null?f.realm().player(marked):null;
                        if(p!=null&&Objectives.eligible(f,p)&&hypot(p.x()-c.x,p.z()-c.z)<=25){
                            c.pointAt(4,p.x(),p.z());battle.change();
                        }
                        if(t==-26){
                            int i=c.special;
                            if(p!=null&&Objectives.eligible(f,p)&&c.gap(i,p.x(),p.z())<=2.1&&abs(p.y()-c.floor)<2.5){
                                // Break the incoming connection. Keep the rod lit
                                // until its protection has expired.
                                c.breakAt(4);c.duration=c.phase>1?60:1;
                                c.u[4]=c.u[i];c.v[4]=c.v[i];
                                if(f.raid()!=null){
                                    f.raid().objective(p.id());
                                    f.raid().record.set("rod."+i,p.now()+100);
                                }
                                f.caption("Отведено • отойдите от камня");
                            }else f.caption("Метка закреплена • выйдите из круга");
                            c.breakAt(5);battle.change();
                        }
                    }
                }
                break;
            case "axe":
                if(t==1){c.flags|=Cue.MAGIC;battle.change();f.caption("Разряд • выйдите из полосы");}
                break;
            case "grove":
                if(t==0){
                    for(int i=0;i<4;i++){
                        double x=c.wx(c.u[i],c.v[i]),z=c.wz(c.u[i],c.v[i]);
                        if(i==c.special)f.blink(x,c.floor+.01,z);
                        else f.summon("leshy",x,z,3);
                    }
                }
                break;
            default:break;
        }
    }
    /** Continuous movement is not damage. Resolve it even before the
     * damage frame for a safe updraft, never via repeated invulnerability hits. */
    static boolean current(Fighter from,Cue c,int t,Object who,double x,double y,double z){
        String shape=c.move.shape;
        if(shape.equals("fan")&&c.marks>0&&t<0&&t>=-10&&c.gap(0,x,z)<=1.32){
            Hero p=from.hero(who);
            if(p!=null&&p.grounded()&&p.ready("updraft")){
                p.motion(p.vx(),.57,p.vz(),true);
                p.state().buoy=p.now()+70;p.delay("updraft",60);
            }
        }
        if(!shape.equals("wind"))return false;
        if(t<0||hypot(x-c.x,z-c.z)>c.move.reach||!from.visible(who,c))return true;
        Hero p=from.hero(who);
        if(p!=null){
            double side=sign(c)*(p.vz()*c.dx-p.vx()*c.dz);
            double power=min(.12,max(0,.12-side))*sign(c);
            if(p.guarding())power*=.4;
            if(power!=0)p.push(-c.dz*power,0,c.dx*power);
        }
        return true;
    }
    static boolean special(Fighter f,Cue c,Object who,int t,double x,double y,double z){
        switch(c.move.shape){
            case "fan":return c.phase>1&&y-c.floor>.7;
            case "bubbles":case "garden":{
                Hero p=f.hero(who);
                if(p!=null){
                    Condition s=p.state();
                    if(c.move.shape.equals("bubbles"))s.swamped=p.now()+40;
                    else s.slow=p.now()+6;
                }
                return true;
            }
            case "roots":
                if(c.kind.id.equals("veles")&&c.phase>1&&f.raid()!=null){
                    for(int i=0;i<4;i++){
                        Blueprint.Cell cell=f.raid().altar.scheme().find("stump",i);
                        if(cell.at(f.raid().center).distanceSq(x,c.floor,z)<2.25)return true;
                    }
                }
                return false;
            default:return false;
        }
    }
    private static void line(Zones out,Cue c,double ax,double az,double bx,double bz,double width,int visual){
        double u=cos(c.turn),v=sin(c.turn);
        out.strip(c.centerU+ax*u-az*v,c.centerV+ax*v+az*u,c.centerU+bx*u-bz*v,c.centerV+bx*v+bz*u,width,visual);
    }
    private static void square(Cue c,Zones out,int i,double radius,int type){
        double a=c.u[i],b=c.v[i];
        out.strip(a-c.dx*radius,b+c.dz*radius,a+c.dx*radius,b-c.dz*radius,radius,type);
    }
    private static void shelters(Cue c,Zones out){
        for(int i=0;i<c.marks;i++){
            boolean safe=!c.gone(i);
            square(c,out,i,1.5,safe?SAFE:PATH);
            if(out.client)out.vertical(c.u[i],c.v[i],1.29,.1,2.1,safe?SAFE:HAZARD);
        }
    }
    private static void shadow(Zones out,double r,double w,double t,int dir){
        if(out.client)for(int i=0;i<24;i++){
            double a=r*i/24,b=r*(i+1)/24;
            out.strip(a,dir*2.47*sin(.67*a),b,dir*2.47*sin(.67*b),w,t<0?HAZARD:PATH);
        }
        if(t<0)return;
        double x=r*min(1,(t+1)/24),z=dir*2.47*sin(.67*x);
        out.box(x-1,z-w,x+1,z+w,HAZARD);
        out.orb(x,z,.56,.51,HAZARD);
    }
    static boolean emit(Cue c,double time,Zones out){
        int tick=(int)floor(time);
        double r=c.move.reach,w=c.move.width,t=max(0,time);
        double x=c.centerU,z=c.centerV;
        boolean second=c.phase>1;
        switch(c.move.shape){
            case "snake":
                if(tick<24)shadow(out,r,w,time,1);
                else if(second)shadow(out,r,w,time-44,-1);
                return true;
            case "grove":
                if(out.client)for(int i=0;i<4;i++){
                    out.disc(c.u[i],c.v[i],1.1,OBJECT);
                    out.vertical(c.u[i],c.v[i],.8,0,3.1,OBJECT);
                }
                return true;
            case "roots":
                if(c.has(Cue.ECHO)){out.strip(0,0,8,0,.5,HAZARD);return true;}
                for(int s=-1;s<=1;s+=2)line(out,c,-r*.5,4*s,r*.5,4*s,w,HAZARD);
                if(r==10){
                    line(out,c,-5,-5,-5,5,w,HAZARD);
                    if(second)for(int i=0;i<4;i++)
                        out.disc(c.east(i<2?-5:5,i%2==0?-5:5),c.south(i<2?-5:5,i%2==0?-5:5),1.5,SAFE);
                }
                if(out.client)line(out,c,-3.4,0,5,0,1.42,SAFE);
                return true;
            case "weave":
                for(int i=0;i<2;i++)if(!c.gone(i)){
                    int s=i==0?-1:1;
                    double y=s*(second?3.5:7);
                    line(out,c,-7,s*7,0,y,w,HAZARD);line(out,c,0,y,7,s*7,w,HAZARD);
                    if(out.client)for(int j=-1;j<=1;j+=2){
                        double a=c.centerU+cos(c.turn)*j*7-sin(c.turn)*s*7;
                        double b=c.centerV+sin(c.turn)*j*7+cos(c.turn)*s*7;
                        out.silk(c.u[i],c.v[i],a,b,1.35,c.nicked(i));
                    }
                    Objectives.knot(out,c,i,1.35,.42);
                }
                return true;
            case "spindle":
                if(!c.gone(0)){
                    if(out.client)out.silk(c.u[0],c.v[0],0,0,1.35,true);
                    out.disc(c.u[0],c.v[0],r,tick==20?IMPACT:tick<0?NEXT:out.client?HAZARD:PATH);
                    Objectives.knot(out,c,0,1.35,.54);
                }else if(out.client)out.disc(c.u[0],c.v[0],r,GUIDE);
                return true;
            case "garden":
                for(int i=0;i<2;i++){
                    int style=i==(c.variant&1)?HEAL:HAZARD;
                    square(c,out,i,1.5,style);
                    if(out.client)for(int j=0;j<4;j++){
                        double a=c.u[i]+cos(j*PI*.5),b=c.v[i]+sin(j*PI*.5);
                        out.orb(a,b,.36+.21*sin(time*.09+j),.19,style);
                    }
                }
                return true;
            case "fan":
                if(!second)return false;
                for(int i=-1;i<=1;i++)out.beam(0,0,r,i*PI/12,w,HAZARD);
                if(c.marks>0&&out.client){
                    out.disc(c.u[0],c.v[0],1.32,GUIDE);
                    for(int i=0;i<15;i++){
                        double a=time*.34+i*.52;
                        out.orb(c.u[0]+cos(a),c.v[0]+sin(a),i*.15,.134,GUIDE);
                    }
                }
                return true;
            case "wind":
                if(out.client){
                    out.ring(0,0,r,.12,PATH);
                    for(int i=-3;i<=3;i++)for(int j=-2;j<=2;j++){
                        double v=4*j+sign(c)*(time*.12%4);
                        if(hypot(i*3,v)<r)out.arrow(3*i,v,2,PI*.5*sign(c),HAZARD);
                    }
                }
                return true;
            case "vortex":
                for(int i=0;i<c.marks;i++){
                    double a=c.u[i]+t*.08,b=c.v[i];
                    out.disc(a,b,r,HAZARD);
                    if(out.client){
                        if(tick<0)out.arrow(a,b,9.6,0,PATH);
                        out.vertical(a,b,.68,0,3,HAZARD);
                        for(int j=0;j<20;j++){
                            double d=t*.23+j*.5,scale=.23+j*.062;
                            out.orb(a+cos(d)*scale,b+sin(d)*scale,j*.155,.137,HAZARD);
                        }
                    }
                }
                return true;
            case "sweep":
                shelters(c,out);
                if(out.client&&tick<0)out.arc(0,0,0,r,0,PI/4,PATH);
                out.beam(0,0,r,(-.5+Pattern.progress(t,c.duration))*PI*.5,w,HAZARD);
                return true;
            case "sun":
                out.disc(x,z,r,HAZARD);
                shelters(c,out);
                if(out.client)out.orb(0,0,c.kind.height+.7,.96+min(.9,time/c.wind*.78),OBJECT);
                return true;
            case "discs":
                for(int i=0;i<3;i++){
                    int at=i*16;
                    if(tick>at+2)continue;
                    double a=(i-1)*PI*.21;
                    int style=tick==at?IMPACT:tick<0&&i==0?HAZARD:NEXT;
                    out.arc(0,0,0,r,a,.25,style);
                    out.orb(2*cos(a),2*sin(a),1.5,.36,style);
                }
                return true;
            case "axe":
                out.box(0,-w,r,w,tick<=0||tick==20?HAZARD:out.client?HAZARD:NEXT);
                if(out.client&&tick>=1)for(double a=.5;a<r;a+=.9)
                    out.vertical(a,0,.13,0,.64+1.12*abs(sin(t*.13+a*.9)),IMPACT);
                return true;
            case "rod":
                if(!c.gone(4)){
                    out.disc(c.u[4],c.v[4],r,HAZARD);
                    out.vertical(c.u[4],c.v[4],.23,0,tick<0?2:7,HAZARD);
                }else if(second){
                    double a=atan2(c.v[c.special]-z,c.u[c.special]-x);
                    out.arc(x,z,0,15,a,PI/5,SAFE);
                    if(tick>=0&&tick<36)out.arc(x,z,5,11,a+PI,PI*.8,NEXT);
                    if(tick==36)out.arc(x,z,5,11,a+PI,PI*.8,IMPACT);
                }
                if(out.client){
                    int i=c.special;
                    out.ring(c.u[i],c.v[i],2,.095,SAFE);
                    out.vertical(c.u[i],c.v[i],.72,0,4,OBJECT);
                    if(!c.gone(5))out.strip(c.u[4],c.v[4],c.u[i],c.v[i],.08,GUIDE);
                }
                return true;
            case "oak":
                for(int i=0;i<3;i++){
                    double a=c.turn+i*Zones.TAU/3;
                    out.arc(x,z,4,13.2,a+PI/3,.69,HAZARD);
                    if(out.client)out.arc(x,z,4,13.2,a,.33,SAFE);
                }
                return true;
            case "bubbles":
                for(int i=0;i<c.marks;i++){
                    out.disc(c.u[i],c.v[i],r,HAZARD);
                    if(out.client)for(int j=0;j<6;j++){
                        double a=j*Zones.TAU/6;
                        out.orb(c.u[i]+cos(a),c.v[i]+sin(a),.25+((time+40)*.051+j*.31)%1.3,.24,OBJECT);
                    }
                }
                return true;
            case "wave":
                if(!c.kind.id.equals("vodyanoy"))return false;
                for(int i=0;i<c.marks;i++)if(!c.gone(i))out.disc(c.u[i],c.v[i],1.45,SAFE);
                if(tick<0)out.strip(0,0,r,0,w,PATH);
                double a=min(r,(t+1)*.85);
                out.strip(a,-w,a,w,.81,HAZARD);
                return true;
            default:return false;
        }
    }
}
