package dev.echopantheons.mixin;

import dev.echopantheons.FabricCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class DeathHook {
    @Inject(method="die",at=@At("HEAD"))
    private void echopantheons$beforeDrops(DamageSource source,CallbackInfo info){
        FabricCombat.death((ServerPlayer)(Object)this);
    }
}
