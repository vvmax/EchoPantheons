package dev.echopantheons;

import java.util.*;
import dev.echopantheons.Archive.Profile;

/** Server view of a player's main inventory. Armor and offhand never pay a ritual. */
public abstract class Pilgrim {
    public abstract Realm world();
    public abstract UUID id();
    public abstract boolean creative();
    public abstract boolean crouching();
    public abstract boolean observer();
    public abstract boolean alive();
    public abstract double x();
    public abstract double y();
    public abstract double z();
    public abstract void notice(String text);
    public abstract void display(Page page);
    void honor(boolean active){}
    public abstract boolean allowed(Point point);
    public abstract int selected();
    public abstract String key(int slot);
    public abstract String tag(int slot);
    public abstract void tag(int slot,String value);
    public abstract boolean precious(int slot);
    public abstract int amount(int slot);
    public abstract int wear(int slot);
    public abstract void damage(int slot,int amount);
    protected abstract void take(int slot,int count);
    /** Returns the number that actually reached the inventory. No silent discard. */
    public abstract int give(String id,int n,String tag);
    /** Conservative fallback. Native inventories additionally count matching stacks. */
    public boolean roomFor(String id,int n,String tag){
        for(int i=0;i<36;i++)if(amount(i)==0)return true;
        return false;
    }
    protected abstract String encode(int slot);
    protected abstract boolean restore(String data,int damage,String tag,boolean drop);

    /** Insert one decoded stack into the indicated empty slot, without merging. */
    protected abstract boolean recover(String packed,int slot);

    public final Profile data(){return world().archive().profile(id());}
    public final long now(){return world().now();}
    public final boolean eligible(){return alive()&&!observer()&&!creative();}
    public final String hand(){return key(selected());}
    public final String tag(){return tag(selected());}
    public final double distance(Point p){return p.distanceSq(x(),y(),z());}
    public final Point pos(){return new Point((int)Math.floor(x()),(int)Math.floor(y()),(int)Math.floor(z()));}
    public final boolean reach(Point p){return alive()&&!observer()&&distance(p)<=36&&world().loaded(p)&&allowed(p);}

    /** Plan against real slots. Never drain part of a price or substitute a renamed weapon. */
    public final int[] plan(Map<String,Integer> cost){
        int[] counts=new int[36];
        if(creative())return counts;
        for(Map.Entry<String,Integer> entry:cost.entrySet()){
            int need=entry.getValue();
            if(need<=0)return null;
            for(int i=0;i<36&&need>0;i++){
                if(!entry.getKey().equals(key(i))||precious(i))continue;
                int n=Math.min(need,amount(i));
                counts[i]+=n;
                need-=n;
            }
            if(need>0)return null;
        }
        return counts;
    }
    public final int count(String item){
        int n=0;
        for(int i=0;i<36;i++)if(item.equals(key(i))&&!precious(i))n+=amount(i);
        return n;
    }
    public final boolean pay(Map<String,Integer> cost){
        int[] counts=plan(cost);
        if(counts==null)return false;
        for(int i=0;i<counts.length;i++)if(counts[i]>0)take(i,counts[i]);
        return true;
    }
    public final boolean pay(String price){return pay(Content.cost(price));}
    public final boolean consume(String id){
        if(!hand().equals(id)||amount(selected())==0)return false;
        if(!creative())take(selected(),1);
        return true;
    }
    public final void login(){
        Profile p=data();
        if(!p.has("introduced")){
            p.flag("introduced",true);
            p.award(this,"pantheon_codex",1);
            notice("§6Эхо пантеонов §7· §fОткройте Летопись клавишей J. Вкладка «Первые следы» поможет начать.");
        }
    }

    /** Charm keeps the native stack including enchantments, custom name and data components. */
    public final String equip(){
        Profile p=data();
        if(!p.charm().isEmpty())return "Сначала снимите оберег.";
        if(p.busy(now()))return "После боя подождите 5 секунд.";
        Content.Def d=Content.ITEMS.get(hand());
        if(d==null||!d.charm()||amount(selected())!=1)return "Возьмите один оберег в основную руку.";
        String object=encode(selected());
        if(object.isEmpty())return "Не удалось сохранить предмет.";
        p.blob("slot",object);
        p.set("amulet",d.id);p.set("wear",wear(selected()));p.set("mark",tag());
        take(selected(),1);
        return "Надет оберег «"+d.name+"».";
    }
    public final String remove(boolean death){
        Profile p=data();
        if(p.charm().isEmpty())return "Оберег не надет.";
        if(!death&&p.busy(now()))return "После боя подождите 5 секунд.";
        if(!restore(p.blob("slot"),p.number("wear"),p.get("mark"),death))
            return "Освободите одно место в инвентаре.";
        clearCharm();
        return "Оберег снят.";
    }
    public final void clearCharm(){
        Profile p=data();
        p.blob("slot","");p.set("amulet","");p.set("wear",0);p.set("mark","");
    }
    public final void wearCharm(int cost){
        if(creative()||cost<=0)return;
        Profile p=data();
        Content.Def d=Content.ITEMS.get(p.charm());
        if(d==null)return;
        p.add("wear",cost);
        if(p.number("wear")>=d.durability){
            clearCharm();notice("§c"+d.name+" · оберег разрушен");
        }
    }
}
