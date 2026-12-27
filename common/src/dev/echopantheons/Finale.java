package dev.echopantheons;

import dev.echopantheons.Archive.Row;
import dev.echopantheons.Battle.Fighter;
import static dev.echopantheons.Observatory.*;
import static java.lang.Math.*;

/** The five restored signs and the death clock belong to the encounter,
 * not a particular player's connection or an altar in the other dimension. */
final class Finale {
    static final int ALL=31, OPEN=1<<15, FALL=1<<16, STEP=17, LIT=22, CROWNED=1<<27, ERASED=1<<28;
    static final int DISSOLVE=100;
    private static final String[] NAMES={"Руна","Дуб","Зеркало","Солнце","Лавр"};
    private static final String[] EN={"Rune","Oak","Mirror","Sun","Laurel"};
    private static String sign(Pilgrim p,int slot){return p.lang()==Language.EN?EN[slot]:NAMES[slot];}
    private int shown=-1,mode;
    private boolean closing;
    int mode(){return mode;}

    static boolean locked(Encounter e,int slot,long now){
        return Retinue.locked(e.record,slot,now);
    }
    private static void set(Realm w,Point p,int mode){
        if(w.loaded(p)&&w.at(p).equals(PYLON)&&w.mode(p)!=mode)w.place(p,PYLON,mode);
    }
    private static void illuminate(Realm w,Point c,int slot,boolean lit){
        Point base=pillar(c,slot);
        set(w,base,lit?slot+1:0);
        set(w,base.plus(0,1,0),lit?slot+9:8);
    }
    private static String tip(Pilgrim p,String message){
        if(p instanceof Hero)((Hero)p).overlay(message);
        return message;
    }
    static String use(Pilgrim p,Row room,Point clicked){
        if(room==null||!p.eligible()||!room.has("battle")||room.has("closed"))return tip(p,p.tr("Знак в центре начинает бой.","Use the central sign to begin."));
        Realm w=p.world();
        Encounter e=Encounter.resume(w,room.get("key"));
        if(e==null||!e.living()||!e.accepts(p.id())||!e.involved(p)||e.preparing())return tip(p,p.tr("Дождитесь начала боя.","Wait for the fight to begin."));
        int slot=0;
        for(;slot<5;slot++){
            Point base=pillar(e.center,slot);
            if(base.equals(clicked)||base.plus(0,1,0).equals(clicked))break;
        }
        if(slot==5)return "";
        Point base=pillar(e.center,slot);
        Row d=e.record;
        if(!d.has("erased"))return tip(p,"§b"+sign(p,slot)+p.tr(" • знак пока горит"," • sign still lit"));
        int marks=d.number("signs");
        if((marks&1<<slot)!=0)return tip(p,"§a"+sign(p,slot)+p.tr(" • восстановлено"," • restored"));
        if(p.distance(base)>9)return tip(p,p.tr("Подойдите на три блока.","Move within three blocks."));
        if(!w.loaded(clicked)||!w.at(clicked).equals(PYLON)
             ||!Sight.toBlock(p,base.plus(0,1,0)))
            return tip(p,p.tr("Путь перекрыт.","The path is blocked."));
        if(locked(e,slot,w.now())){
            p.data().effects.channel.cancel();
            return tip(p,p.tr("§cПаразит руны • ударьте по нему снаружи","§cRune leech • strike it from the outside"));
        }
        if(!p.data().effects.channel.hold(p,base,e.token,30))return "";
        marks|=1<<slot;
        d.set("signs",marks);
        e.objective(p.id());
        illuminate(w,e.center,slot,true);
        if(marks==ALL)d.set("revealed",w.now()+100);
        for(Pilgrim other:w.players())if(e.accepts(other.id()))
            other.notice(marks==ALL?other.tr("§aВсе знаки восстановлены • ядро получает на 20% больше урона 5 с.","§aAll signs restored • core takes 20% more damage for 5s.")
                :"§b"+sign(other,slot)+other.tr(" • восстановлено "," • restored ")+Integer.bitCount(marks)+"/5");
        return sign(p,slot);
    }

