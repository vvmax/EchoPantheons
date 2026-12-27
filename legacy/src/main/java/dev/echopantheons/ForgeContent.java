package dev.echopantheons;

import com.google.common.collect.Multimap;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.*;
import dev.echopantheons.Content.Def;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.oredict.OreDictionary;

public final class ForgeContent {
    static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    static final Map<String,ShrineBlock> BLOCKS=new LinkedHashMap<>();
    static final Map<Item,String> KEYS=new IdentityHashMap<>();
    static final Map<String,String> VANILLA=new HashMap<>();
    static final CreativeTabs TREASURY=new CreativeTabs(Roster.DOMAIN){
        @Override @SideOnly(Side.CLIENT) public Item getTabIconItem(){return ITEMS.get("pantheon_codex");}
    };
    static int renderId;

    static void register(){
        VANILLA.put("oak_sapling","sapling");
        VANILLA.put("oak_planks","planks");
        VANILLA.put("oak_log","log");
        VANILLA.put("stone_bricks","stonebrick");
        VANILLA.put("white_wool","wool");
        VANILLA.put("cod","fish");
        VANILLA.put("lapis_lazuli","dye");
        VANILLA.put("bone_meal","dye");
        VANILLA.put("red_dye","dye");
        ItemArmor.ArmorMaterial material=EnumHelper.addArmorMaterial("ECHO_PANTHEONS",20,new int[]{3,7,6,2},16);
        for(Def d:Content.ITEMS.values()){
            Item item;
            if(d.block){
                ShrineBlock block=new ShrineBlock(d);
                GameRegistry.registerBlock(block,Portable.class,d.id);
                BLOCKS.put(d.id,block);
                item=Item.getItemFromBlock(block);
            }else{
                if(d.armor)item=new Vestment(d,material);
                else if(d.cat.equals("food"))item=new ItemFood(d.attack,d.attack==4?.5f:.6f,false);
                else item=new Relic(d);
                item.setUnlocalizedName(Roster.DOMAIN+"."+d.id).setTextureName(Roster.DOMAIN+":"+d.id);
                GameRegistry.registerItem(item,d.id);
            }
            if(!d.fixture)item.setCreativeTab(TREASURY);
            if(d.unique())item.setMaxStackSize(1);
            if(d.durability>0)item.setMaxDamage(d.durability);
            ITEMS.put(d.id,item);
            KEYS.put(item,d.id);
        }
    }

    static void recipes(){
        for(Content.Recipe r:Content.RECIPES){
            ItemStack output=stack(r.output,r.count);
            List<Object> args=new ArrayList<>();
            if(!r.shaped){
                for(String id:r.slots)if(!id.equals("."))args.add(ingredient(id));
                GameRegistry.addShapelessRecipe(output,args.toArray());
                continue;
            }
            int left=2,right=0,top=2,bottom=0;
            for(int i=0;i<9;i++)if(!r.slots[i].equals(".")){
                left=Math.min(left,i%3);right=Math.max(right,i%3);
                top=Math.min(top,i/3);bottom=Math.max(bottom,i/3);
            }
            for(int row=top;row<=bottom;row++){
                StringBuilder line=new StringBuilder();
                for(int col=left;col<=right;col++){
                    int i=3*row+col;
                    line.append(r.slots[i].equals(".")?' ':(char)('a'+i));
                }
                args.add(line.toString());
            }
            for(int i=0;i<9;i++)if(!r.slots[i].equals(".")){
                args.add((char)('a'+i));args.add(ingredient(r.slots[i]));
            }
            GameRegistry.addRecipe(output,args.toArray());
        }
    }
    private static ItemStack ingredient(String id){
        ItemStack stack=stack(id,1);
        if(id.equals("white_wool"))stack.setItemDamage(OreDictionary.WILDCARD_VALUE);
        return stack;
    }

