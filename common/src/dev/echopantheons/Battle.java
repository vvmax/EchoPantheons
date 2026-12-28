package dev.echopantheons;

import java.io.*;
import java.util.*;
import static java.lang.Math.*;
import dev.echopantheons.Roster.*;

/** Server-authoritative clock. Windup, execution, recovery and neutral time
 * are separate, so walking into melee cannot skip a special's recovery. */
public final class Battle {
    public interface Fighter {
        double x();double y();double z();
        double healthRatio();
        boolean visible(Object target);
        boolean sky(Object target);
        void face(double x,double z);
        boolean move(double x,double y,double z);
        void signal(int move,int wind);
        void marker(double x,double y,double z,boolean active);
        void summon(String type,double x,double z,int cap);
        void strike(Object player,Move move,double dx,double dz,int power);
        default Realm realm(){return null;}
        default int identity(){return 0;}
        default List<Fighter> children(String type){return Collections.emptyList();}
        default void release(){}
        default void crack(Point point,int stage){}
        default void charge(int slot){}
        default int charged(){return -1;}
        default void rank(int slot,double angle){}
        default boolean standing(){return true;}
        default void petrified(Object actor){}
        default void waitHere(int ticks){}
        default double alliedCover(Cue cue){return cue.move.reach;}
        default boolean day(){return false;}
        default boolean canBlink(double x,double y,double z){return true;}
        default boolean blink(double x,double y,double z){return move(x,y,z);}
        default void crosswind(double x,double z,double radius){}
        default void state(int state){}
        default void sync(Cue cue){}
        default void caption(String text){}
        default void blockedBy(Hero player,boolean precise){}
        default Hero hero(Object target){return null;}
        default double floor(){return y();}
        default Encounter raid(){return null;}
        default Encounter party(){return raid();}
        default double aim(){return y()+1;}
        default boolean visible(Object player,Cue cue){return visible(player);}
        default boolean exposed(Object player,Cue cue){return sky(player);}
        default void healSelf(float hp){}
        default void mend(Object player,float hp){}
    }
    static final Move KNIFE=new Move("12 10 bolt 4 14 .56 cut Нож");
    public final Kind kind;
    final Egypt egypt;
    final Greek greek;
    final Finale finale;
    private final Set<UUID> hit=new HashSet<>();
    private final Map<UUID,Integer> touched=new HashMap<>();
    private final Map<UUID,Integer> contact=new HashMap<>();
    private final Map<UUID,Integer> exposure=new HashMap<>();
    private final Map<UUID,Integer> lastGaze=new HashMap<>();
    private final Zones.Test test=new Zones.Test();
    // Only the synchronous strike below may identify a missile to a native
    // damage callback. Other damage by the same caster is not a projectile.
    private int missile=-1;
    int missile(){return missile;}
    void intercept(Cue incoming,int part){
        if(!active()||cast!=incoming||part<0||part!=missile)return;
        if(move.shape.equals("shards")){
            if(!cast.flyingShard(part,clock))return;
            cast.u[part]=0;
            dirty=true;
            return;
        }
        // A caught throw cannot strike another participant or start a new
        // return leg. Retire on the next tick with normal recovery.
        reflected=true;
    }
    private final Motion path=new Motion();
    private UUID marked;
    private int used;
    private Cue cast;
    private Move move;
    private boolean illusion,blocked,reflected,dirty,resuming,retiring;
    // Replay the warning visually. The server must not replay movement,
    // target locks or objectives that already happened before an unload.
    private int frozenThrough=Integer.MIN_VALUE;
    private boolean warningOnly(){return busy()&&clock<0&&(cast.resume>0||clock<=frozenThrough);}
    private boolean replaying(){return resuming||busy()&&clock< -1&&(cast.resume>0||clock+1<=frozenThrough);}
    private int clock,rest=10,pause,sequence,phase=1,last,waited,melee,calls,ride,age;
    private int stun,sun,immune,stone,cursor,follow,disguise;
    static final int SHADE=1,PETRIFIED=2,DAZED=4,BEAST=8,FOLDED=16,SPIRIT=32,BOW=64;
    private double x,y,z,dx,dz,range;
    public void illusion(boolean enabled){illusion=enabled;}
    public Cue cue(){return retiring?null:cast;}
    public boolean staggered(){return stun>0;}
    public int state(){
        int mode=(illusion?SHADE:0)|(stone>0?PETRIFIED:stun>0?DAZED:0);
        if(immune>0&&kind.id.equals("karakasa_obake"))mode|=FOLDED;
        if(stun>0&&kind.id.equals("kappa_elder"))mode|=BOW;
        if(charged()>=0)mode|=SPIRIT;
        return mode|(finale!=null?finale.mode():greek!=null?greek.mode():egypt!=null?egypt.mode():0);
    }
    void charge(int slot){if(kind.id.equals("hitodama")&&slot>=0&&slot<2)cursor=slot+1;}
    int charged(){return cursor>0&&kind.id.equals("hitodama")&&immune==0?cursor-1:-1;}
    public boolean arrow(Fighter f){
        if(!kind.id.equals("karakasa_obake")||immune>0||busy())return false;
        immune=30;f.state(state());f.signal(-1,0);return true;
    }
    /** A successful attack can reveal the original Loki only once per set. */
    public void cancel(Fighter f){
        if(cast!=null&&kind.group==2)Japan.close(f,cast);
        restore(sequence,seals);
        f.state(state());f.signal(0,0);f.sync(null);
    }
    public void wounded(Fighter f,Hero striker){wounded(f,striker,1);}
    public void wounded(Fighter f,Hero striker,int category){
        if(striker==null||!striker.eligible())return;
        if(greek!=null&&greek.hit(this,f,striker,category))return;
        if(charged()>=0){immune=75;f.state(state());}
        if(guarding()&&kind.id.equals("perun")&&!front(striker.x(),striker.z())){
            reflected=true;weaken(40);f.caption("Уязвимость +20%");
            if(f.raid()!=null)f.raid().objective(striker.id());
        }
        if(guarding()&&kind.id.equals("draugr_warrior")&&!front(striker.x(),striker.z())){
            reflected=true;return;
        }
        if(!illusion&&kind.id.equals("loki")&&disguise>0){
            List<Fighter> copies=f.children("loki");
            if(copies.isEmpty())return;
            for(Fighter actor:copies)actor.release();
            disguise=follow=0;
            daze(f,40,false,"Разоблачён");
            if(f.raid()!=null)f.raid().objective(striker.id());
        }
    }
    void daze(Fighter f,int ticks,boolean petrified,String label){
        if(busy())finish(f);
        stun=ticks;stone=petrified?ticks:0;rest=pause=follow=0;
        f.state(state());f.caption(label);
    }
    private void bow(Fighter f){
        for(Pilgrim p:f.realm().nearby(f.x(),f.z(),6)){
            if(!(p instanceof Hero))continue;
            Hero hero=(Hero)p;UUID id=p.id();
            double d=hypot(f.x()-p.x(),f.z()-p.z());
            if(!p.crouching()||d<3||d>6||abs(f.y()-p.y())>1.5||!Objectives.eligible(f,p)||
                    !hero.faces(f.x(),f.z(),.93)||abs(hero.lookY())>.81||
                    !Sight.clear(f.realm(),p.x(),hero.eye(),p.z(),f.x(),f.y()+1.1,f.z(),false)){
                channel.remove(id);continue;
            }
            int steps=station.getOrDefault(id,-2)==age-1?channel.getOrDefault(id,0)+1:1;
            station.put(id,age);channel.put(id,steps);
            if(steps>=20){
                channel.clear();station.clear();immune=240;weaken(50);
                daze(f,50,false,"Поклон • уязвимость +25%");
                if(f.raid()!=null)f.raid().objective(id);
                break;
            }
        }
    }
    public boolean pause(Fighter f){
        // Players can still attack during a repeated warning. Athena's
        // resistance and the other visible armor states run in real ticks.
        if(greek!=null&&greek.tick(this,f))return true;
        if(retiring){tick(f,false,0,0);return true;}
        if(replaying())return false;
        if(egypt!=null)egypt.tick(this,f);
        if(immune>0&&--immune==0)f.state(state());
        if(stun==0&&immune==0&&!busy()&&kind.id.equals("kappa_elder")&&f.realm()!=null)bow(f);
        if(stun>0){
            if(stone>0)stone--;
            if(--stun==0){f.state(state());f.caption("");}
            timers();return true;
        }
        if(kind.id.equals("mountain_troll")&&immune==0){
            sun=f.day()&&f.sky(f)?sun+1:0;
            if(sun>=100){
                daze(f,60,true,"Окаменение • уязвимость +25%");
                sun=0;immune=260;return true;
            }
        }
        return false;
    }
    public boolean defend(Fighter f,Object actor,Hero p){
        if(p==null||!p.eligible()||!guarding()||!front(p.x(),p.z()))return false;
        Encounter group=f.party();
        if(group!=null&&(!group.accepts(p.id())||!group.involved(p)))return false;
        double a=p.x()-x,b=p.z()-z,d=max(.01,hypot(a,b));
        if(parry()&&d<=5&&f.visible(actor,cast))f.strike(actor,move,a/d,b/d,move.damage);
        return true;
    }
    public boolean busy(){return cast!=null&&!retiring;}
    public boolean active(){return busy()&&clock>=0;}
    public boolean checking(){
        if(!busy()||warningOnly())return false;
        return active()||finale!=null&&cast.action==Convergence.SAND_SHADOW||
            clock>=-10&&kind.id.equals("stribog")&&move.shape.equals("fan")&&phase>1;
    }
    public boolean transitioning(){return busy()&&cast.action==Cue.PHASE;}
    public boolean quiet(){return !busy()&&rest>0;}
    boolean restingGuard(){return quiet()&&last==2&&kind.id.equals(Retinue.GUARD);}
    public int phase(){return phase;}
    int fury(){return egypt==null?0:egypt.fury();}
    String condition(Encounter fight,long now){
        String info=adaptation();
        if(fight!=null&&kind.id.equals("tyr"))info+=fight.warning(now);
        return info.startsWith(" • ")?info.substring(3):info;
    }
    public boolean weakened(){return vulnerable>0;}
    void weaken(int ticks){vulnerable=max(vulnerable,ticks);}
    void change(){dirty=true;}
    void follow(int slot){follow=slot;}
    void recover(int ticks){rest=max(rest,ticks);}
    void chain(int slot){follow=slot;rest=pause=0;}
    boolean enter(UUID player,int tile){
        if(tile<0){station.remove(player);return false;}
        Integer old=station.put(player,tile);
        return old==null||old!=tile;
    }
    boolean consume(int bit){
        if((used&bit)!=0)return false;
        used|=bit;return true;
    }
    public String label(){
        if(cast==null)return "";
        if(transitioning())return "Фаза "+phase;
        return (cast.magic()?"✧ ":"")+move.name+adaptation()+(cast.has(Cue.ENRAGED)?" • ярость +20%":"");
    }
    public int sequence(){return sequence;}
    public int clock(){return clock;}
    public boolean marking(){return busy()&&!warningOnly()&&move.shape.equals("mark")&&clock==-cast.wind;}
    public void extraMark(double px,double pz){
        if(!marking())return;
        int n=cast.marks;cast.add(px,pz);
        if(cast.marks!=n)dirty=true;
    }
    public void publish(Fighter f){if(dirty){f.sync(cast);dirty=false;}}
    public boolean guarding(){return active()&&!reflected&&(move.shape.equals("guard")||move.shape.equals("parry"));}
    public boolean parry(){
        if(!guarding()||!move.shape.equals("parry"))return false;
        reflected=true;return true;
    }
    public boolean front(double px,double pz){
        double u=px-x,v=pz-z;
        return u*dx+v*dz>=hypot(u,v)*cos(toRadians(move==null?60:move.width));
    }
    public String adaptation(){return greek==null?"":greek.label();}
    public Battle(Kind kind){
        this.kind=kind;
        egypt=kind.group==3?new Egypt(kind.id):null;
        greek=kind.group==4?new Greek(kind.id):null;
        finale=kind.rank.equals("final")?new Finale():null;
    }
    public int seals;
    private int vulnerable;
    private double roomX,roomZ;
    private int stepBack;
    /** A heavy rush can leave the camera inside a beak, horns or a helmet.
     * On contact, take a few short recovery steps. The victim is not moved.
     * Never walk backwards over a ledge or keep chasing a retreating player. */
    private void clearance(Fighter f,double tx,double tz){
        if(stepBack==0)return;
        Realm w=f.realm();
        if(w==null){stepBack=0;return;}
        double u=f.x()-tx,v=f.z()-tz,d=hypot(u,v);
        if(stepBack<0){
            if(d>=(kind.id.equals("sobek")?1.96:1.55)){stepBack=0;return;}
            double length=kind.id.equals("sobek")?2.16:min(2.07,1.43+kind.width*.34);
            stepBack=(int)ceil((length-d)/.22);
            double distance=(length-d)/max(1,stepBack);
            roomX=(d>.02?u/d:-dx)*distance;
            roomZ=(d>.02?v/d:-dz)*distance;
        }
        double x=f.x()+roomX,z=f.z()+roomZ;
        Point ground=new Point((int)floor(x),(int)floor(f.y()+.06)-1,(int)floor(z));
        Encounter group=f.raid();
        if(group!=null&&!group.inside(x,f.y(),z)){stepBack=0;return;}
        if(d>2.2||!w.loaded(ground)||!w.solid(ground)&&!(kind.aquatic&&Swim.water(w,ground.x,ground.y,ground.z))
            ||!f.move(x,f.y(),z)){stepBack=0;return;}
        stepBack--;
        if(d>.15)f.face(-u/d,-v/d);
    }
    private final Map<UUID,Integer> channel=new HashMap<>();
    private final Map<UUID,Integer> station=new HashMap<>();
    public float incoming(float health,float maxHealth,float amount){
        if(active()&&move.shape.equals("reflect")&&!cast.gone(6))amount*=.2f;
        if(stone>0)amount*=1.25f;
        if(vulnerable>0&&(kind.id.equals("kappa_elder")||kind.id.equals("amaterasu")))return amount*1.25f;
        if(finale!=null)return Finale.incoming(this,health,maxHealth,amount);
        return vulnerable>0?amount*1.2f:amount;
    }
    public boolean sealed(){return finale!=null&&phase>=2&&seals!=Finale.ALL;}
    /** Cancel spatial effects before a leash teleport. */
    public void restore(int step,int done){
        sequence=max(0,step);seals=done&31;
        channel.clear();station.clear();vulnerable=0;
        rest=25;pause=0;cast=null;move=null;hit.clear();exposure.clear();lastGaze.clear();
        resuming=retiring=dirty=blocked=reflected=false;stun=stone=follow=disguise=stepBack=0;
        frozenThrough=Integer.MIN_VALUE;
        touched.clear();contact.clear();
    }
    private int neutral(){
        if(!kind.elite)return 0;
        if(finale!=null)return sealed()||phase>=3?0:36;
        if(kind.chief)return phase==1?36:26;
        if(kind.rank.equals("mini"))return phase==1?40:30;
        return phase==1?45:22;
    }
    private void timers(){
        age++;
        if(vulnerable>0)vulnerable--;
        if(melee>0)melee--;
        if(calls>0)calls--;
        if(ride>0)ride--;
        if(disguise>0)disguise--;
    }
    public void idle(){
        stepBack=0;timers();
        if(rest>0)rest--;
        else if(pause>0)pause--;
    }
    private static boolean summons(Move m){return m.shape.equals("call")||m.shape.equals("mirror");}
    private boolean possible(Move m,double distance){
        if((summons(m)||m.shape.equals("drums"))&&calls>0)return false;
        if(m.shape.equals("reflect")&&ride>0)return false;
        if((m.shape.equals("night")||m.shape.equals("phalanx"))&&calls>0)return false;
        if(kind.id.equals("loki")&&m.shape.equals("swap")&&disguise<=m.wind)return false;
        switch(m.shape){
            case "slam":case "fist":case "tactic":case "lunge":case "jaws":case "paw":case "gaze":case "combo":case "cone":case "line":case "bolt":case "pierce":
            case "dash":case "guard":case "parry":case "fan":case "axe":case "snake":case "discs":
                return distance<=m.reach;
            case "leap":return distance<=(kind.elite?14:7);
            default:return true;
        }
    }
    private int choose(double distance){
        int n=kind.moves.length,offset=0;
        if(kind.id.equals(Retinue.GUARD)){
            if(distance<=6&&ride==0&&(distance>3.5||last==1))return 2;
            return distance<=3.5?1:0;
        }
        if(kind.id.equals(Retinue.LEECH))return distance<=9&&calls==0?1:0;
        if(kind.id.equals("solar_scarab")&&!kind.inPhase(3,phase))return last==1?2:distance<=12.4?1:0;
        if(kind.id.equals("ra")){
            if(kind.inPhase(4,phase)&&last!=4&&calls==0)return 4;
            if(kind.inPhase(3,phase))return last%3+1;
            return last==1?2:1;
        }
        if(kind.id.equals("amaterasu")&&phase>=3){
            if(last==4)return (sequence/3)%2+1;
            if(last==1||last==2)return ride==0?3:0;
            return 4;
        }
        if(finale!=null)return Convergence.choose(phase,sequence,last,age);
        if(kind.chief&&n==4){
            if(!kind.inPhase(4,phase)||kind.id.equals("odin")&&ride>0)n=3;
            if(phase==3&&kind.id.equals("odin")&&ride==0&&last!=4&&possible(kind.moves[3],distance))return 4;
        }
        if(n==0)return 0;
        if(kind.id.equals("odin")&&phase==3&&last!=4&&ride>0)return 0;
        int target=sequence%n;
        if(sequence<min(n,3)){
            if(possible(kind.moves[offset+target],distance))return offset+target+1;
            // Spend a short time closing the distance before substituting a ranged move.
            if(++waited<60)return 0;
        }
        int start=Math.floorMod(sequence*31+kind.number*13+age/20,n);
        for(int i=0;i<n;i++){
            int candidate=offset+(start+i)%n;
            if(n>1&&candidate+1==last)continue;
            if(possible(kind.moves[candidate],distance))return candidate+1;
        }
        return 0;
    }
    private void resetPose(Cue c){
        cast=c;move=c.move;
        x=c.x;y=c.y;z=c.z;dx=c.dx;dz=c.dz;range=c.range;
        clock=-c.wind;
    }
    void start(Fighter f,int action,int stage,double tx,double tz){
        phase=stage;waited=stepBack=0;
        frozenThrough=Integer.MIN_VALUE;retiring=resuming=false;
        if(kind.id.equals("amaterasu")&&action==3){
            double cx=f.x(),cz=f.z();
            if(f.raid()!=null){
                Point center=f.raid().center;
                cx=center.x+.5;cz=center.z+.5;
                f.blink(cx,center.y+1.01,cz);
            }
            Point mirror=Blueprint.get(kind.id).find("mirror",sequence%4).offset;
            tx=cx+mirror.x;tz=cz+mirror.z;
        }
        double a=tx-f.x(),b=tz-f.z(),d=hypot(a,b);
        double fx=d<.001?1:a/d,fz=d<.001?0:b/d;
        double r=min(d,kind.elite?24:8);
        Cue c=new Cue(kind,action,phase,sequence,f.x(),f.y(),f.z(),fx,fz,r);
        boolean continuation=action==follow&&(!kind.id.equals("leshy")||(used&1)!=0);
        if(action<=kind.moves.length)c.wind=Sequence.wind(kind,action,stage,continuation);
        c.floor=f.floor();
        c.pitch=max(-.9,min(.9,(f.aim()-c.y-c.origin())/max(1,d)));
        if(c.move.shape.equals("hammer"))c.pitch=max(-.1,min(.1,c.pitch));
        Tactics.prepare(f,c,tx,tz,cursor);
        if(finale!=null){
            Convergence.prepare(f,c,tx,tz);
            if(action==Cue.PHASE&&phase==4){cursor=0;Finale.release(f);}
        }
        if(c.move.shape.equals("mark"))cursor=cursor>=100000000?0:cursor+4;
        if(continuation&&kind.id.equals("leshy")&&action==1)c.flags|=Cue.ECHO;
        marked=null;
        if(kind.group==1)marked=Slavic.prepare(f,c,tx,tz);
        if(greek!=null)marked=greek.prepare(f,c,tx,tz,action==follow);
        if(egypt!=null){
            station.clear();
            marked=egypt.prepare(f,c,tx,tz);
            f.state(state());
        }
        if(kind.group==2){
            Japan.prepare(f,c);
            if(action==follow&&kind.id.equals("daitengu"))c.flags|=Cue.ECHO;
        }
        Tactics.lane(f,c);
        follow=0;
        resetPose(c);
        if(action<Cue.PHASE){
            last=action;sequence=sequence==Integer.MAX_VALUE?3:sequence+1;
            if(summons(move)||sealed())calls=400;
            if(action==2&&kind.id.equals(Retinue.GUARD))ride=120;
            if(kind.id.equals(Retinue.LEECH))calls=60;
            if(move.shape.equals("drums"))calls=200;
            if(move.shape.equals("night"))calls=240;
            if(move.shape.equals("phalanx"))calls=400;
            if(move.shape.equals("reflect"))ride=400;
            if(action==4&&kind.id.equals("odin"))ride=240;
        }
        if(action==Cue.MELEE)melee=kind.pace();
        if(action==Cue.KNIFE)sequence++;
        holdHelpers(f,c);
        touched.clear();contact.clear();
        blocked=false;reflected=false;hit.clear();exposure.clear();lastGaze.clear();
        f.face(dx,dz);f.signal(action,c.wind);dirty=true;
    }
    // The chosen copy was struck. Only the warning is interruptible.
    // Once the actors have changed places the blast is independent of them.
    void lostCopy(Fighter f,int identity){
        if(!busy()||!move.shape.equals("swap")||clock>=0||cast.resume>0||
            cast.marks==0||cast.special!=identity||cast.broken!=0)return;
        interruptSwap(f);
        publish(f);
    }
    private void interruptSwap(Fighter f){
        cast.broken=1;
        dirty=true;
        f.caption("Подмена сорвана");
    }
    private boolean swap(Fighter f){
        if(cast.marks==0||cast.broken!=0)return false;
        for(Fighter clone:f.children("loki")){
            if(clone.identity()!=cast.special)continue;
            double ax=clone.x(),ay=clone.y(),az=clone.z();
            if(hypot(ax-cast.wx(cast.u[0],cast.v[0]),az-cast.wz(cast.u[0],cast.v[0]))>1.5)return false;
            // Exchange the occupied endpoints. The straight segment may
            // pass through the altar, runestones or walls of the temple.
            if(!clone.canBlink(x,y,z)||!f.blink(ax,ay,az))return false;
            if(clone.blink(x,y,z))return true;
            f.blink(x,y,z);
            return false;
        }
        return false;
    }
    // A saved helper's own countdown can be shorter than the fresh
    // warning after a restart. Renew the hold, never the summon or its
    // lifetime. A swap that has already happened only has its blast left.
    private void holdHelpers(Fighter f,Cue c){
        if(c.resume==0&&c.broken==0&&kind.id.equals("loki")&&c.move.shape.equals("swap")&&c.marks>0){
            for(Fighter actor:f.children("loki"))if(c.special==actor.identity()){
                actor.waitHere(c.wind+1);
                break;
            }
        }else if(c.move.shape.equals("scales")){
            Egypt.holdGuards(f,c.wind+c.duration-c.resume);
        }
    }
    private boolean coreWindow(){
        if(finale==null||phase!=4||++cursor<2)return false;
        cursor=0;rest=60;pause=0;weaken(60);
        return true;
    }
    private void finish(Fighter f){
        int action=cast.action;
        if(!kind.flying&&kind.elite&&!blocked){
            switch(move.shape){
                case "dash":case "lunge":case "leap":case "charge":stepBack=-1;break;
            }
        }
        if(action==Cue.MELEE){
            rest=0;
        }else if(action==Cue.PHASE){
            rest=8;pause=0;
        }else{
            rest=move.recovery;
            if(kind.id.equals("hades")&&move.shape.equals("beats"))rest-=6;
            pause=illusion?0:neutral();
            if(kind.id.equals("loki")&&!illusion){
                if(action==1||action==2&&disguise>move.recovery+26){
                    follow=action+1;pause=0;
                }
            }
            if(coreWindow())f.state(state());
            if(egypt!=null)egypt.finish(this,f,cast);
            if(greek!=null)greek.finish(this,f,cast,hit.isEmpty());
            if(kind.group==2){
                Japan.close(f,cast);
                if(kind.id.equals("fujin")&&action==2&&phase>1||
                        kind.id.equals("amaterasu")&&action==2&&phase==2){
                    follow=1;rest=pause=0;
                }
                if(kind.id.equals("oni_chieftain")&&action==3&&phase>1||
                        kind.id.equals("daitengu")&&action==2&&phase>1&&!cast.has(Cue.ECHO)){
                    follow=2;rest=pause=0;
                }
                if(kind.id.equals("tsukuyomi")&&action==1){follow=2;pause=0;}
                if(kind.id.equals("karasu_tengu")&&action==1)weaken(30);
            }
            if(kind.id.equals("perun")&&phase>=3&&action==1){
                follow=2;rest=16;pause=0;
            }
            if(kind.id.equals("leshy")&&phase>=2&&action==2&&consume(1)){
                follow=1;rest=pause=0;
            }
            if(kind.id.equals("valkyrie_trial")&&action==1&&phase>1){
                follow=2;rest=pause=0;
            }
        }
        cast=null;move=null;hit.clear();exposure.clear();lastGaze.clear();dirty=false;
        frozenThrough=Integer.MIN_VALUE;resuming=retiring=false;
        f.signal(0,0);f.sync(null);
    }
    public void tick(Fighter f,boolean target,double tx,double tz){
        if(retiring){
            // The last hit was already applied, but its normal recovery,
            // follow-up, mirror cleanup etc. still need the native fighter.
            retiring=false;timers();finish(f);return;
        }
        // Timers advance with the simulation tick we are about to run.
        // A re-announcement must not consume stun windows or cooldowns.
        if(!replaying())timers();
        if(stun>0)return;
        if(resuming){
            resuming=false;dirty=true;holdHelpers(f,cast);
            f.face(dx,dz);f.signal(cast.action,cast.wind);
        }else if(!busy()){
            if(target&&kind.id.equals("medusa")&&f.realm()!=null){
                for(Pilgrim p:f.realm().nearby(tx,tz,.51))if(p instanceof Hero&&hypot(p.x()-tx,p.z()-tz)<.51
                    &&((Hero)p).state().stone>p.now())return;
            }
            int next=sealed()?2:kind.phase(f.healthRatio());
            if(kind.elite&&!illusion&&next>phase){
                if(kind.id.equals("amaterasu")&&phase==2)last=0;
                start(f,Cue.PHASE,phase+1,tx,tz);
            }
            else if(rest>0){
                if(target)clearance(f,tx,tz);else stepBack=0;
                rest--;return;
            }
            else if(pause>0){
                pause--;
                if(kind.elite&&target&&melee<=0&&hypot(tx-f.x(),tz-f.z())<=kind.touch(phase).reach)
                    start(f,Cue.MELEE,phase,tx,tz);
                else return;
            }else{
                if(!target||kind.moves.length==0||sealed()&&calls>0)return;
                if(illusion&&sequence>=3)return;
                int action=illusion?Cue.KNIFE:follow>0?follow:choose(hypot(tx-f.x(),tz-f.z()));
                if(action==0)return;
                start(f,action,phase,tx,tz);
            }
        }else{
            clock++;
            if(clock==0&&cast.resume>0)clock=cast.resume;
        }
        if(clock>=cast.duration||reflected||transitioning()&&clock>=0){
            if(transitioning()&&kind.id.equals("draugr_jarl")&&phase==2)
                f.summon("draugr_warrior",cast.wx(0,-3),cast.wz(0,-3),2);
            finish(f);return;
        }
        f.face(dx,dz);
        if(warningOnly()){
            if(move.shape.equals("lunge")||move.shape.equals("tactic"))
                f.face(cos(cast.heading()+cast.turn),sin(cast.heading()+cast.turn));
            return;
        }
        if(move.shape.equals("eight")){
            for(int i=0;i<8;i++){
                int k=Sequence.head(i,phase);
                if(clock==Sequence.bite(k,phase)-(i==0||phase>1&&i==4?20:11))f.caption("Укус "+(i+1)+"/8  •  Голова "+(k+1));
            }
            if(phase>1&&clock==43)f.caption("Разворот • 8 → 5");
        }
        if(finale!=null)Convergence.tick(this,f,cast,clock);
        if(kind.group==1)Slavic.tick(this,f,cast,clock,marked);
        if(egypt!=null)egypt.action(this,f,cast,clock,marked);
        if(greek!=null&&greek.action(this,f,cast,clock,marked))return;
        if(kind.group==2){
            Japan.tick(this,f,cast,clock);
            if(clock>=0&&Japan.returned(f,cast)){
                daze(f,100,false,"Солнце возвращено • уязвимость +25%");weaken(100);return;
            }
        }
        if(move.shape.equals("half")&&phase>1&&clock==20)f.caption("Смена половины • 1 с");
        if(transitioning())return;
        if(clock<0){
            if(path.project(cast,clock,f.y())&&!f.move(path.x,path.y,path.z))finish(f);
            return;
        }
        execute(f);
    }
    private void execute(Fighter f){
        String s=move.shape;
        if((cast.projectile()||s.equals("hammer")&&!cast.returning(clock))&&Tactics.clipShot(f,cast,clock))dirty=true;
        if(clock==0){
            f.signal(-1,0);
            if(summons(move)){
                int count=Sequence.summons(kind,move,phase);
                for(int i=0;i<count;i++){
                    double a=i*2*PI/count;
                    double u=i<cast.marks?cast.u[i]:3*cos(a),v=i<cast.marks?cast.v[i]:3*sin(a);
                    f.summon(s.equals("mirror")?"loki":move.effect,cast.wx(u,v),cast.wz(u,v),count);
                }
                if(s.equals("mirror"))disguise=160;
            }
            if(s.equals("swap")){
                if(kind.id.equals("loki")){
                    if(cast.broken==0&&!swap(f))interruptSwap(f);
                }else blocked=!f.move(x+dx*range,y,z+dz*range);
            }
        }
        if(!blocked&&path.project(cast,clock,f.y())&&!f.move(path.x,path.y,path.z)){
            blocked=true;
            if(s.equals("charge")&&Greek.collision(this,f,cast,path.x,path.z))return;
            if(kind.id.equals("mountain_troll"))daze(f,60,false,"Столкновение • 3 с");
            else if(s.equals("combo"))daze(f,20,false,"Шаг перекрыт");
            else finish(f);
            return;
        }
        if(clock>0&&Sequence.trigger(cast,clock)){
            hit.clear();f.signal(-1,0);
        }
        if(clock%20==0&&repeats(s)){
            hit.clear();
            if(s.equals("garden")&&test.sample(cast,clock,f.x(),f.z())==Zones.HEAL)f.healSelf(1);
        }
    }
    private boolean repeats(String s){
        return s.equals("height")||s.equals("eclipse")||s.equals("dusk")||s.equals("wind")||s.equals("half")||s.equals("sun")&&Solar.harvest(cast)||s.equals("storm")||s.equals("garden");
    }
    private void converge(Fighter f,Object player,UUID uuid,double px,double pz){
        int result=test.sample(cast,clock,px,pz);
        if(result!=Zones.HAZARD&&result!=Zones.IMPACT)return;
        int meta=touched.getOrDefault(uuid,0),bit=1<<Convergence.component(cast,clock,test.part);
        if((meta&bit)!=0||clock-contact.getOrDefault(uuid,-16)<16)return;
        int total=meta>>>8,value=Convergence.power(cast.action,clock,move.damage);
        if(cast.action>Convergence.SHADOW)value=min(Convergence.CAP-total,value);
        if(value<=0)return;
        touched.put(uuid,(total+value)<<8|meta&255|bit);
        contact.put(uuid,clock);
        double a=px-x,b=pz-z,d=max(.2,hypot(a,b));
        f.strike(player,move,a/d,b/d,value);
    }
    // A projectile can cross more than one player's feet in one tick. Resolve
    // only those contacts in travel order, independently of server join order.
    private static final class Contact implements Comparable<Contact> {
        final Object player;
        final UUID id;
        final double depth,x,y,z;
        Contact(Object actor,UUID id,double depth,double x,double y,double z){
            player=actor;this.id=id;this.depth=depth;this.x=x;this.y=y;this.z=z;
        }
        public int compareTo(Contact other){
            int d=Double.compare(depth,other.depth);
            return d!=0?d:id.compareTo(other.id);
        }
    }
    private ArrayList<Contact> line;
    void consider(Fighter f,Object player,UUID uuid,double px,double py,double pz,
                  double lookX,double lookZ,boolean grounded){
        if(!active()||!cast.interceptable()){
            affect(f,player,uuid,px,py,pz,lookX,lookZ,grounded);
            return;
        }
        if(reflected||blocked||abs(py-cast.floor)>4||hit.contains(uuid))return;
        if(test.sample(cast,clock,px,pz)!=Zones.HAZARD)return;
        double depth=cast.along(px,pz);
        if(cast.returning(clock))depth=-depth;
        else if(move.shape.equals("shards")){
            int index=cast.shardIndex(test.part,clock);
            if(index<0)return;
            double a=cast.v[index];
            depth=depth*cos(a)+cast.across(px,pz)*sin(a);
        }
        if(line==null)line=new ArrayList<>(4);
        line.add(new Contact(player,uuid,depth,px,py,pz));
    }
    void resolveShots(Fighter f){
        if(line==null||line.isEmpty())return;
        Cue original=cast;
        try{
            if(line.size()>1)line.sort(null);
            for(Contact p:line){
                if(cast!=original||reflected||!f.standing())break;
                // Resample after each deflection. Facing comes from the
                // defender in Protection. Projectiles never use gaze or footing.
                affect(f,p.player,p.id,p.x,p.y,p.z,0,0,false);
            }
            if(cast==original)publish(f);
        }finally{line.clear();}
    }
    public void affect(Fighter f,Object player,UUID uuid,double px,double py,double pz,
                       double lookX,double lookZ,boolean grounded){
        if(!busy()||warningOnly()||blocked||reflected||transitioning()||abs(py-cast.floor)>4)return;
        if(kind.group==1&&Slavic.current(f,cast,clock,player,px,py,pz))return;
        if(kind.group==2&&Japan.current(f,cast,clock,player,px,py,pz))return;
        if(finale!=null&&Convergence.school(cast)){
            if(cast.action==Convergence.SAND_SHADOW)Convergence.mist(f,cast,player,px,pz);
            if(active())converge(f,player,uuid,px,pz);
            return;
        }
        if(!active())return;
        if(greek!=null&&Greek.current(f,cast,clock,player,px,py,pz))return;
        if(hit.contains(uuid))return;
        if(egypt!=null&&Egypt.current(this,f,cast,clock,player,px,py,pz,grounded))return;
        double a=px-x,b=pz-z;
        String s=move.shape;
        int result=test.sample(cast,clock,px,pz);
        if(s.equals("bolt")||s.equals("hammer")){
            double along=cast.along(px,pz);
            if(abs(py+.95-(cast.y+cast.origin()+cast.pitch*along))>1.32)return;
        }
        if(result==Zones.HEAL){
            hit.add(uuid);f.mend(player,1);return;
        }
        if(result!=Zones.HAZARD&&result!=Zones.IMPACT)return;
        // Cover can shorten the outward leg to one block. Do not hit
        // someone twice on adjacent ticks at the reversal.
        if(s.equals("hammer")&&clock-contact.getOrDefault(uuid,-12)<12)return;
        if((s.equals("ring")||s.equals("wave"))&&!grounded&&py-cast.floor>=.75)return;
        if(greek!=null&&Greek.shielded(f,cast,clock,test.part,px,py,pz))return;
        if(kind.group==2&&Japan.screened(f,cast,clock,test.part,px,py,pz))return;
        if(kind.group==1&&Slavic.special(f,cast,player,clock,px,py,pz))return;
        if((cast.has(Cue.SKY)||s.equals("sun")&&!cast.has(Cue.FIELD))&&!f.exposed(player,cast))return;
        if(!cast.has(Cue.FIELD)&&!cast.has(Cue.PIERCING)&&!f.visible(player,cast))return;
        if(s.equals("gaze")){
            if(lookX*a+lookZ*b>-.42*hypot(a,b))return;
            Hero observer=f.hero(player);
            if(observer!=null){
                if(abs(observer.lookY())>.72||!observer.state().gaze(observer))return;
            }else{
            int previous=lastGaze.getOrDefault(uuid,-2);
            if(previous==clock)return;
            lastGaze.put(uuid,clock);
            int steps=max(0,exposure.getOrDefault(uuid,0)-max(0,clock-previous-1)*2)+3;
            exposure.put(uuid,steps);if(steps<100)return;
            }
            f.petrified(player);
        }
        if(s.equals("rails")||s.equals("rays")||s.equals("beams")||s.equals("orbit")&&kind.id.equals("amaterasu")){
            int parts=touched.getOrDefault(uuid,0),bit=1<<test.part;
            if((parts&bit)!=0||clock-contact.getOrDefault(uuid,-12)<12)return;
            touched.put(uuid,parts|bit);contact.put(uuid,clock);
        }else{
            if(repeats(s)){
                int wait=Solar.harvest(cast)?20:12;
                if(clock-contact.getOrDefault(uuid,-wait)<wait)return;
            }
            contact.put(uuid,clock);hit.add(uuid);
        }
        double length=max(.3,hypot(a,b));
        if(move.effect.equals("side")){a=-dz;b=dx;length=1;}
        if(s.equals("vortex")&&kind.id.equals("stribog")){
            int i=test.part;
            a=px-cast.wx(cast.u[i]+clock*.08,cast.v[i]);b=pz-cast.wz(cast.u[i]+clock*.08,cast.v[i]);length=max(.3,hypot(a,b));
        }else if(s.equals("vortex")){
            double side=cast.across(px,pz)<0?-3:3;
            a=cast.wx(range,side)-px;b=cast.wz(range,side)-pz;length=-max(.3,hypot(a,b));
        }
        if(egypt!=null&&Egypt.special(f,cast,player))return;
        int bonus=kind.id.equals("thor")&&phase>1&&(s.equals("ring")||s.equals("mark"))?3:0;
        if(kind.id.equals("odin")&&s.equals("pierce")&&clock==16)bonus=-3;
        if(s.equals("axe")&&clock==20)bonus=-5;
        if(s.equals("rod")&&clock==36)bonus=-2;
        if(move.damage+bonus<=0)return;
        int previous=missile;
        missile=-1;
        if(s.equals("shards"))missile=cast.shardIndex(test.part,clock);
        else if(cast.interceptable())missile=0;
        try{
            if(cast.returning(clock)){a=-dx;b=-dz;length=1;}
            f.strike(player,move,a/length,b/length,move.damage+bonus);
        }finally{missile=previous;}
    }

