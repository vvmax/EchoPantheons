package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import dev.echopantheons.Content.Def;

/** The calling page also revalidates the altar, distance, busy state and page nonce. */
final class Workshop {
    private Workshop(){}
    static final List<String> PASSIVE=Collections.unmodifiableList(Arrays.asList(
        "burial_ward","feather_ward","forest_ward","noon_ward","burial_wrap","scarab_ward"));
    static String price(Def d){
        return d.charm()?"string:2 gold_nugget":d.armor?"iron_ingot woven_cloth":"iron_ingot:2";
    }
    static boolean bonus(Hero p){
        return p.data().charm().equals("forge_ward")&&p.ready("forge_ward");
    }
    static int gain(Hero p,Def d){
        int base=max(1,d.durability/4);
        return min(p.wear(p.selected()),bonus(p)?(int)round(base*1.2):base);
    }
    static boolean canUpgrade(Def d){
        return d!=null&&d.divine()&&d.weapon()&&!d.id.equals("abundance_bowl");
    }
    private static boolean possible(Hero p){
        return p.alive()&&!p.observer()&&!p.data().busy(p.now());
    }
    static String fix(Hero p,String expected){
        if(!possible(p))return "Дождитесь окончания боя.";
        Def d=Content.ITEMS.get(p.hand());
        if(d==null||!d.id.equals(expected)||d.durability==0||p.amount(p.selected())!=1)return "Возьмите прежний предмет в руку.";
        int n=gain(p,d);
        if(n<=0)return "Этот предмет цел.";
        boolean improved=bonus(p);
        if(!p.pay(price(d)))return "Нужно "+Content.describe(Content.cost(price(d)))+".";
        p.mend(p.selected(),n);
        if(improved)p.activate("forge_ward",1200,1,true);
        (improved?Chime.FORGE:Chime.REPAIR).send(p);
        return "Восстановлено • "+n;
    }
    static String ascend(Hero p,String expected){
        if(!possible(p))return "Дождитесь окончания боя.";
        if(!p.hand().equals(expected)||!canUpgrade(Content.ITEMS.get(p.hand()))||p.amount(p.selected())!=1)
            return "Возьмите прежнее оружие в руку.";
        if(!p.tag().isEmpty())return "На оружии уже есть знак.";
        if(!p.pay("heart_of_legends"))return "Нужно Сердце преданий.";
        p.tag(p.selected(),"ascended");
        Chime.REPAIR.send(p);
        return "Сердце преданий вплетено в оружие.";
    }
    static String pair(String a,String b){
        return PASSIVE.contains(a)&&PASSIVE.contains(b)&&!a.equals(b)?"pair."+a+"."+b:"";
    }
    static String describe(String tag){
        String[] parts=tag.split("\\.");
        if(parts.length!=3||tag.isEmpty()||!tag.equals(pair(parts[1],parts[2])))return "";
        return Content.name(parts[1])+" + "+Content.name(parts[2]);
    }
    static String weave(Hero p,String tokens){
        if(!possible(p))return "Дождитесь окончания боя.";
        String[] args=tokens.split(":");
        if(args.length!=2)return "Выберите два разных свойства.";
        String tag=pair(args[0],args[1]);
        if(tag.isEmpty())return "Выберите два разных свойства.";
        String price="blank_crown "+args[0]+" "+args[1];
        if(p.plan(Content.cost(price))==null)return "Нужны пустой венец и оба оберега.";
        if(!p.roomFor("woven_crown",1,tag)||p.give("woven_crown",1,tag)!=1)return "Нужно свободное место.";
        // The output cannot match any ingredient. Inventory access is synchronous on the server.
        if(!p.pay(price))throw new IllegalStateException("Inventory changed during weaving");
        Chime.REPAIR.send(p);
        return "Создан венец • "+describe(tag);
    }
}
