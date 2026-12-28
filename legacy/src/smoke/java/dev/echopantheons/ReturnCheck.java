package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;

/** Exercise the real death event with a known player whose channel closed. */
final class ReturnCheck {
    private static final UUID ID=UUID.fromString("627d2203-ff9b-4009-93c0-010ed5c81dc5");
    private static EntityPlayerMP player(WorldServer level){
        EntityPlayerMP p=new EntityPlayerMP(MinecraftServer.getServer(),level,
                new GameProfile(ID,"EchoCache"),new ItemInWorldManager(level));
        ForgeCampaign.connect(p);
        return p;
    }
    private static ItemStack[] equipment(){
        ItemStack hammer=ForgeContent.stack("mjolnir",1).setStackDisplayName("Кузня ⚒");
        hammer.setItemDamage(31);
        ForgeContent.tag(hammer,"ascended");
        ItemStack helm=new ItemStack(Items.iron_helmet);
        helm.setItemDamage(7);
        return new ItemStack[]{hammer,helm,ForgeContent.stack("burial_silver",3),new ItemStack(Items.diamond,5)};
    }
    static void die(WorldServer rift){
        EntityPlayerMP p=player(rift);
        ForgeWorld.Visitor v=new ForgeWorld.Visitor(p);
        if(!Recovery.accepts(v)||BookPackets.connected(p)||!BookPackets.participant(p))
            throw new AssertionError("Expected an offline player in the Interworld");
        ItemStack[] kit=equipment();
        p.inventory.mainInventory[7]=kit[0];
        p.inventory.armorInventory[3]=kit[1];
        p.inventory.setItemStack(kit[2]);
        ContainerPlayer menu=(ContainerPlayer)p.openContainer;
        menu.craftMatrix.setInventorySlotContents(3,kit[3]);
        menu.craftResult.setInventorySlotContents(0,new ItemStack(Items.diamond,17));
        p.onDeath(DamageSource.fall);
        if(Recovery.count(v.data())!=kit.length||!p.capturedDrops.isEmpty()||p.inventory.getItemStack()!=null
                ||menu.craftMatrix.getStackInSlot(3)!=null||menu.craftResult.getStackInSlot(0)!=null
                ||p.inventory.mainInventory[7]!=null||p.inventory.armorInventory[3]!=null)
            throw new AssertionError("Missing or repeated Interworld transfer");
    }
    static void verify(WorldServer world){
        EntityPlayerMP p=player(world);
        ForgeWorld.Visitor v=new ForgeWorld.Visitor(p);
        ItemStack[] kit=equipment();
        if(Recovery.count(v.data())!=kit.length)throw new AssertionError("Lost cache after reload");
        Recovery.retrieve(v,0);
        Recovery.retrieve(v,0);
        if(Recovery.count(v.data())!=0||p.inventory.mainInventory[kit.length]!=null)
            throw new AssertionError("Repeated cache claim");
        for(int i=0;i<kit.length;i++)
            if(!ItemStack.areItemStacksEqual(kit[i],p.inventory.mainInventory[i]))
                throw new AssertionError("Wrong stack after reload "+i+" "+p.inventory.mainInventory[i]);
        System.out.println("ECHO_FORGE_RECOVERY_PASS closed channel, inventory, armor, cursor, crafting grid, disk and one claim");
    }
}
