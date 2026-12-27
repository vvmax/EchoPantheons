package dev.echopantheons;

import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.world.*;

public final class EchoMob extends EntityCreature implements Battle.Fighter,IBossDisplayData,Life.Body {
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
    public void baseHealth(double health){getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(health);}
    public void recall(Point origin){
        if(!world().loaded(origin))return;
        setPositionAndUpdate(origin.x+.5,origin.y+1.05,origin.z+.5);motionX=motionY=motionZ=0;
        battle.restore(battle.sequence(),battle.seals);signal(0,0);
    }
    Roster.Kind kind;
    Battle battle;
    private EntityPlayer foe;
    private boolean illusion;
    private int lifetime,sun,stun;
    public EchoMob(World world){this(world,Roster.ALL.get("thor"));}
    public EchoMob(World world,Roster.Kind type){
        super(world);configure(type);
        tasks.addTask(0,new EntityAISwimming(this));
        tasks.addTask(6,new EntityAIWander(this,.65));
        tasks.addTask(7,new EntityAIWatchClosest(this,EntityPlayer.class,8));
    }
    @Override protected boolean isAIEnabled(){return true;}
    @Override protected boolean canDespawn(){return false;}
    @Override protected void entityInit(){
        super.entityInit();dataWatcher.addObject(20,"thor");dataWatcher.addObject(21,0);
        dataWatcher.addObject(22,0);dataWatcher.addObject(23,0f);dataWatcher.addObject(24,0);
    }
    private void configure(Roster.Kind type){
        kind=type;battle=new Battle(type);setSize(type.width,type.height);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(Math.min(1000,type.hp));
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(type.speed);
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
        if(dataWatcher.getWatchableObjectInt(24)>0)return kind.name+" "+(dataWatcher.getWatchableObjectInt(24)-1)+"/5";
        return hasCustomNameTag()?getCustomNameTag():StatCollector.translateToLocal("entity.echopantheons."+kind.id+".name");
    }
    @Override public void writeEntityToNBT(NBTTagCompound n){
        super.writeEntityToNBT(n);
        life.saved();
        n.setString("EchoRaid",life.token);n.setString("EchoMaster",life.master);
        if(life.home!=null)n.setString("EchoHome",life.home.toString());
        n.setString("EchoId",kind.id);n.setInteger("EchoStep",battle.sequence());
        n.setInteger("EchoSeals",battle.seals);n.setInteger("EchoLife",lifetime);n.setBoolean("EchoClone",illusion);
    }
    @Override public void readEntityFromNBT(NBTTagCompound n){
        Roster.Kind type=Roster.ALL.get(n.getString("EchoId"));
        if(type!=null)configure(type);
        super.readEntityFromNBT(n);
        life.token=n.getString("EchoRaid");life.master=n.getString("EchoMaster");
        if(n.hasKey("EchoHome"))life.home=Point.parse(n.getString("EchoHome"));
        battle.restore(n.getInteger("EchoStep"),n.getInteger("EchoSeals"));
        lifetime=n.getInteger("EchoLife");illusion=n.getBoolean("EchoClone");battle.illusion(illusion);if(lifetime>0)experienceValue=0;
    }
    private boolean valid(EntityPlayer p){
        return p!=null&&p.worldObj==worldObj&&p.isEntityAlive()&&!p.capabilities.isCreativeMode&&life.accepts(p.getUniqueID())&&getDistanceSqToEntity(p)<1024;
    }
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();
        if(kind.flying){fallDistance=0;motionY=worldObj.isAirBlock((int)Math.floor(posX),(int)posY-2,(int)Math.floor(posZ))?-.04:.07;}
    }
    @Override protected void updateAITick(){
        super.updateAITick();
        if(worldObj.isRemote)return;
        if(lifetime>0&&--lifetime==0){setDead();return;}
        Encounter.State state=life.tick(world(),kind,this);
        if(state==Encounter.State.CLOSED){setDead();return;}
        if(state!=Encounter.State.READY){getNavigator().clearPathEntity();return;}
        if(kind.moves.length==0)return;
        if(kind.id.equals("mountain_troll")&&worldObj.isDaytime()&&sky(this)){
            if(++sun>=100){sun=0;stun=60;}
        }else sun=0;
        if(stun>0&&!battle.busy()){stun--;getNavigator().clearPathEntity();return;}
        if(!valid(foe))foe=null;
        if(foe==null&&(life.linked()||kind.temper.equals("hostile")||lifetime>0)&&ticksExisted%10==0)
            foe=worldObj.getClosestVulnerablePlayerToEntity(this,kind.elite?28:14);
        boolean live=valid(foe);
        if(!battle.busy()&&!live){battle.idle();return;}
        if(live&&!battle.busy()&&!battle.sealed()){
            getLookHelper().setLookPositionWithEntity(foe,30,30);
            if(ticksExisted%10==0&&getDistanceSqToEntity(foe)>6)getNavigator().tryMoveToEntityLiving(foe,kind.id.equals("thor")&&healthRatio()<=.5?1.21:1.05);
        }
        battle.tick(this,live&&visible(foe)&&getDistanceSqToEntity(foe)<(kind.elite?400:121),live?foe.posX:x(),live?foe.posZ:z());
        if(kind.rank.equals("final"))dataWatcher.updateObject(24,battle.sealed()?1+Integer.bitCount(battle.seals):0);
        if(battle.marking())for(Object obj:worldObj.playerEntities){
            EntityPlayer p=(EntityPlayer)obj;
            if(valid(p)&&getDistanceSqToEntity(p)<=400&&visible(p))battle.extraMark(p.posX,p.posZ);
        }
        if(battle.busy()||battle.sealed())getNavigator().clearPathEntity();
        if(battle.active()||battle.sealed())for(Object obj:worldObj.playerEntities){
            EntityPlayer p=(EntityPlayer)obj;if(!valid(p))continue;
            battle.channel(p.getUniqueID(),p.posX,p.boundingBox.minY,p.posZ);
            if(!battle.active())continue;
            Vec3 look=p.getLookVec();
            battle.affect(this,p,p.getUniqueID(),p.posX,p.boundingBox.minY,p.posZ,look.xCoord,look.zCoord,p.onGround);
        }
    }
    @Override public boolean attackEntityFrom(DamageSource source,float amount){
        if(worldObj.isRemote)return false;
        if(source==DamageSource.outOfWorld||source==DamageSource.generic&&amount==Float.MAX_VALUE){
            life.cancel(world());setDead();return true;
        }
        if(illusion){setDead();return true;}
        if(source.getEntity() instanceof EntityPlayer){
            EntityPlayer p=(EntityPlayer)source.getEntity();
            if(!kind.temper.equals("passive"))foe=p;
            if(battle.guarding()&&battle.front(p.posX,p.posZ)){
                if(battle.parry()&&getDistanceSqToEntity(p)<25)p.attackEntityFrom(DamageSource.causeMobDamage(this),7);
                return false;
            }
        }
        amount=life.impact(world(),this,battle,visitor(source.getEntity()),stun>0?amount*1.25f:amount);
        if(amount<=0)return false;
        boolean result=super.attackEntityFrom(source,amount);
        life.applied(this);
        return result;
    }
    @Override protected boolean interact(EntityPlayer p){
        ItemStack stack=p.getCurrentEquippedItem();
        if(kind.temper.equals("hostile")||stack==null||stack.getItem()!=Items.wheat_seeds)return false;
        if(!worldObj.isRemote){
            if(!p.capabilities.isCreativeMode)p.inventory.decrStackSize(p.inventory.currentItem,1);
            heal(4);foe=null;getNavigator().tryMoveToEntityLiving(p,1);marker(x(),y()+kind.height,z(),false);
        }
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
    public void marker(double a,double b,double c,boolean active){
        ((WorldServer)worldObj).func_147487_a(active?"crit":"enchantmenttable",a,b,c,1,0,0,0,0);
    }
    public void signal(int action,int wind){
        if(action>0){
            dataWatcher.updateObject(22,(int)worldObj.getTotalWorldTime());
            dataWatcher.updateObject(23,rotationYaw);
        }
        if(action>=0)dataWatcher.updateObject(21,action);
        if(action!=0)playSound(action>0?"random.orb":"random.explode",.8f,action>0?.6f:1.45f);
    }
    public void summon(String type,double a,double b,int cap){
        int count=0;
        for(Object obj:worldObj.getEntitiesWithinAABB(EchoMob.class,boundingBox.expand(32,32,32))){
            EchoMob e=(EchoMob)obj;if(e.lifetime>0&&e.kind.id.equals(type))count++;
        }
        if(count>=cap)return;
        EchoMob child=new EchoMob(worldObj,Roster.ALL.get(type));
        child.setLocationAndAngles(a,y(),b,0,0);child.illusion=type.equals("loki");child.foe=foe;
        child.life.master=life.owner();
        child.experienceValue=0;child.battle.illusion(child.illusion);child.lifetime=child.illusion?136:200;
        if(worldObj.getCollidingBoundingBoxes(child,child.boundingBox).isEmpty())worldObj.spawnEntityInWorld(child);
    }
    public void strike(Object player,Roster.Move m,double a,double b,int power){
        EntityPlayer p=(EntityPlayer)player;
        if(!p.attackEntityFrom(DamageSource.causeMobDamage(this),power))return;
        switch(m.effect){
            case "lift":p.addVelocity(0,.55,0);break;
            case "side":case "push":p.addVelocity(a*.61,.23,b*.61);break;
            case "pull":p.addVelocity(-a*.55,.08,-b*.55);break;
            case "drain":heal(1);break;
            case "venom":p.addPotionEffect(new PotionEffect(Potion.poison.id,50));break;
            case "blind":case "veil":p.addPotionEffect(new PotionEffect(Potion.blindness.id,45));break;
            case "root":case "stone":p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,20,6));break;
            case "frost":p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,60,1));break;
            case "fire":p.setFire(3);break;
        }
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
