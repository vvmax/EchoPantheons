package dev.echopantheons;

import java.util.*;
import java.io.*;
import static java.lang.Math.*;
import static dev.echopantheons.Zones.*;
import dev.echopantheons.Battle.Fighter;

/** Olympic encounters. Helpers may be part of a moving front but never
 * copy their commander's attack clock or award a second set of prizes. */
final class Greek {
    static final int RANK=1024,POINT=2048,EXPOSED=4096,MELEE=8192,RANGED=16384;
    private static final String INFANTRY="spartoi_warrior";
    private final String id;
    private final Fighter[] front;
    private int slot=-1,raised,streak,previous,guard,guardTime,exposed;
    private double facing;
    private Point cracked;
    private int repair;

    Greek(String key){id=key;front=key.equals("ares")?new Fighter[3]:null;}
    void reset(){
        slot=-1;raised=streak=previous=guard=guardTime=exposed=repair=0;facing=0;
        if(front!=null)Arrays.fill(front,null);
        cracked=null;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeByte(slot);out.writeByte(raised);out.writeByte(streak);out.writeByte(previous);
        out.writeByte(guard);out.writeByte(guardTime);out.writeByte(exposed);out.writeDouble(facing);
    }
    void read(DataInputStream in)throws IOException{
        slot=in.readByte();raised=in.readUnsignedByte();streak=in.readUnsignedByte();previous=in.readUnsignedByte();
        guard=in.readUnsignedByte();guardTime=in.readUnsignedByte();exposed=in.readUnsignedByte();facing=in.readDouble();
        if(slot< -1||slot>2||slot>=0&&!id.equals(INFANTRY)||!Double.isFinite(facing))throw new IOException();
    }
    int mode(){return (slot>=0?RANK:0)|(raised>0?POINT:0)|(exposed>0?EXPOSED:0)|
        (guardTime>0?(guard==1?MELEE:RANGED):0);}
    void assign(Fighter f,Battle b,int rank,double angle){
        if(!id.equals(INFANTRY))return;
        if(rank>=0){
            slot=rank;facing=angle;f.face(cos(angle),sin(angle));
        }else raised=9;
        f.state(b.state());
    }
    boolean tick(Battle b,Fighter f){
        if(repair>0&&--repair%20==0){
            f.crack(cracked,repair==0?-1:repair/8);
            if(repair==0)cracked=null;
        }
        boolean update=false;
        if(raised>0&&--raised==0)update=true;
        if(exposed>0&&--exposed==0)update=true;
        if(guardTime>0&&--guardTime==0){guard=0;update=true;}
        if(update)f.state(b.state());
        if(slot>=0){f.face(cos(facing),sin(facing));return true;}
        return false;
    }
    float wound(Fighter f,Pilgrim p,float amount,int kind){
        if(p==null)return amount;
        if(exposed>0)return amount*1.25f;
        if(slot>=0||guardTime>0&&kind==guard){
            double a=p.x()-f.x(),v=p.z()-f.z();
            double dot=(a*cos(facing)+v*sin(facing))/max(.05,hypot(a,v));
            if(slot>=0)return dot<-.35?2*amount:amount;
            if(dot>=.16)return amount*.5f;
        }
        return amount;
    }
    static boolean hidden(Cue c,double time){
        return c!=null&&c.move.shape.equals("veil")&&time>=0&&time<c.duration-1&&
            (!c.gone(6)||time<20);
    }
    boolean hit(Battle b,Fighter f,Hero striker,int kind){
        if(id.equals("hades")&&hidden(b.cue(),b.clock())){
            if(f.raid()!=null)f.raid().objective(striker.id());
            b.daze(f,30,false,"Шлем раскрыт");return true;
        }
        if(!id.equals("athena")||b.phase()!=2||kind==0||guardTime>0)return false;
        streak=previous==kind?streak+1:1;
        previous=kind;
        if(streak<3)return false;
        guard=kind;streak=0;guardTime=60;
        facing=atan2(striker.z()-f.z(),striker.x()-f.x());
        f.state(b.state());f.caption(label().trim());
        return false;
    }
    String label(){return guardTime<=0?"":guard==1?" • ⚔ ближний −50%":" • ⇢ снаряды −50%";}
    static void center(Fighter f,Cue c){
        c.flags|=Cue.FIELD;
        if(f.raid()!=null)c.floor=f.raid().center.y;
    }
    static double progress(Cue c,double t){
        return max(0,min(1,(c.gone(7)?min(t,c.limit):t)/40));
    }
    private static void shade(Fighter f,Cue c){
        center(f,c);
        // Slot 0 becomes the spear origin on lock. Slot 1 is the end of the walk.
        c.point(0,0);
        double lateral=(c.variant%2==0?1:-1)*3.2;
        Tactics.step(f,c,min(2,c.range*.25),lateral);
        c.special=c.variant%3;
        Objectives.fixtures(c,"fire",3,0,0);
        if(c.phase==2&&f.raid()!=null){
            Encounter e=f.raid();
            int held=e.record.number("dark");
            if(held>0){c.special=held-1;return;}
            Point p=e.altar.scheme().find("fire",c.special).at(e.center);
            if(f.realm().loaded(p)&&"ritual_lamp".equals(f.realm().at(p))&&f.realm().place(p,"ritual_lamp",0))
                e.record.set("dark",c.special+1);
        }
    }
    UUID prepare(Fighter f,Cue c,double x,double z,boolean follow){
        if(follow&&(id.equals("poseidon")&&c.action==3||id.equals("zeus")&&c.action==3)){
            c.wind=20;c.flags|=Cue.ECHO;
        }
        switch(c.move.shape){
            case "phalanx":
                center(f,c);
                c.turn=(float)(PI*.5*(c.variant%4)-c.heading());
                for(int i=0;i<3;i++){
                    double a=c.turn,d=(i-1)*4.45;
                    c.point(c.centerU-10*cos(a)-d*sin(a),c.centerV-10*sin(a)+d*cos(a));
                }
                Arrays.fill(front,null);
                break;
            case "wall":
                center(f,c);c.turn=(float)-c.heading();
                for(int s=-1;s<=1;s+=2)for(int j=-1;j<=1;j++)c.fixed(4*s,5*j);
                break;
            case "tactic":{
                Pilgrim p=Objectives.closest(f,c,x,z);
                return p==null?null:p.id();
            }
            case "wave":
                if(f.raid()!=null)c.floor=f.raid().center.y;
                break;
            case "eddies":
                center(f,c);
                double side=c.across(x,z)>c.centerV?-1:1;
                c.add(x,z);c.point(c.u[0],c.v[0]+side*5.61);break;
            case "veil":{
                shade(f,c);
                Pilgrim p=Objectives.closest(f,c,x,z);
                return p==null?null:p.id();
            }
            case "beats":
                for(int i:new int[]{-1,1,0})c.point(c.range,4.21*i);break;
            case "crossing":
                center(f,c);
                Objectives.fixtures(c,"fire",3,0,0);break;
            case "fork":
                for(int i=-1;i<=1;i++){
                    double v=i*3.1,r=c.move.reach;
                    if(f.realm()!=null)r=Sight.reach(f.realm(),c.wx(0,v),c.y+1.23,c.wz(0,v),c.dx,0,c.dz,r);
                    c.point(r,v);
                }
                c.flags|=Cue.FIELD;
                break;
            case "links":
                center(f,c);c.turn=(float)(-c.heading()+(c.variant%2)*PI*.5);
                for(int i=-1;i<=(follow?-1:1);i+=2)
                    c.point(c.centerU-11*cos(c.turn)-2.84*i*sin(c.turn),c.centerV-11*sin(c.turn)+2.84*i*cos(c.turn));
                break;
            case "height":
                center(f,c);
                c.turn=(float)(-c.heading()+(c.variant%4)*PI*.5);
                for(int[] d:Blueprint.CARDINAL)c.fixed(9*d[0],9*d[1]);break;
            case "charge":
                if(c.phase>1)c.limit+=2;
                Objectives.fixtures(c,"pillar",3,0,0);break;
            case "boulder":
                if(f.realm()!=null){
                    double range=Sight.reach(f.realm(),c.x,c.floor+.95,c.z,c.dx,0,c.dz,c.move.reach);
                    c.limit=(float)min(range,Sight.reach(f.realm(),c.x,c.floor+1.81,c.z,c.dx,0,c.dz,range));
                }
                c.duration=1+max(0,(int)ceil((c.limit-.76-Smith.ROCK)/.85));
                break;
            case "shards":
                for(int j=-1;j<=1;j++){
                    double angle=j*.36+c.heading(),r=c.move.reach;
                    if(f.realm()!=null)r=Sight.reach(f.realm(),c.x,c.y+1.19,c.z,cos(angle),0,sin(angle),r);
                    c.point(r,j*.36);
                }
                break;
            default:break;
        }
        return null;
    }
    static double advance(double time){return min(5.83,max(0,time)*.055);}
    static int thrust(Cue c,int tick){
        if(tick==128&&c.phase==2)return 3;
        return tick>=48&&tick<=96&&(tick-48)%24==0?(tick-48)/24:-1;
    }
    private void formation(Battle b,Fighter f,Cue c,int t){
        double a=c.turn;
        if(t==0)for(int i=0;i<3;i++)
            f.summon(INFANTRY,c.wx(c.u[i],c.v[i]),c.wz(c.u[i],c.v[i]),3);
        if(t==0||t==c.resume){
            for(Fighter actor:f.children(INFANTRY)){
                double best=1.6;
                int index=-1;
                for(int i=0;i<3;i++){
                    double gap=hypot(c.along(actor.x(),actor.z())-c.u[i]-advance(t)*cos(a),
                        c.across(actor.x(),actor.z())-c.v[i]-advance(t)*sin(a));
                    if(gap<=best){best=gap;index=i;}
                }
                if(index>=0){
                    front[index]=actor;actor.rank(index,c.heading()+a);
                }
            }
        }
        if(t==108&&c.phase==2)f.caption("Строй • общий выпад через 1 с");
        int thrust=thrust(c,t);
        for(int i=0;i<3;i++){
            if(c.gone(i))continue;
            Fighter actor=front[i];
            if(actor==null||!actor.standing()){
                c.breakAt(i);b.change();continue;
            }
            if(t%2==0&&t<109){
                double u=c.u[i]+advance(t)*cos(a),v=c.v[i]+advance(t)*sin(a);
                double x=c.wx(u,v),z=c.wz(u,v);
                if(hypot(actor.x()-x,actor.z()-z)>2.24||!actor.move(x,c.floor+.015,z)){
                    // A blocked file cannot hit through a wall or past the
                    // end of its warning. It fades instead of tunnelling.
                    c.breakAt(i);b.change();actor.release();continue;
                }
            }
            if(thrust==i||thrust==3)actor.rank(-1,c.heading()+a);
        }
    }
    /** Return true when the current attack was cancelled by an objective. */
    boolean action(Battle b,Fighter f,Cue c,int t,UUID tracked){
        switch(c.move.shape){
            case "phalanx":if(t>=0)formation(b,f,c,t);break;
            case "tactic":Egypt.lock(f,b,c,t,tracked);break;
            case "veil":{
                if(t<0)return false;
                if(c.phase>1&&f.raid()!=null&&!c.gone(6)&&!f.raid().record.has("dark")){
                    c.duration=min(c.duration,t+21);c.breakAt(6);
                    f.caption("Огонь зажжён • следите за двузубцем");b.change();
                }
                if(t<=40&&hidden(c,t)){
                    double a=progress(c,t);
                    // Saves from earlier builds can have a moving footprint in slot 0.
                    if(Objectives.strike(f,c,0,1,1,.16,c.u[1]*a-c.u[0],c.v[1]*a-c.v[0])){
                        b.daze(f,30,false,"След раскрыт");return true;
                    }
                }
                if(t==c.duration-21){
                    double x=c.range,z=0;
                    if(tracked!=null&&f.realm()!=null){
                        Pilgrim p=f.realm().player(tracked);
                        if(p!=null&&Objectives.eligible(f,p)){
                            x=c.along(p.x(),p.z());z=c.across(p.x(),p.z());
                        }
                    }
                    c.limit=t;
                    c.u[0]=(float)(c.u[1]*progress(c,t));c.v[0]=(float)(c.v[1]*progress(c,t));
                    c.turn=(float)atan2(z-c.v[0],x-c.u[0]);
                    c.breakAt(7);b.change();
                }
                if(c.gone(7))f.face(cos(c.turn+c.heading()),sin(c.turn+c.heading()));
                break;
            }
            case "height":
                if(t==1-c.wind)f.caption("Поднимитесь по ступеням или покиньте сектор");
                break;
            default:break;
        }
        return false;
    }
    void finish(Battle b,Fighter f,Cue c,boolean missed){
        if(c.action>=Cue.PHASE)return;
        switch(id){
            case "ares":
                if(c.move.shape.equals("phalanx"))Arrays.fill(front,null);
                break;
            case "poseidon":if(c.phase>1&&c.action==1)b.chain(3);break;
            case "zeus":
                if(c.phase>1&&c.action==2)b.chain(3);
                if(c.action==4)b.recover(60);
                break;
            case "medusa":
                if(c.phase>1&&c.action==1)b.chain(2);
                break;
            case "cyclops_smith":
                if(c.action==1){
                    exposed=50;f.state(b.state());
                    if(c.phase>1)b.follow(2);
                }
                break;
            case "bronze_automaton":
                if(missed){exposed=40;f.state(b.state());}
                break;
            case "harpy":
                if(c.action==2)b.weaken(30);
                break;
            default:break;
        }
    }
    static boolean collision(Battle b,Fighter f,Cue c,double x,double z){
        for(int i=0;i<c.marks;i++){
            if(c.gap(i,x,z)>1.78)continue;
            double a=c.wx(c.u[i],c.v[i]),v=c.wz(c.u[i],c.v[i]);
            Point block=new Point((int)floor(a),(int)floor(c.floor),(int)floor(v));
            if(f.realm()==null||!f.realm().loaded(block)||!f.realm().solid(block))continue;
            for(int j=0;j<12;j++)f.marker(a+cos(j*1.52)*.53,c.floor+.15+j*.205,v+sin(j*1.52)*.53,true);
            // A temporary break overlay only. Vanilla also expires the
            // overlay if the entity dies or the chunk unloads mid-stun.
            b.greek.cracked=block.plus(0,1,0);b.greek.repair=60;
            f.crack(b.greek.cracked,8);
            b.daze(f,60,false,"Опора • оглушение 3 с");return true;
        }
        return false;
    }
    static boolean current(Fighter f,Cue c,int t,Object who,double x,double y,double z){
        String s=c.move.shape;
        if(c.above(y,t))return true;
        if(s.equals("eddies")){
            if(t>=60)return false;
            Hero p=f.hero(who);
            if(p==null||y-c.floor>.89)return true;
            for(int i=0;i<2;i++){
                double dx=c.wx(c.u[i],c.v[i])-x,dz=c.wz(c.u[i],c.v[i])-z;
                double d=hypot(dx,dz);
                if(d>2||d<.23)continue;
                double along=(p.vx()*dx+p.vz()*dz)/d;
                double scale=min(.08,max(0,.08-along))/d;
                p.push(scale*dx,0,scale*dz);
            }
            return true;
        }
        if(s.equals("wall")&&y-c.floor<1.87){
            Hero p=f.hero(who);
            if(p==null)return false;
            for(int i=0;i<c.marks;i++){
                double dx=x-c.wx(c.u[i],c.v[i]),dz=z-c.wz(c.u[i],c.v[i]);
                if(abs(dx)>.7||abs(dz)>1.29)continue;
                p.motion(dx>0?.17:-.17,p.vy(),p.vz(),false);break;
            }
        }
        return false;
    }
    static boolean shielded(Fighter f,Cue c,int tick,int part,double x,double y,double z){
        if(f.realm()==null)return false;
        double a,v;
        switch(c.move.shape){
            case "veil":a=c.u[0];v=c.v[0];break;
            case "phalanx":{
                int j=thrust(c,tick);if(j<0)return true;
                if(j==3){
                    int n=-1;
                    for(int i=0;i<3;i++)if(!c.gone(i)&&++n==part){j=i;break;}
                    if(j==3)return true;
                }
                a=c.u[j]+advance(tick)*cos(c.turn);v=c.v[j]+advance(tick)*sin(c.turn);
                break;
            }
            case "fork":a=0;v=c.v[part];break;
            default:return false;
        }
        return !Sight.clear(f.realm(),c.wx(a,v),c.floor+1.23,c.wz(a,v),x,y+.91,z,false);
    }
    static void ranks(Cue c,double time,Zones out){
        double t=max(0,time);
        int tick=(int)floor(time),strike=thrust(c,tick);
        double x=cos(c.turn),z=sin(c.turn);
        for(int i=0;i<c.marks;i++){
            if(c.gone(i))continue;
            double u=c.u[i]+advance(t)*x,v=c.v[i]+advance(t)*z;
            if(out.client){
                out.ring(u,v,.7,.066,OBJECT);
                if(time<0)out.beam(u,v,advance(108),c.turn,.46,PATH);
            }
            if(strike==i||strike==3)out.beam(u,v,3.8,c.turn,.94,HAZARD);
            else if(out.client&&(abs(t-38-i*24)<=10||c.phase>1&&t>=108&&t<128))
                out.beam(u,v,3.8,c.turn,.94,NEXT);
        }
    }
    static boolean emit(Cue c,double time,Zones out){
        int tick=(int)floor(time);
        double r=c.move.reach,w=c.move.width,t=max(0,time),x=c.centerU,z=c.centerV;
        switch(c.move.shape){
            case "phalanx":ranks(c,time,out);break;
            case "wall":
                for(int i=0;i<c.marks;i++){
                    double a=c.u[i],v=c.v[i],dx=sin(c.turn)*1.3,dz=-cos(c.turn)*1.3;
                    out.strip(a-dx,v-dz,a+dx,v+dz,.66,HAZARD);
                    if(out.client)out.hoplon(a,v,c.turn+(i>=3?PI:0),time<0?.29:1);
                }
                break;
            case "tactic":
                out.beam(0,0,r,c.turn,w,HAZARD);
                out.arrow(0,0,3.3,c.turn,time< -14?NEXT:HAZARD);break;
            case "eddies":
                for(int i=0;i<c.marks;i++){
                    double a=c.u[i],v=c.v[i];
                    out.disc(a,v,2,PATH);out.disc(a,v,1.05,HAZARD);
                    if(out.client)for(int j=0;j<4;j++){
                        double p=time*.11+j*PI/2;
                        out.arrow(a+1.9*cos(p),v+1.9*sin(p),1.25,p+PI-.46,GUIDE);
                    }
                }
                break;
            case "fault":
                for(int i=-1;i<=1;i++){
                    if(c.has(Cue.ECHO)&&i!=0)continue;
                    out.beam(0,i*3.94,r,0,w,HAZARD);
                    if(out.client)for(int j=0;j<14;j++)
                        out.strip(j,i*3.94+(j%2-.5)*.51,j+1,i*3.94+(.5-j%2)*.51,.086,SHIELD);
                }
                break;
            case "veil":{
                double u=c.u[1]*progress(c,t),v=c.v[1]*progress(c,t);
                if(time<0)out.strip(0,0,c.u[1],c.v[1],.36,PATH);
                if(out.client){
                    out.ring(u,v,.63,.079,OBJECT);
                    for(int i=0;i<8;i++){
                        double k=progress(c,t-i*4),a=c.u[1]*k,b=c.v[1]*k+(i%2-.5)*.39;
                        out.strip(a-.16,b,a+.17,b,.104,GUIDE);
                    }
                    if(c.phase==2&&!c.gone(6)){
                        int i=2+c.special;
                        out.vertical(c.u[i],c.v[i],.51,1,2.4,SHIELD);
                        out.ring(c.u[i],c.v[i],1.3,.09,OBJECT);
                    }
                }
                if(c.gone(7))out.beam(c.u[0],c.v[0],10,c.turn,.75,tick==c.duration-1?HAZARD:NEXT);
                break;
            }
            case "beats":
                for(int i=0;i<c.marks;i++){
                    int delay=tick-16*i;if(delay>0)continue;
                    int style=delay==0||time<0&&i==0?HAZARD:delay>=-15?SHIELD:NEXT;
                    out.disc(c.u[i],c.v[i],r,style);
                    if(out.client)for(int j=0;j<=i;j++)out.orb(c.u[i]+1.06,c.v[i]+.4*(j-.5*i),.18,.13,style);
                }
                break;
            case "crossing":
                for(int i=0;i<2;i++){
                    double u=c.u[i],v=c.v[i],dx=c.u[i+1]-u,dz=c.v[i+1]-v;
                    out.strip(u,v,u+dx,v+dz,.58,HAZARD);
                    // Two bridges per fissure.
                    for(int j=1;j<=2;j++){
                        double k=j/3.;
                        out.disc(u+dx*k,v+dz*k,1.54,SAFE);
                    }
                }
                break;
            case "fork":
                for(int i=0;i<c.marks;i++){
                    out.strip(0,c.v[i],c.u[i],c.v[i],w,HAZARD);
                    if(out.client)out.arrow(0,c.v[i],min(c.u[i],2.7),0,SHIELD);
                }
                break;
            case "eagle":case "charge":{
                double d=min(c.limit,(t+1)*.85);
                if(time<0){
                    out.beam(0,0,c.limit,0,w,PATH);
                    if(c.limit>.38)out.arrow(.38,0,min(3,c.limit-.38),0,HAZARD);
                }else out.box(max(0,d-1),-w,min(c.limit,d+1),w,HAZARD);
                for(int i=0;i<c.marks;i++)out.ring(c.u[i],c.v[i],1,.09,OBJECT);
                break;
            }
            case "links":
                for(int i=0;i<c.marks;i++){
                    double a=c.u[i],v=c.v[i],u=cos(c.turn),q=sin(c.turn);
                    out.beam(a,v,22,c.turn,w,HAZARD);
                    if(out.client){
                        for(int j=0;j<22;j++){
                            double d=j+.5;
                            out.orb(a+u*d,v+q*d,.63+.07*sin(time*.27+j*2),.114,OBJECT);
                        }
                        out.cloud(a,v,1.17);out.cloud(a+u*22,v+q*22,1.17);
                    }
                }
                break;
            case "height":
                out.arc(x,z,0,r,c.turn,PI*.25,HAZARD);
                for(int i=0;i<c.marks;i++){
                    out.ring(c.u[i],c.v[i],2,.075,GUIDE);
                    if(out.client)out.cloud(c.u[i],c.v[i],1.89);
                }
                break;
            case "slam":out.disc(0,0,r,HAZARD);break;
            case "fist":out.arc(0,0,0,r,0,toRadians(w),HAZARD);break;
            case "shards":
                for(int i=0;i<c.marks;i++){
                    if(!c.flyingShard(i,t))continue;
                    double d=min(c.u[i],(t+1)*.85),a=c.v[i];
                    if(time<0)out.beam(0,0,c.u[i],a,w,PATH);
                    else{
                        double start=max(0,d-.87);
                        out.beam(start*cos(a),start*sin(a),min(c.u[i],d+.87)-start,a,w,HAZARD);
                        if(out.client)out.ring(d*cos(a),d*sin(a),.39,.06,SHIELD);
                    }
                }
                break;
            case "boulder":{
                if(time<0)out.beam(0,0,c.limit,0,w,PATH);
                double d=Smith.rock(c.limit,t);
                if(c.limit>.76)out.box(t<1?0:max(0,d-1),-w,min(c.limit,d+1),w,HAZARD);
                if(out.client)out.ring(d,0,.78,.09,SHIELD);
                break;
            }
            default:return false;
        }
        return true;
    }
}
