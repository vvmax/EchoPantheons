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
        default void sync(Cue cue){}
        default void caption(String text){}
        default void blockedBy(Hero player,boolean precise){}
        default Hero hero(Object target){return null;}
        default double floor(){return y();}
        default Encounter raid(){return null;}
        default double aim(){return y()+1;}
        default boolean visible(Object player,Cue cue){return visible(player);}
        default boolean exposed(Object player,Cue cue){return sky(player);}
        default void healSelf(float hp){}
        default void mend(Object player,float hp){}
    }
    static final Move KNIFE=new Move("12 28 bolt 4 14 .72 cut Нож");
    public final Kind kind;
    private final Set<UUID> hit=new HashSet<>();
    private final Map<UUID,Integer> exposure=new HashMap<>();
    private final Map<UUID,Integer> lastGaze=new HashMap<>();
    private final Zones.Test test=new Zones.Test();
    private Cue cast;
    private Move move;
    private boolean illusion,blocked,reflected,dirty,resuming;
    private int clock,rest=10,pause,sequence,phase=1,last,waited,melee,calls,ride,age;
    private double x,y,z,dx,dz,range;
    public void illusion(boolean enabled){illusion=enabled;}
    public Cue cue(){return cast;}
    public boolean busy(){return cast!=null;}
    public boolean active(){return busy()&&clock>=0;}
    public boolean transitioning(){return busy()&&cast.action==Cue.PHASE;}
    public boolean quiet(){return !busy()&&rest>0;}
    public int phase(){return phase;}
    public String label(){
        if(cast==null)return "";
        if(transitioning())return "Фаза "+phase;
        return (cast.magic()?"✧ ":"")+move.name;
    }
    public int sequence(){return sequence;}
    public int clock(){return clock;}
    public boolean marking(){return busy()&&move.shape.equals("mark")&&clock==-cast.wind;}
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
    public Battle(Kind kind){this.kind=kind;}
    public int seals;
    private boolean anchored;
    private double anchorX,anchorY,anchorZ;
    private int vulnerable;
    private final Map<UUID,Integer> channel=new HashMap<>();
    private final Map<UUID,Integer> station=new HashMap<>();
    private static double sealAngle(int index){return index*PI*.4-PI*.5;}
    public float incoming(float health,float maxHealth,float amount){
        if(!kind.rank.equals("final"))return amount;
        if(seals==31)return vulnerable>0?amount*1.2f:amount;
        if(health<=maxHealth*.75f)amount*=.2f;
        return min(amount,max(0,health-maxHealth*.45f));
    }
    private void updateSeals(Fighter f){
        if(vulnerable>0)vulnerable--;
        if(!kind.rank.equals("final")||seals==31||f.healthRatio()>.75)return;
        if(!anchored){
            anchorX=f.x();anchorY=f.y();anchorZ=f.z();anchored=true;
        }
        if(++pulse%5!=0)return;
        for(int i=0;i<5;i++)if((seals&(1<<i))==0){
            double angle=sealAngle(i);
            double a=anchorX+12*cos(angle),b=anchorZ+12*sin(angle);
            for(int j=0;j<4;j++)f.marker(a,anchorY+.25+j*.52,b,false);
        }
    }
    private int pulse;
    public void channel(UUID uuid,double px,double py,double pz){
        if(!sealed())return;
        if(abs(py-anchorY)<3)for(int i=0;i<5;i++){
            if((seals&(1<<i))!=0)continue;
            double a=sealAngle(i);
            if(hypot(px-anchorX-12*cos(a),pz-anchorZ-12*sin(a))>1.65)continue;
            int count=station.getOrDefault(uuid,-1)==i?channel.getOrDefault(uuid,0)+1:1;
            station.put(uuid,i);channel.put(uuid,count);
            if(count>=20){
                seals|=1<<i;channel.remove(uuid);station.remove(uuid);
                if(seals==31){vulnerable=100;channel.clear();station.clear();}
            }
            return;
        }
        channel.remove(uuid);station.remove(uuid);
    }
    public boolean sealed(){return anchored&&seals!=31;}
    /** Cancel spatial effects before a leash teleport. */
    public void restore(int step,int done){
        sequence=max(0,step);seals=done&31;
        anchored=false;channel.clear();station.clear();vulnerable=0;
        rest=25;pause=0;cast=null;move=null;hit.clear();exposure.clear();lastGaze.clear();
        resuming=false;dirty=false;
    }
    private int neutral(){
        if(!kind.elite)return 0;
        if(kind.rank.equals("final"))return 36;
        if(kind.chief)return phase==1?36:26;
        if(kind.rank.equals("mini"))return phase==1?40:30;
        return phase==1?45:22;
    }
    private void timers(){
        age++;
        if(melee>0)melee--;
        if(calls>0)calls--;
        if(ride>0)ride--;
    }
    public void idle(){
        timers();
        if(rest>0)rest--;
        else if(pause>0)pause--;
    }
    private static boolean summons(Move m){return m.shape.equals("call")||m.shape.equals("mirror");}
    private boolean possible(Move m,double distance){
        if(summons(m)&&calls>0)return false;
        switch(m.shape){
            case "gaze":case "combo":case "cone":case "line":case "bolt":case "pierce":
            case "dash":case "guard":case "parry":case "fan":
                return distance<=m.reach+.4;
            case "leap":return distance<=(kind.elite?14:7);
            default:return true;
        }
    }
    private int choose(double distance){
        int n=kind.moves.length,offset=0;
        if(kind.rank.equals("final")){
            switch(phase){
                case 1:n=5;break;
                case 2:offset=5;n=2;break;
                case 3:offset=7;n=2;break;
                default:offset=9;n=3;
            }
        }else if(kind.chief&&n==4){
            int unlock=kind.id.equals("perun")?2:3;
            if(phase<unlock||kind.id.equals("odin")&&ride>0)n=3;
            if(phase==3&&kind.id.equals("odin")&&ride==0&&last!=4&&possible(kind.moves[3],distance))return 4;
        }
        if(n==0)return 0;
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
        phase=stage;waited=0;
        double a=tx-f.x(),b=tz-f.z(),d=hypot(a,b);
        double fx=d<.001?1:a/d,fz=d<.001?0:b/d;
        double r=min(d,kind.elite?24:8);
        Cue c=new Cue(kind,action,phase,sequence,f.x(),f.y(),f.z(),fx,fz,r);
        c.floor=f.floor();
        c.pitch=max(-.9,min(.9,(f.aim()-c.y-kind.height*.55)/max(1,d)));
        resetPose(c);
        if(action<Cue.PHASE){
            last=action;sequence=sequence==Integer.MAX_VALUE?3:sequence+1;
            if(summons(move))calls=400;
            if(action==4&&kind.id.equals("odin"))ride=240;
        }
        if(action==Cue.MELEE)melee=kind.pace();
        if(marking())cast.add(tx,tz);
        blocked=false;reflected=false;hit.clear();exposure.clear();lastGaze.clear();
        f.face(dx,dz);f.signal(action,c.wind);dirty=true;
    }
    private void finish(Fighter f){
        int action=cast.action;
        if(action==Cue.MELEE){
            rest=0;
        }else if(action==Cue.PHASE){
            rest=8;pause=0;
        }else{
            rest=move.recovery;
            pause=illusion?0:neutral();
        }
        cast=null;move=null;hit.clear();exposure.clear();lastGaze.clear();dirty=false;
        f.signal(0,0);f.sync(null);
    }
    public void tick(Fighter f,boolean target,double tx,double tz){
        timers();updateSeals(f);
        if(resuming){
            resuming=false;dirty=true;f.face(dx,dz);f.signal(cast.action,cast.wind);
        }else if(!busy()){
            int next=sealed()?2:kind.phase(f.healthRatio());
            if(kind.elite&&!illusion&&next>phase)start(f,Cue.PHASE,phase+1,tx,tz);
            else if(rest>0){rest--;return;}
            else if(pause>0){
                pause--;
                if(kind.elite&&target&&melee<=0&&hypot(tx-f.x(),tz-f.z())<=kind.touch(phase).reach)
                    start(f,Cue.MELEE,phase,tx,tz);
                else return;
            }else{
                if(!target||kind.moves.length==0)return;
                int action=illusion?Cue.KNIFE:choose(hypot(tx-f.x(),tz-f.z()));
                if(action==0)return;
                start(f,action,phase,tx,tz);
            }
        }else{
            clock++;
            if(clock==0&&cast.resume>0)clock=cast.resume;
        }
        if(clock>=cast.duration||reflected||transitioning()&&clock>=0){finish(f);return;}
        f.face(dx,dz);
        if(move.shape.equals("eight")){
            for(int i=0;i<8;i++){
                int k=Sequence.head(i,phase);
                if(clock==Sequence.bite(k,phase)-(i==0||phase>1&&i==4?20:11))f.caption("Укус "+(i+1)+"/8  •  Голова "+(k+1));
            }
            if(phase>1&&clock==43)f.caption("Разворот • 8 → 5");
        }
        if(clock<0||transitioning())return;
        execute(f);
    }
    private void execute(Fighter f){
        String s=move.shape;
        if(clock==0){
            f.signal(-1,0);
            if(summons(move)){
                int count=s.equals("mirror")?(phase>1?4:3):(int)move.reach;
                if(kind.id.equals("hel")&&phase>1)count=3;
                for(int i=0;i<count;i++){
                    double a=i*2*PI/count;
                    f.summon(s.equals("mirror")?"loki":move.effect,cast.wx(3*cos(a),3*sin(a)),
                        cast.wz(3*cos(a),3*sin(a)),count);
                }
            }
            if(s.equals("swap"))blocked=!f.move(x+dx*range,y,z+dz*range);
        }
        if(!blocked&&s.equals("leap")){
            double t=clock/12.;
            blocked=!f.move(x+dx*range*t,y+7.6*t*(1-t),z+dz*range*t);
        }
        if(!blocked&&s.equals("dash")){
            double d=min(move.reach,(clock+1)*.85);
            blocked=!f.move(x+dx*d,f.y(),z+dz*d);
        }
        if(clock>0&&Sequence.trigger(cast,clock)){
            hit.clear();f.signal(-1,0);
        }
        if(clock%20==0&&repeats(s)){
            hit.clear();
            if(s.equals("garden")&&test.sample(cast,clock,f.x(),f.z())==Zones.HEAL)f.healSelf(1);
        }
    }
    private static boolean repeats(String s){
        return s.equals("wind")||s.equals("vortex")||s.equals("half")||s.equals("storm")||s.equals("garden");
    }
    public void affect(Fighter f,Object player,UUID uuid,double px,double py,double pz,
                       double lookX,double lookZ,boolean grounded){
        if(!active()||blocked||transitioning()||hit.contains(uuid)||abs(py-cast.floor)>4)return;
        double a=px-x,b=pz-z;
        String s=move.shape;
        int result=test.sample(cast,clock,px,pz);
        if(result==Zones.HEAL){
            hit.add(uuid);f.mend(player,1);return;
        }
        if(result!=Zones.HAZARD&&result!=Zones.IMPACT)return;
        if((s.equals("ring")||s.equals("wave"))&&!grounded&&py-cast.floor>=.75)return;
        if((cast.has(Cue.SKY)||s.equals("sun"))&&!f.exposed(player,cast))return;
        if(!cast.has(Cue.PIERCING)&&!f.visible(player,cast))return;
        if(s.equals("gaze")){
            if(lookX*a+lookZ*b>-.42*hypot(a,b))return;
            Hero observer=f.hero(player);
            if(observer!=null){
                if(!observer.state().gaze(observer))return;
            }else{
            int previous=lastGaze.getOrDefault(uuid,-2);
            if(previous==clock)return;
            lastGaze.put(uuid,clock);
            int steps=max(0,exposure.getOrDefault(uuid,0)-max(0,clock-previous-1)*2)+3;
            exposure.put(uuid,steps);if(steps<100)return;
            }
        }
        hit.add(uuid);
        double length=max(.3,hypot(a,b));
        if(move.effect.equals("side")){a=-dz;b=dx;length=1;}
        if(s.equals("vortex")){
            double side=cast.across(px,pz)<0?-3:3;
            a=cast.wx(range,side)-px;b=cast.wz(range,side)-pz;length=-max(.3,hypot(a,b));
        }
        int bonus=kind.id.equals("thor")&&phase>1&&(s.equals("ring")||s.equals("mark"))?3:0;
        f.strike(player,move,a/length,b/length,move.damage+bonus);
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
            out.writeByte(2);out.writeByte(kind.number);
            for(int n:new int[]{phase,sequence,last,age,rest,pause,melee,calls,ride,seals,vulnerable})
                out.writeInt(n);
            out.writeBoolean(anchored);
            if(anchored){out.writeDouble(anchorX);out.writeDouble(anchorY);out.writeDouble(anchorZ);}
            out.writeBoolean(cast!=null);
            if(cast!=null){
                cast.write(out);out.writeInt(clock);out.writeBoolean(blocked);out.writeBoolean(reflected);
                out.writeInt(hit.size());
                for(UUID id:hit)uuid(out,id);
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
    public void load(String encoded,int fallback,int mask){
        restore(fallback,mask);
        if(encoded==null||encoded.isEmpty()||encoded.length()>64000)return;
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)));
            if(in.readUnsignedByte()!=2||in.readUnsignedByte()!=kind.number)return;
            phase=in.readInt();sequence=in.readInt();last=in.readInt();age=in.readInt();
            rest=in.readInt();pause=in.readInt();melee=in.readInt();calls=in.readInt();ride=in.readInt();
            seals=in.readInt()&31;vulnerable=in.readInt();
            if(phase<1||phase>4||sequence<0||rest<0||rest>1200||pause<0||pause>1200)throw new IOException();
            anchored=in.readBoolean();
            if(anchored){anchorX=in.readDouble();anchorY=in.readDouble();anchorZ=in.readDouble();}
            if(!in.readBoolean())return;
            Cue c=Cue.read(kind,in);
            int elapsed=in.readInt();
            blocked=in.readBoolean();reflected=in.readBoolean();
            if(elapsed+1>=c.duration||blocked||reflected){
                rest=c.move.recovery;pause=neutral();return;
            }
            c.wind=max(20,-elapsed);
            if(elapsed>=0)c.resume=elapsed+1;
            for(int n=in.readInt();n>0;n--)hit.add(uuid(in));
            for(int n=in.readInt();n>0;n--){
                UUID id=uuid(in);exposure.put(id,in.readInt());lastGaze.put(id,in.readInt());
            }
            if(in.available()!=0||c.wind>1200)throw new IOException();
            resetPose(c);resuming=true;
        }catch(IOException|IllegalArgumentException ex){
            phase=1;last=calls=ride=melee=0;
            restore(fallback,mask);
        }
    }
}
