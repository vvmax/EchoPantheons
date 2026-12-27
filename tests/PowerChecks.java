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
        },time);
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
        p=setup("horn_ward");Dummy t=target(p,2.1);use(p);check(t.damage==5,"charge one");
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
        catalog();throwsAndWalls();movement();passives();bowl();workshop();
    }
}
