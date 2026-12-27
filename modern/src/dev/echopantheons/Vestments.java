package dev.echopantheons;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;

/** Articulated pieces attach to the wearer's animated joints, including armor stands. */
final class Vestments implements ArmorRenderer {
    private final Mesh mesh;
    private final RenderType plain,enchanted;
    private Vestments(String id){
        mesh=Mesh.worn(id);
        Identifier texture=EchoFabric.id("textures/entity/worn/"+id+".png");
        plain=RenderTypes.entitySolid(texture);enchanted=RenderTypes.entitySolidGlint(texture);
    }
    static void register(){
        for(Content.Def d:Content.ITEMS.values())if(d.armor)
            ArmorRenderer.register(ctx->new Vestments(d.id),FabricContent.ITEMS.get(d.id));
    }
    @Override public void render(PoseStack stack,SubmitNodeCollector nodes,ItemStack item,HumanoidRenderState state,
                                 EquipmentSlot slot,int light,HumanoidModel<HumanoidRenderState> wearer){
        // Vanilla model submission is deferred. Snapshot every joint in the current pose.
        wearer.setupAnim(state);
        RenderType material=item.hasFoil()?enchanted:plain;
        for(Mesh.Bone part:mesh.roots.getFirst().children){
            ModelPart joint=switch(part.name){
                case "head" -> wearer.head;
                case "body" -> wearer.body;
                case "right_arm" -> wearer.rightArm;
                case "left_arm" -> wearer.leftArm;
                case "right_leg" -> wearer.rightLeg;
                case "left_leg" -> wearer.leftLeg;
                default -> throw new IllegalStateException(part.name);
            };
            stack.pushPose();
            joint.translateAndRotate(stack);
            stack.scale(mesh.scale,mesh.scale,mesh.scale);
            submit(part,stack,nodes,material,light);
            stack.popPose();
        }
    }
    static void submit(Mesh.Bone part,PoseStack stack,SubmitNodeCollector nodes,RenderType material,int light){
        int bright=Mesh.light(light,9);
        nodes.submitCustomGeometry(stack,material,(pose,buffer)->{
            float[] v=part.vertices,n=part.normals;
            for(int i=0;i<v.length;i+=5){
                int j=i/20*3;
                buffer.addVertex(pose,v[i],v[i+1],v[i+2]).setColor(-1).setUv(v[i+3],v[i+4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(i<part.glowStart?light:bright).setNormal(pose,n[j],n[j+1],n[j+2]);
            }
        });
    }
}
