package dev.echopantheons;

import static dev.echopantheons.SandboxWorld.*;
import static java.lang.Math.*;

public final class FlightChecks {
    static final class Bird implements Instinct.Local {
        final SandboxWorld world=new SandboxWorld();
        final Instinct instinct=new Instinct();
        final Life life=new Life();
        final Roster.Kind kind;
        final Battle battle;
        double x=8.5,y=70,z=8.5,vx,vy,vz,peak;
        int age,changes,calls,probes,worst;
        boolean touched;
        Bird(String id){
            kind=Roster.ALL.get(id);battle=new Battle(kind);
        }
        public Roster.Kind species(){return kind;}
        public Life life(){return life;}
        public boolean near(Pilgrim p){return true;}
        public void present(Pilgrim p){instinct.trade(this,p);}
        public void lead(Point dest){instinct.lead(dest);}
        public void glide(double u,double v,double w){vx=u;vy=v;vz=w;}
        public void motionChanged(){changes++;}
        public int identity(){return 761;}
        public void halt(){}
        public void call(String sound){calls++;}
        public void walk(double a,double b,double c,double speed){throw new AssertionError("ground navigation");}
        public void face(double x,double z){}
        public double x(){return x;}
        public double y(){return y;}
        public double z(){return z;}
        public boolean space(double u,double v,double w){
            probes++;
            double r=kind.width*.5;
            for(int i=(int)floor(x+u-r);i<=floor(x+u+r);i++)
            for(int j=(int)floor(z+w-r);j<=floor(z+w+r);j++)
            for(int k=(int)floor(y+v);k<=floor(y+v+kind.height);k++)
                if(!world.block(i,k,j).equals("air"))return false;
            return true;
        }
        void step(boolean chase){
            world.now++;age++;probes=0;
            if(!instinct.patrol(world,this,false,age))
                instinct.flight(world,this,battle,age,chase,24.5,70,8.5);
            worst=max(worst,probes);
            if(space(vx,0,vz)){x+=vx;z+=vz;}
            if(space(0,vy,0))y+=vy;
            else{touched=true;if(vy<0)y=floor(y);}
            peak=max(peak,y);
            check(abs(vy)<.25&&hypot(vx,vz)<=.281,kind.id+" flight speed");
        }
        void step(int n,boolean chase){for(int i=0;i<n;i++)step(chase);}
        void wall(int high){
            for(int i=-2;i<=2;i++)for(int h=0;h<high;h++)world.place(CENTER.plus(6,h,i),"stone",0);
        }
    }
    static void guide(){
        for(String id:new String[]{"northern_raven","sacred_owl","temple_ibis"}){
            Bird b=new Bird(id);
            Point goal=CENTER.offset(36,0);
            b.world.place(goal,"inscription",0);
            Archive.Site site=b.world.archive.register(goal.offset(0,9));
            site.set("slab",goal.toString());site.set("type","athena");site.flag("natural",true);
            check(goal.equals(Market.find(b.world,b)),"visible tablet");
            b.world.place(CENTER.plus(7,1,0),"stone",0);
            check(null==Market.find(b.world,b),"occluded tablet");
            b.world.place(CENTER.plus(7,1,0),"air",0);
            boolean owl=id.equals("sacred_owl");
            if(owl)for(int y=0;y<4;y++)b.world.place(goal.plus(-2,y,2),"stone",0);
            b.lead(goal);b.step(221,false);
            check(b.peak>70.5&&b.calls==1&&b.changes>=2&&b.instinct.motion()==0,id+" lead and wait "+b.x+" "+b.y+" "+b.z+" "+b.calls);
            check(abs(b.y-(owl?74:70))<=.08,id+" height "+b.y);
            check(hypot(b.x-goal.x-.5,b.z-goal.z-.5)<3,id+" end");
            b.instinct.recoil(b,b.x+1,b.z);
            double x=b.x;b.step(12,false);
            check(b.instinct.motion()!=0&&b.x<x-1,id+" flight from danger");
            Bird idle=new Bird(id);idle.step(500,false);
            check(idle.changes>=4&&idle.worst<=4,id+" short flights");
        }
    }
    static void pursuit(){
        for(String id:new String[]{"harpy","karasu_tengu","hitodama"}){
            Bird b=new Bird(id);
            b.wall(2);b.step(120,true);
            check(b.x>18&&b.peak>72&&b.worst<=4,id+" clear low obstacle "+b.x+" "+b.y+" "+b.z);
            Bird fence=new Bird(id);
            fence.wall(12);fence.step(200,true);
            check(fence.x>18&&fence.peak<73.1&&fence.worst<=4,id+" skirt tall fence "+fence.x+" "+fence.y+" "+fence.z);
            if(id.equals("hitodama")){
                check(b.y<72&&b.y>70&&abs(b.x-24.5)>4,id+" range and altitude");continue;
            }
            Cue c=new Cue(b.kind,id.equals("harpy")?2:1,1,0,b.x,b.y,b.z,1,0,9);
            c.floor=70;
            Motion path=new Motion();double previous=b.y;
            for(int n=0;n<Sequence.run(c.move);n++){
                check(path.project(c,n,previous)&&path.y<=previous&&path.y>=70,"dive");
                previous=path.y;
            }
            check(previous==70,"complete dive");
            b.battle.weaken(30);
            b.step(30,true);
            check(b.y<70.04&&b.instinct.motion()==0,"exposed on ground");
        }
    }
    static void dive(){
        for(String id:new String[]{"harpy","karasu_tengu"})for(double range:new double[]{.5,2,2.4,2.5,4,8.5,9}){
            int index=id.equals("harpy")?1:0;
            CombatChecks f=new CombatChecks(id,index,1);
            Battle b=f.b;
            b.start(f,index+1,1,range,0);
            b.cue().floor=-1;
            f.sync(b.cue());
            int n=0;
            while(b.busy()&&n++<64){
                b.tick(f,true,range,0);
                if(b.checking())f.affect(range,-1,0,1);
            }
            check(f.hits==1&&abs(range-f.x)>1.64&&f.y== -1,id+" landing "+range+" "+f.hits+" "+f.x);
            for(int t=0;t<30;t++){
                check(b.weakened()&&!b.busy()&&b.incoming(10,22,10)==12,"recovery "+t);
                b.tick(f,true,range,0);
            }
            check(!b.weakened(),"recovery duration");
        }
    }
    public static void main(String[] args){
        guide();pursuit();dive();
        Bird lure=new Bird("harpy");
        Instinct ai=lure.instinct;
        ai.patrol(lure.world,lure,false,1);
        Condition c=new Condition();
        c.lure=lure.world.now+80;c.decoyX=16;c.decoyY=71;c.decoyZ=8.5;
        check(ai.distract(lure.world,lure,lure.battle,1,c),"harpy takes the bait");
        for(int tick=2;tick<=24;tick++){
            lure.world.now++;
            ai.patrol(lure.world,lure,false,tick);
            lure.vx=0;
            check(ai.followLure(lure.world,lure,lure.battle,tick)&&lure.vx>0,"fly to decoy "+tick);
        }
        System.out.println("Flight PASS perching, guidance, take-off, landing, diving, hover, terrain and obstacle budgets");
    }
}
