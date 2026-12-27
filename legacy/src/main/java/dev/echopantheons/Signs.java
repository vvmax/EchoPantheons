package dev.echopantheons;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

public final class Signs {
    static void setup(){MinecraftForge.EVENT_BUS.register(new Signs());}
    static void tick(Minecraft client){
        Traces.CLIENT.tick(client.theWorld,client.theWorld==null?0:client.theWorld.getTotalWorldTime(),
            id->client.theWorld.getEntityByID(id) instanceof EchoMob);
        if(client.theWorld==null||client.theWorld.provider.dimensionId!=0){Hints.reset();return;}
        if(Hints.blocks.isEmpty())return;
        ForgeContent.Field field=new ForgeContent.Field(client.theWorld);
        Hints.tick((p,c,floor)->{
            if(!client.theWorld.blockExists(p.x,p.y,p.z))return true;
            String id=field.block(p.x,p.y,p.z);
            return Hints.same(id,field.mode(p.x,p.y,p.z),c,floor,
                client.theWorld.isSideSolid(p.x,p.y,p.z,ForgeDirection.UP));
        });
    }
    @SubscribeEvent public void frame(RenderWorldLastEvent event){
        Minecraft mc=Minecraft.getMinecraft();
        Traces.Frame[] frames=Traces.CLIENT.view();
        if(mc.theWorld==null||mc.renderViewEntity==null||Hints.blocks.isEmpty()&&frames.length==0)return;
        Entity view=mc.renderViewEntity;
        double dt=event.partialTicks;
        double x=view.lastTickPosX+(view.posX-view.lastTickPosX)*dt;
        double y=view.lastTickPosY+(view.posY-view.lastTickPosY)*dt;
        double z=view.lastTickPosZ+(view.posZ-view.lastTickPosZ)*dt;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_CURRENT_BIT|GL11.GL_DEPTH_BUFFER_BIT);
        try{
            GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            Tessellator t=Tessellator.instance;
            t.startDrawingQuads();
            Glyphs.Sink out=(a,b,c,color)->{
                t.setColorRGBA_I(color&0xffffff,color>>>24);
                t.addVertex(a-x,b-y,c-z);
            };
            double age=mc.theWorld.getTotalWorldTime()+dt;
            if(!Hints.blocks.isEmpty())Glyphs.blueprint(out,Hints.blocks,x,y,z,age);
            Traces.draw(frames,out,x,y,z,age);
            t.draw();
        }finally{GL11.glPopAttrib();}
    }
}
