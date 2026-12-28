package dev.echopantheons;

import dev.echopantheons.Encounter.State;
import java.util.*;

/** Bridges native health and logical HP above the 1.7.10 attribute cap.
 * A fresh instance belongs to a single entity, never to its client replica. */
public final class Life {
    // Distinct names on both sides of the bridge. Forge renames the
    // inherited Minecraft methods when writing the production JAR, but
    // cannot rename a platform-independent interface along with them.
    public interface Body {
        float nativeHealth();
        float nativeLimit();
        void applyHealth(float value);
        void baseHealth(double max);
        double x();double y();double z();
        void recall(Point origin);
        default String uid(){return Integer.toHexString(System.identityHashCode(this));}
    }
    public String token="",master="",parent="";
    public boolean herd;
    public Point home;
    public long marketDay,sales;
    public String ticket="";
    public int room=-1;
    public void lodge(Point pos,int room,String ticket){
        home=pos;this.room=room;this.ticket=ticket;
    }
    public Encounter fight;
    private double vitality;
    double displayMax(){return vitality;}
    private float oldHP,bonusRatio=1;
    /** Native melee events run after HP normalization and boss defenses.
     * Only the additional logical damage needs to pass through that ratio. */
    float melee(float original,float modified){
        return modified>original?original+(modified-original)*bonusRatio:modified;
    }
    private UUID attacker;
    private boolean disabled,rewarding,settled;
    private Roster.Kind species;
    private Retinue retinue;
    private int age;
    private Archive archive;
    private Encounter leader;

    public static double floor(Realm w,Body b){
        int ix=(int)Math.floor(b.x()),iy=(int)Math.floor(b.y()+.12),iz=(int)Math.floor(b.z());
        // Warnings must remain visible on both the channel and its bank.
        if(Swim.water(w,ix,iy,iz))return Swim.surface(w,ix,iy,iz);
        for(int i=1;i<=5;i++){
            Point p=new Point(ix,iy-i,iz);
            if(!w.loaded(p))break;
            if(w.solid(p)||w.at(p).equals("water"))return p.y+1;
        }
        return b.y();
    }
    public boolean linked(){return !token.isEmpty();}
    // Alpha stored the lifetime and clone flag but no parent. These summons may
    // finish their remaining ticks without acquiring loot or joining a new raid.
    private boolean unbound;
    int restoredLifetime(int ticks,boolean copy){
        unbound=!linked()&&master.isEmpty()&&parent.isEmpty()&&(ticks!=0||copy);
        if(linked())return 0;
        if(copy)return Math.min(160,Math.max(1,ticks));
        if(ticks<0)return master.isEmpty()?1:-1;
        return Math.min(ticks,240);
    }
    public boolean helper(){return unbound||!master.isEmpty()||!parent.isEmpty();}
    public String owner(){return linked()?token:master;}
    Encounter party(){return linked()?fight:leader;}
    public boolean accepts(UUID id){
        Encounter group=party();
        return group==null?!linked()&&master.isEmpty():group.living()&&group.accepts(id);
    }
    boolean target(UUID id,double x,double y,double z){
        Encounter group=party();
        return group==null?!linked()&&master.isEmpty():group.target(id,x,y,z);
    }
    private boolean assigned(Realm w){
        if(master.isEmpty())return true;
        if(leader==null||!leader.living())leader=Encounter.resume(w,master);
        return leader!=null&&!leader.record.has("fading")&&!leader.record.has("dismissed");
    }
    boolean attend(Realm w,Battle.Fighter actor,boolean casting){
        return retinue!=null&&retinue.attend(w,actor,casting);
    }
    void detach(){if(retinue!=null)retinue.leave();}
    public void saved(){if(fight!=null&&fight.living())fight.persist();}
    public boolean prizes(Roster.Kind kind){return !disabled&&!helper()&&(!kind.elite||rewarding);}
    public int exp(Roster.Kind kind){
        Content.Loot l=Content.LOOT.get(kind.id);
        return l==null||!prizes(kind)?0:l.xp;
    }

