package dev.echopantheons;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.*;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.*;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import java.util.concurrent.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

public final class BookPackets {
    static final SimpleNetworkWrapper NET=NetworkRegistry.INSTANCE.newSimpleChannel("echo_codex");
    // Netty only enqueues bounded intents. All game access happens during END of the server tick.
    private static final ConcurrentMap<EntityPlayerMP,Click> PENDING=new ConcurrentHashMap<>();

    private static final ConcurrentMap<EntityPlayerMP,Integer> CLOCK=new ConcurrentHashMap<>();
    public static final class Pulse implements IMessage,IMessageHandler<Pulse,IMessage> {
        private int sequence;
        public Pulse(){}
        Pulse(int sequence){this.sequence=sequence;}
        public void toBytes(ByteBuf b){b.writeInt(sequence);}
        public void fromBytes(ByteBuf b){sequence=b.readInt();}
        public IMessage onMessage(Pulse msg,MessageContext ctx){
            CLOCK.putIfAbsent(ctx.getServerHandler().playerEntity,msg.sequence);
            return null;
        }
    }
    public static final class Click implements IMessage,IMessageHandler<Click,IMessage> {
        int nonce,index;
        public Click(){}
        Click(int n,int i){nonce=n;index=i;}
        public void toBytes(ByteBuf b){b.writeInt(nonce);b.writeInt(index);}
        public void fromBytes(ByteBuf b){nonce=b.readInt();index=b.readInt();}
        public IMessage onMessage(Click msg,MessageContext ctx){
            PENDING.put(ctx.getServerHandler().playerEntity,msg);
            return null;
        }
    }
    public static final class Leaf implements IMessage,IMessageHandler<Leaf,IMessage> {
        byte[] data;
        public Leaf(){}
        Leaf(Page page){data=page.encode();}
        public void toBytes(ByteBuf b){b.writeBytes(data);}
        public void fromBytes(ByteBuf b){
            int n=b.readableBytes();
            if(n<=0||n>Page.LIMIT)throw new IllegalArgumentException("Invalid journal packet");
            data=new byte[n];b.readBytes(data);
        }
        public IMessage onMessage(Leaf msg,MessageContext ctx){
            EchoForge.proxy.receive(Page.decode(msg.data));return null;
        }
    }
    public static final class Glimpse implements IMessage,IMessageHandler<Glimpse,IMessage> {
        byte[] data;
        public Glimpse(){}
        Glimpse(byte[] data){this.data=data;}
        public void toBytes(ByteBuf b){b.writeBytes(data);}
        public void fromBytes(ByteBuf b){
            if(b.readableBytes()<1||b.readableBytes()>192)throw new IllegalArgumentException("Invalid combat event");
            data=new byte[b.readableBytes()];b.readBytes(data);
        }
        public IMessage onMessage(Glimpse msg,MessageContext ctx){EchoForge.proxy.effect(msg.data);return null;}
    }
    static void honor(EntityPlayerMP p,boolean active){
        if(!connected(p))return;
        Glimpse update=new Glimpse(Honors.encode(p.getEntityId(),active));
        NET.sendTo(update,p);
        for(EntityPlayer other:p.getServerForPlayer().getEntityTracker().getTrackingPlayers(p))
            if(other!=p&&other instanceof EntityPlayerMP&&connected((EntityPlayerMP)other))NET.sendTo(update,(EntityPlayerMP)other);
    }
    private static void track(EntityPlayer observer,net.minecraft.entity.Entity entity,boolean start){
        if(!(entity instanceof EntityPlayerMP)||!(observer instanceof EntityPlayerMP)||observer==entity)return;
        EntityPlayerMP p=(EntityPlayerMP)entity,viewer=(EntityPlayerMP)observer;
        if(connected(viewer)&&Honors.worn(new ForgeWorld.Visitor(p).data()))
            NET.sendTo(new Glimpse(Honors.encode(p.getEntityId(),start)),viewer);
    }
    @SubscribeEvent public void watching(net.minecraftforge.event.entity.player.PlayerEvent.StartTracking e){
        track(e.entityPlayer,e.target,true);
    }
    @SubscribeEvent public void hidden(net.minecraftforge.event.entity.player.PlayerEvent.StopTracking e){
        track(e.entityPlayer,e.target,false);
    }
    static void show(EntityPlayerMP p,Flourish f){
        NET.sendToAllAround(new Glimpse(f.encode(p.getEntityId())),new NetworkRegistry.TargetPoint(p.dimension,f.x,f.y,f.z,48));
    }
    // A player's death can finish after the channel closes. Keep the
    // inventory transaction independent of the UI transport.
    static boolean participant(EntityPlayerMP p){
        return p!=null&&p.playerNetServerHandler!=null&&!(p instanceof net.minecraftforge.common.util.FakePlayer);
    }
    static boolean connected(EntityPlayerMP p){
        return participant(p)&&p.playerNetServerHandler.netManager!=null
            &&p.playerNetServerHandler.netManager.isChannelOpen();
    }
    static void send(EntityPlayerMP p,Page page){if(connected(p))NET.sendTo(new Leaf(page),p);}
    static void register(){
        NET.registerMessage(Pulse.class,Pulse.class,4,Side.SERVER);
        NET.registerMessage(Glimpse.class,Glimpse.class,3,Side.CLIENT);
        NET.registerMessage(Click.class,Click.class,0,Side.SERVER);
        NET.registerMessage(Leaf.class,Leaf.class,1,Side.CLIENT);
        BookPackets receiver=new BookPackets();
        FMLCommonHandler.instance().bus().register(receiver);
        MinecraftForge.EVENT_BUS.register(receiver);
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Passages.end(new ForgeWorld(net.minecraftforge.common.DimensionManager.getWorld(0)));
        ForgeContent.Portable.placements.clear();
        if(!CLOCK.isEmpty())CLOCK.forEach((p,seq)->{
            if(CLOCK.remove(p,seq)&&connected(p)&&p.worldObj!=null&&p.worldObj.playerEntities.contains(p))
                CombatClock.answer(new ForgeWorld.Visitor(p),seq,(int)p.worldObj.getTotalWorldTime());
        });
        if(PENDING.isEmpty())return;
        PENDING.forEach((p,msg)->{
            if(PENDING.remove(p,msg)&&connected(p)&&!p.isDead&&p.worldObj!=null&&p.worldObj.playerEntities.contains(p))
                Journal.click(new ForgeWorld.Visitor(p),msg.nonce,msg.index);
        });
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.player instanceof EntityPlayerMP){
            EntityPlayerMP p=(EntityPlayerMP)event.player;
            PENDING.remove(p);CLOCK.remove(p);
            new ForgeWorld.Visitor(p).logout();
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void death(LivingDeathEvent event){
        if(event.entityLiving instanceof EntityPlayerMP){
            ForgeWorld.Visitor self=new ForgeWorld.Visitor((EntityPlayerMP)event.entityLiving);
            Encounter.onDeath(self);
            Protection.died(self);
            self.logout();
        }
    }
    // Respect grave mods which already handled or cancelled the drops. Only
    // remove the stacks that made it into the personal cache intact.
    @SubscribeEvent(priority=EventPriority.LOWEST) public void drops(net.minecraftforge.event.entity.player.PlayerDropsEvent e){
        if(!(e.entityPlayer instanceof EntityPlayerMP)||!(e.entityPlayer.worldObj.provider instanceof RiftSpace))return;
        EntityPlayerMP p=(EntityPlayerMP)e.entityPlayer;
        if(!participant(p))return;
        ForgeWorld.Visitor self=new ForgeWorld.Visitor(p);
        if(!Recovery.accepts(self))return;
        int n=Recovery.count(self.data());
        e.drops.removeIf(item->!item.isDead&&self.store(item.getEntityItem()));
        // The carried stack and the four crafting inputs drop later, on
        // container close, outside PlayerDropsEvent. Never take the result.
        if(self.store(p.inventory.getItemStack()))p.inventory.setItemStack(null);
        if(p.openContainer instanceof net.minecraft.inventory.ContainerPlayer){
            net.minecraft.inventory.ContainerPlayer menu=(net.minecraft.inventory.ContainerPlayer)p.openContainer;
            for(int i=0;i<menu.craftMatrix.getSizeInventory();i++){
                if(self.store(menu.craftMatrix.getStackInSlot(i))){
                    menu.craftMatrix.getStackInSlotOnClosing(i);
                    menu.craftResult.setInventorySlotContents(0,null);
                }
            }
        }
        if(connected(p)&&Recovery.count(self.data())>n)self.notice(self.tr("§bВещи в сундуке возврата • J → Награды","§bItems in your return chest • J → Rewards"));
    }
    @SubscribeEvent public void building(BlockEvent.PlaceEvent e){
        if(e.world.provider instanceof RiftSpace)e.setCanceled(true);
    }
    @SubscribeEvent public void bucket(net.minecraftforge.event.entity.player.FillBucketEvent e){
        if(e.world.provider instanceof RiftSpace)e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void breaking(BlockEvent.BreakEvent e){
        if(e.world.provider instanceof RiftSpace){e.setCanceled(true);return;}
        if(e.world.isRemote||!(e.getPlayer() instanceof EntityPlayerMP)||!(e.block instanceof ForgeContent.ShrineBlock))return;
        if(!Journal.allowBreak(new ForgeWorld.Visitor((EntityPlayerMP)e.getPlayer()),new Point(e.x,e.y,e.z)))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void use(PlayerInteractEvent e){
        if(e.action!=PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK||e.world.isRemote||!(e.entityPlayer instanceof EntityPlayerMP)
                ||e.useBlock==Event.Result.DENY)return;
        net.minecraft.block.Block block=e.world.getBlock(e.x,e.y,e.z);
        if(e.world.provider instanceof RiftSpace){
            if(new ForgeWorld.Visitor((EntityPlayerMP)e.entityPlayer).interactAt(new Point(e.x,e.y,e.z))){
                e.useBlock=Event.Result.DENY;e.useItem=Event.Result.DENY;
            }else if(e.entityPlayer.getHeldItem()!=null){
                net.minecraft.item.Item item=e.entityPlayer.getHeldItem().getItem();
                if(item instanceof net.minecraft.item.ItemBlock||item instanceof net.minecraft.item.ItemBucket||
                   item==net.minecraft.init.Items.flint_and_steel||item==net.minecraft.init.Items.fire_charge)e.setCanceled(true);
            }
            return;
        }
        if(block!=Blocks.anvil&&!(block instanceof ForgeContent.ShrineBlock))return;
        if(new ForgeWorld.Visitor((EntityPlayerMP)e.entityPlayer).interactAt(new Point(e.x,e.y,e.z))){
            e.useBlock=Event.Result.DENY;e.useItem=Event.Result.DENY;
        }
    }
}
