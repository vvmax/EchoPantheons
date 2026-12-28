package dev.echopantheons;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;

public final class Legacy extends FrameProbe {
    WorldClient level;
    static void attach(){FMLCommonHandler.instance().bus().register(new Legacy());}
    @SubscribeEvent public void onRender(TickEvent.RenderTickEvent e){
        if(e.phase==TickEvent.Phase.START&&level!=null)frame();
    }
    @SubscribeEvent public void onTick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.theWorld==null||mc.thePlayer==null||mc.currentScreen!=null)return;
        level=mc.theWorld;
        try{run((int)level.getTotalWorldTime(),Math.floor(mc.thePlayer.posX)+.5,80,Math.floor(mc.thePlayer.posZ)+.5);}
        catch(Exception ex){throw new AssertionError(ex);}
    }
    void align(double x,double y,double z,float pitch){
        net.minecraft.client.entity.EntityClientPlayerMP p=Minecraft.getMinecraft().thePlayer;
        p.prevRotationYaw=p.rotationYaw=0;
        p.prevRotationPitch=p.rotationPitch=pitch;
        System.out.println("EP_PROBE xyz "+p.posX+" "+p.posY+" "+p.posZ+" pitch "+pitch);
    }
    void remove(int id){level.removeEntityFromWorld(id);}
    boolean exists(int id,EchoMob m){return level.getEntityByID(id)==m;}
    EchoMob add(int id,Roster.Kind k,double x,double y,double z,float yaw){
        EchoMob m=new EchoMob(level,k);
        m.getDataWatcher().updateObject(20,k.id);
        m.setLocationAndAngles(x,y,z,yaw,0);
        level.addEntityToWorld(id,m);
        m.setHealth((float)(m.getMaxHealth()*.43));
        return m;
    }
    void place(EchoMob m,double x,double y,double z,float yaw){
        m.setLocationAndAngles(x,y,z,yaw,0);
        m.motionX=m.motionY=m.motionZ=0;
        m.rotationYawHead=m.prevRotationYawHead=m.renderYawOffset=m.prevRenderYawOffset=m.prevRotationYaw=yaw;
        m.limbSwingAmount=m.prevLimbSwingAmount=0;
    }
    void signal(EchoMob m,boolean shade,int action,int start,float aim,String raw){
        m.getDataWatcher().updateObject(21,action);
        m.getDataWatcher().updateObject(22,start);
        m.getDataWatcher().updateObject(23,aim);
        // CURRENT
        m.getDataWatcher().updateObject(25,raw);
        m.getDataWatcher().updateObject(27,shade?1:0);
        m.getDataWatcher().updateObject(29,BattleReport.pack(m.kind.hp,2,1,0,false,false));
        // END_CURRENT
    }
    String cue(Roster.Kind k,int action,double x,double y,double z,double distance,int i){
        // CURRENT
        return new Cue(k,action,2,i,x,y,z,0,-1,distance).encode();
        // END_CURRENT
        // ALPHA return "";
    }
}
