package dev.echopantheons;

import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.level.block.Blocks;

final class BookPackets {
    record Pulse(int sequence) implements CustomPacketPayload {
        static final Type<Pulse> ID=new Type<>(EchoFabric.id("pulse"));
        static final StreamCodec<RegistryFriendlyByteBuf,Pulse> CODEC=StreamCodec.of(
            (buf,v)->buf.writeInt(v.sequence),buf->new Pulse(buf.readInt()));
        public Type<Pulse> type(){return ID;}
    }
    record Click(int nonce,int index) implements CustomPacketPayload {
        static final Type<Click> ID=new Type<>(EchoFabric.id("choice"));
        static final StreamCodec<RegistryFriendlyByteBuf,Click> CODEC=StreamCodec.of(
            (buf,v)->{buf.writeInt(v.nonce);buf.writeInt(v.index);},buf->new Click(buf.readInt(),buf.readInt()));
        public Type<Click> type(){return ID;}
    }
    record Leaf(byte[] bytes) implements CustomPacketPayload {
        static final Type<Leaf> ID=new Type<>(EchoFabric.id("chronicle"));
        static final StreamCodec<RegistryFriendlyByteBuf,Leaf> CODEC=StreamCodec.of(
            (buf,v)->buf.writeByteArray(v.bytes),buf->new Leaf(buf.readByteArray(Page.LIMIT)));
        public Type<Leaf> type(){return ID;}
    }
    record Glimpse(byte[] data) implements CustomPacketPayload {
        static final Type<Glimpse> ID=new Type<>(EchoFabric.id("glimpse"));
        static final StreamCodec<RegistryFriendlyByteBuf,Glimpse> CODEC=StreamCodec.of(
            (buf,v)->buf.writeByteArray(v.data),buf->new Glimpse(buf.readByteArray(192)));
        public Type<Glimpse> type(){return ID;}
    }
    // A modded fake player can live in the level player list with a dummy
    // connection. It has no client to receive UI or tracking payloads.
    static boolean connected(ServerPlayer p){
        return p.connection!=null&&!(p instanceof net.fabricmc.fabric.api.entity.FakePlayer)
            &&p.connection.isAcceptingMessages();
    }
    static void honor(ServerPlayer p,boolean active){
        if(!connected(p))return;
        var update=new Glimpse(Honors.encode(p.getId(),active));
        ServerPlayNetworking.send(p,update);
        for(ServerPlayer other:PlayerLookup.tracking(p))if(other!=p&&connected(other))ServerPlayNetworking.send(other,update);
    }
    private static void track(net.minecraft.world.entity.Entity entity,ServerPlayer viewer,boolean start){
        if(entity instanceof ServerPlayer p&&p!=viewer&&connected(viewer)&&Honors.worn(new FabricWorld.Visitor(p).data())){
            ServerPlayNetworking.send(viewer,new Glimpse(Honors.encode(p.getId(),start)));
        }
    }
    static void show(ServerPlayer p,Flourish f){
        var message=new Glimpse(f.encode(p.getId()));
        for(ServerPlayer other:p.level().players())
            if(other.distanceToSqr(f.x,f.y,f.z)<=48*48&&connected(other))ServerPlayNetworking.send(other,message);
    }
    static void send(ServerPlayer p,Page page){
        if(connected(p))ServerPlayNetworking.send(p,new Leaf(page.encode()));
    }
    static void register(){
        PayloadTypeRegistry.serverboundPlay().register(Click.ID,Click.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Pulse.ID,Pulse.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Pulse.ID,(msg,ctx)->{
            ServerPlayer p=ctx.player();
            if(connected(p))CombatClock.answer(new FabricWorld.Visitor(p),msg.sequence,(int)p.level().getGameTime());
        });
        PayloadTypeRegistry.clientboundPlay().register(Glimpse.ID,Glimpse.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Leaf.ID,Leaf.CODEC);
        EntityTrackingEvents.START_TRACKING.register((entity,viewer)->track(entity,viewer,true));
        EntityTrackingEvents.STOP_TRACKING.register((entity,viewer)->track(entity,viewer,false));
        ServerPlayNetworking.registerGlobalReceiver(Click.ID,(msg,ctx)->{
            if(!connected(ctx.player()))return;
            FabricWorld.Visitor p=new FabricWorld.Visitor(ctx.player());
            Journal.click(p,msg.nonce,msg.index);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->
            new FabricWorld.Visitor(handler.player).logout());
        ServerLivingEntityEvents.AFTER_DEATH.register((entity,source)->{
            if(entity instanceof ServerPlayer p)Encounter.onDeath(new FabricWorld.Visitor(p));
        });
        UseEntityCallback.EVENT.register((player,world,hand,target,hit)->{
            if(hand!=InteractionHand.MAIN_HAND||player.isSpectator()||!player.isShiftKeyDown()
                ||!(target instanceof net.minecraft.world.entity.player.Player)
                ||!Aid.ITEM.equals(FabricContent.key(player.getMainHandItem())))return InteractionResult.PASS;
            if(player instanceof ServerPlayer healer&&target instanceof ServerPlayer ally)
                Aid.apply(new FabricWorld.Visitor(healer),new FabricWorld.Visitor(ally));
            return InteractionResult.SUCCESS;
        });
        UseItemCallback.EVENT.register((player,world,hand)->{
            if(world.dimension()==FabricWorld.RIFT&&player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BucketItem)
                return InteractionResult.FAIL;
            if(hand!=InteractionHand.MAIN_HAND||player.isSpectator())return InteractionResult.PASS;
            String id=FabricContent.key(player.getMainHandItem());
            if(!id.equals("pantheon_codex")&&!id.equals("dedication_tablet")&&!id.equals("copied_page"))return InteractionResult.PASS;
            if(player instanceof ServerPlayer p)Journal.use(new FabricWorld.Visitor(p));
            return InteractionResult.SUCCESS;
        });
        UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            if(world.dimension()==FabricWorld.RIFT&&!player.isSpectator()){
                if(hand==InteractionHand.MAIN_HAND){
                    if(player instanceof ServerPlayer p){
                        if(Journal.block(new FabricWorld.Visitor(p),FabricWorld.point(hit.getBlockPos())))return InteractionResult.SUCCESS;
                    }else if(world.getBlockState(hit.getBlockPos()).getBlock() instanceof FabricContent.ShrineBlock b&&!Furnishing.tile(b.def.id))
                        return InteractionResult.SUCCESS;
                }
                var item=player.getItemInHand(hand).getItem();
                if(item instanceof net.minecraft.world.item.BlockItem||item instanceof net.minecraft.world.item.BucketItem||
                    item==net.minecraft.world.item.Items.FLINT_AND_STEEL||item==net.minecraft.world.item.Items.FIRE_CHARGE)
                    return InteractionResult.FAIL;
                return InteractionResult.PASS;
            }
            if(hand!=InteractionHand.MAIN_HAND||player.isSpectator())return InteractionResult.PASS;
            var state=world.getBlockState(hit.getBlockPos());
            boolean fixture=state.getBlock() instanceof FabricContent.ShrineBlock;
            if(!fixture&&!state.is(Blocks.ANVIL)&&!state.is(Blocks.DAMAGED_ANVIL)&&!state.is(Blocks.CHIPPED_ANVIL))
                return InteractionResult.PASS;
            if(player instanceof ServerPlayer p){
                if(Journal.block(new FabricWorld.Visitor(p),FabricWorld.point(hit.getBlockPos())))return InteractionResult.SUCCESS;
            }else if(state.getBlock() instanceof FabricContent.ShrineBlock block){
                if(player.isShiftKeyDown()&&player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BlockItem)
                    return InteractionResult.PASS;
                if(!block.def.seed&&!block.def.cat.equals("tree"))return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.BEFORE.register((level,player,pos,state,blockEntity)->{
            if(level.dimension()==FabricWorld.RIFT)return false;
            if(!(player instanceof ServerPlayer p)||!(state.getBlock() instanceof FabricContent.ShrineBlock))return true;
            return Journal.allowBreak(new FabricWorld.Visitor(p),FabricWorld.point(pos));
        });
    }
}
