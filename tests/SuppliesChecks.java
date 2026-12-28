package dev.echopantheons;

import dev.echopantheons.Content.*;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.JournalChecks.*;
import java.util.*;

public final class SuppliesChecks {
    static int paths;
    /** Execute each recipe one batch at a time against the previous results. */
    static void craft(Guest p,Supplies list){
        p.supply(list.materials);
        batches(p,list);
        check(p.pay(list.build)&&p.pay(list.terrain)&&p.pay(list.equipment)&&p.pay(list.attune)&&p.pay(list.offering),"incomplete packing list");
        check(p.pay(list.spare),"missing spare");
        for(int count:p.counts)check(count==0,"unaccounted item");
    }
    private static void batches(Guest p,Supplies list){
        for(Map.Entry<Recipe,Integer> step:list.crafts.entrySet()){
            Recipe recipe=step.getKey();
            for(int i=0;i<step.getValue();i++){
                check(p.pay(recipe.ingredients),"ingredients for "+recipe.output+" out of order");
                check(p.give(recipe.output,recipe.count,"")==recipe.count,"no space for "+recipe.output);
            }
        }
    }
    /** Enumerate the order of the five pantheons. A single player stores
     * unrelated goods between rituals and keeps every earned seal on hand.
     * Only the recorded rewards may contribute seals to the next ritual. */
    private static final class Traveler extends Guest {
        int peak;
        Traveler(){super(new SandboxWorld());}
        @Override public int give(String id,int n,String tag){
            int delivered=super.give(id,n,tag),used=0;
            for(int count:counts)if(count>0)used++;
            peak=Math.max(peak,used);
            return delivered;
        }
        void visit(Rite rite,int variant){
            String id=rite.kind.id;
            for(int i=0;i<36;i++)if(amount(i)>0&&!key(i).endsWith("_seal"))take(i,amount(i));
            Supplies list=new Supplies(Blueprint.get(id),variant==1&&rite.prices.size()>1?1:0);
            for(Map.Entry<String,Integer> entry:list.materials.entrySet()){
                String key=entry.getKey();
                int n=entry.getValue();
                if(key.endsWith("_seal"))check(count(key)==n,"unearned "+key+" before "+id);
                else check(give(key,n,"")==n,"supplies "+id+" "+key);
            }
            batches(this,list);
            check(pay(list.build)&&pay(list.terrain)&&pay(list.equipment)&&pay(list.attune)&&pay(list.offering),
                "shortage in "+id);
            for(Map.Entry<String,Integer> item:rite.rewards.entrySet()){
                data().award(this,item.getKey(),item.getValue());
                check(data().pending(item.getKey())==0,"no room for "+item.getKey());
            }
        }
        void route(int[] order,int variant){
            for(int school:order)for(Rite r:Content.RITES.values())
                if(r.kind.group==school&&!(variant==2&&r.mini()))visit(r,variant);
            visit(Content.RITES.get("nameless"),variant);
            check(count("heart_of_legends")==1&&count("star_shard")==4&&count("blank_crown")==1,"final loot");
            for(int i=0;i<36;i++)check(!key(i).endsWith("_seal"),"unspent "+key(i));
        }
    }
    private static int routes,peak;
    private static void orders(int[] order,int index,int used){
        if(index==order.length){
            for(int variant=0;variant<3;variant++){
                Traveler p=new Traveler();
                p.route(order,variant);
                peak=Math.max(peak,p.peak);routes++;
            }
            return;
        }
        for(int i=0;i<5;i++)if((used&(1<<i))==0){
            order[index]=i;orders(order,index+1,used|(1<<i));
        }
    }
    static void plan(Blueprint b,int choice){
        String id=b.rite.kind.id;
        Supplies list=new Supplies(b,choice);
        check(list.build.get(b.controller)==1,"one controller");
        check(list.build.containsKey("dedication_tablet")==b.controller.equals("pantheon_altar"),id);
        check(list.attune.size()==b.sockets.length+(b.rite.finale()?1:0),"sockets "+id);
        Set<String> plants=new HashSet<>(Arrays.asList("rice","cucumber","olive_branch","olive","flax"));
        for(String key:list.materials.keySet())check(Content.VANILLA.containsKey(key)||plants.contains(key)||key.endsWith("_seal"),"locked "+key);
        SandboxWorld w=new SandboxWorld();
        craft(w.guest(),list);
        if(id.equals("thor")){
            check(list.materials.equals(Content.cost("stone_bricks:16 lapis_lazuli:3 iron_ingot:15 stick:2 glass_bottle sugar wheat gold_nugget")),"first summon "+list.materials);
            check(list.spare.equals(Content.cost("runestone:3")),"share first runestone batch");
        }
        if(id.equals("veles"))check(list.build.get("oak_log")==8&&list.terrain.get("oak_log")==1,"oak inside radius");
        if(id.equals("set"))check(list.terrain.get("sand")==16&&list.materials.get("sand")>16,"sand for signs and floor");
        if(id.equals("mokosh"))check(list.water==1,"one source");
        if(id.equals("anubis")||id.equals("hel")||id.equals("hades"))check(list.solids>=1,"roof");
        if(list.water>0)check(list.equipment.get("bucket")==1,"reuse the bucket");
        int radius=b.planRadius(),unit=119/(radius*2+1);
        for(Blueprint.Cell cell:b.cells){
            check(Math.abs(cell.offset.x)<=radius&&Math.abs(cell.offset.z)<=radius,"off map "+id);
            check(unit>=5,"cells too small");
        }
        for(Language lang:Language.values()){
            Guest p=w.guest();p.language=lang;
            Map<String,String> before=w.archive.snapshot();
            int[] counts=p.counts.clone();
            Journal.open(p,"supplies:"+id+":"+choice,null);
            LanguageChecks.validate(p.page,lang);render(p.page);
            check(p.page.title.contains(lang.mob(b.rite.kind)),"wrong list");
            check(w.archive.snapshot().equals(before)&&Arrays.equals(counts,p.counts),"view charged a cost");
            int count=0;
            for(Page.Row row:p.page.rows)if(row.kind==Page.RECIPE)count++;
            check(count==list.crafts.size(),"missing step "+id);
        }
        paths++;
    }
    static void terrain(){
        for(String id:new String[]{"veles","mokosh"}){
            SandboxWorld w=new SandboxWorld();
            Guest p=w.guest();
            Archive.Site s=RitualChecks.prepare(w,p,id);
            boolean oak=id.equals("veles");
            Point q=CENTER.plus(5,oak?0:-1,2);
            w.place(q,oak?"air":"water",oak?0:3);
            check(!Ritual.preview(p,s).valid(),id+" missed "+(oak?"distant oak":"flowing water"));
            w.place(CENTER.plus(0,7,0),oak?"oak_log":"water",0);
            check(!Ritual.preview(p,s).valid(),"outside sphere");
            w.place(CENTER.plus(0,6,0),oak?"oak_log":"water",0);
            check(Ritual.preview(p,s).valid(),"top of sphere");
        }
    }
    static void guidance(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();
        Journal.open(p);click(p,"Как начать");render(p.page);
        click(p,"Тренировка");click(p,"Закрепить");
        check(p.data().get("goal").equals("draugr_jarl")&&!p.data().known("draugr_jarl"),"pin is not knowledge");
        w.archive.read(w.archive.snapshot());Journal.open(p);click(p,"Что собрать");
        check(p.page.title.contains(Roster.ALL.get("draugr_jarl").name),"goal survives restart");
        p.data().win("draugr_jarl");Journal.open(p);
        check(!p.data().has("goal"),"victory clears the matching pin");
        for(String boss:Blueprint.get("odin").sockets)p.data().win(boss);
        Journal.open(p);find(p.page,"Дальше • Один");
        Journal.open(p,"rite:perun",null);click(p,"Закрепить");
        p.data().win("odin");Journal.open(p);find(p.page,"Цель • Перун");
        click(p,"Снять цель");check(!p.data().has("goal"),"manual unpin");
        for(String chief:Content.CHIEFS)p.data().win(chief);
        Journal.open(p);find(p.page,"Дальше • "+Roster.ALL.get("nameless").name);
        Journal.open(p,"supplies:kappa_elder",null);
        click(p,"Пересчитать");check(p.page.title.contains(Roster.ALL.get("kappa_elder").name),"alternative menu");
        find(p.page,"Пересчитать");
        p.language=Language.EN;
        for(String path:new String[]{"intro","combat","home","school:region4","school:region5"}){
            Journal.open(p,path,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
        }
    }
    static void pinRoad(){
        WaystoneChecks.Road w=new WaystoneChecks.Road();
        Guest p=w.guest();
        Journal.block(p,WaystoneChecks.A);Journal.open(p,"roads",null);
        click(p,"№1");
        check(p.data().get("track").equals(WaystoneChecks.A.toString())&&p.page.tab==5,"map outside a waystone");
        Waystones.removed(w,WaystoneChecks.A);
        Journal.open(p,"map",null);
        check(LanguageChecks.has(p,"Путевой знак недоступен."),"stale waypoint");
        click(p,"Снять указатель");check(!p.data().has("track"),"clear marker");
    }
    public static void main(String[] args){
        for(Rite r:Content.RITES.values())for(int c=0;c<r.prices.size();c++)plan(Blueprint.get(r.kind.id),c);
        check(paths==42,"expected 41 rites plus alternate offering");
        orders(new int[5],0,0);
        check(routes==360&&peak<=36,"inventory routes");
        System.out.println("ROUTES_PASS "+routes+" orders and variants, peak "+peak+" slots");
        terrain();guidance();pinRoad();
        System.out.println("SUPPLIES_PASS paths="+paths+" diagrams, inventories, pinned goals and waystones");
    }
}