    static ItemStack stack(String id,int count){
        if(ITEMS.containsKey(id))return new ItemStack(ITEMS.get(id),count);
        Item item=(Item)Item.itemRegistry.getObject("minecraft:"+VANILLA.getOrDefault(id,id));
        if(item==null)throw new IllegalArgumentException(id);
        int meta=id.equals("lapis_lazuli")?4:id.equals("red_dye")?1:id.equals("bone_meal")?15:0;
        return new ItemStack(item,count,meta);
    }
    static String key(ItemStack stack){
        if(stack==null)return "";
        Item item=stack.getItem();
        if(KEYS.containsKey(item))return KEYS.get(item);
        int meta=stack.getItemDamage();
        if(item==Items.dye)return meta==4?"lapis_lazuli":meta==1?"red_dye":meta==15?"bone_meal":"";
        if(item==Items.fish)return meta<2?"cod":"";
        if(item.getHasSubtypes()&&meta!=0&&item!=Item.getItemFromBlock(Blocks.wool))return "";
        String id=(String)Item.itemRegistry.getNameForObject(item);
        return vanilla(id);
    }
    static String vanilla(String id){
        if(id==null||!id.startsWith("minecraft:"))return "other";
        switch(id.substring(10)){
            case "planks":return "oak_planks";
            case "log":return "oak_log";
            case "leaves":return "oak_leaves";
            case "sapling":return "oak_sapling";
            case "stonebrick":return "stone_bricks";
            case "wool":return "white_wool";
            case "grass":return "grass_block";
            case "tallgrass":return "short_grass";
            case "flowing_water":return "water";
            default:return id.substring(10);
        }
    }

    static String tag(ItemStack stack){
        return stack==null||!stack.hasTagCompound()?"":stack.getTagCompound().getString("Echo");
    }
    static void tag(ItemStack stack,String text){
        if(!stack.hasTagCompound())stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setString("Echo",text);
    }

