package dev.echopantheons;

import java.util.*;

/** Shared crop rules. Olive crowns only grow into an empty, already loaded volume. */
public final class Garden {
    private Garden(){}
    public interface Soil {
        String block(int x,int y,int z);
        int mode(int x,int y,int z);
        boolean set(int x,int y,int z,String id,int mode);
    }
    /** Extra local recipes leave altar layouts and consecrated bowls untouched. */
    static String offer(Pilgrim p,Point pos,String id){
        String item=p.hand(),yield="",price="";
        if(id.equals("greek_marker")&&item.equals("oak_sapling")){
            yield="olive_sapling";price="oak_sapling:4 gold_nugget";
        }else if(id.equals("water_bowl")||id.equals("japanese_marker")||id.equals("slavic_marker")){
            if(item.equals("wheat_seeds")&&!id.equals("slavic_marker")){
                yield="cucumber_seed";price="wheat_seeds:4 japanese_sign";
            }else if(item.equals("wheat")){
                boolean flax=id.equals("slavic_marker")||id.equals("water_bowl")&&p.count("japanese_sign")==0;
                yield=flax?"flax_seed":"rice_seed";
                price=flax?"wheat:4 slavic_sign":"wheat:4 japanese_sign";
            }
        }
        if(yield.isEmpty())return null;
        int n=yield.equals("olive_sapling")?1:2;
        if(!p.roomFor(yield,n,""))return p.tr("Освободите одно место.","Free up an inventory slot.");
        if(!p.pay(price))return p.tr("Нужно ","Requires ")+p.lang().describe(Content.cost(price))+".";
        p.data().award(p,yield,n);
        Chime.GARDEN.send(p);
        return p.tr("Получено • ","Received • ")+p.lang().item(yield)+" ×"+n;
    }
    public static boolean fertile(String id,String below){
        return below.equals("farmland")||id.equals("olive_sapling")&&(below.equals("grass_block")||below.equals("dirt"));
    }
    public static boolean grow(Soil s,String id,int x,int y,int z,boolean forced){
        int age=s.mode(x,y,z);
        boolean olive=id.equals("olive_sapling");
        if(!fertile(id,s.block(x,y-1,z)))return false;
        if(olive&&forced)return false;
        if(!olive){
            int r=id.equals("rice_seed")?1:4;
            if(age>=3)return false;
            boolean found=false;
            outer:for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)
                if(s.block(x+dx,y-1,z+dz).equals("water")||s.block(x+dx,y,z+dz).equals("water")){
                    found=true;break outer;
                }
            if(!found)return false;
        }
        if(age<3)return s.set(x,y,z,id,age+1);
        for(int h=1;h<=5;h++)for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)
            if(!s.block(x+i,y+h,z+j).equals("air"))return false;
        for(int h=0;h<4;h++)s.set(x,y+h,z,"olive_log",h==0?1:0);
        for(int h=2;h<=5;h++)for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++){
            if(h<4&&i==0&&j==0)continue;
            if(i*i+j*j<=(h==5?2:h==2?4:5))s.set(x+i,y+h,z+j,"olive_leaves",0);
        }
        return true;
    }
    public static Map<String,Integer> harvest(Content.Def d,int age,float roll){
        Map<String,Integer> items=new LinkedHashMap<>();
        // A restored entrance is readable by everyone, but cannot be farmed as a crafted block.
        if(d.fixture||d.id.equals("inscription")&&age>=8)return items;
        if(d.seed&&age==3&&!d.id.equals("olive_sapling")){
            items.put(d.id.replace("_seed",""),2);
            items.put(d.id,roll<.5f?2:1);
        }else if(d.id.equals("olive_leaves")){
            if(roll<.33f)items.put("olive_branch",1);
            else if(roll<.6f)items.put("olive",1);
        }else if(d.id.equals("olive_log")){
            if(age==1)items.put("olive_sapling",1);
            items.put("oak_log",1);
        }else items.put(d.id,1);
        return items;
    }
}
