package dev.echopantheons;

import java.util.*;
import net.minecraft.client.model.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import org.lwjgl.opengl.GL11;

/** Reuse the biped's joints so the armor follows actions, sitting and crouching. */
final class Vestments extends ModelBiped {
    private static final Map<String,Vestments> CACHE=new HashMap<>();
    private final Mesh mesh;
    private final int[] lists;

    private Vestments(String id){
        mesh=Mesh.worn(id);
        lists=new int[mesh.roots.get(0).children.size()];
    }
    static ModelBiped model(String id,EntityLivingBase wearer){
        Vestments model=CACHE.get(id);
        if(model==null){model=new Vestments(id);CACHE.put(id,model);}
        ItemStack held=wearer.getHeldItem();
        model.isSneak=wearer.isSneaking();
        model.aimedBow=false;
        model.heldItemRight=held==null?0:1;
        if(held!=null&&wearer instanceof EntityPlayer&&((EntityPlayer)wearer).getItemInUseCount()>0){
            if(held.getItemUseAction()==EnumAction.block)model.heldItemRight=3;
            model.aimedBow=held.getItemUseAction()==EnumAction.bow;
        }
        return model;
    }
    private ModelRenderer joint(String name){
        switch(name){
            case "head":return bipedHead;
            case "body":return bipedBody;
            case "right_arm":return bipedRightArm;
            case "left_arm":return bipedLeftArm;
            case "right_leg":return bipedRightLeg;
            case "left_leg":return bipedLeftLeg;
            default:throw new IllegalStateException(name);
        }
    }
    @Override public void render(Entity entity,float step,float amount,float age,float yaw,float pitch,float unit){
        setRotationAngles(step,amount,age,yaw,pitch,unit,entity);
        int i=0;
        for(Mesh.Bone part:mesh.roots.get(0).children){
            GL11.glPushMatrix();
            if(isChild){
                boolean head=part.name.equals("head");
                float scale=head?.75f:.5f;
                GL11.glScalef(scale,scale,scale);
                GL11.glTranslatef(0,(head?16:24)*unit,0);
            }
            joint(part.name).postRender(unit);
            GL11.glScalef(unit,unit,unit);
            if(lists[i]==0){
                lists[i]=GL11.glGenLists(1);
                GL11.glNewList(lists[i],GL11.GL_COMPILE);
                EchoClient.surface(part);
                GL11.glEndList();
            }
            GL11.glCallList(lists[i++]);
            GL11.glPopMatrix();
        }
    }
}
