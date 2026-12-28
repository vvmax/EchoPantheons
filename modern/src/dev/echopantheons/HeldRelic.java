package dev.echopantheons;

import java.util.*;
import java.util.function.*;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Extract the pose while the owner and hand are still known. The render
 * thread only receives immutable values, including for remote players. */
final class HeldRelic implements SpecialModelRenderer<HeldRelic.Frame> {
    static final RenderStateDataKey<ArmMotion> ARM=RenderStateDataKey.create();
    record Frame(Grip pose,boolean first,boolean left) {}

    record Definition(Identifier base,String item,boolean raised) implements ItemModel.Unbaked {
        static final MapCodec<Definition> CODEC=RecordCodecBuilder.mapCodec(instance->instance.group(
            Identifier.CODEC.fieldOf("base").forGetter(Definition::base),
            Codec.STRING.fieldOf("item").forGetter(Definition::item),
            Codec.BOOL.optionalFieldOf("raised",false).forGetter(Definition::raised)
        ).apply(instance,Definition::new));
        @Override public MapCodec<Definition> type(){return CODEC;}
        @Override public void resolveDependencies(ResolvableModel.Resolver resolver){resolver.markDependency(base);}
        @Override public ItemModel bake(ItemModel.BakingContext ctx,Matrix4fc matrix){
            if(!Content.HELD.containsKey(item))return ctx.missingItemModel(matrix);
            var baker=ctx.blockModelBaker();
            var model=baker.getModel(base);
            var props=ModelRenderProperties.fromResolvedModel(baker,model,model.getTopTextureSlots());
            return new Hand(new HeldRelic(item,raised),props,matrix);
        }
    }

    private static final class Hand implements ItemModel {
        private final HeldRelic renderer;
        private final ModelRenderProperties props;
        private final Matrix4fc transform;
        private final Supplier<Vector3fc[]> bounds,mirroredBounds;
        private final Frame[] idle=new Frame[4];
        Hand(HeldRelic model,ModelRenderProperties props,Matrix4fc transform){
            renderer=model;this.props=props;this.transform=transform;
            Set<Vector3fc> points=new HashSet<>();
            model.getExtents(points::add);
            Vector3fc[] box=points.toArray(Vector3fc[]::new);
            bounds=()->box;
            Vector3fc[] other=new Vector3fc[box.length];
            for(int i=0;i<box.length;i++)other[i]=new Vector3f(1-box[i].x(),box[i].y(),box[i].z());
            mirroredBounds=()->other;
            for(int i=0;i<4;i++)idle[i]=new Frame(Grip.REST,(i&2)!=0,(i&1)!=0);
        }
        @Override public void update(ItemStackRenderState out,ItemStack stack,ItemModelResolver resolver,
                ItemDisplayContext view,ClientLevel level,ItemOwner owner,int seed){
            boolean left=view.leftHand(),first=view.firstPerson();
            Grip g=Grip.REST;
            ArmMotion arm=null;
            if(level!=null&&owner instanceof Player p&&left==(p.getMainArm()==HumanoidArm.LEFT)){
                Minecraft mc=Minecraft.getInstance();
                double now=level.getGameTime()+(double)mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                g=Grip.pose(renderer.key,p.getId(),now,p==mc.player);
                if(!first){
                    arm=ArmMotion.read(renderer.key,p.getId(),now);
                    if(arm!=null)((FabricRenderState)out).setData(ARM,arm);
                }
                if(g==Grip.HIDDEN)return;
            }
            Frame frame=g==Grip.REST?idle[(first?2:0)+(left?1:0)]:new Frame(g,first,left);
            out.appendModelIdentityElement(this);
            out.appendModelIdentityElement(frame);
            var layer=out.newLayer();
            if(stack.hasFoil()){
                layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
                out.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
                out.setAnimated();
            }
            if(g!=Grip.REST)out.setAnimated();
            layer.setLocalTransform(transform);
            layer.setExtents(left?mirroredBounds:bounds);
            layer.setupSpecialModel(renderer,frame);
            props.applyToLayer(layer,view);
            if(arm!=null&&arm.counter!=0){
                ItemTransform base=props.transforms().getTransform(view);
                Vector3f angles=new Vector3f(base.rotation());
                angles.x+=arm.counter;
                layer.setItemTransform(new ItemTransform(angles,base.translation(),base.scale()));
            }
        }
    }

    private final Mesh.Bone model;
    private final RenderType solid,shimmer;
    private final String key;
    private final boolean raised;
    HeldRelic(String id){this(id,false);}
    private HeldRelic(String id,boolean raised){
        key=id;
        this.raised=raised;
        model=Mesh.held(id).roots.getFirst();
        Identifier texture=EchoFabric.id("textures/entity/held/"+id+".png");
        solid=RenderTypes.entitySolid(texture);shimmer=RenderTypes.entitySolidGlint(texture);
    }
    @Override public Frame extractArgument(ItemStack item){return null;}
    @Override public void getExtents(Consumer<Vector3fc> output){
        points(output,model,0,0,0);
        for(Mesh.Bone b:model.children)points(output,b,b.x,b.y,b.z);
    }
    private static void points(Consumer<Vector3fc> output,Mesh.Bone b,float x,float y,float z){
        float[] v=b.vertices;
        for(int i=0;i<v.length;i+=5)
            output.accept(new Vector3f(.5f+(x+v[i])/16,.5f-(y+v[i+1])/16,.5f-(z+v[i+2])/16));
    }
    @Override public void submit(Frame frame,PoseStack stack,SubmitNodeCollector nodes,int light,int overlay,boolean foil,int outline){
        render(stack,nodes,light,overlay,foil,frame,frame==null?Grip.REST:frame.pose);
    }
    void render(PoseStack stack,SubmitNodeCollector nodes,int light,int overlay,boolean foil,Frame frame,Grip g){
        stack.pushPose();
        stack.translate(.5f,.5f,.5f);
        if(frame!=null&&frame.first){
            float sign=frame.left?-1:1;
            stack.translate(sign*g.x,g.y+Grip.raise(key)*1.5f,g.z);
            if(g!=Grip.REST){
                stack.rotateDegrees(Axis.XP,g.pitch);
                stack.rotateDegrees(Axis.YP,sign*g.yaw);
                stack.rotateDegrees(Axis.ZP,sign*g.roll);
            }
        }
        // Left display transforms mirror the orientation of the hand.
        // Also reflect the geometry so blades, spouts and engravings face
        // their intended direction on asymmetric tools.
        boolean mirror=frame!=null&&frame.left;
        stack.scale(mirror?-1/16f:1/16f,-1/16f,-1/16f);
        int base=Mesh.light(light,raised?7:(int)(8*g.power));
        int bright=Mesh.light(light,raised?15:10+Math.round(5*g.power));
        nodes.submitCustomGeometry(stack,foil?shimmer:solid,(pose,buffer)->{
            MeshWriter writer=new MeshWriter(mirror);
            writer.write(pose,buffer,model,-1,overlay,base,bright);
            if(model.children.isEmpty())return;
            PoseStack pieces=new PoseStack();
            pieces.last().set(pose);
            for(Mesh.Bone b:model.children){
                pieces.pushPose();
                pieces.translate(b.x,g.height(b),b.z);
                pieces.rotateDegrees(Axis.ZP,g.roll(b));
                pieces.rotateDegrees(Axis.YP,g.yaw(b));
                writer.write(pieces.last(),buffer,b,-1,overlay,base,bright);
                pieces.popPose();
            }
        });
        stack.popPose();
    }
}
