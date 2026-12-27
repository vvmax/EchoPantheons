package dev.echopantheons.mixin;

import dev.echopantheons.HeldRelic;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
abstract class ThrownHook {
    // At extraction time both the resolved hand and owner are available.
    // The later special-model callback only has shared, baked item data.
    @Inject(method="updateForTopItem",at=@At("TAIL"))
    private void echopantheons$hand(ItemStackRenderState output,ItemStack stack,ItemDisplayContext view,
                                    Level level,ItemOwner owner,int seed,CallbackInfo info){
        if(owner instanceof Player p&&!stack.isEmpty()&&HeldRelic.inFlight(p,stack,view))output.clear();
    }
}
