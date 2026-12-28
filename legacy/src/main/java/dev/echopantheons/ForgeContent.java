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
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.crafting.ShapelessRecipes;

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

    private static boolean base(String id){
        return id.equals("iron_axe")||id.equals("iron_sword")||id.equals("blank_shield");
    }
    static boolean precious(ItemStack stack){
        if(stack==null||!stack.hasTagCompound())return false;
        // A signed book for Odin must retain the title, author and pages written by vanilla.
        // An ordinary anvil repair may also leave a cost without adding any enchantment.
        NBTTagCompound tags=stack.getTagCompound();
        boolean book=stack.getItem()==Items.written_book;
        for(Object raw:tags.func_150296_c()){
            String key=(String)raw;
            if(key.equals("RepairCost")&&tags.hasKey(key,3))continue;
            if(book&&(key.equals("title")||key.equals("author")||key.equals("pages")
                    ||key.equals("generation")||key.equals("resolved")))continue;
            return true;
        }
        return false;
    }
    static final class PlainRecipe extends ShapelessRecipes {
        PlainRecipe(ItemStack output,List<Object> slots){super(output,slots);}
        @Override public boolean matches(InventoryCrafting grid,World world){
            if(!super.matches(grid,world))return false;
            for(int i=0;i<grid.getSizeInventory();i++){
                ItemStack s=grid.getStackInSlot(i);
                if(s!=null&&base(key(s))&&precious(s))return false;
            }
            return true;
        }
    }
    static void recipes(){
        RecipeSorter.register(Roster.DOMAIN+":plain",PlainRecipe.class,RecipeSorter.Category.SHAPELESS,"after:minecraft:shapeless");
        for(Content.Recipe r:Content.RECIPES){
            ItemStack output=stack(r.output,r.count);
            List<Object> args=new ArrayList<>();
            if(!r.shaped){
                for(String id:r.slots)if(!id.equals("."))args.add(ingredient(id));
                if(r.ingredients.keySet().stream().anyMatch(ForgeContent::base))
                    GameRegistry.addRecipe(new PlainRecipe(output,args));
                else GameRegistry.addShapelessRecipe(output,args.toArray());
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
        if(id.equals("white_wool")||base(id))stack.setItemDamage(OreDictionary.WILDCARD_VALUE);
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
        Relic(Def d){def=d;if(d.attack>1||Content.HELD.containsKey(d.id))setFull3D();}
        @Override public boolean onItemUse(ItemStack s,EntityPlayer player,World w,int x,int y,int z,int face,float ax,float ay,float az){
            if(!def.id.equals("abundance_bowl"))return false;
            if(w.isRemote)return true;
            if(!(player instanceof EntityPlayerMP))return false;
            ForgeWorld.Visitor v=new ForgeWorld.Visitor((EntityPlayerMP)player);
            Point at=new Point(x,y,z);
            if(Powers.field(v.world(),at)==null||!v.reach(at))return false;
            return Powers.hand(v,at);
        }
        @Override public int getMaxItemUseDuration(ItemStack s){return def.shield()?60:super.getMaxItemUseDuration(s);}
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer player){
            if(def.shield()&&(!player.isSneaking()||def.cooldown==0)){
                if(w.isRemote||player instanceof EntityPlayerMP&&new ForgeWorld.Visitor((EntityPlayerMP)player).raise())
                    player.setItemInUse(s,60);
                return s;
            }
            if(!w.isRemote&&player instanceof EntityPlayerMP){
                ForgeWorld.Visitor v=new ForgeWorld.Visitor((EntityPlayerMP)player);
                if(!Powers.hand(v,null))Journal.use(v);
            }
            return s;
        }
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
            lines.addAll(Language.client.get().details(def,tag(s)));
        }
    }
    public static class Portable extends ItemBlock {
        public Portable(Block b){super(b);}
        // Forge calls onBlockAdded both during capture and after listeners accept placement.
        // Leave the archive receipt intact when a region mod restores a snapshot.
        static final Map<Point,String> placements=new HashMap<>();
        @Override public boolean placeBlockAt(ItemStack stack,EntityPlayer player,World world,int x,int y,int z,
                                               int side,float hitX,float hitY,float hitZ,int metadata){
            if(world.isRemote||world.provider.dimensionId!=0&&!Ritual.portable(tag(stack)))
                return super.placeBlockAt(stack,player,world,x,y,z,side,hitX,hitY,hitZ,metadata);
            Point pos=new Point(x,y,z);
            placements.remove(pos);
            String data=tag(stack);
            if(Ritual.portable(data)){
                String key=((ShrineBlock)field_150939_a).def.id;
                if(!Ritual.validTicket(new ForgeWorld(world),pos,key,data))return false;
                placements.put(pos,data);
            }
            boolean ok=super.placeBlockAt(stack,player,world,x,y,z,side,hitX,hitY,hitZ,metadata);
            if(!ok)placements.remove(pos);
            return ok;
        }
        @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced){
            String data=tag(s);
            if(Ritual.portable(data))lines.add(Ritual.label(data,Language.client.get()));
        }
    }
    static class Field implements Garden.Soil {
        final World level;
        Field(World w){level=w;}
        @Override public String block(int x,int y,int z){
            if(!level.blockExists(x,y,z))return "unloaded";
            return blockName(level.getBlock(x,y,z),x,y,z);
        }
        final String blockName(Block b,int x,int y,int z){
            if(b==Blocks.air)return "air";
            if(b instanceof ShrineBlock)return ((ShrineBlock)b).def.id;
            if(b==Blocks.log||b==Blocks.leaves||b==Blocks.leaves2||b==Blocks.log2){
                int type=mode(x,y,z)&3;
                String name=b==Blocks.log2||b==Blocks.leaves2?(type==0?"acacia":"dark_oak"):
                    type==0?"oak":type==1?"spruce":type==2?"birch":"jungle";
                return name+(b==Blocks.log||b==Blocks.log2?"_log":"_leaves");
            }
            if(b==Blocks.snow)return "snow_block";
            if(b==Blocks.snow_layer)return "snow";
            if(b==Blocks.grass)return "grass_block";
            return vanilla((String)Block.blockRegistry.getNameForObject(b));
        }
        @Override public int mode(int x,int y,int z){return level.blockExists(x,y,z)?level.getBlockMetadata(x,y,z):0;}
        final Block resolve(String id){
            Block block=BLOCKS.get(id);
            if(block==null)block=(Block)Block.blockRegistry.getObject("minecraft:"+VANILLA.getOrDefault(id,id));
            return block==Blocks.air&&!id.equals("air")?null:block;
        }
        @Override public boolean set(int x,int y,int z,String id,int mode){
            if(!level.blockExists(x,y,z))return false;
            Block block=resolve(id);
            return block!=null&&level.setBlock(x,y,z,block,mode,2);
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
            setLightOpacity(Furnishing.tile(d.id)?255:0);
            bounds(0);
        }
        @Override public void breakBlock(World w,int x,int y,int z,Block prior,int meta){
            if(!w.isRemote&&def.id.equals(Waystones.BLOCK)&&!w.restoringBlockSnapshots&&!w.captureBlockSnapshots)
                Waystones.removed(new ForgeWorld(w),new Point(x,y,z));
            super.breakBlock(w,x,y,z,prior,meta);
        }
        @Override public void onBlockAdded(World w,int x,int y,int z){
            if(w.isRemote||w.provider.dimensionId!=0||w.captureBlockSnapshots||w.restoringBlockSnapshots||Portable.placements.isEmpty())return;
            Point pos=new Point(x,y,z);
            String data=Portable.placements.remove(pos);
            if(data!=null)Ritual.redeem(new ForgeWorld(w),pos,def.id,data);
        }
        @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int face,float hx,float hy,float hz){
            return w.isRemote&&!def.seed&&!def.cat.equals("tree")
                &&!(p.isSneaking()&&p.getHeldItem()!=null&&p.getHeldItem().getItem() instanceof ItemBlock);
        }
        @Override public int getLightValue(IBlockAccess w,int x,int y,int z){
            return Furnishing.light(def.id,w.getBlockMetadata(x,y,z));
        }
        @Override public int getMobilityFlag(){return 2;}
        @Override public boolean renderAsNormalBlock(){return isOpaqueCube();}
        @Override public boolean isOpaqueCube(){return def!=null&&Furnishing.tile(def.id);}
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
