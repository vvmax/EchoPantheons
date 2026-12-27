package dev.echopantheons;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.*;

final class Diadem extends RenderLayer<AvatarRenderState,PlayerModel> {
    private final Mesh.Bone head=Mesh.diadem().roots.getFirst().children.getFirst();
    private final RenderType material=RenderTypes.entitySolid(EchoFabric.id("textures/entity/worn/heavens.png"));
    private Diadem(AvatarRenderer<?> parent){super(parent);}
    static void setup(){
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type,renderer,helper,context)->{
            if(renderer instanceof AvatarRenderer<?> player)helper.register(new Diadem(player));
        });
    }
    @Override public void submit(PoseStack stack,SubmitNodeCollector nodes,int light,AvatarRenderState state,float yaw,float pitch){
        if(!Honors.shows(state.id)||state.isInvisible||state.isSpectator)return;
        PlayerModel body=getParentModel();
        body.setupAnim(state);
        stack.pushPose();
        body.head.translateAndRotate(stack);
        stack.scale(1/16f,1/16f,1/16f);
        stack.translate(0,-Honors.lift(FabricContent.key(state.headEquipment),state.ageInTicks),0);
        Vestments.submit(head,stack,nodes,material,light);
        stack.popPose();
    }
}
