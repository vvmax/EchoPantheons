package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.*;

/** Move-level probes use the real Battle, Impacts, Protection and archive. */
class Duel implements Battle.Fighter {
    final SandboxWorld world;
    final Battle b;
    final Guest p;
    Encounter fight;
    double x,y,z,health=1,maxY;
    boolean clear=true,day,path=true,alive=true;
    int hits,last,mode,limit,wait;
    public void waitHere(int ticks){wait=ticks;}
    double pushedX,pushedZ;
    final List<Duel> summons=new ArrayList<>();
    final List<String> captions=new ArrayList<>();
    Duel(String id){this(id,new SandboxWorld());}
    Duel(String id,SandboxWorld world){
        b=new Battle(Roster.ALL.get(id));
        this.world=world;
        p=world.players.isEmpty()?world.guest():(Guest)world.players.get(0);
        x=CENTER.x+.5;y=CENTER.y;z=CENTER.z+.5;
        at(4,0);p.life=1000;
    }
    void at(int a,int v){p.position=CENTER.offset(a,v);}
    Cue start(int action,int phase){
        health=phase==1?.91:phase==2?(b.kind.chief?.49:.3):.19;
        b.start(this,action,phase,p.x(),p.z());
        b.publish(this);return b.cue();
    }
    void next(){
        world.now++;
        if(!b.pause(this)){
            b.tick(this,true,p.x(),p.z());b.publish(this);
            if(b.checking())b.affect(this,p,p.id(),p.x(),p.y(),p.z(),p.lookX(),p.lookZ(),!p.midair);
        }
    }
    void skip(int n){for(int i=0;i<n;i++)next();}
    void finish(){
        int n=500;
        while(b.busy()&&n-->0)next();
        check(n>=0,"unfinished "+b.kind.id);
    }
    public double x(){return x;}
    public double y(){return y;}
    public double z(){return z;}
    public Realm realm(){return world;}
    public Encounter raid(){return fight;}
    public double healthRatio(){return health;}
    public boolean visible(Object player){return clear;}
    public boolean sky(Object player){return !world.roof;}
    public boolean day(){return day;}
    public int identity(){return System.identityHashCode(this);}
    public void release(){alive=false;}
    public void rank(int slot,double angle){b.greek.assign(this,b,slot,angle);}
    public boolean standing(){return alive;}
    public void charge(int slot){b.charge(slot);state(b.state());}
    public int charged(){return b.charged();}
    public void state(int state){mode=state;}
    public void face(double a,double v){}
    public boolean move(double a,double h,double v){
        if(!path)return false;
        x=a;y=h;z=v;maxY=max(maxY,y);return true;
    }
    public void signal(int n,int wind){}
    public void marker(double a,double h,double v,boolean active){}
    public void caption(String s){captions.add(s);}
    public void sync(Cue cue){
        if(cue==null)return;
        String packed=cue.encode();
        Cue copy=Cue.decode(cue.kind,packed);
        check(packed.length()<256&&copy!=null&&copy.encode().equals(packed),"wire "+cue.kind.id);
    }
    public Hero hero(Object actor){return (Hero)actor;}
    public void mend(Object actor,float hp){hero(actor).heal(hp);}
    public void healSelf(float hp){health=min(1,health+hp/b.kind.hp);}
    public void summon(String type,double a,double v,int cap){
        limit=cap;
        if(children(type).size()>=cap)return;
        Point origin=p.position;float hp=p.life;
        Duel npc=new Duel(type,world);npc.x=a;npc.y=y;npc.z=v;
        if(type.equals("loki"))npc.b.illusion(true);
        summons.add(npc);p.position=origin;p.life=hp;
    }
    public List<Battle.Fighter> children(String type){
        List<Battle.Fighter> actors=new ArrayList<>();
        for(Duel npc:summons)if(npc.alive&&npc.b.kind.id.equals(type))actors.add(npc);
        return actors;
    }
    public void strike(Object player,Roster.Move m,double a,double v,int power){
        hits++;last=power;pushedX=a;pushedZ=v;
        if(player instanceof Hero)Impacts.strike(this,(Hero)player,b.cue(),a,v,power);
    }
    int sample(Cue cue,int t,double u,double v){
        return new Zones.Test().sample(cue,t,cue.wx(u,v),cue.wz(u,v));
    }
}
