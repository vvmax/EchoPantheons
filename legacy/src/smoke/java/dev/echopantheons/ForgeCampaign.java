package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemEditableBook;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

final class ForgeCampaign extends CampaignCheck {
    private final WorldServer base;
    private WorldServer level;
    private EntityPlayerMP player;
    private static FakePlayer testPlayer(WorldServer w,String name){
        FakePlayer f=new FakePlayer(w,new GameProfile(UUID.randomUUID(),name));
        connect(f);
        return f;
    }
    static void connect(EntityPlayerMP f){
        // Vanilla 1.7 broadcasts entity tracking packets to players in the world list.
        new NetHandlerPlayServer(MinecraftServer.getServer(),new NetworkManager(false),f){
            @Override public void sendPacket(Packet packet){}
        };
    }
    ForgeCampaign(WorldServer base){
        super(new ForgeWorld.Visitor(testPlayer(base,"EchoFixture")),new ForgeWorkbench(base));
        this.base=level=base;
        player=(FakePlayer)((ForgeWorld.Visitor)p).player;
    }
    @Override void checkFitting(Point at,Monument.Block part){
        int expected=part.mode;
        switch(part.id){
            case "spruce_slab":case "sandstone_slab":expected|=1;break;
            case "stone_brick_slab":expected|=5;break;
            case "nether_brick_slab":expected|=6;break;
            case "quartz_slab":expected|=7;break;
            case "oak_slab":break;
            default:check(root.at(at).equals(part.id),"wrong stairs "+part.id);
        }
        check(base.getBlockMetadata(at.x,at.y,at.z)==expected,"wrong orientation or slab "+part.id);
    }
    @SuppressWarnings("unchecked")
    void verify(){
        level.playerEntities.add(player);
        long before=root.now(),clock=root.clock();
        float rain=base.rainingStrength,oldRain=base.prevRainingStrength;
        float storm=base.thunderingStrength,oldStorm=base.prevThunderingStrength;
        try{run();}
        finally{
            level.playerEntities.remove(player);
            time(before);base.setWorldTime(clock);
            base.rainingStrength=rain;base.prevRainingStrength=oldRain;
            base.thunderingStrength=storm;base.prevThunderingStrength=oldStorm;
        }
    }
    @Override void load(Transit w,Point center){
        for(int x=-16;x<=16;x+=16)for(int z=-16;z<=16;z+=16)
            ((ForgeWorld)w).level.getChunkFromBlockCoords(center.x+x,center.z+z);
    }
    @Override void loadArea(Point center){
        // Population needs the neighbour to the south and east in 1.7.
        for(int x=-16;x<=32;x+=16)for(int z=-16;z<=32;z+=16)
            base.getChunkFromBlockCoords(center.x+x,center.z+z);
    }
    @Override void stock(Point at,Monument plan){
        net.minecraft.tileentity.TileEntityChest box=(net.minecraft.tileentity.TileEntityChest)base.getTileEntity(at.x,at.y,at.z);
        java.util.Map<String,Integer> found=new java.util.TreeMap<>();
        for(int i=0;i<box.getSizeInventory();i++){
            net.minecraft.item.ItemStack stack=box.getStackInSlot(i);
            if(stack!=null)found.merge(ForgeContent.key(stack),stack.stackSize,Integer::sum);
        }
        check(found.equals(plan.supplies),"supplies "+found+" vs "+plan.supplies);
    }
    @Override void time(long t){base.getWorldInfo().incrementTotalWorldTime(t);}
    @Override void weather(Content.Rite r){
        base.setWorldTime(Ritual.start(r)+10);
        // Both setters are client-only in 1.7.10. Use the same values the
        // server's own updateWeatherBody writes after the transition.
        base.rainingStrength=base.prevRainingStrength=r.has("rain")||r.has("storm")?1:0;
        base.thunderingStrength=base.prevThunderingStrength=r.has("storm")?1:0;
    }
    @Override void move(Point q){
        player.setLocationAndAngles(q.x+.5,q.y+.01,q.z+.5,0,0);
        player.motionX=player.motionY=player.motionZ=0;
    }
    @Override void arrange(Point q){
        mob.setLocationAndAngles(q.x+.5,q.y+.01,q.z+.5,0,0);
        mob.motionX=mob.motionY=mob.motionZ=0;
        mob.halt();
    }
    @SuppressWarnings("unchecked")
    void restart(){
        player=new EntityPlayerMP(MinecraftServer.getServer(),level,
                new GameProfile(RestartCheck.PLAYER,"EchoReturn"),new ItemInWorldManager(level));
        connect(player);
        p=new ForgeWorld.Visitor(player);
        level.playerEntities.add(player);
        try{
            for(int i=0;i<60;i++)player.onUpdate();
            new RestartCheck(this).verify();
        }finally{level.playerEntities.remove(player);}
    }
    @Override void footing(boolean grounded){player.onGround=grounded;}
    @Override EchoMob extra(String id,Point q){
        EchoMob actor=new EchoMob(level,Roster.ALL.get(id));
        actor.setLocationAndAngles(q.x+.5,q.y+.01,q.z+.5,180,0);
        check(attach(actor),"spawn "+id);
        return actor;
    }
    @Override void remove(EchoMob actor){level.removeEntity(actor);}
    @Override void crouch(boolean value){player.setSneaking(value);}
    @Override void select(int slot){
        ItemStack[] bag=player.inventory.mainInventory;
        ItemStack old=bag[0];bag[0]=bag[slot];bag[slot]=old;player.inventory.currentItem=0;
    }
    @Override void signedBook(int slot){
        ItemStack book=player.inventory.mainInventory[slot];
        NBTTagList pages=new NBTTagList();pages.appendTag(new NBTTagString("A single page"));
        NBTTagCompound tags=new NBTTagCompound();
        tags.setString("title","To Odin");tags.setString("author","EchoFixture");tags.setTag("pages",pages);
        book.setTagCompound(tags);
        check(ItemEditableBook.validBookTagContents(tags),"invalid signed book");
        ItemStack bound=book.copy();ForgeContent.tag(bound,"protected");
        check(ForgeContent.precious(bound),"signed book with a protected tag");
    }
    @Override void locate(String token){
        mob=null;
        for(Object obj:level.loadedEntityList)if(obj instanceof EchoMob&&((EchoMob)obj).life.token.equals(token)){
            check(mob==null,"duplicate mob");mob=(EchoMob)obj;
        }
    }
    @SuppressWarnings("unchecked")
    @Override Hero invite(Point q){
        FakePlayer guest=testPlayer(level,"EchoMedic");
        guest.setLocationAndAngles(q.x+.5,q.y+.01,q.z+.5,90,0);
        guest.setSneaking(true);
        level.playerEntities.add(guest);
        return new ForgeWorld.Visitor(guest);
    }
    @Override void bandage(Hero from){
        boolean handled=net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
            new net.minecraftforge.event.entity.player.EntityInteractEvent(((ForgeWorld.Visitor)from).player,player));
        check(handled,"Forge ally interaction");
    }
    @Override void dismiss(Hero guest){level.playerEntities.remove(((ForgeWorld.Visitor)guest).player);}
    @Override void tickMob(){mob.ticksExisted++;mob.onUpdate();}
    @Override int gatheringReport(){return mob.getDataWatcher().getWatchableObjectInt(29);}
    @Override int gatheringTime(){return (int)mob.worldObj.getTotalWorldTime()-mob.getDataWatcher().getWatchableObjectInt(22);}
    @Override float gatheringAim(){return mob.getDataWatcher().getWatchableObjectFloat(23);}
    @Override void targetTick(boolean reset){
        if(reset){
            player.clearActivePotions();
            player.hurtResistantTime=0;
        }else player.onUpdate();
    }
    private void navigation(){
        EchoMob actor=extra("draugr_warrior",ALTAR);
        try{
            actor.onGround=true;
            net.minecraft.entity.ai.EntityAIWander walk=null;
            for(Object entry:actor.tasks.taskEntries){
                net.minecraft.entity.ai.EntityAIBase goal=((net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry)entry).action;
                if(goal instanceof net.minecraft.entity.ai.EntityAIWander)walk=(net.minecraft.entity.ai.EntityAIWander)goal;
            }
            check(walk!=null,"missing patrol goal");
            actor.getRNG().setSeed(710);
            for(int i=0;i<2;i++){
                for(int n=0;n<8192&&actor.getNavigator().noPath();n++)if(walk.shouldExecute())walk.startExecuting();
                check(!actor.getNavigator().noPath()&&walk.continueExecuting(),"missing patrol path");
                actor.still=1;
                check(!walk.continueExecuting(),"idle walk interrupted forced pause");
                if(i==1)actor.walk(16.5,ALTAR.y,8.5,1.08);
                walk.resetTask();
                check(actor.getNavigator().noPath()==(i==0),"patrol erased wrong path "+i);
                actor.still=0;
            }
            actor.halt();
            System.out.println("ECHO_CAMPAIGN_NAVIGATION_PASS Forge stopped idle path and kept replacement");
        }finally{remove(actor);}
    }
    @SuppressWarnings("unchecked")
    @Override void exercises(){
        // Forge's FakePlayer always rejects damage. Use an ordinary server
        // player with a silent connection and let spawn protection expire.
        Hero saved=p;
        EntityPlayerMP previous=player;
        player=new EntityPlayerMP(MinecraftServer.getServer(),level,
                new GameProfile(UUID.randomUUID(),"EchoTarget"),new ItemInWorldManager(level));
        connect(player);
        p=new ForgeWorld.Visitor(player);
        check(BookPackets.participant(player)&&!BookPackets.connected(player),"phantom channel");
        p.overlay("Offline");
        Chime.ROOT.send(p);
        level.playerEntities.remove(previous);
        level.playerEntities.add(player);
        try{
            move(ALTAR);
            for(int i=0;i<60;i++)player.onUpdate();
            navigation();
            new MoveCheck(this).run();
        }finally{
            level.playerEntities.remove(player);
            level.playerEntities.add(previous);
            p=saved;player=previous;
        }
    }
    @Override void transmission(MoveCheck check){
        net.minecraft.entity.DataWatcher data=mob.getDataWatcher();
        check.watch(data.getWatchableObjectInt(21),data.getWatchableObjectInt(22),data.getWatchableObjectString(25));
    }
    @Override boolean attach(EchoMob actor){return level.spawnEntityInWorld(actor);}
    @Override EchoMob snapshot(){
        NBTTagCompound nbt=new NBTTagCompound();
        mob.writeToNBT(nbt);
        EchoMob copy=new EchoMob(level);
        copy.readFromNBT(nbt);
        return copy;
    }
    @Override void hit(float damage){mob.attackEntityFrom(DamageSource.causePlayerDamage(player),damage);}
    @Override void cleanEntities(){
        for(Object obj:new ArrayList<>(level.loadedEntityList))if(obj instanceof EchoMob&&belongs((EchoMob)obj))
            level.removeEntity((EchoMob)obj);
    }
    @SuppressWarnings("unchecked")
    @Override void switchLevel(Transit destination,Point pad){
        level.playerEntities.remove(player);
        level=(WorldServer)((ForgeWorld)destination).level;
        player.worldObj=level;player.dimension=level.provider.dimensionId;
        p=new ForgeWorld.Visitor(player);
        level.playerEntities.add(player);
        move(pad);
    }
}
