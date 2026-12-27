package dev.echopantheons;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.*;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.*;
import net.minecraft.world.chunk.*;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;

/** Only the server creates arenas. This provider never places terrain or ores. */
public final class RiftSpace extends WorldProvider {
    private static EchoForge owner;
    private final Map<Point,Ticket> leases=new HashMap<>();
    static void setup(EchoForge mod){
        owner=mod;
        // Slots reacquire their own temporary leases from the world ledger.
        ForgeChunkManager.setForcedChunkLoadingCallback(mod,(tickets,world)->{
            for(Ticket ticket:tickets)ForgeChunkManager.releaseTicket(ticket);
        });
    }
    boolean pin(Point center,int radius){
        Ticket lease=leases.get(center);
        if(lease==null){
            lease=ForgeChunkManager.requestTicket(owner,worldObj,ForgeChunkManager.Type.NORMAL);
            if(lease==null)return false;
            if(lease.getChunkListDepth()>0&&lease.getChunkListDepth()<(2*radius+1)*(2*radius+1)){
                ForgeChunkManager.releaseTicket(lease);return false;
            }
            leases.put(center,lease);
        }
        // Advance the square one chunk per server tick. PlayerManager drops
        // all non-forced chunks of a vacant dimension every tick on 1.7.
        int n=lease.getChunkList().size(),width=2*radius+1;
        if(n<width*width){
            int x=(center.x>>4)+n%width-radius,z=(center.z>>4)+n/width-radius;
            ForgeChunkManager.forceChunk(lease,new ChunkCoordIntPair(x,z));
        }
        return true;
    }
    void unpin(Point center){ForgeChunkManager.releaseTicket(leases.remove(center));}

    static void register(){
        if(!ForgeWorld.settings.interworld)return;
        int id=ForgeWorld.settings.dimension;
        if(DimensionManager.isDimensionRegistered(id)||!DimensionManager.registerProviderType(id,RiftSpace.class,false))
            throw new IllegalStateException("EchoPantheons • interworld.id="+id+" is already in use. "+
                "Resolve the dimension conflict before loading a save. Do not renumber an existing Interworld.");
        DimensionManager.registerDimension(id,id);
    }
    static void verify(){
        if(!ForgeWorld.settings.interworld)return;
        Archive.Row data=new ForgeWorld(DimensionManager.getWorld(0)).archive().global("interworld");
        if(data.has("id")&&data.number("id")!=ForgeWorld.settings.dimension)
            throw new IllegalStateException("EchoPantheons • restore interworld.id="+data.number("id")+
                " for this world. Moving saved dimensions requires a migration.");
        data.set("id",ForgeWorld.settings.dimension);
    }
    @Override public String getDimensionName(){return "Interworld";}
    @Override public String getWelcomeMessage(){return Language.client.get().tr("Междумирье","Interworld");}
    @Override public String getDepartMessage(){return Language.client.get().tr("Путь домой","Heading home");}
    @Override protected void registerWorldChunkManager(){
        worldChunkMgr=new WorldChunkManagerHell(BiomeGenBase.sky,0);
        hasNoSky=true;
    }
    @Override public boolean canRespawnHere(){return false;}
    @Override public boolean isSurfaceWorld(){return false;}
    @Override public boolean canCoordinateBeSpawn(int x,int z){return false;}
    @Override public boolean canDoRainSnowIce(Chunk c){return false;}
    @Override public boolean canDoLightning(Chunk c){return false;}
    @Override public boolean isDaytime(){return false;}
    @Override public void updateWeather(){}
    @Override public void calculateInitialWeather(){}
    @Override public float calculateCelestialAngle(long time,float partial){return .5f;}
    @Override protected void generateLightBrightnessTable(){
        super.generateLightBrightnessTable();
        for(int i=0;i<16;i++)lightBrightnessTable[i]=.32f+.68f*lightBrightnessTable[i];
    }
    @SideOnly(Side.CLIENT)
    @Override public Vec3 getFogColor(float angle,float partial){return Vec3.createVectorHelper(.151,.114,.267);}
    @SideOnly(Side.CLIENT)
    @Override public boolean getWorldHasVoidParticles(){return false;}
    @Override public IChunkProvider createChunkGenerator(){return new Empty(worldObj);}

    private static final class Empty implements IChunkProvider {
        private final World world;
        Empty(World world){this.world=world;}
        public boolean chunkExists(int x,int z){return true;}
        public Chunk provideChunk(int x,int z){
            Chunk c=new Chunk(world,x,z);
            Arrays.fill(c.getBiomeArray(),(byte)BiomeGenBase.sky.biomeID);
            c.isTerrainPopulated=true;
            c.isLightPopulated=true;
            c.generateSkylightMap();
            return c;
        }
        public Chunk loadChunk(int x,int z){return provideChunk(x,z);}
        public void populate(IChunkProvider source,int x,int z){}
        public boolean saveChunks(boolean all,IProgressUpdate progress){return true;}
        public boolean unloadQueuedChunks(){return false;}
        public boolean canSave(){return true;}
        public String makeString(){return "EchoPantheons Interworld";}
        public List getPossibleCreatures(EnumCreatureType type,int x,int y,int z){return Collections.emptyList();}
        public ChunkPosition func_147416_a(World w,String type,int x,int y,int z){return null;}
        public int getLoadedChunkCount(){return 0;}
        public void recreateStructures(int x,int z){}
        public void saveExtraData(){}
    }

    /** Vanilla's teleporter searches for or builds Nether portals. A passage
     * has an explicit, previously verified receiving pad on the other side. */
    static boolean cross(EntityPlayerMP p,WorldServer level,final Point pad,final float yaw,final float pitch){
        if(!BookPackets.connected(p))return false;
        p.mountEntity(null);
        if(p.worldObj!=level){
            Teleporter route=new Teleporter(level){
                @Override public void placeInPortal(Entity e,double x,double y,double z,float heading){
                    e.setLocationAndAngles(pad.x+.5,pad.y+.06,pad.z+.5,yaw,pitch);
                }
            };
            MinecraftServer.getServer().getConfigurationManager().transferPlayerToDimension(p,level.provider.dimensionId,route);
        }
        if(p.worldObj!=level)return false;
        p.motionX=p.motionY=p.motionZ=0;p.fallDistance=0;
        p.playerNetServerHandler.setPlayerLocation(pad.x+.5,pad.y+.06,pad.z+.5,yaw,pitch);
        return true;
    }
}
