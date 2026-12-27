package dev.echopantheons;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.*;
import net.minecraft.command.*;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.*;
import net.minecraftforge.common.*;
import net.minecraftforge.event.world.ChunkEvent;

/** Population flags are distinct from a chunk being opened in an old save. */
public final class ForgeSites {
    static void register(){
        ForgeSites handler=new ForgeSites();
        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance().bus().register(handler);
        GameRegistry.registerWorldGenerator((rng,cx,cz,world,generator,provider)->{
            if(world instanceof WorldServer&&world.provider.dimensionId==0)
                Regions.chunk(new ForgeWorld(world),cx,cz,true);
        },100);
    }
    @SubscribeEvent public void loaded(ChunkEvent.Load event){
        if(event.world instanceof WorldServer&&event.world.provider.dimensionId==0&&DimensionManager.getWorld(0)!=null)
            Regions.chunk(new ForgeWorld(event.world),event.getChunk().xPosition,event.getChunk().zPosition,false);
    }
    @SubscribeEvent public void end(TickEvent.WorldTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.world instanceof WorldServer)||event.world.provider.dimensionId!=0)return;
        ForgeWorld w=new ForgeWorld(event.world);
        w.retireVisits();
        w.archive().builds.tick(w);
        w.archive().ecology.tick(w);
    }
    static class Command extends CommandBase {
        public String getCommandName(){return "epstructure";}
        public String getCommandUsage(ICommandSender sender){return "/epstructure <preview|build> <id> <x> <z>";}
        public int getRequiredPermissionLevel(){return 2;}
        public List addTabCompletionOptions(ICommandSender sender,String[] args){
            if(args.length==1)return getListOfStringsMatchingLastWord(args,"preview","build");
            if(args.length==2){
                java.util.List<String> ids=new java.util.ArrayList<>(Content.RITES.keySet());
                ids.remove("nameless");
                for(int g=0;g<5;g++)for(int t=0;t<2;t++)ids.add(Monument.camp(g,t));
                return getListOfStringsFromIterableMatchingLastWord(args,ids);
            }
            return null;
        }
        public void processCommand(ICommandSender sender,String[] args){
            if(args.length!=4)throw new WrongUsageException(getCommandUsage(sender));
            ForgeWorld w=new ForgeWorld(sender.getEntityWorld());
            Language lang=sender instanceof net.minecraft.entity.player.EntityPlayerMP
                ?new ForgeWorld.Visitor((net.minecraft.entity.player.EntityPlayerMP)sender).lang():Language.RU;
            String result=w.archive().builds.command(w,sender.getCommandSenderName(),args[0],args[1],
                parseInt(sender,args[2]),parseInt(sender,args[3]),lang,msg->sender.addChatMessage(new ChatComponentText(msg)));
            sender.addChatMessage(new ChatComponentText(result));
        }
    }
}
