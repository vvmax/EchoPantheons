package dev.echopantheons;

import com.mojang.serialization.Codec;
import java.io.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.*;

final class FabricWorld extends FabricContent.Field implements Realm {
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
    @Override public Archive archive(){
        return level.getServer().overworld().getDataStorage().computeIfAbsent(Ledger.TYPE).archive;
    }
    @Override public Rules rules(){return settings;}
    @Override public long now(){return level.getServer().overworld().getGameTime();}
    @Override public long clock(){return level.getOverworldClockTime();}
    @Override public int difficulty(){return level.getDifficulty().getId();}
    @Override public int dimension(){return level.dimension()==Level.OVERWORLD?0:level.dimension()==RIFT?1:-1;}
    @Override public boolean raining(){return level.isRaining();}
    @Override public boolean thunder(){return level.isThundering();}
    @Override public boolean sky(Point p){return loaded(p)&&level.canSeeSky(pos(p));}
    @Override public boolean solid(Point p){
        BlockPos at=pos(p);
        return level.hasChunkAt(at)&&level.getBlockState(at).isFaceSturdy(level,at,Direction.UP);
    }
    @Override public List<Pilgrim> players(){
        ArrayList<Pilgrim> list=new ArrayList<>(level.players().size());
        for(ServerPlayer p:level.players())list.add(new Visitor(p));
        return list;
    }
    @Override public boolean desert(Point p){
        return loaded(p)&&level.getBiome(pos(p)).is(net.minecraft.world.level.biome.Biomes.DESERT);
    }
    @Override public Arrival summon(Archive.Site altar,Point spawn,UUID encounter,Pilgrim owner){
        if(altar.rite().finale())return null;
        EchoMob mob=EchoFabric.TYPES.get(altar.id()).create(level,net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if(mob==null)return null;
        mob.life.token=encounter.toString();
        mob.snapTo(spawn.x+.5,spawn.y+.04,spawn.z+.5);
        if(!level.noCollision(mob)||!level.isUnobstructed(mob)||!level.addFreshEntity(mob)||mob.isRemoved())return null;
        return mob::discard;
    }
    static class Visitor extends Pilgrim {
        final ServerPlayer player;
        final FabricWorld realm;
        Visitor(ServerPlayer p){player=p;realm=new FabricWorld(p.level());}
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
        @Override public void notice(String text){player.sendSystemMessage(Component.literal(text));}
        @Override public boolean allowed(Point p){return player.mayInteract(player.level(),FabricWorld.pos(p))&&player.mayBuild();}
        private ItemStack item(int slot){return player.getInventory().getItem(slot);}
        @Override public int selected(){return player.getInventory().getSelectedSlot();}
        @Override public String key(int slot){return FabricContent.key(item(slot));}
        @Override public String tag(int slot){return FabricContent.tag(item(slot));}
        @Override public void tag(int slot,String value){
            FabricContent.tag(item(slot),value);player.getInventory().setChanged();
        }
        @Override public boolean precious(int slot){
            ItemStack s=item(slot);
            return s.isEnchanted()||s.has(DataComponents.CUSTOM_NAME)||!FabricContent.tag(s).isEmpty();
        }
        @Override public int amount(int slot){return item(slot).getCount();}
        @Override public int wear(int slot){return item(slot).getDamageValue();}
        @Override public void damage(int slot,int amount){
            if(creative()||amount<=0)return;
            item(slot).hurtAndBreak(amount,player,InteractionHand.MAIN_HAND);
            player.getInventory().setChanged();
        }
        @Override protected void take(int slot,int count){player.getInventory().removeItem(slot,count);player.getInventory().setChanged();}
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
        @Override protected String encode(int slot){return pack(item(slot));}
        @Override protected boolean restore(String data,int damage,String tag,boolean drop){
            ItemStack s=unpack(data);
            if(s.isEmpty())return false;
            s.setDamageValue(damage);
            if(!tag.equals(FabricContent.tag(s)))FabricContent.tag(s,tag);
            if(drop)return player.drop(s,true,Prediction.SERVER_ONLY)!=null;
            return player.getInventory().getFreeSlot()>=0&&player.getInventory().add(s);
        }
    }
}
