package dev.echopantheons;

import java.io.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

public final class ForgeWorld extends ForgeContent.Field implements Land {
    private static final String NAME="echopantheons_ledger";
    static Rules settings=Rules.DEFAULT;
    public static final class Ledger extends WorldSavedData {
        final Archive archive=new Archive(this::markDirty);
        public Ledger(String name){super(name);}
        @Override public void readFromNBT(NBTTagCompound nbt){
            Map<String,String> rows=new HashMap<>();
            for(Object key:nbt.func_150296_c())rows.put((String)key,nbt.getString((String)key));
            archive.read(rows);
        }
        @Override public void writeToNBT(NBTTagCompound nbt){archive.snapshot().forEach(nbt::setString);}
    }
    ForgeWorld(World w){super(w);}
    @Override public long seed(){return level.getSeed();}
    @Override public int surface(int x,int z){
        if(!ready(x,z))return UNLOADED;
        net.minecraft.world.chunk.Chunk chunk=level.getChunkFromChunkCoords(x>>4,z>>4);
        int height=chunk.getHeightValue(x&15,z&15);
        // 1.7 can omit the last row of the top section from its initial height map.
        if(height<255&&chunk.getBlock(x&15,height,z&15)!=net.minecraft.init.Blocks.air)height++;
        return height;
    }
    @Override public boolean ready(int x,int z){return level.getChunkProvider().chunkExists(x>>4,z>>4);}
    @Override public String climate(Point p){
        return ready(p.x,p.z)?level.getBiomeGenForCoords(p.x,p.z).biomeName:"";
    }
    @Override public String forecast(Point p){
        return level.getWorldChunkManager().getBiomeGenAt(p.x,p.z).biomeName;
    }
    @Override public boolean container(Point p){
        if(!level.blockExists(p.x,p.y,p.z))return true;
        Block block=level.getBlock(p.x,p.y,p.z);
        return block.hasTileEntity(level.getBlockMetadata(p.x,p.y,p.z));
    }
    @Override public boolean decorate(Point p,String id,int mode){
        String key=id;
        switch(id){
            case "oak_leaves":mode=4;break;
            case "spruce_log":key="log";mode=1;break;
            case "dark_oak_log":key="log2";mode=1;break;
            case "spruce_planks":key="planks";mode=1;break;
            case "dark_oak_planks":key="planks";mode=5;break;
            case "mossy_stone_bricks":key="stonebrick";mode=1;break;
            case "mossy_cobblestone":key="mossy_cobblestone";break;
            case "polished_andesite":key="stone";break;
            case "smooth_sandstone":case "cut_sandstone":key="sandstone";mode=2;break;
            case "chiseled_sandstone":key="sandstone";mode=1;break;
            case "chiseled_quartz_block":key="quartz_block";mode=1;break;
            case "quartz_pillar":key="quartz_block";mode=2;break;
            case "oak_fence":key="fence";break;
            case "nether_bricks":key="nether_brick";break;
            case "anvil":mode=0;break;
            default:
                if(id.endsWith("_wool")||id.endsWith("_terracotta")){
                    key=id.endsWith("_wool")?"wool":"stained_hardened_clay";
                    mode=Arrays.asList("white","orange","magenta","light_blue","yellow","lime","pink","gray",
                        "silver","cyan","purple","blue","brown","green","red","black").indexOf(id.substring(0,id.indexOf('_')));
                    if(mode<0)throw new IllegalArgumentException(id);
                }
        }
        return place(p,key,mode)||at(p).equals(id);
    }
    @Override public boolean stock(Point p,Map<String,Integer> items){
        if(!at(p).equals("air")||!place(p,"chest",0))return false;
        net.minecraft.tileentity.TileEntity tile=level.getTileEntity(p.x,p.y,p.z);
        if(!(tile instanceof net.minecraft.tileentity.TileEntityChest))return false;
        net.minecraft.tileentity.TileEntityChest box=(net.minecraft.tileentity.TileEntityChest)tile;
        int n=0;
        for(Map.Entry<String,Integer> e:items.entrySet())box.setInventorySlotContents(2+5*n++,ForgeContent.stack(e.getKey(),e.getValue()));
        box.markDirty();return true;
    }
    @Override public Archive archive(){
        World root=DimensionManager.getWorld(0);
        Ledger ledger=(Ledger)root.mapStorage.loadData(Ledger.class,NAME);
        if(ledger==null){
            ledger=new Ledger(NAME);
            root.mapStorage.setData(NAME,ledger);
            ledger.markDirty();
        }
        return ledger.archive;
    }
    @Override public Rules rules(){return settings;}
    @Override public long now(){return DimensionManager.getWorld(0).getTotalWorldTime();}
    @Override public long clock(){return level.getWorldTime();}
    @Override public int difficulty(){return level.difficultySetting.getDifficultyId();}
    @Override public int dimension(){return level.provider.dimensionId==0?0:level.provider.dimensionId==settings.dimension?1:-1;}
    @Override public boolean raining(){return level.isRaining();}
    @Override public boolean thunder(){return level.isThundering();}
    @Override public boolean sky(Point p){return loaded(p)&&level.canBlockSeeTheSky(p.x,p.y,p.z);}
    @Override public boolean solid(Point p){
        if(!level.blockExists(p.x,p.y,p.z))return false;
        Block b=level.getBlock(p.x,p.y,p.z);
        return b.isSideSolid(level,p.x,p.y,p.z,ForgeDirection.UP)&&!b.getMaterial().isLiquid();
    }
    @Override public List<Pilgrim> players(){
        ArrayList<Pilgrim> list=new ArrayList<>(level.playerEntities.size());
        for(Object o:level.playerEntities)if(o instanceof EntityPlayerMP)list.add(new Visitor((EntityPlayerMP)o));
        return list;
    }
    @Override public boolean desert(Point p){
        if(!loaded(p))return false;
        net.minecraft.world.biome.BiomeGenBase b=level.getBiomeGenForCoords(p.x,p.z);
        return b==net.minecraft.world.biome.BiomeGenBase.desert||b==net.minecraft.world.biome.BiomeGenBase.desertHills;
    }
    @Override public int light(Point p){return level.getBlockLightValue(p.x,p.y,p.z);}
    @Override public boolean wildlife(){return level.getGameRules().getGameRuleBooleanValue("doMobSpawning");}
    @Override public boolean resident(Point site,int room,String ticket,String id,Point spawn){
        EchoMob mob=new EchoMob(level,Roster.ALL.get(id));
        mob.life.lodge(site,room,ticket);
        mob.setLocationAndAngles(spawn.x+.5,spawn.y+.04,spawn.z+.5,0,0);
        return level.getCollidingBoundingBoxes(mob,mob.boundingBox).isEmpty()
            &&level.checkNoEntityCollision(mob.boundingBox)&&level.spawnEntityInWorld(mob)&&!mob.isDead;
    }
    @Override public Arrival summon(Archive.Site altar,Point spawn,UUID encounter,Pilgrim owner){
        if(altar.rite().finale())return null;
        EchoMob mob=new EchoMob(level,altar.rite().kind);
        mob.life.token=encounter.toString();
        mob.setLocationAndAngles(spawn.x+.5,spawn.y+.04,spawn.z+.5,0,0);
        if(!level.getCollidingBoundingBoxes(mob,mob.boundingBox).isEmpty()
            ||!level.checkNoEntityCollision(mob.boundingBox)||!level.spawnEntityInWorld(mob)||mob.isDead)return null;
        return mob::setDead;
    }
    static class Visitor extends Pilgrim {
        final EntityPlayerMP player;
        final ForgeWorld realm;
        Visitor(EntityPlayerMP p){player=p;realm=new ForgeWorld(p.worldObj);}
        @Override public ForgeWorld world(){return realm;}
        @Override public UUID id(){return player.getUniqueID();}
        @Override public boolean creative(){return player.capabilities.isCreativeMode;}
        @Override public boolean crouching(){return player.isSneaking();}
        @Override public boolean observer(){return false;}
        @Override public boolean alive(){return player.isEntityAlive();}
        @Override public double x(){return player.posX;}
        @Override public double y(){return player.posY;}
        @Override public double z(){return player.posZ;}
        @Override public void display(Page page){BookPackets.send(player,page);}
        @Override public void notice(String text){player.addChatMessage(new ChatComponentText(text));}
        @Override public boolean allowed(Point p){
            return player.worldObj.canMineBlock(player,p.x,p.y,p.z)
                &&player.canPlayerEdit(p.x,p.y,p.z,1,player.getCurrentEquippedItem());
        }
        private ItemStack item(int slot){return player.inventory.getStackInSlot(slot);}
        @Override public int selected(){return player.inventory.currentItem;}
        @Override public String key(int slot){return ForgeContent.key(item(slot));}
        @Override public String tag(int slot){return ForgeContent.tag(item(slot));}
        @Override public void tag(int slot,String value){
            ForgeContent.tag(item(slot),value);player.inventory.markDirty();
        }
        @Override public boolean precious(int slot){
            ItemStack s=item(slot);
            return s!=null&&(s.isItemEnchanted()||s.hasDisplayName()||!ForgeContent.tag(s).isEmpty());
        }
        @Override public int amount(int slot){return item(slot)==null?0:item(slot).stackSize;}
        @Override public int wear(int slot){return item(slot)==null?0:item(slot).getItemDamage();}
        @Override public void damage(int slot,int amount){
            ItemStack s=item(slot);
            if(creative()||s==null||amount<=0)return;
            s.damageItem(amount,player);
            if(s.stackSize<=0)player.inventory.setInventorySlotContents(slot,null);
            player.inventory.markDirty();
        }
        @Override protected void take(int slot,int count){player.inventory.decrStackSize(slot,count);player.inventory.markDirty();}
        @Override public boolean roomFor(String id,int n,String tag){
            ItemStack s=ForgeContent.stack(id,1);
            if(!tag.isEmpty())ForgeContent.tag(s,tag);
            for(int i=0;i<36&&n>0;i++){
                ItemStack other=item(i);
                if(other==null)n-=s.getMaxStackSize();
                else if(other.isItemEqual(s)&&ItemStack.areItemStackTagsEqual(other,s))
                    n-=Math.max(0,other.getMaxStackSize()-other.stackSize);
            }
            return n<=0;
        }
        @Override public int give(String id,int n,String tag){
            ItemStack s=ForgeContent.stack(id,1);
            if(!tag.isEmpty())ForgeContent.tag(s,tag);
            int left=n;
            for(int pass=0;pass<2&&left>0;pass++)for(int i=0;i<36&&left>0;i++){
                ItemStack other=item(i);
                if(pass==1&&other==null){
                    ItemStack put=s.copy();put.stackSize=Math.min(left,s.getMaxStackSize());left-=put.stackSize;
                    player.inventory.setInventorySlotContents(i,put);
                }else if(pass==0&&other!=null&&other.isItemEqual(s)&&ItemStack.areItemStackTagsEqual(other,s)){
                    int moved=Math.min(left,Math.max(0,other.getMaxStackSize()-other.stackSize));
                    other.stackSize+=moved;left-=moved;
                }
            }
            if(left!=n)player.inventory.markDirty();
            return n-left;
        }
        static String pack(ItemStack s){
            try{
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                CompressedStreamTools.writeCompressed(s.writeToNBT(new NBTTagCompound()),out);
                return Base64.getEncoder().encodeToString(out.toByteArray());
            }catch(IOException ex){throw new IllegalStateException(ex);}
        }
        static ItemStack unpack(String data){
            try{
                ByteArrayInputStream in=new ByteArrayInputStream(Base64.getDecoder().decode(data));
                return ItemStack.loadItemStackFromNBT(CompressedStreamTools.readCompressed(in));
            }catch(IOException ex){throw new IllegalStateException(ex);}
        }
        @Override protected String encode(int slot){return pack(item(slot));}
        @Override protected boolean restore(String data,int damage,String tag,boolean drop){
            ItemStack s=unpack(data);
            if(s==null)return false;
            s.setItemDamage(damage);
            if(!tag.equals(ForgeContent.tag(s)))ForgeContent.tag(s,tag);
            if(drop)return player.dropPlayerItemWithRandomChoice(s,true)!=null;
            return player.inventory.getFirstEmptyStack()>=0&&player.inventory.addItemStackToInventory(s);
        }
    }
}