    private boolean connect(Realm world,Roster.Kind kind,Body body){
        if(!linked())return true;
        if(fight==null||archive!=world.archive()||!fight.living()){
            Encounter saved=Encounter.resume(world,token);
            archive=world.archive();
            if(saved==null||saved.kind!=kind||!saved.bind(body.uid())){
                fight=null;return false;
            }
            fight=saved;
        }
        return fight.kind==kind;
    }
    private void update(Realm world,Roster.Kind kind,Body b){
        double hp=fight!=null?fight.health():kind.hp*world.rules().health(kind,world.difficulty());
        if(helper()&&kind.id.equals("spartoi_warrior"))hp*=.5;
        if(vitality==hp)return;
        float fraction=b.nativeLimit()<=0?1:b.nativeHealth()/b.nativeLimit();
        vitality=hp;
        b.baseHealth(Math.min(1000,hp));
        b.applyHealth(fraction*b.nativeLimit());
    }
    public State tick(Realm world,Roster.Kind kind,Body body){
        species=kind;
        if(disabled||!connect(world,kind,body)||!assigned(world)){detach();return State.CLOSED;}
        if(!master.isEmpty()&&kind.rank.equals("servant")){
            if(retinue==null)retinue=new Retinue(body.uid(),Retinue.LEECH.equals(kind.id));
            if(!retinue.ready(world,master)){detach();return State.CLOSED;}
        }
        if(age++%20==0){
            if(!Ecology.checkIn(world,this)){disabled=true;return State.CLOSED;}
            if(!world.rules().enabled(kind.id)||world.difficulty()==0&&(kind.temper.equals("hostile")||kind.elite||helper())){
                cancel(world);return State.CLOSED;
            }
        }
        State state=fight==null?State.READY:fight.step(world,body.x(),body.y(),body.z());
        if(state==State.RETURN)body.recall(fight.center);
        if(fight!=null||vitality==0)update(world,kind,body);
        return state;
    }
    /** Read-only target filter for abilities. In particular a slowing field
     * need not deal any damage, so the native damage event is insufficient. */
    boolean targetable(Pilgrim player){
        if(disabled||settled)return false;
        if(!linked()&&master.isEmpty())return true;
        Encounter group=party();
        return player!=null&&group!=null&&group.living()&&!group.preparing()&&!group.record.has("fading")&&
            (linked()||!group.record.has("dismissed"))&&group.accepts(player.id())&&group.involved(player);
    }
    /** Check the source before the first hit can change AI or bypass a guard.
     * Assistants and one-hit copies share their summoner's roster. */
    boolean admit(Realm world,Roster.Kind kind,Body body,Pilgrim player){
        if(disabled||settled||!connect(world,kind,body)||!assigned(world))return false;
        if(fight!=null)return !fight.record.has("fading")&&!fight.preparing()&&player!=null&&fight.join(player);
        return leader==null||player==null||targetable(player);
    }
    boolean shatter(Realm world,Roster.Kind kind,Body body,Pilgrim player,float amount){
        if(linked()||!helper()||player==null||!player.eligible()||!(amount>0)||!Float.isFinite(amount)||
                !admit(world,kind,body,player))return false;
        // A copy earns assistant credit once, without the base boss rewards.
        species=kind;
        finish(world,body,player);
        return true;
    }
    public float impact(Realm world,Body body,Battle battle,Pilgrim player,float amount){
        return impact(world,body,battle,player,amount,1);
    }
    public float impact(Realm world,Body body,Battle battle,Pilgrim player,float amount,int category){
        if(!Float.isFinite(amount)||amount<0||!admit(world,battle.kind,body,player))return 0;
        return admittedHit(world,body,battle,player,amount,category);
    }
    /** Native adapters first validate admission, then evaluate directional
     * guards. No second registration, scaling or combat lock is needed. */
    float admittedHit(Realm world,Body body,Battle battle,Pilgrim player,float amount,int category){
        species=battle.kind;
        attacker=null;
        if(player!=null&&player.eligible())player.data().meet(battle.kind.id);
        update(world,battle.kind,body);
        oldHP=body.nativeHealth();
        if(player!=null&&player.eligible())attacker=player.id();
        float nativeHit=(float)(amount*(body.nativeLimit()/vitality));
        if(battle.egypt!=null&&body instanceof Battle.Fighter)
            nativeHit=battle.egypt.wound((Battle.Fighter)body,player,nativeHit);
        if(battle.greek!=null&&body instanceof Battle.Fighter)
            nativeHit=battle.greek.wound((Battle.Fighter)body,player,nativeHit,category);
        float hit=battle.finale!=null&&fight==null?nativeHit:battle.incoming(oldHP,body.nativeLimit(),nativeHit);
        bonusRatio=amount>0?hit/amount:0;
        return hit;
    }
    /** Called both at return from hurt and before native death drops. Counts each strike once. */
    public void applied(Body body){
        UUID who=attacker;
        attacker=null;bonusRatio=1;
        if(who!=null&&fight!=null&&fight.living()&&body.nativeHealth()<oldHP)
            fight.damage(who,(oldHP-Math.max(0,body.nativeHealth()))*vitality/body.nativeLimit());
    }
    public void cancel(Realm world,Body body){
        if(fight==null&&linked()){
            Encounter restored=Encounter.resume(world,token);
            if(restored!=null&&restored.bind(body.uid()))fight=restored;
        }
        cancel(world);
    }
    public void cancel(Realm world){
        disabled=true;
        detach();Ecology.release(world,this);
        if(fight!=null)fight.finish(world,false);
    }
    public void finish(Realm world,Body body,Pilgrim killer){
        if(settled)return;
        settled=true;
        applied(body);
        if(disabled)return;
        detach();Ecology.release(world,this);
        if(species!=null&&!species.elite&&!helper()&&killer!=null&&killer.eligible()
            &&!species.temper.equals("passive"))killer.data().win(species.id);
        if(fight!=null&&fight.living())rewarding=fight.finish(world,true);
        else if(helper()&&killer!=null&&killer.eligible()){
            Encounter parent=Encounter.resume(world,master);
            if(parent!=null&&parent.accepts(killer.id())&&parent.involved(killer)){
                parent.helper(killer.id());
                if(species!=null&&species.rank.equals("servant"))killer.data().win(species.id);
            }
        }
    }
}
