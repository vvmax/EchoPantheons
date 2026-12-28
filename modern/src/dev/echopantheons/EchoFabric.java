package dev.echopantheons;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class EchoFabric implements ModInitializer {
    static final Map<String,EntityType<EchoMob>> TYPES=new LinkedHashMap<>();
    static Identifier id(String path){return Identifier.fromNamespaceAndPath(Roster.DOMAIN,path);}
    @Override public void onInitialize(){
        FabricWorld.settings=Rules.load(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        FabricContent.register();
        BookPackets.register();
        FabricCombat.register();
        FabricSites.register();
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->
            new FabricWorld.Visitor(handler.player).login());
        for(Roster.Kind kind:Roster.ALL.values()){
            ResourceKey<EntityType<?>> key=ResourceKey.create(Registries.ENTITY_TYPE,id(kind.id));
            EntityType<EchoMob> type=EntityType.Builder.<EchoMob>of((t,l)->new EchoMob(t,l,kind),MobCategory.CREATURE)
                    .sized(kind.width,kind.height).clientTrackingRange(kind.elite?10:6).build(key);
            Registry.register(BuiltInRegistries.ENTITY_TYPE,key,type);
            TYPES.put(kind.id,type);
            FabricDefaultAttributeRegistry.register(type,Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH,Math.min(1000,kind.hp))
                    .add(Attributes.MOVEMENT_SPEED,Swim.land(kind)).add(Attributes.FOLLOW_RANGE,32)
                    .add(Attributes.KNOCKBACK_RESISTANCE,kind.elite?.75:.05));
        }
        System.out.println("EchoPantheons registered "+TYPES.size()+" creatures");
    }
}
