package dev.echopantheons;

import java.util.UUID;
import java.io.*;
import static java.lang.Math.*;
import static dev.echopantheons.Zones.*;
import dev.echopantheons.Battle.Fighter;
import dev.echopantheons.Blueprint.Cell;

/** Nile trial rules. Geometry is separate from irreversible changes such as
 * draining a ritual cup. No attack below writes terrain into a player's build. */
final class Egypt {
    static final int LANDED=128,OPEN=256,ENRAGED=512;
    private static final String[] GLYPHS={"Анх","Солнце","Перо"};
    private int fury,landed,open,count;
    private double facing;
    private final String id;
    Egypt(String name){id=name;}
    void reset(){fury=landed=open=count=0;facing=0;}
    void write(DataOutputStream out)throws IOException{
        out.writeByte(fury);out.writeByte(landed);out.writeByte(open);out.writeByte(count);
        out.writeDouble(facing);
    }
    void read(DataInputStream in)throws IOException{
        fury=min(100,in.readUnsignedByte());landed=in.readUnsignedByte();
        open=in.readUnsignedByte();count=in.readUnsignedByte()&1;
        facing=in.readDouble();if(!Double.isFinite(facing))throw new IOException();
    }
    int fury(){return fury;}
    int mode(){return (fury==100?ENRAGED:0)|(landed>0?LANDED:0)|(open>0?OPEN:0);}
    float wound(Fighter from,Pilgrim p,float n){
        if(p==null||open==0)return n;
        double a=p.x()-from.x(),b=p.z()-from.z();
        double dot=(a*cos(facing)+b*sin(facing))/max(.05,hypot(a,b));
        boolean weak=id.equals("solar_scarab")?dot<-.45:abs(dot)<.72;
        return weak?n*1.25f:n;
    }
    void tick(Battle battle,Fighter from){
        boolean update=false;
        if(landed>0&&--landed==0)update=true;
        if(open>0&&--open==0)update=true;
        Encounter fight=from.raid();
        if(id.equals("sekhmet")&&fight!=null&&fight.record.has("calm")){
            fight.record.flag("calm",false);
            fury=fight.record.number("fury");
            battle.daze(from,30,false,"Покой • ярость "+fury+" / 100");
            return;
        }
        if(update)from.state(battle.state());
    }
    static int plate(Cue c,int n){
        // Three different plaques. Phase two returns to the first, never
        // asking a player to leave and re-enter the same tile in succession.
        return (c.variant%3+(c.variant%2==0?1:2)*n)%3;
    }
    static double cobra(double u){return 1.92*sin(u*.67);}
    static double tangent(double u){return 1.92*.67*cos(u*.67);}
    static double path(double t){return min(16,16*(t+1)/24);}
    static int total(Cue c){return c.phase==1?3:4;}
    static String sequence(Cue c){
        StringBuilder text=new StringBuilder("Весы   ");
        for(int i=0;i<total(c);i++){
            int n=plate(c,i);
            text.append(i<c.special?"✓":GLYPHS[n]);
            if(i+1<total(c))text.append("  →  ");
        }
        return text.toString();
    }
    private static void anchor(Fighter f,Cue c){
        c.flags|=Cue.FIELD;
        if(f.raid()!=null)c.floor=f.raid().center.y;
    }
    /** Keep one lit refuge on each side before inviting the night spirits. */
    private static void lamps(Fighter f,Cue c){
        anchor(f,c);
        Objectives.fixtures(c,"fire",3,0,0);c.special=c.variant%3;
        if(f.raid()==null)return;
        Encounter e=f.raid();
        for(int i=0;i<3;i++){
            Point p=e.altar.scheme().find("fire",i).at(e.center);
            if(f.realm().mode(p)==0){c.special=i;break;}
        }
    }
    UUID prepare(Fighter f,Cue c,double x,double z){
        boolean second=c.phase>=2;
        if(id.equals("sekhmet")){
            if(c.action<Cue.PHASE){
                fury=min(100,fury+(second?30:25));
                if(f.raid()!=null)f.raid().record.set("fury",fury);
            }
            if(fury>=100)c.flags|=Cue.ENRAGED;
        }
        switch(c.move.shape){
            case "call":
                if(id.equals("anubis")){c.fixed(-5,-6);c.fixed(5,-6);}
                break;
            case "scales":
                anchor(f,c);
                Objectives.fixtures(c,"judgement",3,0,0);
                if(second)c.wind=60;
                break;
            case "lunge":{
                if(f.raid()!=null)c.floor=f.raid().center.y;
                Pilgrim p=Objectives.closest(f,c,x,z);
                return p==null?null:p.id();
            }
            case "river":
                anchor(f,c);
                c.turn=(float)(-c.heading()-PI*.5);
                c.special=c.variant%4;break;
            case "scorch":case "noon":{
                boolean flash=c.move.shape.equals("noon");
                if(flash)anchor(f,c);
                Objectives.fixtures(c,"shade",flash?4:3,0,0);
                if(f.realm()!=null)for(int i=0;i<c.marks;i++){
                    Point p=new Point((int)floor(c.wx(c.u[i],c.v[i])),(int)floor(c.floor)+2,(int)floor(c.wz(c.u[i],c.v[i])));
                    if(!f.realm().loaded(p)||!f.realm().solid(p))c.breakAt(i);
                }
                break;
            }
            case "blade":
                c.special=c.variant%4;
                for(int i=0;i<4;i++)c.fixed(i<2?-5:5,i%2==0?-5:5);
                if(second)c.wind+=30;
                break;
            case "ridge":{
                double u=max(3,min(10,c.range-2));
                for(int i=0;i<3;i++)c.point(u+2*i,0);break;
            }
            case "haze":anchor(f,c);
                double a=atan2(-c.centerV,c.range-c.centerU);
                c.point(c.centerU+6*cos(a),c.centerV+6*sin(a));break;
            case "night":lamps(f,c);break;
            case "boulder":
                SunBall.prepare(f.realm(),c);
                break;
            default:break;
        }
        return null;
    }
    static void lock(Fighter f,Battle b,Cue c,int t,UUID tracked){
        if(t<=-14&&t%2==0&&tracked!=null&&f.realm()!=null){
            Pilgrim p=f.realm().player(tracked);
            if(p!=null&&Objectives.eligible(f,p)&&hypot(p.x()-c.x,p.z()-c.z)<20
                    &&Sight.clear(f.realm(),c.x,c.y+1.4,c.z,p.x(),p.y()+1,p.z(),false)){
                float turn=(float)atan2(c.across(p.x(),p.z()),c.along(p.x(),p.z()));
                if(abs(c.turn-turn)>.04||t==-14){
                    c.turn=turn;
                    if(c.move.shape.equals("lunge"))Tactics.lane(f,c);
                    b.change();
                }
            }
        }
        if(t==-14)f.caption("Бросок • направление закреплено");
        f.face(cos(c.turn+c.heading()),sin(c.turn+c.heading()));
    }
    private static void night(Battle b,Fighter f,Cue c,int t){
        Encounter fight=f.raid();
        int i=c.special;
        if(t==0){
            if(fight!=null){
                Point q=fight.altar.scheme().find("fire",i).at(fight.center);
                if(f.realm().loaded(q)&&"ritual_lamp".equals(f.realm().at(q))&&f.realm().place(q,"ritual_lamp",0))
                    fight.record.set("dark",i+1);
            }
            for(int s=-1;s<=1;s+=2)
                f.summon("sand_wraith",c.wx(c.u[i]+s*2,c.v[i]),c.wz(c.u[i]+s*2,c.v[i]),2);
            f.caption("Удерживайте ПКМ на погасшем светильнике");
        }
        if(t>=0&&fight!=null&&!fight.record.has("dark")&&!c.gone(i)){
            c.breakAt(i);b.change();f.caption("Свет возвращён");
        }
    }
    static void holdGuards(Fighter f,int remaining){
        for(Fighter actor:f.children("tomb_sentinel"))actor.waitHere(remaining+1);
    }
    void action(Battle b,Fighter f,Cue c,int t,UUID mark){
        switch(c.move.shape){
            case "lunge":lock(f,b,c,t,mark);break;
            case "scales":
                if(t==1-c.wind)f.caption(sequence(c));
                if(t==0||t==c.resume){
                    holdGuards(f,c.duration-t);
                    f.caption(sequence(c));
                }
                break;
            case "blade":
                if(c.phase>1&&t==-26){
                    c.breakAt(c.special);b.change();
                    f.caption("Обвал • другие укрытия целы");
                }
                break;
            case "emerge":
                if(t==0&&!f.blink(c.wx(c.range,0),c.floor+.01,c.wz(c.range,0))){
                    c.breakAt(0);b.change();
                }
                break;
            case "night":night(b,f,c,t);break;
            default:break;
        }
    }
    void finish(Battle b,Fighter f,Cue c){
        if(c.action>=Cue.PHASE)return;
        if(id.equals("ra")||id.equals("sobek")){
            count=1-count;
            if(count==0){
                if(id.equals("sobek")&&f.raid()!=null)ashore(f,c);
                if(id.equals("sobek")||c.phase==1){
                    landed=60;b.recover(60);f.state(b.state());
                }
            }
        }
        if(id.equals("solar_scarab")&&c.action==1||id.equals("sphinx_guardian")&&c.action==3){
            open=c.move.recovery;facing=c.heading();f.state(b.state());
        }
        if(id.equals("embalmed_guardian")&&c.action==1&&c.phase>1)b.chain(2);
        if(id.equals("mummy_spearman")&&c.range<1.9)
            f.move(f.x()-c.dx,f.y(),f.z()-c.dz);
    }
    private static void ashore(Fighter f,Cue c){
        Realm world=f.realm();
        Point at=new Point((int)floor(f.x()),f.raid().center.y,(int)floor(f.z()));
        if(world.solid(at.plus(0,-1,0)))return;
        for(int i=0;i<4;i++){
            int j=(i+c.variant)%4;
            Point p=f.raid().center.offset(j<2?-6:6,j%2==0?-6:6);
            if(world.loaded(p)&&world.solid(p.plus(0,-1,0))&&f.blink(p.x+.5,p.y+.01,p.z+.5))break;
        }
    }
    /** Correct steps are shared, an incorrect plate can only burn once
     * per step and waiting on it cannot repeatedly punish the team. */
    private static void weigh(Battle b,Fighter f,Cue c,Object player,double x,double z,boolean grounded){
        Hero p=f.hero(player);if(p==null||!Objectives.eligible(f,p))return;
        int tile=grounded?Objectives.choose(f,c,x,z,1.08):-1;
        if(!b.enter(p.id(),tile)||tile<0)return;
        if(tile==plate(c,c.special)){
            c.special++;
            if(f.raid()!=null)f.raid().objective(p.id());
            b.change();f.signal(-1,0);
            if(c.special>=total(c))b.daze(f,60,false,"Равновесие • 3 с");
            else f.caption(sequence(c));
        }else if(!c.nicked(c.special)){
            c.breakAt(8+c.special);b.change();
            f.strike(player,c.move,c.dx,c.dz,4);
        }
    }
    private static boolean river(Cue c,Fighter f,Object actor,int t,double x,double z){
        if(t>=80)return false;
        Hero p=f.hero(actor);if(p==null)return true;
        double u=c.along(x,z)-c.centerU,v=c.across(x,z)-c.centerV;
        for(int i=0;i<4;i++){
            if(!flow(c,i))continue;
            double a=c.turn+i*PI*.5,d=u*cos(a)+v*sin(a);
            if(d<4.5||d>10.5||abs(v*cos(a)-u*sin(a))>1.5)continue;
            double ax=cos(a+c.heading()),az=sin(a+c.heading());
            double force=min(.1,max(0,.1-ax*p.vx()-az*p.vz()));
            if(p.guarding())force*=.45;
            p.push(ax*force,0,az*force);
        }
        return true;
    }
    private static boolean flow(Cue c,int i){return (i-c.special+4)%4<(c.phase==1?2:3);}
    static boolean current(Battle b,Fighter f,Cue c,int t,Object who,double x,double y,double z,boolean onGround){
        switch(c.move.shape){
            case "river":return river(c,f,who,t,x,z);
            case "scales":weigh(b,f,c,who,x,z,onGround);return true;
            case "uraeus":return !onGround&&y-c.floor>.68;
            case "blade":
                double a=c.along(x,z),v=c.across(x,z),d=a*a+v*v;
                if(d<1)return false;
                for(int i=0;i<c.marks;i++)if(!c.gone(i)){
                    double t0=(c.u[i]*a+c.v[i]*v)/d;
                    if(t0>0&&t0<1.01&&hypot(c.u[i]-t0*a,c.v[i]-t0*v)<1.36)return true;
                }
                return false;
            default:return false;
        }
    }
    /** A local check on impact only, including hand-placed lights. */
    static boolean sheltered(Hero p){
        if(p==null)return false;
        Point origin=p.pos();
        Realm w=p.world();
        for(int a=-3;a<=3;a++)for(int v=-3;v<=3;v++){
            if(a*a+v*v>10)continue;
            for(int j=-1;j<=1;j++){
                Point q=origin.plus(a,j,v);
                if(w.loaded(q)&&"ritual_lamp".equals(w.at(q))&&w.mode(q)==1&&p.distance(q)<=10.5)return true;
            }
        }
        return false;
    }
    static boolean special(Fighter f,Cue c,Object actor){
        if(c.kind.id.equals("sand_wraith")&&sheltered(f.hero(actor)))return true;
        if(c.move.shape.equals("haze")){
            Hero p=f.hero(actor);
            if(p!=null)p.state().sand(p,80);
            return true;
        }
        return false;
    }
    private static void signs(Cue c,int tick,Zones out){
        for(int i=0;i<c.marks;i++){
            double a=c.u[i],v=c.v[i];
            int style=PATH;
            boolean correct=false;
            for(int j=0;j<c.special;j++)correct|=plate(c,j)==i;
            if(correct)style=SAFE;
            if(plate(c,c.special)==i)style=OBJECT;
            out.ring(a,v,1.08,.102,style);
            if(!out.client)continue;
            if(style==OBJECT)out.vertical(a,v,.94,.06,1.2,OBJECT);
            if(i==0){
                out.ring(a-.34,v,.238,.06,style);out.strip(a-.09,v,a+.63,v,.08,style);
                out.strip(a+.08,v-.46,a+.08,v+.46,.064,style);
            }else if(i==1){
                out.disc(a,v,.28,style);
                for(int j=0;j<8;j++){
                    double x=cos(j*PI/4),z=sin(j*PI/4);
                    out.strip(a+x*.42,v+z*.42,a+x*.68,v+z*.68,.056,style);
                }
            }else{
                out.strip(a+.61,v-.43,a-.58,v+.34,.06,style);
                for(int j=0;j<4;j++){
                    double x=a-.53+j*.23,z=v+.28-j*.15;
                    out.strip(x,z,x-.33,z-.11,.06,style);
                    out.strip(x,z,x+.08,z+.36,.06,style);
                }
            }
        }
        if(out.client)for(int j=0;j<total(c)-1;j++){
            int i=plate(c,j),k=plate(c,j+1);
            double a=atan2(c.v[k]-c.v[i],c.u[k]-c.u[i]);
            double s=c.u[i]+cos(a)*1.24,v=c.v[i]+sin(a)*1.24;
            out.arrow(s,v,hypot(c.u[i]-c.u[k],c.v[i]-c.v[k])-2.36,a,j<c.special?SAFE:NEXT);
        }
    }
    private static void sun(Cue c,Zones out){
        for(int i=0;i<c.marks;i++)if(!c.gone(i)){
            double a=c.u[i],v=c.v[i];
            out.disc(a,v,2.4,SAFE);
        }
    }
    static boolean emit(Cue c,double time,Zones out){
        double t=max(0,time),r=c.move.reach,w=c.move.width;
        int tick=(int)floor(time);
        switch(c.move.shape){
            case "scales":signs(c,tick,out);break;
            case "rays":
                for(int i=-1;i<=1;i++){
                    double v=4*i;
                    out.strip(0,v,r,v,w,HAZARD);
                    if(out.client){
                        out.arrow(0,v,2.6,0,HAZARD);
                        out.vertical(.18,v,.33,.1,1.36,SHIELD);
                        for(int j=0;j<8;j++)out.orb((j+.5)*r/8,v,.86,.084,SHIELD);
                    }
                }
                break;
            case "lunge":{
                r=c.limit;
                double a=c.turn,front=Motion.distance(c,t);
                if(time<0){
                    out.beam(0,0,r,a,w,HAZARD);
                    out.arrow(0,0,min(r,3.8),a,tick< -14?NEXT:HAZARD);
                }else{
                    double x=max(0,front-.72);
                    out.beam(x*cos(a),x*sin(a),min(r-x,front+Motion.jaws(c)+.04-x),a,w,HAZARD);
                }
                if(out.client)for(int i=0;i<3;i++)out.ring(0,0,.7+((time+60)*.14+i*1.14)%3.42,.054,GUIDE);
                break;
            }
            case "jaws":out.arc(0,0,0,r,0,toRadians(w),HAZARD);break;
            case "river":
                for(int i=0;i<4;i++){
                    double a=c.turn+i*PI*.5,u=cos(a),v=sin(a);
                    double x=c.centerU+4.5*u,z=c.centerV+4.5*v;
                    if(!flow(c,i)){out.beam(x,z,6,a,w,SAFE);continue;}
                    out.beam(x,z,6,a,w,PATH);
                    out.beam(x+4.5*u,z+4.5*v,1.5,a,w,HAZARD);
                    if(out.client)for(int k=0;k<3;k++){
                        double d=k*1.4+(t*.097)%1.4;
                        out.arrow(x+u*d,z+v*d,1.5,a,GUIDE);
                        if(c.phase>1)for(int s=-1;s<=1;s+=2)
                            out.orb(x+u*d-v*s*.98,z+v*d+u*s*.98,.09,.16,GUIDE);
                    }
                }
                break;
            case "scorch":
                for(int s=-1;s<=1;s+=2)out.beam(0,s*1.8,r,0,w,HAZARD);
                sun(c,out);break;
            case "blade":
                for(int i=0;i<c.marks;i++){
                    double x=c.u[i],z=c.v[i];
                    if(c.gone(i)&&tick<74){
                        double h=2*min(1,(time+26)/100);
                        out.ring(x,z,1.36,.066,PATH);
                        out.vertical(x,z,1.14,.06,h,PATH);
                    }else{
                        out.ring(x,z,1.36,.077,SHIELD);out.vertical(x,z,1.26,.07,2.3,SHIELD);
                        out.screen(x,z,1.32);
                    }
                }
                if(c.phase>1&&time< -26){
                    double x=c.u[c.special],z=c.v[c.special];
                    out.strip(0,0,x,z,.15,HAZARD);out.disc(x,z,1.36,HAZARD);
                }else if(time<20){
                    if(time<0)out.beam(0,0,r,0,2.84,PATH);
                    double x=max(.8,(t+1)*.8)-2.6;
                    out.arc(x,0,2.6-w,2.6+w,0,1.05,HAZARD);
                    out.crescent(x,0,0,tick<0?NEXT:IMPACT);
                }
                break;
            case "ridge":
                for(int i=0;i<c.marks;i++){
                    int delay=tick-14*i;if(delay>4)continue;
                    int style=delay==0||i==0&&tick<0?HAZARD:NEXT;
                    double a=c.u[i],z=c.v[i];
                    out.box(a-1,z-1,a+1,z+1,style);
                    if(delay>=0)out.vertical(a,z,.86,0,1+sin(delay*.8),SHIELD);
                    if(out.client)for(int j=0;j<=i;j++)out.orb(a,z+(j-.5*i)*.42,.58,.14,SHIELD);
                }
                break;
            case "haze":
                out.disc(c.u[0],c.v[0],6,HAZARD);
                if(out.client)for(int j=0;j<14;j++){
                    double a=Zones.TAU*j/14+time*.047;
                    out.vertical(c.u[0]+5.7*cos(a),c.v[0]+5.7*sin(a),.24,.02,1.4+.68*sin(a*4),SHIELD);
                }
                break;
            case "noon":
                Solar.burst(c,out,time);sun(c,out);break;
            case "uraeus":
                if(out.client)for(int i=0;i<32;i++){
                    double a=.5*i,b=a+.5;
                    out.strip(a,cobra(a),b,cobra(b),1,PATH);
                }
                if(time>=0){
                    double a=path(t),v=cobra(a);
                    out.box(a-.97,v-1,a+.97,v+1,HAZARD);
                    if(out.client)out.ring(a,v,.69,.07,OBJECT);
                }else out.arrow(0,0,1.2,.7,HAZARD);
                break;
            case "night":
                for(int i=0;i<c.marks;i++){
                    int tone=c.special==i&&!c.gone(i)?NEXT:SAFE;
                    out.disc(c.u[i],c.v[i],3,tone);
                    out.vertical(c.u[i],c.v[i],.34,.9,2.76,tone);
                }
                break;
            case "boulder":{
                if(time<0)out.beam(0,0,c.limit,0,w,PATH);
                double x=SunBall.distance(c.limit,t);
                if(c.limit>.94)out.box(t<1?0:x-1,-w,min(c.limit,x+1),w,HAZARD);
                if(out.client)out.ring(x,0,.91,.08,SHIELD);
                break;
            }
            case "emerge":
                if(!c.gone(0)){
                    out.disc(c.range,0,r,HAZARD);out.vertical(c.range,0,1.56,0,.83,HAZARD);
                }
                break;
            case "paw":
                if(time<=0||tick==18)out.arc(0,0,0,r,0,toRadians(w),HAZARD);
                else out.arc(0,0,0,r,0,toRadians(w),NEXT);
                break;
            default:return false;
        }
        return true;
    }
}
