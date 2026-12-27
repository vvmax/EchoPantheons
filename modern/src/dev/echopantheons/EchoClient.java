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
    @Override public void onInitializeClient(){
        Language.client=()->Language.locale(net.minecraft.client.Minecraft.getInstance().options.languageCode);
        BookScreen.setup();
        Diadem.setup();
        Vestments.register();
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,EchoFabric.id("armory"),HeldRelic.Definition.CODEC);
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
            super(ctx);mesh=new Mesh(kind);shadowRadius=kind.width*.6f;
            material=RenderTypes.entityCutout(EchoFabric.id("textures/entity/"+kind.id+".png"));
        }
        @Override protected boolean affectedByCulling(EchoMob entity){
            return !entity.performance.returning()&&(entity.mode()&(Finale.CROWNED|Finale.ERASED))==0&&!Mesh.Pose.distant(Traces.CLIENT.local(entity.getId()));
        }
        public State createRenderState(){return new State();}
        @Override public void extractRenderState(EchoMob entity,State state,float partial){
            super.extractRenderState(entity,state,partial);
            int action=entity.deathTime==0?entity.getEntityData().get(EchoMob.ACTION):0;
            state.pose=new Mesh.Pose(entity.kind,state.ageInTicks,(float)Math.hypot(entity.getX()-entity.xo,entity.getZ()-entity.zo),
                action,((int)entity.level().getGameTime()-entity.getEntityData().get(EchoMob.START))+partial,
                Traces.CLIENT.local(entity.getId())).with(entity.mode()).motionBlend(entity.motionBlend(partial));
            state.pose.blinkOffset=entity.getId()&127;
            entity.performance.apply(state.pose,action,entity.level().getGameTime(),partial,
                entity.getEntityData().get(EchoMob.GESTURE),entity.hurtTime,entity.deathTime);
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
                    Ribbons.draw(mesh,original,yaw,x,y,z,(a,b,c,color)->
                        buffer.addVertex(pose,(float)a,(float)b,(float)c).setColor(color)));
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
                s.pose=echo;
                for(Mesh.Bone b:mesh.roots)draw(b,s,stack,nodes);
                s.pose=original;
                stack.popPose();
            }
            stack.rotate(Axis.YP.rotationDegrees(180-s.yaw));
            if(s.pose.flight>0&&mesh.projectile!=null){
                stack.pushPose();
                stack.translate(-s.pose.flightX,s.pose.flightY,-s.pose.flight);
                stack.scale(-mesh.scale,-mesh.scale,mesh.scale);
                stack.rotate(Axis.XP.rotationDegrees(s.pose.spin));
                if(mesh.key.equals("thor"))stack.translate(0,-8.34f,0);
                surface(mesh.projectile,s,stack,nodes);
                stack.popPose();
            }
            stack.scale(-mesh.scale,-mesh.scale,mesh.scale);
            stack.translate(0,-24,0);
            for(Mesh.Bone b:mesh.roots)draw(b,s,stack,nodes);
            stack.popPose();
        }
        void draw(Mesh.Bone b,State s,PoseStack stack,SubmitNodeCollector nodes){
            if(!b.visible(s.pose))return;
            stack.pushPose();
            stack.translate(b.lateral(s.pose),b.height(s.pose),b.depth(s.pose));
            float scale=b.size(s.pose);
            if(scale!=1)stack.scale(scale,scale,scale);
            stack.rotate(Axis.ZP.rotationDegrees(b.roll(s.pose)));
            stack.rotate(Axis.YP.rotationDegrees(b.yaw(s.pose)));
            stack.rotate(Axis.XP.rotationDegrees(b.pitch(s.pose)));
            if(b==mesh.projectile?s.pose.flight==0:!s.pose.hidden())surface(b,s,stack,nodes);
            for(Mesh.Bone child:b.children)draw(child,s,stack,nodes);
            stack.popPose();
        }
        void surface(Mesh.Bone b,State s,PoseStack stack,SubmitNodeCollector nodes){
            int tint=(s.pose.mode&Battle.SHADE)!=0&&mesh.key.equals("tsukuyomi")?0xff94ceff:s.color;
            if(b.vertices.length==0)return;
            int base=Mesh.light(s.lightCoords,s.pose.reflection(b));
            int bright=Mesh.light(base,s.pose.runeLight());
            nodes.submitCustomGeometry(stack,material,(pose,buffer)->{
                float[] v=b.vertices,n=b.normals;
                for(int i=0;i<v.length;i+=5){
                    int j=i/20*3;
                    buffer.addVertex(pose,v[i],v[i+1],v[i+2]).setColor(tint).setUv(v[i+3],v[i+4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(i<b.glowStart?base:bright).setNormal(pose,n[j],n[j+1],n[j+2]);
                }
            });
        }
    }
}
