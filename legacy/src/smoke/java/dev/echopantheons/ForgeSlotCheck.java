package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.util.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.*;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S30PacketWindowItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.world.WorldServer;

/** Exercise the real right-click handler, including its quantity-only
 * suppression of container updates. Read the resulting wire values. */
final class ForgeSlotCheck {
    private final Map<Integer,ItemStack> sent=new HashMap<>();
    private boolean capture;
    private void record(Packet packet){
        if(!capture)return;
        if(packet instanceof S30PacketWindowItems)throw new AssertionError("Full inventory on a block click");
        if(!(packet instanceof S2FPacketSetSlot))return;
        PacketBuffer data=new PacketBuffer(Unpooled.buffer());
        try{
            packet.writePacketData(data);
            if(data.readByte()!=0)throw new AssertionError("Wrong container");
            int slot=data.readShort();
            sent.put(slot,data.readItemStackFromBuffer());
        }catch(IOException ex){throw new AssertionError(ex);}
        finally{data.release();}
    }
    private void click(EntityPlayerMP p,Point pos){
        C08PacketPlayerBlockPlacement packet=new C08PacketPlayerBlockPlacement();
        PacketBuffer data=new PacketBuffer(Unpooled.buffer());
        try{
            data.writeInt(pos.x);data.writeByte(pos.y);data.writeInt(pos.z);data.writeByte(1);
            data.writeItemStackToBuffer(p.getHeldItem());
            for(int i=0;i<3;i++)data.writeByte(8);
            packet.readPacketData(data);
        }catch(IOException ex){throw new AssertionError(ex);}
        finally{data.release();}
        sent.clear();
        capture=true;
        try{
            p.playerNetServerHandler.processPlayerBlockPlacement(packet);
            p.openContainer.detectAndSendChanges();
        }finally{capture=false;}
    }
    private void verify(EntityPlayerMP p,int i,int count){
        int slot=p.openContainer.getSlotFromInventory(p.inventory,i).slotNumber;
        ItemStack actual=p.inventory.getStackInSlot(i);
        if((actual==null?0:actual.stackSize)!=count)throw new AssertionError("Server slot "+i+" got "+actual);
        if(!sent.containsKey(slot)||!ItemStack.areItemStacksEqual(actual,sent.get(slot)))
            throw new AssertionError("Missing or stale slot "+i+" in "+sent);
    }
    void run(WorldServer w){
        MinecraftServer server=MinecraftServer.getServer();
        EntityPlayerMP p=new EntityPlayerMP(server,w,new GameProfile(UUID.randomUUID(),"EchoSlot"),new ItemInWorldManager(w));
        new NetHandlerPlayServer(server,new NetworkManager(false),p){
            @Override public void sendPacket(Packet packet){record(packet);}
        };
        Point pos=new Point(86,116,82);
        w.getChunkFromBlockCoords(pos.x,pos.z);
        ForgeWorld root=new ForgeWorld(w);
        p.setLocationAndAngles(pos.x+.5,pos.y,pos.z+2.5,180,0);
        if(!root.place(pos,"slavic_marker",0))throw new AssertionError("marker");
        try{
            p.inventory.mainInventory[0]=ForgeContent.stack("wheat",6);
            p.inventory.mainInventory[2]=ForgeContent.stack("flax_seed",3);
            p.inventory.mainInventory[10]=ForgeContent.stack("slavic_sign",1);
            p.inventory.currentItem=0;
            p.openContainer.addCraftingToCrafters(p);
            click(p,pos);
            verify(p,0,2);verify(p,2,5);verify(p,10,0);
            if(sent.size()!=3)throw new AssertionError("Extra slot "+sent);
            click(p,pos);
            if(sent.size()>1||sent.containsKey(38)||sent.containsKey(10))throw new AssertionError("Repeated offer "+sent);
            System.out.println("ECHO_FORGE_SLOTS_PASS held stack, secondary cost, merged output and rejected retry");
        }finally{root.place(pos,"air",0);}
    }
}
