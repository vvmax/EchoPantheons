package dev.echopantheons;

import dev.echopantheons.Content.*;
import java.util.*;

/** A read-only recipe plan. Batch leftovers are pooled even when a component
 * appears in the altar, a socket and the offering at different depths.
 * The list ends at vanilla supplies, harvested plants and boss drops. */
final class Supplies {
    final Map<String,Integer> build=new LinkedHashMap<>(),equipment=new LinkedHashMap<>(),
        attune=new LinkedHashMap<>(),offering,materials=new LinkedHashMap<>(),spare=new LinkedHashMap<>();
    final Map<Recipe,Integer> crafts=new LinkedHashMap<>();
    int solids,water,anvils;
    // From scratch on an exposed stone floor. The site may already meet these conditions.
    final Map<String,Integer> terrain=new LinkedHashMap<>();
    final int school;
    private static void add(Map<String,Integer> list,String key,int count){
        if(count>0)list.merge(key,count,Integer::sum);
    }
    Supplies(Blueprint b,int choice){
        Rite r=b.rite;school=r.kind.group==5?0:r.kind.group;
        for(Blueprint.Cell cell:b.cells){
            switch(cell.block){
                case "solid":if(cell.offset.y>=0)solids++;break;
                case "water":water++;break;
                case "anvil":anvils++;break;
                default:add(build,cell.block,1);break;
            }
        }
        // The four corner posts are outside the six-block check for a living oak.
        if(r.has("oak"))add(terrain,"oak_log",1);
        if(r.has("sand"))add(terrain,"sand",16);
        if(r.has("roof")||r.has("scales"))solids++;
        if(r.has("water"))water++;
        if(water>0)add(equipment,"bucket",1);
        if(b.controller.equals("pantheon_altar"))add(build,"dedication_tablet",1);
        if(!b.tool.isEmpty())add(equipment,b.tool,1);
        if(r.has("gong"))add(equipment,"ritual_hammer",1);
        for(String socket:b.sockets)add(attune,socket+"_seal",1);
        if(r.finale())add(attune,"convergence_lens",1);
        offering=r.prices.get(choice);
        for(Map<String,Integer> part:Arrays.asList(build,terrain,equipment,attune,offering))
            part.forEach((key,n)->expand(key,n,0));
    }
    /** Prefer each school's signs. The linen alternative keeps every manual
     * plan independent of structure generation, trades and mob spawns. */
    private Recipe choose(Def d){
        if(d.id.equals("woven_cloth"))
            for(Recipe r:d.recipes)if(r.ingredients.containsKey("linen_strip"))return r;
        for(Recipe r:d.recipes)if(r.ingredients.containsKey(Content.MARKER[school])
            ||r.ingredients.containsKey(Content.SCHOOL[school]+"_sign"))return r;
        return d.recipes.get(0);
    }
    private void expand(String key,int count,int depth){
        if(depth>12)throw new IllegalStateException("Ritual recipe cycle at "+key);
        int stock=spare.getOrDefault(key,0);
        if(stock>0){
            int used=Math.min(count,stock);
            if(stock==used)spare.remove(key);else spare.put(key,stock-used);
            count-=used;
            if(count==0)return;
        }
        Def d=Content.ITEMS.get(key);
        if(d==null||d.recipes.isEmpty()){
            add(materials,key,count);return;
        }
        Recipe choice=choose(d);
        int runs=(count+choice.count-1)/choice.count;
        for(Map.Entry<String,Integer> e:choice.ingredients.entrySet())
            expand(e.getKey(),e.getValue()*runs,depth+1);
        crafts.merge(choice,runs,Integer::sum);
        add(spare,key,runs*choice.count-count);
    }
}
