package dev.echopantheons;

import java.util.*;

public final class ContentChecks {
    static void require(boolean valid,String detail){if(!valid)throw new AssertionError(detail);}
    static void file(String path){
        require(Roster.class.getResource("/assets/echopantheons/"+path+".png")!=null,path);
    }
    private static void furniture(){
        int models=0,faces=0;
        Set<String> textures=new HashSet<>();
        for(Content.Def d:Content.ITEMS.values())if(d.block){
            int count=Furnishing.variants(d.id);
            require(count>=1&&count<=16,d.id+" metadata");
            for(int state=0;state<16;state++)
                require(Furnishing.parts(d.id,state)==Furnishing.parts(d.id,state%count),d.id+" metadata "+state);
            for(int state=0;state<count;state++){
                List<Furnishing> parts=Furnishing.parts(d.id,state);
                require(!parts.isEmpty(),d.id+" empty "+state);
                models++;
                for(Furnishing part:parts){
                    require(0<=part.x&&part.x<part.u&&part.u<=1&&0<=part.z&&part.z<part.w&&part.w<=1
                        &&0<=part.y&&part.y<part.v&&part.v<=2,d.id+" shape");
                    require(part.faces>0&&part.faces<=63,d.id+" mask");
                    if(Furnishing.tile(d.id))require(parts.size()==1&&part.faces==63,d.id+" tile");
                    if(textures.add(part.texture))file("textures/block/"+part.texture);
                    faces+=Integer.bitCount(part.faces);
                }
            }
        }
        require(models==115&&faces==7988,"Furniture models "+models+" faces "+faces);
        require(Furnishing.parts("ritual_drum",0).stream().anyMatch(p->p.texture.equals("silt"))&&
            Furnishing.parts("ritual_drum",1).stream().anyMatch(p->p.texture.equals("enamel")),"drum pitch");
        String[] symbols={"water","feather","beast","human"};
        for(int i=1;i<=4;i++){
            String sign="sign_"+symbols[i-1];
            require(Furnishing.parts("runestone",i).stream().anyMatch(p->p.texture.equals(sign)),sign);
            final int dir=i;
            require(Furnishing.parts("greek_marker",i).stream().anyMatch(p->p.texture.equals("moonstone")
                &&(dir==1?p.w<=.125:dir==2?p.x>=.875:dir==3?p.z>=.875:p.u<=.125)),"Athena direction "+i);
        }
    }
    public static void main(String[] args){
        furniture();
        Set<String> ingredients=new HashSet<>(Content.VANILLA.keySet());
        Set<String> rewards=new HashSet<>();
        Set<String> craftable=new HashSet<>(),used=new HashSet<>();
        for(Content.Recipe r:Content.RECIPES){
            require(r.slots.length<=9&&(!r.shaped||r.slots.length==9),r.output);
            require(r.count>0&&r.count<=64&&Content.ITEMS.containsKey(r.output),r.output);
            if(!r.shaped)require(craftable.add(new TreeMap<>(r.ingredients).toString()),"Duplicate "+r.output);
            used.addAll(r.ingredients.keySet());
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
            for(Map<String,Integer> price:r.prices){
                require(ingredients.containsAll(price.keySet()),"Locked "+id+" "+price);
                used.addAll(price.keySet());
            }
            for(String socket:r.sockets())require(Content.RITES.get(socket).rewards.containsKey(socket+"_seal"),"Seal "+socket);
            if(!r.mini()&&!r.finale())require(r.rewards.containsKey(id+"_seal"),id);
            rewards.addAll(r.rewards.keySet());
        }
        used.add("home_token"); // Invitation at an Oak Idol.
        for(Content.Def d:Content.ITEMS.values())if(d.cat.equals("material"))
            require(used.contains(d.id),"No use for "+d.id);
        ingredients.addAll(rewards);
        Content.LOOT.forEach((mob,loot)->{
            for(String drop:loot.drops){
                String key=drop.split(":")[0];
                require(Content.SOURCES.get(key).contains(mob),"Missing "+mob+" for "+key);
                ingredients.add(key);
            }
        });
        for(String item:Content.HELD.keySet()){
            Mesh weapon=Mesh.held(item);
            require(weapon.roots.size()==1&&weapon.roots.get(0).vertices.length>0,"Hand geometry "+item);
            for(Mesh.Bone b:weapon.bones){
                require(b.parent==null||b.parent==weapon.roots.get(0),"Hand hinge "+item+" / "+b.name);
                require(b.pitch==0&&b.yaw==0&&b.roll==0&&b.vertices.length>0,"Hand bind pose "+item);
            }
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
            if(d.armor){
                armor++;require(d.defence()>0&&d.group<5,d.id);
                Mesh suit=Mesh.worn(d.id);
                Set<String> joints=new HashSet<>();
                for(Mesh.Bone b:suit.roots.get(0).children){
                    require(joints.add(b.name)&&b.vertices.length>0&&b.children.isEmpty(),d.id+" "+b.name);
                    require(Math.abs(b.x)<=5&&b.z==0&&!Float.isNaN(b.normals[0]),d.id+" "+b.name);
                }
                List<String> expected=d.cat.equals("helmet")?Collections.singletonList("head"):
                    d.cat.equals("chestplate")?Arrays.asList("body","right_arm","left_arm"):
                    d.cat.equals("leggings")?Arrays.asList("body","right_leg","left_leg"):Arrays.asList("right_leg","left_leg");
                require(joints.equals(new HashSet<>(expected)),d.id);
                file("textures/entity/worn/"+d.id);
            }
            if(!d.block||d.seed)file("textures/item/"+d.id);
        }
        require(Content.RITES.size()==41&&powers==40&&armor==20,"catalog");
        System.out.println("Content OK: "+Content.ITEMS.size()+" objects, "+Content.RECIPES.size()+" recipes, 41 rites, 40 powers, 5 suits");
    }
}
