package dev.echopantheons;

import static dev.echopantheons.Footwork.Step.*;
import static dev.echopantheons.SandboxWorld.*;

public final class FootworkChecks {
    static final class Runner implements Instinct.Local {
        final Life body=new Life();
        final Instinct instinct=new Instinct();
        final Roster.Kind kind;
        final Footwork ai=instinct.feet;
        final SandboxWorld world=new SandboxWorld();
        int commands,stops;
        double toX,toY,toZ;
        Runner(String id){kind=Roster.ALL.get(id);}
        public void motionChanged(){throw new AssertionError();}
        public void glide(double u,double v,double w){throw new AssertionError();}
        public void halt(){stops++;}
        public boolean space(double x,double y,double z){return true;}
        public void call(String sound){}
        public void walk(double a,double h,double b,double speed){toX=a;toY=h;toZ=b;commands++;}
        public void face(double a,double b){}
        public double x(){return 8.5;}
        public double y(){return 70;}
        public double z(){return 8.5;}
        public int identity(){return 102;}
        public Life life(){return body;}
        public Roster.Kind species(){return kind;}
        public boolean near(Pilgrim p){return true;}
        public void present(Pilgrim p){}
        public void lead(Point dest){}
        Footwork.Step step(int tick,double dx,boolean sees){
            return ai.approach(world,this,x()+dx,y(),z(),sees,tick);
        }
    }
    static void idleGoals(){
        Runner a=new Runner("draugr_warrior");
        Instinct ai=a.instinct;
        Battle b=new Battle(a.kind);
        check(ai.stroll(a,b,false,0)&&ai.freeLook(a,b,false,0),"free patrol");
        check(!ai.stroll(a,b,true,0)&&!ai.freeLook(a,b,false,3),"target or forced pause");
        ai.spotted(12,70,8,1);
        check(!ai.stroll(a,b,false,0)&&!ai.freeLook(a,b,false,0),"keep tracking last position");
        ai.forget();
        a.body.master="one";
        check(!ai.stroll(a,b,false,0)&&!ai.freeLook(a,b,false,0),"helper cannot turn to a spectator");
        a.body.master="";a.body.token="two";
        check(!ai.stroll(a,b,false,0)&&!ai.freeLook(a,b,false,0),"no random routes during a ritual");
        a.body.token="";
        ai.lead(CENTER);
        check(!ai.stroll(a,b,false,0),"do not replace guide path");
        ai.patrol(a.world,a,false,1);
        for(int i=1;i<=160;i++){
            check(!ai.stroll(a,b,false,0),"stop on arrival "+i);
            ai.patrol(a.world,a,false,i+1);
        }
        check(ai.stroll(a,b,false,0),"resume after guide");
        Runner keeper=new Runner("dvergr_smith");
        keeper.body.home=CENTER;
        Battle idle=new Battle(keeper.kind);
        check(!keeper.instinct.stroll(keeper,idle,false,0)&&keeper.instinct.freeLook(keeper,idle,false,0),
            "smith watches visitors without pathfinding away from the stall");
        keeper.instinct.trade(keeper,keeper.world.guest());
        check(!keeper.instinct.freeLook(keeper,idle,false,0),"face customer");
    }
    static void distraction(){
        Runner a=new Runner("draugr_warrior");
        Instinct ai=a.instinct;
        Battle b=new Battle(a.kind);
        SandboxWorld w=a.world;
        Guest p=w.guest();
        Condition c=p.state();
        c.lure=w.now+80;c.decoyX=16.5;c.decoyY=70;c.decoyZ=9;
        ai.spotted(9,70,7,5);
        check(ai.distract(w,a,b,6,c)&&!ai.seek(w,a,7),"swap live target for lure");
        p.position=CENTER.offset(-6,1);
        c.decoyX=p.x();
        for(int i=1;i<80;i++){
            w.now++;
            check(ai.followLure(w,a,b,6+i)&&!ai.stroll(a,b,false,0),"lure "+i);
            check(a.toX==16.5&&a.toZ==9,"fixed image");
        }
        check(a.commands==4,"limited path requests on land");
        w.now++;
        check(!ai.followLure(w,a,b,86)&&ai.stroll(a,b,false,0)&&a.stops==1,"expire exactly at 4s");
        c.cloak=w.now+100;
        check(ai.distract(w,a,b,87,c)&&a.commands==4&&a.stops==2,"Hades breaks pursuit without a decoy");
        p.attack();
        check(!ai.distract(w,a,b,88,c),"attacking ends concealment");
        c.lure=w.now+80;
        a.body.master="leader";
        check(!ai.distract(w,a,b,89,c),"summon cannot be lured");
        Runner god=new Runner("thor");
        check(!god.instinct.distract(w,god,new Battle(god.kind),89,c),"boss sees through illusion");
        a.body.master="";
        c.decoyX=125;
        check(!ai.distract(w,a,b,90,c)&&a.commands==4,"distant decoy cannot load terrain");
        c.decoyX=15;
        BuildingChecks.TestLand land=new BuildingChecks.TestLand();land.unloaded=true;
        check(!ai.distract(land,a,b,91,c)&&a.commands==4,"unloaded decoy");
        Runner vampire=new Runner("upyr");
        Instinct u=vampire.instinct;
        Battle bite=new Battle(vampire.kind);
        w.clock=4000;
        check(u.patrol(w,vampire,false,1)&&!u.stroll(vampire,bite,false,0)&&vampire.commands==1,"seek cover at dawn");
        w.roof=true;
        check(!u.patrol(w,vampire,false,2)&&u.stroll(vampire,bite,false,0),"regain initiative in shade");
    }
    static void routes(){
        Runner a=new Runner("draugr_warrior");
        int paths=0;
        for(int t=0;t<400;t++)if(a.step(t,8,false)==APPROACH){a.ai.route(false,t);paths++;}
        check(paths==8,"unreachable budget "+paths);
        a.ai.reset();
        paths=0;
        for(int t=0;t<240;t++)if(a.step(t,t%2==0?6:9,true)==APPROACH){a.ai.route(true,t);paths++;}
        check(paths>=22&&paths<=24,"moving target path budget "+paths);
        check(a.step(250,1.5,true)==HOLD,"step into range");
        check(a.step(251,2.4,true)==APPROACH,"close the last gap");
    }
    static void distance(){
        for(String id:new String[]{"draugr_archer","spartoi_archer","kikimora","yuki_onna","nav_shadow","sand_wraith"}){
            Runner a=new Runner(id);
            check(a.step(0,5,true)==HOLD,"ranged hold");
            check(a.step(1,5,false)==APPROACH,"seek sight");
            check(a.step(2,2,true)==RETREAT&&a.commands==1&&a.toX<6,"back away from player");
            for(int t=3;t<16;t++)check(a.step(t,2,true)==RETREAT&&a.commands==1,id+" hold off drawing");
            check(a.step(24,2,true)==HOLD,"shoot if cornered");
            int distance=id.equals("kikimora")?5:4;
            int x=CENTER.x-distance;
            for(int z=2;z<15;z++)for(int i=1;i<8;i++){
                for(int y=65;y<=69;y++)a.world.set(i,y,z,"air",0);
            }
            a.world.set(x,69,8,"farmland",0);
            check(a.step(120,2,true)==HOLD&&a.commands==1,"avoid crops and void");
        }
        Runner spirit=new Runner("forest_lesser");
        spirit.world.set(6,70,7,"oak_log",0);
        spirit.instinct.recoil(spirit,12,8.5);
        check(spirit.instinct.patrol(spirit.world,spirit,false,1)&&spirit.instinct.territorial(),"retreat after hit");
        check(spirit.toX==5.5&&spirit.toZ==6.5,"stump "+spirit.toX+" "+spirit.toZ);
        for(int i=2;i<=24;i++)spirit.instinct.patrol(spirit.world,spirit,false,i);
        check(!spirit.instinct.patrol(spirit.world,spirit,false,25)&&spirit.instinct.territorial(),"retaliate");
    }
    static void perception(){
        for(Roster.Kind k:Roster.ALL.values()){
            Runner r=new Runner(k.id);
            SandboxWorld w=r.world;
            Guest p=w.guest();p.position=CENTER.offset(6,0);
            Instinct ai=r.instinct;
            check(!ai.seek(w,r,0),k.id+" unknown destination");
            check(ai.sees(w,r,p.x(),p.eye(),p.z()),k.id+" unobstructed view");
            ai.spotted(p.x(),p.y(),p.z(),11);
            double x=p.x();
            for(String material:new String[]{"glass","stone","unloaded"}){
                for(int y=0;y<6;y++)w.place(CENTER.plus(3,y,0),material,0);
                boolean gaze=k.id.equals("medusa")||k.id.equals("athena");
                check(ai.sees(w,r,p.x(),p.eye(),p.z())==(gaze&&material.equals("glass")),k.id+" "+material);
            }
            p.position=CENTER.offset(9,0);
            check(!ai.sees(w,r,p.x(),p.eye(),p.z())&&ai.seek(w,r,70),k.id+" no trail");
            check(ai.goalX()==x&&ai.goalX()!=p.x()&&ai.goalY()==p.y()&&ai.goalZ()==p.z(),
                k.id+" tracked a player through a wall");
            check(!ai.seek(w,r,71)&&!ai.seek(w,r,72)&&r.stops==1,k.id+" expired pursuit");
            ai.spotted(r.x(),r.y(),r.z(),100);
            check(!ai.seek(w,r,101)&&r.stops==2,k.id+" reached last position");
            BuildingChecks.TestLand land=new BuildingChecks.TestLand();land.unloaded=true;
            ai.spotted(x,r.y(),r.z(),120);
            check(!ai.seek(land,r,121)&&r.stops==3,k.id+" pursuit loaded a chunk");
        }
    }
    static void cover(){
        for(String id:new String[]{"draugr_archer","spartoi_archer"}){
            Duel d=new Duel(id){
                public double alliedCover(Cue c){return world.now>=820?2:14;}
            };
            d.at(8,0);
            Cue c=d.start(1,1);
            check(c.limit>=8,"initial firing lane");
            d.finish();
            check(c.limit==2&&d.hits==0,"ally stepped into lane "+id);
        }
    }
    static void suddenWall(){
        int seen=0;
        for(Roster.Kind k:Roster.ALL.values())for(int i=0;i<k.moves.length;i++){
            if(!k.moves[i].shape.equals("bolt"))continue;
            for(int step:new int[]{-1,0,2}){
                Duel f=new Duel(k.id);
                f.at(7,0);
                if(step==-1)wall(f,"stone");
                Cue c=f.start(i+1,1);
                f.skip(c.wind-1);
                if(step==-1)wall(f,"air");
                else{
                    if(step>0)f.skip(step+1);
                    wall(f,"stone");
                }
                f.finish();
                check(f.hits==0&&c.limit<5.5&&c.limit>5.4,k.id+" wall step "+step+" range "+c.limit);
            }
            seen++;
        }
        check(seen==9,"not all projectiles were tried");
    }
    static void wall(Duel f,String material){
        for(int j=0;j<3;j++)f.world.place(CENTER.plus(6,j,0),material,0);
    }
    static void lanes(){
        int moves=0,cases=0;
        for(Content.Rite rite:Content.RITES.values())for(int i=0;i<rite.kind.moves.length;i++){
            Roster.Move move=rite.kind.moves[i];
            if(!move.shape.equals("lunge")&&!move.shape.equals("dash")&&!move.shape.equals("charge"))continue;
            String id=rite.kind.id;
            Duel d=EgyptChecks.ritual(id);
            int radius=d.fight.radius();
            moves++;
            for(int stage=1;stage<=2;stage++){
                for(int start:new int[]{0,radius-3,radius-1,-radius+1})for(int dz:new int[]{0,3,-3}){
                    d.x=CENTER.x+.5+start;d.z=CENTER.z+.5;d.y=CENTER.y+1;
                    d.at(start+2,dz);
                    Cue c=d.start(i+1,stage);
                    double initial=d.x;
                    Cue received=Cue.decode(rite.kind,c.encode());
                    check(received!=null&&received.limit==c.limit&&received.duration==c.duration,id+" lane sync");
                    check(c.duration>=1&&c.limit>=0&&c.limit<=move.reach+(move.shape.equals("charge")?2:0),id+" length");
                    if(start==radius-3&&dz==0)check(c.limit<=3+Motion.jaws(c),id+" long warning");
                    if(id.equals("odin")&&start==-radius+1&&dz==0)
                        check(c.limit==26&&c.duration==31,"full Sleipnir passage");
                    if(id.equals("loki")&&stage==2)check(c.duration==c.wolfTicks()+20&&c.has(Cue.ARC),"wolf to kite");
                    Motion projected=new Motion();
                    for(int t=0;t<received.duration;t++){
                        check(projected.project(received,t,d.y)&&d.fight.inside(projected.x,projected.y,projected.z),
                            id+" past leash at "+t+" of "+received.duration+" from "+start);
                    }
                    if(id.equals("loki")&&stage==2)
                        check(Math.abs(projected.x-initial)+Math.abs(projected.z-d.z)<1.e-4,"return arc");
                    d.b.cancel(d);cases++;
                }
            }
        }
        check(moves>=10&&cases==moves*24,"rush coverage");
        Duel d=EgyptChecks.ritual("sobek");
        int radius=d.fight.radius();
        d.x+=radius-3;d.at(radius-1,0);
        Cue c=d.start(1,2);
        check(c.limit<5,"short bank");
        d.at(radius-10,0);d.skip(c.wind-14);
        check(c.limit==12&&Math.cos(c.turn)<-.999,"retarget inward");
        d.at(radius-1,0);
        d.b.load(d.b.save(),0,0);c=d.b.cue();
        d.skip(21);
        check(c.limit==12&&Math.cos(c.turn)<-.999,"lost locked lane");
        System.out.println("Arena lanes "+moves+" rushes, "+cases+" trajectories");
    }
    static void rim(){
        java.util.Random random=new java.util.Random(80143);
        int moves=0,cases=0,clipped=0,mirrored=0,flattened=0;
        for(Content.Rite rite:Content.RITES.values())for(int i=0;i<rite.kind.moves.length;i++){
            String id=rite.kind.id,shape=rite.kind.moves[i].shape;
            boolean jump=shape.equals("leap"),step=shape.equals("combo")&&id.equals("tyr");
            if(!jump&&!step&&!shape.equals("veil"))continue;
            Duel d=EgyptChecks.ritual(id);
            int radius=d.fight.radius();moves++;
            Motion body=new Motion();
            for(int j=0;j<600;j++){
                double angle=random.nextDouble()*2*Math.PI;
                double h=j==0?1:random.nextDouble()*3;
                double reach=Math.sqrt(radius*radius-h*h);
                double start=j==0?0:reach-(j%3==0?.00001:4*random.nextDouble());
                d.x=CENTER.x+.5+start*Math.cos(angle);d.z=CENTER.z+.5+start*Math.sin(angle);d.y=CENTER.y+h;
                double direction=angle+(j%4==0?Math.PI/2:2*Math.PI*random.nextDouble());
                double range=j==0?5:14*random.nextDouble();
                d.b.start(d,i+1,2,d.x+range*Math.cos(direction),d.z+range*Math.sin(direction));
                Cue c=d.b.cue(),copy=Cue.decode(rite.kind,c.encode());
                int until=jump?12:step?24:40;
                if(j%8==0){
                    d.b.load(d.b.save(),0,0);
                    check(d.b.busy()&&d.b.cue().encode().equals(copy.encode()),"changed warning "+id);
                }
                check(d.fight.inside(c.x,c.y,c.z),"outside test");
                for(int t=0;t<=until*4;t++){
                    if(!body.project(copy,t*.25,d.y)){check(step,"missing body");continue;}
                    check(d.fight.inside(body.x,body.y,body.z),id+" crossed the rim");
                }
                if(jump){
                    check(Math.abs(body.x-c.wx(c.landing(),0))+Math.abs(body.z-c.wz(c.landing(),0))<.00001,"jump drift");
                    double edge=c.landing()+c.move.reach;
                    check(d.sample(c,11,c.landing(),0)!=Zones.HAZARD&&d.sample(c,12,edge-.005,0)==Zones.HAZARD
                        &&d.sample(c,12,edge+.005,0)!=Zones.HAZARD,"leap hit outside mark");
                    if(c.landing()+.001<range)clipped++;
                    if(c.lift()<1.89)flattened++;
                    if(j==0)check(c.lift()==Cue.APEX&&c.landing()==c.range,"shortened normal leap");
                }else{
                    double v=copy.v[step?0:1];
                    if(v*((c.variant&1)==0?1:-1)<0)mirrored++;
                    if(step)check(d.sample(c,28,.8,v)==Zones.HAZARD,"third stroke displaced");
                    if(j==0)check(Math.abs(Math.abs(v)-(step?1.65:3.2))<.0001,"shortened normal step");
                }
                d.b.cancel(d);cases++;
            }
        }
        check(moves==5&&mirrored>0&&clipped>0&&flattened>0,"rim coverage");
        System.out.println("Arena rim "+cases+" trajectories, "+mirrored+" reversals, "+clipped+" nearer landings, "+flattened+" lower arcs");
    }
    static void drain(){
        Duel f=new Duel("upyr");
        f.health=.25;Cue c=f.start(1,1);f.health=.25;
        check(c.duration+c.wind+c.move.recovery>=60,"leap cycle");
        String tell=c.encode();
        Impacts.strike(f,f.p,c,1,0,4);
        double after=f.health;
        check(after>.25,"successful bite");
        Guest second=f.world.guest();
        check(tell.equals(c.encode()),"server-only feeding state in the warning");
        Battle restored=new Battle(c.kind);
        restored.load(f.b.save(),0,0);
        Impacts.strike(f,second,restored.cue(),1,0,4);
        check(second.life<20&&f.health==after,"at most one heal across two targets and save");
    }
    public static void main(String[] args){
        idleGoals();distraction();routes();distance();perception();cover();suddenWall();lanes();rim();drain();
        System.out.println("Footwork PASS route budgets, backsteps, line of sight, allied cover and group bites");
    }
}
