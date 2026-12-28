package dev.echopantheons;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.event.RenderPlayerEvent;
import java.util.ArrayList;
import java.util.List;

/** The Forge 1.7 biped sets its angles inside render(). Its body is drawn
 * immediately before either arm. A non-drawing child applies the gesture
 * there, before the held-item and armour passes read the shoulder. */
public final class ArmPose {
    private final Joint main=new Joint(),chest=new Joint();
    static void setup(){MinecraftForge.EVENT_BUS.register(new ArmPose());}
    static ArmMotion read(EntityPlayer p){
        if(Trails.view().length==0)return null;
        ItemStack item=p.getHeldItem();
        if(item==null)return null;
        String key=ForgeContent.KEYS.get(item.getItem());
        return ArmMotion.read(key,p.getEntityId(),p.worldObj.getTotalWorldTime()+(double)HeldRelic.partial);
    }
    static void apply(ModelRenderer arm,ArmMotion m){
        if(m==null)return;
        arm.rotateAngleX+=m.lift;arm.rotateAngleY+=m.sweep;arm.rotateAngleZ+=m.out;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void start(RenderLivingEvent.Pre e){
        if(!(e.renderer instanceof RenderPlayer)||!(e.entity instanceof EntityPlayer))return;
        RenderPlayer r=(RenderPlayer)e.renderer;
        ArmMotion m=read((EntityPlayer)e.entity);
        main.attach(r.modelBipedMain,m);chest.attach(r.modelArmorChestplate,m);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void finish(RenderLivingEvent.Post e){
        if(!(e.renderer instanceof RenderPlayer))return;
        main.detach();chest.detach();
    }
    // RenderLivingEvent.Post is skipped when another mod cancels the
    // living pass. RenderPlayer still posts its own outer event.
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void cleanup(RenderPlayerEvent.Post e){main.detach();chest.detach();}
    private static final class Joint extends ModelRenderer {
        private ModelBiped model;
        private ArmMotion motion;
        private final List<Object> children=new ArrayList<>(2);
        private List<?> original;
        Joint(){super(new ModelBase(){});}
        @SuppressWarnings("unchecked")
        void attach(ModelBiped target,ArmMotion m){
            detach();
            if(m==null||target==null||target.getClass()!=ModelBiped.class)return;
            model=target;motion=m;
            original=model.bipedBody.childModels;
            if(original!=null)children.addAll(original);
            children.add(this);
            model.bipedBody.childModels=children;
        }
        void detach(){
            if(model==null)return;
            if(model.bipedBody.childModels==children)model.bipedBody.childModels=original;
            children.clear();original=null;
            model=null;motion=null;
        }
        @Override public void render(float scale){apply(model.bipedRightArm,motion);}
    }
}
