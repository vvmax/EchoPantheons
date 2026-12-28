package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

final class FabricStudy extends ServerStudy {
    private final ServerLevel base;
    FabricStudy(ServerLevel level){
        super("Fabric",new FabricWorld(level));
        base=level;
        if(!"echo-smoke".equals(level.getServer().getWorldData().getLevelName()))
            throw new AssertionError("Study requires a disposable echo-smoke level");
        level.getGameRules().set(GameRules.SPAWN_MOBS,false,level.getServer());
        level.getGameRules().set(GameRules.ADVANCE_WEATHER,false,level.getServer());
        level.getGameRules().set(GameRules.ADVANCE_TIME,false,level.getServer());
        var sun=base.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
                .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        base.clockManager().setTotalTicks(sun,6000);
        setup();
    }
    @Override void load(Point center){
        var at=ChunkPos.containing(FabricWorld.pos(center));
        var ring=base.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED,at,FabricWorld.ticketRadius(2));
        long limit=System.nanoTime()+30_000_000_000L;
        base.getServer().managedBlock(()->{
            base.getEntityManager().processPendingLoads();
            return ring.isDone()&&ready(center)||System.nanoTime()>limit;
        });
        if(!ring.isDone()||ring.isCompletedExceptionally()||!ready(center))
            throw new AssertionError("Unticked study arena "+center);
    }
    private boolean ready(Point center){
        for(int x=-32;x<=32;x+=16)for(int z=-32;z<=32;z+=16)
            if(!root.actorsReady(center.x+x,center.z+z))return false;
        return true;
    }
    @Override Hero create(int i){
        var target=new FakePlayer(base,new GameProfile(new UUID(716243,i+1),"EchoStudy"+i)){
            @Override public boolean isInvulnerableTo(ServerLevel w,net.minecraft.world.damagesource.DamageSource source){
                return false;
            }
        };
        base.players().add(target);
        return new FabricWorld.Visitor(target);
    }
    @Override void position(Hero p,double x,double y,double z){
        var target=((FabricWorld.Visitor)p).player;
        target.damageCooldownTime=Math.max(0,target.damageCooldownTime-1);
        target.snapTo(x,y,z,180,0);
        target.setDeltaMovement(Vec3.ZERO);
        target.setOnGround(true);
    }
    @Override EchoMob find(String uid){return (EchoMob)base.getEntityInAnyDimension(UUID.fromString(uid));}
    @Override int age(EchoMob actor){return actor.tickCount;}
    @Override int count(){return base.getServer().getTickCount();}
    @Override int children(){
        int n=0;
        for(var obj:base.getAllEntities())if(obj instanceof EchoMob child&&child.life.helper())n++;
        return n;
    }
    @Override void stop(){base.getServer().halt(false);}
}
