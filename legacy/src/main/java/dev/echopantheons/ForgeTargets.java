package dev.echopantheons;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.projectile.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;

final class ForgeTargets extends Target {
    private static final Map<Entity,Long> IMMUNE=new WeakHashMap<>();
    private final EntityPlayerMP p;
    private final Entity target;
    private ForgeTargets(EntityPlayerMP owner,Entity t){
        super(t.getUniqueID(),t.posX,t.posY,t.posZ,t.height,t.width,t instanceof EchoMob&&((EchoMob)t).kind.elite,
            !(t instanceof EntityLivingBase));
        p=owner;target=t;
    }
    static boolean hostile(EntityPlayerMP p,Entity mob){
        if(p==mob||!(mob instanceof EntityLivingBase)||!mob.isEntityAlive()||p.isOnSameTeam((EntityLivingBase)mob))return false;
        if(mob instanceof EchoMob)return ((EchoMob)mob).enemy(p);
        if(mob instanceof EntityPlayer){
            EntityPlayer other=(EntityPlayer)mob;
            return ForgeWorld.settings.pvp&&!other.capabilities.isCreativeMode&&p.canAttackPlayer(other);
        }
        return mob instanceof IMob&&(!(mob instanceof EntityTameable)||!((EntityTameable)mob).isTamed());
    }
    static ForgeTargets melee(EntityPlayerMP p,Entity t){
        return hostile(p,t)?new ForgeTargets(p,t):null;
    }
    private static boolean shot(EntityPlayerMP p,Entity t){
        if(t.motionX*t.motionX+t.motionY*t.motionY+t.motionZ*t.motionZ<.001)return false;
        Entity owner;
        if(t instanceof EntityArrow)owner=((EntityArrow)t).shootingEntity;
        else if(t instanceof EntitySnowball)owner=((EntitySnowball)t).getThrower();
        else if(t instanceof EntityFireball)owner=((EntityFireball)t).shootingEntity;
        else return false;
        return owner==null||hostile(p,owner);
    }
    static List<Target> around(EntityPlayerMP p,double x,double y,double z,double r,boolean shots){
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(x-r,y-r,z-r,x+r,y+r,z+r);
        List<Target> result=new ArrayList<>();
        for(Object obj:p.worldObj.getEntitiesWithinAABBExcludingEntity(p,box)){
            Entity e=(Entity)obj;
            if(hostile(p,e)||shots&&shot(p,e))result.add(new ForgeTargets(p,e));
        }
        return result;
    }
    @Override boolean hurt(float amount,boolean magic){
        if(!hostile(p,target))return false;
        DamageSource source=new EntityDamageSource("echopantheons",p);
        if(magic)source.setDamageBypassesArmor().setMagicDamage();
        return target.attackEntityFrom(source,amount);
    }
    @Override void push(double x,double y,double z){
        target.addVelocity(x,y,z);target.velocityChanged=true;
    }
    @Override void bind(int ticks,double percent){
        if(!hostile(p,target))return;
        if(elite&&percent<.2){
            long now=p.worldObj.getTotalWorldTime();
            if(IMMUNE.getOrDefault(target,0L)>now)return;
            IMMUNE.put(target,now+160);
        }
        if(target instanceof EntityPlayerMP){
            ForgeWorld.Visitor v=new ForgeWorld.Visitor((EntityPlayerMP)target);
            if(percent>=1)v.state().root(v,ticks);else v.state().frost(v,ticks);
        }else{
            if(percent>=1&&target instanceof EchoMob)((EchoMob)target).still=ticks;
            ((EntityLivingBase)target).addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,ticks,percent>=1?6:0));
        }
    }
    @Override void cut(){if(shot(p,target))target.setDead();}
    static void misdirect(ForgeWorld.Visitor v){
        EntityPlayerMP p=v.player;Condition c=v.state();
        for(Object obj:p.worldObj.getEntitiesWithinAABB(EntityLiving.class,p.boundingBox.expand(22,22,22))){
            EntityLiving mob=(EntityLiving)obj;
            if(!(mob instanceof IMob)||mob instanceof net.minecraft.entity.boss.IBossDisplayData||!hostile(p,mob)||
                    mob.getAttackTarget()!=p&&(!(mob instanceof EntityCreature)||
                    ((EntityCreature)mob).getEntityToAttack()!=p))continue;
            mob.setAttackTarget(null);
            if(mob instanceof EntityCreature)((EntityCreature)mob).setTarget(null);
            if(c.lure>v.now())mob.getNavigator().tryMoveToXYZ(c.decoyX,c.decoyY,c.decoyZ,1);
            else mob.getNavigator().clearPathEntity();
        }
    }
}
