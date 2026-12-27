package dev.echopantheons;

import java.util.*;
import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import net.minecraft.command.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

@Mod(modid=Roster.DOMAIN,name="Echo Pantheons",version="0.3.0",acceptableRemoteVersions="0.3.0")
public class EchoForge {
    @SidedProxy(clientSide="dev.echopantheons.EchoClient",serverSide="dev.echopantheons.EchoForge$Proxy")
    public static Proxy proxy;
    public static class Proxy {public void renderers(){}}

    @Mod.EventHandler public void init(FMLInitializationEvent event){
        EntityRegistry.registerModEntity(EchoMob.class,"spirit",1,this,128,2,true);
        MinecraftForge.EVENT_BUS.register(this);
        proxy.renderers();
        System.out.println("EchoPantheons registered "+Roster.ALL.size()+" creatures");
    }
    @Mod.EventHandler public void server(FMLServerStartingEvent event){event.registerServerCommand(new Spawn());}

    static boolean place(World w,Roster.Kind kind,double x,double y,double z,boolean ritual){
        EchoMob mob=new EchoMob(w,kind);
        mob.setLocationAndAngles(x,y,z,0,0);
        if(!w.blockExists((int)Math.floor(x),(int)y,(int)Math.floor(z))||!w.getCollidingBoundingBoxes(mob,mob.boundingBox).isEmpty())return false;
        if(ritual)for(Object other:w.getEntitiesWithinAABB(EchoMob.class,mob.boundingBox.expand(12,12,12)))
            if(((EchoMob)other).kind==kind||kind.elite&&((EchoMob)other).kind.elite)return false;
        return w.spawnEntityInWorld(mob);
    }

    @SubscribeEvent public void onUse(PlayerInteractEvent event){
        if(event.action!=PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK||event.isCanceled())return;
        World world=event.world;EntityPlayer player=event.entityPlayer;
        ItemStack paper=player.getCurrentEquippedItem();
        if(paper==null||!paper.hasDisplayName()||world.getBlock(event.x,event.y,event.z)!=Blocks.stonebrick
            ||world.getBlockMetadata(event.x,event.y,event.z)!=3)return;
        Roster.Kind kind=Roster.ALL.get(paper.getDisplayName().trim().toLowerCase(Locale.ROOT));
        if(kind==null||kind.rank.equals("servant")||!player.canPlayerEdit(event.x,event.y,event.z,event.face,paper))return;
        if(paper.getItem()!=(kind.chief?Items.diamond:kind.elite?Items.gold_ingot:Items.paper))return;
        if(!world.isRemote&&place(world,kind,event.x+.5,event.y+1,event.z+.5,true)&&!player.capabilities.isCreativeMode)
            player.inventory.decrStackSize(player.inventory.currentItem,1);
        event.setCanceled(true);
    }

    static class Spawn extends CommandBase {
        public String getCommandName(){return "echo";}
        public String getCommandUsage(ICommandSender sender){return "/echo <id> [x y z]";}
        public int getRequiredPermissionLevel(){return 2;}
        public List addTabCompletionOptions(ICommandSender sender,String[] args){
            return args.length==1?getListOfStringsFromIterableMatchingLastWord(args,Roster.ALL.keySet()):null;
        }
        public void processCommand(ICommandSender sender,String[] args){
            if(args.length!=1&&args.length!=4)throw new WrongUsageException(getCommandUsage(sender));
            Roster.Kind kind=Roster.ALL.get(args[0]);
            if(kind==null)throw new WrongUsageException(getCommandUsage(sender));
            ChunkCoordinates c=sender.getPlayerCoordinates();
            double x=c.posX+.5,y=c.posY,z=c.posZ+3.5;
            if(args.length==4){x=parseDouble(sender,args[1]);y=parseDouble(sender,args[2]);z=parseDouble(sender,args[3]);}
            if(!place(sender.getEntityWorld(),kind,x,y,z,false))throw new CommandException("No space or spawn cancelled");
            sender.addChatMessage(new ChatComponentText("Echo: "+kind.id));
        }
    }
}
