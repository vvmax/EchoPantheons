package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import static java.lang.Math.*;

/** Local movement and perception. A resident never chooses a target two
 * villages away. Path finding itself belongs to the native engine. */
public final class Instinct {
    public interface Local extends Market.Contact {
        void halt();
        void walk(double x,double y,double z,double speed);
        void glide(double vx,double vy,double vz);
        int identity();
        boolean space(double dx,double dy,double dz);
        void motionChanged();
        void face(double x,double z);
        void call(String sound);
    }
    private Point guide,nest,perch;
    // Keep a destination, never a live player reference, after sight is broken.
    private double lastX,lastY,lastZ;
    private int searchUntil;
    private boolean searching;
    double goalX(){return lastX;}
    double goalY(){return lastY;}
    double goalZ(){return lastZ;}
    boolean sees(Realm world,Local m,double x,double eye,double z){
        Kind k=m.species();
        boolean gaze=k.id.equals("medusa")||k.id.equals("athena");
        return Sight.clear(world,m.x(),m.y()+k.height*.83,m.z(),x,eye,z,gaze);
    }
    void spotted(double x,double y,double z,int tick){
        lastX=x;lastY=y;lastZ=z;searchUntil=tick+60;searching=true;
    }
    void forget(){
        if(searching)feet.reset();
        searching=false;
    }
    boolean seek(Realm world,Local m,int tick){
        if(!searching)return false;
        if(tick-searchUntil>=0||abs(lastY-m.y())<1.6&&hypot(lastX-m.x(),lastZ-m.z())<1.65||
                world instanceof Land&&!((Land)world).ready((int)floor(lastX),(int)floor(lastZ))){
            forget();m.halt();return false;
        }
        return true;
    }
    // Keep only the stationary decoy, never the player or their new position.
    // Fliers and swimmers steer every tick. Land mobs reuse one short path.
    private long lureUntil;
    private double lureX,lureY,lureZ;
    private int reroute;
    boolean distract(Realm w,Local m,Battle battle,int tick,Condition c){
        if(c==null||m.species().elite||m.life().helper()||m.life().linked()||battle.busy())return false;
        long now=w.now();
        if(c.cloak<=now&&c.lure<=now)return false;
        forget();
        if(c.lure>now){
            lureUntil=c.lure;lureX=c.decoyX;lureY=c.decoyY;lureZ=c.decoyZ;reroute=tick;
            return followLure(w,m,battle,tick);
        }
        m.halt();
        if(m.species().flying)flight(w,m,battle,tick,false,0,0,0);
        else if(wet())swim.hold(m);
        return true;
    }
    boolean followLure(Realm w,Local m,Battle battle,int tick){
        if(lureUntil==0||battle.busy())return false;
        double dx=lureX-m.x(),dz=lureZ-m.z();
        if(lureUntil<=w.now()||dx*dx+dz*dz>32*32||abs(lureY-m.y())>24
                ||w instanceof Land&&!((Land)w).ready((int)floor(lureX),(int)floor(lureZ))){
            lureUntil=0;m.halt();return false;
        }
        if(m.species().flying)flight(w,m,battle,tick,true,lureX,lureY,lureZ);
        else if(wet())swim(w,m,battle,tick,true,false,lureX,lureY,lureZ);
        else{
            if(dx*dx+dz*dz>.04)m.face(dx,dz);
            if(dx*dx+dz*dz<1.6&&abs(m.y()-lureY)<1.5)m.halt();
            else if(tick-reroute>=0){m.walk(lureX,lureY,lureZ,1);reroute=tick+20;}
        }
        return true;
    }
    final Footwork feet=new Footwork();
    private Flight flight;
    private Swim swim;
    int motion(){return flight!=null?flight.mode():swim!=null?swim.mode():0;}
    boolean wet(){return swim!=null&&swim.mode()!=0;}
    void swim(Realm w,Local m,Battle battle,int tick,boolean live,boolean anchored,double x,double y,double z){
        if(!live||anchored){
            swim.idle(w,m,tick,anchored||battle.busy()||battle.sealed()||battle.restingGuard());return;
        }
        if(!wet())return;
        if(battle.busy()||battle.sealed()||battle.restingGuard()||m.species().elite&&battle.quiet())swim.hold(m);
        else swim.chase(m,x,y,z);
    }
    void flight(Realm w,Local m,Battle battle,int tick,boolean live,double x,double y,double z){
        if(battle.busy()){flight.stop(m);return;}
        if(battle.weakened()){flight.land(m);return;}
        if(live)flight.pursue(m,x,y,z,tick);
        else flight.idle(w,m,nest,tick);
    }
    private int rest,travel,warn,huddle,returning,aggro;
    private boolean hiding;
    private double awayX,awayZ;
    private long nextSeed;
    public boolean forage(Realm w,Market.Contact c){
        return c.species().id.equals("northern_raven")&&guide==null&&rest==0&&huddle==0&&w.now()>=nextSeed;
    }
    public boolean offered(Realm w,Local bird,Pilgrim owner){
        if(owner==null||owner.observer()||!owner.alive()||!forage(w,bird))return false;
        Point sign=Market.find(w,bird);
        if(sign==null)return false;
        bird.lead(sign);
        nextSeed=w.now()+1200;
        owner.data().meet(bird.species().id);
        owner.notice(new Regions.Bearing(sign,bird.species().id,true).describe(owner.pos(),owner.lang()));
        return true;
    }
    public void trade(Local m,Pilgrim p){
        m.halt();forget();feet.reset();m.face(p.x()-m.x(),p.z()-m.z());rest=600;
    }
    public void lead(Point dest){
        guide=dest;perch=null;travel=340;rest=0;
    }
    public double speed(Kind k,double hp){
        switch(k.id){
            case "thor":return hp<=.5?1.21:1.05;
            case "vodyanoy":case "sobek":case "poseidon":
            case "nile_crocodile":case "kappa_elder":case "kappa_scout":return 1;
            default:return 1.05;
        }
    }
    public int sight(Kind k){
        switch(k.id){
            case Retinue.GUARD:return 24;
            case Retinue.LEECH:return 9;
            case "draugr_archer":case "spartoi_archer":return 20;
            case "runic_wolf":case "karasu_tengu":case "mummy_spearman":case "harpy":case "upyr":return 18;
            case "forest_lesser":case "scarab_cluster":case "karakasa_obake":return 12;
            case "frost_wight":case "hitodama":case "bronze_automaton":return 14;
            default:return k.elite?28:16;
        }
    }
    private int tether(Kind k){
        switch(k.id){
            case "nile_crocodile":case "kappa_scout":return 16;
            case "runic_wolf":return 24;
            case "satyr":case "domovoy":case "dvergr_smith":return 4;
            default:return k.temper.equals("hostile")?32:12;
        }
    }
    public boolean territorial(){return aggro>0;}
    /** A random walk cannot interrupt a cast, a march home or a player's guide.
     * Native goals run before custom server AI and can replace its current path. */
    boolean freeLook(Local m,Battle battle,boolean target,int still){
        return !target&&still<=0&&!m.life().linked()&&!m.life().helper()&&!searching
                &&!battle.busy()&&!battle.staggered()&&!battle.sealed()
                &&huddle==0&&returning==0&&rest==0&&guide==null&&!hiding&&lureUntil==0;
    }
    boolean stroll(Local m,Battle battle,boolean target,int still){
        Kind k=m.species();
        return !k.flying&&!wet()&&freeLook(m,battle,target,still)
                &&(m.life().home==null||tether(k)>4);
    }
    public boolean inspect(Local m,Pilgrim p,int action){
        Kind k=m.species();
        if(!p.alive()||p.observer())return false;
        if(!p.data().seen(k.id))p.data().meet(k.id);
        if(action>0&&action<=k.moves.length)p.data().observe(k.id,action);
        if(!k.id.equals("nile_crocodile")||nest==null||!p.eligible())return false;
        double d=p.distance(nest);
        if(d<=25&&warn==0){
            warn=80;m.call("hiss");
            p.notice(p.tr("§eКрокодил шипит у гнезда. Отойдите.","§eThe crocodile hisses by its nest. Back away."));
        }
        if(d<=4){aggro=160;return true;}
        return false;
    }
    public void recoil(Local m,double x,double z){
        aggro=240;rest=0;travel=0;guide=null;forget();feet.reset();
        Kind k=m.species();
        if(k.temper.equals("passive")||k.id.equals("satyr")||k.id.equals("forest_lesser")){
            awayX=x;awayZ=z;huddle=k.temper.equals("passive")?72:24;
        }
    }
    /** Returns true while interaction, retreat or leash takes precedence over combat. */
    public boolean patrol(Realm w,Local m,boolean busy,int tick){
        Kind k=m.species();
        if(k.aquatic){
            if(swim==null)swim=new Swim();
            swim.begin(w,m);
        }
        if(k.elite||m.life().helper()&&!k.flying)return false;
        if(k.flying){
            if(flight==null)flight=new Flight();
            flight.begin(w,m);
        }
        if(warn>0)warn--;
        if(aggro>0)aggro--;
        if(nest==null){
            nest=new Point((int)floor(m.x()),(int)floor(m.y()),(int)floor(m.z()));
            Point base=m.life().home;
            if(base!=null){
                Archive.Site site=w.archive().site(base);
                if(site!=null){
                    if(m.life().room>=Ecology.RAIDER)nest=base;
                    else if(m.life().room==0&&site.has("home"))nest=Point.parse(site.get("home"));
                    else nest=base;
                }
            }
        }
        if(busy){feet.reset();return false;}
        boolean exposed=k.id.equals("upyr")&&w.day()>0&&w.day()<12000&&w.sky(at(m));
        if(exposed){
            if(!hiding||tick%20==0)seekShade(w,m);
            hiding=true;
            return true;
        }
        hiding=false;
        if(huddle>0){
            if(k.flying)flight.flee(m,awayX,awayZ);
            else if(huddle%24==0)Footwork.flee(w,m,awayX,awayZ,4);
            huddle--;
            return true;
        }
        if(guide!=null&&travel>0){
            travel--;
            if(perch==null)perch=k.flying?Flight.perch(w,m,guide):guide;
            double a=perch.x+.5-m.x(),b=perch.z+.5-m.z();
            double horizontal=hypot(a,b);
            m.face(a,b);
            if((k.flying?horizontal<.18&&abs(perch.y-m.y())<.38:horizontal<1.6)||travel==0){
                if(k.flying)flight.land(m);
                m.face(guide.x+.5-m.x(),guide.z+.5-m.z());
                guide=null;travel=0;rest=160;m.halt();m.call("thanks");return true;
            }
            if(k.flying)flight.toward(m,perch,true);
            else if(wet())swim.toward(m,guide);
            else if(tick%16==0)m.walk(guide.x+.5,guide.y,guide.z+.5,1.08);
            return true;
        }
        if(rest>0){
            rest--;
            if(k.flying)flight.land(m);
            else if(wet())swim.hold(m);
            else if(tick%5==0)m.halt();
            return true;
        }
        if(m.life().home==null&&!k.aquatic)return false;
        double d=nest.distanceSq(m.x(),m.y(),m.z());
        int limit=tether(k);
        if(d>limit*limit||returning>0&&d>9){
            lureUntil=0;
            if(k.flying)flight.toward(m,nest,false);
            else if(wet())swim.toward(m,nest);
            else if(returning%20==0&&w.loaded(nest))m.walk(nest.x+.5,nest.y,nest.z+.5,1.15);
            returning++;
            aggro=0;return true;
        }
        returning=0;
        if(limit==4&&aggro==0&&tick%5==0)m.halt();
        return false;
    }
    private static Point at(Local m){return new Point((int)floor(m.x()),(int)floor(m.y()),(int)floor(m.z()));}
    private void seekShade(Realm w,Local m){
        Point p=at(m);
        for(int r=2;r<=8;r+=2)for(int[] dir:Blueprint.RING){
            Point q=p.offset(r*dir[0]/3,r*dir[1]/3);
            if(!w.loaded(q)||w.sky(q)||!w.solid(q.plus(0,-1,0))||w.barrier(q,false)||w.barrier(q.plus(0,1,0),false))continue;
            m.walk(q.x+.5,q.y,q.z+.5,1.3);
            return;
        }
        if(w.loaded(nest))m.walk(nest.x+.5,nest.y,nest.z+.5,1);
    }
}
