package dev.echopantheons;

import java.util.*;

public final class ContentChecks {
    static void require(boolean valid,String detail){if(!valid)throw new AssertionError(detail);}
    static void file(String path){
        require(Roster.class.getResource("/assets/echopantheons/"+path+".png")!=null,path);
    }
    public static void main(String[] args){
        Set<String> ingredients=new HashSet<>(Content.VANILLA.keySet());
        Set<String> rewards=new HashSet<>();
        Set<String> craftable=new HashSet<>();
        for(Content.Recipe r:Content.RECIPES){
            require(r.slots.length<=9&&(!r.shaped||r.slots.length==9),r.output);
            require(r.count>0&&r.count<=64&&Content.ITEMS.containsKey(r.output),r.output);
            if(!r.shaped)require(craftable.add(new TreeMap<>(r.ingredients).toString()),"Duplicate "+r.output);
            for(String s:r.ingredients.keySet())require(Content.ITEMS.containsKey(s)||Content.VANILLA.containsKey(s),s);
        }
        // No rare mob drops or natural structures are prerequisites for any school.
        for(int pass=0;pass<15;pass++){
            for(Content.Recipe r:Content.RECIPES)if(ingredients.containsAll(r.ingredients.keySet()))ingredients.add(r.output);
            if(ingredients.contains("olive_sapling"))Collections.addAll(ingredients,"olive_branch","olive");
            for(String s:Arrays.asList("rice","flax","cucumber"))if(ingredients.contains(s+"_seed"))ingredients.add(s);
        }
        for(Content.Rite r:Content.RITES.values()){
            String id=r.kind.id;
            require(r.kind.elite&&Content.LOOT.containsKey(id),id);
            for(Map<String,Integer> price:r.prices)require(ingredients.containsAll(price.keySet()),"Locked "+id+" "+price);
            for(String socket:r.sockets())require(Content.RITES.get(socket).rewards.containsKey(socket+"_seal"),"Seal "+socket);
            if(!r.mini()&&!r.finale())require(r.rewards.containsKey(id+"_seal"),id);
            rewards.addAll(r.rewards.keySet());
        }
        ingredients.addAll(rewards);
        for(Content.Loot loot:Content.LOOT.values())for(String drop:loot.drops)ingredients.add(drop.split(":")[0]);
        for(String item:Content.HELD.keySet()){
            Mesh weapon=Mesh.held(item);
            require(weapon.bones.size()==1&&weapon.roots.get(0).vertices.length>0,"Hand geometry "+item);
            file("textures/entity/held/"+item);
        }
        int powers=0,armor=0;
        Set<String> bosses=new HashSet<>();
        for(Content.Def d:Content.ITEMS.values()){
            if(!d.source.isEmpty()){
                require(bosses.add(d.source),d.source);
                require(!d.recipes.isEmpty()&&ingredients.containsAll(d.recipes.get(0).ingredients.keySet()),d.id);
                require(d.durability>0&&!d.tip.isEmpty(),d.id); powers++;
            }
            if(d.armor){armor++;require(d.defence()>0&&d.group<5,d.id);}
            if(d.block){
                for(int state=0;state<16;state++)for(Furnishing part:Furnishing.parts(d.id,state)){
                    require(part.x<part.u&&part.y<part.v&&part.z<part.w,d.id+" shape");
                    file("textures/block/"+part.texture);
                }
            }
            if(!d.block||d.seed)file("textures/item/"+d.id);
        }
        require(Content.RITES.size()==41&&powers==40&&armor==20,"catalog");
        System.out.println("Content OK: "+Content.ITEMS.size()+" objects, "+Content.RECIPES.size()+" recipes, 41 rites, 40 powers, 5 suits");
    }
}
