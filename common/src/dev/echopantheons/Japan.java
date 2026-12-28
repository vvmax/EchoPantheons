package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.Zones.*;
import dev.echopantheons.Battle.Fighter;
import dev.echopantheons.Blueprint.Cell;

/** Fixed directions for the rhythm, fixtures and moon paths always use
 * the arena's north. Relative moves use the boss's frozen heading. */
final class Japan {
    private Japan(){}
    static void prepare(Fighter f,Cue c){
        switch(c.move.shape){
            case "springs":{
                double u=min(8,max(3,c.range));
                for(int i=-1;i<=1;i++)c.point(u-abs(i)*.45,i*3.65);
                c.special=c.variant%3;
                if(f.realm()!=null)for(int j=0;j<3;j++){
                    int i=(c.special+j)%3;
                    double x=c.wx(c.u[i],c.v[i]),z=c.wz(c.u[i],c.v[i]);
                    Point floor=new Point((int)floor(x),(int)floor(c.floor),(int)floor(z));
                    boolean ok=f.realm().loaded(floor)&&f.realm().solid(floor.plus(0,-1,0));
                    for(int h=0;ok&&h<5;h++)ok=!f.realm().barrier(floor.plus(0,h,0),false);
                    if(ok){c.special=i;break;}
                    if(j==2)c.pointAt(c.special,c.wx(c.range,0),c.wz(c.range,0));
                }
                c.flags|=Cue.FIELD;
                break;
            }
            case "rhythm":
                c.turn=(float)(-c.heading()-PI*.5);
                c.special=(c.variant/2)%4;
                break;
            case "drums":
                for(int i=0;i<2;i++){
                    Cell drum=Blueprint.get(c.kind.id).find("drums",(c.variant+i)%3);
                    c.fixed(drum.offset.x,drum.offset.z);
                }
                c.flags|=Cue.FIELD;break;
            case "echo":
                c.flags|=Cue.FIELD;
                c.point(0,-3.45);c.point(0,3.45);
                if(c.phase>1)c.point(-2.2,0);
                break;
            case "dusk":case "eclipse":
                c.turn=(float)(-c.heading()+PI*(c.variant%2)*.5);
                c.flags|=Cue.FIELD;break;
            case "beams":
                // Send the two sources and the two ends of the beams. Each
                // beam clips independently against the actual shelter blocks.
                c.flags|=Cue.FIELD;
                for(int j=0;j<2;j++){
                    int i=(c.variant+2*j)%4;
                    Cell mirror=Blueprint.get(c.kind.id).find("mirror",i);
                    c.fixed(mirror.offset.x,mirror.offset.z);
                    double a=c.u[j*2],b=c.v[j*2];
                    double angle=atan2(c.centerV-b,c.centerU-a)+(c.variant%2==0?.41:-.41);
                    double x=c.wx(a,b),z=c.wz(a,b),r=c.move.reach;
                    if(f.realm()!=null)r=Sight.reach(f.realm(),x,c.floor+1.25,z,cos(angle+c.heading()),0,sin(angle+c.heading()),r);
                    c.point(a+r*cos(angle),b+r*sin(angle));
                }
                break;
            case "orbit":
                c.flags|=Cue.FIELD;c.turn=Tactics.opening(f,c,8,11);break;
            case "reflect":
                c.special=c.variant%4;
                Objectives.fixtures(c,"mirror",4,0,0);
                if(f.raid()!=null&&!open(f,c))c.breakAt(6);
                break;
            case "ledge":{
                c.flags|=Cue.FIELD;
                double a=Tactics.opening(f,c,8,7.7);
                double x=c.centerU+cos(a)*6.7,z=c.centerV+sin(a)*6.7;
                c.turn=(float)atan2(-z,c.range-x);
                c.point(x,z);break;
            }
            default:break;
        }
    }
    private static boolean open(Fighter f,Cue c){
        Encounter fight=f.raid();Realm w=f.realm();
        Cell cell=fight.altar.scheme().find("mirror",c.special);
        Point q=cell.at(fight.altar.pos);
        if(!w.loaded(q)||!cell.block.equals(w.at(q))||!w.place(q,cell.block,(cell.mode+3)%4))return false;
        fight.record.set("reflector",c.special+1);
        fight.record.flag("returned",false);
        fight.altar.set("turn",w.now()+6);
        return true;
    }
    static void close(Fighter f,Cue c){
        if(!c.move.shape.equals("reflect")||f.raid()==null)return;
        Encounter fight=f.raid();
        Cell cell=fight.altar.scheme().find("mirror",c.special);
        Point q=cell.at(fight.altar.pos);
        Realm w=f.realm();
        if(w.loaded(q)&&cell.block.equals(w.at(q))&&w.mode(q)!=cell.mode)w.place(q,cell.block,cell.mode);
        fight.record.set("reflector",0);
        fight.record.flag("returned",false);
    }
    static boolean returned(Fighter f,Cue c){
        return c.move.shape.equals("reflect")&&f.raid()!=null&&f.raid().record.has("returned");
    }
    /** The pattern order is exactly the one in the HUD and in the ring
     * of animated drums. The last beat can never be an unannounced fifth. */
    static int sector(Cue c,int beat){
        int shift=beat==0?0:beat==1?1:beat==2?3:2;
        return (c.special+((c.variant&1)==0?shift:4-shift))&3;
    }
    static int drum(String shape,int phase,Cue cue,float t){
        if(shape.equals("ring"))return 3;
        if(shape.equals("rhythm")){
            // Hold the contacted drum for one tick, then raise the next.
            int tick=(int)floor(t);
            int beat=tick<0?(cue==null?0:upcoming(cue,tick)):(tick+INTERVAL-1)/INTERVAL;
            if(beat>=beats(phase))return -1;
            return cue==null?DEFAULT_DRUM[beat]:2*sector(cue,beat);
        }
        if(shape.equals("drums")){
            if(t<7||t>=99)return 1;
            if(t>=35&&t<57)return 5;
        }
        return -1;
    }
    private static final int[] DEFAULT_DRUM={0,2,6,4};
    static final int INTERVAL=16;
    static int beats(int phase){return phase==1?3:4;}
    // During a repeated wind-up the first imminent beat can be halfway
    // through the pattern. An impact is already over at the start of the
    // countdown to the next one.
    static int upcoming(Cue c,int tick){
        return tick<0?(c.resume+INTERVAL-1)/INTERVAL:tick/INTERVAL+1;
    }
    static int deadline(Cue c,int tick){
        int next=upcoming(c,tick);
        if(next>=beats(c.phase))return 0;
        int target=next*INTERVAL;
        int left=target-(tick<0?tick+c.resume:tick);
        int span=next==upcoming(c,-1)?target-c.resume+c.wind:INTERVAL;
        return span<<16|left;
    }
    static int position(Cue c,double x,double z){
        double u=x-c.x,v=z-c.z,r2=u*u+v*v;
        if(r2>121||r2<.0001)return -1;
        double major=max(abs(u),abs(v));
        if(major<sqrt(r2)*cos(toRadians(41)))return -1;
        return abs(u)>abs(v)?u>0?1:3:v>0?2:0;
    }
    static void tick(Battle b,Fighter f,Cue c,int t){
        switch(c.move.shape){
            case "drums":
                if(t==0){
                    for(int i=0;i<2;i++)f.summon("hitodama",c.wx(c.u[i],c.v[i]),c.wz(c.u[i],c.v[i])+1.4,2);
                    for(Fighter actor:f.children("hitodama")){
                        int which=c.gap(0,actor.x(),actor.z())<c.gap(1,actor.x(),actor.z())?0:1;
                        actor.charge(which);
                    }
                    f.caption("Погасите огоньки ударами");
                }
                if(t>=0&&(t%5==0||t==114)){
                    int missing=3;
                    for(Fighter spirit:f.children("hitodama")){
                        int i=spirit.charged();
                        if(i>=0&&i<2)missing&=~(1<<i);
                    }
                    if(c.broken!=missing){c.broken=missing;b.change();}
                }
                break;
            case "reflect":
                if(t==1-c.wind)f.caption("Солнце • поверните зеркало "+Blueprint.DIR[c.special]);
                if(t==0)f.caption(c.gone(6)?"Зеркало погасло":"Световой щит • зеркало "+Blueprint.DIR[c.special]);
                break;
            case "ledge":
                if(t==0){
                    if(!f.blink(c.wx(c.u[0],c.v[0]),c.floor+.01,c.wz(c.u[0],c.v[0]))){
                        c.breakAt(0);b.change();f.caption("Путь перекрыт");
                    }else f.caption("Ветер с уступа");
                }
                if(t>=0&&!c.gone(0))f.face(cos(c.turn+c.heading()),sin(c.turn+c.heading()));
                break;
            case "echo":
                if(t>=0&&t%20==0)f.caption("Отражение "+(t/20+1)+"/"+c.marks);
                break;
            case "eclipse":
                if(t==20)f.caption("Через секунду свет и тень поменяются");
                break;
            default:break;
        }
    }
    static boolean current(Fighter f,Cue c,int t,Object who,double x,double y,double z){
        String s=c.move.shape;
        if(c.above(y,t))return true;
        if(s.equals("springs")){
            if(t==0&&c.gap(c.special,x,z)<=1.5){
                Hero p=f.hero(who);
                if(p!=null&&p.ready("updraft")){
                    p.motion(p.vx(),.57,p.vz(),true);p.state().buoy=p.now()+70;p.delay("updraft",60);
                }
                return true;
            }
        }
        if(!s.equals("inhale")||t>=40)return false;
        double a=c.x-x,b=c.z-z,d=hypot(a,b);
        if(t<0||d<1.6||d>12||a*c.dx+b*c.dz>-d*cos(toRadians(35))||!f.visible(who,c))return true;
        Hero p=f.hero(who);
        if(p!=null){
            double cap=p.guarding()?.045:.1;
            double power=min(cap,max(0,cap-(a*p.vx()+b*p.vz())/d))/d;
            if(power>0)p.push(a*power,0,b*power);
        }
        return true;
    }
    static boolean screened(Fighter f,Cue c,int t,int part,double x,double y,double z){
        if(f.realm()==null)return false;
        int i;
        switch(c.move.shape){
            case "echo":i=t/20;break;
            case "ledge":i=0;break;
            case "beams":i=part*2;break;
            default:return false;
        }
        return i<0||i>=c.marks||!Sight.clear(f.realm(),c.wx(c.u[i],c.v[i]),c.floor+1.25,c.wz(c.u[i],c.v[i]),x,y+.95,z,false);
    }
    private static void streams(Zones out,int tone){
        for(int i=0;i<4;i++){
            double angle=(i-1.5)*.319;
            out.beam(0,0,14,angle,.5,tone);
            if(out.client)out.arrow(0,0,2.4,angle,tone);
        }
    }
    private static void sickle(Zones out,double u,double v,double t,int index){
        if(out.client&&t<0){
            out.beam(u,v,16,0,2.4,PATH);
            out.arrow(u,v,3,0,index<0?HAZARD:NEXT);
        }
        if(t>=20)return;
        int tone=t>=0||index<0?HAZARD:NEXT;
        double x=u+.8*max(1,t+1);
        // A crescent with a one-block cutting edge, travelling at .8 blocks/tick.
        out.arc(x-2.6,v,2.1,3.1,0,1.05,tone);
        if(out.client)out.crescent(x-2.6,v,0,t>=0?IMPACT:NEXT);
    }
    private static void quadrants(Cue c,Zones out,double time,boolean eclipse){
        double x=c.centerU,z=c.centerV;
        for(int i=0;i<4;i++){
            double a=c.turn+i*PI*.5+PI*.25;
            int color=i%2==(eclipse&&time>=40?1:0)?HAZARD:GUIDE;
            out.arc(x,z,0,c.move.reach,a,PI*.25,color);
            if(eclipse&&time>=20&&time<40&&color==GUIDE&&out.client)
                out.arc(x,z,c.move.reach-.72,c.move.reach,a,PI*.25,NEXT);
        }
        for(int i=0;i<4;i++)out.beam(x,z,c.move.reach,c.turn+i*PI*.5,1.55,SAFE);
    }
    static boolean emit(Cue c,double time,Zones out){
        double x=c.centerU,z=c.centerV,t=max(0,time);
        int tick=(int)floor(time);
        switch(c.move.shape){
            case "four":
                streams(out,HAZARD);break;
            case "inhale":
                if(tick<40){
                    out.arc(0,0,0,12,0,toRadians(35),PATH);
                    if(out.client)for(int j=-2;j<=2;j++){
                        double a=j*.224,u=11-((t*.24)%6);
                        out.arrow(u*cos(a),u*sin(a),3,a+PI,GUIDE);
                    }
                }
                out.disc(0,0,3,HAZARD);
                break;
            case "springs":
                if(time<1){
                    for(int i=0;i<c.marks;i++){
                        int tone=i==c.special?SAFE:HAZARD;
                        double a=c.u[i],b=c.v[i];
                        out.disc(a,b,1.5,tone);
                        if(tone==SAFE){
                            for(int j=0;j<3;j++)out.ring(a,b,.42+.31*j,.045,GUIDE);
                            out.vertical(a,b,.65,.1,1.83+.24*sin(time*.27),GUIDE);
                        }else if(out.client)for(int j=-1;j<=1;j+=2)out.strip(a-.73,b+j*.73,a+.73,b-j*.73,.09,NEXT);
                    }
                }
                if(time>=10||out.client)streams(out,time>=10?HAZARD:NEXT);
                break;
            case "rhythm":{
                int next=upcoming(c,tick);
                for(int i=0;i<beats(c.phase);i++){
                    if(tick>INTERVAL*i||tick<0&&i<next)continue;
                    double a=c.turn+sector(c,i)*PI*.5;
                    boolean active=tick==INTERVAL*i;
                    int tone=active||tick<0&&i==next?HAZARD:NEXT;
                    if(!active&&!out.client)continue;
                    out.arc(0,0,.01,11,a,toRadians(41),tone);
                    if(out.client&&i==next){
                        // Preview only. Do not mark the incoming sector as
                        // colliding between beats in the floor diagrams.
                        out.arrow(2.4*cos(a),2.4*sin(a),2.1,a,SHIELD);
                        if(tick>=0)out.countIn(a,toRadians(41),INTERVAL*i-t);
                    }
                    if(out.client)for(int j=0;j<=i;j++){
                        double offset=(j-.5*i)*.56;
                        double u=cos(a)*6-sin(a)*offset,v=sin(a)*6+cos(a)*offset;
                        out.disc(u,v,.24,GUIDE);
                        out.vertical(u,v,.15,.06,.37+(active?.88:0),GUIDE);
                    }
                }
                break;
            }
            case "drums":
                for(int i=0;i<c.marks;i++){
                    int tone=c.gone(i)?SAFE:tick==50||tick==114?IMPACT:NEXT;
                    double u=c.u[i],v=c.v[i];
                    out.disc(u,v,2.6,tone);
                    if(!c.gone(i)){
                        double strength=t<=50?t/50:min(1,(t-50)/64);
                        out.vertical(u,v,.23,1,1.36+1.4*strength,OBJECT);
                        out.ring(u,v,2.6-.72*strength,.056,OBJECT);
                    }
                }
                break;
            case "crescent":sickle(out,0,0,time,-1);break;
            case "echo":
                for(int i=0;i<c.marks;i++){
                    double a=c.u[i],b=c.v[i],age=time-i*20;
                    if(age>=20)continue;
                    out.ring(a,b,1.1,.087,GUIDE);
                    out.ring(a,b,.83,.038,GUIDE);
                    sickle(out,a,b,age,i);
                }
                break;
            case "dusk":case "eclipse":
                quadrants(c,out,time,c.move.shape.equals("eclipse"));break;
            case "beams":
                for(int i=0;i+1<c.marks;i+=2){
                    double a=c.u[i],b=c.v[i],u=c.u[i+1],v=c.v[i+1];
                    out.strip(a,b,u,v,.54,HAZARD);
                    out.vertical(a,b,.26,0,1.53,SHIELD);
                    if(out.client)for(int j=0;j<18;j++){
                        double k=(j+(t*.12)%1)/18;
                        out.orb(a+(u-a)*k,b+(v-b)*k,1.22,.119,SHIELD);
                    }
                }
                break;
            case "orbit":{
                double safe=c.turn+1.44*t/c.duration,opening=toRadians(40);
                for(double r=4;r<=10;r+=6){
                    out.arc(x,z,r-.77,r+.77,safe+PI,PI-opening,HAZARD);
                    out.arc(x,z,r-.77,r+.77,safe,opening,SAFE);
                    if(out.client){
                        int n=(int)(r*2.7);
                        for(int i=0;i<n;i++){
                            double a=safe+opening+(Zones.TAU-2*opening)*(i+.5)/n;
                            double u=x+r*cos(a),v=z+r*sin(a);
                            out.orb(u,v,1.08+.22*sin(t*.23+i),.19,SHIELD);
                            out.orb(u-.13*sin(a),v+.13*cos(a),.85+.22*sin(t*.23+i),.105,OBJECT);
                        }
                        double a=safe-.43;
                        out.arrow(x+r*cos(a),z+r*sin(a),r*.63,a+1.85,SAFE);
                    }
                }
                break;
            }
            case "reflect":
                out.ring(0,0,1.14,.122,SHIELD);
                if(c.gone(6))break;
                if(out.client){
                    int j=c.special;double u=c.u[j],v=c.v[j];
                    out.strip(0,0,u,v,.19,SHIELD);out.ring(u,v,1.25,.12,SAFE);
                    out.vertical(u,v,.52,1,3.6,OBJECT);
                    out.arrow(u,v,2.1,atan2(z-v,x-u),SAFE);
                    for(int i=0;i<18;i++){
                        double a=i*Zones.TAU/18+time*.044;
                        out.vertical(1.09*cos(a),1.09*sin(a),.07,.15,1.85+.5*sin(a*3+time*.2),SHIELD);
                    }
                }
                break;
            case "ledge":{
                if(c.marks==0||c.gone(0))break;
                double u=c.u[0],v=c.v[0];
                out.ring(u,v,1.17,.09,OBJECT);
                if(tick<0)out.arrow(0,0,hypot(u,v),atan2(v,u),PATH);
                else out.beam(u,v,c.move.reach,c.turn,c.move.width,tick==20?HAZARD:NEXT);
                break;
            }
            default:return false;
        }
        return true;
    }
}
