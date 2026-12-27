package dev.echopantheons;

import java.io.*;
import java.util.*;
import java.util.function.Consumer;
import java.nio.charset.StandardCharsets;

/** Platform-independent item, recipe, reward and rite definitions. */
public final class Content {
    private Content() {}
    public static final String[] SCHOOL = {"norse","slavic","japanese","egyptian","greek"};
    public static final String[] REGION = {"Север","Славяне","Япония","Египет","Греция","Междумирье"};
    public static final String[] MARKER = {"runestone","slavic_marker","japanese_marker","egyptian_marker","greek_marker"};
    public static final String[] CHIEFS = {"odin","perun","amaterasu","ra","zeus"};
    public static final String[] SEEDS = {"rice_seed","flax_seed","cucumber_seed","olive_sapling"};
    public static final Map<String,String> HELD = new LinkedHashMap<>();
    public static final Map<String,Def> ITEMS = new LinkedHashMap<>();
    public static final Map<String,String> VANILLA = new LinkedHashMap<>();
    public static final Map<String,Rite> RITES = new LinkedHashMap<>();
    public static final Map<String,Loot> LOOT = new LinkedHashMap<>();
    public static final List<Recipe> RECIPES = new ArrayList<>();
    // Common loot may come from several species. Keep every link in the
    // order of the catalog, with personal rewards before ordinary drops.
    static final Map<String,Set<String>> SOURCES=new LinkedHashMap<>();
    private static void source(String key,String mob){
        SOURCES.computeIfAbsent(key,k->new LinkedHashSet<>()).add(mob);
    }

    static void rows(String file,Consumer<String[]> reader) {
        try(BufferedReader br=new BufferedReader(new InputStreamReader(Roster.resource(file+".tsv"),StandardCharsets.UTF_8))) {
            for(String s;(s=br.readLine())!=null;)reader.accept(s.split("\t",-1));
        } catch(IOException ex){throw new IllegalStateException(file,ex);}
    }
    static {
        rows("held", a->HELD.put(a[0],a[1]));
        rows("materials", a->VANILLA.put(a[0],a[1]));
        rows("objects", a->ITEMS.put(a[0],new Def(a)));
        rows("powers", a->{
            Def d=ITEMS.get(a[0]);
            d.source=a[1]; d.cooldown=Integer.parseInt(a[2]); d.cost=Integer.parseInt(a[3]); d.tip=a[4];
        });
        rows("recipes", a->{
            Recipe recipe=new Recipe(a);
            ITEMS.get(a[0]).recipes.add(recipe);
            RECIPES.add(recipe);
        });
        rows("rituals", a->{
            Rite r=new Rite(a);
            RITES.put(a[0],r);
            for(String k:r.rewards.keySet())source(k,a[0]);
        });
        rows("spoils", a->{
            Loot l=new Loot(a);
            LOOT.put(a[0],l);
            for(String k:l.drops)source(k.split(":")[0],a[0]);
        });
    }

    public static String name(String id) {
        Def d=ITEMS.get(id);
        return d==null?VANILLA.getOrDefault(id,id):d.name;
    }
    public static String describe(Map<String,Integer> counts) {
        return Language.RU.describe(counts);
    }
    public static Map<String,Integer> cost(String spec) {
        Map<String,Integer> result=new LinkedHashMap<>();
        if(spec.isEmpty()||spec.equals("-"))return result;
        for(String word:spec.split(" ")){
            String[] pair=word.split(":");
            int n=pair.length>1?Integer.parseInt(pair[1]):1;
            if(n<=0||n>64||(!ITEMS.containsKey(pair[0])&&!VANILLA.containsKey(pair[0])))
                throw new IllegalArgumentException("Invalid item count "+word);
            result.merge(pair[0],n,Integer::sum);
        }
        return result;
    }
    public static final class Def {
        public final String id,name,cat;
        public final int group,durability,attack;
        public final boolean block,armor,seed,fixture;
        public final List<Recipe> recipes=new ArrayList<>();
        public String source="",tip="";
        public int cooldown,cost;
        Def(String[] a) {
            id=a[0];name=a[1];cat=a[2];group=Integer.parseInt(a[3]);
            if(group<0||group>5)throw new IllegalArgumentException("Unknown pantheon for "+id);
            durability=Integer.parseInt(a[4]);attack=Integer.parseInt(a[5]);
            seed=cat.equals("seed");
            fixture=cat.equals("fixture");
            block=seed||fixture||cat.equals("block")||cat.equals("altar")||cat.equals("tree");
            armor=cat.equals("helmet")||cat.equals("chestplate")||cat.equals("leggings")||cat.equals("boots");
        }
        public boolean unique(){
            return durability>0||cat.equals("altar")||cat.equals("book")||cat.equals("page")||cat.equals("tablet");
        }
        public boolean divine(){
            return !source.isEmpty()&&Roster.ALL.get(source).elite&&!Roster.ALL.get(source).rank.equals("mini");
        }
        public boolean weapon(){return cat.equals("weapon")||cat.equals("staff")||cat.equals("relic");}
        public boolean charm(){return cat.equals("charm");}
        public boolean shield(){return cat.equals("shield");}
        public int defence(){
            switch(cat){
                case "helmet":return 3;
                case "chestplate":return 7;
                case "leggings":return 6;
                case "boots":return 2;
                default:return 0;
            }
        }
    }

    public static final class Recipe {
        public final String output;
        public final int count;
        public final boolean shaped;
        public final String[] slots;
        public final Map<String,Integer> ingredients=new LinkedHashMap<>();
        Recipe(String[] a){
            output=a[0];count=Integer.parseInt(a[1]);shaped=a[2].equals("1");slots=a[3].split(" ");
            for(String id:slots)if(!id.equals("."))ingredients.merge(id,1,Integer::sum);
        }
    }
    public static final class Rite {
        public final Roster.Kind kind;
        public final char layout;
        public final int size;
        public final Set<String> rules;
        public final List<Map<String,Integer>> prices=new ArrayList<>();
        public final Map<String,Integer> rewards;
        Rite(String[] a){
            kind=Roster.ALL.get(a[0]);layout=a[1].charAt(0);size=Integer.parseInt(a[2]);
            rules=new LinkedHashSet<>(Arrays.asList(a[3].split(" ")));
            for(String spec:a[4].split("/"))prices.add(cost(spec));
            rewards=cost(a[5]);
        }
        public boolean has(String rule){return rules.contains(rule);}
        public boolean mini(){return layout=='M';}
        public boolean finale(){return layout=='F';}
        public int cooldown(){return mini()?24000:finale()?4800:kind.chief?2400:1200;}
        public String[] sockets(){
            if(finale())return CHIEFS;
            if(layout!='O')return new String[0];
            String[] names=new String[4];
            for(Roster.Kind k:Roster.ALL.values())if(k.group==kind.group&&k.rank.equals("god"))names[k.number%14]=k.id;
            return names;
        }
    }
    public static final class Loot {
        public final int xp;
        public final String[] drops;
        Loot(String[] a){xp=Integer.parseInt(a[1]);drops=a[2].equals("-")?new String[0]:a[2].split(" ");}
        public Map<String,Integer> roll(Random random){
            Map<String,Integer> counts=new LinkedHashMap<>();
            for(String drop:drops){
                String[] pair=drop.split(":");
                String[] range=pair.length==1?new String[]{"1"}:pair[1].split("-");
                int min=Integer.parseInt(range[0]),max=Integer.parseInt(range[range.length-1]);
                int n=min+random.nextInt(max-min+1);
                if(n>0)counts.put(pair[0],n);
            }
            return counts;
        }
    }
}
