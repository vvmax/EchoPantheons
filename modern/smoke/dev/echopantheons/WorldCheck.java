package dev.echopantheons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** Test-only mod. The release jar never includes this source set. */
public final class WorldCheck implements ModInitializer {
    @Override public void onInitialize(){
        ServerLifecycleEvents.SERVER_STARTED.register(server->{
            if(!Boolean.getBoolean("echopantheons.verify"))throw new IllegalStateException("Tests require an isolated server");
            new FabricWorkbench(server.overworld()).run();
            if(Boolean.getBoolean("echopantheons.campaign")){
                new FabricCampaign(server.overworld()).verify();
                new ReturnCheck(server.getLevel(FabricWorld.RIFT)).drop();
            }else{
                CampaignCheck.restored(new FabricWorld(server.overworld()).archive());
                new ReturnCheck(server.overworld()).verify();
            }
        });
    }
}
