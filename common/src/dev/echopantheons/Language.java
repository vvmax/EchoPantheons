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
        if(this==RU)return d.tip;
        String[] row=labels.get(d.id);
        return row!=null&&row.length>2?row[2]:"";
    }
    String mob(Kind k){return BattleWords.name(k,this==EN);}
    String move(Kind k,int i){return BattleWords.move(k,i,this==EN);}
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
    String use(Def d){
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
