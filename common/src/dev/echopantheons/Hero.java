package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** Combat services backed by a real player, or an in-memory player in tests.
 * No object referring to the player is retained in SavedData. */
public abstract class Hero extends Pilgrim {
    public abstract double lookX();
    public abstract double lookY();
    public abstract double lookZ();
    /** View vector alone loses the player's yaw when looking straight up or down. */
    double heading(){return atan2(-lookX(),lookZ());}
    /** A transient item copy for charged attacks. Vanilla 1.7.10 may replace
     * the stack instance while acknowledging ordinary item use. */
    abstract Object heldCopy();
    abstract boolean stillHolding(Object copy);
    public abstract double eye();
    public abstract double vx();
    public abstract double vy();
    public abstract double vz();
    public abstract boolean grounded();
    public abstract boolean wet();
    public abstract boolean holdingGuard();
    public abstract void lower();
    public abstract int armor(int school);
    public abstract float hp();
    public float maxHp(){return 20;}
    public abstract void hp(float n);
    public abstract void heal(float n);
    public abstract void hunger(int n);
    abstract boolean fed();
    public abstract void medicine(String id,int ticks,int strength);
    public abstract void speed(double adjustment);
    public abstract void motion(double x,double y,double z,boolean brace);
    public abstract boolean moveTo(double x,double y,double z);
    public abstract boolean clear(double x,double y,double z);
    public abstract boolean damageBy(Battle.Fighter from,float amount,boolean magic);
    public abstract void overlay(String text);
    public abstract boolean keep();
    abstract List<Target> targets(double x,double y,double z,double radius,boolean includeShots);
    abstract void show(Flourish effect);
    abstract void meter(byte[] message);
    abstract boolean cultivate(Point crop);
    abstract void mend(int slot,int amount);
    public abstract int xp();
    public abstract void xp(int points);
    public static int points(int rawLevel,float progress,int needed,boolean modern){
        long level=min(100000,max(0,rawLevel));
        long first=min(15,level),mid=max(0,min(30,level)-15),last=max(level-30,0);
        long total=modern?first*(first+6)+mid*37+mid*(mid-1)*5/2+last*112+last*(last-1)*9/2:
            first*17+mid*17+mid*(mid-1)*3/2+last*62+last*(last-1)*7/2;
        return (int)min(Integer.MAX_VALUE,total+max(0,round(progress*needed)));
    }
    public final Condition state(){return data().effects;}
    public final void push(double x,double y,double z){
        motion(vx()+x,vy()+y,vz()+z,false);
    }
    public final boolean faces(double x,double z,double cosine){
        return facing(x-x(),z-z(),cosine);
    }
    final boolean facing(double dx,double dz,double cosine){
        double yaw=heading();
        return -dx*sin(yaw)+dz*cos(yaw)>=cosine*hypot(dx,dz)-1e-8;
    }
    public final double passive(String charm){
        if(data().charm().equals(charm))return 1;
        if(!data().charm().equals("woven_crown"))return 0;
        String t=data().get("mark");
        return t.startsWith("pair."+charm+".")||t.endsWith("."+charm)?.5:0;
    }
    public final void attack(){
        engaged();state().cloak=0;
    }
    public final boolean concealed(){
        Condition c=state();
        return c.cloak>now()||c.lure>now();
    }
    public final boolean ready(String key){return data().delay(key,now())==0;}
    public final void delay(String key,int ticks){data().cooldown(key,now(),ticks);}
    public final void engaged(){data().fight(now());}
    public final boolean guarding(){
        Condition c=state();
        return c.held>=0&&c.held<60&&holdingGuard()&&hand().equals(c.guard)&&ready("shield");
    }
    public final boolean exact(){return guarding()&&state().held<(hand().equals("guardian_shield")?13:10);}
    public final boolean raise(){
        Content.Def d=Content.ITEMS.get(hand());
        if(!alive()||observer()||d==null||!d.shield()||!ready("shield"))return false;
        Condition c=state();
        if(c.held>=0){
            if(guarding())return true;
            c.release(this);return false;
        }
        c.held=0;c.guard=d.id;
        return true;
    }
    public final void logout(){
        state().release(this);
        state().directions.stop(this);
        data().disconnect();
    }
    public final boolean activate(String id,int ticks,int wear,boolean slot){
        if(!ready(id)||(slot?data().movingCharm||!id.equals(data().charm()):!id.equals(hand())))return false;
        boolean ascended=!slot&&tag().equals("ascended");
        if(ticks>0)delay(id,ascended?(int)ceil(ticks*.9):ticks);
        if(slot)wearCharm(wear);
        else damage(selected(),wear);
        return true;
    }
}
