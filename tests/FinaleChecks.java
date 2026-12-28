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
        public float nativeHealth(){return hp;}
        public float nativeLimit(){return max;}
        public void baseHealth(double h){max=(float)h;}
        public void applyHealth(float h){hp=h;}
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
    static void sequence(){
        Duel f=new Duel("nameless");
        f.at(11,0);
        int last=0;
        for(int i=1;i<=13;i++){
            int n=600;
            while(!f.b.busy()&&n-->0)f.next();
            Cue c=f.b.cue();
            check(c!=null&&c.action<=5&&c.action!=last&&(i>5||c.action==i),"order "+i);
            check(c.wind==c.move.wind+10,"half second crown prelude");
            check(f.sample(c,-c.wind,3,0)==Zones.VOID,"early tell is harmless");
            last=c.action;
            f.finish();
            // The interval is separate from the move's own recovery. Stay
            // outside melee range so a normal swing cannot extend it.
            f.at(11,0);
            f.skip(c.move.recovery+36);
            check(!f.b.busy()&&!f.b.quiet(),"full neutral pause in phase I");
            if(i<13){f.next();check(f.b.busy(),"neutral pause ran long");}
        }
        f.health=.45f;f.at(2,0);
        f.next();check(f.b.transitioning()&&f.b.phase()==2&&f.b.sealed(),"shield trigger");
        f.finish();
        long first=-1;
        for(int i=0;i<4;i++){
            while(!f.b.busy()&&f.world.now<9000)f.next();
            check(f.b.busy()&&f.b.cue().action<=5,"only single schools during erasure");
            if(first>=0)check(f.world.now-first==400,"20 second cycle");
            first=f.world.now;f.finish();
            f.b.load(f.b.save(),0,0);
        }
        f.b.seals=31;
        f.next();check(f.b.transitioning()&&f.b.phase()==3,"release at 45%");f.finish();
        for(int i=0;i<6;i++){
            int n=200;
            while(!f.b.busy()&&n-->0)f.next();
            check(f.b.busy()&&f.b.cue().action==6+i%3,"authored pair "+i);
            f.finish();
            f.skip(59);check(!f.b.busy()&&f.b.quiet(),"full 3 seconds after pair");
        }
        f.health=.15f;f.next();check(f.b.transitioning()&&f.b.phase()==4,"final threshold");
        f.finish();
        for(int n=1;n<=4;n++){
            int limit=120;
            while(!f.b.busy()&&limit-->0)f.next();
            check(f.b.busy()&&f.b.cue().action<=5,"final solo "+n);
            f.finish();
            check(f.b.weakened()==(n%2==0),"pair window");
            f.b.load(f.b.save(),0,0);
            if(n%2==0){
                f.skip(59);
                check(f.b.quiet()&&f.b.weakened()&&f.b.incoming(10,100,4)==5,"+25% during window");
                f.next();
                check(!f.b.weakened()&&f.b.incoming(10,100,4)==4,"no hard immunity");
            }
        }
    }
    static void geometry(){
        Duel f=new Duel("nameless");f.at(4,0);f.clear=false;
        Cue c=f.start(1,1);
        check(f.sample(c,0,23.99,.599)==Zones.IMPACT&&f.sample(c,0,24.1,0)==Zones.VOID
            &&f.sample(c,0,7,.61)==Zones.VOID,"lance footprint");
        f.skip(c.wind-1);check(f.hits==0,"telegraph");
        f.finish();check(f.hits==1&&f.last==9,"piercing");
        f=new Duel("nameless");c=f.start(2,1);
        check(c.marks==2&&f.sample(c,0,3,-2.36)==Zones.HAZARD&&f.sample(c,0,3,0)==Zones.VOID,"root lanes");
        c.breakAt(0);
        check(f.sample(c,0,3,-2.36)==Zones.VOID&&f.sample(c,0,3,2.1)==Zones.HAZARD,"cut one knot");
        f=new Duel("nameless");f.at(0,-5);
        c=f.start(3,1);check(c.marks==4&&c.special==0,"pylon geometry");
        f.at(-16,0);f.skip(c.wind);
        touch(f,c,(c.u[0]+c.u[1])*.5,(c.v[0]+c.v[1])*.5);
        check(f.hits==1&&f.last==8,"glass");
        f.skip(15);touch(f,c,(c.u[2]+c.u[3])*.5,(c.v[2]+c.v[3])*.5);
        check(f.hits==1,"gap before next hit");
        f.next();touch(f,c,(c.u[2]+c.u[3])*.5,(c.v[2]+c.v[3])*.5);check(f.hits==2,"second crossing");
        f=new Duel("nameless");f.at(0,-5);c=f.start(4,1);
        check(f.sample(c,27,6,0)==Zones.HAZARD&&f.sample(c,27,8*Math.cos(.31),-8*Math.sin(.31))==Zones.SAFE,"shade");
        f.finish();check(f.last==8&&f.p.state().heat>f.world.now,"sundial");
        f=new Duel("nameless");f.at(0,-5);c=f.start(5,1);
        check(f.sample(c,0,1.3,1.24)==Zones.IMPACT&&f.sample(c,0,4,.1)==Zones.VOID,"moving slice");
        f.finish();check(f.hits==1&&f.last==9,"shadow sweep");
        f=new Duel("nameless");f.at(0,-5);c=f.start(6,3);f.at(2,-5);
        f.skip(c.wind);check(f.hits==1&&f.last==6&&!c.magic()&&f.p.state().root==f.world.now+16,"physical first half");
        f.at(0,-5);f.skip(8);check(f.hits==1&&c.magic(),"delayed magic");
        f.b.load(f.b.save(),0,31);
        f.finish();check(f.hits==2&&f.last==6,"12 total even after restart");
        f=new Duel("nameless");f.at(0,-5);c=f.start(7,3);f.at(13,-13);
        f.next();check(f.p.state().veil>f.world.now&&f.hits==0,"local veil");
        f.at(0,-4);f.finish();check(f.hits==1,"one shadow");
        f=new Duel("nameless");f.at(0,-5);c=f.start(8,3);f.at(18,18);
        f.skip(c.wind);
        touch(f,c,(c.u[0]+c.u[1])*.5,(c.v[0]+c.v[1])*.5);check(f.hits==1&&f.last==8,"mirror wall");
        f.skip(60);
        for(int t=60;t<104;t++)check(f.sample(c,t,1,0)==Zones.VOID,"full second warning");
        f.skip(44);touch(f,c,Math.cos(c.turn-Math.PI/5)*6,Math.sin(c.turn-Math.PI/5)*6);
        check(f.hits==2&&f.last==4&&f.p.state().heat>f.world.now,"8 + 4");
    }
    static void touch(Duel f,Cue c,double a,double b){
        f.b.affect(f,f.p,f.p.id(),c.wx(a,b),c.floor,c.wz(a,b),1,0,true);
    }
    static void wheel(){
        Roster.Kind k=Roster.ALL.get("nameless");
        Mesh m=new Mesh(k);
        Motion top=new Motion();
        for(int i=1;i<=8;i++){
            Cue c=new Duel(k.id).start(i,i>5?3:1);
            // The ring now passes behind the body. The active emblem must
            // always finish above the visor, regardless of the wheel angle.
            for(int age=0;age<335;age+=3){
                Mesh.Pose p=new Mesh.Pose(k,age,0,i,10,c);
                int active=Convergence.sign(i,10-c.wind);
                Corona.anchor(top,m.nodes.get("coronet_"+active),p,m.scale,180);
                check(top.y>4.87&&Math.abs(top.x)<.4,"emblem behind core "+i+" "+age);
            }
            if(i>=6){
                int beat=i==6?0:i==7?-22:Convergence.LINK;
                Mesh.Pose before=new Mesh.Pose(k,65,0,i,c.wind+beat-.001f,c);
                Mesh.Pose after=new Mesh.Pose(k,65,0,i,c.wind+beat,c);
                continuous(m,before,after);
            }
            Performance player=new Performance();
            player.tick(k,0,0,c);
            Mesh.Pose last=new Mesh.Pose(k,67,0,i,c.wind+c.duration-.001f,c);
            int end=c.wind+c.duration;
            player.tick(k,0,end,null);
            Mesh.Pose off=player.apply(new Mesh.Pose(k,67,0,0,0),0,end,0,0,0,0);
            continuous(m,last,off);
            Mesh.Pose back=player.apply(new Mesh.Pose(k,85,0,0,0),0,end+9,.999f,0,0,0);
            continuous(m,back,new Mesh.Pose(k,85,0,0,0));
        }
    }
    static void continuous(Mesh m,Mesh.Pose first,Mesh.Pose next){
        for(int i=0;i<5;i++){
            double[] v=ChoreographyChecks.center(m,"coronet_"+i,first);
            double[] w=ChoreographyChecks.center(m,"coronet_"+i,next);
            check(ChoreographyChecks.gap(v,w)*m.scale<.003,"emblem jumped "+i);
        }
    }
    static void invocations(){
        Mesh m=new Mesh(Roster.ALL.get("nameless"));
        String[] omen={"lance","briar_left","mirror_left","disk","quill_left"};
        for(int i=1;i<=8;i++){
            Duel f=new Duel("nameless");
            Cue c=f.start(i,i<=5?1:3);
            // Paired attacks switch to their next school on a fixed tick.
            int[] frames=i==6?new int[]{-7,24}:i==8?new int[]{0,104}:new int[]{0};
            for(int t:frames){
                Mesh.Pose p=new Mesh.Pose(c.kind,50,0,i,c.wind+t,c);
                int type=Convergence.sign(i,t);
                Mesh.Bone held=m.nodes.get("omen_"+omen[type]);
                check(held.visible(p)&&held.size(p)>.93,"missing visible omen "+i+" t"+t);
                if(type==1){
                    c.breakAt(0);
                    check(!held.visible(p)&&m.nodes.get("omen_briar_right").visible(p),"severed root in hand");
                }
            }
            for(int t=-c.wind;t<c.duration;t++){
                Mesh.Pose p=new Mesh.Pose(c.kind,29,0,i,c.wind+t,c).with(Finale.CROWNED|Finale.OPEN);
                int[] vertices={0};
                Corona.draw(m,p,90,c.x,c.y,c.z,(x,y,z,tint)->{
                    check(Double.isFinite(x+y+z)&&Math.abs(y)<13,"light geometry");
                    vertices[0]++;
                });
                check(vertices[0]%4==0&&vertices[0]<4000,"light budget");
            }
        }
        Duel f=new Duel(Retinue.LEECH);
        f.at(7,0);Cue c=f.start(1,1);
        m=new Mesh(c.kind);
        Mesh.Bone a=m.nodes.get("loosed");
        Mesh.Pose left=new Mesh.Pose(c.kind,27,0,1,c.wind-.001f,c);
        Mesh.Pose right=new Mesh.Pose(c.kind,27,0,1,c.wind,c);
        check(a.visible(left)&&a.visible(right),"leech projectile disappeared");
        for(int i=0;i<a.vertices.length;i+=5){
            double[] v=ChoreographyChecks.point(a,left,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
            double[] w=ChoreographyChecks.point(a,right,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
            check(ChoreographyChecks.gap(v,w)*m.scale<.004,"leech release");
        }
        check(Math.abs(a.height(right)*m.scale+c.origin())<.004,"spit height");
    }
    static void lights(){
        Roster.Kind k=Roster.ALL.get("nameless");Mesh m=new Mesh(k);
        Point o=origin(0);
        for(int action=0;action<=8;action++){
            Mesh.Pose pose=new Mesh.Pose(k,45,0,action,17).with(Finale.CROWNED|Finale.OPEN);
            int[] n={0};boolean[] linked=new boolean[5];
            double yaw=13*action;
            Corona.draw(m,pose,(float)yaw,o.x+.5,o.y,o.z+.5,(x,y,z,tint)->{
                check(Double.isFinite(x+y+z)&&Math.abs(y)<13,"finite tether");
                n[0]++;
                for(int i=0;i<5;i++)
                    if(Math.hypot(x-PYLONS[i][0],z-PYLONS[i][1])<.18&&Math.abs(y-2)<.18)linked[i]=true;
            });
            for(boolean v:linked)check(v,"missing beam");
            check(n[0]%4==0&&n[0]<4000,"bounded light geometry");
        }
    }
    static final class Servant extends Duel implements Life.Body{
        Life life=new Life();float nativeMax,nativeHP;
        Servant(Trial leader,String species,int slot){
            super(species,leader.world);life.master=leader.life.token;
            Point outside=Retinue.outside(leader.center,slot);
            x=outside.x+.5;y=outside.y;z=outside.z+.5;
            if(slot==0)z-=4;
            nativeHP=nativeMax=b.kind.hp;
            p.position=leader.center.offset(1,2);
        }
        public void recall(Point origin){throw new AssertionError();}
        public float nativeHealth(){return nativeHP;}
        public float nativeLimit(){return nativeMax;}
        public void applyHealth(float h){nativeHP=h;}
        public void baseHealth(double h){nativeMax=(float)h;}
        boolean step(){
            check(life.tick(world,b.kind,this)==Encounter.State.READY,"servant connected");
            return life.attend(world,this,false);
        }
    }
    static void servants(){
        Trial f=create();
        f.hit(4000,0);f.tick();
        check(f.summons.size()==2&&f.children(Retinue.GUARD).size()==1,"both reinforcements");
        Servant a=new Servant(f,Retinue.LEECH,0),b=new Servant(f,Retinue.LEECH,2);
        a.step();b.step();
        check(!Finale.locked(f.fight,0,f.world.now)&&Finale.locked(f.fight,2,f.world.now),"approach vs attachment");
        for(int i=1;i<30;i++){
            f.tick();check(a.step()&&b.step(),"keeping post "+i);
        }
        check(Finale.locked(f.fight,0,f.world.now),"arrived");
        check(a.life.accepts(f.p.id())&&!a.life.accepts(new UUID(3,4)),"bound to group");
        f.reload();f.tick();
        a.life=new Life();a.life.master=f.life.token;
        check(a.step()&&b.step()&&Finale.locked(f.fight,0,f.world.now),"reclaim after reload");
        check(!a.life.prizes(a.b.kind)&&a.life.exp(a.b.kind)==0,"no XP");
        a.life.finish(f.world,a,f.p);a.life.finish(f.world,a,f.p);
        check(!Finale.locked(f.fight,0,f.world.now)&&Finale.locked(f.fight,2,f.world.now),"local release on death");
        check(f.fight.record.number("m0.adds")==1,"one add credit");
        check(f.p.data().number("victory."+Retinue.LEECH)==1&&!a.life.prizes(a.b.kind),"bestiary credit without drops");
        b.life.cancel(f.world);check(!Finale.locked(f.fight,2,f.world.now),"discard");
        f.fight.record.set("signs",1);
        Servant next=new Servant(f,Retinue.LEECH,0);
        next.step();
        check(!f.fight.record.has("claw.0")&&f.fight.record.number("signs")==1,"never erase again");
        long second=f.fight.record.time("reinforce");
        while(f.world.now<second-1)f.tick();
        check(f.summons.size()==2,"wave every 20 seconds");
        f.tick();check(f.summons.size()==4,"second wave");
        for(int i=0;i<401;i++)f.tick();
        check(f.summons.size()==4,"two of each");
        f.fight.record.set("signs",31);f.tick();f.hp=150;
        f.b.start(f,Cue.PHASE,4,f.p.x(),f.p.z());
        for(Duel child:f.summons)check(!child.standing(),"dismiss");
        check(next.life.tick(f.world,next.b.kind,next)==Encounter.State.CLOSED,"no late add after unload");
        Duel g=new Duel(Retinue.GUARD);g.at(6,0);
        while(!g.b.busy())g.next();
        check(g.b.cue().action==2&&g.b.cue().wind==24,"rush");
        g.finish();
        check(g.hits==1&&g.last==5&&g.b.restingGuard()&&Math.abs(g.x-g.p.x())<.05,"dash landing");
        g.skip(29);check(g.b.restingGuard(),"stationary vulnerability");
        g.at(8,0);g.skip(2);check(g.b.cue().action==1,"close attack");
        Duel h=new Duel(Retinue.GUARD);h.path=false;h.at(6,0);
        h.start(2,1);h.finish();check(h.hits==0,"cover stops rush");
        Duel shot=new Duel(Retinue.LEECH);shot.at(8,0);shot.start(1,1);
        shot.skip(59);check(shot.hits==1&&shot.last==2&&!shot.b.busy(),"one spit");
        shot.next();check(shot.b.busy()&&shot.b.cue().wind==24,"spit every 3 s");
        shot=new Duel(Retinue.LEECH);shot.at(8,0);
        shot.world.place(CENTER.offset(3,0),"stone",0);shot.start(1,1);shot.finish();
        check(shot.hits==0,"low cover blocks leech");
    }
    public static void main(String[] args){
        signs();sequence();geometry();lights();wheel();invocations();servants();
        System.out.println("Finale PASS 4 phases, 8 moves, contact limits, 5 tethers, sentries, parasite ownership, held interaction, HP floor, dissolution and XP");
    }
}
