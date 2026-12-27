package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import dev.echopantheons.Roster.*;

/** Server-side encounter. All coordinates are locked before a windup starts. */
public final class Battle {
    public interface Fighter {
        double x(); double y(); double z();
        double healthRatio();
        boolean visible(Object target);
        boolean sky(Object target);
        void face(double x,double z);
        boolean move(double x,double y,double z);
        void signal(int move,int wind);
        void marker(double x,double y,double z,boolean active);
        void summon(String type,double x,double z,int cap);
        void strike(Object player,Move move,double dx,double dz,int power);
    }
    public final Kind kind;
    private final Set<UUID> hit=new HashSet<>();
    private final Map<UUID,Integer> exposure=new HashMap<>();
    private final Map<UUID,Integer> lastGaze=new HashMap<>();
    private Move move;
    static final Move KNIFE=new Move("12 28 bolt 4 14 .72 cut Нож");
    static final Move MACE=new Move("10 20 cone 7 3 48 push Взмах");
    private static final Move HEAVY=new Move("10 20 cone 9 3 48 push Взмах");
    private boolean illusion,meleeReady;
    public void illusion(boolean enabled){illusion=enabled;}
    private final double[] markX=new double[4],markZ=new double[4];
    private int marks;
    public void extraMark(double px,double pz){
        if(!busy()||!move.shape.equals("mark")||clock!=-move.wind||marks==4)return;
        for(int i=0;i<marks;i++)if(hypot(markX[i]-px,markZ[i]-pz)<.5)return;
        markX[marks]=px;markZ[marks++]=pz;
    }
    public boolean marking(){return busy()&&move.shape.equals("mark")&&clock==-move.wind;}
    private int clock,rest=10,sequence,phase=1;
    private double x,y,z,dx,dz,range;
    public int seals;
    private boolean reflected,blocked,anchored;
    private double anchorX,anchorY,anchorZ;
    private int vulnerable;
    private final Map<UUID,Integer> channel=new HashMap<>();
    private final Map<UUID,Integer> station=new HashMap<>();
    private static double sealAngle(int index){return index*PI*.4-PI*.5;}
    public float incoming(float health,float maxHealth,float amount){
        if(!kind.rank.equals("final"))return amount;
        if(seals==31)return vulnerable>0?amount*1.2f:amount;
        if(health<=maxHealth*.75f)amount*=.2f;
        return min(amount,max(0,health-maxHealth*.45f));
    }
    private void updateSeals(Fighter f){
        if(vulnerable>0)vulnerable--;
        if(!kind.rank.equals("final")||seals==31||f.healthRatio()>.75)return;
        if(!anchored){
            anchorX=f.x();anchorY=f.y();anchorZ=f.z();anchored=true;
        }
        if(++pulse%5!=0)return;
        for(int i=0;i<5;i++)if((seals&(1<<i))==0){
            double angle=sealAngle(i);
            double a=anchorX+12*cos(angle),b=anchorZ+12*sin(angle);
            for(int j=0;j<4;j++)f.marker(a,anchorY+.25+j*.52,b,false);
        }
    }
    private int pulse;
    public void channel(UUID uuid,double px,double py,double pz){
        if(!sealed())return;
        if(abs(py-anchorY)<3)for(int i=0;i<5;i++){
            if((seals&(1<<i))!=0)continue;
            double a=sealAngle(i);
            if(hypot(px-anchorX-12*cos(a),pz-anchorZ-12*sin(a))>1.65)continue;
            int count=station.getOrDefault(uuid,-1)==i?channel.getOrDefault(uuid,0)+1:1;
            station.put(uuid,i);channel.put(uuid,count);
            if(count>=20){
                seals|=1<<i;channel.remove(uuid);station.remove(uuid);
                if(seals==31){vulnerable=100;channel.clear();station.clear();}
            }
            return;
        }
        channel.remove(uuid);station.remove(uuid);
    }
    public Battle(Kind kind){this.kind=kind;}
    public boolean busy(){return move!=null;}
    public int phase(){return phase;}
    public int sequence(){return sequence;}
    public void restore(int step,int done){
        sequence=Math.max(0,step);seals=done&31;
        // Never replay damage without showing a new telegraph after loading a chunk.
        anchored=false;channel.clear();station.clear();vulnerable=0;
        rest=25;move=null;hit.clear();exposure.clear();lastGaze.clear();
    }
    public boolean guarding(){return move!=null && clock>=0 && ("guard".equals(move.shape)||"parry".equals(move.shape));}
    public boolean parry(){
        if(!guarding()||reflected||!"parry".equals(move.shape))return false;
        reflected=true;return true;
    }
    public boolean front(double px,double pz){return (px-x)*dx+(pz-z)*dz>0;}
    public boolean sealed(){return anchored&&seals!=31;}
    public boolean quiet(){return !busy() && rest>0;}
    public void idle(){if(rest>0)rest--;}

