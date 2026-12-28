package dev.echopantheons;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

final class FabricCampaign extends CampaignCheck {
    private final ServerLevel base;
    private ServerLevel level;
    private ServerPlayer player;
    FabricCampaign(ServerLevel base){
        super(new FabricWorld.Visitor(FakePlayer.get(base,new GameProfile(UUID.randomUUID(),"EchoFixture"))),
            new FabricWorkbench(base));
        this.base=level=base;
        player=((FabricWorld.Visitor)p).player;
    }
    void verify(){
        level.players().add(player);
        long before=root.now(),clock=root.clock();
        try{run();}
        finally{
            level.players().remove(player);
            time(before);clock(clock);
            base.setRainLevel(0);base.setThunderLevel(0);
        }
    }
    @Override void checkFitting(Point at,Monument.Block part){
        var state=base.getBlockState(FabricWorld.pos(at));
        check(root.at(at).equals(part.id),"wrong block "+part.id);
        if(part.id.endsWith("_stairs")){
            var high=state.getValue(StairBlock.FACING);
            int dir=high.getStepX()>0?0:high.getStepX()<0?1:high.getStepZ()>0?2:3;
            int up=state.getValue(StairBlock.HALF)==Half.TOP?4:0;
            check((dir|up)==part.mode,"stair orientation "+part.id);
        }else check(state.getValue(SlabBlock.TYPE)==(part.mode==8?SlabType.TOP:SlabType.BOTTOM),"slab height "+part.id);
    }
    @Override void load(Transit w,Point center){
        ServerLevel next=((FabricWorld)w).level;
        // SERVER_STARTED runs before the first normal tick. Waiting only
        // for terrain leaves the new dimension's entity sections hidden.
        ChunkPos middle=ChunkPos.containing(FabricWorld.pos(center));
        var ring=next.getChunkSource().addTicketAndLoadWithRadius(TicketType.PORTAL,middle,FabricWorld.ticketRadius(1));
        long limit=System.nanoTime()+(DistrictCheck.requested()?60_000_000_000L:15_000_000_000L);
        next.getServer().managedBlock(()->{
            next.getEntityManager().processPendingLoads();
            return ring.isDone()&&Observatory.ready(w,center)||System.nanoTime()>limit;
        });
        check(ring.isDone()&&!ring.isCompletedExceptionally()&&Observatory.ready(w,center),
              "unticked arena "+center);
    }
    @Override void loadArea(Point center){load(root,center);}
    @Override void stock(Point at,Monument plan){
        var box=(net.minecraft.world.level.block.entity.ChestBlockEntity)base.getBlockEntity(FabricWorld.pos(at));
        var found=new java.util.TreeMap<String,Integer>();
        for(int i=0;i<box.getContainerSize();i++){
            var stack=box.getItem(i);
            if(!stack.isEmpty())found.merge(FabricContent.key(stack),stack.getCount(),Integer::sum);
        }
        check(found.equals(plan.supplies),"supplies "+found+" vs "+plan.supplies);
    }
    @Override void time(long t){((ServerLevelData)base.getLevelData()).setGameTime(t);}
    private void clock(long t){
        var overworld=base.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
        base.clockManager().setTotalTicks(overworld,t);
    }
    @Override void weather(Content.Rite r){
        clock(Ritual.start(r)+10);
        base.setRainLevel(r.has("rain")||r.has("storm")?1:0);
        base.setThunderLevel(r.has("storm")?1:0);
    }
    @Override void move(Point q){
        player.snapTo(q.x+.5,q.y+.01,q.z+.5);player.setYRot(0);player.setXRot(0);
        player.setDeltaMovement(Vec3.ZERO);
    }
    @Override void arrange(Point q){
        mob.snapTo(q.x+.5,q.y+.01,q.z+.5);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.halt();
    }
    void restart(){
        player=vulnerable(new GameProfile(RestartCheck.PLAYER,"EchoReturn"));
        p=new FabricWorld.Visitor(player);
        level.players().add(player);
        try{new RestartCheck(this).verify();}
        finally{level.players().remove(player);}
    }
    @Override void footing(boolean grounded){player.setOnGround(grounded);}
    @Override EchoMob extra(String id,Point q){
        var actor=EchoFabric.TYPES.get(id).create(level,net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        check(actor!=null,"create "+id);
        actor.snapTo(q.x+.5,q.y+.01,q.z+.5);
        check(attach(actor),"spawn "+id);
        return actor;
    }
    @Override void remove(EchoMob actor){actor.discard();}
    @Override void crouch(boolean value){player.setShiftKeyDown(value);}
    @Override void select(int slot){
        var bag=player.getInventory();
        var old=bag.getItem(0);bag.setItem(0,bag.getItem(slot));bag.setItem(slot,old);
        bag.setSelectedSlot(0);
    }
    @Override void signedBook(int slot){
        var book=player.getInventory().getItem(slot);
        Filterable<Component> page=Filterable.passThrough(Component.literal("A single page"));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT,new WrittenBookContent(
            Filterable.passThrough("To Odin"),"EchoFixture",0,List.of(page),true));
        var bound=book.copy();FabricContent.tag(bound,"protected");
        check(FabricContent.precious(bound),"signed book with a protected tag");
    }
    @Override void locate(String token){
        mob=null;
        for(var e:level.getAllEntities())if(e instanceof EchoMob boss&&boss.life.token.equals(token)){
            check(mob==null,"duplicate mob");mob=boss;
        }
    }
    @Override Hero invite(Point q){
        var guest=FakePlayer.get(level,new GameProfile(UUID.randomUUID(),"EchoMedic"));
        guest.snapTo(q.x+.5,q.y+.01,q.z+.5);
        guest.setShiftKeyDown(true);
        level.players().add(guest);
        return new FabricWorld.Visitor(guest);
    }
    @Override void bandage(Hero from){
        var result=UseEntityCallback.EVENT.invoker().interact(((FabricWorld.Visitor)from).player,level,
            InteractionHand.MAIN_HAND,player,new EntityHitResult(player,player.position()));
        check(result==InteractionResult.SUCCESS,"Fabric ally interaction");
    }
    @Override void dismiss(Hero guest){level.players().remove(((FabricWorld.Visitor)guest).player);}
    @Override void tickMob(){mob.tickCount++;mob.tick();}
    @Override int gatheringReport(){return mob.getEntityData().get(EchoMob.REPORT);}
    @Override int gatheringTime(){return (int)mob.level().getGameTime()-mob.getEntityData().get(EchoMob.START);}
    @Override float gatheringAim(){return mob.getEntityData().get(EchoMob.AIM);}
    @Override void targetTick(boolean reset){
        if(reset)player.removeAllEffects();
        player.damageCooldownTime=reset?0:Math.max(0,player.damageCooldownTime-1);
    }
    private void navigation(){
        var actor=extra("draugr_warrior",ALTAR);
        try{
            actor.setOnGround(true);
            var walk=actor.getGoalSelector().getAvailableGoals().stream()
                .map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal)
                .filter(net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal.class::isInstance)
                .findFirst().orElseThrow();
            actor.getRandom().setSeed(710);
            for(int i=0;i<2;i++){
                for(int n=0;n<8192&&actor.getNavigation().isDone();n++)if(walk.canUse())walk.start();
                check(!actor.getNavigation().isDone()&&walk.canContinueToUse(),"missing patrol path");
                actor.still=1;
                check(!walk.canContinueToUse(),"idle walk interrupted forced pause");
                if(i==1)actor.walk(16.5,ALTAR.y,8.5,1.08);
                walk.stop();
                check(actor.getNavigation().isDone()==(i==0),"patrol erased wrong path "+i);
                actor.still=0;
            }
            actor.halt();
            System.out.println("ECHO_CAMPAIGN_NAVIGATION_PASS Fabric stopped idle path and kept replacement");
        }finally{remove(actor);}
    }
    private ServerPlayer vulnerable(GameProfile profile){
        return new FakePlayer(level,profile){
            @Override public boolean isInvulnerableTo(ServerLevel w,net.minecraft.world.damagesource.DamageSource source){
                return false;
            }
        };
    }
    private void doublePlants(){
        Point lower=ALTAR.plus(7,3,7),upper=lower.plus(0,1,0),soil=lower.plus(0,-1,0);
        var pos=FabricWorld.pos(lower);
        var box=new AABB(lower.x-1,lower.y-1,lower.z-1,lower.x+2,lower.y+3,lower.z+2);
        check(base.getEntitiesOfClass(ItemEntity.class,box).isEmpty(),"plant fixture obstructed");
        check(root.place(soil,"dirt",0),"plant soil");
        // Positive control. The ordinary path must still update its
        // neighbour and drop the rose when its upper half is removed.
        DoublePlantBlock.placeAt(base,Blocks.ROSE_BUSH.defaultBlockState(),pos,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
        check(root.place(upper,"air",0),"ordinary removal");
        var loose=base.getEntitiesOfClass(ItemEntity.class,box);
        check(root.at(lower).equals("air")&&loose.size()==1&&loose.get(0).getItem().getItem()==Blocks.ROSE_BUSH.asItem(),
            "ordinary flower drop");
        loose.get(0).discard();
        int n=0;
        for(var plant:List.of(Blocks.ROSE_BUSH,Blocks.PEONY,Blocks.LILAC,Blocks.SUNFLOWER)){
            DoublePlantBlock.placeAt(base,plant.defaultBlockState(),pos,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            check(base.getBlockState(pos.above()).getBlock()==plant,"missing upper half");
            String material=new String[]{"air","stone_bricks","oak_stairs","oak_slab"}[n++];
            check(root.decorate(upper,material,0)&&root.at(upper).equals(material),"replace upper "+material);
            check(base.getBlockState(pos).getBlock()==plant,"lower half broke before the next write");
            check(root.decorate(lower,"oak_planks",0)&&root.at(lower).equals("oak_planks"),"lower half");
            check(base.getEntitiesOfClass(ItemEntity.class,box).isEmpty(),"loose plants on the shrine floor");
            root.place(upper,"air",0);root.place(lower,"air",0);
        }
        root.place(soil,"air",0);
        System.out.println("ECHO_CAMPAIGN_PLANTS_PASS "+n+" tall flowers, ordinary drop retained");
    }
    @Override void exercises(){
        doublePlants();
        Hero saved=p;
        ServerPlayer previous=player;
        player=vulnerable(new GameProfile(UUID.randomUUID(),"EchoTarget"));
        p=new FabricWorld.Visitor(player);
        level.players().remove(previous);
        level.players().add(player);
        try{
            navigation();
            new MoveCheck(this).run();
        }finally{
            level.players().remove(player);
            level.players().add(previous);
            p=saved;player=previous;
        }
    }
    @Override void transmission(MoveCheck check){
        var data=mob.getEntityData();
        check.watch(data.get(EchoMob.ACTION),data.get(EchoMob.START),data.get(EchoMob.PATTERN));
    }
    @Override boolean attach(EchoMob actor){return level.addFreshEntity(actor);}
    @Override EchoMob snapshot(){
        var problems=new net.minecraft.util.ProblemReporter.Collector();
        var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(problems,level.registryAccess());
        mob.saveWithoutId(out);
        var copy=EchoFabric.TYPES.get(mob.kind.id).create(level,net.minecraft.world.entity.EntitySpawnReason.LOAD);
        check(copy!=null,"creating restored "+mob.kind.id);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(problems,level.registryAccess(),out.buildResult()));
        check(!problems.hasAnyProblems(),problems.getReport());
        return copy;
    }
    @Override void hit(float damage){mob.hurtServer(level,player.damageSources().playerAttack(player),damage);}
    @Override void cleanEntities(){
        var cleanup=new ArrayList<EchoMob>();
        for(var e:level.getAllEntities())if(e instanceof EchoMob boss&&belongs(boss))cleanup.add(boss);
        cleanup.forEach(EchoMob::discard);
    }
    @Override void switchLevel(Transit destination,Point pad){
        level.players().remove(player);
        level=((FabricWorld)destination).level;
        var next=FakePlayer.get(level,player.getGameProfile());
        for(int i=0;i<36;i++)next.getInventory().setItem(i,player.getInventory().removeItemNoUpdate(i));
        player=next;
        p=new FabricWorld.Visitor(player);
        level.players().add(player);
        move(pad);
    }
}
