package dev.echopantheons;

import dev.echopantheons.Archive.Profile;
import dev.echopantheons.Roster.*;
import static java.lang.Math.*;

/** Invoked once on an accepted damage event, before armor and enchantments.
 * A precise block grants credit only for the part actually absorbed. */
public final class Protection {
    private Protection(){}
    public interface Retort {
        void returnShot(float value);
    }
    public static final class Attack {
        final double x,z;
        private double sourceX,sourceZ;
        private Battle battle;
        private int part=-1;
        public boolean frontal,magic,missile,fall,bypass,thunder;
        public Retort counter;
        Runnable discard;
        public Battle.Fighter mob;
        public Cue cue;
        public Attack(double x,double z){this.x=x;this.z=z;frontal=true;}
        public Attack(){this.x=0;this.z=0;}
        // A fast arrow may already have crossed the player's centre.
        // Its incoming velocity remains reliable even at point blank range.
        void trajectory(double vx,double vz){
            if(!missile||vx*vx+vz*vz<1e-10)return;
            sourceX=-vx;sourceZ=-vz;
        }
        private boolean front(Hero p){
            if(!frontal)return false;
            return sourceX!=0||sourceZ!=0?p.facing(sourceX,sourceZ,.5):p.faces(x,z,.5);
        }
        private void stop(){
            if(battle!=null)battle.intercept(cue,part);
            if(discard!=null)discard.run();
        }
        Attack from(Battle.Fighter from,Battle action){
            Cue cast=action.cue();
            mob=from;cue=cast;
            if(cast!=null){
                magic|=cast.magic();
                String shape=cast.move.shape;
                part=action.missile();
                if(part>=0){
                    battle=action;missile=true;
                    if(shape.equals("shards")){
                        double angle=cast.heading()+cast.v[part];
                        trajectory(cos(angle),sin(angle));
                    }else if(cast.returning(action.clock()))trajectory(-cast.dx,-cast.dz);
                    else trajectory(cast.dx,cast.dz);
                }
                thunder=cast.kind.group==0&&shape.equals("ring")||cast.move.effect.equals("sky");
                if(cast.has(Cue.FIELD))frontal=false;
                if(cast.has(Cue.SKY)||shape.equals("sun")||shape.equals("half")||shape.equals("garden")
                    ||shape.equals("gaze")||shape.equals("wind")||shape.equals("orbit")||shape.equals("vortex")
                    ||shape.equals("sector")||shape.equals("scales"))frontal=false;
            }
            return this;
        }
    }
    public static float reduce(Hero p,Attack threat,float amount){
        if(!Float.isFinite(amount)||amount<=0||threat.bypass||!p.alive()||p.creative())return amount;
        Condition s=p.state();
        long now=p.now();
        p.engaged();
        s.shove=1;s.braced=s.negated=false;
        if(!p.ready("rescued")||threat.fall&&s.buoy>now)return 0;
        double resist=0;
        if(threat.fall)resist+=.4*p.passive("feather_ward")+(p.armor(2)>=2?.15:0);
        if(threat.thunder&&p.armor(0)>=4)resist+=.15;
        amount*=(float)(1-min(.5,resist));
        if(!threat.front(p))return amount;
        double stopped=0;
        boolean exact=false;
        if(s.reflect>now&&threat.missile){
            if(s.mirror.equals("kappa_shield")){
                stopped=min(6,amount);
                s.reflect=0;s.shove=.2;
                threat.stop();
            }else if(!s.mirror.equals("moon_mirror")||amount<=10){
                s.reflect=0;stopped=amount;s.shove=0;
                threat.stop();
                if(threat.counter!=null)threat.counter.returnShot(amount);
                p.overlay(p.tr("§bСнаряд отражён","§bProjectile deflected"));
            }
        }
        if(stopped>0)rebound(p,s.mirror);
        if(stopped==0&&!threat.magic){
            if(s.parry>now){
                s.parry=0;s.riposte=now+100;
                rebound(p,"oath_blade");
                s.shove=.2;stopped=min(10,.8*amount);exact=true;
                p.overlay(p.tr("§eКонтрудар • 5 с","§eRiposte • 5s"));
            }else if(p.guarding()){
                exact=p.exact();s.storm=now+160;
                s.shove=p.hand().equals("stonehide_shield")?.2:.6;
                stopped=min(12,.6*amount);
                p.damage(p.selected(),1+(int)floor(stopped/4));
                Chime.BLOCK.send(p);
                p.overlay((exact?p.tr("§6Точный блок","§6Perfect block"):p.tr("§eБлок","§eBlock"))+" • "+Math.round(stopped*10)/10.+" HP");
            }
        }
        if(stopped>0){
            s.braced=true;
            Encounter raid=threat.mob==null?null:threat.mob.party();
            if(raid!=null&&raid.accepts(p.id())&&raid.involved(p))raid.block(p.id(),stopped);
            if(exact&&p.armor(4)>=4&&p.ready("hoplite")){s.tailwind=now+40;p.delay("hoplite",240);}
            if(threat.mob!=null)threat.mob.blockedBy(p,exact);
        }
        s.negated=amount<=stopped;
        return (float)max(0,amount-stopped);
    }
    private static void rebound(Hero p,String key){
        if(!Content.ITEMS.containsKey(key))return;
        double x=p.x()+p.lookX()*.84,z=p.z()+p.lookZ()*.84,y=p.eye()-.37;
        p.show(new Flourish(key,Flourish.REBOUND,p.now(),8,x,y,z,x+p.lookX(),y,z+p.lookZ()));
    }
    public static boolean save(Hero p,boolean bypass){
        if(bypass||p.creative()||p.observer()||p.data().movingCharm||p.data().settlingDeath
            ||!p.data().charm().equals("fate_amulet")
            ||!p.ready("fate_amulet")||p.data().get("mark").equals("spent"))return false;
        p.data().set("mark","spent");p.delay("fate_amulet",6000);p.delay("rescued",20);
        p.wearCharm(4);
        Chime.FATE.send(p);
        p.hp(4);p.notice(p.tr("§6Узел судьбы развязался. Вы спасены.","§6The knot of fate came undone. You survived."));
        return true;
    }
    public static void died(Hero p){
        Profile d=p.data();
        if(d.settlingDeath)return;
        d.endFlight();d.clearTool();d.clearStorm();
        if(p.keep()||p.creative()||p.observer()||d.movingCharm)return;
        d.settlingDeath=true;
        try{settle(p);}finally{d.settlingDeath=false;}
    }
    private static void settle(Hero p){
        if(p.data().charm().equals("funerary_amulet")){
            int points=p.xp()/2;
            if(points>0){
                p.xp(-points);p.data().add("saved.xp",points);p.wearCharm(4);
                p.notice(p.tr("§6Сохранён опыт • ","§6Experience saved • ")+points);
            }
        }
        if(!p.data().charm().isEmpty())p.remove(true);
    }
    public static boolean claim(Hero p){
        int due=p.data().number("saved.xp");
        if(due<=0||!p.alive()||p.observer()||p.data().settlingDeath)return false;
        int now=p.xp();
        int n=(int)min(100000,min((long)due,Integer.MAX_VALUE-(long)now));
        if(n<1)return false;
        p.data().add("saved.xp",-n);p.xp(n);
        Chime.RECOVER.send(p);
        return true;
    }
    public static String recharge(Pilgrim p){
        Profile d=p.data();
        if(!d.charm().equals("fate_amulet")||!d.get("mark").equals("spent"))return p.tr("Узел уже завязан.","The knot is already tied.");
        if(d.busy(p.now()))return p.tr("Дождитесь окончания боя.","Wait until combat ends.");
        if(!p.pay("string:4 gold_nugget"))return p.tr("Нужны 4 нити и золотой самородок.","Bring 4 string and a gold nugget.");
        d.set("mark","");return p.tr("Узел судьбы завязан. Прежняя перезарядка сохранена.","You tied the knot of fate. The cooldown still applies.");
    }
}
