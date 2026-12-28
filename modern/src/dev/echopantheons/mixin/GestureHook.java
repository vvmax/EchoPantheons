package dev.echopantheons.mixin;

import dev.echopantheons.EchoClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Successful use resets the hand height even with CONSUME. Leave slot
 * swaps, left-click swings, shield blocking and the off hand untouched. */
@Mixin(LocalPlayer.class)
abstract class GestureHook {
    @Inject(method="itemUsed",at=@At("HEAD"),cancellable=true)
    private void echopantheons$gesture(InteractionHand hand,CallbackInfo info){
        if(hand==InteractionHand.MAIN_HAND&&EchoClient.animatedUse((LocalPlayer)(Object)this))info.cancel();
    }
}
