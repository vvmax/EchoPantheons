package dev.echopantheons;

import java.util.*;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class EchoClient extends EchoForge.Proxy {
    @Override public void renderers(){RenderingRegistry.registerEntityRenderingHandler(EchoMob.class,new SpiritRenderer());}
    static class SpiritRenderer extends Render {
        final Map<Roster.Kind,Mesh> meshes=new HashMap<>();
        final Map<Mesh.Bone,Integer> lists=new IdentityHashMap<>();
        @Override public ResourceLocation getEntityTexture(Entity entity){
            return new ResourceLocation(Roster.DOMAIN,"textures/entity/"+((EchoMob)entity).kind.id+".png");
        }
        @Override public void doRender(Entity entity,double x,double y,double z,float yaw,float dt){
            EchoMob e=(EchoMob)entity;
            if(e.isInvisible())return;
            if(e.kind.elite&&x*x+y*y+z*z<1024)BossStatus.setBossStatus(e,false);
            Mesh mesh=meshes.computeIfAbsent(e.kind,Mesh::new);
            float speed=(float)Math.hypot(e.posX-e.prevPosX,e.posZ-e.prevPosZ);
            Mesh.Pose pose=new Mesh.Pose(e.kind,e.ticksExisted+dt,speed,e.getDataWatcher().getWatchableObjectInt(21),e.ticksExisted-e.actionStarted);
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_TEXTURE_BIT);
            GL11.glPushMatrix();
            try{
                GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_NORMALIZE);
                GL11.glColor4f(1,e.hurtTime>0?.55f:1,e.hurtTime>0?.55f:1,1);
                bindEntityTexture(entity);
                GL11.glTranslated(x,y,z);GL11.glRotatef(180-yaw,0,1,0);
                GL11.glScalef(mesh.scale,-mesh.scale,mesh.scale);
                GL11.glTranslatef(0,-24,0);
                for(Mesh.Bone root:mesh.roots)draw(root,pose);
            }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
        }
        void draw(Mesh.Bone b,Mesh.Pose pose){
            GL11.glPushMatrix();
            GL11.glTranslatef(b.x,b.y,b.z);
            GL11.glRotatef(b.roll(pose),0,0,1);GL11.glRotatef(b.yaw(pose),0,1,0);GL11.glRotatef(b.pitch(pose),1,0,0);
            if(b.vertices.length!=0){
                Integer list=lists.get(b);
                if(list==null){
                    list=GL11.glGenLists(1);
                    GL11.glNewList(list,GL11.GL_COMPILE);
                    float[] v=b.vertices,n=b.normals;
                    GL11.glBegin(GL11.GL_QUADS);
                    for(int i=0;i<v.length;i+=5){
                        int j=i/20*3;
                        GL11.glNormal3f(n[j],n[j+1],n[j+2]);
                        GL11.glTexCoord2f(v[i+3],v[i+4]);GL11.glVertex3f(v[i],v[i+1],v[i+2]);
                    }
                    GL11.glEnd();GL11.glEndList();lists.put(b,list);
                }
                GL11.glCallList(list);
            }
            for(Mesh.Bone child:b.children)draw(child,pose);
            GL11.glPopMatrix();
        }
    }
}
