package dev.echopantheons;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

public final class EchoFabric implements ModInitializer {
    static final Map<String,EntityType<EchoMob>> TYPES=new LinkedHashMap<>();
    static Identifier id(String path){return Identifier.fromNamespaceAndPath(Roster.DOMAIN,path);}
    @Override public void onInitialize(){
        for(Roster.Kind kind:Roster.ALL.values()){
            ResourceKey<EntityType<?>> key=ResourceKey.create(Registries.ENTITY_TYPE,id(kind.id));
            EntityType<EchoMob> type=EntityType.Builder.<EchoMob>of((t,l)->new EchoMob(t,l,kind),MobCategory.CREATURE)
                    .sized(kind.width,kind.height).clientTrackingRange(kind.elite?10:6).build(key);
            Registry.register(BuiltInRegistries.ENTITY_TYPE,key,type);
            TYPES.put(kind.id,type);
            FabricDefaultAttributeRegistry.register(type,Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH,Math.min(1000,kind.hp))
                    .add(Attributes.MOVEMENT_SPEED,kind.speed).add(Attributes.FOLLOW_RANGE,32)
                    .add(Attributes.KNOCKBACK_RESISTANCE,kind.elite?.75:.05));
        }
        UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            ItemStack item=player.getItemInHand(hand);
            if(item.getCustomName()==null||player.isSpectator()
                    ||!world.getBlockState(hit.getBlockPos()).is(Blocks.CHISELED_STONE_BRICKS))return InteractionResult.PASS;
            String name=item.getCustomName().getString().trim().toLowerCase(Locale.ROOT);
            EntityType<EchoMob> type=TYPES.get(name);
            if(type==null||Roster.ALL.get(name).rank.equals("servant"))return InteractionResult.PASS;
            Roster.Kind kind=Roster.ALL.get(name);
            if(!item.is(kind.chief?Items.DIAMOND:kind.elite?Items.GOLD_INGOT:Items.PAPER))return InteractionResult.PASS;
            if(!world.isClientSide()){
                EchoMob mob=type.create(world,EntitySpawnReason.TRIGGERED);
                if(mob==null)return InteractionResult.FAIL;
                mob.snapTo(hit.getBlockPos().above(),player.getYRot()+180,0);
                if(!world.noCollision(mob)||!world.getEntitiesOfClass(EchoMob.class,mob.getBoundingBox().inflate(12),
                        other->other.isAlive()&&(other.getType()==type||kind.elite&&other.kind.elite)).isEmpty()||!world.addFreshEntity(mob))return InteractionResult.FAIL;
                if(!player.isCreative())item.shrink(1);
            }
            return InteractionResult.SUCCESS;
        });
        System.out.println("EchoPantheons registered "+TYPES.size()+" creatures");
    }
}
