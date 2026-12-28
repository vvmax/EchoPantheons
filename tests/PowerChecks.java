package dev.echopantheons;

import dev.echopantheons.SandboxWorld.Guest;
import java.util.*;
import static dev.echopantheons.SandboxWorld.check;

public final class PowerChecks {
    static final class Dummy extends Target {
        float damage;
        int hits,magic,held;
        boolean cut,pushed;
        double bind;
        Dummy(double x,double y,double z,boolean boss,boolean shot){
            super(UUID.randomUUID(),x,y,z,1.96,.6,boss,shot);
        }
        boolean hurt(float n,boolean magic){
            hits++;damage+=n;if(magic)this.magic++;return true;
        }
        void bind(int ticks,double percent){held=ticks;bind=percent;}
        void push(double x,double y,double z){pushed=true;}
        void cut(){cut=true;}
    }
    static Dummy target(Guest p,double range){
        Dummy t=new Dummy(p.x(),p.y(),p.z()+range,false,false);p.targets.add(t);return t;
    }
    static Guest setup(String id){
        Guest p=new SandboxWorld().guest();p.hold(id);
        Content.Def d=Content.ITEMS.get(id);
        if(d.charm())p.equip();
        if(d.shield())p.crouch=true;
        return p;
    }
    static void use(Guest p){
        if(p.hand().isEmpty())Journal.click(p,0,Page.CHARM);
        else check(Powers.hand(p,null),"skill activation "+p.hand());
    }
    static void catalog(){
        int covered=0;
        for(Content.Def d:Content.ITEMS.values()){
            if(!Powers.active(d))continue;
            Guest p=setup(d.id);target(p,2);
            if(d.id.equals("lion_blade")){p.state().rage=3;p.state().rageEnd=p.now()+30;}
            if(d.id.equals("wind_mantle")){p.midair=true;p.vy=-.51;}
            use(p);p.tick(32);
            check(p.data().delay(d.id,p.now())>=d.cooldown-32,"cooldown "+d.id);
            check(p.state().pending==null,"completion "+d.id);
            check((d.charm()?p.data().number("wear"):p.wear[p.selected])==d.cost,"cost "+d.id);
            check(!p.fx.isEmpty(),"cue "+d.id);
            for(Flourish f:p.fx){
                Flourish copy=Flourish.decode(f.encode(131));
                check(f.key.equals(copy.key)&&copy.owner==131&&f.kind==copy.kind,"wire");
                Trails.add(copy);
                for(double n:new double[]{0,.17,.5,.75,.93,1}){
                    int[] count={0};
                    Trails.draw(new Flourish[]{copy},(x,y,z,rgba)->{
                        check(Double.isFinite(x+y+z),"relic effect "+d.id);
                        count[0]++;
                    },copy.start+n*copy.duration,copy.x+5,copy.y+1,copy.z+3);
                    Trails.draw(new Flourish[]{copy},(x,y,z,rgba)->{
                        throw new AssertionError("far decoration "+d.id);
                    },copy.start+n*copy.duration,copy.x+250,copy.y+1,copy.z);
                    if(copy.kind==Flourish.DECOY){
                        int[] ring={0};
                        Trails.draw(new Flourish[]{copy},(x,y,z,rgba)->{
                            check(y<copy.y+.07,"decoy in camera");ring[0]++;
                        },copy.start+n*copy.duration,copy.x+.2,copy.y+1.62,copy.z);
                        check(ring[0]>0&&ring[0]<count[0],"decoy reduced to footprint");
                    }
                    check(count[0]%4==0&&count[0]<=768,d.id+" draws "+count[0]);
                }
            }
            if(d.cooldown>32){
                use(p);p.tick(4);
                check((d.charm()?p.data().number("wear"):p.wear[p.selected])==d.cost,"duplicate cast "+d.id);
            }
            covered++;
        }
        check(covered>=25,"active rewards "+covered);
        Flourish[] effects=Trails.view();
        check(effects.length<=64,"effects capped");
        int[] vertices={0};
        for(long time=800;time<852;time++)Trails.draw(effects,(x,y,z,c)->{
            check(Double.isFinite(x+y+z),"finite");vertices[0]++;
        },time,effects[0].x+3,effects[0].y+1,effects[0].z+3);
        check(vertices[0]>100&&vertices[0]%4==0,"quads");
        Trails.tick(null,1100);check(Trails.view().length==0,"cleared");
        System.out.println("Power catalog "+covered+" active rewards, bounded VFX and server cooldowns");
    }
    static void throwsAndWalls(){
        Guest p=setup("mjolnir");Dummy t=target(p,9),u=target(p,12);
        use(p);p.tick(3);check(t.hits==0,"flight time");p.tick(9);
        check(t.hits==1&&t.damage==8&&u.hits==0&&p.count("mjolnir")==1,"one projectile");
        check(p.fx.stream().anyMatch(f->f.kind==Flourish.BACK),"hammer return");
        p.tick(30);p.tag(0,"ascended");use(p);
        check(p.data().delay("mjolnir",p.now())==27,"ascended cooldown");
        p.tick(20);check(Math.abs(t.damage-16.8)<.001,"ascended damage");
        p=setup("gungnir");t=target(p,3);u=target(p,8);
        use(p);p.tick(8);p.hold("stick");p.tick(30);
        check(t.damage==0&&p.wear[0]==0&&p.ready("gungnir"),"interrupted windup");
        p.hold("gungnir");use(p);p.tick(14);
        p.world.place(p.pos().plus(0,1,6),"glass",0);
        p.tick(20);
        check(t.damage==10&&u.hits==0&&p.wear[0]==2,"wall erected midflight");
        p=setup("ra_staff");t=target(p,3);u=target(p,5);Dummy third=target(p,6);
        use(p);p.tick(15);check(t.hits==0,"windup");p.tick(1);
        check(t.damage==10&&u.damage==6&&third.hits==0&&u.magic==1,"solar beam");
        p=setup("olympian_javelin");t=target(p,6);u=target(p,7);third=target(p,8);
        use(p);p.tick(10);
        check(t.damage==9&&u.damage==5&&third.damage==3,"chain");
        p=setup("kusanagi");t=target(p,3);
        Dummy a=new Dummy(p.x(),p.y(),p.z()+4,false,true),b=new Dummy(p.x(),p.y(),p.z()+5,false,true);
        p.targets.add(a);p.targets.add(b);use(p);
        check(a.cut&&!b.cut&&t.damage==8,"one cut");
    }
    static void windup(){
        for(String id:new String[]{"gungnir","ra_staff","oni_kanabo","thunder_drum"}){
            for(int change=0;change<4;change++){
                Guest p=setup(id);
                Dummy t=target(p,2);
                p.tag(p.selected(),"ascended");
                use(p);p.tick(5);
                check(p.state().pending!=null&&t.hits==0,id+" active windup");
                if(change<2){
                    int original=p.selected();
                    p.take(original,1);
                    p.give(id,1,change==0?"":"ascended");
                    if(change==1)p.damage(original,4);
                    check(p.hand().equals(id)&&p.selected()==original,"same slot");
                }else if(change==2)p.tag(p.selected(),"");
                else p.observer=true;
                p.tick(20);
                check(p.state().pending==null&&t.hits==0&&p.ready(id)&&p.wear[p.selected()]==(change==1?4:0),
                    id+" charge transferred to replacement "+change);
                check(p.fx.size()==2&&p.fx.get(1).kind==Flourish.CANCEL,id+" stale warning");
            }
        }
        // Selection changes after the shot are harmless. Even if the last use
        // breaks the stack, its projectile keeps the damage paid for at release.
        Guest p=setup("gungnir");
        Dummy t=target(p,11);
        p.tag(0,"ascended");use(p);
        p.take(0,1);p.give("gungnir",1,"ascended"); // equivalent vanilla inventory sync
        p.tick(14);
        check(!p.ready("gungnir")&&p.wear[0]==2,"paid at release");
        p.take(0,1);p.hold("stick");p.tick(30);
        check(t.hits==1&&Math.abs(t.damage-11)<.001&&p.wear[0]==0&&p.count("gungnir")==0,
            "shot lost or recreated its stack");
    }
    static void delayed(){
        Guest p=setup("mjolnir");
        Dummy t=target(p,10);
        use(p);p.tick(2);
        check(p.state().pending!=null&&t.hits==0,"hammer in flight");
        p.observer=true;p.tick(1);
        p.observer=false;p.tick(20);
        check(t.hits==0&&!p.ready("mjolnir")&&p.state().pending==null,"spectator resumed attack");
        Trails.tick(new Object(),800);
        for(Flourish f:p.fx)Trails.add(Flourish.decode(f.encode(54)));
        check(Grip.pose("mjolnir",54,p.now(),false)!=Grip.HIDDEN,"canceled throw still visible");
    }
    static void pitch(){
        // Facing west while looking straight up. Horizontal sectors remain
        // directional. A ray still travels along the actual line of sight.
        SandboxWorld w=new SandboxWorld();
        Guest p=new Guest(w){@Override double heading(){return Math.PI/2;}};
        w.players.add(p);
        p.ly=1;p.lx=p.lz=0;
        p.hold("hel_staff");
        Dummy front=new Dummy(p.x()-2,p.y(),p.z(),false,false);
        Dummy back=new Dummy(p.x()+2,p.y(),p.z(),false,false);
        Dummy side=target(p,2);
        p.targets.add(front);p.targets.add(back);
        use(p);
        check(front.hits==1&&back.hits==0&&side.hits==0,"vertical view widened fan");
        Flourish arc=p.fx.get(p.fx.size()-1);
        check(arc.kind==Flourish.ARC&&arc.a<arc.x-7.99&&arc.b==arc.y&&Math.abs(arc.c-arc.z)<.001,
            "arc pointed away from damage");
        p.tick(6);
        p.hold("blank_shield");
        check(p.raise(),"raise at vertical pitch");p.using=true;
        check(Protection.reduce(p,new Protection.Attack(back.x,back.z),10)==10&&
              Protection.reduce(p,new Protection.Attack(front.x,front.z),10)==4,"vertical guard angle");
        p.using=false;p.tick(5);
        p.hold("tengu_fan");double x=p.x(),z=p.z();use(p);
        check(p.x()<=x-2&&p.z()==z,"vertical view forced south");
    }
    private static void delayedReturn(){
        Object level=new Object();
        Trails.tick(level,800);
        String id="mjolnir";
        Flourish cast=new Flourish(id,Flourish.FLY,800,12,0,70,0,0,70,18);
        cast.owner=111;Trails.add(cast);
        for(int tick=812;tick<=818;tick++){
            Trails.tick(level,tick);
            check(Grip.pose(id,111,tick,false)==Grip.HIDDEN,"premature return "+tick);
            if(tick>814)Trails.models(Trails.view(),(k,x,y,z,yaw,pitch,roll,size,g)->{
                throw new AssertionError("maul stuck midair");
            },tick);
        }
        Flourish back=new Flourish(id,Flourish.BACK,812,10,0,70,18,0,70,0);
        back.owner=111;Trails.add(back);
        check(Trails.view().length==1&&Grip.pose(id,111,819,false)==Grip.HIDDEN,"late return");
        Trails.tick(level,822);
        check(Grip.pose(id,111,822,false)==Grip.REST,"catch");
        // Leave tracking range and miss both STOP and BACK.
        Trails.add(cast);Trails.tick(level,823);
        check(Trails.view().length==0,"missing follow-up left hand empty");
        Trails.add(cast);Trails.add(cast);
        check(Trails.view().length==1,"overlap");
    }
    static void flights(){
        delayedReturn();
        Object world=new Object();
        Trails.tick(world,800);
        Guest p=setup("gungnir");target(p,3);use(p);p.tick(14);
        p.world.place(p.pos().plus(0,1,6),"glass",0);
        p.tick(12);
        boolean flew=false,pierced=false,stopped=false;
        for(Flourish f:p.fx){
            Trails.add(Flourish.decode(f.encode(41)));
            if(f.kind==Flourish.FLY){
                check(Math.abs(f.progress(f.start+1,24)*24-2.35)<.00001,"Gungnir speed");
                Flourish[] other=Trails.follow((id,a)->{a.at(0,70,0,71.62,0);a.left=true;return true;});
                double[] pair=new double[4];
                Trails.models(Trails.view(),(key,x,y,z,yaw,pitch,roll,size,pose)->{pair[0]=x;pair[1]=y;},f.start+.25);
                Trails.models(other,(key,x,y,z,yaw,pitch,roll,size,pose)->{pair[2]=x;pair[3]=y;},f.start+.25);
                check(pair[0]<f.x&&pair[2]>f.x&&pair[1]==pair[3]&&Math.abs(pair[0]+pair[2]-2*f.x)<1e-6,
                    "left launch reflects across the aim, keeps height and never mutates the right snapshot");
                flew=Grip.pose(f.key,41,f.start,false)==Grip.HIDDEN&&Grip.pose(f.key,73,f.start,false)!=Grip.HIDDEN;
            }else if(f.kind==Flourish.BURST)pierced=Grip.pose(f.key,41,f.start,false)==Grip.HIDDEN;
            else if(f.kind==Flourish.STOP)stopped=Grip.pose(f.key,41,f.start,false)!=Grip.HIDDEN&&f.z<=p.z()+6;
        }
        check(flew&&pierced&&stopped,"piercing spear disappears at wall");
        p=setup("oni_kanabo");use(p);p.tick(6);p.hold("stick");p.tick(1);
        for(Flourish f:p.fx){
            Trails.add(Flourish.decode(f.encode(18)));
            if(f.kind==Flourish.WIND)check(Grip.pose(f.key,18,806,false).power==.5,"half charged");
        }
        check(Grip.pose("oni_kanabo",18,807,false)==Grip.REST,"switch cancels visible wind");
        p=setup("mjolnir");target(p,8);use(p);p.tick(6);
        for(Flourish f:p.fx)Trails.add(Flourish.decode(f.encode(27)));
        Flourish[] before=Trails.view();
        Flourish[] live=Trails.follow((id,a)->{
            a.at(10,70,8,71.62,0);return id==27;
        });
        Flourish b=live[live.length-1];
        check(b.kind==Flourish.BACK&&Math.abs(b.a-9.64)<.001&&Math.abs(b.b-71.19)<.001,
            "return to moving hand "+b.kind);
        Flourish[] left=Trails.follow((id,a)->{
            a.at(10,70,8,71.62,0);a.left=true;return id==27;
        });
        check(Math.abs(left[left.length-1].a-10.36)<.001,"left handed catch");
        check(live!=before&&before[before.length-1].a!=b.a,"mutated snapshot");
        check(Grip.pose("mjolnir",27,b.start,false)==Grip.HIDDEN,"hand cleared on return");
        Trails.tick(world,b.start+b.duration);
        check(Grip.pose("mjolnir",27,b.start+b.duration,false)==Grip.REST,"mesh restored on catch");
        for(String item:new String[]{"gungnir","poseidon_trident","olympian_javelin"}){
            float top=0;
            float[] vertices=Mesh.held(item).roots.get(0).vertices;
            for(int j=1;j<vertices.length;j+=5)top=Math.max(top,-vertices[j]);
            final float tip=top;
            for(double angle:new double[]{0,1.31,-2.62}){
                double dx=Math.sin(angle)*.8,dz=Math.cos(angle)*.8,dy=.6;
                Flourish f=new Flourish(item,Flourish.FLY,700,7,5,71,8,5+dx*10,71+dy*10,8+dz*10);
                int[] frames={0};
                for(int j=1;j<=6;j++){
                    double depth=Math.min(10,j*Flourish.speed(item));
                    Trails.models(new Flourish[]{f},(key,x,y,z,yaw,pitch,roll,size,pose)->{
                        double radius=size*tip/16f,u=Math.toRadians(yaw),v=Math.toRadians(pitch);
                        double hx=x+radius*Math.sin(v)*Math.sin(u),hy=y+radius*Math.cos(v);
                        double hz=z+radius*Math.sin(v)*Math.cos(u);
                        double lead=(hx-5)*dx+(hy-71)*dy+(hz-8)*dz;
                        check(Math.abs(lead-depth)<.008,"tip depth "+key+" "+lead+" "+depth);
                        frames[0]++;
                    },700+j);
                }
                check(frames[0]==6,"dropped projectile");
            }
        }
        System.out.println("Moving catches, hand visibility, charge cancellation and spearhead depth OK");
    }
    static void movement(){
        Guest p=setup("tengu_fan");
        p.world.place(p.pos().offset(0,1),"stone",0);double z=p.z();use(p);
        check(p.z()==z,"no crossing");
        p=setup("feather_ward");p.midair=true;p.armor[2]=4;p.life=13;use(p);p.tick(63);
        p.hold("tengu_fan");use(p);check(p.ready("tengu_fan"),"no second air step");
        p.midair=false;p.tick(5);check(p.hp()==14&&p.data().delay("landing",p.now())>0,"landing");
        use(p);check(!p.ready("tengu_fan"),"new step on ground");
        p=setup("wind_mantle");use(p);check(p.ready("wind_mantle"),"grounded mantle");
        p.midair=true;p.vy=-.8;p.tick(5);use(p);p.tick(1);check(p.vy==-.12,"fall clamp");
        // The airborne action and shared cooldown survive independently.
        p.armor[2]=4;p.life=13;p.logout();
        p.world.archive.read(p.world.archive.snapshot());
        p.tick(70);
        p.hold("tengu_fan");z=p.z();use(p);
        check(p.ready("airborne")&&p.ready("tengu_fan")&&p.z()==z,"relog allowed midair dash");
        p.midair=false;p.tick(5);
        check(p.hp()==14&&!p.data().has("flight")&&!p.data().has("aloft"),"lost or repeated landing");
        p.midair=true;use(p);check(!p.ready("tengu_fan"),"landing did not release next dash");
        p.keep=true;Protection.died(p);p.logout();p.midair=false;p.tick(401);
        check(p.hp()==14&&!p.data().has("flight"),"respawn counted as landing");
        p=setup("horn_ward");Dummy t=target(p,2.1);use(p);check(t.damage==5,"charge one");
        p=setup("wind_knot_amulet");double x=p.x();z=p.z();p.vx=.32;use(p);
        check(p.x()>x+2.4&&p.z()==z,"wind knot follows motion before look");
    }
    static void wards(){
        for(String id:new String[]{"yata_shield","kappa_shield","aegis_shield","moon_mirror","oath_blade"}){
            Trails.tick(new Object(),800);
            Guest p=setup(id);use(p);
            Protection.Attack attack=new Protection.Attack(p.x(),p.z()+5);
            attack.missile=!id.equals("oath_blade");
            p.tick(3);check(Protection.reduce(p,attack,4)<1,id+" blocked");
            check(p.fx.size()==2&&p.fx.get(1).kind==Flourish.REBOUND,id+" signal");
            for(Flourish f:p.fx)Trails.add(Flourish.decode(f.encode(27)));
            check(Trails.view().length==1&&Trails.view()[0].kind==Flourish.REBOUND,id+" lingering ward");
        }
    }
    static void passives(){
        Guest p=setup("lion_blade");Dummy t=target(p,2);
        for(int i=0;i<5;i++){
            check(Powers.melee(p,t,7)==7+Math.min(i,3),"rage");
            p.tick(10);
        }
        p.state().input(p,true);p.tick(4);p.state().input(p,false);
        check(p.state().rage==0,"miss resets");
        p=setup("perun_axe");t=target(p,1);Dummy u=target(p,2);target(p,3);
        check(Powers.melee(p,t,8)==8&&u.damage==0,"no storm before block");
        p.state().storm=p.now()+160;Powers.melee(p,t,8);Powers.melee(p,t,8);
        check(u.damage==6&&t.hits==0&&p.wear[0]==2,"one discharge");
        p=setup("gorgon_charm");t=target(p,4);Dummy boss=new Dummy(p.x(),p.y(),p.z()+6,true,false);
        p.targets.add(boss);use(p);check(t.held==40&&t.bind==1&&boss.held==20&&boss.bind==.15,"boss immunity");
        p=setup("burial_ward");p.tick(120);check(p.updates.size()==1,"idle HUD packets");
    }
    static void bowl(){
        Guest p=setup("abundance_bowl");
        Point base=p.pos().offset(0,2);
        for(int i=-2;i<=2;i++)for(int j=0;j<=1;j++){
            p.world.place(base.plus(i,-1,j),"farmland",0);
            p.world.place(base.offset(i,j),"flax_seed",0);
        }
        p.world.place(base.plus(-1,-1,-1),"water",0);
        check(Powers.hand(p,base),"bowl");p.tick(5);
        check(p.world.states.values().stream().mapToInt(Integer::intValue).sum()==5,"five crop stages");
        use(p);check(p.food==10,"shared cooldown");
    }
    static void workshop(){
        Guest p=setup("forge_ward");
        p.hold("mjolnir");p.named[p.selected]=true;
        p.damage(p.selected,666);p.give("iron_ingot",2,"");p.give("heart_of_legends",2,"");
        Workshop.fix(p,"mjolnir");
        check(p.wear(p.selected)==359&&p.count("iron_ingot")==0&&!p.ready("forge_ward")
            &&p.data().number("wear")==1,"repair boost and price");
        Workshop.ascend(p,"mjolnir");Workshop.ascend(p,"mjolnir");
        check(p.tag().equals("ascended")&&p.wear(p.selected)==359&&p.named[p.selected]&&p.count("heart_of_legends")==1,"upgrade in place once");
        p=new SandboxWorld().guest();p.give("blank_crown",1,"");p.give("burial_ward",1,"");p.give("fate_amulet",1,"");
        Workshop.weave(p,"burial_ward:fate_amulet");check(p.count("blank_crown")==1,"no death power");
        p.give("noon_ward",1,"");p.engaged();Workshop.weave(p,"burial_ward:noon_ward");
        check(p.count("blank_crown")==1,"no weaving in combat");
        p.tick(101);Workshop.weave(p,"burial_ward:noon_ward");
        check(p.count("blank_crown")==0&&p.count("noon_ward")==0,"exact components");
        p.hold("woven_crown");
        check(!Workshop.describe(p.tag()).isEmpty(),"tagged crown");
        p.equip();
        check(p.passive("burial_ward")==.5&&p.passive("noon_ward")==.5&&p.passive("feather_ward")==0,"passive pair");
    }
    public static void main(String[] args){
        catalog();throwsAndWalls();windup();delayed();pitch();flights();movement();wards();passives();bowl();workshop();
    }
}
