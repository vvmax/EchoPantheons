package dev.echopantheons;

import dev.echopantheons.SandboxWorld.Guest;
import dev.echopantheons.Protection.Attack;
import static dev.echopantheons.SandboxWorld.check;

public final class DefenseChecks {
    static void block(){
        Guest p=new SandboxWorld().guest();
        p.hold("blank_shield");
        check(p.raise(),"ready");p.using=true;
        Attack straight=new Attack(p.x(),p.z()+5);
        check(p.exact()&&Protection.reduce(p,straight,10)==4&&p.wear[0]==2,"first block");
        check(Protection.reduce(p,straight,40)==28&&p.wear[0]==6,"hard cap");
        check(Protection.reduce(p,new Attack(p.x()+5,p.z()+1),10)==10&&p.wear[0]==6,"flank");
        p.tick(10);check(!p.exact()&&p.guarding(),"ordinary window");
        straight.magic=true;
        check(Protection.reduce(p,straight,10)==10&&p.wear[0]==6,"magic ignores block");
        check(p.chimes.size()==2&&p.chimes.get(0)==Chime.BLOCK,"only successful blocks");
        p.tick(50);check(!p.guarding()&&!p.using&&!p.raise(),"lower after 3s");
        p.hold("guardian_shield");p.tick(39);check(!p.raise(),"slot can't reset rest");
        p.tick(1);check(p.raise(),"new guard");p.using=true;
        p.tick(12);check(p.exact(),"extended guard");
        p.tick(1);check(!p.exact(),"extended ends");
        p.using=false;p.tick(1);check(!p.raise(),"short block also rests");
        Condition s=p.state();
        int[] bounced={0};straight.counter=n->bounced[0]+=(int)n;straight.missile=true;
        s.reflect=p.now()+40;s.mirror="moon_mirror";
        check(Protection.reduce(p,straight,11)==11&&s.reflect!=0,"strong projectile");
        check(Protection.reduce(p,straight,10)==0&&bounced[0]==10&&s.negated,"reflection");
        check(Protection.reduce(p,straight,8)==8&&bounced[0]==10,"one shot");
        s.reflect=p.now()+40;s.mirror="kappa_shield";
        check(Protection.reduce(p,straight,8)==2&&bounced[0]==10,"water absorb only");
        Attack fast=new Attack(p.x(),p.z()-1);
        int[] caught={0};
        fast.missile=true;fast.discard=()->caught[0]++;
        fast.trajectory(0,1);
        s.reflect=p.now()+40;s.mirror="kappa_shield";
        check(Protection.reduce(p,fast,6)==6&&caught[0]==0&&s.reflect>p.now(),"rear arrow");
        fast.trajectory(0,-1);
        check(Protection.reduce(p,fast,6)==0&&caught[0]==1&&s.reflect==0,"arrow passed centre");
        Attack fall=new Attack();fall.fall=true;
        p.armor[2]=2;p.data().set("amulet","feather_ward");
        check(Protection.reduce(p,fall,12)==6,"max stacked reduction");
    }
    private static class Blocker extends Guest {
        int bounced;
        Blocker(SandboxWorld world){super(world);world.players.add(this);}
        @Override public boolean damageBy(Battle.Fighter from,float amount,boolean magic){
            Attack hit=new Attack(from.x(),from.z()).from(from,((Duel)from).b);
            hit.magic|=magic;
            if(hit.missile)hit.counter=value->bounced++;
            life-=Protection.reduce(this,hit,amount);
            return true;
        }
    }
    private static void order(){
        for(int variant=0;variant<4;variant++){
            boolean back=(variant&1)!=0;
            SandboxWorld w=new SandboxWorld();
            Blocker p=new Blocker(w);Duel thor=new Duel("thor",w);
            thor.at(6,0);Cue c=thor.start(1,1);
            thor.at(3,6);
            thor.skip(c.wind+(back?c.duration-6:5));
            check(thor.hits==0&&c.hammer(thor.b.clock())==6,"hammer lane");
            thor.at(back?7:5,0);p.lx=back?1:-1;p.lz=0;
            p.hold("yata_shield");p.crouch=true;Powers.hand(p,null);
            Guest other=w.guest();other.position=SandboxWorld.CENTER.offset(back?5:7,0);
            for(int i=0;i<2;i++){
                Guest q=(variant>>1)==i?p:other;
                thor.b.consider(thor,q,q.id(),q.x(),q.y(),q.z(),q.lx,q.lz,true);
            }
            thor.b.resolveShots(thor);
            check(p.bounced==1&&thor.hits==1&&other.life==20,"join order "+variant);
        }
    }
    private static void intercept(){
        // Look only at the return leg. A second player in the same lane
        // cannot be hit by a projectile already caught by the first.
        for(int variant=0;variant<4;variant++){
            SandboxWorld w=new SandboxWorld();
            Blocker p=new Blocker(w);
            Duel thor=new Duel("thor",w);
            thor.at(6,0);
            Cue c=thor.start(1,1);
            thor.at(3,6);
            thor.skip(c.wind+c.duration/2);
            thor.at(6,0);
            p.lx=variant==0?-1:1;p.lz=0;
            if(variant<2){
                p.hold("blank_shield");p.using=true;check(p.raise(),"start guard");
            }else{
                p.hold(variant==2?"yata_shield":"kappa_shield");p.crouch=true;
                check(Powers.hand(p,null),"mirror");
            }
            int budget=25;
            while(thor.hits==0&&budget-->0)thor.next();
            check(thor.hits==1&&thor.pushedX<-.99&&thor.b.missile()==-1,"return toward Thor");
            double expected=variant==0?9:variant==1?3.6:variant==2?0:3;
            check(Math.abs(1000-p.life-expected)<.001,"guarded wrong side "+variant+" "+p.life);
            check(p.bounced==(variant==2?1:0),"only mirror sends damage back");
            Guest ally=w.guest();ally.position=p.position;
            thor.b.affect(thor,ally,ally.id(),p.x(),p.y(),p.z(),-1,0,true);
            check(thor.hits==(variant<2?2:1),"intercepted hammer crossed the group");
            if(variant>=2){
                Battle after=new Battle(c.kind);after.load(thor.b.save(),0,0);
                check(!after.busy(),"caught hammer revived after reload");
                thor.next();check(!thor.b.busy()&&thor.b.quiet(),"normal recovery");
            }
        }
        Duel shortFlight=new Duel("thor");
        shortFlight.at(3,0);
        shortFlight.world.place(SandboxWorld.CENTER.plus(4,1,0),"stone",0);
        Cue clipped=shortFlight.start(1,1);
        check(clipped.duration<12,"short flight fixture");shortFlight.finish();
        check(shortFlight.hits==1,"double tap at clipped reversal");
        // When the first shard has already hit a wall, zone 0 is the middle
        // shard. Reflecting it must not suppress the third one.
        SandboxWorld w=new SandboxWorld();
        Blocker p=new Blocker(w);Duel smith=new Duel("cyclops_smith",w);
        smith.at(6,0);p.lx=-1;p.lz=0;
        Cue c=smith.start(2,1);c.u[0]=1;
        p.hold("moon_mirror");p.equip();
        smith.skip(c.wind);Powers.charm(p);smith.skip(7);
        check(p.bounced==1&&p.life==1000&&c.u[0]==1&&c.u[1]==0&&c.u[2]>10,"wrong shard");
        Cue copy=Cue.decode(c.kind,c.encode());
        check(copy!=null&&copy.u[1]==0,"lost deflection on wire");
        Smith[] mesh=Smith.scatter(copy,7,copy.kind.height);
        check(mesh[0]==null&&mesh[1]==null&&mesh[2]!=null,"shard still visible");
        check(smith.sample(copy,7,6.8,0)==Zones.VOID
            &&smith.sample(copy,7,6.8*Math.cos(.36),6.8*Math.sin(.36))==Zones.HAZARD,"sibling shard");
    }
    static void control(){
        Guest p=new SandboxWorld().guest();
        Condition s=p.state();
        check(s.root(p,120)&&s.root==p.now()+24,"root cap");
        p.tick(1);check(p.delta==-1&&s.cut(p)&&s.cut(p)&&s.knots==1,"one swing");
        p.tick(4);check(s.cut(p)&&s.knots==0,"cut free");
        p.tick(1);check(p.delta==0&&!s.root(p,10),"immunity");
        for(int i=0;i<118;i++){p.tick(1);s.gaze(p);}
        check(s.gaze==0,"shared immunity");
        p.tick(1);
        for(int i=0;i<30;i++){check(!s.gaze(p),"not stone yet");p.tick(1);}
        check(s.gaze==90,"sustained gaze");p.tick(10);check(s.gaze==70,"eyes away");
        for(int i=0;i<9;i++){s.gaze(p);p.tick(1);}
        check(s.gaze(p)&&s.stone==p.now()+40&&s.gaze==0,"stone threshold");
        check(!s.root(p,24),"no overlap");
        p.tick(160);p.armor[4]=2;p.hold("aegis_shield");p.raise();p.using=true;
        for(int i=0;i<40;i++){s.gaze(p);p.tick(1);}
        check(Math.abs(s.gaze-51)<.01,"aegis and armor");
        p.using=false;
        s.reflect=p.now()+16;s.mirror="aegis_shield";s.gaze(p);
        check(Math.abs(s.gaze-53.55)<.01,"lowered aegis reduced gaze");
        p.armor[0]=2;p.data().set("amulet","burial_ward");s.frost(p,120);
        check(s.ice==p.now()+20,"max duration reduction");
        check(p.chimes.contains(Chime.ROOT)&&p.chimes.contains(Chime.KNOT)&&p.chimes.contains(Chime.ICE),"control feedback");
        p.data().disconnect();
        check(p.state().held<0&&p.state().ice==0,"no leftover controls");
        p.tick(1);check(p.delta==0,"speed reset");
    }
    static void death(){
        Guest p=new SandboxWorld().guest();
        p.hold("fate_amulet");p.equip();
        check(!Protection.save(p,true),"no admin rescue");
        check(Protection.save(p,false)&&p.hp()==4&&p.data().number("wear")==4,"rescued");
        check(Protection.reduce(p,new Attack(),16)==0,"brief grace");
        p.tick(6001);check(!Protection.save(p,false),"spent even after cooldown");
        p.give("string",4,"");p.give("gold_nugget",1,"");
        Protection.recharge(p);check(Protection.save(p,false)&&p.count("string")==0,"payment");
        p=new SandboxWorld().guest();
        p.hold("funerary_amulet");p.equip();p.xp=12345;
        p.keep=true;Protection.died(p);
        check(p.data().number("saved.xp")==0&&p.xp==12345&&!p.data().charm().isEmpty(),"keep inventory");
        p.keep=false;Protection.died(p);
        check(p.data().charm().isEmpty()&&p.xp==6173&&p.data().number("saved.xp")==6172,"exact split");
        p.xp=0;
        check(Protection.claim(p)&&!Protection.claim(p)&&p.xp==6172,"claim only once");
        for(boolean modern:new boolean[]{false,true}){
            int sum=0;
            for(int level=0;level<300;level++){
                int next=modern?(level>=30?112+(level-30)*9:level>=15?37+(level-15)*5:7+level*2):
                    (level>=30?62+(level-30)*7:level>=15?17+(level-15)*3:17);
                check(Hero.points(level,3f/next,next,modern)==sum+3,"native XP curve "+level);
                sum+=next;
            }
        }
    }
    static void boundaries(){
        // On this edge the negative X step finishes *before* the positive Z step.
        // At the endpoint the ray enters (1,70,2), never (0,70,2).
        SandboxWorld w=new SandboxWorld();
        w.set(0,70,2,"unloaded",0);
        check(Sight.clear(w,2,70.5,1,1,70.5,2,false),"read past mixed-sign edge");
        w.set(1,70,2,"stone",0);
        check(!Sight.clear(w,2,70.5,1,1,70.5,2,false),"missed last cell on mixed-sign edge");
        w.set(15,71,0,"glass",0);
        check(!Sight.clear(w,-49.6,71.25,.25,15,71.25,.25,false),"reconstructed endpoint rounded down");
        check(Sight.clear(w,-49.6,71.25,.25,15,71.25,.25,true),"endpoint gaze");
        check(!Sight.clear(w,Double.NaN,71,.5,2,71,.5,false),"invalid origin");
        check(!Sight.clear(w,0,71,.5,128.01,71,.5,false),"range cap");
        // Positive and negative grid faces, rays starting on corners, axis-aligned
        // and diagonal rays. Every distinct destination must be checked last.
        class Count extends SandboxWorld {
            Point wanted,last;
            int visited;
            boolean stop;
            @Override public boolean blocksRay(int x,int y,int z,boolean gaze){
                Point q=new Point(x,y,z);
                check(!q.equals(last)&&!wanted.equals(last),"duplicate step or past destination");
                visited++;last=q;
                return stop&&q.equals(wanted);
            }
        }
        Count test=new Count();
        for(int x=-4;x<=4;x++)for(int y=-4;y<=4;y++)for(int z=-4;z<=4;z++){
            if(x==0&&y==0&&z==0)continue;
            test.wanted=new Point(x,y,z);
            for(double offset:new double[]{0,.25,.5})for(int flag=0;flag<2;flag++){
                test.last=null;test.visited=0;test.stop=flag==1;
                boolean open=Sight.clear(test,offset,offset,offset,x,y,z,false);
                check(open!=test.stop&&test.wanted.equals(test.last),"missed "+test.wanted);
                check(test.visited<=Math.abs(x)+Math.abs(y)+Math.abs(z),"distance budget");
            }
        }
    }
    static void sight(){
        SandboxWorld w=new SandboxWorld();
        w.set(-3,71,-3,"glass",0);
        check(!Sight.clear(w,.5,71,.5,-6,71,-6,false),"glass stops arrows");
        check(Sight.clear(w,.5,71,.5,-6,71,-6,true),"glass admits gaze");
        w.set(-3,71,-3,"stone",0);
        check(!Sight.clear(w,.5,71,.5,-6,71,-6,true),"stone stops gaze");
        w.set(0,72,0,"unloaded",0);
        check(!Sight.clear(w,0,71,0,0,73,0,true),"vertical ray into unloaded");
        Guest p=w.guest();w.roof=true;Point top=p.pos().plus(0,3,0);
        w.place(top,"oak_leaves",0);check(!Sight.shelter(p),"leaves unreliable");
        w.place(top.plus(0,36,0),"ice",0);
        w.place(top.plus(0,17,0),"stained_glass",0);
        check(!Sight.shelter(p),"transparent canopy");
        w.place(top.plus(0,11,0),"stone",0);check(Sight.shelter(p),"stone among leaves");
        w.place(top.plus(0,11,0),"air",0);check(!Sight.shelter(p),"stale cover after removal");
        w.place(top,"stone",0);check(Sight.shelter(p),"shelter");
        p.state().heat=p.now()+81;p.state().lastHeat=p.now();p.tick(20);
        check(p.state().heat==0&&p.hp()==20,"cool off");
    }
    public static void main(String[] args){
        block();control();death();sight();boundaries();intercept();order();
        System.out.println("Guard, control immunity, line of sight, fate and XP verified");
    }
}
