package dev.echopantheons;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.EntityList;

@Mod(modid="echotest",name="Echo world test",version="1")
public final class WorldCheck {
    @Mod.EventHandler public void run(FMLServerStartedEvent event){
        MinecraftServer server=MinecraftServer.getServer();
        WorldServer w=server.worldServerForDimension(0);
        if(!"echo-smoke".equals(w.getWorldInfo().getWorldName()))throw new AssertionError("Wrong level");
        try{
            int n=0;
            for(Roster.Kind k:Roster.ALL.values()){
                int x=(n%9)*6,z=(n/9)*6;
                w.getChunkFromBlockCoords(x,z);
                EchoMob e=new EchoMob(w,k);e.setLocationAndAngles(x+.5,60,z+.5,0,0);
                if(!w.spawnEntityInWorld(e))throw new AssertionError(k.id+" rejected");
                e.setHealth(e.getMaxHealth()*.6f);
                NBTTagCompound tag=new NBTTagCompound();
                if(!e.writeToNBTOptional(tag))throw new AssertionError("not saved");
                EchoMob copy=(EchoMob)EntityList.createEntityFromNBT(tag,w);
                if(copy==null||copy.kind!=k||copy.getHealth()!=e.getHealth()||copy.width!=k.width)
                    throw new AssertionError("bad restore "+k.id);
                e.setDead();n++;
            }
            System.out.println("ECHO_FORGE_PASS "+n+" world spawns and NBT restores");
        } finally {server.initiateShutdown();}
    }
}
