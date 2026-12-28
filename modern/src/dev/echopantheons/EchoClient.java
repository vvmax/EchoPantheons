package dev.echopantheons;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;

public final class EchoClient implements ClientModInitializer {
    /** The living model and every armour layer consume the immutable
     * snapshot made during main-hand extraction, including an empty throw. */
    public static void poseArm(net.minecraft.client.model.geom.ModelPart arm,
                               net.minecraft.client.renderer.entity.state.AvatarRenderState state){
        var m=((net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState)state.getMainHandItemState()).getData(HeldRelic.ARM);
        if(m==null||state.isSpectator||state.isVisuallySwimming||state.isFallFlying)return;
        int side=state.mainArm==net.minecraft.world.entity.HumanoidArm.LEFT?-1:1;
        arm.xRot+=m.lift;arm.yRot+=side*m.sweep;arm.zRot+=side*m.out;
    }
    public static boolean animatedUse(net.minecraft.client.player.LocalPlayer owner){
        if(!(owner.getMainHandItem().getItem() instanceof FabricContent.Relic item))return false;
        return !item.def.charm()&&Powers.active(item.def)&&Content.HELD.containsKey(item.def.id)
            &&(!item.def.shield()||owner.isShiftKeyDown());
    }
    @Override public void onInitializeClient(){
        Language.client=()->Language.locale(net.minecraft.client.Minecraft.getInstance().options.languageCode);
        BookScreen.setup();
        Diadem.setup();
        Vestments.register();
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE,EchoFabric.id("armory"),HeldRelic.Definition.CODEC);
        EchoFabric.TYPES.forEach((name,type)->{
            EntityRendererProvider<EchoMob> factory=ctx->new Renderer(ctx,Roster.ALL.get(name));
            Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,EchoFabric.id(name),factory);
        });
    }
    static class State extends EntityRenderState {
        final Motion path=new Motion();
        Mesh.Pose pose;float yaw;int color;
    }
    static class Renderer extends EntityRenderer<EchoMob,State> {
        final Mesh mesh;
        final RenderType material;
        Renderer(EntityRendererProvider.Context ctx,Roster.Kind kind){
            super(ctx);mesh=Mesh.mob(kind);shadowRadius=kind.width*.6f;
            material=RenderTypes.entityCutout(EchoFabric.id("textures/entity/"+kind.id+".png"));
        }
        @Override protected boolean affectedByCulling(EchoMob entity){
            return !entity.performance.returning()&&(entity.mode()&(Finale.CROWNED|Finale.ERASED))==0&&!Mesh.Pose.distant(Traces.CLIENT.local(entity.getId()));
        }
        public State createRenderState(){return new State();}
        @Override public void extractRenderState(EchoMob entity,State state,float partial){
            super.extractRenderState(entity,state,partial);
            int action=entity.deathTime==0?entity.getEntityData().get(EchoMob.ACTION):0;
            Traces.Frame frame=Traces.CLIENT.current(entity.getId());
            int start=frame==null?entity.getEntityData().get(EchoMob.START):frame.start;
            state.pose=new Mesh.Pose(entity.kind,state.ageInTicks,(float)Math.hypot(entity.getX()-entity.xo,entity.getZ()-entity.zo),
                action,((int)entity.level().getGameTime()-start)+partial,frame==null?null:frame.cue)
                .with(entity.mode()).motionBlend(entity.motionBlend(partial));
            state.pose.blinkOffset=entity.getId()&127;
            entity.performance.apply(state.pose,action,entity.level().getGameTime(),partial,
                entity.getEntityData().get(EchoMob.GESTURE),entity.hurtTime,entity.deathTime);
            Performance.enter(state.pose,action,entity.getEntityData().get(EchoMob.REPORT),
                ((int)entity.level().getGameTime()-start)+partial);
            if(state.pose.project(state.path,state.x,state.y,state.z)){
                state.x=state.path.x;state.y=state.path.y;state.z=state.path.z;
            }
            float aim=entity.getEntityData().get(EchoMob.AIM);
            state.yaw=action>0?aim:state.pose.facing(entity.getYRot(partial),aim);
            entity.performance.recall(state.pose,state.x,state.y,state.z,state.yaw,entity.level().getGameTime(),partial);
            state.color=entity.hurtTime>0?0xffff8787:(entity.mode()&Battle.PETRIFIED)!=0?0xff93adce:0xffffffff;
        }
        @Override protected float getShadowRadius(State state){
            return state.pose!=null&&((state.pose.mode&Battle.SHADE)!=0||state.pose.hidden())?0:super.getShadowRadius(state);
        }
        @Override public void submit(State s,PoseStack stack,SubmitNodeCollector nodes,CameraRenderState camera){
            super.submit(s,stack,nodes,camera);
            if(s.isInvisible)return;
            stack.pushPose();
            Mesh.Pose original=s.pose;
            if(Ribbons.visible(original)){
                float yaw=s.yaw;double x=s.x,y=s.y,z=s.z;
                nodes.submitCustomGeometry(stack,RenderTypes.debugQuads(),(pose,buffer)->
                    Ribbons.draw(mesh,original,yaw,x,y,z,MeshWriter.ink(pose,buffer,0,0,0)));
            }
            for(int i=0;i<original.reflections();i++){
                Mesh.Pose echo=original.reflection(i);
                if(echo==null)continue;
                Cue c=original.cue;
                stack.pushPose();
                stack.translate(c.wx(c.u[i],c.v[i])-s.x,c.floor-s.y,c.wz(c.u[i],c.v[i])-s.z);
                stack.rotate(Axis.YP.rotationDegrees(180-s.yaw));
                stack.scale(mesh.scale,-mesh.scale,mesh.scale);
                stack.translate(0,-24,0);
                body(echo,stack,nodes,s.color,s.lightCoords);
                stack.popPose();
            }
            stack.rotate(Axis.YP.rotationDegrees(180-s.yaw));
            if(s.pose.flight>0&&mesh.projectile!=null){
                stack.pushPose();
                stack.translate(-s.pose.flightX,s.pose.flightY,-s.pose.flight);
                stack.scale(-mesh.scale,-mesh.scale,mesh.scale);
                stack.rotate(Axis.XP.rotationDegrees(s.pose.spin));
                if(mesh.key.equals("thor"))stack.translate(0,-8.34f,0);
                Mesh.Bone part=mesh.projectile;
                int tint=tint(original,s.color);
                int base=Mesh.light(s.lightCoords,original.reflection(part));
                int bright=Mesh.light(base,original.inlay(part));
                nodes.submitCustomGeometry(stack,material,(pose,buffer)->
                    new MeshWriter().write(pose,buffer,part,tint,OverlayTexture.NO_OVERLAY,base,bright));
                stack.popPose();
            }
            stack.scale(-mesh.scale,-mesh.scale,mesh.scale);
            stack.translate(0,-24,0);
            body(original,stack,nodes,s.color,s.lightCoords);
            stack.popPose();
        }
        int tint(Mesh.Pose frame,int color){
            return (frame.mode&Battle.SHADE)!=0&&mesh.key.equals("tsukuyomi")?0xff94ceff:color;
        }
        // Capture the sampled frame, not the mutable entity render state. All
        // joints on the same body use one material and one deferred node.
        void body(Mesh.Pose frame,PoseStack stack,SubmitNodeCollector nodes,int color,int light){
            int tint=tint(frame,color);
            nodes.submitCustomGeometry(stack,material,(pose,buffer)->
                new MeshWriter().body(pose,buffer,mesh,frame,tint,OverlayTexture.NO_OVERLAY,light));
        }
    }
}
