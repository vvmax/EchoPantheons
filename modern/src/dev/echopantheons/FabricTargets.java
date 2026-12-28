package dev.echopantheons;

import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.*;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.AABB;

final class FabricTargets extends Target {
    private static final Map<Entity,Long> IMMUNE=new WeakHashMap<>();
    private final ServerPlayer p;
    private final Entity target;
    private FabricTargets(ServerPlayer owner,Entity t){
        super(t.getUUID(),t.getX(),t.getY(),t.getZ(),t.getBbHeight(),t.getBbWidth(),t instanceof EchoMob e&&e.kind.elite,t instanceof Projectile);
        p=owner;target=t;
    }
    static boolean hostile(ServerPlayer p,Entity mob){
        if(p==mob||!mob.isAlive()||p.isAlliedTo(mob)||mob.isSpectator())return false;
        if(mob instanceof EchoMob spirit)return spirit.enemy(p);
        if(mob instanceof Player other)return FabricWorld.settings.pvp&&!other.isCreative()&&p.canHarmPlayer(other);
        return mob instanceof Enemy&&!(mob instanceof TamableAnimal pet&&pet.isTame());
    }
    static FabricTargets melee(ServerPlayer p,Entity t){
        return hostile(p,t)?new FabricTargets(p,t):null;
    }
    private static boolean shot(ServerPlayer p,Entity e){
        if(!(e instanceof Arrow||e instanceof Snowball||e instanceof AbstractHurtingProjectile)||
                e.getDeltaMovement().lengthSqr()<.001)return false;
        Entity owner=((Projectile)e).getOwner();
        return owner==null||hostile(p,owner);
    }
    static List<Target> around(ServerPlayer p,double x,double y,double z,double r,boolean shots){
        var box=new AABB(x-r,y-r,z-r,x+r,y+r,z+r);
        List<Target> result=new ArrayList<>();
        for(Entity e:p.level().getEntities(p,box,t->hostile(p,t)||shots&&shot(p,t)))result.add(new FabricTargets(p,e));
        return result;
    }
    @Override boolean hurt(float amount,boolean magic){
        if(!(target instanceof LivingEntity living)||!hostile(p,living))return false;
        return living.hurtServer(p.level(),FabricCombat.skill(p,magic),amount);
    }
    @Override void push(double x,double y,double z){
        target.push(x,y,z);target.syncVelocity=true;
    }
    @Override void bind(int ticks,double percent){
        if(!(target instanceof LivingEntity living)||!hostile(p,living))return;
        if(elite&&percent<.2){
            long now=p.level().getGameTime();
            if(IMMUNE.getOrDefault(living,0L)>now)return;
            IMMUNE.put(living,now+160);
        }
        if(living instanceof ServerPlayer player){
            var v=new FabricWorld.Visitor(player);
            if(percent>=1)v.state().root(v,ticks);else v.state().frost(v,ticks);
        }else{
            if(percent>=1&&living instanceof EchoMob e)e.still=ticks;
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,ticks,percent>=1?6:0,false,true));
        }
    }
    @Override void cut(){if(shot(p,target))target.discard();}
    static void misdirect(FabricWorld.Visitor v){
        var p=v.player;var c=v.state();
        for(Mob mob:p.level().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(22),
                m->m.getTarget()==p&&!(m instanceof net.minecraft.world.entity.boss.wither.WitherBoss)
                    &&!(m instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon)
                    &&!(m instanceof net.minecraft.world.entity.monster.warden.Warden)
                    &&!(m instanceof net.minecraft.world.entity.monster.ElderGuardian)
                    &&m instanceof Enemy&&hostile(p,m))){
            mob.setTarget(null);
            if(c.lure>v.now())mob.getNavigation().moveTo(c.decoyX,c.decoyY,c.decoyZ,1);
            else mob.getNavigation().stop();
        }
    }
}
