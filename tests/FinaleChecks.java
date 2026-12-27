package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import static dev.echopantheons.InterworldChecks.*;
import static dev.echopantheons.Observatory.*;
import static dev.echopantheons.SandboxWorld.*;

public final class FinaleChecks {
    static final class Trial extends Duel implements Life.Body {
        final Life life=new Life();
        final Plane root;
        final Point center=origin(0);
        float hp=1000,max=1000;
        Trial(Plane root,String token){
            super("nameless",root.far);this.root=root;life.token=token;
            x=center.x+.5;y=center.y;z=center.z-2.5;
            p.position=center.offset(0,2);
            for(int i=0;i<101;i++)tick();
            check(fight!=null&&!fight.preparing(),"warmup");
        }
        public void recall(Point origin){throw new AssertionError("outside");}
        public float getHealth(){return hp;}
        public float getMaxHealth(){return max;}
        public void baseHealth(double h){max=(float)h;}
        public void setHealth(float h){hp=h;}
        public double healthRatio(){return hp/max;}
        void hit(float damage,float extra){
            float n=life.impact(world,this,b,p,damage);
            if(n<=0)return;
            n=life.melee(n,n+extra);
            hp=Finale.clamp(fight,hp-n,max);
            life.applied(this);
        }
        int tick(){
            root.tick(1);
            Encounter.State state=life.tick(world,b.kind,this);
            fight=life.fight;
            p.state().tick(p);
            if(state!=Encounter.State.READY)return 0;
            return b.finale.pulse(b,this);
        }
        void hold(int index,int ticks){
            Point post=pillar(center,index);
            for(int i=0;i<=ticks;i++){
                if(i%4==0)check(Journal.block(p,post.plus(0,i%8==0?1:0,0)),"pylon in reach");
                tick();
            }
        }
        void reload(){
            String data=b.save();
            root.reload();
            b.load(data,0,0);
            life.fight=null;
        }
    }
    static Trial create(){
        Plane root=setup();Guest p=root.guest();Site s=InterworldChecks.start(root,p);
        root.waitForRoom(0);Passages.enter(p,s);p.position=origin(0).offset(0,2);
        Journal.block(p,origin(0));return new Trial(root,s.get("active"));
    }
    static void signs(){
        Trial f=create();Point c=f.center;
        Guest p=f.p;
        Point arm=pillar(c,4);p.position=arm.offset(-2,0);
        f.hold(4,32);check(!f.fight.record.has("signs"),"no precharge");
        f.hit(12,3);
        check(f.hp==990,"melee bonus must be scaled to server HP");
        f.hit(585,0); // 360 to reach .75, 225 reduced to 45
        check(Math.abs(f.hp-720)<.001,"resistance floor "+f.hp);
        f.tick();
        for(int i=0;i<5;i++){
            Point q=pillar(c,i);
            check(f.world.mode(q)==0&&f.world.mode(q.plus(0,1,0))==8,"dark "+i);
        }
        f.hit(100,30000);check(f.hp==450,"late damage modifier bypassed shield");
        f.hit(2000,0);check(f.hp==450,"45 percent");
        Point wall=arm.plus(-1,1,0);f.world.place(wall,"stone",0);
        f.hold(4,32);check(f.b.seals==0,"no interacting through a wall");
        f.world.place(wall,"air",0);
        f.hold(4,20);p.position=arm.offset(-2,1);f.tick();p.position=arm.offset(-2,0);
        f.hold(4,20);check(f.b.seals==0,"movement resets interaction");
        f.fight.record.set("parasite.4",f.world.now+60);
        f.hold(4,32);check(f.b.seals==0,"attached parasite");
        p.position=pillar(c,1).offset(2,0);
        f.hold(1,28);check(f.b.seals==0,"at least 30 ticks");
        f.hold(1,4);check(f.b.seals==2,"second sign despite parasite");
        f.reload();f.tick();
        check(f.b.seals==2&&f.world.mode(pillar(c,1).plus(0,1,0))==10,"persistent rune");
        for(int i:new int[]{4,0,3,2}){
            p.position=pillar(c,i).offset(2,0);
            f.hold(i,16);p.life--;f.hold(i,16);
            check((f.b.seals&1<<i)!=0,"no reset on damage "+i);
        }
        check(f.b.seals==31&&f.b.weakened(),"expose");
        f.hit(150,0);check(Math.abs(f.hp-330)<.001,"20 percent vulnerability");
        f.hit(6000,0);
        check(f.hp>0&&f.fight.record.number("fading")==100,"no premature death");
        f.hit(99999,0);
        check(f.fight.record.number("fading")==100,"no repeated death");
        for(int t=0;t<100;t++){
            if(t==40)f.reload();
            check(f.tick()==(t==99?1:-1),"five seconds "+t);
            check(!f.b.busy()&&p.count("heart_of_legends")==0,"no attack or early payout");
        }
        f.life.finish(f.world,f,p);f.life.finish(f.world,f,p);
        check(f.life.exp(f.b.kind)==500&&p.count("star_shard")==4&&p.count("heart_of_legends")==1
            &&p.count("blank_crown")==1&&p.data().has("heavens"),"reward receipt");
    }
    public static void main(String[] args){
        signs();
        System.out.println("Finale PASS 5 held interactions, damage floor, native bonus, dissolution and XP");
    }
}
