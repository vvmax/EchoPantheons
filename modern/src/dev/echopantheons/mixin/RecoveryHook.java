package dev.echopantheons.mixin;

import dev.echopantheons.FabricCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class RecoveryHook {
    // At this point vanilla already applied keepInventory and removed items
    // with the curse of vanishing. Leave any unhandled slots to Inventory.
    @Inject(method="dropEquipment",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
    private void echopantheons$saveEquipment(ServerLevel level,CallbackInfo info){
        if((Object)this instanceof ServerPlayer player)FabricCombat.collect(player);
    }
}
