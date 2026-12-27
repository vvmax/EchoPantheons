package dev.echopantheons.mixin;

import dev.echopantheons.FabricCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LivingEntity.class)
abstract class StrikeHook {
    @ModifyVariable(method="actuallyHurt",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private float echopantheons$melee(float original,ServerLevel world,DamageSource source,float amount){
        return FabricCombat.attack((LivingEntity)(Object)this,source,original);
    }
}
