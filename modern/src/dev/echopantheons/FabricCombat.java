package dev.echopantheons;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

public final class FabricCombat {
    private static final ResourceKey<DamageType> IMPACT=ResourceKey.create(Registries.DAMAGE_TYPE,EchoFabric.id("impact"));
    private static final ResourceKey<DamageType> SORCERY=ResourceKey.create(Registries.DAMAGE_TYPE,EchoFabric.id("sorcery"));

    static void register(){
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity,level)->{
            if(entity.tickCount>0||!(entity instanceof Projectile shot)||!(shot.getOwner() instanceof ServerPlayer p))return;
            if(shot instanceof net.minecraft.world.entity.projectile.arrow.Arrow){
                Encounter.breach(new FabricWorld.Visitor(p),1);
            }else if(shot instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion potion){
                var contents=potion.getItem().get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                if(contents!=null)for(var effect:contents.getAllEffects()){
                    if(effect.getEffect().value().getCategory()==net.minecraft.world.effect.MobEffectCategory.HARMFUL){
                        Encounter.breach(new FabricWorld.Visitor(p),2);break;
                    }
                }
            }
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((target,source,n)->
            !(target instanceof ServerPlayer p)||!Protection.save(new FabricWorld.Visitor(p),bypass(source)));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            Passages.end(new FabricWorld(server.overworld()));
            for(ServerPlayer p:server.getPlayerList().getPlayers())if(p.isAlive()){
                var self=new FabricWorld.Visitor(p);
                if(p.isSpectator()){
                    // No suspended cast or return flight when switching back to survival.
                    if(self.state().pending!=null)Powers.tick(self);
                    continue;
                }
                self.state().input(self,p.isSwinging());
                self.state().tick(self);
                if(self.concealed()&&self.now()%5==0)FabricTargets.misdirect(self);
            }
        });
    }
    static DamageSource skill(ServerPlayer p,boolean magic){
        var holder=p.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(magic?SORCERY:IMPACT);
        return new DamageSource(holder,p);
    }
    public static float attack(LivingEntity victim,DamageSource source,float amount){
        if(amount<=0||!(source.getEntity() instanceof ServerPlayer p)||source.getDirectEntity()!=p||
                !source.is(DamageTypes.PLAYER_ATTACK))return amount;
        var hero=new FabricWorld.Visitor(p);
        hero.attack();
        float modified=Powers.melee(hero,FabricTargets.melee(p,victim),amount);
        return victim instanceof EchoMob mob?mob.life.melee(amount,modified):modified;
    }
    static boolean hurt(FabricWorld.Visitor target,EchoMob from,float value,boolean magic){
        var level=target.realm.level;
        var source=from==null?target.player.damageSources().magic():new DamageSource(
            level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(magic?SORCERY:IMPACT),from);
        return target.player.hurtServer(level,source,value);
    }
    private static boolean bypass(DamageSource source){
        return source.is(DamageTypes.FELL_OUT_OF_WORLD)||source.is(DamageTypes.GENERIC_KILL)
            ||source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }
    public static float reduce(ServerPlayer p,DamageSource source,float value){
        if(bypass(source)||value<=0)return value;
        var self=new FabricWorld.Visitor(p);
        Entity direct=source.getDirectEntity(),owner=source.getEntity();
        var hit=direct==null?new Protection.Attack():new Protection.Attack(direct.getX(),direct.getZ());
        hit.magic=source.is(DamageTypeTags.BYPASSES_ARMOR);
        hit.missile=source.is(DamageTypeTags.IS_PROJECTILE);
        hit.fall=source.is(DamageTypeTags.IS_FALL);
        if(hit.missile&&direct instanceof Projectile shot){
            hit.trajectory(shot.getDeltaMovement().x,shot.getDeltaMovement().z);
            hit.discard=shot::discard;
        }
        if(owner instanceof EchoMob spirit)hit.from(spirit,spirit.battle);
        if(hit.missile)hit.counter=amt->{
            if(owner instanceof LivingEntity mob&&FabricTargets.hostile(p,owner))
                mob.hurtServer(p.level(),p.damageSources().indirectMagic(p,p),amt);
        };
        return Protection.reduce(self,hit,value);
    }
    public static void collect(ServerPlayer p){
        if(p.level().dimension()!=FabricWorld.RIFT)return;
        var self=new FabricWorld.Visitor(p);
        if(!Recovery.accepts(self))return;
        int n=Recovery.count(self.data());
        var inv=p.getInventory();
        for(int i=0;i<inv.getContainerSize();i++)
            if(self.store(inv.getItem(i)))inv.removeItemNoUpdate(i);
        // Closing the inventory on death also drops these stacks. Only the
        // inputs belong to the player. The crafting output is a preview.
        if(self.store(p.containerMenu.getCarried()))p.containerMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        if(p.containerMenu==p.inventoryMenu){
            var grid=p.inventoryMenu.getCraftSlots();
            for(int i=0;i<grid.getContainerSize();i++)
                if(self.store(grid.getItem(i))){
                    grid.removeItemNoUpdate(i);
                    p.inventoryMenu.getResultSlot().set(net.minecraft.world.item.ItemStack.EMPTY);
                }
        }
        if(Recovery.count(self.data())>n){
            inv.setChanged();
            if(BookPackets.connected(p))self.notice(self.tr("§bВещи в сундуке возврата • J → Награды","§bItems in your return chest • J → Rewards"));
        }
    }
    public static void death(ServerPlayer p){
        var self=new FabricWorld.Visitor(p);
        Protection.died(self);
        self.logout();
    }
}
