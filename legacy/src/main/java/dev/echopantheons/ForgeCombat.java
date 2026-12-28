package dev.echopantheons;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.*;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.util.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.*;

public final class ForgeCombat {
    public static final class Tip implements IMessage,IMessageHandler<Tip,IMessage> {
        String text;
        public Tip(){}
        Tip(String text){this.text=text;}
        public void toBytes(ByteBuf b){ByteBufUtils.writeUTF8String(b,text);}
        public void fromBytes(ByteBuf b){
            if(b.readableBytes()>1024)throw new IllegalArgumentException("Invalid caption");
            text=ByteBufUtils.readUTF8String(b);
        }
        public IMessage onMessage(Tip msg,MessageContext ctx){EchoForge.proxy.tip(msg.text);return null;}
    }
    static void register(){
        BookPackets.NET.registerMessage(Tip.class,Tip.class,2,Side.CLIENT);
        ForgeCombat receiver=new ForgeCombat();
        MinecraftForge.EVENT_BUS.register(receiver);
        FMLCommonHandler.instance().bus().register(receiver);
    }
    static void tip(EntityPlayerMP p,String text){if(BookPackets.connected(p))BookPackets.NET.sendTo(new Tip(text),p);}
    @SubscribeEvent public void frame(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof EntityPlayerMP)||!e.player.isEntityAlive())return;
        ForgeWorld.Visitor self=new ForgeWorld.Visitor((EntityPlayerMP)e.player);
        self.state().input(self,e.player.isSwingInProgress);
        self.state().tick(self);
        if(self.concealed()&&self.now()%5==0)ForgeTargets.misdirect(self);
    }
    static boolean hurt(ForgeWorld.Visitor target,EchoMob from,float amount,boolean magic){
        if(from==null)return target.player.attackEntityFrom(DamageSource.magic,amount);
        DamageSource source=new EntityDamageSource("mob",from){
            @Override public boolean isDifficultyScaled(){return false;}
        };
        if(magic)source.setDamageBypassesArmor().setMagicDamage();
        double x=target.vx(),y=target.vy(),z=target.vz();
        boolean hit=target.player.attackEntityFrom(source,amount);
        if(hit)target.motion(x,y,z,false);
        return hit;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void fate(LivingDeathEvent e){
        if(e.entityLiving instanceof EntityPlayerMP&&Protection.save(
                new ForgeWorld.Visitor((EntityPlayerMP)e.entityLiving),
                e.source.canHarmInCreative()||e.source==DamageSource.outOfWorld||e.source==DamageSource.generic))
            e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void projectile(net.minecraftforge.event.entity.EntityJoinWorldEvent e){
        if(e.world.isRemote||e.entity.ticksExisted>0)return;
        if(e.entity instanceof net.minecraft.entity.projectile.EntityArrow){
            Entity archer=((net.minecraft.entity.projectile.EntityArrow)e.entity).shootingEntity;
            if(archer instanceof EntityPlayerMP)Encounter.breach(new ForgeWorld.Visitor((EntityPlayerMP)archer),1);
        }else if(e.entity instanceof net.minecraft.entity.projectile.EntityPotion){
            net.minecraft.entity.projectile.EntityPotion potion=(net.minecraft.entity.projectile.EntityPotion)e.entity;
            if(!(potion.getThrower() instanceof EntityPlayerMP))return;
            net.minecraft.nbt.NBTTagCompound n=new net.minecraft.nbt.NBTTagCompound();
            potion.writeEntityToNBT(n);
            net.minecraft.item.ItemStack stack=net.minecraft.item.ItemStack.loadItemStackFromNBT(n.getCompoundTag("Potion"));
            java.util.List effects=stack==null?null:net.minecraft.init.Items.potionitem.getEffects(stack);
            if(effects!=null)for(Object effect:effects){
                // isBadEffect is absent on 1.7.10 dedicated servers.
                int id=((net.minecraft.potion.PotionEffect)effect).getPotionID();
                switch(id){
                    case 2:case 4:case 7:case 9:case 15:case 17:case 18:case 19:case 20:
                        Encounter.breach(new ForgeWorld.Visitor((EntityPlayerMP)potion.getThrower()),2);return;
                    default:break;
                }
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void assist(net.minecraftforge.event.entity.player.EntityInteractEvent e){
        EntityPlayer player=e.entityPlayer;
        if(!player.isSneaking()||!(e.target instanceof EntityPlayer)||
           !Aid.ITEM.equals(ForgeContent.key(player.getHeldItem())))return;
        if(player instanceof EntityPlayerMP&&e.target instanceof EntityPlayerMP)
            Aid.apply(new ForgeWorld.Visitor((EntityPlayerMP)player),new ForgeWorld.Visitor((EntityPlayerMP)e.target));
        e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void incoming(LivingHurtEvent e){
        if(e.ammount<=0||e.source.canHarmInCreative())return;
        if(e.source.getEntity() instanceof EntityPlayerMP&&e.source.getEntity()==e.source.getSourceOfDamage()
                &&e.source.getDamageType().equals("player")){
            EntityPlayerMP attacker=(EntityPlayerMP)e.source.getEntity();
            ForgeWorld.Visitor hero=new ForgeWorld.Visitor(attacker);
            hero.attack();
            float modified=Powers.melee(hero,ForgeTargets.melee(attacker,e.entityLiving),e.ammount);
            e.ammount=e.entityLiving instanceof EchoMob?((EchoMob)e.entityLiving).life.melee(e.ammount,modified):modified;
        }
        if(!(e.entityLiving instanceof EntityPlayerMP))return;
        EntityPlayerMP p=(EntityPlayerMP)e.entityLiving;
        ForgeWorld.Visitor self=new ForgeWorld.Visitor(p);
        Entity direct=e.source.getSourceOfDamage(),owner=e.source.getEntity();
        Protection.Attack hit=direct==null?new Protection.Attack():new Protection.Attack(direct.posX,direct.posZ);
        hit.magic=e.source.isMagicDamage()||e.source.isUnblockable();
        hit.missile=e.source.isProjectile();
        hit.fall=e.source==DamageSource.fall;
        if(hit.missile&&direct!=null&&direct!=owner&&!(direct instanceof EntityLivingBase)){
            hit.trajectory(direct.motionX,direct.motionZ);
            hit.discard=direct::setDead;
        }
        if(owner instanceof EchoMob)hit.from((EchoMob)owner,((EchoMob)owner).battle);
        if(hit.missile)hit.counter=amt->{
            if(owner instanceof EntityLivingBase&&ForgeTargets.hostile(p,owner))
                owner.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p,p),amt);
        };
        e.ammount=Protection.reduce(self,hit,e.ammount);
    }
}
