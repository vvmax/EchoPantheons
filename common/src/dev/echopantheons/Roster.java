package dev.echopantheons;

import java.io.*;
import java.util.*;

public final class Roster {
    public static final String DOMAIN="echopantheons";
    public static final Map<String, Kind> ALL;
    static {
        Map<String,Kind> kinds=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(resource("roster.tsv"),"UTF-8"))) {
            for(String line;(line=in.readLine())!=null;) {
                Kind k=new Kind(line.split("\t",-1),kinds.size());
                if(kinds.put(k.id,k)!=null) throw new IOException("Duplicate "+k.id);
            }
        } catch(IOException ex){throw new ExceptionInInitializerError(ex);}
        if(kinds.size()!=73) throw new IllegalStateException("Roster is incomplete");
        ALL=Collections.unmodifiableMap(kinds);
    }
    public static InputStream resource(String name) throws IOException {
        InputStream s=Roster.class.getResourceAsStream("/assets/"+DOMAIN+"/"+name);
        if(s==null) throw new FileNotFoundException(name);
        return s;
    }
    public static final class Kind {
        public final String id,name,rank,temper;
        public final int number,group,hp;
        public final float width,height,speed;
        public final Move[] moves;
        public final boolean elite,chief,flying,aquatic;
        Kind(String[] a,int index){
            number=index;id=a[0];name=a[1];group=Integer.parseInt(a[2]);rank=a[3];hp=Integer.parseInt(a[4]);
            width=Float.parseFloat(a[5]);height=Float.parseFloat(a[6]);speed=Float.parseFloat(a[7]);temper=a[8];
            chief=rank.equals("chief")||rank.equals("final");
            elite=chief||rank.equals("god")||rank.equals("mini");
            flying=Arrays.asList("northern_raven","sacred_owl","temple_ibis","hitodama","harpy","karasu_tengu").contains(id);
            aquatic=Arrays.asList("nile_crocodile","kappa_scout","kappa_elder","vodyanoy","sobek","poseidon").contains(id);
            String[] defs=a.length==9&&temper.equals("passive")?new String[0]:a[9].split(";");
            light=touch();strong=id.equals("thor")?new Move("10 0 cone 9 3 48 push Взмах"):light;
            moves=new Move[defs.length];
            for(int i=0;i<defs.length;i++)moves[i]=new Move(defs[i]);
        }
        private final Move light,strong;
        Move touch(int phase){return phase>1?strong:light;}
        int pace(){
            switch(id){
                case "thor":case "loki":case "tyr":case "susanoo":case "sekhmet":case "ares":return 30;
                case "nameless":case "cyclops_smith":case "solar_scarab":case "sphinx_guardian":case "oni_chieftain":case "kappa_elder":case "vodyanoy":case "mountain_troll":case "hel":case "mokosh":case "stribog":case "tsukuyomi":case "amaterasu":case "ra":return 40;
                default:return 36;
            }
        }
        private Move touch(){
            switch(id){
                case "nameless":return new Move("12 0 cone 8 4 54 cut Касание пустоты");
                case "leshy":return new Move("11 0 cone 5 3.2 45 root Удар корневым посохом");
                case "draugr_jarl":return new Move("12 0 cone 5 3.1 48 cut Топор ярла");
                case "mountain_troll":return new Move("13 0 cone 6 3.5 50 push Кулак");
                case "valkyrie_trial":return new Move("10 0 line 5 3.6 .7 cut Острие");
                case "loki":return new Move("9 0 cone 5 2.4 38 cut Кинжал");
                case "hel":return new Move("12 0 cone 6 2.7 42 magic Холодное касание");
                case "tyr":case "susanoo":return new Move("10 0 cone 7 3 48 cut Разрез");
                case "veles":case "anubis":return new Move("10 0 cone 6 2.8 48 push Посох");
                case "mokosh":return new Move("12 0 cone 5 2.7 40 magic Нить");
                case "stribog":return new Move("12 0 cone 4 2.7 46 magic Порыв");
                case "dazhbog":case "athena":return new Move("11 0 line 6 3.2 .68 cut Острие копья");
                case "minotaur":return new Move("12 0 cone 5 3.2 52 cut Топор");
                case "medusa":return new Move("11 0 cone 4 2.8 41 cut Змеи");
                case "zeus":return new Move("11 0 cone 8 3.2 49 push Удар");
                case "embalmed_guardian":return new Move("11 0 cone 5 3 48 cut Хопеш");
                case "solar_scarab":return new Move("11 0 cone 4 2.7 46 cut Жвалы");
                case "sphinx_guardian":return new Move("12 0 cone 5 3 46 cut Лапа");
                case "sobek":case "set":return new Move("11 0 cone 7 3.1 48 push Посох");
                case "kappa_elder":return new Move("11 0 cone 3 2.5 46 push Толчок");
                case "oni_chieftain":return new Move("12 0 cone 6 3.3 48 cut Канабо");
                case "fujin":return new Move("10 0 cone 5 2.7 43 push Ладонь");
                case "raijin":return new Move("10 0 cone 6 2.6 43 push Палочка");
                case "tsukuyomi":return new Move("12 0 cone 5 2.7 40 magic Осколок зеркала");
                case "amaterasu":return new Move("12 0 cone 7 3 42 magic Свет");
                case "ra":return new Move("12 0 cone 8 3 42 magic Солнечный посох");
                case "odin":return new Move("11 0 line 8 3.6 .8 cut Выпад Гунгнира");
                case "ares":case "sekhmet":case "poseidon":case "hades":
                    return new Move("10 0 line 7 3.5 .78 cut Выпад");
                default:return new Move("10 0 cone "+(rank.equals("mini")?4:chief?8:7)+" 3 48 push Взмах");
            }
        }
        boolean decoys(){return id.equals("loki")||id.equals("leshy");}
        /** One-based move number. Does not include range, summons or cooldowns. */
        boolean inPhase(int action,int phase){
            if(phase<1||phase>phase(0)||action<1||action>moves.length)return false;
            if(rank.equals("final"))return (action>Convergence.SHADOW)==(phase==3);
            if(id.equals("solar_scarab")&&action==3)return phase==1;
            if(id.equals("ra")&&action==3)return phase==2;
            if(chief&&action==4)return phase>=(id.equals("perun")?2:3);
            return true;
        }
        /** Phase gates, in percent. The HUD uses the very same gates. */
        int threshold(int next){
            if(!elite||next<2||next>4)return 0;
            if(rank.equals("final"))return next==2?75:next==3?45:15;
            if(chief)return next==2?60:next==3?30:0;
            if(next!=2)return 0;
            return rank.equals("mini")&&!id.equals("mountain_troll")?40:50;
        }
        public int phase(double ratio){
            for(int i=4;i>=2;i--){
                int gate=threshold(i);
                if(gate>0&&ratio<=gate/100.+.0000001)return i;
            }
            return 1;
        }
    }
    public static final class Move {
        public final String shape,effect,name;
        public final int wind,recovery,damage,flags;
        public final double reach,width;
        Move(String spec){
            String[] a=spec.split(" ",8);
            wind=Integer.parseInt(a[0]);recovery=Integer.parseInt(a[1]);shape=a[2];
            damage=Integer.parseInt(a[3]);reach=Double.parseDouble(a[4]);width=Double.parseDouble(a[5]);
            effect=a[6];name=a[7];
            flags=(shape.equals("pierce")?Cue.PIERCING:0)|(effect.equals("sky")?Cue.SKY:0)
                |(shape.equals("gaze")?Cue.GAZE:0)
                |(effect.matches("magic|sky|frost|fire|blind|stone|veil|bind|gale|bubbles")?Cue.MAGIC:0);
        }
        public double hammerDistance(double tick){
            return reach*Math.min(18,Math.min(tick+1,36-tick))/18.;
        }
        public int duration(){
            switch(shape){
                case "ring":return (int)Math.ceil(reach/.42);
                case "hammer":return 36;
                case "leap":return 13;
                case "bolt":case "dash":case "wave":return (int)Math.ceil(reach/.85);
                case "combo":case "beats":return 29;
                case "vortex":case "wind":case "half":case "garden":return 80;
                case "gaze":case "orbit":case "storm":case "rails":return 60;
                case "guard":case "parry":case "sweep":return 30;
                case "snake":return 24;
                case "scales":return 60;
                default:return 1;
            }
        }
    }
}
