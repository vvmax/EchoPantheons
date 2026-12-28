package dev.echopantheons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Test-only mod. The release jar never includes this source set. */
public final class WorldCheck implements ModInitializer {
    private FabricStudy study;
    @Override public void onInitialize(){
        if(ServerStudy.requested()){
            ServerTickEvents.START_SERVER_TICK.register(server->{if(study!=null)study.start();});
            ServerTickEvents.END_SERVER_TICK.register(server->{if(study!=null)study.end();});
        }
        ServerLifecycleEvents.SERVER_STARTED.register(server->{
            if(!Boolean.getBoolean("echopantheons.verify"))throw new IllegalStateException("Tests require an isolated server");
            if(ServerStudy.requested()){
                study=new FabricStudy(server.overworld());
                return;
            }
            if(DistrictCheck.requested()){
                if(!"echo-smoke".equals(server.getWorldData().getLevelName()))
                    throw new AssertionError("Terrain checks require a disposable echo-smoke level");
                new DistrictCheck(new FabricCampaign(server.overworld())).terrain("Fabric");
                server.halt(false);
                return;
            }
            if(RestartCheck.requested()){
                new FabricCampaign(server.overworld()).restart();
                server.halt(false);
                return;
            }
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
