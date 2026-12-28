package dev.echopantheons;

import java.io.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.entity.player.*;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.potion.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

public final class ForgeWorld extends ForgeContent.Field implements Transit {
    private static final String NAME="echopantheons_ledger";
    static Rules settings=Rules.DEFAULT;
    public static final class Ledger extends WorldSavedData {
        final Archive archive=new Archive(this::markDirty);
        final Map<ChunkCoordIntPair,Long> visits=new HashMap<>();
        public Ledger(String name){super(name);}
        @Override public void readFromNBT(NBTTagCompound nbt){
            Map<String,String> rows=new HashMap<>();
            for(Object key:nbt.func_150296_c())rows.put((String)key,nbt.getString((String)key));
            archive.read(rows);
        }
        @Override public void writeToNBT(NBTTagCompound nbt){archive.snapshot().forEach(nbt::setString);}
    }
    ForgeWorld(World w){super(w);}
    @Override public Transit other(int dimension,boolean start){
        if(dimension==dimension())return this;
        if(dimension!=0&&(dimension!=1||!settings.interworld))return null;
        int target=dimension==0?0:settings.dimension;
        World world=DimensionManager.getWorld(target);
        if(start&&world==null){
            DimensionManager.initDimension(target);
            world=DimensionManager.getWorld(target);
        }
        if(world==null||dimension==1&&!(world.provider instanceof RiftSpace))return null;
        return new ForgeWorld(world);
    }
    @Override public boolean border(Point p){
        return p.y>=1&&p.y<254&&p.x>-29999980&&p.x<29999980&&p.z>-29999980&&p.z<29999980;
    }
    @Override public Point spawnPoint(){
        ChunkCoordinates c=level.getSpawnPoint();return new Point(c.posX,c.posY,c.posZ);
    }
    @Override public boolean request(Point point,int radius){
        if(level.provider instanceof RiftSpace)return ((RiftSpace)level.provider).pin(point,radius);
        int cx=point.x>>4,cz=point.z>>4;
        net.minecraft.world.gen.ChunkProviderServer chunks=((WorldServer)level).theChunkProviderServer;
        for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++){
            if(!chunks.chunkExists(x,z)){
                // An existing home or waystone can be read by Forge's ChunkIOExecutor.
                // The player can disconnect before arrival. Let vanilla unload
                // the chunk after the grace period even if nobody showed up.
                ChunkCoordIntPair pair=new ChunkCoordIntPair(x,z);
                Ledger store=ledger();
                chunks.loadChunk(x,z,()->store.visits.put(pair,level.getTotalWorldTime()+140));
                return true;
            }
        }
        return true;
    }
    @Override public void release(Point point,int radius){
        if(!(level.provider instanceof RiftSpace))return;
        ((RiftSpace)level.provider).unpin(point);
        int cx=point.x>>4,cz=point.z>>4;
        WorldServer w=(WorldServer)level;
        for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++)
            if(w.theChunkProviderServer.chunkExists(x,z)&&!w.getPlayerManager().func_152621_a(x,z))
                w.theChunkProviderServer.unloadChunksIfNotNearSpawn(x,z);
    }
    @Override public boolean cross(Pilgrim passenger,Point to,float yaw,float pitch){
        return border(to)&&ready(to.x,to.z)&&RiftSpace.cross(((Visitor)passenger).player,(WorldServer)level,to,yaw,pitch);
    }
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
            case "oak_leaves":key="leaves";mode=4;break;
            case "grass_block":key="grass";break;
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
            case "bricks":key="brick_block";break;
            case "anvil":mode=0;break;
            case "oak_slab":key="wooden_slab";break;
            case "spruce_slab":key="wooden_slab";mode|=1;break;
            case "sandstone_slab":key="stone_slab";mode|=1;break;
            case "stone_brick_slab":key="stone_slab";mode|=5;break;
            case "nether_brick_slab":key="stone_slab";mode|=6;break;
            case "quartz_slab":key="stone_slab";mode|=7;break;
            default:
                if(id.endsWith("_wool")||id.endsWith("_terracotta")){
                    key=id.endsWith("_wool")?"wool":"stained_hardened_clay";
                    mode=Arrays.asList("white","orange","magenta","light_blue","yellow","lime","pink","gray",
                        "light_gray","cyan","purple","blue","brown","green","red","black").indexOf(id.substring(0,id.lastIndexOf('_')));
                    if(mode<0)throw new IllegalArgumentException(id);
                }
        }
        // A 1.7 replacement such as polished_andesite -> stone can be
        // identical to the ground. setBlock reports false for that no-op.
        if(!level.blockExists(p.x,p.y,p.z))return false;
        Block target=resolve(key);
        if(target==null)return false;
        if(level.getBlock(p.x,p.y,p.z)==target&&level.getBlockMetadata(p.x,p.y,p.z)==mode)return true;
        return level.setBlock(p.x,p.y,p.z,target,mode,2);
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
    void retireVisits(){
        WorldServer w=(WorldServer)level;
        long tick=w.getTotalWorldTime();
        if(tick%20!=0)return;
        Iterator<Map.Entry<ChunkCoordIntPair,Long>> it=ledger().visits.entrySet().iterator();
        while(it.hasNext()){
            Map.Entry<ChunkCoordIntPair,Long> entry=it.next();
            if(tick<entry.getValue())continue;
            ChunkCoordIntPair pair=entry.getKey();
            it.remove();
            int x=pair.chunkXPos,z=pair.chunkZPos;
            if(w.theChunkProviderServer.chunkExists(x,z)&&!w.getPlayerManager().func_152621_a(x,z)
                    &&!w.getPersistentChunks().containsKey(pair))
                w.theChunkProviderServer.unloadChunksIfNotNearSpawn(x,z);
        }
    }
    @Override public Archive archive(){return ledger().archive;}
    // World.initialize can populate the spawn area before WorldServer calls
    // DimensionManager.setWorld. The current overworld already owns a valid
    // MapStorage. Never redirect a new world's first records to another save.
    private World overworld(){
        if(level.provider.dimensionId==0)return level;
        World primary=DimensionManager.getWorld(0);
        return primary==null?level:primary;
    }
    private Ledger ledger(){
        World root=overworld();
        Ledger ledger=(Ledger)root.mapStorage.loadData(Ledger.class,NAME);
        if(ledger==null){
            ledger=new Ledger(NAME);
            root.mapStorage.setData(NAME,ledger);
            ledger.markDirty();
        }
        return ledger;
    }
    @Override public Rules rules(){return settings;}
    @Override public long now(){return overworld().getTotalWorldTime();}
    @Override public long clock(){return level.getWorldTime();}
    @Override public int difficulty(){return level.difficultySetting.getDifficultyId();}
    @Override public int dimension(){return level.provider.dimensionId==0?0:level.provider instanceof RiftSpace?1:-1;}
    @Override public boolean raining(){return level.isRaining();}
    @Override public boolean thunder(){return level.isThundering();}
    @Override public boolean loaded(Point p){return level.blockExists(p.x,p.y,p.z);}
    @Override public boolean sky(Point p){return loaded(p)&&level.canBlockSeeTheSky(p.x,p.y,p.z);}
    @Override public boolean solid(Point p){
        if(!level.blockExists(p.x,p.y,p.z))return false;
        Block b=level.getBlock(p.x,p.y,p.z);
        return b.isSideSolid(level,p.x,p.y,p.z,ForgeDirection.UP)&&!b.getMaterial().isLiquid();
    }
    @Override public boolean covered(Point at){
        // The 1.7 light heightmap can omit non-opaque, solid blocks. Inspect
        // allocated sections only, retaining the exact block and metadata rules.
        int x=at.x,z=at.z;
        if(at.y<0||!ready(x,z))return false;
        net.minecraft.world.chunk.Chunk chunk=level.getChunkFromChunkCoords(x>>4,z>>4);
        net.minecraft.world.chunk.storage.ExtendedBlockStorage[] sections=chunk.getBlockStorageArray();
        for(int s=at.y>>4;s<sections.length;s++){
            if(sections[s]==null||sections[s].isEmpty())continue;
            for(int y=Math.max(at.y,s<<4);y<((s+1)<<4);y++){
                Block b=chunk.getBlock(x&15,y,z&15);
                if(b==net.minecraft.init.Blocks.air)continue;
                if(b.isSideSolid(level,x,y,z,ForgeDirection.UP)&&!b.getMaterial().isLiquid()
                        &&Sight.shade(blockName(b,x,y,z)))return true;
            }
        }
        return false;
    }
    @Override public boolean barrier(Point p,boolean gaze){
        return blocksRay(p.x,p.y,p.z,gaze);
    }
    @Override public boolean blocksRay(int x,int y,int z,boolean gaze){
        if(!level.blockExists(x,y,z))return true;
        Block block=level.getBlock(x,y,z);
        if(gaze&&(block.getMaterial()==net.minecraft.block.material.Material.glass
            ||block.getMaterial()==net.minecraft.block.material.Material.ice))return false;
        return block.getCollisionBoundingBoxFromPool(level,x,y,z)!=null;
    }
    @Override public List<Pilgrim> players(){
        return nearby(0,0,Double.POSITIVE_INFINITY);
    }
    @Override public List<Pilgrim> nearby(double x,double z,double reach){
        ArrayList<Pilgrim> list=new ArrayList<>();
        for(Object o:level.playerEntities)if(o instanceof EntityPlayerMP){
            EntityPlayerMP p=(EntityPlayerMP)o;
            if(p.worldObj==level&&Realm.inside(p.posX,p.posZ,x,z,reach))list.add(new Visitor(p,this));
        }
        return list;
    }
    @Override public Pilgrim player(UUID uuid){
        for(Object o:level.playerEntities)if(o instanceof EntityPlayerMP){
            EntityPlayerMP p=(EntityPlayerMP)o;
            if(p.worldObj==level&&uuid.equals(p.getUniqueID()))return new Visitor(p,this);
        }
        return null;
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
    @Override public boolean actorExists(Point c,int r,String token,String uid){
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(c.x-r,c.y-r,c.z-r,c.x+r+1,c.y+r+1,c.z+r+1);
        for(Object entity:level.getEntitiesWithinAABB(EchoMob.class,box)){
            EchoMob mob=(EchoMob)entity;
            if(!mob.isDead&&token.equals(mob.life.token)&&(uid.isEmpty()||uid.equals(mob.uid())))return true;
        }
        return false;
    }
    @Override public boolean canArrive(Roster.Kind kind,Point feet){
        double x=feet.x+.5,y=feet.y+.04,z=feet.z+.5,r=kind.width*.5;
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(x-r,y,z-r,x+r,y+kind.height,z+r);
        return level.func_147461_a(box).isEmpty()&&level.checkNoEntityCollision(box);
    }
    @Override public Arrival summon(Archive.Site altar,Point spawn,UUID encounter,Pilgrim owner){
        if(altar.rite().finale()&&dimension()==0)return archive().gates.open(this,altar,encounter,owner);
        if(altar.rite().finale()!=(dimension()==1))return null;
        EchoMob mob=new EchoMob(level,altar.rite().kind);
        mob.life.token=encounter.toString();
        mob.setLocationAndAngles(spawn.x+.5,spawn.y+.04,spawn.z+.5,0,0);
        mob.gather(owner);
        if(!level.getCollidingBoundingBoxes(mob,mob.boundingBox).isEmpty()
            ||!level.checkNoEntityCollision(mob.boundingBox)||!level.spawnEntityInWorld(mob)||mob.isDead)return null;
        return new Arrival(){
            public void cancel(){mob.setDead();}
            public String uid(){return mob.uid();}
        };
    }
    static class Visitor extends Hero {
        private static final UUID CONDITION=UUID.fromString("6b38b13b-fb97-4555-b6d8-b11b174ebc76");
        final EntityPlayerMP player;
        final ForgeWorld realm;
        private boolean inventoryTouched;
        private void changed(){
            inventoryTouched=true;
            player.inventory.markDirty();
        }
        // C08 suppresses slot packets while it refreshes the container and
        // then sends only the held stack. Flush any secondary ingredients,
        // returned containers and outputs before vanilla advances its cache.
        boolean interactAt(Point at){
            inventoryTouched=false;
            try{return Journal.block(this,at);}
            finally{
                if(inventoryTouched&&BookPackets.participant(player)&&player.openContainer!=null)
                    player.openContainer.detectAndSendChanges();
            }
        }
        Visitor(EntityPlayerMP p){this(p,new ForgeWorld(p.worldObj));}
        private Visitor(EntityPlayerMP p,ForgeWorld w){player=p;realm=w;}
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
        @Override void honor(boolean active){BookPackets.honor(player,active);}
        // Forge 1.7.10 stores C15PacketClientSettings on the player but has no public accessor.
        private static final java.lang.reflect.Field LOCALE=cpw.mods.fml.relauncher.ReflectionHelper.findField(
            EntityPlayerMP.class,"translator","field_71148_cg");
        @Override Language lang(){
            try{return Language.locale((String)LOCALE.get(player));}
            catch(IllegalAccessException denied){return Language.EN;}
        }
        @Override void welcome(){player.addChatMessage(new ChatComponentTranslation("echopantheons.welcome"));}
        @Override public void notice(String text){player.addChatMessage(new ChatComponentText(text));}
        @Override public double eye(){return player.posY+player.getEyeHeight();}
        @Override public double lookX(){return player.getLookVec().xCoord;}
        @Override public double lookY(){return player.getLookVec().yCoord;}
        @Override public double lookZ(){return player.getLookVec().zCoord;}
        @Override public double vx(){return player.motionX;}
        @Override public double vy(){return player.motionY;}
        @Override public double vz(){return player.motionZ;}
        @Override public boolean grounded(){return player.onGround;}
        @Override public boolean wet(){return player.isInWater();}
        @Override public boolean holdingGuard(){return player.isUsingItem();}
        @Override public void lower(){player.stopUsingItem();}
        @Override public int armor(int school){
            int count=0;
            for(int i=0;i<4;i++){
                Content.Def d=Content.ITEMS.get(ForgeContent.key(player.getCurrentArmor(i)));
                if(d!=null&&d.armor&&d.group==school)count++;
            }
            return count;
        }
        @Override public float hp(){return player.getHealth();}
        @Override public float maxHp(){return player.getMaxHealth();}
        @Override public void hp(float n){player.setHealth(n);}
        @Override public void heal(float n){player.heal(n);}
        @Override public void hunger(int n){player.getFoodStats().addStats(n,.35f);}
        @Override public void medicine(String id,int ticks,int strength){
            Potion what;
            switch(id){
                case "vision":what=Potion.nightVision;break;
                case "breath":what=Potion.waterBreathing;break;
                case "poison":what=Potion.poison;break;
                case "blind":what=Potion.blindness;break;
                case "slow":what=Potion.moveSlowdown;break;
                default:throw new IllegalArgumentException(id);
            }
            if(ticks>0)player.addPotionEffect(new PotionEffect(what.id,ticks,strength,false));
            else player.removePotionEffect(what.id);
        }
        @Override public void speed(double adjustment){
            IAttributeInstance a=player.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
            AttributeModifier existing=a.getModifier(CONDITION);
            if(existing!=null)a.removeModifier(existing);
            if(adjustment!=0)a.applyModifier(new AttributeModifier(CONDITION,"Pantheon condition",adjustment,2).setSaved(false));
        }
        @Override public void motion(double x,double y,double z,boolean brace){
            player.motionX=x;player.motionY=y;player.motionZ=z;player.velocityChanged=true;
            if(brace)player.fallDistance=0;
        }
        @Override public boolean clear(double x,double y,double z){
            return realm.level.blockExists((int)Math.floor(x),(int)y,(int)Math.floor(z))&&
                realm.level.getCollidingBoundingBoxes(player,player.boundingBox.getOffsetBoundingBox(x-x(),y-y(),z-z())).isEmpty();
        }
        @Override public boolean moveTo(double x,double y,double z){
            if(!clear(x,y,z))return false;
            player.setPositionAndUpdate(x,y,z);return true;
        }
        @Override public boolean damageBy(Battle.Fighter from,float amount,boolean magic){
            return ForgeCombat.hurt(this,(EchoMob)from,amount,magic);
        }
        @Override public void overlay(String text){ForgeCombat.tip(player,text);}
        @Override public boolean keep(){return realm.level.getGameRules().getGameRuleBooleanValue("keepInventory");}
        @Override boolean fed(){return player.getFoodStats().getFoodLevel()>=20;}
        @Override List<Target> targets(double x,double y,double z,double r,boolean shots){
            return ForgeTargets.around(player,x,y,z,r,shots);
        }
        @Override void meter(byte[] message){if(BookPackets.connected(player))BookPackets.NET.sendTo(new BookPackets.Glimpse(message),player);}
        @Override void show(Flourish fx){BookPackets.show(player,fx);}
        @Override void mend(int slot,int amount){
            ItemStack stack=item(slot);
            stack.setItemDamage(Math.max(0,stack.getItemDamage()-amount));changed();
        }
        @Override boolean cultivate(Point q){
            String key=realm.at(q);
            Content.Def d=Content.ITEMS.get(key);
            if(d!=null&&d.seed)return Garden.grow(realm,key,q.x,q.y,q.z,true);
            Block b=realm.level.getBlock(q.x,q.y,q.z);
            if(b!=net.minecraft.init.Blocks.wheat&&b!=net.minecraft.init.Blocks.carrots&&b!=net.minecraft.init.Blocks.potatoes)return false;
            int n=realm.level.getBlockMetadata(q.x,q.y,q.z);
            return n<7&&realm.level.setBlockMetadataWithNotify(q.x,q.y,q.z,n+1,3);
        }
        @Override public int xp(){return points(player.experienceLevel,player.experience,player.xpBarCap(),false);}
        @Override public void xp(int n){
            if(n<0){
                int left=Math.max(0,xp()+n);
                player.experienceTotal=0;player.experienceLevel=0;player.experience=0;
                player.addExperience(left);
            }else player.addExperience(n);
        }
        @Override public boolean allowed(Point p){
            return player.worldObj.canMineBlock(player,p.x,p.y,p.z)
                &&player.canPlayerEdit(p.x,p.y,p.z,1,player.getCurrentEquippedItem());
        }
        private ItemStack item(int slot){return player.inventory.getStackInSlot(slot);}
        @Override public int selected(){return player.inventory.currentItem;}
        @Override Object heldCopy(){return item(selected()).copy();}
        @Override boolean stillHolding(Object copy){
            return copy instanceof ItemStack&&ItemStack.areItemStacksEqual((ItemStack)copy,item(selected()));
        }
        @Override double heading(){return Math.toRadians(player.rotationYaw);}
        @Override public String key(int slot){return ForgeContent.key(item(slot));}
        @Override public String tag(int slot){return ForgeContent.tag(item(slot));}
        @Override public void tag(int slot,String value){
            ForgeContent.tag(item(slot),value);changed();
        }
        @Override public boolean precious(int slot){
            return ForgeContent.precious(item(slot));
        }
        @Override public int amount(int slot){return item(slot)==null?0:item(slot).stackSize;}
        @Override public int wear(int slot){return item(slot)==null?0:item(slot).getItemDamage();}
        @Override public void damage(int slot,int amount){
            ItemStack s=item(slot);
            if(creative()||s==null||amount<=0)return;
            s.damageItem(amount,player);
            if(s.stackSize<=0)player.inventory.setInventorySlotContents(slot,null);
            changed();
        }
        @Override protected void take(int slot,int count){player.inventory.decrStackSize(slot,count);changed();}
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
            if(left!=n)changed();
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
        boolean store(ItemStack s){
            if(s==null||s.stackSize<=0)return false;
            try{
                String data=pack(s);
                if(!ItemStack.areItemStacksEqual(s,unpack(data)))return false;
                String id=net.minecraft.item.Item.itemRegistry.getNameForObject(s.getItem());
                if(id==null)return false;
                if(id.startsWith(Roster.DOMAIN+":"))id=ForgeContent.key(s);
                else if(s.getHasSubtypes()&&s.getItemDamage()!=0)id+="#"+s.getItemDamage();
                String name=!s.hasDisplayName()&&Content.ITEMS.containsKey(id)?"":s.getDisplayName();
                return Recovery.deposit(this,id,name,s.stackSize,data);
            }catch(RuntimeException ex){
                System.err.println("EchoPantheons could not save a death drop. Leaving it to the game. "+ex);
                return false;
            }
        }
        @Override protected boolean recover(String data,int slot){
            if(slot<0||slot>=36||amount(slot)!=0)return false;
            ItemStack stack;
            try{stack=unpack(data);}
            catch(RuntimeException ex){return false;}
            if(stack==null||stack.stackSize<=0)return false;
            player.inventory.setInventorySlotContents(slot,stack);changed();
            return true;
        }
        @Override protected String encode(int slot){
            try{
                ItemStack original=item(slot).copy();
                String data=pack(original);
                return ItemStack.areItemStacksEqual(original,unpack(data))
                    &&ItemStack.areItemStacksEqual(original,item(slot))?data:"";
            }catch(RuntimeException invalid){return "";}
        }
        @Override protected boolean restore(String data,int damage,String tag,boolean drop){
            ItemStack s;
            try{s=unpack(data);}
            catch(RuntimeException invalid){return false;}
            if(s==null||s.stackSize!=1||!data().charm().equals(ForgeContent.key(s)))return false;
            s.setItemDamage(damage);
            if(!tag.equals(ForgeContent.tag(s)))ForgeContent.tag(s,tag);
            if(drop&&Recovery.accepts(this))return store(s);
            if(drop){
                net.minecraft.entity.item.EntityItem dropped=player.dropPlayerItemWithRandomChoice(s,true);
                // The 1.7 drop helper also returns an EntityItem when a world
                // join listener denied the spawn. A captured drop belongs to
                // the collector, otherwise require the server's actual entity.
                return dropped!=null&&(player.capturedDrops.contains(dropped)
                    ||player.worldObj.getEntityByID(dropped.getEntityId())==dropped);
            }
            return player.inventory.getFirstEmptyStack()>=0&&player.inventory.addItemStackToInventory(s);
        }
    }
}
