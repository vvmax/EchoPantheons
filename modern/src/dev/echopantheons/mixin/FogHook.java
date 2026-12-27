package dev.echopantheons.mixin;

import dev.echopantheons.Meter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class FogHook {
    @Inject(method="setupFog",at=@At("RETURN"))
    private void echopantheons$sand(CallbackInfoReturnable<FogData> info){
        var level=Minecraft.getInstance().level;
        if(level==null||!Meter.dust(level.getGameTime()))return;
        FogData fog=info.getReturnValue();
        fog.environmentalStart=Math.min(fog.environmentalStart,6f);
        fog.environmentalEnd=Math.min(fog.environmentalEnd,16f);
        fog.skyEnd=Math.min(fog.skyEnd,16f);
        fog.color.set(.77f,.57f,.36f,fog.color.w);
    }
}
