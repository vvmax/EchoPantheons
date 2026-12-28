package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** Call the native drop path, including vanishing and the recovery mixin. */
final class ReturnCheck extends FakePlayer {
    private static final UUID ID=UUID.fromString("627d2203-ff9b-4009-93c0-010ed5c81dc5");

    ReturnCheck(ServerLevel level){
        super(level,new GameProfile(ID,"EchoCache"));
    }
    private static ItemStack[] equipment(){
        var hammer=FabricContent.stack("mjolnir",1);
        hammer.set(DataComponents.CUSTOM_NAME,Component.literal("Кузня ⚒"));
        hammer.setDamageValue(31);
        FabricContent.tag(hammer,"ascended");
        var helm=new ItemStack(Items.IRON_HELMET);
        helm.setDamageValue(7);
        return new ItemStack[]{hammer,helm,new ItemStack(Items.TORCH,12),
                FabricContent.stack("burial_silver",3),new ItemStack(Items.DIAMOND,5)};
    }
    void drop(){
        var v=new FabricWorld.Visitor(this);
        if(!Recovery.accepts(v)||BookPackets.connected(this))
            throw new AssertionError("Expected a test player in the Interworld");
        ItemStack[] kit=equipment();
        var cursed=new ItemStack(Items.IRON_SWORD);
        cursed.enchant(registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE),1);
        getInventory().setItem(3,cursed);
        getInventory().setItem(7,kit[0]);
        setItemSlot(EquipmentSlot.HEAD,kit[1]);
        setItemSlot(EquipmentSlot.OFFHAND,kit[2]);
        inventoryMenu.setCarried(kit[3]);
        inventoryMenu.getCraftSlots().setItem(3,kit[4]);
        inventoryMenu.getResultSlot().set(new ItemStack(Items.DIAMOND,17));
        dropEquipment(level());
        if(Recovery.count(v.data())!=kit.length||!getInventory().isEmpty()||!inventoryMenu.getCarried().isEmpty()
                ||!inventoryMenu.getCraftSlots().isEmpty()||inventoryMenu.getResultSlot().hasItem())
            throw new AssertionError("Missing or repeated Interworld transfer "+Recovery.count(v.data()));
    }
    void verify(){
        var v=new FabricWorld.Visitor(this);
        ItemStack[] kit=equipment();
        if(Recovery.count(v.data())!=kit.length)throw new AssertionError("Lost cache after restart");
        Recovery.retrieve(v,0);
        Recovery.retrieve(v,0);
        if(Recovery.count(v.data())!=0||!getInventory().getItem(kit.length).isEmpty())
            throw new AssertionError("Repeated cache claim");
        for(int i=0;i<kit.length;i++)
            if(!ItemStack.matches(kit[i],getInventory().getItem(i)))
                throw new AssertionError("Wrong stack after reload "+i+" "+getInventory().getItem(i));
        System.out.println("ECHO_FABRIC_RECOVERY_PASS vanishing, inventory, armor, offhand, cursor, crafting grid, disk and one claim");
    }
}
