package dev.echopantheons;

import dev.echopantheons.Battle.Fighter;
import static dev.echopantheons.Zones.*;
import static dev.echopantheons.Observatory.*;
import static java.lang.Math.*;

/** The Nameless borrows one recognizable rule from each pantheon.
 * Actions 6–8 are authored pairs and have their own bounded timelines. */
final class Convergence {
    static final int SPEAR=1,ROOTS=2,GLASS=3,SUN=4,SHADOW=5,ROOT_SPEAR=6,SAND_SHADOW=7,GLASS_SUN=8;
    static final int PROMPT=10,SECOND=24,LINK=60,ROTATE=54,NOON=LINK+44;
    private Convergence(){}
    static boolean school(Cue c){return c.kind.group==5&&c.kind.rank.equals("final")&&c.action<=GLASS_SUN;}
    static int choose(int phase,int sequence,int last,int age){
        if(phase==1&&sequence<5)return sequence+1;
        if(phase==3)return last==ROOT_SPEAR?SAND_SHADOW:last==SAND_SHADOW?GLASS_SUN:ROOT_SPEAR;
        int n=floorMod(age/20+sequence*3,5)+1;
        return n==last?n%5+1:n;
    }
    static int length(String shape){
        switch(shape){
            case "lance":case "thorns":return 4;
            case "mirrors":return LINK;
            case "sundial":return ROTATE;
            case "shadow":case "sand":return 25;
            case "grove":return SECOND+4;
            case "refraction":return NOON+ROTATE;
            default:return 1;
        }
    }
    /** The same school index drives the crown, ground mark and second cue. */
    static int sign(int action,double clock){
        switch(action){
            case ROOT_SPEAR:return clock<0?1:0;
            case SAND_SHADOW:return clock< -22?3:4;
            case GLASS_SUN:return clock<LINK?2:3;
            default:return action>=1&&action<=5?action-1:-1;
        }
    }
    static void prepare(Fighter f,Cue c,double tx,double tz){
        if(!school(c))return;
        if(c.action<=5)c.wind+=PROMPT;
        c.flags|=Cue.FIELD;
        if(c.action==SPEAR)c.flags|=Cue.PIERCING;
        if(f.raid()!=null)c.floor=f.raid().center.y;
        double u=c.along(tx,tz)-c.centerU,v=c.across(tx,tz)-c.centerV;
        // Select the nearest of the five physical pylons. Sector attacks
        // stay attached to the floor, even when the boss is off center.
        int sector=0;double best=-Double.MAX_VALUE;
        for(int i=0;i<5;i++){
            int x=PYLONS[i][0],z=PYLONS[i][1];
            double d=(u*(c.east(x,z)-c.centerU)+v*(c.south(x,z)-c.centerV))/hypot(x,z);
            if(d>best){best=d;sector=i;}
        }
        c.special=sector;
        int beam=c.action==GLASS_SUN?(sector+3)%5:sector;
        c.turn=(float)(atan2(PYLONS[beam][1],PYLONS[beam][0])-c.heading());
        switch(c.action){
            case ROOTS:case ROOT_SPEAR:{
                double a=c.action==ROOTS?0:c.centerU,b=c.action==ROOTS?0:c.centerV;
                double dir=c.action==ROOTS?0:c.turn;
                for(int sign=-1;sign<=1;sign+=2){
                    double x=clampNode(f,c,a,b,dir,sign*2.35);
                    c.point(a+x*cos(dir)-sign*2.35*sin(dir),b+x*sin(dir)+sign*2.35*cos(dir));
                }
                break;
            }
            case GLASS:case GLASS_SUN:{
                int index=c.action==GLASS_SUN?(sector+4)%5:sector;
                for(int i=0;i<(c.action==GLASS_SUN?1:2);i++){
                    int[] first=PYLONS[(index+i)%5],last=PYLONS[(index+i+2)%5];
                    c.fixed(first[0],first[1]);c.fixed(last[0],last[1]);
                }
                break;
            }
            case SAND_SHADOW:{
                double angle=c.turn+c.heading();
                c.fixed(cos(angle)>=0?13:-13,sin(angle)>=0?13:-13);
                break;
            }
            default:break;
        }
    }
    private static double clampNode(Fighter f,Cue c,double a,double b,double dir,double side){
        Realm w=f.realm();
        if(w==null)return 5.5;
        int start=(int)min(10,max(3,c.range));
        for(int i=0;i<10;i++){
            double d=1.5+floorMod(start-1+i,10);
            double u=a+d*cos(dir)-side*sin(dir),v=b+d*sin(dir)+side*cos(dir);
            Point p=new Point((int)floor(c.wx(u,v)),(int)floor(c.floor),(int)floor(c.wz(u,v)));
            if(w.loaded(p)&&w.solid(p.plus(0,-1,0))&&!w.barrier(p,false)&&!w.barrier(p.plus(0,1,0),false))return d;
        }
        return 2;
    }
    static void tick(Battle b,Fighter f,Cue c,int t){
        if(!school(c))return;
        if((c.action==ROOTS||c.action==ROOT_SPEAR)&&t>=-36&&t<0&&Objectives.strike(f,c,0,c.marks,1,1.08))b.change();
        if(c.action==ROOT_SPEAR){
            if(t==0)f.caption("Руническое копьё • шагните в сторону");
            // Roots remain physical through tick 3. No lance can hit before tick 24.
            if(t==4){c.flags|=Cue.MAGIC|Cue.PIERCING;b.change();}
        }
        if(c.action==GLASS_SUN&&t==LINK){
            c.flags|=Cue.ECHO;b.change();f.caption("Чужое солнце • найдите тень");
        }
        if(c.action==ROOT_SPEAR&&t==SECOND||c.action==GLASS_SUN&&t==NOON)f.signal(-1,0);
    }
    static void mist(Fighter f,Cue c,Object player,double x,double z){
        if(c.action!=SAND_SHADOW||c.marks==0||c.gap(0,x,z)>5)return;
        Hero hero=f.hero(player);
        if(hero!=null&&hero.state().veil<hero.now()+5)hero.state().sand(hero,16);
    }
    static int component(Cue c,int t,int stripe){
        if(c.action==ROOT_SPEAR)return t>=SECOND?1:0;
        if(c.action==GLASS_SUN)return t>=NOON?1:0;
        return c.action==GLASS?stripe:0;
    }
    static final int CAP=12;
    static int power(int action,int t,int base){
        if(action==ROOT_SPEAR)return t>=SECOND?9:6;
        return action==GLASS_SUN?8:base;
    }