    private boolean begin(Fighter f,double tx,double tz) {
        phase=sealed()?2:kind.phase(f.healthRatio());
        int n=kind.moves.length;
        int choice=sequence%n;
        if(kind.rank.equals("final")){
            int[] start={0,0,5,7,9},size={0,5,2,2,3};
            choice=start[phase]+sequence%size[phase];
        } else if(kind.chief && n==4){
            int unlock=kind.id.equals("perun")?2:3;
            choice=sequence%(phase<unlock?3:4);
        }
        double distance=hypot(tx-f.x(),tz-f.z());
        boolean melee=kind.id.equals("thor")&&meleeReady&&distance<=3;
        Move next=illusion?KNIFE:melee?(phase==1?MACE:HEAVY):kind.moves[choice];
        if((next.shape.equals("combo")||next.shape.equals("cone")||next.shape.equals("line"))&&distance>next.reach+.5)return false;
        if(!melee)sequence=sequence==Integer.MAX_VALUE?0:sequence+1;
        meleeReady=!melee;
        move=next;clock=-move.wind;marks=0;
        extraMark(tx,tz);
        x=f.x();z=f.z();y=f.y();
        double ax=tx-x,az=tz-z,dist=hypot(ax,az);
        dx=dist<.001?1:ax/dist;dz=dist<.001?0:az/dist;
        range=min(dist,kind.elite?20:8);
        blocked=false;reflected=false;hit.clear();exposure.clear();lastGaze.clear();
        f.face(dx,dz);f.signal(illusion?101:melee?102:choice+1,move.wind);
        return true;
    }
    public void tick(Fighter f,boolean target,double tx,double tz){
        updateSeals(f);
        if(!busy()){
            if(rest>0){rest--;return;}
            if(!target||kind.moves.length==0)return;
            if(!begin(f,tx,tz))return;
        } else clock++;
        if(clock>=move.duration()){
            rest=max(12,move.recovery-(phase-1)*4);move=null;
            f.signal(0,0);hit.clear();exposure.clear();lastGaze.clear();return;
        }
        f.face(dx,dz);
        String s=move.shape;
        if(clock==0){
            f.signal(-1,0);
            if(s.equals("call")||s.equals("mirror")){
                int count=s.equals("mirror")?3:(int)move.reach;
                for(int i=0;i<count;i++){
                    double a=i*2*PI/count;
                    f.summon(s.equals("mirror")?"loki":move.effect,x+3*cos(a),z+3*sin(a),count);
                }
            }
            if(s.equals("swap"))blocked=!f.move(x+dx*range,y,z+dz*range);
        }
        if(!blocked&&clock>=0&&s.equals("leap")){
            double t=clock/12.;
            blocked=!f.move(x+dx*range*t,y+7.6*t*(1-t),z+dz*range*t);
        }
        if(clock>=0&&(s.equals("hammer")||s.equals("bolt"))){
            double d=s.equals("hammer")?move.hammerDistance(clock):travelling();
            for(int j=-1;j<=1;j++)f.marker(x+dx*d-dz*j*.22,y+kind.height*.54,z+dz*d+dx*j*.22,true);
        }
        if(clock>=0&&s.equals("beats")&&clock%14==0){
            for(int j=0;j<12;j++)f.marker(x+dx*range-dz*arc(),y+.25*j,z+dz*range+dx*arc(),true);
        }
        if(!blocked && clock>=0 && s.equals("dash")){
            double d=min(move.reach,(clock+1)*.85);
            blocked=!f.move(x+dx*d,f.y(),z+dz*d);
        }
        if(clock%4==0||clock==-move.wind)paint(f);
        if(clock>=0&&(s.equals("beats")||s.equals("combo"))&&clock%14==0)hit.clear();
        if(s.equals("hammer")&&clock==18)hit.clear();
        if(clock>=0&&clock%20==0&&repeats(s))hit.clear();
    }
    private static boolean repeats(String s){
        return s.equals("wind")||s.equals("vortex")||s.equals("half")||s.equals("storm")||s.equals("garden");
    }
    public boolean active(){return move!=null&&clock>=0;}
    public void affect(Fighter f,Object player,UUID uuid,double px,double py,double pz,
                       double lookX,double lookZ,boolean grounded){
        if(!active()||blocked||hit.contains(uuid)||abs(py-y)>4)return;
        double a=px-x,b=pz-z,u=a*dx+b*dz,v=b*dx-a*dz;
        String s=move.shape;
        if(!contains(u,v)){
            if(s.equals("gaze"))exposure.remove(uuid);
            return;
        }
        if((s.equals("ring")||s.equals("wave"))&&!grounded&&py-y>=.75)return;
        if((move.effect.equals("sky")||s.equals("sun"))&&!f.sky(player))return;
        if(!s.equals("pierce")&&!f.visible(player)){exposure.remove(uuid);return;}
        if(s.equals("gaze")){
            if(lookX*a+lookZ*b>-.42*hypot(a,b)){exposure.remove(uuid);return;}
            int previous=lastGaze.getOrDefault(uuid,-2);
            if(previous==clock)return;
            lastGaze.put(uuid,clock);
            int duration=previous==clock-1?exposure.getOrDefault(uuid,0)+1:1;
            exposure.put(uuid,duration);if(duration<18)return;
        }
        hit.add(uuid);
        double length=max(.3,hypot(a,b));
        if(move.effect.equals("side")){a=-dz;b=dx;length=1;}
        if(s.equals("vortex")){
            double side=v<0?-3:3;
            a=dx*range-dz*side-a;b=dz*range+dx*side-b;length=-max(.3,hypot(a,b));
        }
        int bonus=kind.id.equals("thor")&&phase>1&&(s.equals("ring")||s.equals("mark"))?3:0;
        f.strike(player,move,a/length,b/length,move.damage+bonus);
    }
    private boolean secondMark(){return kind.id.equals("thor")&&phase>1;}
    private double travelling(){return min(move.reach,(clock+1)*.85);}
    private double edge(){return move.reach*(clock+1)/move.duration();}
    private double arc(){return (clock/14-1)*3.;}
    private boolean contains(double u,double v){
        double r=move.reach,w=move.width,d=hypot(u,v),angle=atan2(v,u);
        switch(move.shape){
            case "guard":case "parry":case "call":case "mirror":return false;
            case "leap":return clock==12&&hypot(u-range,v)<=r;
            case "mark":
                for(int i=0;i<marks;i++){
                    double a=x+dx*u-dz*v-markX[i],b=z+dz*u+dx*v-markZ[i];
                    if(hypot(a,b)<=r||(secondMark()&&hypot(a+dz*3,b-dx*3)<=r))return true;
                }
                return false;
            case "swap":return hypot(u-range,v)<=r;
            case "triple":return hypot(u-range,v-4*max(-1,min(1,round(v/4))))<=r;
            case "beats":return clock%14==0&&hypot(u-range,v-arc())<=r;
            case "echo":return hypot(u-range,v)<=r||hypot(u-range*.5,v)<=r;
            case "garden":return hypot(u-range,v-3)<=r;
            case "vortex":case "twins":return hypot(u-range,abs(v)-3)<=r;
            case "ring":return abs(d-edge())<=w;
            case "wave":return abs(u-travelling())<=.87&&abs(v)<=w;
            case "hammer":return abs(u-move.hammerDistance(clock))<=1.05&&abs(v)<=w;
            case "dash":case "bolt":return abs(u-travelling())<=1&&abs(v)<=w;
            case "sweep":return u>=0&&u<=r&&abs(v+5-10.*clock/29)<=w;
            case "snake":return abs(u-edge())<=1.15&&abs(v-2*sin(.67*u))<=w;
            case "lanes":return u>=0&&u<=r&&min(abs(v),abs(abs(v)-3))<=w;
            case "rails":return u>=0&&u<=r&&abs(abs(v)-2)<=w;
            case "line":case "pierce":return u>=0&&u<=r&&abs(v)<=w;
            case "fan":case "four":case "eight":
                int rays=rayCount();
                for(int i=0;i<rays;i++){
                    double a=ray(i),along=u*cos(a)+v*sin(a);
                    if(along>=0&&along<=r&&abs(v*cos(a)-u*sin(a))<=w)return true;
                }
                return false;
            case "combo":if(clock%14!=0)return false;
            case "gaze":case "cone":return d<=r&&abs(angle)<=toRadians(w);
            case "half":return d<=r&&u>=0;
            case "sector":return d<=r&&abs(angle)>toRadians(w);
            case "orbit":return min(abs(d-r*.44),abs(d-r*.8))<w && cos(angle*3-clock*.12)>.0;
            case "sun":case "storm":case "wind":return d<=r;
            case "scales":return clock==59&&d<=r&&hypot(u-range,abs(v)-3)>w;
            default:throw new IllegalStateException(move.shape);
        }
    }
    private int rayCount(){return move.shape.equals("eight")?8:move.shape.equals("four")?4:3;}
    private double ray(int i){return rayCount()==8?i*PI/4:(i-(rayCount()-1)*.5)*.43;}
    private void dot(Fighter f,double u,double v){
        f.marker(x+dx*u-dz*v,y+.16,z+dz*u+dx*v,active());
    }
    private void circle(Fighter f,double u,double v,double radius,int n){
        for(int i=0;i<n;i++)dot(f,u+radius*cos(2*PI*i/n),v+radius*sin(2*PI*i/n));
    }
    private void rayLine(Fighter f,double angle,double offset){
        for(int i=0;i<=12;i++){
            double t=move.reach*i/12;
            dot(f,t*cos(angle)-offset*sin(angle),t*sin(angle)+offset*cos(angle));
        }
    }
    private void paint(Fighter f){
        double r=move.reach,w=move.width;
        switch(move.shape){
            case "guard":case "parry":case "call":case "mirror":circle(f,0,0,3,16);break;
            case "mark":
                for(int i=0;i<marks;i++){
                    double a=markX[i]-x,b=markZ[i]-z,u=a*dx+b*dz,v=b*dx-a*dz;
                    circle(f,u,v,r,16);
                    if(secondMark())circle(f,u,v+3,r,16);
                }
                break;
            case "leap":case "swap":circle(f,range,0,r,18);break;
            case "triple":for(int i=-1;i<=1;i++)circle(f,range,i*4,r,12);break;
            case "echo":circle(f,range*.5,0,r,12);circle(f,range,0,r,12);break;
            case "beats":for(int i=-1;i<=1;i++)circle(f,range,i*3,r,12);break;
            case "scales":case "garden":case "twins":case "vortex":
                for(int i:new int[]{-3,3})circle(f,range,i,move.shape.equals("scales")?w:r,14);break;
            case "ring":circle(f,0,0,active()?edge():r,36);break;
            case "orbit":
                for(int i=0;i<48;i++){
                    double angle=i*PI/24;
                    if(!active()||cos(angle*3-clock*.12)>0){
                        dot(f,r*.44*cos(angle),r*.44*sin(angle));
                        dot(f,r*.8*cos(angle),r*.8*sin(angle));
                    }
                }
                break;
            case "lanes":rayLine(f,0,-3);rayLine(f,0,3);rayLine(f,0,0);break;
            case "rails":rayLine(f,0,-2);rayLine(f,0,2);break;
            case "fan":case "four":case "eight":
                for(int i=0;i<rayCount();i++)rayLine(f,ray(i),0);break;
            case "sweep":if(active())rayLine(f,0,-5+10.*clock/29);else{rayLine(f,0,-5);rayLine(f,0,5);}break;
            case "snake":for(int i=0;i<=24;i++)dot(f,i*r/24,2*sin(.67*i*r/24));break;
            case "cone":case "combo":case "gaze":case "sector":case "half":
                double a=move.shape.equals("half")?PI/2:toRadians(w);
                rayLine(f,a,0);rayLine(f,-a,0);
                if(move.shape.equals("sector"))a-=PI;
                for(int i=-10;i<=10;i++)dot(f,r*cos(a*i/10)*(a<0?-1:1),r*sin(a*i/10));break;
            case "sun":case "wind":case "storm":circle(f,0,0,r,32);break;
            case "wave":if(active()){for(int i=-8;i<=8;i++)dot(f,travelling(),w*i/8);break;}
            default:rayLine(f,0,w);rayLine(f,0,-w);
        }
    }
}
