package dev.echopantheons;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class Modern extends FrameProbe {
    ClientLevel level;
    static void attach(){
        var probe=new Modern();
        ClientTickEvents.END_CLIENT_TICK.register(probe::onTick);
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->probe.frame());
    }
    void onTick(Minecraft mc){
        if(mc.level==null||mc.player==null||mc.gui.screen()!=null)return;
        level=mc.level;
        try{run((int)level.getGameTime(),Math.floor(mc.player.getX())+.5,-60,Math.floor(mc.player.getZ())+.5);}
        catch(Exception ex){throw new AssertionError(ex);}
    }
    void align(double x,double y,double z,float pitch){
        var p=Minecraft.getInstance().player;
        p.setYRot(0); p.setXRot(pitch); p.yRotO=0; p.xRotO=pitch;
        System.out.println("EP_PROBE xyz "+p.getX()+" "+p.getY()+" "+p.getZ()+" pitch "+pitch);
    }
    void remove(int id){level.removeEntity(id,Entity.RemovalReason.DISCARDED);}
    boolean exists(int id,EchoMob m){return level.getEntity(id)==m;}
    EchoMob add(int id,Roster.Kind k,double x,double y,double z,float heading){
        var m=new EchoMob(EchoFabric.TYPES.get(k.id),level,k);
        m.setId(id);
        m.snapTo(x,y,z,heading,0);
        level.addEntity(m);
        m.setHealth(m.getMaxHealth()*.43f);
        return m;
    }
    void place(EchoMob m,double x,double y,double z,float yaw){
        m.snapTo(x,y,z,yaw,0);
        m.setDeltaMovement(Vec3.ZERO);
        m.setYHeadRot(yaw);
        m.setYBodyRot(yaw);
        m.yHeadRotO=m.yBodyRotO=m.yRotO=yaw;
        m.setOldPosAndRot();
    }
    void signal(EchoMob m,boolean shade,int action,int start,float aim,String raw){
        var data=m.getEntityData();
        data.set(EchoMob.ACTION,action);
        data.set(EchoMob.START,start);
        data.set(EchoMob.AIM,aim);
        // CURRENT
        data.set(EchoMob.PATTERN,raw);
        data.set(EchoMob.MODE,shade?1:0);
        data.set(EchoMob.REPORT,BattleReport.pack(m.kind.hp,2,1,0,false,false));
        // END_CURRENT
    }
    String cue(Roster.Kind k,int action,double x,double y,double z,double distance,int i){
        // CURRENT
        return new Cue(k,action,2,i,x,y,z,0,-1,distance).encode();
        // END_CURRENT
        // ALPHA return "";
    }
}
