package dev.echopantheons;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

final class HeldRelic implements IItemRenderer {
    private final Mesh.Bone model;
    private final String key;
    static float partial;
    private final ResourceLocation texture;
    private final boolean shield,longArm;
    HeldRelic(String id){
        key=id;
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
        Minecraft mc=Minecraft.getMinecraft();
        Grip g=Grip.REST;
        if(data.length>1&&data[1] instanceof net.minecraft.entity.player.EntityPlayer){
            net.minecraft.entity.player.EntityPlayer p=(net.minecraft.entity.player.EntityPlayer)data[1];
            g=Grip.pose(key,p.getEntityId(),p.worldObj.getTotalWorldTime()+(double)partial,p==mc.thePlayer);
            if(g==Grip.HIDDEN)return;
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try{
            boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glColor4f(1,1,1,1);
            mc.getTextureManager().bindTexture(texture);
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
                    GL11.glTranslatef(longArm?-.1f:-.081f,(longArm?-.25f:-.106f)+Grip.raise(key),longArm?-.188f:-.31f);
                    GL11.glRotatef(longArm?2:-19,1,0,0);
                    GL11.glRotatef(longArm?-61:-72,0,1,0);
                    GL11.glRotatef(longArm?-14:-18,0,0,1);
                }
                scale=(shield?(guard?.65f:.61f):longArm?.64f:.67f)/16;
            }else{
                GL11.glRotatef(100,1,0,0);
                GL11.glTranslatef(guard?.29f:shield?0:-.04f,.106f,guard?-.44f:shield?-.23f:-.176f);
                boolean horn=key.equals("ritual_horn");
                if(data.length>1&&data[1] instanceof net.minecraft.entity.player.EntityPlayer){
                    ArmMotion arm=ArmPose.read((net.minecraft.entity.player.EntityPlayer)data[1]);
                    if(arm!=null)GL11.glRotatef(arm.counter,1,0,0);
                }
                GL11.glRotatef(shield?15:horn?-19:longArm?-31:-36,1,0,0);
                GL11.glRotatef(shield?(guard?174:138):horn?-58:147,0,1,0);
                GL11.glRotatef(shield?4:horn?-28:longArm?-21:-32,0,0,1);
                scale=(shield?1.55f:1.6f)/16;
            }
            if(first&&g!=Grip.REST){
                GL11.glTranslatef(16*scale*g.x,16*scale*g.y,16*scale*g.z);
                GL11.glRotatef(g.pitch,1,0,0);
                GL11.glRotatef(g.yaw,0,1,0);
                GL11.glRotatef(g.roll,0,0,1);
            }
            GL11.glScalef(scale,-scale,-scale);
            int base=guard?7:(int)(8*g.power),bright=guard?15:10+Math.round(5*g.power);
            draw(model,g,base,bright);
        }finally{
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    static void draw(Mesh.Bone model,Grip g,int base,int bright){
        try(Surface.Pass pass=new Surface.Pass()){
            pass.draw(model,base,bright);
            for(int i=0;i<model.children.size();i++){
                Mesh.Bone b=model.children.get(i);
                GL11.glPushMatrix();
                try{
                    GL11.glTranslatef(b.x,g.height(b),b.z);
                    GL11.glRotatef(g.roll(b),0,0,1);
                    GL11.glRotatef(g.yaw(b),0,1,0);
                    pass.draw(b,base,bright);
                }finally{GL11.glPopMatrix();}
            }
        }
    }
}
