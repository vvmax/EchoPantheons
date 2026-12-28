package dev.echopantheons;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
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

public final class EchoMob extends PathfinderMob implements Battle.Fighter,Life.Body,Instinct.Local {
    final Life life=new Life();
    private FabricWorld realm;
    private FabricWorld world(){
        if(realm==null||realm.level!=level())realm=new FabricWorld((ServerLevel)level());
        return realm;
    }
    private static Pilgrim visitor(Entity entity){
        return entity instanceof ServerPlayer p?new FabricWorld.Visitor(p):null;
    }
    private boolean receivingHit;
    @Override public void setHealth(float next){
        if(receivingHit&&battle.finale!=null)next=Finale.clamp(life.fight,next,getMaxHealth());
        super.setHealth(next);
    }
    private boolean oriented;
    void gather(Pilgrim caller){
        face(caller.x()-x(),caller.z()-z());
        getEntityData().set(REPORT,BattleReport.gathering(kind));
        gathering(0);
    }
    private void gathering(int elapsed){
        if(!oriented){
            oriented=true;
            getEntityData().set(AIM,getYRot());
        }
        getEntityData().set(START,(int)level().getGameTime()-elapsed);
    }
    @Override public float nativeHealth(){return getHealth();}
    @Override public float nativeLimit(){return getMaxHealth();}
    @Override public void applyHealth(float value){setHealth(value);}
    @Override public void baseHealth(double health){
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(health);
    }
    public void recall(Point origin){
        if(!world().loaded(origin))return;
        snapTo(origin.x+.5,origin.y+1.05,origin.z+.5);
        setDeltaMovement(Vec3.ZERO);
        instinct.forget();battle.cancel(this);
    }
    static final EntityDataAccessor<Integer> REPORT=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> FOCUS=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<String> NOTICE=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.STRING);
    static final EntityDataAccessor<String> PATTERN=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.STRING);
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damage){return null;}
    @Override protected SoundEvent getDeathSound(){return null;}
    @Override public void tick(){
        super.tick();
        if(kind.elite&&!level().isClientSide()&&!illusion){
            getEntityData().set(REPORT,BattleReport.info(life,battle));
            getEntityData().set(FOCUS,BattleReport.focus(life,foe==null?-1:foe.getId()));
        }
        if(level().isClientSide()&&(kind.flying||kind.aquatic))animateMotion();
        if(level().isClientSide()){
            int start=getEntityData().get(START);
            Traces.Frame frame=Traces.CLIENT.watch(level(),getId(),kind,start,getEntityData().get(PATTERN));
            Cue c=frame==null?null:frame.cue;
            if(frame!=null)start=frame.start;
            int now=(int)level().getGameTime();
            performance.tick(kind,start,now,c);
            if(kind.elite){
                if(gauge==null)gauge=new BossGauge.View();
                gauge.offer(BossGauge.CLIENT,level(),kind,getId(),getEntityData().get(REPORT),getEntityData().get(FOCUS),
                    getEntityData().get(NOTICE),mode(),start,now,c,getX(),getY(),getZ(),getHealth(),getMaxHealth());
            }
            if(!isSilent()){
                if(voice==null)voice=new Voice(Soundscape.CLIENT,getId());
                voice.tick(kind,now,start,c,hurtTime,getHealth()<=0?1:deathTime,getEntityData().get(GESTURE),mode(),getX(),getY(),getZ());
            }
        }
    }
    static final EntityDataAccessor<Integer> GESTURE=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> MODE=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> START=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> AIM=SynchedEntityData.defineId(EchoMob.class,EntityDataSerializers.FLOAT);
    final Roster.Kind kind;
    final Battle battle;
    private Player foe;
    private int lifetime;
    private boolean illusion;

    public EchoMob(EntityType<? extends EchoMob> type,Level world,Roster.Kind def){
        super(type,world);
        kind=def;battle=new Battle(kind);
        if(kind.elite)setPersistenceRequired();
        if(kind.flying)setNoGravity(true);
    }
    @Override public void travel(Vec3 input){
        if(!level().isClientSide()&&kind.aquatic&&instinct.wet()){
            move(MoverType.SELF,getDeltaMovement());
            setDeltaMovement(Vec3.ZERO);
            fallDistance=0;
        }else super.travel(input);
    }
    private boolean wandering;
    private boolean strolling(){return kind!=null&&instinct.stroll(this,battle,foe!=null,still);}
    private boolean watching(){return kind!=null&&instinct.freeLook(this,battle,foe!=null,still);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this){
            @Override public boolean canUse(){return (kind==null||!kind.flying&&!kind.aquatic||isInLava())&&super.canUse();}
        });
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.65){
            @Override public boolean canUse(){return strolling()&&super.canUse();}
            @Override public boolean canContinueToUse(){return strolling()&&super.canContinueToUse();}
            @Override public void start(){super.start();wandering=true;}
            @Override public void stop(){
                // RandomStrollGoal.stop clears navigation, including a newer
                // path selected by customServerAiStep on the preceding tick.
                if(wandering)super.stop();
                wandering=false;
            }
        });
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,8){
            @Override public boolean canUse(){return watching()&&super.canUse();}
            @Override public boolean canContinueToUse(){return watching()&&super.canContinueToUse();}
        });
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data){super.defineSynchedData(data);data.define(MODE,0);data.define(GESTURE,0);data.define(ACTION,0);
        data.define(REPORT,0);data.define(FOCUS,-1);data.define(NOTICE,"");
        data.define(PATTERN,"");data.define(START,0);data.define(AIM,0f);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        life.saved();
        out.putBoolean("EchoHerd",life.herd);
        out.putString("EchoAttack",battle.save());out.putString("EchoParent",life.parent);
        out.putString("EchoRaid",life.token);out.putString("EchoMaster",life.master);
        out.putLong("EchoDay",life.marketDay);out.putLong("EchoSales",life.sales);
        if(life.home!=null){
            out.putString("EchoHome",life.home.toString());
            out.putInt("EchoRoom",life.room);out.putString("EchoTicket",life.ticket);
        }
        out.putInt("EchoStep",battle.sequence());out.putInt("EchoSeals",battle.seals);
        out.putInt("EchoStill",still);out.putInt("EchoLife",lifetime);out.putBoolean("EchoClone",illusion);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        life.parent=in.getStringOr("EchoParent","");life.token=in.getStringOr("EchoRaid","");life.master=in.getStringOr("EchoMaster","");
        life.marketDay=in.getLongOr("EchoDay",0);life.sales=in.getLongOr("EchoSales",0);
        String home=in.getStringOr("EchoHome","");if(!home.isEmpty())
            life.lodge(Point.parse(home),in.getIntOr("EchoRoom",-1),in.getStringOr("EchoTicket",""));
        battle.load(in.getStringOr("EchoAttack",""),in.getIntOr("EchoStep",0),in.getIntOr("EchoSeals",0));
        illusion=in.getBooleanOr("EchoClone",false)&&!life.linked();
        lifetime=life.restoredLifetime(in.getIntOr("EchoLife",0),illusion);
        boolean alpha=in.getIntOr("EchoStep",-1)>=0&&in.getStringOr("EchoAttack","").isEmpty();
        if(alpha&&kind.aquatic){
            var speed=getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if(speed!=null&&Math.abs(speed.getBaseValue()-kind.speed)<.000001)speed.setBaseValue(Swim.land(kind));
        }
        if(life.helper()&&kind.id.equals("forest_lesser")&&in.getBooleanOr("EchoHerd",false))life.herd=true;
        still=Math.min(240,in.getIntOr("EchoStill",0));
        if(kind.id.equals(Retinue.GUARD)&&(lifetime<0||alpha))setNoGravity(false);
        battle.illusion(illusion);state(battle.state());
    }
    int still;
    boolean enemy(Player p){
        if(!(kind.temper.equals("hostile")||kind.elite||lifetime>0||foe==p&&!Market.social(kind)))return false;
        return !life.linked()&&life.master.isEmpty()||life.targetable(visitor(p));
    }
    private boolean distracted(Player p){
        if(p==null||kind.elite||life.helper()||lifetime>0)return false;
        FabricWorld w=world();
        return instinct.distract(w,this,battle,tickCount,w.archive().profile(p.getUUID()).effects);
    }
    private boolean valid(Player p){return p!=null&&p.level()==level()&&p.isAlive()&&!p.isSpectator()&&!p.isCreative()&&distanceToSqr(p)<1024&&life.target(p.getUUID(),p.getX(),p.getY(),p.getZ());}
    @Override protected void customServerAiStep(ServerLevel world){
        super.customServerAiStep(world);
        if(lifetime>0&&--lifetime==0){discard();return;}
        Encounter.State state=life.tick(world(),kind,this);
        if(state==Encounter.State.CLOSED){discard();return;}
        if(state==Encounter.State.PREPARING)gathering(life.fight.openingTick());
        if(battle.finale!=null&&state==Encounter.State.READY){
            int stage=battle.finale.pulse(battle,this);
            if(stage!=0){
                halt();
                if(stage>0){
                    life.finish(world(),this,null);
                    int xp=life.exp(kind);
                    if(xp>0&&world.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS))
                        ExperienceOrb.award(world,position(),xp);
                    discard();
                }
                return;
            }
        }
        if(kind.elite&&tickCount%10==0&&!battle.busy()&&!battle.staggered()&&!battle.sealed()&&(battle.finale==null||!battle.weakened()))
            caption(battle.condition(life.fight,world().now()));
        if(state!=Encounter.State.READY){getNavigation().stop();return;}
        if((tickCount+getId())%20==0)scan(0);
        if((foe!=null&&!valid(foe))||(!instinct.territorial()&&!kind.elite&&lifetime==0&&kind.temper.equals("neutral"))){
            foe=null;instinct.forget();
        }
        if(instinct.patrol(world(),this,battle.busy(),tickCount)){
            if(!instinct.territorial()){foe=null;instinct.forget();}
            battle.idle();return;
        }
        if(battle.pause(this)){halt();return;}
        if(still>0){still--;halt();return;}
        if(illusion&&kind.id.equals("leshy")){halt();return;}
        if(kind.moves.length==0){
            if(kind.flying)instinct.flight(world(),this,battle,tickCount,false,0,0,0);
            return;
        }
        if(instinct.followLure(world(),this,battle,tickCount)){battle.idle();return;}
        boolean busy=battle.busy(),stationed=life.attend(world(),this,busy);
        if(!busy&&foe!=null&&(stationed&&tickCount%10==0||!perceive(foe)))foe=null;
        if(!busy&&foe==null&&(life.linked()||kind.temper.equals("hostile")||lifetime>0)&&tickCount%10==0){
            int sight=instinct.sight(kind);
            double best=sight*sight;
            for(Player candidate:world.players()){
                double d=distanceToSqr(candidate);
                if(d<=best&&valid(candidate)&&perceive(candidate)){foe=candidate;best=d;}
            }
        }
        if(!busy&&distracted(foe)){foe=null;battle.idle();return;}
        boolean sees=!busy&&foe!=null;
        if(sees)instinct.spotted(foe.getX(),foe.getY(),foe.getZ(),tickCount);
        boolean live=sees||!busy&&!stationed&&instinct.seek(world(),this,tickCount);
        double tx=instinct.goalX(),ty=instinct.goalY(),tz=instinct.goalZ();
        if(kind.flying)instinct.flight(world(),this,battle,tickCount,live,tx,ty,tz);
        else if(kind.aquatic)instinct.swim(world(),this,battle,tickCount,live,stationed,tx,ty,tz);
        if(!busy&&!live){battle.idle();return;}
        if(!kind.flying&&!instinct.wet()&&live&&!stationed&&!battle.sealed()&&(!kind.elite||!battle.quiet())&&!battle.restingGuard()){
            if(sees)getLookControl().setLookAt(foe,30,30);
            Footwork.Step step=instinct.feet.approach(world(),this,tx,ty,tz,sees,tickCount);
            if(step==Footwork.Step.RETREAT){battle.idle();return;}
            if(step==Footwork.Step.APPROACH)
                instinct.feet.route(route(tx,ty,tz,instinct.speed(kind,healthRatio())),tickCount);
        }
        battle.tick(this,sees&&distanceToSqr(foe)<(kind.elite?784:400),live?tx:x(),live?tz:z());
        if(battle.busy()){
            instinct.feet.reset();
            if(kind.flying||instinct.wet())glide(0,0,0);
        }
        battle.publish(this);
        if(battle.busy()||battle.sealed()||kind.elite&&battle.quiet()||battle.restingGuard())getNavigation().stop();
        if(battle.checking())for(Player p:world.players())if(valid(p)){
            Vec3 look=p.getLookAngle();
            battle.consider(this,p,p.getUUID(),p.getX(),p.getY(),p.getZ(),look.x,look.z,p.onGround());
        }
        battle.resolveShots(this);
    }
    @Override public boolean hurtServer(ServerLevel world,DamageSource source,float amount){
        if(source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
            ||source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)){
            life.cancel(world(),this);discard();return true;
        }
        if(!(amount>0)||!Float.isFinite(amount))return false;
        Hero attacker=hero(source.getEntity());
        if(illusion){
            if(!life.shatter(world(),kind,this,attacker,amount))return false;
            if(kind.id.equals("loki"))for(EchoMob parent:neighbors(32)){
                if(parent.kind==kind&&parent.uid().equals(life.parent)){
                    parent.battle.lostCopy(parent,identity());
                    break;
                }
            }
            discard();return true;
        }
        if(!life.admit(world(),kind,this,attacker))return false;
        if(source.getEntity() instanceof Player p){
            instinct.recoil(this,p.getX(),p.getZ());
            if(!kind.temper.equals("passive"))foe=p;
            if(battle.defend(this,p,attacker))return false;
        }
        if(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow&&battle.arrow(this)){
            arrow.discard();return false;
        }
        int category=source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)?2:source.getDirectEntity()==source.getEntity()?1:0;
        amount=life.admittedHit(world(),this,battle,attacker,amount,category);
        if(amount<=0)return false;
        boolean result;
        receivingHit=true;
        try{result=super.hurtServer(world,source,amount);}
        finally{receivingHit=false;life.applied(this);}
        if(result&&source.getEntity() instanceof Player)battle.wounded(this,attacker,category);
        return result;
    }
    @Override protected void checkFallDamage(boolean ground,net.minecraft.world.level.block.state.BlockState surface,net.minecraft.core.BlockPos at){
        if(ground&&kind!=null&&kind.id.equals("polevik")&&surface.is(net.minecraft.world.level.block.Blocks.FARMLAND))
            surface=net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        super.checkFallDamage(ground,surface,at);
    }
    @Override public boolean canBreatheUnderwater(){
        return kind!=null&&kind.aquatic||super.canBreatheUnderwater();
    }
    private final Instinct instinct=new Instinct();
    private float spread,previous;
    private void animateMotion(){
        previous=spread;
        if((mode()&(Flight.AIR|Swim.WATER))!=0)spread=Math.min(1,spread+.17f);
        else spread=Math.max(0,spread-.125f);
    }
    float motionBlend(float dt){return previous+(spread-previous)*dt;}
    @Override public Roster.Kind species(){return kind;}
    @Override public Life life(){return life;}
    @Override public boolean near(Pilgrim p){
        if(!(p instanceof FabricWorld.Visitor)||foe!=null||lifetime>0||!isAlive())return false;
        Player v=((FabricWorld.Visitor)p).player;
        return v.level()==level()&&distanceToSqr(v)<=9&&visible(v);
    }
    final Performance performance=new Performance();
    private Voice voice;
    private BossGauge.View gauge;
    private void signalGesture(int slot){
        getEntityData().set(GESTURE,Performance.signal(level().getGameTime(),slot));
    }
    @Override public void present(Pilgrim p){
        instinct.trade(this,p);signalGesture(Performance.HELLO);
    }
    @Override public void receive(Pilgrim p,boolean guide){
        instinct.trade(this,p);signalGesture(guide?Performance.GUIDE:Performance.ACCEPT);
    }
    @Override public void lead(Point destination){instinct.lead(destination);}
    @Override public void halt(){getNavigation().stop();}
    private boolean route(double a,double h,double b,double speed){
        wandering=false;
        return getNavigation().moveTo(a,h,b,speed);
    }
    @Override public void walk(double a,double h,double b,double speed){
        if(world().ready((int)Math.floor(a),(int)Math.floor(b)))route(a,h,b,speed);
    }
    @Override public void motionChanged(){state(battle.state());}
    @Override public boolean space(double u,double v,double w){
        double r=kind.width*.5+.15;
        int x0=(int)Math.floor(x()+u-r),x1=(int)Math.floor(x()+u+r);
        int z0=(int)Math.floor(z()+w-r),z1=(int)Math.floor(z()+w+r);
        if(!world().ready(x0,z0)||!world().ready(x1,z0)||!world().ready(x0,z1)||!world().ready(x1,z1))return false;
        return level().noCollision(this,getBoundingBox().move(u,v,w));
    }
    @Override public void glide(double vx,double vy,double vz){
        setDeltaMovement(vx,vy,vz);
    }
    @Override public void call(String sound){
        // A zero gesture slot is an audible reply without a new pose.
        signalGesture(Performance.DEFEAT);
    }
    private void seed(){
        for(var drop:level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,getBoundingBox().inflate(2,2,2))){
            if(!drop.isAlive()||!drop.onGround()||drop.getAge()>100||!drop.getItem().is(Items.WHEAT_SEEDS))continue;
            Entity player=drop.getOwner();
            if(!(player instanceof ServerPlayer)||distanceToSqr(player)>144||!visible(drop))continue;
            if(instinct.offered(world(),this,visitor(player))){
                ItemStack seeds=drop.getItem().copy();seeds.shrink(1);
                if(seeds.isEmpty())drop.discard();else drop.setItem(seeds);
                return;
            }
        }
    }
    private void scan(int action){
        if(action==0&&instinct.forage(world(),this))seed();
        for(Player p:((ServerLevel)level()).players()){
            if(distanceToSqr(p)>(kind.elite?1024:225)||!visible(p))continue;
            Pilgrim v=visitor(p);
            if(v!=null&&instinct.inspect(this,v,action)&&valid(p))foe=p;
        }
    }
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
        if(!Market.social(kind)||hand!=InteractionHand.MAIN_HAND)return super.mobInteract(p,hand);
        if(!level().isClientSide()&&p instanceof ServerPlayer)Journal.speak(visitor(p),this);
        return InteractionResult.SUCCESS;
    }
    public double x(){return getX();}public double y(){return getY();}public double z(){return getZ();}
    public double healthRatio(){return getHealth()/getMaxHealth();}
    public boolean visible(Object p){return hasLineOfSight((Entity)p);}
    public boolean sky(Object p){return level().canSeeSky(((Entity)p).blockPosition().above());}
    public void face(double a,double b){float yaw=(float)Math.toDegrees(Math.atan2(-a,b));setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);}
    public boolean move(double a,double h,double b){
        double ax=a-x(),az=b-z(),ay=h-y(),length=Math.sqrt(ax*ax+ay*ay+az*az);
        if(length>28)return false;
        int n=(int)Math.ceil(length/.45);
        for(int i=1;i<=n;i++){
            double u=ax*i/n,v=ay*i/n,w=az*i/n;
            if(!level().hasChunkAt(net.minecraft.core.BlockPos.containing(x()+u,y()+v,z()+w))
                    ||!level().noCollision(this,getBoundingBox().move(u,v,w)))return false;
        }
        snapTo(a,h,b);setDeltaMovement(Vec3.ZERO);
        return true;
    }
    public void sync(Cue cue){
        if(cue!=null&&(cue.move.shape.equals("lunge")||cue.move.shape.equals("tactic")||cue.move.shape.equals("veil")))getEntityData().set(AIM,getYRot());
        getEntityData().set(PATTERN,cue==null?"":cue.encode());
    }
    public Realm realm(){return world();}
    public int identity(){return getUUID().hashCode();}
    public void release(){life.detach();discard();}
    public void charge(int slot){battle.charge(slot);state(battle.state());}
    public int charged(){return battle.charged();}
    public void rank(int slot,double angle){
        if(battle.greek!=null)battle.greek.assign(this,battle,slot,angle);
    }
    public boolean standing(){return isAlive();}
    private boolean perceive(Player p){
        return instinct.sees(world(),this,p.getX(),p.getEyeY(),p.getZ());
    }
    public void waitHere(int ticks){battle.cancel(this);still=ticks;halt();}
    public boolean day(){return world().level.isBrightOutside();}
    public void state(int mode){
        mode|=instinct.motion();
        if(life.herd)mode|=Battle.BEAST;
        getEntityData().set(MODE,mode);}
    int mode(){return getEntityData().get(MODE);}
    public String uid(){return getUUID().toString();}
    private java.util.List<EchoMob> neighbors(double r){
        return level().getEntitiesOfClass(EchoMob.class,getBoundingBox().inflate(r));
    }
    public double alliedCover(Cue c){
        double end=c.move.reach;
        for(EchoMob other:neighbors(end)){
            if(other==this||other.kind.group!=kind.group||!other.isAlive())continue;
            double u=c.along(other.x(),other.z()),v=c.across(other.x(),other.z());
            double h=c.y+c.origin()+c.pitch*u;
            if(u>0&&u<=end&&Math.abs(v)<other.kind.width*.5+.2&&h>other.y()&&h<other.y()+other.kind.height)
                end=Math.max(0,u-other.kind.width*.5);
        }
        return end;
    }
    public java.util.List<Battle.Fighter> children(String type){
        String owner=uid();
        java.util.List<Battle.Fighter> result=new java.util.ArrayList<>();
        for(EchoMob child:neighbors(battle.finale==null?32:48))if(child.lifetime!=0&&child.isAlive()&&child.kind.id.equals(type)
            &&child.life.parent.equals(owner))result.add(child);
        return result;
    }
    public boolean canBlink(double a,double h,double b){
        return world().ready((int)Math.floor(a),(int)Math.floor(b))
            &&level().noCollision(this,getBoundingBox().move(a-x(),h-y(),b-z()));
    }
    public boolean blink(double a,double h,double b){
        if(!canBlink(a,h,b))return false;
        snapTo(a,h,b);setDeltaMovement(Vec3.ZERO);
        return true;
    }
    public void crosswind(double a,double b,double r){
        for(var arrow:level().getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class,
                getBoundingBox().inflate(r,5,r))){
            if(arrow.distanceToSqr(this)>r*r||arrow.getDeltaMovement().lengthSqr()<.001)continue;
            if(!(arrow.getOwner() instanceof ServerPlayer p)||!valid(p))continue;
            arrow.setDeltaMovement(arrow.getDeltaMovement().add(a*.04,0,b*.04));
            arrow.syncVelocity=true;
        }
    }
    public double floor(){return Life.floor(world(),this);}
    public double aim(){return foe==null?y()+kind.height*.6:foe.getY()+.97;}
    public Encounter raid(){return life.fight;}
    @Override public Encounter party(){return life.party();}
    public void healSelf(float hp){heal(hp);}
    public void mend(Object player,float hp){((Player)player).heal(hp);}
    public void crack(Point p,int stage){
        level().destroyBlockProgress(getId(),new net.minecraft.core.BlockPos(p.x,p.y,p.z),stage);
    }
    public void marker(double a,double b,double c,boolean active){
        ((ServerLevel)level()).sendParticles(active?ParticleTypes.CRIT:ParticleTypes.END_ROD,a,b,c,1,0,0,0,0);
    }
    public void caption(String text){
        if(kind.elite)getEntityData().set(NOTICE,text);
    }
    public void signal(int action,int wind){
        if(action>0){
            scan(action);
            getEntityData().set(START,(int)level().getGameTime());
            getEntityData().set(AIM,getYRot());
        }
        if(action>=0)getEntityData().set(ACTION,action);
        if(kind.elite&&action>=0&&!battle.sealed())caption(battle.condition(life.fight,world().now()));
    }
    public void summon(String type,double a,double b,int cap){
        if(!world().actorsReady((int)Math.floor(a),(int)Math.floor(b))||children(type).size()>=cap)return;
        EntityType<EchoMob> t=EchoFabric.TYPES.get(type);
        EchoMob child=t.create(level(),EntitySpawnReason.MOB_SUMMONED);if(child==null)return;
        double h=battle.finale!=null&&life.fight!=null?life.fight.center.y+.02:y();
        child.snapTo(a,h,b);child.illusion=type.equals("loki")||type.equals("leshy");child.foe=foe;
        child.life.master=life.owner();child.life.parent=uid();
        child.battle.illusion(child.illusion);
        child.lifetime=battle.finale!=null&&life.linked()?-1:child.illusion?(type.equals("loki")?160:100):kind.id.equals("veles")?240:200;
        if(kind.id.equals("veles")&&type.equals("forest_lesser"))child.life.herd=true;
        child.state(child.battle.state());
        if(level().noCollision(child))level().addFreshEntity(child);
    }
    public Hero hero(Object target){return (Hero)visitor((Entity)target);}
    public boolean visible(Object target,Cue cue){
        Hero p=hero(target);
        return p!=null&&Sight.clear(world(),cue,p);
    }
    public boolean exposed(Object target,Cue cue){
        Hero p=hero(target);
        return p!=null&&!Sight.shelter(p);
    }
    public void strike(Object player,Roster.Move m,double a,double b,int power){
        Impacts.strike(this,hero(player),battle.cue(),a,b,power);
    }
    @Override public void die(DamageSource src){
        super.die(src);
        if(!level().isClientSide()&&dead)life.finish(world(),this,visitor(src.getEntity()));
    }
    @Override protected int getBaseExperienceReward(ServerLevel world){
        return lifetime>0||illusion?0:life.exp(kind);
    }
    @Override protected void dropCustomDeathLoot(ServerLevel world,DamageSource src,boolean byPlayer){
        life.finish(world(),this,visitor(src.getEntity()));
        Content.Loot loot=Content.LOOT.get(kind.id);
        if(lifetime>0||illusion||loot==null||!life.prizes(kind))return;
        loot.roll(new Random(getRandom().nextLong())).forEach((key,n)->spawnAtLocation(world,FabricContent.stack(key,n)));
    }
}
