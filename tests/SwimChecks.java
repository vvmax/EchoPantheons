package dev.echopantheons;

import static dev.echopantheons.SandboxWorld.*;
import static java.lang.Math.*;

/** The test pool is below the land surface, ten blocks from the initial
 * swimmer to the far edge. Block collisions use each species' real width. */
public final class SwimChecks {
    private static final String[] IDS={"nile_crocodile","kappa_elder","kappa_scout","vodyanoy","poseidon","sobek"};
    private static final class Water implements Instinct.Local {
        final SandboxWorld world=new SandboxWorld();
        final Instinct instinct=new Instinct();
        final Roster.Kind kind;
        final Life body=new Life();
        final Battle battle;
        final CombatChecks control;
        double x=8.5,y,z=8.5,vx,vy,vz;
        int age,changes,calls,probes,worst,reads;
        Water(String id,int depth){
            kind=Roster.ALL.get(id);
            control=new CombatChecks(id,0,1);battle=new Battle(kind);
            y=70-depth+.001;
            for(int i=1;i<=17;i++)for(int j=1;j<=16;j++)for(int k=70-depth;k<70;k++)world.set(i,k,j,"water",0);
        }
        public Roster.Kind species(){return kind;}
        public Life life(){return body;}
        public boolean near(Pilgrim p){return true;}
        public void present(Pilgrim p){instinct.trade(this,p);}
        public void lead(Point dest){instinct.lead(dest);}
        public void glide(double u,double v,double w){vx=u;vy=v;vz=w;}
        public void motionChanged(){changes++;}
        public int identity(){return 761;}
        public void halt(){}
        public void call(String sound){calls++;}
        public void walk(double a,double b,double c,double speed){}
        public void face(double x,double z){}
        public double x(){return x;}
        public double y(){return y;}
        public double z(){return z;}
        public boolean space(double u,double v,double w){
            probes++;
            int n=world.reads;
            boolean air=true;
            double r=kind.width*.5;
            for(int i=(int)floor(x+u-r);i<=floor(x+u+r);i++)
            for(int j=(int)floor(z+w-r);j<=floor(z+w+r);j++)
            for(int k=(int)floor(y+v);k<=floor(y+v+kind.height);k++)
                if(world.solid(new Point(i,k,j)))air=false;
            world.reads=n;
            return air;
        }
        void step(boolean chase,double a,double h,double b){
            age++;world.now++;
            probes=world.reads=0;vx=vy=vz=0;
            if(!instinct.patrol(world,this,false,age))
                instinct.swim(world,this,battle,age,chase,false,a,h,b);
            worst=max(worst,probes);reads=max(reads,world.reads);
            if(space(vx,0,vz)){x+=vx;z+=vz;}
            if(space(0,vy,0))y+=vy;
            if(!instinct.wet()&&y>=70&&y<70.25)y=70;
            check(abs(vy)<=.241&&hypot(vx,vz)<=Swim.speed(kind)+.001,"speed limit "+kind.id);
            battle.tick(control,false,x,z);
        }
        void steps(int n,boolean hunt,double x,double y,double z){for(int i=0;i<n;i++)step(hunt,x,y,z);}
        void wall(){
            for(int k=68;k<73;k++)for(int j=7;j<=9;j++)world.set(13,k,j,"stone",0);
        }
    }
    private static void shore(String id,int depth){
        Water w=new Water(id,depth);
        w.steps(25,true,22,70,8.5);
        check(w.changes==1&&w.instinct.wet()&&w.y<70&&w.y>68.45&&w.x>11,id+" swim "+w.x+" "+w.y);
        w.steps(66,true,22,70,8.5);
        check(w.x>18&&w.y==70&&!w.instinct.wet()&&w.changes==2,id+" bank "+w.x+" "+w.y+" "+w.changes);
        check(w.worst<=6&&w.reads<=10,"probe budget");
        w.x=16;w.y=69.2;
        w.steps(5,true,9,69.5,8.5);
        check(w.instinct.wet()&&w.changes==3,id+" re-enter");
    }
    private static void cover(String id){
        Water w=new Water(id,2);w.wall();
        w.steps(92,true,16.9,70,8.5);
        check(w.x>13.6&&w.y<70,id+" obstacle "+w.x+" "+w.y+" "+w.z);
        check(w.worst<=6&&w.reads<=10,id+" obstacle budget "+w.worst+" "+w.reads);
        Water c=new Water(id,8);
        c.steps(50,true,8.5,70,8.5);
        check(c.y>68.4&&c.y<70,id+" deep ascent "+c.y);
        c.steps(28,true,8.5,65,8.5);
        check(c.y>67.2&&c.y<67.5,id+" short dive "+c.y);
        c.steps(38,false,0,0,0);
        check(c.y>68.4&&c.y<70,id+" new surface "+c.y);
    }
    private static void strike(String id,int move){
        for(boolean ceiling:new boolean[]{false,true}){
            Duel f=new Duel(id){
                public double floor(){return Swim.surface(world,8,68,8);}
                public boolean move(double a,double h,double v){
                    if(a>x&&h<70||ceiling&&h>69.7)return false;
                    return super.move(a,h,v);
                }
            };
            f.y=68.66;
            f.world.set(8,68,8,"water",0);f.world.set(8,69,8,"water",0);
            Cue c=f.start(move,1);
            f.skip(c.wind-7);
            check(f.y==68.66&&c.floor==70,"warn at surface");
            f.skip(6);
            if(!ceiling)check(f.y==70&&f.x==8.5&&f.hits==0,"rise before contact "+id);
            f.finish();
            check(ceiling?f.hits==0&&f.x==8.5:f.hits==1&&f.x>13,"breach "+id+" "+ceiling+" "+f.hits+" "+f.x);
        }
    }
    private static void clearance(){
        for(int ending=0;ending<3;ending++){
            Duel f=new Duel("sobek");
            f.at(ending==0?12:10,0);
            Cue c=f.start(1,1);f.finish();
            check(f.hits==1&&abs(f.x-CENTER.x-.5+Motion.jaws(c)-12)<.05,"end of lane");
            double x=f.x;
            if(ending==1)f.path=false;
            if(ending==2)f.world.set((int)x+1,69,(int)f.z,"air",0);
            f.skip(12);
            check(f.hits==1&&f.b.quiet(),"rest after rush");
            if(ending==0)check(f.x<=f.p.x()-2&&f.x>f.p.x()-2.25,"clear camera "+(x-f.x));
            if(ending==1)check(f.x==x,"solid obstacle");
            if(ending==2)check(abs(f.x-x)<.5,"stay on ledge");
        }
    }
    public static void main(String[] args){
        int count=0;
        for(Roster.Kind k:Roster.ALL.values())if(k.aquatic)count++;
        check(count==IDS.length,"water roster");
        for(String id:IDS){
            check(Roster.ALL.get(id).aquatic&&!Roster.ALL.get(id).flying,id);
            for(int i=1;i<=3;i++)shore(id,i);
            cover(id);
        }
        strike("sobek",1);strike("kappa_elder",3);strike("nile_crocodile",1);
        clearance();
        Water lure=new Water("kappa_scout",2);
        Instinct ai=lure.instinct;
        ai.patrol(lure.world,lure,false,1);
        Condition c=new Condition();
        c.lure=lure.world.now+80;c.decoyX=16;c.decoyY=69;c.decoyZ=8.5;
        check(ai.distract(lure.world,lure,lure.battle,1,c)&&ai.wet()&&lure.vx>0,"kappa takes the bait");
        for(int tick=2;tick<=24;tick++){
            lure.world.now++;
            ai.patrol(lure.world,lure,false,tick);
            lure.vx=0;
            check(ai.followLure(lure.world,lure,lure.battle,tick)&&lure.vx>0,"swim to decoy "+tick);
        }
        Water guide=new Water("kappa_scout",1);
        guide.lead(CENTER.offset(7,0));
        guide.steps(58,false,0,0,0);
        check(guide.calls==1&&guide.x>13.7&&guide.instinct.wet(),"show the water bowl");
        System.out.println("Swim PASS 6 amphibians, depths, pursuit, shore, re-entry, obstacle, dive and guidance");
    }
}
