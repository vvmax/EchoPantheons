package dev.echopantheons;

import java.util.*;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class EchoClient extends EchoForge.Proxy {
    @Override public void effect(byte[] data){
        net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(()->{if(mc.thePlayer!=null)Meter.receive(data);});
    }
    @Override public void tip(String text){
        net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(()->{if(mc.thePlayer!=null)mc.ingameGUI.func_110326_a(text,false);});
    }
    @Override public void receive(Page page){BookScreen.receive(page);}
    @Override public void renderers(){
        BookScreen.setup();
        Diadem.setup();
        for(String id:Content.HELD.keySet())
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(ForgeContent.ITEMS.get(id),new HeldRelic(id));
        ForgeContent.renderId=RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new ShrineRenderer());
        RenderingRegistry.registerEntityRenderingHandler(EchoMob.class,new SpiritRenderer());
    }
    static class SpiritRenderer extends Render {
        final Motion path=new Motion();
        final Map<Roster.Kind,Mesh> meshes=new HashMap<>();
        final Map<Mesh.Bone,Integer> lists=new IdentityHashMap<>();
        @Override public ResourceLocation getEntityTexture(Entity entity){
            return new ResourceLocation(Roster.DOMAIN,"textures/entity/"+((EchoMob)entity).kind.id+".png");
        }
        @Override public void doRender(Entity entity,double x,double y,double z,float yaw,float dt){
            EchoMob e=(EchoMob)entity;
            if(e.isInvisible())return;
            shadowSize=(e.mode()&Battle.SHADE)==0?e.kind.width*.6f:0;
            if(e.kind.elite&&(e.mode()&Battle.SHADE)==0&&x*x+y*y+z*z<1024)BossStatus.setBossStatus(e,false);
            Mesh mesh=meshes.computeIfAbsent(e.kind,Mesh::new);
            float speed=(float)Math.hypot(e.posX-e.prevPosX,e.posZ-e.prevPosZ);
            int action=e.deathTime==0?e.getDataWatcher().getWatchableObjectInt(21):0;
            Mesh.Pose pose=new Mesh.Pose(e.kind,e.ticksExisted+dt,speed,action,((int)e.worldObj.getTotalWorldTime()-e.getDataWatcher().getWatchableObjectInt(22))+dt,
                Traces.CLIENT.local(e.getEntityId())).with(e.mode()).motionBlend(e.motionBlend(dt));
            e.performance.apply(pose,action,e.worldObj.getTotalWorldTime(),dt,e.getDataWatcher().getWatchableObjectInt(28),e.hurtTime,e.deathTime);
            if(pose.hidden())shadowSize=0;
            float aim=e.getDataWatcher().getWatchableObjectFloat(23);
            yaw=action>0?aim:pose.facing(yaw,aim);
            double a=e.lastTickPosX+(e.posX-e.lastTickPosX)*dt,h=e.lastTickPosY+(e.posY-e.lastTickPosY)*dt,
                v=e.lastTickPosZ+(e.posZ-e.lastTickPosZ)*dt;
            e.performance.recall(pose,a,h,v,yaw,e.worldObj.getTotalWorldTime(),dt);
            if(pose.project(path,a,h,v)){x+=path.x-a;y+=path.y-h;z+=path.z-v;}
            if(Ribbons.visible(pose)){
                GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_CURRENT_BIT|GL11.GL_DEPTH_BUFFER_BIT);
                GL11.glPushMatrix();
                try{
                    GL11.glTranslated(x,y,z);
                    GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);
                    GL11.glDisable(GL11.GL_CULL_FACE);GL11.glDisable(GL11.GL_ALPHA_TEST);
                    GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
                    GL11.glDepthMask(false);
                    net.minecraft.client.renderer.Tessellator t=net.minecraft.client.renderer.Tessellator.instance;
                    t.startDrawingQuads();
                    Ribbons.draw(mesh,pose,yaw,a,h,v,(i,j,k,color)->{
                        t.setColorRGBA_I(color&0xffffff,color>>>24);t.addVertex(i,j,k);
                    });
                    t.draw();
                }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
            }
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_TEXTURE_BIT);
            GL11.glPushMatrix();
            try{
                GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_NORMALIZE);
                if(e.hurtTime==0&&(pose.mode&Battle.PETRIFIED)!=0)GL11.glColor4f(.58f,.68f,.81f,1);
                else GL11.glColor4f(1,e.hurtTime>0?.55f:1,e.hurtTime>0?.55f:1,1);
                bindEntityTexture(entity);
                for(int i=0;i<pose.reflections();i++){
                    Mesh.Pose echo=pose.reflection(i);
                    if(echo==null)continue;
                    Cue c=pose.cue;
                    GL11.glPushMatrix();GL11.glColor4f(.58f,.81f,1,1);
                    GL11.glTranslated(x+c.wx(c.u[i],c.v[i])-a,y+c.floor-h,z+c.wz(c.u[i],c.v[i])-v);
                    GL11.glRotatef(180-yaw,0,1,0);
                    GL11.glScalef(mesh.scale,-mesh.scale,mesh.scale);
                    GL11.glTranslatef(0,-24,0);
                    for(Mesh.Bone root:mesh.roots)draw(root,echo,mesh);
                    GL11.glPopMatrix();
                    GL11.glColor4f(1,e.hurtTime>0?.55f:1,e.hurtTime>0?.55f:1,1);
                }
                GL11.glTranslated(x,y,z);GL11.glRotatef(180-yaw,0,1,0);
                if(pose.flight>0&&mesh.projectile!=null){
                    GL11.glPushMatrix();
                    GL11.glTranslatef(-pose.flightX,pose.flightY,-pose.flight);
                    GL11.glScalef(-mesh.scale,-mesh.scale,mesh.scale);
                    GL11.glRotatef(pose.spin,1,0,0);
                    if(e.kind.id.equals("thor"))GL11.glTranslatef(0,-8.34f,0);
                    surface(mesh.projectile);
                    GL11.glPopMatrix();
                }
                GL11.glScalef(-mesh.scale,-mesh.scale,mesh.scale);
                GL11.glTranslatef(0,-24,0);
                for(Mesh.Bone root:mesh.roots)draw(root,pose,mesh);
            }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
        }
        void draw(Mesh.Bone b,Mesh.Pose pose,Mesh mesh){
            if(!b.visible(pose))return;
            GL11.glPushMatrix();
            GL11.glTranslatef(b.lateral(pose),b.height(pose),b.depth(pose));
            float scale=b.size(pose);
            if(scale!=1)GL11.glScalef(scale,scale,scale);
            GL11.glRotatef(b.roll(pose),0,0,1);GL11.glRotatef(b.yaw(pose),0,1,0);GL11.glRotatef(b.pitch(pose),1,0,0);
            if(b==mesh.projectile?pose.flight==0:!pose.hidden())surface(b);
            for(Mesh.Bone child:b.children)draw(child,pose,mesh);
            GL11.glPopMatrix();
        }
        void surface(Mesh.Bone b){
            if(b.vertices.length!=0){
                Integer list=lists.get(b);
                if(list==null){
                    list=GL11.glGenLists(1);
                    GL11.glNewList(list,GL11.GL_COMPILE);
                    EchoClient.surface(b);
                    GL11.glEndList();lists.put(b,list);
                }
                GL11.glCallList(list);
            }

        }
    }
    static void surface(Mesh.Bone b){
        float[] v=b.vertices,n=b.normals;
        GL11.glBegin(GL11.GL_QUADS);
        for(int i=0;i<v.length;i+=5){
            int j=i/20*3;
            GL11.glNormal3f(n[j],n[j+1],n[j+2]);
            GL11.glTexCoord2f(v[i+3],v[i+4]);GL11.glVertex3f(v[i],v[i+1],v[i+2]);
        }
        GL11.glEnd();
    }
}
