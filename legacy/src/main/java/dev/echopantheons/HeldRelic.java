package dev.echopantheons;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

final class HeldRelic implements IItemRenderer {
    private final Mesh.Bone model;
    static float partial;
    private final ResourceLocation texture;
    private final boolean shield,longArm;
    HeldRelic(String id){
        String shape=Content.HELD.get(id);
        shield=shape.equals("shield");
        longArm=shape.equals("staff")||shape.equals("polearm")||shape.equals("sword");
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
        if(data.length>1&&data[1] instanceof net.minecraft.entity.Entity&&
            Trails.thrown(ForgeContent.key(stack),((net.minecraft.entity.Entity)data[1]).getEntityId()))return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try{
            boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glColor4f(1,1,1,1);
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            boolean guard=shield&&data.length>1&&data[1] instanceof net.minecraft.entity.player.EntityPlayer&&
                ((net.minecraft.entity.player.EntityPlayer)data[1]).isUsingItem();
            GL11.glTranslatef(.5f,.5f,.5f);
            GL11.glRotatef(-45,0,1,0);
            float scale;
            if(first){
                GL11.glScalef(2.5f,2.5f,2.5f);
                if(shield){
                    GL11.glTranslatef(guard?-.15f:-.116f,guard?.158f:-.09f,guard?-.14f:-.279f);
                    GL11.glRotatef(guard?-8:-22,1,0,0);
                    GL11.glRotatef(guard?-162:-144,0,1,0);
                    GL11.glRotatef(guard?-4:-8,0,0,1);
                }else{
                    GL11.glTranslatef(longArm?-.1f:-.081f,longArm?-.25f:-.106f,longArm?-.188f:-.31f);
                    GL11.glRotatef(longArm?-30:-19,1,0,0);
                    GL11.glRotatef(longArm?-61:-72,0,1,0);
                    GL11.glRotatef(longArm?-14:-18,0,0,1);
                }
                scale=(shield?(guard?.65f:.61f):longArm?.64f:.67f)/16;
            }else{
                GL11.glRotatef(100,1,0,0);
                GL11.glTranslatef(guard?.29f:0,.14f,guard?-.44f:-.23f);
                GL11.glRotatef(shield?15:-27,1,0,0);
                GL11.glRotatef(shield?(guard?174:138):156,0,1,0);
                GL11.glRotatef(shield?4:-9,0,0,1);
                scale=(shield?1.55f:1.6f)/16;
            }
            GL11.glScalef(scale,-scale,-scale);
            double charge=0;
            if(first&&data.length>1&&data[1] instanceof net.minecraft.entity.player.EntityPlayer){
                net.minecraft.entity.player.EntityPlayer player=(net.minecraft.entity.player.EntityPlayer)data[1];
                String key=ForgeContent.key(stack);
                charge=Trails.charged(key,player.getEntityId(),player.worldObj.getTotalWorldTime()+(double)partial);
                Grip g=Grip.draw(key,charge);
                if(g!=null){
                    GL11.glTranslatef(16*g.x,-16*g.y,-16*g.z);
                    GL11.glRotatef(g.pitch,1,0,0);
                    GL11.glRotatef(-g.roll,0,0,1);
                }
            }
            Surface.draw(model,guard?7:(int)(8*charge),guard?15:10+(int)Math.round(5*charge));
        }finally{
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