    static class Vestment extends ItemArmor {
        final Def def;
        Vestment(Def d,ArmorMaterial mat){
            super(mat,0,Arrays.asList("helmet","chestplate","leggings","boots").indexOf(d.cat));def=d;
        }
        @Override public String getArmorTexture(ItemStack s,Entity entity,int slot,String type){
            return Roster.DOMAIN+":textures/entity/worn/"+def.id+".png";
        }
        @Override @SideOnly(Side.CLIENT)
        public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase wearer,ItemStack s,int slot){
            return Vestments.model(def.id,wearer);
        }
        @Override public boolean getIsRepairable(ItemStack s,ItemStack material){
            return material.getItem()==Items.iron_ingot;
        }
    }
    static class Relic extends Item {
        final Def def;
        Relic(Def d){def=d;if(d.attack>1)setFull3D();}
        @Override public boolean hitEntity(ItemStack s,EntityLivingBase target,EntityLivingBase attacker){
            if(def.durability>0)s.damageItem(1,attacker);
            return true;
        }
        @Override public Multimap getItemAttributeModifiers(){
            Multimap attributes=super.getItemAttributeModifiers();
            if(def.attack>1)attributes.put(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
                new AttributeModifier(field_111210_e,"Pantheon relic",def.attack-1,0));
            return attributes;
        }
        @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced){
            if(!def.tip.isEmpty())for(String line:def.tip.split("(?<=\\.) "))lines.add("§7"+line);
            if(def.cooldown!=0)lines.add("§b"+(def.cooldown/20f)+" с   §6◆ "+def.cost);
            if(def.charm())lines.add("§eОберег · Летопись");
            if(tag(s).equals("ascended"))lines.add("§d✦ Сердце преданий");
        }
    }
    public static class Portable extends ItemBlock {
        public Portable(Block b){super(b);}
    }
    static class Field implements Garden.Soil {
        final World level;
        Field(World w){level=w;}
        @Override public String block(int x,int y,int z){
            if(!level.blockExists(x,y,z))return "unloaded";
            Block b=level.getBlock(x,y,z);
            if(b==Blocks.air)return "air";
            if(b instanceof ShrineBlock)return ((ShrineBlock)b).def.id;
            if((b==Blocks.log||b==Blocks.leaves)&&(mode(x,y,z)&3)!=0)return "other";
            return vanilla((String)Block.blockRegistry.getNameForObject(b));
        }
        @Override public int mode(int x,int y,int z){return level.getBlockMetadata(x,y,z);}
        @Override public boolean set(int x,int y,int z,String id,int mode){
            if(!level.blockExists(x,y,z))return false;
            Block block=BLOCKS.get(id);
            if(block==null)block=(Block)Block.blockRegistry.getObject("minecraft:"+VANILLA.getOrDefault(id,id));
            if(block==null||block==Blocks.air&&!id.equals("air"))return false;
            return level.setBlock(x,y,z,block,mode,2);
        }
    }
    static class ShrineBlock extends Block {
        final Def def;
        @SideOnly(Side.CLIENT) Map<String,IIcon> icons;
        ShrineBlock(Def d){
            super(d.seed?Material.plants:d.cat.equals("tree")?Material.wood:Material.rock);
            def=d;
            setBlockName(Roster.DOMAIN+"."+d.id);
            setHardness(d.fixture?-1:d.seed?.15f:2);
            setResistance(d.fixture||d.cat.equals("altar")?3600000:6);
            if(!d.fixture)setCreativeTab(TREASURY);
            if(d.seed)setTickRandomly(true);
            setLightOpacity(0);
            bounds(0);
        }
        @Override public int getLightValue(IBlockAccess w,int x,int y,int z){
            return Furnishing.light(def.id,w.getBlockMetadata(x,y,z));
        }
        @Override public int getMobilityFlag(){return 2;}
        @Override public boolean renderAsNormalBlock(){return false;}
        @Override public boolean isOpaqueCube(){return false;}
        @Override public int getRenderType(){return renderId;}
        @Override @SideOnly(Side.CLIENT) public String getItemIconName(){return def.seed?Roster.DOMAIN+":"+def.id:null;}
        @Override @SideOnly(Side.CLIENT) public void registerBlockIcons(IIconRegister reg){
            icons=new HashMap<>();
            for(int i=0;i<16;i++)for(Furnishing box:Furnishing.parts(def.id,i))
                if(!icons.containsKey(box.texture))icons.put(box.texture,reg.registerIcon(Roster.DOMAIN+":"+box.texture));
            blockIcon=icons.get(Furnishing.parts(def.id,0).get(0).texture);
        }
        private void bounds(int mode){
            float r=(float)Furnishing.half(def.id);
            setBlockBounds(.5f-r,0,.5f-r,.5f+r,(float)Furnishing.height(def.id,mode),.5f+r);
        }
        @Override public void setBlockBoundsBasedOnState(IBlockAccess w,int x,int y,int z){bounds(w.getBlockMetadata(x,y,z));}
        @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World world,int x,int y,int z){
            return def.seed?null:super.getCollisionBoundingBoxFromPool(world,x,y,z);
        }
        @Override public boolean canPlaceBlockAt(World w,int x,int y,int z){
            return super.canPlaceBlockAt(w,x,y,z)&&canBlockStay(w,x,y,z);
        }
        @Override public boolean canBlockStay(World w,int x,int y,int z){
            return !def.seed||Garden.fertile(def.id,new Field(w).block(x,y-1,z));
        }
        @Override public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor){
            if(!w.isRemote&&!canBlockStay(w,x,y,z))w.func_147480_a(x,y,z,true);
        }
        @Override public void updateTick(World w,int x,int y,int z,Random r){
            if(!w.isRemote&&def.seed&&r.nextInt(3)==0&&w.getBlockLightValue(x,y,z)>=8)
                Garden.grow(new Field(w),def.id,x,y,z,false);
        }
        @Override public ArrayList<ItemStack> getDrops(World w,int x,int y,int z,int meta,int fortune){
            ArrayList<ItemStack> items=new ArrayList<>();
            Garden.harvest(def,meta,w.rand.nextFloat()).forEach((id,n)->items.add(stack(id,n)));
            return items;
        }
    }
}
