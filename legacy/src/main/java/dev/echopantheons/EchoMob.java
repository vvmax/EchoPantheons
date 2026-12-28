package dev.echopantheons;

import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.world.*;

public final class EchoMob extends EntityCreature implements Battle.Fighter,Life.Body,Instinct.Local {
    final Life life=new Life();
    private ForgeWorld realm;
    private Pilgrim killer;
    private ForgeWorld world(){
        if(realm==null||realm.level!=worldObj)realm=new ForgeWorld(worldObj);
        return realm;
    }
    private static Pilgrim visitor(Entity entity){
        return entity instanceof net.minecraft.entity.player.EntityPlayerMP?
            new ForgeWorld.Visitor((net.minecraft.entity.player.EntityPlayerMP)entity):null;
    }
    private boolean receivingHit;
    @Override public void setHealth(float next){
        if(receivingHit&&battle.finale!=null)next=Finale.clamp(life.fight,next,getMaxHealth());
        super.setHealth(next);
    }
    @Override public float nativeHealth(){return getHealth();}
    @Override public float nativeLimit(){return getMaxHealth();}
    @Override public void applyHealth(float value){setHealth(value);}
    @Override public void baseHealth(double health){getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(health);}
    public void recall(Point origin){
        if(!world().loaded(origin))return;
        setPositionAndUpdate(origin.x+.5,origin.y+1.05,origin.z+.5);motionX=motionY=motionZ=0;
        instinct.forget();battle.cancel(this);
    }
    Roster.Kind kind;
    Battle battle;
    private EntityPlayer foe;
    private boolean illusion;
    private int lifetime;
    public EchoMob(World world){this(world,Roster.ALL.get("thor"));}
    public EchoMob(World world,Roster.Kind type){
        super(world);configure(type);
        tasks.addTask(0,new EntityAISwimming(this){
            @Override public boolean shouldExecute(){return (!kind.flying&&!kind.aquatic||handleLavaMovement())&&super.shouldExecute();}
        });
        tasks.addTask(6,new EntityAIWander(this,.65){
            @Override public boolean shouldExecute(){return strolling()&&super.shouldExecute();}
            @Override public boolean continueExecuting(){return strolling()&&super.continueExecuting();}
            @Override public void startExecuting(){super.startExecuting();wandering=true;}
            @Override public void resetTask(){
                if(wandering)halt();
                wandering=false;
                super.resetTask();
            }
        });
        tasks.addTask(7,new EntityAIWatchClosest(this,EntityPlayer.class,8){
            @Override public boolean shouldExecute(){return watching()&&super.shouldExecute();}
            @Override public boolean continueExecuting(){return watching()&&super.continueExecuting();}
        });
    }
    private boolean wandering,oriented;
    void gather(Pilgrim caller){
        face(caller.x()-x(),caller.z()-z());
        dataWatcher.updateObject(29,BattleReport.gathering(kind));
        gathering(0);
    }
    private void gathering(int elapsed){
        if(!oriented){
            oriented=true;
            dataWatcher.updateObject(23,rotationYaw);
        }
        // Keep START frozen unless the entity's own ticks were suspended.
        dataWatcher.updateObject(22,(int)worldObj.getTotalWorldTime()-elapsed);
    }
    private boolean strolling(){return instinct.stroll(this,battle,foe!=null,still);}
    private boolean watching(){return instinct.freeLook(this,battle,foe!=null,still);}
    @Override protected boolean isAIEnabled(){return true;}
    @Override protected boolean canDespawn(){return false;}
    @Override protected void entityInit(){
        super.entityInit();dataWatcher.addObject(28,0);dataWatcher.addObject(27,0);dataWatcher.addObject(20,"thor");dataWatcher.addObject(21,0);
        dataWatcher.addObject(29,0);dataWatcher.addObject(30,-1);
        dataWatcher.addObject(26,"");dataWatcher.addObject(25,"");dataWatcher.addObject(22,0);dataWatcher.addObject(23,0f);dataWatcher.addObject(24,0);
    }
    private void configure(Roster.Kind type){
        kind=type;battle=new Battle(type);setSize(type.width,type.height);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(Math.min(1000,type.hp));
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(Swim.land(type));
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(type.elite?.75:.05);
        if(!worldObj.isRemote){setHealth(getMaxHealth());dataWatcher.updateObject(20,type.id);}
        experienceValue=0;
    }
    @Override public void func_145781_i(int id){
        super.func_145781_i(id);
        if(worldObj==null||!worldObj.isRemote)return;
        if(id==20){
            Roster.Kind k=Roster.ALL.get(dataWatcher.getWatchableObjectString(20));
            if(k!=null&&k!=kind)configure(k);
        }

    }
    @Override public String getCommandSenderName(){
        if(kind==null)return "Echo";
        return hasCustomNameTag()?getCustomNameTag():StatCollector.translateToLocal("entity.echopantheons."+kind.id+".name");
    }
    @Override public void writeEntityToNBT(NBTTagCompound n){
        super.writeEntityToNBT(n);
        life.saved();
        n.setBoolean("EchoHerd",life.herd);
        n.setString("EchoAttack",battle.save());n.setString("EchoParent",life.parent);
        n.setString("EchoRaid",life.token);n.setString("EchoMaster",life.master);
        n.setLong("EchoDay",life.marketDay);n.setLong("EchoSales",life.sales);
        if(life.home!=null){
            n.setString("EchoHome",life.home.toString());
            n.setInteger("EchoRoom",life.room);n.setString("EchoTicket",life.ticket);
        }
        n.setString("EchoId",kind.id);n.setInteger("EchoStep",battle.sequence());
        n.setInteger("EchoSeals",battle.seals);n.setInteger("EchoStill",still);n.setInteger("EchoLife",lifetime);n.setBoolean("EchoClone",illusion);
    }
    @Override public void readEntityFromNBT(NBTTagCompound n){
        Roster.Kind type=Roster.ALL.get(n.getString("EchoId"));
        if(type!=null)configure(type);
        super.readEntityFromNBT(n);
        life.parent=n.getString("EchoParent");life.token=n.getString("EchoRaid");life.master=n.getString("EchoMaster");
        life.marketDay=n.getLong("EchoDay");life.sales=n.getLong("EchoSales");
        if(n.hasKey("EchoHome"))
            life.lodge(Point.parse(n.getString("EchoHome")),n.getInteger("EchoRoom"),n.getString("EchoTicket"));
        battle.load(n.getString("EchoAttack"),n.getInteger("EchoStep"),n.getInteger("EchoSeals"));
        illusion=n.getBoolean("EchoClone")&&!life.linked();
        lifetime=life.restoredLifetime(n.getInteger("EchoLife"),illusion);
        if(!n.hasKey("EchoAttack")&&n.hasKey("EchoStep")&&kind.aquatic){
            net.minecraft.entity.ai.attributes.IAttributeInstance speed=getEntityAttribute(SharedMonsterAttributes.movementSpeed);
            if(Math.abs(speed.getBaseValue()-kind.speed)<.000001)speed.setBaseValue(Swim.land(kind));
        }
        if(life.helper()&&kind.id.equals("forest_lesser")&&n.getBoolean("EchoHerd"))life.herd=true;
        still=Math.min(240,n.getInteger("EchoStill"));
        battle.illusion(illusion);state(battle.state());if(lifetime>0)experienceValue=0;
    }
    int still;
    boolean enemy(EntityPlayer p){
        if(!(kind.temper.equals("hostile")||kind.elite||lifetime>0||foe==p&&!Market.social(kind)))return false;
        return !life.linked()&&life.master.isEmpty()||life.targetable(visitor(p));
    }
    private boolean distracted(EntityPlayer p){
        if(p==null||kind.elite||life.helper()||lifetime>0)return false;
        ForgeWorld w=world();
        return instinct.distract(w,this,battle,ticksExisted,w.archive().profile(p.getUniqueID()).effects);
    }
    private boolean valid(EntityPlayer p){
        return p!=null&&p.worldObj==worldObj&&p.isEntityAlive()&&!p.capabilities.isCreativeMode&&getDistanceSqToEntity(p)<1024&&life.target(p.getUniqueID(),p.posX,p.boundingBox.minY,p.posZ);
    }
    @Override public void moveEntityWithHeading(float strafe,float forward){
        if(!kind.flying&&(worldObj.isRemote?(mode()&Swim.WATER)==0:!instinct.wet())){
            super.moveEntityWithHeading(strafe,forward);return;
        }
        // In 1.7 the tracker advances its fixed-point origin on tick zero
        // without sending a movement delta. Start at the advertised position.
        // On clients use packet interpolation only. Applying gravity on top of
        // the server's flight path drives small birds through their perch.
        if(!worldObj.isRemote&&ticksExisted>1)moveEntity(motionX,motionY,motionZ);
        motionX=motionY=motionZ=0;
        fallDistance=0;
    }
    @Override protected String getHurtSound(){return null;}
    @Override protected String getDeathSound(){return null;}
    // 1.7 calls playSound even when a native damage sound is absent.
    @Override public void playSound(String key,float gain,float pitch){
        if(key!=null)super.playSound(key,gain,pitch);
    }
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();
        if(kind.elite&&!worldObj.isRemote&&!illusion){
            dataWatcher.updateObject(29,BattleReport.info(life,battle));
            dataWatcher.updateObject(30,BattleReport.focus(life,foe==null?-1:foe.getEntityId()));
        }
        if(worldObj.isRemote){
            if(kind.flying||kind.aquatic)animateMotion();
            int start=dataWatcher.getWatchableObjectInt(22),now=(int)worldObj.getTotalWorldTime();
            Traces.Frame frame=Traces.CLIENT.watch(worldObj,getEntityId(),kind,start,dataWatcher.getWatchableObjectString(25));
            Cue c=frame==null?null:frame.cue;
            if(frame!=null)start=frame.start;
            performance.tick(kind,start,now,c);
            if(kind.elite){
                if(gauge==null)gauge=new BossGauge.View();
                gauge.offer(BossGauge.CLIENT,worldObj,kind,getEntityId(),dataWatcher.getWatchableObjectInt(29),
                    dataWatcher.getWatchableObjectInt(30),dataWatcher.getWatchableObjectString(26),
                    mode(),start,now,c,posX,posY,posZ,getHealth(),getMaxHealth());
            }
            if(voice==null)voice=new Voice(Soundscape.CLIENT,getEntityId());
            voice.tick(kind,now,start,c,hurtTime,getHealth()<=0?1:deathTime,dataWatcher.getWatchableObjectInt(28),mode(),posX,posY,posZ);
            ignoreFrustumCheck=performance.returning()||(mode()&(Finale.CROWNED|Finale.ERASED))!=0||Mesh.Pose.distant(c);
        }
    }
    @Override protected void updateAITick(){
        super.updateAITick();
        if(worldObj.isRemote)return;
        if(lifetime>0&&--lifetime==0){setDead();return;}
        Encounter.State state=life.tick(world(),kind,this);
        if(state==Encounter.State.CLOSED){setDead();return;}
        if(state==Encounter.State.PREPARING)gathering(life.fight.openingTick());
        if(battle.finale!=null&&state==Encounter.State.READY){
            int stage=battle.finale.pulse(battle,this);
            if(stage!=0){
                halt();
                if(stage>0){
                    life.finish(world(),this,null);
                    int xp=life.exp(kind);
                    if(worldObj.getGameRules().getGameRuleBooleanValue("doMobLoot"))while(xp>0){
                        int n=net.minecraft.entity.item.EntityXPOrb.getXPSplit(xp);
                        worldObj.spawnEntityInWorld(new net.minecraft.entity.item.EntityXPOrb(worldObj,x(),y()+.4,z(),n));
                        xp-=n;
                    }
                    setDead();
                }
                return;
            }
        }
        if(kind.elite&&ticksExisted%10==0&&!battle.busy()&&!battle.staggered()&&!battle.sealed()&&(battle.finale==null||!battle.weakened()))
            caption(battle.condition(life.fight,world().now()));
        if(state!=Encounter.State.READY){getNavigator().clearPathEntity();return;}
        if((ticksExisted+getEntityId())%20==0)scan(0);
        if((foe!=null&&!valid(foe))||(!instinct.territorial()&&!kind.elite&&lifetime==0&&kind.temper.equals("neutral"))){
            foe=null;instinct.forget();
        }
        if(instinct.patrol(world(),this,battle.busy(),ticksExisted)){
            if(!instinct.territorial()){foe=null;instinct.forget();}
            battle.idle();return;
        }
        if(battle.pause(this)){halt();return;}
        if(still>0){still--;halt();return;}
        if(illusion&&kind.id.equals("leshy")){halt();return;}
        if(kind.moves.length==0){
            if(kind.flying)instinct.flight(world(),this,battle,ticksExisted,false,0,0,0);
            return;
        }
        if(instinct.followLure(world(),this,battle,ticksExisted)){battle.idle();return;}
        boolean busy=battle.busy(),stationed=life.attend(world(),this,busy);
        if(!busy&&foe!=null&&(stationed&&ticksExisted%10==0||!perceive(foe)))foe=null;
        if(!busy&&foe==null&&(life.linked()||kind.temper.equals("hostile")||lifetime>0)&&ticksExisted%10==0){
            int sight=instinct.sight(kind);
            double best=sight*sight;
            for(Object obj:worldObj.playerEntities){
                EntityPlayer candidate=(EntityPlayer)obj;
                double d=getDistanceSqToEntity(candidate);
                if(d<=best&&valid(candidate)&&perceive(candidate)){foe=candidate;best=d;}
            }
        }
        if(!busy&&distracted(foe)){foe=null;battle.idle();return;}
        boolean sees=!busy&&foe!=null;
        if(sees)instinct.spotted(foe.posX,foe.boundingBox.minY,foe.posZ,ticksExisted);
        boolean live=sees||!busy&&!stationed&&instinct.seek(world(),this,ticksExisted);
        double tx=instinct.goalX(),ty=instinct.goalY(),tz=instinct.goalZ();
        if(kind.flying)instinct.flight(world(),this,battle,ticksExisted,live,tx,ty,tz);
        else if(kind.aquatic)instinct.swim(world(),this,battle,ticksExisted,live,stationed,tx,ty,tz);
        if(!busy&&!live){battle.idle();return;}
        if(!kind.flying&&!instinct.wet()&&live&&!stationed&&!battle.sealed()&&(!kind.elite||!battle.quiet())&&!battle.restingGuard()){
            if(sees)getLookHelper().setLookPositionWithEntity(foe,30,30);
            Footwork.Step step=instinct.feet.approach(world(),this,tx,ty,tz,sees,ticksExisted);
            if(step==Footwork.Step.RETREAT){battle.idle();return;}
            if(step==Footwork.Step.APPROACH)
                instinct.feet.route(route(tx,ty,tz,instinct.speed(kind,healthRatio())),ticksExisted);
        }
        battle.tick(this,sees&&getDistanceSqToEntity(foe)<(kind.elite?784:400),live?tx:x(),live?tz:z());
        if(battle.busy()){
            instinct.feet.reset();
            if(kind.flying||instinct.wet())glide(0,0,0);
        }
        battle.publish(this);
        if(battle.busy()||battle.sealed()||kind.elite&&battle.quiet()||battle.restingGuard())getNavigator().clearPathEntity();
        if(battle.checking())for(Object obj:worldObj.playerEntities){
            EntityPlayer p=(EntityPlayer)obj;if(!valid(p))continue;
            Vec3 look=p.getLookVec();
            battle.consider(this,p,p.getUniqueID(),p.posX,p.boundingBox.minY,p.posZ,look.xCoord,look.zCoord,p.onGround);
        }
        battle.resolveShots(this);
    }
    @Override public boolean attackEntityFrom(DamageSource source,float amount){
        if(worldObj.isRemote)return false;
        if(source==DamageSource.outOfWorld||source==DamageSource.generic&&amount==Float.MAX_VALUE){
            life.cancel(world(),this);setDead();return true;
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
            setDead();return true;
        }
        if(!life.admit(world(),kind,this,attacker))return false;
        if(source.getEntity() instanceof EntityPlayer){
            EntityPlayer p=(EntityPlayer)source.getEntity();
            instinct.recoil(this,p.posX,p.posZ);
            if(!kind.temper.equals("passive"))foe=p;
            if(battle.defend(this,p,attacker))return false;
        }
        if(source.getSourceOfDamage() instanceof net.minecraft.entity.projectile.EntityArrow&&battle.arrow(this)){
            source.getSourceOfDamage().setDead();return false;
        }
        int category=source.isProjectile()?2:source.getSourceOfDamage()==source.getEntity()?1:0;
        amount=life.admittedHit(world(),this,battle,attacker,amount,category);
        if(amount<=0)return false;
        boolean result;
        receivingHit=true;
        try{result=super.attackEntityFrom(source,amount);}
        finally{receivingHit=false;life.applied(this);}
        if(result&&source.getEntity() instanceof EntityPlayer)battle.wounded(this,attacker,category);
        return result;
    }
    @Override protected void updateFallState(double step,boolean ground){
        if(ground&&fallDistance>0&&kind!=null&&kind.id.equals("polevik")){
            int x=MathHelper.floor_double(posX),y=MathHelper.floor_double(posY-.2-yOffset),z=MathHelper.floor_double(posZ);
            if(worldObj.blockExists(x,y,z)&&worldObj.getBlock(x,y,z)==net.minecraft.init.Blocks.farmland){
                fall(fallDistance);fallDistance=0;
            }
        }
        super.updateFallState(step,ground);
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
        if(!(p instanceof ForgeWorld.Visitor)||foe!=null||lifetime>0||!isEntityAlive())return false;
        EntityPlayer v=((ForgeWorld.Visitor)p).player;
        return v.worldObj==worldObj&&getDistanceSqToEntity(v)<=9&&visible(v);
    }
    final Performance performance=new Performance();
    private Voice voice;
    private BossGauge.View gauge;
    private void signalGesture(int slot){
        dataWatcher.updateObject(28,Performance.signal(worldObj.getTotalWorldTime(),slot));
    }
    @Override public void present(Pilgrim p){
        instinct.trade(this,p);signalGesture(Performance.HELLO);
    }
    @Override public void receive(Pilgrim p,boolean guide){
        instinct.trade(this,p);signalGesture(guide?Performance.GUIDE:Performance.ACCEPT);
    }
    @Override public void lead(Point destination){instinct.lead(destination);}
    @Override public void halt(){getNavigator().clearPathEntity();}
    private boolean route(double a,double h,double b,double speed){
        wandering=false;
        return getNavigator().tryMoveToXYZ(a,h,b,speed);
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
        return worldObj.getCollidingBoundingBoxes(this,boundingBox.getOffsetBoundingBox(u,v,w)).isEmpty();
    }
    @Override public void glide(double vx,double vy,double vz){
        motionX=vx;motionY=vy;motionZ=vz;
    }
    @Override public void call(String sound){
        // A zero gesture slot is an audible reply without a new pose.
        signalGesture(Performance.DEFEAT);
    }
    private void seed(){
        for(Object item:worldObj.getEntitiesWithinAABB(EntityItem.class,boundingBox.expand(2,2,2))){
            EntityItem drop=(EntityItem)item;
            if(drop.isDead||!drop.onGround||drop.age>100||drop.func_145800_j()==null
                ||drop.getEntityItem().getItem()!=Items.wheat_seeds)continue;
            EntityPlayer player=worldObj.getPlayerEntityByName(drop.func_145800_j());
            if(player==null||getDistanceSqToEntity(player)>144||!visible(drop))continue;
            if(instinct.offered(world(),this,visitor(player))){
                ItemStack seeds=drop.getEntityItem().copy();
                if(--seeds.stackSize==0)drop.setDead();else drop.setEntityItemStack(seeds);
                return;
            }
        }
    }
    private void scan(int action){
        if(action==0&&instinct.forage(world(),this))seed();
        for(Object obj:worldObj.playerEntities){
            EntityPlayer p=(EntityPlayer)obj;
            if(getDistanceSqToEntity(p)>(kind.elite?1024:225)||!visible(p))continue;
            Pilgrim v=visitor(p);
            if(v!=null&&instinct.inspect(this,v,action)&&valid(p))foe=p;
        }
    }
    @Override protected boolean interact(EntityPlayer p){
        if(!Market.social(kind))return false;
        if(!worldObj.isRemote&&visitor(p)!=null)Journal.speak(visitor(p),this);
        return true;
    }
    public double x(){return posX;}public double y(){return posY;}public double z(){return posZ;}
    public double healthRatio(){return getHealth()/getMaxHealth();}
    public boolean visible(Object p){return canEntityBeSeen((Entity)p);}
    public boolean sky(Object o){
        Entity p=(Entity)o;
        return worldObj.canBlockSeeTheSky(MathHelper.floor_double(p.posX),MathHelper.floor_double(p.posY+1),MathHelper.floor_double(p.posZ));
    }
    public void face(double a,double b){renderYawOffset=rotationYawHead=rotationYaw=(float)Math.toDegrees(Math.atan2(-a,b));}
    public boolean move(double a,double h,double b){
        double ax=a-x(),az=b-z(),ay=h-y(),length=Math.sqrt(ax*ax+ay*ay+az*az);
        if(length>28)return false;
        int n=(int)Math.ceil(length/.45);
        for(int i=1;i<=n;i++){
            double u=ax*i/n,v=ay*i/n,w=az*i/n;
            if(!worldObj.blockExists(MathHelper.floor_double(x()+u),MathHelper.floor_double(y()+v),MathHelper.floor_double(z()+w))
                    ||!worldObj.getCollidingBoundingBoxes(this,boundingBox.getOffsetBoundingBox(u,v,w)).isEmpty())return false;
        }
        setPositionAndUpdate(a,h,b);motionX=motionY=motionZ=0;
        return true;
    }
    public void sync(Cue cue){
        if(cue!=null&&(cue.move.shape.equals("lunge")||cue.move.shape.equals("tactic")||cue.move.shape.equals("veil")))dataWatcher.updateObject(23,rotationYaw);
        dataWatcher.updateObject(25,cue==null?"":cue.encode());
    }
    public Realm realm(){return world();}
    public int identity(){return getUniqueID().hashCode();}
    public void release(){life.detach();setDead();}
    public void charge(int slot){battle.charge(slot);state(battle.state());}
    public int charged(){return battle.charged();}
    public void rank(int slot,double angle){
        if(battle.greek!=null)battle.greek.assign(this,battle,slot,angle);
    }
    public boolean standing(){return isEntityAlive();}
    private boolean perceive(EntityPlayer p){
        return instinct.sees(world(),this,p.posX,p.posY+p.getEyeHeight(),p.posZ);
    }
    public void waitHere(int ticks){battle.cancel(this);still=ticks;halt();}
    public boolean day(){return worldObj.isDaytime();}
    public void state(int mode){
        mode|=instinct.motion();
        if(life.herd)mode|=Battle.BEAST;
        dataWatcher.updateObject(27,mode);}
    int mode(){return dataWatcher.getWatchableObjectInt(27);}
    public String uid(){return getUniqueID().toString();}
    private java.util.List<EchoMob> neighbors(double r){
        return worldObj.getEntitiesWithinAABB(EchoMob.class,boundingBox.expand(r,r,r));
    }
    public double alliedCover(Cue c){
        double end=c.move.reach;
        for(EchoMob other:neighbors(end)){
            if(other==this||other.kind.group!=kind.group||!other.isEntityAlive())continue;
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
        for(EchoMob child:neighbors(battle.finale==null?32:48))if(child.lifetime!=0&&child.isEntityAlive()&&child.kind.id.equals(type)
            &&child.life.parent.equals(owner))result.add(child);
        return result;
    }
    public boolean canBlink(double a,double h,double b){
        return world().ready((int)Math.floor(a),(int)Math.floor(b))
            &&worldObj.getCollidingBoundingBoxes(this,boundingBox.getOffsetBoundingBox(a-x(),h-y(),b-z())).isEmpty();
    }
    public boolean blink(double a,double h,double b){
        if(!canBlink(a,h,b))return false;
        setPositionAndUpdate(a,h,b);motionX=motionY=motionZ=0;
        return true;
    }
    public void crosswind(double a,double b,double r){
        for(Object object:worldObj.getEntitiesWithinAABB(net.minecraft.entity.projectile.EntityArrow.class,boundingBox.expand(r,5,r))){
            net.minecraft.entity.projectile.EntityArrow arrow=(net.minecraft.entity.projectile.EntityArrow)object;
            if(arrow.getDistanceSqToEntity(this)>r*r||arrow.motionX*arrow.motionX+arrow.motionY*arrow.motionY+arrow.motionZ*arrow.motionZ<.001)continue;
            if(!(arrow.shootingEntity instanceof EntityPlayer)||!valid((EntityPlayer)arrow.shootingEntity))continue;
            arrow.motionX+=a*.04;arrow.motionZ+=b*.04;arrow.velocityChanged=true;
        }
    }
    public double floor(){return Life.floor(world(),this);}
    public double aim(){return foe==null?y()+kind.height*.6:foe.boundingBox.minY+.97;}
    public Encounter raid(){return life.fight;}
    @Override public Encounter party(){return life.party();}
    public void healSelf(float hp){heal(hp);}
    public void mend(Object player,float hp){((EntityPlayer)player).heal(hp);}
    public void crack(Point p,int stage){
        worldObj.destroyBlockInWorldPartially(getEntityId(),p.x,p.y,p.z,stage);
    }
    public void marker(double a,double b,double c,boolean active){
        ((WorldServer)worldObj).func_147487_a(active?"crit":"enchantmenttable",a,b,c,1,0,0,0,0);
    }
    public void caption(String text){if(kind.elite)dataWatcher.updateObject(26,text);}
    public void signal(int action,int wind){
        if(kind.elite&&action>=0&&!battle.sealed())caption(battle.condition(life.fight,world().now()));
        if(action>0){
            scan(action);
            dataWatcher.updateObject(22,(int)worldObj.getTotalWorldTime());
            dataWatcher.updateObject(23,rotationYaw);
        }
        if(action>=0)dataWatcher.updateObject(21,action);
    }
    public void summon(String type,double a,double b,int cap){
        if(!world().ready((int)Math.floor(a),(int)Math.floor(b))||children(type).size()>=cap)return;
        EchoMob child=new EchoMob(worldObj,Roster.ALL.get(type));
        double h=battle.finale!=null&&life.fight!=null?life.fight.center.y+.02:y();
        child.setLocationAndAngles(a,h,b,0,0);child.illusion=type.equals("loki")||type.equals("leshy");child.foe=foe;
        child.life.master=life.owner();child.life.parent=uid();
        child.experienceValue=0;child.battle.illusion(child.illusion);
        child.lifetime=battle.finale!=null&&life.linked()?-1:child.illusion?(type.equals("loki")?160:100):kind.id.equals("veles")?240:200;
        if(kind.id.equals("veles")&&type.equals("forest_lesser"))child.life.herd=true;
        child.state(child.battle.state());
        if(worldObj.getCollidingBoundingBoxes(child,child.boundingBox).isEmpty())worldObj.spawnEntityInWorld(child);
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
    @Override public void onDeath(DamageSource source){
        killer=visitor(source.getEntity());
        super.onDeath(source);
        if(!worldObj.isRemote&&dead)life.finish(world(),this,killer);
    }
    @Override protected int getExperiencePoints(EntityPlayer p){
        return lifetime>0||illusion?0:life.exp(kind);
    }
    @Override protected void dropFewItems(boolean byPlayer,int looting){
        life.finish(world(),this,killer);
        Content.Loot loot=Content.LOOT.get(kind.id);
        if(lifetime>0||illusion||loot==null||!life.prizes(kind))return;
        loot.roll(rand).forEach((key,n)->entityDropItem(ForgeContent.stack(key,n),.3f));
    }
}
