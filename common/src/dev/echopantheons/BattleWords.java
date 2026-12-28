package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import java.io.*;
import java.util.*;

import static java.nio.charset.StandardCharsets.UTF_8;

/** These are also the names used by the resource-pack subtitles. */
final class BattleWords {
    private static final String[][] names=new String[Roster.ALL.size()][];
    private static final String[] DIR={"N","E","S","W"};
    private BattleWords(){}
    static {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Roster.resource("names.tsv"),UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                String[] row=line.split("\t",-1);
                Kind k=Roster.ALL.get(row[0]);
                if(k==null||row.length!=k.moves.length+2||names[k.number]!=null)throw new IOException(line);
                names[k.number]=row;
            }
            for(String[] words:names)if(words==null)throw new IOException("Missing attack translation");
        }catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    static String name(Kind k,boolean en){return en?names[k.number][1]:k.name;}
    static String move(Kind k,int i,boolean en){return en?names[k.number][i+2]:k.moves[i].name;}
    static String move(Cue c,boolean en){
        if(c.action==Cue.PHASE)return en?"Phase shift":"Смена фазы";
        if(c.phase>1&&c.move.shape.equals("rhythm"))return en?"Four beats":"Четыре доли";
        if(!en)return c.move.name;
        if(c.action==Cue.KNIFE)return c.kind.id.equals("loki")?"Decoy blade":"Decoy thorn";
        if(c.action==Cue.MELEE)return "Close strike";
        return move(c.kind,c.action-1,en);
    }
    private static String direction(String s){
        for(int i=0;i<4;i++)if(s.endsWith(Blueprint.DIR[i]))return DIR[i];
        return "";
    }
    static String caption(String s,boolean en){
        if(!en||s.isEmpty())return s;
        switch(s){
            case "Окаменение • уязвимость +25%":return "Petrified • damage +25%";
            case "Поклон • уязвимость +25%":return "Bowing • damage +25%";
            case "Уязвимость +20%":return "Vulnerable • damage +20%";
            case "Солнце возвращено • уязвимость +25%":return "Sun restored • damage +25%";
            case "Смена половины • 1 с":return "Sides swap in 1s";
            case "Разоблачён":return "Unmasked";
            case "Разворот • 8 → 5":return "Reverse • 8 to 5";
            case "Столкновение • 3 с":return "Collision • 3s";
            case "Подмена сорвана":return "Swap interrupted";
            case "Шаг перекрыт":return "Step blocked";
            case "Тень меняет направление • 1 с":return "Shadow turns in 1s";
            case "Отведено • отойдите от камня":return "Diverted • leave the stone";
            case "Метка закреплена • выйдите из круга":return "Locked • leave the circle";
            case "Разряд • выйдите из полосы":return "Discharge • leave the line";
            case "Погасите огоньки ударами":return "Strike the wisps";
            case "Зеркало погасло":return "Mirror darkened";
            case "Путь перекрыт":return "Path blocked";
            case "Ветер с уступа":return "Wind from the ledge";
            case "Через секунду свет и тень поменяются":return "Light and shade swap in 1s";
            case "Бросок • направление закреплено":return "Lunge • direction locked";
            case "Удерживайте ПКМ на погасшем светильнике":return "Hold use on the unlit lamp";
            case "Свет возвращён":return "Light restored";
            case "Обвал • другие укрытия целы":return "Cave-in • find another shelter";
            case "Равновесие • 3 с":return "Balanced • 3s";
            case "Шлем раскрыт":return "Helm exposed";
            case "След раскрыт":return "Trail exposed";
            case "Опора • оглушение 3 с":return "Pillar • stunned 3s";
            case "Строй • общий выпад через 1 с":return "Phalanx • thrust in 1s";
            case "Огонь зажжён • следите за двузубцем":return "Fire lit • watch the bident";
            case "Поднимитесь по ступеням или покиньте сектор":return "Climb the steps or leave the arc";
            case "Руническое копьё • шагните в сторону":return "Runic lance • sidestep";
            case "Чужое солнце • найдите тень":return "Alien sun • find shade";
            case "Ядро опустилось":return "Core lowered";
            case "Ядро • урон +20%":return "Core • damage +20%";
            case "Ядро • урон +25%":return "Core • damage +25%";
            default:break;
        }
        if(s.startsWith("Солнце • поверните зеркало "))return "Turn mirror "+direction(s);
        if(s.startsWith("Световой щит • зеркало "))return "Light ward • mirror "+direction(s);
        if(s.startsWith("Барабаны  ")){
            String pattern=s.substring("Барабаны  ".length());
            for(int i=0;i<4;i++)pattern=pattern.replace(Blueprint.DIR[i],DIR[i]);
            return "Drums  "+pattern;
        }
        if(s.startsWith("Весы "))return s.replace("Весы","Scales").replace("Анх","Ankh")
                .replace("Солнце","Sun").replace("Перо","Feather").replace("✓","+").replace("→",">");
        if(s.startsWith("Укус "))return s.replace("Укус","Bite").replace("Голова","Head");
        if(s.startsWith("Отражение "))return s.replace("Отражение","Reflection");
        if(s.startsWith("Покой • ярость "))return s.replace("Покой • ярость","Calmed • fury");
        if(s.startsWith("Возвращение имени "))return s.replace("Возвращение имени ","Name restored in ").replace(" с","s");
        return s.replace("⚔ ближний","Melee").replace("⇢ снаряды","Missiles")
                .replace("Без лука","No bows").replace("Без боевых зелий","No combat potions")
                .replace("Без призыва союзников","No summons").replace("⚔ +20%","Damage +20%").replace(" с","s");
    }
}