    /**
     * Native HP is saved by Minecraft. This record supplies everything that
     * cannot be recovered from it, in particular the hazard clock and victims.
     * A reloaded cast either resumes at its next tick after a fresh warning,
     * or retires if its final event already happened. No offline simulation.
     */
    public String save(){
        try{
            ByteArrayOutputStream data=new ByteArrayOutputStream(256);
            DataOutputStream out=new DataOutputStream(data);
            out.writeByte(8);out.writeByte(kind.number);
            for(int n:new int[]{phase,sequence,last,age,rest,pause,melee,calls,ride,seals,vulnerable,stun,sun,immune,stone,cursor,follow,disguise})
                out.writeInt(n);
            if(egypt!=null)egypt.write(out);
            if(greek!=null)greek.write(out);
            out.writeInt(used);out.writeBoolean(marked!=null);if(marked!=null)uuid(out,marked);
            out.writeBoolean(false); // obsolete proximity puzzle in versions 4–6
            out.writeBoolean(cast!=null);
            if(cast!=null){
                cast.write(out);out.writeInt(max(clock,frozenThrough));out.writeBoolean(blocked);out.writeBoolean(reflected);
                if(cast.move.shape.equals("scales")){
                    out.writeInt(station.size());
                    for(Map.Entry<UUID,Integer> e:station.entrySet()){
                        uuid(out,e.getKey());out.writeByte(e.getValue());
                    }
                }
                out.writeInt(hit.size());
                for(UUID id:hit)uuid(out,id);
                out.writeInt(contact.size());
                for(Map.Entry<UUID,Integer> e:contact.entrySet()){
                    uuid(out,e.getKey());out.writeInt(e.getValue());out.writeInt(touched.getOrDefault(e.getKey(),0));
                }
                out.writeInt(exposure.size());
                for(Map.Entry<UUID,Integer> e:exposure.entrySet()){
                    uuid(out,e.getKey());out.writeInt(e.getValue());out.writeInt(lastGaze.getOrDefault(e.getKey(),-2));
                }
            }
            return Base64.getEncoder().encodeToString(data.toByteArray());
        }catch(IOException ex){throw new AssertionError(ex);}
    }
    private static void uuid(DataOutputStream out,UUID id)throws IOException{
        out.writeLong(id.getMostSignificantBits());out.writeLong(id.getLeastSignificantBits());
    }
    private static UUID uuid(DataInputStream in)throws IOException{return new UUID(in.readLong(),in.readLong());}
    private void resetSave(int fallback,int mask){
        restore(fallback,mask);
        phase=1;age=last=calls=ride=melee=sun=immune=waited=cursor=used=clock=0;
        marked=null;
        if(greek!=null)greek.reset();
        if(egypt!=null)egypt.reset();
    }
    private static int entries(DataInputStream in,int bytes)throws IOException{
        int count=in.readInt();
        if(count<0||count>in.available()/bytes)throw new IOException();
        return count;
    }
    public void load(String encoded,int fallback,int mask){
        resetSave(fallback,mask);
        if(encoded==null||encoded.isEmpty()||encoded.length()>64000)return;
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)));
            int version=in.readUnsignedByte();
            if((version<4||version>8)||in.readUnsignedByte()!=kind.number)return;
            if(version<7&&kind.group==5)return; // old placeholder actions have different timelines
            phase=in.readInt();sequence=in.readInt();last=in.readInt();age=in.readInt();
            rest=in.readInt();pause=in.readInt();melee=in.readInt();calls=in.readInt();ride=in.readInt();
            seals=in.readInt()&31;vulnerable=in.readInt();
            stun=in.readInt();sun=in.readInt();immune=in.readInt();stone=in.readInt();
            cursor=in.readInt();follow=in.readInt();disguise=in.readInt();
            if(cursor<0||follow<0||follow>kind.moves.length||last<0||last>kind.moves.length)throw new IOException();
            for(int timer:new int[]{stun,stone,melee,calls,ride,vulnerable,sun,immune,disguise})
                if(timer<0||timer>1200)throw new IOException();
            if(phase<1||phase>4||sequence<0||rest<0||rest>1200||pause<0||pause>1200)throw new IOException();
            if(egypt!=null&&version>=5)egypt.read(in);
            if(greek!=null&&version>=6)greek.read(in);
            used=in.readInt();marked=in.readBoolean()?uuid(in):null;
            if(in.readBoolean()){in.readDouble();in.readDouble();in.readDouble();}
            if(!in.readBoolean()){
                if(in.available()!=0)throw new IOException();
                return;
            }
            Cue c=Cue.read(kind,in);
            int elapsed=in.readInt();
            blocked=in.readBoolean();reflected=in.readBoolean();
            if(c.phase!=phase||elapsed< -c.wind||elapsed>=c.duration)throw new IOException();
            if(version>=8&&c.move.shape.equals("scales")){
                for(int n=entries(in,17);n>0;n--){
                    UUID who=uuid(in);int tile=in.readUnsignedByte();
                    if(tile>=c.marks||station.put(who,tile)!=null)throw new IOException();
                }
            }
            for(int n=entries(in,16);n>0;n--)hit.add(uuid(in));
            for(int n=entries(in,24);n>0;n--){
                UUID id=uuid(in);contact.put(id,in.readInt());touched.put(id,in.readInt());
            }
            for(int n=entries(in,24);n>0;n--){
                UUID id=uuid(in);exposure.put(id,in.readInt());lastGaze.put(id,in.readInt());
            }
            if(in.available()!=0)throw new IOException();
            if(elapsed+1>=c.duration||blocked||reflected){
                resetPose(c);clock=elapsed;retiring=true;return;
            }
            if(elapsed>=0)c.resume=elapsed+1;
            else{
                frozenThrough=elapsed;
                int lock=c.lock();
                if(lock<0&&elapsed>=lock)c.flags|=Cue.LOCKED;
            }
            c.wind=max(20,-elapsed);
            resetPose(c);resuming=true;
        }catch(IOException|IllegalArgumentException ex){
            resetSave(fallback,mask);
        }
    }
}
