package dev.echopantheons;

import java.util.function.Consumer;
import org.joml.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.special.*;
import net.minecraft.resources.Identifier;

/** Hands use the same sculpt as the creature. The inventory uses a separate pixel drawing. */
final class HeldRelic implements NoDataSpecialModelRenderer {
    record Definition(String item) implements NoDataSpecialModelRenderer.Unbaked {
        static final MapCodec<Definition> CODEC=Codec.STRING.fieldOf("item").xmap(Definition::new,Definition::item);
        @Override public MapCodec<Definition> type(){return CODEC;}
        @Override public HeldRelic bake(SpecialModelRenderer.BakingContext ctx){return new HeldRelic(item);}
    }
    private final Mesh.Bone model;
    private final RenderType solid,shimmer;
    private HeldRelic(String id){
        model=Mesh.held(id).roots.getFirst();
        Identifier texture=EchoFabric.id("textures/entity/held/"+id+".png");
        solid=RenderTypes.entitySolid(texture);shimmer=RenderTypes.entitySolidGlint(texture);
    }
    @Override public void getExtents(Consumer<Vector3fc> output){
        float[] v=model.vertices;
        for(int i=0;i<v.length;i+=5)output.accept(new Vector3f(.5f+v[i]/16,.5f-v[i+1]/16,.5f-v[i+2]/16));
    }
    @Override public void submit(PoseStack stack,SubmitNodeCollector nodes,int light,int overlay,boolean foil,int outline){
        stack.pushPose();
        stack.translate(.5f,.5f,.5f);
        stack.scale(1/16f,-1/16f,-1/16f);
        nodes.submitCustomGeometry(stack,foil?shimmer:solid,(pose,buffer)->{
            float[] v=model.vertices,n=model.normals;
            for(int i=0;i<v.length;i+=5){
                int j=i/20*3;
                buffer.addVertex(pose,v[i],v[i+1],v[i+2]).setColor(-1).setUv(v[i+3],v[i+4])
                    .setOverlay(overlay).setLight(light).setNormal(pose,n[j],n[j+1],n[j+2]);
            }
        });
        stack.popPose();
    }
}
