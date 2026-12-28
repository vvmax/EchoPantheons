package dev.echopantheons;

import dev.echopantheons.Content.Def;
import dev.echopantheons.Roster.Kind;
import java.util.*;
import java.util.function.Supplier;

/** Language belongs to the reader. Never store localized text in item data or world state. */
enum Language {
    RU, EN;
    static Supplier<Language> client=()->EN;
    private static final String[] REGIONS={"The North","Slavic Lands","Japan","Egypt","Greece","Interworld"};
    private static final String[] TABS={"Overview","Pantheons","Bestiary","Rituals","Recipes","Sites","Charm","Rewards"};
    private static final String[] DIR={"N","E","S","W"};
    private static final String[] RUNES={"Water","Feather","Beast","Human"};
    private static final String[] OATHS={"No bows","No combat potions","No summons"};
    private static final Map<String,String[]> labels=new HashMap<>();
    static{Content.rows("labels",a->labels.put(a[0],a));}

    static Language of(boolean en){return en?EN:RU;}
    static Language locale(String s){return of(s==null||!s.regionMatches(true,0,"ru",0,2));}
    String tr(String ru,String en){return this==EN?en:ru;}
    String item(String id){
        if(this==RU)return Content.name(id);
        String[] row=labels.get(id);
        return row==null?id:row[1];
    }
    String tip(Def d){
        if(Aid.ITEM.equals(d.id))return tr("В бою перевяжите союзника в трёх блоках. Восстановит до 4 HP. Перерыв для обоих 12 с.",
            "Bandage an ally within 3 blocks during a trial to heal up to 4 HP. Both rest for 12s.");
        if(this==RU)return d.tip;
        String[] row=labels.get(d.id);
        return row!=null&&row.length>2?row[2]:"";
    }
    String mob(Kind k){return BattleWords.name(k,this==EN);}
    String move(Kind k,int i){return BattleWords.move(k,i,this==EN);}
    String phases(Kind k,int action){
        if(!k.elite)return "";
        StringJoiner list=new StringJoiner(", ");
        int last=k.phase(0),count=0;
        for(int p=1;p<=last;p++)if(k.inPhase(action,p)){
            list.add(Integer.toString(p));
            count++;
        }
        if(count==0)throw new IllegalArgumentException("Unreachable "+k.id+" / "+action);
        if(count==last)return "";
        return (count==1?tr("Фаза ","Phase "):tr("Фазы ","Phases "))+list;
    }
    String extra(Kind k,int action){
        if(action==Cue.KNIFE)return tr("У двойника","Decoy")+" • "+tr(Cue.resolve(k,action,1).name,
            k.id.equals("loki")?"Blade":"Thorn");
        return tr("Вблизи • "+k.touch(1).name,"Close strike");
    }
    /** One-based action, also used to generate the player reference. */
    String timing(Kind k,int action){
        Roster.Move m=Cue.resolve(k,action,1);
        String wind=tr("Замах ","Wind-up ")+duration(m.wind);
        if(action==Cue.MELEE||action==Cue.KNIFE){
            int next=Cue.resolve(k,action,2).damage;
            return wind+tr(" • базовый урон "," • base damage ")+m.damage+
                (next!=m.damage?tr(", во второй фазе ",", phase 2 ")+next:"");
        }
        if(k.rank.equals("final")){
            if(action<=Convergence.SHADOW)
                wind=tr("Знак ","Sign ")+duration(Convergence.PROMPT)+" + "+wind;
            if(action==Convergence.ROOT_SPEAR||action==Convergence.GLASS_SUN){
                int when=action==Convergence.ROOT_SPEAR?Convergence.SECOND:Convergence.NOON;
                int first=Convergence.power(action,0,m.damage),second=Convergence.power(action,when,m.damage);
                return wind+tr(", второй удар через ",", next hit after ")+duration(when)
                    +tr(" • урон "," • damage ")+first+" + "+second+tr(", всего до ",", up to ")+Convergence.CAP;
            }
        }else{
            int base=Sequence.summons(k,m,1),extra=0,count=0;
            StringJoiner variants=new StringJoiner(", ");
            for(int phase=2;phase<=k.phase(0);phase++)if(k.inPhase(action,phase)){
                int n=Sequence.wind(k,action,phase,false);
                if(n!=m.wind)wind+=tr(", во второй фазе ",", phase 2 ")+duration(n);
                if(Sequence.secondary(k,action,phase)){
                    extra=Sequence.wind(k,action,phase,true);
                    variants.add(Integer.toString(phase));count++;
                }
            }
            if(count>0)wind+=tr(", в связке ",", as a follow-up ")+duration(extra)
                +(count==1?tr(" (фаза "," (phase "):tr(" (фазы "," (phases "))+variants+")";
            if(base>0){
                int next=Sequence.summons(k,m,2);
                return wind+tr(" • призыв до "," • summons up to ")+base
                    +(base==next?"":tr(", во второй фазе до ",", in phase 2 up to ")+next);
            }
        }
        return wind+(m.damage>0?tr(" • базовый урон "," • base damage ")+m.damage:"")
            +((m.flags&Cue.MAGIC)!=0?tr(" • магия"," • magic"):"");
    }
    String region(int index){return (this==EN?REGIONS:Content.REGION)[index];}
    String tab(int index){return (this==EN?TABS:Page.TABS)[index];}
    String dir(int index){return (this==EN?DIR:Blueprint.DIR)[index];}
    String rune(int index){return (this==EN?RUNES:Blueprint.RUNES)[index];}
    String oath(int index){return (this==EN?OATHS:Blueprint.OATHS)[index];}
    String describe(Map<String,Integer> counts){
        StringJoiner text=new StringJoiner(", ");
        for(Map.Entry<String,Integer> e:counts.entrySet())text.add(item(e.getKey())+" ×"+e.getValue());
        return text.toString();
    }
    String duration(int ticks){
        return (ticks%20==0?Integer.toString(ticks/20):Float.toString(ticks/20f).replace('.',this==EN?'.':','))+tr(" с","s");
    }
    String setBonus(int school,int pieces){
        if(pieces==2){
            switch(school){
                case 0:return tr("Иней длится на 25% меньше.","Frost duration −25%.");
                case 1:return tr("Корни держат на 25% меньше.","Root duration −25%.");
                case 2:return tr("Урон от падения −15%.","Fall damage −15%.");
                case 3:return tr("Урон от жара −15%.","Heat damage −15%.");
                case 4:return tr("Шкала окаменения растёт на 15% медленнее.","Petrification builds 15% more slowly.");
                default:throw new IllegalArgumentException("Invalid armour set");
            }
        }
        switch(school){
            case 0:return tr("Урон громовых меток и кольца −15%.","Storm marks and thunder rings deal 15% less damage.");
            case 1:return tr("После освобождения из корней скорость +10% на 2 с. Откат 12 с.","Escape roots for +10% speed for 2s. Cooldown 12s.");
            case 2:return tr("Посадка после воздушного приёма лечит 1 HP. Откат 20 с.","Landing after an aerial move heals 1 HP. Cooldown 20s.");
            case 3:return tr("Песчаная пелена длится на 35% меньше.","Sand haze duration −35%.");
            case 4:return tr("Точный блок даёт +10% скорости на 2 с. Откат 12 с.","A perfect block gives +10% speed for 2s. Cooldown 12s.");
            default:throw new IllegalArgumentException("Invalid armour set");
        }
    }
    String use(Def d){
        if(Aid.ITEM.equals(d.id))return tr("Присесть + ПКМ по союзнику","Sneak + use on an ally");
        if(d.shield()&&Powers.active(d))return tr("Присесть + ПКМ","Sneak + use");
        if(d.charm())return Powers.active(d)?tr("Оберег • Летопись, затем V","Charm • Chronicle, then V"):
                                               tr("Оберег • Летопись","Charm • Chronicle");
        if(d.shield())return tr("Удерживайте ПКМ","Hold use");
        if(Powers.active(d))return tr("ПКМ","Use");
        return "";
    }
    String cost(Def d){
        String wait=d.cooldown==0?"":tr("Откат ","Cooldown ")+duration(d.cooldown);
        if(d.cost==0)return wait;
        return wait+(wait.isEmpty()?"":"   ")+tr("Износ ","Wear ")+d.cost;
    }
    private void wrap(List<String> lines,String text){
        StringBuilder line=new StringBuilder();
        for(String word:text.split(" ")){
            if(line.length()>0&&line.length()+1+word.length()>36){
                lines.add("§7"+line);line.setLength(0);
            }
            if(line.length()>0)line.append(' ');
            line.append(word);
        }
        if(line.length()>0)lines.add("§7"+line);
    }
    List<String> details(Def d,String tag){
        List<String> lines=new ArrayList<>(6);
        String use=use(d),tip=tip(d),cost=cost(d);
        if(!use.isEmpty())lines.add("§e"+use);
        if(!tip.isEmpty())wrap(lines,tip);
        if(!cost.isEmpty())lines.add("§b"+cost);
        if(d.armor){
            wrap(lines,"2/4 • "+setBonus(d.group,2));
            wrap(lines,"4/4 • "+setBonus(d.group,4));
        }
        if(d.shield())wrap(lines,tr("Блок спереди • −60% физического урона, до 12 HP.","Face the blow • block 60% physical damage up to 12 HP."));
        if(tag.startsWith("pair.")){
            String pair=Workshop.describe(tag,this);
            if(!pair.isEmpty())lines.add("§b"+pair);
        }
        if(tag.equals("spent"))lines.add(tr("§cУзел развязан","§cKnot undone"));
        if(tag.equals("ascended"))lines.add(tr("§d✦ Сердце преданий","§d✦ Heart of Legends"));
        if(tag.startsWith("page.")||tag.startsWith("dedicate.")){
            Kind k=Roster.ALL.get(tag.substring(tag.indexOf('.')+1));
            if(k!=null&&k.elite)lines.add("§6"+mob(k));
        }
        return lines;
    }
}
