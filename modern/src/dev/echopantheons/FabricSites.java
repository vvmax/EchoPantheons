package dev.echopantheons;

import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.commands.*;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

final class FabricSites {
    static void register(){
        ServerChunkEvents.CHUNK_LOAD.register((world,chunk,generated)->{
            if(world.dimension()!=Level.OVERWORLD)return;
            Regions.chunk(new FabricWorld(world),chunk.getPos().x(),chunk.getPos().z(),generated);
        });
        ServerTickEvents.END_LEVEL_TICK.register(world->{
            if(world.dimension()!=Level.OVERWORLD)return;
            var w=new FabricWorld(world);
            w.archive().builds.tick(w);
            w.archive().ecology.tick(w);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,selection)->{
            var cmd=Commands.literal("epstructure").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
            for(String operation:new String[]{"preview","build"}){
                cmd.then(Commands.literal(operation)
                    .then(Commands.argument("id",StringArgument.word()).suggests(SuggestionProviders.serverOnly((server,ctx,builder)->{
                        for(String key:Content.RITES.keySet())if(!key.equals("nameless")&&key.startsWith(builder.getRemaining()))
                            builder.suggest(key);
                        for(int g=0;g<5;g++)for(int t=0;t<2;t++)if(Monument.camp(g,t).startsWith(builder.getRemaining()))
                            builder.suggest(Monument.camp(g,t));
                        return builder.buildFuture();
                    }))
                    .then(Commands.argument("x",IntegerArgument.integer())
                    .then(Commands.argument("z",IntegerArgument.integer()).executes(ctx->{
                        CommandSourceStack actor=ctx.getSource();
                        var w=new FabricWorld(actor.getLevel());
                        Language lang=actor.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
                            ?Language.locale(player.clientInformation().language()):Language.RU;
                        String result=w.archive().builds.command(w,actor.getTextName(),operation,
                            StringArgument.getString(ctx,"id"),IntegerArgument.getInteger(ctx,"x"),
                            IntegerArgument.getInteger(ctx,"z"),lang,msg->actor.sendSuccess(()->Component.literal(msg),false));
                        actor.sendSuccess(()->Component.literal(result),false);
                        return 1;
                    })))));
            }
            dispatcher.register(cmd);
        });
    }
}
