package dev.echopantheons;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.entity.EntityList;

@Mod(modid="echotest",name="Echo world test",version="1",dependencies="required-after:echopantheons")
public final class WorldCheck {
    private boolean reject,reached;
    @cpw.mods.fml.common.eventhandler.SubscribeEvent public void protection(net.minecraftforge.event.world.BlockEvent.PlaceEvent event){
        if(reject&&event.placedBlock==ForgeContent.BLOCKS.get("pantheon_altar")){reached=true;event.setCanceled(true);}
    }
    private ForgeWorld.Visitor transferring;
    private net.minecraft.entity.item.EntityItem accepted;
    private int drops;
    @cpw.mods.fml.common.eventhandler.SubscribeEvent public void onDrop(net.minecraftforge.event.entity.EntityJoinWorldEvent e){
        if(transferring==null||!(e.entity instanceof net.minecraft.entity.item.EntityItem))return;
        net.minecraft.entity.item.EntityItem item=(net.minecraft.entity.item.EntityItem)e.entity;
        if(!"burial_ward".equals(ForgeContent.key(item.getEntityItem())))return;
        if(++drops==1){
            e.setCanceled(true);
            new ForgeWorld.Visitor(transferring.player).remove(false);
        }else accepted=item;
    }
    private void dropCheck(WorldServer world){
        net.minecraft.entity.player.EntityPlayerMP p=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world);
        ForgeWorld.Visitor self=new ForgeWorld.Visitor(p);
        p.setLocationAndAngles(4.5,70,7.5,180,0);
        int slot=p.inventory.currentItem;
        net.minecraft.item.ItemStack stack=ForgeContent.stack("burial_ward",1);
        ForgeContent.tag(stack,"keepsake");
        stack.setStackDisplayName("Fixture");
        stack.setItemDamage(17);
        p.inventory.mainInventory[slot]=stack;
        self.equip();
        if(self.amount(slot)!=0||!"burial_ward".equals(self.data().charm()))throw new AssertionError("equip");
        String before=self.data().blob("slot");
        transferring=self;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
        try{
            self.remove(true);
            if(drops!=1||accepted!=null||self.amount(slot)!=0||before.isEmpty()||!before.equals(self.data().blob("slot")))
                throw new AssertionError("Cancelled charm transfer");
            self.logout();
            self.remove(true);
            if(drops!=2||accepted==null||world.getEntityByID(accepted.getEntityId())!=accepted
                ||!self.data().charm().isEmpty()||!self.data().blob("slot").isEmpty()
                ||!net.minecraft.item.ItemStack.areItemStacksEqual(stack,accepted.getEntityItem()))
                throw new AssertionError("Expected one exact charm on the ground");
            self.remove(true);
            if(drops!=2)throw new AssertionError("Duplicate charm");
            System.out.println("ECHO_FORGE_DROP_PASS cancellation, nested transfer and one accepted drop");
        }finally{
            transferring=null;
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(this);
            if(accepted!=null)world.removeEntity(accepted);
        }
    }
    private void guard(WorldServer world){
        net.minecraft.entity.player.EntityPlayerMP p=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world);
        ForgeWorld.Visitor v=new ForgeWorld.Visitor(p);
        net.minecraft.item.ItemStack stack=ForgeContent.stack("guardian_shield",1);
        p.inventory.mainInventory[p.inventory.currentItem]=stack;
        v.data().set("cd.shield",0);
        if(!v.raise())throw new AssertionError("Could not raise shield");
        p.setItemInUse(stack,60);
        v.state().tick(v);
        if(!v.guarding()||!v.exact()||!v.holdingGuard())throw new AssertionError("Lost held shield");
        v.lower();v.state().release(v);
        if(v.guarding()||v.ready("shield"))throw new AssertionError("Shield cooldown did not start");
        p.inventory.mainInventory[p.inventory.currentItem]=null;
        v.data().disconnect();
        System.out.println("ECHO_FORGE_GUARD_PASS dedicated shield use and release");
    }
    private void relocation(WorldServer world){
        ForgeWorld w=new ForgeWorld(world);
        net.minecraft.entity.player.EntityPlayerMP p=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world);
        Point pt=new Point(4,70,4);
        world.getChunkFromBlockCoords(pt.x,pt.z);
        w.archive().forget(pt);w.archive().forget(pt.plus(0,-1,0));
        w.place(pt,"air",0);
        w.place(pt.plus(0,-1,0),"stone",0);
        if(!w.at(pt.plus(0,-1,0)).equals("stone"))throw new AssertionError("Test support unavailable");
        p.setLocationAndAngles(4.5,70,7.5,180,0);
        String id="shrine."+java.util.UUID.randomUUID();
        Archive.Row ticket=w.archive().global(id);
        ticket.set("type","zeus");ticket.set("seals",4);ticket.set("ready",19345);
        net.minecraft.item.ItemStack stack=ForgeContent.stack("pantheon_altar",1);
        ForgeContent.tag(stack,id+"|zeus|4");
        p.inventory.mainInventory[p.inventory.currentItem]=stack;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
        try{
            reject=true;
            if(stack.tryPlaceItemIntoWorld(p,world,4,69,4,1,.5f,1,.5f)||!w.at(pt).equals("air")
                ||!reached||stack.stackSize!=1||w.archive().existing(id)==null||w.archive().site(pt)!=null)
                throw new AssertionError("Protection: event="+reached+" item="+stack.stackSize+" block="+w.at(pt)+" parcel="+w.archive().existing(id));
            reject=false;
            boolean placed=stack.tryPlaceItemIntoWorld(p,world,4,69,4,1,.5f,1,.5f);
            if(!placed||stack.stackSize!=0
                    ||w.archive().existing(id)!=null||!w.at(pt).equals("pantheon_altar")||w.mode(pt)!=4)
                throw new AssertionError("Relocation failed: placed="+placed+" remaining="+stack.stackSize+" packed="+w.archive().existing(id)+" actual="+w.at(pt)+"/"+w.mode(pt)+" site="+w.archive().site(pt)+" ledger="+w.archive().snapshot());
            Archive.Site restored=w.archive().site(pt);
            if(restored==null||!restored.attuned()||!restored.id().equals("zeus")||restored.time("ready")!=19345)
                throw new AssertionError("Relocation lost existing shrine data");
            System.out.println("ECHO_FORGE_RELOCATION_PASS cancel, place, imprint and cooldown");
        }finally{
            reject=false;
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(this);
            w.archive().remove(id);w.archive().forget(pt);
            w.place(pt,"air",0);w.place(pt.plus(0,-1,0),"air",0);
            p.inventory.mainInventory[p.inventory.currentItem]=null;
        }
    }
    private void alpha(WorldServer world,Roster.Kind kind,NBTTagCompound tag){
        // Keep only the mod fields that were written in the released 0.3.0 alpha.
        NBTTagCompound record=(NBTTagCompound)tag.copy();
        for(Object value:tag.func_150296_c()){
            String key=(String)value;
            if(key.startsWith("Echo")&&!java.util.Arrays.asList(
                    "EchoId","EchoStep","EchoSeals","EchoLife","EchoClone").contains(key))record.removeTag(key);
        }
        boolean copy=kind.id.equals("loki");
        record.setInteger("EchoStep",2);record.setInteger("EchoSeals",5);
        record.setInteger("EchoLife",copy?136:0);record.setBoolean("EchoClone",copy);
        EchoMob old=(EchoMob)EntityList.createEntityFromNBT(record,world);
        if(old==null||old.kind!=kind||old.battle.sequence()!=2||old.battle.seals!=5||
                old.battle.busy()||old.life.helper()!=copy||old.life.linked())
            throw new AssertionError("alpha tags "+kind.id);
        NBTTagCompound saved=new NBTTagCompound();
        if(!old.writeToNBTOptional(saved)||saved.getString("EchoAttack").isEmpty()||
                saved.getBoolean("EchoClone")!=copy||saved.getInteger("EchoLife")!=(copy?136:0))
            throw new AssertionError("lost old tags "+kind.id);
    }
    private void reload(WorldServer world){
        world.mapStorage.saveAllData();
        MapStorage disk=new MapStorage(world.getSaveHandler());
        ForgeWorld.Ledger saved=(ForgeWorld.Ledger)disk.loadData(ForgeWorld.Ledger.class,"echopantheons_ledger");
        if(saved==null||saved.archive==new ForgeWorld(world).archive())
            throw new AssertionError("Expected a second ledger loaded from disk");
        CampaignCheck.restored(saved.archive);
        world.mapStorage.setData("echopantheons_ledger",saved);
        ReturnCheck.verify(world);
    }
    @Mod.EventHandler public void prepare(FMLPreInitializationEvent event){
        if(ServerStudy.requested())
            net.minecraftforge.common.ForgeChunkManager.setForcedChunkLoadingCallback(this,
                    (tickets,world)->{throw new AssertionError("Expected new study world");});
    }
    @Mod.EventHandler public void run(FMLServerStartedEvent event){
        MinecraftServer server=MinecraftServer.getServer();
        WorldServer w=server.worldServerForDimension(0);
        if(!Boolean.getBoolean("echopantheons.verify")||!"echo-smoke".equals(w.getWorldInfo().getWorldName()))
            throw new AssertionError("Tests require an isolated echo-smoke level");
        if(ServerStudy.requested()){
            new ForgeStudy(w,this);
            return;
        }
        try{
            if(DistrictCheck.requested()){
                new DistrictCheck(new ForgeCampaign(w)).terrain("Forge");
                return;
            }
            if(RestartCheck.requested()){
                new ForgeCampaign(w).restart();
                return;
            }
            Transit root=new ForgeWorld(w);
            Transit rift=root.other(1,true);
            if(rift==null||rift.dimension()!=1||rift.archive()!=root.archive()||rift.other(0,false).dimension()!=0)
                throw new AssertionError("Interworld must use the overworld ledger");
            new ForgeWorkbench(w).run();
            relocation(w);
            guard(w);
            new ForgeSlotCheck().run(w);
            dropCheck(w);
            new ForgeCampaign(w).verify();
            ReturnCheck.die((WorldServer)((ForgeWorld)rift).level);
            reload(w);
            int n=0;
            for(Roster.Kind k:Roster.ALL.values()){
                int x=(n%9)*6,z=(n/9)*6;
                w.getChunkFromBlockCoords(x,z);
                EchoMob e=new EchoMob(w,k);e.setLocationAndAngles(x+.5,60,z+.5,0,0);
                if(!w.spawnEntityInWorld(e))throw new AssertionError(k.id+" rejected");
                e.setHealth(e.getMaxHealth()*.6f);
                NBTTagCompound tag=new NBTTagCompound();
                if(!e.writeToNBTOptional(tag))throw new AssertionError("not saved");
                EchoMob copy=(EchoMob)EntityList.createEntityFromNBT(tag,w);
                if(copy==null||copy.kind!=k||copy.getHealth()!=e.getHealth()||copy.width!=k.width)
                    throw new AssertionError("bad restore "+k.id);
                alpha(w,k,tag);
                e.setDead();n++;
            }
            System.out.println("ECHO_FORGE_PASS "+n+" world spawns and NBT restores");
        } finally {server.initiateShutdown();}
    }
}
