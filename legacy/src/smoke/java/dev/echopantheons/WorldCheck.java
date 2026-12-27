package dev.echopantheons;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.EntityList;

@Mod(modid="echotest",name="Echo world test",version="1")
public final class WorldCheck {
    private boolean reject,reached;
    @cpw.mods.fml.common.eventhandler.SubscribeEvent public void protection(net.minecraftforge.event.world.BlockEvent.PlaceEvent event){
        if(reject&&event.placedBlock==ForgeContent.BLOCKS.get("pantheon_altar")){reached=true;event.setCanceled(true);}
    }
    private void relocation(WorldServer world){
        ForgeWorld w=new ForgeWorld(world);
        net.minecraft.entity.player.EntityPlayerMP p=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world);
        Point pt=new Point(4,70,4);
        world.getChunkFromBlockCoords(pt.x,pt.z);
        w.archive().forget(pt);w.archive().forget(pt.plus(0,-1,0));
        w.place(pt,"air",0);
        w.place(pt.plus(0,-1,0),"stone",0);
        if(!w.at(pt.plus(0,-1,0)).equals("stone"))throw new AssertionError("Test support unavailable");
        p.setLocationAndAngles(4.5,70,7.5,180,0);
        String id="shrine."+java.util.UUID.randomUUID();
        Archive.Row ticket=w.archive().global(id);
        ticket.set("type","zeus");ticket.set("seals",4);ticket.set("ready",19345);
        net.minecraft.item.ItemStack stack=ForgeContent.stack("pantheon_altar",1);
        ForgeContent.tag(stack,id+"|zeus|4");
        p.inventory.mainInventory[p.inventory.currentItem]=stack;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
        try{
            reject=true;
            if(stack.tryPlaceItemIntoWorld(p,world,4,69,4,1,.5f,1,.5f)||!w.at(pt).equals("air")
                ||!reached||stack.stackSize!=1||w.archive().existing(id)==null||w.archive().site(pt)!=null)
                throw new AssertionError("Protection: event="+reached+" item="+stack.stackSize+" block="+w.at(pt)+" parcel="+w.archive().existing(id));
            reject=false;
            boolean placed=stack.tryPlaceItemIntoWorld(p,world,4,69,4,1,.5f,1,.5f);
            if(!placed||stack.stackSize!=0
                    ||w.archive().existing(id)!=null||!w.at(pt).equals("pantheon_altar")||w.mode(pt)!=4)
                throw new AssertionError("Relocation failed: placed="+placed+" remaining="+stack.stackSize+" packed="+w.archive().existing(id)+" actual="+w.at(pt)+"/"+w.mode(pt)+" site="+w.archive().site(pt)+" ledger="+w.archive().snapshot());
            Archive.Site restored=w.archive().site(pt);
            if(restored==null||!restored.attuned()||!restored.id().equals("zeus")||restored.time("ready")!=19345)
                throw new AssertionError("Relocation lost existing shrine data");
            System.out.println("ECHO_FORGE_RELOCATION_PASS cancel, place, imprint and cooldown");
        }finally{
            reject=false;
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(this);
            w.archive().remove(id);w.archive().forget(pt);
            w.place(pt,"air",0);w.place(pt.plus(0,-1,0),"air",0);
            p.inventory.mainInventory[p.inventory.currentItem]=null;
        }
    }
    @Mod.EventHandler public void run(FMLServerStartedEvent event){
        MinecraftServer server=MinecraftServer.getServer();
        WorldServer w=server.worldServerForDimension(0);
        if(!"echo-smoke".equals(w.getWorldInfo().getWorldName()))throw new AssertionError("Wrong level");
        try{
            relocation(w);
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
