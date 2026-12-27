package dev.echopantheons.mixin;

import dev.echopantheons.FabricCombat;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** The public ALLOW_DAMAGE event can reject damage, but cannot reduce it.
 * Modify just the accepted amount, before armor, absorption and statistics. */
@Mixin(Player.class)
abstract class DamageHook {
    @ModifyVariable(method="actuallyHurt",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private float echopantheons$guard(float original,ServerLevel world,DamageSource source,float amount){
        return (Object)this instanceof ServerPlayer p?FabricCombat.reduce(p,source,FabricCombat.attack(p,source,original)):original;
    }
}
