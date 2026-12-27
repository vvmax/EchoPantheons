package dev.echopantheons;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

final class HeldRelic implements IItemRenderer {
    private final Mesh.Bone model;
    private final ResourceLocation texture;
    private int list;
    HeldRelic(String id){
        model=Mesh.held(id).roots.get(0);
        texture=new ResourceLocation(Roster.DOMAIN,"textures/entity/held/"+id+".png");
    }
    @Override public boolean handleRenderType(ItemStack stack,ItemRenderType type){
        return type==ItemRenderType.EQUIPPED_FIRST_PERSON||type==ItemRenderType.EQUIPPED;
    }
    @Override public boolean shouldUseRenderHelper(ItemRenderType type,ItemStack stack,ItemRendererHelper helper){
        return helper==ItemRendererHelper.EQUIPPED_BLOCK;
    }
    @Override public void renderItem(ItemRenderType type,ItemStack stack,Object... data){
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try{
            boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glColor4f(1,1,1,1);
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            GL11.glTranslatef(.5f,first?.28f:.5f,.5f);
            GL11.glRotatef(first?-68:30,0,1,0);
            GL11.glRotatef(first?6:-45,0,0,1);
            float scale=(first?.9f:1.28f)/16;
            GL11.glScalef(scale,-scale,-scale);
            if(list==0){
                list=GL11.glGenLists(1);
                GL11.glNewList(list,GL11.GL_COMPILE);
                EchoClient.surface(model);
                GL11.glEndList();
            }
            GL11.glCallList(list);
        }finally{
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
