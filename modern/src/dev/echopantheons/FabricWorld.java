package dev.echopantheons;

import com.mojang.serialization.Codec;
import java.io.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.*;

final class FabricWorld extends FabricContent.Field implements Transit {
    static Rules settings=Rules.DEFAULT;
    static final ResourceKey<Level> RIFT=ResourceKey.create(Registries.DIMENSION,EchoFabric.id("interworld"));

    static final class Ledger extends SavedData {
        static final SavedDataType<Ledger> TYPE=new SavedDataType<>(EchoFabric.id("ledger"),Ledger::new,
            Codec.unboundedMap(Codec.STRING,Codec.STRING).xmap(Ledger::new,v->v.archive.snapshot()),null);
        final Archive archive=new Archive(this::setDirty);
        Ledger(){}
        Ledger(Map<String,String> rows){archive.read(rows);}
    }
    FabricWorld(ServerLevel l){super(l);}
    static BlockPos pos(Point p){return new BlockPos(p.x,p.y,p.z);}
    static Point point(BlockPos p){return new Point(p.getX(),p.getY(),p.getZ());}
    @Override public Transit other(int dimension,boolean start){
        if(dimension==dimension())return this;
        if(dimension!=0&&(dimension!=1||start&&!settings.interworld))return null;
        ServerLevel destination=dimension==0?level.getServer().overworld():level.getServer().getLevel(RIFT);
        return destination==null?null:new FabricWorld(destination);
    }
    @Override public boolean border(Point p){
        return p.y>=bottom()&&p.y+2<=ceiling()&&level.getWorldBorder().isWithinBounds(pos(p));
    }
    @Override public Point spawnPoint(){return point(level.getServer().getRespawnData().pos());}
    /** A radius-one arena needs ENTITY_TICKING in its eight neighbors.
     * The traveler's radius-zero waystone ticket still only loads terrain. */
    static int ticketRadius(int radius){return radius==0?1:radius+2;}
    @Override public boolean request(Point point,int radius){
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL,
            ChunkPos.containing(pos(point)),ticketRadius(radius));
        return true;
    }
    @Override public boolean cross(Pilgrim passenger,Point to,float yaw,float pitch){
        if(!border(to)||!ready(to.x,to.z))return false;
        ServerPlayer p=((Visitor)passenger).player;
        p.stopRiding();
        if(!p.teleportTo(level,to.x+.5,to.y+.06,to.z+.5,Set.of(),yaw,pitch,true))return false;
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.fallDistance=0;
        return p.level()==level;
    }
    @Override public long seed(){return level.getSeed();}
    @Override public int bottom(){return level.getMinY();}
    @Override public int ceiling(){return level.getMaxY();}
    @Override public int surface(int x,int z){
        var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);
        return chunk==null?UNLOADED:chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,x&15,z&15)+1;
    }
    @Override public boolean ready(int x,int z){return level.getChunkSource().getChunkNow(x>>4,z>>4)!=null;}
    @Override public boolean actorsReady(int x,int z){
        return ready(x,z)&&level.areEntitiesActuallyLoadedAndTicking(new ChunkPos(x>>4,z>>4));
    }
    @Override public String climate(Point at){
        return loaded(at)?level.getBiome(pos(at)).unwrapKey().map(k->k.identifier().getPath()).orElse(""):"";
    }
    @Override public String forecast(Point p){
        return level.getUncachedBiome(p.x,Math.max(bottom(),Math.min(ceiling(),level.getSeaLevel()+1)),p.z)
            .unwrapKey().map(k->k.identifier().getPath()).orElse("");
    }
    @Override public boolean container(Point at){
        return !level.hasChunkAt(pos(at))||level.getBlockState(pos(at)).hasBlockEntity();
    }
    @Override public boolean decorate(Point p,String id,int mode){
        if(!ready(p.x,p.z))return false;
        BlockPos at=pos(p);
        BlockState state=placement(id,mode);
        if(id.endsWith("_stairs")||id.endsWith("_slab")){
            if(state.getBlock() instanceof StairBlock){
                Direction high=switch(mode&3){
                    case 0 -> Direction.EAST;
                    case 1 -> Direction.WEST;
                    case 2 -> Direction.SOUTH;
                    default -> Direction.NORTH;
                };
                state=state.setValue(StairBlock.FACING,high).setValue(StairBlock.HALF,(mode&4)==0?Half.BOTTOM:Half.TOP);
            }else if(state.getBlock() instanceof SlabBlock)
                state=state.setValue(SlabBlock.TYPE,(mode&8)==0?SlabType.BOTTOM:SlabType.TOP);
            else return false;
        }else if(id.equals("oak_leaves")){
            state=state.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true);
        }
        BlockState old=level.getBlockState(at);
        if(state==old)return true;
        int flags=Block.UPDATE_CLIENTS;
        // Construction replaces an entire surveyed column from top to
        // bottom in one slice. Removing the top of a two-block plant with
        // normal shape updates breaks the bottom into loose items first.
        // Leave that half for the next write, which updates neighbours.
        if(old.getBlock() instanceof DoublePlantBlock&&old.getValue(DoublePlantBlock.HALF)==DoubleBlockHalf.UPPER)
            flags|=Block.UPDATE_KNOWN_SHAPE;
        return level.setBlock(at,state,flags)||level.getBlockState(at)==state;
    }
    @Override public boolean stock(Point p,Map<String,Integer> items){
        if(!at(p).equals("air")||!place(p,"chest",0))return false;
        if(!(level.getBlockEntity(pos(p)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity box))return false;
        if(!box.isEmpty())return false;
        int n=0;
        for(var e:items.entrySet())box.setItem(2+5*n++,FabricContent.stack(e.getKey(),e.getValue()));
        box.setChanged();return true;
    }
    private ServerLevel overworld(){
        return level.dimension()==Level.OVERWORLD?level:level.getServer().overworld();
    }
    @Override public Archive archive(){
        return overworld().getDataStorage().computeIfAbsent(Ledger.TYPE).archive;
    }
    @Override public Rules rules(){return settings;}
    @Override public long now(){return overworld().getGameTime();}
    @Override public long clock(){return level.getOverworldClockTime();}
    @Override public int difficulty(){return level.getDifficulty().getId();}
    @Override public int dimension(){return level.dimension()==Level.OVERWORLD?0:level.dimension()==RIFT?1:-1;}
    @Override public boolean raining(){return level.isRaining();}
    @Override public boolean thunder(){return level.isThundering();}
    @Override public boolean loaded(Point p){
        return p.y>=bottom()&&p.y<=ceiling()&&level.hasChunkAt(pos(p));
    }
    @Override public boolean sky(Point p){
        // Vanilla brightness is propagated asynchronously. A ritual can be
        // confirmed on the same tick as a roof change. The loaded chunk's
        // sky source column is already up to date at setBlock return.
        if(p.y<bottom()||p.y>ceiling()||!level.dimensionType().hasSkyLight())return false;
        var chunk=level.getChunkSource().getChunkNow(p.x>>4,p.z>>4);
        return chunk!=null&&p.y>=chunk.getSkyLightSources().getLowestSourceY(p.x&15,p.z&15);
    }
    @Override public boolean solid(Point p){
        BlockPos at=pos(p);
        return level.hasChunkAt(at)&&level.getBlockState(at).isFaceSturdy(level,at,Direction.UP);
    }
    @Override public boolean covered(Point at){
        var chunk=level.getChunkSource().getChunkNow(at.x>>4,at.z>>4);
        if(chunk==null)return false;
        int top=chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,at.x&15,at.z&15);
        var pos=new BlockPos.MutableBlockPos();
        for(int y=at.y;y<=top;y++){
            var state=chunk.getBlockState(pos.set(at.x,y,at.z));
            if(!state.isAir()&&state.isFaceSturdy(level,pos,Direction.UP)&&Sight.shade(blockName(state)))return true;
        }
        return false;
    }
    @Override public boolean barrier(Point p,boolean gaze){
        return blocksRay(p.x,p.y,p.z,gaze);
    }
    @Override public boolean blocksRay(int x,int y,int z,boolean gaze){
        if(y<bottom()||y>ceiling())return true;
        var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);
        if(chunk==null)return true;
        BlockPos at=new BlockPos(x,y,z);
        var state=chunk.getBlockState(at);
        if(state.getCollisionShape(level,at).isEmpty())return false;
        if(!gaze)return true;
        String id=blockName(state);
        return !id.contains("glass")&&!id.equals("ice");
    }
    @Override public List<Pilgrim> players(){
        return nearby(0,0,Double.POSITIVE_INFINITY);
    }
    @Override public List<Pilgrim> nearby(double x,double z,double reach){
        ArrayList<Pilgrim> list=new ArrayList<>();
        for(ServerPlayer p:level.players()){
            if(p.level()==level&&Realm.inside(p.getX(),p.getZ(),x,z,reach))list.add(new Visitor(p,this));
        }
        return list;
    }
    @Override public Pilgrim player(UUID uuid){
        for(ServerPlayer p:level.players()){
            if(p.level()==level&&uuid.equals(p.getUUID()))return new Visitor(p,this);
        }
        return null;
    }
    @Override public boolean source(int x,int y,int z){
        BlockPos at=new BlockPos(x,y,z);
        return level.hasChunkAt(at)&&level.getFluidState(at).isSource();
    }
    @Override public boolean desert(Point p){
        return loaded(p)&&level.getBiome(pos(p)).is(net.minecraft.world.level.biome.Biomes.DESERT);
    }
    @Override public int light(Point p){return level.getMaxLocalRawBrightness(pos(p));}
    @Override public boolean wildlife(){
        return level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS);
    }
    @Override public boolean resident(Point site,int room,String ticket,String id,Point spawn){
        if(!actorsReady(spawn.x,spawn.z))return false;
        EchoMob mob=EchoFabric.TYPES.get(id).create(level,net.minecraft.world.entity.EntitySpawnReason.NATURAL);
        if(mob==null)return false;
        mob.life.lodge(site,room,ticket);
        mob.setPersistenceRequired();
        mob.snapTo(spawn.x+.5,spawn.y+.04,spawn.z+.5);
        return level.noCollision(mob)&&level.isUnobstructed(mob)&&level.addFreshEntity(mob)&&!mob.isRemoved();
    }
    @Override public boolean actorExists(Point c,int r,String token,String uid){
        var box=new net.minecraft.world.phys.AABB(c.x-r,c.y-r,c.z-r,c.x+r+1,c.y+r+1,c.z+r+1);
        for(EchoMob mob:level.getEntitiesOfClass(EchoMob.class,box)){
            if(!mob.isRemoved()&&token.equals(mob.life.token)&&(uid.isEmpty()||uid.equals(mob.uid())))return true;
        }
        return false;
    }
    @Override public boolean canArrive(Roster.Kind kind,Point feet){
        if(!actorsReady(feet.x,feet.z))return false;
        double x=feet.x+.5,y=feet.y+.04,z=feet.z+.5,r=kind.width*.5;
        var box=new net.minecraft.world.phys.AABB(x-r,y,z-r,x+r,y+kind.height,z+r);
        return level.noCollision(box)&&level.isUnobstructed(null,net.minecraft.world.phys.shapes.Shapes.create(box));
    }
    @Override public Arrival summon(Archive.Site altar,Point spawn,UUID encounter,Pilgrim owner){
        if(altar.rite().finale()&&dimension()==0)return archive().gates.open(this,altar,encounter,owner);
        if(altar.rite().finale()!=(dimension()==1)||!actorsReady(spawn.x,spawn.z))return null;
        EchoMob mob=EchoFabric.TYPES.get(altar.id()).create(level,net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if(mob==null)return null;
        mob.life.token=encounter.toString();
        mob.snapTo(spawn.x+.5,spawn.y+.04,spawn.z+.5);
        mob.gather(owner);
        if(!level.noCollision(mob)||!level.isUnobstructed(mob)||!level.addFreshEntity(mob)||mob.isRemoved())return null;
        return new Arrival(){
            public void cancel(){mob.discard();}
            public String uid(){return mob.uid();}
        };
    }
    private static final EquipmentSlot[] SUIT={EquipmentSlot.FEET,EquipmentSlot.LEGS,EquipmentSlot.CHEST,EquipmentSlot.HEAD};
    static class Visitor extends Hero {
        final ServerPlayer player;
        final FabricWorld realm;
        Visitor(ServerPlayer p){this(p,new FabricWorld(p.level()));}
        private Visitor(ServerPlayer p,FabricWorld w){player=p;realm=w;}
        @Override public FabricWorld world(){return realm;}
        @Override public UUID id(){return player.getUUID();}
        @Override public boolean creative(){return player.isCreative();}
        @Override public boolean crouching(){return player.isShiftKeyDown();}
        @Override public boolean observer(){return player.isSpectator();}
        @Override public boolean alive(){return player.isAlive();}
        @Override public double x(){return player.getX();}
        @Override public double y(){return player.getY();}
        @Override public double z(){return player.getZ();}
        @Override public void display(Page page){BookPackets.send(player,page);}
        @Override void honor(boolean active){BookPackets.honor(player,active);}
        @Override Language lang(){return Language.locale(player.clientInformation().language());}
        @Override void welcome(){player.sendSystemMessage(Component.translatable("echopantheons.welcome"));}
        @Override public void notice(String text){player.sendSystemMessage(Component.literal(text));}
        @Override public double eye(){return player.getEyeY();}
        @Override public double lookX(){return player.getLookAngle().x;}
        @Override public double lookY(){return player.getLookAngle().y;}
        @Override public double lookZ(){return player.getLookAngle().z;}
        @Override public double vx(){return player.getDeltaMovement().x;}
        @Override public double vy(){return player.getDeltaMovement().y;}
        @Override public double vz(){return player.getDeltaMovement().z;}
        @Override public boolean grounded(){return player.onGround();}
        @Override public boolean wet(){return player.isInWater();}
        @Override public boolean holdingGuard(){
            return player.isUsingItem()&&player.getUsedItemHand()==InteractionHand.MAIN_HAND;
        }
        @Override public void lower(){player.stopUsingItem();}
        @Override public int armor(int school){
            int count=0;
            for(var slot:SUIT){
                var d=Content.ITEMS.get(FabricContent.key(player.getItemBySlot(slot)));
                if(d!=null&&d.armor&&d.group==school)count++;
            }
            return count;
        }
        @Override public float hp(){return player.getHealth();}
        @Override public float maxHp(){return player.getMaxHealth();}
        @Override public void hp(float n){player.setHealth(n);}
        @Override public void heal(float n){player.heal(n);}
        @Override public void hunger(int n){player.getFoodData().eat(n,.35f);}
        @Override public void medicine(String id,int ticks,int strength){
            var what=switch(id){
                case "vision"->MobEffects.NIGHT_VISION;
                case "breath"->MobEffects.WATER_BREATHING;
                case "poison"->MobEffects.POISON;
                case "blind"->MobEffects.BLINDNESS;
                case "slow"->MobEffects.SLOWNESS;
                default->throw new IllegalArgumentException(id);
            };
            if(ticks>0)player.addEffect(new MobEffectInstance(what,ticks,strength,false,false));
            else player.removeEffect(what);
        }
        @Override public void speed(double adjustment){
            var a=player.getAttribute(Attributes.MOVEMENT_SPEED);
            var id=EchoFabric.id("condition");
            a.removeModifier(id);
            if(adjustment!=0)a.addTransientModifier(new AttributeModifier(id,adjustment,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        @Override public void motion(double x,double y,double z,boolean brace){
            player.setDeltaMovement(x,y,z);player.syncVelocity=true;
            if(brace)player.fallDistance=0;
        }
        @Override public boolean clear(double x,double y,double z){
            var at=BlockPos.containing(x,y,z);
            return realm.level.hasChunkAt(at)&&realm.level.getWorldBorder().isWithinBounds(at)&&
                realm.level.noCollision(player,player.getBoundingBox().move(x-x(),y-y(),z-z()));
        }
        @Override public boolean moveTo(double x,double y,double z){
            if(!clear(x,y,z))return false;
            player.connection.teleport(x,y,z,player.getYRot(),player.getXRot());return true;
        }
        @Override public boolean damageBy(Battle.Fighter from,float amount,boolean magic){
            return FabricCombat.hurt(this,(EchoMob)from,amount,magic);
        }
        @Override public void overlay(String text){player.sendOverlayMessage(Component.literal(text));}
        @Override public boolean keep(){return realm.level.getGameRules().get(GameRules.KEEP_INVENTORY);}
        @Override boolean fed(){return player.getFoodData().getFoodLevel()>=20;}
        @Override List<Target> targets(double x,double y,double z,double r,boolean shots){
            return FabricTargets.around(player,x,y,z,r,shots);
        }
        @Override void meter(byte[] message){
            if(BookPackets.connected(player))
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,new BookPackets.Glimpse(message));
        }
        @Override void show(Flourish fx){BookPackets.show(player,fx);}
        @Override void mend(int slot,int amount){
            ItemStack stack=item(slot);
            stack.setDamageValue(Math.max(0,stack.getDamageValue()-amount));player.getInventory().setChanged();
        }
        @Override boolean cultivate(Point q){
            String key=realm.at(q);
            Content.Def d=Content.ITEMS.get(key);
            if(d!=null&&d.seed)return Garden.grow(realm,key,q.x,q.y,q.z,true);
            var at=FabricWorld.pos(q);
            var state=realm.level.getBlockState(at);
            if(!(state.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop))return false;
            int age=crop.getAge(state);
            return age<crop.getMaxAge()&&realm.level.setBlockAndUpdate(at,crop.getStateForAge(age+1));
        }
        @Override public int xp(){return points(player.experienceLevel,player.experienceProgress,player.getXpNeededForNextLevel(),true);}
        @Override public void xp(int n){
            if(n<0){
                int left=Math.max(0,xp()+n);
                player.setExperienceLevels(0);player.setExperiencePoints(0);player.totalExperience=0;
                player.giveExperiencePoints(left);
            }else player.giveExperiencePoints(n);
        }
        @Override public boolean allowed(Point p){return player.mayInteract(player.level(),FabricWorld.pos(p))&&player.mayBuild();}
        private ItemStack item(int slot){return player.getInventory().getItem(slot);}
        @Override public int selected(){return player.getInventory().getSelectedSlot();}
        @Override Object heldCopy(){return item(selected()).copy();}
        @Override boolean stillHolding(Object copy){
            return copy instanceof ItemStack&&ItemStack.matches((ItemStack)copy,item(selected()));
        }
        @Override double heading(){return Math.toRadians(player.getYRot());}
        @Override public String key(int slot){return FabricContent.key(item(slot));}
        @Override public String tag(int slot){return FabricContent.tag(item(slot));}
        @Override public void tag(int slot,String value){
            FabricContent.tag(item(slot),value);player.getInventory().setChanged();
        }
        @Override public boolean precious(int slot){
            return FabricContent.precious(item(slot));
        }
        @Override public int amount(int slot){return item(slot).getCount();}
        @Override public int wear(int slot){return item(slot).getDamageValue();}
        @Override public void damage(int slot,int amount){
            if(creative()||amount<=0)return;
            item(slot).hurtAndBreak(amount,player,InteractionHand.MAIN_HAND);
            player.getInventory().setChanged();
        }
        @Override protected void take(int slot,int count){player.getInventory().removeItem(slot,count);player.getInventory().setChanged();}
        @Override public boolean roomFor(String id,int n,String tag){
            ItemStack s=FabricContent.stack(id,1);
            if(!tag.isEmpty())FabricContent.tag(s,tag);
            for(int i=0;i<36&&n>0;i++){
                ItemStack other=item(i);
                if(other.isEmpty())n-=s.getMaxStackSize();
                else if(ItemStack.isSameItemSameComponents(other,s))
                    n-=Math.max(0,other.getMaxStackSize()-other.getCount());
            }
            return n<=0;
        }
        @Override public int give(String id,int n,String tag){
            ItemStack s=FabricContent.stack(id,1);
            if(!tag.isEmpty())FabricContent.tag(s,tag);
            int left=n;
            for(int pass=0;pass<2&&left>0;pass++)for(int i=0;i<36&&left>0;i++){
                ItemStack other=item(i);
                if(pass==1&&other.isEmpty()){
                    int moved=Math.min(left,s.getMaxStackSize());left-=moved;
                    player.getInventory().setItem(i,s.copyWithCount(moved));
                }else if(pass==0&&!other.isEmpty()&&ItemStack.isSameItemSameComponents(other,s)){
                    int moved=Math.min(left,Math.max(0,other.getMaxStackSize()-other.getCount()));
                    other.grow(moved);left-=moved;
                }
            }
            if(left!=n)player.getInventory().setChanged();
            return n-left;
        }
        String pack(ItemStack s){
            try{
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                Tag encoded=ItemStack.CODEC.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE),s).getOrThrow();
                NbtIo.writeCompressed((CompoundTag)encoded,out);
                return Base64.getEncoder().encodeToString(out.toByteArray());
            }catch(IOException ex){throw new IllegalStateException(ex);}
        }
        ItemStack unpack(String data){
            try{
                ByteArrayInputStream in=new ByteArrayInputStream(Base64.getDecoder().decode(data));
                CompoundTag tag=NbtIo.readCompressed(in,NbtAccounter.create(8*1024*1024));
                return ItemStack.CODEC.parse(player.registryAccess().createSerializationContext(NbtOps.INSTANCE),tag)
                    .result().orElse(ItemStack.EMPTY);
            }catch(IOException ex){throw new IllegalStateException(ex);}
        }
        boolean store(ItemStack s){
            if(s.isEmpty())return false;
            try{
                String data=pack(s);
                if(!ItemStack.matches(s,unpack(data)))return false;
                var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem());
                String id=key.getNamespace().equals(Roster.DOMAIN)?key.getPath():key.toString();
                String name=s.getCustomName()==null&&Content.ITEMS.containsKey(id)?"":s.getHoverName().getString();
                return Recovery.deposit(this,id,name,s.getCount(),data);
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
            if(stack.isEmpty())return false;
            player.getInventory().setItem(slot,stack);player.getInventory().setChanged();
            return true;
        }
        @Override protected String encode(int slot){
            try{
                ItemStack original=item(slot).copy();
                String data=pack(original);
                return ItemStack.matches(original,unpack(data))
                    &&ItemStack.matches(original,item(slot))?data:"";
            }catch(RuntimeException invalid){return "";}
        }
        @Override protected boolean restore(String data,int damage,String tag,boolean drop){
            ItemStack s;
            try{s=unpack(data);}
            catch(RuntimeException invalid){return false;}
            if(s.isEmpty()||s.getCount()!=1||!data().charm().equals(FabricContent.key(s)))return false;
            s.setDamageValue(damage);
            if(!tag.equals(FabricContent.tag(s)))FabricContent.tag(s,tag);
            if(drop&&Recovery.accepts(this))return store(s);
            if(drop){
                var dropped=player.drop(s,true,Prediction.SERVER_ONLY);
                return dropped!=null&&player.level().getEntity(dropped.getId())==dropped;
            }
            return player.getInventory().getFreeSlot()>=0&&player.getInventory().add(s);
        }
    }
}
