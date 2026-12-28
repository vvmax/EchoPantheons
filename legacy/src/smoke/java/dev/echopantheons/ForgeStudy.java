package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

public final class ForgeStudy extends ServerStudy {
    private final WorldServer base;
    private final Object owner;
    ForgeStudy(WorldServer level,Object mod){
        super("Forge",new ForgeWorld(level));
        base=level;owner=mod;
        base.getGameRules().setOrCreateGameRule("doMobSpawning","false");
        base.getGameRules().setOrCreateGameRule("doDaylightCycle","false");
        base.setWorldTime(6000);
        setup();
        FMLCommonHandler.instance().bus().register(this);
    }
    @Override void load(Point center){
        ForgeChunkManager.Ticket ticket=ForgeChunkManager.requestTicket(owner,base,ForgeChunkManager.Type.NORMAL);
        if(ticket==null)throw new AssertionError("Study ticket");
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            int cx=(center.x>>4)+x,cz=(center.z>>4)+z;
            base.getChunkFromChunkCoords(cx,cz);
            ForgeChunkManager.forceChunk(ticket,new ChunkCoordIntPair(cx,cz));
        }
    }
    @SuppressWarnings("unchecked")
    @Override Hero create(int i){
        EntityPlayerMP target=new EntityPlayerMP(MinecraftServer.getServer(),base,
            new GameProfile(new UUID(716243,i+1),"EchoStudy"+i),new ItemInWorldManager(base));
        ForgeCampaign.connect(target);
        base.playerEntities.add(target);
        return new ForgeWorld.Visitor(target);
    }
    @Override void position(Hero p,double x,double y,double z){
        EntityPlayerMP target=((ForgeWorld.Visitor)p).player;
        target.onUpdate();
        target.setLocationAndAngles(x,y,z,180,0);
        target.motionX=target.motionY=target.motionZ=0;
        target.onGround=true;
    }
    @Override EchoMob find(String uid){
        for(Object entity:base.loadedEntityList)
            if(entity instanceof EchoMob&&((EchoMob)entity).uid().equals(uid))return (EchoMob)entity;
        return null;
    }
    @Override int age(EchoMob actor){return actor.ticksExisted;}
    @Override int count(){return MinecraftServer.getServer().getTickCounter();}
    @Override int children(){
        int n=0;
        for(Object obj:base.loadedEntityList)if(obj instanceof EchoMob&&((EchoMob)obj).life.helper())n++;
        return n;
    }
    @Override void stop(){MinecraftServer.getServer().initiateShutdown();}
    @SubscribeEvent public void frame(TickEvent.ServerTickEvent event){
        if(event.phase==TickEvent.Phase.START)start();else end();
    }
}