    /** Apply resistance only to the part of a hit that crosses into phase II. */
    static float incoming(Battle b,float hp,float maxHP,float amount){
        if(b.seals==ALL)return b.weakened()?amount*(b.phase()==4?1.25f:1.2f):amount;
        float exposed=max(0,hp-maxHP*.75f);
        if(amount>exposed)amount=exposed+(amount-exposed)*.2f;
        return min(amount,max(0,hp-maxHP*.45f));
    }

    /** Native modifier hooks may still add damage after Battle.incoming.
     * Enforce the threshold against the actual health write as well. */
    static float clamp(Encounter e,float next,float maxHP){
        if(e==null||!e.living())return next;
        Row d=e.record;
        if(d.has("fading"))return .01f;
        if(d.number("signs")!=ALL)return max(next,maxHP*.45f);
        if(next>0)return next;
        d.set("fading",DISSOLVE);
        return .01f;
    }
    private static String status(Encounter e,long now,int marks){
        StringBuilder text=new StringBuilder("Щит 80% • ");
        for(int i=0;i<5;i++){
            boolean lit=(marks&1<<i)!=0;
            text.append(lit?"§b◆":locked(e,i,now)?"§c×":"§7◇");
        }
        return text.append("§f  ").append(Integer.bitCount(marks)).append("/5").toString();
    }
    static void release(Fighter f){
        if(f.raid()!=null)f.raid().record.flag("dismissed",true);
        for(Fighter actor:f.children("rune_leech"))actor.release();
        for(Fighter actor:f.children("echo_sentry"))actor.release();
    }

    /** Called even without a target so the last attack cannot run after the
     * decisive hit. A positive result requests the single native XP payout. */
    int pulse(Battle b,Fighter f){
        Encounter e=f.raid();
        if(e==null||!e.living())return 0;
        Realm w=f.realm();Row d=e.record;
        int fade=d.number("fading");
        if(fade>0){
            if(!closing){
                closing=true;
                b.cancel(f);release(f);
            }
            mode=FALL|OPEN|CROWNED|((DISSOLVE-min(DISSOLVE,fade))/4<<STEP);
            f.state(mode);
            f.caption("Возвращение имени • "+((fade+19)/20)+" с");
            if(fade==1)return 1;
            d.set("fading",fade-1);return -1;
        }
        if(f.healthRatio()>.750001&&!d.has("erased"))return 0;
        if(!d.has("erased")){
            d.flag("erased",true);
            for(Pilgrim p:w.players())if(e.accepts(p.id()))
                p.notice(p.tr("§eСтирание • у пяти погасших пилонов удерживайте ПКМ 1,5 с. Стойте на месте.","§eErasure • stand still and hold use on each of the five dark pylons for 1.5s."));
        }
        int marks=d.number("signs")&ALL;
        b.seals=marks;
        if(marks==ALL&&d.time("revealed")>w.now())b.weaken((int)min(100,d.time("revealed")-w.now()));
        if(shown!=marks){
            shown=marks;
            for(int i=0;i<5;i++)illuminate(w,e.center,i,(marks&1<<i)!=0);
        }
        int next=marks<<LIT;
        if(marks!=ALL){
            Retinue.wave(e,f);
            next|=ERASED;
            for(int i=0;i<5;i++)if(locked(e,i,w.now()))next|=1<<(STEP+i);
        }
        else if(b.phase()==4)next|=CROWNED;
        if(marks==ALL&&(b.weakened()||f.healthRatio()<=.150001||b.phase()==3&&b.quiet()))next|=OPEN;
        if(next!=mode){mode=next;f.state(b.state());}
        if(w.now()%5==0){
            if(marks!=ALL)f.caption(status(e,w.now(),marks)+(b.busy()?" • "+b.label():""));
            else if(b.weakened())f.caption((b.busy()?b.label()+" • ":"Ядро • ")+(b.phase()==4?"урон +25%":"урон +20%"));
            else if(!b.busy()&&b.phase()==3&&b.quiet())f.caption("Ядро опустилось");
        }
        return 0;
    }
}
