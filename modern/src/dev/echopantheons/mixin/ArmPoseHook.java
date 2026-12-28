package dev.echopantheons.mixin;

import dev.echopantheons.EchoClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class ArmPoseHook {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",at=@At("TAIL"))
    private void echopantheons$shoulder(HumanoidRenderState state,CallbackInfo info){
        if(state instanceof AvatarRenderState avatar)
            EchoClient.poseArm(((HumanoidModel<?>)(Object)this).getArm(state.mainArm),avatar);
    }
}