    private static void lance(Zones out,double u,double v,double angle,double t){
        int kind=t<0?out.client?HAZARD:NEXT:IMPACT;
        out.beam(u,v,24,angle,.6,kind);
        if(!out.client)return;
        out.arrow(u,v,22,angle,kind);
        if(t>=0)for(int i=2;i<24;i+=3)
            out.orb(u+i*cos(angle),v+i*sin(angle),.65,.085,GUIDE);
    }
    private static void roots(Zones out,Cue c,double u,double v,double angle,double t){
        for(int i=0;i<2;i++)if(!c.gone(i)){
            double d=i==0?-2.35:2.35;
            double a=u-d*sin(angle),b=v+d*cos(angle);
            out.beam(a,b,12,angle,.5,HAZARD);
            if(!out.client)continue;
            if(t<0&&i<c.marks)Objectives.knot(out,c,i,1.08,.32);
            if(t>=0)for(int j=1;j<12;j+=2)
                out.vertical(a+cos(angle)*j,b+sin(angle)*j,.28,0,1.2,HAZARD);
        }
    }
    private static void glass(Zones out,Cue c,double time){
        for(int i=0;i<c.marks-1;i+=2){
            double x=c.u[i],z=c.v[i],a=c.u[i+1],b=c.v[i+1];
            out.strip(x,z,a,b,.45,HAZARD);
            if(out.client){
                out.silk(x,z,a,b,time<0?.31:1.04,false);
                if(time>=0)for(int j=1;j<=5;j++){
                    double t=(j-.5+.3*sin(time*.15+j))*.2;
                    out.orb(x+(a-x)*t,z+(b-z)*t,1.04,.12,HAZARD);
                }
            }
        }
    }
    static double sundial(Cue c,double t){
        return c.turn+(c.variant%2==0?1:-1)*PI/5*(2*Pattern.progress(t,ROTATE)-1);
    }
    private static void sunlight(Zones out,Cue c,double t){
        if(t<0&&!out.client)return;
        double x=c.centerU,z=c.centerV,span=PI/5;
        double rot=sundial(c,t);
        // Only the moving stripe is hot. Two positive shapes mark shade
        // on opposite sides of its course, independent of world sky light.
        if(t<0)out.arc(x,z,0,18,c.turn,span,PATH);
        out.beam(x,z,18,rot,1.5,HAZARD);
        for(int i=-1;i<=1;i+=2){
            double d=i==-1?8:14,a=c.turn+i*.31;
            out.disc(x+cos(a)*d,z+sin(a)*d,1.92,SAFE);
        }
        if(out.client){
            out.vertical(x+cos(rot)*16,z+sin(rot)*16,.87,.04,5.33,HAZARD);
            out.orb(x+cos(rot)*16,z+sin(rot)*16,5.55,.65,SHIELD);
        }
    }
    private static void shadow(Zones out,Cue c,double t){
        boolean combo=c.action==SAND_SHADOW;
        double dir=combo?c.turn:0,u=combo?c.centerU-10*cos(dir):0,v=combo?c.centerV-10*sin(dir):0;
        double progress=Pattern.progress(t,25);
        if(combo&&c.marks>0&&out.client){
            out.disc(c.u[0],c.v[0],5,GUIDE);out.cloud(c.u[0],c.v[0],2.65);
        }
        if(t<0){
            out.beam(u,v,20,dir,1.25,HAZARD);out.arrow(u,v,18,dir,HAZARD);return;
        }
        double center=1+progress*18;
        if(out.client)out.beam(u,v,20,dir,1.25,PATH);
        double x=u+cos(dir)*center,z=v+sin(dir)*center;
        out.beam(x-cos(dir),z-sin(dir),2,dir,1.25,IMPACT);
        if(out.client)out.shadow(x,z,dir,progress);
    }
    static boolean emit(Cue c,double t,Zones out){
        if(!school(c))return false;
        if(t< -c.move.wind){
            out.ring(0,0,1.3,.09,GUIDE);
            out.vertical(0,0,.4,1.2,3.8,GUIDE);
            return true;
        }
        double a=c.centerU,b=c.centerV;
        switch(c.action){
            case SPEAR:lance(out,0,0,0,t);break;
            case ROOTS:roots(out,c,0,0,0,t);break;
            case GLASS:glass(out,c,t);break;
            case SUN:sunlight(out,c,t);break;
            case SHADOW:case SAND_SHADOW:shadow(out,c,t);break;
            case ROOT_SPEAR:
                if(t<4)roots(out,c,a,b,c.turn,t);
                if(t>=0){out.magic();lance(out,a,b,c.turn,t-SECOND);}
                break;
            case GLASS_SUN:
                if(t<LINK)glass(out,c,t);
                else sunlight(out,c,t-NOON);
                break;
            default:return false;
        }
        return true;
    }
}
