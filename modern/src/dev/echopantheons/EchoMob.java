package dev.echopantheons;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class EchoMob extends PathfinderMob implements Battle.Fighter {
    static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    final Roster.Kind kind;
    final Battle battle;
    private final ServerBossEvent bar;
    private Player foe;
    private int lifetime,stun,sun;
    private boolean illusion;
    int actionStarted;

    public EchoMob(EntityType<? extends EchoMob> type,Level world,Roster.Kind def){
        super(type,world);
        kind=def;battle=new Battle(kind);
        bar=kind.elite?new ServerBossEvent(UUID.randomUUID(),getName(),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.NOTCHED_10):null;
        if(kind.elite)setPersistenceRequired();
        if(kind.flying)setNoGravity(true);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.65));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,8));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data){super.defineSynchedData(data);data.define(ACTION,0);}
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key); if(key==ACTION)actionStarted=tickCount;
    }
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);if(bar!=null&&!illusion)bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);if(bar!=null)bar.removePlayer(p);}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);out.putInt("EchoStep",battle.sequence());out.putInt("EchoSeals",battle.seals);
        out.putInt("EchoLife",lifetime);out.putBoolean("EchoClone",illusion);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);battle.restore(in.getIntOr("EchoStep",0),in.getIntOr("EchoSeals",0));
        lifetime=in.getIntOr("EchoLife",0);illusion=in.getBooleanOr("EchoClone",false);
    }
    private boolean valid(Player p){return p!=null&&p.level()==level()&&p.isAlive()&&!p.isSpectator()&&!p.isCreative()&&distanceToSqr(p)<1024;}
    @Override protected void customServerAiStep(ServerLevel world){
        super.customServerAiStep(world);
        if(lifetime>0&&--lifetime==0){discard();return;}
        if(bar!=null)bar.setProgress(getHealth()/getMaxHealth());
        if(kind.flying&&tickCount%4==0){
            Vec3 v=getDeltaMovement();
            boolean low=!world.getBlockState(blockPosition().below(2)).isAir();
            setDeltaMovement(v.x,low?.08:-.045,v.z);
        }
        if(illusion||kind.moves.length==0)return;
        if(kind.id.equals("mountain_troll")&&world.isBrightOutside()&&sky(this)){
            if(++sun>=100){sun=0;stun=60;}
        }else sun=0;
        if(stun>0&&!battle.busy()){stun--;getNavigation().stop();return;}
        if(!valid(foe))foe=null;
        if(foe==null&&(kind.temper.equals("hostile")||lifetime>0)&&tickCount%10==0)
            foe=world.getNearestPlayer(x(),y(),z(),kind.elite?28:14,true);
        boolean live=valid(foe);
        if(!battle.busy()&&!live){battle.idle();return;}
        boolean sees=live&&visible(foe);
        if(live&&!battle.busy()){
            getLookControl().setLookAt(foe,30,30);
            if(tickCount%10==0 && distanceToSqr(foe)>6)getNavigation().moveTo(foe,1.05);
        }
        battle.tick(this,sees&&distanceToSqr(foe)<(kind.elite?400:121),live?foe.getX():x(),live?foe.getZ():z());
        if(battle.busy())getNavigation().stop();
        if(battle.active())for(Player p:world.players())if(valid(p)){
            Vec3 look=p.getLookAngle();
            battle.affect(this,p,p.getUUID(),p.getX(),p.getY(),p.getZ(),look.x,look.z,p.onGround());
        }
    }
    @Override public boolean hurtServer(ServerLevel world,DamageSource source,float amount){
        if(illusion){discard();return true;}
        if(source.getEntity() instanceof Player p){
            if(!kind.temper.equals("passive"))foe=p;
            if(battle.guarding()&&battle.front(p.getX(),p.getZ())){
                if(battle.parry()&&distanceToSqr(p)<25)p.hurtServer(world,damageSources().mobAttack(this),7);
                return false;
            }
        }
        if(kind.hp>1000)amount*=1000f/kind.hp;
        if(battle.sealed())amount*=.2f;
        return super.hurtServer(world,source,stun>0?amount*1.25f:amount);
    }
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
        ItemStack stack=p.getItemInHand(hand);
        if(kind.temper.equals("hostile")||!stack.is(Items.WHEAT_SEEDS))return super.mobInteract(p,hand);
        if(!level().isClientSide()){
            if(!p.isCreative())stack.shrink(1);
            foe=null;heal(4);getNavigation().moveTo(p,1.0);marker(x(),y()+kind.height,z(),false);
        }
        return InteractionResult.SUCCESS;
    }
    public double x(){return getX();}public double y(){return getY();}public double z(){return getZ();}
    public double healthRatio(){return getHealth()/getMaxHealth();}
    public boolean visible(Object p){return hasLineOfSight((Entity)p);}
    public boolean sky(Object p){return level().canSeeSky(((Entity)p).blockPosition().above());}
    public void face(double a,double b){float yaw=(float)Math.toDegrees(Math.atan2(-a,b));setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);}
    public void move(double a,double b,boolean jump){
        double ax=a-x(),az=b-z(),length=Math.hypot(ax,az);
        if(length>24||!level().hasChunkAt(net.minecraft.core.BlockPos.containing(a,y(),b)))return;
        int n=(int)Math.ceil(length/.45);
        for(int i=1;i<=n;i++)if(!level().noCollision(this,getBoundingBox().move(ax*i/n,0,az*i/n)))return;
        snapTo(a,y(),b);if(jump)push(0,.35,0);
    }
    public void marker(double a,double b,double c,boolean active){
        ((ServerLevel)level()).sendParticles(active?ParticleTypes.CRIT:ParticleTypes.END_ROD,a,b,c,1,0,0,0,0);
    }
    public void signal(int action,int wind){
        if(action>=0)getEntityData().set(ACTION,action);
        if(action!=0)playSound(action>0?SoundEvents.AMETHYST_BLOCK_CHIME:SoundEvents.PLAYER_ATTACK_SWEEP,1,action>0?.6f:1f);
        if(bar!=null)bar.setName(action>0?getName().copy().append(" · "+kind.moves[action-1].name):getName());
    }
    public void summon(String type,double a,double b,int cap){
        EntityType<EchoMob> t=EchoFabric.TYPES.get(type);
        if(level().getEntitiesOfClass(EchoMob.class,getBoundingBox().inflate(32),e->e.getType()==t&&e.lifetime>0).size()>=cap)return;
        EchoMob child=t.create(level(),EntitySpawnReason.MOB_SUMMONED);if(child==null)return;
        child.snapTo(a,y(),b);child.lifetime=200;child.illusion=type.equals("loki");child.foe=foe;
        if(level().noCollision(child))level().addFreshEntity(child);
    }
    public void strike(Object player,Roster.Move m,double a,double b,int power){
        Player p=(Player)player;
        if(!p.hurtServer((ServerLevel)level(),damageSources().mobAttack(this),power))return;
        switch(m.effect){
            case "lift" -> p.push(0,.55,0);
            case "side","push" -> p.push(a*.61,.23,b*.61);
            case "pull" -> p.push(-a*.55,.08,-b*.55);
            case "drain" -> heal(1);
            case "venom" -> p.addEffect(new MobEffectInstance(MobEffects.POISON,50));
            case "blind","veil" -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,45));
            case "root","stone" -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,20,6));
            case "frost" -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,60,1));
            case "fire" -> p.igniteForSeconds(3);
        }
    }
    @Override protected void dropCustomDeathLoot(ServerLevel world,DamageSource src,boolean byPlayer){
        if(lifetime>0||illusion)return;
        super.dropCustomDeathLoot(world,src,byPlayer);
        if(byPlayer&&kind.elite)spawnAtLocation(world,new ItemStack(kind.chief?Items.NETHER_STAR:Items.AMETHYST_SHARD,kind.chief?1:3));
    }
}
