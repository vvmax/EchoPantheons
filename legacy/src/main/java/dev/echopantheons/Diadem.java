package dev.echopantheons;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

public final class Diadem {
    private static final ResourceLocation ATLAS=new ResourceLocation(Roster.DOMAIN,"textures/entity/worn/heavens.png");
    private int list;
    static void setup(){MinecraftForge.EVENT_BUS.register(new Diadem());}
    @SubscribeEvent public void onPlayer(RenderPlayerEvent.Specials.Post event){
        EntityPlayer player=event.entityPlayer;
        if(!Honors.shows(player.getEntityId())||player.isInvisible())return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_TEXTURE_BIT|GL11.GL_CURRENT_BIT);
        try{
            Minecraft.getMinecraft().getTextureManager().bindTexture(ATLAS);
            GL11.glColor4f(1,1,1,1);
            event.renderer.modelBipedMain.bipedHead.postRender(1/16f);
            GL11.glScalef(1/16f,1/16f,1/16f);
            String key=ForgeContent.key(player.getEquipmentInSlot(4));
            GL11.glTranslatef(0,-Honors.lift(key,player.ticksExisted+event.partialRenderTick),0);
            if(list==0){
                Mesh.Bone head=Mesh.diadem().roots.get(0).children.get(0);
                list=GL11.glGenLists(1);
                GL11.glNewList(list,GL11.GL_COMPILE);
                EchoClient.surface(head);
                GL11.glEndList();
            }
            GL11.glCallList(list);
        }finally{
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
