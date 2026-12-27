package dev.echopantheons;

import java.util.function.Consumer;
import org.joml.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.special.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Hands use the same sculpt as the creature. The inventory uses a separate pixel drawing. */
public final class HeldRelic implements NoDataSpecialModelRenderer {
    public static boolean inFlight(Player p,ItemStack stack,ItemDisplayContext view){
        if(Trails.view().length==0||(!view.firstPerson()&&view!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                &&view!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND))return false;
        return view.leftHand()==(p.getMainArm()==HumanoidArm.LEFT)&&Trails.thrown(FabricContent.key(stack),p.getId());
    }
    record Definition(String item,boolean firstPerson,boolean raised) implements NoDataSpecialModelRenderer.Unbaked {
        static final MapCodec<Definition> CODEC=RecordCodecBuilder.mapCodec(instance->instance.group(
            Codec.STRING.fieldOf("item").forGetter(Definition::item),
            Codec.BOOL.optionalFieldOf("first_person",false).forGetter(Definition::firstPerson),
            Codec.BOOL.optionalFieldOf("raised",false).forGetter(Definition::raised)
        ).apply(instance,Definition::new));
        @Override public MapCodec<Definition> type(){return CODEC;}
        @Override public HeldRelic bake(SpecialModelRenderer.BakingContext ctx){return new HeldRelic(item,firstPerson,raised);}
    }
    private final Mesh.Bone model;
    private final RenderType solid,shimmer;
    private final String held;
    private final boolean raised;
    HeldRelic(String id){this(id,false,false);}
    private HeldRelic(String id,boolean first,boolean raised){
        held=first?id:null;
        this.raised=raised;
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
        double charge=0;
        if(held!=null&&Trails.view().length>0){
            var mc=net.minecraft.client.Minecraft.getInstance();
            if(mc.level!=null&&mc.player!=null){
                double frame=mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                charge=Trails.charged(held,mc.player.getId(),mc.level.getGameTime()+frame);
                Grip g=Grip.draw(held,charge);
                if(g!=null){
                    stack.translate(g.x,g.y,g.z);
                    stack.rotateDegrees(Axis.XP,g.pitch);
                    stack.rotateDegrees(Axis.ZP,g.roll);
                }
            }
        }
        stack.scale(1/16f,-1/16f,-1/16f);
        int base=Mesh.light(light,raised?7:(int)(8*charge));
        int bright=Mesh.light(light,raised?15:10+(int)java.lang.Math.round(5*charge));
        nodes.submitCustomGeometry(stack,foil?shimmer:solid,(pose,buffer)->{
            float[] v=model.vertices,n=model.normals;
            for(int i=0;i<v.length;i+=5){
                int j=i/20*3;
                buffer.addVertex(pose,v[i],v[i+1],v[i+2]).setColor(-1).setUv(v[i+3],v[i+4])
                    .setOverlay(overlay).setLight(i<model.glowStart?base:bright).setNormal(pose,n[j],n[j+1],n[j+2]);
            }
        });
        stack.popPose();
    }
}
